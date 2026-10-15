import io

p = '/workspace/l3/mod/src/io/github/huxc573/losenhance/RecentsLock.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    n = s.count(old)
    assert n == 1, ('count=%d for %r' % (n, old[:80]))
    s = s.replace(old, new)


def slice_replace(start, end, new, keep_end=True):
    """把 [start, end) 换成 new；keep_end=True 时保留 end 标记本身。"""
    global s
    i0 = s.index(start)
    i1 = s.index(end, i0)
    s = s[:i0] + new + s[i1:]


# ---------- 1. hookTaskView：重新挂载（去重 + 合并刷新） ----------
start = '            Xp.hookAllMethods(c, "onTaskListVisibilityChanged", new Xp.Hook() {'
end = '            Xp.hookAllMethods(c, "onBind", hook);\n'
new_mount = r'''            /* 0.5.1（性能修复）：刷新逻辑收敛到 scheduleBadge()：
               · 同一张卡片一帧内的多次回调合并成一次（Handler post 去重）；
               · 包名解析结果缓存，解析不出来最多重试 3 次，之后记「未知」不再重试；
               · 不再挂 onFinishInflate（那时 header 还没绑，取不到包名，白跑重活）；
               · 不再每次刷新都遍历全字段 / dump 视图树（老写法是主线程卡顿的主因）。 */
            Xp.hookAllMethods(c, "onTaskListVisibilityChanged", hook);
            Xp.hookAllMethods(c, "updateTaskData", hook);
            /* bind / onBind 各挂一次（老写法把两个都挂了两遍，等于每张卡片的
               badge 计算要跑四遍）。 */
            Xp.Hook bindHook = new Xp.Hook() {
                @Override
                protected void after(Xp.HookParam p) {
                    if (p.args != null && p.args.length > 0 && p.args[0] != null) {
                        sTaskCache.put(p.thisObject, p.args[0]);
                    }
                    scheduleBadge(p.thisObject);
                }
            };
            Xp.hookAllMethods(c, "bind", bindHook);
            Xp.hookAllMethods(c, "onBind", bindHook);
            Xp.hookAllMethods(c, "onRecycle", new Xp.Hook() {
                @Override
                protected void after(Xp.HookParam p) {
                    sTaskCache.remove(p.thisObject);
                    sPkgCache.remove(p.thisObject);
                    sPkgTries.remove(p.thisObject);
                }
            });
'''
slice_replace(start, end, new_mount)

# hook 变量定义改为极简版（只做 scheduleBadge）
old_hookvar = r'''            Xp.Hook hook = new Xp.Hook() {
                @Override
                protected void after(Xp.HookParam param) {
                    try {
                        updateLockBadge(param.thisObject);
                    } catch (Throwable t) {
                        log("badge: " + t);
                    }
                }
            };'''
new_hookvar = r'''            Xp.Hook hook = new Xp.Hook() {
                @Override
                protected void after(Xp.HookParam param) {
                    scheduleBadge(param.thisObject);
                }
            };'''
rep(old_hookvar, new_hookvar)

