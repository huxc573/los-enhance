package io.github.huxc573.losenhance;

/* JADX INFO: loaded from: classes.dex */
public final class BadgeLabelHook {
    private static int sLogged = 0;

    static /* synthetic */ int access$208() {
        int i = sLogged;
        sLogged = i + 1;
        return i;
    }

    private BadgeLabelHook() {
    }

    public static void install(ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass("android.os.UserManager", classLoader), "getBadgedLabelForUser", new Xp.Hook() { // from class: io.github.huxc573.losenhance.BadgeLabelHook.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    int iUserIdOf;
                    Object result;
                    try {
                        if (hookParam.args == null || hookParam.args.length < 2 || (iUserIdOf = BadgeLabelHook.userIdOf(hookParam.args[1])) < 10 || (result = hookParam.getResult()) == null) {
                            return;
                        }
                        String string = result.toString();
                        String strCloneName = Config.cloneName(iUserIdOf);
                        if (strCloneName != null && strCloneName.length() != 0) {
                            String strStripCloneSuffix = BadgeLabelHook.stripCloneSuffix(string);
                            if (strStripCloneSuffix.length() == 0) {
                                return;
                            }
                            String strAppDisplayName = Config.appDisplayName(iUserIdOf, strStripCloneSuffix);
                            if (strAppDisplayName == null || strAppDisplayName.length() == 0) {
                                strAppDisplayName = strStripCloneSuffix + "·" + strCloneName;
                            }
                            if (!strAppDisplayName.equals(string)) {
                                hookParam.setResult(strAppDisplayName);
                                if (BadgeLabelHook.access$208() < 8) {
                                    L.log("badgelabel: user=" + iUserIdOf + " \"" + string + "\" -> \"" + strAppDisplayName + "\"");
                                }
                            }
                        }
                    } catch (Throwable th) {
                        L.log("badgelabel: " + th);
                    }
                }
            });
            L.log("badgelabel: hooked UserManager.getBadgedLabelForUser");
        } catch (Throwable th) {
            L.log("badgelabel: hook getBadgedLabelForUser 失败 " + th);
        }
        try {
            Xp.hookAllMethods(Xp.findClass("com.android.server.pm.UserManagerService", classLoader), "getUserBadgeLabelResId", new Xp.Hook() { // from class: io.github.huxc573.losenhance.BadgeLabelHook.2
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    int iIntOf;
                    int iIntOf2;
                    try {
                        if (hookParam.args == null || hookParam.args.length < 1 || (iIntOf = BadgeLabelHook.intOf(hookParam.args[0])) < 10 || (iIntOf2 = BadgeLabelHook.intOf(hookParam.getResult())) == 0) {
                            return;
                        }
                        hookParam.setResult(0);
                        if (BadgeLabelHook.access$208() < 8) {
                            L.log("badgelabel: 取消分身 " + iIntOf + " 的后缀（原资源 0x" + Integer.toHexString(iIntOf2) + "）");
                        }
                    } catch (Throwable th2) {
                        L.log("badgelabel: badgeResId " + th2);
                    }
                }
            });
            L.log("badgelabel: hooked UserManagerService.getUserBadgeLabelResId");
        } catch (Throwable th2) {
            L.log("badgelabel: hook getUserBadgeLabelResId 失败 " + th2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String stripCloneSuffix(String str) {
        if (str == null) {
            return "";
        }
        String[] strArr = {"克隆", "Clone", "分身"};
        for (int i = 0; i < 3; i++) {
            String str2 = strArr[i];
            if (str.endsWith(str2) && str.length() > str2.length()) {
                return str.substring(0, str.length() - str2.length());
            }
        }
        return str;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int intOf(Object obj) {
        if (obj instanceof Integer) {
            return ((Integer) obj).intValue();
        }
        return -1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int userIdOf(Object obj) {
        if (obj == null) {
            return -1;
        }
        try {
            Object objCallMethod = Xp.callMethod(obj, "getIdentifier", new Object[0]);
            if (objCallMethod instanceof Integer) {
                return ((Integer) objCallMethod).intValue();
            }
        } catch (Throwable th) {
        }
        return -1;
    }
}
