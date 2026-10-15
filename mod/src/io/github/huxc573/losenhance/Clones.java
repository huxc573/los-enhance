package io.github.huxc573.losenhance;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* JADX INFO: loaded from: classes.dex */
public final class Clones {
    public static final String APP_CLONE_LABEL_KEY = "appclone_lable";
    private static final int AUTO_ID_END = 999;
    public static final int AUTO_ID_START = 900;
    public static final String CLONE_TYPE = "android.os.usertype.profile.CLONE";
    public static final String MODULE_PKG = "io.github.huxc573.losenhance";
    private static final long TIMEOUT_SEC = 25;
    private static final String USERS_DIR = "/data/system/users/";
    public static final String WECHAT = "com.tencent.mm";
    private static final Pattern SAFE_NAME = Pattern.compile("[^\\p{L}\\p{N}_-]");
    private static final String[] NAME_POOL = {"工作", "生活", "备用", "家庭", "个人", "娱乐"};
    public static final String[] REQUIRED_CLONE = {"com.android.permissioncontroller", "com.android.printspooler", "com.google.android.webview", "com.android.webview", "com.google.android.permissioncontroller", "com.motorola.cli.settings", "com.android.ExternalDisplayLauncher"};
    private static final String[] HIDDEN_LAUNCHER_COMPONENTS = new String[0];
    private static final String[] BLACKLIST_CLONE = new String[0];

    private Clones() {
    }

    public static final class Profile {
        public final boolean clone;
        public final int id;
        public int installedCount;
        public final String name;
        public int parentId = -1;
        public final boolean running;
        public boolean wechatInstalled;

        Profile(int i, String str, boolean z, boolean z2) {
            this.id = i;
            this.name = str;
            this.clone = z;
            this.running = z2;
        }

        public String label() {
            String str = this.name;
            return (str == null || str.length() == 0 || "null".equals(this.name)) ? "用户 " + this.id : this.name;
        }
    }

    public static final class Out {
        public final int code;
        public final String text;

        Out(int i, String str) {
            this.code = i;
            this.text = str;
        }

        public boolean ok() {
            return this.code == 0;
        }

        public String brief() {
            String str = this.text;
            if (str == null) {
                return "";
            }
            String[] strArrSplit = str.split("\n");
            for (int length = strArrSplit.length - 1; length >= 0; length--) {
                String strTrim = strArrSplit[length].trim();
                if (strTrim.length() > 0) {
                    return strTrim;
                }
            }
            return "";
        }
    }

    private static String brief(String str) {
        if (str == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length() && sb.length() < 160; i++) {
            char cCharAt = str.charAt(i);
            if (!((cCharAt >= ' ' && cCharAt < 127) || (cCharAt >= 19968 && cCharAt <= 40959))) {
                cCharAt = '.';
            }
            sb.append(cCharAt);
        }
        return sb.toString() + (str.length() > 160 ? "…(共 " + str.length() + " 字符)" : "");
    }

    public static Out run(String str) {
        try {
            Process processExec = Runtime.getRuntime().exec(new String[]{"su", "-c", str});
            String all = readAll(processExec.getInputStream());
            String all2 = readAll(processExec.getErrorStream());
            if (!processExec.waitFor(TIMEOUT_SEC, TimeUnit.SECONDS)) {
                processExec.destroy();
                ALog.log("Clones.run 超时: " + str);
                return new Out(-1, "su 超时（25s）：" + str);
            }
            int iExitValue = processExec.exitValue();
            StringBuilder sb = new StringBuilder();
            if (all == null) {
                all = "";
            }
            StringBuilder sbAppend = sb.append(all);
            if (all2 == null || all2.length() == 0) {
                all2 = "";
            }
            String string = sbAppend.append(all2).toString();
            ALog.log("Clones.run code=" + iExitValue + " cmd=" + str + " out=" + brief(string));
            return new Out(iExitValue, string);
        } catch (Throwable th) {
            ALog.log("Clones.run 异常: " + str + " -> " + th);
            return new Out(-1, String.valueOf(th));
        }
    }

