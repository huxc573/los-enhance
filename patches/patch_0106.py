# -*- coding: utf-8 -*-
import re
base = 'app/src/main/java/io/github/huxc573/fishcoinhelper/'


def patch(path, pairs):
    s = open(path, encoding='utf-8').read()
    for old, new, cnt in pairs:
        got = s.count(old)
        assert got == cnt, (path, got, old[:90])
        s = s.replace(old, new, cnt)
    open(path, 'w', encoding='utf-8').write(s)
    print('patched', path, len(s))


T = base + 'TaskRunner.java'
s = open(T, encoding='utf-8').read()

# 1) 去掉收尾读明细那一步
old_line = "        st.gain = Math.max(0, Math.max(roundGain(st.t0), roundGainFromDetails(st.t0)));"
assert s.count(old_line) == 1
s = s.replace(old_line,
              "        // 本轮到账 = 本轮做掉的每一项的奖励之和（见 RunStat.addGain）；"
              "不再为了统计额外拉一次明细接口。", 1)

pat = re.compile(r"\n    /\*\*\n     \* 本轮实际到账\(闲鱼明细口径\).*?\n    \}\n", re.S)
m = pat.search(s)
assert m, 'roundGainFromDetails not found'
s = s[:m.start()] + '\n' + s[m.end():]

# 2) RunStat 累加收益
old = """        /** 只记「碰过」：失败或被拒的任务也要出现在分母里。 */"""
assert s.count(old) == 1
s = s.replace(old, """        /** 累加本轮实际到手的奖励。 */
        void addGain(long v) {
            if (v > 0) {
                gain += v;
            }
        }

        /** 只记「碰过」：失败或被拒的任务也要出现在分母里。 */""", 1)

old = """        /** 本轮实际到账，收尾时算好(-1 = 还没算)。 */
        long gain = -1;"""
assert s.count(old) == 1
s = s.replace(old, """        /** 本轮实际到账：做掉一项就把它的奖励加进来（做任务时接口已经把结果给了，不用再查一次）。 */
        long gain;""", 1)

# 3) 签到到账
old = """            sStat.task("sign");
            sStat.mark(true, "每日签到：成功\""""
assert s.count(old) == 1
s = s.replace(old, """            sStat.task("sign");
            sStat.addGain(parseAmount(amount));
            sStat.mark(true, "每日签到：成功\"""", 1)

# 4) 上报成功 / 端内领取到账
old = """            if (reached) {
                okCount++;
                sStat.task(t.deliveryId);"""
assert s.count(old) == 1
s = s.replace(old, """            if (reached) {
                okCount++;
                sStat.task(t.deliveryId);
                sStat.addGain(t.rewardValue());""", 1)

old = """                ok++;
                sStat.task(t.deliveryId);
                log(LogBuffer.Cat.COIN, "端内领取：" + t.title + "(" + t.rewardText() + ")");"""
assert s.count(old) == 1
s = s.replace(old, """                ok++;
                sStat.task(t.deliveryId);
                sStat.addGain(t.rewardValue());
                log(LogBuffer.Cat.COIN, "端内领取：" + t.title + "(" + t.rewardText() + ")");""", 1)

# 5) 直连领奖的收益钩子
old = """    /** 直连领奖里「碰过但没领到」的项也要记：摘要的分母。 */"""
assert s.count(old) == 1
s = s.replace(old, """    /** 直连领奖到手的奖励也累加进本轮到账。 */
    static void noteItemGain(long v) {
        if (!sRoundBusy.get() || v <= 0) {
            return;
        }
        RunStat st = sStat;
        if (st != null) {
            st.addGain(v);
        }
    }

    /** 直连领奖里「碰过但没领到」的项也要记：摘要的分母。 */""", 1)

