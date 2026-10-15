# -*- coding: utf-8 -*-
"""把进度卡接进主页/任务页，并让日志页的调试筛选跟着 0/1/2 等级走。"""
import io, sys

SRC = '/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/java/io/github/huxc573/fishcoinhelper/'

def patch(name, pairs):
    p = SRC + name
    s = io.open(p, encoding='utf-8').read()
    for tag, old, new in pairs:
        if new in s and tag.startswith('~'):
            print('  =', name, tag, 'already')
            continue
        if old not in s:
            print('  !! NOT FOUND', name, tag)
            sys.exit(1)
        s = s.replace(old, new, 1)
        print('  +', name, tag)
    io.open(p, 'w', encoding='utf-8').write(s)

# ---------------------------------------------------------------- HomeFragment
TICK = u'''    private ProgressPanel progressPanel;
    private final Handler ticker = new Handler(Looper.getMainLooper());
    /** 进度卡每秒读一次同一份 {@link RunProgress}：只在页面可见时跑，别的页面不空转。 */
    private final Runnable tickTask = new Runnable() {
        @Override
        public void run() {
            if (progressPanel != null && isAdded()) {
                progressPanel.refresh(requireContext());
            }
            ticker.postDelayed(this, 1000L);
        }
    };
'''

patch('HomeFragment.java', [
    ('imports', u'import android.os.Bundle;\n', u'import android.os.Bundle;\nimport android.os.Handler;\nimport android.os.Looper;\n'),
    ('field', u'    private Runnable snapListener;\n', u'    private Runnable snapListener;\n' + TICK),
    ('create', u'        view.findViewById(R.id.btn_run_all).setOnClickListener',
     u'        progressPanel = new ProgressPanel(view);\n        progressPanel.refresh(requireContext());\n\n        view.findViewById(R.id.btn_run_all).setOnClickListener'),
    ('resume', u'        refreshStats(getView());\n', u'        refreshStats(getView());\n        ticker.removeCallbacks(tickTask);\n        ticker.post(tickTask);\n'),
    ('pause', u'    @Override\n    public void onDestroyView() {',
     u'    @Override\n    public void onPause() {\n        super.onPause();\n        ticker.removeCallbacks(tickTask);\n    }\n\n    @Override\n    public void onDestroyView() {'),
    ('debugLevel', u'''        return ctx.getSharedPreferences(SettingsFragment.PREFS, Context.MODE_PRIVATE)
                .getBoolean(SettingsFragment.KEY_DEBUG, true);''',
     u'''        // 调试等级 1/2 都算「开」：插件完成度这类开发期数字只在调试档位下显示
        return SettingsFragment.debugLevel(ctx) > 0;'''),
])

# --------------------------------------------------------------- TasksFragment
TICK2 = u'''    private ProgressPanel progressPanel;
    /** 进度卡每秒读一次 {@link RunProgress}；日志渲染照旧走 LogBuffer 回调。 */
    private final Runnable tickTask = new Runnable() {
        @Override
        public void run() {
            if (progressPanel != null && isAdded()) {
                progressPanel.refresh(requireContext());
            }
            handler.postDelayed(this, 1000L);
        }
    };
'''

patch('TasksFragment.java', [
    ('field', u'    private final Handler handler = new Handler(Looper.getMainLooper());\n',
     u'    private final Handler handler = new Handler(Looper.getMainLooper());\n' + TICK2),
    ('create', u'        logContainer = view.findViewById(R.id.tasklog_container);',
     u'        progressPanel = new ProgressPanel(view);\n        progressPanel.refresh(requireContext());\n\n        logContainer = view.findViewById(R.id.tasklog_container);'),
    ('resume', u'        LogBuffer.get().addListener(this);\n        renderGroups();\n        renderLog();\n    }',
     u'        LogBuffer.get().addListener(this);\n        renderGroups();\n        renderLog();\n        handler.removeCallbacks(tickTask);\n        handler.post(tickTask);\n    }'),
    ('pause', u'        LogBuffer.get().removeListener(this);\n        handler.removeCallbacks(renderTask);\n        scheduled = false;\n    }',
     u'        LogBuffer.get().removeListener(this);\n        handler.removeCallbacks(renderTask);\n        handler.removeCallbacks(tickTask);\n        scheduled = false;\n    }'),
    ('debugLevel', u'''        return ctx.getSharedPreferences(SettingsFragment.PREFS, Context.MODE_PRIVATE)
                .getBoolean(SettingsFragment.KEY_DEBUG, true);''',
     u'''        return SettingsFragment.debugLevel(ctx) > 0;'''),
])

# ---------------------------------------------------------------- LogFragment
patch('LogFragment.java', [
    ('debugLevel', u'''        return ctx.getSharedPreferences(SettingsFragment.PREFS, Context.MODE_PRIVATE)
                .getBoolean(SettingsFragment.KEY_DEBUG, true);''',
     u'''        // 等级 1（精简）与 2（详细）都产出调试日志，都能用「调试」筛选看
        return SettingsFragment.debugLevel(ctx) > 0;'''),
    ('chip', u'''            int n = LogBuffer.get().count(cat);
            chip.setText(getString(R.string.chip_label, LogBuffer.label(cat), n));''',
     u'''            int n = LogBuffer.get().count(cat);
            // 「调试」筛选用当前等级命名：1 精简 / 2 详细，一眼知道现在记的是哪一档
            String name = cat == LogBuffer.Cat.DEBUG ? debugChipLabel() : LogBuffer.label(cat);
            chip.setText(getString(R.string.chip_label, name, n));'''),
    ('helper', u'    private int colorOf(LogBuffer.Cat cat) {',
     u'''    /** 「调试」筛选显示的名字按当前等级走（0 时这个筛选本来就隐藏）。 */
    private String debugChipLabel() {
        int lv = SettingsFragment.debugLevel(getContext());
        return getString(lv == 1 ? R.string.debug_chip_brief : R.string.debug_chip_verbose);
    }

    private int colorOf(LogBuffer.Cat cat) {'''),
])

print('done')
