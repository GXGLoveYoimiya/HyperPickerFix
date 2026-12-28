package com.gxgloveyoimiya.hyperpickerfix;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;

/**
 * 小米相册选图界面（com.miui.gallery.picker.*）的滑动多选。
 *
 * 相册主界面的滑动多选由 EditableListViewWrapper 实现，选图界面没有用它，所以只能一张张点。
 * 这里在选图界面的 RecyclerView 上补一套：多选时从一张照片上横向滑动开始，
 * 手指经过的照片（按顺序从起点到当前位置）都设成和起点相反的状态；
 * 手指退回时，退出范围的照片恢复原状；滑到上下边缘时自动滚动。
 * 勾选通过点击照片右上角的勾选框完成，数量上限、连拍组等仍由相册自己处理。
 */
final class GallerySwipeHook {
    static final String PKG = "com.miui.gallery";
    private static final String RV = "androidx.recyclerview.widget.RecyclerView";
    private static final String PICKER_PREFIX = "com.miui.gallery.picker.";

    private static Class<?> checkableAdapterCls;
    private static Method getCheckableView;

    // 当前手势（同一时间只有一个）
    private static WeakReference<ViewGroup> rvRef;
    private static int state;                 // 0 未定 1 滑动选择中 2 不处理
    private static float downX, downY, lastX, lastY;
    private static int startPos = -1;
    private static boolean target;            // 经过的照片要设成的状态
    private static boolean limitHit;          // 已到数量上限，不再继续勾选
    private static final Map<Integer, Boolean> original = new HashMap<>();
    private static Runnable autoScroll;

    private GallerySwipeHook() {
    }

