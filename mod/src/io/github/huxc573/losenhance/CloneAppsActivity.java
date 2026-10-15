package io.github.huxc573.losenhance;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/* JADX INFO: loaded from: classes.dex */
public class CloneAppsActivity extends Activity {
    private static final int ACCENT = -8530948;
    private static final int BG = -15723496;
    private static final int CARD = -14999513;
    public static final String EXTRA_USER_ID = "clone_user_id";
    public static final String EXTRA_USER_NAME = "clone_user_name";
    private static final Comparator<Row> ORDER = new Comparator<Row>() { // from class: io.github.huxc573.losenhance.CloneAppsActivity.1
        @Override // java.util.Comparator
        public int compare(Row row, Row row2) {
            if (row.system != row2.system) {
                return row.system ? 1 : -1;
            }
            if (row.installed != row2.installed) {
                return row.installed ? -1 : 1;
            }
            return String.valueOf(row.label).compareTo(String.valueOf(row2.label));
        }
    };
    private static final int SYSTEM_CARD = -14996941;
    private static final int TXT = -1512723;
    private static final int TXT_DIM = -6643546;
    private LinearLayout bulkHost;
    private Button bulkToggle;
    private LinearLayout filterBar;
    private LinearLayout listBox;
    private SharedPreferences prefs;
    private EditText search;
    private TextView selInfo;
    private TextView status;
    private TextView subTitle;
    private CheckBox systemToggle;
    private int userId;
    private String userName;
    private int filter = 0;
    private boolean showSystem = false;
    private final List<Row> rows = new ArrayList();
    private final Set<String> checked = new HashSet();
    private boolean bulkOpen = false;

    private static final class Row {
        String customName;
        boolean installed;
        String label;
        String pkg;
        boolean system;

