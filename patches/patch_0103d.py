# -*- coding: utf-8 -*-
base = 'app/src/main/java/io/github/huxc573/fishcoinhelper/'


def patch(path, pairs):
    s = open(path, encoding='utf-8').read()
    for old, new, cnt in pairs:
        got = s.count(old)
        assert got == cnt, (path, got, old[:90])
        s = s.replace(old, new, cnt)
    open(path, 'w', encoding='utf-8').write(s)
    print('patched', path, len(s))


old_block = '''            <!-- 每天执行几次：用户自己加减，1~6 次 -->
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

new_block = '''            <!-- 每天的执行时间表：点时间改点，点「-」删掉，「+」加一档 -->
            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="3dp"
                android:gravity="center_vertical"
                android:orientation="horizontal">

                <TextView
                    android:id="@+id/lbl_schedule_times"
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:text="@string/schedule_times"
                    android:textColor="@color/text_primary"
                    android:textSize="14sp" />

                <TextView
                    android:id="@+id/btn_add_slot"
                    style="@style/OutlineButton"
                    android:text="@string/schedule_slot_add" />
            </LinearLayout>

            <LinearLayout
                android:id="@+id/slot_box"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="2dp"
                android:orientation="vertical" />

'''

patch('app/src/main/res/layout/fragment_schedule.xml', [(old_block, new_block, 1)])

patch('app/src/main/res/layout/item_slot.xml', []) if False else None

open('app/src/main/res/layout/item_slot.xml', 'w', encoding='utf-8').write('''<?xml version="1.0" encoding="utf-8"?>
<!-- 一行执行时间：点时间是改时间，右边「-」删掉这一档 -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginTop="2dp"
    android:gravity="center_vertical"
    android:orientation="horizontal">

    <TextView
        android:id="@+id/tv_slot_time"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_weight="1"
        android:background="?attr/selectableItemBackground"
        android:paddingTop="3dp"
        android:paddingBottom="3dp"
        android:textColor="@color/brand"
        android:textSize="15sp"
        android:textStyle="bold" />

    <TextView
        android:id="@+id/btn_slot_remove"
        style="@style/OutlineButton"
        android:gravity="center"
        android:minWidth="34dp"
        android:text="-" />
