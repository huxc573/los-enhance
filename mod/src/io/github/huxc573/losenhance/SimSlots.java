package io.github.huxc573.losenhance;

import android.content.Context;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
final class SimSlots {
    private static final int NAME_MAX = 12;
    private static final long ROOT_TIMEOUT_MS = 2000;

    static final class Slot {
        final int index;
        final String name;

        Slot(int i, String str) {
            this.index = i;
            this.name = str;
        }

        public String toString() {
            return "slot" + this.index + (this.name == null ? "" : "(" + this.name + ")");
        }
    }

    private SimSlots() {
    }

    static List<Slot> detect(Context context) {
        List<Slot> listFromSubscriptionManager = fromSubscriptionManager(context);
        if (!listFromSubscriptionManager.isEmpty()) {
            ALog.log("卡槽：SubscriptionManager -> " + listFromSubscriptionManager);
            return listFromSubscriptionManager;
        }
        List<Slot> listFromSimState = fromSimState(context);
        if (listFromSimState != null) {
            ALog.log("卡槽：getSimState -> " + (listFromSimState.isEmpty() ? "没有插卡的槽位" : listFromSimState.toString()));
            return listFromSimState;
        }
        List<Slot> listFromRoot = fromRoot();
        ALog.log("卡槽：root -> " + (listFromRoot.isEmpty() ? "读不到" : listFromRoot.toString()));
        return listFromRoot;
    }