    private static String readAll(InputStream inputStream) {
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[4096];
            while (true) {
                int i = inputStream.read(bArr);
                if (i > 0) {
                    byteArrayOutputStream.write(bArr, 0, i);
                } else {
                    inputStream.close();
                    return new String(byteArrayOutputStream.toByteArray(), "UTF-8");
                }
            }
        } catch (Throwable th) {
            return "";
        }
    }

    private static String oneLine(String str) {
        if (str == null) {
            return "";
        }
        return str.replace("\n", " | ").trim();
    }

    public static String cloningEnabled() {
        Out outRun = run("cmd overlay lookup android android:bool/config_enableAppCloningBuildingBlocks");
        if (!outRun.ok()) {
            return "读取失败：" + outRun.brief();
        }
        return outRun.brief();
    }

    public static int maxPerParent() {
        Out outRun = run("dumpsys user");
        if (!outRun.ok()) {
            return -1;
        }
        int iIndexOf = outRun.text == null ? -1 : outRun.text.indexOf("android.os.usertype.profile.CLONE:");
        if (iIndexOf < 0) {
            return -1;
        }
        Matcher matcher = Pattern.compile("mMaxAllowedPerParent:\\s*(\\d+)").matcher(outRun.text.substring(iIndexOf));
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (Throwable th) {
            }
        }
        return -1;
    }

    public static List<Profile> list(List<String> list) {
        int i;
        ArrayList arrayList = new ArrayList();
        Out outRun = run("pm list users");
        if (!outRun.ok()) {
            if (list != null) {
                list.add("pm list users 失败：" + outRun.brief());
            }
            return arrayList;
        }
        Matcher matcher = Pattern.compile("UserInfo\\{(\\d+):([^:]*):[0-9a-fA-F]+\\}([^\\n]*)").matcher(outRun.text);
        ArrayList<Profile> arrayList2 = new ArrayList();
        while (true) {
            if (!matcher.find()) {
                break;
            }
            arrayList2.add(new Profile(Integer.parseInt(matcher.group(1)), matcher.group(2), false, matcher.group(3) != null && matcher.group(3).contains("running")));
        }
        Out outRun2 = run("dumpsys user");
        HashSet hashSet = new HashSet();
        if (outRun2.ok() && outRun2.text != null) {
            Matcher matcher2 = Pattern.compile("UserInfo\\{(\\d+):[^\\n]*<removing>").matcher(outRun2.text);
            while (matcher2.find()) {
                hashSet.add(Integer.valueOf(Integer.parseInt(matcher2.group(1))));
            }
        }
        for (Profile profile : arrayList2) {
            if (outRun2.ok()) {
                Matcher matcher3 = Pattern.compile("UserInfo\\{" + profile.id + ":[^\\n]*?parentId=(\\d+)").matcher(outRun2.text);
                if (matcher3.find()) {
                    profile.parentId = Integer.parseInt(matcher3.group(1));
                }
            }
        }
        for (Profile profile2 : arrayList2) {
            if (profile2.id != 0) {
                if (hashSet.contains(Integer.valueOf(profile2.id))) {
                    ALog.log("Clones.list 跳过正在删除的用户 " + profile2.id);
                } else {
                    Out outRun3 = run("cat /data/system/users/" + profile2.id + ".xml");
                    if (!(outRun3.ok() && outRun3.text != null && outRun3.text.contains(CLONE_TYPE))) {
                        ALog.log("Clones.list 跳过非分身用户 " + profile2.id + "（xml 读取 " + (outRun3.ok() ? "成功" : "失败") + "）");
                    } else {
                        Out outRun4 = run("pm list packages --user " + profile2.id + " -3");
                        Profile profile3 = new Profile(profile2.id, profile2.name, true, profile2.running);
                        profile3.parentId = profile2.parentId;
                        if (outRun4.text == null) {
                            i = 0;
                        } else {
                            i = 0;
                            for (String str : outRun4.text.split("\n")) {
                                String strTrim = str.trim();
                                if (strTrim.startsWith("package:")) {
                                    i++;
                                    if (strTrim.contains(WECHAT)) {
                                        profile3.wechatInstalled = true;
                                    }
                                }
                            }
                        }
                        profile3.installedCount = i;
                        arrayList.add(profile3);
                    }
                }
            }
        }
        ALog.log("Clones.list -> " + arrayList.size() + " 个分身" + ((list == null || list.isEmpty()) ? "" : " 错误=" + list.get(0)));
        return arrayList;
    }

    public static String sanitizeName(String str) {
        if (str == null) {
            return "";
        }
        String strReplaceAll = SAFE_NAME.matcher(str.trim()).replaceAll("");
        if (strReplaceAll.length() > 24) {
            return strReplaceAll.substring(0, 24);
        }
        return strReplaceAll;
    }

    public static Out writeTargetIdRequest(int i) {
        return run("mkdir -p /data/local/tmp/eta; rm -f /data/local/tmp/eta/clone_target_id /data/local/tmp/eta/clone_target_id.used; echo " + i + " > " + CloneIdHook.REQ_FILE + "; chcon u:object_r:system_data_file:s0 " + CloneIdHook.REQ_FILE + " && cat " + CloneIdHook.REQ_FILE);
    }

    public static Out clearTargetIdRequest() {
        return run("rm -f /data/local/tmp/eta/clone_target_id /data/local/tmp/eta/clone_target_id.used");
    }

    public static String nextDefaultName(List<Profile> list) {
        boolean z;
        for (String str : NAME_POOL) {
            if (list != null) {
                Iterator<Profile> it = list.iterator();
                while (true) {
                    if (it.hasNext()) {
                        if (str.equals(it.next().name)) {
                            z = true;
                            break;
                        }
                    } else {
                        z = false;
                        break;
                    }
                }
            } else {
                z = false;
                break;
            }
            if (!z) {
                return str;
            }
        }
        return "用户" + ((list != null ? list.size() : 0) + 2);
    }

    public static int nextFreeCloneId(List<Profile> list) {
        boolean z;
        for (int i = AUTO_ID_START; i <= AUTO_ID_END; i++) {
            if (list != null) {
                Iterator<Profile> it = list.iterator();
                while (true) {
                    if (it.hasNext()) {
                        if (it.next().id == i) {
                            z = true;
                            break;
                        }
                    } else {
                        z = false;
                        break;
                    }
                }
            } else {
                z = false;
                break;
            }
            if (!z) {
                return i;
            }
        }
        return -1;
    }

    public static List<String> systemPackages(int i) {
        ArrayList arrayList = new ArrayList();
        Out outRun = run("pm list packages --user " + i + " -s");
        if (!outRun.ok() || outRun.text == null) {
            return arrayList;
        }
        for (String str : outRun.text.split("\n")) {
            String strTrim = str.trim();
            if (strTrim.startsWith("package:")) {
                arrayList.add(strTrim.substring("package:".length()).trim());
            }
        }
        return arrayList;
    }

    public static List<String> thirdPartyPackages(int i) {
        ArrayList arrayList = new ArrayList();
        Out outRun = run("pm list packages --user " + i + " -3");
        if (!outRun.ok() || outRun.text == null) {
            return arrayList;
        }
        for (String str : outRun.text.split("\n")) {
            String strTrim = str.trim();
            if (strTrim.startsWith("package:")) {
                arrayList.add(strTrim.substring("package:".length()).trim());
            }
        }
        return arrayList;
    }

    public static Set<String> installedPackages(int i) {
        HashSet hashSet = new HashSet();
        Out outRun = run("pm list packages --user " + i);
        if (!outRun.ok() || outRun.text == null) {
            return hashSet;
        }
        for (String str : outRun.text.split("\n")) {
            String strTrim = str.trim();
            if (strTrim.startsWith("package:")) {
                hashSet.add(strTrim.substring("package:".length()).trim());
            }
        }
        return hashSet;
    }

    public static Out requestRename(int i, String str) {
        String strSanitizeName = sanitizeName(str);
        if (strSanitizeName.length() == 0) {
            return new Out(-1, "名字为空（只允许中文、字母、数字、下划线、短横）");
        }
        return run("mkdir -p /data/local/tmp/eta; rm -f " + CloneIdHook.RENAME_FILE + " " + CloneIdHook.RENAME_FILE + ".used; echo '" + i + " " + strSanitizeName + "' > " + CloneIdHook.RENAME_FILE + "; chcon u:object_r:system_data_file:s0 " + CloneIdHook.RENAME_FILE + " && cat " + CloneIdHook.RENAME_FILE);
    }

    public static Out create(String str) {
        int iLastCreatedUserId;
        String strSanitizeName = sanitizeName(str);
        if (strSanitizeName.length() == 0) {
            return new Out(-1, "名字为空（只允许中文、字母、数字、下划线、短横）");
        }
        Out outRun = run("pm create-user --profileOf 0 --user-type android.os.usertype.profile.CLONE " + strSanitizeName);
        if (outRun.ok() && (iLastCreatedUserId = lastCreatedUserId(outRun)) > 0) {
            run("settings put --user " + iLastCreatedUserId + " secure user_setup_complete 1");
            run("settings put --user " + iLastCreatedUserId + " global device_provisioned 1");
            run("am start-user " + iLastCreatedUserId);
        }
        return outRun;
    }

    public static int cleanSelfFromClones(List<Profile> list) {
        int i = 0;
        if (list == null || list.isEmpty()) {
            return 0;
        }
        for (Profile profile : list) {
            if (profile != null && profile.id > 0 && run("pm uninstall --user " + profile.id + " io.github.huxc573.losenhance").ok()) {
                i++;
            }
        }
        return i;
    }

    public static int lastCreatedUserId(Out out) {
        if (out == null || out.text == null) {
            return -1;
        }
        Matcher matcher = Pattern.compile("created user id ([0-9]+)").matcher(out.text);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (Throwable th) {
            }
        }
        return -1;
    }

    public static int trim(int i) {
        return syncWhitelist(i);
    }

    public static int ensureRequired(int i) {
        if (i <= 0) {
            return 0;
        }
        HashSet hashSet = new HashSet(systemPackages(i));
        int i2 = 0;
        for (String str : REQUIRED_CLONE) {
            if (str != null && str.length() != 0 && !hashSet.contains(str) && run("pm install-existing --user " + i + " " + str).ok()) {
                i2++;
            }
        }
        return i2;
    }

    public static int syncWhitelist(int i) {
        int i2 = 0;
        if (i <= 0) {
            return 0;
        }
        ensureRequired(i);
        HashSet hashSet = new HashSet();
        for (String str : REQUIRED_CLONE) {
            hashSet.add(str);
        }
        HashSet hashSet2 = new HashSet();
        for (String str2 : BLACKLIST_CLONE) {
            hashSet2.add(str2);
        }
        HashSet hashSet3 = new HashSet(thirdPartyPackages(i));
        for (String str3 : systemPackages(i)) {
            if (str3 != null && !hashSet3.contains(str3) && !hashSet.contains(str3) && !hashSet2.contains(str3) && !"io.github.huxc573.losenhance".equals(str3) && run("pm uninstall --user " + i + " " + str3).ok()) {
                i2++;
            }
        }
        return i2;
    }

    public static int disableLauncherIcon(int i) {
        if (i <= 0) {
            return 0;
        }
        int i2 = 0;
        for (String str : HIDDEN_LAUNCHER_COMPONENTS) {
            if (str != null && str.length() != 0 && run("pm disable --user " + i + " " + str).ok()) {
                i2++;
            }
        }
        return i2;
    }

    public static Out remove(int i) {
        if (i <= 0) {
            return new Out(-1, "拒绝删除用户 " + i);
        }
        return run("pm remove-user " + i);
    }

    public static Out installApp(int i, String str) {
        if (i <= 0) {
            return new Out(-1, "用户 id 无效: " + i);
        }
        return run("pm install-existing --user " + i + " " + str);
    }

    public static Out installAppWithFlags(int i, String str, int i2) {
        if (i <= 0 || str == null || str.length() == 0) {
            return new Out(-1, "参数无效");
        }
        if (i2 == 0) {
            return installApp(i, str);
        }
        return run("pm install-existing --user " + i + " --replace-existing " + str);
    }

    public static void setAppCloneLabel(int i, String str, String str2) {
        try {
            AppPrefs.putCloneLabel(i, str, str2);
            ALog.log("setAppCloneLabel: user=" + i + " pkg=" + str + " label=" + str2);
        } catch (Throwable th) {
            ALog.log("setAppCloneLabel 失败: " + th);
        }
    }

    public static String getAppCloneLabel(int i, String str) {
        try {
            return AppPrefs.getCloneLabel(i, str);
        } catch (Throwable th) {
            return null;
        }
    }

    public static Out uninstallApp(int i, String str) {
        if (i <= 0) {
            return new Out(-1, "用户 id 无效: " + i);
        }
        return run("pm uninstall --user " + i + " " + str);
    }
}
