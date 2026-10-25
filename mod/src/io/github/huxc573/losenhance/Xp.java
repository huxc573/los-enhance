package io.github.huxc573.losenhance;

import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/* JADX INFO: loaded from: classes.dex */
public final class Xp {
    private static volatile XposedInterface sApi;
    private static final Map<String, Method> METHOD_CACHE = new ConcurrentHashMap();
    private static final Set<String> METHOD_MISS = ConcurrentHashMap.newKeySet();
    private static final Map<String, Field> FIELD_CACHE = new ConcurrentHashMap();
    private static final Set<String> FIELD_MISS = ConcurrentHashMap.newKeySet();

    private Xp() {
    }

    public static void attach(XposedInterface xposedInterface) {
        sApi = xposedInterface;
    }

    public static XposedInterface api() {
        XposedInterface xposedInterface = sApi;
        if (xposedInterface == null) {
            throw new IllegalStateException("libxposed API 尚未 attach");
        }
        return xposedInterface;
    }

    public static boolean ready() {
        return sApi != null;
    }

    public static void fw(String str) {
        try {
            XposedInterface xposedInterface = sApi;
            if (xposedInterface != null) {
                xposedInterface.log(4, (String) null, str);
            }
        } catch (Throwable th) {
        }
    }

    public static abstract class Hook {
        protected void before(HookParam hookParam) throws Throwable {
        }

        protected void after(HookParam hookParam) throws Throwable {
        }
    }

    public static final class HookParam {
        public Object[] args;
        public Executable method;
        private Object result;
        private boolean resultSet;
        public Object thisObject;

        public Object getResult() {
            return this.result;
        }

        public void setResult(Object obj) {
            this.result = obj;
            this.resultSet = true;
        }

        public boolean hasResult() {
            return this.resultSet;
        }

        public Object getExtra() {
            return null;
        }
    }

    private static XposedInterface.Hooker wrap(final Hook hook) {
        return new XposedInterface.Hooker() { // from class: io.github.huxc573.losenhance.Xp.1
            public Object intercept(XposedInterface.Chain chain) throws Throwable {
                HookParam hookParam = new HookParam();
                hookParam.thisObject = chain.getThisObject();
                hookParam.args = chain.getArgs().toArray(new Object[0]);
                hookParam.method = chain.getExecutable();
                hook.before(hookParam);
                if (!hookParam.resultSet) {
                    hookParam.result = chain.proceed(hookParam.args);
                    hookParam.resultSet = true;
                }
                hook.after(hookParam);
                if (hookParam.resultSet) {
                    return hookParam.result;
                }
                return null;
            }
        };
    }

    public static XposedInterface.HookHandle hook(Executable executable, Hook hook) {
        try {
            executable.setAccessible(true);
        } catch (Throwable th) {
        }
        return api().hook(executable).intercept(wrap(hook));
    }

    public static XposedInterface.HookHandle hookMethod(Executable executable, Hook hook) {
        return hook(executable, hook);
    }

    public static void hookAllMethods(Class<?> cls, String str, Hook hook) {
        for (Method method : cls.getDeclaredMethods()) {
            if (method.getName().equals(str)) {
                try {
                    hook(method, hook);
                } catch (Throwable th) {
                    L.log("hook " + cls.getName() + "." + str + " 失败: " + th);
                }
            }
        }
    }

    public static void hookAllConstructors(Class<?> cls, Hook hook) {
        for (Constructor<?> constructor : cls.getDeclaredConstructors()) {
            try {
                hook(constructor, hook);
            } catch (Throwable th) {
                L.log("hook 构造器 " + cls.getName() + " 失败: " + th);
            }
        }
    }

    public static void findAndHookMethod(Class<?> cls, String str, Object... objArr) {
        int length = objArr.length - 1;
        Object[] objArr2 = new Object[length];
        System.arraycopy(objArr, 0, objArr2, 0, length);
        hook(findMethodExact(cls, str, resolveTypes(objArr2, cls.getClassLoader())), (Hook) objArr[objArr.length - 1]);
    }

    public static void findAndHookMethod(String str, ClassLoader classLoader, String str2, Object... objArr) {
        findAndHookMethod(findClass(str, classLoader), str2, objArr);
    }

    public static final class ClassNotFound extends RuntimeException {
        ClassNotFound(String str, Throwable th) {
            super(str, th);
        }
    }

    public static Class<?> findClass(String str, ClassLoader classLoader) {
        try {
            if (classLoader == null) {
                classLoader = Xp.class.getClassLoader();
            }
            return Class.forName(str, false, classLoader);
        } catch (ClassNotFoundException e) {
            throw new ClassNotFound("找不到类 " + str, e);
        }
    }

    public static Class<?> findClassIfExists(String str, ClassLoader classLoader) {
        try {
            return findClass(str, classLoader);
        } catch (Throwable th) {
            return null;
        }
    }

