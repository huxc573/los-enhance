package io.github.huxc573.losenhance;

import android.content.Context;
import android.content.Intent;
import java.util.concurrent.TimeUnit;

/* JADX INFO: loaded from: classes.dex */
final class RunningServices {
    static final String FRAGMENT = "com.android.settings.applications.RunningServices";
    static final String MODULE_PKG = "io.github.huxc573.losenhance";
    private static final String PROXY_ACTIVITY = "io.github.huxc573.losenhance.OpenServicesActivity";
    private static final String SHELL_ACTIVITY = "com.android.settings.Settings$RunningServicesActivity";
    private static final long SU_TIMEOUT_SEC = 3;
    private static volatile boolean sLastHookReady = true;

    private RunningServices() {
    }

    static boolean lastHookReady() {
        return sLastHookReady;
    }

    static String open(Context context) {
        String strTryRoot;
        String strTryStartMarked = tryStartMarked(context);
        if (strTryStartMarked == null) {
            sLastHookReady = SettingsHook.isReady(context);
            return null;
        }
        String strDelegateToModule = delegateToModule(context);
        if (strDelegateToModule == null || (strTryRoot = tryRoot()) == null) {
            return null;
        }
        return strTryStartMarked + "；" + strDelegateToModule + "；本进程 su 也不行（" + strTryRoot + "）";
    }

    private static String tryStartMarked(Context context) {
        if (context == null) {
            return "没有 Context";
        }
        try {
            context.startActivity(SettingsHook.buildIntent());
            return null;
        } catch (Throwable th) {
            return "启动设置失败: " + th;
        }
    }

    private static String delegateToModule(Context context) {
        if (context == null) {
            return "没有 Context，无法转交";
        }
        try {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.setClassName("io.github.huxc573.losenhance", PROXY_ACTIVITY);
            intent.addCategory("android.intent.category.DEFAULT");
            intent.setFlags(335609856);
            context.startActivity(intent);
            return null;
        } catch (Throwable th) {
            return "转交本应用失败: " + th;
        }
    }

    private static String fallbackAllApps(Context context, String str) {
        if (context == null) {
            return str;
        }
        try {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.setClassName("com.android.settings", SHELL_ACTIVITY);
            intent.addCategory("android.intent.category.DEFAULT");
            intent.setFlags(335544320);
            context.startActivity(intent);
            return "无 root，退成「所有应用」列表（" + str + "）";
        } catch (Throwable th) {
            return str + "; 兜底也失败: " + th;
        }
    }

    private static String tryRoot() {
        try {
            Process processExec = Runtime.getRuntime().exec(new String[]{"su", "-c", "am start -n com.android.settings/.SubSettings --es ':settings:show_fragment' com.android.settings.applications.RunningServices"});
            if (!processExec.waitFor(SU_TIMEOUT_SEC, TimeUnit.SECONDS)) {
                return "su 超时（授权框没处理？）";
            }
            int iExitValue = processExec.exitValue();
            if (iExitValue == 0) {
                return null;
            }
            return "su 退出码 " + iExitValue;
        } catch (Throwable th) {
            return String.valueOf(th);
        }
    }
}
