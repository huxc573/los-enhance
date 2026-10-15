package io.github.huxc573.losenhance;

import java.lang.reflect.Field;

/* JADX INFO: loaded from: classes.dex */
public final class AppLabelAll {
    private static int sLogged = 0;
    private static int sProbe = 0;
    private static volatile boolean sIn = false;

    static /* synthetic */ int access$508() {
        int i = sProbe;
        sProbe = i + 1;
        return i;
    }

    static /* synthetic */ int access$708() {
        int i = sLogged;
        sLogged = i + 1;
        return i;
    }

    private AppLabelAll() {
    }

    public static void install(ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass("android.content.pm.PackageItemInfo", classLoader), "loadLabel", new Xp.Hook() { // from class: io.github.huxc573.losenhance.AppLabelAll.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void before(Xp.HookParam hookParam) {
                    if (AppLabelAll.sIn) {
                        return;
                    }
                    try {
                        Object obj = hookParam.thisObject;
                        if (obj != null && hookParam.args != null && hookParam.args.length >= 1) {
                            Object obj2 = hookParam.args[0];
                            if (obj2 == null) {
                                boolean unused = AppLabelAll.sIn = false;
                                return;
                            }
                            Object objCallMethod = Xp.callMethod(obj, "getApplicationInfo", new Object[0]);
                            if (objCallMethod == null) {
                                boolean unused2 = AppLabelAll.sIn = false;
                                return;
                            }
                            String strStrOf = AppLabelAll.strOf(Xp.getObjectField(objCallMethod, "packageName"));
                            if (strStrOf == null) {
                                strStrOf = AppLabelAll.strOf(Xp.getObjectField(obj, "packageName"));
                            }
                            if (strStrOf == null) {
                                strStrOf = AppLabelAll.pkgOf(obj2, obj);
                            }
                            int iIntOf = AppLabelAll.intOf(Xp.getObjectField(objCallMethod, "uid"));
                            if (iIntOf <= 0) {
                                iIntOf = AppLabelAll.intOf(Xp.getObjectField(obj, "uid"));
                            }
                            int iUserIdOf = iIntOf > 0 ? iIntOf / 100000 : -1;
                            if (iUserIdOf < 0) {
                                iUserIdOf = AppLabelAll.userIdOf(obj);
                            }
                            if (AppLabelAll.access$508() < 40) {
                                L.log("applabelprobe: cls=" + obj.getClass().getName() + " pkg=" + strStrOf + " uid=" + iIntOf + " user=" + iUserIdOf);
                            }
                            if (iUserIdOf >= 10 && strStrOf != null) {
                                String strAppDisplayName = Config.appDisplayName(iUserIdOf, strStrOf);
                                if (strAppDisplayName == null || strAppDisplayName.length() == 0) {
                                    String strCloneName = Config.cloneName(iUserIdOf);
                                    if (strCloneName != null && strCloneName.length() != 0) {
                                        String strSystemLabel = AppLabelAll.systemLabel(obj, obj2);
                                        if (strSystemLabel != null && strSystemLabel.length() != 0) {
                                            strAppDisplayName = strSystemLabel + "·" + strCloneName;
                                        }
                                        boolean unused3 = AppLabelAll.sIn = false;
                                        return;
                                    }
                                    boolean unused4 = AppLabelAll.sIn = false;
                                    return;
                                }
                                hookParam.setResult(strAppDisplayName);
                                if (AppLabelAll.access$708() < 8) {
                                    L.log("applabelall: " + strStrOf + "@" + iUserIdOf + " -> " + strAppDisplayName);
                                }
                            }
                            boolean unused5 = AppLabelAll.sIn = false;
                            return;
                            return;
                        }
                        boolean unused6 = AppLabelAll.sIn = false;
                    } catch (Throwable th) {
                        try {
                            L.log("applabelall: " + th);
                        } finally {
                            boolean unused7 = AppLabelAll.sIn = false;
                        }
                    }
                }
            });
            L.log("applabelall: hooked PackageItemInfo.loadLabel");
        } catch (Throwable th) {
            L.log("applabelall: hook loadLabel 失败 " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String systemLabel(Object obj, Object obj2) {
        try {
            Object objCallMethod = Xp.callMethod(obj, "loadUnsafeLabel", obj2);
            if (objCallMethod == null) {
                return null;
            }
            return objCallMethod.toString();
        } catch (Throwable th) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String strOf(Object obj) {
        if (!(obj instanceof String)) {
            return null;
        }
        String str = (String) obj;
        if (str.length() == 0) {
            return null;
        }
        return str;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int userIdOf(Object obj) {
        String[] strArr = {"user", "mUser", "userId", "mUserId"};
        for (int i = 0; i < 4; i++) {
            try {
                Object objectField = Xp.getObjectField(obj, strArr[i]);
                if (objectField instanceof Integer) {
                    return ((Integer) objectField).intValue();
                }
                if (objectField != null) {
                    Object objCallMethod = Xp.callMethod(objectField, "getIdentifier", new Object[0]);
                    if (objCallMethod instanceof Integer) {
                        return ((Integer) objCallMethod).intValue();
                    }
                } else {
                    continue;
                }
            } catch (Throwable th) {
            }
        }
        return -1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String pkgOf(Object obj, Object obj2) {
        try {
            for (Class<?> superclass = obj2.getClass(); superclass != null && superclass != Object.class; superclass = superclass.getSuperclass()) {
                for (Field field : superclass.getDeclaredFields()) {
                    String name = field.getName();
                    if ("packageName".equals(name) || "mPackageName".equals(name)) {
                        field.setAccessible(true);
                        Object obj3 = field.get(obj2);
                        if ((obj3 instanceof String) && ((String) obj3).length() > 0) {
                            return (String) obj3;
                        }
                    }
                }
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int intOf(Object obj) {
        if (obj instanceof Integer) {
            return ((Integer) obj).intValue();
        }
        return -1;
    }
}
