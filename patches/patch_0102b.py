# -*- coding: utf-8 -*-
base = 'app/src/main/java/io/github/huxc573/fishcoinhelper/'


def patch(path, pairs):
    s = open(path, encoding='utf-8').read()
    for old, new, cnt in pairs:
        assert s.count(old) == cnt, (path, s.count(old), old[:70])
        s = s.replace(old, new, cnt)
    open(path, 'w', encoding='utf-8').write(s)
    print('patched', path, len(s))


patch(base + 'TaskRunner.java', [
 # 一轮多一步「补领」
 ("""        sStat.manual = force;
        sRound++;
        sStepIdx = 0;
        sStepTotal = 5;""",
  """        sStat.manual = force;
        sRound++;
        sStepIdx = 0;
        sStepTotal = 6;""", 1),
 ("""                + " → 状态同步 → 签到 → 领取奖励 → 站内浏览 → 互动小游戏）");""",
  """                + " → 状态同步 → 签到 → 领取奖励 → 站内浏览 → 互动小游戏 → 补领）");""", 1),
 ("""                    runStep(app, force, "互动小游戏", TaskGroups.PLAY);
                } finally {""",
  """                    runStep(app, force, "互动小游戏", TaskGroups.PLAY);
                    // 收尾：这一轮跑完后再查一次清单，把新冒出来的「待领取」补掉
                    topUpClaim();
                } finally {""", 1),
 ("""    /** 单任务执行：只跑这一项。 */""",
  """    /**
     * 收尾补领：整轮跑完后再查一次任务清单，把「待领取」的奖励领掉。
     *
     * <p>一轮里「领取奖励」跑在中途，之后浏览／小游戏上报进度、外部 App 任务在别处完成，
     * 都可能让新的奖励变成「待领取」，所以收尾必须再查一次，不能只靠中途那一次。
     * 这一步只读清单 + 领奖，不做任何任务动作，请求量跟一次状态同步差不多。</p>
     */
    private static void topUpClaim() {
        long t0 = System.currentTimeMillis();
        log(LogBuffer.Cat.TASK, step("补领"));
        int n = 0;
        try {
            n = claimViaIdlefish(readState());
        } catch (Throwable t) {
            log(LogBuffer.Cat.ERR, "收尾补领异常：" + t);
        }
        if (n > 0) {
            log(LogBuffer.Cat.COIN, "收尾补领：领到 " + n + " 项任务奖励");
        }
        sStat.mark(true, "补领：领到 " + n + " 项（耗时 " + took(t0) + "）");
    }

    /** 单任务执行：只跑这一项。 */""", 1),
])
