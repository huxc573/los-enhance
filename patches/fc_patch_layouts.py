# -*- coding: utf-8 -*-
"""补齐设置页（调试等级下拉框 + 执行进度开关）与主页/任务页（执行进度卡 include）的布局。"""
import io, sys

ROOT = '/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/res/layout/'

def read(p):
    return io.open(ROOT + p, encoding='utf-8').read()

def write(p, s):
    io.open(ROOT + p, 'w', encoding='utf-8').write(s)

def sub(p, old, new, tag):
    s = read(p)
    if new.strip() and new.split('\n')[0].strip() in s and tag == 'skip-if-present':
        print(p, 'ALREADY', 'skipped')
        return
    if old not in s:
        print('!! NOT FOUND in', p, '->', tag)
        sys.exit(1)
    s = s.replace(old, new, 1)
    write(p, s)
    print('ok', p, tag)

# ---------- 1. 设置页：调试开关 -> 等级下拉框 ----------
OLD_SW = u'''            <androidx.appcompat.widget.SwitchCompat
                android:id="@+id/sw_debug_verbose"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:text="@string/debug_verbose_title"
                android:textColor="@color/text_primary"
                android:textSize="15sp" />

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="6dp"
                android:lineSpacingExtra="3dp"
                android:text="@string/debug_verbose_desc"
                android:textColor="@color/text_secondary"
                android:textSize="12sp" />
'''

NEW_SW = u'''            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:text="@string/debug_level_title"
                android:textColor="@color/text_primary"
                android:textSize="15sp" />

            <Spinner
                android:id="@+id/sp_debug_level"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:background="@drawable/bg_field"
                android:minHeight="44dp"
                android:paddingStart="12dp"
                android:paddingEnd="12dp" />

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:lineSpacingExtra="3dp"
                android:text="@string/debug_level_desc"
                android:textColor="@color/text_secondary"
                android:textSize="12sp" />
'''

sub('fragment_settings.xml', OLD_SW, NEW_SW, 'debug switch -> spinner')

# ---------- 2. 设置页：新增「执行进度」分区（通知 / 页面两个开关） ----------
ANCHOR = u'''        <TextView
            style="@style/SectionLabel"
            android:layout_marginTop="18dp"
            android:text="@string/section_debug" />'''

PROGRESS_SECTION = u'''        <TextView
            style="@style/SectionLabel"
            android:layout_marginTop="18dp"
            android:text="@string/section_progress" />

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:background="@drawable/bg_card"
            android:orientation="vertical"
            android:paddingStart="16dp"
            android:paddingTop="12dp"
            android:paddingEnd="16dp"
            android:paddingBottom="12dp">

            <androidx.appcompat.widget.SwitchCompat
                android:id="@+id/sw_progress_notify"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:text="@string/progress_notify_title"
                android:textColor="@color/text_primary"
                android:textSize="15sp" />

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="6dp"
                android:lineSpacingExtra="3dp"
                android:text="@string/progress_notify_desc"
                android:textColor="@color/text_secondary"
                android:textSize="12sp" />

            <androidx.appcompat.widget.SwitchCompat
                android:id="@+id/sw_progress_inpage"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="12dp"
                android:text="@string/progress_inpage_title"
                android:textColor="@color/text_primary"
                android:textSize="15sp" />

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="6dp"
                android:lineSpacingExtra="3dp"
                android:text="@string/progress_inpage_desc"
                android:textColor="@color/text_secondary"
                android:textSize="12sp" />

            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:lineSpacingExtra="3dp"
                android:text="@string/progress_desc"
                android:textColor="@color/text_secondary"
                android:textSize="11sp" />
        </LinearLayout>

'''

sub('fragment_settings.xml', ANCHOR, PROGRESS_SECTION + ANCHOR, 'progress section')

# ---------- 3. 主页 / 任务页：插入进度卡 ----------
HOME_ANCHOR = u'''        <!-- 一键执行 -->'''
sub('fragment_home.xml', HOME_ANCHOR,
    u'''        <include layout="@layout/part_progress" />

''' + HOME_ANCHOR, 'progress card')

TASKS_ANCHOR = u'''        <TextView
            android:id="@+id/tv_section_tasks"'''
sub('fragment_tasks.xml', TASKS_ANCHOR,
    u'''        <include layout="@layout/part_progress" />

''' + TASKS_ANCHOR, 'progress card')

print('done')
