package io.github.huxc573.losenhance;

import android.os.Handler;
import android.os.Looper;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 接通后自动录音。
 *
 * <p>不自己抓音频、不申请权限：直接驱动系统拨号器自带的通话录音
 * （{@code com.android.incallui.call.CallRecorder} → {@code CallRecorderService}，
 * MediaRecorder 音源取 {@code integer/call_recording_audio_source} = VOICE_CALL）。
 *
 * <p>三个触发点同时挂，任一命中即可：通话按钮重算、InCallState 变化、DialerCall 状态置 ACTIVE。
 * 重复触发用通话 id 去重。
 */
public final class CallRecord {
    private static final String TAG = "call-record: ";
    private static final String PRESENTER = "com.android.incallui.CallButtonPresenter";
    private static final String DIALER_CALL = "com.android.incallui.call.DialerCall";
    private static final String CALL_LIST = "com.android.incallui.call.CallList";
    private static final String RECORDER = "com.android.incallui.call.CallRecorder";

    private static final int MAX_RETRY = 8;
    private static final long RETRY_MS = 250;
    private static final long MIN_INTERVAL_MS = 2000;
    private static final int MAX_PROBE_LOG = 40;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static Method sGetInstance;
    private static Method sIsRecording;
    private static Method sStartRecording;
    private static Method sGetState;
    private static Method sGetId;
    private static Method sGetNumber;
    private static Method sGetCreationTime;
    private static Method sIsVideo;
    private static Method sIsEmergency;
    private static Method sGetActiveCall;
    private static Method sCallListGetInstance;
    /** 运行时 DialerCallState 的常量被 R8 内联掉，字段读不到，按源码 ACTIVE = 3 */
    private static int sActiveState = 3;

    private static String sHandledCallId = null;
    private static Object sLastCall = null;
    private static long sLastAttemptMs = 0L;
    private static int sProbeLogs = 0;
    private static final Set<String> sSeen = ConcurrentHashMap.newKeySet();

    private CallRecord() {
    }

    public static void install(ClassLoader cl) {
        final Class<?> presenter = Xp.findClass(PRESENTER, cl);
        final Class<?> call = Xp.findClass(DIALER_CALL, cl);
        final Class<?> recorder = Xp.findClass(RECORDER, cl);

        sGetInstance = Xp.findMethodExact(recorder, "getInstance");
        sIsRecording = Xp.findMethodExact(recorder, "isRecording");
        sStartRecording = Xp.findMethodExact(recorder, "startRecording", String.class, long.class);
        sGetState = Xp.findMethodExact(call, "getState");
        sGetId = optMethod(call, "getId");
        sGetNumber = optMethod(call, "getNumber");
        sGetCreationTime = optMethod(call, "getCreationTimeMillis");
        sIsVideo = optMethod(call, "isVideoCall");
        sIsEmergency = optMethod(call, "isEmergencyCall");
        try {
            Class<?> callList = Xp.findClass(CALL_LIST, cl);
            sGetActiveCall = Xp.findMethodExact(callList, "getActiveCall");
            sCallListGetInstance = Xp.findMethodExact(callList, "getInstance");
        } catch (Throwable th) {
            L.log(TAG + "CallList 不可用: " + th);
        }

        hookStep("updateButtonsState", new Runnable() {
            @Override
            public void run() {
                Xp.hook(Xp.findMethodExact(presenter, "updateButtonsState", call), new Xp.Hook() {
                    @Override
                    protected void after(Xp.HookParam param) {
                        probe("btn", param.args.length > 0 ? param.args[0] : null);
                    }
                });
            }
        });

        hookStep("onStateChange", new Runnable() {
            @Override
            public void run() {
                Xp.hookAllMethods(presenter, "onStateChange", new Xp.Hook() {
                    @Override
                    protected void after(Xp.HookParam param) {
                        if (sGetActiveCall == null) {
                            return;
                        }
                        for (Object arg : param.args) {
                            if (arg != null && CALL_LIST.equals(arg.getClass().getName())) {
                                try {
                                    probe("state", sGetActiveCall.invoke(arg));
                                } catch (Throwable th) {
                                    L.log(TAG + "state 触发点取 activeCall 失败: " + th);
                                }
                                return;
                            }
                        }
                    }
                });
            }
        });

        hookStep("setState", new Runnable() {
            @Override
            public void run() {
                Xp.hook(Xp.findMethodExact(call, "setState", int.class), new Xp.Hook() {
                    @Override
                    protected void after(Xp.HookParam param) {
                        if (param.args.length > 0 && param.args[0] instanceof Integer
                                && ((Integer) param.args[0]).intValue() == sActiveState) {
                            probe("set", param.thisObject);
                        }
                    }
                });
            }
        });

        hookStep("canRecordInCurrentCountry", new Runnable() {
            @Override
            public void run() {
                Xp.hook(Xp.findMethodExact(recorder, "canRecordInCurrentCountry"), new Xp.Hook() {
                    @Override
                    protected void after(Xp.HookParam param) {
                        if (Config.callRecordAuto()) {
                            param.setResult(Boolean.TRUE);
                        }
                    }
                });
            }
        });

        L.log(TAG + "installed for " + PRESENTER + ", ACTIVE=" + sActiveState
                + ", auto=" + Config.callRecordAuto());

        // 进程随通话启动，等 hook 装完时 ACTIVE 那次迁移通常已经过去，这里补一次现状检查
        probeNow("init");
    }

