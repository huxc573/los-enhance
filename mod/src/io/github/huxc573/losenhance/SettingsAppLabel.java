package io.github.huxc573.losenhance;

/* JADX INFO: loaded from: classes.dex */
public final class SettingsAppLabel {
    private static int sLogged = 0;

    static /* synthetic */ int access$208() {
        int i = sLogged;
        sLogged = i + 1;
        return i;
    }

    private SettingsAppLabel() {
    }

    public static void install(ClassLoader classLoader) {
        try {
            Class<?> clsFindClass = Xp.findClass("com.android.settings.widget.EntityHeaderController", classLoader);
            Xp.hookAllMethods(clsFindClass, "setLabel", new Xp.Hook() { // from class: io.github.huxc573.losenhance.SettingsAppLabel.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void before(Xp.HookParam hookParam) {
                    Object objectField;
                    String strCloneName;
                    try {
                        Object objFirstArg = SettingsAppLabel.firstArg(hookParam);
                        if (objFirstArg == null || (objectField = Xp.getObjectField(objFirstArg, "info")) == null) {
                            return;
                        }
                        String str = (String) Xp.getObjectField(objectField, "packageName");
                        int iIntField = SettingsAppLabel.intField(objectField, "uid");
                        int i = iIntField > 0 ? iIntField / 100000 : 0;
                        if (i < 10) {
                            return;
                        }
                        String strAppDisplayName = Config.appDisplayName(i, str);
                        if (strAppDisplayName == null || strAppDisplayName.length() == 0) {
                            Object objectField2 = Xp.getObjectField(objFirstArg, "label");
                            if (objectField2 != null && (strCloneName = Config.cloneName(i)) != null && strCloneName.length() != 0) {
                                strAppDisplayName = objectField2 + "·" + strCloneName;
                            }
                            return;
                        }
                        Xp.setObjectField(objFirstArg, "label", strAppDisplayName);
                        if (SettingsAppLabel.access$208() < 5) {
                            L.log("settingslabel: " + str + "@" + i + " -> " + strAppDisplayName);
                        }
                    } catch (Throwable th) {
                        L.log("settingslabel: setLabel(AppEntry) " + th);
                    }
                }
            });
            Xp.hookAllMethods(clsFindClass, "setLabel", new Xp.Hook() { // from class: io.github.huxc573.losenhance.SettingsAppLabel.2
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void before(Xp.HookParam hookParam) {
                    String string;
                    String strMapSystemLabel;
                    try {
                        Object objFirstArg = SettingsAppLabel.firstArg(hookParam);
                        if ((objFirstArg instanceof CharSequence) && (strMapSystemLabel = Config.mapSystemLabel((string = objFirstArg.toString()))) != null && !strMapSystemLabel.equals(string)) {
                            hookParam.args[0] = strMapSystemLabel;
                            if (SettingsAppLabel.access$208() < 5) {
                                L.log("settingslabel: \"" + string + "\" -> \"" + strMapSystemLabel + "\"");
                            }
                        }
                    } catch (Throwable th) {
                        L.log("settingslabel: setLabel(CharSequence) " + th);
                    }
                }
            });
            L.log("settingslabel: hooked EntityHeaderController.setLabel");
            Xp.hookAllMethods(clsFindClass, "setLabel", new Xp.Hook() { // from class: io.github.huxc573.losenhance.SettingsAppLabel.3
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void before(Xp.HookParam hookParam) {
                    Object objectField;
                    int i;
                    try {
                        Object objFirstArg = SettingsAppLabel.firstArg(hookParam);
                        if (objFirstArg == null || (objectField = Xp.getObjectField(objFirstArg, "info")) == null) {
                            return;
                        }
                        String str = (String) Xp.getObjectField(objectField, "packageName");
                        int iIntField = SettingsAppLabel.intField(objectField, "uid");
                        if (str == null || iIntField <= 0 || (i = iIntField / 100000) < 10) {
                            return;
                        }
                        String strAppDisplayName = Config.appDisplayName(i, str);
                        if (strAppDisplayName == null || strAppDisplayName.length() == 0) {
                            String strCloneName = Config.cloneName(i);
                            if (strCloneName != null && strCloneName.length() != 0) {
                                Object objectField2 = Xp.getObjectField(objFirstArg, "label");
                                strAppDisplayName = SettingsAppLabel.stripClone(objectField2 == null ? str : objectField2.toString()) + "·" + strCloneName;
                            }
                            return;
                        }
                        Xp.setObjectField(objFirstArg, "label", strAppDisplayName);
                        if (SettingsAppLabel.access$208() < 8) {
                            L.log("settingslabel: AppEntry " + str + "@" + i + " -> " + strAppDisplayName);
                        }
                    } catch (Throwable th) {
                        L.log("settingslabel: setLabel(AppEntry) " + th);
                    }
                }
            });
            L.log("settingslabel: hooked setLabel(AppEntry) 覆盖缓存名");
        } catch (Throwable th) {
            L.log("settingslabel: hook EntityHeaderController 失败 " + th);
        }
        try {
            Xp.hookAllMethods(Xp.findClass("android.widget.TextView", null), "setText", new Xp.Hook() { // from class: io.github.huxc573.losenhance.SettingsAppLabel.4
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void before(Xp.HookParam hookParam) {
                    String string;
                    String strMapSystemLabel;
                    try {
                        if (hookParam.args != null && hookParam.args.length >= 1) {
                            Object obj = hookParam.args[0];
                            if ((obj instanceof CharSequence) && (strMapSystemLabel = Config.mapSystemLabel((string = obj.toString()))) != null && !strMapSystemLabel.equals(string)) {
                                hookParam.args[0] = strMapSystemLabel;
                                if (SettingsAppLabel.access$208() < 8) {
                                    L.log("settingslabel: \"" + string + "\" -> \"" + strMapSystemLabel + "\"");
                                }
                            }
                        }
                    } catch (Throwable th2) {
                    }
                }
            });
            L.log("settingslabel: hooked TextView.setText（兜底）");
        } catch (Throwable th2) {
            L.log("settingslabel: hook TextView 失败 " + th2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String stripClone(String str) {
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
    public static Object firstArg(Xp.HookParam hookParam) {
        if (hookParam.args == null || hookParam.args.length < 1) {
            return null;
        }
        return hookParam.args[0];
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int intField(Object obj, String str) {
        try {
            Object objectField = Xp.getObjectField(obj, str);
            if (objectField instanceof Integer) {
                return ((Integer) objectField).intValue();
            }
            return -1;
        } catch (Throwable th) {
            return -1;
        }
    }
}