# ---------- 2. 新增辅助方法：插在 updateLockBadge 之前 ----------
helpers = r'''    /** 一帧内的多次回调只刷新一次锁标识。 */
    private static void scheduleBadge(final Object taskView) {
        if (taskView == null || !Config.lockEnabled() || !Config.lockBadge()) {
            return;
        }
        synchronized (sBadgePending) {
            if (!sBadgePending.add(taskView)) {
                return;
            }
        }
        sMain.post(new Runnable() {
            @Override
            public void run() {
                synchronized (sBadgePending) {
                    sBadgePending.remove(taskView);
                }
                try {
                    updateLockBadge(taskView);
                } catch (Throwable t) {
                    L.hot("badge posted: " + t);
                }
            }
        });
    }

    /** 卡片 → 包名。已解析的走缓存；解析不出来最多试 3 次，之后记成「未知」。 */
    private static String cachedPkg(Object taskView) {
        Object v = sPkgCache.get(taskView);
        if (v instanceof String) {
            return (String) v;
        }
        if (v == PKG_UNKNOWN) {
            return null;
        }
        String pkg = resolvePkg(taskView);
        if (pkg != null) {
            sPkgCache.put(taskView, pkg);
            return pkg;
        }
        int tries;
        synchronized (sPkgTries) {
            Integer t = sPkgTries.get(taskView);
            tries = (t == null ? 0 : t.intValue()) + 1;
            sPkgTries.put(taskView, Integer.valueOf(tries));
        }
        if (tries >= 3) {
            sPkgCache.put(taskView, PKG_UNKNOWN);
            L.hot("badge: pkg 取不到，标记未知并停止重试");
        }
        return null;
    }

    /** 真正干活的那一步：读 taskContainers，再读 bind 时缓存的 Task 对象。 */
    private static String resolvePkg(Object taskView) {
        String pkg = pkgFromTaskContainers(taskView);
        if (pkg != null && !"com.android.launcher3".equals(pkg)) {
            return pkg;
        }
        Object task = sTaskCache.get(taskView);
        if (task == null) {
            try {
                task = Xp.getObjectField(taskView, "mTask");
            } catch (Throwable ignored) {
            }
        }
        return pkgOfTaskObject(task);
    }

    /** 从 Task / TaskContainer 上取包名：只走有明确目标的方法，不做全字段扫描。 */
    private static String pkgOfTaskObject(Object task) {
        if (task == null) {
            return null;
        }
        if (task instanceof ComponentName) {
            return ((ComponentName) task).getPackageName();
        }
        try {
            Object comp = Xp.callMethod(task, "getTopComponent");
            if (comp instanceof ComponentName) {
                return ((ComponentName) comp).getPackageName();
            }
        } catch (Throwable ignored) {
        }
        try {
            Object key = Xp.getObjectField(task, "key");
            if (key instanceof ComponentName) {
                return ((ComponentName) key).getPackageName();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

'''
anchor = '    private static void updateLockBadge(Object taskView) {'
assert s.count(anchor) == 1
s = s.replace(anchor, helpers + anchor, 1)

# ---------- 3. updateLockBadge 重写 ----------
i0 = s.index('    private static void updateLockBadge(Object taskView) {')
i1 = s.index('    /**\n     * 卡片标识：直接在应用名后面加锁 emoji', i0)
new_badge = r'''    private static void updateLockBadge(Object taskView) {
        /* L3BADGE-V3（0.5.1）：仍用 icon_title 的右侧 compound drawable 显示锁，但
           ① 包名走缓存，不在主线程反复解析；
           ② 记住「这个标题已经是什么状态」，状态没变就完全不碰视图
             （老写法每次都 setCompoundDrawables，等于每帧请求一次重新布局）；
           ③ 热路径日志默认静默。 */
        if (!(taskView instanceof View)) {
            return;
        }
        if (!Config.lockEnabled() || !Config.lockBadge()) {
            return;
        }
        registerLiveTaskView(taskView);
        View tv = (View) taskView;
        String pkg = cachedPkg(taskView);
        boolean locked = pkg != null && isLocked(pkg);
        TextView title = (TextView) findByIdName(tv, new String[]{"icon_title", "title"}, 0);
        if (title == null) {
            L.hot("badge: 没有标题视图 pkg=" + pkg);
            return;
        }
        String mark = locked ? ("L:" + pkg) : "U";
        if (mark.equals(sBadgeMark.get(title))) {
            return;
        }
        Context ctx = tv.getContext();
        int size = dp(ctx, 14);
        if (locked) {
            Drawable lock = lockDrawable(ctx, true);
            if (lock != null) {
                lock.setBounds(0, 0, size, size);
                try {
                    lock.setTint(0xFFFFFFFF);
                } catch (Throwable ignored) {
                }
                title.setCompoundDrawablePadding(dp(ctx, 4));
                title.setCompoundDrawables(null, null, lock, null);
            } else {
                CharSequence cs = title.getText();
                String st = cs == null ? "" : cs.toString();
                if (!st.startsWith("\uD83D\uDD12")) {
                    title.setText("\uD83D\uDD12 " + st);
                }
            }
            L.log("卡片锁标识 -> 锁定 " + pkg);
        } else {
            Drawable[] cur = title.getCompoundDrawables();
            if (cur != null && (cur[0] != null || cur[1] != null
                    || cur[2] != null || cur[3] != null)) {
                title.setCompoundDrawables(null, null, null, null);
            }
            CharSequence cs = title.getText();
            String st = cs == null ? "" : cs.toString();
            if (st.startsWith("\uD83D\uDD12 ")) {
                title.setText(st.substring(3));
            }
        }
        sBadgeMark.put(title, mark);
    }

'''
s = s[:i0] + new_badge + s[i1:]

