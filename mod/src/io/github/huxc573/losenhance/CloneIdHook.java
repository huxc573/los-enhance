package io.github.huxc573.losenhance;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public final class CloneIdHook {
    public static final String CLEANUP_FILE = "/data/local/tmp/eta/clone_cleanup";
    private static final long LOG_MAX = 65536;
    private static final String LOG_PATH = "/data/system/los_enhance_clone.log";
    private static final int MAX_ID = 999;
    private static final int MIN_ID = 10;
    public static final String RENAME_FILE = "/data/local/tmp/eta/clone_rename";
    public static final String REQ_FILE = "/data/local/tmp/eta/clone_target_id";
    private static final String UMS_CLASS = "com.android.server.pm.UserManagerService";
    private static final String USED_FILE = "/data/local/tmp/eta/clone_target_id.used";
    private static volatile boolean sBootHealed;
    private static volatile ClassLoader sCl;
    private static volatile boolean sPollerStarted;
    private static volatile Object sUms;

    private CloneIdHook() {
    }

    public static void install(ClassLoader classLoader) {
        log("=== install start ===");
        try {
            Xp.hookAllMethods(Xp.findClass(UMS_CLASS, classLoader), "getNextAvailableId", new Xp.Hook() { // from class: io.github.huxc573.losenhance.CloneIdHook.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    int iRequestedId;
                    try {
                        Object unused = CloneIdHook.sUms = hookParam.thisObject;
                        if (CloneIdHook.bootCompleted() && (iRequestedId = CloneIdHook.requestedId()) > 0) {
                            if (CloneIdHook.isTaken(hookParam.thisObject, iRequestedId)) {
                                CloneIdHook.log("目标 id " + iRequestedId + " 已被占用，按系统默认分配");
                            } else {
                                CloneIdHook.log("getNextAvailableId: " + hookParam.getResult() + " -> " + iRequestedId);
                                hookParam.setResult(Integer.valueOf(iRequestedId));
                            }
                        }
                    } catch (Throwable th) {
                        CloneIdHook.log("hook 内处理失败: " + th);
                    }
                }
            });
            log("hooked com.android.server.pm.UserManagerService.getNextAvailableId");
        } catch (Throwable th) {
            log("hook getNextAvailableId 失败: " + th);
        }
        sCl = classLoader;
        startRenamePoller();
        log("=== install done ===");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean bootCompleted() {
        try {
            String strSystemProperties_get = SystemProperties_get("sys.boot_completed");
            return strSystemProperties_get != null && strSystemProperties_get.trim().startsWith("1");
        } catch (Throwable th) {
            return false;
        }
    }

    private static String SystemProperties_get(String str) {
        try {
            Object objInvoke = Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, str);
            if (objInvoke == null) {
                return null;
            }
            return String.valueOf(objInvoke);
        } catch (Throwable th) {
            return null;
        }
    }

    private static void startRenamePoller() {
        if (sPollerStarted) {
            return;
        }
        sPollerStarted = true;
        Thread thread = new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.CloneIdHook.2
            @Override // java.lang.Runnable
            public void run() {
                while (true) {
                    try {
                        Thread.sleep(2000L);
                        try {
                            CloneIdHook.handleRename();
                        } catch (Throwable th) {
                            CloneIdHook.log("rename 处理失败: " + th);
                        }
                        try {
                            CloneIdHook.handleCleanup();
                        } catch (Throwable th2) {
                            CloneIdHook.log("cleanup 处理失败: " + th2);
                        }
                        try {
                            CloneIdHook.handleBootHeal();
                        } catch (Throwable th3) {
                            CloneIdHook.log("bootHeal 处理失败: " + th3);
                        }
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
        }, "losenhance-clone-admin");
        thread.setDaemon(true);
        thread.start();
        log("改名轮询已启动（每 2 秒一次）");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void handleCleanup() {
        File file = new File(CLEANUP_FILE);
        if (!file.exists()) {
            return;
        }
        File file2 = new File("/data/local/tmp/eta/clone_cleanup.used");
        if (file2.exists()) {
            file2.delete();
        }
        file.renameTo(file2);
        Object obj = sUms;
        if (obj == null) {
            log("cleanup: UserManagerService 还没拿到，稍后再试");
            return;
        }
        String[] strArr = {"cleanupRemovedUsers", "cleanupRemovedUsersLocked"};
        boolean z = false;
        for (int i = 0; i < 2; i++) {
            String str = strArr[i];
            try {
                Xp.callMethod(obj, str, new Object[0]);
                log("cleanup: 已调用 " + str + "()");
                z = true;
                break;
            } catch (Throwable th) {
            }
        }
        if (!z) {
            log("cleanup: 没找到 cleanupRemovedUsers，改用 removeUser 兜底");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void handleBootHeal() {
        if (sBootHealed || !bootCompleted()) {
            return;
        }
        sBootHealed = true;
        log("=== 开机自愈扫描开始 ===");
        try {
            List<Integer> listFindBrokenCloneUsers = findBrokenCloneUsers();
            if (listFindBrokenCloneUsers.isEmpty()) {
                log("开机自愈：未发现残缺分身用户");
                return;
            }
            for (Integer num : listFindBrokenCloneUsers) {
                log("开机自愈：发现残缺分身 " + num + "，清理中");
                try {
                    Object objRequireUms = requireUms(null);
                    if (objRequireUms != null) {
                        Xp.callMethod(objRequireUms, "removeUser", Integer.valueOf(num.intValue()));
                        log("开机自愈：已移除残缺用户 " + num);
                    } else {
                        log("开机自愈：拿不到 UserManagerService，跳过 " + num);
                    }
                } catch (Throwable th) {
                    log("开机自愈：移除 " + num + " 失败: " + th);
                }
            }
            log("=== 开机自愈扫描结束 ===");
        } catch (Throwable th2) {
            log("开机自愈扫描异常: " + th2);
        }
    }

    private static List<Integer> findBrokenCloneUsers() {
        String text;
        ArrayList arrayList = new ArrayList();
        try {
            File[] fileArrListFiles = new File("/data/system/users").listFiles();
            if (fileArrListFiles == null) {
                return arrayList;
            }
            for (File file : fileArrListFiles) {
                String name = file.getName();
                if (name.endsWith(".xml") && !name.contains("reservecopy")) {
                    try {
                        int i = Integer.parseInt(name.substring(0, name.length() - 4));
                        if (i > 0 && i != 0 && (text = readText(file)) != null && text.contains("usertype.profile.CLONE")) {
                            File[] fileArrListFiles2 = new File("/data/user/" + i).listFiles();
                            int length = fileArrListFiles2 == null ? 0 : fileArrListFiles2.length;
                            if (length < 5) {
                                log("发现残缺 clone 用户 " + i + "（/data/user/" + i + " 条目数=" + length + "）");
                                arrayList.add(Integer.valueOf(i));
                            }
                        }
                    } catch (Throwable th) {
                    }
                }
            }
        } catch (Throwable th2) {
            log("findBrokenCloneUsers 异常: " + th2);
        }
        return arrayList;
    }

    private static String readText(File file) {
        try {
            FileInputStream fileInputStream = new FileInputStream(file);
            byte[] bArr = new byte[8192];
            int i = fileInputStream.read(bArr);
            fileInputStream.close();
            if (i <= 0) {
                return "";
            }
            return new String(bArr, 0, i, "UTF-8");
        } catch (Throwable th) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void handleRename() {
        File file = new File(RENAME_FILE);
        if (!file.exists()) {
            return;
        }
        try {
            FileInputStream fileInputStream = new FileInputStream(file);
            byte[] bArr = new byte[256];
            int i = fileInputStream.read(bArr);
            fileInputStream.close();
            if (i <= 0) {
                return;
            }
            String strTrim = new String(bArr, 0, i, "UTF-8").trim();
            File file2 = new File("/data/local/tmp/eta/clone_rename.used");
            if (file2.exists()) {
                file2.delete();
            }
            file.renameTo(file2);
            int iIndexOf = strTrim.indexOf(32);
            if (iIndexOf <= 0) {
                log("改名请求格式不对: '" + strTrim + "'");
                return;
            }
            try {
                int i2 = Integer.parseInt(strTrim.substring(0, iIndexOf).trim());
                String strTrim2 = strTrim.substring(iIndexOf + 1).trim();
                Object objRequireUms = requireUms(null);
                if (objRequireUms == null) {
                    log("拿不到 UserManagerService，改名放弃");
                    return;
                }
                try {
                    Xp.callMethod(objRequireUms, "setUserName", Integer.valueOf(i2), strTrim2);
                    log("setUserName(" + i2 + ", " + strTrim2 + ") 已调用");
                } catch (Throwable th) {
                    log("setUserName 调用失败: " + th);
                }
            } catch (Throwable th2) {
                log("改名请求 id 非法: '" + strTrim + "'");
            }
        } catch (Throwable th3) {
            log("读改名请求失败: " + th3);
        }
    }

    private static Object requireUms(Object obj) {
        if (obj != null) {
            sUms = obj;
            return obj;
        }
        if (sUms != null) {
            return sUms;
        }
        try {
            Object objCallStaticMethod = Xp.callStaticMethod(Xp.findClass(UMS_CLASS, sCl), "getInstance", new Object[0]);
            if (objCallStaticMethod != null) {
                sUms = objCallStaticMethod;
            }
            return objCallStaticMethod;
        } catch (Throwable th) {
            log("getInstance 拿实例失败: " + th);
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int requestedId() {
        try {
            File file = new File(REQ_FILE);
            if (!file.exists()) {
                return -1;
            }
            FileInputStream fileInputStream = new FileInputStream(file);
            byte[] bArr = new byte[32];
            int i = fileInputStream.read(bArr);
            fileInputStream.close();
            if (i <= 0) {
                return -1;
            }
            String strTrim = new String(bArr, 0, i, "UTF-8").trim();
            try {
                int i2 = Integer.parseInt(strTrim);
                File file2 = new File(USED_FILE);
                if (file2.exists()) {
                    file2.delete();
                }
                file.renameTo(file2);
                if (i2 >= MIN_ID && i2 <= MAX_ID) {
                    log("读到目标 id 请求: " + i2);
                    return i2;
                }
                log("目标 id " + i2 + " 超出允许范围 " + MIN_ID + ".." + MAX_ID);
                return -1;
            } catch (Throwable th) {
                log("请求文件内容非法: '" + strTrim + "'");
                return -1;
            }
        } catch (Throwable th2) {
            log("读请求文件失败: " + th2);
            return -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isTaken(Object obj, int i) {
        try {
            return Xp.callMethod(obj, "getUserInfo", Integer.valueOf(i)) != null;
        } catch (Throwable th) {
            log("isTaken 检查失败（按未占用处理）: " + th);
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String str) {
        try {
            File file = new File(LOG_PATH);
            if (file.length() > LOG_MAX) {
                File file2 = new File("/data/system/los_enhance_clone.log.1");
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