    /** 直接查当前活动通话，不依赖任何事件。 */
    private static void probeNow(String src) {
        try {
            if (sCallListGetInstance == null || sGetActiveCall == null) {
                return;
            }
            Object callList = sCallListGetInstance.invoke(null);
            if (callList == null) {
                return;
            }
            Object active = sGetActiveCall.invoke(callList);
            L.log(TAG + "probeNow " + src + " active=" + (active == null ? "null" : "有"));
            probe(src, active);
        } catch (Throwable th) {
            L.log(TAG + "probeNow 失败: " + th);
        }
    }

    private static void hookStep(String name, Runnable body) {
        try {
            body.run();
            L.log(TAG + "hook ok: " + name);
        } catch (Throwable th) {
            L.log(TAG + "hook fail: " + name + " -> " + th);
        }
    }

    private static Method optMethod(Class<?> cls, String name) {
        try {
            return Xp.findMethodExact(cls, name);
        } catch (Throwable th) {
            L.log(TAG + "缺少方法 " + name + ": " + th);
            return null;
        }
    }

    private static void probe(String src, Object call) {
        if (call == null) {
            return;
        }
        try {
            int state = state(call);
            String id = str(sGetId, call);
            String key = src + "/" + id + "/" + state;
            if (sProbeLogs < MAX_PROBE_LOG && sSeen.add(key)) {
                sProbeLogs++;
                L.log(TAG + "probe " + key + " video=" + bool(sIsVideo, call)
                        + " emg=" + bool(sIsEmergency, call) + " auto=" + Config.callRecordAuto());
            }
            if (!Config.callRecordAuto() || state != sActiveState) {
                return;
            }
            if (bool(sIsVideo, call) || bool(sIsEmergency, call)) {
                return;
            }
            if (id != null && id.equals(sHandledCallId)) {
                return;
            }
            Object recorder = invoke(sGetInstance, null);
            if (recorder == null) {
                L.log(TAG + "getInstance 返回 null");
                return;
            }
            if (Boolean.TRUE.equals(invoke(sIsRecording, recorder))) {
                sHandledCallId = id;
                return;
            }
            long now = System.currentTimeMillis();
            if (now - sLastAttemptMs < MIN_INTERVAL_MS) {
                return;
            }
            sLastAttemptMs = now;
            if (start(recorder, call, id)) {
                return;
            }
            retry(1);
        } catch (Throwable th) {
            L.log(TAG + "probe(" + src + ") 失败: " + th);
        }
    }

    private static void retry(final int attempt) {
        if (sLastCall == null) {
            probeNow("retry");
            return;
        }
        if (attempt > MAX_RETRY) {
            L.log(TAG + "重试 " + MAX_RETRY + " 次仍未开录，放弃本次通话");
            return;
        }
        MAIN.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    if (!Config.callRecordAuto()) {
                        return;
                    }
                    Object recorder = invoke(sGetInstance, null);
                    if (recorder != null && Boolean.TRUE.equals(invoke(sIsRecording, recorder))) {
                        return;
                    }
                    if (recorder != null && start(recorder, sLastCall, sHandledCallId)) {
                        return;
                    }
                    retry(attempt + 1);
                } catch (Throwable th) {
                    L.log(TAG + "重试 " + attempt + " 异常: " + th);
                    retry(attempt + 1);
                }
            }
        }, RETRY_MS * attempt);
    }

    private static boolean start(Object recorder, Object call, String id) {
        if (call == null) {
            return false;
        }
        try {
            if (state(call) != sActiveState) {
                L.log(TAG + "状态已不是 ACTIVE，放弃开录");
                return true;
            }
            sLastCall = call;
            String number = str(sGetNumber, call);
            long creation = sGetCreationTime == null ? System.currentTimeMillis() : num(sGetCreationTime, call);
            boolean ok = Boolean.TRUE.equals(invoke(sStartRecording, recorder,
                    new Object[]{number == null ? "" : number, Long.valueOf(creation)}));
            if (ok) {
                sHandledCallId = id;
                L.log(TAG + "已开始录音，号码尾号=" + tail(number) + " creationTime=" + creation);
            }
            return ok;
        } catch (Throwable th) {
            L.log(TAG + "startRecording 异常: " + th);
            return false;
        }
    }

    private static int state(Object call) throws Throwable {
        return ((Integer) invoke(sGetState, call)).intValue();
    }

    private static boolean bool(Method method, Object call) throws Throwable {
        return method != null && Boolean.TRUE.equals(invoke(method, call));
    }

    private static String str(Method method, Object call) throws Throwable {
        return method == null ? null : (String) invoke(method, call);
    }

    private static long num(Method method, Object call) throws Throwable {
        Object value = invoke(method, call);
        return value instanceof Number ? ((Number) value).longValue() : System.currentTimeMillis();
    }

    private static Object invoke(Method method, Object receiver, Object... args) throws Throwable {
        try {
            return method.invoke(receiver, args);
        } catch (InvocationTargetException e) {
            throw e.getCause() == null ? e : e.getCause();
        }
    }

    /** 日志里只留尾号，完整号码不落盘。 */
    private static String tail(String number) {
        if (number == null || number.length() == 0) {
            return "unknown";
        }
        return number.length() <= 4 ? number : number.substring(number.length() - 4);
    }
}
