package io.github.huxc573.losenhance;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/* root 命令执行入口：配置备份读写、重启桌面等需要 su 的操作 */
public final class RootShell {
    private static final long TIMEOUT_SEC = 25;

    private RootShell() {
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
                ALog.log("RootShell.run 超时: " + str);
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
            ALog.log("RootShell.run code=" + iExitValue + " cmd=" + str + " out=" + brief(string));
            return new Out(iExitValue, string);
        } catch (Throwable th) {
            ALog.log("RootShell.run 异常: " + str + " -> " + th);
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
}
