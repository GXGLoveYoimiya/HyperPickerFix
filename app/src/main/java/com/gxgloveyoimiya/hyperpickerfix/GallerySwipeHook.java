package com.gxgloveyoimiya.hyperpickerfix;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Rect;
import android.os.Handler;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.Checkable;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;

/**
 * 小米相册选图界面（com.miui.gallery.picker.*）的滑动多选。
 *
 * 相册主界面的滑动多选在 EditableListViewWrapper.AnimationManager.Scroller2PickHelper 里，
 * 选图界面没有接入它。这里把那套手势逻辑原样搬过来（判定方向、勾选规则、边缘自动滚动、
 * 通知外层别拦截的方式都照抄），只把“改勾选状态”换成点选图界面自己的勾选框，
 * 这样数量上限、连拍组等仍由选图界面自己处理。
 *
 * 两种起手方式都和相册一致：
 * - 从照片上横向滑动；
 * - 长按照片（相册里长按会把“竖向拖动也算滑选”打开，即 setLongPressPosition 里的 mScrollYMode2PickEnable），
 *   之后往哪个方向拖都连续勾选，不会滚动列表。长按时震动并勾选这一张，和相册长按进入多选时一样。
 *
 * 手机负载高时也要判定正确：
 * - 长按按事件自带的时间判定（按下时刻 + 系统长按时长，同 GestureDetector），积压成批送来的移动事件
 *   按每个采样点的发生时间检查，不会因为事件晚到被误判成长按或漏掉长按；
 * - 边缘自动滚动按实际经过的时间算距离，掉帧时速度不变；
 * - 反射在按下时解析一次并缓存，移动过程中不再查找方法。
 */
final class GallerySwipeHook {
    static final String PKG = "com.miui.gallery";
    private static final String RV = "androidx.recyclerview.widget.RecyclerView";
    private static final String PICKER_PREFIX = "com.miui.gallery.picker.";

    // 相册原代码里的常数
    private static final float MOVE_THRESHOLD = 10f;     // 单次移动超过 10px 才算有方向
    private static final float X_OVER_Y = 1.5f;          // 横向位移 ≥ 竖向 1.5 倍才算横滑
    private static final float SPOT_RATIO = 0.2f;        // 上下各 20% 是自动滚动热区
    private static final int MAX_SCROLL_DY = 15;         // 每帧（按 60Hz 算）最多滚 15px
    private static final float FRAME_MS = 1000f / 60f;
    private static final float MAX_FRAMES_PER_STEP = 4f; // 卡顿很久后第一帧最多补 4 帧的距离，免得一下跳太远

    private static Class<?> rvCls;
    private static Method findChildViewUnder, getChildAdapterPosition, getAdapter;
    private static Class<?> checkableAdapterCls;
    private static Method getCheckableView;
    private static Class<?> springBackCls;
    private static Method springBackDisallow;

    // 当前手势（同一时间只有一个）
    private static WeakReference<ViewGroup> rvRef;
    private static Object checkableAdapter;          // 按下时解析好的 CheckableAdapter
    private static float lastX, lastY, curX, curY;
    private static int firstPos = -1, lastPos = -1, touchingPos = -1;
    private static boolean firstChecked;
    private static boolean userWantToScroll, xMode, yMode, fakeCancelSent, sendingCancel;
    // 长按
    private static float downX, downY;
    private static int touchSlop;
    private static long longPressAt;                 // 按下时刻 + 长按时长（uptimeMillis，和事件时间同一时钟）
    private static boolean longPressPending;
    private static Runnable longPressRunnable;
    private static boolean firstPickPending;          // 长按已成立，等列表排好版再勾选长按的那张
    private static final int MAX_LAYOUT_WAIT_FRAMES = 30;
    // 自动滚动
    private static final int[] rvLoc = new int[2];
    private static final Rect visible = new Rect();
    private static int spotHeight, topSpotTo, bottomSpotFrom, screenHeight;
    private static boolean inTopSpot, inBottomSpot;
    private static int scrollDy;
    private static long lastScrollFrame;
    private static float scrollRemainder;
    private static Runnable scrollRunnable;

    private GallerySwipeHook() {
    }

    /** 手指正按在选图界面的照片上（刷新列表要等松手后再做，免得照片位置在手势中途变化）。 */
    static boolean gestureActive() {
        return rvRef != null;
    }

