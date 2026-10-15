package io.github.huxc573.losenhance;

/* JADX INFO: loaded from: classes.dex */
public final class IconProbe {
    private IconProbe() {
    }

    public static void install(ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass("com.android.launcher3.BubbleTextView", classLoader), "applyIconAndLabel", new Xp.Hook() { // from class: io.github.huxc573.losenhance.IconProbe.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        IconProbe.logIcon(hookParam);
                    } catch (Throwable th) {
                        L.log("iconprobe: " + th);
                    }
                }
            });
            L.log("iconprobe: hooked applyIconAndLabel");
        } catch (Throwable th) {
            L.log("iconprobe: hook applyIconAndLabel 失败 " + th);
        }
        try {
            Xp.hookAllMethods(Xp.findClass("android.content.pm.LauncherApps", classLoader), "startMainActivity", new Xp.Hook() { // from class: io.github.huxc573.losenhance.IconProbe.2
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void before(Xp.HookParam hookParam) {
                    L.log("iconprobe: startMainActivity -> " + IconProbe.brief(hookParam.args));
                }
            });
            L.log("iconprobe: hooked LauncherApps.startMainActivity");
        } catch (Throwable th2) {
            L.log("iconprobe: hook LauncherApps 失败 " + th2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void logIcon(Xp.HookParam hookParam) {
        Object obj;
        String strPkgOf;
        int iUserOf;
        if (hookParam.args == null || hookParam.args.length != 1 || hookParam.args[0] == null || (strPkgOf = pkgOf((obj = hookParam.args[0]))) == null || (iUserOf = userOf(obj)) == 0) {
            return;
        }
        L.log("iconprobe: icon " + strPkgOf + "@" + iUserOf + " container=" + containerOf(obj));
    }

    private static String pkgOf(Object obj) {
        try {
            Object objCallMethod = Xp.callMethod(obj, "getTargetComponent", new Object[0]);
            if (objCallMethod != null) {
                Object objCallMethod2 = Xp.callMethod(objCallMethod, "getPackageName", new Object[0]);
                if (objCallMethod2 instanceof String) {
                    return (String) objCallMethod2;
                }
                return null;
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    private static int userOf(Object obj) {
        try {
            Object objectField = Xp.getObjectField(obj, "user");
            if (objectField != null) {
                Object objCallMethod = Xp.callMethod(objectField, "getIdentifier", new Object[0]);
                if (objCallMethod instanceof Integer) {
                    return ((Integer) objCallMethod).intValue();
                }
            }
        } catch (Throwable th) {
        }
        return 0;
    }

    private static int containerOf(Object obj) {
        try {
            Object objectField = Xp.getObjectField(obj, "container");
            if (objectField instanceof Integer) {
                return ((Integer) objectField).intValue();
            }
            return -999;
        } catch (Throwable th) {
            return -999;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String brief(Object[] objArr) {
        StringBuilder sb = new StringBuilder();
        if (objArr != null) {
            for (Object obj : objArr) {
                sb.append(obj).append(' ');
            }
        }
        return sb.toString();
    }
}
