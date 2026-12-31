package io.github.inify.mediaeditorunlock;

import android.os.Build;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class HookEntry implements IXposedHookLoadPackage {
    private static final String TAG = "[MediaEditorUnlock] ";
    private static final String TARGET = "com.miui.mediaeditor";

    private static final Set<String> UNLOCK_WM_IDS = new HashSet<>(Arrays.asList(
            "2", "88", "89", "90", "91", "92", "104", "111", "9", "10", "11"
    ));

    private static final String[] WM_PREDICATES = {
            "am0.v", "am0.w", "am0.x", "am0.y", "am0.z",
            "am0.a0", "am0.b0", "am0.c0", "am0.d0"
    };

    private static final String[] ADJ_PREDICATES = {
            "ax.a2", "ax.b2", "ax.c2", "ax.d2", "ax.g2", "ax.h2",
            "ax.i2", "ax.j2", "ax.k2", "ax.l2", "ax.m2"
    };

    // Non-CN-region AI model entries only (excludes VIRTUALIZATION, AI_EMOTE_EDGE_CLOUD, IMAGE_EDGE_CLOUD_ACTION)
    private static final Set<String> AI_MODELS = new HashSet<>(Arrays.asList(
            "INOUTPAINT",
            "IMAGE_EDGE_CLOUD",
            "IMAGE_EDGE_CLOUD_ENHANCE",
            "ELIMINATE",
            "AUTO_ENHANCE",
            "MAGIC_MATTING",
            "IMAGE_BOKEH",
            "CHANGES_SKY",
            "AI_REMOVER",
            "MODULE_GLARE",
            "DEBLUR",
            "AIBEAUTIFY"
    ));

    private void replaceReturnTrue(ClassLoader cl, String clsName, String methodName, String label) {
        try {
            Class<?> cls = XposedHelpers.findClass(clsName, cl);
            Method m = cls.getDeclaredMethod(methodName);
            if (m.getReturnType() != boolean.class) {
                XposedBridge.log(TAG + "skip " + clsName + "." + methodName + " (ret=" + m.getReturnType() + ")");
                return;
            }
            XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(Boolean.TRUE));
            XposedBridge.log(TAG + "hooked " + clsName + "." + methodName + "() -> true (" + label + ")");
        } catch (Throwable t) {
            XposedBridge.log(TAG + clsName + "." + methodName + " hook failed: " + t);
        }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!TARGET.equals(lpparam.packageName)) return;
        ClassLoader cl = lpparam.classLoader;
        XposedBridge.log(TAG + "loaded in " + lpparam.processName + " device=" + Build.DEVICE);

        hookFilters(cl);
        hookWatermarks(cl);
        hookAdjustments(cl);
        hookAiGates(cl);
    }

    private void hookFilters(ClassLoader cl) {
        // 1. Unlock filter v2 dynamic palette (LutPaletteGenerator + ColorCardView): nt.a.d
        try {
            Class<?> ntA = XposedHelpers.findClass("nt.a", cl);
            Field fD = XposedHelpers.findField(ntA, "d");
            String[] orig = (String[]) fD.get(null);
            String dev = Build.DEVICE == null ? "" : Build.DEVICE;
            if (orig != null && !dev.isEmpty()) {
                boolean present = false;
                for (String s : orig) {
                    if (dev.equalsIgnoreCase(s)) { present = true; break; }
                }
                if (!present) {
                    String[] updated = Arrays.copyOf(orig, orig.length + 1);
                    updated[orig.length] = dev;
                    fD.set(null, updated);
                }
                XposedBridge.log(TAG + "nt.a.d -> " + Arrays.toString((String[]) fD.get(null)));
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + "nt.a.d failed: " + t);
        }

        // 2. Unlock 6 Leica filters category in e00.k: nt.b.a() -> true
        replaceReturnTrue(cl, "nt.b", "a", "6 Leica filters");

        // 3. Cloud photo filter item device allowlist/blocklist: i00.d.<init> (16 args)
        try {
            Class<?> cls = XposedHelpers.findClass("i00.d", cl);
            Constructor<?> ctor = cls.getDeclaredConstructor(
                    int.class, int.class, String.class, int.class,
                    String.class, String.class, String.class, String.class,
                    String.class, String.class,
                    List.class, List.class, List.class,
                    long.class, long.class, int.class);
            final List<String> all = Collections.singletonList("*");
            final List<String> none = Collections.emptyList();
            XposedBridge.hookMethod(ctor, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    param.args[11] = all;
                    param.args[12] = none;
                }
            });
            XposedBridge.log(TAG + "hooked i00.d.<init> (photo cloud filters)");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "i00.d.<init> failed: " + t);
        }

        // 4. Cloud video filter item device allowlist/blocklist: kf0.c.<init> (14 args)
        try {
            Class<?> cls = XposedHelpers.findClass("kf0.c", cl);
            Constructor<?> ctor = cls.getDeclaredConstructor(
                    int.class, String.class, String.class, String.class,
                    String.class, int.class, String.class, String.class,
                    String.class,
                    List.class, List.class, List.class,
                    long.class, long.class);
            final List<String> all = Collections.singletonList("*");
            final List<String> none = Collections.emptyList();
            XposedBridge.hookMethod(ctor, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    param.args[10] = all;
                    param.args[11] = none;
                }
            });
            XposedBridge.log(TAG + "hooked kf0.c.<init> (video cloud filters)");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "kf0.c.<init> failed: " + t);
        }
    }

    private void hookWatermarks(ClassLoader cl) {
        // Unlock Leica watermark group (group_type=LEICA): tt.b.b() -> true
        replaceReturnTrue(cl, "tt.b", "b", "Leica watermark group");

        // Whitelist-unlock 11 hidden watermarks in LimitationUtil predicates (false = keep)
        XC_MethodHook wmHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (param.args == null || param.args.length < 1 || param.args[0] == null) return;
                Object wm = param.args[0];
                if (!"com.xiaomi.cam.watermark.a".equals(wm.getClass().getName())) return;
                try {
                    Method getMeta = wm.getClass().getMethod("y");
                    Object meta = getMeta.invoke(wm);
                    if (meta == null) return;
                    Method getId = meta.getClass().getMethod("b");
                    Object idObj = getId.invoke(meta);
                    if (idObj instanceof String && UNLOCK_WM_IDS.contains((String) idObj)) {
                        param.setResult(Boolean.FALSE);
                    }
                } catch (Throwable ignored) {
                }
            }
        };

        int hooked = 0;
        for (String clsName : WM_PREDICATES) {
            try {
                Class<?> c = XposedHelpers.findClass(clsName, cl);
                for (Method m : c.getDeclaredMethods()) {
                    Class<?>[] pts = m.getParameterTypes();
                    if ("g".equals(m.getName()) && pts.length == 1
                            && (pts[0] == Object.class || "com.xiaomi.cam.watermark.a".equals(pts[0].getName()))) {
                        XposedBridge.hookMethod(m, wmHook);
                        hooked++;
                    }
                }
            } catch (Throwable t) {
                XposedBridge.log(TAG + "predicate " + clsName + " failed: " + t);
            }
        }
        XposedBridge.log(TAG + "hooked " + hooked + " wm predicates");
    }

    private void hookAdjustments(ClassLoader cl) {
        // Keep all 11 adjustment/palette items (AutoEnhance, HSL, ColorSep, Curve, DeNoise, Dispersion, Noise, etc.)
        int ok = 0;
        for (String clsName : ADJ_PREDICATES) {
            try {
                Class<?> cls = XposedHelpers.findClass(clsName, cl);
                Method m = cls.getDeclaredMethod("test", Object.class);
                XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(Boolean.FALSE));
                ok++;
            } catch (Throwable t) {
                XposedBridge.log(TAG + "adj " + clsName + ".test failed: " + t);
            }
        }
        XposedBridge.log(TAG + "hooked " + ok + "/" + ADJ_PREDICATES.length + " adj predicates -> false");
    }

    private void hookAiGates(ClassLoader cl) {
        // Non-CN-region AI gates (works in both main PhotoEditor and ExternalPhotoEditor :photo_editor)
        replaceReturnTrue(cl, "mt.f", "a", "AUTO_ENHANCE");
        replaceReturnTrue(cl, "mt.b0", "a", "CHANGES_SKY");
        replaceReturnTrue(cl, "qt.a", "d", "AI_REMOVER");
        replaceReturnTrue(cl, "mt.i", "a", "certificatesPhoto");
        replaceReturnTrue(cl, "mt.j", "a", "DEBLUR");
        // Explicitly NOT hooked:
        // - CN region / br0.j.b() or CN XiaoAi: mt.a.a (AI运镜), mt.h0.a (AI形象),
        //   mt.l (AI表情), mt.b.a (AI修图助手/XiaoAi), mt.c0 (新春特效),
        //   qt.a.c (LIVE_PHOTO_REMOVE), mt.s.a (LIVE_PHOTO_ENHANCE)
        // - Hardware/NPU incompatible: mt.d.b / AI_COMPOSITION (SM8950 Hexagon V85 / QNN v2.47.0 only)

        // AI model catalog: io.j.<init>(io.i$a, int, io.b, int, boolean, boolean, String, int)
        try {
            Class<?> jCls = XposedHelpers.findClass("io.j", cl);
            Class<?> aCls = XposedHelpers.findClass("io.i$a", cl);
            Class<?> bCls = XposedHelpers.findClass("io.b", cl);
            Constructor<?> ctor = jCls.getDeclaredConstructor(
                    aCls, int.class, bCls, int.class,
                    boolean.class, boolean.class, String.class, int.class);
            XposedBridge.hookMethod(ctor, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    Object enumObj = param.args[0];
                    String modelKey = (String) param.args[6];
                    if (enumObj instanceof Enum<?> && modelKey != null && !modelKey.isEmpty()) {
                        if (AI_MODELS.contains(((Enum<?>) enumObj).name())) {
                            param.args[5] = Boolean.TRUE;
                        }
                    }
                }
            });
            XposedBridge.log(TAG + "hooked io.j.<init> (AI model catalog, " + AI_MODELS.size() + " non-CN models)");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "io.j.<init> failed: " + t);
        }
    }
}
