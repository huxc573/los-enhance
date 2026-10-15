# -*- coding: utf-8 -*-
import io, re, sys

res = "/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/res/"

def load(p):
    return io.open(p, encoding="utf-8").read()

def save(p, t):
    io.open(p, "w", encoding="utf-8").write(t)

def sub_once(path, pattern, new, label, count=1):
    t = load(path)
    out, n = re.subn(pattern, lambda m: new, t, count=count, flags=re.DOTALL)
    if n != 1:
        print("FAIL[%s]: matches=%d" % (label, n))
        sys.exit(1)
    save(path, out)
    print("ok[%s] %d -> %d chars" % (label, len(t), len(out)))

# ---------------------------------------------------------------- styles.xml
styles = res + "values/styles.xml"
t = load(styles)
anchor = """    <style name="StatsLabel">
        <item name="android:layout_width">0dp</item>
        <item name="android:layout_height">wrap_content</item>
        <item name="android:layout_weight">0.8</item>
        <item name="android:textColor">@color/text_secondary</item>
        <item name="android:textSize">13sp</item>
    </style>
"""
add = anchor + """
    <!-- 左右分栏用的紧凑统计样式：一屏里要放下 6 行 x 4 格 -->
    <style name="StatsLabelSlim">
        <item name="android:layout_width">0dp</item>
        <item name="android:layout_height">wrap_content</item>
        <item name="android:layout_weight">1.1</item>
        <item name="android:textColor">@color/text_secondary</item>
        <item name="android:textSize">12sp</item>
    </style>

    <style name="StatsHeadSlim">
        <item name="android:layout_width">0dp</item>
        <item name="android:layout_height">wrap_content</item>
        <item name="android:layout_weight">1</item>
        <item name="android:gravity">center</item>
        <item name="android:textColor">@color/text_secondary</item>
        <item name="android:textSize">11sp</item>
    </style>

    <style name="StatsValueSlim">
        <item name="android:layout_width">0dp</item>
        <item name="android:layout_height">wrap_content</item>
        <item name="android:layout_weight">1</item>
        <item name="android:gravity">center</item>
        <item name="android:textColor">@color/text_primary</item>
        <item name="android:textSize">13sp</item>
        <item name="android:textStyle">bold</item>
    </style>
"""
assert t.count(anchor) == 1
save(styles, t.replace(anchor, add, 1))
print("ok[styles]")

# ---------------------------------------------------------------- strings.xml
strs = res + "values/strings.xml"
t = load(strs)
extra = """
    <!-- 统计分栏：左边按天，右边按周期 -->
    <string name="stats_by_day">按天</string>
    <string name="stats_by_period">累计</string>
    <string name="stats_yesterday">昨日</string>
    <string name="stats_day_before">前日</string>
    <string name="action_save">保存</string>

    <!-- 定时执行的随机偏移 -->
    <string name="schedule_jitter">随机偏移上限</string>
    <string name="schedule_jitter_unit">分钟</string>
    <string name="schedule_jitter_desc">到点后在 0~这个范围内随机等一会儿再执行（默认 30 分钟）：真人不会准点打卡，随机化能少一层「脚本」特征。填 0 = 准点执行。</string>
    <string name="jitter_saved">随机偏移上限已设为 %1$d 分钟</string>

    <!-- 日志保留天数 -->
    <string name="settings_log_days">日志保留天数</string>
    <string name="settings_log_days_unit">天</string>
    <string name="settings_log_days_desc">对非调试日志生效（调试日志只在内存里滚动、不落盘）。默认 3 天：重启应用不会清掉，只有超过天数的旧行才会被丢掉。</string>
    <string name="log_days_saved">日志保留天数已设为 %1$d 天</string>

    <!-- 任务归类与今日台账 -->
    <string name="section_groups">按闲鱼里的分类执行</string>
    <string name="tasks_note">按分类跑：自动执行只跑今天还没跑过的类，手动点某一类的「执行」才会重跑。两类需要真操作的（外部 App、交易）只显示进度、不代做。</string>
    <string name="btn_clear_ledger">清空今日台账</string>
    <string name="ledger_saved">今日台账已清空，下次自动执行会重新跑一遍</string>
    <string name="today_ledger_fmt">今日已执行 %1$d/%2$d 类：%3$s</string>
    <string name="today_ledger_none">今日还没执行过：自动执行会跑全部 %1$d 类</string>
    <string name="group_tag_done">已接入</string>
    <string name="group_tag_partial">部分接入</string>
    <string name="group_tag_todo">不代做</string>
    <string name="group_num_today">今日 %1$d/%2$d</string>
    <string name="group_num_feature">功能 %1$d/%2$d</string>
    <string name="group_num_tasks">%1$d/%2$d</string>
    <string name="home_num_today">今日 %1$d/%2$d 类</string>
    <string name="home_num_schedule">定时 3/3</string>
    <string name="home_num_log">保留 %1$d 天</string>
    <string name="home_num_misc">接入 %1$d/%2$d 类</string>
</resources>"""
assert t.count("</resources>") == 1
save(strs, t.replace("</resources>", extra, 1))
print("ok[strings]")

