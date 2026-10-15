package io.github.huxc573.losenhance;

import java.util.function.Predicate;

/* JADX INFO: loaded from: classes.dex */
public final class CloneAppsLoader {
    private static volatile Object sUserCache;
    private static int sWrap = 0;
    private static int sPass = 0;

    static /* synthetic */ int access$108() {
        int i = sPass;
        sPass = i + 1;
        return i;
    }

    static /* synthetic */ int access$208() {
        int i = sWrap;
        sWrap = i + 1;
        return i;
    }

    private CloneAppsLoader() {
    }

    public static void install(ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass("com.android.launcher3.allapps.AlphabeticalAppsList", classLoader), "updateItemFilter", new Xp.Hook() { // from class: io.github.huxc573.losenhance.CloneAppsLoader.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void before(Xp.HookParam hookParam) {
                    try {
                        if (hookParam.args != null && hookParam.args.length >= 1) {
                            Object obj = hookParam.args[0];
                            if (!(obj instanceof Predicate)) {
                                L.log("cloneapps: updateItemFilter 参数 " + obj);
                                return;
                            }
                            final Predicate predicate = (Predicate) obj;
                            hookParam.args[0] = new Predicate<Object>(this) { // from class: io.github.huxc573.losenhance.CloneAppsLoader.1.1
                                final /* synthetic */ AnonymousClass1 this$0;

                                {
                                    this.this$0 = this;
                                }

                                @Override // java.util.function.Predicate
                                public boolean test(Object obj2) {
                                    try {
                                        if (predicate.test(obj2)) {
                                            return true;
                                        }
                                    } catch (Throwable th) {
                                    }
                                    try {
                                        boolean zIsCloneItem = CloneAppsLoader.isCloneItem(obj2);
                                        if (zIsCloneItem) {
                                            CloneAppsLoader.access$108();
                                        }
                                        return zIsCloneItem;
                                    } catch (Throwable th2) {
                                        return false;
                                    }
                                }
                            };
                            if (CloneAppsLoader.access$208() < 1) {
                                L.log("cloneapps: updateItemFilter 已包装（分身放行）");
                            }
                        }
                    } catch (Throwable th) {
                        L.log("cloneapps: updateItemFilter before " + th);
                    }
                }
            });
            L.log("cloneapps: hooked AlphabeticalAppsList.updateItemFilter");
        } catch (Throwable th) {
            L.log("cloneapps: hook updateItemFilter 失败 " + th);
        }
    }

    private static String pkgOf(Object obj) {
        try {
            Object objCallMethod = Xp.callMethod(obj, "getTargetComponent", new Object[0]);
            if (objCallMethod != null) {
                return String.valueOf(Xp.callMethod(objCallMethod, "getPackageName", new Object[0]));
            }
            return "?";
        } catch (Throwable th) {
            return "?";
        }
    }

    private static int userIdOf(Object obj) {
        try {
            Object objectField = Xp.getObjectField(obj, "user");
            Object objCallMethod = objectField == null ? null : Xp.callMethod(objectField, "getIdentifier", new Object[0]);
            if (objCallMethod instanceof Integer) {
                return ((Integer) objCallMethod).intValue();
            }
            return -1;
        } catch (Throwable th) {
            return -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isCloneItem(Object obj) {
        Object objCallMethod;
        if (obj == null) {
            return false;
        }
        try {
            Object objectField = Xp.getObjectField(obj, "user");
            if (objectField == null || userIdOf(obj) < 10) {
                return false;
            }
            try {
                Object objUserCache = userCache();
                if (objUserCache != null && (objCallMethod = Xp.callMethod(objUserCache, "getUserInfo", objectField)) != null) {
                    Object objCallMethod2 = Xp.callMethod(objCallMethod, "isCloned", new Object[0]);
                    if (objCallMethod2 instanceof Boolean) {
                        return ((Boolean) objCallMethod2).booleanValue();
                    }
                    return true;
                }
                return true;
            } catch (Throwable th) {
                return true;
            }
        } catch (Throwable th2) {
            return false;
        }
    }

    private static Object userCache() {
        try {
            Object obj = sUserCache;
            if (obj == null) {
                Class<?> clsFindClass = Xp.findClass("com.android.launcher3.pm.UserCache", null);
                Object objCtx = ctx();
                if (objCtx == null) {
                    return null;
                }
                Object objCallStaticMethod = Xp.callStaticMethod(clsFindClass, "getInstance", objCtx);
                sUserCache = objCallStaticMethod;
                return objCallStaticMethod;
            }
            return obj;
        } catch (Throwable th) {
            return null;
        }
    }

    private static Object ctx() {
        try {
            Object objCallStaticMethod = Xp.callStaticMethod(Xp.findClass("android.app.ActivityThread", null), "currentActivityThread", new Object[0]);
            if (objCallStaticMethod == null) {
                return null;
            }
            return Xp.callMethod(objCallStaticMethod, "getSystemContext", new Object[0]);
        } catch (Throwable th) {
            return null;
        }
    }
}
