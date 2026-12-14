package com.gxgloveyoimiya.hyperpickerfix;

import android.app.Activity;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.provider.MediaStore;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 进程 com.android.providers.media.module（系统媒体库）。
 *
 * 应用申请相册权限时在权限框里选“选择部分”，系统会用 USER_SELECT_IMAGES_FOR_APP 打开
 * 媒体库里的旧版选图界面 PhotoPickerActivity（不是 HyperOS 的照片选择器），它同样只显示部分系统相册。
 *
 * 本模块在这里改为打开小米相册完整的选图界面（多选），拿到结果后由媒体库自己写入授权：
 *   1. 相册返回 content://com.miui.gallery.open/raw/<文件绝对路径>（或 content://media/...）；
 *   2. 在媒体库里按路径查出文件编号；
 *   3. 拼成授权只认的地址 content://media/picker/<用户>/com.android.providers.media.photopicker/media/<编号>；
 *   4. 调用系统原本的 MediaStore.grantMediaReadForPackage(uid, 地址列表)，再把结果交回权限页。
 *
 * 只追加授权，不撤销以前授权过的照片（小米相册没法显示“已授权”的预选状态）。
 */
final class PermissionPickHook {
    static final String PKG = "com.android.providers.media.module";
    /** 选图界面单独跑在这个子进程；主进程负责 /sdcard 读写，不挂钩也不能重启 */
    static final String PROCESS = PKG + ":PhotoPicker";
    private static final String CLS = "com.android.providers.media.photopicker.PhotoPickerActivity";
    private static final String ACTION_USER_SELECT = "android.provider.action.USER_SELECT_IMAGES_FOR_APP";
    private static final String KEY = "hyperpickerfix_perm_gallery";
    private static final int REQ = 0x6A11;

    private PermissionPickHook() {
    }

