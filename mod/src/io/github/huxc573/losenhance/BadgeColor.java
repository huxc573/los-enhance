package io.github.huxc573.losenhance;

import java.lang.reflect.Field;

/* JADX INFO: loaded from: classes.dex */
public final class BadgeColor {
    private static final int[] CLONE_COLORS = {-8914722, -9275, -861441, -3938305, -9756};
    private static int sLogged = 0;

    static /* synthetic */ int access$408() {
        int i = sLogged;
        sLogged = i + 1;
        return i;
    }

    private BadgeColor() {
    }

    public static void install(ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass("com.android.launcher3.Utilities", classLoader), "getFullDrawable", new Xp.Hook() { // from class: io.github.huxc573.losenhance.BadgeColor.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    int iUserIdOf;
                    try {
                        if (hookParam.args != null && hookParam.args.length >= 2 && (iUserIdOf = BadgeColor.userIdOf(hookParam.args[1])) >= 10) {
                            int iColorFor = BadgeColor.colorFor(iUserIdOf);
                            Object objSecondOf = BadgeColor.secondOf(hookParam.getResult());
                            if (objSecondOf != null && BadgeColor.applyColor(objSecondOf, iColorFor) && BadgeColor.access$408() < 5) {
                                L.log("badgecolor: user=" + iUserIdOf + " 角标换色 0x" + Integer.toHexString(iColorFor) + " (" + objSecondOf.getClass().getSimpleName() + ")");
                            }
                        }
                    } catch (Throwable th) {
                        L.log("badgecolor: " + th);
                    }
                }
            });
            L.log("badgecolor: hooked Utilities.getFullDrawable");
        } catch (Throwable th) {
            L.log("badgecolor: hook getFullDrawable 失败 " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int colorFor(int i) {
        int[] iArr = CLONE_COLORS;
        int length = (i - 900) % iArr.length;
        if (length < 0) {
            length = i % iArr.length;
        }
        return iArr[length];
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Object secondOf(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            Object objCallMethod = Xp.callMethod(obj, "second", new Object[0]);
            if (objCallMethod != null) {
                return objCallMethod;
            }
        } catch (Throwable th) {
        }
        try {
            Object objectField = Xp.getObjectField(obj, "second");
            if (objectField != null) {
                return objectField;
            }
            return null;
        } catch (Throwable th2) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int userIdOf(Object obj) {
        if (obj == null) {
            return -1;
        }
        try {
            Object objectField = Xp.getObjectField(obj, "user");
            if (objectField == null) {
                return -1;
            }
            Object objCallMethod = Xp.callMethod(objectField, "getIdentifier", new Object[0]);
            if (objCallMethod instanceof Integer) {
                return ((Integer) objCallMethod).intValue();
            }
        } catch (Throwable th) {
        }
        return -1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean applyColor(Object obj, int i) {
        for (Class<?> superclass = obj.getClass(); superclass != null && superclass != Object.class; superclass = superclass.getSuperclass()) {
            if (superclass.getName().contains("UserBadgeDrawable")) {
                return false | setInt(obj, superclass, "mBgColor", i) | setInt(obj, superclass, "mBaseColor", lighten(i));
            }
        }
        return false;
    }

    private static boolean setInt(Object obj, Class<?> cls, String str, int i) {
        try {
            Field declaredField = cls.getDeclaredField(str);
            declaredField.setAccessible(true);
            try {
                declaredField.setInt(obj, i);
                return true;
            } catch (Throwable th) {
                declaredField.set(obj, Integer.valueOf(i));
                return true;
            }
        } catch (Throwable th2) {
            return false;
        }
    }

    private static int lighten(int i) {
        return ((i & (-16777216)) | (Math.min(255, ((int) (((i >> 16) & 255) * 1.35f)) + 40) << 16) | (Math.min(255, ((int) (((i >> 8) & 255) * 1.35f)) + 40) << 8) | Math.min(255, ((int) ((i & 255) * 1.35f)) + 40)) & (-1);
    }
}
