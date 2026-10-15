package io.github.huxc573.losenhance;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.TreeSet;

/* JADX INFO: loaded from: classes.dex */
public class SettingsActivity extends Activity {
    private static final int ACCENT = -8530948;
    private static final int BG = -15723496;
    private static final int CARD = -14999513;
    private static final String LOCK_MIRROR = "locklist_mirror";
    private static final int REQ_EXPORT = 1001;
    private static final int REQ_IMPORT = 1002;
    private static final int TXT = -1512723;
    private static final int TXT_DIM = -6643546;
    private static int sTab = 0;
    private TextView backupStatus;
    private CheckBox clearAllCheck;
    private CheckBox clearAllLongPressCheck;
    private int cloneCount;
    private EditText cloneIdInput;
    private LinearLayout cloneListBox;
    private EditText cloneNameInput;
    private TextView cloneStatus;
    private EditText colsInput;
    private CheckBox drawerLockCheck;
    private EditText folderAlphaInput;
    private CheckBox fullShotCheck;
    private CheckBox lockBadgeCheck;
    private CheckBox lockCheck;
    private TextView lockStatus;
    private CheckBox lockUnresCheck;
    private CheckBox menuLockCheck;
    private SharedPreferences prefs;
    private CheckBox renameShotCheck;
    private EditText rowsInput;
    private CheckBox shareMediaBox;
    private TextView shareMediaStatus;
    private CheckBox shortcutLockCheck;
    private TextView status;
    private CheckBox threeFingerCheck;
    private CheckBox threeFingerSwallowCheck;
    private final List<CheckBox> fiveGChecks = new ArrayList();
    private final List<Integer> fiveGSlots = new ArrayList();
    private List<Clones.Profile> lastClones = new ArrayList();
    private boolean interacted = false;
    private boolean resumedOnce = false;

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        AppPrefs.init(this);
        boolean zConnected = AppPrefs.connected();
        SharedPreferences sharedPreferences = AppPrefs.get(this);
        this.prefs = sharedPreferences;
        boolean z = sharedPreferences.getBoolean(Config.KEY_LOCKSCREEN_ENABLED, true);
        applyLockEntries(this.prefs.getBoolean(Config.KEY_LOCK_ENTRY_DRAWER, z), this.prefs.getBoolean(Config.KEY_LOCK_ENTRY_SHORTCUT, z));
        setContentView(buildUi());
        ALog.log("SettingsActivity.onCreate 框架已连接=" + AppPrefs.connected());
        cloneRefresh();
        checkLocks();
        if (!zConnected) {
            this.status.setText(((Object) this.status.getText()) + "\n未连接 Xposed 服务：设置只存在本机。");
        }
        if (!zConnected) {
            new Handler().postDelayed(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.1
                @Override // java.lang.Runnable
                public void run() {
                    if (!SettingsActivity.this.isFinishing() && !SettingsActivity.this.isDestroyed() && !SettingsActivity.this.interacted && SettingsActivity.this.hasWindowFocus() && AppPrefs.connected()) {
                        ALog.log("服务已连上，重建界面刷新配置值");
                        SettingsActivity.this.recreate();
                    }
                }
            }, 1500L);
        }
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.resumedOnce && this.status != null) {
            cloneRefresh();
        } else {
            this.resumedOnce = true;
        }
    }

    private View buildUi() {
        String string;
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(BG);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        int iDp = dp(20);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        scrollView.addView(linearLayout);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        TextView textView = new TextView(this);
        textView.setText("LOS Enhance");
        textView.setTextColor(TXT);
        textView.setTextSize(26.0f);
        textView.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout2.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("⋮");
        textView2.setTextColor(TXT);
        textView2.setTextSize(28.0f);
        textView2.setPadding(dp(16), dp(4), dp(16), dp(4));
        textView2.setClickable(true);
        textView2.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.2
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                SettingsActivity.this.showMoreMenu(view);
            }
        });
        linearLayout2.addView(textView2);
        linearLayout.addView(linearLayout2);
        TextView textView3 = new TextView(this);
        textView3.setText("桌面增强 · 改完从右上角菜单重启对应进程");
        textView3.setTextColor(TXT_DIM);
        textView3.setTextSize(12.0f);
        linearLayout.addView(textView3);
        linearLayout.addView(section("文件夹网格"));
        LinearLayout linearLayoutCard = card();
        this.colsInput = numberRow(linearLayoutCard, "列数", this.prefs.getInt(Config.KEY_COLS, 3));
        this.rowsInput = numberRow(linearLayoutCard, "行数", this.prefs.getInt(Config.KEY_ROWS, 5));
        TextView textView4 = new TextView(this);
        textView4.setText("所有网格档位生效，范围 1–10（默认 3 x 5）。");
        textView4.setTextColor(TXT_DIM);
        textView4.setTextSize(12.0f);
        textView4.setPadding(0, dp(6), 0, 0);
        linearLayoutCard.addView(textView4);
        linearLayout.addView(linearLayoutCard);
        linearLayout.addView(section("桌面文件夹"));
        LinearLayout linearLayoutCard2 = card();
        this.folderAlphaInput = numberRow(linearLayoutCard2, "背景透明度 %", this.prefs.getInt(Config.KEY_FOLDER_BG_ALPHA, 0));
        TextView textView5 = new TextView(this);
        textView5.setText("0 = 完全透明（默认），100 = 原样；只管桌面上闭合的文件夹。");
        textView5.setTextColor(TXT_DIM);
        textView5.setTextSize(12.0f);
        textView5.setPadding(0, dp(6), 0, 0);
        linearLayoutCard2.addView(textView5);
        linearLayout.addView(linearLayoutCard2);
        linearLayout.addView(section("最近任务"));
        LinearLayout linearLayoutCard3 = card();
        CheckBox checkBox = new CheckBox(this);
        this.lockCheck = checkBox;
        checkBox.setText("允许锁定任务");
        this.lockCheck.setTextColor(TXT);
        this.lockCheck.setTextSize(15.0f);
        this.lockCheck.setChecked(this.prefs.getBoolean(Config.KEY_LOCK_ENABLED, true));
        linearLayoutCard3.addView(this.lockCheck);
        CheckBox checkBox2 = new CheckBox(this);
        this.lockUnresCheck = checkBox2;
        checkBox2.setText("锁定任务时同时设为后台无限制");
        this.lockUnresCheck.setTextColor(TXT);
        this.lockUnresCheck.setTextSize(15.0f);
        this.lockUnresCheck.setChecked(this.prefs.getBoolean(Config.KEY_LOCK_UNRESTRICTED, true));
        linearLayoutCard3.addView(this.lockUnresCheck);
        CheckBox checkBox3 = new CheckBox(this);
        this.lockBadgeCheck = checkBox3;
        checkBox3.setText("在卡片上显示锁标识");
        this.lockBadgeCheck.setTextColor(TXT);
        this.lockBadgeCheck.setTextSize(15.0f);
        this.lockBadgeCheck.setChecked(this.prefs.getBoolean(Config.KEY_LOCK_BADGE, true));
        linearLayoutCard3.addView(this.lockBadgeCheck);
        TextView textView6 = new TextView(this);
        textView6.setText("关掉后：菜单没有锁定项、卡片没有锁标识、清所有不再保留任务。锁定项在卡片菜单的「应用截图」下方。");
        textView6.setTextColor(TXT_DIM);
        textView6.setTextSize(12.0f);
        textView6.setPadding(0, dp(6), 0, 0);
        linearLayoutCard3.addView(textView6);
        linearLayout.addView(linearLayoutCard3);
        linearLayout.addView(section("最近任务 · 底部操作栏"));
        LinearLayout linearLayoutCard4 = card();
        CheckBox checkBox4 = new CheckBox(this);
        this.clearAllCheck = checkBox4;
        checkBox4.setText("显示「清除所有」按钮");
        this.clearAllCheck.setTextColor(TXT);
        this.clearAllCheck.setTextSize(15.0f);
        this.clearAllCheck.setChecked(this.prefs.getBoolean(Config.KEY_CLEAR_ALL_BTN, true));
        linearLayoutCard4.addView(this.clearAllCheck);
        CheckBox checkBox5 = new CheckBox(this);
        this.fullShotCheck = checkBox5;
        checkBox5.setText("「屏幕截图」按真实的整屏截图执行");
        this.fullShotCheck.setTextColor(TXT);
        this.fullShotCheck.setTextSize(15.0f);
        this.fullShotCheck.setChecked(this.prefs.getBoolean(Config.KEY_FULL_SHOT, true));
        linearLayoutCard4.addView(this.fullShotCheck);
        CheckBox checkBox6 = new CheckBox(this);
        this.renameShotCheck = checkBox6;
        checkBox6.setText("卡片菜单里的「屏幕截图」改名为「应用截图」");
        this.renameShotCheck.setTextColor(TXT);
        this.renameShotCheck.setTextSize(15.0f);
        this.renameShotCheck.setChecked(this.prefs.getBoolean(Config.KEY_RENAME_SHOT, true));
        linearLayoutCard4.addView(this.renameShotCheck);
        CheckBox checkBox7 = new CheckBox(this);
        this.clearAllLongPressCheck = checkBox7;
        checkBox7.setText("长按「清除所有」打开「正在运行的服务」");
        this.clearAllLongPressCheck.setTextColor(TXT);
        this.clearAllLongPressCheck.setTextSize(15.0f);
        this.clearAllLongPressCheck.setChecked(this.prefs.getBoolean(Config.KEY_CLEAR_ALL_LONGPRESS, false));
        linearLayoutCard4.addView(this.clearAllLongPressCheck);
        TextView textView7 = new TextView(this);
        textView7.setText("「清除所有」在底部「屏幕截图」右边，清任务时保留锁定项。最后一项是长按（约 0.5 秒）入口：长按打开「正在运行的服务」，这次不清任务。");
        textView7.setTextColor(TXT_DIM);
        textView7.setTextSize(12.0f);
        textView7.setPadding(0, dp(6), 0, 0);
        linearLayoutCard4.addView(textView7);
        linearLayout.addView(linearLayoutCard4);
        linearLayout.addView(section("屏幕锁屏"));
        LinearLayout linearLayoutCard5 = card();
        boolean z = this.prefs.getBoolean(Config.KEY_LOCKSCREEN_ENABLED, true);
        CheckBox checkBox8 = new CheckBox(this);
        this.drawerLockCheck = checkBox8;
        checkBox8.setText("应用抽屉里的「一键锁屏」图标");
        this.drawerLockCheck.setTextColor(TXT);
        this.drawerLockCheck.setTextSize(15.0f);
        this.drawerLockCheck.setChecked(this.prefs.getBoolean(Config.KEY_LOCK_ENTRY_DRAWER, z));
        linearLayoutCard5.addView(this.drawerLockCheck);
        CheckBox checkBox9 = new CheckBox(this);
        this.shortcutLockCheck = checkBox9;
        checkBox9.setText("长按图标的「一键锁屏」快捷方式");
        this.shortcutLockCheck.setTextColor(TXT);
        this.shortcutLockCheck.setTextSize(15.0f);
        this.shortcutLockCheck.setChecked(this.prefs.getBoolean(Config.KEY_LOCK_ENTRY_SHORTCUT, z));
        linearLayoutCard5.addView(this.shortcutLockCheck);
        CheckBox checkBox10 = new CheckBox(this);
        this.menuLockCheck = checkBox10;
        checkBox10.setText("桌面长按菜单里的「一键锁屏」");
        this.menuLockCheck.setTextColor(TXT);
        this.menuLockCheck.setTextSize(15.0f);
        this.menuLockCheck.setChecked(this.prefs.getBoolean(Config.KEY_LOCK_ENTRY_MENU, z));
        linearLayoutCard5.addView(this.menuLockCheck);
        TextView textView8 = new TextView(this);
        textView8.setText("三个入口分别开关，默认都开。");
        textView8.setTextColor(TXT_DIM);
        textView8.setTextSize(12.0f);
        textView8.setPadding(0, dp(6), 0, 0);
        linearLayoutCard5.addView(textView8);
        linearLayout.addView(linearLayoutCard5);
        linearLayout.addView(section("手势"));
        LinearLayout linearLayoutCard6 = card();
        CheckBox checkBox11 = new CheckBox(this);
        this.threeFingerCheck = checkBox11;
        checkBox11.setText("三指下滑 = 全屏截图");
        this.threeFingerCheck.setTextColor(TXT);
        this.threeFingerCheck.setTextSize(15.0f);
        this.threeFingerCheck.setChecked(this.prefs.getBoolean(Config.KEY_THREE_FINGER, true));
        linearLayoutCard6.addView(this.threeFingerCheck);
        CheckBox checkBox12 = new CheckBox(this);
        this.threeFingerSwallowCheck = checkBox12;
        checkBox12.setText("三指下滑时不带动页面滚动（掐掉应用手势）");
        this.threeFingerSwallowCheck.setTextColor(TXT);
        this.threeFingerSwallowCheck.setTextSize(15.0f);
        this.threeFingerSwallowCheck.setChecked(this.prefs.getBoolean(Config.KEY_THREE_FINGER_SWALLOW, true));
        linearLayoutCard6.addView(this.threeFingerSwallowCheck);
        TextView textView9 = new TextView(this);
        textView9.setText("任何界面三指下滑即整屏截图。开关改动下次生效，不用重启系统。");
        textView9.setTextColor(TXT_DIM);
        textView9.setTextSize(12.0f);
        textView9.setPadding(0, dp(6), 0, 0);
        linearLayoutCard6.addView(textView9);
        linearLayout.addView(linearLayoutCard6);
        linearLayout.addView(section("5G 网络"));
        LinearLayout linearLayoutCard7 = card();
        try {
            string = Settings.Global.getString(getContentResolver(), Net5G.KEY_DEVICE_CAP);
        } catch (Throwable th) {
            string = null;
        }
        if (string != null && string.contains("nr=0")) {
            TextView textView10 = new TextView(this);
            textView10.setText("本机不支持 5G，这些开关没有效果。");
            textView10.setTextColor(TXT_DIM);
            textView10.setTextSize(15.0f);
            linearLayoutCard7.addView(textView10);
        }
        List<SimSlots.Slot> listDetect = SimSlots.detect(this);
        if (listDetect.isEmpty()) {
            TextView textView11 = new TextView(this);
            textView11.setText("没有检测到 SIM 卡");
            textView11.setTextColor(TXT_DIM);
            textView11.setTextSize(15.0f);
            linearLayoutCard7.addView(textView11);
        }
        for (SimSlots.Slot slot : listDetect) {
            int i = slot.index;
            CheckBox checkBox13 = new CheckBox(this);
            checkBox13.setText("关闭 " + (slot.name == null ? "SIM " + (i + 1) : slot.name) + " 的 5G");
            checkBox13.setTextColor(TXT);
            checkBox13.setTextSize(15.0f);
            checkBox13.setChecked(this.prefs.contains(Config.fiveGOffKey(i)) && this.prefs.getBoolean(Config.fiveGOffKey(i), false));
            linearLayoutCard7.addView(checkBox13);
            this.fiveGChecks.add(checkBox13);
            this.fiveGSlots.add(Integer.valueOf(i));
        }
        TextView textView12 = new TextView(this);
        textView12.setText("勾选 = 关闭该卡 5G，取消 = 恢复；保存后约 3 秒生效，只动 5G 这一档。");
        textView12.setTextColor(TXT_DIM);
        textView12.setTextSize(12.0f);
        textView12.setPadding(0, dp(6), 0, 0);
        linearLayoutCard7.addView(textView12);
        linearLayout.addView(linearLayoutCard7);
        Button button = new Button(this);
        button.setText("保存");
        button.setTextColor(-16777216);
        Ui.paint(button, ACCENT);
        Ui.compact(button, 13.0f, 52, 34);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(20);
        button.setLayoutParams(layoutParams);
        button.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                SettingsActivity.this.save();
            }
        });
        linearLayout.addView(button);
        TextView textView13 = new TextView(this);
        this.status = textView13;
        textView13.setTextColor(TXT_DIM);
        this.status.setTextSize(12.0f);
        this.status.setPadding(0, dp(12), 0, 0);
        this.status.setText("当前保存值：列 " + this.prefs.getInt(Config.KEY_COLS, 3) + " / 行 " + this.prefs.getInt(Config.KEY_ROWS, 5) + " / 锁定 " + (this.prefs.getBoolean(Config.KEY_LOCK_ENABLED, true) ? "开" : "关") + " / 文件夹透明度 " + this.prefs.getInt(Config.KEY_FOLDER_BG_ALPHA, 0) + "% / 5G " + fiveGSummary());
        linearLayout.addView(this.status);
        linearLayout.addView(section("配置备份"));
        LinearLayout linearLayoutCard8 = card();
        TextView textView14 = new TextView(this);
        textView14.setText("导出 = 把上面的设置 + 桌面那份锁定名单合成一个 JSON，存哪儿、叫什么名字都由你在系统文件选择器里挑；导入 = 选一个之前导出的 JSON 读回来，完成后自动重启桌面。");
        textView14.setTextColor(TXT_DIM);
        textView14.setTextSize(12.0f);
        linearLayoutCard8.addView(textView14);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setPadding(0, dp(10), 0, 0);
        linearLayout3.addView(cloneButton("导出配置", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.4
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.doExport();
            }
        }));
        linearLayout3.addView(cloneButton("导入配置", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.5
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.doImport();
            }
        }));
        linearLayoutCard8.addView(linearLayout3);
        TextView textView15 = new TextView(this);
        this.backupStatus = textView15;
        textView15.setTextColor(TXT_DIM);
        this.backupStatus.setTextSize(12.0f);
        this.backupStatus.setPadding(0, dp(8), 0, 0);
        linearLayoutCard8.addView(this.backupStatus);
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        linearLayout4.setPadding(0, dp(12), 0, 0);
        linearLayout4.addView(cloneButton("检查锁定名单", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.6
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.checkLocks();
            }
        }));
        linearLayout4.addView(cloneButton("从镜像恢复", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.7
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.restoreLocks();
            }
        }));
        linearLayoutCard8.addView(linearLayout4);
        TextView textView16 = new TextView(this);
        this.lockStatus = textView16;
        textView16.setTextColor(TXT_DIM);
        this.lockStatus.setTextSize(12.0f);
        this.lockStatus.setPadding(0, dp(6), 0, 0);
        linearLayoutCard8.addView(this.lockStatus);
        linearLayout.addView(linearLayoutCard8);
        final LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(1);
        while (linearLayout.getChildCount() > 0) {
            View childAt = linearLayout.getChildAt(0);
            linearLayout.removeViewAt(0);
            linearLayout5.addView(childAt);
        }
        final LinearLayout linearLayout6 = new LinearLayout(this);
        linearLayout6.setOrientation(1);
        final TextView textViewTabButton = tabButton("桌面与任务");
        final TextView textViewTabButton2 = tabButton("应用分身");
        LinearLayout linearLayout7 = new LinearLayout(this);
        linearLayout7.setOrientation(0);
        linearLayout7.setPadding(0, 0, 0, dp(4));
        linearLayout7.addView(textViewTabButton);
        linearLayout7.addView(textViewTabButton2);
        textViewTabButton.setTextColor(ACCENT);
        textViewTabButton.setOnClickListener(new View.OnClickListener(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.8
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                int unused = SettingsActivity.sTab = 0;
                linearLayout5.setVisibility(0);
                linearLayout6.setVisibility(8);
                textViewTabButton.setTextColor(SettingsActivity.ACCENT);
                textViewTabButton2.setTextColor(SettingsActivity.TXT_DIM);
            }
        });
        textViewTabButton2.setOnClickListener(new View.OnClickListener(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.9
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                int unused = SettingsActivity.sTab = 1;
                linearLayout5.setVisibility(8);
                linearLayout6.setVisibility(0);
                textViewTabButton.setTextColor(SettingsActivity.TXT_DIM);
                textViewTabButton2.setTextColor(SettingsActivity.ACCENT);
                this.this$0.cloneRefresh();
            }
        });
        linearLayout.addView(linearLayout7);
        linearLayout.addView(linearLayout5);
        linearLayout.addView(linearLayout6);
        if (sTab == 1) {
            linearLayout5.setVisibility(8);
            linearLayout6.setVisibility(0);
            textViewTabButton.setTextColor(TXT_DIM);
            textViewTabButton2.setTextColor(ACCENT);
        } else {
            linearLayout6.setVisibility(8);
        }
        linearLayout6.addView(section("应用分身"));
        LinearLayout linearLayoutCard9 = card();
        TextView textView17 = new TextView(this);
        textView17.setText("以下操作需要 root（su）：读名单、新建/删除分身、给分身装或卸应用");
        textView17.setTextColor(-18324);
        textView17.setTextSize(12.0f);
        textView17.setPadding(0, 0, 0, dp(6));
        linearLayoutCard9.addView(textView17);
        TextView textView18 = new TextView(this);
        this.cloneStatus = textView18;
        textView18.setTextColor(TXT_DIM);
        this.cloneStatus.setTextSize(12.0f);
        this.cloneStatus.setText("正在读取分身状态…（需要 root）");
        linearLayoutCard9.addView(this.cloneStatus);
        LinearLayout linearLayout8 = new LinearLayout(this);
        linearLayout8.setOrientation(0);
        linearLayout8.setGravity(16);
        EditText editText = new EditText(this);
        this.cloneNameInput = editText;
        editText.setHint("分身名字（留空自动取名）");
        this.cloneNameInput.setTextColor(TXT);
        this.cloneNameInput.setHintTextColor(TXT_DIM);
        this.cloneNameInput.setSingleLine(true);
        this.cloneNameInput.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout8.addView(this.cloneNameInput);
        linearLayout8.addView(cloneButton("新建分身", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.10
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.cloneCreate();
            }
        }));
        linearLayoutCard9.addView(linearLayout8);
        EditText editText2 = new EditText(this);
        this.cloneIdInput = editText2;
        editText2.setHint("目标 ID（可选，如 900；留空自动分配）");
        this.cloneIdInput.setTextColor(TXT);
        this.cloneIdInput.setHintTextColor(TXT_DIM);
        this.cloneIdInput.setSingleLine(true);
        this.cloneIdInput.setInputType(2);
        this.cloneIdInput.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        linearLayoutCard9.addView(this.cloneIdInput);
        LinearLayout linearLayout9 = new LinearLayout(this);
        this.cloneListBox = linearLayout9;
        linearLayout9.setOrientation(1);
        linearLayoutCard9.addView(this.cloneListBox);
        linearLayoutCard9.addView(cloneButton("刷新分身列表", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.11
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.cloneRefresh();
            }
        }));
        CheckBox checkBox14 = new CheckBox(this);
        this.shareMediaBox = checkBox14;
        checkBox14.setText("分身共享主用户的相册 / 文件 / 下载（默认关）");
        this.shareMediaBox.setTextColor(TXT);
        this.shareMediaBox.setTextSize(14.0f);
        this.shareMediaBox.setPadding(0, dp(10), 0, 0);
        this.shareMediaBox.setChecked(Config.cloneShareMedia());
        this.shareMediaBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.12
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public void onCheckedChanged(CompoundButton compoundButton, boolean z2) {
                SettingsActivity.this.applyShareMedia(z2);
            }
        });
        linearLayoutCard9.addView(this.shareMediaBox);
        TextView textView19 = new TextView(this);
        this.shareMediaStatus = textView19;
        textView19.setTextColor(TXT_DIM);
        this.shareMediaStatus.setTextSize(12.0f);
        this.shareMediaStatus.setPadding(0, dp(4), 0, 0);
        this.shareMediaStatus.setText("正在读取…");
        linearLayoutCard9.addView(this.shareMediaStatus);
        refreshShareMediaStatus();
        TextView textView20 = new TextView(this);
        textView20.setText("分身是系统的 clone profile，数量上限由系统规则决定（状态行里的数字是现读的）。删除会连同该分身的数据一起删掉，无法恢复。名字只是它在你系统用户列表里的显示名（普通应用读不到别人的用户信息，也不会靠名字判断分身）；留空则用「用户N」。");
        textView20.setTextColor(TXT_DIM);
        textView20.setTextSize(12.0f);
        textView20.setPadding(0, dp(6), 0, 0);
        linearLayoutCard9.addView(textView20);
        linearLayout6.addView(linearLayoutCard9);
        Ui.tintControls(scrollView);
        scrollView.setOnTouchListener(new View.OnTouchListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.13
            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                SettingsActivity.this.interacted = true;
                return false;
            }
        });
        return scrollView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void save() {
        int i = parse(this.colsInput, 3);
        int i2 = parse(this.rowsInput, 5);
        int range = parseRange(this.folderAlphaInput, 0, 0, 100);
        this.prefs.edit().putInt(Config.KEY_COLS, i).putInt(Config.KEY_ROWS, i2).putInt(Config.KEY_FOLDER_BG_ALPHA, range).putBoolean(Config.KEY_LOCK_ENABLED, this.lockCheck.isChecked()).putBoolean(Config.KEY_LOCK_UNRESTRICTED, this.lockUnresCheck.isChecked()).putBoolean(Config.KEY_LOCK_BADGE, this.lockBadgeCheck.isChecked()).putBoolean(Config.KEY_LOCK_ENTRY_DRAWER, this.drawerLockCheck.isChecked()).putBoolean(Config.KEY_LOCK_ENTRY_SHORTCUT, this.shortcutLockCheck.isChecked()).putBoolean(Config.KEY_LOCK_ENTRY_MENU, this.menuLockCheck.isChecked()).putBoolean(Config.KEY_CLEAR_ALL_BTN, this.clearAllCheck.isChecked()).putBoolean(Config.KEY_FULL_SHOT, this.fullShotCheck.isChecked()).putBoolean(Config.KEY_RENAME_SHOT, this.renameShotCheck.isChecked()).putBoolean(Config.KEY_CLEAR_ALL_LONGPRESS, this.clearAllLongPressCheck.isChecked()).putBoolean(Config.KEY_THREE_FINGER, this.threeFingerCheck.isChecked()).putBoolean(Config.KEY_THREE_FINGER_SWALLOW, this.threeFingerSwallowCheck.isChecked()).commit();
        if (!this.fiveGChecks.isEmpty()) {
            SharedPreferences.Editor editorEdit = this.prefs.edit();
            for (int i3 = 0; i3 < this.fiveGChecks.size(); i3++) {
                editorEdit.putBoolean(Config.fiveGOffKey(this.fiveGSlots.get(i3).intValue()), this.fiveGChecks.get(i3).isChecked());
            }
            editorEdit.commit();
        }
        ALog.log("保存设置 框架已连接=" + AppPrefs.connected() + " -> " + this.prefs.getAll());
        applyLockEntries(this.drawerLockCheck.isChecked(), this.shortcutLockCheck.isChecked());
        this.colsInput.setText(String.valueOf(i));
        this.rowsInput.setText(String.valueOf(i2));
        this.folderAlphaInput.setText(String.valueOf(range));
        this.status.setText("已保存：列 " + i + " / 行 " + i2 + " / 锁定 " + (this.lockCheck.isChecked() ? "开" : "关") + " / 文件夹透明度 " + range + "% / 5G " + fiveGSummary());
        Toast.makeText(this, "已保存：5G 约 3 秒生效，其余重开对应进程生效", 0).show();
    }

    private void applyLockEntries(boolean z, boolean z2) {
        setComponentEnabled(LockActivity.class, z);
        setComponentEnabled(LockShortcutActivity.class, z2);
        applyLockShortcut(z2);
    }

    private void applyLockShortcut(boolean z) {
        try {
            ShortcutManager shortcutManager = (ShortcutManager) getSystemService(ShortcutManager.class);
            if (shortcutManager == null) {
                return;
            }
            if (!z) {
                shortcutManager.removeAllDynamicShortcuts();
                ALog.log("lock shortcut removed");
                return;
            }
            Intent intent = new Intent(this, (Class<?>) LockShortcutActivity.class);
            intent.setAction("android.intent.action.MAIN");
            ShortcutInfo.Builder intent2 = new ShortcutInfo.Builder(this, "lock_screen").setShortLabel("一键锁屏").setLongLabel("一键锁屏").setIntent(intent);
            int identifier = getResources().getIdentifier("lock_closed", "drawable", getPackageName());
            if (identifier != 0) {
                intent2.setIcon(Icon.createWithResource(this, identifier));
            }
            shortcutManager.setDynamicShortcuts(Collections.singletonList(intent2.build()));
            ALog.log("lock shortcut set");
        } catch (Throwable th) {
            ALog.log("applyLockShortcut 失败: " + th);
        }
    }

    private void setComponentEnabled(Class<?> cls, boolean z) {
        int i;
        try {
            ComponentName componentName = new ComponentName(this, cls);
            if (z) {
                i = 1;
            } else {
                i = 2;
            }
            getPackageManager().setComponentEnabledSetting(componentName, i, 1);
            ALog.log("component " + cls.getSimpleName() + " enabled=" + z);
        } catch (Throwable th) {
            ALog.log("setComponentEnabled(" + cls.getSimpleName() + ") 失败: " + th);
        }
    }

    private String fiveGSummary() {
        if (this.fiveGChecks.isEmpty()) {
            return "无 SIM";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < this.fiveGChecks.size(); i++) {
            if (i > 0) {
                sb.append(" · ");
            }
            sb.append("卡").append(this.fiveGSlots.get(i).intValue() + 1).append(this.fiveGChecks.get(i).isChecked() ? "关5G" : "允许5G");
        }
        return sb.toString();
    }

    private int parse(EditText editText, int i) {
        return parseRange(editText, i, 1, 10);
    }

    private int parseRange(EditText editText, int i, int i2, int i3) {
        try {
            int i4 = Integer.parseInt(editText.getText().toString().trim());
            if (i4 >= i2) {
                i2 = i4;
            }
            if (i2 <= i3) {
                return i2;
            }
            return i3;
        } catch (Throwable th) {
            return i;
        }
    }

    private TextView section(String str) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(ACCENT);
        textView.setTextSize(13.0f);
        textView.setPadding(0, dp(18), 0, dp(8));
        return textView;
    }

    private LinearLayout card() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(CARD);
        int iDp = dp(14);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        return linearLayout;
    }

    private EditText numberRow(LinearLayout linearLayout, String str, int i) {
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(TXT);
        textView.setTextSize(15.0f);
        textView.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout2.addView(textView);
        EditText editText = new EditText(this);
        editText.setInputType(2);
        editText.setText(String.valueOf(i));
        editText.setTextColor(TXT);
        editText.setTextSize(15.0f);
        editText.setGravity(17);
        editText.setSelectAllOnFocus(true);
        editText.setLayoutParams(new LinearLayout.LayoutParams(dp(80), -2));
        linearLayout2.addView(editText);
        linearLayout.addView(linearLayout2);
        return editText;
    }

    private int dp(int i) {
        return Math.round(i * getResources().getDisplayMetrics().density);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showMoreMenu(View view) {
        PopupMenu popupMenu = new PopupMenu(this, view);
        popupMenu.getMenu().add("打开「正在运行的服务」（无需 root）");
        popupMenu.getMenu().add("保存并重启桌面（需 root）");
        popupMenu.getMenu().add("重启桌面（需 root）");
        popupMenu.getMenu().add("保存并重启状态栏（需 root）");
        popupMenu.getMenu().add("重启框架（system_server，需 root）");
        popupMenu.getMenu().add("重启状态栏（需 root）");
        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.14
            @Override // android.widget.PopupMenu.OnMenuItemClickListener
            public boolean onMenuItemClick(MenuItem menuItem) {
                String string = menuItem.getTitle() == null ? "" : menuItem.getTitle().toString();
                if (string.startsWith("保存")) {
                    SettingsActivity.this.save();
                }
                if (string.contains("正在运行的服务")) {
                    String strOpen = RunningServices.open(SettingsActivity.this);
                    Toast.makeText(SettingsActivity.this, strOpen == null ? "已打开" : "打不开：" + strOpen, 1).show();
                    return true;
                }
                if (string.contains("框架")) {
                    SettingsActivity.this.restartSystemServer();
                } else if (string.contains("状态栏")) {
                    SettingsActivity.this.restartSystemUi();
                } else {
                    SettingsActivity.this.restartLauncher();
                }
                return true;
            }
        });
        popupMenu.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restartSystemUi() {
        try {
            Runtime.getRuntime().exec(new String[]{"su", "-c", "killall com.android.systemui"});
            Toast.makeText(this, "状态栏已重启", 0).show();
        } catch (Throwable th) {
            ALog.log("restartSystemUi 失败: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restartSystemServer() {
        try {
            Runtime.getRuntime().exec(new String[]{"su", "-c", "killall system_server"});
            Toast.makeText(this, "框架重启中：所有应用会重启，界面闪一下", 1).show();
        } catch (Throwable th) {
            ALog.log("restartSystemServer 失败: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restartLauncher() {
        try {
            Runtime.getRuntime().exec(new String[]{"su", "-c", "killall com.android.launcher3"});
            Toast.makeText(this, "桌面已重启", 0).show();
        } catch (Throwable th) {
            try {
                Runtime.getRuntime().exec(new String[]{"killall", "com.android.launcher3"});
            } catch (Throwable th2) {
            }
        }
    }

    private TextView tabButton(String str) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(15.0f);
        textView.setPadding(dp(10), dp(8), dp(18), dp(8));
        textView.setTextColor(TXT_DIM);
        return textView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyShareMedia(final boolean z) {
        TextView textView = this.shareMediaStatus;
        if (textView != null) {
            textView.setText(z ? "正在切换为共享…" : "正在恢复独立…");
        }
        new Thread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.15
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                final int iApply = CloneMedia.apply(z);
                this.this$0.prefs.edit().putBoolean(Config.KEY_CLONE_SHARE_MEDIA, z).apply();
                SettingsActivity settingsActivity = this.this$0;
                final boolean z2 = z;
                settingsActivity.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.15.1
                    final /* synthetic */ AnonymousClass15 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        String str;
                        SettingsActivity settingsActivity2 = this.this$1.this$0;
                        if (iApply < 0) {
                            str = "切换失败（需要 root）";
                        } else {
                            str = z2 ? "已对 " + iApply + " 个分身开启共享" : "已对 " + iApply + " 个分身恢复独立";
                        }
                        Toast.makeText(settingsActivity2, str, 1).show();
                        this.this$1.this$0.refreshShareMediaStatus();
                    }
                });
            }
        }, "clone-share-media").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshShareMediaStatus() {
        if (this.shareMediaStatus == null) {
            return;
        }
        new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.16
            @Override // java.lang.Runnable
            public void run() {
                final String strStatus = CloneMedia.status();
                SettingsActivity.this.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.16.1
                    final /* synthetic */ AnonymousClass16 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        if (SettingsActivity.this.shareMediaStatus != null && !SettingsActivity.this.isFinishing()) {
                            SettingsActivity.this.shareMediaStatus.setText("当前：" + strStatus);
                        }
                    }
                });
            }
        }, "clone-media-status").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cloneRefresh() {
        TextView textView = this.cloneStatus;
        if (textView != null) {
            textView.setText("正在读取分身状态…");
        }
        new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.17
            @Override // java.lang.Runnable
            public void run() {
                ArrayList arrayList = new ArrayList();
                String strCloningEnabled = Clones.cloningEnabled();
                int iMaxPerParent = Clones.maxPerParent();
                final List<Clones.Profile> list = Clones.list(arrayList);
                int iCleanSelfFromClones = Clones.cleanSelfFromClones(list);
                StringBuilder sb = new StringBuilder();
                sb.append("框架分身开关：").append(strCloningEnabled).append("\u3000上限 ").append(iMaxPerParent < 0 ? "?" : String.valueOf(iMaxPerParent)).append(" 个/父用户\u3000已建 ").append(list.size()).append(" 个");
                if (iMaxPerParent > 0) {
                    sb.append("，还能建 ").append(Math.max(0, iMaxPerParent - list.size())).append(" 个");
                }
                if (iCleanSelfFromClones > 0) {
                    sb.append("\u3000（已清理 ").append(iCleanSelfFromClones).append(" 个分身里的本模块）");
                }
                if (!arrayList.isEmpty()) {
                    sb.append("\n").append((String) arrayList.get(0));
                }
                final String string = sb.toString();
                SettingsActivity.this.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.17.1
                    final /* synthetic */ AnonymousClass17 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        if (!SettingsActivity.this.isFinishing()) {
                            SettingsActivity.this.cloneStatus.setText(string);
                            SharedPreferences.Editor editorEdit = AppPrefs.get(SettingsActivity.this).edit();
                            for (Clones.Profile profile : list) {
                                editorEdit.putString(Config.CLONENAME_PREFIX + profile.id, profile.label());
                            }
                            editorEdit.commit();
                            SettingsActivity.this.buildCloneRows(list);
                        }
                    }
                });
            }
        }, "clone-refresh").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void buildCloneRows(List<Clones.Profile> list) {
        LinearLayout linearLayout = this.cloneListBox;
        if (linearLayout == null) {
            return;
        }
        linearLayout.removeAllViews();
        this.cloneCount = list.size();
        this.lastClones = list;
        if (list.isEmpty()) {
            this.cloneListBox.addView(cloneText("还没有分身。填个名字点「新建分身」。", TXT_DIM, 13));
            return;
        }
        for (final Clones.Profile profile : list) {
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(1);
            linearLayout2.setPadding(0, dp(16), 0, dp(12));
            linearLayout2.addView(cloneText("用户 " + profile.id + " · " + profile.label() + "（父用户 " + (profile.parentId < 0 ? "?" : String.valueOf(profile.parentId)) + "）", TXT, 15));
            TextView textViewCloneText = cloneText("已装第三方应用 " + profile.installedCount + " 个" + (profile.running ? "\u3000状态：运行中" : ""), TXT_DIM, 12);
            textViewCloneText.setPadding(0, dp(4), 0, 0);
            linearLayout2.addView(textViewCloneText);
            LinearLayout linearLayout3 = new LinearLayout(this);
            linearLayout3.setOrientation(0);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
            layoutParams.topMargin = dp(10);
            linearLayout3.setLayoutParams(layoutParams);
            linearLayout3.addView(cloneButton("管理应用", new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.18
                final /* synthetic */ SettingsActivity this$0;

                {
                    this.this$0 = this;
                }

                @Override // java.lang.Runnable
                public void run() {
                    this.this$0.cloneManageApps(profile);
                }
            }));
            linearLayout3.addView(cloneButton("统一后缀", new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.19
                final /* synthetic */ SettingsActivity this$0;

                {
                    this.this$0 = this;
                }

                @Override // java.lang.Runnable
                public void run() {
                    this.this$0.cloneRename(profile);
                }
            }));
            linearLayout3.addView(cloneDangerButton("删除", new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.20
                final /* synthetic */ SettingsActivity this$0;

                {
                    this.this$0 = this;
                }

                @Override // java.lang.Runnable
                public void run() {
                    this.this$0.cloneConfirmRemove(profile);
                }
            }));
            linearLayout2.addView(linearLayout3);
            this.cloneListBox.addView(linearLayout2);
            if (profile != list.get(list.size() - 1)) {
                View view = new View(this);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(1));
                layoutParams2.topMargin = dp(12);
                view.setLayoutParams(layoutParams2);
                view.setBackgroundColor(-14012102);
                this.cloneListBox.addView(view);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cloneCreate() {
        final int iNextFreeCloneId;
        String str;
        EditText editText = this.cloneNameInput;
        final String strSanitizeName = Clones.sanitizeName((editText == null || editText.getText() == null) ? "" : this.cloneNameInput.getText().toString());
        if (strSanitizeName.length() == 0) {
            strSanitizeName = Clones.nextDefaultName(this.lastClones);
        }
        EditText editText2 = this.cloneIdInput;
        if (editText2 != null && editText2.getText() != null && this.cloneIdInput.getText().toString().trim().length() > 0) {
            try {
                iNextFreeCloneId = Integer.parseInt(this.cloneIdInput.getText().toString().trim());
                if (iNextFreeCloneId < 10 || iNextFreeCloneId > 999) {
                    Toast.makeText(this, "目标 ID 需要在 10..999 之间", 1).show();
                    return;
                }
            } catch (Throwable th) {
                Toast.makeText(this, "目标 ID 不是数字", 1).show();
                return;
            }
        } else {
            iNextFreeCloneId = -1;
        }
        if (iNextFreeCloneId < 0 && (iNextFreeCloneId = Clones.nextFreeCloneId(this.lastClones)) < 0) {
            Toast.makeText(this, "900..999 都用完了，请手动指定 ID", 1).show();
            return;
        }
        TextView textView = this.cloneStatus;
        if (iNextFreeCloneId > 0) {
            str = "正在新建分身「" + strSanitizeName + "」，目标 ID " + iNextFreeCloneId + "…";
        } else {
            str = "正在新建分身「" + strSanitizeName + "」…";
        }
        textView.setText(str);
        new Thread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.21
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                int i = iNextFreeCloneId;
                if (i > 0) {
                    Clones.Out outWriteTargetIdRequest = Clones.writeTargetIdRequest(i);
                    if (!outWriteTargetIdRequest.ok()) {
                        final String strBrief = outWriteTargetIdRequest.brief();
                        this.this$0.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.21.1
                            final /* synthetic */ AnonymousClass21 this$1;

                            {
                                this.this$1 = this;
                            }

                            @Override // java.lang.Runnable
                            public void run() {
                                Toast.makeText(this.this$1.this$0, "写目标 ID 请求失败：" + strBrief, 1).show();
                            }
                        });
                        return;
                    }
                    try {
                        Thread.sleep(200L);
                    } catch (InterruptedException e) {
                    }
                }
                final CloneTransaction.Result resultCreateProfile = CloneTransaction.createProfile(strSanitizeName);
                if (iNextFreeCloneId > 0) {
                    Clones.clearTargetIdRequest();
                }
                final boolean zOk = resultCreateProfile.ok();
                this.this$0.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.21.2
                    final /* synthetic */ AnonymousClass21 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        if (this.this$1.this$0.isFinishing()) {
                            return;
                        }
                        Toast.makeText(this.this$1.this$0, resultCreateProfile.brief(), 1).show();
                        if (zOk) {
                            if (this.this$1.this$0.cloneNameInput != null) {
                                this.this$1.this$0.cloneNameInput.setText("");
                            }
                            if (this.this$1.this$0.cloneIdInput != null) {
                                this.this$1.this$0.cloneIdInput.setText("");
                            }
                        }
                        this.this$1.this$0.cloneRefresh();
                    }
                });
            }
        }, "clone-create").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cloneManageApps(Clones.Profile profile) {
        Intent intent = new Intent(this, (Class<?>) CloneAppsActivity.class);
        intent.putExtra(CloneAppsActivity.EXTRA_USER_ID, profile.id);
        intent.putExtra(CloneAppsActivity.EXTRA_USER_NAME, profile.label());
        startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cloneRename(final Clones.Profile profile) {
        final Dialog dialog = new Dialog(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(CARD);
        int iDp = dp(16);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        TextView textView = new TextView(this);
        textView.setText("统一后缀：改这个分身的名字 —— 系统里显示的名字，同时作为它**所有应用图标的后缀**（例：微信·工作）。");
        textView.setTextColor(TXT);
        textView.setTextSize(15.0f);
        linearLayout.addView(textView);
        final EditText editText = new EditText(this);
        editText.setText(profile.label());
        Ui.styleInput(editText);
        editText.setSingleLine(true);
        linearLayout.addView(editText);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.addView(cloneButton("保存", new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.22
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                String string = editText.getText() == null ? "" : editText.getText().toString();
                dialog.dismiss();
                this.this$0.doCloneRename(profile, string);
            }
        }));
        linearLayout2.addView(cloneButton("取消", new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.23
            final /* synthetic */ SettingsActivity this$0;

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
    public void doCloneRename(final Clones.Profile profile, final String str) {
        this.cloneStatus.setText("正在改名…");
        new Thread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.24
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                final Clones.Out outRequestRename = Clones.requestRename(profile.id, str);
                try {
                    Thread.sleep(2500L);
                } catch (InterruptedException e) {
                }
                this.this$0.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.24.1
                    final /* synthetic */ AnonymousClass24 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        if (this.this$1.this$0.isFinishing()) {
                            return;
                        }
                        Toast.makeText(this.this$1.this$0, outRequestRename.ok() ? "改名请求已发出" : "改名失败：" + outRequestRename.brief(), 1).show();
                        this.this$1.this$0.cloneRefresh();
                    }
                });
            }
        }, "clone-rename").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cloneConfirmRemove(final Clones.Profile profile) {
        confirmDialog("删除分身", "确定删除用户 " + profile.id + "（" + profile.label() + "）？\n该分身里安装的应用和数据都会一起删除，无法恢复。", new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.25
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                this.this$0.cloneRemove(profile);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cloneRemove(final Clones.Profile profile) {
        this.cloneStatus.setText("正在删除分身 " + profile.id + "…");
        new Thread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.26
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                final Clones.Out outRemove = Clones.remove(profile.id);
                this.this$0.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.26.1
                    final /* synthetic */ AnonymousClass26 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        StringBuilder sb;
                        String str;
                        if (this.this$1.this$0.isFinishing()) {
                            return;
                        }
                        SettingsActivity settingsActivity = this.this$1.this$0;
                        if (outRemove.ok()) {
                            sb = new StringBuilder();
                            str = "已删除：";
                        } else {
                            sb = new StringBuilder();
                            str = "删除失败：";
                        }
                        Toast.makeText(settingsActivity, sb.append(str).append(outRemove.brief()).toString(), 1).show();
                        this.this$1.this$0.cloneRefresh();
                    }
                });
            }
        }, "clone-remove").start();
    }

    private TextView cloneText(String str, int i, int i2) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(i);
        textView.setTextSize(i2);
        return textView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void doExport() {
        try {
            Intent intent = new Intent("android.intent.action.CREATE_DOCUMENT");
            intent.addCategory("android.intent.category.OPENABLE");
            intent.setType("application/json");
            intent.putExtra("android.intent.extra.TITLE", ConfigIO.defaultExportName());
            startActivityForResult(intent, REQ_EXPORT);
        } catch (Throwable th) {
            this.backupStatus.setText("打不开文件选择器：" + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void doImport() {
        try {
            Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
            intent.addCategory("android.intent.category.OPENABLE");
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT);
        } catch (Throwable th) {
            this.backupStatus.setText("打不开文件选择器：" + th);
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i2 != -1 || intent == null || intent.getData() == null) {
            return;
        }
        Uri data = intent.getData();
        if (i == REQ_EXPORT) {
            doExportTo(data);
        } else if (i == REQ_IMPORT) {
            doImportFrom(data);
        }
    }

    private void doExportTo(final Uri uri) {
        this.backupStatus.setText("正在导出…");
        new Thread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.27
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                try {
                    final String strExportTo = ConfigIO.exportTo(this.this$0, uri);
                    this.this$0.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.27.1
                        final /* synthetic */ AnonymousClass27 this$1;

                        {
                            this.this$1 = this;
                        }

                        @Override // java.lang.Runnable
                        public void run() {
                            if (!this.this$1.this$0.isFinishing()) {
                                this.this$1.this$0.backupStatus.setText("已导出：" + strExportTo);
                                Toast.makeText(this.this$1.this$0, "已导出：" + strExportTo, 1).show();
                            }
                        }
                    });
                } catch (Throwable th) {
                    this.this$0.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.27.2
                        final /* synthetic */ AnonymousClass27 this$1;

                        {
                            this.this$1 = this;
                        }

                        @Override // java.lang.Runnable
                        public void run() {
                            if (!this.this$1.this$0.isFinishing()) {
                                this.this$1.this$0.backupStatus.setText("导出失败：" + th);
                            }
                        }
                    });
                }
            }
        }, "config-export").start();
    }

    private void doImportFrom(final Uri uri) {
        this.backupStatus.setText("正在导入…");
        new Thread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.28
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                try {
                    final int iImportFrom = ConfigIO.importFrom(this.this$0, uri);
                    ConfigIO.restartLauncher();
                    this.this$0.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.28.1
                        final /* synthetic */ AnonymousClass28 this$1;

                        {
                            this.this$1 = this;
                        }

                        @Override // java.lang.Runnable
                        public void run() {
                            if (!this.this$1.this$0.isFinishing()) {
                                this.this$1.this$0.backupStatus.setText("已导入 " + iImportFrom + " 项（含锁定名单），桌面已重启");
                                Toast.makeText(this.this$1.this$0, "导入完成：" + iImportFrom + " 项", 1).show();
                                this.this$1.this$0.recreate();
                            }
                        }
                    });
                } catch (Throwable th) {
                    this.this$0.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.28.2
                        final /* synthetic */ AnonymousClass28 this$1;

                        {
                            this.this$1 = this;
                        }

                        @Override // java.lang.Runnable
                        public void run() {
                            if (!this.this$1.this$0.isFinishing()) {
                                this.this$1.this$0.backupStatus.setText("导入失败：" + th);
                            }
                        }
                    });
                }
            }
        }, "config-import").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkLocks() {
        this.lockStatus.setText("正在读锁定名单…");
        new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.29
            @Override // java.lang.Runnable
            public void run() {
                final TreeSet<String> treeSetTaskLocks = ConfigIO.taskLocks();
                String string = AppPrefs.get(SettingsActivity.this).getString(SettingsActivity.LOCK_MIRROR, "");
                final int length = (string == null || string.length() == 0) ? 0 : string.split("\n").length;
                if (treeSetTaskLocks.size() > 0) {
                    AppPrefs.get(SettingsActivity.this).edit().putString(SettingsActivity.LOCK_MIRROR, SettingsActivity.joinLines(treeSetTaskLocks)).commit();
                }
                SettingsActivity.this.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.29.1
                    final /* synthetic */ AnonymousClass29 this$1;

                    {
                        this.this$1 = this;
                    }

                    @Override // java.lang.Runnable
                    public void run() {
                        String str;
                        if (SettingsActivity.this.isFinishing()) {
                            return;
                        }
                        if (treeSetTaskLocks.isEmpty() && length > 0) {
                            str = "；当前是空的，镜像里还有 " + length + " 个，可点「从镜像恢复」";
                        } else {
                            str = "";
                        }
                        SettingsActivity.this.lockStatus.setText("锁定名单：现在 " + treeSetTaskLocks.size() + " 个，镜像 " + Math.max(length, treeSetTaskLocks.size()) + " 个" + str);
                    }
                });
            }
        }, "locks-check").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String joinLines(Collection<String> collection) {
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = collection.iterator();
        while (it.hasNext()) {
            sb.append(it.next()).append('\n');
        }
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restoreLocks() {
        this.lockStatus.setText("正在从镜像恢复锁定名单…");
        new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.30
            @Override // java.lang.Runnable
            public void run() {
                try {
                    String string = AppPrefs.get(SettingsActivity.this).getString(SettingsActivity.LOCK_MIRROR, "");
                    final ArrayList arrayList = new ArrayList();
                    if (string != null) {
                        for (String str : string.split("\n")) {
                            if (str.trim().length() > 0) {
                                arrayList.add(str.trim());
                            }
                        }
                    }
                    if (arrayList.isEmpty()) {
                        throw new Exception("镜像里也没有名单，没什么可恢复");
                    }
                    ConfigIO.writeTaskLocks(arrayList);
                    ConfigIO.restartLauncher();
                    SettingsActivity.this.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.30.1
                        final /* synthetic */ AnonymousClass30 this$1;

                        {
                            this.this$1 = this;
                        }

                        @Override // java.lang.Runnable
                        public void run() {
                            if (!SettingsActivity.this.isFinishing()) {
                                SettingsActivity.this.lockStatus.setText("已从镜像恢复 " + arrayList.size() + " 个，桌面已重启");
                            }
                        }
                    });
                } catch (Throwable th) {
                    SettingsActivity.this.runOnUiThread(new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.30.2
                        final /* synthetic */ AnonymousClass30 this$1;

                        {
                            this.this$1 = this;
                        }

                        @Override // java.lang.Runnable
                        public void run() {
                            if (!SettingsActivity.this.isFinishing()) {
                                SettingsActivity.this.lockStatus.setText("恢复失败：" + th);
                            }
                        }
                    });
                }
            }
        }, "locks-restore").start();
    }

    private Button cloneButton(final String str, final Runnable runnable) {
        Button button = new Button(this);
        button.setText(str);
        button.setTextColor(-16777216);
        Ui.paint(button, ACCENT);
        Ui.compact(button, 12.0f, 64, 28);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.rightMargin = dp(6);
        button.setLayoutParams(layoutParams);
        button.setOnClickListener(new View.OnClickListener(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.31
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ALog.log("设置界面：点按钮「" + str + "」");
                try {
                    runnable.run();
                } catch (Throwable th) {
                    ALog.log("设置界面：按钮「" + str + "」出错 " + th);
                }
            }
        });
        return button;
    }

    private Button cloneDangerButton(String str, Runnable runnable) {
        Button buttonCloneButton = cloneButton(str, runnable);
        Ui.paint(buttonCloneButton, -38037);
        return buttonCloneButton;
    }

    private void confirmDialog(String str, String str2, final Runnable runnable) {
        final Dialog dialog = new Dialog(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(CARD);
        int iDp = dp(16);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextColor(TXT);
        textView.setTextSize(16.0f);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText(str2);
        textView2.setTextColor(TXT_DIM);
        textView2.setTextSize(13.0f);
        textView2.setPadding(0, dp(8), 0, dp(12));
        linearLayout.addView(textView2);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.addView(cloneDangerButton("确定", new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.32
            final /* synthetic */ SettingsActivity this$0;

            {
                this.this$0 = this;
            }

            @Override // java.lang.Runnable
            public void run() {
                dialog.dismiss();
                runnable.run();
            }
        }));
        linearLayout2.addView(cloneButton("取消", new Runnable(this) { // from class: io.github.huxc573.losenhance.SettingsActivity.33
            final /* synthetic */ SettingsActivity this$0;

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
}
