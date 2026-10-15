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


# 1) 关于页：两份清单改成读实际分类
patch(base + 'TaskGroups.java', [
 ("""    /** 「接入 4/7 类」：调试模式下主页与任务页用它表示插件自身的完成度。 */""",
  """    /** 可自动执行的类名（用「、」连起来），给关于页「已能自动执行」用。 */
    public static String runnableTitles() {
        StringBuilder sb = new StringBuilder();
        for (Group g : GROUPS) {
            if (g.runnable) {
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(g.title);
            }
        }
        return sb.toString();
    }

    /** 不代做的类名，给关于页「仍需完善」用。 */
    public static String skippedTitles() {
        StringBuilder sb = new StringBuilder();
        for (Group g : GROUPS) {
            if (!g.runnable) {
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(g.title);
            }
        }
        return sb.toString();
    }

    /** 「接入 4/7 类」：调试模式下主页与任务页用它表示插件自身的完成度。 */""", 1),
])

patch('app/src/main/res/layout/fragment_about.xml', [
 ("""                android:text="@string/progress_done_list\"""",
  """                android:id="@+id/tv_progress_done_list"
                android:text="@string/progress_done_list\"""", 1),
 ("""                android:text="@string/progress_todo_list\"""",
  """                android:id="@+id/tv_progress_todo_list"
                android:text="@string/progress_todo_list\"""", 1),
])

patch(base + 'AboutFragment.java', [
 ("""        // 「已能自动执行」后面的标签：按实际分类数显示，不写死
        TextView progressCount = view.findViewById(R.id.tv_progress_count);
        if (progressCount != null) {
            progressCount.setText(getString(R.string.progress_done_count,
                    TaskGroups.autoGroupCount(), TaskGroups.all().size()));
        }""",
  """        // 「已能自动执行」后面的标签：按实际分类数显示，不写死
        TextView progressCount = view.findViewById(R.id.tv_progress_count);
        if (progressCount != null) {
            progressCount.setText(getString(R.string.progress_done_count,
                    TaskGroups.autoGroupCount(), TaskGroups.all().size()));
        }
        // 两份清单也读实际分类，别写死（改了分类不用回来改文案）
        set(view, R.id.tv_progress_done_list,
                getString(R.string.progress_done_fmt, TaskGroups.runnableTitles()));
        set(view, R.id.tv_progress_todo_list,
                getString(R.string.progress_todo_fmt, TaskGroups.skippedTitles()));""", 1),
])

patch('app/src/main/res/values/strings.xml', [
 ('    <string name="progress_note">比例只算可自动的 4 类。</string>',
  '    <string name="progress_done_fmt">可自动跑：%1$s。</string>\n'
  '    <string name="progress_todo_fmt">不代做：%1$s（要真的在对方 App 完成或真实交易）。</string>\n'
  '    <string name="progress_note">比例只算可自动的那几类。</string>', 1),
 # 2) 主页调试模式下的「定时 3/3」写死 → 读实际档位数
 ('    <string name="home_num_schedule">定时 3/3</string>',
  '    <string name="home_num_schedule">定时 %1$d 档</string>', 1),
 # 4) 右上角「⋮」不再是「更多（未完成）」，只有日志页才出现
 ('    <string name="action_more">更多（未完成）</string>',
  '    <string name="action_more">更多</string>', 1),
 ('    <string name="more_todo">「更多」还没实现</string>\n', '', 1),
])

patch(base + 'HomeFragment.java', [
 ("""            schedule.setText(debug ? getString(R.string.home_num_schedule) : "");""",
  """            schedule.setText(debug
                    ? getString(R.string.home_num_schedule,
                    io.github.huxc573.fishcoinhelper.ScheduleStore
                            .slots(requireContext()).size())
                    : "");""", 1),
])

# 3) 「⋮」只在日志页出现（别的页没有实际功能，留着就是个死按钮）
patch(base + 'MainActivity.java', [
 ("""        findViewById(R.id.btn_more).setOnClickListener(v -> {
            // 日志页：右上角「⋮」就是日志菜单（刷新 / 字号）；其它页暂时只提示
            Fragment f = getSupportFragmentManager().findFragmentById(R.id.page_container);
            if (f instanceof LogFragment) {
                ((LogFragment) f).showMenu(v);
            } else {
                Toast.makeText(this, R.string.more_todo, Toast.LENGTH_SHORT).show();
            }
        });""",
  """        // 右上角「⋮」只有日志页有实际功能（刷新），别的页直接不显示，别留个点不动的死按钮
        findViewById(R.id.btn_more).setOnClickListener(v -> {
            Fragment f = getSupportFragmentManager().findFragmentById(R.id.page_container);
            if (f instanceof LogFragment) {
                ((LogFragment) f).showMenu(v);
            }
        });""", 1),
 ("""        // 右上角「⋮」只有日志页有实际功能，其它页压暗表示「还没接入」
        View more = findViewById(R.id.btn_more);
        if (more != null) {
            more.setAlpha(PAGE_LOG.equals(page) ? 1f : 0.35f);
        }""",
  """        // 右上角「⋮」只在日志页出现
        View more = findViewById(R.id.btn_more);
        if (more != null) {
            more.setVisibility(PAGE_LOG.equals(page) ? View.VISIBLE : View.GONE);
        }""", 1),
])

# 4) 注释过时
patch(base + 'TaskRunner.java', [
 (""" * 任务调度：目前「每日签到」「领取任务奖励」「闲鱼币状态」三条链路已走真实接口，浏览/分享仍是占位。""",
  """ * 任务调度：状态同步、签到、领取奖励、站内浏览、互动小游戏五条链路都走真实接口，
 * 一轮以「补领」收尾（见 {@link #topUpClaim()}）；外部 App 与交易类不代做（见 {@link TaskGroups}）。""", 1),
])
