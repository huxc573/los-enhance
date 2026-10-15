package io.github.huxc573.losenhance;

import java.io.File;

/* JADX INFO: loaded from: classes.dex */
public final class CloneMediaStore {
    private static int sLogged = 0;

    static /* synthetic */ int access$108() {
        int i = sLogged;
        sLogged = i + 1;
        return i;
    }

    private CloneMediaStore() {
    }

    public static void install(ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass("com.android.providers.media.VolumeCache", classLoader), "getVolumePath", new Xp.Hook() { // from class: io.github.huxc573.losenhance.CloneMediaStore.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    int iUserIdOf;
                    try {
                        if (!Config.cloneShareMedia() || hookParam.args == null || hookParam.args.length < 2 || (iUserIdOf = CloneMediaStore.userIdOf(hookParam.args[1])) < 10) {
                            return;
                        }
                        Object result = hookParam.getResult();
                        if (!(result instanceof File)) {
                            return;
                        }
                        String absolutePath = ((File) result).getAbsolutePath();
                        String strReplace = absolutePath.replace("/" + iUserIdOf + "/", "/0/");
                        if (!strReplace.equals(absolutePath)) {
                            hookParam.setResult(new File(strReplace));
                            if (CloneMediaStore.access$108() < 5) {
                                L.log("mediastore: user=" + iUserIdOf + " 卷路径 " + absolutePath + " -> " + strReplace);
                            }
                        }
                    } catch (Throwable th) {
                        L.log("mediastore: " + th);
                    }
                }
            });
            L.log("mediastore: hooked VolumeCache.getVolumePath");
        } catch (Throwable th) {
            L.log("mediastore: hook VolumeCache 失败 " + th);
        }
        try {
            Xp.hookAllMethods(Xp.findClass("com.android.providers.media.util.FileUtils", classLoader), "getVolumePath", new Xp.Hook() { // from class: io.github.huxc573.losenhance.CloneMediaStore.2
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    int iCurrentCloneUser;
                    try {
                        if (!Config.cloneShareMedia() || (iCurrentCloneUser = CloneMediaStore.currentCloneUser()) < 10) {
                            return;
                        }
                        Object result = hookParam.getResult();
                        if (!(result instanceof File)) {
                            return;
                        }
                        String absolutePath = ((File) result).getAbsolutePath();
                        String strReplace = absolutePath.replace("/" + iCurrentCloneUser + "/", "/0/");
                        if (!strReplace.equals(absolutePath)) {
                            hookParam.setResult(new File(strReplace));
                            if (CloneMediaStore.access$108() < 5) {
                                L.log("mediastore: FileUtils 卷路径 " + absolutePath + " -> " + strReplace);
                            }
                        }
                    } catch (Throwable th2) {
                    }
                }
            });
            L.log("mediastore: hooked FileUtils.getVolumePath");
        } catch (Throwable th2) {
            L.log("mediastore: hook FileUtils 失败（可忽略） " + th2);
        }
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

    /* JADX INFO: Access modifiers changed from: private */
    public static int currentCloneUser() {
        try {
            Object objCallStaticMethod = Xp.callStaticMethod(Xp.findClass("android.os.Process", null), "myUserId", new Object[0]);
            if (objCallStaticMethod instanceof Integer) {
                return ((Integer) objCallStaticMethod).intValue();
            }
            return -1;
        } catch (Throwable th) {
            return -1;
        }
    }
}
