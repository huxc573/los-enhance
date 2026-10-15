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
 ("import java.util.HashMap;\nimport java.util.List;",
  "import java.util.HashMap;\nimport java.util.HashSet;\nimport java.util.List;", 1),
 ("import java.util.Map;\nimport java.util.Locale;",
  "import java.util.Map;\nimport java.util.Locale;\nimport java.util.Set;", 1),
 ("""        int ok;
        int fail;
        final List<String> items = new ArrayList<>();
""",
  """        int ok;
        int fail;
        /** 本轮实际做掉的任务条目：按 deliveryId 去重，「上报 + 领奖」不会把同一项算两次。 */
        final Set<String> done = new HashSet<>();
        final List<String> items = new ArrayList<>();

        /** 记一项真正执行过的任务（签到用固定 id「sign」）。 */
        void task(String id) {
            if (id != null && !id.isEmpty()) {
                done.add(id);
            }
        }
""", 1),
 ("    private static volatile RunStat sStat = new RunStat();",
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

    private static volatile RunStat sStat = new RunStat();""", 1),
 ("""     * <p>只留四个数：模式、成功 / 尝试、本轮实际到账、耗时。例：{@code 手动执行：4/4，+2278，共117.7秒}。</p>
     */
    public static String lastSummary() {
        RunStat st = sStat;
        if (st == null || st.items.isEmpty()) {
            return "还没有执行记录";
        }
        int tried = st.ok + st.fail;
        return (st.manual ? "手动执行" : "自动执行") + "：" + st.ok + "/" + tried
                + "，+" + Math.max(0, roundGain(st.t0)) + "，共" + secText(st.t0);""",
  """     * <p>只留：模式、本轮实际执行的任务数、本轮实际到账、耗时。
     * 「实际执行数」按任务 id 去重，同一项在「上报进度」和「领取奖励」两步里只算一次；
     * 例：{@code 自动执行：16 项，+2278，共117.7秒}。</p>
     */
    public static String lastSummary() {
        RunStat st = sStat;
        if (st == null || st.items.isEmpty()) {
            return "还没有执行记录";
        }
        return (st.manual ? "手动执行" : "自动执行") + "：" + st.done.size() + " 项"
                + "，+" + Math.max(0, roundGain(st.t0)) + "，共" + secText(st.t0);""", 1),
 ("""                    + (amount == null ? "" : "，本次 " + amount + " 闲鱼币"));""",
  """                    + (amount == null ? "" : "，本次 " + amount + " 闲鱼币"));
            sStat.task("sign");""", 1),
 ("""            if (reached) {
                okCount++;""",
  """            if (reached) {
                okCount++;
                sStat.task(t.deliveryId);""", 1),
 ("""            if (body != null && body.contains("SUCCESS::")) {
                ok++;
                log(LogBuffer.Cat.COIN, "端内领取：" + t.title + "（" + t.rewardText() + "）");""",
  """            if (body != null && body.contains("SUCCESS::")) {
                ok++;
                sStat.task(t.deliveryId);
                log(LogBuffer.Cat.COIN, "端内领取：" + t.title + "（" + t.rewardText() + "）");""", 1),
 ('            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);',
  '            new SimpleDateFormat("yy-MM-dd HH:mm:ss", Locale.US);', 1),
])

patch(base + 'DirectTasks.java', [
 ("""            if (isSuccess(r)) {
                ok++;
                log(LogBuffer.Cat.COIN, "已领取：" + title + "（+" + rewardOf(t) + "）");""",
  """            if (isSuccess(r)) {
                ok++;
                TaskRunner.noteItemDone(t.optString("deliveryId", ""));
                log(LogBuffer.Cat.COIN, "已领取：" + title + "（+" + rewardOf(t) + "）");""", 1),
 ("""                if (isSuccess(r2)) {
                    ok++;
                    log(LogBuffer.Cat.COIN, "已领取（通用入口）：" + title);""",
  """                if (isSuccess(r2)) {
                    ok++;
                    TaskRunner.noteItemDone(t.optString("deliveryId", ""));
                    log(LogBuffer.Cat.COIN, "已领取（通用入口）：" + title);""", 1),
])

patch(base + 'ScheduleStore.java', [
 ('new SimpleDateFormat("M月d日 HH:mm", Locale.getDefault())',
  'new SimpleDateFormat("yy-MM-dd HH:mm", Locale.getDefault())', 2),
])

patch(base + 'CacheStore.java', [
 ('                o.put("savedAtText", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())',
  '                o.put("savedAtText", new SimpleDateFormat("yy-MM-dd HH:mm:ss", Locale.getDefault())', 1),
])

patch('app/src/main/res/values/strings.xml', [
 ('<string name="keep_notify_text">闲鱼币助手常驻中</string>',
  '<string name="keep_notify_text">常驻中，保持后台存活</string>', 1),
 ('<string name="keep_notify_text_next">闲鱼币助手常驻中 · 下次执行 %1$s</string>',
  '<string name="keep_notify_text_next">下次执行 %1$s</string>', 1),
])

v = open('VERSION', encoding='utf-8').read()
v = v.replace('VERSION_CODE=30', 'VERSION_CODE=31').replace('VERSION_NAME=0.10.1', 'VERSION_NAME=0.10.2')
open('VERSION', 'w', encoding='utf-8').write(v)
print(v)
