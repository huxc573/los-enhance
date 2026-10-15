# -*- coding: utf-8 -*-
import io, sys

base = "/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/java/io/github/huxc573/fishcoinhelper/"

def patch(name, edits):
    path = base + name
    text = io.open(path, encoding="utf-8").read()
    orig = len(text)
    for old, new, label in edits:
        n = text.count(old)
        if n != 1:
            print("FAIL[%s/%s]: matches=%d" % (name, label, n))
            sys.exit(1)
        text = text.replace(old, new, 1)
        print("ok[%s/%s]" % (name, label))
    io.open(path, "w", encoding="utf-8").write(text)
    print("  %s: %d -> %d chars" % (name, orig, len(text)))

# ---------------------------------------------------------------- LogBuffer
patch("LogBuffer.java", [
    ("""import java.text.SimpleDateFormat;
import java.util.ArrayDeque;""",
     """import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Calendar;""",
     "import"),

    ("""    /** 正常日志落盘目标（任务／领取／网络／错误），由界面启动时指定。 */
    private static File sFile;""",
     """    /** 正常日志落盘目标（任务／领取／网络／错误），由界面启动时指定。 */
    private static File sFile;

    /**
     * 非调试日志在文件里保留的天数（设置页可改，默认 3 天）。
     *
     * <p>以前文件只按「最近 400 行」滚动，任务密集时几次执行就把前几天的记录挤没了，
     * 看起来就像「每次启动都清空」。现在改成按天保留：只要没超过保留天数，重启也不会丢。</p>
     */
    private static volatile int sKeepDays = 3;
    private static final int MAX_KEEP_DAYS = 365;""",
     "keepdays-field"),

    ("""    /** 清空日志文件（设置页的「清空日志缓存」用）。 */""",
     """    /** 设置日志保留天数（1~365，设置页可改）。 */
    public static void setKeepDays(int days) {
        sKeepDays = days < 1 ? 1 : (days > MAX_KEEP_DAYS ? MAX_KEEP_DAYS : days);
    }

    public static int keepDays() {
        return sKeepDays;
    }

    /** 清空日志文件（设置页的「清空日志缓存」用）。 */""",
     "setkeepdays"),

    ("""    /**
     * 正常日志文件最多保留最近多少行。文件用滑动窗口维护：
     * 只留最近 {@link #FILE_WINDOW_LINES} 行，永远不会无限增长，也不需要「超限截断」。
     */
    private static final int FILE_WINDOW_LINES = 400;""",
     """    /**
     * 文件里的硬上限行数（兜底）：正常情况下按 {@link #sKeepDays} 天保留，
     * 只有异常刷屏（一天上万行）时才会先撞到这个上限。
     */
    private static final int FILE_MAX_LINES = 6000;""",
     "window-const"),

    ("""        String line = time(System.currentTimeMillis()) + " [" + label(cat) + "] " + msg;
        try {
            synchronized (sLines) {
                sLines.addLast(line);
                boolean dropped = false;
                while (sLines.size() > FILE_WINDOW_LINES) {
                    sLines.removeFirst();
                    dropped = true;
                }""",
     """        String line = fileStamp() + " [" + label(cat) + "] " + msg;
        try {
            synchronized (sLines) {
                sLines.addLast(line);
                boolean dropped = false;
                while (sLines.size() > FILE_MAX_LINES) {
                    sLines.removeFirst();
                    dropped = true;
                }
                // 超过保留天数的旧行顺手丢掉（跨天时也生效）
                while (!sLines.isEmpty() && !freshLine(sLines.peekFirst())) {
                    sLines.removeFirst();
                    dropped = true;
                }""",
     "append-window"),

    ("""                    sLines.addLast(line);
                    while (sLines.size() > FILE_WINDOW_LINES) {
                        sLines.removeFirst();
                    }
                }
            } finally {
                r.close();
            }""",
     """                    sLines.addLast(line);
                    while (sLines.size() > FILE_MAX_LINES) {
                        sLines.removeFirst();
                    }
                }
                // 只把保留期内的行带进内存：更早的行读进来也没有意义
                while (!sLines.isEmpty() && !freshLine(sLines.peekFirst())) {
                    sLines.removeFirst();
                }
            } finally {
                r.close();
            }""",
     "loadtail"),

    ("""    public static String time(long ts) {""",
     """    /** 文件行的时间戳：带日期，才能按「保留几天」裁掉旧行。 */
    private static String fileStamp() {
        return FILE_FMT.format(new Date());
    }

    /** 保留期里最早的一天（yyyy-MM-dd）；日期串按字典序比较就是时间序。 */
    private static String keepFrom() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -(sKeepDays - 1));
        return DAY_FMT.format(c.getTime());
    }

    /** 行首的日期；老格式（只有 HH:mm:ss）返回 null，无从判断的一律保留。 */
    private static String dayOf(String line) {
        if (line == null || line.length() < 10) {
            return null;
        }
        String head = line.substring(0, 10);
        if (head.charAt(4) != '-' || head.charAt(7) != '-') {
            return null;
        }
        return head;
    }

    /** 这一行是否还在保留期内。 */
    private static boolean freshLine(String line) {
        String d = dayOf(line);
        return d == null || d.compareTo(keepFrom()) >= 0;
    }

    private static final SimpleDateFormat FILE_FMT =
            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
    private static final SimpleDateFormat DAY_FMT =
            new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    public static String time(long ts) {""",
     "freshline-helpers"),
])

