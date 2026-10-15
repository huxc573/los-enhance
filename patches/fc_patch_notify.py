# -*- coding: utf-8 -*-
"""通知权限引导：MainActivity 启动请求 + 设置页常驻入口 + 文案与布局。"""
import io, sys

ROOT = '/workspace/mounts/Eta/projects/fishcoin/app/fishcoin-helper/app/src/main/'

def patch(path, pairs):
    p = ROOT + path
    s = io.open(p, encoding='utf-8').read()
    for tag, old, new in pairs:
        if new in s:
            print('  =', path, tag, 'already')
            continue
        if old not in s:
            print('  !! NOT FOUND', path, tag)
            sys.exit(1)
        s = s.replace(old, new, 1)
        print('  +', path, tag)
    io.open(p, 'w', encoding='utf-8').write(s)

# ---------------------------------------------------------------- MainActivity
patch('java/io/github/huxc573/fishcoinhelper/MainActivity.java', [
    ('onResume', u'        AlarmPerm.askIfMissing(this, false);\n',
     u'''        AlarmPerm.askIfMissing(this, false);
        // 「执行进度挂通知栏」的前提是能发通知：缺就先请求，被拒过就引导去系统设置页
        NotifyPerm.askIfMissing(this, false);
'''),
    ('callback', u'''    @Override
    protected void onSaveInstanceState(Bundle outState) {''',
     u'''    /** 通知权限请求的回执：给了就记一行，没给也明确告诉用户通知不会出现。 */
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != NotifyPerm.REQ_CODE) {
            return;
        }
        boolean ok = NotifyPerm.granted(this);
        LogBuffer.get().add(ok ? LogBuffer.Cat.TASK : LogBuffer.Cat.ERR, ok
                ? "已获得通知权限：执行进度会显示在通知栏"
                : "未获得通知权限：执行期间的通知不会显示（设置页可再开）");
        Toast.makeText(this, ok ? R.string.notify_perm_granted : R.string.notify_perm_denied,
                Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {'''),
])

# ------------------------------------------------------------- SettingsFragment
patch('java/io/github/huxc573/fishcoinhelper/SettingsFragment.java', [
    ('field', u'    private SharedPreferences prefs;\n    private TextView debugState;\n',
     u'    private SharedPreferences prefs;\n    private TextView debugState;\n    private TextView notifyState;\n'),
    ('wire', u'''        // 执行进度：通知栏 / 页面各一个开关，默认都开''',
     u'''        // 通知权限状态：进度要挂通知栏就得先能发通知，点一下直接去开
        notifyState = view.findViewById(R.id.tv_notify_state);
        if (notifyState != null) {
            renderNotifyState();
            notifyState.setOnClickListener(v -> {
                if (NotifyPerm.granted(requireContext())) {
                    NotifyPerm.openSettings(requireActivity());
                } else {
                    NotifyPerm.askIfMissing(requireActivity(), true);
                }
            });
        }

        // 执行进度：通知栏 / 页面各一个开关，默认都开'''),
    ('onResume', u'''        if (a11yState != null) {
            renderAuto();
        }''',
     u'''        if (a11yState != null) {
            renderAuto();
        }
        if (notifyState != null) {
            renderNotifyState();
        }'''),
    ('helper', u'    private void renderDebugState(int level) {',
     u'''    /** 通知权限那一行：开着是灰字，没开是醒目色，点它去开。 */
    private void renderNotifyState() {
        if (notifyState == null) {
            return;
        }
        boolean ok = NotifyPerm.granted(requireContext());
        notifyState.setText(ok ? R.string.notify_state_ok : R.string.notify_state_missing);
        notifyState.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(),
                ok ? R.color.text_secondary : R.color.accent_hot));
    }

    private void renderDebugState(int level) {'''),
])

print('done')
