# -*- coding: utf-8 -*-
import io, sys

root = "/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/"
base = root + "java/io/github/huxc573/fishcoinhelper/"

def patch(path, edits):
    text = io.open(path, encoding="utf-8").read()
    for old, new, label in edits:
        n = text.count(old)
        if n != 1:
            print("FAIL[%s]: matches=%d" % (label, n))
            sys.exit(1)
        text = text.replace(old, new, 1)
        print("ok[%s]" % label)
    io.open(path, "w", encoding="utf-8").write(text)

# ---------------------------------------------------------------- strings
strs = root + "res/values/strings.xml"
t = io.open(strs, encoding="utf-8").read()
old = "    <string name=\"group_num_tasks\">%1$d/%2$d</string>\n"
new = old + "    <string name=\"group_num_ran\">今日已执行</string>\n"
assert t.count(old) == 1
io.open(strs, "w", encoding="utf-8").write(t.replace(old, new, 1))
print("ok[strings/group_num_ran]")

# ---------------------------------------------------------------- SettingsFragment
patch(base + "SettingsFragment.java", [
    ("""import android.view.View;
import android.widget.TextView;""",
     """import android.view.View;
import android.widget.EditText;
import android.widget.TextView;""",
     "import"),

    ("""    public static final String KEY_DEBUG = "debug_verbose";""",
     """    public static final String KEY_DEBUG = "debug_verbose";
    /** 非调试日志在文件里保留的天数（默认 3 天，设置页可改）。 */
    public static final String KEY_LOG_KEEP_DAYS = "log_keep_days";
    public static final int DEFAULT_LOG_KEEP_DAYS = 3;""",
     "keys"),

    ("""        prefs = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
""",
     """        prefs = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        // 日志保留天数：默认 3 天。重启不会清空，只有超过天数的旧行才会被丢掉。
        final EditText logDays = view.findViewById(R.id.et_log_days);
        if (logDays != null) {
            logDays.setText(String.valueOf(prefs.getInt(KEY_LOG_KEEP_DAYS, DEFAULT_LOG_KEEP_DAYS)));
            View saveDays = view.findViewById(R.id.btn_save_log_days);
            if (saveDays != null) {
                saveDays.setOnClickListener(v -> {
                    int days;
                    try {
                        String s = logDays.getText() == null ? "" : logDays.getText().toString().trim();
                        days = s.isEmpty() ? DEFAULT_LOG_KEEP_DAYS : Integer.parseInt(s);
                    } catch (Throwable t) {
                        days = DEFAULT_LOG_KEEP_DAYS;
                    }
                    if (days < 1) {
                        days = 1;
                    }
                    if (days > 365) {
                        days = 365;
                    }
                    prefs.edit().putInt(KEY_LOG_KEEP_DAYS, days).apply();
                    LogBuffer.setKeepDays(days);
                    logDays.setText(String.valueOf(days));
                    LogBuffer.get().add(LogBuffer.Cat.TASK, "日志保留天数已设为 " + days + " 天");
                    Toast.makeText(requireContext(), getString(R.string.log_days_saved, days),
                            Toast.LENGTH_SHORT).show();
                });
            }
        }
""",
     "log-days"),
])

# ---------------------------------------------------------------- MainActivity
patch(base + "MainActivity.java", [
    ("""        java.io.File ext = getExternalFilesDir(null);
        java.io.File dir = ext != null ? ext : getFilesDir();
        LogBuffer.attachFile(new java.io.File(dir, "fishcoin.log"));""",
     """        java.io.File ext = getExternalFilesDir(null);
        java.io.File dir = ext != null ? ext : getFilesDir();
        // 先定保留天数再挂文件：加载上次的日志时就按这个天数裁剪，重启不会把旧日志清掉
        LogBuffer.setKeepDays(getSharedPreferences(SettingsFragment.PREFS, Context.MODE_PRIVATE)
                .getInt(SettingsFragment.KEY_LOG_KEEP_DAYS, SettingsFragment.DEFAULT_LOG_KEEP_DAYS));
        LogBuffer.attachFile(new java.io.File(dir, "fishcoin.log"));""",
     "keepdays"),
])
print("done")
