# -*- coding: utf-8 -*-
base = 'app/src/main/java/io/github/huxc573/fishcoinhelper/'


def patch(path, pairs):
    s = open(path, encoding='utf-8').read()
    for old, new, cnt in pairs:
        got = s.count(old)
        assert got == cnt, (path, got, old[:80])
        s = s.replace(old, new, cnt)
    open(path, 'w', encoding='utf-8').write(s)
    print('patched', path, len(s))


patch(base + 'ScheduleStore.java', [
 (""" * <p>用 AlarmManager 的精确闹钟（系统不允许精确闹钟时退回不精确但同样能唤醒设备的模式），
 * 每天在同一时刻触发一次；触发后由 {@link ScheduleReceiver} 拉起前台服务执行一轮任务，
 * 并在执行结束时安排第二天的闹钟。</p>""",
  """ * <p>用 AlarmManager 的精确闹钟（系统不允许精确闹钟时退回不精确但同样能唤醒设备的模式），
 * 每天按用户设定的次数触发（默认 1 次）：时间以「执行时间」为起点，把 24 小时均分成 N 段，
 * 第 i 次 = 起点 + i × 间隔。触发后由 {@link ScheduleReceiver} 拉起前台服务执行一轮任务，
 * 并在执行结束时把下一次闹钟排好。</p>""", 1),
 ('    static final String KEY_JITTER = "sched_jitter_min";',
  '    static final String KEY_JITTER = "sched_jitter_min";\n'
  '    static final String KEY_TIMES = "sched_times";', 1),
 ("""    /** 默认随机偏移上限：0~30 分钟里随机，真人不会准点执行。 */""",
  """    /** 默认每天执行次数：1 次。 */
    public static final int DEFAULT_TIMES = 1;
    /** 每天最多几次：再多就该考虑是不是在刷请求了。 */
    private static final int MAX_TIMES = 6;

    /** 默认随机偏移上限：0~30 分钟里随机，真人不会准点执行。 */""", 1),
 ("""    /** 随机偏移上限（分钟）：0 表示准点执行。 */""",
  """    /** 每天执行几次（1~6，默认 1）。 */
    public static int times(Context ctx) {
        int v = prefs(ctx).getInt(KEY_TIMES, DEFAULT_TIMES);
        if (v < 1) {
            return 1;
        }
        return v > MAX_TIMES ? MAX_TIMES : v;
    }

    /** 保存每天执行次数；改完要重排闹钟（见 {@link #reschedule}）。 */
    public static void saveTimes(Context ctx, int n) {
        int v = n < 1 ? 1 : (n > MAX_TIMES ? MAX_TIMES : n);
        prefs(ctx).edit().putInt(KEY_TIMES, v).apply();
    }

    /** 两次之间的间隔（毫秒）：24 小时均分成 N 段。 */
    private static long slotGap(Context ctx) {
        return Math.round(24.0 * 3600 * 1000 / times(ctx));
    }

    /** 今天的第一次执行时刻（只带小时分钟）。 */
    private static long dayBase(Context ctx) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, hour(ctx));
        c.set(Calendar.MINUTE, minute(ctx));
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** 「08:00 / 20:00」这样的时刻表，给界面显示用（不含随机偏移）。 */
    public static String describeTimes(Context ctx) {
        int n = times(ctx);
        long gap = slotGap(ctx);
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.getDefault());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                sb.append(" / ");
            }
            sb.append(f.format(new Date(dayBase(ctx) + gap * i)));
        }
        return sb.toString();
    }

    /** 某个触发时刻所属那一天的随机偏移；同一天的所有次数用同一个偏移，间隔不变。 */
    private static long jitterAt(Context ctx, long at) {
        int j = jitterMinutes(ctx);
        if (j <= 0) {
            return 0;
        }
        String dayKey = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(at));
        return jitterFor(ctx, dayKey, j);
    }

    /** 随机偏移上限（分钟）：0 表示准点执行。 */""", 1),
 ("""    /** 距离下一次触发还有多少毫秒（没启用时返回 -1）；已含当天抽好的随机偏移。 */
    public static long nextMillis(Context ctx) {
        if (!enabled(ctx)) {
            return -1;
        }
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, hour(ctx));
        c.set(Calendar.MINUTE, minute(ctx));
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= System.currentTimeMillis()) {
            c.add(Calendar.DAY_OF_YEAR, 1);
        }
        long base = c.getTimeInMillis();
        int jitter = jitterMinutes(ctx);
        if (jitter <= 0) {
            return base;
        }
        String dayKey = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(base));
        return base + jitterFor(ctx, dayKey, jitter);
    }""",
  """    /** 距离下一次触发还有多少毫秒（没启用时返回 -1）；已含当天抽好的随机偏移。 */
    public static long nextMillis(Context ctx) {
        if (!enabled(ctx)) {
            return -1;
        }
        int n = times(ctx);
        long gap = slotGap(ctx);
        long base0 = dayBase(ctx);
        long now = System.currentTimeMillis();
        // 今天剩下的次数，再不然就是明天第一次
        for (int day = 0; day < 2; day++) {
            long base = base0 + day * 24L * 3600 * 1000;
            for (int i = 0; i < n; i++) {
                long at = base + gap * i;
                if (at > now) {
                    return at + jitterAt(ctx, at);
                }
            }
        }
        return base0 + 48L * 3600 * 1000;
    }""", 1),
])

