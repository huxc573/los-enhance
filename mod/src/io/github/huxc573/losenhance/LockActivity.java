package io.github.huxc573.losenhance;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public class LockActivity extends Activity {
    public static final String ACTION_LOCK = "io.github.huxc573.losenhance.action.LOCK_SCREEN";

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        try {
            requestLock(this);
        } catch (Throwable th) {
            dlog("broadcast failed: " + th);
        }
        finish();
    }

    static void requestLock(Context context) {
        try {
            Intent intent = new Intent(ACTION_LOCK);
            intent.setPackage("com.android.launcher3");
            context.sendBroadcast(intent);
            dlog("broadcast sent from " + context.getClass().getSimpleName());
        } catch (Throwable th) {
            dlog("broadcast failed: " + th);
        }
    }

    static void dlog(String str) {
        try {
            File file = new File("/data/data/io.github.huxc573.losenhance/files/lock_debug.log");
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            FileWriter fileWriter = new FileWriter(file, true);
            fileWriter.write("----\n");
            fileWriter.write(new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + " " + str + "\n");
            fileWriter.close();
        } catch (Throwable th) {
        }
    }
}
