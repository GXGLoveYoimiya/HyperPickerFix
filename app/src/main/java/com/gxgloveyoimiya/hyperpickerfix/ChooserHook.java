package com.gxgloveyoimiya.hyperpickerfix;

import android.content.ComponentName;
import android.content.Intent;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import java.util.ArrayList;
import java.util.List;

/**
 * 进程 com.android.intentresolver（系统的选择框，网页上传文件时的“拍照 / 录像 / 照片和视频”就是它）。
 *
 * 选择框列出能处理“选文件”（GET_CONTENT）的程序后，ResolverListController.filterLowPriority
 * 只保留优先级最高的一档：“照片和视频”（HyperOS 照片选择器）优先级 1000，小米相册是 0，于是被删掉。
 * 本模块在过滤后把小米相册的选图界面加回来，它就作为普通选项出现在选择框里。
 * （另一条路“额外选项” EXTRA_INITIAL_INTENTS 最多只收 2 个，Chrome 已用满“拍照”“录像”，所以不走那条。）
 */
final class ChooserHook {
    static final String PKG = "com.android.intentresolver";
    private static final String CTL = "com.android.intentresolver.ResolverListController";
    private static final String KEEP = "hyperpickerfix_keep";

    private ChooserHook() {
    }

    static void setup(ClassLoader cl) {
        Class<?> c = XposedHelpers.findClass(CTL, cl);
        XposedHelpers.findAndHookMethod(c, "filterLowPriority", List.class, boolean.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam p) {
                if (!Prefs.on(Prefs.CHOOSER_GALLERY)) return;
                Intent target;
                try {
                    target = (Intent) XposedHelpers.getObjectField(p.thisObject, "mTargetIntent");
                } catch (Throwable t) {
                    return;
                }
                if (!wantGallery(target)) return;
                List<?> list = (List<?>) p.args[0];
                if (list == null) return;
                ArrayList<Object> keep = new ArrayList<>();
                for (int i = 1; i < list.size(); i++) {   // 第 0 个是最高优先级，本来就不会被删
                    Object rci = list.get(i);
                    if (isGallery(rci)) keep.add(rci);
                }
                if (!keep.isEmpty()) p.setObjectExtra(KEEP, keep);
            }

            @Override
            @SuppressWarnings("unchecked")
            protected void afterHookedMethod(MethodHookParam p) {
                Object k = p.getObjectExtra(KEEP);
                if (!(k instanceof ArrayList)) return;
                List<Object> list = (List<Object>) p.args[0];
                for (Object rci : (ArrayList<Object>) k) {
                    if (!list.contains(rci)) list.add(rci);
                }
                Hook.log("chooser: gallery kept, size=" + list.size());
            }
        });
    }

    private static boolean isGallery(Object resolvedComponentInfo) {
        try {
            ComponentName n = (ComponentName) XposedHelpers.getObjectField(resolvedComponentInfo, "name");
            return n != null && GalleryRoute.GALLERY.equals(n);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 只在“选文件”且可能要图片/视频时加相册。
     * 只要图片/视频、并且已开启“照片选择器改用小米相册”时不加：
     * 那时“照片和视频”本身就会打开相册，再加一个就重复了。
     */
    static boolean wantGallery(Intent target) {
        if (target == null || !Intent.ACTION_GET_CONTENT.equals(target.getAction())) return false;
        String[] mimes = GalleryRoute.mimes(target);
        if (!GalleryRoute.acceptsMedia(mimes)) return false;
        boolean mediaOnly = GalleryRoute.mediaKind(mimes, false) != GalleryRoute.KIND_NONE;
        return !(mediaOnly && Prefs.on(Prefs.GALLERY_PICKER));
    }
}
