package io.github.huxc573.losenhance;

import java.io.File;

/* JADX INFO: loaded from: classes.dex */
public final class CloneMedia {
    private static final String BACKUP = "/data/local/tmp/eta/clone_media_backup.txt";
    private static final String MAIN_STORAGE = "/storage/emulated/0";
    private static final String USER_DIR = "/mnt/user/";

    private CloneMedia() {
    }

    public static int apply(boolean z) {
        try {
            StringBuilder sb = new StringBuilder();
            int i = 0;
            for (Clones.Profile profile : Clones.list(null)) {
                if (profile != null && profile.id > 0) {
                    if (apply(profile.id, z)) {
                        i++;
                    }
                    sb.append(profile.id).append(' ');
                }
            }
            ALog.log("CloneMedia.apply(" + z + ") -> " + i + " 个分身: " + ((Object) sb));
            return i;
        } catch (Throwable th) {
            ALog.log("CloneMedia.apply 失败: " + th);
            return -1;
        }
    }

    public static boolean apply(int i, boolean z) {
        if (i <= 0) {
            return false;
        }
        String str = USER_DIR + i + "/self/primary";
        String str2 = z ? MAIN_STORAGE : "/storage/emulated/" + i;
        if (z) {
            try {
                backupOnce(i, str);
            } catch (Throwable th) {
                ALog.log("CloneMedia: " + i + " 失败 " + th);
                return false;
            }
        }
        Clones.Out outRun = Clones.run("ln -sfn " + str2 + " " + str);
        if (!outRun.ok()) {
            ALog.log("CloneMedia: " + i + " 链接失败 " + outRun.text);
            return false;
        }
        Clones.run("sm set-isolated-storage off 2>/dev/null");
        Clones.run("cmd storage run-scan 2>/dev/null");
        ALog.log("CloneMedia: " + i + " primary -> " + str2);
        return true;
    }

    private static void backupOnce(int i, String str) {
        try {
            if (new File(BACKUP).exists()) {
                return;
            }
            Clones.Out outRun = Clones.run("readlink " + str);
            if (outRun.ok() && outRun.text != null && outRun.text.length() > 0) {
                Clones.run("mkdir -p /data/local/tmp/eta; echo '" + outRun.text.trim() + "' > " + BACKUP);
                ALog.log("CloneMedia: 已备份原链接目标 " + outRun.text.trim());
            }
        } catch (Throwable th) {
        }
    }

    public static boolean isShared(int i) {
        try {
            Clones.Out outRun = Clones.run("readlink /mnt/user/" + i + "/self/primary");
            return outRun.ok() && outRun.text != null && outRun.text.trim().equals(MAIN_STORAGE);
        } catch (Throwable th) {
            return false;
        }
    }

    public static String status() {
        try {
            StringBuilder sb = new StringBuilder();
            for (Clones.Profile profile : Clones.list(null)) {
                if (profile != null && profile.id > 0) {
                    if (sb.length() > 0) {
                        sb.append(' ');
                    }
                    sb.append(profile.name).append(isShared(profile.id) ? "=共享" : "=独立");
                }
            }
            return sb.length() == 0 ? "（没有分身）" : sb.toString();
        } catch (Throwable th) {
            return "读取失败: " + th;
        }
    }
}
