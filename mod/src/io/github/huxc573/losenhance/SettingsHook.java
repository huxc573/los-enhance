package io.github.huxc573.losenhance;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import java.io.File;
import java.io.FileOutputStream;

/* JADX INFO: loaded from: classes.dex */
public final class SettingsHook {
    public static final String BEACON_KEY = "losenhance_settings_hook";
    public static final String EXTRA_MARKER = "losenhance:show_running_services";
    private static final String EXTRA_SHOW_FRAGMENT = ":settings:show_fragment";
    private static final String EXTRA_SHOW_FRAGMENT_ARGS = ":settings:show_fragment_args";
    private static final String FRAGMENT_RUNNING_SERVICES = "com.android.settings.applications.RunningServices";
    private static final String HOST_ACTIVITY = "com.android.settings.Settings$RunningServicesActivity";
    private static final long LOG_MAX = 65536;
    private static final String LOG_PATH = "/data/data/com.android.settings/files/losenhance_settings.log";
    private static final String SETTINGS_ACTIVITY = "com.android.settings.SettingsActivity";
    private static volatile boolean sBeaconWritten;

    private SettingsHook() {
    }

    public static void install(ClassLoader classLoader) {
        log("=== install start ===");
        hookGetIntent(classLoader);
        hookOnCreateForBeacon(classLoader);
        log("=== install done ===");
    }

    private static void hookGetIntent(ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass(SETTINGS_ACTIVITY, classLoader), "getIntent", new Xp.Hook() { // from class: io.github.huxc573.losenhance.SettingsHook.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        SettingsHook.rewrite(hookParam.getResult());
                    } catch (Throwable th) {
                        SettingsHook.log("rewrite fail: " + th);
                    }
                }
            });
            log("hooked com.android.settings.SettingsActivity.getIntent");
        } catch (Throwable th) {
            log("hook getIntent fail: " + th);
        }
    }

    private static void hookOnCreateForBeacon(ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass(SETTINGS_ACTIVITY, classLoader), "onCreate", new Xp.Hook() { // from class: io.github.huxc573.losenhance.SettingsHook.2
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    if (!SettingsHook.sBeaconWritten && (hookParam.thisObject instanceof Context)) {
                        boolean unused = SettingsHook.sBeaconWritten = true;
                        SettingsHook.writeBeacon((Context) hookParam.thisObject);
                    }
                }
            });
        } catch (Throwable th) {
            log("hook onCreate fail: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void rewrite(Object obj) {
        if (!(obj instanceof Intent)) {
            return;
        }
        Intent intent = (Intent) obj;
        if (!intent.getBooleanExtra(EXTRA_MARKER, false) || FRAGMENT_RUNNING_SERVICES.equals(intent.getStringExtra(EXTRA_SHOW_FRAGMENT))) {
            return;
        }
        intent.putExtra(EXTRA_SHOW_FRAGMENT, FRAGMENT_RUNNING_SERVICES);
        intent.removeExtra(EXTRA_SHOW_FRAGMENT_ARGS);
        log("getIntent -> show_fragment=com.android.settings.applications.RunningServices");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void writeBeacon(Context context) {
        try {
            long jCurrentTimeMillis = System.currentTimeMillis() / 1000;
            Settings.Global.putString(context.getContentResolver(), BEACON_KEY, String.valueOf(jCurrentTimeMillis));
            log("beacon written " + jCurrentTimeMillis);
        } catch (Throwable th) {
            log("beacon fail: " + th);
        }
    }

    public static boolean isReady(Context context) {
        if (context == null) {
            return false;
        }
        try {
            String string = Settings.Global.getString(context.getContentResolver(), BEACON_KEY);
            return string != null && string.length() > 0;
        } catch (Throwable th) {
            return false;
        }
    }

    public static Intent buildIntent() {
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.setClassName("com.android.settings", HOST_ACTIVITY);
        intent.addCategory("android.intent.category.DEFAULT");
        intent.setFlags(335544320);
        intent.putExtra(EXTRA_MARKER, true);
        return intent;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String str) {
        try {
            File file = new File("/data/data/com.android.settings/files");
            if (!file.exists()) {
                file.mkdirs();
            }
            File file2 = new File(file, "losenhance_settings.log");
            if (file2.length() > LOG_MAX) {
                File file3 = new File(file, "losenhance_settings.log.1");
                if (file3.exists()) {
                    file3.delete();
                }
                file2.renameTo(file3);
            }
            FileOutputStream fileOutputStream = new FileOutputStream(file2, true);
            fileOutputStream.write((System.currentTimeMillis() + " " + str + "\n").getBytes("UTF-8"));
            fileOutputStream.close();
        } catch (Throwable th) {
        }
    }
}
