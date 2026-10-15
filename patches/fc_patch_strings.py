# -*- coding: utf-8 -*-
"""把设置页调试等级 + 执行进度的文案写进 strings.xml（edit_file 对该文件报 NOT_UTF8_TEXT，故用脚本改）。"""
import io, sys

P = '/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/res/values/strings.xml'
s = io.open(P, encoding='utf-8').read()

OLD = u'''    <string name="debug_verbose_title">详细调试日志</string>
    <string name="debug_verbose_desc">开启后实时记录协议层字段，日志页会出现「调试」筛选；关闭后不再产生，也不显示该筛选。</string>
    <string name="debug_switch_hint">状态会即时同步到闲鱼进程（需 root 授权）；未授权时仅本应用内生效。</string>
    <string name="debug_sync_ok">已同步到闲鱼进程</string>
    <string name="debug_sync_fail">未能同步到闲鱼进程（需 root 授权）</string>
    <string name="debug_on">详细模式：记录全部字段</string>
    <string name="debug_off">精简模式：只记录接口名</string>
'''

NEW = u'''    <string name="debug_level_title">调试日志等级</string>
    <string name="debug_level_desc">0 完全关闭：不产生调试日志，日志页也不显示「调试」筛选。1 精简：只记协议层关键行（接口名、retCode、耗时），排查失败够用，日志量小。2 详细：全部挂载调用与字段，量大，只在查深层问题时开。</string>
    <string name="debug_switch_hint">状态会即时同步到闲鱼进程（需 root 授权）；未授权时仅本应用内生效。</string>
    <string name="debug_sync_ok">已同步到闲鱼进程</string>
    <string name="debug_sync_fail">未能同步到闲鱼进程（需 root 授权）</string>
    <string name="debug_on">详细模式：记录全部字段</string>
    <string name="debug_off">精简模式：只记录接口名</string>
    <string name="debug_level_state_fmt">当前：%1$s</string>
    <string name="debug_level_0">0 · 完全关闭</string>
    <string name="debug_level_1">1 · 精简（协议关键行）</string>
    <string name="debug_level_2">2 · 详细（全部调用）</string>
    <string name="debug_chip_brief">调试·精简</string>
    <string name="debug_chip_verbose">调试·详细</string>

    <!-- 执行进度：通知栏 + 页面，各一个开关 -->
    <string name="section_progress">执行进度</string>
    <string name="progress_desc">跑一轮时通知栏的常驻通知会带真实进度条，应用页面上的「执行进度」卡显示同一份进度；跑完两处都留一条上一轮结果。</string>
    <string name="progress_notify_title">通知栏显示执行进度</string>
    <string name="progress_notify_desc">执行期间挂一条常驻通知，正文「正在执行 2/5 · 站内浏览」并带进度条，锁屏或别的应用里扫一眼就知道跑到哪；跑完换成结果通知。关掉后退回纯文本「定时执行中…」。</string>
    <string name="progress_inpage_title">页面显示执行进度</string>
    <string name="progress_inpage_desc">主页与任务页显示进度卡（一行文字 + 一条进度条）。关掉后页面回到只有统计与日志的样子。</string>
    <string name="progress_card_title">执行进度</string>
    <string name="progress_preparing">准备中</string>
    <string name="progress_now_fmt">正在执行 %1$d/%2$d · %3$s</string>
    <string name="progress_idle">空闲（没有正在执行的轮次）</string>
    <string name="progress_last_fmt">上一轮：%1$s</string>
'''

if u'debug_level_title' in s and u'progress_card_title' in s:
    print('ALREADY_DONE')
    sys.exit(0)
if OLD not in s:
    print('OLD_NOT_FOUND')
    sys.exit(1)
s = s.replace(OLD, NEW, 1)
io.open(P, 'w', encoding='utf-8').write(s)
t = io.open(P, encoding='utf-8').read()
print('OK', u'debug_level_2' in t, u'progress_last_fmt' in t, u'debug_verbose_title' in t)