    static void setup(ClassLoader cl) {
        final Class<?> c = XposedHelpers.findClass(CLS, cl);

        // onCreate 一开头会问“要不要把请求转走”：是的话只调 super.onCreate 就返回，不建界面
        XposedHelpers.findAndHookMethod(c, "rerouteGetContentRequestIfRequired", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam p) {
                Activity a = (Activity) p.thisObject;
                Intent g = galleryIntentFor(a);
                if (g == null) return;
                // 原本 onCreate 里先套主题再建界面；跳过后也得套上，否则 AppCompat 在 onPostCreate 崩溃。
                // 找不到主题就不接管，交回系统原来的界面
                int theme = a.getResources().getIdentifier("PickerMaterialTheme", "style", a.getPackageName());
                if (theme == 0) {
                    XposedBridge.log(Hook.TAG + ": 找不到 PickerMaterialTheme，不接管授权选图");
                    return;
                }
                a.getTheme().applyStyle(theme, false);
                XposedHelpers.setAdditionalInstanceField(a, KEY, g);
                p.setResult(Boolean.TRUE);
            }
        });

        // super.onCreate 之后再打开相册（之前 Activity 还没初始化完，不能 startActivityForResult）
        XposedHelpers.findAndHookMethod(c, "onCreate", Bundle.class, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                Activity a = (Activity) p.thisObject;
                Object g = XposedHelpers.getAdditionalInstanceField(a, KEY);
                if (!(g instanceof Intent)) return;
                if (p.args[0] != null) return;   // 界面重建（如旋转）时相册已经开着，不再开
                try {
                    a.startActivityForResult((Intent) g, REQ);
                    Hook.log("permission pick: gallery opened");
                } catch (Throwable t) {
                    XposedBridge.log(Hook.TAG + ": 打开小米相册失败");
                    XposedBridge.log(t);
                    a.setResult(Activity.RESULT_CANCELED);
                    a.finish();
                }
            }
        });

        // 接管后界面没有初始化，这些方法会访问空字段而崩溃；对接管的界面直接跳过
        //   onPostResume 里延后执行的 lambda、onSaveInstanceState（相册盖住时调用）、菜单
        XC_MethodHook skip = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam p) {
                if (!(XposedHelpers.getAdditionalInstanceField(p.thisObject, KEY) instanceof Intent)) return;
                Class<?> r = ((Method) p.method).getReturnType();
                p.setResult(r == boolean.class ? Boolean.FALSE : null);
            }
        };
        for (Method dm : c.getDeclaredMethods()) {
            String n = dm.getName();
            // lambda 的编号由编译器决定，按前缀匹配
            if (n.startsWith("lambda$onPostResume$") || n.equals("onSaveInstanceState")
                    || n.equals("onCreateOptionsMenu") || n.equals("onPrepareOptionsMenu")) {
                XposedBridge.hookMethod(dm, skip);
            }
        }

        // 相册返回：onActivityResult 声明在父类（androidx ComponentActivity / Activity），往上找到再挂
        Method m = findDeclared(c, "onActivityResult", int.class, int.class, Intent.class);
        if (m == null) throw new IllegalStateException("onActivityResult not found");
        XposedBridge.hookMethod(m, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam p) {
                if (!c.isInstance(p.thisObject) || (int) p.args[0] != REQ) return;
                p.setResult(null);
                onGalleryResult((Activity) p.thisObject, (int) p.args[1], (Intent) p.args[2]);
            }
        });
    }

    /** 是“选择部分”的授权请求、开关已开、相册可用时，返回打开相册多选的请求 */
    private static Intent galleryIntentFor(Activity a) {
        Intent src = a.getIntent();
        if (src == null || !ACTION_USER_SELECT.equals(src.getAction())) return null;
        if (!Prefs.on(Prefs.PERMISSION_GALLERY)) {
            Hook.log("permission pick: switch off");
            return null;
        }
        int kind = GalleryRoute.mediaKind(GalleryRoute.mimes(src), true);
        if (kind == GalleryRoute.KIND_NONE) {
            Hook.log("permission pick: kind none " + src);
            return null;
        }
        Intent g = GalleryRoute.galleryIntent(kind);
        g.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        if (GalleryRoute.available(a, g)) return g;
        Hook.log("permission pick: gallery unavailable");
        return null;
    }

    private static void onGalleryResult(final Activity a, int resultCode, Intent data) {
        Hook.log("permission pick: result=" + resultCode + " data=" + data);
        if (resultCode != Activity.RESULT_OK || data == null) {
            a.setResult(Activity.RESULT_CANCELED);
            a.finish();
            return;
        }
        final List<Uri> picked = resultUris(data);
        final int uid = a.getIntent().getIntExtra(Intent.EXTRA_UID, -1);
        // 查库、写授权都是磁盘操作，放到后台线程
        new Thread(() -> {
            boolean ok = false;
            try {
                List<Uri> grants = toGrantUris(a, picked);
                if (uid >= 0 && !grants.isEmpty()) {
                    grant(a.getApplicationContext(), uid, grants);
                    ok = true;
                }
                Hook.log("permission pick: picked=" + picked.size() + " granted=" + grants + " uid=" + uid);
            } catch (Throwable t) {
                XposedBridge.log(Hook.TAG + ": 写入照片授权失败");
                XposedBridge.log(t);
            }
            final boolean done = ok;
            a.runOnUiThread(() -> {
                a.setResult(done ? Activity.RESULT_OK : Activity.RESULT_CANCELED);
                a.finish();
            });
        }, "HyperPickerFix-grant").start();
    }

    /** 单选在 data，多选在 ClipData */
    private static List<Uri> resultUris(Intent data) {
        Set<Uri> out = new LinkedHashSet<>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri u = clip.getItemAt(i).getUri();
                if (u != null) out.add(u);
            }
        }
        if (data.getData() != null) out.add(data.getData());
        return new ArrayList<>(out);
    }

    /** 相册返回的地址 → 授权用的 picker 地址；查不到的（如私密相册解密出的临时文件）跳过 */
    private static List<Uri> toGrantUris(Context ctx, List<Uri> picked) {
        ContentResolver cr = ctx.getContentResolver();
        int user = Process.myUid() / 100000;
        List<Uri> out = new ArrayList<>();
        for (Uri u : picked) {
            long id = -1;
            if ("media".equals(u.getAuthority())) {
                try {
                    id = Long.parseLong(u.getLastPathSegment());
                } catch (Throwable ignored) {
                }
            } else {
                String path = pathOf(u);
                if (path != null) id = idForPath(cr, path);
            }
            if (id < 0) {
                Hook.log("permission pick: skip " + u);
                continue;
            }
            out.add(Uri.parse("content://media/picker/" + user
                    + "/com.android.providers.media.photopicker/media/" + id));
        }
        return out;
    }

    /** content://com.miui.gallery.open/raw/<路径> → 绝对路径 */
    private static String pathOf(Uri u) {
        List<String> seg = u.getPathSegments();
        if (seg.size() < 2 || !"raw".equals(seg.get(0))) return null;
        String p = u.getPath();               // 已解码，形如 /raw//storage/emulated/0/DCIM/...
        if (p == null) return null;
        p = p.substring(p.indexOf("raw") + 3);
        while (p.startsWith("//")) p = p.substring(1);
        return p.startsWith("/") ? p : "/" + p;
    }

    private static long idForPath(ContentResolver cr, String path) {
        Uri files = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL);
        try (Cursor c = cr.query(files, new String[]{MediaStore.MediaColumns._ID},
                MediaStore.MediaColumns.DATA + "=?", new String[]{path}, null)) {
            if (c != null && c.moveToFirst()) return c.getLong(0);
        } catch (Throwable t) {
            XposedBridge.log(Hook.TAG + ": 查询文件编号失败 " + path);
            XposedBridge.log(t);
        }
        return -1;
    }

    /** 系统原本的写法：MediaStore.grantMediaReadForPackage（隐藏接口，用反射调） */
    private static void grant(Context ctx, int uid, List<Uri> uris) throws Exception {
        Method g = MediaStore.class.getMethod("grantMediaReadForPackage", Context.class, int.class, List.class);
        g.invoke(null, ctx, uid, uris);
    }

    private static Method findDeclared(Class<?> c, String name, Class<?>... types) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try {
                return k.getDeclaredMethod(name, types);
            } catch (NoSuchMethodException ignored) {
            }
        }
        return null;
    }
}
