package io.github.huxc573.losenhance;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;
import java.lang.reflect.Field;

/* JADX INFO: loaded from: classes.dex */
public class LOSEnhanceHook extends XposedModule {
    private static final String GRID_OPTION_CLASS = "com.android.launcher3.InvariantDeviceProfile$GridOption";
    private static final String MEDIAPROVIDER_PKG = "com.android.providers.media.module";
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String SYSTEMUI_PKG = "com.android.systemui";
    private static final String TAG = "LOSEnhance: ";
    private static final String TARGET_PKG = "com.android.launcher3";
    private static String sProcessName = "?";

    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam moduleLoadedParam) {
        Xp.attach(this);
        sProcessName = moduleLoadedParam.getProcessName();
        L.log("module loaded: proc=" + sProcessName + (moduleLoadedParam.isSystemServer() ? " (system server)" : "") + " api=" + getApiVersion() + " fw=" + getFrameworkName() + " " + getFrameworkVersion() + " fwProps=0x" + Long.toHexString(getFrameworkProperties()));
    }

    public void onSystemServerStarting(XposedModuleInterface.SystemServerStartingParam systemServerStartingParam) {
        try {
            Config.reload();
        } catch (Throwable th) {
        }
        try {
            ThreeFingerShot.install(systemServerStartingParam.getClassLoader());
        } catch (Throwable th2) {
            L.log("LOSEnhance(sys): install fail " + th2);
        }
        try {
            BgWhitelist.start();
        } catch (Throwable th3) {
            L.log("LOSEnhance(sys): bg whitelist start fail " + th3);
        }
        try {
            CloneIdHook.install(systemServerStartingParam.getClassLoader());
        } catch (Throwable th4) {
            L.log("LOSEnhance(sys): clone id hook fail " + th4);
        }
    }

    public void onPackageReady(XposedModuleInterface.PackageReadyParam packageReadyParam) {
        String packageName = packageReadyParam.getPackageName();
        if (SYSTEMUI_PKG.equals(packageName)) {
            ClassLoader classLoader = packageReadyParam.getClassLoader();
            try {
                Config.reload();
            } catch (Throwable th) {
            }
            L.log("hooking systemui, config " + Config.info());
            try {
                Net5G.install(classLoader);
            } catch (Throwable th2) {
                L.log("LOSEnhance(sui): 5g install fail " + th2);
            }
            try {
                RecentsAppLabel.install(classLoader);
                return;
            } catch (Throwable th3) {
                L.log("LOSEnhance(sui): recents label fail " + th3);
                return;
            }
        }
        if (MEDIAPROVIDER_PKG.equals(packageName)) {
            ClassLoader classLoader2 = packageReadyParam.getClassLoader();
            try {
                Config.reload();
            } catch (Throwable th4) {
            }
            L.log("hooking mediaprovider, proc=" + sProcessName + ", shareMedia=" + Config.cloneShareMedia());
            try {
                CloneMediaStore.install(classLoader2);
                return;
            } catch (Throwable th5) {
                L.log("LOSEnhance(mp): install fail " + th5);
                return;
            }
        }
        if (SETTINGS_PKG.equals(packageName)) {
            ClassLoader classLoader3 = packageReadyParam.getClassLoader();
            try {
                Config.reload();
            } catch (Throwable th6) {
            }
            L.log("hooking settings, config " + Config.info());
            try {
                SettingsHook.install(classLoader3);
            } catch (Throwable th7) {
                L.log("LOSEnhance(settings): install fail " + th7);
            }
            try {
                SettingsAppLabel.install(classLoader3);
                return;
            } catch (Throwable th8) {
                L.log("LOSEnhance(settings): app label fail " + th8);
                return;
            }
        }
        if (!TARGET_PKG.equals(packageName)) {
            return;
        }
        ClassLoader classLoader4 = packageReadyParam.getClassLoader();
        try {
            Config.reload();
        } catch (Throwable th9) {
        }
        L.log("hooking launcher, proc=" + sProcessName + ", config " + Config.info());
        hookFolderGrid(classLoader4);
        RecentsLock.install(classLoader4);
        FolderBg.install(classLoader4);
        AppLabel.install(classLoader4);
        CloneAppsLoader.install(classLoader4);
        BadgeColor.install(classLoader4);
    }

    private static void hookFolderGrid(ClassLoader classLoader) {
        try {
            Xp.hookAllConstructors(Xp.findClass(GRID_OPTION_CLASS, classLoader), new Xp.Hook() { // from class: io.github.huxc573.losenhance.LOSEnhanceHook.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    LOSEnhanceHook.patchFolderGrid(hookParam.thisObject, LOSEnhanceHook.GRID_OPTION_CLASS);
                }
            });
            L.log("LOSEnhance: hooked com.android.launcher3.InvariantDeviceProfile$GridOption");
        } catch (Throwable th) {
            L.log("LOSEnhance: cannot hook com.android.launcher3.InvariantDeviceProfile$GridOption: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void patchFolderGrid(Object obj, String str) {
        int i;
        if (obj == null) {
            return;
        }
        int iCols = Config.cols();
        int iRows = Config.rows();
        for (Class<?> superclass = obj.getClass(); superclass != null && superclass != Object.class; superclass = superclass.getSuperclass()) {
            for (Field field : superclass.getDeclaredFields()) {
                String name = field.getName();
                try {
                    if ("numFolderColumns".equals(name)) {
                        i = iCols;
                    } else if ("numFolderRows".equals(name)) {
                        i = iRows;
                    } else {
                        continue;
                    }
                    field.setAccessible(true);
                    Object obj2 = field.get(obj);
                    if (obj2 instanceof int[]) {
                        int[] iArr = (int[]) obj2;
                        boolean z = false;
                        for (int i2 = 0; i2 < iArr.length; i2++) {
                            if (iArr[i2] != i) {
                                iArr[i2] = i;
                                z = true;
                            }
                        }
                        if (z) {
                            L.log("LOSEnhance: folder grid " + name + " -> " + i);
                        }
                    }
                } catch (Throwable th) {
                    L.log("LOSEnhance:   " + name + " failed: " + th);
                }
            }
        }
    }
}