# ---------------------------------------------------------------- fragment_home.xml
home = res + "layout/fragment_home.xml"

def stat_row(label_res, gain_id, cnt_id, task_id, hot):
    color = '\n                        android:textColor="@color/accent_hot"' if hot else ""
    val_color = '\n                        android:textColor="@color/accent_hot"' if hot else ""
    return """                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:gravity="center_vertical"
                        android:orientation="horizontal">

                        <TextView
                            style="@style/StatsLabelSlim"
                            android:text="@string/%s"%s />
                        <TextView
                            android:id="@+id/%s"
                            style="@style/StatsValueSlim"
                            android:text="@string/value_placeholder"%s />
                        <TextView
                            android:id="@+id/%s"
                            style="@style/StatsValueSlim"
                            android:text="@string/value_placeholder"%s />
                        <TextView
                            android:id="@+id/%s"
                            style="@style/StatsValueSlim"
                            android:text="@string/value_placeholder"%s />
                    </LinearLayout>
""" % (label_res, color, gain_id, val_color, cnt_id, val_color, task_id, val_color)

left = (stat_row("stats_today", "stat_gain_today", "stat_cnt_today", "stat_task_today", True)
        + stat_row("stats_yesterday", "stat_gain_yesterday", "stat_cnt_yesterday",
                   "stat_task_yesterday", False)
        + stat_row("stats_day_before", "stat_gain_daybefore", "stat_cnt_daybefore",
                   "stat_task_daybefore", False))
right = (stat_row("stats_week", "stat_gain_week", "stat_cnt_week", "stat_task_week", False)
         + stat_row("stats_month", "stat_gain_month", "stat_cnt_month", "stat_task_month", False)
         + stat_row("stats_year", "stat_gain_year", "stat_cnt_year", "stat_task_year", False))

new_stats = """            <!-- 获取量两栏：左边按天（今日 / 昨日 / 前日），右边按周期（本周 / 本月 / 今年） -->
            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="12dp"
                android:orientation="horizontal">

                <LinearLayout
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:orientation="vertical">

                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:gravity="center_vertical"
                        android:orientation="horizontal">

                        <TextView style="@style/StatsLabelSlim" android:text="@string/stats_by_day" />
                        <TextView style="@style/StatsHeadSlim" android:text="@string/stats_col_gain" />
                        <TextView style="@style/StatsHeadSlim" android:text="@string/stats_col_count" />
                        <TextView style="@style/StatsHeadSlim" android:text="@string/stats_col_taskgain" />
                    </LinearLayout>

%s                </LinearLayout>

                <View
                    android:layout_width="1dp"
                    android:layout_height="84dp"
                    android:layout_marginStart="8dp"
                    android:layout_marginEnd="8dp"
                    android:background="@color/divider" />

                <LinearLayout
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:orientation="vertical">

                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:gravity="center_vertical"
                        android:orientation="horizontal">

                        <TextView style="@style/StatsLabelSlim" android:text="@string/stats_by_period" />
                        <TextView style="@style/StatsHeadSlim" android:text="@string/stats_col_gain" />
                        <TextView style="@style/StatsHeadSlim" android:text="@string/stats_col_count" />
                        <TextView style="@style/StatsHeadSlim" android:text="@string/stats_col_taskgain" />
                    </LinearLayout>

%s                </LinearLayout>
            </LinearLayout>

""" % (left, right)

sub_once(home,
         r"            <!-- 获取量：今日 / 本周 / 本月 / 今年 -->.*?(?=            <!-- 任务状态 -->)",
         new_stats, "home-stats")

# 主页四行的右侧数字
num_views = {
    "proj_tasks_desc": "num_tasks",
    "proj_schedule_desc": "num_schedule",
    "proj_log_desc": "num_log",
    "proj_misc_desc": "num_misc",
}
t = load(home)
for desc, vid in num_views.items():
    old = """                <TextView style="@style/RowDesc" android:text="@string/%s" />
            </LinearLayout>

            <TextView style="@style/RowArrow" />""" % desc
    new = """                <TextView style="@style/RowDesc" android:text="@string/%s" />
            </LinearLayout>

            <TextView
                android:id="@+id/%s"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginEnd="4dp"
                android:textColor="@color/text_secondary"
                android:textSize="12sp" />

            <TextView style="@style/RowArrow" />""" % (desc, vid)
    if t.count(old) != 1:
        print("FAIL[home-num-%s]: %d" % (vid, t.count(old)))
        sys.exit(1)
    t = t.replace(old, new, 1)
