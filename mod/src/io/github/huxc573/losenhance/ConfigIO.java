package io.github.huxc573.losenhance;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
final class ConfigIO {
    private static final String LOCK_DIR = "/data/data/com.android.launcher3/files";
    private static final String LOCK_FILE = "/data/data/com.android.launcher3/files/losenhance_task_locks.txt";
    private static final String PREFIX = "losenhance-config-";

    private ConfigIO() {
    }

    private static String stamp(String str) {
        return new SimpleDateFormat(str, Locale.US).format(new Date());
    }

    static String exportTo(Context context, Uri uri) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("module", "io.github.huxc573.losenhance");
        jSONObject.put("exportedAt", stamp("yyyy-MM-dd HH:mm:ss"));
        JSONObject jSONObject2 = new JSONObject();
        for (Map.Entry<String, ?> entry : AppPrefs.get(context).getAll().entrySet()) {
            Object value = entry.getValue();
            if ((value instanceof Boolean) || (value instanceof Integer) || (value instanceof Long) || (value instanceof Float) || (value instanceof String)) {
                jSONObject2.put(entry.getKey(), value);
            }
        }
        jSONObject.put("prefs", jSONObject2);
        JSONArray jSONArray = new JSONArray();
        Iterator<String> it = taskLocks().iterator();
        while (it.hasNext()) {
            jSONArray.put(it.next());
        }
        jSONObject.put("taskLocks", jSONArray);
        OutputStream outputStreamOpenOutputStream = context.getContentResolver().openOutputStream(uri, "wt");
        if (outputStreamOpenOutputStream == null) {
            throw new Exception("打不开目标文件");
        }
        try {
            outputStreamOpenOutputStream.write(jSONObject.toString(2).getBytes("UTF-8"));
            outputStreamOpenOutputStream.flush();
            return displayName(context, uri);
        } finally {
            outputStreamOpenOutputStream.close();
        }
    }

    static String defaultExportName() {
        return PREFIX + stamp("yyMMdd-HHmm") + ".json";
    }

    static String displayName(Context context, Uri uri) {
        int columnIndex;
        String string;
        try {
            Cursor cursorQuery = context.getContentResolver().query(uri, null, null, null, null);
            if (cursorQuery != null) {
                try {
                    if (cursorQuery.moveToFirst() && (columnIndex = cursorQuery.getColumnIndex("_display_name")) >= 0 && (string = cursorQuery.getString(columnIndex)) != null && string.length() > 0) {
                        cursorQuery.close();
                        return string;
                    }
                } finally {
                    cursorQuery.close();
                }
            }
        } catch (Throwable th) {
        }
        return String.valueOf(uri);
    }

    private static String readText(Context context, Uri uri) throws Exception {
        InputStream inputStreamOpenInputStream = context.getContentResolver().openInputStream(uri);
        if (inputStreamOpenInputStream == null) {
            throw new Exception("打不开文件");
        }
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[4096];
            while (true) {
                int i = inputStreamOpenInputStream.read(bArr);
                if (i > 0) {
                    byteArrayOutputStream.write(bArr, 0, i);
                } else {
                    return new String(byteArrayOutputStream.toByteArray(), "UTF-8");
                }
            }
        } finally {
            inputStreamOpenInputStream.close();
        }
    }

    /** 历史坏格式：写入时冒号被过滤，变成 0com.xxx，这里补回。 */
    static String normalizeLockLine(String line) {
        String s = line.trim();
        int i = 0;
        while (i < s.length() && Character.isDigit(s.charAt(i))) {
            i++;
        }
        if (i > 0 && i < s.length() && s.charAt(i) != ':' && Character.isLetter(s.charAt(i))) {
            return s.substring(0, i) + ":" + s.substring(i);
        }
        return s;
    }

    static TreeSet<String> taskLocks() {
        TreeSet<String> treeSet = new TreeSet<>();
        RootShell.Out outRun = RootShell.run("nsenter -t 1 -m -- cat /data/data/com.android.launcher3/files/losenhance_task_locks.txt 2>/dev/null");
        if (outRun.text != null) {
            for (String str : outRun.text.split("\n")) {
                String strTrim = str.trim();
                if (strTrim.length() > 0 && !strTrim.startsWith("#")) {
                    treeSet.add(normalizeLockLine(strTrim));
                }
            }
        }
        return treeSet;
    }

    static int importFrom(Context context, Uri uri) throws Exception {
        int i;
        String text = readText(context, uri);
        if (text == null || text.trim().length() == 0) {
            throw new Exception("文件是空的或读不到");
        }
        JSONObject jSONObject = new JSONObject(text);
        JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("prefs");
        if (jSONObjectOptJSONObject == null) {
            i = 0;
        } else {
            SharedPreferences.Editor editorEdit = AppPrefs.get(context).edit();
            Iterator<String> itKeys = jSONObjectOptJSONObject.keys();
            i = 0;
            while (itKeys.hasNext()) {
                String next = itKeys.next();
                Object obj = jSONObjectOptJSONObject.get(next);
                if (obj instanceof Boolean) {
                    editorEdit.putBoolean(next, ((Boolean) obj).booleanValue());
                } else if (obj instanceof Number) {
                    Number number = (Number) obj;
                    double dDoubleValue = number.doubleValue();
                    if ((obj instanceof Integer) || (obj instanceof Long) || (dDoubleValue == Math.rint(dDoubleValue) && !Double.isInfinite(dDoubleValue))) {
                        editorEdit.putInt(next, (int) dDoubleValue);
                    } else {
                        editorEdit.putFloat(next, number.floatValue());
                    }
                } else if (obj instanceof String) {
                    editorEdit.putString(next, (String) obj);
                }
                i++;
            }
            editorEdit.commit();
        }
        JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("taskLocks");
        if (jSONArrayOptJSONArray != null) {
            ArrayList arrayList = new ArrayList();
            for (int i2 = 0; i2 < jSONArrayOptJSONArray.length(); i2++) {
                String strTrim = jSONArrayOptJSONArray.optString(i2, "").trim();
                if (strTrim.length() > 0) {
                    arrayList.add(strTrim);
                }
            }
            writeTaskLocks(arrayList);
        }
        return i;
    }

    static void writeTaskLocks(Collection<String> collection) throws Exception {
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = collection.iterator();
        while (it.hasNext()) {
            sb.append(it.next()).append('\n');
        }
        StringBuilder sb2 = new StringBuilder(": > /data/data/com.android.launcher3/files/losenhance_task_locks.txt");
        for (String str : sb.toString().split("\n")) {
            String strReplaceAll = str.replaceAll("[^A-Za-z0-9._:]", "");
            if (strReplaceAll.length() > 0) {
                sb2.append(" && echo ").append(strReplaceAll).append(" >> ").append(LOCK_FILE);
            }
        }
        sb2.append(" && chown $(stat -c %u:%g ").append(LOCK_DIR).append(") ").append(LOCK_FILE).append(" && chmod 600 ").append(LOCK_FILE);
        RootShell.Out outRun = RootShell.run("nsenter -t 1 -m -- sh -c '" + ((Object) sb2) + "'");
        if (!outRun.ok()) {
            throw new Exception("写锁定名单失败：" + outRun.brief());
        }
    }

    static void restartLauncher() {
        RootShell.run("killall com.android.launcher3");
    }
}
