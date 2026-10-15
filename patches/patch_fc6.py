#!/usr/bin/env python3
# 0.9.9：执行闸门（单飞 + 冷却 + 单实例 Activity），防止并发请求风暴
import io, sys

ROOT = "/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main"
TR = ROOT + "/java/io/github/huxc573/fishcoinhelper/TaskRunner.java"
HF = ROOT + "/java/io/github/huxc573/fishcoinhelper/HomeFragment.java"
MF = ROOT + "/AndroidManifest.xml"


def patch(path, pairs):
    s = io.open(path, encoding="utf-8").read()
    for i, (old, new, expect) in enumerate(pairs):
        n = s.count(old)
        if n != expect:
            print("!! %s 第 %d 处匹配 %d 次（期望 %d）" % (path, i + 1, n, expect))
            sys.exit(1)
        s = s.replace(old, new, expect)
    io.open(path, "w", encoding="utf-8").write(s)
    print("ok %s" % path)


# ---------------------------------------------------------------- TaskRunner
tr_pairs = []

# 1) 单飞字段 + 进出轮次
tr_pairs.append((
    "    private static volatile RunStat sStat = new RunStat();\n",
    "    private static volatile RunStat sStat = new RunStat();\n"
    "    /** 同一时刻只允许一轮在跑：并发上报是最容易被风控盯上的行为。 */\n"
    "    private static final java.util.concurrent.atomic.AtomicBoolean sRoundBusy =\n"
    "            new java.util.concurrent.atomic.AtomicBoolean(false);\n"
    "    /** 状态同步的单飞闸门（手动查询与界面自动同步共用）。 */\n"
    "    private static final java.util.concurrent.atomic.AtomicBoolean sCoinBusy =\n"
    "            new java.util.concurrent.atomic.AtomicBoolean(false);\n"
    "    /** 上一次尝试同步状态的时间（含失败），用来做自动同步的冷却。 */\n"
    "    private static volatile long sCoinLastAttempt;\n"
    "    /** 两次「回到本应用」之间至少间隔这么久，避免连成一串 am start。 */\n"
    "    private static final long BACK_TO_SELF_GAP_MS = 3000;\n"
    "    private static volatile long sLastBackToSelf;\n"
    "\n"
    "    /** 进入一轮执行；已经有一轮在跑就直接拒绝，不再叠加请求。 */\n"
    "    private static boolean enterRound(String what) {\n"
    "        if (!sRoundBusy.compareAndSet(false, true)) {\n"
    "            log(LogBuffer.Cat.ERR, \"上一轮还在跑，\" + what\n"
    "                    + \" 这次跳过（同一时间并发上报最容易招风控）\");\n"
    "            if (sCtx != null) {\n"
    "                DirectTasks.toast(sCtx, \"fail\", \"上一轮还没跑完，稍后再试\");\n"
    "            }\n"
    "            return false;\n"
    "        }\n"
    "        return true;\n"
    "    }\n"
    "\n"
    "    private static void exitRound() {\n"
    "        sRoundBusy.set(false);\n"
    "    }\n",
    1))

# 2) coinInfo 单飞 + autoSyncIfDue + 内层改名
tr_pairs.append((
    "    public static void coinInfo() {\n"
    "        long t0 = System.currentTimeMillis();\n"
    "        log(LogBuffer.Cat.TASK, step(\"查询闲鱼币状态\"));\n",
    "    public static void coinInfo() {\n"
    "        if (!sCoinBusy.compareAndSet(false, true)) {\n"
    "            log(LogBuffer.Cat.NET, \"上一次状态同步还没跑完，这次跳过（不重复发请求）\");\n"
    "            return;\n"
    "        }\n"
    "        try {\n"
    "            coinInfoInner();\n"
    "        } catch (Throwable t) {\n"
    "            log(LogBuffer.Cat.ERR, \"状态同步异常：\" + t);\n"
    "        } finally {\n"
    "            sCoinLastAttempt = System.currentTimeMillis();\n"
    "            sCoinBusy.set(false);\n"
    "        }\n"
    "    }\n"
    "\n"
    "    /**\n"
    "     * 界面自动同步用的入口：同一时刻只跑一个，距上次尝试不足 {@code intervalMs} 直接跳过。\n"
    "     *\n"
    "     * <p>主页每次 onResume 都会想要同步一次，没有这层闸门时反复进出页面会并排打同一批\n"
    "     * 接口（历史上真的发生过：几百个同步线程挤在一起，日志被整份刷掉）。</p>\n"
    "     *\n"
    "     * @return 真的跑了同步返回 true\n"
    "     */\n"
    "    public static boolean autoSyncIfDue(long intervalMs) {\n"
    "        if (!sCoinBusy.compareAndSet(false, true)) {\n"
    "            return false;\n"
    "        }\n"
    "        try {\n"
    "            long now = System.currentTimeMillis();\n"
    "            long last = Math.max(sCoinLastAttempt, SNAP.updatedAt);\n"
    "            if (last != 0 && now - last < intervalMs) {\n"
    "                return false;\n"
    "            }\n"
    "            sCoinLastAttempt = now;\n"
    "            coinInfoInner();\n"
    "            return true;\n"
    "        } catch (Throwable t) {\n"
    "            log(LogBuffer.Cat.ERR, \"状态同步异常：\" + t);\n"
    "            return false;\n"
    "        } finally {\n"
    "            sCoinLastAttempt = System.currentTimeMillis();\n"
    "            sCoinBusy.set(false);\n"
    "        }\n"
    "    }\n"
    "\n"
    "    private static void coinInfoInner() {\n"
    "        long t0 = System.currentTimeMillis();\n"
    "        log(LogBuffer.Cat.TASK, step(\"查询闲鱼币状态\"));\n",
    1))

