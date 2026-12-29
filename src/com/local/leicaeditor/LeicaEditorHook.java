package com.local.leicaeditor;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class LeicaEditorHook implements IXposedHookLoadPackage {
    private static final String TAG = "[LeicaEditor] ";
    private static final String PKG_EDITOR = "com.miui.mediaeditor";

    private static final Set<String> AI_MODELS = new HashSet<>(Arrays.asList(
            "INOUTPAINT", "ELIMINATE", "AUTO_ENHANCE",
            "MAGIC_MATTING", "IMAGE_BOKEH", "CHANGES_SKY",
            "AI_REMOVER", "MODULE_GLARE", "AI_COMPOSITION", "AIBEAUTIFY"
    ));

    private static void log(String msg) {
        XposedBridge.log(TAG + msg);
    }

    private static void logErr(String what, Throwable t) {
        XposedBridge.log(TAG + "FAIL " + what + ": " + t);
    }

    @Override
    public void handleLoadPackage(LoadPackageParam lpparam) {
        if (!PKG_EDITOR.equals(lpparam.packageName)) {
            return;
        }
        log("Loaded in " + lpparam.packageName + " (process=" + lpparam.processName + ")");
        ClassLoader cl = lpparam.classLoader;

        hookFilters(cl);
        hookWatermarks(cl);
        hookAdjustments(cl);
        hookAiGates(cl);
    }

    private void replaceReturnTrue(ClassLoader cl, String clsName, String methodName) {
        try {
            Class<?> cls = XposedHelpers.findClass(clsName, cl);
            Method m = cls.getDeclaredMethod(methodName);
            if (m.getReturnType() != boolean.class) {
                log("Skip " + clsName + "." + methodName + " (ret=" + m.getReturnType() + ")");
                return;
            }
            XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(true));
            log("Hooked " + clsName + "." + methodName + " -> true");
        } catch (Throwable t) {
            logErr(clsName + "." + methodName, t);
        }
    }

    private void hookFilters(ClassLoader cl) {
        // 1. Classic 6 Leica filters in BOTH photo (s30.k.a) and video (ti0.h.d)
        replaceReturnTrue(cl, "bm.a", "c");

        // 1b. Filter V2 / ColorCardView palette ("调色盘") device allowlist: ex.a.d
        try {
            Class<?> exa = XposedHelpers.findClass("ex.a", cl);
            Field dField = exa.getDeclaredField("d");
            dField.setAccessible(true);
            final Object paletteDevices = dField.get(null);
            Class<?> tmp = XposedHelpers.findClass("tm.p", cl);
            Method m = tmp.getDeclaredMethod("b", String[].class);
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args[0] == paletteDevices) {
                        param.setResult(Boolean.TRUE);
                    }
                }
            });
            log("Hooked tm.p.b(ex.a.d) -> true (filter palette)");
        } catch (Throwable t) {
            logErr("tm.p.b(ex.a.d)", t);
        }

        // 2. Cloud photo filter item device allowlist/blocklist: w30.d.<init> (16 args)
        try {
            Class<?> cls = XposedHelpers.findClass("w30.d", cl);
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
            log("Hooked w30.d.<init> (photo cloud filters)");
        } catch (Throwable t) {
            logErr("w30.d.<init>", t);
        }

        // 3. Cloud video filter item device allowlist/blocklist: ri0.d.<init> (14 args)
        try {
            Class<?> cls = XposedHelpers.findClass("ri0.d", cl);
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
            log("Hooked ri0.d.<init> (video cloud filters)");
        } catch (Throwable t) {
            logErr("ri0.d.<init>", t);
        }
    }

    private void hookWatermarks(ClassLoader cl) {
        // 1. Bypass watermark category/device/region/time filter: ta0.x0.a(za0.c, List) -> arg0
        try {
            Class<?> x0 = XposedHelpers.findClass("ta0.x0", cl);
            Class<?> zc = XposedHelpers.findClass("za0.c", cl);
            Method m = x0.getDeclaredMethod("a", zc, List.class);
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    param.setResult(param.args[0]);
                }
            });
            log("Hooked ta0.x0.a (all watermarks)");
        } catch (Throwable t) {
            logErr("ta0.x0.a", t);
        }

        // 2. Bypass template Leica-photo verification: ta0.e1.a(...) -> bb0.a$a.a
        try {
            Class<?> e1 = XposedHelpers.findClass("ta0.e1", cl);
            Class<?> p0 = XposedHelpers.findClass("fb0.e", cl);
            Class<?> p2 = XposedHelpers.findClass("ng.b", cl);
            Class<?> p3 = XposedHelpers.findClass("lc0.g", cl);
            Method m = e1.getDeclaredMethod("a", p0, String.class, p2, p3);
            Class<?> okCls = XposedHelpers.findClass("bb0.a$a", cl);
            Field okField = okCls.getDeclaredField("a");
            okField.setAccessible(true);
            final Object okVal = okField.get(null);
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args[1] != null) {
                        param.setResult(okVal);
                    }
                }
            });
            log("Hooked ta0.e1.a (watermark template check)");
        } catch (Throwable t) {
            logErr("ta0.e1.a", t);
        }

        // 3. Bypass Leica-photo EXIF check helper: kx.a.a(ng.b) -> true
        try {
            Class<?> kxa = XposedHelpers.findClass("kx.a", cl);
            Class<?> ngb = XposedHelpers.findClass("ng.b", cl);
            Method m = kxa.getDeclaredMethod("a", ngb);
            if (m.getReturnType() == boolean.class) {
                XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(true));
                log("Hooked kx.a.a (isLeicaPhoto) -> true");
            }
        } catch (Throwable t) {
            logErr("kx.a.a", t);
        }
    }

    private void hookAdjustments(ClassLoader cl) {
        // Keep all adjustment/palette items (HSL, ColorSep, Curve, DeNoise, Dispersion, Noise, AutoAdjust)
        String[] preds = {"w1", "y1", "z1", "a2", "b2", "c2", "q1", "r1", "s1", "t1", "x1"};
        int ok = 0;
        for (String name : preds) {
            try {
                Class<?> cls = XposedHelpers.findClass("q00." + name, cl);
                Method m = cls.getDeclaredMethod("test", Object.class);
                XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(false));
                ok++;
            } catch (Throwable t) {
                logErr("q00." + name + ".test", t);
            }
        }
        log("Hooked " + ok + "/" + preds.length + " q00 adjustment predicates -> false");
    }

    private void hookAiGates(ClassLoader cl) {
        replaceReturnTrue(cl, "dx.f", "a");  // AUTO_ENHANCE
        replaceReturnTrue(cl, "dx.g", "c");  // AI menu path check
        replaceReturnTrue(cl, "dx.j", "a");  // ID photo creation gate
        // Disabled cloud-only gates that fail on EEA Global ROM (j1.a() == false):
        // dx.a.a (AI camera movement), dx.h0.a (VIRTUALIZATION / AI形象), dx.k.a (DEBLUR)

        // AI model catalog: es.j.<init>(es.i$a, int, es.b, int, boolean, boolean, String, int)
        try {
            Class<?> jCls = XposedHelpers.findClass("es.j", cl);
            Class<?> aCls = XposedHelpers.findClass("es.i$a", cl);
            Class<?> bCls = XposedHelpers.findClass("es.b", cl);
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
            log("Hooked es.j.<init> (AI model catalog)");
        } catch (Throwable t) {
            logErr("es.j.<init>", t);
        }
    }
}
