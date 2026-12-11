package io.github.huxc573.losenhance;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** 锁定名单：单独一屏，列出所有用户的应用，勾选即时落盘。 */
public class LockListActivity extends Activity {
    private static final int ACCENT = -8530948;
    private static final int BG = -15723496;
    private static final int TXT = -1512723;
    private static final int TXT_DIM = -6643546;

    private final List<LockRow> rows = new ArrayList<>();
    private final List<LockRow> shown = new ArrayList<>();
    private final List<LockRow> base = new ArrayList<>();
    private final TreeSet<String> picked = new TreeSet<>();
    private final Set<Integer> userSel = new HashSet<>();
    private final Set<Integer> typeSel = new HashSet<>();
    private final List<Integer> sortKeys = new ArrayList<>();
    private final boolean[] ascBy = {true, true, true, true, true};
    private final List<Integer> userIds = new ArrayList<>();
    private String query = "";
    private final TreeSet<String> snapshot = new TreeSet<>();
    private CheckBox lockedFirst;
    private CheckBox onlyLauncher;
    private static final String UI_PREFS = "locklist_ui";
    private static final String LOCK_MIRROR_KEY = "locklist_mirror";
    private boolean rootOk = true;
    private TextView rootHint;
    private boolean uiLockedFirst = true;
    private boolean uiOnlyLauncher = true;

    private static final String K_USER = "ui_user";
    private static final String K_TYPE = "ui_type";
    private static final String K_SORT = "ui_sort";
    private static final String K_ASC = "ui_asc";
    private static final String K_LOCKED_FIRST = "ui_locked_first";
    private static final String K_ONLY_LAUNCHER = "ui_only_launcher";

    private BaseAdapter adapter;
    private TextView title;
    private Button userBtn;
    private Button typeBtn;
    private Button sortBtn;
    private Button dirBtn;

    private final java.util.Comparator<LockRow> LOCK_ORDER = (a, b) -> {
        if (lockedFirst != null && lockedFirst.isChecked()) {
            boolean pa = isPicked(picked, a);
            boolean pb = isPicked(picked, b);
            if (pa != pb) {
                return pa ? -1 : 1;
            }
        }
        for (Integer key : sortKeys) {
            int cmp;
            if (key == 1) {
                cmp = a.pkg.compareToIgnoreCase(b.pkg);
            } else if (key == 2) {
                cmp = Long.compare(a.installed, b.installed);
            } else if (key == 3) {
                cmp = Integer.compare(a.userId, b.userId);
            } else if (key == 4) {
                cmp = Boolean.compare(a.system, b.system);
            } else {
                cmp = a.label.compareToIgnoreCase(b.label);
            }
            if (cmp != 0) {
                return ascBy[key] ? cmp : -cmp;
            }
        }
        return 0;
    };

    private static final class LockRow {
        final int userId;
        final String pkg;
        final String label;
        final boolean system;
        final long installed;
        final boolean launchable;

