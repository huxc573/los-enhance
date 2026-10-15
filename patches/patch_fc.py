# -*- coding: utf-8 -*-
import io, sys

path = "/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/java/io/github/huxc573/fishcoinhelper/TaskRunner.java"
text = io.open(path, encoding="utf-8").read()
orig = text

def repl(old, new, label):
    global text
    n = text.count(old)
    if n != 1:
        print("FAIL[%s]: matches=%d" % (label, n))
        sys.exit(1)
    text = text.replace(old, new, 1)
    print("ok[%s]" % label)

# 1) runAll 区块：加 force + 按类执行 + step helper + runGroup
old1 = """    /** 一键执行：按 {@link #ALL} 顺序串行跑一整轮。 */
    public static void runAll(final Context ctx) {
        runAll(ctx, true);
    }

    /**
     * @param returnToSelf 跑完是否把本应用拉回前台。手动点按钮时为 true；
     *                     定时执行传 false —— 半夜执行不该把界面弹到用户面前。
     */
    public static void runAll(final Context ctx, final boolean returnToSelf) {
        sCtx = ctx;
        sForegroundDone = false;
        sReturnToSelf = returnToSelf;
        sStat = new RunStat();
        sRound++;
        sStepIdx = 0;
        sStepTotal = 5;
        log(LogBuffer.Cat.TASK, "任务执行轮次[" + sRound + "]开始（签到 → 领取奖励 → 闲鱼币状态 → 浏览 → 分享）");
        new Thread(new Runnable() {
            @Override
            public void run() {
                signIn();
                claimRewards();
                coinInfo();
                browseTasks();
                shareTasks();
                summary();
                log(LogBuffer.Cat.TASK, "本轮结束");
                backToSelf();
            }
        }, "FishCoinRun").start();
    }"""
