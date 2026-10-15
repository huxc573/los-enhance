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


old_times_api = """    /** 每天执行几次（1~6，默认 1）。 */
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
"""

new_slots_api = """    /** 每天的执行时间表，用户可以自己加、自己改、自己删。 */
    public static List<String> slots(Context ctx) {
        List<String> out = parseSlots(prefs(ctx).getString(KEY_SLOTS, ""));
        if (out.isEmpty()) {
            // 没配过就沿用老设置里的「执行时间」，升级后定时不会丢
            out.add(hhmm(hour(ctx), minute(ctx)));
        }
        return out;
    }

    /** 存时刻表（自动去重、按时间排序，最多 {@link #MAX_SLOTS} 档、至少 1 档）。 */
    public static void saveSlots(Context ctx, List<String> list) {
        List<String> fixed = normalize(list);
        prefs(ctx).edit().putString(KEY_SLOTS, join(fixed)).apply();
    }

    /** 加一档（默认在上一次之后 2 小时），返回新的时刻表。 */
    public static List<String> addSlot(Context ctx) {
        List<String> list = slots(ctx);
        if (list.size() >= MAX_SLOTS) {
            return list;
        }
        String last = list.get(list.size() - 1);
        int h = (minutesOf(last) / 60 + 2) % 24;
        int m = minutesOf(last) % 60;
        list.add(hhmm(h, m));
        saveSlots(ctx, list);
        return slots(ctx);
    }

    /** 删掉第 index 档；只剩一档时不动（定时至少要有一次）。 */
    public static List<String> removeSlot(Context ctx, int index) {
        List<String> list = slots(ctx);
        if (list.size() <= 1 || index < 0 || index >= list.size()) {
            return list;
        }
        list.remove(index);
        saveSlots(ctx, list);
        return slots(ctx);
    }

    /** 改第 index 档的时间。 */
    public static List<String> setSlot(Context ctx, int index, int h, int m) {
        List<String> list = slots(ctx);
        if (index >= 0 && index < list.size()) {
            list.set(index, hhmm(h, m));
            saveSlots(ctx, list);
        }
        return slots(ctx);
    }

    /** 「08:00 / 20:00」这样的时刻表，给界面显示用（不含随机偏移）。 */
    public static String describeTimes(Context ctx) {
        StringBuilder sb = new StringBuilder();
        for (String t : slots(ctx)) {
            if (sb.length() > 0) {
                sb.append(" / ");
            }
            sb.append(t);
        }
        return sb.toString();
    }

    private static String hhmm(int h, int m) {
        return String.format(Locale.US, "%02d:%02d", h < 0 ? 0 : h % 24, m < 0 ? 0 : m % 60);
    }

    /** 「HH:mm」→ 当天第几分钟。 */
    private static int minutesOf(String t) {
        try {
            return Integer.parseInt(t.substring(0, 2)) * 60 + Integer.parseInt(t.substring(3, 5));
        } catch (Throwable e) {
            return 0;
        }
    }

    private static List<String> parseSlots(String raw) {
        List<String> out = new java.util.ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        for (String p : raw.split(",")) {
            String v = p.trim();
            if (v.length() == 5 && v.charAt(2) == ':') {
                out.add(v);
            }
        }
        return normalize(out);
    }

    private static String join(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String t : list) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(t);
        }
        return sb.toString();
    }

    /** 去重 + 排序 + 限量，保证 nextMillis 里「第一个大于现在」就是最早那一档。 */
    private static List<String> normalize(List<String> list) {
        List<Integer> mins = new java.util.ArrayList<>();
        if (list != null) {
            for (String t : list) {
                if (t != null && t.length() == 5 && t.charAt(2) == ':') {
                    int v = minutesOf(t);
                    if (!mins.contains(v)) {
                        mins.add(v);
                    }
                }
            }
        }
        if (mins.isEmpty()) {
            mins.add(DEFAULT_HOUR * 60 + DEFAULT_MINUTE);
        }
        Collections.sort(mins);
        List<String> out = new java.util.ArrayList<>();
        for (int i = 0; i < mins.size() && i < MAX_SLOTS; i++) {
            out.add(hhmm(mins.get(i) / 60, mins.get(i) % 60));
        }
        return out;
    }
"""

old_next = """    /** 距离下一次触发还有多少毫秒（没启用时返回 -1）；已含当天抽好的随机偏移。 */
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
    }"""

new_next = """    /** 今天的 0 点（毫秒）。 */
    private static long todayStart() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** 距离下一次触发还有多少毫秒（没启用时返回 -1）；已含当天抽好的随机偏移。 */
    public static long nextMillis(Context ctx) {
        if (!enabled(ctx)) {
            return -1;
        }
        long t0 = todayStart();
        long now = System.currentTimeMillis();
        for (int day = 0; day < 2; day++) {
            for (String t : slots(ctx)) {
                long at = t0 + day * 24L * 3600 * 1000 + minutesOf(t) * 60000L;
                if (at > now) {
                    return at + jitterAt(ctx, at);
                }
            }
        }
        return t0 + 48L * 3600 * 1000;
    }"""

patch(base + 'ScheduleStore.java', [
 (""" * <p>用 AlarmManager 的精确闹钟（系统不允许精确闹钟时退回不精确但同样能唤醒设备的模式），
 * 每天按用户设定的次数触发（默认 1 次）：时间以「执行时间」为起点，把 24 小时均分成 N 段，
 * 第 i 次 = 起点 + i × 间隔。触发后由 {@link ScheduleReceiver} 拉起前台服务执行一轮任务，
 * 并在执行结束时把下一次闹钟排好。</p>""",
  """ * <p>用 AlarmManager 的精确闹钟（系统不允许精确闹钟时退回不精确但同样能唤醒设备的模式），
 * 按用户自己加的时间表（{@code sched_slots}，如 {@code 08:00,20:00}）每天触发若干次。
 * 触发后由 {@link ScheduleReceiver} 拉起前台服务执行一轮任务，并在执行结束时把下一次闹钟排好。</p>""", 1),
 ('    static final String KEY_SLOTS = "sched_slots";',
  '    static final String KEY_SLOTS = "sched_slots";', 0),
 ('    static final String KEY_TIMES = "sched_times";',
  '    static final String KEY_SLOTS = "sched_slots";', 1),
 ("""    /** 默认每天执行次数：1 次。 */
    public static final int DEFAULT_TIMES = 1;
    /** 每天最多几次：再多就该考虑是不是在刷请求了。 */
    private static final int MAX_TIMES = 6;""",
  """    /** 每天最多几档时间：再多就该考虑是不是在刷请求了。 */
    private static final int MAX_SLOTS = 8;""", 1),
 (old_times_api, new_slots_api, 1),
 (old_next, new_next, 1),
 ("import java.util.Calendar;",
  "import java.util.Calendar;\nimport java.util.Collections;\nimport java.util.List;", 1),
 ("    public static int[] dayTasksSince(String fromDay) {", "    public static int[] dayTasksSince(String fromDay) {", 0),
])
