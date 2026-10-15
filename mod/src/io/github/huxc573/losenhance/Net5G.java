package io.github.huxc573.losenhance;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import java.io.File;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/* JADX INFO: loaded from: classes.dex */
public final class Net5G {
    private static final long FALLBACK_NR_BIT = 524288;
    private static final long INTERVAL_MS = 3000;
    public static final String KEY_DEVICE_CAP = "losenhance_5g_caps";
    private static final long LOG_MAX = 262144;
    private static final String LOG_PATH = "/data/data/com.android.systemui/files/losenhance_net.log";
    private static final int REASON_USER = 0;
    private static volatile Object sContext;
    private static int sFailLogs;
    private static String sLastDesired;
    private static long sNrBit;
    private static volatile boolean sStarted;
    private static int sTicks;

    private Net5G() {
    }

    public static void install(ClassLoader classLoader) {
        String[] strArr = {"com.android.systemui.SystemUIService", "com.android.systemui.SystemUIApplication"};
        int i = 0;
        for (int i2 = 0; i2 < 2; i2++) {
            final String str = strArr[i2];
            Class<?> clsFindClassIfExists = Xp.findClassIfExists(str, classLoader);
            if (clsFindClassIfExists == null) {
                log("入口不存在: " + str);
            } else {
                try {
                    Xp.hookAllMethods(clsFindClassIfExists, "onCreate", new Xp.Hook() { // from class: io.github.huxc573.losenhance.Net5G.1
                        @Override // io.github.huxc573.losenhance.Xp.Hook
                        protected void after(Xp.HookParam hookParam) {
                            Net5G.start(hookParam.thisObject, str);
                        }
                    });
                    log("hooked " + str + ".onCreate");
                    i++;
                } catch (Throwable th) {
                    log("hook " + str + " 失败: " + th);
                }
            }
        }
        log(i > 0 ? "=== 关闭 5G 已就绪，等 SystemUI 入口回调 ===" : "!!! 没有可用的 SystemUI 入口，关闭 5G 不会启动");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void start(Object obj, String str) {
        if (sStarted) {
            return;
        }
        sStarted = true;
        sContext = obj;
        log("=== 关闭 5G watcher start（from=" + str + "，每 " + INTERVAL_MS + "ms 读一次设置）===");
        Thread thread = new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.Net5G.2
            /* JADX INFO: Infinite loop detected, blocks: 9, insns: 0 */
            @Override // java.lang.Runnable
            public void run() {
                while (true) {
                    try {
                        Thread.sleep(Net5G.INTERVAL_MS);
                        Net5G.tick();
                    } catch (Throwable th) {
                        Net5G.log("tick 异常 " + th);
                    }
                }
            }
        }, "losenhance-net5g");
        thread.setDaemon(true);
        thread.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void tick() {
        sTicks++;
        String desired = readDesired();
        if (desired == null) {
            if (sTicks % 20 == 1) {
                log("tick " + sTicks + " 设置读不到，跳过");
                return;
            }
            return;
        }
        if (desired.equals(sLastDesired)) {
            if (sTicks % 20 == 0) {
                log("tick " + sTicks + " desired=" + desired + " 无变化");
                return;
            }
            return;
        }
        boolean z = sLastDesired == null;
        if (z || sTicks % 100 == 0) {
            publishCapability();
        }
        Map<Integer, Integer> mapSlotSubIds = slotSubIds();
        if (mapSlotSubIds.isEmpty()) {
            if (sTicks % 20 == 1) {
                log("tick " + sTicks + " 还没有活动 SIM → 等就绪（desired=" + desired + "）");
                return;
            }
            return;
        }
        boolean zApplyAll = applyAll(desired, mapSlotSubIds);
        log((z ? "按设置落地" : "开关变化") + " desired=" + desired + " ok=" + zApplyAll);
        if (zApplyAll) {
            sLastDesired = desired;
            sFailLogs = 0;
            return;
        }
        int i = sFailLogs + 1;
        sFailLogs = i;
        if (i <= 3 || i % 20 == 0) {
            log("落地未全部成功（第 " + sFailLogs + " 次）→ 继续重试");
        }
    }

    private static boolean applyAll(String str, Map<Integer, Integer> map) {
        String[] strArrSplit = str.split(",");
        log("活动订阅：" + describe(map));
        boolean z = true;
        for (int i = 0; i < strArrSplit.length; i++) {
            String strTrim = strArrSplit[i].trim();
            if (!"x".equals(strTrim)) {
                Integer num = map.get(Integer.valueOf(i));
                if (num == null) {
                    log("slot " + i + " 没有活动 SIM → 跳过");
                } else if (!applySlot(i, "1".equals(strTrim), num.intValue())) {
                    z = false;
                }
            }
        }
        return z;
    }

