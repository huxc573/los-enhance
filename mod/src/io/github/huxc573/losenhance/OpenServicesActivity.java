package io.github.huxc573.losenhance;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Toast;

/* JADX INFO: loaded from: classes.dex */
public final class OpenServicesActivity extends Activity {
    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ALog.log("OpenServicesActivity.onCreate（替别的进程打开「正在运行的服务」）");
        final OpenServicesActivity openServicesActivityOuter = this;
        Thread thread = new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.OpenServicesActivity.1
            @Override // java.lang.Runnable
            public void run() {
                String tmp;
                try {
                    tmp = RunningServices.open(openServicesActivityOuter);
                } catch (Throwable th) {
                    tmp = String.valueOf(th);
                }
                final String strValueOf = tmp;
                ALog.log("OpenServicesActivity -> " + (strValueOf == null ? "ok" : "failed: " + strValueOf));
                if (strValueOf != null) {
                    openServicesActivityOuter.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.OpenServicesActivity.1.1

                        @Override // java.lang.Runnable
                        public void run() {
                            try {
                                Toast.makeText(openServicesActivityOuter, "打开「正在运行的服务」失败：" + strValueOf, 1).show();
                            } catch (Throwable th2) {
                            }
                        }
                    });
                }
                openServicesActivityOuter.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.OpenServicesActivity.1.2

                    @Override // java.lang.Runnable
                    public void run() {
                        openServicesActivityOuter.finish();
                    }
                });
            }
        }, "losenhance-open-services");
        thread.setDaemon(true);
        thread.start();
    }
}