        LockRow(int userId, String pkg, String label, boolean system, long installed, boolean launchable) {
            this.userId = userId;
            this.pkg = pkg;
            this.label = label;
            this.system = system;
            this.installed = installed;
            this.launchable = launchable;
        }
    }

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        AppPrefs.init(this);
        restoreFilters();
        setContentView(buildUi());
        new Thread(this::load, "lock-list-load").start();
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(BG);
        root.setPadding(dp(14), dp(14), dp(14), dp(10));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(0);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(plainButton("返回", this::confirmExit));
        title = new TextView(this);
        title.setTextColor(TXT);
        title.setTextSize(16.0f);
        title.setPadding(dp(10), 0, 0, 0);
        title.setText("锁定名单");
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1.0f));
        head.addView(plainButton("重启桌面", () -> {
            ConfigIO.restartLauncher();
            Toast.makeText(this, "桌面已重启", 0).show();
        }));
        root.addView(head);

        rootHint = new TextView(this);
        rootHint.setTextColor(0xFFFF8A65);
        rootHint.setTextSize(12.5f);
        rootHint.setPadding(0, dp(8), 0, 0);
        rootHint.setText("未取得 root：只列本用户应用；保存仍生效，重启桌面后应用。");
        rootHint.setVisibility(View.GONE);
        root.addView(rootHint);

        HorizontalScrollView bar = new HorizontalScrollView(this);
        bar.setHorizontalScrollBarEnabled(false);
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(0);
        line.setPadding(0, dp(10), 0, 0);
        userBtn = plainButton("用户：全部", this::pickUser);
        typeBtn = plainButton("类型：全部", this::pickType);
        sortBtn = plainButton("排序：应用名", this::pickSort);
        dirBtn = plainButton("方向：正序", this::toggleDir);
        line.addView(userBtn);
        line.addView(typeBtn);
        line.addView(sortBtn);
        line.addView(dirBtn);
        bar.addView(line);
        root.addView(bar);

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("搜索应用名或包名");
        search.setTextSize(14.0f);
        search.setTextColor(TXT);
        search.setHintTextColor(TXT_DIM);
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setColor(0xFF2A323D);
        searchBg.setCornerRadius(dp(8));
        search.setBackground(searchBg);
        search.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, -2);
        searchParams.topMargin = dp(8);
        search.setLayoutParams(searchParams);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                query = e == null ? "" : e.toString().trim().toLowerCase();
                refresh();
            }
        });
        root.addView(search);

        ListView listView = new ListView(this);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(-1, 0, 1.0f);
        listParams.topMargin = dp(6);
        listView.setLayoutParams(listParams);
        GradientDrawable rowDivider = new GradientDrawable();
        rowDivider.setColor(0xFF20262E);
        rowDivider.setSize(-1, dp(1));
        listView.setDivider(rowDivider);
        listView.setDividerHeight(dp(1));
        adapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return shown.size();
            }

            @Override
            public Object getItem(int i) {
                return shown.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public View getView(int i, View view, ViewGroup parent) {
                LinearLayout row = new LinearLayout(LockListActivity.this);
                row.setOrientation(0);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(4), dp(8), dp(4), dp(8));
                LockRow item = shown.get(i);
                CheckBox box = new CheckBox(LockListActivity.this);
                box.setClickable(false);
                box.setFocusable(false);
                box.setChecked(isPicked(picked, item));
                box.setButtonTintList(new ColorStateList(
                        new int[][]{new int[]{android.R.attr.state_checked}, new int[0]},
                        new int[]{ACCENT, TXT_DIM}));
                row.addView(box);
                LinearLayout col = new LinearLayout(LockListActivity.this);
                col.setOrientation(1);
                col.setPadding(dp(4), 0, 0, 0);
                TextView name = new TextView(LockListActivity.this);
                name.setText("(" + item.userId + ") " + item.label);
                name.setTextSize(14.0f);
                name.setTextColor(item.system ? 0xFFFF5252 : TXT);
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.END);
                col.addView(name);
                TextView sub = new TextView(LockListActivity.this);
                sub.setText(item.pkg);
                sub.setTextSize(11.0f);
                sub.setTextColor(TXT_DIM);
                sub.setSingleLine(true);
                sub.setEllipsize(TextUtils.TruncateAt.END);
                col.addView(sub);
                row.addView(col, new LinearLayout.LayoutParams(0, -2, 1.0f));
                return row;
            }
        };
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((av, v, i, id) -> {
            if (i < 0 || i >= shown.size()) {
                return;
            }
            toggle(shown.get(i));
        });
        root.addView(listView);

        LinearLayout opts = new LinearLayout(this);
        opts.setOrientation(0);
        opts.setGravity(Gravity.CENTER_VERTICAL);
        opts.setPadding(0, dp(12), 0, 0);
        lockedFirst = new CheckBox(this);
        lockedFirst.setText("已锁定在前");
        lockedFirst.setTextColor(TXT);
        lockedFirst.setTextSize(13.0f);
        lockedFirst.setChecked(uiLockedFirst);
        lockedFirst.setPadding(0, 0, dp(16), 0);
        lockedFirst.setButtonTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[0]},
                new int[]{ACCENT, TXT_DIM}));
        lockedFirst.setOnCheckedChangeListener((b, checked) -> {
            saveFilters();
            refresh(true);
        });
        opts.addView(lockedFirst);
        onlyLauncher = new CheckBox(this);
        onlyLauncher.setText("仅有启动入口");
        onlyLauncher.setTextColor(TXT);
        onlyLauncher.setTextSize(13.0f);
        onlyLauncher.setChecked(uiOnlyLauncher);
        onlyLauncher.setButtonTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[0]},
                new int[]{ACCENT, TXT_DIM}));
        onlyLauncher.setOnCheckedChangeListener((b, checked) -> {
            saveFilters();
            refresh(true);
        });
        opts.addView(onlyLauncher);
        root.addView(opts);

        LinearLayout ops = new LinearLayout(this);
        ops.setOrientation(0);
        ops.setGravity(Gravity.CENTER_VERTICAL);
        ops.setPadding(0, dp(8), 0, dp(2));
        ops.addView(plainButton("全选", () -> {
            for (LockRow row : shown) {
                picked.add(row.userId + ":" + row.pkg);
            }
            refresh(false);
        }));
        ops.addView(plainButton("反选", () -> {
            for (LockRow row : shown) {
                String key = row.userId + ":" + row.pkg;
                if (!picked.remove(key) && !(row.userId == 0 && picked.remove(row.pkg))) {
                    picked.add(key);
                }
            }
            refresh(false);
        }));
        ops.addView(plainButton("清空", () -> {
            picked.clear();
            refresh(false);
        }));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1.0f));
        ops.addView(spacer);
        Button saveButton = actionButton("保存", this::save);
        saveButton.setMinimumWidth(dp(96));
        ops.addView(saveButton);
        root.addView(ops);
        return root;
    }

    private void restoreFilters() {
        SharedPreferences pref = getSharedPreferences(UI_PREFS, 0);
        typeSel.clear();
        for (Integer v : parseInts(pref.getString(K_TYPE, "0,1"))) {
            typeSel.add(v);
        }
        if (typeSel.isEmpty()) {
            typeSel.add(0);
            typeSel.add(1);
        }
        sortKeys.clear();
        sortKeys.addAll(parseInts(pref.getString(K_SORT, "0")));
        if (sortKeys.isEmpty()) {
            sortKeys.add(0);
        }
        String asc = pref.getString(K_ASC, "");
        if (asc != null && asc.length() > 0) {
            String[] parts = asc.split(",");
            for (int i = 0; i < ascBy.length && i < parts.length; i++) {
                ascBy[i] = "1".equals(parts[i].trim());
            }
        }
        userSel.clear();
        userSel.addAll(parseInts(pref.getString(K_USER, "")));
        uiLockedFirst = pref.getBoolean(K_LOCKED_FIRST, true);
        uiOnlyLauncher = pref.getBoolean(K_ONLY_LAUNCHER, true);
    }

    private void saveFilters() {
        StringBuilder user = new StringBuilder();
        for (Integer id : userSel) {
            if (user.length() > 0) {
                user.append(',');
            }
            user.append(id);
        }
        StringBuilder type = new StringBuilder();
        for (Integer v : typeSel) {
            if (type.length() > 0) {
                type.append(',');
            }
            type.append(v);
        }
        StringBuilder sort = new StringBuilder();
        for (Integer v : sortKeys) {
            if (sort.length() > 0) {
                sort.append(',');
            }
            sort.append(v);
        }
        StringBuilder asc = new StringBuilder();
        for (int i = 0; i < ascBy.length; i++) {
            if (i > 0) {
                asc.append(',');
            }
            asc.append(ascBy[i] ? '1' : '0');
        }
        getSharedPreferences(UI_PREFS, 0).edit()
                .putString(K_USER, user.toString())
                .putString(K_TYPE, type.toString())
                .putString(K_SORT, sort.toString())
                .putString(K_ASC, asc.toString())
                .putBoolean(K_LOCKED_FIRST, lockedFirst != null && lockedFirst.isChecked())
                .putBoolean(K_ONLY_LAUNCHER, onlyLauncher != null && onlyLauncher.isChecked())
                .commit();
    }

    private static List<Integer> parseInts(String text) {
        List<Integer> out = new ArrayList<>();
        if (text == null) {
            return out;
        }
        for (String piece : text.split(",")) {
            String v = piece.trim();
            if (v.length() == 0) {
                continue;
            }
            try {
                int n = Integer.parseInt(v);
                if (!out.contains(n)) {
                    out.add(n);
                }
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    private String typeLabel() {
        if (typeSel.size() >= 2) {
            return "类型：全部";
        }
        if (typeSel.contains(0)) {
            return "类型：用户应用";
        }
        if (typeSel.contains(1)) {
            return "类型：系统应用";
        }
        return "类型：无";
    }

    private String dirLabel() {
        if (sortKeys.isEmpty()) {
            return "方向：正序";
        }
        return "方向：" + (ascBy[sortKeys.get(0)] ? "正序" : "倒序");
    }

    private void load() {
        runOnUiThread(() -> {
            if (title != null) {
                title.setText("锁定名单 · 读取中…");
            }
        });
        final List<LockRow> all = loadAllApps();
        TreeSet<String> fromFile = ConfigIO.taskLocks();
        if (fromFile.isEmpty() && !rootOk) {
            fromFile = mirrorLocks();
        }
        final TreeSet<String> current = fromFile;
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            picked.clear();
            picked.addAll(current);
            snapshot.clear();
            snapshot.addAll(normalize(current));
            rows.clear();
            rows.addAll(all);
            userIds.clear();
            for (LockRow row : rows) {
                if (!userIds.contains(row.userId)) {
                    userIds.add(row.userId);
                }
            }
            Collections.sort(userIds);
            if (userSel.isEmpty()) {
                userSel.addAll(userIds);
            } else {
                userSel.retainAll(userIds);
                if (userSel.isEmpty()) {
                    userSel.addAll(userIds);
                }
            }
            if (rootHint != null) {
                rootHint.setVisibility(rootOk ? View.GONE : View.VISIBLE);
            }
            userBtn.setText(userLabel(userIds));
            typeBtn.setText(typeLabel());
            sortBtn.setText(sortLabel());
            dirBtn.setText(dirLabel());
            refresh();
        });
    }

    private void refresh() {
        refresh(true);
    }

    /** resort=false 时只更新勾选与标题，行位置不动（避免点一下列表就跳）。 */
    private void refresh(boolean resort) {
        if (adapter == null) {
            return;
        }
        if (resort) {
            base.clear();
            base.addAll(rows);
            base.sort(LOCK_ORDER);
        }
        List<LockRow> sorted = base;
        shown.clear();
        for (LockRow row : sorted) {
            if (!userSel.isEmpty() && !userSel.contains(row.userId)) {
                continue;
            }
            if (!typeSel.contains(row.system ? 1 : 0)) {
                continue;
            }
            if (onlyLauncher != null && onlyLauncher.isChecked() && !row.launchable) {
                continue;
            }
            if (query.length() > 0 && !row.label.toLowerCase().contains(query)
                    && !row.pkg.toLowerCase().contains(query)) {
                continue;
            }
            shown.add(row);
        }
        title.setText("锁定名单 · 已选 " + picked.size() + " / " + rows.size());
        adapter.notifyDataSetChanged();
    }

    private void toggle(LockRow item) {
        String key = item.userId + ":" + item.pkg;
        if (!picked.remove(key) && !(item.userId == 0 && picked.remove(item.pkg))) {
            picked.add(key);
        }
        refresh(false);
    }

    private static TreeSet<String> normalize(Set<String> in) {
        TreeSet<String> out = new TreeSet<>();
        for (String key : in) {
            out.add(key.contains(":") ? key : ("0:" + key));
        }
        return out;
    }

    private boolean isDirty() {
        return !normalize(picked).equals(snapshot);
    }

    private void save() {
        final TreeSet<String> out = normalize(picked);
        StringBuilder sb = new StringBuilder();
        for (String key : out) {
            sb.append(key).append('\n');
        }
        // 模块配置这一份不依赖 root，桌面进程通过 LSPosed 能读到
        getSharedPreferences(Config.PREFS_NAME, 0).edit()
                .putString(LOCK_MIRROR_KEY, sb.toString()).commit();
        final boolean canWriteFile = rootOk;
        new Thread(() -> {
            String error = null;
            if (canWriteFile) {
                try {
                    ConfigIO.writeTaskLocks(out);
                } catch (Throwable th) {
                    error = String.valueOf(th);
                }
            }
            final String errorText = error;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (errorText == null) {
                    snapshot.clear();
                    snapshot.addAll(out);
                }
                String tip;
                if (errorText != null) {
                    tip = "已保存 " + out.size() + " 项，桌面文件写入失败，重启桌面后仍会生效";
                } else if (!canWriteFile) {
                    tip = "已保存 " + out.size() + " 项，重启桌面后生效";
                } else {
                    tip = "已保存 " + out.size() + " 项";
                }
                Toast.makeText(this, tip, errorText == null ? 0 : 1).show();
            });
        }, "lock-list-write").start();
    }

    private void confirmExit() {
        if (!isDirty()) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage("名单有改动，保存后退出？")
                .setPositiveButton("保存", (d, w) -> {
                    save();
                    finish();
                })
                .setNegativeButton("不保存", (d, w) -> finish())
                .setNeutralButton("取消", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        confirmExit();
    }

    private void pickUser() {
        final List<Integer> ids = new ArrayList<>(userIds);
        final boolean[] checked = new boolean[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            checked[i] = userSel.contains(ids.get(i));
        }
        CharSequence[] names = new CharSequence[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            names[i] = "用户 " + ids.get(i);
        }
        new AlertDialog.Builder(this)
                .setTitle("按用户筛选（可多选）")
                .setMultiChoiceItems(names, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("确定", (d, w) -> {
                    userSel.clear();
                    for (int i = 0; i < ids.size(); i++) {
                        if (checked[i]) {
                            userSel.add(ids.get(i));
                        }
                    }
                    userBtn.setText(userLabel(ids));
                    saveFilters();
                    refresh();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private String userLabel(List<Integer> ids) {
        if (userSel.isEmpty() || userSel.size() == ids.size()) {
            return "用户：全部";
        }
        StringBuilder sb = new StringBuilder("用户：");
        boolean first = true;
        for (Integer id : ids) {
            if (userSel.contains(id)) {
                if (!first) {
                    sb.append(',');
                }
                sb.append(id);
                first = false;
            }
        }
        return sb.toString();
    }

    private void pickType() {
        CharSequence[] names = {"用户应用", "系统应用"};
        final boolean[] checked = {typeSel.contains(0), typeSel.contains(1)};
        new AlertDialog.Builder(this)
                .setTitle("按类型筛选（可多选）")
                .setMultiChoiceItems(names, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("确定", (d, w) -> {
                    typeSel.clear();
                    if (checked[0]) {
                        typeSel.add(0);
                    }
                    if (checked[1]) {
                        typeSel.add(1);
                    }
                    typeBtn.setText(typeLabel());
                    saveFilters();
                    refresh();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private static String sortName(int key) {
        switch (key) {
            case 1:
                return "包名";
            case 2:
                return "安装时间";
            case 3:
                return "用户";
            case 4:
                return "类型";
            default:
                return "应用名";
        }
    }

    private String sortLabel() {
        StringBuilder sb = new StringBuilder("排序：");
        for (int i = 0; i < sortKeys.size(); i++) {
            if (i > 0) {
                sb.append('、');
            }
            sb.append(sortName(sortKeys.get(i)));
        }
        return sb.toString();
    }

    private void pickSort() {
        final CharSequence[] names = {"应用名", "包名", "安装时间", "用户", "类型"};
        final boolean[] checked = new boolean[names.length];
        for (Integer key : sortKeys) {
            checked[key] = true;
        }
        final java.util.LinkedHashSet<Integer> order = new java.util.LinkedHashSet<>(sortKeys);
        new AlertDialog.Builder(this)
                .setTitle("排序字段（按勾选顺序，先选优先）")
                .setMultiChoiceItems(names, checked, (d, which, isChecked) -> {
                    order.remove(which);
                    if (isChecked) {
                        order.add(which);
                    }
                })
                .setPositiveButton("确定", (d, w) -> {
                    sortKeys.clear();
                    sortKeys.addAll(order);
                    if (sortKeys.isEmpty()) {
                        sortKeys.add(0);
                    }
                    sortBtn.setText(sortLabel());
                    dirBtn.setText(dirLabel());
                    saveFilters();
                    refresh();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void toggleDir() {
        if (sortKeys.isEmpty()) {
            return;
        }
        final CharSequence[] names = new CharSequence[sortKeys.size()];
        for (int i = 0; i < sortKeys.size(); i++) {
            names[i] = sortName(sortKeys.get(i)) + (ascBy[sortKeys.get(i)] ? " ↑" : " ↓");
        }
        new AlertDialog.Builder(this)
                .setTitle("点一下切换正/倒序")
                .setItems(names, (d, which) -> {
                    int key = sortKeys.get(which);
                    ascBy[key] = !ascBy[key];
                    dirBtn.setText(dirLabel());
                    saveFilters();
                    refresh();
                })
                .show();
    }

    /** 无 root 时的降级：只列当前用户的应用。 */
    private List<LockRow> localApps() {
        List<LockRow> list = new ArrayList<>();
        PackageManager pm = getPackageManager();
        Set<String> launchable = new HashSet<>();
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for (ResolveInfo ri : pm.queryIntentActivities(intent, 0)) {
                if (ri.activityInfo != null) {
                    launchable.add(ri.activityInfo.packageName);
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
                CharSequence label = ai.loadLabel(pm);
                list.add(new LockRow(0, ai.packageName,
                        label == null ? ai.packageName : label.toString(),
                        (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0, 0L,
                        launchable.contains(ai.packageName)));
            }
        } catch (Throwable ignored) {
        }
        return list;
    }

    /** 名单在模块配置里的副本，桌面进程通过 LSPosed 读同一份，不需要 root。 */
    private TreeSet<String> mirrorLocks() {
        TreeSet<String> out = new TreeSet<>();
        String text = getSharedPreferences(Config.PREFS_NAME, 0).getString(LOCK_MIRROR_KEY, "");
        if (text != null) {
            for (String line : text.split("\n")) {
                String v = line.trim();
                if (v.length() > 0) {
                    out.add(v);
                }
            }
        }
        return out;
    }

    private List<LockRow> loadAllApps() {
        String script = "for u in $(pm list users | sed -n 's/.*UserInfo{\\([0-9]*\\):.*/\\1/p'); do "
                + "echo \"@@\"$u; "
                + "pm list packages --user $u | sed 's/^package://' | sed 's/^/A /'; "
                + "pm list packages -s --user $u | sed 's/^package://' | sed 's/^/S /'; "
                + "cmd package query-activities --brief -a android.intent.action.MAIN "
                + "-c android.intent.category.LAUNCHER --user $u 2>/dev/null "
                + "| grep -oE '[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+' | cut -d/ -f1 | sed 's/^/L /'; "
                + "done";
        RootShell.Out out = RootShell.run(script);
        if (out == null || out.text == null || out.text.indexOf("@@") < 0) {
            rootOk = false;
            return localApps();
        }
        rootOk = true;
        Map<Integer, List<String>> pkgsOf = new LinkedHashMap<>();
        Map<Integer, Set<String>> sysOf = new HashMap<>();
        Map<Integer, Set<String>> launchOf = new HashMap<>();
        int uid = -1;
        if (out.text != null) {
            for (String raw : out.text.split("\n")) {
                String line = raw.trim();
                if (line.startsWith("@@")) {
                    uid = toInt(line.substring(2), -1);
                    if (uid >= 0 && !pkgsOf.containsKey(uid)) {
                        pkgsOf.put(uid, new ArrayList<>());
                        sysOf.put(uid, new HashSet<>());
                        launchOf.put(uid, new HashSet<>());
                    }
                } else if (uid >= 0 && line.startsWith("A ")) {
                    pkgsOf.get(uid).add(line.substring(2).trim());
                } else if (uid >= 0 && line.startsWith("S ")) {
                    sysOf.get(uid).add(line.substring(2).trim());
                } else if (uid >= 0 && line.startsWith("L ")) {
                    launchOf.get(uid).add(line.substring(2).trim());
                }
            }
        }
        List<LockRow> list = new ArrayList<>();
        PackageManager pm = getPackageManager();
        for (Map.Entry<Integer, List<String>> entry : pkgsOf.entrySet()) {
            for (String pkg : entry.getValue()) {
                String label = pkg;
                long installed = 0L;
                try {
                    ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                    CharSequence cs = ai.loadLabel(pm);
                    if (cs != null && cs.length() > 0) {
                        label = cs.toString();
                    }
                    PackageInfo pi = pm.getPackageInfo(pkg, 0);
                    installed = pi.firstInstallTime;
                } catch (Throwable ignored) {
                }
                Set<String> sys = sysOf.get(entry.getKey());
                Set<String> launch = launchOf.get(entry.getKey());
                list.add(new LockRow(entry.getKey(), pkg, label, sys != null && sys.contains(pkg), installed,
                        launch != null && launch.contains(pkg)));
            }
        }
        return list;
    }

    private static int toInt(String str, int def) {
        try {
            return Integer.parseInt(str.trim());
        } catch (Throwable th) {
            return def;
        }
    }

    private static boolean isPicked(Set<String> picked, LockRow row) {
        return picked.contains(row.userId + ":" + row.pkg)
                || (row.userId == 0 && picked.contains(row.pkg));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    /** 次按钮：深灰底，避免一屏全是蓝色块。 */
    private Button plainButton(String text, Runnable runnable) {
        Button button = actionButton(text, runnable);
        Ui.paint(button, 0xFF2A323D);
        button.setTextColor(TXT);
        return button;
    }

    private Button actionButton(String text, Runnable runnable) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(-16777216);
        Ui.paint(button, ACCENT);
        Ui.compact(button, 13.0f, 72, 34);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.rightMargin = dp(6);
        button.setLayoutParams(params);
        button.setOnClickListener(v -> {
            try {
                runnable.run();
            } catch (Throwable th) {
                ALog.log("LockList: " + th);
            }
        });
        return button;
    }
}
