package io.github.huxc573.losenhance;

import java.io.File;
import java.io.FileOutputStream;

/* JADX INFO: loaded from: classes.dex */
public final class ALog {
    private static final long MAX = 131072;

    private ALog() {
    }

    public static void log(String str) {
        try {
            File file = new File("/data/data/io.github.huxc573.losenhance/files");
            if (!file.exists()) {
                file.mkdirs();
            }
            File file2 = new File(file, "app.log");
            if (file2.length() > MAX) {
                File file3 = new File(file, "app.log.1");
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
