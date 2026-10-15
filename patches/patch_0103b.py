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


# ---------------- CacheStore：按天任务数 ----------------
patch(base + 'CacheStore.java', [
 ("""    /** 按 key 去重记一笔（历史回填用）；已经有同 key 的返回 false。 */""",
  """    /** 按天累加的任务数（{成功, 尝试}）：主页「任务」列的来源。 */
    private static final JSONObject DAY_TASKS = new JSONObject();
    private static boolean dayTasksLoaded;
    /** 只留最近这些天的任务数。 */
    private static final int DAY_TASKS_KEEP = 60;

    /** 记一轮做掉的任务数；同一天累加（手动 + 自动都算）。 */
    public static void addDayTasks(String day, int done, int tried) {
        if (day == null || day.isEmpty()) {
            return;
        }
        ensureDayTasksLoaded();
        synchronized (LOCK) {
            JSONArray old = DAY_TASKS.optJSONArray(day);
            int d = (old == null ? 0 : old.optInt(0, 0)) + Math.max(0, done);
            int t = (old == null ? 0 : old.optInt(1, 0)) + Math.max(0, tried);
            JSONArray arr = new JSONArray();
            arr.put(d);
            arr.put(t);
            try {
                DAY_TASKS.put(day, arr);
            } catch (Throwable ignored) {
            }
            trimDayTasks();
        }
    }

    /** 某天的任务数：{成功, 尝试}；没有记录返回 {0, 0}。 */
    public static int[] dayTasks(String day) {
        ensureDayTasksLoaded();
        JSONArray arr;
        synchronized (LOCK) {
            arr = day == null ? null : DAY_TASKS.optJSONArray(day);
        }
        return new int[]{arr == null ? 0 : arr.optInt(0, 0), arr == null ? 0 : arr.optInt(1, 0)};
    }

    /** [fromDay, ∞) 的任务数合计（「本周 / 本月 / 今年」用）。 */
    public static int[] dayTasksSince(String fromDay) {
        ensureDayTasksLoaded();
        int d = 0;
        int t = 0;
        synchronized (LOCK) {
            java.util.Iterator<String> it = DAY_TASKS.keys();
            while (it.hasNext()) {
                String k = it.next();
                if (fromDay != null && k.compareTo(fromDay) < 0) {
                    continue;
                }
                JSONArray arr = DAY_TASKS.optJSONArray(k);
                if (arr != null) {
                    d += arr.optInt(0, 0);
                    t += arr.optInt(1, 0);
                }
            }
        }
        return new int[]{d, t};
    }

    /** 太老的天数清掉，别让缓存无限长。 */
    private static void trimDayTasks() {
        java.util.List<String> keys = new java.util.ArrayList<>();
        java.util.Iterator<String> it = DAY_TASKS.keys();
        while (it.hasNext()) {
            keys.add(it.next());
        }
        if (keys.size() <= DAY_TASKS_KEEP) {
            return;
        }
        java.util.Collections.sort(keys);
        for (int i = 0; i < keys.size() - DAY_TASKS_KEEP; i++) {
            DAY_TASKS.remove(keys.get(i));
        }
    }

    private static void ensureDayTasksLoaded() {
        if (dayTasksLoaded) {
            return;
        }
        dayTasksLoaded = true;
        try {
            JSONObject o = load();
            JSONObject d = o == null ? null : o.optJSONObject("dayTasks");
            if (d == null) {
                return;
            }
            synchronized (LOCK) {
                java.util.Iterator<String> it = d.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    JSONArray arr = d.optJSONArray(k);
                    if (arr != null) {
                        DAY_TASKS.put(k, arr);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 按 key 去重记一笔（历史回填用）；已经有同 key 的返回 false。 */""", 1),
 # 存进缓存
 ("""                o.put("lastRound", TaskRunner.lastSummary());""",
  """                o.put("lastRound", TaskRunner.lastSummary());
                ensureDayTasksLoaded();
                o.put("dayTasks", DAY_TASKS);""", 1),
 # Range 带上任务数
 ("""            o.put("gain", r.gain);
            o.put("cnt", r.cnt);""",
  """            o.put("gain", r.gain);
            o.put("cnt", r.cnt);
            o.put("taskDone", r.taskDone);
            o.put("taskTried", r.taskTried);""", 1),
])

# ---------------- DirectTasks：碰过的项也记 ----------------
patch(base + 'DirectTasks.java', [
 ("""            JSONObject r = call(API_BENEFIT, "1.0", d, cookie);""",
  """            TaskRunner.noteItemTried(t.optString("deliveryId", ""));
            JSONObject r = call(API_BENEFIT, "1.0", d, cookie);""", 1),
])

# ---------------- 日志字号：默认「小」 ----------------
patch(base + 'LogFragment.java', [
 ("""    /** 字号偏好（默认「中」）。 */""",
  """    /** 字号偏好（默认「小」：日志能显示得越多越好）。 */""", 1),
 ("""                .getString(KEY_LOG_FONT, "middle");""",
  """                .getString(KEY_LOG_FONT, "small");""", 1),
])

# ---------------- 日志行默认字号跟着「小」 ----------------
patch('app/src/main/res/layout/item_log_line.xml', [
 ('android:textSize="11sp"', 'android:textSize="10sp"', 3),
])

# ---------------- 主页统计列：笔数 → 任务 ----------------
patch('app/src/main/res/values/strings.xml', [
 ('<string name="stats_col_count">笔数</string>',
  '<string name="stats_col_count">任务</string>', 1),
 ('<string name="stats_note">收益＝实际到账（本机账本：同一天的余额差与闲鱼明细只算一次）；笔数＝到账条数，不是任务数。</string>',
  '<string name="stats_note">收益＝实际到账（本机账本：同一天的余额差与闲鱼明细只算一次）；任务＝本机执行的任务条目，成功/尝试，按天累加。</string>', 1),
])

# ---------------- 日志文案：中文括号 → 英文括号 ----------------
for f in (base + 'TaskRunner.java', base + 'DirectTasks.java'):
    s = open(f, encoding='utf-8').read()
    n1 = s.count('（')
    n2 = s.count('）')
    s = s.replace('（', '(').replace('）', ')')
    open(f, 'w', encoding='utf-8').write(s)
    print('parens', f, n1, n2)
