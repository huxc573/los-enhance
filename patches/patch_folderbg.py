import io

p = '/workspace/l3/mod/src/io/github/huxc573/losenhance/FolderBg.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    n = s.count(old)
    assert n == 1, ('count=%d for %r' % (n, old[:80]))
    s = s.replace(old, new)


# A. 不再挂每帧路径
rep(r'''                if (!"onFinishInflate".equals(n) && !"onAttachedToWindow".equals(n)
                        && !"onDraw".equals(n) && !"dispatchDraw".equals(n)
                        && !"draw".equals(n) && !"updateFolderName".equals(n)) {''',
    r'''                /* 0.5.1：不再挂 onDraw / dispatchDraw / draw —— 那是每帧路径，
                   每帧递归子视图 + 反射取字段会直接吃掉桌面的帧预算。
                   背景透明度只需在「构造 / inflate / attach」后施加即可。 */
                if (!"onFinishInflate".equals(n) && !"onAttachedToWindow".equals(n)
                        && !"updateFolderName".equals(n)) {''')

# B. apply 加次数上限 + 去掉每帧 preDraw
rep(r'''        final View v = (View) fi;
        if (!sDumped.containsKey(fi)) {''',
    r'''        final View v = (View) fi;
        int count;
        synchronized (sApplyCount) {
            Integer c = sApplyCount.get(fi);
            count = (c == null ? 0 : c.intValue()) + 1;
            sApplyCount.put(fi, Integer.valueOf(count));
        }
        if (count > 3) {
            /* 构造 / post / attach 各来一次就够了；再多就是每帧重跑，
               纯属浪费帧预算。 */
            return;
        }
        if (!sDumped.containsKey(fi)) {''')

rep(r'''            try {
                v.getViewTreeObserver().addOnPreDrawListener(
                        new ViewTreeObserver.OnPreDrawListener() {
                            @Override
                            public boolean onPreDraw() {
                                try {
                                    apply(fi, "preDraw");
                                } catch (Throwable ignored) {
                                }
                                return true;
                            }
                        });
            } catch (Throwable ignored) {
            }
''', '')

# C1. forceTransparent 用缓存字段表
rep(r'''        boolean changed = false;
        for (Class<?> c = pb.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                Object val = null;
                try {
                    f.setAccessible(true);
                    val = f.get(pb);
                } catch (Throwable ignored) {
                }
                if (val instanceof Integer) {
                    int cur = (Integer) val;
                    if ((cur >>> 24) == 0) {
                        continue;
                    }
                    int target = want >= 255 ? cur : (cur & 0x00FFFFFF);
                    try {
                        f.set(pb, target);
                        changed = true;
                    } catch (Throwable ignored) {
                    }''',
    r'''        boolean changed = false;
        for (java.lang.reflect.Field f : introspect(pb.getClass())) {
            Object val = null;
            try {
                val = f.get(pb);
            } catch (Throwable ignored) {
            }
            if (val instanceof Integer) {
                int cur = (Integer) val;
                if ((cur >>> 24) == 0) {
                    continue;
                }
                int target = want >= 255 ? cur : (cur & 0x00FFFFFF);
                try {
                    f.set(pb, target);
                    changed = true;
                } catch (Throwable ignored) {
                }''')

# C2. handlePreviewBg 用缓存字段表
rep(r'''        for (Class<?> c = pb.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                Object val = null;
                try {
                    f.setAccessible(true);
                    val = f.get(pb);
                } catch (Throwable ignored) {
                }
                if (val instanceof Integer) {
                    int cur = (Integer) val;
                    if ((cur >>> 24) == 0) {
                        continue;
                    }
                    int target = want >= 255 ? cur : (cur & 0x00FFFFFF);
                    try {
                        f.setAccessible(true);
                        f.set(pb, target);''',
    r'''        for (java.lang.reflect.Field f : introspect(pb.getClass())) {
            Object val = null;
            try {
                val = f.get(pb);
            } catch (Throwable ignored) {
            }
            if (val instanceof Integer) {
                int cur = (Integer) val;
                if ((cur >>> 24) == 0) {
                    continue;
                }
                int target = want >= 255 ? cur : (cur & 0x00FFFFFF);
                try {
                    f.set(pb, target);''')

# D. log 不再重复写文件；E. 新增缓存与 introspect
rep(r'''    private static void log(String msg) {
        try {
            L.log(TAG + msg);
        } catch (Throwable ignored) {
        }
        try {
            java.io.File dir = new java.io.File("/data/data/com.android.launcher3/files");
            java.io.File f = new java.io.File(dir, "losenhance.log");
            if (f.length() > 256 * 1024) {
                java.io.File old = new java.io.File(dir, "losenhance.log.1");
                if (old.exists()) {
                    old.delete();
                }
                f.renameTo(old);
            }
            java.io.FileOutputStream fos = new java.io.FileOutputStream(f, true);
            fos.write((System.currentTimeMillis() + " " + msg + "\n").getBytes("UTF-8"));
            fos.close();
        } catch (Throwable ignored) {
        }
    }''',
    r'''    /** 每个 FolderIcon 已经施加过几次（0.5.1：避免每帧重跑）。 */
    private static final java.util.Map<Object, Integer> sApplyCount =
            java.util.Collections.synchronizedMap(
                    new java.util.WeakHashMap<Object, Integer>());
    /** 类 → 可写字段表（只在首次解析，之后直接用）。 */
    private static final java.util.Map<Class<?>, java.util.List<java.lang.reflect.Field>> sFields =
            new java.util.HashMap<>();

    private static java.util.List<java.lang.reflect.Field> introspect(Class<?> clazz) {
        synchronized (sFields) {
            java.util.List<java.lang.reflect.Field> l = sFields.get(clazz);
            if (l == null) {
                l = new java.util.ArrayList<>();
                for (Class<?> c = clazz; c != null && c != Object.class; c = c.getSuperclass()) {
                    for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                        try {
                            f.setAccessible(true);
                        } catch (Throwable ignored) {
                        }
                        l.add(f);
                    }
                }
                sFields.put(clazz, l);
            }
            return l;
        }
    }

    /** 统一走 L（框架日志 + 异步落盘）；这里不再自己写一遍文件。 */
    private static void log(String msg) {
        try {
            L.log(TAG + msg);
        } catch (Throwable ignored) {
        }
    }''')

io.open(p, 'w', encoding='utf-8').write(s)
print('FolderBg.java patched, lines=', s.count('\n') + 1)
