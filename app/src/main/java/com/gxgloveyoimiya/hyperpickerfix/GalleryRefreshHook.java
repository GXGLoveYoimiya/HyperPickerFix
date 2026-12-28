package com.gxgloveyoimiya.hyperpickerfix;

import android.os.Handler;
import android.os.Looper;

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
 * 选图界面打开时相册会立刻扫描新照片（约 0.1~0.2 秒就写进相册数据库），但通知界面刷新用的是
 * GalleryContentResolver.notifyChangeDelay：延迟 1 秒发出，期间有新变化就重新计时。相册后台一直有
 * 别的改动，通知就被一路往后推，界面里的列表（CacheLiveData）要等好几秒才重新查询。
 * 这里在选图界面回到前台后的前几秒，主动让列表重新查几次，不等那个被推迟的通知。
 */
final class GalleryRefreshHook {
    private static final long[] DELAYS = {150, 300, 500, 750, 1000, 1500, 2500, 4000};
    private static final List<WeakReference<Object>> lives = new ArrayList<>();
    private static Handler main;   // 用到时再建：别在类初始化时碰 Looper
    private static int generation;

    private GalleryRefreshHook() {
    }

    static void setup(ClassLoader cl) {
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
        XposedHelpers.findAndHookMethod("com.miui.gallery.picker.PickerCompatActivity", cl, "onResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                if (!Prefs.on(Prefs.GALLERY_PICKER)) return;
                if (main == null) main = new Handler(Looper.getMainLooper());
                final int gen = ++generation;
                for (long d : DELAYS) {
                    main.postDelayed(() -> {
                        if (gen == generation) refreshAll();
                    }, d);
                }
            }
        });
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