# 3) backToSelf 冷却
tr_pairs.append((
    "    private static void backToSelf() {\n"
    "        try {\n",
    "    private static void backToSelf() {\n"
    "        long now = System.currentTimeMillis();\n"
    "        if (now - sLastBackToSelf < BACK_TO_SELF_GAP_MS) {\n"
    "            return;\n"
    "        }\n"
    "        sLastBackToSelf = now;\n"
    "        try {\n",
    1))

# 4) runAll(3) 入口闸门
tr_pairs.append((
    "    public static void runAll(final Context ctx, final boolean returnToSelf, final boolean force) {\n"
    "        sCtx = ctx;\n"
    "        sForegroundDone = false;\n",
    "    public static void runAll(final Context ctx, final boolean returnToSelf, final boolean force) {\n"
    "        sCtx = ctx;\n"
    "        if (!enterRound(force ? \"一键执行\" : \"自动执行\")) {\n"
    "            return;\n"
    "        }\n"
    "        sForegroundDone = false;\n",
    1))

# 5) runAll finally 释放
tr_pairs.append((
    "                } finally {\n"
    "                    summary();\n"
    "                    log(LogBuffer.Cat.TASK, \"本轮结束\");\n"
    "                    backToSelf();\n"
    "                }\n",
    "                } finally {\n"
    "                    summary();\n"
    "                    log(LogBuffer.Cat.TASK, \"本轮结束\");\n"
    "                    backToSelf();\n"
    "                    exitRound();\n"
    "                }\n",
    1))

# 6) runGroup 入口闸门
tr_pairs.append((
    "        sCtx = ctx;\n"
    "        sForegroundDone = false;\n"
    "        sReturnToSelf = true;\n"
    "        sStat = new RunStat();\n"
    "        sRound++;\n"
    "        sStepIdx = 0;\n"
    "        sStepTotal = 1;\n"
    "        log(LogBuffer.Cat.TASK, \"任务执行轮次[\" + sRound + \"]开始（只跑：\" + label + \"）\");\n",
    "        sCtx = ctx;\n"
    "        if (!enterRound(\"只跑「\" + label + \"」\")) {\n"
    "            return;\n"
    "        }\n"
    "        sForegroundDone = false;\n"
    "        sReturnToSelf = true;\n"
    "        sStat = new RunStat();\n"
    "        sRound++;\n"
    "        sStepIdx = 0;\n"
    "        sStepTotal = 1;\n"
    "        log(LogBuffer.Cat.TASK, \"任务执行轮次[\" + sRound + \"]开始（只跑：\" + label + \"）\");\n",
    1))

# 7) runGroup finally 释放
tr_pairs.append((
    "                } finally {\n"
    "                    summary();\n"
    "                    backToSelf();\n"
    "                }\n",
    "                } finally {\n"
    "                    summary();\n"
    "                    backToSelf();\n"
    "                    exitRound();\n"
    "                }\n",
    1))

patch(TR, tr_pairs)

# ---------------------------------------------------------------- HomeFragment
patch(HF, [(
    "        new Thread(new Runnable() {\n"
    "            @Override\n"
    "            public void run() {\n"
    "                TaskRunner.coinInfo();\n"
    "                // 兜底：自动同步不该把外部 App 留在前台\n"
    "                TaskRunner.returnToSelf();\n"
    "            }\n"
    "        }, \"FishCoinAutoRefresh\").start();\n",
    "        new Thread(new Runnable() {\n"
    "            @Override\n"
    "            public void run() {\n"
    "                // 单飞 + 冷却：同一时刻只有一个同步在跑，反复进出主页不会并排打同一批接口\n"
    "                if (TaskRunner.autoSyncIfDue(AUTO_REFRESH_MS)) {\n"
    "                    // 兜底：自动同步不该把外部 App 留在前台\n"
    "                    TaskRunner.returnToSelf();\n"
    "                }\n"
    "            }\n"
    "        }, \"FishCoinAutoRefresh\").start();\n",
    1)])

# ---------------------------------------------------------------- Manifest
patch(MF, [(
    "        <activity\n"
    "            android:name=\".MainActivity\"\n"
    "            android:exported=\"true\">\n",
    "        <!-- singleTask：脚本式 am start 拉起自己时不再叠出新的实例，\n"
    "             否则每一步「回到本应用」都会新建一个 Activity 并立刻 onResume。 -->\n"
    "        <activity\n"
    "            android:name=\".MainActivity\"\n"
    "            android:launchMode=\"singleTask\"\n"
    "            android:exported=\"true\">\n",
    1)])

print("全部补丁完成")
