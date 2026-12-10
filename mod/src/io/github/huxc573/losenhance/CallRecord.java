package io.github.huxc573.losenhance;

import android.os.Handler;
import android.os.Looper;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * 接通后自动录音。
 *
 * <p>不自己抓音频、不申请权限：直接驱动系统拨号器自带的通话录音
 * （{@code com.android.incallui.call.CallRecorder} → {@code CallRecorderService}，
 * MediaRecorder 音源取 {@code integer/call_recording_audio_source} = VOICE_CALL）。
 * 触发条件与上游录音按钮一致：非视频通话、状态 ACTIVE、{@code canRecordInCurrentCountry()}。
 */
public final class CallRecord {
    private static final String TAG = "call-record: ";
    private static final String PRESENTER = "com.android.incallui.CallButtonPresenter";
    private static final String DIALER_CALL = "com.android.incallui.call.DialerCall";
    private static final String RECORDER = "com.android.incallui.call.CallRecorder";
    private static final String STATE = "com.android.incallui.call.state.DialerCallState";

    private static final int MAX_RETRY = 8;
    private static final long RETRY_MS = 250;
    private static final long MIN_INTERVAL_MS = 2000;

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
    private static int sActiveState = 3;

    private static String sHandledCallId = null;
    private static Object sLastCall = null;
    private static long sLastAttemptMs = 0L;

    private CallRecord() {
    }

    public static void install(ClassLoader cl) {
        Class<?> presenter = Xp.findClass(PRESENTER, cl);
        Class<?> call = Xp.findClass(DIALER_CALL, cl);
        Class<?> recorder = Xp.findClass(RECORDER, cl);

        sGetInstance = Xp.findMethodExact(recorder, "getInstance");
        sIsRecording = Xp.findMethodExact(recorder, "isRecording");
        sStartRecording = Xp.findMethodExact(recorder, "startRecording", String.class, long.class);
        sGetState = Xp.findMethodExact(call, "getState");
        sGetId = optMethod(call, "getId");
        sGetNumber = optMethod(call, "getNumber");
        sGetCreationTime = optMethod(call, "getCreationTimeMillis");
        sIsVideo = optMethod(call, "isVideoCall");
        sIsEmergency = optMethod(call, "isEmergencyCall");
        Class<?> state = Xp.findClassIfExists(STATE, cl);
        if (state != null) {
            try {
                sActiveState = Xp.findField(state, "ACTIVE").getInt(null);
            } catch (Throwable th) {
                L.log(TAG + "读 DialerCallState.ACTIVE 失败，按 3 处理: " + th);
            }
        }

        // 上游每次重算通话按钮都会走这里，接通瞬间必然触发一次
        Xp.hook(Xp.findMethodExact(presenter, "updateButtonsState", call), new Xp.Hook() {
            @Override
            protected void after(Xp.HookParam param) {
                onButtonsUpdated(param.args.length > 0 ? param.args[0] : null);
            }
        });

        // 国家白名单里中国大陆本来就是 allowed=true，这层是让设置项在任何地区都能生效
        Xp.hook(Xp.findMethodExact(recorder, "canRecordInCurrentCountry"), new Xp.Hook() {
            @Override
            protected void after(Xp.HookParam param) {
                if (Config.callRecordAuto()) {
                    param.setResult(Boolean.TRUE);
                }
            }
        });

        L.log(TAG + "hooked " + PRESENTER + ".updateButtonsState, ACTIVE=" + sActiveState);
    }

    private static Method optMethod(Class<?> cls, String name) {
        try {
            return Xp.findMethodExact(cls, name);
        } catch (Throwable th) {
            L.log(TAG + "缺少方法 " + name + "，相关判断跳过: " + th);
            return null;
        }
    }

    private static void onButtonsUpdated(Object call) {
        if (call == null || !Config.callRecordAuto()) {
            return;
        }
        try {
            if (state(call) != sActiveState) {
                return;
            }
            if (bool(sIsVideo, call) || bool(sIsEmergency, call)) {
                return;
            }
            String id = str(sGetId, call);
            if (id != null && id.equals(sHandledCallId)) {
                return;
            }
            Object recorder = invoke(sGetInstance, null);
            if (recorder == null) {
                return;
            }
            if (Boolean.TRUE.equals(invoke(sIsRecording, recorder))) {
                if (id != null) {
                    sHandledCallId = id;
                }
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
            L.log(TAG + "首启失败（录音服务可能还没绑上），开始重试");
            retry(1);
        } catch (Throwable th) {
            L.log(TAG + "触发失败: " + th);
        }
    }

    private static void retry(final int attempt) {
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