    public static Method findMethodExact(Class<?> cls, String str, Class<?>... clsArr) {
        String str2 = "E:" + cls.getName() + '#' + str + '(' + describe(clsArr) + ')';
        Method method = METHOD_CACHE.get(str2);
        if (method != null) {
            return method;
        }
        if (METHOD_MISS.contains(str2)) {
            throw new NoSuchMethodError(str2);
        }
        for (Class<?> superclass = cls; superclass != null; superclass = superclass.getSuperclass()) {
            try {
                Method declaredMethod = superclass.getDeclaredMethod(str, clsArr);
                try {
                    declaredMethod.setAccessible(true);
                } catch (Throwable th) {
                }
                METHOD_CACHE.put(str2, declaredMethod);
                return declaredMethod;
            } catch (NoSuchMethodException e) {
            }
        }
        Iterator<Class<?>> it = allInterfaces(cls).iterator();
        while (it.hasNext()) {
            try {
                Method declaredMethod2 = it.next().getDeclaredMethod(str, clsArr);
                try {
                    declaredMethod2.setAccessible(true);
                } catch (Throwable th2) {
                }
                METHOD_CACHE.put(str2, declaredMethod2);
                return declaredMethod2;
            } catch (NoSuchMethodException e2) {
            }
        }
        METHOD_MISS.add(str2);
        throw new NoSuchMethodError(str2);
    }

    private static Class<?>[] resolveTypes(Object[] objArr, ClassLoader classLoader) {
        Class<?>[] clsArr = new Class[objArr.length];
        for (int i = 0; i < objArr.length; i++) {
            Object obj = objArr[i];
            if (obj instanceof Class) {
                clsArr[i] = (Class) obj;
            } else {
                clsArr[i] = findClass(String.valueOf(obj), classLoader);
            }
        }
        return clsArr;
    }

    public static Field findField(Class<?> cls, String str) {
        String str2 = cls.getName() + '#' + str;
        Field field = FIELD_CACHE.get(str2);
        if (field != null) {
            return field;
        }
        if (FIELD_MISS.contains(str2)) {
            throw new NoSuchFieldError(str2);
        }
        while (cls != null) {
            try {
                Field declaredField = cls.getDeclaredField(str);
                try {
                    declaredField.setAccessible(true);
                } catch (Throwable th) {
                }
                FIELD_CACHE.put(str2, declaredField);
                return declaredField;
            } catch (NoSuchFieldException e) {
                cls = cls.getSuperclass();
            }
        }
        FIELD_MISS.add(str2);
        throw new NoSuchFieldError(str2);
    }

    public static Object getObjectField(Object obj, String str) {
        return getFieldValue(str, obj, obj.getClass());
    }

    public static Object getStaticObjectField(Class<?> cls, String str) {
        return getFieldValue(str, null, cls);
    }

    private static Object getFieldValue(String str, Object obj, Class<?> cls) {
        try {
            return findField(cls, str).get(obj);
        } catch (IllegalAccessException e) {
            throw new RuntimeException("读取字段失败 " + cls.getName() + "." + str, e);
        }
    }

    public static void setObjectField(Object obj, String str, Object obj2) {
        try {
            findField(obj.getClass(), str).set(obj, obj2);
        } catch (IllegalAccessException e) {
            throw new RuntimeException("写入字段失败 " + obj.getClass().getName() + "." + str, e);
        }
    }

    public static void setStaticObjectField(Class<?> cls, String str, Object obj) {
        try {
            findField(cls, str).set(null, obj);
        } catch (IllegalAccessException e) {
            throw new RuntimeException("写入静态字段失败 " + cls.getName() + "." + str, e);
        }
    }

    public static Object callMethod(Object obj, String str, Object... objArr) {
        return invoke(findMethodByArgs(obj.getClass(), str, objArr), obj, objArr);
    }

    public static Object callStaticMethod(Class<?> cls, String str, Object... objArr) {
        return invoke(findMethodByArgs(cls, str, objArr), null, objArr);
    }

    public static Object newInstance(Class<?> cls, Object... objArr) {
        Constructor<?> constructor = null;
        for (Constructor<?> constructor2 : cls.getDeclaredConstructors()) {
            Class<?>[] parameterTypes = constructor2.getParameterTypes();
            if (parameterTypes.length == objArr.length) {
                if (matches(parameterTypes, objArr)) {
                    constructor = constructor2;
                    break;
                }
                if (constructor == null) {
                    constructor = constructor2;
                }
            }
        }
        if (constructor == null) {
            throw new NoSuchMethodError(cls.getName() + " 没有匹配的构造器");
        }
        try {
            constructor.setAccessible(true);
            return constructor.newInstance(objArr);
        } catch (InvocationTargetException e) {
            throw asRuntime(e);
        } catch (Throwable th) {
            throw new RuntimeException("构造失败 " + cls.getName(), th);
        }
    }

