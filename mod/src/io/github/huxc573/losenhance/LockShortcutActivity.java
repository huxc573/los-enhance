package io.github.huxc573.losenhance;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/* JADX INFO: loaded from: classes.dex */
public class LockShortcutActivity extends Activity {
    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        Intent intent = getIntent();
        if (intent != null && "android.intent.action.CREATE_SHORTCUT".equals(intent.getAction())) {
            publishShortcut();
        } else {
            LockActivity.requestLock(this);
            LockActivity.dlog("shortcut target launched");
        }
        finish();
    }

    private void publishShortcut() {
        try {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.setClassName(this, "io.github.huxc573.losenhance.LockShortcutActivity");
            intent.addFlags(335544320);
            int identifier = getResources().getIdentifier("ic_lock", "mipmap", getPackageName());
            if (identifier == 0) {
                identifier = getResources().getIdentifier("shortcut_lock", "drawable", getPackageName());
            }
            if (identifier == 0) {
                identifier = getResources().getIdentifier("lock_closed", "drawable", getPackageName());
            }
            Intent intent2 = new Intent("android.intent.action.CREATE_SHORTCUT");
            intent2.putExtra("android.intent.extra.shortcut.INTENT", intent);
            intent2.putExtra("android.intent.extra.shortcut.NAME", "一键锁屏");
            if (identifier != 0) {
                intent2.putExtra("android.intent.extra.shortcut.ICON_RESOURCE", Intent.ShortcutIconResource.fromContext(this, identifier));
            }
            setResult(-1, intent2);
            LockActivity.dlog("create-shortcut returned, iconId=" + identifier);
        } catch (Throwable th) {
            LockActivity.dlog("create-shortcut failed: " + th);
        }
    }
}
