package io.github.huxc573.losenhance;

/* JADX INFO: loaded from: classes.dex */
public final class RecentsAppLabel {
    private static int sLogged = 0;

    static /* synthetic */ int access$108() {
        int i = sLogged;
        sLogged = i + 1;
        return i;
    }

    private RecentsAppLabel() {
    }

    public static void install(ClassLoader classLoader) {
        String[] strArr = {"com.android.wm.shell.taskview.TaskView", "com.android.systemui.recents.TaskView", "com.android.quickstep.views.TaskView"};
        boolean z = false;
        for (int i = 0; i < 3; i++) {
            String str = strArr[i];
            try {
                Xp.hookAllMethods(Xp.findClass(str, classLoader), "setTitle", new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsAppLabel.1
                    @Override // io.github.huxc573.losenhance.Xp.Hook
                    protected void before(Xp.HookParam hookParam) {
                        RecentsAppLabel.replaceLabel(hookParam);
                    }
                });
                L.log("recentslabel: hooked " + str + ".setTitle");
                z = true;
            } catch (Throwable th) {
            }
        }
        try {
            Xp.hookAllConstructors(Xp.findClass("android.app.ActivityManager$TaskDescription", classLoader), new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsAppLabel.2
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    if (RecentsAppLabel.access$108() < 3) {
                        L.log("recentslabel: TaskDescription 构造（%s）");
                    }
                }
            });
            L.log("recentslabel: hooked TaskDescription 构造（仅记录）");
        } catch (Throwable th2) {
            L.log("recentslabel: hook TaskDescription 失败 " + th2);
        }
        if (!z) {
            L.log("recentslabel: 没找到可用的 SystemUI hook 点");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void replaceLabel(Xp.HookParam hookParam) {
        String string;
        String strMapSystemLabel;
        try {
            if (hookParam.args != null && hookParam.args.length >= 1 && hookParam.args[0] != null && (hookParam.args[0] instanceof CharSequence) && (strMapSystemLabel = Config.mapSystemLabel((string = hookParam.args[0].toString()))) != null && !strMapSystemLabel.equals(string)) {
                hookParam.args[0] = strMapSystemLabel;
                int i = sLogged;
                sLogged = i + 1;
                if (i < 5) {
                    L.log("recentslabel: \"" + string + "\" -> \"" + strMapSystemLabel + "\"");
                }
            }
        } catch (Throwable th) {
            L.log("recentslabel: " + th);
        }
    }
}