        private Row() {
        }
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.userId = getIntent() != null ? getIntent().getIntExtra(EXTRA_USER_ID, -1) : -1;
        this.userName = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_USER_NAME);
        if (this.userId <= 0) {
            Toast.makeText(this, "缺少分身 id", 1).show();
            finish();
            return;
        }
        AppPrefs.init(this);
        this.prefs = AppPrefs.get(this);
        setContentView(buildUi());
        ALog.log("CloneAppsActivity.onCreate user=" + this.userId);
        reload();
    }

    private View buildUi() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(BG);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        int iDp = dp(14);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        TextView textView = new TextView(this);
        StringBuilder sbAppend = new StringBuilder().append("应用管理 · 分身 ").append(this.userId);
        String str = this.userName;
        textView.setText(sbAppend.append((str == null || str.length() == 0) ? "" : "（" + this.userName + "）").toString());
        textView.setTextColor(TXT);
        textView.setTextSize(18.0f);
        textView.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout2.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("返回设置");
        textView2.setTextColor(ACCENT);
        textView2.setTextSize(14.0f);
        textView2.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.CloneAppsActivity.2
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                CloneAppsActivity.this.finish();
            }
        });
        linearLayout2.addView(textView2);
        linearLayout.addView(linearLayout2);
        TextView textView3 = new TextView(this);
        this.subTitle = textView3;
        textView3.setTextColor(TXT_DIM);
        this.subTitle.setTextSize(12.0f);
        this.subTitle.setPadding(0, dp(6), 0, dp(8));
        this.subTitle.setText("正在读取应用列表…（需要 root）");
        linearLayout.addView(this.subTitle);
        EditText editText = new EditText(this);
        this.search = editText;
        editText.setHint("搜索应用名或包名");
        Ui.styleInput(this.search);
        this.search.setSingleLine(true);
        this.search.setBackgroundColor(CARD);
        this.search.setPadding(dp(10), dp(8), dp(10), dp(8));
        this.search.addTextChangedListener(new TextWatcher() { // from class: io.github.huxc573.losenhance.CloneAppsActivity.3
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                CloneAppsActivity.this.render();
            }
        });
        linearLayout.addView(this.search);
        LinearLayout linearLayout3 = new LinearLayout(this);
        this.filterBar = linearLayout3;
        linearLayout3.setOrientation(0);
        this.filterBar.setPadding(0, dp(10), 0, dp(4));
        this.filterBar.addView(filterButton("全部", 0));
        this.filterBar.addView(filterButton("只看已装", 1));
        this.filterBar.addView(filterButton("只看未装", 2));
        linearLayout.addView(this.filterBar);
        Button button = new Button(this);
        this.bulkToggle = button;
        button.setText("批量操作 ▾");
        this.bulkToggle.setTextColor(-16777216);
        Ui.paint(this.bulkToggle, ACCENT);
        Ui.compact(this.bulkToggle, 13.0f, 56, 30);
        this.bulkToggle.setMinimumWidth(dp(96));
        this.bulkToggle.setMinimumHeight(dp(32));
        this.bulkToggle.setMinWidth(dp(96));
        this.bulkToggle.setMinHeight(dp(32));
        this.bulkToggle.setPadding(dp(10), 0, dp(10), 0);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.topMargin = dp(6);
        layoutParams.bottomMargin = dp(2);
        this.bulkToggle.setLayoutParams(layoutParams);
        this.bulkToggle.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.CloneAppsActivity.4
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                CloneAppsActivity cloneAppsActivity = CloneAppsActivity.this;
                cloneAppsActivity.bulkOpen = !cloneAppsActivity.bulkOpen;
                CloneAppsActivity.this.rebuildBulkBar();
            }
        });
        linearLayout.addView(this.bulkToggle);
        LinearLayout linearLayout4 = new LinearLayout(this);
        this.bulkHost = linearLayout4;
        linearLayout4.setOrientation(1);
        linearLayout.addView(this.bulkHost);
        buildBulkBarViews();
        rebuildBulkBar();
        LinearLayout linearLayout5 = new LinearLayout(this);
        this.listBox = linearLayout5;
        linearLayout5.setOrientation(1);
        linearLayout.addView(this.listBox);
        TextView textView4 = new TextView(this);
        this.status = textView4;
        textView4.setTextColor(TXT_DIM);
        this.status.setTextSize(12.0f);
        this.status.setPadding(0, dp(10), 0, 0);
        this.status.setText("重命名只改桌面上的显示名（重开桌面生效）；安装/卸载需要在 root 下执行。");
        linearLayout.addView(this.status);
        scrollView.addView(linearLayout);
        return scrollView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reload() {
        this.subTitle.setText("正在读取应用列表…（需要 root）");
        new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.CloneAppsActivity.5
            @Override // java.lang.Runnable
            public void run() {
                Set<String> setInstalledPackages = Clones.installedPackages(CloneAppsActivity.this.userId);
                HashSet hashSet = new HashSet(Clones.systemPackages(CloneAppsActivity.this.userId));
                HashSet<String> hashSet2 = new HashSet(Clones.thirdPartyPackages(0));
                ArrayList<String> arrayList = new ArrayList();
                arrayList.addAll(setInstalledPackages);
                for (String str : hashSet2) {
                    if (!arrayList.contains(str)) {
                        arrayList.add(str);
                    }
                }
                final ArrayList arrayList2 = new ArrayList();
                for (String str2 : arrayList) {
                    Row row = new Row();
                    row.pkg = str2;
                    row.label = CloneAppsActivity.this.labelOf(str2);
                    row.installed = setInstalledPackages.contains(str2);
                    row.system = hashSet.contains(str2);
                    row.customName = CloneAppsActivity.this.appNameKeyValue(str2);
                    arrayList2.add(row);
                }
                Collections.sort(arrayList2, CloneAppsActivity.ORDER);
                CloneAppsActivity.this.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.5.1
                    final /* synthetic */ AnonymousClass5 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        if (!CloneAppsActivity.this.isFinishing()) {
                            CloneAppsActivity.this.rows.clear();
                            CloneAppsActivity.this.rows.addAll(arrayList2);
                            Iterator it = arrayList2.iterator();
                            while (it.hasNext()) {
                                boolean z = ((Row) it.next()).installed;
                            }
                            int i = 0;
                            int i2 = 0;
                            for (Row row2 : arrayList2) {
                                if (row2.installed) {
                                    if (row2.system) {
                                        i2++;
                                    } else {
                                        i++;
                                    }
                                }
                            }
                            CloneAppsActivity.this.subTitle.setText("已建三方应用 " + i + " 个，系统应用 " + i2 + " 个");
                            CloneAppsActivity.this.render();
                        }
                    }
                });
            }
        }, "clone-apps-load").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String labelOf(String str) {
        try {
            PackageManager packageManager = getPackageManager();
            return String.valueOf(packageManager.getApplicationLabel(packageManager.getApplicationInfo(str, 0)));
        } catch (Throwable th) {
            return str;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String appNameKeyValue(String str) {
        try {
            return this.prefs.getString(Config.appNameKey(this.userId, str), null);
        } catch (Throwable th) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void render() {
        if (this.listBox == null) {
            return;
        }
        EditText editText = this.search;
        String lowerCase = (editText == null || editText.getText() == null) ? "" : this.search.getText().toString().trim().toLowerCase();
        this.listBox.removeAllViews();
        int i = 0;
        for (Row row : this.rows) {
            String lowerCase2 = (row.label + " " + row.pkg + " " + (row.customName == null ? "" : row.customName)).toLowerCase();
            if (lowerCase.length() <= 0 || lowerCase2.contains(lowerCase)) {
                if (this.filter != 1 || row.installed) {
                    if (this.filter != 2 || !row.installed) {
                        if (this.showSystem || !row.system) {
                            i++;
                            this.listBox.addView(buildRow(row));
                        }
                    }
                }
            }
        }
        if (i == 0) {
            TextView textView = new TextView(this);
            textView.setText(this.rows.isEmpty() ? "没有读到应用（需要 root）" : "没有匹配的应用");
            textView.setTextColor(TXT_DIM);
            textView.setTextSize(14.0f);
            textView.setPadding(0, dp(12), 0, 0);
            this.listBox.addView(textView);
        }
    }

    private View buildRow(final Row row) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackgroundColor(CARD);
        int iDp = dp(10);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(8);
        linearLayout.setLayoutParams(layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(this);
        boolean z = true;
        linearLayout2.setOrientation(1);
        linearLayout2.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textView = new TextView(this);
        String strCloneName = Config.cloneName(this.userId);
        if (row.customName == null || row.customName.length() <= 0) {
            z = false;
        }
        if (z) {
            textView.setText(row.customName + "（自定义，原名 " + row.label + "）");
        } else if (strCloneName != null && strCloneName.length() > 0) {
            textView.setText(row.label + "·" + strCloneName);
        } else {
            textView.setText(row.label);
        }
        textView.setTextColor(TXT);
        textView.setTextSize(15.0f);
        linearLayout2.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText(row.pkg + (row.installed ? "\u3000· 已装" : "\u3000· 未装"));
        textView2.setTextColor(TXT_DIM);
        textView2.setTextSize(11.0f);
        linearLayout2.addView(textView2);
        linearLayout.addView(linearLayout2);
        CheckBox checkBox = new CheckBox(this);
        checkBox.setChecked(this.checked.contains(row.pkg));
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.6
            final /* synthetic */ CloneAppsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public void onCheckedChanged(CompoundButton compoundButton, boolean z2) {
                if (z2) {
                    this.this$0.checked.add(row.pkg);
                } else {
                    this.this$0.checked.remove(row.pkg);
                }
                this.this$0.updateSelInfo();
            }
        });
        linearLayout.addView(checkBox, 0);
        if (row.system) {
            linearLayout.setBackgroundColor(SYSTEM_CARD);
        }
        linearLayout.addView(smallButton("重命名", new Runnable(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.7
            final /* synthetic */ CloneAppsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                this.this$0.showRenameDialog(row);
            }
        }));
        if (!row.installed) {
            linearLayout.addView(smallButton("安装", new Runnable(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.8
                final /* synthetic */ CloneAppsActivity this$0;

                {
                    this.this$0 = this;
                }

                @Override // java.lang.Runnable
                public void run() {
                    this.this$0.applyOne(row.pkg, true);
                }
            }));
        } else {
            linearLayout.addView(dangerButton("卸载", new Runnable(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.9
                final /* synthetic */ CloneAppsActivity this$0;

                {
                    this.this$0 = this;
                }

                @Override // java.lang.Runnable
                public void run() {
                    this.this$0.applyOne(row.pkg, false);
                }
            }));
        }
        return linearLayout;
    }

    private Button filterButton(String str, final int i) {
        Button button = new Button(this);
        button.setText(str);
        button.setTextColor(this.filter == i ? -16777216 : TXT_DIM);
        Ui.paint(button, this.filter == i ? ACCENT : -14013910);
        Ui.compact(button, 12.0f, 56, 28);
        button.setMinimumWidth(dp(52));
        button.setMinimumHeight(dp(32));
        button.setMinWidth(dp(52));
        button.setMinHeight(dp(32));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.leftMargin = dp(4);
        button.setLayoutParams(layoutParams);
        button.setOnClickListener(new View.OnClickListener(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.10
            final /* synthetic */ CloneAppsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                this.this$0.filter = i;
                this.this$0.rebuildFilterBar();
                this.this$0.render();
            }
        });
        return button;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rebuildFilterBar() {
        LinearLayout linearLayout = this.filterBar;
        if (linearLayout == null || linearLayout.getParent() == null) {
            return;
        }
        LinearLayout linearLayout2 = (LinearLayout) this.filterBar.getParent();
        int iIndexOfChild = linearLayout2.indexOfChild(this.filterBar);
        linearLayout2.removeViewAt(iIndexOfChild);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setPadding(0, dp(6), 0, 0);
        this.filterBar = linearLayout3;
        linearLayout3.addView(filterButton("全部", 0));
        linearLayout3.addView(filterButton("只看已装", 1));
        linearLayout3.addView(filterButton("只看未装", 2));
        linearLayout2.addView(linearLayout3, iIndexOfChild);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rebuildBulkBar() {
        Button button;
        if (this.bulkHost == null || (button = this.bulkToggle) == null) {
            return;
        }
        button.setText(this.bulkOpen ? "批量操作 ▴" : "批量操作 ▾");
        this.bulkHost.setVisibility(this.bulkOpen ? 0 : 8);
    }

    private void buildBulkBarViews() {
        LinearLayout linearLayout = this.bulkHost;
        if (linearLayout == null) {
            return;
        }
        linearLayout.removeAllViews();
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setPadding(0, dp(6), 0, dp(2));
        linearLayout2.addView(smallButton("全选", new Runnable() { // from class: io.github.huxc573.losenhance.CloneAppsActivity.11
            @Override // java.lang.Runnable
            public void run() {
                Iterator it = CloneAppsActivity.this.visibleRows().iterator();
                while (it.hasNext()) {
                    CloneAppsActivity.this.checked.add(((Row) it.next()).pkg);
                }
                CloneAppsActivity.this.render();
                CloneAppsActivity.this.updateSelInfo();
            }
        }));
        linearLayout2.addView(smallButton("反选", new Runnable() { // from class: io.github.huxc573.losenhance.CloneAppsActivity.12
            @Override // java.lang.Runnable
            public void run() {
                for (Row row : CloneAppsActivity.this.visibleRows()) {
                    if (CloneAppsActivity.this.checked.contains(row.pkg)) {
                        CloneAppsActivity.this.checked.remove(row.pkg);
                    } else {
                        CloneAppsActivity.this.checked.add(row.pkg);
                    }
                }
                CloneAppsActivity.this.render();
                CloneAppsActivity.this.updateSelInfo();
            }
        }));
        linearLayout2.addView(smallButton("清空", new Runnable() { // from class: io.github.huxc573.losenhance.CloneAppsActivity.13
            @Override // java.lang.Runnable
            public void run() {
                CloneAppsActivity.this.checked.clear();
                CloneAppsActivity.this.render();
                CloneAppsActivity.this.updateSelInfo();
            }
        }));
        linearLayout2.addView(dangerButton("批量卸载", new Runnable() { // from class: io.github.huxc573.losenhance.CloneAppsActivity.14
            @Override // java.lang.Runnable
            public void run() {
                CloneAppsActivity.this.confirmBulkUninstall();
            }
        }));
        this.bulkHost.addView(linearLayout2);
        CheckBox checkBox = new CheckBox(this);
        this.systemToggle = checkBox;
        checkBox.setText("显示分身里的系统应用（默认不显示）");
        this.systemToggle.setTextColor(TXT_DIM);
        this.systemToggle.setTextSize(12.0f);
        this.systemToggle.setPadding(0, dp(10), 0, dp(2));
        this.systemToggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: io.github.huxc573.losenhance.CloneAppsActivity.15
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                CloneAppsActivity.this.showSystem = z;
                CloneAppsActivity.this.render();
            }
        });
        this.systemToggle.setChecked(this.showSystem);
        this.bulkHost.addView(this.systemToggle);
        TextView textView = new TextView(this);
        this.selInfo = textView;
        textView.setTextColor(TXT_DIM);
        this.selInfo.setTextSize(12.0f);
        this.selInfo.setPadding(0, dp(4), 0, 0);
        this.bulkHost.addView(this.selInfo);
        updateSelInfo();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<Row> visibleRows() {
        EditText editText = this.search;
        String lowerCase = (editText == null || editText.getText() == null) ? "" : this.search.getText().toString().trim().toLowerCase();
        ArrayList arrayList = new ArrayList();
        for (Row row : this.rows) {
            String lowerCase2 = (row.label + " " + row.pkg + " " + (row.customName == null ? "" : row.customName)).toLowerCase();
            if (lowerCase.length() <= 0 || lowerCase2.contains(lowerCase)) {
                if (this.filter != 1 || row.installed) {
                    if (this.filter != 2 || !row.installed) {
                        if (this.showSystem || !row.system) {
                            arrayList.add(row);
                        }
                    }
                }
            }
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSelInfo() {
        String str;
        TextView textView = this.selInfo;
        if (textView == null) {
            return;
        }
        if (this.checked.isEmpty()) {
            str = "未选择任何应用（勾选后可批量卸载）";
        } else {
            str = "已选 " + this.checked.size() + " 个";
        }
        textView.setText(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void confirmBulkUninstall() {
        if (this.checked.isEmpty()) {
            Toast.makeText(this, "先勾选要卸载的应用", 0).show();
            return;
        }
        final ArrayList arrayList = new ArrayList(this.checked);
        AlertDialog.Builder title = new AlertDialog.Builder(this).setTitle("批量卸载");
        StringBuilder sbAppend = new StringBuilder().append("将从「");
        String str = this.userName;
        if (str == null) {
            str = "用户 " + this.userId;
        }
        title.setMessage(sbAppend.append(str).append("」卸载 ").append(arrayList.size()).append(" 个应用。\n\n只影响这个分身，主用户和另一个分身不受影响。注意：已装的第三方应用（如微信）数据也会一起删掉，请确认没有勾到它们。").toString()).setPositiveButton("卸载", new DialogInterface.OnClickListener(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.16
            final /* synthetic */ CloneAppsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                this.this$0.runBulkUninstall(arrayList);
            }
        }).setNegativeButton("取消", (DialogInterface.OnClickListener) null).create().show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void runBulkUninstall(final List<String> list) {
        this.subTitle.setText("正在批量卸载 " + list.size() + " 个…（需要 root）");
        new Thread(new Runnable(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.17
            final /* synthetic */ CloneAppsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                Iterator it = list.iterator();
                final int i = 0;
                final int i2 = 0;
                while (it.hasNext()) {
                    if (Clones.uninstallApp(this.this$0.userId, (String) it.next()).ok()) {
                        i++;
                    } else {
                        i2++;
                    }
                }
                this.this$0.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.17.1
                    final /* synthetic */ AnonymousClass17 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        this.this$1.this$0.checked.clear();
                        Toast.makeText(this.this$1.this$0, "卸载完成：成功 " + i + "，失败 " + i2, 1).show();
                        this.this$1.this$0.reload();
                    }
                });
            }
        }, "clone-bulk-uninstall").start();
    }

    private Button smallButton(final String str, final Runnable runnable) {
        Button button = new Button(this);
        button.setText(str);
        button.setTextColor(-16777216);
        Ui.paint(button, ACCENT);
        Ui.compact(button, 12.0f, 56, 28);
        button.setMinimumWidth(dp(52));
        button.setMinimumHeight(dp(32));
        button.setMinWidth(dp(52));
        button.setMinHeight(dp(32));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.leftMargin = dp(4);
        button.setLayoutParams(layoutParams);
        button.setOnClickListener(new View.OnClickListener(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.18
            final /* synthetic */ CloneAppsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ALog.log("应用管理：点按钮「" + str + "」");
                try {
                    runnable.run();
                } catch (Throwable th) {
                    ALog.log("应用管理：按钮「" + str + "」出错 " + th);
                }
            }
        });
        return button;
    }

    private Button dangerButton(String str, Runnable runnable) {
        Button buttonSmallButton = smallButton(str, runnable);
        Ui.paint(buttonSmallButton, -38037);
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showRenameDialog(final Row row) {
        final Dialog dialog = new Dialog(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(CARD);
        int iDp = dp(16);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        TextView textView = new TextView(this);
        textView.setText("改桌面显示名\n" + row.label + "\n" + row.pkg + "\n（只影响这个分身里的图标，重开桌面后生效；留空 = 恢复默认）");
        textView.setTextColor(TXT);
        textView.setTextSize(13.0f);
        linearLayout.addView(textView);
        final EditText editText = new EditText(this);
        editText.setText(row.customName == null ? "" : row.customName);
        editText.setHint(row.label);
        Ui.styleInput(editText);
        editText.setSingleLine(true);
        linearLayout.addView(editText);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.addView(smallButton("保存", new Runnable(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.19
            final /* synthetic */ CloneAppsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                this.this$0.saveName(row.pkg, editText.getText() == null ? "" : editText.getText().toString().trim());
                dialog.dismiss();
            }
        }));
        linearLayout2.addView(smallButton("取消", new Runnable(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.20
            final /* synthetic */ CloneAppsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                dialog.dismiss();
            }
        }));
        linearLayout.addView(linearLayout2);
        dialog.setContentView(linearLayout);
        Ui.makeDialogDark(dialog, linearLayout);
        dialog.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveName(String str, String str2) {
        try {
            SharedPreferences.Editor editorEdit = this.prefs.edit();
            if (str2.length() == 0) {
                editorEdit.remove(Config.appNameKey(this.userId, str));
            } else {
                editorEdit.putString(Config.appNameKey(this.userId, str), str2);
            }
            editorEdit.commit();
            ALog.log("CloneAppsActivity 显示名 user=" + this.userId + " pkg=" + str + " name=" + str2);
            Toast.makeText(this, str2.length() == 0 ? "已恢复默认名（重开桌面生效）" : "已保存（重开桌面生效）", 1).show();
        } catch (Throwable th) {
            Toast.makeText(this, "保存失败：" + th, 1).show();
        }
        for (Row row : this.rows) {
            if (row.pkg.equals(str)) {
                row.customName = str2.length() == 0 ? null : str2;
            }
        }
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyOne(final String str, final boolean z) {
        this.subTitle.setText((z ? "正在安装 " : "正在卸载 ") + str + "…");
        new Thread(new Runnable(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.21
            final /* synthetic */ CloneAppsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                final Clones.Out outInstallApp = z ? Clones.installApp(this.this$0.userId, str) : Clones.uninstallApp(this.this$0.userId, str);
                CloneAppsActivity cloneAppsActivity = this.this$0;
                final boolean z2 = z;
                final String str2 = str;
                cloneAppsActivity.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.CloneAppsActivity.21.1
                    final /* synthetic */ AnonymousClass21 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        String str3;
                        if (this.this$1.this$0.isFinishing()) {
                            return;
                        }
                        CloneAppsActivity cloneAppsActivity2 = this.this$1.this$0;
                        if (outInstallApp.ok()) {
                            str3 = (z2 ? "已装进分身：" : "已从分身卸载：") + str2;
                        } else {
                            str3 = "失败：" + outInstallApp.brief();
                        }
                        Toast.makeText(cloneAppsActivity2, str3, 1).show();
                        this.this$1.this$0.reload();
                    }
                });
            }
        }, "clone-app-apply").start();
    }

    private int dp(int i) {
        return Math.round(i * getResources().getDisplayMetrics().density);
    }
}