    private static void publishCapability() {
        try {
            Context context = (Context) sContext;
            long jLongValue = ((Long) Xp.callMethod(context.getSystemService("phone"), "getSupportedRadioAccessFamily", new Object[0])).longValue();
            boolean z = (nrBit() & jLongValue) != 0;
            Settings.Global.putString(context.getContentResolver(), KEY_DEVICE_CAP, z ? "nr=1" : "nr=0");
            log("设备 5G 能力：supportedRadioAccessFamily=0x" + Long.toHexString(jLongValue) + " → nr=" + z);
        } catch (Throwable th) {
            log("读取 5G 能力失败: " + th);
        }
    }

    private static boolean applySlot(int i, boolean z, int i2) {
        try {
            Object objCallMethod = Xp.callMethod(((Context) sContext).getSystemService("phone"), "createForSubscriptionId", Integer.valueOf(i2));
            long jNrBit = nrBit();
            long jLongValue = ((Long) Xp.callMethod(objCallMethod, "getAllowedNetworkTypesForReason", 0)).longValue();
            long j = z ? (~jNrBit) & jLongValue : jLongValue | jNrBit;
            if (j == jLongValue) {
                log("slot " + i + " subId=" + i2 + " 已经" + (z ? "关闭" : "允许") + " 5G（mask=0x" + Long.toHexString(jLongValue) + "）→ 无需改动");
                return true;
            }
            Xp.callMethod(objCallMethod, "setAllowedNetworkTypesForReason", 0, Long.valueOf(j));
            long jLongValue2 = ((Long) Xp.callMethod(objCallMethod, "getAllowedNetworkTypesForReason", 0)).longValue();
            boolean z2 = (jLongValue2 & jNrBit) != 0;
            log("slot " + i + " subId=" + i2 + " " + (z ? "关闭" : "恢复") + " 5G：mask 0x" + Long.toHexString(jLongValue) + " -> 0x" + Long.toHexString(jLongValue2) + "（nr=0x" + Long.toHexString(jNrBit) + "）verify=" + (z2 != z));
            return z2 != z;
        } catch (Throwable th) {
            log("slot " + i + " subId=" + i2 + " " + (z ? "关闭" : "恢复") + " 5G 失败: " + th);
            return false;
        }
    }

    private static String readDesired() {
        try {
            SharedPreferences remotePreferences = Xp.api().getRemotePreferences(Config.PREFS_NAME);
            if (remotePreferences == null) {
                return null;
            }
            Map<String, ?> all = remotePreferences.getAll();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                Object obj = all == null ? null : all.get(Config.fiveGOffKey(i));
                if (obj instanceof Boolean) {
                    sb.append(((Boolean) obj).booleanValue() ? '1' : '0');
                } else {
                    sb.append('x');
                }
            }
            return sb.toString();
        } catch (Throwable th) {
            return null;
        }
    }

    private static Map<Integer, Integer> slotSubIds() {
        HashMap map = new HashMap();
        try {
            List<SubscriptionInfo> activeSubscriptionInfoList = ((SubscriptionManager) ((Context) sContext).getSystemService("telephony_subscription_service")).getActiveSubscriptionInfoList();
            if (activeSubscriptionInfoList != null) {
                for (SubscriptionInfo subscriptionInfo : activeSubscriptionInfoList) {
                    map.put(Integer.valueOf(subscriptionInfo.getSimSlotIndex()), Integer.valueOf(subscriptionInfo.getSubscriptionId()));
                }
            }
        } catch (Throwable th) {
            log("读取活动订阅失败: " + th);
        }
        return map;
    }

    private static String describe(Map<Integer, Integer> map) {
        if (map.isEmpty()) {
            return "（空）";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Integer, Integer> entry : map.entrySet()) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append("slot").append(entry.getKey()).append('=').append(entry.getValue());
        }
        return sb.toString();
    }

    private static long nrBit() {
        long j = sNrBit;
        if (j != 0) {
            return j;
        }
        try {
            Object obj = Xp.findField(Xp.findClass("android.telephony.TelephonyManager", null), "NETWORK_TYPE_BITMASK_NR").get(null);
            if (obj instanceof Long) {
                sNrBit = ((Long) obj).longValue();
            }
        } catch (Throwable th) {
        }
        if (sNrBit == 0) {
            sNrBit = FALLBACK_NR_BIT;
        }
        return sNrBit;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String str) {
        Xp.fw("LOSEnhance(5G): " + str);
        try {
            File file = new File(LOG_PATH);
            File parentFile = file.getParentFile();
            if (parentFile != null && !parentFile.isDirectory()) {
                parentFile.mkdirs();
            }
            if (file.length() > LOG_MAX) {
                File file2 = new File("/data/data/com.android.systemui/files/losenhance_net.log.1");
                if (file2.exists()) {
                    file2.delete();
                }
                file.renameTo(file2);
            }
            FileOutputStream fileOutputStream = new FileOutputStream(file, true);
            fileOutputStream.write((System.currentTimeMillis() + " " + str + "\n").getBytes("UTF-8"));
            fileOutputStream.close();
        } catch (Throwable th) {
        }
    }
}
