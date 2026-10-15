package io.github.huxc573.losenhance;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.media.MediaScannerConnection;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;

/* JADX INFO: loaded from: classes.dex */
public final class RecentsLock {
    private static final String ACTIONS_BTN_TAG = "losenhance_clearall_btn";
    private static final String BADGE_TAG = "losenhance_lock_badge";
    static final String BG_REQ_NAME = "losenhance_bg_req.txt";
    private static final String LOCK_FILE = "losenhance_task_locks.txt";
    private static final String LOCK_MIRROR_KEY = "locklist_mirror";
    private static final String LOG_FILE = "losenhance.log";
    private static final long LONGPRESS_MS = 500;
    private static final String TAG = "LOSEnhance: ";
    private static ClassLoader sCl;
    private static Context sCtx;
    private static WeakReference<Object> sLauncherRef;
    private static volatile boolean sLockFilterActive;
    private static Context sModCtx;
    private static Object sProxy;
    private static Runnable sTouchRunnable;
    private static final Object ITEM_TAG = new Object();
    private static final Object CLEAR_TAG = new Object();
    private static final boolean DEBUG_TREE = false;
    private static volatile boolean sInOptions = DEBUG_TREE;
    private static final Set<String> sLocks = new HashSet();
    private static boolean sLoaded = DEBUG_TREE;
    private static long sLongPressGuardUntil = 0;
    private static boolean sTouchLongFired = DEBUG_TREE;
    private static final Map<Object, Object> sTaskCache = new WeakHashMap();
    private static final Map<Object, Object> sPkgCache = Collections.synchronizedMap(new WeakHashMap());
    private static final Map<Object, Integer> sPkgTries = Collections.synchronizedMap(new WeakHashMap());
    private static final Object PKG_UNKNOWN = new Object();
    private static final Map<Object, String> sBadgeMark = Collections.synchronizedMap(new WeakHashMap());
    private static final Set<Object> sBadgePending = new HashSet();
    private static final Handler sMain = new Handler(Looper.getMainLooper());
    private static final Map<Integer, String> sTaskIdPkg = Collections.synchronizedMap(new HashMap());
    private static final Map<Object, Boolean> sLiveTaskViews = new WeakHashMap();
    private static final Map<String, String> sLabelPkgCache = Collections.synchronizedMap(new HashMap());

    private RecentsLock() {
    }

    public static void install(ClassLoader classLoader) {
        sCl = classLoader;
        hookSystemUiProxy(classLoader);
        hookApplicationContext(classLoader);
        hookMenu("com.android.quickstep.views.TaskMenuView", classLoader);
        hookMenu("com.android.quickstep.views.TaskMenuViewWithArrow", classLoader);
        hookDesktopOptions(classLoader);
        hookAfterPopulate("com.android.quickstep.views.TaskMenuView", "populateAndLayoutMenu", classLoader);
        hookAfterPopulate("com.android.quickstep.views.TaskMenuViewWithArrow", "populateMenu", classLoader);
        hookCanRemoveTaskView(classLoader);
        hookClearAll(classLoader);
        hookClearAllButtonLongPress(classLoader);
        hookTaskView(classLoader);
        hookOverviewActions(classLoader);
        hookLockReceiver(classLoader);
        hookLockProbe(classLoader);
        dumpLockMethods(classLoader);
    }

