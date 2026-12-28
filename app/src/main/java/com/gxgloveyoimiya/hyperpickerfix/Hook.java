package com.gxgloveyoimiya.hyperpickerfix;

import android.util.Log;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 入口。作用域：
 *   com.android.photopicker   —— “安全访问”照片选择器 → 小米相册完整选图界面
 *   com.android.intentresolver —— 系统选择框里加上小米相册
 *   com.android.providers.media.module —— 权限框“选择部分”的选图界面 → 小米相册
 *   com.miui.gallery —— 小米相册选图界面的滑动多选、打开后立即显示新照片
 */
public class Hook implements IXposedHookLoadPackage {
    static final String TAG = "HyperPickerFix";
    static final boolean DEBUG = false;

    static void log(String s) {
        if (DEBUG) Log.i(TAG, s);
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (PhotoPickerHook.PKG.equals(lp.packageName)) {
            setup(lp, "照片选择器", () -> PhotoPickerHook.setup(lp.classLoader));
        } else if (PermissionPickHook.PKG.equals(lp.packageName)
                && PermissionPickHook.PROCESS.equals(lp.processName)) {
            setup(lp, "媒体库", () -> PermissionPickHook.setup(lp.classLoader));
        } else if (ChooserHook.PKG.equals(lp.packageName)) {
            setup(lp, "选择框", () -> ChooserHook.setup(lp.classLoader));
        } else if (GallerySwipeHook.PKG.equals(lp.packageName) && GallerySwipeHook.PKG.equals(lp.processName)) {
            setup(lp, "小米相册", () -> GallerySwipeHook.setup(lp.classLoader));
            setup(lp, "小米相册刷新", () -> GalleryRefreshHook.setup(lp.classLoader));
        }
    }

    /** 挂钩失败只记日志，不影响被挂钩的应用 */
    private static void setup(XC_LoadPackage.LoadPackageParam lp, String what, Runnable r) {
        try {
            r.run();
            log("hooked " + lp.processName);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": " + what + "挂钩失败");
            XposedBridge.log(t);
        }
    }
}