# 6) 工具方法
old = """    private static long parseTime(String t) {"""
assert s.count(old) == 1
s = s.replace(old, """    /** 签到返回里的 amount（可能是 "80" 或 "80.0"）；拿不到算 0。 */
    private static long parseAmount(String s) {
        if (s == null || s.trim().isEmpty()) {
            return 0;
        }
        try {
            return (long) Double.parseDouble(s.trim());
        } catch (Throwable t) {
            return 0;
        }
    }

    /** 跳到闲鱼：外部 App / 交易类这些要用户自己做的项用。 */
    public static boolean openIdlefish(Context ctx) {
        if (ctx == null) {
            return false;
        }
        try {
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(IdlefishWake.PKG);
            if (i == null) {
                log(LogBuffer.Cat.ERR, "没找到闲鱼：跳转失败");
                return false;
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            log(LogBuffer.Cat.TASK, "已跳到闲鱼：这一类要你自己在闲鱼/对方 App 里做完，插件只上报进度");
            return true;
        } catch (Throwable t) {
            log(LogBuffer.Cat.ERR, "跳闲鱼失败：" + t);
            return false;
        }
    }

    /** 本机账本最早那天的日期（YY-MM-DD）；没有记录返回空串。 */
    public static String bookFromText() {
        try {
            JSONArray book = CacheStore.earnBook();
            long min = Long.MAX_VALUE;
            for (int i = 0; i < book.length(); i++) {
                JSONObject o = book.optJSONObject(i);
                long ts = o == null ? 0 : o.optLong("ts", 0);
                if (ts > 0 && ts < min) {
                    min = ts;
                }
            }
            return min == Long.MAX_VALUE ? "" : OUT_FMT.format(new Date(min));
        } catch (Throwable t) {
            return "";
        }
    }

    private static long parseTime(String t) {""", 1)

# 7) 顺手清掉注释里早先误留的反斜杠
s = s.replace("(成功 \\/ 尝试)", "(成功/尝试)").replace("success \\/ fail", "success / fail")
open(T, 'w', encoding='utf-8').write(s)
print('patched', T, len(s))

# 直连领奖：到手的奖励也累加
patch(base + 'DirectTasks.java', [
 ("""            if (isSuccess(r)) {
                ok++;
                TaskRunner.noteItemDone(t.optString("deliveryId", ""));""",
  """            if (isSuccess(r)) {
                ok++;
                TaskRunner.noteItemDone(t.optString("deliveryId", ""));
                TaskRunner.noteItemGain(rewardOf(t));""", 1),
 ("""                if (isSuccess(r2)) {
                    ok++;
                    TaskRunner.noteItemDone(t.optString("deliveryId", ""));""",
  """                if (isSuccess(r2)) {
                    ok++;
                    TaskRunner.noteItemDone(t.optString("deliveryId", ""));
                    TaskRunner.noteItemGain(rewardOf(t));""", 1),
])

# 不代做的类：给个「去闲鱼」按钮
patch(base + 'TasksFragment.java', [
 ("""            } else {
                run.setVisibility(View.GONE);
            }""",
  """            } else {
                // 外部 App / 交易类不代做：给个跳转，用户自己去做，插件只上报进度
                run.setText(R.string.group_run_in_app);
                run.setOnClickListener(v -> {
                    if (!TaskRunner.openIdlefish(requireContext())) {
                        android.widget.Toast.makeText(requireContext(),
                                R.string.group_run_in_app_fail,
                                android.widget.Toast.LENGTH_SHORT).show();
                    }
                });
            }""", 1),
])

# 收益口径说明带上记账起始日
patch(base + 'HomeFragment.java', [
 ("""        HintBubble.bind(view.findViewById(R.id.tv_stats_title), R.string.stats_note);""",
  """        String bookFrom = TaskRunner.bookFromText();
        HintBubble.bind(view.findViewById(R.id.tv_stats_title),
                bookFrom.isEmpty() ? getString(R.string.stats_note)
                        : getString(R.string.stats_note_fmt, bookFrom));""", 1),
])

patch('app/src/main/res/values/strings.xml', [
 ('    <string name="group_num_ran">今日已执行</string>',
  '    <string name="group_num_ran">今日已执行</string>\n'
  '    <string name="group_run_in_app">去闲鱼做</string>\n'
  '    <string name="group_run_in_app_fail">没找到闲鱼</string>', 1),
 ('    <string name="stats_note">收益＝实际到账（本机账本：同一天的余额差与闲鱼明细只算一次）；任务＝本机执行的任务条目，成功/尝试，按天累加。</string>',
  '    <string name="stats_note">收益＝实际到账（本机账本：同一天的余额差与闲鱼明细只算一次）；任务＝本机执行的任务条目，成功/尝试，按天累加。</string>\n'
  '    <string name="stats_note_fmt">收益＝实际到账；本机账本从 %1$s 起记账（更早的不在本机记录里，本月/今年的累计同理）。任务＝本机执行的任务条目，成功/尝试，按天累加。</string>', 1),
])