</LinearLayout>
''')
print('wrote item_slot.xml')

patch(base + 'ScheduleFragment.java', [
 (""" * 定时执行：每天按设定的次数、在设定时间后的随机偏移内自动跑一轮
 * （状态同步 → 签到 → 领取奖励 → 站内浏览 → 互动小游戏 → 补领）。""",
  """ * 定时执行：按用户自己加的时间表（可以加、可以改、可以删），在随机偏移内自动跑一轮
 * （状态同步 → 签到 → 领取奖励 → 站内浏览 → 互动小游戏 → 补领）。""", 1),
 ("""    private TextView timeView;
    private TextView timesView;
    private TextView timesListView;""",
  """    private TextView timeView;
    private android.widget.LinearLayout slotBox;""", 1),
 ("""        timesView = view.findViewById(R.id.tv_schedule_times);
        timesListView = view.findViewById(R.id.tv_schedule_times_list);""",
  """        slotBox = view.findViewById(R.id.slot_box);""", 1),
 ("""        // 每天跑几次由用户自己加减：1~6 次，按「执行时间」把一天均分
        view.findViewById(R.id.btn_times_minus).setOnClickListener(v -> changeTimes(-1));
        view.findViewById(R.id.btn_times_plus).setOnClickListener(v -> changeTimes(1));
        HintBubble.bind(view.findViewById(R.id.tv_schedule_times_list), R.string.schedule_times_hint);""",
  """        // 时间表由用户自己加减：点时间是改时间，右边「-」删掉这一档
        view.findViewById(R.id.btn_add_slot).setOnClickListener(v -> {
            ScheduleStore.addSlot(requireContext());
            ScheduleStore.reschedule(requireContext());
            renderSlots();
        });
        HintBubble.bind(view.findViewById(R.id.lbl_schedule_times), R.string.schedule_times_hint);""", 1),
 ("""    /** 加减每天执行次数：改完立刻重排闹钟，界面上的时刻表同步刷新。 */
    private void changeTimes(int delta) {
        ScheduleStore.saveTimes(requireContext(), ScheduleStore.times(requireContext()) + delta);
        int n = ScheduleStore.times(requireContext());
        ScheduleStore.reschedule(requireContext());
        render();
        Toast.makeText(requireContext(), getString(R.string.schedule_times_saved, n),
                Toast.LENGTH_SHORT).show();
    }""",
  """    /** 把时间表铺出来：每行一个时间 + 删除按钮。 */
    private void renderSlots() {
        if (slotBox == null || !isAdded()) {
            return;
        }
        slotBox.removeAllViews();
        java.util.List<String> list = ScheduleStore.slots(requireContext());
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(requireContext());
        for (int i = 0; i < list.size(); i++) {
            final int index = i;
            View row = inflater.inflate(R.layout.item_slot, slotBox, false);
            TextView t = row.findViewById(R.id.tv_slot_time);
            t.setText(list.get(i));
            t.setOnClickListener(v -> editSlot(index));
            View rm = row.findViewById(R.id.btn_slot_remove);
            // 只剩一档时不给删：定时总要有一次
            rm.setAlpha(list.size() <= 1 ? 0.35f : 1f);
            rm.setOnClickListener(v -> {
                if (ScheduleStore.slots(requireContext()).size() <= 1) {
                    Toast.makeText(requireContext(), R.string.schedule_slot_keep_one,
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                ScheduleStore.removeSlot(requireContext(), index);
                ScheduleStore.reschedule(requireContext());
                renderSlots();
            });
            slotBox.addView(row);
        }
    }

    /** 改某一档的时间。 */
    private void editSlot(int index) {
        java.util.List<String> list = ScheduleStore.slots(requireContext());
        if (index < 0 || index >= list.size()) {
            return;
        }
        String cur = list.get(index);
        int h = 8;
        int m = 0;
        try {
            h = Integer.parseInt(cur.substring(0, 2));
            m = Integer.parseInt(cur.substring(3, 5));
        } catch (Throwable ignored) {
        }
        new TimePickerDialog(requireContext(), (v, hh, mm) -> {
            ScheduleStore.setSlot(requireContext(), index, hh, mm);
            ScheduleStore.reschedule(requireContext());
            renderSlots();
        }, h, m, true).show();
    }""", 1),
 ("""        if (timesView != null) {
            timesView.setText(String.valueOf(ScheduleStore.times(requireContext())));
        }
        if (timesListView != null) {
            timesListView.setText(getString(R.string.schedule_times_list,
                    ScheduleStore.times(requireContext()),
                    ScheduleStore.describeTimes(requireContext())));
        }
""",
  """        renderSlots();
""", 1),
])

patch('app/src/main/res/values/strings.xml', [
 ('    <string name="schedule_times">每天执行次数</string>',
  '    <string name="schedule_times">每天执行时间</string>', 1),
 ('    <string name="schedule_times_list">每天 %1$d 次：%2$s</string>\n', '', 1),
 ('    <string name="schedule_times_saved">已设为每天 %1$d 次</string>\n', '', 1),
 ('    <string name="schedule_times_hint">时间以「执行时间」为起点把一天均分：设 2 次就是起点和 12 小时之后。后面几轮里已经跑过的类会跳过，但每轮结束都会补领新冒出来的待领取奖励。</string>',
  '    <string name="schedule_slot_add">+ 加一个时间</string>\n'
  '    <string name="schedule_slot_keep_one">至少留一个时间</string>\n'
  '    <string name="schedule_times_hint">点时间改点，右边「-」删掉这一档；至少留一个。自动执行时今天已跑过的类会跳过，但每轮收尾都会补领新冒出来的待领取奖励。</string>', 1),
 ('    <string name="schedule_desc">到点自动跑一轮：同步、签到、领取、浏览、小游戏、补领；一天想跑几次就设几次，不弹界面。</string>',
  '    <string name="schedule_desc">到点自动跑一轮：同步、签到、领取、浏览、小游戏、补领；想跑几次就加几个时间，不弹界面。</string>', 1),
])
