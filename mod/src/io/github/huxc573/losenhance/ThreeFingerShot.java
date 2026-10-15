package io.github.huxc573.losenhance;

import android.content.res.Resources;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.lang.reflect.Method;

/* JADX INFO: loaded from: classes.dex */
public class ThreeFingerShot {
    private static final long CONFIRM_WINDOW_MS = 600;
    private static final String LOG_PATH = "/data/system/los_enhance_shot.log";
    private static final long MAX_MS = 1000;
    private static final float MIN_DY = 150.0f;
    private static ClassLoader sCl;
    private static boolean sDecided;
    private static Object sInjector;
    private static String sInjectorName;
    private static long sLastLog;
    private static long sLastTrigger;
    private static int sMaxPointers;
    private static long sStartTime;
    private static float sStartY;
    private static boolean sTracking;
    private static boolean sWatching;
    private static final String[] CANDIDATES = {"com.android.server.wm.SystemGesturesPointerEventListener", "com.android.server.wm.InputMonitor", "com.android.server.policy.PhoneWindowManager", "com.android.server.input.InputManagerService", "com.android.server.wm.WindowManagerService"};
    private static volatile boolean sWaitLift = false;
    private static final int MAX_TRACKED = 10;
    private static final float[] sBaseY = new float[MAX_TRACKED];
    private static float sSlopPx = -1.0f;

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean settingsEnabled() {
        try {
            return Config.threeFingerShot();
        } catch (Throwable th) {
            log("read settings failed, default enabled: " + th);
            return true;
        }
    }

    private static float slopPx() {
        if (sSlopPx <= 0.0f) {
            try {
                sSlopPx = Resources.getSystem().getDisplayMetrics().density * 8.0f;
            } catch (Throwable th) {
                sSlopPx = 24.0f;
            }
            if (sSlopPx <= 0.0f) {
                sSlopPx = 24.0f;
            }
        }
        return sSlopPx;
    }

    private static float confirmDy() {
        return Math.max(6.0f, slopPx() * 0.6f);
    }

    public static void install(ClassLoader classLoader) {
        sCl = classLoader;
        if (!settingsEnabled()) {
            log("=== 设置里关着，先不装；打开后自动装上（不用重启框架）===");
            watchSettings();
        } else {
            doInstall();
        }
    }