    private static Object invoke(Method method, Object obj, Object[] objArr) {
        try {
            method.setAccessible(true);
            return method.invoke(obj, objArr);
        } catch (InvocationTargetException e) {
            throw asRuntime(e);
        } catch (Throwable th) {
            if (!Modifier.isStatic(method.getModifiers())) {
                try {
                    return api().getInvoker(method).invoke(obj, objArr);
                } catch (Throwable th2) {
                    throw new RuntimeException("调用失败 " + method.getDeclaringClass().getName() + "." + method.getName(), th);
                }
            }
            throw new RuntimeException("调用失败 " + method.getDeclaringClass().getName() + "." + method.getName(), th);
        }
    }

    private static RuntimeException asRuntime(InvocationTargetException invocationTargetException) {
        Throwable cause = invocationTargetException.getCause();
        Throwable cause2 = invocationTargetException;
        if (cause != null) {
            cause2 = invocationTargetException.getCause();
        }
        if (cause2 instanceof Error) {
            throw ((Error) cause2);
        }
        if (cause2 instanceof RuntimeException) {
            return (RuntimeException) cause2;
        }
        return new RuntimeException(cause2);
    }

    private static Method findMethodByArgs(Class<?> cls, String str, Object[] objArr) {
        String str2 = "A:" + cls.getName() + '#' + str + '(' + describe(objArr) + ')';
        Map<String, Method> map = METHOD_CACHE;
        Method method = map.get(str2);
        if (method != null) {
            return method;
        }
        Set<String> set = METHOD_MISS;
        if (set.contains(str2)) {
            throw new NoSuchMethodError(str2);
        }
        Method methodSearchMethodByArgs = searchMethodByArgs(cls, str, objArr);
        if (methodSearchMethodByArgs != null) {
            map.put(str2, methodSearchMethodByArgs);
            return methodSearchMethodByArgs;
        }
        set.add(str2);
        throw new NoSuchMethodError(str2);
    }

    private static Method searchMethodByArgs(Class<?> cls, String str, Object[] objArr) {
        Method method = null;
        Class<?> superclass = cls;
        while (true) {
            if (superclass != null) {
                for (Method method2 : superclass.getDeclaredMethods()) {
                    if (method2.getName().equals(str) && method2.getParameterTypes().length == objArr.length) {
                        if (matches(method2.getParameterTypes(), objArr)) {
                            return method2;
                        }
                        if (method == null) {
                            method = method2;
                        }
                    }
                }
                superclass = superclass.getSuperclass();
            } else {
                Iterator<Class<?>> it = allInterfaces(cls).iterator();
                while (it.hasNext()) {
                    for (Method method3 : it.next().getDeclaredMethods()) {
                        if (method3.getName().equals(str) && method3.getParameterTypes().length == objArr.length) {
                            if (matches(method3.getParameterTypes(), objArr)) {
                                return method3;
                            }
                            if (method == null) {
                                method = method3;
                            }
                        }
                    }
                }
                return method;
            }
        }
    }

    private static List<Class<?>> allInterfaces(Class<?> cls) {
        ArrayList arrayList = new ArrayList();
        while (cls != null) {
            collect(cls.getInterfaces(), arrayList);
            cls = cls.getSuperclass();
        }
        return arrayList;
    }

    private static void collect(Class<?>[] clsArr, List<Class<?>> list) {
        for (Class<?> cls : clsArr) {
            if (!list.contains(cls)) {
                list.add(cls);
                collect(cls.getInterfaces(), list);
            }
        }
    }

    private static boolean matches(Class<?>[] clsArr, Object[] objArr) {
        for (int i = 0; i < clsArr.length; i++) {
            if (!accepts(clsArr[i], objArr[i])) {
                return false;
            }
        }
        return true;
    }

    private static boolean accepts(Class<?> cls, Object obj) {
        if (obj == null) {
            return !cls.isPrimitive();
        }
        if (cls.isPrimitive()) {
            if (cls == Integer.TYPE) {
                return obj instanceof Integer;
            }
            if (cls == Boolean.TYPE) {
                return obj instanceof Boolean;
            }
            if (cls == Long.TYPE) {
                return obj instanceof Long;
            }
            if (cls == Float.TYPE) {
                return obj instanceof Float;
            }
            if (cls == Double.TYPE) {
                return obj instanceof Double;
            }
            if (cls == Short.TYPE) {
                return obj instanceof Short;
            }
            if (cls == Byte.TYPE) {
                return obj instanceof Byte;
            }
            if (cls == Character.TYPE) {
                return obj instanceof Character;
            }
            return false;
        }
        return cls.isInstance(obj);
    }

    private static String describe(Class<?>[] clsArr) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < clsArr.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            Class<?> cls = clsArr[i];
            sb.append(cls == null ? "null" : cls.getName());
        }
        return sb.toString();
    }

    private static String describe(Object[] objArr) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < objArr.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            Object obj = objArr[i];
            sb.append(obj == null ? "null" : obj.getClass().getName());
        }
        return sb.toString();
    }
}