new1 = """    /** 一键执行：按 {@link #ALL} 顺序串行跑一整轮。界面按钮 = 手动，强制执行、不跳过。 */
    public static void runAll(final Context ctx) {
        runAll(ctx, true, true);
    }

    /**
     * @param returnToSelf 跑完是否把本应用拉回前台。手动点按钮时为 true；
     *                     定时执行传 false —— 半夜执行不该把界面弹到用户面前。
     */
    public static void runAll(final Context ctx, final boolean returnToSelf) {
        // 定时 / 自动执行：今天已经跑过的类直接跳过，不重复请求（重复请求最容易招风控）
        runAll(ctx, returnToSelf, false);
    }

    /**
     * @param force true = 手动强制执行，各类都跑；false = 自动执行，跳过今天已完成的类。
     */
    public static void runAll(final Context ctx, final boolean returnToSelf, final boolean force) {
        sCtx = ctx;
        sForegroundDone = false;
        sReturnToSelf = returnToSelf;
        sStat = new RunStat();
        sRound++;
        sStepIdx = 0;
        sStepTotal = 5;
        final Context app = ctx == null ? null : ctx.getApplicationContext();
        log(LogBuffer.Cat.TASK, "任务执行轮次[" + sRound + "]开始（"
                + (force ? "手动执行：各类都跑" : "自动执行：今天已跑过的类跳过")
                + " → 状态同步 → 签到 → 领取奖励 → 站内浏览 → 互动小游戏）");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    RunLedger.prune(app);
                    if (!force) {
                        String done = RunLedger.describeToday(app);
                        log(LogBuffer.Cat.TASK, done.isEmpty()
                                ? "今天的执行台账还是空的：各类都跑一遍"
                                : "今天已执行过：" + done + "（这几类跳过）");
                    }
                    coinInfo();
                    runStep(app, force, "签到", TaskGroups.SIGN);
                    runStep(app, force, "领取奖励", TaskGroups.CLAIM);
                    runStep(app, force, "站内浏览", TaskGroups.BROWSE);
                    runStep(app, force, "互动小游戏", TaskGroups.PLAY);
                } finally {
                    summary();
                    log(LogBuffer.Cat.TASK, "本轮结束");
                    backToSelf();
                }
            }
        }, "FishCoinRun").start();
    }

    /**
     * 跑一轮里的某一类：自动执行时今天已经跑过就跳过，手动执行强制重跑。
     * 跑完把这一类记进当天台账，下次自动执行据此判断。
     */
    private static void runStep(Context app, boolean force, String label, String key) {
        if (!force && RunLedger.done(app, key)) {
            log(LogBuffer.Cat.TASK, step(label));
            log(LogBuffer.Cat.TASK, label + "：今天已经跑过，自动跳过"
                    + "（要重跑就手动点这一类的「执行」）");
            sStat.mark(true, label + "：今日已执行，跳过");
            return;
        }
        if (TaskGroups.SIGN.equals(key)) {
            signIn();
        } else if (TaskGroups.CLAIM.equals(key)) {
            claimRewards();
        } else if (TaskGroups.BROWSE.equals(key)) {
            progressTasks(label, 0, TaskGroups.BROWSE);
        } else if (TaskGroups.PLAY.equals(key)) {
            progressTasks(label, 0, TaskGroups.PLAY);
        }
        RunLedger.mark(app, key);
    }

    /**
     * 只跑某一类任务：任务页每一行的「执行」按钮走这里。
     *
     * @param key   分类 key，见 {@link TaskGroups}
     * @param force 手动执行传 true：即使今天跑过也重跑一遍
     */
    public static void runGroup(final Context ctx, final String key, final boolean force) {
        final Context app = ctx == null ? null : ctx.getApplicationContext();
        TaskGroups.Group g = TaskGroups.byKey(key);
        final String label = g == null ? key : g.title;
        if (g != null && !g.runnable) {
            log(LogBuffer.Cat.TASK, label + "：这一类要真的完成（" + g.apis + "），"
                    + "插件不代做，这里只看进度");
            if (app != null) {
                DirectTasks.toast(app, "fail", label + "需要真的完成，插件不代做");
            }
            return;
        }
        sCtx = ctx;
        sForegroundDone = false;
        sReturnToSelf = true;
        sStat = new RunStat();
        sRound++;
        sStepIdx = 0;
        sStepTotal = 1;
        log(LogBuffer.Cat.TASK, "任务执行轮次[" + sRound + "]开始（只跑：" + label + "）");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (TaskGroups.STATUS.equals(key)) {
                        coinInfo();
                    } else if (TaskGroups.SIGN.equals(key)) {
                        signIn();
                    } else if (TaskGroups.CLAIM.equals(key)) {
                        claimRewards();
                    } else if (TaskGroups.BROWSE.equals(key)) {
                        progressTasks(label, 0, TaskGroups.BROWSE);
                    } else if (TaskGroups.PLAY.equals(key)) {
                        progressTasks(label, 0, TaskGroups.PLAY);
                    } else {
                        log(LogBuffer.Cat.TASK, label + "：没有可自动执行的项");
                    }
                    if (TaskGroups.autoSkip(key)) {
                        RunLedger.mark(app, key);
                    }
                } finally {
                    summary();
                    backToSelf();
                }
            }
        }, "FishCoinGroup").start();
    }"""
repl(old1, new1, "runAll")

# 2) browseTasks 末尾调用
repl('        progressTasks("浏览任务", 0);',
     '        progressTasks("站内浏览", 0, TaskGroups.BROWSE);',
     "browseTasks")

# 3) shareTasks + interactTasks
old3 = """    /** 只做高收益（≥100 闲鱼币）的那批任务。 */
    public static void shareTasks() {
        progressTasks("进度上报（高收益）", 100);
    }
"""
new3 = """    /** 只做高收益（≥100 闲鱼币）的那批任务。 */
    public static void shareTasks() {
        progressTasks("进度上报（高收益）", 100, null);
    }

    /** 互动小游戏类：玩游戏 / 看视频 / 圈数 / 农场。 */
    public static void interactTasks() {
        progressTasks("互动小游戏", 0, TaskGroups.PLAY);
    }
"""
repl(old3, new3, "shareTasks")

