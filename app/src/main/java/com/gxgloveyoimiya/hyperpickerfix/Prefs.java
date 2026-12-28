package com.gxgloveyoimiya.hyperpickerfix;

import de.robv.android.xposed.XSharedPreferences;

/**
 * 模块设置。界面用 MODE_WORLD_READABLE 写，被挂钩的进程里用 XSharedPreferences 读。
 * 读之前检查文件是否变化，变了就重新加载，所以开关改完即时生效。
 * 所有开关默认关闭。
 */
final class Prefs {
    static final String PKG = "com.gxgloveyoimiya.hyperpickerfix";
    static final String FILE = "settings";

    /** “安全访问”照片选择器（选图片/视频时）改为打开小米相册完整的选图界面 */
    static final String GALLERY_PICKER = "gallery_picker";
    /** 改用小米相册选图时，在界面里显示拍照入口（只在单选图片时有效，相册自身的限制） */
    static final String GALLERY_CAMERA = "gallery_camera";
    /** “拍照 / 录像 / 照片和视频”这类选择框里加上小米相册 */
    static final String CHOOSER_GALLERY = "chooser_gallery";
    /** 应用申请相册权限、在权限框里选“选择部分”时，也用小米相册选择要授权的照片 */
    static final String PERMISSION_GALLERY = "permission_gallery";
    /** 小米相册选图界面里，在照片上横向滑动可连续勾选多张（相册主界面的手势，选图界面原本没有） */
    static final String GALLERY_SWIPE_SELECT = "gallery_swipe_select";

    private static XSharedPreferences xsp;
    private static long lastCheck;

    private Prefs() {
    }

    private static synchronized XSharedPreferences get() {
        if (xsp == null) xsp = new XSharedPreferences(PKG, FILE);
        long now = android.os.SystemClock.uptimeMillis();
        if (now - lastCheck > 500) {          // 最多半秒检查一次文件变化
            lastCheck = now;
            if (xsp.hasFileChanged()) xsp.reload();
        }
        return xsp;
    }

    static boolean on(String key) {
        try {
            return get().getBoolean(key, false);
        } catch (Throwable t) {
            return false;
        }
    }
}
