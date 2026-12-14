package com.gxgloveyoimiya.hyperpickerfix;

import android.app.Activity;
import android.content.Intent;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * 进程 com.android.photopicker（HyperOS 的“安全访问”照片选择器，HyperMainActivity）。
 *
 * 它自己就有一条“转交给别的程序”的路：onCreate 里 shouldRerouteGetContentRequest() 为真时
 * 调 referToDocumentsUi()，用 FORWARD_RESULT 把请求转给小米文件管理然后 finish。
 * 本模块借这条路：只选图片/视频的请求让 shouldReroute 返回真，并在 referToDocumentsUi 里
 * 改为转给小米相册的完整选图界面。结果由相册直接返回给原来的 App。
 *
 * 权限框“选择部分”（USER_SELECT_IMAGES_FOR_APP）不在这里处理，见 PermissionPickHook。
 */
final class PhotoPickerHook {
    static final String PKG = "com.android.photopicker";
    private static final String CLS = "com.android.photopicker.hyper.HyperMainActivity";
    private static final String KEY = "hyperpickerfix_gallery_intent";

    private PhotoPickerHook() {
    }

    static void setup(ClassLoader cl) {
        Class<?> c = XposedHelpers.findClass(CLS, cl);

        XposedHelpers.findAndHookMethod(c, "shouldRerouteGetContentRequest", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                Activity a = (Activity) p.thisObject;
                XposedHelpers.removeAdditionalInstanceField(a, KEY);
                if (!Prefs.on(Prefs.GALLERY_PICKER)) return;
                Intent g = GalleryRoute.forPicker(a.getIntent());
                if (g == null || !GalleryRoute.available(a, g)) return;
                XposedHelpers.setAdditionalInstanceField(a, KEY, g);
                p.setResult(Boolean.TRUE);
            }
        });

        XposedHelpers.findAndHookMethod(c, "referToDocumentsUi", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam p) {
                Activity a = (Activity) p.thisObject;
                Intent g = (Intent) XposedHelpers.removeAdditionalInstanceField(a, KEY);
                if (g == null) return;   // 不是我们的请求：照原样转给文件管理
                p.setResult(null);
                g.addFlags(Intent.FLAG_ACTIVITY_FORWARD_RESULT | Intent.FLAG_ACTIVITY_PREVIOUS_IS_TOP);
                try {
                    a.startActivity(g);
                    a.finish();
                    Hook.log("photopicker → gallery: " + g);
                } catch (Throwable t) {
                    // 打不开相册就留在原来的照片选择器（onCreate 后面会照常把界面建出来）
                    XposedBridge.log(Hook.TAG + ": 打开小米相册失败，保留原选择器");
                    XposedBridge.log(t);
                }
            }
        });
    }
}
