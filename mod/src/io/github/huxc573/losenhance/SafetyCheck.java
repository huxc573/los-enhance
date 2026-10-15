package io.github.huxc573.losenhance;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public final class SafetyCheck {
    private SafetyCheck() {
    }

    public static final class Item {
        public final String detail;
        public final String name;
        public final boolean pass;

        Item(String str, boolean z, String str2) {
            this.name = str;
            this.pass = z;
            this.detail = str2;
        }
    }

    public static List<Item> run() {
        String str;
        ArrayList arrayList = new ArrayList();
        arrayList.add(checkBrokenCloneUsers());
        arrayList.add(checkAtomicCreate());
        boolean zBootCompleted = CloneTransaction.bootCompleted();
        if (CloneTransaction.bootCompleted()) {
            str = "sys.boot_completed=1，允许创建分身";
        } else {
            str = "系统未启动完成，创建入口会拒绝执行（符合预期）";
        }
        arrayList.add(new Item("开机完成门禁", zBootCompleted, str));
        arrayList.add(checkSystemServerHooks());
        arrayList.add(checkGhostUsers());
        return arrayList;
    }

    private static Item checkBrokenCloneUsers() {
        try {
            List<Clones.Profile> list = Clones.list(null);
            if (list.isEmpty()) {
                return new Item("残缺分身用户", true, "当前无分身用户");
            }
            StringBuilder sb = new StringBuilder();
            for (Clones.Profile profile : list) {
                String strSanityCheck = CloneTransaction.sanityCheck(profile.id);
                if (strSanityCheck != null && strSanityCheck.length() > 0) {
                    if (sb.length() > 0) {
                        sb.append("；");
                    }
                    sb.append("用户 ").append(profile.id).append("：").append(strSanityCheck);
                }
            }
            if (sb.length() == 0) {
                return new Item("残缺分身用户", true, list.size() + " 个分身全部健康");
            }
            return new Item("残缺分身用户", false, sb.toString());
        } catch (Throwable th) {
            return new Item("残缺分身用户", false, "检查异常：" + th);
        }
    }

    private static Item checkAtomicCreate() {
        try {
            Clones.Out outRun = Clones.run("pm list users");
            if (!outRun.ok()) {
                return new Item("创建原子性与回滚通道", false, "无法访问 pm（回滚通道不可用）：" + outRun.brief());
            }
            return new Item("创建原子性与回滚通道", true, "pm 可用，CloneTransaction 回滚通道就绪");
        } catch (Throwable th) {
            return new Item("创建原子性与回滚通道", false, "检查异常：" + th);
        }
    }

    private static Item checkSystemServerHooks() {
        String[] strArr = {"startOtherServices", "systemReady"};
        ArrayList arrayList = new ArrayList();
        try {
            String log = readLog("/data/system/los_enhance_clone.log");
            for (int i = 0; i < 2; i++) {
                String str = strArr[i];
                if (log != null && log.contains(str)) {
                    arrayList.add(str);
                }
            }
        } catch (Throwable th) {
        }
        if (arrayList.isEmpty()) {
            return new Item("system_server hook 面", true, "未发现对启动主线程链（startOtherServices / systemReady）的 hook");
        }
        return new Item("system_server hook 面", false, "检测到高危 hook：" + arrayList + " —— 会把主线程拖进 pre_watchdog");
    }

    private static Item checkGhostUsers() {
        try {
            Clones.Out outRun = Clones.run("dumpsys user");
            if (outRun.ok() && outRun.text != null) {
                int i = 0;
                int i2 = 0;
                while (true) {
                    int iIndexOf = outRun.text.indexOf("<removing>", i);
                    if (iIndexOf < 0) {
                        break;
                    }
                    i2++;
                    i = iIndexOf + 10;
                }
                if (i2 == 0) {
                    return new Item("幽灵用户", true, "无正在删除中的用户");
                }
                return new Item("幽灵用户", false, "有 " + i2 + " 个用户卡在 <removing>，会占住 id 且不重启清不掉");
            }
            return new Item("幽灵用户", true, "无法读取 dumpsys user，跳过");
        } catch (Throwable th) {
            return new Item("幽灵用户", false, "检查异常：" + th);
        }
    }

    private static String readLog(String str) {
        try {
            File file = new File(str);
            if (file.exists()) {
                if (file.length() != 0) {
                    long length = file.length();
                    long j = length > 8192 ? length - 8192 : 0L;
                    FileInputStream fileInputStream = new FileInputStream(file);
                    fileInputStream.skip(j);
                    byte[] bArr = new byte[8192];
                    int i = fileInputStream.read(bArr);
                    fileInputStream.close();
                    if (i <= 0) {
                        return null;
                    }
                    return new String(bArr, 0, i, "UTF-8");
                }
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }
}