patch(base + 'ScheduleFragment.java', [
 (""" * 定时执行：每天在设定时间后的随机偏移内自动跑一轮（状态同步 → 签到 → 领取奖励 → 站内浏览 → 互动小游戏）。""",
  """ * 定时执行：每天按设定的次数、在设定时间后的随机偏移内自动跑一轮
 * （状态同步 → 签到 → 领取奖励 → 站内浏览 → 互动小游戏 → 补领）。""", 1),
 ("    private TextView timeView;",
  "    private TextView timeView;\n"
  "    private TextView timesView;\n"
  "    private TextView timesListView;", 1),
 ("        jitterInput = view.findViewById(R.id.et_schedule_jitter);",
  "        jitterInput = view.findViewById(R.id.et_schedule_jitter);\n"
  "        timesView = view.findViewById(R.id.tv_schedule_times);\n"
  "        timesListView = view.findViewById(R.id.tv_schedule_times_list);", 1),
 ("        view.findViewById(R.id.row_schedule_time).setOnClickListener(v -> pickTime());",
  """        view.findViewById(R.id.row_schedule_time).setOnClickListener(v -> pickTime());

        // 每天跑几次由用户自己加减：1~6 次，按「执行时间」把一天均分
        view.findViewById(R.id.btn_times_minus).setOnClickListener(v -> changeTimes(-1));
        view.findViewById(R.id.btn_times_plus).setOnClickListener(v -> changeTimes(1));
        HintBubble.bind(view.findViewById(R.id.tv_schedule_times_list), R.string.schedule_times_hint);""", 1),
 ("""    /** 保存随机偏移上限：填 0 就是准点执行。 */""",
  """    /** 加减每天执行次数：改完立刻重排闹钟，界面上的时刻表同步刷新。 */
    private void changeTimes(int delta) {
        ScheduleStore.saveTimes(requireContext(), ScheduleStore.times(requireContext()) + delta);
        int n = ScheduleStore.times(requireContext());
        ScheduleStore.reschedule(requireContext());
        render();
        Toast.makeText(requireContext(), getString(R.string.schedule_times_saved, n),
                Toast.LENGTH_SHORT).show();
    }

    /** 保存随机偏移上限：填 0 就是准点执行。 */""", 1),
 ("""        if (!ScheduleStore.enabled(requireContext())) {""",
  """        if (timesView != null) {
            timesView.setText(String.valueOf(ScheduleStore.times(requireContext())));
        }
        if (timesListView != null) {
            timesListView.setText(getString(R.string.schedule_times_list,
                    ScheduleStore.times(requireContext()),
                    ScheduleStore.describeTimes(requireContext())));
        }

        if (!ScheduleStore.enabled(requireContext())) {""", 1),
])
