package com.gxgloveyoimiya.hyperpickerfix;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.database.ContentObserver;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * 小米相册选图界面打开后，新照片要过几秒才出现的问题。
 *
 * 选图界面显示的是相册自己的数据库。新照片要等相册扫描写入后才有，而相册平时只在“整个相册切到前台”时
 * 扫描（ScannerEngine.onAppSwitch2Foreground → triggerScan），选图界面只在首次使用时扫描；进程已在后台
 * 开着时打开选图界面，新照片要等后台任务慢慢扫到，实测能晚十几秒。写入后列表（CacheLiveData）也不会
 * 马上重新查询。
 *
 * 做法：
 * - 选图界面每次打开都调用一次相册自己的增量扫描 triggerScan()（和相册切到前台时调用的是同一个）；
 * - 选图界面在前台时，扫描器每写入一张新照片（ExtraWorker.notifyItemInserted，相册自己在这里发
 * “已插入”广播），或者相册推迟发出数据变化通知（GalleryContentResolver.notifyChangeDelay）时，
 * 马上让列表重新查询。不按固定时间猜扫描什么时候结束，扫描多慢都一样及时。
 * - 最快每 0.5 秒刷新一次，连续写入很多张时不反复查询加重负担；
 * - 手指正按在照片上时先不刷新，松手后再刷，免得滑动多选中途照片位置变化；
 * - 打开后 1 秒补查一次，兜住扫描在界面建好之前就已写完、但列表查询早于写入的情况。
 */
final class GalleryRefreshHook {
    private static final long[] OPEN_DELAYS = {1000};
    private static final long GESTURE_RETRY = 300;
    private static final int MAX_GESTURE_RETRIES = 20;   // 最多推迟约 6 秒（万一手势被打断、没收到松手事件）
    private static final long MIN_INTERVAL = 500;

    private static final List<WeakReference<Object>> lives = new ArrayList<>();
    private static Handler main;   // 用到时再建：别在类初始化时碰 Looper
    private static volatile int resumedPickers;   // 扫描线程上也会读
    private static long lastRefresh;
    private static boolean refreshQueued;
    private static int gestureRetries;
    private static final Runnable refreshTask = () -> {
        if (GallerySwipeHook.gestureActive() && gestureRetries < MAX_GESTURE_RETRIES) {
            gestureRetries++;
            handler().postDelayed(GalleryRefreshHook.refreshTask(), GESTURE_RETRY);
            return;
        }
        gestureRetries = 0;
        refreshQueued = false;
        if (resumedPickers <= 0) return;
        lastRefresh = SystemClock.uptimeMillis();
        refreshAll();
    };

    private GalleryRefreshHook() {
    }

    private static Class<?> scannerEngine;

    static void setup(ClassLoader cl) {
        scannerEngine = XposedHelpers.findClassIfExists("com.miui.gallery.scanner.core.ScannerEngine", cl);
        Class<?> cacheLiveData = XposedHelpers.findClass("com.miui.gallery.provider.cache.CacheLiveData", cl);
        XposedBridge.hookAllConstructors(cacheLiveData, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                synchronized (lives) {
                    for (Iterator<WeakReference<Object>> it = lives.iterator(); it.hasNext(); ) {
                        if (it.next().get() == null) it.remove();
                    }
                    lives.add(new WeakReference<>(p.thisObject));
                }
            }
        });
        // 选图界面是否在前台（可能叠着好几个选图 Activity，用计数）
        XposedHelpers.findAndHookMethod(Activity.class, "onResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                if (!isPicker(p.thisObject) || !Prefs.on(Prefs.GALLERY_PICKER)) return;
                triggerScan();
                handler().post(() -> {
                    resumedPickers++;
                    for (long d : OPEN_DELAYS) handler().postDelayed(GalleryRefreshHook::requestRefresh, d);
                });
            }
        });
        XposedHelpers.findAndHookMethod(Activity.class, "onPause", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                if (!isPicker(p.thisObject)) return;
                handler().post(() -> resumedPickers = Math.max(0, resumedPickers - 1));
            }
        });
        // 扫描器写入了一张新照片；相册推迟发出的数据变化通知。哪个找不到（相册版本不同）就只少那一个触发
        hookRefreshTrigger(cl, "com.miui.gallery.scanner.core.task.eventual.scansinglefile.ExtraWorker",
                "notifyItemInserted");
        hookRefreshTrigger(cl, "com.miui.gallery.provider.GalleryContentResolver", "notifyChangeDelay",
                Uri.class, ContentObserver.class, long.class, Bundle.class);
    }

    private static void hookRefreshTrigger(ClassLoader cl, String cls, String method, Object... params) {
        Object[] args = new Object[params.length + 1];
        System.arraycopy(params, 0, args, 0, params.length);
        args[params.length] = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                if (resumedPickers > 0) handler().post(GalleryRefreshHook::requestRefresh);
            }
        };
        try {
            XposedHelpers.findAndHookMethod(cls, cl, method, args);
        } catch (Throwable t) {
            Hook.log("refresh trigger " + method + ": " + t);
        }
    }

    private static long lastScan;

    /** 相册自己的增量扫描；2 秒内只触发一次（叠着几个选图界面、来回切换时不重复扫）。 */
    private static void triggerScan() {
        long now = SystemClock.uptimeMillis();
        if (scannerEngine == null || (lastScan != 0 && now - lastScan < 2000)) return;
        lastScan = now;
        try {
            Object engine = XposedHelpers.callStaticMethod(scannerEngine, "getInstance");
            XposedHelpers.callMethod(engine, "triggerScan");
        } catch (Throwable t) {
            Hook.log("triggerScan: " + t);
        }
    }

    private static Runnable refreshTask() {
        return refreshTask;
    }

    private static Handler handler() {
        if (main == null) main = new Handler(Looper.getMainLooper());
        return main;
    }

    private static boolean isPicker(Object activity) {
        return activity.getClass().getName().startsWith("com.miui.gallery.picker.");
    }

    /** 主线程调用。离上次刷新不到 0.5 秒就排到 0.5 秒时再刷，期间多次请求只刷一次。 */
    private static void requestRefresh() {
        if (resumedPickers <= 0 || refreshQueued) return;
        refreshQueued = true;
        long wait = lastRefresh + MIN_INTERVAL - SystemClock.uptimeMillis();
        if (wait <= 0) handler().post(refreshTask);
        else handler().postDelayed(refreshTask, wait);
    }

    /** 让所有还在用的列表重新查询；没有界面在看的列表 invalidate 后不会真的去查。 */
    private static void refreshAll() {
        List<Object> list = new ArrayList<>();
        synchronized (lives) {
            for (WeakReference<Object> r : lives) {
                Object o = r.get();
                if (o != null) list.add(o);
            }
        }
        for (Object o : list) {
            try {
                XposedHelpers.callMethod(o, "invalidate");
            } catch (Throwable t) {
                Hook.log("refresh: " + t);
            }
        }
    }
}