    static void setup(ClassLoader cl) {
        try {
            checkableAdapterCls = XposedHelpers.findClass("com.miui.gallery.adapter.CheckableAdapter", cl);
            getCheckableView = checkableAdapterCls.getMethod("getCheckableView", View.class);
        } catch (Throwable t) {
            Hook.log("CheckableAdapter not found: " + t);
            return;
        }
        Class<?> rv = XposedHelpers.findClass(RV, cl);
        XposedHelpers.findAndHookMethod(rv, "onInterceptTouchEvent", MotionEvent.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    if (onIntercept((ViewGroup) p.thisObject, (MotionEvent) p.args[0])) p.setResult(true);
                } catch (Throwable t) {
                    Hook.log("swipe: " + android.util.Log.getStackTraceString(t));
                    reset();
                }
            }
        });
        XposedHelpers.findAndHookMethod(rv, "onTouchEvent", MotionEvent.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    if (onTouch((ViewGroup) p.thisObject, (MotionEvent) p.args[0])) p.setResult(true);
                } catch (Throwable t) {
                    Hook.log("swipe: " + android.util.Log.getStackTraceString(t));
                    reset();
                }
            }
        });
    }

    // ------------------------------------------------------------ 手势

    private static boolean onIntercept(ViewGroup rv, MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            reset();
            if (!Prefs.on(Prefs.GALLERY_SWIPE_SELECT) || !inPicker(rv)) return false;
            View child = childUnder(rv, e.getX(), e.getY());
            if (child == null || checkBox(rv, child) == null) return false;
            rvRef = new WeakReference<>(rv);
            downX = lastX = e.getX();
            downY = lastY = e.getY();
            startPos = position(rv, child);
            // 从照片上开始的手势不让外层（照片/影集标签页）抢去横向滑动，和相册主界面多选时一致
            disallowParents(rv, true);
            return false;
        }
        
        if (rvRef == null || rvRef.get() != rv) return false;
        if (state == 1) return true;
        if (state == 0 && a == MotionEvent.ACTION_MOVE) {
            float dx = Math.abs(e.getX() - downX), dy = Math.abs(e.getY() - downY);
            int slop = ViewConfiguration.get(rv.getContext()).getScaledTouchSlop();
            if (dy > slop && dy >= dx) {
                state = 2;          // 竖向：交给列表正常滚动
                disallowParents(rv, false);
            } else if (dx > slop && dx > dy * 1.2f) {
                begin(rv);
                return true;
            }
        }
        if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) reset();
        return false;
    }

    private static boolean onTouch(ViewGroup rv, MotionEvent e) {
        if (state != 1 || rvRef == null || rvRef.get() != rv) return false;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_MOVE) {
            lastX = e.getX();
            lastY = e.getY();
            update(rv);
            scheduleAutoScroll(rv);
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            reset();
        }
        return true;
    }

    private static void begin(ViewGroup rv) {
        state = 1;
        original.clear();
        limitHit = false;
        View start = childAtPosition(rv, startPos);
        if (start == null) {
            state = 2;
            return;
        }
        target = !isChecked(rv, start);
        update(rv);
    }

    /** 让起点到手指当前位置之间的照片都处于目标状态，范围外曾改过的恢复原状。 */
    private static void update(ViewGroup rv) {
        View under = childUnder(rv, lastX, lastY);
        if (under == null) return;          // 落在间隙或标题上：保持上一次的范围
        int pos = position(rv, under);
        if (pos < 0 || checkBox(rv, under) == null) return;
        int lo = Math.min(startPos, pos), hi = Math.max(startPos, pos);
        for (int i = 0; i < rv.getChildCount(); i++) {
            View c = rv.getChildAt(i);
            int p = position(rv, c);
            if (p < 0) continue;
            View box = checkBox(rv, c);
            if (box == null) continue;
            boolean cur = isChecked(rv, c);
            boolean want;
            if (p >= lo && p <= hi) {
                if (!original.containsKey(p)) original.put(p, cur);
                want = target;
            } else if (original.containsKey(p)) {
                want = original.get(p);
            } else {
                continue;
            }
            if (cur == want) continue;
            if (want && limitHit) continue;
            box.performClick();
            if (want && !isChecked(rv, c)) limitHit = true;   // 相册拒绝了：已到上限
        }
    }

    private static void scheduleAutoScroll(ViewGroup rv) {
        if (autoScroll != null) return;
        autoScroll = new Runnable() {
            @Override
            public void run() {
                ViewGroup r = rvRef == null ? null : rvRef.get();
                if (state != 1 || r != rv) {
                    autoScroll = null;
                    return;
                }
                int edge = rv.getHeight() / 8;
                int dy = 0;
                if (lastY < edge) dy = -(int) Math.ceil((edge - lastY) / 3f);
                else if (lastY > rv.getHeight() - edge) dy = (int) Math.ceil((lastY - (rv.getHeight() - edge)) / 3f);
                if (dy == 0) {
                    autoScroll = null;
                    return;
                }
                XposedHelpers.callMethod(rv, "scrollBy", 0, dy);
                update(rv);
                rv.postOnAnimation(this);
            }
        };
        rv.postOnAnimation(autoScroll);
    }

    private static void reset() {
        state = 0;
        rvRef = null;
        startPos = -1;
        original.clear();
        limitHit = false;
        autoScroll = null;
    }

    // ------------------------------------------------------------ 工具

    /**
     * 逐层通知外层容器别拦截。不能只调父容器一次：列表外面套着 miuix 的 SpringBackLayout，
     * 它开着回弹时会吞掉这个请求、不往上传，外层的 ViewPager 就会把横向滑动当成翻页。
     */
    private static void disallowParents(View v, boolean disallow) {
        for (ViewParent q = v.getParent(); q instanceof ViewGroup; q = q.getParent()) {
            q.requestDisallowInterceptTouchEvent(disallow);
        }
    }

    private static boolean inPicker(View v) {
        Context c = v.getContext();
        while (c instanceof ContextWrapper && !(c instanceof Activity)) c = ((ContextWrapper) c).getBaseContext();
        return c instanceof Activity && c.getClass().getName().startsWith(PICKER_PREFIX);
    }

    private static View childUnder(ViewGroup rv, float x, float y) {
        return (View) XposedHelpers.callMethod(rv, "findChildViewUnder", x, y);
    }

    private static int position(ViewGroup rv, View child) {
        return (Integer) XposedHelpers.callMethod(rv, "getChildAdapterPosition", child);
    }

    private static View childAtPosition(ViewGroup rv, int pos) {
        for (int i = 0; i < rv.getChildCount(); i++) {
            View c = rv.getChildAt(i);
            if (position(rv, c) == pos) return c;
        }
        return null;
    }

    /** 照片右上角的勾选框；不是照片、或当前不是多选（勾选框不显示）时返回 null。 */
    private static View checkBox(ViewGroup rv, View item) {
        Object adapter = XposedHelpers.callMethod(rv, "getAdapter");
        for (int i = 0; i < 4 && adapter != null; i++) {
            if (checkableAdapterCls.isInstance(adapter)) {
                try {
                    View box = (View) getCheckableView.invoke(adapter, item);
                    return box != null && box.isShown() && box.hasOnClickListeners()
                            && box instanceof android.widget.Checkable ? box : null;
                } catch (Throwable t) {
                    return null;
                }
            }
            adapter = unwrap(adapter);
        }
        return null;
    }

    private static Object unwrap(Object adapter) {
        for (String m : new String[]{"getBaseAdapter", "getWrappedAdapter"}) {
            try {
                return XposedHelpers.callMethod(adapter, m);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static boolean isChecked(ViewGroup rv, View item) {
        View box = checkBox(rv, item);
        if (box instanceof android.widget.Checkable) return ((android.widget.Checkable) box).isChecked();
        return item instanceof android.widget.Checkable && ((android.widget.Checkable) item).isChecked();
    }
}
