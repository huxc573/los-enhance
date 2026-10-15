# -*- coding: utf-8 -*-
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

patch(T, [
 # 1) 分母：本轮碰过的任务条目（含失败）
 ("""        /** 本轮实际做掉的任务条目：按 deliveryId 去重，「上报 + 领奖」不会把同一项算两次。 */
        final Set<String> done = new HashSet<>();
        final List<String> items = new ArrayList<>();

        /** 记一项真正执行过的任务（签到用固定 id「sign」）。 */
        void task(String id) {
            if (id != null && !id.isEmpty()) {
                done.add(id);
            }
        }""",
  """        /** 本轮实际做掉的任务条目：按 deliveryId 去重，「上报 + 领奖」不会把同一项算两次。 */
        final Set<String> done = new HashSet<>();
        /** 本轮碰过的任务条目（含被闲鱼拒掉的）：摘要里当分母，失败了也要看得出来。 */
        final Set<String> tried = new HashSet<>();
        final List<String> items = new ArrayList<>();

        /** 记一项真正执行过的任务（签到用固定 id「sign」）。 */
        void task(String id) {
            if (id != null && !id.isEmpty()) {
                done.add(id);
                tried.add(id);
            }
        }

        /** 只记「碰过」：失败或被拒的任务也要出现在分母里。 */
        void attempt(String id) {
            if (id != null && !id.isEmpty()) {
                tried.add(id);
            }
        }""", 1),
 # 2) 直连领奖的计数钩子
 ("""    /** 供直连领奖（{@link DirectTasks}）把「实际领到的项」记进本轮统计；不在轮次里就忽略。 */
    static void noteItemDone(String id) {
        if (!sRoundBusy.get() || id == null || id.isEmpty()) {
            return;
        }
        RunStat st = sStat;
        if (st != null) {
            st.task(id);
        }
    }""",
  """    /** 供直连领奖（{@link DirectTasks}）把「实际领到的项」记进本轮统计；不在轮次里就忽略。 */
    static void noteItemDone(String id) {
        if (!sRoundBusy.get() || id == null || id.isEmpty()) {
            return;
        }
        RunStat st = sStat;
        if (st != null) {
            st.task(id);
        }
    }

    /** 直连领奖里「碰过但没领到」的项也要记：摘要的分母。 */
    static void noteItemTried(String id) {
        if (!sRoundBusy.get() || id == null || id.isEmpty()) {
            return;
        }
        RunStat st = sStat;
        if (st != null) {
            st.attempt(id);
        }
    }""", 1),
 # 3) 摘要：成功/尝试
 ("""        long gain = st.gain >= 0 ? st.gain : roundGain(st.t0);
        return (st.manual ? "手动执行" : "自动执行") + "：" + st.done.size() + " 项"
                + "，+" + Math.max(0, gain) + "，共" + secText(st.t0);""",
  """        long gain = st.gain >= 0 ? st.gain : roundGain(st.t0);
        return (st.manual ? "手动执行" : "自动执行") + "：" + st.done.size() + "/" + st.tried.size()
                + "，+" + Math.max(0, gain) + "，共" + secText(st.t0);""", 1),
 ("""     * <p>只留：模式、本轮实际执行的任务数、本轮实际到账、耗时。
     * 「实际执行数」按任务 id 去重，同一项在「上报进度」和「领取奖励」两步里只算一次；
     * 例：{@code 自动执行：16 项，+2278，共117.7秒}。</p>""",
  """     * <p>只留：模式、成功 \/ 尝试、本轮实际到账、耗时。例：{@code 自动执行：15\/16，+2278，共117.7秒}。
     * 分子分母都按任务 id 去重，同一项在「上报进度」和「领取奖励」两步里只算一次；
     * 分母包含被闲鱼拒掉的项，所以有失败也看得出来。</p>""", 1),
 # 4) 签到：先记「碰过」
 ("""        long balBefore = readBalance(st);
        JSONObject sign = invoke(API_SIGN_IN, "1.0", data.toString(), st);""",
  """        long balBefore = readBalance(st);
        sStat.attempt("sign");
        JSONObject sign = invoke(API_SIGN_IN, "1.0", data.toString(), st);""", 1),
 # 5) 浏览/小游戏：每项先记「碰过」
 ("""                    + (t.action.isEmpty() ? "" : "，入口 " + shortUrl(t.action)));
            boolean reached = true;""",
  """                    + (t.action.isEmpty() ? "" : "，入口 " + shortUrl(t.action)));
            sStat.attempt(t.deliveryId);
            boolean reached = true;""", 1),
 # 6) 端内补领：每项先记「碰过」
 ("""            JSONObject r = invokeViaIdlefish(API_TASK_BENEFIT, "1.0", data.toString(), st);""",
  """            sStat.attempt(t.deliveryId);
            JSONObject r = invokeViaIdlefish(API_TASK_BENEFIT, "1.0", data.toString(), st);""", 1),
 # 7) 奖励文案缩短
 ("""        String rewardText() {
            if (!subTitle.isEmpty()) {
                return subTitle;
            }
            if (!desc.isEmpty()) {
                return "闲鱼币+" + desc;
            }
            return "奖励待定";
        }""",
  """        /** 日志里显示的奖励：闲鱼币 → 币、小店经验 → 经验（省地方，日志讲的是同一件事）。 */
        String rewardText() {
            if (!subTitle.isEmpty()) {
                return shortReward(subTitle);
            }
            if (!desc.isEmpty()) {
                return "币+" + desc;
            }
            return "奖励待定";
        }

        /** 把接口给的副标题精简一下；只影响显示，解析奖励数值仍用原始 subTitle\/desc。 */
        private static String shortReward(String s) {
            return s.replace("闲鱼币", "币").replace("小店经验", "经验");
        }""", 1),
 # 8) 一轮结束记当天任务数
 ("""        st.gain = Math.max(0, Math.max(roundGain(st.t0), roundGainFromDetails(st.t0)));""",
  """        st.gain = Math.max(0, Math.max(roundGain(st.t0), roundGainFromDetails(st.t0)));
        // 主页「任务」列读的就是这份按天累加的任务数（成功 \/ 尝试）
        CacheStore.addDayTasks(dayText(st.t0), st.done.size(), st.tried.size());""", 1),
 # 9) Range 带上任务数
 ("""    /** 某个时间范围内的实际收益。 */
    public static final class Range {
        /** 实际到账的闲鱼币。 */
        public long gain;
        /** 到账条数（不是任务数）。 */
        public int cnt;
    }""",
  """    /** 某个时间范围内的实际收益与任务数。 */
    public static final class Range {
        /** 实际到账的闲鱼币。 */
        public long gain;
        /** 到账条数（明细口径，留作参考）。 */
        public int cnt;
        /** 本机执行的任务数：成功项。 */
        public int taskDone;
        /** 本机执行的任务数：尝试项（含失败）。 */
        public int taskTried;
    }""", 1),
 ("""        r.cnt = (int) o.optLong("cnt", 0);
        return r;""",
  """        r.cnt = (int) o.optLong("cnt", 0);
        r.taskDone = o.optInt("taskDone", 0);
        r.taskTried = o.optInt("taskTried", 0);
        return r;""", 1),
 ("""    private static void add(Range r, DayAgg a) {
        r.gain += a.gain();
        r.cnt += a.cnt();
    }""",
  """    private static void add(Range r, DayAgg a) {
        r.gain += a.gain();
        r.cnt += a.cnt();
    }

    /** 累加任务数（成功 \/ 尝试）。 */
    private static void addTasks(Range r, int[] t) {
        if (t != null) {
            r.taskDone += t[0];
            r.taskTried += t[1];
        }
    }""", 1),
 ("""        log(LogBuffer.Cat.COIN, "本应用获取量（账本 " + book.length() + " 笔 " + days + " 天，同天两种口径取较大者）：今日 \"""",
  """        addTasks(SNAP.year, CacheStore.dayTasksSince(yearDay));
        addTasks(SNAP.month, CacheStore.dayTasksSince(monthDay));
        addTasks(SNAP.week, CacheStore.dayTasksSince(weekDay));
        addTasks(SNAP.today, CacheStore.dayTasks(todayDay));
        addTasks(SNAP.yesterday, CacheStore.dayTasks(yesterdayDay));
        addTasks(SNAP.dayBefore, CacheStore.dayTasks(dayBeforeDay));

        log(LogBuffer.Cat.COIN, "本应用获取量（账本 " + book.length() + " 笔 " + days + " 天，同天两种口径取较大者）：今日 \"""", 1),
])
