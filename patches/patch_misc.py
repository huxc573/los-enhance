import io

BASE = '/workspace/l3/mod/'


def load(rel):
    return io.open(BASE + rel, encoding='utf-8').read()


def save(rel, s):
    io.open(BASE + rel, 'w', encoding='utf-8').write(s)


def mkrep(s):
    def rep(old, new):
        nonlocal s
        n = s.count(old)
        assert n == 1, ('count=%d for %r' % (n, old[:80]))
        s = s.replace(old, new)
    return rep, lambda: s


# ---------------- Config.java ----------------
cfg = load('src/io/github/huxc573/losenhance/Config.java')
rep, get = mkrep(cfg)

rep('''    /** 长按「清除所有」→ 打开开发者选项里的「正在运行的服务」。 */
    public static final String KEY_CLEAR_ALL_LONGPRESS = "clear_all_longpress_running_services";''',
    '''    /** 长按「清除所有」→ 打开开发者选项里的「正在运行的服务」。 */
    public static final String KEY_CLEAR_ALL_LONGPRESS = "clear_all_longpress_running_services";
    /** 最近任务卡片上的锁标识（0.5.1 新增：关掉后可消掉卡片刷新的这条开销）。 */
    public static final String KEY_LOCK_BADGE = "lock_badge_enabled";''')

rep('''    /** 可选项，默认关。 */
    private static boolean sClearAllLongPress = false;''',
    '''    /** 可选项，默认关。 */
    private static boolean sClearAllLongPress = false;
    /** 卡片锁标识，默认开。 */
    private static boolean sLockBadge = true;''')

rep('''            sClearAllLongPress = p.getBoolean(KEY_CLEAR_ALL_LONGPRESS, false);''',
    '''            sClearAllLongPress = p.getBoolean(KEY_CLEAR_ALL_LONGPRESS, false);
            sLockBadge = p.getBoolean(KEY_LOCK_BADGE, true);''')

rep('''                    + " clearAllLongPress=" + sClearAllLongPress''',
    '''                    + " clearAllLongPress=" + sClearAllLongPress
                    + " lockBadge=" + sLockBadge''')

rep('''            sClearAllLongPress = false;
            s5gSlot0 = true;''',
    '''            sClearAllLongPress = false;
            sLockBadge = true;
            s5gSlot0 = true;''')

rep('''    public static boolean lockEnabled() {
        return sLockEnabled;
    }''',
    '''    public static boolean lockEnabled() {
        return sLockEnabled;
    }

    /** 卡片上是否绘制锁标识（关掉后卡片完全不加东西，也不再有这条刷新开销）。 */
    public static boolean lockBadge() {
        return sLockBadge;
    }''')

save('src/io/github/huxc573/losenhance/Config.java', get())

# ---------------- SettingsActivity.java ----------------
sa = load('src/io/github/huxc573/losenhance/SettingsActivity.java')
rep2, get2 = mkrep(sa)

rep2('''    private CheckBox lockUnresCheck;''',
     '''    private CheckBox lockUnresCheck;
    private CheckBox lockBadgeCheck;''')

rep2('''        lockCard.addView(lockUnresCheck);''',
     '''        lockCard.addView(lockUnresCheck);

        lockBadgeCheck = new CheckBox(this);
        lockBadgeCheck.setText("在卡片上显示锁标识");
        lockBadgeCheck.setTextColor(TXT);
        lockBadgeCheck.setTextSize(15);
        lockBadgeCheck.setChecked(prefs.getBoolean(Config.KEY_LOCK_BADGE, true));
        lockCard.addView(lockBadgeCheck);''')

rep2('''                .putBoolean(Config.KEY_LOCK_UNRESTRICTED, lockUnresCheck.isChecked())''',
     '''                .putBoolean(Config.KEY_LOCK_UNRESTRICTED, lockUnresCheck.isChecked())
                .putBoolean(Config.KEY_LOCK_BADGE, lockBadgeCheck.isChecked())''')

rep2('''        lockHint.setText("总开关。关掉后：卡片菜单里不再出现锁定项，卡片上的锁标识一并消失，"''',
     '''        lockHint.setText("总开关。关掉后：卡片菜单里不再出现锁定项，卡片上的锁标识一并消失，"''')

save('src/io/github/huxc573/losenhance/SettingsActivity.java', get2())

# ---------------- AndroidManifest.xml ----------------
mf = load('AndroidManifest.xml')
rep3, get3 = mkrep(mf)
rep3('''    android:versionCode="51"
    android:versionName="0.5.0">''',
     '''    android:versionCode="52"
    android:versionName="0.5.1">''')
save('AndroidManifest.xml', get3())

print('Config / SettingsActivity / AndroidManifest 已更新')