# ---------------------------------------------------------------- ScheduleStore
patch("ScheduleStore.java", [
    ("""    static final String KEY_LAST_TS = "sched_last_ts";""",
     """    static final String KEY_JITTER = "sched_jitter_min";
    static final String KEY_JITTER_PREFIX = "sched_jitter_at_";
    static final String KEY_LAST_TS = "sched_last_ts";""",
     "keys"),

    ("""    public static final int DEFAULT_HOUR = 8;
    public static final int DEFAULT_MINUTE = 0;""",
     """    public static final int DEFAULT_HOUR = 8;
    public static final int DEFAULT_MINUTE = 0;
    /** 默认随机偏移上限：0~30 分钟里随机，真人不会准点执行。 */
    public static final int DEFAULT_JITTER_MIN = 30;
    private static final int MAX_JITTER_MIN = 180;""",
     "defaults"),

    ("""    public static long lastRunAt(Context ctx) {""",
     """    /** 随机偏移上限（分钟）：0 表示准点执行。 */
    public static int jitterMinutes(Context ctx) {
        int v = prefs(ctx).getInt(KEY_JITTER, DEFAULT_JITTER_MIN);
        if (v < 0) {
            return 0;
        }
        return v > MAX_JITTER_MIN ? MAX_JITTER_MIN : v;
    }

    /** 保存随机偏移上限（分钟）；改完把已经抽好的偏移清掉，下次按新范围重抽。 */
    public static void saveJitter(Context ctx, int minutes) {
        int v = minutes < 0 ? 0 : (minutes > MAX_JITTER_MIN ? MAX_JITTER_MIN : minutes);
        SharedPreferences.Editor ed = prefs(ctx).edit().putInt(KEY_JITTER, v);
        for (String key : prefs(ctx).getAll().keySet()) {
            if (key.startsWith(KEY_JITTER_PREFIX)) {
                ed.remove(key);
            }
        }
        ed.apply();
    }

    /** 某一天用的随机偏移（毫秒）：按日期记住，界面上的「下次执行」不会一直跳。 */
    private static long jitterFor(Context ctx, String dayKey, int maxMin) {
        if (maxMin <= 0) {
            return 0;
        }
        SharedPreferences sp = prefs(ctx);
        String key = KEY_JITTER_PREFIX + dayKey;
        long v = sp.getLong(key, -1);
        if (v < 0) {
            // 一天之内只抽一次：0 ~ maxMin 分钟
            v = (long) (Math.random() * (maxMin * 60000L + 1));
            sp.edit().putLong(key, v).apply();
        }
        return v;
    }

    public static long lastRunAt(Context ctx) {""",
     "jitter-api"),

    ("""    /** 距离下一次触发还有多少毫秒（没启用时返回 -1）。 */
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
        return c.getTimeInMillis();
    }""",
     """    /** 距离下一次触发还有多少毫秒（没启用时返回 -1）；已含当天抽好的随机偏移。 */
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
    }

    /** 「08:00（随机 ±30 分钟内）」这样的说明，给界面显示用。 */
    public static String describeJitter(Context ctx) {
        int j = jitterMinutes(ctx);
        return j <= 0 ? "准点执行" : "随机 +0~" + j + " 分钟";
    }""",
     "nextMillis"),
])

# ---------------------------------------------------------------- RunService / ScheduleReceiver
patch("RunService.java", [
    ("""                String msg;
                try {
                    // 定时执行不抢前台：跑完不要把界面拉到用户面前
                    TaskRunner.runAll(app, false);""",
     """                String msg;
                try {
                    // 自动执行：先把闲鱼拉起来（端内通道要有活的闲鱼进程），
                    // 再按当天台账跳过已经跑过的类，避免重复请求
                    TaskRunner.warmUpIdlefish();
                    TaskRunner.runAll(app, false, false);""",
     "runservice"),
])

patch("ScheduleReceiver.java", [
    ("""                        TaskRunner.runAll(app, false);
                        ScheduleStore.noteRun(app, "就地执行完成");""",
     """                        TaskRunner.warmUpIdlefish();
                        TaskRunner.runAll(app, false, false);
                        ScheduleStore.noteRun(app, "就地执行完成");""",
     "receiver"),
])

# ---------------------------------------------------------------- TaskRunner: warmUpIdlefish
patch("TaskRunner.java", [
    ("""    private static void sleep(long ms) {""",
     """    /** 定时执行前先把闲鱼拉起来：端内通道要求闲鱼进程活着（不在前台时请求会回 -205）。 */
    public static void warmUpIdlefish() {
        try {
            sForegroundDone = false;
            ensureIdlefishForeground();
        } catch (Throwable ignored) {
        }
    }

    private static void sleep(long ms) {""",
     "warmup"),
])
print("done")
