import io
p = '/workspace/l3/mod/src/io/github/huxc573/losenhance/Xp.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    n = s.count(old)
    assert n == 1, ('count=%d for %r' % (n, old[:70]))
    s = s.replace(old, new)


old_field = r'''    public static Field findField(Class<?> clazz, String name) {
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldError(clazz.getName() + "." + name);
    }'''

new_field = r'''    /* ---- 反射缓存（0.5.1） ----
       老写法每次 findField / findMethodExact 都从头遍历类层次、靠抛异常探测，
       而且完全没有缓存。最近任务卡片刷新时同一条路径会连着走几十遍，每遍都要构造
       NoSuchFieldException（fillInStackTrace 很贵），主线程直接被打满。
       这里加缓存：命中直接返回；未命中记住「没有」，不再反复抛。反射目标在进程
       生命周期内不会变，所以缓存不需要失效。 */
    private static final java.util.Map<String, Field> FIELD_CACHE =
            new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Set<String> FIELD_MISS =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static Field findField(Class<?> clazz, String name) {
        String key = clazz.getName() + '#' + name;
        Field hit = FIELD_CACHE.get(key);
        if (hit != null) {
            return hit;
        }
        if (FIELD_MISS.contains(key)) {
            throw new NoSuchFieldError(key);
        }
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                try {
                    f.setAccessible(true);
                } catch (Throwable ignored) {
                }
                FIELD_CACHE.put(key, f);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        FIELD_MISS.add(key);
        throw new NoSuchFieldError(key);
    }'''
rep(old_field, new_field)

old_m = r'''    public static Method findMethodExact(Class<?> clazz, String name, Class<?>... types) {
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredMethod(name, types);
            } catch (NoSuchMethodException ignored) {
            }
        }
        for (Class<?> itf : allInterfaces(clazz)) {
            try {
                return itf.getDeclaredMethod(name, types);
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new NoSuchMethodError(clazz.getName() + "." + name + "(" + describe(types) + ")");
    }'''

new_m = r'''    private static final java.util.Map<String, Method> METHOD_CACHE =
            new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Set<String> METHOD_MISS =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static Method findMethodExact(Class<?> clazz, String name, Class<?>... types) {
        String key = "E:" + clazz.getName() + '#' + name + '(' + describe(types) + ')';
        Method hit = METHOD_CACHE.get(key);
        if (hit != null) {
            return hit;
        }
        if (METHOD_MISS.contains(key)) {
            throw new NoSuchMethodError(key);
        }
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod(name, types);
                try {
                    m.setAccessible(true);
                } catch (Throwable ignored) {
                }
                METHOD_CACHE.put(key, m);
                return m;
            } catch (NoSuchMethodException ignored) {
            }
        }
        for (Class<?> itf : allInterfaces(clazz)) {
            try {
                Method m = itf.getDeclaredMethod(name, types);
                try {
                    m.setAccessible(true);
                } catch (Throwable ignored) {
                }
                METHOD_CACHE.put(key, m);
                return m;
            } catch (NoSuchMethodException ignored) {
            }
        }
        METHOD_MISS.add(key);
        throw new NoSuchMethodError(key);
    }'''
rep(old_m, new_m)

old_a = r'''    private static Method findMethodByArgs(Class<?> clazz, String name, Object[] args) {
        Method fallback = null;'''
new_a = r'''    /** 按「名字 + 参数个数 + 可赋值性」挑方法（带缓存；缓存键含实参的具体类型）。 */
    private static Method findMethodByArgs(Class<?> clazz, String name, Object[] args) {
        String key = "A:" + clazz.getName() + '#' + name + '(' + describe(args) + ')';
        Method hit = METHOD_CACHE.get(key);
        if (hit != null) {
            return hit;
        }
        if (METHOD_MISS.contains(key)) {
            throw new NoSuchMethodError(key);
        }
        Method found = searchMethodByArgs(clazz, name, args);
        if (found != null) {
            METHOD_CACHE.put(key, found);
            return found;
        }
        METHOD_MISS.add(key);
        throw new NoSuchMethodError(key);
    }

    private static Method searchMethodByArgs(Class<?> clazz, String name, Object[] args) {
        Method fallback = null;'''
rep(old_a, new_a)

old_throw = r'''        if (fallback != null) {
            return fallback;
        }
        throw new NoSuchMethodError(clazz.getName() + "." + name + "(" + describe(args) + ")");
    }'''
new_throw = r'''        return fallback;
    }'''
rep(old_throw, new_throw)

io.open(p, 'w', encoding='utf-8').write(s)
print('Xp.java patched, lines=', s.count('\n') + 1)
