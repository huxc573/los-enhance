# -*- coding: utf-8 -*-
"""通知权限文案 + 设置页那一行入口。"""
import io, sys

ROOT = '/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/'
S = ROOT + 'res/values/strings.xml'
L = ROOT + 'res/layout/fragment_settings.xml'

s = io.open(S, encoding='utf-8').read()
ANCHOR = u'    <string name="progress_last_fmt">上一轮：%1$s</string>\n'
ADD = u'''    <string name="progress_last_fmt">上一轮：%1$s</string>

    <!-- 通知权限（进度挂通知栏的前提） -->
    <string name="notify_perm_title">开启通知权限</string>
    <string name="notify_perm_msg">「执行进度」是挂在通知栏上的常驻通知（跑一轮时显示「正在执行 2/5 · 站内浏览」和进度条），前提是本应用能发通知。现在通知是关的，执行期间不会有任何提醒。\\n\\n点「去开启」，在系统页面里允许通知即可；不想开也行，关掉设置页的「通知栏显示执行进度」就不会再有相关提示。</string>
    <string name="notify_perm_go">去开启</string>
    <string name="notify_perm_granted">通知已开启：执行进度会显示在通知栏</string>
    <string name="notify_perm_denied">没给通知权限：执行期间的通知不会显示</string>
    <string name="notify_state_ok">通知权限：已开启（执行进度会显示在通知栏）</string>
    <string name="notify_state_missing">通知权限：未开启 → 点这里去开启（不开就看不到执行进度通知）</string>
'''
if u'notify_perm_title' in s:
    print('  = strings already')
else:
    assert ANCHOR in s, 'anchor missing in strings.xml'
    s = s.replace(ANCHOR, ADD, 1)
    io.open(S, 'w', encoding='utf-8').write(s)
    print('  + strings notify_perm_*')

l = io.open(L, encoding='utf-8').read()
OLD = u'''                android:text="@string/progress_desc"
                android:textColor="@color/text_secondary"
                android:textSize="11sp" />
        </LinearLayout>'''
NEW = u'''                android:text="@string/progress_desc"
                android:textColor="@color/text_secondary"
                android:textSize="11sp" />

            <TextView
                android:id="@+id/tv_notify_state"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:clickable="true"
                android:focusable="true"
                android:lineSpacingExtra="2dp"
                android:text="@string/notify_state_missing"
                android:textColor="@color/accent_hot"
                android:textSize="12sp" />
        </LinearLayout>'''
if u'tv_notify_state' in l:
    print('  = layout already')
else:
    assert OLD in l, 'anchor missing in fragment_settings.xml'
    l = l.replace(OLD, NEW, 1)
    io.open(L, 'w', encoding='utf-8').write(l)
    print('  + layout tv_notify_state')
print('done')
