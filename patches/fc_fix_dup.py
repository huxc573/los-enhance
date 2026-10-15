# -*- coding: utf-8 -*-
"""section_progress 已被「接入进度」占用（0.9.9），把本轮新增的分区标题改名 section_run_progress。"""
import io
S = '/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/res/values/strings.xml'
L = '/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/res/layout/fragment_settings.xml'

s = io.open(S, encoding='utf-8').read()
old = u'    <string name="section_progress">执行进度</string>'
new = u'    <string name="section_run_progress">执行进度</string>'
assert old in s
s = s.replace(old, new, 1)
io.open(S, 'w', encoding='utf-8').write(s)

l = io.open(L, encoding='utf-8').read()
assert u'@string/section_progress' in l
l = l.replace(u'@string/section_progress', u'@string/section_run_progress', 1)
io.open(L, 'w', encoding='utf-8').write(l)
print('renamed ok; section_progress count in strings:', io.open(S, encoding='utf-8').read().count(u'"section_progress"'))
