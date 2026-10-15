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
        Thread thread = new Thread(new Runnable(this) { // from class: io.github.huxc573.losenhance.OpenServicesActivity.1
            final /* synthetic */ OpenServicesActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                final String strValueOf;
                try {
                    strValueOf = RunningServices.open(this);
                } catch (Throwable th) {
                    strValueOf = String.valueOf(th);
                }
                ALog.log("OpenServicesActivity -> " + (strValueOf == null ? "ok" : "failed: " + strValueOf));
                if (strValueOf != null) {
                    final OpenServicesActivity openServicesActivity = this;
                    openServicesActivity.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.OpenServicesActivity.1.1
                        final /* synthetic */ AnonymousClass1 this$1;

                        {
                            this.this$1 = this;
                        }

                        @Override // java.lang.Runnable
                        public void run() {
                            try {
                                Toast.makeText(openServicesActivity, "打开「正在运行的服务」失败：" + strValueOf, 1).show();
                            } catch (Throwable th2) {
                            }
                        }
                    });
                }
                final OpenServicesActivity openServicesActivity2 = this;
                openServicesActivity2.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.OpenServicesActivity.1.2
                    final /* synthetic */ AnonymousClass1 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        openServicesActivity2.finish();
                    }
                });
            }
        }, "losenhance-open-services");
        thread.setDaemon(true);
        thread.start();
    }
}
