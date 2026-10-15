# -*- coding: utf-8 -*-
import io, sys

p = "/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/res/values/strings.xml"
t = io.open(p, encoding="utf-8").read()

# 1) 删掉我新加的那条重复 tasks_note
dup = "    <string name=\"tasks_note\">按分类跑：自动执行只跑今天还没跑过的类，手动点某一类的「执行」才会重跑。两类需要真操作的（外部 App、交易）只显示进度、不代做。</string>\n"
if t.count(dup) != 1:
    print("FAIL dup matches=%d" % t.count(dup))
    sys.exit(1)
t = t.replace(dup, "", 1)

# 2) 更新原有 tasks_note 的内容
old = """    <string name="tasks_note">接入进度 5/5：签到、领取奖励、闲鱼币状态、直连任务、进度上报（高收益）全部接入。每行右上角按钮只跑这一项；一键执行按「签到 → 领取奖励 → 闲鱼币状态 → 直连任务 → 进度上报」串行。「领取奖励」「直连任务」都走闲鱼自己的 mtop 接口（h5 直连），不用打开闲鱼。</string>"""
new = """    <string name="tasks_note">按闲鱼里的分类跑：状态同步、签到、领取奖励、站内浏览、互动小游戏都能自动做；外部 App、交易类要真的完成，只显示进度。每行右边的「执行」只跑这一类；「一键执行」按分类串行。自动执行（定时）会跳过今天已经跑过的类，手动点「执行」才会重跑——少重复请求，风控面更小。</string>"""
if t.count(old) != 1:
    print("FAIL old matches=%d" % t.count(old))
    sys.exit(1)
t = t.replace(old, new, 1)
io.open(p, "w", encoding="utf-8").write(t)
print("ok")
