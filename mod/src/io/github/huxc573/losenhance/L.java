package io.github.huxc573.losenhance;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.ConcurrentLinkedQueue;

/* JADX INFO: loaded from: classes.dex */
public final class L {
    private static final int FLUSH_AT = 48;
    private static final long FLUSH_MS = 400;
    private static final String LOG_DIR = "/data/data/com.android.launcher3/files";
    private static final String LOG_NAME = "losenhance.log";
    private static final long MAX_BYTES = 262144;
    private static final ConcurrentLinkedQueue<String> QUEUE = new ConcurrentLinkedQueue<>();
    private static final Object IO_LOCK = new Object();
    private static volatile boolean sVerbose = false;
    private static volatile boolean sWorkerStarted = false;

    private L() {
    }

    public static void setVerbose(boolean z) {
        sVerbose = z;
    }

    public static boolean verbose() {
        return sVerbose;
    }

    public static void log(String str) {
        if (str == null) {
            return;
        }
        Xp.fw("LOSEnhance: " + str);
        enqueue(str);
    }

    public static void hot(String str) {
        if (str == null || !sVerbose) {
            return;
        }
        enqueue(str);
    }

    private static void enqueue(String str) {
        ConcurrentLinkedQueue<String> concurrentLinkedQueue = QUEUE;
        concurrentLinkedQueue.add(System.currentTimeMillis() + " " + str);
        if (concurrentLinkedQueue.size() >= FLUSH_AT) {
            flush();
        } else {
            ensureWorker();
        }
    }

    private static void ensureWorker() {
        if (sWorkerStarted) {
            return;
        }
        synchronized (L.class) {
            if (sWorkerStarted) {
                return;
            }
            sWorkerStarted = true;
            try {
                Thread thread = new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.L.1
                    @Override // java.lang.Runnable
                    public void run() {
                        while (true) {
                            try {
                                Thread.sleep(L.FLUSH_MS);
                                L.flush();
                            } catch (InterruptedException e) {
                                return;
                            }
                        }
                    }
                }, "losenhance-log");
                thread.setDaemon(true);
                thread.start();
            } catch (Throwable th) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void flush() {
        if (QUEUE.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        while (true) {
            String strPoll = QUEUE.poll();
            if (strPoll == null) {
                break;
            } else {
                sb.append(strPoll).append('\n');
            }
        }
        if (sb.length() == 0) {
            return;
        }
        synchronized (IO_LOCK) {
            try {
                File file = new File(LOG_DIR);
                if (!file.isDirectory()) {
                    file.mkdirs();
                }
                File file2 = new File(file, LOG_NAME);
                if (file2.length() > MAX_BYTES) {
                    File file3 = new File(file, "losenhance.log.1");
                    if (file3.exists()) {
                        file3.delete();
                    }
                    file2.renameTo(file3);
                }
                FileOutputStream fileOutputStream = new FileOutputStream(file2, true);
                fileOutputStream.write(sb.toString().getBytes("UTF-8"));
                fileOutputStream.close();
            } catch (Throwable th) {
            }
        }
    }
}