    static void setup(ClassLoader cl) {
        try {
            checkableAdapterCls = XposedHelpers.findClass("com.miui.gallery.adapter.CheckableAdapter", cl);
            getCheckableView = checkableAdapterCls.getMethod("getCheckableView", View.class);
            rvCls = XposedHelpers.findClass(RV, cl);
            findChildViewUnder = rvCls.getMethod("findChildViewUnder", float.class, float.class);
            getChildAdapterPosition = rvCls.getMethod("getChildAdapterPosition", View.class);
            getAdapter = rvCls.getMethod("getAdapter");
        } catch (Throwable t) {
            Hook.log("swipe setup: " + t);
            return;
        }
        try {
            springBackCls = XposedHelpers.findClass("miuix.springback.view.SpringBackLayout", cl);
            springBackDisallow = springBackCls.getMethod("internalRequestDisallowInterceptTouchEvent", boolean.class);
        } catch (Throwable t) {
            springBackCls = null;
        }
        // RecyclerView 没有重写 dispatchTouchEvent，挂的是 ViewGroup 的，只处理列表本身
        XposedHelpers.findAndHookMethod(ViewGroup.class, "dispatchTouchEvent", MotionEvent.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam p) {
                if (!rvCls.isInstance(p.thisObject)) return;
                try {
                    if (onTouch((ViewGroup) p.thisObject, (MotionEvent) p.args[0])) p.setResult(true);
                } catch (Throwable t) {
                    Hook.log("swipe: " + android.util.Log.getStackTraceString(t));
                    reset();
                }
            }
        });
    }

    // ------------------------------------------------------------ 手势（对应 Scroller2PickHelper.onTouch）

    /** 返回 true 表示这次事件被滑动多选接管，列表和照片都不再收到。 */
    private static boolean onTouch(ViewGroup rv, MotionEvent e) throws Exception {
        if (sendingCancel) return false;      // 自己发的取消事件，照常交给列表
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            reset();
            if (!Prefs.on(Prefs.GALLERY_SWIPE_SELECT) || !inPicker(rv)) return false;
            Object adapter = findCheckableAdapter(rv);
            if (adapter == null) return false;
            checkableAdapter = adapter;
            View child = childUnder(rv, e.getX(), e.getY());
            if (child == null || checkBox(child) == null) {
                checkableAdapter = null;
                return false;
            }
            rvRef = new WeakReference<>(rv);
            lastX = downX = e.getX();
            lastY = downY = e.getY();
            firstPos = lastPos = position(rv, child);
            firstChecked = isChecked(child);
            resetVisibleRectAndHotSpot(rv);
            scheduleLongPress(rv, e);
            // 从照片上开始的手势，不让外层的“照片/影集”标签页把横滑当翻页（相册主界面多选时也禁止翻页）
            for (ViewParent q = rv.getParent(); q != null; q = q.getParent()) {
                String n = q.getClass().getName();
                if (n.endsWith(".ViewPager") || n.endsWith(".ViewPager2")) q.requestDisallowInterceptTouchEvent(true);
            }
            return false;
        }
        if (rvRef == null || rvRef.get() != rv) return false;
        if (a == MotionEvent.ACTION_MOVE) {
            if (longPressPending) checkLongPress(rv, e);
            if (onTouchMove(rv, e)) {
                cancelLongPress(rv);
                takeOver(rv, e);
            }
            return fakeCancelSent;
        }
        if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            // 按够了时长才松手、但长按回调因为卡顿还没来得及执行：照样算长按
            if (a == MotionEvent.ACTION_UP && longPressPending) checkLongPress(rv, e);
            boolean consumed = fakeCancelSent;
            reset();
            return consumed;
        }
        return fakeCancelSent;
    }

    /** 接管这次手势：外层别拦截；和相册一样给列表发一个取消，照片的按下状态、列表滚动都结束。 */
    private static void takeOver(ViewGroup rv, MotionEvent e) {
        disallowParents(rv);
        if (fakeCancelSent) return;
        long now = SystemClock.uptimeMillis();
        MotionEvent cancel = e != null ? MotionEvent.obtain(e)
                : MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, curX, curY, 0);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        fakeCancelSent = true;
        sendingCancel = true;
        try {
            rv.dispatchTouchEvent(cancel);
        } finally {
            sendingCancel = false;
        }
        cancel.recycle();
    }

    // ------------------------------------------------------------ 长按

    private static void scheduleLongPress(ViewGroup rv, MotionEvent e) {
        touchSlop = ViewConfiguration.get(rv.getContext()).getScaledTouchSlop();
        longPressAt = e.getDownTime() + ViewConfiguration.getLongPressTimeout();
        longPressPending = true;
        // 到点后再等到下一帧的动画阶段才确认：这一帧里成批送来的移动事件（输入阶段）先处理完，
        // 手指其实早就动了的话会先被取消掉
        longPressRunnable = () -> rv.postOnAnimation(() -> {
            if (longPressPending && rvRef != null && rvRef.get() == rv) commitLongPress(rv);
        });
        Handler h = rv.getHandler();
        if (h == null || !h.postAtTime(longPressRunnable, longPressAt)) {
            rv.postDelayed(longPressRunnable, Math.max(0, longPressAt - SystemClock.uptimeMillis()));
        }
    }

    /** 按事件里每个采样点的发生时间判断：长按时长之内挪出 touchSlop 就取消，按满时长还没挪开就是长按。 */
    private static void checkLongPress(ViewGroup rv, MotionEvent e) {
        int n = e.getHistorySize();
        for (int i = 0; i <= n; i++) {
            long t = i < n ? e.getHistoricalEventTime(i) : e.getEventTime();
            float x = i < n ? e.getHistoricalX(i) : e.getX();
            float y = i < n ? e.getHistoricalY(i) : e.getY();
            if (t >= longPressAt) {
                commitLongPress(rv);
                return;
            }
            if (Math.hypot(x - downX, y - downY) > touchSlop) {
                cancelLongPress(rv);
                return;
            }
        }
    }

    /**
     * 长按成立：对应相册 mEnterActionModeListener（长按进入多选时震动）+ setLongPressPosition（打开竖向滑选）
     * + performPickLongTouchPosition（勾选长按的这一张）。
     * 时间一到就接管手势（之后拖动不会滚动列表）；勾选那一张要等列表排好版——列表数据刚更新时，
     * 重新排版之前查不到照片位置，手机卡时这种情况更常见。
     */
    private static void commitLongPress(ViewGroup rv) {
        cancelLongPress(rv);
        if (xMode || userWantToScroll || firstPos == -1) return;
        curX = lastX;
        curY = lastY;
        yMode = true;
        takeOver(rv, null);
        rv.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        firstPickPending = true;
        pickLongPressed(rv, 0);
    }

    private static void pickLongPressed(ViewGroup rv, int frames) {
        if (!firstPickPending || rvRef == null || rvRef.get() != rv) return;
        View c = childUnder(rv, downX, downY);
        int pos = c == null ? -1 : position(rv, c);
        if (pos == -1 || checkBox(c) == null) {
            if (frames < MAX_LAYOUT_WAIT_FRAMES) rv.postOnAnimation(() -> pickLongPressed(rv, frames + 1));
            else firstPickPending = false;
            return;
        }
        firstPickPending = false;
        firstPos = pos;
        firstChecked = isChecked(c);
        lastPos = firstPos;
        touchingPos = firstPos;
        pickOrNotPickItems(rv);
        // 等待期间手指可能已经拖到别的照片上了
        touchAt(rv, curX, curY);
    }

    private static void cancelLongPress(ViewGroup rv) {
        longPressPending = false;
        if (longPressRunnable != null) {
            rv.removeCallbacks(longPressRunnable);
            Handler h = rv.getHandler();
            if (h != null) h.removeCallbacks(longPressRunnable);
        }
        longPressRunnable = null;
    }

    // ------------------------------------------------------------ 移动（对应 Scroller2PickHelper.onTouchMove）

    private static boolean onTouchMove(ViewGroup rv, MotionEvent e) {
        curX = e.getX();
        curY = e.getY();
        float dx = Math.abs(curX - lastX), dy = Math.abs(curY - lastY);
        if (userWantToScroll || firstPos == -1 || dx < dy * X_OVER_Y || (!xMode && dx <= MOVE_THRESHOLD)) {
            if (dy > MOVE_THRESHOLD && !yMode) userWantToScroll = true;
            if (firstPos != -1 && yMode) {
                processAutoScroll(rv);
                if (!inTopSpot && !inBottomSpot) touchAt(rv, curX, curY);
            }
        } else {
            if (yMode) processAutoScroll(rv);
            if (!inTopSpot && !inBottomSpot) {
                View c = childUnder(rv, curX, curY);
                int pos = c == null ? -1 : position(rv, c);
                if (pos != -1) {
                    xMode = true;
                    yMode = true;
                    touchingPos = pos;
                    if (pos != lastPos) {
                        pickOrNotPickItems(rv);
                        lastPos = touchingPos;
                    }
                }
            }
        }
        lastX = curX;
        lastY = curY;
        return xMode || yMode;
    }

    private static void touchAt(ViewGroup rv, float x, float y) {
        if (firstPickPending) return;
        View c = childUnder(rv, x, y);
        if (c == null) return;
        int pos = position(rv, c);
        if (pos == -1) return;
        touchingPos = pos;
        if (pos != lastPos) {
            pickOrNotPickItems(rv);
            lastPos = touchingPos;
        }
    }

    /**
     * 对应 Scroller2PickHelper.pickOrNotPickItems：起点到当前位置之间，和起点原状态相同的都改成相反状态；
     * 上次范围比这次大出来的部分取消勾选。
     */
    private static void pickOrNotPickItems(ViewGroup rv) {
        if (firstPos == -1) return;
        int lo = Math.max(0, Math.min(firstPos, touchingPos));
        int hi = Math.max(firstPos, touchingPos);
        for (int i = 0; i < rv.getChildCount(); i++) {
            View c = rv.getChildAt(i);
            int p = position(rv, c);
            if (p < 0) continue;
            View box = checkBox(c);
            if (box == null) continue;
            boolean cur = ((Checkable) box).isChecked();
            if (p >= lo && p <= hi) {
                if (cur == firstChecked) box.performClick();
            } else if ((lastPos < lo && p >= Math.max(0, lastPos) && p < lo)
                    || (lastPos > hi && p > hi && p <= lastPos)) {
                if (cur) box.performClick();
            }
        }
    }

    // ------------------------------------------------------------ 自动滚动（对应 processAutoScroll / viewByOffset）

    private static void resetVisibleRectAndHotSpot(ViewGroup rv) {
        screenHeight = rv.getResources().getDisplayMetrics().heightPixels;
        rv.getLocationInWindow(rvLoc);
        rv.getLocalVisibleRect(visible);
        spotHeight = Math.max(1, (int) (visible.height() * SPOT_RATIO));
        topSpotTo = visible.top + rvLoc[1] + spotHeight;
        bottomSpotFrom = (rvLoc[1] + visible.bottom) - spotHeight;
        inTopSpot = false;
        inBottomSpot = false;
    }

    private static void processAutoScroll(ViewGroup rv) {
        int y = (int) (curY + rvLoc[1]);
        if (y >= 0 && y <= topSpotTo) {
            int edge = rvLoc[1] + visible.top;
            float factor = y <= edge ? 1f : 1f - ((y - edge) / (float) spotHeight);
            scrollDy = (int) (MAX_SCROLL_DY * factor * -1f);
            inTopSpot = true;
            inBottomSpot = false;
            startScroll(rv);
            return;
        }
        if (y < bottomSpotFrom || y > Math.max(screenHeight, rvLoc[1] + visible.bottom)) {
            inTopSpot = false;
            inBottomSpot = false;
            stopScroll(rv);
            return;
        }
        int edge = rvLoc[1] + visible.bottom;
        float factor = y >= edge ? 1f : 1f - ((edge - y) / (float) spotHeight);
        scrollDy = (int) (MAX_SCROLL_DY * factor);
        inBottomSpot = true;
        inTopSpot = false;
        startScroll(rv);
    }

    private static void startScroll(ViewGroup rv) {
        if (scrollRunnable != null) return;
        lastScrollFrame = SystemClock.uptimeMillis();
        scrollRemainder = 0f;
        scrollRunnable = new Runnable() {
            @Override
            public void run() {
                ViewGroup r = rvRef == null ? null : rvRef.get();
                if (r != rv || scrollRunnable != this) return;
                // 按实际经过的时间算这一帧滚多少，掉帧时速度不变
                long now = SystemClock.uptimeMillis();
                float frames = Math.min(MAX_FRAMES_PER_STEP, Math.max(0f, (now - lastScrollFrame) / FRAME_MS));
                lastScrollFrame = now;
                int perFrame = scrollDy > 0 ? Math.min(scrollDy, MAX_SCROLL_DY) : Math.max(scrollDy, -MAX_SCROLL_DY);
                float want = perFrame * frames + scrollRemainder;
                int dy = (int) want;
                scrollRemainder = want - dy;
                if (dy != 0) rv.scrollBy(0, dy);
                touchAt(rv, curX, Math.max(0, Math.min(curY, rv.getHeight() - 1)));
                rv.postOnAnimation(this);
            }
        };
        rv.postOnAnimation(scrollRunnable);
    }

    private static void stopScroll(ViewGroup rv) {
        if (scrollRunnable != null) rv.removeCallbacks(scrollRunnable);
        scrollRunnable = null;
    }

    private static void reset() {
        ViewGroup rv = rvRef == null ? null : rvRef.get();
        if (rv != null) {
            stopScroll(rv);
            cancelLongPress(rv);
        }
        scrollRunnable = null;
        longPressRunnable = null;
        longPressPending = false;
        firstPickPending = false;
        rvRef = null;
        checkableAdapter = null;
        firstPos = lastPos = touchingPos = -1;
        userWantToScroll = xMode = yMode = fakeCancelSent = false;
        inTopSpot = inBottomSpot = false;
    }

    // ------------------------------------------------------------ 工具

    /**
     * 对应相册 ViewUtils.requestParentDisallowInterceptTouchEvent：miuix 的 SpringBackLayout 开着回弹时
     * 会吞掉普通的 requestDisallowInterceptTouchEvent，要调它的 internalRequestDisallowInterceptTouchEvent，
     * 否则滑选时整个界面会被一起下拉/回弹。
     */
    private static void disallowParents(ViewGroup rv) {
        for (ViewParent q = rv.getParent(); q != null; q = q.getParent()) {
            if (springBackCls != null && springBackCls.isInstance(q)) {
                try {
                    springBackDisallow.invoke(q, true);
                } catch (Throwable ignored) {
                }
            } else {
                q.requestDisallowInterceptTouchEvent(true);
            }
        }
    }

    private static boolean inPicker(View v) {
        Context c = v.getContext();
        while (c instanceof ContextWrapper && !(c instanceof Activity)) c = ((ContextWrapper) c).getBaseContext();
        return c instanceof Activity && c.getClass().getName().startsWith(PICKER_PREFIX);
    }

    private static View childUnder(ViewGroup rv, float x, float y) {
        try {
            return (View) findChildViewUnder.invoke(rv, x, y);
        } catch (Throwable t) {
            return null;
        }
    }

    private static int position(ViewGroup rv, View child) {
        try {
            return (Integer) getChildAdapterPosition.invoke(rv, child);
        } catch (Throwable t) {
            return -1;
        }
    }

    /** 列表的 adapter 可能被包了几层，一直拆到 CheckableAdapter；按下时找一次。 */
    private static Object findCheckableAdapter(ViewGroup rv) throws Exception {
        Object adapter = getAdapter.invoke(rv);
        for (int i = 0; i < 4 && adapter != null; i++) {
            if (checkableAdapterCls.isInstance(adapter)) return adapter;
            adapter = unwrap(adapter);
        }
        return null;
    }

    /** 只在按下时调用（每次手势一次），方法可能定义在父类里，用 callMethod 沿继承链找。 */
    private static Object unwrap(Object adapter) {
        for (String m : new String[]{"getBaseAdapter", "getWrappedAdapter"}) {
            try {
                return XposedHelpers.callMethod(adapter, m);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /** 照片右上角的勾选框；不是照片、或当前不是多选（勾选框不显示）时返回 null。 */
    private static View checkBox(View item) {
        Object adapter = checkableAdapter;
        if (adapter == null) return null;
        try {
            View box = (View) getCheckableView.invoke(adapter, item);
            return box instanceof Checkable && box.isShown() && box.hasOnClickListeners() ? box : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean isChecked(View item) {
        View box = checkBox(item);
        return box != null && ((Checkable) box).isChecked();
    }
}
