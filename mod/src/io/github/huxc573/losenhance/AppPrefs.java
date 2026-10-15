package io.github.huxc573.losenhance;

import android.content.Context;
import android.content.SharedPreferences;
import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

/* JADX INFO: loaded from: classes.dex */
public final class AppPrefs {
    private static final String[] BOOL_KEYS = {Config.KEY_LOCK_ENABLED, Config.KEY_LOCK_UNRESTRICTED, Config.KEY_LOCKSCREEN_ENABLED, Config.KEY_CLEAR_ALL_BTN, Config.KEY_FULL_SHOT, Config.KEY_RENAME_SHOT, Config.KEY_THREE_FINGER, Config.KEY_LOCK_ENTRY_DRAWER, Config.KEY_LOCK_ENTRY_SHORTCUT, Config.KEY_LOCK_ENTRY_MENU};
    private static volatile boolean sRegistered;
    private static volatile SharedPreferences sRemote;

    private AppPrefs() {
    }

    public static void init(Context context) {
        final Context applicationContext = context.getApplicationContext();
        if (sRegistered) {
            return;
        }
        sRegistered = true;
        ALog.log("AppPrefs.init：注册 Xposed 服务监听");
        try {
            XposedServiceHelper.registerListener(new XposedServiceHelper.OnServiceListener() { // from class: io.github.huxc573.losenhance.AppPrefs.1
                @Override // io.github.libxposed.service.XposedServiceHelper.OnServiceListener
                public void onServiceBind(XposedService xposedService) {
                    try {
                        SharedPreferences unused = AppPrefs.sRemote = xposedService.getRemotePreferences(Config.PREFS_NAME);
                        ALog.log("Xposed 服务已连接 api=" + xposedService.getApiVersion() + " fw=" + xposedService.getFrameworkName() + " " + xposedService.getFrameworkVersion() + " 现有配置=" + AppPrefs.sRemote.getAll());
                        AppPrefs.ensureInitialized(applicationContext);
                    } catch (Throwable th) {
                        ALog.log("getRemotePreferences 失败: " + th);
                    }
                }

                @Override // io.github.libxposed.service.XposedServiceHelper.OnServiceListener
                public void onServiceDied(XposedService xposedService) {
                    ALog.log("Xposed 服务断开");
                    SharedPreferences unused = AppPrefs.sRemote = null;
                }
            });
        } catch (Throwable th) {
            ALog.log("注册 Xposed 服务监听失败: " + th);
        }
    }

    public static SharedPreferences get(Context context) {
        SharedPreferences sharedPreferences = sRemote;
        if (sharedPreferences != null) {
            return sharedPreferences;
        }
        return context.getApplicationContext().getSharedPreferences(Config.PREFS_NAME, 0);
    }

    public static void putCloneLabel(int i, String str, String str2) {
        SharedPreferences sharedPreferences;
        if (str == null || str.length() == 0 || (sharedPreferences = get(null)) == null) {
            return;
        }
        SharedPreferences.Editor editorEdit = sharedPreferences.edit();
        String strCloneLabelKey = cloneLabelKey(i, str);
        if (str2 == null) {
            str2 = "";
        }
        editorEdit.putString(strCloneLabelKey, str2).apply();
    }

    public static String getCloneLabel(int i, String str) {
        SharedPreferences sharedPreferences;
        String string;
        if (str == null || str.length() == 0 || (sharedPreferences = get(null)) == null || (string = sharedPreferences.getString(cloneLabelKey(i, str), null)) == null || string.length() == 0) {
            return null;
        }
        return string;
    }

    private static String cloneLabelKey(int i, String str) {
        return "appclone_lable/" + i + "/" + str;
    }

    public static boolean connected() {
        return sRemote != null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void ensureInitialized(Context context) {
        SharedPreferences sharedPreferences = sRemote;
        if (sharedPreferences == null) {
            return;
        }
        try {
            if (!sharedPreferences.getAll().isEmpty()) {
                ALog.log("框架配置已存在，跳过初始化");
                return;
            }
            SharedPreferences.Editor editorPutInt = sharedPreferences.edit().putInt(Config.KEY_COLS, 3).putInt(Config.KEY_ROWS, 5).putInt(Config.KEY_FOLDER_BG_ALPHA, 0);
            for (String str : BOOL_KEYS) {
                editorPutInt.putBoolean(str, true);
            }
            ALog.log("写入默认配置 commit=" + editorPutInt.commit() + " -> " + sharedPreferences.getAll());
        } catch (Throwable th) {
            ALog.log("写入默认配置失败: " + th);
        }
    }
}