    private static void watchSettings() {
        if (sWatching) {
            return;
        }
        sWatching = true;
        Thread thread = new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.ThreeFingerShot.1
            @Override // java.lang.Runnable
            public void run() {
                do {
                    try {
                        Thread.sleep(5000L);
                    } catch (InterruptedException e) {
                        return;
                    }
                } while (!ThreeFingerShot.settingsEnabled());
                ThreeFingerShot.log("=== 设置里打开了，开始安装 ===");
                try {
                    ThreeFingerShot.doInstall();
                } catch (Throwable th) {
                    ThreeFingerShot.log("install fail " + th);
                }
            }
        }, "losenhance-3finger-watch");
        thread.setDaemon(true);
        thread.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void doInstall() {
        log("=== install start ===");
        for (String str : CANDIDATES) {
            try {
                Class<?> clsFindClassIfExists = Xp.findClassIfExists(str, sCl);
                if (clsFindClassIfExists == null) {
                    log("miss " + str);
                } else {
                    StringBuilder sb = new StringBuilder();
                    for (Method method : clsFindClassIfExists.getDeclaredMethods()) {
                        for (Class<?> cls : method.getParameterTypes()) {
                            if (cls == MotionEvent.class) {
                                sb.append(method.getName()).append(", ");
                                break;
                            }
                        }
                    }
                    log("hit  " + str + " | MotionEvent methods: " + ((Object) sb));
                }
            } catch (Throwable th) {
                log("probe fail " + str + " " + th);
            }
        }
        hookMotion(sCl, "com.android.server.wm.SystemGesturesPointerEventListener", "onPointerEvent");
        hookMotion(sCl, "com.android.server.wm.InputMonitor", "onPointerEvent");
        log("injector: " + (resolveInjector() ? sInjectorName : "解析失败"));
        log("=== install done ===");
    }

    private static void hookMotion(ClassLoader classLoader, final String str, String str2) {
        try {
            Class<?> clsFindClassIfExists = Xp.findClassIfExists(str, classLoader);
            if (clsFindClassIfExists == null) {
                log("hook skip (no class) " + str);
            } else {
                Xp.hookAllMethods(clsFindClassIfExists, str2, new Xp.Hook() { // from class: io.github.huxc573.losenhance.ThreeFingerShot.2
                    @Override // io.github.huxc573.losenhance.Xp.Hook
                    protected void before(Xp.HookParam hookParam) {
                        try {
                            Object[] objArr = hookParam.args;
                            if (objArr == null) {
                                return;
                            }
                            for (Object obj : objArr) {
                                if (obj instanceof MotionEvent) {
                                    ThreeFingerShot.onMotion((MotionEvent) obj, str);
                                }
                            }
                        } catch (Throwable th) {
                            ThreeFingerShot.log("onMotion err " + th);
                        }
                    }
                });
                log("hooked " + str + "#" + str2);
            }
        } catch (Throwable th) {
            log("hook fail " + str + ": " + th);
        }
    }

    private static float avgY(MotionEvent motionEvent) {
        int pointerCount = motionEvent.getPointerCount();
        float y = 0.0f;
        for (int i = 0; i < pointerCount; i++) {
            y += motionEvent.getY(i);
        }
        if (pointerCount == 0) {
            return 0.0f;
        }
        return y / pointerCount;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void onMotion(MotionEvent motionEvent, String str) {
        int actionMasked = motionEvent.getActionMasked();
        int pointerCount = motionEvent.getPointerCount();
        if (pointerCount >= 3 && System.currentTimeMillis() - sLastLog > 3000) {
            sLastLog = System.currentTimeMillis();
            log("motion src=" + str + " action=" + actionMasked + " pc=" + pointerCount + " y=" + ((int) avgY(motionEvent)));
        }
        if (actionMasked == 0 || actionMasked == 5) {
            if (pointerCount >= 3 && !sTracking) {
                sTracking = true;
                sStartY = avgY(motionEvent);
                sStartTime = System.currentTimeMillis();
                sMaxPointers = pointerCount;
                sDecided = false;
                for (int i = 0; i < pointerCount && i < MAX_TRACKED; i++) {
                    sBaseY[i] = motionEvent.getY(i);
                }
                return;
            }
            return;
        }
        if (actionMasked == 2 && sTracking) {
            if (pointerCount < 3) {
                sTracking = false;
                return;
            }
            long jCurrentTimeMillis = System.currentTimeMillis() - sStartTime;
            float fAvgY = avgY(motionEvent) - sStartY;
            boolean z = !sDecided && jCurrentTimeMillis <= CONFIRM_WINDOW_MS && allPointersDown(motionEvent, confirmDy());
            boolean z2 = fAvgY > MIN_DY && jCurrentTimeMillis < MAX_MS;
            if (z || z2) {
                sDecided = true;
                sTracking = false;
                log("detect 3-finger swipe down: dy=" + ((int) fAvgY) + " dt=" + jCurrentTimeMillis + " pc=" + pointerCount + " via=" + (z ? "confirm" : "legacy") + " thr=" + ((int) confirmDy()) + " src=" + str);
                if (Config.threeFingerSwallow()) {
                    cancelAppTouch(jCurrentTimeMillis);
                } else {
                    log("swallow: 设置里关掉了，不掐手势");
                }
                triggerAfterLift();
                return;
            }
            return;
        }
        if (actionMasked == 1 || actionMasked == 3) {
            sTracking = false;
            sWaitLift = false;
        }
    }

    private static void triggerAfterLift() {
        sWaitLift = true;
        new Thread(new Runnable() { // from class: io.github.huxc573.losenhance.ThreeFingerShot.3
            @Override // java.lang.Runnable
            public void run() {
                long jCurrentTimeMillis = System.currentTimeMillis() + 1500;
                while (ThreeFingerShot.sWaitLift && System.currentTimeMillis() < jCurrentTimeMillis) {
                    try {
                        Thread.sleep(30L);
                    } catch (InterruptedException e) {
                    }
                }
                boolean unused = ThreeFingerShot.sWaitLift = false;
                try {
                    Thread.sleep(300L);
                } catch (InterruptedException e2) {
                }
                ThreeFingerShot.trigger();
            }
        }, "three-finger-shot").start();
    }

    private static boolean resolveInjector() {
        boolean z;
        if (sInjector != null) {
            return true;
        }
        String[] strArr = {"android.hardware.input.InputManagerGlobal", "android.hardware.input.InputManager"};
        for (int i = 0; i < 2; i++) {
            String str = strArr[i];
            try {
                Class<?> clsFindClassIfExists = Xp.findClassIfExists(str, sCl);
                if (clsFindClassIfExists == null) {
                    log("injector miss class " + str);
                } else {
                    Object objCallStaticMethod = Xp.callStaticMethod(clsFindClassIfExists, "getInstance", new Object[0]);
                    if (objCallStaticMethod == null) {
                        log("injector " + str + ".getInstance() == null");
                    } else {
                        Method[] methods = clsFindClassIfExists.getMethods();
                        int length = methods.length;
                        int i2 = 0;
                        while (true) {
                            if (i2 >= length) {
                                z = false;
                                break;
                            }
                            Method method = methods[i2];
                            if (!method.getName().equals("injectInputEvent") || method.getParameterTypes().length != 2) {
                                i2++;
                            } else {
                                z = true;
                                break;
                            }
                        }
                        if (!z) {
                            log("injector " + str + " 没有 injectInputEvent(InputEvent,int)");
                        } else {
                            sInjector = objCallStaticMethod;
                            sInjectorName = str;
                            log("injector ready: " + str);
                            return true;
                        }
                    }
                }
            } catch (Throwable th) {
                log("injector " + str + " failed: " + th);
            }
        }
        return false;
    }

    private static boolean allPointersDown(MotionEvent motionEvent, float f) {
        int pointerCount = motionEvent.getPointerCount();
        if (pointerCount < 3) {
            return false;
        }
        for (int i = 0; i < pointerCount && i < MAX_TRACKED; i++) {
            if (motionEvent.getY(i) - sBaseY[i] < f) {
                return false;
            }
        }
        return true;
    }

    private static void cancelAppTouch(long j) {
        String[] strArr = {"android.hardware.input.InputManagerGlobal", "android.hardware.input.InputManager"};
        for (int i = 0; i < 2; i++) {
            String str = strArr[i];
            try {
                Class<?> clsFindClassIfExists = Xp.findClassIfExists(str, sCl);
                if (clsFindClassIfExists != null) {
                    Object objCallStaticMethod = Xp.callStaticMethod(clsFindClassIfExists, "getInstance", new Object[0]);
                    if (objCallStaticMethod == null) {
                        log("swallow: " + str + ".getInstance() == null");
                    } else {
                        Xp.callMethod(objCallStaticMethod, "cancelCurrentTouch", new Object[0]);
                        log("swallow: cancelCurrentTouch ok via " + str + " (已判定三指下滑，dt=" + j + "ms)");
                        return;
                    }
                }
            } catch (Throwable th) {
                log("swallow: " + str + " 失败 " + th);
            }
        }
        log("swallow: 没有可用的 cancelCurrentTouch，应用侧手势没被取消");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void trigger() {
        if (System.currentTimeMillis() - sLastTrigger < 1500) {
            return;
        }
        sLastTrigger = System.currentTimeMillis();
        try {
            if (!resolveInjector()) {
                log("trigger 放弃：没有可用的注入器");
                return;
            }
            long jUptimeMillis = SystemClock.uptimeMillis();
            log("SYSRQ injected via " + sInjectorName + " (screenshot) down=" + Xp.callMethod(sInjector, "injectInputEvent", new KeyEvent(jUptimeMillis, jUptimeMillis, 0, 120, 0), 0) + " up=" + Xp.callMethod(sInjector, "injectInputEvent", new KeyEvent(jUptimeMillis, jUptimeMillis, 1, 120, 0), 0));
        } catch (Throwable th) {
            log("trigger failed: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String str) {
        try {
            L.log("LOSEnhance(sys): " + str);
        } catch (Throwable th) {
        }
        try {
            File file = new File(LOG_PATH);
            if (file.length() > 262144) {
                file.delete();
            }
            OutputStreamWriter outputStreamWriter = new OutputStreamWriter(new FileOutputStream(file, true), "UTF-8");
            outputStreamWriter.write(System.currentTimeMillis() + " " + str + "\n");
            outputStreamWriter.close();
        } catch (Throwable th2) {
        }
    }
}