# 4) progressTasks 加分类过滤
old4 = """    private static void progressTasks(String label, int minReward) {
        long t0 = System.currentTimeMillis();"""
new4 = """    private static void progressTasks(String label, int minReward) {
        progressTasks(label, minReward, null);
    }

    /**
     * 按类上报进度。
     *
     * @param groupKey 只处理这一类（见 {@link TaskGroups}）；null = 全部行得通的类
     */
    private static void progressTasks(String label, int minReward, String groupKey) {
        long t0 = System.currentTimeMillis();"""
repl(old4, new4, "progressTasks-head")

old5 = """        List<Task> targets = new ArrayList<>();
        for (Task t : tasks) {
            if (t.inProgress() && t.rewardValue() >= minReward && !needsRealDeal(t)) {
                targets.add(t);
            }
        }"""
new5 = """        List<Task> targets = new ArrayList<>();
        for (Task t : tasks) {
            if (!t.inProgress() || t.rewardValue() < minReward || needsRealDeal(t)) {
                continue;
            }
            // 按闲鱼里的分类分开跑：外部 App 类与交易类不在这里上报，避免无谓请求
            if (groupKey != null && !groupKey.equals(TaskGroups.groupOf(t.actionType, t.title))) {
                continue;
            }
            targets.add(t);
        }"""
repl(old5, new5, "progressTasks-filter")

# 5) runOne 增加互动小游戏分支
old6 = """        if (T_SHARE.equals(name)) {"""
new6 = """        if (T_INTERACT.equals(name)) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    interactTasks();
                    summary();
                    backToSelf();
                }
            }, "FishCoinRun").start();
            return;
        }
        if (T_SHARE.equals(name)) {"""
repl(old6, new6, "runOne-interact")

# 6) gainStat：昨日 / 前日
old7 = """        Calendar c = Calendar.getInstance();
        long todayStart = midnight(c);
        long weekStart = weekStart(c);
        long monthStart = monthStart(c);
        long yearStart = yearStart(c);
        SNAP.today = new Range();
        SNAP.week = new Range();"""
new7 = """        Calendar c = Calendar.getInstance();
        long todayStart = midnight(c);
        // 昨日 / 前日各按自然日切一段，口径和「今日」完全一致
        Calendar yCal = (Calendar) c.clone();
        yCal.add(Calendar.DAY_OF_YEAR, -1);
        long yesterdayStart = midnight(yCal);
        Calendar dCal = (Calendar) c.clone();
        dCal.add(Calendar.DAY_OF_YEAR, -2);
        long dayBeforeStart = midnight(dCal);
        long weekStart = weekStart(c);
        long monthStart = monthStart(c);
        long yearStart = yearStart(c);
        SNAP.today = new Range();
        SNAP.yesterday = new Range();
        SNAP.dayBefore = new Range();
        SNAP.week = new Range();"""
repl(old7, new7, "gainStat-range")

old8 = """            if (ts >= todayStart) {
                add(SNAP.today, gain, task);
            }"""
new8 = """            if (ts >= todayStart) {
                add(SNAP.today, gain, task);
            } else if (ts >= yesterdayStart) {
                add(SNAP.yesterday, gain, task);
            } else if (ts >= dayBeforeStart) {
                add(SNAP.dayBefore, gain, task);
            }"""
repl(old8, new8, "gainStat-add")

old9 = """        log(LogBuffer.Cat.COIN, "本应用获取量（账本 " + book.length() + " 笔）：今日 "
                + SNAP.today.gain + " / 本周 " + SNAP.week.gain"""
new9 = """        log(LogBuffer.Cat.COIN, "本应用获取量（账本 " + book.length() + " 笔）：今日 "
                + SNAP.today.gain + " / 昨日 " + SNAP.yesterday.gain
                + " / 前日 " + SNAP.dayBefore.gain + " / 本周 " + SNAP.week.gain"""
repl(old9, new9, "gainStat-log")

io.open(path, "w", encoding="utf-8").write(text)
print("written bytes: %d -> %d" % (len(orig), len(text)))