# ---------- 4. 缓存声明 ----------
old_cache = r'''    private static final java.util.Map<Object, String> sPkgCache =
            new java.util.WeakHashMap<>();'''
new_cache = r'''    /** 卡片 → 包名（String）或 {@link #PKG_UNKNOWN}。 */
    private static final java.util.Map<Object, Object> sPkgCache =
            java.util.Collections.synchronizedMap(
                    new java.util.WeakHashMap<Object, Object>());
    /** 包名解析失败次数，到阈值就记成「未知」。 */
    private static final java.util.Map<Object, Integer> sPkgTries =
            java.util.Collections.synchronizedMap(
                    new java.util.WeakHashMap<Object, Integer>());
    private static final Object PKG_UNKNOWN = new Object();
    /** 标题视图 → 已施加的状态（"U" 或 "L:包名"）。 */
    private static final java.util.Map<Object, String> sBadgeMark =
            java.util.Collections.synchronizedMap(
                    new java.util.WeakHashMap<Object, String>());
    /** 待刷新的卡片（一帧内合并成一次）。 */
    private static final java.util.Set<Object> sBadgePending =
            new java.util.HashSet<>();
    private static final android.os.Handler sMain =
            new android.os.Handler(android.os.Looper.getMainLooper());
    /** taskId → 包名（菜单等低频路径用；"-" 表示已知查不到）。 */
    private static final java.util.Map<Integer, String> sTaskIdPkg =
            java.util.Collections.synchronizedMap(
                    new java.util.HashMap<Integer, String>());'''
rep(old_cache, new_cache)

# ---------- 5. taskViewPackage 简化 ----------
old_tvp = r'''    private static String taskViewPackage(Object taskView) {
        /* L3PKG-NS: 唯一可靠的取包名路径 */
        String fast = pkgFromTaskContainers(taskView);
        if (fast != null && !"com.android.launcher3".equals(fast)) {
            sPkgCache.put(taskView, fast);
            return fast;
        }
        String cached = sPkgCache.get(taskView);
        if (cached != null) {
            return cached;
        }'''
new_tvp = r'''    private static String taskViewPackage(Object taskView) {
        /* L3PKG-V2（0.5.1）：只做几次「有明确目标」的尝试，拿不到就返回。
           老写法拿不到包名时会遍历图标 chip 的全部字段、再 dump 一遍视图树 ——
           那条路在主线程上是不可接受的（26-10-11 的 ANR 栈就落在这里）。 */
        Object cached = sPkgCache.get(taskView);
        if (cached instanceof String) {
            return (String) cached;
        }
        String fast = pkgFromTaskContainers(taskView);
        if (fast != null && !"com.android.launcher3".equals(fast)) {
            sPkgCache.put(taskView, fast);
            return fast;
        }'''
rep(old_tvp, new_tvp)

