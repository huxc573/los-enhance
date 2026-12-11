# 通话自动录音

## 结论

可行，且不需要模块自己抓音频。系统拨号器自带完整通话录音链路，模块只负责在「接通」这一刻替用户按下录音键。

## 证据

验证环境：LineageOS 23.2 / Android 16（sdk 36），拨号器 `com.android.dialer` versionName 23.0，特权应用（`PRIVILEGED PRODUCT`）。

| 项 | 值 | 来源 |
|---|---|---|
| 录音总开关 | `bool/call_recording_enabled = true` | `aapt2 dump resources Dialer.apk` |
| 录音音源 | `integer/call_recording_audio_source = 4`（`MediaRecorder.AudioSource.VOICE_CALL`） | 同上 |
| 国家白名单 | `res/xml/call_record_states.xml` 中 `iso="cn" allowed=true` | `aapt2 dump xmltree` |
| 权限 | `CAPTURE_AUDIO_OUTPUT: granted=true`、`RECORD_AUDIO: granted=true`（User 0） | `dumpsys package com.android.dialer` |
| 进程划分 | 整个清单只有 `CallRecorderService` 一处 `android:process="com.android.incallui"`；`InCallActivity`、`InCallServiceImpl` 无 process 属性 → 主进程 `com.android.dialer` | 清单 `aapt2 dump xmltree` |
| 文件落点 | `MediaStore.Audio.Media.EXTERNAL_CONTENT_URI`，`RELATIVE_PATH = Recordings/Call recordings`；实际路径 **`/sdcard/Recordings/Call recordings/`**（卷根，不在 `Music/` 下），元数据在 `callrecordings.db` | `CallRecording.generateMediaInsertValues` + 实测 |

## 上游实现（LineageOS `packages/apps/Dialer`，分支 `lineage-23.0`）

- `com.android.incallui.call.CallRecorder.startRecording(phoneNumber, creationTime)` → AIDL → `com.android.dialer.callrecord.impl.CallRecorderService` 用 `MediaRecorder` 开录。
- 录音按钮只在 `CallButtonPresenter.updateButtonsState()` 里判定：
  `canRecordInCurrentCountry() && !isVideo && call.getState() == DialerCallState.ACTIVE && userManager.isUserUnlocked()`。
- 手动点按钮走 `callRecordClicked()`，首次会弹一次录音声明对话框（`KEY_RECORDING_WARNING_PRESENTED`），再进 `startCallRecordingOrAskForPermission()`。
- 通话结束由 `CallRecorder.onDisconnect()` 自动停录并写 `callrecordings.db`。

## 模块做法

1. 挂 `com.android.incallui.CallButtonPresenter.updateButtonsState(DialerCall)` 的 after。接通瞬间 `InCallState` 由 `OUTGOING`/`INCOMING` 变 `INCALL`，必然重算一次按钮。
2. 条件与上游一致：`getState() == DialerCallState.ACTIVE` 且 `!isVideoCall()` 且 `!isEmergencyCall()`。
3. 直接反射调 `CallRecorder.getInstance().startRecording(number, creationTime)`，绕开声明对话框；`isRecording()` 已为真则跳过。
4. 录音服务还没绑上时 `startRecording` 返回 false，按 250ms × 8 次重试（`CallRecorder.initialize()` 绑定服务也是接通后才发生）。
5. 同一 `DialerCall.getId()` 只自动触发一次：手动停录后不会被音路切换等事件重新拉起。
6. 开关打开时 `CallRecorder.canRecordInCurrentCountry()` 强制返回 true，让设置项在中国大陆以外的国家码下也生效（本机 `cn` 本来就在白名单）。
7. 日志只记号码后 4 位。

## 边界

- 只覆盖走 Telecom 的 SIM 卡通话（含运营商 VoLTE/VoWiFi）；微信等 App 自带语音不走 Telecom，录不到。
- 视频通话、紧急呼叫不录（与上游按钮条件对齐，紧急呼叫另有法律风险）。
- `VOICE_CALL` 能否同时采到双方声音取决于机型音频 HAL，本机（moto edge 20 pro / pstar）尚未在真实通话中验证。
- 事件（`CallButtonPresenter` / `CallList` / `DialerCall`）在主进程 `com.android.dialer`，录音服务在 `com.android.incallui`；两个进程都要装 hook，作用域必须包含 `com.android.dialer`，改作用域后要重启框架或设备。
- 开关默认关。

## 启用与验证

- 作用域：`mod/META-INF/xposed/scope.list` 已含 `com.android.dialer`（`module.prop` 里 `staticScope=true`）。升级 APK 后需重启设备，LSPosed 才会重新读取作用域并重载新 dex。
- 开关：设置页「通话 → 接通后自动录音」，默认关。改动后重启 `com.android.incallui`（`⋮` 菜单「重启通话界面」（会先保存），或重启设备）。
- 验证：LSPosed 日志里应出现 `hooking dialer, proc=com.android.dialer`（主进程）与 `call-record: hook ok: ...`；接通后出现 `已开始录音，号码尾号=xxxx`；文件出现在 `/sdcard/Recordings/Call recordings/`。

## 实测（2026-12-11 09:31，pstar / LOS 23.2）

- 拨出 10010，走 1 号卡；接通瞬间模块日志 `call-record: 已开始录音`，MediaRecorder 在 `com.android.incallui` 进程起 `AudioRecord`（logcat `AudioRecord: createRecord_l(56)`）。
- 通话 13.6 s 后挂断：`MediaStore` 记录 `_id=84449`、`is_pending=0`，文件 `/sdcard/Recordings/Call recordings/10010_261211_093116733.amr`，40188 B，AMR-WB 折算约 2.95 KB/s，与 `MediaRecorder` 实际码率一致（非静音）。
- 反例记录：hook 只装在 `com.android.incallui` 时，三通电话都录不到——该进程只有录音服务，事件全在主进程，`probe` 一条不打。
