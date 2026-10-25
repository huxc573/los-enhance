package io.github.huxc573.losenhance;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/* JADX INFO: loaded from: classes.dex */
public final class FolderBg {
    private static final String FOLDER_ICON = "com.android.launcher3.folder.FolderIcon";
    private static final String TAG = "LOSEnhance: ";
    private static final Map<Object, Boolean> sSeen = new WeakHashMap();
    private static final Map<Object, Boolean> sDumped = new WeakHashMap();
    private static final Map<Object, Boolean> sPbSeen = new WeakHashMap();
    private static final Map<Object, Integer> sOrigAlpha = new WeakHashMap();
    private static final Map<Object, Integer> sOrigColor = new WeakHashMap();
    private static final Map<Object, Integer> sApplyCount = Collections.synchronizedMap(new WeakHashMap());
    private static final Map<Class<?>, List<Field>> sFields = new HashMap();

    private FolderBg() {
    }

    public static void install(ClassLoader classLoader) {
        boolean z;
        try {
            Class<?> clsFindClass = Xp.findClass(FOLDER_ICON, classLoader);
            Xp.Hook hook = new Xp.Hook() { // from class: io.github.huxc573.losenhance.FolderBg.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        FolderBg.apply(hookParam.thisObject, hookParam.method.getName());
                    } catch (Throwable th) {
                        FolderBg.log("folderbg: apply fail: " + th);
                    }
                }
            };
            Xp.hookAllConstructors(clsFindClass, hook);
            StringBuilder sb = new StringBuilder();
            for (Method method : clsFindClass.getDeclaredMethods()) {
                String name = method.getName();
                if (method.getParameterTypes().length == 0 && ("onFinishInflate".equals(name) || "onAttachedToWindow".equals(name) || "updateFolderName".equals(name))) {
                    try {
                        Xp.hookAllMethods(clsFindClass, name, hook);
                        sb.append(name).append(',');
                    } catch (Throwable th) {
                    }
                }
            }
            log("folderbg: hooked com.android.launcher3.folder.FolderIcon methods=" + ((Object) sb));
            Class<?> clsFindClassIfExists = Xp.findClassIfExists("com.android.launcher3.folder.PreviewBackground", classLoader);
            if (clsFindClassIfExists != null) {
                Xp.Hook hook2 = new Xp.Hook() { // from class: io.github.huxc573.losenhance.FolderBg.2
                    @Override // io.github.huxc573.losenhance.Xp.Hook
                    protected void before(Xp.HookParam hookParam) {
                        try {
                            FolderBg.forceTransparent(hookParam.thisObject);
                        } catch (Throwable th2) {
                        }
                    }
                };
                int i = 0;
                for (Method method2 : clsFindClassIfExists.getDeclaredMethods()) {
                    Class<?>[] parameterTypes = method2.getParameterTypes();
                    int length = parameterTypes.length;
                    int i2 = 0;
                    while (true) {
                        if (i2 < length) {
                            if (parameterTypes[i2] != Canvas.class) {
                                i2++;
                            } else {
                                z = true;
                                break;
                            }
                        } else {
                            z = false;
                            break;
                        }
                    }
                    if (z) {
                        try {
                            Xp.hookAllMethods(clsFindClassIfExists, method2.getName(), hook2);
                            i++;
                        } catch (Throwable th2) {
                        }
                    }
                }
                log("folderbg: hooked PreviewBackground canvasMethods=" + i);
            }
        } catch (Throwable th3) {
            log("folderbg: cannot hook com.android.launcher3.folder.FolderIcon: " + th3);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean forceTransparent(Object obj) {
        Object obj2;
        boolean z = false;
        if (obj == null) {
            return false;
        }
        int iFolderBgAlpha255 = Config.folderBgAlpha255();
        for (Field field : introspect(obj.getClass())) {
            try {
                obj2 = field.get(obj);
            } catch (Throwable th) {
                obj2 = null;
            }
            if (obj2 instanceof Integer) {
                int iIntValue = ((Integer) obj2).intValue();
                if ((iIntValue >>> 24) != 0) {
                    if (iFolderBgAlpha255 < 255) {
                        iIntValue &= 16777215;
                    }
                    try {
                        field.set(obj, Integer.valueOf(iIntValue));
                    } catch (Throwable th) {
                    }
                    z = true;
                }
            } else if (obj2 instanceof Paint) {
                Paint paint = (Paint) obj2;
                int color = paint.getColor();
                int i = iFolderBgAlpha255 >= 255 ? color : color & 16777215;
                if (color != i) {
                    paint.setColor(i);
                    z = true;
                }
            }
        }
        return z;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void apply(final Object obj, String str) {
        int iIntValue;
        boolean drawableAlpha;
        if (!(obj instanceof View)) {
            return;
        }
        View view = (View) obj;
        Map<Object, Integer> map = sApplyCount;
        synchronized (map) {
            Integer num = map.get(obj);
            iIntValue = (num == null ? 0 : num.intValue()) + 1;
            map.put(obj, Integer.valueOf(iIntValue));
        }
        if (iIntValue > 3) {
            return;
        }
        Map<Object, Boolean> map2 = sDumped;
        if (!map2.containsKey(obj)) {
            map2.put(obj, Boolean.TRUE);
            dumpAll(obj, view);
            try {
                view.post(new Runnable() { // from class: io.github.huxc573.losenhance.FolderBg.3
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            FolderBg.apply(obj, "post");
                        } catch (Throwable th) {
                            FolderBg.log("folderbg: post apply fail: " + th);
                        }
                    }
                });
            } catch (Throwable th) {
            }
        }
        int iFolderBgAlpha255 = Config.folderBgAlpha255();
        StringBuilder sb = new StringBuilder();
        Drawable drawableAsDrawable = asDrawable(field(obj, "mBackground"));
        if (drawableAsDrawable == null) {
            drawableAsDrawable = view.getBackground();
        }
        if (drawableAsDrawable != null) {
            drawableAlpha = setDrawableAlpha(drawableAsDrawable, iFolderBgAlpha255) | false;
            sb.append("self=").append(drawableAsDrawable.getClass().getSimpleName()).append('@').append(drawableAsDrawable.getAlpha());
        } else {
            sb.append("self=none");
            drawableAlpha = false;
        }
        boolean zPaintChildren = paintChildren(view, iFolderBgAlpha255, sb, 0) | drawableAlpha;
        Object objField = field(obj, "mBackground");
        if (objField == null) {
            objField = field(obj, "mPreviewBackground");
        }
        if (objField != null && !(objField instanceof Drawable)) {
            zPaintChildren |= handlePreviewBg(objField, iFolderBgAlpha255, sb);
        }
        Map<Object, Boolean> map3 = sSeen;
        if (map3.get(obj) == null || zPaintChildren) {
            map3.put(obj, Boolean.TRUE);
            log("folderbg: " + str + " want=" + iFolderBgAlpha255 + " changed=" + zPaintChildren + " " + ((Object) sb));
        }
    }

    private static boolean paintChildren(View view, int i, StringBuilder sb, int i2) {
        if (i2 > 3 || !(view instanceof ViewGroup)) {
            return false;
        }
        ViewGroup viewGroup = (ViewGroup) view;
        boolean zPaintChildren = false;
        for (int i3 = 0; i3 < viewGroup.getChildCount(); i3++) {
            View childAt = viewGroup.getChildAt(i3);
            Drawable background = childAt.getBackground();
            if (background != null) {
                zPaintChildren |= setDrawableAlpha(background, i);
                sb.append(" child[").append(i2).append('/').append(i3).append("]=").append(childAt.getClass().getSimpleName()).append('/').append(background.getClass().getSimpleName()).append('@').append(background.getAlpha());
            }
            if (childAt instanceof ViewGroup) {
                zPaintChildren |= paintChildren((ViewGroup) childAt, i, sb, i2 + 1);
            }
        }
        return zPaintChildren;
    }

    private static boolean handlePreviewBg(Object obj, int i, StringBuilder sb) {
        Object obj2;
        Map<Object, Boolean> map = sPbSeen;
        if (map.get(obj) == null) {
            map.put(obj, Boolean.TRUE);
            log("folderbg: previewbg " + dumpObject(obj));
        }
        Iterator<Field> it = introspect(obj.getClass()).iterator();
        boolean z = false;
        while (true) {
            boolean z2 = true;
            if (!it.hasNext()) {
                break;
            }
            Field next = it.next();
            try {
                obj2 = next.get(obj);
            } catch (Throwable th) {
                obj2 = null;
            }
            if (obj2 instanceof Integer) {
                int iIntValue = ((Integer) obj2).intValue();
                if ((iIntValue >>> 24) != 0) {
                    int i2 = i >= 255 ? iIntValue : iIntValue & 16777215;
                    try {
                        next.set(obj, Integer.valueOf(i2));
                        try {
                            sb.append(" pb.").append(next.getName()).append("=0x").append(Integer.toHexString(iIntValue)).append("->0x").append(Integer.toHexString(i2));
                        } catch (Throwable th2) {
                            z = true;
                            sb.append(" pb.").append(next.getName()).append("(readonly)");
                            z2 = z;
                        }
                    } catch (Throwable th3) {
                    }
                    z = z2;
                }
            } else if (obj2 instanceof Paint) {
                Paint paint = (Paint) obj2;
                int color = paint.getColor();
                int i3 = i >= 255 ? color : 16777215 & color;
                if (color != i3) {
                    paint.setColor(i3);
                    sb.append(" paint.").append(next.getName()).append("->a").append(paint.getAlpha());
                    z = true;
                }
            }
        }
        if (obj instanceof View) {
            View view = (View) obj;
            Drawable background = view.getBackground();
            if (background != null) {
                boolean drawableAlpha = z | setDrawableAlpha(background, i);
                sb.append(" pbViewBg=").append(background.getClass().getSimpleName()).append('@').append(background.getAlpha());
                return drawableAlpha;
            }
            if (i == 0) {
                try {
                    view.setBackgroundColor(0);
                    try {
                        sb.append(" pbViewBg=transparent");
                        return true;
                    } catch (Throwable th4) {
                        return true;
                    }
                } catch (Throwable th5) {
                    return z;
                }
            }
            return z;
        }
        return z;
    }

    private static String dumpObject(Object obj) {
        Object obj2;
        StringBuilder sb = new StringBuilder(obj.getClass().getName());
        for (Class<?> superclass = obj.getClass(); superclass != null && superclass != Object.class; superclass = superclass.getSuperclass()) {
            for (Field field : superclass.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    obj2 = field.get(obj);
                } catch (Throwable th) {
                    obj2 = null;
                }
                sb.append(' ').append(field.getName()).append(':').append(field.getType().getSimpleName());
                if (obj2 != null) {
                    if (obj2 instanceof Integer) {
                        sb.append("(0x").append(Integer.toHexString(((Integer) obj2).intValue())).append(')');
                    } else if (obj2 instanceof Paint) {
                        sb.append("(color=0x").append(Integer.toHexString(((Paint) obj2).getColor())).append(')');
                    } else if (obj2 instanceof Drawable) {
                        sb.append('@').append(obj2.getClass().getSimpleName());
                    } else if ((obj2 instanceof Float) || (obj2 instanceof Boolean)) {
                        sb.append('(').append(obj2).append(')');
                    } else {
                        sb.append('=').append(obj2.getClass().getSimpleName());
                    }
                }
            }
        }
        return sb.toString();
    }

    private static boolean setDrawableAlpha(Drawable drawable, int i) {
        try {
            drawable.mutate();
        } catch (Throwable th) {
        }
        Map<Object, Integer> map = sOrigAlpha;
        Integer numValueOf = map.get(drawable);
        if (numValueOf == null) {
            map.put(drawable, Integer.valueOf(drawable.getAlpha()));
            numValueOf = Integer.valueOf(drawable.getAlpha());
        }
        int iIntValue = i >= 255 ? numValueOf.intValue() : (numValueOf.intValue() * i) / 255;
        if (drawable.getAlpha() != iIntValue) {
            drawable.setAlpha(iIntValue);
            return true;
        }
        return false;
    }

    private static Drawable asDrawable(Object obj) {
        if (obj instanceof Drawable) {
            return (Drawable) obj;
        }
        return null;
    }

    private static void dumpAll(Object obj, View view) {
        Object obj2;
        StringBuilder sb = new StringBuilder();
        Class<?> superclass = obj.getClass();
        while (true) {
            if (superclass == null || superclass == Object.class) {
                break;
            }
            for (Field field : superclass.getDeclaredFields()) {
                String simpleName = field.getType().getSimpleName();
                if (simpleName.contains("Drawable") || simpleName.contains("Background") || simpleName.contains("Preview") || simpleName.contains("Color") || simpleName.contains("View")) {
                    try {
                        field.setAccessible(true);
                        obj2 = field.get(obj);
                    } catch (Throwable th) {
                        obj2 = null;
                    }
                    sb.append(field.getName()).append(':').append(simpleName);
                    if (obj2 != null) {
                        sb.append('=').append(obj2.getClass().getSimpleName());
                        if (obj2 instanceof Drawable) {
                            sb.append("@alpha").append(((Drawable) obj2).getAlpha());
                        } else if (obj2 instanceof Integer) {
                            sb.append("(0x").append(Integer.toHexString(((Integer) obj2).intValue())).append(')');
                        }
                    }
                    sb.append(' ');
                }
            }
            superclass = superclass.getSuperclass();
        }
        log("folderbg: fields " + ((Object) sb));
        StringBuilder sb2 = new StringBuilder();
        collectKids(view, sb2, 0);
        log("folderbg: children " + ((Object) sb2));
    }

    private static void collectKids(View view, StringBuilder sb, int i) {
        String str;
        if (i > 3 || !(view instanceof ViewGroup)) {
            return;
        }
        ViewGroup viewGroup = (ViewGroup) view;
        for (int i2 = 0; i2 < viewGroup.getChildCount(); i2++) {
            View childAt = viewGroup.getChildAt(i2);
            StringBuilder sbAppend = sb.append(i).append('/').append(i2).append(':').append(childAt.getClass().getSimpleName()).append(" bg=");
            if (childAt.getBackground() == null) {
                str = "null";
            } else {
                str = childAt.getBackground().getClass().getSimpleName() + "@alpha" + childAt.getBackground().getAlpha();
            }
            sbAppend.append(str).append(" vis=").append(childAt.getVisibility()).append(' ');
            collectKids(childAt, sb, i + 1);
        }
    }

    private static Object field(Object obj, String str) {
        try {
            Field declaredField = obj.getClass().getDeclaredField(str);
            declaredField.setAccessible(true);
            return declaredField.get(obj);
        } catch (Throwable th) {
            try {
                return Xp.getObjectField(obj, str);
            } catch (Throwable th2) {
                return null;
            }
        }
    }

    private static boolean setField(Object obj, String str, Object obj2) {
        try {
            Field declaredField = obj.getClass().getDeclaredField(str);
            declaredField.setAccessible(true);
            declaredField.set(obj, obj2);
            return true;
        } catch (Throwable th) {
            try {
                Xp.setObjectField(obj, str, obj2);
                return true;
            } catch (Throwable th2) {
                return false;
            }
        }
    }

    private static List<Field> introspect(Class<?> cls) {
        List<Field> arrayList;
        Map<Class<?>, List<Field>> map = sFields;
        synchronized (map) {
            arrayList = map.get(cls);
            if (arrayList == null) {
                arrayList = new ArrayList<>();
                for (Class<?> superclass = cls; superclass != null && superclass != Object.class; superclass = superclass.getSuperclass()) {
                    for (Field field : superclass.getDeclaredFields()) {
                        try {
                            field.setAccessible(true);
                        } catch (Throwable th) {
                        }
                        arrayList.add(field);
                    }
                }
                sFields.put(cls, arrayList);
            }
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String str) {
        try {
            L.log(TAG + str);
        } catch (Throwable th) {
        }
    }
}