old_tvp2 = r'''        if (task == null) {
            try {
                /* 这版 TaskView 没有 getTask()：先探测存在性，避免无谓的
                   NoSuchMethodError 日志噪音 */
                taskView.getClass().getMethod("getTask");
                task = Xp.callMethod(taskView, "getTask");
            } catch (NoSuchMethodException ignored) {
            } catch (Throwable t) {
                log("getTask failed: " + t);
            }
        }
        if (task == null) {
            try {
                task = Xp.getObjectField(taskView, "mTask");
            } catch (Throwable ignored) {
            }
        }
        if (task == null) {
            String fromIcon = pkgFromIconView((View) taskView);
            if (fromIcon != null && !"com.android.launcher3".equals(fromIcon)) {
                log("pkg from icon chip: " + fromIcon);
                return fromIcon;
            }
            StringBuilder sb = new StringBuilder();
            Class<?> k = taskView.getClass();
            while (k != null && k != Object.class) {
                for (java.lang.reflect.Field f : k.getDeclaredFields()) {
                    sb.append(f.getName()).append(':')
                            .append(f.getType().getSimpleName()).append(' ');
                }
                k = k.getSuperclass();
            }
            if (DEBUG_TREE) {
                log("TaskView fields: " + sb);
            }
            StringBuilder tb = new StringBuilder();
            if (taskView instanceof View) {
                dumpIds((View) taskView, tb, 0);
            }
            log("TaskView tree: " + tb);
            return null;
        }
        log("task class=" + task.getClass().getName());
        try {
            Object key = Xp.callMethod(task, "getTopComponent");
            if (key instanceof ComponentName) {
                return ((ComponentName) key).getPackageName();
            }
        } catch (Throwable ignored) {
        }
        try {
            Object key = Xp.getObjectField(task, "key");
            if (key != null) {
                Object r = key.getClass().getMethod("getPackageName").invoke(key);
                if (r instanceof String) {
                    return (String) r;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }'''
new_tvp2 = r'''        if (task == null) {
            try {
                task = Xp.getObjectField(taskView, "mTask");
            } catch (Throwable ignored) {
            }
        }
        String p = pkgOfTaskObject(task);
        if (p != null && !"com.android.launcher3".equals(p)) {
            sPkgCache.put(taskView, p);
            return p;
        }
        if (taskView instanceof View) {
            p = pkgFromIconView((View) taskView);
            if (p != null && !"com.android.launcher3".equals(p)) {
                sPkgCache.put(taskView, p);
                return p;
            }
        }
        return null;
    }'''
rep(old_tvp2, new_tvp2)

# ---------- 6. pkgFromIconView：去掉字段扫描 ----------
new_icon = r'''    /** 从卡片上的应用图标 chip 反查包名：只问有明确目标的方法，不遍历字段。 */
    private static String pkgFromIconView(View root) {
        View chip = findByIdName(root, new String[]{"icon_view"}, 0);
        if (chip == null) {
            chip = findByIdName(root, new String[]{"icon"}, 0);
        }
        if (chip != null) {
            for (String n : new String[]{"getPackageName", "getComponentName", "getIntent"}) {
                try {
                    Object r = chip.getClass().getMethod(n).invoke(chip);
                    String p = extractPkg(r);
                    if (p != null && !"com.android.launcher3".equals(p)) {
                        return p;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        View title = findByIdName(root, new String[]{"icon_title"}, 0);
        if (title instanceof TextView) {
            CharSequence cs = ((TextView) title).getText();
            String p = pkgFromLabel(root.getContext(), cs == null ? null : cs.toString());
            L.hot("icon title=" + cs + " -> pkg=" + p);
            return p;
        }
        return null;
    }

'''
slice_replace('    /** 从卡片上的应用图标 chip 反查包名',
              '    private static String extractPkg(Object o) {', new_icon)

