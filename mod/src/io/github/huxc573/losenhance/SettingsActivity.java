package io.github.huxc573.losenhance;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.view.Window;
import android.view.MotionEvent;
import android.view.View;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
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
    private TextView backupStatus;
    private CheckBox callRecordCheck;
    private CheckBox clearAllCheck;
    private CheckBox clearAllLongPressCheck;
    private EditText colsInput;
    private CheckBox drawerLockCheck;
    private EditText folderAlphaInput;
    private CheckBox fullShotCheck;
    private CheckBox lockBadgeCheck;
    private CheckBox lockCheck;
    private TextView lockListStatus;
    private TextView lockStatus;
    private CheckBox lockUnresCheck;
    private CheckBox menuLockCheck;
    private SharedPreferences prefs;
    private CheckBox renameShotCheck;
    private EditText rowsInput;
    private CheckBox shortcutLockCheck;
    private TextView status;
    private CheckBox threeFingerCheck;
    private CheckBox threeFingerSwallowCheck;
    private final List<CheckBox> fiveGChecks = new ArrayList();
    private final List<Integer> fiveGSlots = new ArrayList();
    private boolean interacted = false;

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        // 无 ActionBar 主题下自己把状态栏/导航栏刷成界面底色，避免出现一条不匹配的灰条
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        AppPrefs.init(this);
        boolean zConnected = AppPrefs.connected();
        SharedPreferences sharedPreferences = AppPrefs.get(this);
        this.prefs = sharedPreferences;
        boolean z = sharedPreferences.getBoolean(Config.KEY_LOCKSCREEN_ENABLED, true);
        applyLockEntries(this.prefs.getBoolean(Config.KEY_LOCK_ENTRY_DRAWER, z), this.prefs.getBoolean(Config.KEY_LOCK_ENTRY_SHORTCUT, z));
        setContentView(buildUi());
        ALog.log("SettingsActivity.onCreate 框架已连接=" + AppPrefs.connected());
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
        textView3.setText("桌面增强 · v" + appVersion() + " · 改完从右上角菜单重启对应进程");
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
        this.clearAllLongPressCheck.setChecked(this.prefs.getBoolean(Config.KEY_CLEAR_ALL_LONGPRESS, true));
        linearLayoutCard4.addView(this.clearAllLongPressCheck);
        TextView textView7 = new TextView(this);
        textView7.setText("「清除所有」在底部「屏幕截图」右侧，清任务时保留锁定项；长按打开「正在运行的服务」。");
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
        linearLayout.addView(section("通话"));
        LinearLayout linearLayoutCard9 = card();
        CheckBox checkBox14 = new CheckBox(this);
        this.callRecordCheck = checkBox14;
        checkBox14.setText("接通后自动录音");
        this.callRecordCheck.setTextColor(TXT);
        this.callRecordCheck.setTextSize(15.0f);
        this.callRecordCheck.setChecked(this.prefs.getBoolean(Config.KEY_CALL_RECORD_AUTO, true));
        linearLayoutCard9.addView(this.callRecordCheck);
        TextView textView17 = new TextView(this);
        textView17.setText("用拨号器自带录音，不额外抓音频。视频通话、紧急呼叫不录。文件在 /sdcard/Recordings/Call recordings/。改完重启通话界面。");
        textView17.setTextColor(TXT_DIM);
        textView17.setTextSize(12.0f);
        textView17.setPadding(0, dp(6), 0, 0);
        linearLayoutCard9.addView(textView17);
        LinearLayout linearLayout6 = new LinearLayout(this);
        linearLayout6.setOrientation(0);
        linearLayout6.setPadding(0, dp(10), 0, 0);
        linearLayout6.addView(actionButton("打开录音文件夹", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.46
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.openRecordings();
            }
        }));
        linearLayoutCard9.addView(linearLayout6);
        linearLayout.addView(linearLayoutCard9);
        linearLayout.addView(section("任务锁定名单"));
        LinearLayout linearLayoutCard10 = card();
        TextView textView18 = new TextView(this);
        this.lockListStatus = textView18;
        textView18.setTextColor(TXT_DIM);
        textView18.setTextSize(12.0f);
        this.lockListStatus.setText("名单存在桌面进程。编辑名单：搜索、多选、全选、反选；检查名单：比对桌面实际名单与备份；从镜像恢复：名单被清空时写回备份。");
        linearLayoutCard10.addView(this.lockListStatus);
        LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(0);
        linearLayout5.setPadding(0, dp(10), 0, 0);
        linearLayout5.addView(actionButton("编辑名单", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.40
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.editLockList();
            }
        }));
        linearLayout5.addView(actionButton("检查名单", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.6
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.checkLocks();
            }
        }));
        linearLayout5.addView(actionButton("从镜像恢复", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.7
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.restoreLocks();
            }
        }));
        linearLayoutCard10.addView(linearLayout5);
        TextView textView16 = new TextView(this);
        this.lockStatus = textView16;
        textView16.setTextColor(TXT_DIM);
        this.lockStatus.setTextSize(12.0f);
        this.lockStatus.setPadding(0, dp(6), 0, 0);
        linearLayoutCard10.addView(this.lockStatus);
        this.lockStatus.setVisibility(8);
        linearLayout.addView(linearLayoutCard10);
        linearLayout.addView(section("配置备份"));
        LinearLayout linearLayoutCard8 = card();
        TextView textView14 = new TextView(this);
        textView14.setText("导出 = 设置 + 锁定名单存成 JSON；导入 = 读回 JSON，完成后自动重启桌面。");
        textView14.setTextColor(TXT_DIM);
        textView14.setTextSize(12.0f);
        linearLayoutCard8.addView(textView14);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setPadding(0, dp(10), 0, 0);
        linearLayout3.addView(actionButton("导出配置", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.4
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.doExport();
            }
        }));
        linearLayout3.addView(actionButton("导入配置", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.5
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
        this.backupStatus.setVisibility(8);
        linearLayout.addView(linearLayoutCard8);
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
        Button resetButton = new Button(this);
        resetButton.setText("恢复默认（保留锁定名单）");
        resetButton.setTextColor(TXT);
        Ui.paint(resetButton, CARD);
        Ui.compact(resetButton, 13.0f, 52, 34);
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(-1, -2);
        resetParams.topMargin = dp(8);
        resetButton.setLayoutParams(resetParams);
        resetButton.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.46
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                SettingsActivity.this.confirmResetDefaults();
            }
        });
        linearLayout.addView(resetButton);
        TextView textView13 = new TextView(this);
        this.status = textView13;
        textView13.setTextColor(TXT_DIM);
        this.status.setTextSize(12.0f);
        this.status.setPadding(0, dp(12), 0, 0);
        this.status.setText("当前保存值：列 " + this.prefs.getInt(Config.KEY_COLS, 3) + " / 行 " + this.prefs.getInt(Config.KEY_ROWS, 5) + " / 锁定 " + (this.prefs.getBoolean(Config.KEY_LOCK_ENABLED, true) ? "开" : "关") + " / 文件夹透明度 " + this.prefs.getInt(Config.KEY_FOLDER_BG_ALPHA, 0) + "% / 5G " + fiveGSummary() + " / 自动录音 " + (this.prefs.getBoolean(Config.KEY_CALL_RECORD_AUTO, true) ? "开" : "关"));
        linearLayout.addView(this.status);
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
        this.prefs.edit().putInt(Config.KEY_COLS, i).putInt(Config.KEY_ROWS, i2).putInt(Config.KEY_FOLDER_BG_ALPHA, range).putBoolean(Config.KEY_LOCK_ENABLED, this.lockCheck.isChecked()).putBoolean(Config.KEY_LOCK_UNRESTRICTED, this.lockUnresCheck.isChecked()).putBoolean(Config.KEY_LOCK_BADGE, this.lockBadgeCheck.isChecked()).putBoolean(Config.KEY_LOCK_ENTRY_DRAWER, this.drawerLockCheck.isChecked()).putBoolean(Config.KEY_LOCK_ENTRY_SHORTCUT, this.shortcutLockCheck.isChecked()).putBoolean(Config.KEY_LOCK_ENTRY_MENU, this.menuLockCheck.isChecked()).putBoolean(Config.KEY_CLEAR_ALL_BTN, this.clearAllCheck.isChecked()).putBoolean(Config.KEY_FULL_SHOT, this.fullShotCheck.isChecked()).putBoolean(Config.KEY_RENAME_SHOT, this.renameShotCheck.isChecked()).putBoolean(Config.KEY_CLEAR_ALL_LONGPRESS, this.clearAllLongPressCheck.isChecked()).putBoolean(Config.KEY_THREE_FINGER, this.threeFingerCheck.isChecked()).putBoolean(Config.KEY_THREE_FINGER_SWALLOW, this.threeFingerSwallowCheck.isChecked()).putBoolean(Config.KEY_CALL_RECORD_AUTO, this.callRecordCheck.isChecked()).commit();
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
        this.status.setText("已保存：列 " + i + " / 行 " + i2 + " / 锁定 " + (this.lockCheck.isChecked() ? "开" : "关") + " / 文件夹透明度 " + range + "% / 5G " + fiveGSummary() + " / 自动录音 " + (this.callRecordCheck.isChecked() ? "开" : "关"));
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
        popupMenu.getMenu().add("重启桌面（先保存，需 root）");
        popupMenu.getMenu().add("重启状态栏（先保存，需 root）");
        popupMenu.getMenu().add("重启通话界面（先保存，需 root）");
        popupMenu.getMenu().add("重启框架＝软重启（先保存，需 root）");
        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.14
            @Override // android.widget.PopupMenu.OnMenuItemClickListener
            public boolean onMenuItemClick(MenuItem menuItem) {
                String string = menuItem.getTitle() == null ? "" : menuItem.getTitle().toString();
                if (string.contains("正在运行的服务")) {
                    String strOpen = RunningServices.open(SettingsActivity.this);
                    Toast.makeText(SettingsActivity.this, strOpen == null ? "已打开" : "打不开：" + strOpen, 1).show();
                    return true;
                }
                SettingsActivity.this.save();
                if (string.contains("框架")) {
                    SettingsActivity.this.restartSystemServer();
                } else if (string.contains("通话")) {
                    SettingsActivity.this.restartInCallUi();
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

    private String appVersion() {
        try {
            String versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return versionName == null ? "?" : versionName;
        } catch (Throwable th) {
            return "?";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openRecordings() {
        try {
            Uri dir = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents", "primary:Recordings/Call recordings");
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(dir, DocumentsContract.Document.MIME_TYPE_DIR);
            intent.setPackage("com.android.documentsui");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Throwable th) {
            Toast.makeText(this, "打不开文件管理器：" + th, 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void confirmResetDefaults() {
        new AlertDialog.Builder(this)
                .setTitle("恢复默认设置")
                .setMessage("除锁定名单外全部回默认：5G 不关（两个开关都不勾），其余全开。改完需重启对应进程。")
                .setPositiveButton("恢复默认", new DialogInterface.OnClickListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.47
                    @Override // android.content.DialogInterface.OnClickListener
                    public void onClick(DialogInterface dialogInterface, int i) {
                        SettingsActivity.this.resetDefaults();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetDefaults() {
        String mirror = this.prefs.getString(LOCK_MIRROR, null);
        SharedPreferences.Editor editor = this.prefs.edit();
        editor.clear();
        if (mirror != null) {
            editor.putString(LOCK_MIRROR, mirror);
        }
        boolean ok = editor.commit();
        ALog.log("恢复默认设置 commit=" + ok + " -> " + this.prefs.getAll());
        if (ok) {
            applyLockEntries(true, true);
        }
        Toast.makeText(this, ok ? "已恢复默认，锁定名单保留" : "恢复失败", ok ? 0 : 1).show();
        recreate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void editLockList() {
        Toast.makeText(this, "正在读取锁定名单…", 0).show();
        new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.41
            @Override // java.lang.Runnable
            public void run() {
                final TreeSet<String> current = ConfigIO.taskLocks();
                final LinkedHashMap<String, String> apps = launcherApps();
                SettingsActivity.this.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.41.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (SettingsActivity.this.isFinishing() || SettingsActivity.this.isDestroyed()) {
                            return;
                        }
                        SettingsActivity.this.showLockDialog(current, apps);
                    }
                });
            }
        }, "lock-list-read").start();
    }

    private LinkedHashMap<String, String> launcherApps() {
        LinkedHashMap<String, String> result = new LinkedHashMap<>();
        try {
            PackageManager packageManager = getPackageManager();
            Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> list = packageManager.queryIntentActivities(intent, 0);
            Map<String, String> byPkg = new TreeMap<>();
            for (ResolveInfo resolveInfo : list) {
                if (resolveInfo.activityInfo == null) {
                    continue;
                }
                String pkg = resolveInfo.activityInfo.packageName;
                if (pkg == null || pkg.equals(getPackageName()) || byPkg.containsKey(pkg)) {
                    continue;
                }
                CharSequence label = resolveInfo.loadLabel(packageManager);
                byPkg.put(pkg, label == null ? pkg : label.toString());
            }
            List<Map.Entry<String, String>> entries = new ArrayList<>(byPkg.entrySet());
            Collections.sort(entries, new Comparator<Map.Entry<String, String>>() { // from class: io.github.huxc573.losenhance.SettingsActivity.42
                @Override // java.util.Comparator
                public int compare(Map.Entry<String, String> entry, Map.Entry<String, String> entry2) {
                    return String.valueOf(entry.getValue()).compareToIgnoreCase(String.valueOf(entry2.getValue()));
                }
            });
            for (Map.Entry<String, String> entry : entries) {
                result.put(entry.getKey(), entry.getValue());
            }
        } catch (Throwable th) {
            ALog.log("launcherApps 失败: " + th);
        }
        return result;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showLockDialog(TreeSet<String> current, LinkedHashMap<String, String> apps) {
        final List<String> allPkgs = new ArrayList<>();
        final Map<String, String> labelByPkg = new HashMap<>();
        for (Map.Entry<String, String> entry : apps.entrySet()) {
            allPkgs.add(entry.getKey());
            labelByPkg.put(entry.getKey(), entry.getValue());
        }
        for (String locked : current) {
            if (!labelByPkg.containsKey(locked)) {
                allPkgs.add(locked);
                labelByPkg.put(locked, locked + "（无启动入口）");
            }
        }
        final TreeSet<String> picked = new TreeSet<>(current);
        // 已在名单里的排前面，其余按名称
        List<String> ordered = new ArrayList<>(allPkgs.size());
        for (String pkg : allPkgs) {
            if (picked.contains(pkg)) {
                ordered.add(pkg);
            }
        }
        for (String pkg : allPkgs) {
            if (!picked.contains(pkg)) {
                ordered.add(pkg);
            }
        }
        allPkgs.clear();
        allPkgs.addAll(ordered);
        final List<String> shown = new ArrayList<>(allPkgs);

        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(CARD);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("锁定名单 · 已选 " + picked.size() + " / " + allPkgs.size());
        title.setTextColor(TXT);
        title.setTextSize(16.0f);
        root.addView(title);

        final EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("搜索应用名或包名");
        search.setTextSize(14.0f);
        search.setTextColor(TXT);
        search.setHintTextColor(TXT_DIM);
        root.addView(search);

        final ListView listView = new ListView(this);
        listView.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(360)));
        listView.setDividerHeight(0);
        final BaseAdapter adapter = new BaseAdapter() { // from class: io.github.huxc573.losenhance.SettingsActivity.48
            @Override // android.widget.Adapter
            public int getCount() {
                return shown.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i) {
                return shown.get(i);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i) {
                return i;
            }

            @Override // android.widget.Adapter
            public View getView(int i, View view, ViewGroup viewGroup) {
                LinearLayout row = new LinearLayout(SettingsActivity.this);
                row.setOrientation(0);
                row.setGravity(16);
                row.setPadding(0, dp(8), 0, dp(8));
                String pkg = shown.get(i);
                CheckBox box = new CheckBox(SettingsActivity.this);
                box.setClickable(false);
                box.setFocusable(false);
                box.setChecked(picked.contains(pkg));
                row.addView(box);
                TextView text = new TextView(SettingsActivity.this);
                String label = labelByPkg.get(pkg);
                text.setText((label == null ? pkg : label) + "\n" + pkg);
                text.setTextSize(13.0f);
                text.setTextColor(TXT);
                row.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
                return row;
            }
        };
        listView.setAdapter(adapter);

        final Runnable refreshTitle = new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.49
            @Override // java.lang.Runnable
            public void run() {
                title.setText("锁定名单 · 已选 " + picked.size() + " / " + allPkgs.size());
                adapter.notifyDataSetChanged();
            }
        };

        listView.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.50
            @Override // android.widget.AdapterView.OnItemClickListener
            public void onItemClick(android.widget.AdapterView<?> adapterView, View view, int i, long j) {
                String pkg = shown.get(i);
                if (!picked.remove(pkg)) {
                    picked.add(pkg);
                }
                adapter.notifyDataSetChanged();
                refreshTitle.run();
            }
        });

        search.addTextChangedListener(new android.text.TextWatcher() { // from class: io.github.huxc573.losenhance.SettingsActivity.51
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override
            public void afterTextChanged(android.text.Editable editable) {
                String key = editable == null ? "" : editable.toString().trim().toLowerCase();
                shown.clear();
                for (String pkg : allPkgs) {
                    String label = labelByPkg.get(pkg);
                    if (key.length() == 0
                            || pkg.toLowerCase().contains(key)
                            || (label != null && label.toLowerCase().contains(key))) {
                        shown.add(pkg);
                    }
                }
                adapter.notifyDataSetChanged();
            }
        });

        LinearLayout ops = new LinearLayout(this);
        ops.setOrientation(0);
        ops.setPadding(0, dp(6), 0, dp(6));
        ops.addView(actionButton("全选", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.52
            @Override // java.lang.Runnable
            public void run() {
                picked.addAll(shown);
                refreshTitle.run();
            }
        }));
        ops.addView(actionButton("反选", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.53
            @Override // java.lang.Runnable
            public void run() {
                for (String pkg : shown) {
                    if (!picked.remove(pkg)) {
                        picked.add(pkg);
                    }
                }
                refreshTitle.run();
            }
        }));
        ops.addView(actionButton("清空", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.54
            @Override // java.lang.Runnable
            public void run() {
                picked.removeAll(shown);
                refreshTitle.run();
            }
        }));
        root.addView(ops);
        root.addView(listView);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(0);
        bottom.setPadding(0, dp(10), 0, 0);
        bottom.addView(actionButton("取消", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.55
            @Override // java.lang.Runnable
            public void run() {
                dialog.dismiss();
            }
        }));
        bottom.addView(actionButton("保存", new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.56
            @Override // java.lang.Runnable
            public void run() {
                dialog.dismiss();
                SettingsActivity.this.saveLockList(new TreeSet<>(picked));
            }
        }));
        root.addView(bottom);

        dialog.setContentView(root);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
        Window shown2 = dialog.getWindow();
        if (shown2 != null) {
            shown2.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveLockList(final TreeSet<String> selected) {
        Toast.makeText(this, "正在写入名单…", 0).show();
        new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.45
            @Override // java.lang.Runnable
            public void run() {
                String error = null;
                try {
                    ConfigIO.writeTaskLocks(selected);
                    StringBuilder sb = new StringBuilder();
                    for (String pkg : selected) {
                        sb.append(pkg).append('\n');
                    }
                    SettingsActivity.this.prefs.edit().putString(LOCK_MIRROR, sb.toString()).commit();
                } catch (Throwable th) {
                    error = String.valueOf(th);
                }
                final String errorText = error;
                SettingsActivity.this.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.45.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (SettingsActivity.this.isFinishing() || SettingsActivity.this.isDestroyed()) {
                            return;
                        }
                        if (errorText != null) {
                            Toast.makeText(SettingsActivity.this, "写名单失败：" + errorText, 1).show();
                            return;
                        }
                        SettingsActivity.this.lockListStatus.setText("锁定名单：" + selected.size() + " 项，重启桌面后生效。");
                        Toast.makeText(SettingsActivity.this, "已保存 " + selected.size() + " 项", 0).show();
                        new AlertDialog.Builder(SettingsActivity.this)
                                .setMessage("名单已保存，现在重启桌面生效？")
                                .setPositiveButton("重启桌面", new DialogInterface.OnClickListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.45.1.1
                                    @Override // android.content.DialogInterface.OnClickListener
                                    public void onClick(DialogInterface dialogInterface, int i) {
                                        ConfigIO.restartLauncher();
                                        Toast.makeText(SettingsActivity.this, "桌面已重启", 0).show();
                                    }
                                })
                                .setNegativeButton("稍后", null)
                                .show();
                    }
                });
            }
        }, "lock-list-write").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restartInCallUi() {
        try {
            // 不能写 pkill -f：-f 会匹配命令行里含该字符串的进程（包括这条命令自己）
            Runtime.getRuntime().exec(new String[]{"su", "-c",
                    "for p in $(pidof com.android.incallui); do kill $p; done"});
            Toast.makeText(this, "通话界面已重启，下次通话生效", 0).show();
        } catch (Throwable th) {
            ALog.log("restartInCallUi 失败: " + th);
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

    /* JADX INFO: Access modifiers changed from: private */
    public void doExport() {
        try {
            Intent intent = new Intent("android.intent.action.CREATE_DOCUMENT");
            intent.addCategory("android.intent.category.OPENABLE");
            intent.setType("application/json");
            intent.putExtra("android.intent.extra.TITLE", ConfigIO.defaultExportName());
            startActivityForResult(intent, REQ_EXPORT);
        } catch (Throwable th) {
            this.backupStatus.setVisibility(0);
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
            this.backupStatus.setVisibility(0);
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
        this.backupStatus.setVisibility(0);
        this.backupStatus.setText("正在导出…");
        new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.27


            @Override // java.lang.Runnable
            public void run() {
                try {
                    final String strExportTo = ConfigIO.exportTo(SettingsActivity.this, uri);
                    SettingsActivity.this.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.27.1


                        @Override // java.lang.Runnable
                        public void run() {
                            if (!SettingsActivity.this.isFinishing()) {
                                SettingsActivity.this.backupStatus.setVisibility(0);
                                SettingsActivity.this.backupStatus.setText("已导出：" + strExportTo);
                                Toast.makeText(SettingsActivity.this, "已导出：" + strExportTo, 1).show();
                            }
                        }
                    });
                } catch (Throwable th) {
                    SettingsActivity.this.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.27.2


                        @Override // java.lang.Runnable
                        public void run() {
                            if (!SettingsActivity.this.isFinishing()) {
                                SettingsActivity.this.backupStatus.setVisibility(0);
                                SettingsActivity.this.backupStatus.setText("导出失败：" + th);
                            }
                        }
                    });
                }
            }
        }, "config-export").start();
    }

    private void doImportFrom(final Uri uri) {
        this.backupStatus.setVisibility(0);
        this.backupStatus.setText("正在导入…");
        new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.28


            @Override // java.lang.Runnable
            public void run() {
                try {
                    final int iImportFrom = ConfigIO.importFrom(SettingsActivity.this, uri);
                    ConfigIO.restartLauncher();
                    SettingsActivity.this.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.28.1


                        @Override // java.lang.Runnable
                        public void run() {
                            if (!SettingsActivity.this.isFinishing()) {
                                SettingsActivity.this.backupStatus.setVisibility(0);
                                SettingsActivity.this.backupStatus.setText("已导入 " + iImportFrom + " 项（含锁定名单），桌面已重启");
                                Toast.makeText(SettingsActivity.this, "导入完成：" + iImportFrom + " 项", 1).show();
                                SettingsActivity.this.recreate();
                            }
                        }
                    });
                } catch (Throwable th) {
                    SettingsActivity.this.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.28.2


                        @Override // java.lang.Runnable
                        public void run() {
                            if (!SettingsActivity.this.isFinishing()) {
                                SettingsActivity.this.backupStatus.setVisibility(0);
                                SettingsActivity.this.backupStatus.setText("导入失败：" + th);
                            }
                        }
                    });
                }
            }
        }, "config-import").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkLocks() {
        this.lockStatus.setVisibility(0);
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
                SettingsActivity.this.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.29.1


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
                        SettingsActivity.this.lockStatus.setVisibility(0);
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
        this.lockStatus.setVisibility(0);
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
                    SettingsActivity.this.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.30.1


                        @Override // java.lang.Runnable
                        public void run() {
                            if (!SettingsActivity.this.isFinishing()) {
                                SettingsActivity.this.lockStatus.setVisibility(0);
                                SettingsActivity.this.lockStatus.setText("已从镜像恢复 " + arrayList.size() + " 个，桌面已重启");
                            }
                        }
                    });
                } catch (Throwable th) {
                    SettingsActivity.this.runOnUiThread(new Runnable() { // from class: io.github.huxc573.losenhance.SettingsActivity.30.2


                        @Override // java.lang.Runnable
                        public void run() {
                            if (!SettingsActivity.this.isFinishing()) {
                                SettingsActivity.this.lockStatus.setVisibility(0);
                                SettingsActivity.this.lockStatus.setText("恢复失败：" + th);
                            }
                        }
                    });
                }
            }
        }, "locks-restore").start();
    }

    private Button actionButton(final String str, final Runnable runnable) {
        Button button = new Button(this);
        button.setText(str);
        button.setTextColor(-16777216);
        Ui.paint(button, ACCENT);
        Ui.compact(button, 12.0f, 64, 28);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.rightMargin = dp(6);
        button.setLayoutParams(layoutParams);
        button.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.SettingsActivity.31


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

}
