package com.gxgloveyoimiya.hyperpickerfix;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import java.util.Locale;

/**
 * 把“选图片/视频”的请求翻译成小米相册选图界面（PickGalleryActivity）能理解的请求。
 *
 * 小米相册选图界面的约定（相册 4.3.1.18 反编译确认）：
 *   - 接受 GET_CONTENT，类型 image/* 只显示图片，video/* 只显示视频，其他类型图片视频都显示；
 *   - 多选：pick-upper-bound（上限）或标准的 EXTRA_ALLOW_MULTIPLE；
 *   - extra_pick_show_camera_entry=true 时显示拍照入口（仅单选图片）；
 *   - 结果：单选放 data，多选放 ClipData，都带读取授权，和系统照片选择器的返回格式兼容。
 */
final class GalleryRoute {
    static final String GALLERY_PKG = "com.miui.gallery";
    static final String GALLERY_PICKER = "com.miui.gallery.picker.PickGalleryActivity";
    static final ComponentName GALLERY = new ComponentName(GALLERY_PKG, GALLERY_PICKER);

    static final String ACTION_PICK_IMAGES = "android.provider.action.PICK_IMAGES";
    static final String EXTRA_PICK_IMAGES_MAX = "android.provider.extra.PICK_IMAGES_MAX";

    static final int KIND_NONE = 0;
    static final int KIND_IMAGE = 1;
    static final int KIND_VIDEO = 2;
    static final int KIND_BOTH = 3;

    private GalleryRoute() {
    }

    /** 请求里允许的类型列表：优先 EXTRA_MIME_TYPES，其次 setType 的类型 */
    static String[] mimes(Intent src) {
        String[] extra = null;
        try {
            extra = src.getStringArrayExtra(Intent.EXTRA_MIME_TYPES);
        } catch (Throwable ignored) {
        }
        if (extra != null && extra.length > 0) return extra;
        String type = src.getType();
        return type == null ? new String[0] : new String[]{type};
    }

    /**
     * 只含图片/视频时返回对应种类；含任何别的类型（*&#47;*、application/pdf 等）返回 KIND_NONE。
     * anyMeansBoth：PICK_IMAGES 这种本来就只选媒体的请求，没写类型或写 *&#47;* 都当作“图片和视频”。
     */
    static int mediaKind(String[] mimes, boolean anyMeansBoth) {
        boolean img = false, vid = false;
        for (String raw : mimes) {
            if (raw == null) continue;
            String m = raw.trim().toLowerCase(Locale.ROOT);
            if (m.isEmpty()) continue;
            if (m.startsWith("image/")) img = true;
            else if (m.startsWith("video/")) vid = true;
            else if (anyMeansBoth && (m.equals("*/*") || m.equals("*"))) {
                img = true;
                vid = true;
            } else return KIND_NONE;
        }
        if (!img && !vid) return anyMeansBoth ? KIND_BOTH : KIND_NONE;
        return img && vid ? KIND_BOTH : img ? KIND_IMAGE : KIND_VIDEO;
    }

    /** 请求是否可能要图片或视频（含 *&#47;* 这种什么都要的） */
    static boolean acceptsMedia(String[] mimes) {
        if (mimes.length == 0) return true;
        for (String raw : mimes) {
            if (raw == null) continue;
            String m = raw.trim().toLowerCase(Locale.ROOT);
            if (m.equals("*/*") || m.equals("*") || m.startsWith("image/") || m.startsWith("video/")) return true;
        }
        return false;
    }

    /**
     * 照片选择器收到的请求 → 小米相册选图请求。不是“只选图片/视频”的请求返回 null（交还系统原来的处理）。
     */
    static Intent forPicker(Intent src) {
        if (src == null) return null;
        String action = src.getAction();
        boolean pickImages = ACTION_PICK_IMAGES.equals(action);
        if (!pickImages && !Intent.ACTION_GET_CONTENT.equals(action)) return null;
        int kind = mediaKind(mimes(src), pickImages);
        if (kind == KIND_NONE) return null;

        Intent out = galleryIntent(kind);
        if (pickImages) {
            int max = src.getIntExtra(EXTRA_PICK_IMAGES_MAX, 1);
            if (max > 1) out.putExtra("pick-upper-bound", max);
        } else if (src.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)) {
            out.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }
        if (Prefs.on(Prefs.GALLERY_CAMERA)) out.putExtra("extra_pick_show_camera_entry", true);
        return out;
    }

    /** 打开小米相册选图界面的基础请求：按种类只显示图片、只显示视频，或都显示 */
    static Intent galleryIntent(int kind) {
        Intent out = new Intent(Intent.ACTION_GET_CONTENT);
        out.addCategory(Intent.CATEGORY_OPENABLE);
        out.setComponent(GALLERY);
        out.setType(kind == KIND_IMAGE ? "image/*" : kind == KIND_VIDEO ? "video/*" : "*/*");
        return out;
    }

    /** 手机上装着且能打开小米相册选图界面 */
    static boolean available(Context ctx, Intent galleryIntent) {
        try {
            return galleryIntent.resolveActivityInfo(ctx.getPackageManager(), 0) != null;
        } catch (Throwable t) {
            return false;
        }
    }
}