# ---------- 7. pkgFromLabel：加缓存 + queryLabel ----------
new_label = r'''    /** 显示名 → 包名 的缓存（queryIntentActivities 是 IPC，不能每次都做）。 */
    private static final java.util.Map<String, String> sLabelPkgCache =
            java.util.Collections.synchronizedMap(
                    new java.util.HashMap<String, String>());

    /** 用应用显示名反查包名（卡片上只有一个标题文字时的兜底），结果带缓存。 */
    private static String pkgFromLabel(Context ctx, String label) {
        if (ctx == null || label == null || label.length() == 0) {
            return null;
        }
        synchronized (sLabelPkgCache) {
            if (sLabelPkgCache.containsKey(label)) {
                return sLabelPkgCache.get(label);
            }
        }
        String hit = queryLabel(ctx, label);
        synchronized (sLabelPkgCache) {
            if (sLabelPkgCache.size() > 512) {
                sLabelPkgCache.clear();
            }
            sLabelPkgCache.put(label, hit);
        }
        return hit;
    }

    private static String queryLabel(Context ctx, String label) {
        try {
            android.content.pm.PackageManager pm = ctx.getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN);
            main.addCategory(Intent.CATEGORY_LAUNCHER);
            List<android.content.pm.ResolveInfo> list = pm.queryIntentActivities(main, 0);
            String hit = null;
            for (android.content.pm.ResolveInfo ri : list) {
                if (ri.activityInfo == null) {
                    continue;
                }
                CharSequence lb = null;
                try {
                    lb = ri.loadLabel(pm);
                } catch (Throwable ignored) {
                }
                if (lb != null && label.equals(lb.toString())) {
                    if (hit != null && !hit.equals(ri.activityInfo.packageName)) {
                        /* 同名多个，放弃（避免误锁） */
                        return null;
                    }
                    hit = ri.activityInfo.packageName;
                }
            }
            return hit;
        } catch (Throwable t) {
            L.hot("pkgFromLabel: " + t);
        }
        return null;
    }

'''
slice_replace('    /** 用应用显示名反查包名（卡片上只有一个标题文字时的兜底）。 */',
              '    /** 依次尝试多个方法签名，返回第一个非空结果。 */', new_label)

# ---------- 8. pkgFromTaskId：加缓存 ----------
old_tid = r'''    private static String pkgFromTaskId(int taskId) {
        String q = pkgViaQuickstep(taskId);'''
new_tid = r'''    private static String pkgFromTaskId(int taskId) {
        String hit = sTaskIdPkg.get(taskId);
        if (hit != null) {
            return "-".equals(hit) ? null : hit;
        }
        String r = pkgFromTaskIdUncached(taskId);
        if (sTaskIdPkg.size() > 256) {
            sTaskIdPkg.clear();
        }
        sTaskIdPkg.put(Integer.valueOf(taskId), r == null ? "-" : r);
        return r;
    }

    private static String pkgFromTaskIdUncached(int taskId) {
        String q = pkgViaQuickstep(taskId);'''
rep(old_tid, new_tid)

# ---------- 9. 热路径日志降温 ----------
rep(r'''                log("atm tasks=" + l.size() + " taskId=" + taskId + " -> " + p);''',
    r'''                L.hot("atm tasks=" + l.size() + " taskId=" + taskId + " -> " + p);''')

rep(r'''                log("atm returned " + (r == null ? "null" : r.getClass().getName()));''',
    r'''                L.hot("atm returned " + (r == null ? "null" : r.getClass().getName()));''')

rep(r'''            log("atm getTasks: " + t);''', r'''            L.hot("atm getTasks: " + t);''')

rep(r'''        log("taskId " + taskId + " not found (am="''',
    r'''        L.hot("taskId " + taskId + " not found (am="''')

rep(r'''                log("quickstep amw: unexpected "''',
    r'''                L.hot("quickstep amw: unexpected "''')

rep(r'''                        log("quickstep pkg for " + taskId + " = " + p);''',
    r'''                        L.hot("quickstep pkg for " + taskId + " = " + p);''')

rep(r'''            log("quickstep path failed: " + t);''',
    r'''            L.hot("quickstep path failed: " + t);''')

rep(r'''            log("pkgFromTaskContainers: " + t);''',
    r'''            L.hot("pkgFromTaskContainers: " + t);''')

io.open(p, 'w', encoding='utf-8').write(s)
print('RecentsLock.java patched, lines=', s.count('\n') + 1)
