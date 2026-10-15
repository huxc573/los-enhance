package io.github.huxc573.losenhance;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/* JADX INFO: loaded from: classes.dex */
public final class BgWhitelist {
    private static final long INTERVAL_MS = 3000;
    private static final String LEGACY_REQ = "/data/data/com.android.launcher3/files/losenhance_bg_req.txt";
    private static final String LOG_PATH = "/data/system/los_enhance_bg.log";
    public static final String SETTING_KEY = "losenhance_bg_req";
    private static final Map<String, Boolean> sApplied = new HashMap();
    private static boolean sExecWorks = true;
    private static String sLastRaw;
    private static boolean sLegacyLogged;
    private static Object sPowerExemption;
    private static Object sResolver;
    private static volatile boolean sStarted;
    private static int sTicks;

    private BgWhitelist() {
    }

    public static void start() {
        if (sStarted) {
            return;
        }
        sStarted = true;
        Thread thread = new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.BgWhitelist.1
            /* JADX INFO: Infinite loop detected, blocks: 10, insns: 0 */
            @Override // java.lang.Runnable
            public void run() {
                BgWhitelist.log("=== bg whitelist watcher start (vc42: Settings.Global key=losenhance_bg_req) ===");
                while (true) {
                    try {
                        Thread.sleep(BgWhitelist.INTERVAL_MS);
                        BgWhitelist.tick();
                    } catch (Throwable th) {
                        BgWhitelist.log("tick err " + th);
                    }
                }
            }
        }, "los-enhance-bg");
        thread.setDaemon(true);
        thread.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void tick() {
        boolean z = true;
        sTicks++;
        String setting = readSetting();
        if (setting == null) {
            setting = readLegacy();
        }
        int i = sTicks;
        if (i == 1 || i % 20 == 0) {
            log("tick " + sTicks + " req=" + (setting == null ? "null" : setting.replace('\n', ' ').replace(';', ' ')));
        }
        if (setting == null || setting.equals(sLastRaw)) {
            return;
        }
        sLastRaw = setting;
        Map<String, Boolean> map = parse(setting);
        for (Map.Entry<String, Boolean> entry : map.entrySet()) {
            String key = entry.getKey();
            boolean zBooleanValue = entry.getValue().booleanValue();
            Map<String, Boolean> map2 = sApplied;
            Boolean bool = map2.get(key);
            if (bool == null || bool.booleanValue() != zBooleanValue) {
                if (apply(key, zBooleanValue)) {
                    map2.put(key, Boolean.valueOf(zBooleanValue));
                } else {
                    z = false;
                }
            }
        }
        ArrayList<String> arrayList = new ArrayList();
        for (String str : sApplied.keySet()) {
            if (!map.containsKey(str)) {
                arrayList.add(str);
            }
        }
        for (String str2 : arrayList) {
            if (apply(str2, false)) {
                sApplied.remove(str2);
            } else {
                z = false;
            }
        }
        log("tick " + sTicks + " done want=" + map.size() + " applied=" + sApplied.size() + " allOk=" + z);
        if (!z) {
            sLastRaw = null;
        }
    }

    private static Map<String, Boolean> parse(String str) {
        char cCharAt;
        HashMap map = new HashMap();
        for (String str2 : str.split("[\\n;,]+")) {
            String strTrim = str2.trim();
            if (strTrim.length() >= 2 && ((cCharAt = strTrim.charAt(0)) == '+' || cCharAt == '-')) {
                String strTrim2 = strTrim.substring(1).trim();
                if (strTrim2.length() > 0) {
                    map.put(strTrim2, Boolean.valueOf(cCharAt == '+'));
                }
            }
        }
        return map;
    }

    private static Object systemContext() throws Throwable {
        Object objCallStaticMethod = Xp.callStaticMethod(Xp.findClass("android.app.ActivityThread", null), "currentActivityThread", new Object[0]);
        if (objCallStaticMethod == null) {
            throw new IllegalStateException("ActivityThread.currentActivityThread() == null");
        }
        return Xp.callMethod(objCallStaticMethod, "getSystemContext", new Object[0]);
    }

    private static String readSetting() {
        try {
            if (sResolver == null) {
                sResolver = Xp.callMethod(systemContext(), "getContentResolver", new Object[0]);
                log("content resolver ready=" + (sResolver != null));
            }
            Object objCallStaticMethod = Xp.callStaticMethod(Xp.findClass("android.provider.Settings$Global", null), "getString", sResolver, SETTING_KEY);
            if (objCallStaticMethod == null) {
                return null;
            }
            return String.valueOf(objCallStaticMethod);
        } catch (Throwable th) {
            log("read setting failed: " + th);
            return null;
        }
    }

    private static String readLegacy() {
        BufferedReader bufferedReader;
        File file = new File(LEGACY_REQ);
        try {
            if (!file.exists()) {
                close(null);
                return null;
            }
            StringBuilder sb = new StringBuilder();
            bufferedReader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            while (true) {
                try {
                    String line = bufferedReader.readLine();
                    if (line == null) {
                        break;
                    }
                    sb.append(line).append('\n');
                } catch (Throwable th) {
                    th = th;
                }
            }
            if (!sLegacyLogged) {
                sLegacyLogged = true;
                log("legacy file channel used: " + sb.toString().replace('\n', ' '));
            }
            String string = sb.toString();
            close(bufferedReader);
            return string;
        } catch (Throwable th2) {
            th = th2;
            bufferedReader = null;
        }
        try {
            log("read legacy: " + th);
            return null;
        } finally {
            close(bufferedReader);
        }
    }

    private static boolean apply(String str, boolean z) {
        boolean zApplyInProcess = false;
        if (sExecWorks) {
            boolean zApplyByShell = applyByShell(str, z);
            if (!zApplyByShell) {
                log("shell 通道不可用，改用进程内 API");
                sExecWorks = false;
            }
            zApplyInProcess = zApplyByShell;
        }
        if (!zApplyInProcess) {
            zApplyInProcess = applyInProcess(str, z);
        }
        log("apply " + (z ? "+" : "-") + str + " ok=" + zApplyInProcess);
        return zApplyInProcess;
    }

    private static boolean applyByShell(String str, boolean z) {
        try {
            Process processExec = Runtime.getRuntime().exec(new String[]{"/system/bin/sh", "-c", z ? "cmd deviceidle whitelist +" + str + "; am set-standby-bucket " + str + " active" : "cmd deviceidle whitelist -" + str + "; am set-standby-bucket " + str + " rare"});
            String all = readAll(processExec.getInputStream());
            String all2 = readAll(processExec.getErrorStream());
            int iWaitFor = processExec.waitFor();
            log("  shell exit=" + iWaitFor + (all.length() > 0 ? " out=" + all.trim() : "") + (all2.length() > 0 ? " err=" + all2.trim() : ""));
            return iWaitFor == 0;
        } catch (Throwable th) {
            log("  shell failed: " + th);
            return false;
        }
    }

    private static boolean applyInProcess(String str, boolean z) {
        try {
            if (sPowerExemption == null) {
                sPowerExemption = Xp.newInstance(Xp.findClass("android.os.PowerExemptionManager", null), systemContext());
                log("PowerExemptionManager ready=" + (sPowerExemption != null));
            }
            Xp.callMethod(sPowerExemption, z ? "addToPermanentAllowList" : "removeFromPermanentAllowList", str);
            return true;
        } catch (Throwable th) {
            log("  in-process failed: " + th);
            return false;
        }
    }

    private static String readAll(InputStream inputStream) {
        StringBuilder sb = new StringBuilder();
        try {
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
            while (true) {
                String line = bufferedReader.readLine();
                if (line == null) {
                    break;
                }
                sb.append(line).append(' ');
            }
            bufferedReader.close();
        } catch (Throwable th) {
        }
        return sb.toString();
    }

    private static void close(BufferedReader bufferedReader) {
        if (bufferedReader != null) {
            try {
                bufferedReader.close();
            } catch (Throwable th) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String str) {
        try {
            L.log("LOSEnhance(sys): bg " + str);
        } catch (Throwable th) {
        }
        try {
            File file = new File(LOG_PATH);
            if (file.length() > 262144) {
                file.delete();
            }
            OutputStreamWriter outputStreamWriter = new OutputStreamWriter(new FileOutputStream(file, true), "UTF-8");
            outputStreamWriter.write(System.currentTimeMillis() + " " + str + "\n");
            outputStreamWriter.close();
        } catch (Throwable th2) {
        }
    }
}