    private static void hookAfterPopulate(String str, final String str2, ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass(str, classLoader), str2, new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        RecentsLock.fallbackInject(hookParam.thisObject);
                    } catch (Throwable th) {
                        RecentsLock.log("fallback " + str2 + ": " + th);
                    }
                }
            });
            log("hooked " + str + "." + str2);
        } catch (Throwable th) {
            log("cannot hook " + str + "." + str2 + ": " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void fallbackInject(Object obj) {
        ViewGroup viewGroupOptionLayout;
        View childAt;
        if (!Config.lockEnabled() || !(obj instanceof View) || (viewGroupOptionLayout = optionLayout(obj)) == null || viewGroupOptionLayout.getChildCount() == 0 || alreadyInjected(viewGroupOptionLayout)) {
            return;
        }
        int i = 0;
        while (true) {
            if (i >= viewGroupOptionLayout.getChildCount()) {
                childAt = null;
                break;
            }
            childAt = viewGroupOptionLayout.getChildAt(i);
            TextView textView = (TextView) findChild(childAt, TextView.class);
            if (textView != null && textView.getText() != null) {
                String string = textView.getText().toString();
                if (string.contains("截屏") || string.contains("截图") || string.toLowerCase().contains("screenshot")) {
                    break;
                }
            }
            i++;
        }
        if (childAt == null) {
            childAt = viewGroupOptionLayout.getChildAt(viewGroupOptionLayout.getChildCount() - 1);
        }
        inject(obj, viewGroupOptionLayout, childAt, viewGroupOptionLayout.indexOfChild(childAt) + 1);
        normalizeOrder(viewGroupOptionLayout);
        log("lock item injected (fallback) anchorText=" + textOf(childAt) + " children=" + viewGroupOptionLayout.getChildCount());
    }

    private static String textOf(View view) {
        TextView textView = (TextView) findChild(view, TextView.class);
        return (textView == null || textView.getText() == null) ? "?" : textView.getText().toString();
    }

    private static void inject(Object obj, ViewGroup viewGroup, View view, int i) {
        String strTaskPackage;
        View viewBuildLockItem;
        if (alreadyInjected(viewGroup) || (viewBuildLockItem = buildLockItem((View) obj, view, (strTaskPackage = taskPackage(obj)))) == null) {
            return;
        }
        if (i < 0 || i > viewGroup.getChildCount()) {
            i = viewGroup.getChildCount();
        }
        viewGroup.addView(viewBuildLockItem, i);
        viewGroup.requestLayout();
        log("lock item injected at " + i + " after " + textOf(view) + "; pkg=" + strTaskPackage + " locked=" + isLocked(strTaskPackage));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void reconcileLocks() {
        try {
            if (!Config.lockEnabled()) {
                return;
            }
            new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.2
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        if (!Config.lockUnrestricted()) {
                            RecentsLock.log("reconcileLocks: 开关已关，跳过");
                            return;
                        }
                        Set setBgSnapshot = RecentsLock.bgSnapshot();
                        RecentsLock.log("locks reconciled with battery whitelist: " + setBgSnapshot.size() + " " + setBgSnapshot);
                        RecentsLock.writeBgRequest();
                    } catch (Throwable th) {
                        RecentsLock.log("reconcileLocks run: " + th);
                    }
                }
            }).start();
        } catch (Throwable th) {
            log("reconcileLocks: " + th);
        }
    }

    private static void hookDesktopOptions(final ClassLoader classLoader) {
        try {
            Class<?> clsFindClass = Xp.findClass("com.android.launcher3.views.OptionsPopupView", classLoader);
            Xp.hookAllMethods(clsFindClass, "getOptions", new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.3
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    Context context;
                    if (!RecentsLock.sInOptions) {
                        boolean unused = RecentsLock.sInOptions = true;
                        try {
                            Object result = hookParam.getResult();
                            String name = "null";
                            if (result instanceof List) {
                                List list = (List) result;
                                if (!(hookParam.thisObject instanceof View)) {
                                    context = null;
                                } else {
                                    context = ((View) hookParam.thisObject).getContext();
                                }
                                if (context == null && hookParam.args != null) {
                                    for (Object obj : hookParam.args) {
                                        if (obj instanceof View) {
                                            context = ((View) obj).getContext();
                                        } else if (obj instanceof Context) {
                                            context = (Context) obj;
                                        }
                                        if (context != null) {
                                            break;
                                        }
                                    }
                                }
                                if (context == null) {
                                    context = RecentsLock.sCtx;
                                }
                                StringBuilder sbAppend = new StringBuilder().append("lock option entry: ctx=").append(context == null ? "null" : context.getClass().getSimpleName()).append(" this=");
                                if (hookParam.thisObject != null) {
                                    name = hookParam.thisObject.getClass().getSimpleName();
                                }
                                RecentsLock.log(sbAppend.append(name).append(" args=").append(hookParam.args == null ? 0 : hookParam.args.length).append(" size=").append(list.size()).toString());
                                RecentsLock.addLockOption(list, context, RecentsLock.sCl, classLoader);
                            } else {
                                StringBuilder sbAppend2 = new StringBuilder().append("desktop options result: ");
                                if (result != null) {
                                    name = result.getClass().getName();
                                }
                                RecentsLock.log(sbAppend2.append(name).toString());
                            }
                        } catch (Throwable th) {
                            try {
                                RecentsLock.log("desktop options after: " + th);
                            } finally {
                                boolean unused2 = RecentsLock.sInOptions = RecentsLock.DEBUG_TREE;
                            }
                        }
                    }
                }
            });
            Xp.hookAllMethods(clsFindClass, "assignMarginsAndBackgrounds", new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.4
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        RecentsLock.dumpPopupItems(hookParam.thisObject);
                    } catch (Throwable th) {
                        RecentsLock.log("desktop margins hook: " + th);
                    }
                }
            });
            Xp.hookAllConstructors(clsFindClass, new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.5
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        if (hookParam.thisObject instanceof View) {
                            RecentsLock.scheduleTreeDump((View) hookParam.thisObject, 300);
                            RecentsLock.scheduleTreeDump((View) hookParam.thisObject, 1500);
                        }
                    } catch (Throwable th) {
                        RecentsLock.log("desktop ctor probe: " + th);
                    }
                }
            });
            log("hooked desktop OptionsPopupView (read-only probe)");
        } catch (Throwable th) {
            log("cannot hook desktop OptionsPopupView: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void addLockOption(List list, Context context, ClassLoader classLoader, ClassLoader classLoader2) {
        Drawable drawable;
        int identifier;
        int i;
        String str;
        View.OnLongClickListener onLongClickListener;
        String str2;
        int[] iArr;
        String str3 = " ints=";
        String str4 = "popup";
        String str5 = "app";
        String str6 = "ok";
        if (context != null) {
            try {
                if (Config.lockEntryMenu()) {
                    Class<?> clsFindClass = Xp.findClass("com.android.launcher3.views.OptionsPopupView$OptionItem", classLoader2);
                    Object[] enumConstants = Xp.findClass("com.android.launcher3.logging.StatsLogManager$LauncherEvent", classLoader2).getEnumConstants();
                    int length = enumConstants.length;
                    int i2 = 0;
                    Object obj = null;
                    while (i2 < length) {
                        Object obj2 = enumConstants[i2];
                        Object[] objArr = enumConstants;
                        String str7 = str4;
                        if ("IGNORE".equals(((Enum) obj2).name())) {
                            obj = obj2;
                        }
                        i2++;
                        enumConstants = objArr;
                        str4 = str7;
                    }
                    String str8 = str4;
                    if (obj == null) {
                        log("lock option: IGNORE 枚举找不到");
                        return;
                    }
                    try {
                        drawable = context.getDrawable(context.getResources().getIdentifier("ic_lock", "drawable", "com.android.launcher3"));
                    } catch (Throwable th) {
                        drawable = null;
                    }
                    if (drawable == null) {
                        try {
                            Context contextCreatePackageContext = context.createPackageContext("io.github.huxc573.losenhance", 0);
                            int identifier2 = contextCreatePackageContext.getResources().getIdentifier("ic_lock_fg", "drawable", "io.github.huxc573.losenhance");
                            if (identifier2 != 0) {
                                drawable = contextCreatePackageContext.getDrawable(identifier2);
                            }
                        } catch (Throwable th2) {
                        }
                    }
                    int i3 = android.R.drawable.ic_lock_idle_lock;
                    if (drawable == null) {
                        drawable = context.getDrawable(android.R.drawable.ic_lock_idle_lock);
                    }
                    try {
                        identifier = context.getResources().getIdentifier("ic_lock", "drawable", "com.android.launcher3");
                    } catch (Throwable th3) {
                        identifier = 0;
                    }
                    if (identifier != 0) {
                        i3 = identifier;
                    }
                    Constructor<?> constructor = null;
                    for (Constructor<?> constructor2 : clsFindClass.getDeclaredConstructors()) {
                        Class<?>[] parameterTypes = constructor2.getParameterTypes();
                        if (parameterTypes.length == 5 && parameterTypes[1] == Integer.TYPE && parameterTypes[2] == Integer.TYPE && parameterTypes[3].isInstance(obj)) {
                            constructor = constructor2;
                        }
                    }
                    if (constructor == null) {
                        log("lock option: OptionItem 没有匹配的构造器");
                        return;
                    }
                    constructor.setAccessible(true);
                    View.OnLongClickListener onLongClickListener2 = new View.OnLongClickListener() { // from class: io.github.huxc573.losenhance.RecentsLock.6
                        @Override // android.view.View.OnLongClickListener
                        public boolean onLongClick(View view) {
                            RecentsLock.log("menu lock item: clicked");
                            RecentsLock.lockScreenNative(view.getContext(), RecentsLock.sCl);
                            return true;
                        }
                    };
                    Context[] contextArr = {context, sCtx};
                    int[][] iArr2 = {new int[]{i3, android.R.string.ok}, new int[]{android.R.string.ok, i3}};
                    Object obj3 = null;
                    int i4 = 0;
                    while (true) {
                        if (i4 >= 2) {
                            i = 0;
                            break;
                        }
                        Context context2 = contextArr[i4];
                        if (obj3 != null) {
                            i = 0;
                            break;
                        }
                        Object objNewInstance = obj3;
                        int i5 = 0;
                        while (true) {
                            str = str5;
                            if (i5 >= 2) {
                                onLongClickListener = onLongClickListener2;
                                str2 = str6;
                                obj3 = objNewInstance;
                                break;
                            }
                            iArr = iArr2[i5];
                            str2 = str6;
                            try {
                                Object[] objArr2 = new Object[5];
                                objArr2[0] = context2;
                                objArr2[1] = Integer.valueOf(iArr[0]);
                                try {
                                    objArr2[2] = Integer.valueOf(iArr[1]);
                                    try {
                                        objArr2[3] = obj;
                                        objArr2[4] = onLongClickListener2;
                                        objNewInstance = constructor.newInstance(objArr2);
                                        onLongClickListener = onLongClickListener2;
                                        try {
                                            log("lock option: ctor OK ctx=" + (context2 == context ? str8 : str) + str3 + iArr[0] + "," + iArr[1]);
                                            obj3 = objNewInstance;
                                            break;
                                        } catch (Throwable th4) {
                                            th = th4;
                                            if (th instanceof InvocationTargetException) {
                                                th = ((InvocationTargetException) th).getCause();
                                            }
                                            log("lock option: ctor fail ctx=" + (context2 == context ? str8 : str) + str3 + iArr[0] + "," + iArr[1] + " -> " + th);
                                            i5++;
                                            str5 = str;
                                            str6 = str2;
                                            onLongClickListener2 = onLongClickListener;
                                            str3 = str3;
                                        }
                                    } catch (Throwable th5) {
                                        th = th5;
                                        onLongClickListener = onLongClickListener2;
                                    }
                                } catch (Throwable th6) {
                                    th = th6;
                                    onLongClickListener = onLongClickListener2;
                                }
                            } catch (Throwable th7) {
                                th = th7;
                                onLongClickListener = onLongClickListener2;
                            }
                            log("lock option: ctor fail ctx=" + (context2 == context ? str8 : str) + str3 + iArr[0] + "," + iArr[1] + " -> " + th);
                            i5++;
                            str5 = str;
                            str6 = str2;
                            onLongClickListener2 = onLongClickListener;
                            str3 = str3;
                        }
                        i4++;
                        str5 = str;
                        str6 = str2;
                        onLongClickListener2 = onLongClickListener;
                        str3 = str3;
                    }
                    if (obj3 == null) {
                        log("lock option: 所有构造组合都失败，放弃注入");
                        return;
                    }
                    log("lock option fields: label=" + (setOptionField(obj3, "label", "一键锁屏") ? str6 : "fail") + " icon=" + (setOptionField(obj3, "icon", drawable) ? str6 : "fail"));
                    int size = list.size();
                    for (int i6 = i; i6 < list.size(); i6++) {
                        CharSequence charSequenceItemLabel = itemLabel(list.get(i6));
                        if (charSequenceItemLabel != null && charSequenceItemLabel.toString().contains("应用列表")) {
                            size = i6 + 1;
                            break;
                        }
                    }
                    if (size == list.size()) {
                        for (int i7 = i; i7 < list.size(); i7++) {
                            CharSequence charSequenceItemLabel2 = itemLabel(list.get(i7));
                            if (charSequenceItemLabel2 != null && charSequenceItemLabel2.toString().contains("主屏幕设置")) {
                                size = i7;
                                break;
                            }
                        }
                    }
                    list.add(size, obj3);
                    log("lock option injected at " + size + "/" + list.size() + " label=[" + ((Object) itemLabel(obj3)) + "] " + objBrief(itemIcon(obj3)));
                    return;
                }
            } catch (Throwable th8) {
                log("lock option inject failed: " + th8);
                return;
            }
        }
        log("lock option skip: ctx=" + (context == null ? "null" : "ok") + " enabled=" + Config.lockEntryMenu());
    }

    private static boolean setOptionField(Object obj, String str, Object obj2) {
        try {
            Field declaredField = obj.getClass().getDeclaredField(str);
            declaredField.setAccessible(true);
            declaredField.set(obj, obj2);
            return true;
        } catch (Throwable th) {
            log("setOptionField " + str + " failed: " + th);
            return DEBUG_TREE;
        }
    }

    private static CharSequence itemLabel(Object obj) {
        try {
            Field declaredField = obj.getClass().getDeclaredField("label");
            declaredField.setAccessible(true);
            Object obj2 = declaredField.get(obj);
            if (obj2 instanceof CharSequence) {
                return (CharSequence) obj2;
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    private static Object itemIcon(Object obj) {
        try {
            Field declaredField = obj.getClass().getDeclaredField("icon");
            declaredField.setAccessible(true);
            return declaredField.get(obj);
        } catch (Throwable th) {
            return null;
        }
    }

    private static void introspectOption(Object obj) {
        Object obj2;
        try {
            Class<?> cls = obj.getClass();
            log("optintro class=" + cls.getName() + " super=" + (cls.getSuperclass() == null ? "-" : cls.getSuperclass().getName()) + " isView=" + (obj instanceof View));
            for (Field field : cls.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    obj2 = field.get(obj);
                } catch (Throwable th) {
                    obj2 = "<" + th.getClass().getSimpleName() + ">";
                }
                log("optintro field " + field.getName() + " : " + field.getType().getName() + " = " + objBrief(obj2));
            }
            for (Constructor<?> constructor : cls.getDeclaredConstructors()) {
                StringBuilder sb = new StringBuilder();
                for (Class<?> cls2 : constructor.getParameterTypes()) {
                    sb.append(cls2.getName()).append(", ");
                }
                log("optintro ctor(" + ((Object) sb) + ")");
            }
        } catch (Throwable th2) {
            log("optintro: " + th2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void scheduleTreeDump(final View view, int i) {
        view.postDelayed(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.7
            @Override // java.lang.Runnable
            public void run() {
                try {
                    StringBuilder sb = new StringBuilder();
                    RecentsLock.dumpTreeDetailed(view, 0, sb, new int[]{0});
                    StringBuilder sbAppend = new StringBuilder().append("desktop popup tree @").append(view.isShown() ? "shown" : "hidden").append(" children=");
                    View view2 = view;
                    RecentsLock.log(sbAppend.append(view2 instanceof ViewGroup ? ((ViewGroup) view2).getChildCount() : -1).append("\n").append((Object) sb).toString());
                } catch (Throwable th) {
                    RecentsLock.log("popup tree dump: " + th);
                }
            }
        }, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void dumpTreeDetailed(View view, int i, StringBuilder sb, int[] iArr) {
        if (view == null || i > 7) {
            return;
        }
        int i2 = iArr[0];
        if (i2 > 70) {
            return;
        }
        iArr[0] = i2 + 1;
        for (int i3 = 0; i3 < i; i3++) {
            sb.append("  ");
        }
        sb.append(view.getClass().getSimpleName());
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            StringBuilder sbAppend = sb.append(" text=\"");
            if (text == null) {
                text = "";
            }
            sbAppend.append(text).append('\"');
        }
        sb.append(" vis=").append(view.getVisibility());
        sb.append(' ').append(view.getWidth()).append('x').append(view.getHeight());
        if (view.getId() != -1) {
            try {
                sb.append(" id=").append(view.getResources().getResourceEntryName(view.getId()));
            } catch (Throwable th) {
            }
        }
        Drawable background = view.getBackground();
        if (background != null) {
            sb.append(" bg=").append(background.getClass().getSimpleName());
        }
        sb.append('\n');
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i4 = 0; i4 < viewGroup.getChildCount(); i4++) {
                dumpTreeDetailed(viewGroup.getChildAt(i4), i + 1, sb, iArr);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void dumpPopupItems(Object obj) {
        if (!(obj instanceof View)) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        collectTexts((View) obj, 0, sb, new int[]{0});
        log("desktop popup items:\n" + ((Object) sb));
    }

    private static void collectTexts(View view, int i, StringBuilder sb, int[] iArr) {
        if (view == null || i > 8) {
            return;
        }
        int i2 = iArr[0];
        if (i2 > 80) {
            return;
        }
        iArr[0] = i2 + 1;
        for (int i3 = 0; i3 < i; i3++) {
            sb.append("  ");
        }
        sb.append(view.getClass().getSimpleName());
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            StringBuilder sbAppend = sb.append('\"');
            if (text == null) {
                text = "";
            }
            sbAppend.append(text).append('\"');
        }
        sb.append('\n');
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i4 = 0; i4 < viewGroup.getChildCount(); i4++) {
                collectTexts(viewGroup.getChildAt(i4), i + 1, sb, iArr);
            }
        }
    }

    private static String objBrief(Object obj) {
        if (obj == null) {
            return "null";
        }
        StringBuilder sbAppend = new StringBuilder(obj.getClass().getSimpleName()).append('{');
        try {
            for (Class<?> superclass = obj.getClass(); superclass != null && superclass != Object.class; superclass = superclass.getSuperclass()) {
                for (Field field : superclass.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers())) {
                        field.setAccessible(true);
                        sbAppend.append(field.getName()).append('=');
                        Object obj2 = field.get(obj);
                        if (obj2 == null || (obj2 instanceof CharSequence) || (obj2 instanceof Number) || (obj2 instanceof Boolean)) {
                            sbAppend.append(obj2);
                        } else {
                            sbAppend.append(obj2.getClass().getSimpleName());
                        }
                        sbAppend.append(' ');
                    }
                }
            }
        } catch (Throwable th) {
            sbAppend.append('<').append(th).append('>');
        }
        sbAppend.append('}');
        return sbAppend.toString();
    }

    private static void hookApplicationContext(ClassLoader classLoader) {
        try {
            Xp.findAndHookMethod("android.app.Application", classLoader, "attach", Context.class, new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.8
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        Context context = (Context) hookParam.args[0];
                        if (context == null) {
                            return;
                        }
                        Context applicationContext = context.getApplicationContext();
                        if (applicationContext != null) {
                            context = applicationContext;
                        }
                        Context unused = RecentsLock.sCtx = context;
                        RecentsLock.loadLocks();
                        RecentsLock.reconcileLocks();
                    } catch (Throwable th) {
                        RecentsLock.log("ctx hook: " + th);
                    }
                }
            });
        } catch (Throwable th) {
            log("cannot hook Application.attach: " + th);
        }
    }

    private static void hookMenu(String str, ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass(str, classLoader), "addMenuOption", new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.9
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        RecentsLock.onMenuOptionAdded(hookParam.thisObject, hookParam.args.length > 0 ? hookParam.args[0] : null);
                    } catch (Throwable th) {
                        RecentsLock.log("addMenuOption after: " + th);
                    }
                }
            });
            log("hooked " + str + ".addMenuOption");
        } catch (Throwable th) {
            log("cannot hook " + str + ": " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void onMenuOptionAdded(Object obj, Object obj2) {
        if (!(obj instanceof View) || obj.getClass().getName().contains("OptionsPopup") || !Config.lockEnabled()) {
            return;
        }
        ViewGroup viewGroupOptionLayout = optionLayout(obj);
        if (viewGroupOptionLayout == null || viewGroupOptionLayout.getChildCount() == 0) {
            log("no option layout for " + obj.getClass().getName());
            return;
        }
        boolean z = (obj2 == null || !obj2.getClass().getName().contains("Screenshot")) ? DEBUG_TREE : true;
        View childAt = viewGroupOptionLayout.getChildAt(viewGroupOptionLayout.getChildCount() - 1);
        if (z || !alreadyInjected(viewGroupOptionLayout)) {
            inject(obj, viewGroupOptionLayout, childAt, viewGroupOptionLayout.getChildCount());
        }
        normalizeOrder(viewGroupOptionLayout);
    }

    private static ViewGroup optionLayout(Object obj) {
        Object objCallMethod = Xp.callMethod(obj, "getOptionLayout", new Object[0]);
        if (objCallMethod instanceof ViewGroup) {
            return (ViewGroup) objCallMethod;
        }
        try {
            Object objectField = Xp.getObjectField(obj, "optionLayout");
            if (objectField instanceof ViewGroup) {
                return (ViewGroup) objectField;
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    private static boolean alreadyInjected(ViewGroup viewGroup) {
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            if (viewGroup.getChildAt(i).getTag() == ITEM_TAG) {
                return true;
            }
        }
        return DEBUG_TREE;
    }

    private static String taskPackage(Object obj) {
        Object objectField;
        Object objCallMethod;
        ComponentName component;
        try {
            objectField = Xp.callMethod(obj, "getTaskContainer", new Object[0]);
        } catch (Throwable th) {
            objectField = null;
        }
        if (objectField == null) {
            try {
                objectField = Xp.getObjectField(obj, "taskContainer");
            } catch (Throwable th2) {
            }
        }
        if (objectField == null) {
            return null;
        }
        try {
            objCallMethod = Xp.callMethod(objectField, "getTask", new Object[0]);
        } catch (Throwable th3) {
            objCallMethod = null;
        }
        if (objCallMethod == null) {
            return null;
        }
        try {
            Object objectField2 = Xp.getObjectField(objCallMethod, "key");
            if (objectField2 == null) {
                return null;
            }
            try {
                Object objCallMethod2 = Xp.callMethod(objectField2, "getComponent", new Object[0]);
                if (!(objCallMethod2 instanceof ComponentName)) {
                    component = null;
                } else {
                    component = (ComponentName) objCallMethod2;
                }
            } catch (Throwable th4) {
                component = null;
            }
            if (component == null) {
                try {
                    Object objectField3 = Xp.getObjectField(objectField2, "baseIntent");
                    if (objectField3 instanceof Intent) {
                        component = ((Intent) objectField3).getComponent();
                    }
                } catch (Throwable th5) {
                }
            }
            if (component == null) {
                return null;
            }
            return component.getPackageName();
        } catch (Throwable th6) {
            return null;
        }
    }

    private static String vname(View view) {
        try {
            String name = view.getClass().getName();
            StringBuilder sb = new StringBuilder();
            boolean z = true;
            sb.append((CharSequence) name, name.lastIndexOf(46) + 1, name.length());
            int id = view.getId();
            if (id != -1) {
                try {
                    sb.append('#').append(view.getResources().getResourceEntryName(id));
                } catch (Throwable th) {
                }
            }
            sb.append('[').append(view.getWidth()).append('x').append(view.getHeight()).append(']');
            if (view instanceof TextView) {
                TextView textView = (TextView) view;
                Drawable[] compoundDrawables = textView.getCompoundDrawables();
                StringBuilder sbAppend = sb.append(" cd=").append(compoundDrawables[0] != null).append(compoundDrawables[1] != null).append(compoundDrawables[2] != null);
                if (compoundDrawables[3] == null) {
                    z = false;
                }
                sbAppend.append(z);
                sb.append(" cdp=").append(textView.getCompoundDrawablePadding());
                sb.append(" txt=").append(textView.getText());
            }
            String simpleName = "null";
            if (view instanceof ImageView) {
                Drawable drawable = ((ImageView) view).getDrawable();
                sb.append(" img=").append(drawable == null ? "null" : drawable.getClass().getSimpleName());
            }
            Drawable background = view.getBackground();
            StringBuilder sbAppend2 = sb.append(" bg=");
            if (background != null) {
                simpleName = background.getClass().getSimpleName();
            }
            sbAppend2.append(simpleName);
            ViewGroup.LayoutParams layoutParams = view.getLayoutParams();
            if (layoutParams != null) {
                sb.append(" lp=").append(layoutParams.width).append('x').append(layoutParams.height);
            }
            sb.append(" pad=").append(view.getPaddingLeft()).append(',').append(view.getPaddingTop()).append(',').append(view.getPaddingRight()).append(',').append(view.getPaddingBottom());
            return sb.toString();
        } catch (Throwable th2) {
            return "?" + th2;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void dumpTree(String str, View view, int i) {
        if (view == null || i > 4) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i2 = 0; i2 < i; i2++) {
            sb.append("  ");
        }
        log(str + ((Object) sb) + vname(view));
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i3 = 0; i3 < viewGroup.getChildCount(); i3++) {
                dumpTree(str, viewGroup.getChildAt(i3), i + 1);
            }
        }
    }

    private static boolean isIconView(View view) {
        if (view instanceof TextView) {
            return DEBUG_TREE;
        }
        try {
            int id = view.getId();
            if (id != -1) {
                return "icon".equals(view.getResources().getResourceEntryName(id));
            }
        } catch (Throwable th) {
        }
        return DEBUG_TREE;
    }

    private static View findIconView(View view) {
        if (!(view instanceof ViewGroup)) {
            return null;
        }
        ViewGroup viewGroup = (ViewGroup) view;
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            if (isIconView(viewGroup.getChildAt(i))) {
                return viewGroup.getChildAt(i);
            }
        }
        for (int i2 = 0; i2 < viewGroup.getChildCount(); i2++) {
            View viewFindIconView = findIconView(viewGroup.getChildAt(i2));
            if (viewFindIconView != null) {
                return viewFindIconView;
            }
        }
        for (int i3 = 0; i3 < viewGroup.getChildCount(); i3++) {
            View childAt = viewGroup.getChildAt(i3);
            if (!(childAt instanceof TextView)) {
                return childAt;
            }
        }
        return null;
    }

    private static View buildLockItem(final View view, View view2, final String str) {
        final View viewCloneViewTree;
        boolean zIsLocked = isLocked(str);
        Context context = view.getContext();
        try {
            viewCloneViewTree = cloneViewTree(view2, context);
        } catch (Throwable th) {
            log("clone menu item failed: " + th);
            viewCloneViewTree = null;
        }
        if (!(viewCloneViewTree instanceof View)) {
            log("clone menu item null -> manual fallback");
            return buildLockItemManual(view, view2, context, str);
        }
        final ImageView imageView = (ImageView) findChild(viewCloneViewTree, ImageView.class);
        final View viewFindIconView = imageView == null ? findIconView(viewCloneViewTree) : null;
        final TextView textView = (TextView) findChild(viewCloneViewTree, TextView.class);
        log("iconSlot: " + (viewFindIconView == null ? "none" : vname(viewFindIconView)));
        if (textView != null) {
            textView.setText(zIsLocked ? "取消锁定" : "锁定");
        }
        applyLockIcon(context, imageView, viewFindIconView, textView, zIsLocked);
        StringBuilder sbAppend = new StringBuilder().append("lock item cloned: icon=");
        boolean z = DEBUG_TREE;
        StringBuilder sbAppend2 = sbAppend.append(imageView != null).append(" text=");
        if (textView != null) {
            z = true;
        }
        log(sbAppend2.append(z).toString());
        viewCloneViewTree.postDelayed(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.10
            @Override // java.lang.Runnable
            public void run() {
                try {
                    if (viewCloneViewTree.getParent() instanceof ViewGroup) {
                        RecentsLock.dumpTree("  O ", (ViewGroup) viewCloneViewTree.getParent(), 0);
                    }
                    RecentsLock.dumpTree("  CL ", viewCloneViewTree, 0);
                } catch (Throwable th2) {
                    RecentsLock.log("dump post: " + th2);
                }
            }
        }, 800L);
        viewCloneViewTree.setTag(ITEM_TAG);
        viewCloneViewTree.setClickable(true);
        viewCloneViewTree.setFocusable(true);
        viewCloneViewTree.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.RecentsLock.11
            @Override // android.view.View.OnClickListener
            public void onClick(View view3) {
                try {
                    String str2 = str;
                    if (str2 == null) {
                        RecentsLock.toast(view.getContext(), "无法识别该任务的应用");
                        return;
                    }
                    boolean z2 = RecentsLock.toggleLock(str2);
                    RecentsLock.refreshBadgeForMenu(view, str);
                    RecentsLock.refreshLockBadges();
                    RecentsLock.scheduleBadgeRefresh(view, str);
                    TextView textView2 = textView;
                    if (textView2 != null) {
                        textView2.setText(z2 ? "取消锁定" : "锁定");
                    }
                    RecentsLock.applyLockIcon(view3.getContext(), imageView, viewFindIconView, textView, z2);
                } catch (Throwable th2) {
                    RecentsLock.log("lock click: " + th2);
                }
            }
        });
        return viewCloneViewTree;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void applyLockIcon(Context context, ImageView imageView, View view, TextView textView, boolean z) {
        try {
            Drawable drawableLockDrawable = lockDrawable(context, !z);
            if (drawableLockDrawable == null) {
                log("applyLockIcon: no drawable");
                return;
            }
            if (imageView != null) {
                imageView.setImageDrawable(drawableLockDrawable);
                return;
            }
            if (view != null) {
                view.setBackground(drawableLockDrawable);
                return;
            }
            if (textView != null) {
                Drawable[] compoundDrawables = textView.getCompoundDrawables();
                Drawable drawable = compoundDrawables[0];
                if (drawable != null) {
                    textView.setCompoundDrawables(drawableLockDrawable, compoundDrawables[1], compoundDrawables[2], compoundDrawables[3]);
                } else if (compoundDrawables[2] != null) {
                    textView.setCompoundDrawables(drawable, compoundDrawables[1], drawableLockDrawable, compoundDrawables[3]);
                }
            }
        } catch (Throwable th) {
            log("applyLockIcon: " + th);
        }
    }

    private static View buildLockItemManual(final View view, View view2, Context context, final String str) {
        boolean zIsLocked = isLocked(str);
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        boolean z = view2 instanceof View;
        if (z && (view2.getLayoutParams() instanceof ViewGroup.LayoutParams)) {
            ViewGroup.LayoutParams layoutParams = view2.getLayoutParams();
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(layoutParams.width, layoutParams.height);
            if (layoutParams instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams marginLayoutParams = (ViewGroup.MarginLayoutParams) layoutParams;
                layoutParams2.setMargins(marginLayoutParams.leftMargin, marginLayoutParams.topMargin, marginLayoutParams.rightMargin, marginLayoutParams.bottomMargin);
            }
            linearLayout.setLayoutParams(layoutParams2);
        } else {
            linearLayout.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        }
        if (z) {
            linearLayout.setPadding(view2.getPaddingLeft(), view2.getPaddingTop(), view2.getPaddingRight(), view2.getPaddingBottom());
        }
        ImageView imageView = new ImageView(context);
        int iDp = dp(context, 24);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(iDp, iDp);
        layoutParams3.gravity = 16;
        layoutParams3.rightMargin = dp(context, 12);
        imageView.setLayoutParams(layoutParams3);
        imageView.setImageDrawable(lockDrawable(context, !zIsLocked));
        linearLayout.addView(imageView);
        final TextView textView = new TextView(context);
        textView.setText(zIsLocked ? "取消锁定" : "锁定");
        if (view2 instanceof TextView) {
            TextView textView2 = (TextView) view2;
            textView.setTextSize(0, textView2.getTextSize());
            textView.setTextColor(textView2.getTextColors());
            textView.setTypeface(textView2.getTypeface());
        } else {
            textView.setTextColor(-1);
            textView.setTextSize(15.0f);
        }
        linearLayout.addView(textView);
        linearLayout.setTag(ITEM_TAG);
        linearLayout.setClickable(true);
        linearLayout.setFocusable(true);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.RecentsLock.12
            @Override // android.view.View.OnClickListener
            public void onClick(View view3) {
                try {
                    String str2 = str;
                    if (str2 == null) {
                        RecentsLock.toast(view.getContext(), "无法识别该任务的应用");
                        return;
                    }
                    boolean z2 = RecentsLock.toggleLock(str2);
                    RecentsLock.refreshBadgeForMenu(view, str);
                    RecentsLock.refreshLockBadges();
                    RecentsLock.scheduleBadgeRefresh(view, str);
                    TextView textView3 = textView;
                    if (textView3 != null) {
                        textView3.setText(z2 ? "取消锁定" : "锁定");
                    }
                    if ((view3 instanceof ViewGroup) && ((ViewGroup) view3).getChildCount() > 0) {
                        boolean z3 = RecentsLock.DEBUG_TREE;
                        View childAt = ((ViewGroup) view3).getChildAt(0);
                        if (childAt instanceof ImageView) {
                            ImageView imageView2 = (ImageView) childAt;
                            Context context2 = view3.getContext();
                            if (!z2) {
                                z3 = true;
                            }
                            imageView2.setImageDrawable(RecentsLock.lockDrawable(context2, z3));
                        }
                    }
                } catch (Throwable th) {
                    RecentsLock.log("lock click: " + th);
                }
            }
        });
        return linearLayout;
    }

    private static View cloneViewTree(View view, Context context) {
        try {
            if (view instanceof TextView) {
                TextView textView = (TextView) view;
                TextView textView2 = new TextView(context);
                textView2.setText(textView.getText());
                textView2.setTextSize(0, textView.getTextSize());
                textView2.setTextColor(textView.getTextColors());
                textView2.setTypeface(textView.getTypeface());
                textView2.setGravity(textView.getGravity());
                textView2.setSingleLine(textView.getMaxLines() == 1);
                textView2.setPadding(textView.getPaddingLeft(), textView.getPaddingTop(), textView.getPaddingRight(), textView.getPaddingBottom());
                textView2.setMinimumHeight(textView.getMinimumHeight());
                textView2.setMinimumWidth(textView.getMinimumWidth());
                textView2.setLayoutParams(copyLp(textView.getLayoutParams()));
                textView2.setCompoundDrawablePadding(textView.getCompoundDrawablePadding());
                Drawable[] compoundDrawables = textView.getCompoundDrawables();
                textView2.setCompoundDrawables(compoundDrawables[0], compoundDrawables[1], compoundDrawables[2], compoundDrawables[3]);
                textView2.setVisibility(textView.getVisibility());
                return textView2;
            }
            if (view instanceof ImageView) {
                ImageView imageView = (ImageView) view;
                ImageView imageView2 = new ImageView(context);
                imageView2.setImageDrawable(imageView.getDrawable());
                imageView2.setScaleType(imageView.getScaleType());
                imageView2.setPadding(imageView.getPaddingLeft(), imageView.getPaddingTop(), imageView.getPaddingRight(), imageView.getPaddingBottom());
                imageView2.setMinimumHeight(imageView.getMinimumHeight());
                imageView2.setMinimumWidth(imageView.getMinimumWidth());
                imageView2.setLayoutParams(copyLp(imageView.getLayoutParams()));
                imageView2.setImageTintList(imageView.getImageTintList());
                imageView2.setVisibility(imageView.getVisibility());
                return imageView2;
            }
            if (view instanceof ViewGroup) {
                ViewGroup viewGroup = (ViewGroup) view;
                LinearLayout linearLayout = new LinearLayout(context);
                if (viewGroup instanceof LinearLayout) {
                    linearLayout.setOrientation(((LinearLayout) viewGroup).getOrientation());
                }
                linearLayout.setGravity(descGravity(viewGroup));
                linearLayout.setPadding(viewGroup.getPaddingLeft(), viewGroup.getPaddingTop(), viewGroup.getPaddingRight(), viewGroup.getPaddingBottom());
                linearLayout.setMinimumHeight(viewGroup.getMinimumHeight());
                linearLayout.setMinimumWidth(viewGroup.getMinimumWidth());
                Drawable background = viewGroup.getBackground();
                if (background != null && background.getConstantState() != null) {
                    try {
                        linearLayout.setBackground(background.getConstantState().newDrawable());
                    } catch (Throwable th) {
                    }
                }
                linearLayout.setLayoutParams(copyLp(viewGroup.getLayoutParams()));
                for (int i = 0; i < viewGroup.getChildCount(); i++) {
                    View viewCloneViewTree = cloneViewTree(viewGroup.getChildAt(i), context);
                    if (viewCloneViewTree != null) {
                        linearLayout.addView(viewCloneViewTree);
                    }
                }
                return linearLayout;
            }
            View view2 = new View(context);
            view2.setLayoutParams(copyLp(view.getLayoutParams()));
            view2.setPadding(view.getPaddingLeft(), view.getPaddingTop(), view.getPaddingRight(), view.getPaddingBottom());
            view2.setMinimumHeight(view.getMinimumHeight());
            view2.setMinimumWidth(view.getMinimumWidth());
            Drawable background2 = view.getBackground();
            if (background2 != null && background2.getConstantState() != null) {
                try {
                    view2.setBackground(background2.getConstantState().newDrawable());
                } catch (Throwable th2) {
                }
            }
            Drawable foreground = view.getForeground();
            if (foreground != null && foreground.getConstantState() != null) {
                try {
                    view2.setForeground(foreground.getConstantState().newDrawable());
                } catch (Throwable th3) {
                }
            }
            view2.setVisibility(view.getVisibility());
            return view2;
        } catch (Throwable th4) {
            log("cloneViewTree: " + th4);
            return null;
        }
    }

    private static int descGravity(ViewGroup viewGroup) {
        try {
            if (viewGroup instanceof LinearLayout) {
                return ((LinearLayout) viewGroup).getGravity();
            }
            if (viewGroup instanceof FrameLayout) {
                return ((FrameLayout) viewGroup).getForegroundGravity();
            }
            return 16;
        } catch (Throwable th) {
            return 16;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void closeMenu(Object obj) {
        try {
            Xp.callMethod(obj, "close", true);
        } catch (Throwable th) {
            log("close menu: " + th);
        }
    }

    private static View findChild(View view, Class<?> cls) {
        if (cls.isInstance(view)) {
            return view;
        }
        if (!(view instanceof ViewGroup)) {
            return null;
        }
        ViewGroup viewGroup = (ViewGroup) view;
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View viewFindChild = findChild(viewGroup.getChildAt(i), cls);
            if (viewFindChild != null) {
                return viewFindChild;
            }
        }
        return null;
    }

    private static ViewGroup.LayoutParams copyLp(ViewGroup.LayoutParams layoutParams) {
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(layoutParams.width, layoutParams.height);
        if (layoutParams instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams layoutParams3 = (LinearLayout.LayoutParams) layoutParams;
            layoutParams2.gravity = layoutParams3.gravity;
            layoutParams2.weight = layoutParams3.weight;
        }
        if (layoutParams instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams marginLayoutParams = (ViewGroup.MarginLayoutParams) layoutParams;
            layoutParams2.setMargins(marginLayoutParams.leftMargin, marginLayoutParams.topMargin, marginLayoutParams.rightMargin, marginLayoutParams.bottomMargin);
        }
        return layoutParams2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Drawable lockDrawable(Context context, boolean z) {
        String[] strArr;
        Drawable drawable;
        String str = z ? "lock_closed" : "lock_open";
        try {
            Resources resourcesModResources = modResources(context);
            if (resourcesModResources != null) {
                int identifier = resourcesModResources.getIdentifier(str, "drawable", "io.github.huxc573.losenhance");
                if (identifier != 0) {
                    Drawable drawable2 = resourcesModResources.getDrawable(identifier);
                    if (drawable2 != null) {
                        return drawable2;
                    }
                    log("lockDrawable: mod id=" + identifier + " drawable null");
                } else {
                    log("lockDrawable: mod resource " + str + " not found");
                }
            }
        } catch (Throwable th) {
            log("lockDrawable(mod): " + th);
        }
        if (z) {
            strArr = new String[]{"ic_lock_lock", "ic_lock_idle_lock", "ic_secure"};
        } else {
            strArr = new String[]{"ic_lock_open", "ic_lock_open_wht_24dp", "ic_lock_outline_wht_24dp"};
        }
        for (String str2 : strArr) {
            try {
                int identifier2 = context.getResources().getIdentifier(str2, "drawable", "android");
                if (identifier2 != 0 && (drawable = context.getResources().getDrawable(identifier2)) != null) {
                    return drawable;
                }
            } catch (Throwable th2) {
            }
        }
        return null;
    }

    private static Drawable paintedLock(final boolean z) {
        return new Drawable() { // from class: io.github.huxc573.losenhance.RecentsLock.13
            private final Paint p;

            {
                Paint paint = new Paint(1);
                this.p = paint;
                paint.setColor(-1);
            }

            @Override // android.graphics.drawable.Drawable
            public void draw(Canvas canvas) {
                Rect bounds = getBounds();
                float fWidth = bounds.width();
                float fHeight = bounds.height();
                this.p.setStyle(Paint.Style.FILL);
                float f = fWidth * 0.08f;
                canvas.drawRoundRect(fWidth * 0.24f, fHeight * 0.46f, fWidth * 0.76f, fHeight * 0.86f, f, f, this.p);
                this.p.setStyle(Paint.Style.STROKE);
                this.p.setStrokeWidth(0.1f * fWidth);
                RectF rectF = new RectF(0.34f * fWidth, 0.2f * fHeight, fWidth * 0.66f, fHeight * 0.6f);
                boolean z2 = z;
                canvas.drawArc(rectF, z2 ? 180.0f : 200.0f, z2 ? 180.0f : 130.0f, RecentsLock.DEBUG_TREE, this.p);
            }

            @Override // android.graphics.drawable.Drawable
            public void setAlpha(int i) {
                this.p.setAlpha(i);
            }

            @Override // android.graphics.drawable.Drawable
            public void setColorFilter(ColorFilter colorFilter) {
                this.p.setColorFilter(colorFilter);
            }

            @Override // android.graphics.drawable.Drawable
            public int getOpacity() {
                return -3;
            }

            @Override // android.graphics.drawable.Drawable
            public int getIntrinsicWidth() {
                return 72;
            }

            @Override // android.graphics.drawable.Drawable
            public int getIntrinsicHeight() {
                return 72;
            }
        };
    }

    private static ColorStateList resolveIconTint(ImageView imageView, TextView textView) {
        if (imageView != null) {
            try {
                ColorStateList imageTintList = imageView.getImageTintList();
                if (imageTintList != null) {
                    return imageTintList;
                }
            } catch (Throwable th) {
            }
        }
        if (textView != null) {
            try {
                return ColorStateList.valueOf(textView.getCurrentTextColor());
            } catch (Throwable th2) {
            }
        }
        return ColorStateList.valueOf(-1);
    }

    private static View findTagged(ViewGroup viewGroup) {
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View childAt = viewGroup.getChildAt(i);
            if (childAt.getTag() == ITEM_TAG) {
                return childAt;
            }
        }
        return null;
    }

    private static View findOptionByText(ViewGroup viewGroup, String[] strArr) {
        TextView textView;
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View childAt = viewGroup.getChildAt(i);
            if (childAt.getTag() != ITEM_TAG && (textView = (TextView) findChild(childAt, TextView.class)) != null && textView.getText() != null) {
                String lowerCase = textView.getText().toString().toLowerCase();
                for (String str : strArr) {
                    if (lowerCase.contains(str.toLowerCase())) {
                        return childAt;
                    }
                }
            }
        }
        return null;
    }

    private static void normalizeOrder(ViewGroup viewGroup) {
        renameScreenshotItem(viewGroup);
        View viewFindTagged = findTagged(viewGroup);
        View viewFindClearAll = findClearAll(viewGroup);
        View viewFindOptionByText = findOptionByText(viewGroup, new String[]{"截屏", "截图", "screenshot"});
        View viewFindOptionText = findOptionText(viewGroup, new String[]{"清除", "clear"}, CLEAR_TAG);
        if (viewFindOptionByText != null && viewFindClearAll != null && viewGroup.indexOfChild(viewFindClearAll) != viewGroup.indexOfChild(viewFindOptionByText) + 1) {
            viewGroup.removeView(viewFindClearAll);
            viewGroup.addView(viewFindClearAll, Math.min(viewGroup.indexOfChild(viewFindOptionByText) + 1, viewGroup.getChildCount()));
        }
        if (viewFindClearAll != null && viewFindOptionText != null && viewGroup.indexOfChild(viewFindOptionText) != viewGroup.indexOfChild(viewFindClearAll) + 1) {
            viewGroup.removeView(viewFindOptionText);
            viewGroup.addView(viewFindOptionText, Math.min(viewGroup.indexOfChild(viewFindClearAll) + 1, viewGroup.getChildCount()));
        }
        if (viewFindTagged != null && viewGroup.indexOfChild(viewFindTagged) != viewGroup.getChildCount() - 1) {
            viewGroup.removeView(viewFindTagged);
            viewGroup.addView(viewFindTagged);
        }
        viewGroup.requestLayout();
    }

    private static int dp(Context context, int i) {
        return (int) ((i * context.getResources().getDisplayMetrics().density) + 0.5f);
    }

    private static void bindFullScreenshot(View view) {
        if (view == null) {
            return;
        }
        View.OnClickListener onClickListener = new View.OnClickListener() { // from class: io.github.huxc573.losenhance.RecentsLock.14
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                RecentsLock.log("screenshot button clicked -> full screenshot");
                boolean zFullScreenshot = RecentsLock.fullScreenshot(view2.getContext());
                RecentsLock.log("full screenshot result=" + zFullScreenshot);
                if (!zFullScreenshot) {
                    RecentsLock.toast(view2.getContext(), "截图失败，详见日志");
                }
            }
        };
        try {
            view.setOnClickListener(onClickListener);
            view.setClickable(true);
            View view2 = view.getParent() instanceof View ? (View) view.getParent() : null;
            if (view2 != null && view2.isClickable()) {
                view2.setOnClickListener(onClickListener);
            }
            log("screenshot button rebound to full screenshot");
        } catch (Throwable th) {
            log("bindFullScreenshot: " + th);
        }
    }

    private static void renameScreenshotItem(ViewGroup viewGroup) {
        TextView textView;
        if (viewGroup == null || !Config.renameScreenshotMenu()) {
            return;
        }
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View childAt = viewGroup.getChildAt(i);
            if (childAt.getTag() != ITEM_TAG && (textView = (TextView) findChild(childAt, TextView.class)) != null && textView.getText() != null) {
                String strTrim = textView.getText().toString().trim();
                if (!strTrim.contains("应用截图")) {
                    String lowerCase = strTrim.toLowerCase();
                    if (strTrim.contains("屏幕截图") || strTrim.contains("截屏") || strTrim.equals("截图") || lowerCase.contains("screenshot")) {
                        textView.setText("应用截图");
                        log("menu item renamed -> 应用截图 (was " + strTrim + ")");
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean fullScreenshot(Context context) {
        return sysUiTakeScreenshot();
    }

    private static boolean sysUiTakeScreenshot() {
        try {
            ClassLoader classLoader = sCl;
            if (classLoader == null) {
                classLoader = RecentsLock.class.getClassLoader();
            }
            Object obj = sProxy;
            if (obj == null) {
                log("sysUiTakeScreenshot: proxy not captured yet");
                return DEBUG_TREE;
            }
            Class<?> clsFindClass = Xp.findClass("com.android.internal.util.ScreenshotRequest", classLoader);
            Class<?> clsFindClass2 = Xp.findClass("com.android.internal.util.ScreenshotRequest$Builder", classLoader);
            int iConstInt = constInt(clsFindClass, "TYPE_DEFAULT", 1);
            int iConstInt2 = constInt(clsFindClass, "SCREENSHOT_SOURCE_PHYSICAL", 0);
            Xp.callMethod(obj, "takeScreenshot", Xp.callMethod(Xp.newInstance(clsFindClass2, Integer.valueOf(iConstInt), Integer.valueOf(iConstInt2)), "build", new Object[0]));
            log("takeScreenshot(request) sent type=" + iConstInt + " source=" + iConstInt2);
            return true;
        } catch (Throwable th) {
            log("sysUiTakeScreenshot failed: " + th);
            return DEBUG_TREE;
        }
    }

    private static int constInt(Class<?> cls, String str, int i) {
        try {
            return cls.getField(str).getInt(null);
        } catch (Throwable th) {
            return i;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void dumpScreenshotConstants() {
        try {
            ClassLoader classLoader = sCl;
            if (classLoader == null) {
                classLoader = RecentsLock.class.getClassLoader();
            }
            Class<?> clsFindClass = Xp.findClass("com.android.internal.util.ScreenshotRequest", classLoader);
            StringBuilder sb = new StringBuilder();
            for (Field field : clsFindClass.getFields()) {
                if (field.getType() == Integer.TYPE) {
                    try {
                        sb.append(field.getName()).append('=').append(field.getInt(null)).append(' ');
                    } catch (Throwable th) {
                    }
                }
            }
            log("ScreenshotRequest consts: " + ((Object) sb));
        } catch (Throwable th2) {
            log("dumpScreenshotConstants: " + th2);
        }
    }

    private static void hookSystemUiProxy(ClassLoader classLoader) {
        try {
            Xp.hookAllConstructors(Xp.findClass("com.android.quickstep.SystemUiProxy", classLoader), new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.15
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    Object unused = RecentsLock.sProxy = hookParam.thisObject;
                    RecentsLock.log("SystemUiProxy captured via ctor");
                    RecentsLock.dumpScreenshotConstants();
                }
            });
            log("hooked SystemUiProxy ctor");
        } catch (Throwable th) {
            log("cannot hook SystemUiProxy: " + th);
        }
    }

    private static String methodNames(Class<?> cls) {
        StringBuilder sb = new StringBuilder();
        try {
            for (Method method : cls.getMethods()) {
                sb.append(method.getName()).append('/').append(method.getParameterCount()).append(' ');
            }
        } catch (Throwable th) {
            sb.append("err:").append(th);
        }
        return sb.toString();
    }

    private static Object proxyInstance(Class<?> cls) {
        for (Field field : cls.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && cls.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                Object obj = field.get(null);
                if (obj != null) {
                    log("SystemUiProxy instance from field " + field.getName());
                    return obj;
                }
            }
        }
        try {
            Field declaredField = cls.getDeclaredField("Companion");
            declaredField.setAccessible(true);
            Object obj2 = declaredField.get(null);
            if (obj2 != null) {
                for (Field field2 : obj2.getClass().getDeclaredFields()) {
                    if (cls.isAssignableFrom(field2.getType())) {
                        field2.setAccessible(true);
                        Object obj3 = field2.get(obj2);
                        if (obj3 != null) {
                            log("SystemUiProxy instance from Companion field " + field2.getName());
                            return obj3;
                        }
                    }
                }
                for (Method method : obj2.getClass().getDeclaredMethods()) {
                    if (method.getParameterCount() == 0 && cls.isAssignableFrom(method.getReturnType())) {
                        method.setAccessible(true);
                        Object objInvoke = method.invoke(obj2, new Object[0]);
                        if (objInvoke != null) {
                            log("SystemUiProxy instance from Companion method " + method.getName());
                            return objInvoke;
                        }
                    }
                }
            }
        } catch (Throwable th) {
        }
        return null;
    }

    private static boolean suScreencap(Context context) {
        try {
            File file = new File("/sdcard/Pictures/Screenshots");
            if (!file.exists()) {
                file.mkdirs();
            }
            File file2 = new File(file, "Screenshot_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png");
            int iWaitFor = Runtime.getRuntime().exec(new String[]{"su", "-c", "screencap -p " + file2.getAbsolutePath()}).waitFor();
            boolean z = iWaitFor == 0 && file2.exists() && file2.length() > 0;
            log("su screencap exit=" + iWaitFor + " size=" + (file2.exists() ? file2.length() : -1L));
            if (z) {
                MediaScannerConnection.scanFile(context, new String[]{file2.getAbsolutePath()}, null, null);
                toast(context, "已截图");
            }
            return z;
        } catch (Throwable th) {
            log("suScreencap: " + th);
            return DEBUG_TREE;
        }
    }

    private static void applyBatteryUnrestricted(String str, boolean z) {
        if (str == null || str.length() == 0) {
            return;
        }
        writeBgRequest();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized Set<String> bgSnapshot() {
        loadLocks();
        return new TreeSet(sLocks);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void writeBgRequest() {
        StringBuilder sb = new StringBuilder();
        if (Config.lockUnrestricted()) {
            Iterator<String> it = bgSnapshot().iterator();
            while (it.hasNext()) {
                sb.append('+').append(it.next()).append('\n');
            }
        }
        String string = sb.toString();
        File filesDir = null;
        try {
            Context context = sCtx;
            filesDir = context != null ? context.getFilesDir() : null;
        } catch (Throwable th) {
        }
        if (filesDir == null) {
            log("bg request: 还没有私有目录，只写 Global 设置");
        } else {
            File file = new File(filesDir, BG_REQ_NAME);
            try {
                FileOutputStream fileOutputStream = new FileOutputStream(file, DEBUG_TREE);
                fileOutputStream.write(string.getBytes("UTF-8"));
                fileOutputStream.close();
                file.setReadable(true, DEBUG_TREE);
                log("bg request file -> " + string.replace('\n', ' '));
            } catch (Throwable th2) {
                log("bg request write: " + th2);
            }
        }
        try {
            Context context2 = sCtx;
            if (context2 == null) {
                log("bg request: 没有 context，Global 通道暂不可用");
                return;
            }
            ContentResolver contentResolver = context2.getContentResolver();
            String strReplace = string.replace('\n', ';');
            Settings.Global.putString(contentResolver, BgWhitelist.SETTING_KEY, strReplace);
            log("bg request -> Global[losenhance_bg_req] = " + strReplace);
        } catch (Throwable th3) {
            log("bg request settings write: " + th3);
        }
    }

    private static String readAll(InputStream inputStream) {
        StringBuilder sb = new StringBuilder();
        try {
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
            while (true) {
                String line = bufferedReader.readLine();
                if (line == null) {
                    break;
                }
                sb.append(line).append(' ');
            }
        } catch (Throwable th) {
        }
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void toast(Context context, String str) {
        try {
            Toast.makeText(context, str, 0).show();
        } catch (Throwable th) {
            log("toast: " + th);
        }
    }

    private static void hookCanRemoveTaskView(ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass("com.android.quickstep.views.RecentsView", classLoader), "canRemoveTaskView", new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.16
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    String strLockedPkgOfTaskView;
                    try {
                        if (hookParam.args.length != 0 && Config.lockEnabled()) {
                            Set setSnapshot = RecentsLock.snapshot();
                            if (!setSnapshot.isEmpty() && (strLockedPkgOfTaskView = RecentsLock.lockedPkgOfTaskView(hookParam.args[0], setSnapshot)) != null) {
                                hookParam.setResult(Boolean.valueOf(RecentsLock.DEBUG_TREE));
                                RecentsLock.log("canRemoveTaskView -> false (" + strLockedPkgOfTaskView + ")");
                            }
                        }
                    } catch (Throwable th) {
                        RecentsLock.log("canRemoveTaskView after: " + th);
                    }
                }
            });
            sLockFilterActive = true;
            log("hooked RecentsView.canRemoveTaskView (lock filter)");
        } catch (Throwable th) {
            log("cannot hook canRemoveTaskView: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String lockedPkgOfTaskView(Object obj, Set<String> set) {
        int[] iArrTaskIdsOf = taskIdsOf(obj);
        if (iArrTaskIdsOf == null || iArrTaskIdsOf.length == 0) {
            return null;
        }
        List<ActivityManager.RecentTaskInfo> listRecentTasks = recentTasks();
        for (int i : iArrTaskIdsOf) {
            String strMatchTaskId = matchTaskId(listRecentTasks, i);
            if (strMatchTaskId != null && set.contains(strMatchTaskId)) {
                return strMatchTaskId;
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Object invokeByNameAndArity(Object obj, String str, Object... objArr) throws Throwable {
        if (obj == null) {
            throw new NoSuchMethodException(str);
        }
        for (Class<?> superclass = obj.getClass(); superclass != null; superclass = superclass.getSuperclass()) {
            for (Method method : superclass.getDeclaredMethods()) {
                if (method.getName().equals(str) && method.getParameterCount() == objArr.length) {
                    method.setAccessible(true);
                    return method.invoke(obj, objArr);
                }
            }
        }
        throw new NoSuchMethodException(str + "/" + objArr.length + " on " + obj.getClass().getName());
    }

    private static Object findRecentsViewFromAnyLiveTask() {
        ArrayList arrayList;
        Object objFindRecentsViewFrom;
        Map<Object, Boolean> map = sLiveTaskViews;
        synchronized (map) {
            arrayList = new ArrayList(map.keySet());
        }
        for (Object obj : arrayList) {
            if ((obj instanceof View) && (objFindRecentsViewFrom = findRecentsViewFrom(obj)) != null) {
                return objFindRecentsViewFrom;
            }
        }
        return null;
    }

    private static int[] taskIdsOf(Object obj) {
        try {
            Object objCallMethod = Xp.callMethod(obj, "getTaskIds", new Object[0]);
            if (objCallMethod instanceof int[]) {
                return (int[]) objCallMethod;
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    private static Object findRecentsViewFrom(Object obj) {
        int i = 0;
        while (obj instanceof View) {
            try {
                int i2 = i + 1;
                if (i < 20) {
                    if (obj.getClass().getName().contains("RecentsView")) {
                        return obj;
                    }
                    obj = ((View) obj).getParent();
                    i = i2;
                } else {
                    return null;
                }
            } catch (Throwable th) {
                return null;
            }
        }
        return null;
    }

    private static void refreshRecentsAfterManualRemoval() {
        ArrayList arrayList;
        boolean z;
        try {
            HashSet hashSet = new HashSet();
            List<ActivityManager.RecentTaskInfo> listRecentTasks = recentTasks();
            if (listRecentTasks != null) {
                Iterator<ActivityManager.RecentTaskInfo> it = listRecentTasks.iterator();
                while (it.hasNext()) {
                    hashSet.add(Integer.valueOf(it.next().taskId));
                }
            }
            Map<Object, Boolean> map = sLiveTaskViews;
            synchronized (map) {
                arrayList = new ArrayList(map.keySet());
            }
            Object objFindRecentsViewFrom = null;
            int i = 0;
            for (Object obj : arrayList) {
                if (obj instanceof View) {
                    if (objFindRecentsViewFrom == null) {
                        objFindRecentsViewFrom = findRecentsViewFrom(obj);
                    }
                    int[] iArrTaskIdsOf = taskIdsOf(obj);
                    if (iArrTaskIdsOf != null && iArrTaskIdsOf.length != 0 && objFindRecentsViewFrom != null && ((View) obj).getParent() != null) {
                        int length = iArrTaskIdsOf.length;
                        int i2 = 0;
                        while (true) {
                            if (i2 < length) {
                                if (!hashSet.contains(Integer.valueOf(iArrTaskIdsOf[i2]))) {
                                    i2++;
                                } else {
                                    z = false;
                                    break;
                                }
                            } else {
                                z = true;
                                break;
                            }
                        }
                        if (z) {
                            try {
                                invokeByNameAndArity(objFindRecentsViewFrom, "clearAndRecycleTaskView", obj);
                                i++;
                            } catch (Throwable th) {
                                log("recycle card failed: " + th);
                            }
                        }
                    }
                }
            }
            if (objFindRecentsViewFrom instanceof View) {
                View view = (View) objFindRecentsViewFrom;
                try {
                    Xp.callMethod(objFindRecentsViewFrom, "updateClearAllFunction", new Object[0]);
                } catch (Throwable th2) {
                }
                view.requestLayout();
                view.invalidate();
                log("recents refreshed after manual clear: cards=" + arrayList.size() + " recycled=" + i);
                return;
            }
            log("recents refresh skipped: no RecentsView (cards=" + arrayList.size() + ")");
        } catch (Throwable th3) {
            log("refreshRecentsAfterManualRemoval: " + th3);
        }
    }

    private static int[] dismissUnlockedTaskViews(Set<String> set) {
        int i;
        int i2;
        int iIntValue;
        List<ActivityManager.RecentTaskInfo> listRecentTasks;
        ArrayList arrayList;
        int i3;
        int i4 = 0;
        try {
            final Object objFindRecentsViewFromAnyLiveTask = findRecentsViewFromAnyLiveTask();
            if (objFindRecentsViewFromAnyLiveTask == null) {
                log("dismissUnlockedTaskViews: no RecentsView");
                return new int[]{0, 0};
            }
            try {
                Object objInvokeByNameAndArity = invokeByNameAndArity(objFindRecentsViewFromAnyLiveTask, "getTaskViewCount", new Object[0]);
                if (!(objInvokeByNameAndArity instanceof Integer)) {
                    iIntValue = 0;
                } else {
                    iIntValue = ((Integer) objInvokeByNameAndArity).intValue();
                }
                while (true) {
                    boolean z = true;
                    if (i3 >= iIntValue) {
                        break;
                    }
                    try {
                        Object objInvokeByNameAndArity2 = invokeByNameAndArity(objFindRecentsViewFromAnyLiveTask, "getTaskViewAt", Integer.valueOf(i3));
                        try {
                            if (objInvokeByNameAndArity2 instanceof View) {
                                int[] iArrTaskIdsOf = taskIdsOf(objInvokeByNameAndArity2);
                                if (iArrTaskIdsOf != null) {
                                    int length = iArrTaskIdsOf.length;
                                    int i5 = 0;
                                    while (true) {
                                        if (i5 < length) {
                                            int i6 = iArrTaskIdsOf[i5];
                                            String strMatchTaskId = matchTaskId(listRecentTasks, i6);
                                            if (strMatchTaskId == null || !set.contains(strMatchTaskId)) {
                                                i5++;
                                            } else {
                                                log("keep locked card: " + strMatchTaskId + " taskId=" + i6);
                                                break;
                                            }
                                        } else {
                                            z = false;
                                            break;
                                        }
                                    }
                                } else {
                                    z = false;
                                    break;
                                }
                                if (z) {
                                    i++;
                                } else {
                                    arrayList.add(objInvokeByNameAndArity2);
                                }
                            }
                        } catch (Throwable th) {
                            th = th;
                        }
                    } catch (Throwable th2) {
                    }
                    i3++;
                    th = th;
                }
            } catch (Throwable th3) {
                log("getTaskViewCount: " + th3);
                iIntValue = 0;
            }
            listRecentTasks = recentTasks();
            arrayList = new ArrayList();
            i3 = 0;
            i = 0;
            Iterator it = arrayList.iterator();
            i2 = 0;
            while (it.hasNext()) {
                try {
                    try {
                        invokeByNameAndArity(objFindRecentsViewFromAnyLiveTask, "dismissTaskView", it.next(), Boolean.TRUE, Boolean.TRUE);
                        i2++;
                    } catch (Throwable th4) {
                        log("dismissTaskView failed: " + th4);
                    }
                } catch (Throwable th5) {
                    th = th5;
                    i4 = i2;
                    log("dismissUnlockedTaskViews: " + th);
                    i2 = i4;
                }
            }
            log("framework dismiss: cards=" + iIntValue + " dismissed=" + i2 + " kept=" + i);
            try {
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.17
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            RecentsLock.log("framework dismiss after 800ms: cards=" + RecentsLock.invokeByNameAndArity(objFindRecentsViewFromAnyLiveTask, "getTaskViewCount", new Object[0]));
                        } catch (Throwable th6) {
                            RecentsLock.log("dismiss after count: " + th6);
                        }
                    }
                }, 800L);
            } catch (Throwable th6) {
                log("dismiss after schedule: " + th6);
            }
            return new int[]{i2, i};
        } catch (Throwable th7) {
            th = th7;
            i = 0;
        }
        log("dismissUnlockedTaskViews: " + th);
        i2 = i4;
        return new int[]{i2, i};
    }

    private static boolean callNativeClearAll(View view) {
        try {
            Object objFindRecentsViewFrom = findRecentsViewFrom(view);
            if (objFindRecentsViewFrom == null) {
                return DEBUG_TREE;
            }
            Xp.callMethod(objFindRecentsViewFrom, "dismissAllTasks", view);
            log("native dismissAllTasks called");
            return true;
        } catch (Throwable th) {
            log("native dismissAllTasks failed: " + th);
            return DEBUG_TREE;
        }
    }

    private static void hookClearAll(ClassLoader classLoader) {
        try {
            int i = 0;
            for (Method method : Xp.findClass("com.android.quickstep.views.RecentsDismissUtils", classLoader).getDeclaredMethods()) {
                if ("dismissAllTasks".equals(method.getName()) && method.getParameterCount() == 0) {
                    Xp.hookMethod(method, new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.18
                        @Override // io.github.huxc573.losenhance.Xp.Hook
                        protected void before(Xp.HookParam hookParam) {
                            try {
                                if (RecentsLock.selectiveClearAll(hookParam.thisObject)) {
                                    hookParam.setResult(null);
                                }
                            } catch (Throwable th) {
                                RecentsLock.log("dismissAllTasks before: " + th);
                            }
                        }
                    });
                    i++;
                }
            }
            log("hooked dismissAllTasks x" + i);
        } catch (Throwable th) {
            log("cannot hook dismissAllTasks: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean selectiveClearAll(Object obj) {
        Object objectField;
        Set<String> setSnapshot = snapshot();
        boolean zIsEmpty = setSnapshot.isEmpty();
        boolean z = DEBUG_TREE;
        if (zIsEmpty) {
            return DEBUG_TREE;
        }
        Context context = sCtx;
        try {
            objectField = Xp.getObjectField(obj, "activityManagerWrapper");
        } catch (Throwable th) {
            objectField = null;
        }
        List<ActivityManager.RecentTaskInfo> listRecentTasks = recentTasks();
        if (listRecentTasks == null || objectField == null) {
            toast(context, "有已锁定任务，已取消全部清除");
            StringBuilder sbAppend = new StringBuilder().append("clearAll cancelled; amw=");
            if (objectField != null) {
                z = true;
            }
            log(sbAppend.append(z).append(" infos=").append(listRecentTasks).append(" locks=").append(setSnapshot).toString());
            return true;
        }
        int i = 0;
        int i2 = 0;
        for (ActivityManager.RecentTaskInfo recentTaskInfo : listRecentTasks) {
            String strPkgOf = pkgOf(recentTaskInfo);
            if (strPkgOf != null && setSnapshot.contains(strPkgOf)) {
                i2++;
            } else {
                try {
                    Xp.callMethod(objectField, "removeTask", Integer.valueOf(recentTaskInfo.taskId));
                    i++;
                } catch (Throwable th2) {
                    log("removeTask " + recentTaskInfo.taskId + " failed: " + th2);
                }
            }
        }
        toast(context, "已清除 " + i + " 个任务，保留 " + i2 + " 个已锁定");
        log("clearAll selective: removed=" + i + " kept=" + i2);
        refreshRecentsAfterManualRemoval();
        return true;
    }

    private static List<ActivityManager.RecentTaskInfo> recentTasks() {
        List<ActivityManager.RecentTaskInfo> recentTasks;
        Context context = sCtx;
        if (context == null) {
            log("recentTasks: no ctx");
            return null;
        }
        try {
            ActivityManager activityManager = (ActivityManager) context.getSystemService("activity");
            if (activityManager != null && (recentTasks = activityManager.getRecentTasks(60, 2)) != null && !recentTasks.isEmpty()) {
                log("recentTasks via ActivityManager: " + recentTasks.size());
                return recentTasks;
            }
        } catch (Throwable th) {
            log("getRecentTasks: " + th);
        }
        try {
            Object objInvoke = Class.forName("android.app.ActivityTaskManager").getMethod("getService", new Class[0]).invoke(null, new Object[0]);
            Object objInvoke2 = objInvoke.getClass().getMethod("getTasks", Integer.TYPE).invoke(objInvoke, 60);
            if (objInvoke2 instanceof List) {
                List<ActivityManager.RecentTaskInfo> list = (List) objInvoke2;
                log("recentTasks via ATM: " + list.size());
                return list;
            }
        } catch (Throwable th2) {
            log("atm.getTasks: " + th2);
        }
        return null;
    }

    private static String pkgOf(ActivityManager.RecentTaskInfo recentTaskInfo) {
        try {
            if (recentTaskInfo.baseIntent != null && recentTaskInfo.baseIntent.getComponent() != null) {
                return recentTaskInfo.baseIntent.getComponent().getPackageName();
            }
            if (recentTaskInfo.topActivity != null) {
                return recentTaskInfo.topActivity.getPackageName();
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    private static File lockFile() {
        File filesDir;
        Context context = sCtx;
        if (context == null || (filesDir = context.getFilesDir()) == null) {
            return null;
        }
        return new File(filesDir, LOCK_FILE);
    }

    private static SharedPreferences modulePrefs() {
        try {
            SharedPreferences remotePreferences = Xp.api().getRemotePreferences(Config.PREFS_NAME);
            if (remotePreferences != null) {
                return remotePreferences;
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    private static Set<String> locksFromMirror() {
        String string;
        HashSet hashSet = new HashSet();
        try {
            SharedPreferences sharedPreferencesModulePrefs = modulePrefs();
            if (sharedPreferencesModulePrefs != null && (string = sharedPreferencesModulePrefs.getString(LOCK_MIRROR_KEY, "")) != null && string.length() != 0) {
                for (String str : string.split("\n")) {
                    String strTrim = str.trim();
                    if (strTrim.length() > 0 && !strTrim.startsWith("#")) {
                        hashSet.add(strTrim);
                    }
                }
                return hashSet;
            }
            return hashSet;
        } catch (Throwable th) {
            log("locksFromMirror: " + th);
        }
    }

    private static void writeLocksFileOnly() {
        File fileLockFile = lockFile();
        if (fileLockFile == null) {
            return;
        }
        try {
            OutputStreamWriter outputStreamWriter = new OutputStreamWriter(new FileOutputStream(fileLockFile), "UTF-8");
            try {
                Iterator it = new TreeSet(sLocks).iterator();
                while (it.hasNext()) {
                    outputStreamWriter.write((String) it.next());
                    outputStreamWriter.write("\n");
                }
                outputStreamWriter.close();
            } catch (Throwable th) {
                try {
                    outputStreamWriter.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Throwable th3) {
            log("writeLocksFileOnly: " + th3);
        }
    }

    private static void saveLocksToMirror() {
        try {
            SharedPreferences sharedPreferencesModulePrefs = modulePrefs();
            if (sharedPreferencesModulePrefs == null) {
                log("saveLocksToMirror: prefs 不可用");
                return;
            }
            StringBuilder sb = new StringBuilder();
            Iterator it = new TreeSet(sLocks).iterator();
            while (it.hasNext()) {
                sb.append((String) it.next()).append('\n');
            }
            sharedPreferencesModulePrefs.edit().putString(LOCK_MIRROR_KEY, sb.toString()).commit();
        } catch (Throwable th) {
            log("saveLocksToMirror: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized void loadLocks() {
        if (!sLoaded || sLocks.isEmpty()) {
            File fileLockFile = lockFile();
            if (fileLockFile == null) {
                log("loadLocks: no ctx yet, retry later");
                return;
            }
            sLoaded = true;
            sLocks.clear();
            if (fileLockFile.exists()) {
                try {
                    BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(new FileInputStream(fileLockFile), "UTF-8"));
                    while (true) {
                        try {
                            String line = bufferedReader.readLine();
                            if (line == null) {
                                break;
                            }
                            String strTrim = line.trim();
                            if (!strTrim.isEmpty() && !strTrim.startsWith("#")) {
                                sLocks.add(strTrim);
                            }
                        } catch (Throwable th) {
                            try {
                                bufferedReader.close();
                            } catch (Throwable th2) {
                                th.addSuppressed(th2);
                            }
                            throw th;
                        }
                        log("load locks: " + th);
                    }
                    bufferedReader.close();
                } catch (Throwable th3) {
                    log("load locks: " + th3);
                }
            } else {
                log("lock file none: " + fileLockFile);
            }
            Set<String> set = sLocks;
            if (set.isEmpty()) {
                Set<String> setLocksFromMirror = locksFromMirror();
                if (!setLocksFromMirror.isEmpty()) {
                    set.addAll(setLocksFromMirror);
                    log("locks restored from config mirror (" + set.size() + ")");
                    writeLocksFileOnly();
                }
            }
            log("locks loaded (" + set.size() + "): " + set);
        }
    }

    private static synchronized void saveLocks() {
        if (!sLoaded) {
            loadLocks();
            if (!sLoaded) {
                log("saveLocks: 还没读到盘上的名单，拒绝覆盖");
                return;
            }
        }
        File fileLockFile = lockFile();
        if (fileLockFile == null) {
            return;
        }
        try {
            OutputStreamWriter outputStreamWriter = new OutputStreamWriter(new FileOutputStream(fileLockFile), "UTF-8");
            try {
                Iterator it = new TreeSet(sLocks).iterator();
                while (it.hasNext()) {
                    outputStreamWriter.write((String) it.next());
                    outputStreamWriter.write("\n");
                }
                outputStreamWriter.close();
            } catch (Throwable th) {
                try {
                    outputStreamWriter.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Throwable th3) {
            log("save locks: " + th3);
        }
        saveLocksToMirror();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized Set<String> snapshot() {
        loadLocks();
        if (!Config.lockEnabled()) {
            return new HashSet();
        }
        return new HashSet(sLocks);
    }

    private static synchronized boolean isLocked(String str) {
        if (str == null) {
            return DEBUG_TREE;
        }
        if (!Config.lockEnabled()) {
            return DEBUG_TREE;
        }
        loadLocks();
        return sLocks.contains(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized boolean toggleLock(String str) {
        boolean z;
        loadLocks();
        Set<String> set = sLocks;
        if (set.remove(str)) {
            z = DEBUG_TREE;
        } else {
            set.add(str);
            z = true;
        }
        saveLocks();
        applyBatteryUnrestricted(str, z);
        return z;
    }

    private static Resources modResources(Context context) {
        Context context2 = sModCtx;
        if (context2 != null) {
            return context2.getResources();
        }
        try {
            Context contextCreatePackageContext = context.createPackageContext("io.github.huxc573.losenhance", 2);
            sModCtx = contextCreatePackageContext;
            return contextCreatePackageContext.getResources();
        } catch (Throwable th) {
            log("modResources: " + th);
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String str) {
        try {
            L.log(TAG + str);
        } catch (Throwable th) {
        }
    }

    private static File logFile() {
        Context context = sCtx;
        File filesDir = context == null ? null : context.getFilesDir();
        if (filesDir == null) {
            File file = new File("/data/data/com.android.launcher3/files");
            if (file.isDirectory()) {
                return new File(file, LOG_FILE);
            }
            return null;
        }
        return new File(filesDir, LOG_FILE);
    }

    private static View findClearAll(ViewGroup viewGroup) {
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View childAt = viewGroup.getChildAt(i);
            if (childAt.getTag() == CLEAR_TAG) {
                return childAt;
            }
        }
        return null;
    }

    private static View findOptionText(ViewGroup viewGroup, String[] strArr, Object obj) {
        TextView textView;
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View childAt = viewGroup.getChildAt(i);
            if (childAt.getTag() != obj && (textView = (TextView) findChild(childAt, TextView.class)) != null && textView.getText() != null) {
                String lowerCase = textView.getText().toString().toLowerCase();
                for (String str : strArr) {
                    if (lowerCase.contains(str.toLowerCase())) {
                        return childAt;
                    }
                }
            }
        }
        return null;
    }

    private static void injectClearAll(Object obj, ViewGroup viewGroup, View view) {
        View viewBuildClearAllItem;
        if (!(obj instanceof View) || (viewBuildClearAllItem = buildClearAllItem((View) obj, view)) == null) {
            return;
        }
        viewGroup.addView(viewBuildClearAllItem, Math.min(viewGroup.indexOfChild(view) + 1, viewGroup.getChildCount()));
        viewGroup.requestLayout();
        log("clearAll item injected");
    }

    private static View buildClearAllItem(final View view, View view2) {
        Context context = view.getContext();
        LinearLayout linearLayout = new LinearLayout(context);
        boolean z = view2 instanceof LinearLayout;
        boolean z2 = DEBUG_TREE;
        if (z) {
            LinearLayout linearLayout2 = (LinearLayout) view2;
            linearLayout.setOrientation(linearLayout2.getOrientation());
            linearLayout.setGravity(linearLayout2.getGravity());
        } else {
            linearLayout.setOrientation(0);
            linearLayout.setGravity(16);
        }
        linearLayout.setPadding(view2.getPaddingLeft(), view2.getPaddingTop(), view2.getPaddingRight(), view2.getPaddingBottom());
        Drawable background = view2.getBackground();
        if (background != null && background.getConstantState() != null) {
            try {
                linearLayout.setBackground(background.getConstantState().newDrawable());
            } catch (Throwable th) {
            }
        } else {
            linearLayout.setBackground(background);
        }
        linearLayout.setClickable(true);
        linearLayout.setFocusable(true);
        if (view2.getLayoutParams() != null) {
            linearLayout.setLayoutParams(copyLp(view2.getLayoutParams()));
        }
        ImageView imageView = (ImageView) findChild(view2, ImageView.class);
        TextView textView = (TextView) findChild(view2, TextView.class);
        ColorStateList colorStateListResolveIconTint = resolveIconTint(imageView, textView);
        ImageView imageView2 = new ImageView(context);
        imageView2.setImageDrawable(menuIcon(context, new String[]{"ic_menu_close_clear_cancel", "ic_delete", "ic_menu_delete", "ic_close"}));
        if (imageView != null) {
            ViewGroup.LayoutParams layoutParams = imageView.getLayoutParams();
            imageView2.setLayoutParams(layoutParams != null ? copyLp(layoutParams) : new LinearLayout.LayoutParams(dp(context, 24), dp(context, 24)));
            imageView2.setScaleType(ImageView.ScaleType.FIT_CENTER);
            imageView2.setPadding(imageView.getPaddingLeft(), imageView.getPaddingTop(), imageView.getPaddingRight(), imageView.getPaddingBottom());
        } else {
            imageView2.setLayoutParams(new LinearLayout.LayoutParams(dp(context, 24), dp(context, 24)));
            imageView2.setScaleType(ImageView.ScaleType.FIT_CENTER);
        }
        imageView2.setImageTintList(colorStateListResolveIconTint);
        TextView textView2 = new TextView(context);
        textView2.setText("清除所有");
        if (textView != null) {
            textView2.setTextSize(0, textView.getTextSize());
            textView2.setTextColor(textView.getTextColors());
            textView2.setTypeface(textView.getTypeface());
            textView2.setGravity(textView.getGravity());
            textView2.setEllipsize(textView.getEllipsize());
            if (textView.getMaxLines() == 1) {
                z2 = true;
            }
            textView2.setSingleLine(z2);
            textView2.setPadding(textView.getPaddingLeft(), textView.getPaddingTop(), textView.getPaddingRight(), textView.getPaddingBottom());
            if (textView.getLayoutParams() != null) {
                textView2.setLayoutParams(copyLp(textView.getLayoutParams()));
            }
        } else {
            textView2.setPadding(dp(context, 8), 0, 0, 0);
        }
        linearLayout.addView(imageView2);
        linearLayout.addView(textView2);
        linearLayout.setTag(CLEAR_TAG);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.RecentsLock.19
            @Override // android.view.View.OnClickListener
            public void onClick(View view3) {
                try {
                    RecentsLock.closeMenu(view);
                    int[] iArrClearAllNow = RecentsLock.clearAllNow();
                    RecentsLock.toast(view.getContext(), "已清除 " + iArrClearAllNow[0] + " 个，保留 " + iArrClearAllNow[1] + " 个已锁定");
                } catch (Throwable th2) {
                    RecentsLock.log("clearAll click: " + th2);
                }
            }
        });
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int[] clearAllNow() {
        int i;
        Set<String> setSnapshot = snapshot();
        int[] iArrDismissUnlockedTaskViews = dismissUnlockedTaskViews(setSnapshot);
        int i2 = 0;
        if (iArrDismissUnlockedTaskViews[0] > 0 || iArrDismissUnlockedTaskViews[1] > 0) {
            return iArrDismissUnlockedTaskViews;
        }
        List<ActivityManager.RecentTaskInfo> listRecentTasks = recentTasks();
        if (listRecentTasks == null) {
            i = 0;
        } else {
            i = 0;
            for (ActivityManager.RecentTaskInfo recentTaskInfo : listRecentTasks) {
                String strPkgOf = pkgOf(recentTaskInfo);
                if (strPkgOf != null && setSnapshot.contains(strPkgOf)) {
                    i++;
                } else if (removeTaskById(recentTaskInfo.taskId)) {
                    i2++;
                }
            }
        }
        log("clearAllNow: removed=" + i2 + " kept=" + i + " total=" + (listRecentTasks == null ? -1 : listRecentTasks.size()));
        refreshRecentsAfterManualRemoval();
        return new int[]{i2, i};
    }

    private static boolean removeTaskById(int i) {
        try {
            Object objInvoke = Class.forName("android.app.ActivityTaskManager").getMethod("getService", new Class[0]).invoke(null, new Object[0]);
            objInvoke.getClass().getMethod("removeTask", Integer.TYPE).invoke(objInvoke, Integer.valueOf(i));
            return true;
        } catch (Throwable th) {
            log("removeTask " + i + ": " + th);
            return DEBUG_TREE;
        }
    }

    private static Drawable menuIcon(Context context, String[] strArr) {
        Drawable drawable;
        for (String str : strArr) {
            try {
                int identifier = context.getResources().getIdentifier(str, "drawable", "android");
                if (identifier != 0 && (drawable = context.getDrawable(identifier)) != null) {
                    return drawable;
                }
            } catch (Throwable th) {
            }
        }
        return null;
    }

    private static void hookTaskView(ClassLoader classLoader) {
        try {
            sCl = classLoader;
            Class<?> clsFindClass = Xp.findClass("com.android.quickstep.views.TaskView", classLoader);
            Xp.Hook hook = new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.20
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    RecentsLock.scheduleBadge(hookParam.thisObject);
                }
            };
            Xp.hookAllMethods(clsFindClass, "onTaskListVisibilityChanged", hook);
            Xp.hookAllMethods(clsFindClass, "updateTaskData", hook);
            Xp.Hook hook2 = new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.21
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    if (hookParam.args != null && hookParam.args.length > 0 && hookParam.args[0] != null) {
                        RecentsLock.sTaskCache.put(hookParam.thisObject, hookParam.args[0]);
                    }
                    RecentsLock.scheduleBadge(hookParam.thisObject);
                }
            };
            Xp.hookAllMethods(clsFindClass, "bind", hook2);
            Xp.hookAllMethods(clsFindClass, "onBind", hook2);
            Xp.hookAllMethods(clsFindClass, "onRecycle", new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.22
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    RecentsLock.sTaskCache.remove(hookParam.thisObject);
                    RecentsLock.sPkgCache.remove(hookParam.thisObject);
                    RecentsLock.sPkgTries.remove(hookParam.thisObject);
                }
            });
            Xp.hookAllMethods(clsFindClass, "onBind", hook);
            StringBuilder sb = new StringBuilder();
            for (Method method : clsFindClass.getDeclaredMethods()) {
                String name = method.getName();
                if (name.contains("Visibility") || name.contains("bind") || name.contains("Bind") || name.contains("Recycle") || name.contains("Header") || name.contains("update") || name.contains("Update") || name.contains("Inflate") || name.contains("attach")) {
                    sb.append(name).append('/').append(method.getParameterCount()).append(' ');
                }
            }
            log("TaskView candidate methods: " + ((Object) sb));
            log("hooked TaskView (lock badge)");
        } catch (Throwable th) {
            log("cannot hook TaskView: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void scheduleBadge(final Object obj) {
        if (obj == null || !Config.lockEnabled() || !Config.lockBadge()) {
            return;
        }
        Set<Object> set = sBadgePending;
        synchronized (set) {
            if (set.add(obj)) {
                sMain.post(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.23
                    @Override // java.lang.Runnable
                    public void run() {
                        synchronized (RecentsLock.sBadgePending) {
                            RecentsLock.sBadgePending.remove(obj);
                        }
                        try {
                            RecentsLock.updateLockBadge(obj);
                        } catch (Throwable th) {
                            L.hot("badge posted: " + th);
                        }
                    }
                });
            }
        }
    }

    private static String cachedPkg(Object obj) {
        int iIntValue;
        Map<Object, Object> map = sPkgCache;
        Object obj2 = map.get(obj);
        if (obj2 instanceof String) {
            return (String) obj2;
        }
        Object obj3 = PKG_UNKNOWN;
        if (obj2 == obj3) {
            return null;
        }
        String strResolvePkg = resolvePkg(obj);
        if (strResolvePkg != null) {
            map.put(obj, strResolvePkg);
            return strResolvePkg;
        }
        Map<Object, Integer> map2 = sPkgTries;
        synchronized (map2) {
            Integer num = map2.get(obj);
            iIntValue = (num == null ? 0 : num.intValue()) + 1;
            map2.put(obj, Integer.valueOf(iIntValue));
        }
        if (iIntValue >= 3) {
            map.put(obj, obj3);
            L.hot("badge: pkg 取不到，标记未知并停止重试");
        }
        return null;
    }

    private static String resolvePkg(Object obj) {
        String strPkgFromTaskContainers = pkgFromTaskContainers(obj);
        if (strPkgFromTaskContainers != null && !"com.android.launcher3".equals(strPkgFromTaskContainers)) {
            return strPkgFromTaskContainers;
        }
        Object objectField = sTaskCache.get(obj);
        if (objectField == null) {
            try {
                objectField = Xp.getObjectField(obj, "mTask");
            } catch (Throwable th) {
            }
        }
        return pkgOfTaskObject(objectField);
    }

    private static String pkgOfTaskObject(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof ComponentName) {
            return ((ComponentName) obj).getPackageName();
        }
        Object objCallMethod = Xp.callMethod(obj, "getTopComponent", new Object[0]);
        if (objCallMethod instanceof ComponentName) {
            return ((ComponentName) objCallMethod).getPackageName();
        }
        try {
            Object objectField = Xp.getObjectField(obj, "key");
            if (objectField instanceof ComponentName) {
                return ((ComponentName) objectField).getPackageName();
            }
        } catch (Throwable th) {
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void updateLockBadge(Object obj) {
        String string;
        if (!(obj instanceof View) || !Config.lockEnabled() || !Config.lockBadge()) {
            return;
        }
        registerLiveTaskView(obj);
        View view = (View) obj;
        String strCachedPkg = cachedPkg(obj);
        boolean z = strCachedPkg != null && isLocked(strCachedPkg);
        TextView textView = (TextView) findByIdName(view, new String[]{"icon_title", "title"}, 0);
        if (textView == null) {
            L.hot("badge: 没有标题视图 pkg=" + strCachedPkg);
            return;
        }
        String str = z ? "L:" + strCachedPkg : "U";
        if (str.equals(sBadgeMark.get(textView))) {
            return;
        }
        Context context = view.getContext();
        int iDp = dp(context, 14);
        if (z) {
            Drawable drawableLockDrawable = lockDrawable(context, true);
            if (drawableLockDrawable != null) {
                drawableLockDrawable.setBounds(0, 0, iDp, iDp);
                try {
                    drawableLockDrawable.setTint(-1);
                } catch (Throwable th) {
                }
                textView.setCompoundDrawablePadding(dp(context, 4));
                textView.setCompoundDrawables(null, null, drawableLockDrawable, null);
            } else {
                CharSequence text = textView.getText();
                string = text != null ? text.toString() : "";
                if (!string.startsWith("🔒")) {
                    textView.setText("🔒 " + string);
                }
            }
            L.log("卡片锁标识 -> 锁定 " + strCachedPkg);
        } else {
            Drawable[] compoundDrawables = textView.getCompoundDrawables();
            if (compoundDrawables != null && (compoundDrawables[0] != null || compoundDrawables[1] != null || compoundDrawables[2] != null || compoundDrawables[3] != null)) {
                textView.setCompoundDrawables(null, null, null, null);
            }
            CharSequence text2 = textView.getText();
            string = text2 != null ? text2.toString() : "";
            if (string.startsWith("🔒 ")) {
                textView.setText(string.substring(3));
            }
        }
        sBadgeMark.put(textView, str);
    }

    private static boolean applyTitleBadge(Object obj) {
        TextView textView;
        CharSequence text;
        try {
            if (!(obj instanceof View)) {
                return DEBUG_TREE;
            }
            View view = (View) obj;
            KeyEvent.Callback callbackFindByIdName = findByIdName(view, new String[]{"icon_title", "title"}, 0);
            if (!(callbackFindByIdName instanceof TextView)) {
                callbackFindByIdName = firstTextWithContent(view, null);
            }
            if ((callbackFindByIdName instanceof TextView) && (text = (textView = (TextView) callbackFindByIdName).getText()) != null && text.length() != 0) {
                String string = text.toString();
                String strTrim = string.replace("🔒", "").replace("🔓", "").trim();
                if (strTrim.length() == 0) {
                    return DEBUG_TREE;
                }
                String strPkgFromLabel = pkgFromLabel(textView.getContext(), strTrim);
                boolean z = strPkgFromLabel != null && isLocked(strPkgFromLabel);
                String str = strTrim + (z ? " 🔒" : "");
                if (!string.equals(str)) {
                    textView.setText(str);
                    log("title badge: " + strTrim + " pkg=" + strPkgFromLabel + " locked=" + z);
                }
                return true;
            }
            return DEBUG_TREE;
        } catch (Throwable th) {
            log("applyTitleBadge: " + th);
            return DEBUG_TREE;
        }
    }

    private static void dumpTaskIdentity(Object obj) {
        Object objectField;
        String strValueOf;
        try {
            try {
                objectField = Xp.getObjectField(obj, "viewModel");
            } catch (Throwable th) {
                log("dumpTaskIdentity/vm: " + th);
            }
        } catch (Throwable th2) {
            log("id: viewModel field err " + th2);
            objectField = null;
        }
        if (objectField != null) {
            StringBuilder sb = new StringBuilder("id: vm=" + objectField.getClass().getName() + " {");
            for (Class<?> superclass = objectField.getClass(); superclass != null && superclass != Object.class; superclass = superclass.getSuperclass()) {
                for (Field field : superclass.getDeclaredFields()) {
                    try {
                        field.setAccessible(true);
                        try {
                            strValueOf = String.valueOf(field.get(objectField));
                        } catch (Throwable th3) {
                            strValueOf = "<toString-err>";
                        }
                        if (strValueOf.length() > 120) {
                            strValueOf = strValueOf.substring(0, 120) + "...";
                        }
                        sb.append(field.getName()).append('=').append(strValueOf).append(" ; ");
                    } catch (Throwable th4) {
                        sb.append(field.getName()).append("=<err> ; ");
                    }
                }
            }
            log(sb.append('}').toString());
        }
        try {
            Object objectField2 = Xp.getObjectField(obj, "taskContainers");
            if (objectField2 instanceof List) {
                List list = (List) objectField2;
                log("id: taskContainers size=" + list.size());
                if (!list.isEmpty()) {
                    Object obj2 = list.get(0);
                    StringBuilder sb2 = new StringBuilder("id: container0 " + obj2.getClass().getName() + " [");
                    for (Method method : obj2.getClass().getMethods()) {
                        if (method.getParameterTypes().length == 0 && !method.getName().startsWith("hash")) {
                            sb2.append(method.getName()).append("() ; ");
                        }
                    }
                    log(sb2.append(']').toString());
                    String[] strArr = {"getTask", "getTaskId", "getKey", "getTaskKey"};
                    for (int i = 0; i < 4; i++) {
                        String str = strArr[i];
                        try {
                            Object objCallMethod = Xp.callMethod(obj2, str, new Object[0]);
                            log("id: container0." + str + " = " + objCallMethod);
                            if (objCallMethod != null && "getTask".equals(str)) {
                                dumpTaskObject(objCallMethod);
                            }
                        } catch (Throwable th5) {
                            log("id: container0." + str + " err " + th5.getClass().getSimpleName());
                        }
                    }
                }
            }
        } catch (Throwable th6) {
            log("dumpTaskIdentity/tc: " + th6);
        }
    }

    private static void dumpTaskObject(Object obj) {
        try {
            StringBuilder sb = new StringBuilder("id: taskObj " + obj.getClass().getName() + " {");
            for (Method method : obj.getClass().getMethods()) {
                if (method.getParameterTypes().length == 0) {
                    String name = method.getName();
                    if (name.startsWith("get") && !"getClass".equals(name)) {
                        try {
                            String strValueOf = String.valueOf(method.invoke(obj, new Object[0]));
                            if (strValueOf.length() > 100) {
                                strValueOf = strValueOf.substring(0, 100) + "...";
                            }
                            sb.append(name).append("()=").append(strValueOf).append(" ; ");
                        } catch (Throwable th) {
                        }
                    }
                }
            }
            log(sb.append('}').toString());
        } catch (Throwable th2) {
            log("dumpTaskObject: " + th2);
        }
    }

    private static String pkgFromTaskContainers(Object obj) {
        Object objCallMethod;
        try {
            Object objectField = Xp.getObjectField(obj, "taskContainers");
            if (!(objectField instanceof List)) {
                return null;
            }
            List list = (List) objectField;
            if (list.isEmpty() || (objCallMethod = Xp.callMethod(list.get(0), "getTask", new Object[0])) == null) {
                return null;
            }
            Object objCallMethod2 = Xp.callMethod(objCallMethod, "getTopComponent", new Object[0]);
            if (objCallMethod2 instanceof ComponentName) {
                return ((ComponentName) objCallMethod2).getPackageName();
            }
        } catch (Throwable th) {
            L.hot("pkgFromTaskContainers: " + th);
        }
        return null;
    }

    private static String taskViewPackage(Object obj) {
        String strPkgFromIconView;
        Map<Object, Object> map = sPkgCache;
        Object obj2 = map.get(obj);
        if (obj2 instanceof String) {
            return (String) obj2;
        }
        String strPkgFromTaskContainers = pkgFromTaskContainers(obj);
        if (strPkgFromTaskContainers != null && !"com.android.launcher3".equals(strPkgFromTaskContainers)) {
            map.put(obj, strPkgFromTaskContainers);
            return strPkgFromTaskContainers;
        }
        Object objectField = sTaskCache.get(obj);
        if (objectField == null) {
            try {
                objectField = Xp.getObjectField(obj, "mTask");
            } catch (Throwable th) {
            }
        }
        String strPkgOfTaskObject = pkgOfTaskObject(objectField);
        if (strPkgOfTaskObject != null && !"com.android.launcher3".equals(strPkgOfTaskObject)) {
            sPkgCache.put(obj, strPkgOfTaskObject);
            return strPkgOfTaskObject;
        }
        if ((obj instanceof View) && (strPkgFromIconView = pkgFromIconView((View) obj)) != null && !"com.android.launcher3".equals(strPkgFromIconView)) {
            sPkgCache.put(obj, strPkgFromIconView);
            return strPkgFromIconView;
        }
        return null;
    }

    private static void hookClearAllButtonLongPress(ClassLoader classLoader) {
        try {
            Class<?> clsFindClass = Xp.findClass("com.android.quickstep.views.ClearAllButton", classLoader);
            boolean z = false;
            for (Method method : clsFindClass.getDeclaredMethods()) {
                if ("onTouchEvent".equals(method.getName()) && method.getParameterCount() == 1) {
                    z = true;
                }
            }
            log("ClearAllButton found: onTouchEvent=" + z + " super=" + clsFindClass.getSuperclass().getName());
            Xp.Hook hook = new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.24
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        if (hookParam.thisObject instanceof View) {
                            RecentsLock.attachClearAllLongPress((View) hookParam.thisObject, "native");
                        }
                    } catch (Throwable th) {
                        RecentsLock.log("native clearAll longPress attach: " + th);
                    }
                }
            };
            Xp.hookAllConstructors(clsFindClass, hook);
            Xp.hookAllMethods(clsFindClass, "onFinishInflate", hook);
            Xp.hookAllMethods(clsFindClass, "onAttachedToWindow", hook);
            if (z) {
                Xp.hookAllMethods(clsFindClass, "onTouchEvent", new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.25
                    @Override // io.github.huxc573.losenhance.Xp.Hook
                    protected void before(Xp.HookParam hookParam) {
                        try {
                            RecentsLock.trackClearAllTouch((View) hookParam.thisObject, (MotionEvent) hookParam.args[0], hookParam);
                        } catch (Throwable th) {
                            RecentsLock.log("native clearAll longPress touch: " + th);
                        }
                    }
                });
            }
        } catch (Throwable th) {
            log("cannot hook ClearAllButton: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void trackClearAllTouch(final View view, MotionEvent motionEvent, Xp.HookParam hookParam) {
        if (view == null || motionEvent == null) {
            return;
        }
        switch (motionEvent.getActionMasked()) {
            case 0:
                if (Config.clearAllLongPressRunningServices()) {
                    Runnable runnable = new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.26
                        @Override // java.lang.Runnable
                        public void run() {
                            if (RecentsLock.fireClearAllLongPress(view.getContext(), "native-touch")) {
                                boolean unused = RecentsLock.sTouchLongFired = true;
                            }
                        }
                    };
                    sTouchRunnable = runnable;
                    sTouchLongFired = DEBUG_TREE;
                    new Handler(Looper.getMainLooper()).postDelayed(runnable, LONGPRESS_MS);
                    break;
                }
                break;
            case 1:
            case 3:
                if (sTouchRunnable != null) {
                    new Handler(Looper.getMainLooper()).removeCallbacks(sTouchRunnable);
                    sTouchRunnable = null;
                }
                if (sTouchLongFired) {
                    sTouchLongFired = DEBUG_TREE;
                    view.setPressed(DEBUG_TREE);
                    hookParam.setResult(Boolean.TRUE);
                    log("native clearAll up swallowed after long press");
                }
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void attachClearAllLongPress(View view, final String str) {
        if (view == null) {
            return;
        }
        view.setLongClickable(true);
        view.setOnLongClickListener(new View.OnLongClickListener() { // from class: io.github.huxc573.losenhance.RecentsLock.27
            @Override // android.view.View.OnLongClickListener
            public boolean onLongClick(View view2) {
                return RecentsLock.fireClearAllLongPress(view2.getContext(), str + "-listener");
            }
        });
        log("clearAll longPress attached (" + str + ") longClickable=" + view.isLongClickable());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean fireClearAllLongPress(Context context, String str) {
        String str2;
        if (!Config.clearAllLongPressRunningServices()) {
            log("clearAll long press ignored (" + str + "): switch off");
            return DEBUG_TREE;
        }
        long jUptimeMillis = SystemClock.uptimeMillis();
        if (jUptimeMillis < sLongPressGuardUntil) {
            return true;
        }
        sLongPressGuardUntil = jUptimeMillis + 1500;
        boolean zOpenRunningServices = openRunningServices(context);
        if (zOpenRunningServices) {
            if (RunningServices.lastHookReady()) {
                str2 = "打开「正在运行的服务」";
            } else {
                str2 = "已打开设置：请在 LSPosed 里给本模块勾选「系统设置」";
            }
            toast(context, str2);
        } else {
            toast(context, "「正在运行的服务」打不开");
        }
        log("clearAll long press (" + str + ") -> running services ok=" + zOpenRunningServices + " settingsHookReady=" + RunningServices.lastHookReady());
        return zOpenRunningServices;
    }

    private static boolean openRunningServices(Context context) {
        String strOpen = RunningServices.open(context);
        log("openRunningServices -> " + (strOpen == null ? "ok" : "failed: " + strOpen));
        if (strOpen == null) {
            return true;
        }
        return DEBUG_TREE;
    }

    private static void hookOverviewActions(ClassLoader classLoader) {
        try {
            Class<?> clsFindClass = Xp.findClass("com.android.quickstep.views.OverviewActionsView", classLoader);
            Xp.Hook hook = new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.28
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        RecentsLock.ensureClearAllButton((View) hookParam.thisObject);
                    } catch (Throwable th) {
                        RecentsLock.log("overview: " + th);
                    }
                }
            };
            Xp.hookAllConstructors(clsFindClass, hook);
            Xp.hookAllMethods(clsFindClass, "onFinishInflate", hook);
            Xp.hookAllMethods(clsFindClass, "updateDisabledFlags", hook);
            log("hooked OverviewActionsView");
        } catch (Throwable th) {
            log("cannot hook OverviewActionsView: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void ensureClearAllButton(View view) {
        View viewFindButtonByText;
        if (view == null || view.findViewWithTag(ACTIONS_BTN_TAG) != null || (viewFindButtonByText = findButtonByText(view, new String[]{"屏幕截图", "截屏", "screenshot"})) == null || !(viewFindButtonByText.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup viewGroup = (ViewGroup) viewFindButtonByText.getParent();
        if (Config.fullScreenshot()) {
            bindFullScreenshot(viewFindButtonByText);
        } else {
            log("full screenshot switch off, keep native screenshot");
        }
        if (!Config.clearAllButton()) {
            log("clearAll button switch off, skip");
            return;
        }
        final View viewCloneButton = cloneButton(viewFindButtonByText.getContext(), viewFindButtonByText);
        if (viewCloneButton == null) {
            return;
        }
        viewCloneButton.setTag(ACTIONS_BTN_TAG);
        viewCloneButton.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.RecentsLock.29
            @Override // android.view.View.OnClickListener
            public void onClick(View view2) {
                try {
                    int[] iArrClearAllNow = RecentsLock.clearAllNow();
                    RecentsLock.toast(view2.getContext(), "已清除 " + iArrClearAllNow[0] + " 个，保留 " + iArrClearAllNow[1] + " 个已锁定");
                } catch (Throwable th) {
                    RecentsLock.log("clearAll btn: " + th);
                }
            }
        });
        attachClearAllLongPress(viewCloneButton, "bar");
        viewGroup.addView(viewCloneButton, Math.min(viewGroup.indexOfChild(viewFindButtonByText) + 1, viewGroup.getChildCount()));
        viewGroup.requestLayout();
        log("clearAll button added next to screenshot");
        viewCloneButton.post(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.30
            @Override // java.lang.Runnable
            public void run() {
                try {
                    int[] iArr = new int[2];
                    viewCloneButton.getLocationOnScreen(iArr);
                    RecentsLock.log("clearAll button at " + iArr[0] + "," + iArr[1] + " size=" + viewCloneButton.getWidth() + "x" + viewCloneButton.getHeight() + " shown=" + viewCloneButton.isShown());
                } catch (Throwable th) {
                    RecentsLock.log("clearAll button pos: " + th);
                }
            }
        });
    }

    private static View findButtonByText(View view, String[] strArr) {
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            String lowerCase = text == null ? "" : text.toString().toLowerCase();
            for (String str : strArr) {
                if (lowerCase.contains(str.toLowerCase())) {
                    return view;
                }
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View viewFindButtonByText = findButtonByText(viewGroup.getChildAt(i), strArr);
                if (viewFindButtonByText != null) {
                    return viewFindButtonByText;
                }
            }
            return null;
        }
        return null;
    }

    private static View cloneButton(Context context, View view) {
        try {
            if (!(view instanceof TextView)) {
                return null;
            }
            TextView textView = (TextView) view;
            TextView textView2 = new TextView(context);
            textView2.setText("清除所有");
            textView2.setTextSize(0, textView.getTextSize());
            textView2.setTextColor(textView.getTextColors());
            textView2.setTypeface(textView.getTypeface());
            textView2.setGravity(textView.getGravity());
            textView2.setSingleLine(textView.getMaxLines() == 1);
            textView2.setPadding(textView.getPaddingLeft(), textView.getPaddingTop(), textView.getPaddingRight(), textView.getPaddingBottom());
            Drawable background = textView.getBackground();
            if (background != null && background.getConstantState() != null) {
                try {
                    textView2.setBackground(background.getConstantState().newDrawable());
                } catch (Throwable th) {
                }
            } else {
                textView2.setBackground(background);
            }
            Drawable[] compoundDrawables = textView.getCompoundDrawables();
            Drawable[] compoundDrawablesRelative = textView.getCompoundDrawablesRelative();
            textView2.setCompoundDrawablePadding(textView.getCompoundDrawablePadding());
            Drawable drawable = compoundDrawablesRelative[0];
            if (drawable != null || compoundDrawablesRelative[1] != null || compoundDrawablesRelative[2] != null || compoundDrawablesRelative[3] != null) {
                textView2.setCompoundDrawablesRelative(drawable, compoundDrawablesRelative[1], compoundDrawablesRelative[2], compoundDrawablesRelative[3]);
            } else {
                Drawable drawable2 = compoundDrawables[0];
                if (drawable2 != null || compoundDrawables[1] != null || compoundDrawables[2] != null || compoundDrawables[3] != null) {
                    textView2.setCompoundDrawables(drawable2, compoundDrawables[1], compoundDrawables[2], compoundDrawables[3]);
                }
            }
            textView2.setMinWidth(textView.getMinWidth());
            textView2.setMinimumWidth(textView.getMinimumWidth());
            textView2.setMinHeight(textView.getMinHeight());
            textView2.setMinimumHeight(textView.getMinimumHeight());
            if (textView.getLayoutParams() != null) {
                ViewGroup.LayoutParams layoutParamsCopyLp = copyLp(textView.getLayoutParams());
                if (layoutParamsCopyLp instanceof LinearLayout.LayoutParams) {
                    LinearLayout.LayoutParams layoutParams = (LinearLayout.LayoutParams) layoutParamsCopyLp;
                    layoutParams.leftMargin = dp(context, 8);
                    layoutParams.rightMargin = dp(context, 8);
                }
                textView2.setLayoutParams(layoutParamsCopyLp);
            }
            if (textView2.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams marginLayoutParams = (ViewGroup.MarginLayoutParams) textView2.getLayoutParams();
                if (marginLayoutParams.leftMargin <= 0) {
                    marginLayoutParams.leftMargin = dp(context, 12);
                }
            }
            textView2.setClickable(true);
            textView2.setFocusable(true);
            return textView2;
        } catch (Throwable th2) {
            log("cloneButton: " + th2);
            return null;
        }
    }

    private static View findArrowView(View view) {
        int id = view.getId();
        if (id != -1 && (view instanceof ImageView)) {
            String lowerCase = "";
            try {
                lowerCase = view.getResources().getResourceEntryName(id).toLowerCase();
            } catch (Throwable th) {
            }
            if (lowerCase.contains("menu") || lowerCase.contains("arrow") || lowerCase.contains("expand") || lowerCase.contains("chevron") || lowerCase.contains("more")) {
                return view;
            }
        }
        try {
            CharSequence contentDescription = view.getContentDescription();
            if (contentDescription != null && (view instanceof ImageView)) {
                String lowerCase2 = contentDescription.toString().toLowerCase();
                if (lowerCase2.contains("menu") || lowerCase2.contains("option") || lowerCase2.contains("菜单") || lowerCase2.contains("更多") || lowerCase2.contains("选项")) {
                    return view;
                }
            }
        } catch (Throwable th2) {
        }
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View viewFindArrowView = findArrowView(viewGroup.getChildAt(i));
                if (viewFindArrowView != null) {
                    return viewFindArrowView;
                }
            }
            return null;
        }
        return null;
    }

    private static View findTitleView(View view) {
        CharSequence text;
        View viewFindByIdName = findByIdName(view, new String[]{"title", "name", "label"}, 0);
        if (viewFindByIdName instanceof TextView) {
            TextView textView = (TextView) viewFindByIdName;
            if (textView.getText() != null && textView.getText().length() > 0) {
                return viewFindByIdName;
            }
        }
        if ((view instanceof TextView) && (text = ((TextView) view).getText()) != null && text.length() > 0) {
            return view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View viewFindTitleView = findTitleView(viewGroup.getChildAt(i));
                if (viewFindTitleView != null) {
                    return viewFindTitleView;
                }
            }
            return null;
        }
        return null;
    }

    private static View findByIdName(View view, String[] strArr, int i) {
        try {
            int id = view.getId();
            if (id != -1) {
                String lowerCase = view.getResources().getResourceEntryName(id).toLowerCase();
                for (String str : strArr) {
                    if (lowerCase.contains(str)) {
                        return view;
                    }
                }
            }
        } catch (Throwable th) {
        }
        if (i > 6 || !(view instanceof ViewGroup)) {
            return null;
        }
        ViewGroup viewGroup = (ViewGroup) view;
        for (int i2 = 0; i2 < viewGroup.getChildCount(); i2++) {
            View viewFindByIdName = findByIdName(viewGroup.getChildAt(i2), strArr, i + 1);
            if (viewFindByIdName != null) {
                return viewFindByIdName;
            }
        }
        return null;
    }

    private static void dumpIds(View view, StringBuilder sb, int i) {
        if (view == null || i > 5) {
            return;
        }
        try {
            int id = view.getId();
            String strValueOf = "-";
            if (id != -1) {
                try {
                    strValueOf = view.getResources().getResourceEntryName(id);
                } catch (Throwable th) {
                    strValueOf = String.valueOf(id);
                }
            }
            sb.append(view.getClass().getSimpleName()).append('#').append(strValueOf);
            CharSequence contentDescription = view.getContentDescription();
            if (contentDescription != null) {
                sb.append('\"').append(contentDescription).append('\"');
            }
            sb.append(' ');
        } catch (Throwable th2) {
            sb.append("? ");
        }
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i2 = 0; i2 < viewGroup.getChildCount() && i2 < 12; i2++) {
                dumpIds(viewGroup.getChildAt(i2), sb, i + 1);
            }
        }
    }

    private static String idName(View view) {
        try {
            int id = view.getId();
            if (id == -1) {
                return "-";
            }
            return view.getResources().getResourceEntryName(id);
        } catch (Throwable th) {
            return "?";
        }
    }

    private static String pkgFromIconView(View view) {
        View viewFindByIdName = findByIdName(view, new String[]{"icon_view"}, 0);
        if (viewFindByIdName == null) {
            viewFindByIdName = findByIdName(view, new String[]{"icon"}, 0);
        }
        if (viewFindByIdName != null) {
            String[] strArr = {"getPackageName", "getComponentName", "getIntent"};
            for (int i = 0; i < 3; i++) {
                try {
                    String strExtractPkg = extractPkg(viewFindByIdName.getClass().getMethod(strArr[i], new Class[0]).invoke(viewFindByIdName, new Object[0]));
                    if (strExtractPkg != null && !"com.android.launcher3".equals(strExtractPkg)) {
                        return strExtractPkg;
                    }
                } catch (Throwable th) {
                }
            }
        }
        View viewFindByIdName2 = findByIdName(view, new String[]{"icon_title"}, 0);
        if (!(viewFindByIdName2 instanceof TextView)) {
            return null;
        }
        CharSequence text = ((TextView) viewFindByIdName2).getText();
        String strPkgFromLabel = pkgFromLabel(view.getContext(), text != null ? text.toString() : null);
        L.hot("icon title=" + ((Object) text) + " -> pkg=" + strPkgFromLabel);
        return strPkgFromLabel;
    }

    private static String extractPkg(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof ComponentName) {
            return ((ComponentName) obj).getPackageName();
        }
        if (obj instanceof Intent) {
            Intent intent = (Intent) obj;
            if (intent.getComponent() != null) {
                return intent.getComponent().getPackageName();
            }
            return null;
        }
        Object objInvoke = obj.getClass().getMethod("getPackageName", new Class[0]).invoke(obj, new Object[0]);
        if (objInvoke instanceof String) {
            return (String) objInvoke;
        }
        Object objectField = Xp.getObjectField(obj, "componentName");
        if (objectField instanceof ComponentName) {
            return ((ComponentName) objectField).getPackageName();
        }
        try {
            return extractPkg(Xp.getObjectField(obj, "intent"));
        } catch (Throwable th) {
            return null;
        }
    }

    private static void registerLiveTaskView(Object obj) {
        if (obj == null) {
            return;
        }
        Map<Object, Boolean> map = sLiveTaskViews;
        synchronized (map) {
            map.put(obj, Boolean.TRUE);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void refreshBadgeForMenu(Object obj, String str) {
        Object objectField;
        try {
            objectField = Xp.callMethod(obj, "getTaskContainer", new Object[0]);
        } catch (Throwable th) {
            objectField = null;
        }
        if (objectField == null) {
            try {
                objectField = Xp.getObjectField(obj, "taskContainer");
            } catch (Throwable th2) {
            }
        }
        try {
            if (objectField instanceof View) {
                if (str != null) {
                    sPkgCache.put(objectField, str);
                }
                registerLiveTaskView(objectField);
                updateLockBadge(objectField);
                log("badge refreshed for menu card pkg=" + str);
                return;
            }
            log("badge refresh: no task container on menu");
        } catch (Throwable th3) {
            log("refreshBadgeForMenu: " + th3);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void scheduleBadgeRefresh(final Object obj, final String str) {
        try {
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.31
                @Override // java.lang.Runnable
                public void run() {
                    RecentsLock.refreshBadgeForMenu(obj, str);
                    RecentsLock.refreshLockBadges();
                }
            }, 600L);
        } catch (Throwable th) {
            log("scheduleBadgeRefresh: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void refreshLockBadges() {
        ArrayList arrayList;
        Map<Object, Boolean> map = sLiveTaskViews;
        synchronized (map) {
            arrayList = new ArrayList(map.keySet());
        }
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            updateLockBadge(it.next());
        }
        log("badges refreshed (" + arrayList.size() + ")");
    }

    private static String pkgFromTaskId(int i) {
        Map<Integer, String> map = sTaskIdPkg;
        String str = map.get(Integer.valueOf(i));
        if (str != null) {
            if ("-".equals(str)) {
                return null;
            }
            return str;
        }
        String strPkgFromTaskIdUncached = pkgFromTaskIdUncached(i);
        if (map.size() > 256) {
            map.clear();
        }
        map.put(Integer.valueOf(i), strPkgFromTaskIdUncached != null ? strPkgFromTaskIdUncached : "-");
        return strPkgFromTaskIdUncached;
    }

    private static String pkgFromTaskIdUncached(int i) {
        String strPkgViaQuickstep = pkgViaQuickstep(i);
        if (strPkgViaQuickstep != null) {
            return strPkgViaQuickstep;
        }
        List<ActivityManager.RecentTaskInfo> listRecentTasks = recentTasks();
        String strMatchTaskId = matchTaskId(listRecentTasks, i);
        if (strMatchTaskId != null) {
            return strMatchTaskId;
        }
        try {
            Object objInvokeAny = invokeAny(Class.forName("android.app.ActivityTaskManager").getMethod("getService", new Class[0]).invoke(null, new Object[0]), new String[]{"getRecentTasks", "getTasks"}, new Class[][]{new Class[]{Integer.TYPE, Integer.TYPE, Integer.TYPE}, new Class[]{Integer.TYPE, Boolean.TYPE, Boolean.TYPE, Integer.TYPE}, new Class[]{Integer.TYPE, Boolean.TYPE, Integer.TYPE}, new Class[]{Integer.TYPE}}, new Object[][]{new Object[]{60, 0, 0}, new Object[]{60, Boolean.valueOf(DEBUG_TREE), Boolean.valueOf(DEBUG_TREE), 0}, new Object[]{60, Boolean.valueOf(DEBUG_TREE), 0}, new Object[]{60}});
            if (objInvokeAny != null && !(objInvokeAny instanceof List)) {
                try {
                    Object objInvoke = objInvokeAny.getClass().getMethod("getList", new Class[0]).invoke(objInvokeAny, new Object[0]);
                    if (objInvoke instanceof List) {
                        objInvokeAny = objInvoke;
                    }
                } catch (Throwable th) {
                }
            }
            if (objInvokeAny instanceof List) {
                List list = (List) objInvokeAny;
                String strMatchTaskId2 = matchTaskId(list, i);
                L.hot("atm tasks=" + list.size() + " taskId=" + i + " -> " + strMatchTaskId2);
                if (strMatchTaskId2 != null) {
                    return strMatchTaskId2;
                }
            } else {
                L.hot("atm returned " + (objInvokeAny == null ? "null" : objInvokeAny.getClass().getName()));
            }
        } catch (Throwable th2) {
            L.hot("atm getTasks: " + th2);
        }
        L.hot("taskId " + i + " not found (am=" + (listRecentTasks == null ? -1 : listRecentTasks.size()) + ")");
        return null;
    }

    private static String matchTaskId(List<ActivityManager.RecentTaskInfo> list, int i) {
        if (list == null) {
            return null;
        }
        Iterator<ActivityManager.RecentTaskInfo> it = list.iterator();
        while (it.hasNext()) {
            ActivityManager.RecentTaskInfo next = it.next();
            if (next.taskId == i) {
                return pkgOf(next);
            }
            continue;
        }
        return null;
    }

    private static String pkgFromLabel(Context context, String str) {
        if (context == null || str == null || str.length() == 0) {
            return null;
        }
        Map<String, String> map = sLabelPkgCache;
        synchronized (map) {
            if (map.containsKey(str)) {
                return map.get(str);
            }
            String strQueryLabel = queryLabel(context, str);
            synchronized (map) {
                if (map.size() > 512) {
                    map.clear();
                }
                map.put(str, strQueryLabel);
            }
            return strQueryLabel;
        }
    }

    private static String queryLabel(Context context, String str) {
        CharSequence charSequenceLoadLabel;
        try {
            PackageManager packageManager = context.getPackageManager();
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.LAUNCHER");
            String str2 = null;
            for (ResolveInfo resolveInfo : packageManager.queryIntentActivities(intent, 0)) {
                if (resolveInfo.activityInfo != null) {
                    try {
                        charSequenceLoadLabel = resolveInfo.loadLabel(packageManager);
                    } catch (Throwable th) {
                        charSequenceLoadLabel = null;
                    }
                    if (charSequenceLoadLabel != null && str.equals(charSequenceLoadLabel.toString())) {
                        if (str2 != null && !str2.equals(resolveInfo.activityInfo.packageName)) {
                            return null;
                        }
                        str2 = resolveInfo.activityInfo.packageName;
                    }
                }
            }
            return str2;
        } catch (Throwable th2) {
            L.hot("pkgFromLabel: " + th2);
            return null;
        }
    }

    private static Object invokeAny(Object obj, String[] strArr, Class<?>[][] clsArr, Object[][] objArr) {
        for (String str : strArr) {
            for (int i = 0; i < clsArr.length; i++) {
                try {
                    Object objInvoke = obj.getClass().getMethod(str, clsArr[i]).invoke(obj, objArr[i]);
                    if (objInvoke != null) {
                        return objInvoke;
                    }
                } catch (Throwable th) {
                }
            }
        }
        return null;
    }

    private static String pkgViaQuickstep(int i) {
        try {
            Object objCallStaticMethod = Xp.callStaticMethod(Xp.findClass("com.android.systemui.shared.system.ActivityManagerWrapper", sCl), "getInstance", new Object[0]);
            if (objCallStaticMethod == null) {
                return null;
            }
            Object objCallMethod = Xp.callMethod(objCallStaticMethod, "getRunningTasks", Boolean.FALSE);
            if (!(objCallMethod instanceof Object[])) {
                L.hot("quickstep amw: unexpected " + (objCallMethod == null ? "null" : objCallMethod.getClass().getName()));
                return null;
            }
            for (Object obj : (Object[]) objCallMethod) {
                try {
                    Object objectField = Xp.getObjectField(obj, "taskId");
                    if ((objectField instanceof Integer) && ((Integer) objectField).intValue() == i) {
                        Object objectField2 = Xp.getObjectField(obj, "baseActivity");
                        if (objectField2 instanceof ComponentName) {
                            String packageName = ((ComponentName) objectField2).getPackageName();
                            L.hot("quickstep pkg for " + i + " = " + packageName);
                            return packageName;
                        }
                        continue;
                    }
                } catch (Throwable th) {
                }
            }
            return null;
        } catch (Throwable th2) {
            L.hot("quickstep path failed: " + th2);
        }
    }

    private static void applyLockIcon(TextView textView, View view, boolean z) {
        Drawable[] compoundDrawables;
        Drawable drawable;
        try {
            Context context = textView.getContext();
            int iDp = dp(context, 22);
            int iDp2 = dp(context, 22);
            if ((view instanceof TextView) && (drawable = (compoundDrawables = ((TextView) view).getCompoundDrawables())[0]) != null && drawable.getIntrinsicWidth() > 0) {
                iDp = compoundDrawables[0].getIntrinsicWidth();
                iDp2 = compoundDrawables[0].getIntrinsicHeight();
            }
            Drawable drawableLockDrawable = lockDrawable(context, z);
            if (drawableLockDrawable == null) {
                return;
            }
            drawableLockDrawable.setBounds(0, 0, iDp, iDp2);
            textView.setCompoundDrawables(drawableLockDrawable, null, null, null);
            try {
                textView.setCompoundDrawableTintList(null);
            } catch (Throwable th) {
            }
            log("lock icon applied w=" + iDp + " h=" + iDp2);
        } catch (Throwable th2) {
            log("applyLockIcon: " + th2);
        }
    }

    private static void scheduleDesktopScan(Object obj) {
        try {
            if (obj == null) {
                log("desktop scan: launcher is null");
                return;
            }
            Object objCallMethod = Xp.callMethod(obj, "getDragLayer", new Object[0]);
            if (!(objCallMethod instanceof View)) {
                log("desktop scan: no dragLayer (" + (objCallMethod == null ? "null" : objCallMethod.getClass().getName()) + ")");
                return;
            }
            final View view = (View) objCallMethod;
            view.postDelayed(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.32
                @Override // java.lang.Runnable
                public void run() {
                    RecentsLock.logChildren("desktop scan @200ms", view);
                    RecentsLock.scanAndInjectDesktopMenu(view);
                }
            }, 200L);
            view.postDelayed(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.33
                @Override // java.lang.Runnable
                public void run() {
                    RecentsLock.scanAndInjectDesktopMenu(view);
                }
            }, 600L);
        } catch (Throwable th) {
            log("scheduleDesktopScan: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void logChildren(String str, View view) {
        try {
            StringBuilder sb = new StringBuilder();
            if (view instanceof ViewGroup) {
                ViewGroup viewGroup = (ViewGroup) view;
                for (int i = 0; i < viewGroup.getChildCount(); i++) {
                    sb.append(viewGroup.getChildAt(i).getClass().getSimpleName()).append(' ');
                }
            }
            log(str + ": " + ((Object) sb));
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void scanAndInjectDesktopMenu(View view) {
        try {
            View viewFindOptionsPopup = findOptionsPopup(view);
            if (viewFindOptionsPopup == null) {
                return;
            }
            log("desktop scan: found " + viewFindOptionsPopup.getClass().getName() + " shown=" + viewFindOptionsPopup.isShown());
            injectIntoDesktopOptions(viewFindOptionsPopup);
        } catch (Throwable th) {
            log("scanAndInjectDesktopMenu: " + th);
        }
    }

    private static View findOptionsPopup(View view) {
        if (view == null) {
            return null;
        }
        if (view.getClass().getName().contains("OptionsPopupView")) {
            return view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View viewFindOptionsPopup = findOptionsPopup(viewGroup.getChildAt(i));
                if (viewFindOptionsPopup != null) {
                    return viewFindOptionsPopup;
                }
            }
        }
        return null;
    }

    private static View firstViewIn(Collection<?> collection) {
        if (collection == null) {
            return null;
        }
        for (Object obj : collection) {
            if (obj instanceof View) {
                View view = (View) obj;
                if (view.getParent() instanceof ViewGroup) {
                    return view;
                }
            }
        }
        return null;
    }

    private static String brief(Collection<?> collection) {
        if (collection == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("[");
        Iterator<?> it = collection.iterator();
        int i = 0;
        while (it.hasNext()) {
            Object next = it.next();
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(next == null ? "null" : next.getClass().getSimpleName());
            i++;
            if (i >= 6) {
                sb.append(" ...");
                break;
            }
        }
        return sb.append(']').toString();
    }

    private static void dumpViewTree(View view, int i, StringBuilder sb, int[] iArr) {
        CharSequence text;
        if (view == null || i > 6) {
            return;
        }
        if (iArr[0] > 80 || sb.length() > 4000) {
            return;
        }
        iArr[0] = iArr[0] + 1;
        for (int i2 = 0; i2 < i; i2++) {
            sb.append("  ");
        }
        sb.append(view.getClass().getSimpleName());
        if ((view instanceof TextView) && (text = ((TextView) view).getText()) != null && text.length() > 0) {
            sb.append('\"').append(text).append('\"');
        }
        if (view.isClickable()) {
            sb.append(" [clk]");
        }
        sb.append(' ').append(view.getWidth()).append('x').append(view.getHeight());
        sb.append('\n');
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i3 = 0; i3 < viewGroup.getChildCount(); i3++) {
                dumpViewTree(viewGroup.getChildAt(i3), i + 1, sb, iArr);
            }
        }
    }

    private static View findMenuItemView(View view) {
        if (!(view instanceof ViewGroup)) {
            return null;
        }
        ViewGroup viewGroup = (ViewGroup) view;
        int i = 0;
        for (int i2 = 0; i2 < viewGroup.getChildCount(); i2++) {
            View childAt = viewGroup.getChildAt(i2);
            if ((childAt instanceof ViewGroup) && firstTextWithContent(childAt, null) != null) {
                i++;
            }
        }
        if (i >= 2) {
            for (int i3 = 0; i3 < viewGroup.getChildCount(); i3++) {
                View childAt2 = viewGroup.getChildAt(i3);
                if ((childAt2 instanceof ViewGroup) && firstTextWithContent(childAt2, null) != null) {
                    return childAt2;
                }
            }
        }
        for (int i4 = 0; i4 < viewGroup.getChildCount(); i4++) {
            View viewFindMenuItemView = findMenuItemView(viewGroup.getChildAt(i4));
            if (viewFindMenuItemView != null) {
                return viewFindMenuItemView;
            }
        }
        return null;
    }

    private static void scheduleDesktopInject(final Object obj) {
        if (!(obj instanceof View) || !Config.lockEntryMenu()) {
            return;
        }
        final View view = (View) obj;
        final int[] iArr = {0};
        view.postDelayed(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.34
            @Override // java.lang.Runnable
            public void run() {
                int[] iArr2 = iArr;
                boolean z = true;
                iArr2[0] = iArr2[0] + 1;
                try {
                    Object objectField = Xp.getObjectField(obj, "mItemMap");
                    if (!(objectField instanceof Map) || ((Map) objectField).isEmpty()) {
                        z = false;
                    }
                } catch (Throwable th) {
                    z = false;
                }
                if (z || iArr[0] >= 8) {
                    RecentsLock.log("desktop inject: attempt " + iArr[0] + " itemsReady=" + z);
                    RecentsLock.injectIntoDesktopOptions(obj);
                } else {
                    view.postDelayed(this, 120L);
                }
            }
        }, 120L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void injectIntoDesktopOptions(final Object obj) {
        View viewFindMenuItemView;
        try {
            if (!(obj instanceof View)) {
                log("desktop inject: not a view");
                return;
            }
            if (!Config.lockEntryMenu()) {
                return;
            }
            Object objectField = Xp.getObjectField(obj, "mItemMap");
            StringBuilder sb = new StringBuilder();
            String simpleName = "null";
            if (objectField instanceof Map) {
                Map map = (Map) objectField;
                log("desktop inject: mItemMap=" + objectField.getClass().getSimpleName() + " size=" + map.size() + " keys=" + brief(map.keySet()) + " values=" + brief(map.values()));
                viewFindMenuItemView = firstViewIn(map.keySet());
                if (viewFindMenuItemView == null) {
                    viewFindMenuItemView = firstViewIn(map.values());
                }
            } else {
                log("desktop inject: mItemMap is " + (objectField == null ? "null" : objectField.getClass().getName()));
                viewFindMenuItemView = null;
            }
            if (viewFindMenuItemView == null) {
                dumpViewTree((View) obj, 0, sb, new int[]{0});
                log("popup tree:\n" + ((Object) sb));
                viewFindMenuItemView = findMenuItemView((View) obj);
                StringBuilder sbAppend = new StringBuilder().append("desktop inject: heuristic model=");
                if (viewFindMenuItemView != null) {
                    simpleName = viewFindMenuItemView.getClass().getSimpleName();
                }
                log(sbAppend.append(simpleName).toString());
            }
            if (viewFindMenuItemView == null) {
                log("desktop inject: no model view with a parent");
                return;
            }
            if (!(viewFindMenuItemView.getParent() instanceof ViewGroup)) {
                log("desktop inject: model has no ViewGroup parent");
                return;
            }
            ViewGroup viewGroup = (ViewGroup) viewFindMenuItemView.getParent();
            if (alreadyInjected(viewGroup)) {
                log("desktop inject: already injected");
                return;
            }
            final Context context = viewFindMenuItemView.getContext();
            final View viewCloneViewTree = cloneViewTree(viewFindMenuItemView, context);
            if (viewCloneViewTree == null) {
                log("desktop inject: clone failed");
                return;
            }
            if (viewCloneViewTree instanceof ViewGroup) {
                ViewGroup viewGroup2 = (ViewGroup) viewCloneViewTree;
                for (int childCount = viewGroup2.getChildCount() - 1; childCount >= 0; childCount--) {
                    if (!(viewGroup2.getChildAt(childCount) instanceof TextView)) {
                        viewGroup2.removeViewAt(childCount);
                    }
                }
            }
            TextView textViewFirstTextWithContent = (TextView) findChild(viewCloneViewTree, TextView.class);
            if (textViewFirstTextWithContent == null) {
                textViewFirstTextWithContent = firstTextWithContent(viewCloneViewTree, null);
            }
            if (textViewFirstTextWithContent == null) {
                log("desktop inject: no TextView in model " + viewFindMenuItemView.getClass().getName());
                return;
            }
            textViewFirstTextWithContent.setText("一键锁屏");
            applyLockIcon(textViewFirstTextWithContent, viewFindMenuItemView, true);
            viewCloneViewTree.setTag(ITEM_TAG);
            viewCloneViewTree.setClickable(true);
            viewCloneViewTree.setFocusable(true);
            viewCloneViewTree.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.RecentsLock.35
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    try {
                        RecentsLock.closeMenu(obj);
                    } catch (Throwable th) {
                    }
                    RecentsLock.lockScreenNative(context, RecentsLock.sCl);
                    RecentsLock.log("desktop lock screen item clicked");
                }
            });
            viewGroup.addView(viewCloneViewTree);
            log("desktop inject: ok into " + viewGroup.getClass().getSimpleName() + " children=" + viewGroup.getChildCount());
            viewCloneViewTree.post(new Runnable() { // from class: io.github.huxc573.losenhance.RecentsLock.36
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        int[] iArr = new int[2];
                        viewCloneViewTree.getLocationOnScreen(iArr);
                        RecentsLock.log("desktop inject item at " + iArr[0] + "," + iArr[1] + " size=" + viewCloneViewTree.getWidth() + "x" + viewCloneViewTree.getHeight() + " shown=" + viewCloneViewTree.isShown());
                    } catch (Throwable th) {
                        RecentsLock.log("desktop inject item pos: " + th);
                    }
                }
            });
        } catch (Throwable th) {
            log("injectIntoDesktopOptions: " + th);
        }
    }

    private static void injectLockScreenItem(final Object obj) {
        View childAt;
        final Context context;
        View viewCloneViewTree;
        try {
            if (!(obj instanceof View)) {
                return;
            }
            ViewGroup viewGroupOptionLayout = optionLayout(obj);
            if (viewGroupOptionLayout != null && viewGroupOptionLayout.getChildCount() != 0) {
                if (alreadyInjected(viewGroupOptionLayout) || (viewCloneViewTree = cloneViewTree((childAt = viewGroupOptionLayout.getChildAt(viewGroupOptionLayout.getChildCount() - 1)), (context = ((View) obj).getContext()))) == null) {
                    return;
                }
                TextView textView = (TextView) findChild(viewCloneViewTree, TextView.class);
                if (textView != null) {
                    textView.setText("一键锁屏");
                    applyLockIcon(textView, childAt, true);
                }
                viewCloneViewTree.setTag(ITEM_TAG);
                viewCloneViewTree.setClickable(true);
                viewCloneViewTree.setFocusable(true);
                viewCloneViewTree.setOnClickListener(new View.OnClickListener() { // from class: io.github.huxc573.losenhance.RecentsLock.37
                    @Override // android.view.View.OnClickListener
                    public void onClick(View view) {
                        RecentsLock.lockScreenNative(context, RecentsLock.sCl);
                        try {
                            Xp.callMethod(obj, "close", new Object[0]);
                        } catch (Throwable th) {
                        }
                    }
                });
                viewGroupOptionLayout.addView(viewCloneViewTree);
                normalizeOrder(viewGroupOptionLayout);
                log("desktop menu: 一键锁屏 injected");
                return;
            }
            log("desktop menu: no option layout for " + obj.getClass().getName());
        } catch (Throwable th) {
            log("injectLockScreenItem: " + th);
        }
    }

    private static TextView firstTextWithContent(View view, Object obj) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            CharSequence text = textView.getText();
            if (text == null || text.toString().trim().length() <= 0) {
                return null;
            }
            return textView;
        }
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                TextView textViewFirstTextWithContent = firstTextWithContent(viewGroup.getChildAt(i), null);
                if (textViewFirstTextWithContent != null) {
                    return textViewFirstTextWithContent;
                }
            }
        }
        return null;
    }

    private static void hookLockReceiver(final ClassLoader classLoader) {
        try {
            Xp.findAndHookMethod("com.android.launcher3.Launcher", classLoader, "onCreate", Bundle.class, new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.38
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        Context context = (Context) hookParam.thisObject;
                        IntentFilter intentFilter = new IntentFilter(LockActivity.ACTION_LOCK);
                        final ClassLoader classLoader2 = classLoader;
                        BroadcastReceiver broadcastReceiver = new BroadcastReceiver(this) { // from class: io.github.huxc573.losenhance.RecentsLock.38.1
                            final /* synthetic */ AnonymousClass38 this$0;

                            {
                                this.this$0 = this;
                            }

                            @Override // android.content.BroadcastReceiver
                            public void onReceive(Context context2, Intent intent) {
                                RecentsLock.lockScreenNative(context2, classLoader2);
                            }
                        };
                        if (Build.VERSION.SDK_INT >= 33) {
                            context.registerReceiver(broadcastReceiver, intentFilter, 2);
                        } else {
                            context.registerReceiver(broadcastReceiver, intentFilter);
                        }
                        WeakReference unused = RecentsLock.sLauncherRef = new WeakReference(hookParam.thisObject);
                        RecentsLock.log("lock receiver registered (Launcher process)");
                    } catch (Throwable th) {
                        RecentsLock.log("register lock receiver: " + th);
                    }
                }
            });
        } catch (Throwable th) {
            log("hookLockReceiver: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void lockScreenNative(Context context, ClassLoader classLoader) {
        WeakReference<Object> weakReference = sLauncherRef;
        Object obj = weakReference == null ? null : weakReference.get();
        if (obj == null) {
            log("launcher instance == null");
        } else {
            try {
                MotionEvent motionEventObtain = MotionEvent.obtain(SystemClock.uptimeMillis(), SystemClock.uptimeMillis(), 0, 0.0f, 0.0f, 0);
                Xp.callMethod(obj, "onSleepEvent", motionEventObtain);
                motionEventObtain.recycle();
                log("Launcher.onSleepEvent() OK");
                return;
            } catch (Throwable th) {
                log("onSleepEvent failed: " + th);
            }
        }
        try {
            Object objCallStaticMethod = Xp.callStaticMethod(Xp.findClass("com.android.systemui.shared.system.SystemUiProxy", classLoader), "getInstance", new Object[0]);
            if (objCallStaticMethod != null) {
                Xp.callMethod(objCallStaticMethod, "showLockScreen", new Object[0]);
                log("SystemUiProxy OK");
                return;
            }
        } catch (Throwable th2) {
            log("SystemUiProxy failed: " + th2);
        }
        try {
            Xp.callMethod((PowerManager) context.getSystemService("power"), "goToSleep", Long.valueOf(SystemClock.uptimeMillis()));
            log("goToSleep OK");
        } catch (Throwable th3) {
            log("goToSleep failed: " + th3);
        }
    }

    private static void hookLockProbe(ClassLoader classLoader) {
        String[][] strArr = {new String[]{"com.android.launcher3.util.SystemUiController", "showLockScreen"}, new String[]{"com.android.launcher3.util.StatusBarSystemUiController", "showLockScreen"}, new String[]{"com.android.launcher3.util.OverlaySystemUiController", "showLockScreen"}, new String[]{"com.android.launcher3.Launcher", "onDoubleTap"}};
        for (int i = 0; i < 4; i++) {
            final String[] strArr2 = strArr[i];
            try {
                Xp.findAndHookMethod(strArr2[0], classLoader, strArr2[1], new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.39
                    @Override // io.github.huxc573.losenhance.Xp.Hook
                    protected void before(Xp.HookParam hookParam) {
                        RecentsLock.log("PROBE HIT " + strArr2[0] + "." + strArr2[1]);
                    }
                });
                log("probe hooked: " + strArr2[0] + "." + strArr2[1]);
            } catch (Throwable th) {
                log("probe miss: " + strArr2[0] + "." + strArr2[1]);
            }
        }
        try {
            Xp.findAndHookMethod("com.android.systemui.shared.system.SystemUiProxy", classLoader, "showLockScreen", new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.40
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void before(Xp.HookParam hookParam) {
                    RecentsLock.log("PROBE HIT SystemUiProxy.showLockScreen");
                }
            });
            log("probe hooked: SystemUiProxy.showLockScreen");
        } catch (Throwable th2) {
            log("probe miss: SystemUiProxy.showLockScreen");
        }
        try {
            Xp.findAndHookMethod("android.os.PowerManager", null, "goToSleep", Long.TYPE, new Xp.Hook() { // from class: io.github.huxc573.losenhance.RecentsLock.41
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void before(Xp.HookParam hookParam) {
                    RecentsLock.log("PROBE HIT PowerManager.goToSleep");
                }
            });
            log("probe hooked: PowerManager.goToSleep");
        } catch (Throwable th3) {
            log("probe miss: PowerManager.goToSleep");
        }
    }

    private static void dumpLockMethods(ClassLoader classLoader) {
        String[] strArr;
        String[] strArr2 = {"com.android.launcher3.Launcher", "com.android.launcher3.uioverrides.QuickstepLauncher", "com.android.launcher3.Workspace", "com.android.launcher3.util.SystemUiController", "com.android.launcher3.Utilities"};
        int i = 0;
        while (i < 5) {
            String str = strArr2[i];
            try {
                Class<?> clsFindClass = Xp.findClass(str, classLoader);
                StringBuilder sb = new StringBuilder();
                Method[] declaredMethods = clsFindClass.getDeclaredMethods();
                int length = declaredMethods.length;
                int i2 = 0;
                while (i2 < length) {
                    Method method = declaredMethods[i2];
                    String name = method.getName();
                    if (name.contains("leep") || name.contains("oubleTap") || name.contains("ockScreen") || name.contains("creenOff")) {
                        sb.append(name).append("(");
                        Class<?>[] parameterTypes = method.getParameterTypes();
                        int length2 = parameterTypes.length;
                        int i3 = 0;
                        while (i3 < length2) {
                            String[] strArr3 = strArr2;
                            sb.append(parameterTypes[i3].getSimpleName()).append(",");
                            i3++;
                            strArr2 = strArr3;
                        }
                        strArr = strArr2;
                        sb.append(") ");
                    } else {
                        strArr = strArr2;
                    }
                    try {
                        i2++;
                        strArr2 = strArr;
                    } catch (Throwable th) {
                        log("DUMP " + str + " failed");
                        i++;
                        strArr2 = strArr;
                    }
                }
                strArr = strArr2;
                log("DUMP " + str + " -> " + (sb.length() == 0 ? "(none)" : sb.toString()));
            } catch (Throwable th2) {
                strArr = strArr2;
            }
            i++;
            strArr2 = strArr;
        }
        try {
            Class<?> clsFindClass2 = Xp.findClass("com.android.launcher3.util.SystemUiController", classLoader);
            StringBuilder sb2 = new StringBuilder();
            for (Method method2 : clsFindClass2.getDeclaredMethods()) {
                sb2.append(method2.getName()).append("(").append(method2.getParameterCount()).append(") ");
            }
            log("DUMP SystemUiController methods: " + ((Object) sb2));
        } catch (Throwable th3) {
            log("DUMP SystemUiController failed");
        }
    }
}