save(home, t)
print("ok[home-num]")

# ---------------------------------------------------------------- fragment_schedule.xml
sch = res + "layout/fragment_schedule.xml"
old = """            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="6dp"
                android:lineSpacingExtra="3dp"
                android:text="@string/schedule_desc\""""
new = """            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:gravity="center_vertical"
                android:orientation="horizontal">

                <TextView
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:text="@string/schedule_jitter"
                    android:textColor="@color/text_primary"
                    android:textSize="14sp" />

                <EditText
                    android:id="@+id/et_schedule_jitter"
                    android:layout_width="64dp"
                    android:layout_height="wrap_content"
                    android:gravity="end"
                    android:inputType="number"
                    android:maxLength="3"
                    android:textColor="@color/brand"
                    android:textSize="16sp"
                    android:textStyle="bold" />

                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="4dp"
                    android:text="@string/schedule_jitter_unit"
                    android:textColor="@color/text_secondary"
                    android:textSize="13sp" />

                <TextView
                    android:id="@+id/btn_save_jitter"
                    style="@style/OutlineButton"
                    android:layout_marginStart="10dp"
                    android:text="@string/action_save" />
            </LinearLayout>

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="6dp"
                android:lineSpacingExtra="3dp"
                android:text="@string/schedule_jitter_desc"
                android:textColor="@color/text_secondary"
                android:textSize="12sp" />

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="6dp"
                android:lineSpacingExtra="3dp"
                android:text="@string/schedule_desc\""""
sub_once(sch, re.escape(old), new, "schedule-jitter")

# ---------------------------------------------------------------- fragment_settings.xml
st = res + "layout/fragment_settings.xml"
old = """        <TextView
            android:id="@+id/btn_clear_log"
            style="@style/OutlineButton"
            android:layout_marginTop="18dp"
            android:gravity="center"
            android:paddingTop="10dp"
            android:paddingBottom="10dp"
            android:text="@string/settings_clear_log" />
"""
new = old + """
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="10dp"
            android:background="@drawable/bg_card"
            android:gravity="center_vertical"
            android:orientation="horizontal"
            android:paddingStart="16dp"
            android:paddingTop="12dp"
            android:paddingEnd="16dp"
            android:paddingBottom="12dp">

            <TextView
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:text="@string/settings_log_days"
                android:textColor="@color/text_primary"
                android:textSize="14sp" />

            <EditText
                android:id="@+id/et_log_days"
                android:layout_width="56dp"
                android:layout_height="wrap_content"
                android:gravity="end"
                android:inputType="number"
                android:maxLength="3"
                android:textColor="@color/brand"
                android:textSize="16sp"
                android:textStyle="bold" />

            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginStart="4dp"
                android:text="@string/settings_log_days_unit"
                android:textColor="@color/text_secondary"
                android:textSize="13sp" />

            <TextView
                android:id="@+id/btn_save_log_days"
                style="@style/OutlineButton"
                android:layout_marginStart="10dp"
                android:text="@string/action_save" />
        </LinearLayout>

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="6dp"
            android:layout_marginStart="4dp"
            android:text="@string/settings_log_days_desc"
            android:textColor="@color/text_secondary"
            android:textSize="11sp" />
"""
sub_once(st, re.escape(old), new, "settings-log-days")

# ---------------------------------------------------------------- fragment_tasks.xml
tks = res + "layout/fragment_tasks.xml"
new_groups = """        <!-- 今日执行台账：自动执行会跳过今天已经跑过的类 -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="9dp"
            android:background="@drawable/bg_card"
            android:gravity="center_vertical"
            android:orientation="horizontal"
            android:paddingStart="14dp"
            android:paddingTop="10dp"
            android:paddingEnd="14dp"
            android:paddingBottom="10dp">

            <TextView
                android:id="@+id/tv_today_ledger"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:lineSpacingExtra="2dp"
                android:textColor="@color/text_secondary"
                android:textSize="12sp" />

            <TextView
                android:id="@+id/btn_clear_ledger"
                style="@style/OutlineButton"
                android:layout_marginStart="8dp"
                android:text="@string/btn_clear_ledger" />
        </LinearLayout>

        <TextView
            style="@style/SectionLabel"
            android:layout_marginTop="16dp"
            android:text="@string/section_groups" />

        <LinearLayout
            android:id="@+id/group_container"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical" />

"""
sub_once(tks,
         r"        <!-- 每日签到 -->.*?(?=        <!-- 任务日志：正常日志)",
         new_groups, "tasks-groups")
print("done")
