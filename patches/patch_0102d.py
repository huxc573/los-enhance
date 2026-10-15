# -*- coding: utf-8 -*-


def patch(path, pairs):
    s = open(path, encoding='utf-8').read()
    for old, new, cnt in pairs:
        got = s.count(old)
        assert got == cnt, (path, got, old[:80])
        s = s.replace(old, new, cnt)
    open(path, 'w', encoding='utf-8').write(s)
    print('patched', path, len(s))


L = 'app/src/main/res/layout/fragment_schedule.xml'
S = 'app/src/main/res/values/strings.xml'

times_block = '''            <!-- 每天执行几次：用户自己加减，1~6 次 -->
            <LinearLayout
                android:id="@+id/row_schedule_times"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="3dp"
                android:gravity="center_vertical"
                android:orientation="horizontal">

                <TextView
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:text="@string/schedule_times"
                    android:textColor="@color/text_primary"
                    android:textSize="14sp" />

                <TextView
                    android:id="@+id/btn_times_minus"
                    style="@style/OutlineButton"
                    android:layout_marginStart="3dp"
                    android:gravity="center"
                    android:minWidth="34dp"
                    android:text="-" />

                <TextView
                    android:id="@+id/tv_schedule_times"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:gravity="center"
                    android:minWidth="30dp"
                    android:textColor="@color/brand"
                    android:textSize="16sp"
                    android:textStyle="bold" />

                <TextView
                    android:id="@+id/btn_times_plus"
                    style="@style/OutlineButton"
                    android:layout_marginStart="3dp"
                    android:gravity="center"
                    android:minWidth="34dp"
                    android:text="+" />
            </LinearLayout>

            <TextView
                android:id="@+id/tv_schedule_times_list"
                style="@style/RowDesc"
                android:textColor="@color/text_secondary" />

'''

old_row = ('                    android:textStyle="bold" />\n'
           '            </LinearLayout>\n'
           '\n'
           '            <LinearLayout\n'
           '                android:layout_width="match_parent"\n'
           '                android:layout_height="wrap_content"\n'
           '                android:layout_marginTop="3dp"\n'
           '                android:gravity="center_vertical"\n'
           '                android:orientation="horizontal">\n'
           '\n'
           '                <TextView\n'
           '                    android:layout_width="0dp"\n'
           '                    android:layout_height="wrap_content"\n'
           '                    android:layout_weight="1"\n'
           '                    android:text="@string/schedule_jitter"')

new_row = ('                    android:textStyle="bold" />\n'
           '            </LinearLayout>\n'
           '\n'
           + times_block +
           '            <LinearLayout\n'
           '                android:layout_width="match_parent"\n'
           '                android:layout_height="wrap_content"\n'
           '                android:layout_marginTop="3dp"\n'
           '                android:gravity="center_vertical"\n'
           '                android:orientation="horizontal">\n'
           '\n'
           '                <TextView\n'
           '                    android:layout_width="0dp"\n'
           '                    android:layout_height="wrap_content"\n'
           '                    android:layout_weight="1"\n'
           '                    android:text="@string/schedule_jitter"')

patch(L, [(old_row, new_row, 1)])

patch(S, [
 ('    <string name="schedule_time">执行时间</string>',
  '''    <string name="schedule_time">执行时间</string>
    <string name="schedule_times">每天执行次数</string>
    <string name="schedule_times_list">每天 %1$d 次：%2$s</string>
    <string name="schedule_times_saved">已设为每天 %1$d 次</string>
    <string name="schedule_times_hint">时间以「执行时间」为起点把一天均分：设 2 次就是起点和 12 小时之后。后面几轮里已经跑过的类会跳过，但每轮结束都会补领新冒出来的待领取奖励。</string>''', 1),
 ('    <string name="schedule_desc">到点自动跑一轮：同步、签到、领取、浏览、小游戏；不弹界面。</string>',
  '    <string name="schedule_desc">到点自动跑一轮：同步、签到、领取、浏览、小游戏、补领；一天想跑几次就设几次，不弹界面。</string>', 1),
])