    private static List<Slot> fromSubscriptionManager(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            SubscriptionManager subscriptionManager = (SubscriptionManager) context.getSystemService("telephony_subscription_service");
            if (subscriptionManager == null) {
                ALog.log("卡槽：没有 SubscriptionManager");
                return arrayList;
            }
            List<SubscriptionInfo> activeSubscriptionInfoList = subscriptionManager.getActiveSubscriptionInfoList();
            if (activeSubscriptionInfoList == null) {
                ALog.log("卡槽：活动订阅列表为 null（缺 READ_PHONE_STATE？）");
                return arrayList;
            }
            for (SubscriptionInfo subscriptionInfo : activeSubscriptionInfoList) {
                int simSlotIndex = subscriptionInfo.getSimSlotIndex();
                if (simSlotIndex >= 0 && simSlotIndex < 4) {
                    add(arrayList, simSlotIndex, clean(subscriptionInfo.getDisplayName()));
                }
            }
            return arrayList;
        } catch (Throwable th) {
            ALog.log("卡槽：活动订阅列表读不到 " + th);
            return new ArrayList<>();
        }
    }

    private static List<Slot> fromSimState(Context context) {
        try {
            TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService("phone");
            if (telephonyManager == null) {
                return null;
            }
            int activeModemCount = telephonyManager.getActiveModemCount();
            if (activeModemCount <= 0) {
                activeModemCount = telephonyManager.getPhoneCount();
            }
            if (activeModemCount <= 0) {
                return null;
            }
            if (activeModemCount > 4) {
                activeModemCount = 4;
            }
            ArrayList arrayList = new ArrayList();
            int i = 0;
            for (int i2 = 0; i2 < activeModemCount; i2++) {
                int simState = telephonyManager.getSimState(i2);
                if (simState == 0) {
                    i++;
                } else if (simState != 1) {
                    add(arrayList, i2, null);
                }
            }
            if (arrayList.isEmpty() && i == activeModemCount) {
                return null;
            }
            return arrayList;
        } catch (Throwable th) {
            ALog.log("卡槽：getSimState 读不到 " + th);
            return null;
        }
    }

    private static List<Slot> fromRoot() {
        int iIntAt;
        ArrayList arrayList = new ArrayList();
        String strRoot = root("dumpsys isub");
        if (strRoot == null || strRoot.length() == 0) {
            return arrayList;
        }
        int iIndexOf = strRoot.indexOf("Active subscriptions:");
        if (iIndexOf >= 0) {
            int iIndexOf2 = strRoot.indexOf("\n\n", iIndexOf);
            strRoot = iIndexOf2 > iIndexOf ? strRoot.substring(iIndexOf, iIndexOf2) : strRoot.substring(iIndexOf);
        }
        for (String str : strRoot.split("\n")) {
            int iIndexOf3 = str.indexOf("simSlotIndex=");
            if (iIndexOf3 >= 0 && (iIntAt = intAt(str, iIndexOf3 + "simSlotIndex=".length())) >= 0 && iIntAt < 4) {
                String strValueAt = valueAt(str, "displayName=");
                if (strValueAt == null) {
                    strValueAt = valueAt(str, "carrierName=");
                }
                add(arrayList, iIntAt, clean(strValueAt));
            }
        }
        return arrayList;
    }

    private static void add(List<Slot> list, int i, String str) {
        Iterator<Slot> it = list.iterator();
        while (it.hasNext()) {
            if (it.next().index == i) {
                return;
            }
        }
        list.add(new Slot(i, str));
        Collections.sort(list, new Comparator<Slot>() { // from class: io.github.huxc573.losenhance.SimSlots.1
            @Override // java.util.Comparator
            public int compare(Slot slot, Slot slot2) {
                return slot.index - slot2.index;
            }
        });
    }

    private static String clean(CharSequence charSequence) {
        if (charSequence == null) {
            return null;
        }
        String strTrim = charSequence.toString().trim();
        if (strTrim.length() == 0 || "null".equalsIgnoreCase(strTrim) || strTrim.length() > NAME_MAX) {
            return null;
        }
        return strTrim;
    }

    private static int intAt(String str, int i) {
        while (i < str.length() && (str.charAt(i) < '0' || str.charAt(i) > '9')) {
            if (str.charAt(i) == ' ' || str.charAt(i) == ',' || str.charAt(i) == ']') {
                return -1;
            }
            i++;
        }
        int i2 = i;
        while (i2 < str.length() && str.charAt(i2) >= '0' && str.charAt(i2) <= '9') {
            i2++;
        }
        if (i2 == i) {
            return -1;
        }
        try {
            return Integer.parseInt(str.substring(i, i2));
        } catch (Throwable th) {
            return -1;
        }
    }

    private static String valueAt(String str, String str2) {
        int iIndexOf = str.indexOf(str2);
        if (iIndexOf < 0) {
            return null;
        }
        int length = iIndexOf + str2.length();
        int i = length;
        while (i < str.length() && str.charAt(i) != ' ' && str.charAt(i) != ']') {
            i++;
        }
        if (i > length) {
            return str.substring(length, i);
        }
        return null;
    }

    private static String root(String str) {
        Process processExec;
        try {
            processExec = Runtime.getRuntime().exec(new String[]{"su", "-c", str});
            try {
                final InputStream inputStream = processExec.getInputStream();
                final StringBuilder sb = new StringBuilder();
                Thread thread = new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.SimSlots.2
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            byte[] bArr = new byte[8192];
                            while (true) {
                                int i = inputStream.read(bArr);
                                if (i > 0) {
                                    sb.append(new String(bArr, 0, i, "UTF-8"));
                                } else {
                                    return;
                                }
                            }
                        } catch (Throwable th) {
                        }
                    }
                });
                thread.setDaemon(true);
                thread.start();
                thread.join(ROOT_TIMEOUT_MS);
                if (thread.isAlive()) {
                    ALog.log("卡槽：root 命令超时");
                    if (processExec != null) {
                        try {
                            processExec.destroy();
                        } catch (Throwable th) {
                        }
                    }
                    return null;
                }
                processExec.waitFor();
                String string = sb.toString();
                if (processExec != null) {
                    try {
                        processExec.destroy();
                    } catch (Throwable th2) {
                    }
                }
                return string;
            } catch (Throwable th3) {
                try {
                    ALog.log("卡槽：root 命令失败 " + th3);
                    return null;
                } finally {
                    if (processExec != null) {
                        try {
                            processExec.destroy();
                        } catch (Throwable th4) {
                        }
                    }
                }
            }
        } catch (Throwable th5) {
            ALog.log("卡槽：执行失败 " + th5);
            return null;
        }
    }
}
