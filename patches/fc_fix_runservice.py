# -*- coding: utf-8 -*-
"""修 RunService 拿不到本轮结果的问题：runAll 是异步的（自己开线程跑），
   所以服务里紧跟其后的 lastSummary() 读到的还是「刚开跑、明细还空」的状态，
   结果通知和「上次执行」永远写「还没有执行记录」。加一个阻塞版入口。"""
import io, sys

J = '/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/java/io/github/huxc573/fishcoinhelper/'

def patch(name, pairs):
    p = J + name
    s = io.open(p, encoding='utf-8').read()
    for tag, old, new in pairs:
        if new in s:
            print('  =', name, tag, 'already')
            continue
        if old not in s:
            print('  !! NOT FOUND', name, tag)
            sys.exit(1)
        s = s.replace(old, new, 1)
        print('  +', name, tag)
    io.open(p, 'w', encoding='utf-8').write(s)

# 1) TaskRunner：新增 runAllAndWait
patch('TaskRunner.java', [
    ('api', u'''    /**
     * @param force true = 手动强制执行，各类都跑；false = 自动执行，跳过今天已完成的类。
     */
    public static void runAll(final Context ctx, final boolean returnToSelf, final boolean force) {''',
     u'''    /**
     * 跑一轮并等它真正结束，返回本轮结果摘要。
     *
     * <p>{@link #runAll} 是异步的（内部自己开线程跑，界面按钮不该被卡住），所以调用方紧接着读
     * {@link #lastSummary()} 只能读到「刚开跑、明细还空」的状态——定时执行的结果通知与「上次执行」
     * 就是这么写坏的。需要最终结果的调用方用这个阻塞版本。</p>
     *
     * @param timeoutMs 最长等多久（到点就按当时的进度收尾，不无限挂住）
     * @return 结果摘要；本轮被单飞闸门挡掉（上一轮还在跑）时返回 null
     */
    public static String runAllAndWait(Context ctx, boolean returnToSelf, boolean force,
                                       long timeoutMs) {
        final int before = sRound;
        runAll(ctx, returnToSelf, force);
        if (sRound == before) {
            return null;
        }
        long until = System.currentTimeMillis() + Math.max(5000L, timeoutMs);
        while (sRoundBusy.get() && System.currentTimeMillis() < until) {
            try {
                Thread.sleep(500L);
            } catch (InterruptedException e) {
                break;
            }
        }
        String s = RunProgress.lastSummary();
        if (s == null || s.isEmpty()) {
            s = lastSummary();
        }
        return s;
    }

    /**
     * @param force true = 手动强制执行，各类都跑；false = 自动执行，跳过今天已完成的类。
     */
    public static void runAll(final Context ctx, final boolean returnToSelf, final boolean force) {'''),
])

# 2) RunService：改用阻塞版，拿不到就说明本轮被跳过
patch('RunService.java', [
    ('call', u'''                    TaskRunner.warmUpIdlefish(app);
                    TaskRunner.runAll(app, false, false);
                    // 摘要里带成功/失败项数与耗时，写进「上次执行」和结果通知
                    msg = TaskRunner.lastSummary();''',
     u'''                    TaskRunner.warmUpIdlefish(app);
                    // 等这一轮跑完再取摘要：runAll 是异步的，不等就只能读到空结果
                    msg = TaskRunner.runAllAndWait(app, false, false, 15 * 60 * 1000L);
                    if (msg == null) {
                        msg = "上一轮还在跑，本次跳过";
                    }'''),
])

print('done')
