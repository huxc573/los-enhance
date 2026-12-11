# Changelog

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [SemVer](https://semver.org/lang/zh-CN/)。版本条目的时间精确到分钟（`YYYY-MM-DD HH:MM`，本地时区）。

版本号真源是仓库根 `VERSION`，`versionCode` 按 `MAJOR*10000 + MINOR*100 + PATCH` 推导，不手写。规则见 [docs/VERSIONING.md](docs/VERSIONING.md)。
0.5.1 之前的历史未留存。

## [0.8.0] - 2026-12-11 11:45

### Added

- 通话自动录音：接通后自动开录，视频通话与紧急呼叫不录，同一通电话只触发一次；文件在 `/sdcard/Recordings/Call recordings/`，拨号器通话记录详情里可播放。默认开。
- 设置页新增「通话」卡片：自动录音开关与「打开录音文件夹」按钮。
- 锁定名单改为独立界面：全屏列表，行首标用户 ID，系统应用标红；用户与类型筛选可多选；排序支持应用名、包名、安装时间、用户、类型，多选后按勾选顺序排优先级，各字段独立正倒序；「已锁定在前」「仅有启动入口」可开关（默认都勾）；改动后点「保存」，返回时若有改动会询问是否保存。
- 锁定名单界面：筛选、排序、方向与两个勾选（已锁定在前、仅有启动入口）会记住上次选择，重开应用后保持。
- 名单按「用户ID:包名」存储，与最近任务里的「锁定」共用同一份文件。
- 设置页新增「恢复默认（保留锁定名单）」：5G 不关，其余全开。
- 设置页副标题显示当前版本号。
- 「任务锁定名单」卡片显示 root 状态（已授权 / 未授权），点状态行可重新检测。
- 新增 `docs/call-recording.md`：ROM 自带录音的证据、上游触发条件、模块做法与边界。

### Fixed

- 写入名单时正则 `[^A-Za-z0-9._]` 过滤掉冒号，条目变成 `0com.xxx`，桌面侧认不到导致锁定不生效；已放开冒号，历史坏行读取时自动补回。
- 未授予 root 时「编辑名单」列表全空：`su` 执行失败（`error=13`）时降级为 `PackageManager` 只列本用户，保存先写模块配置（`locklist_mirror`，桌面进程经 `getRemotePreferences` 读同一份），再尽力写桌面文件；无 root 时改为重启桌面后由 `loadLocks` 用配置副本覆盖文件。

### Changed

- 设置页顺序：5G 网络 → 通话 → 任务锁定名单 → 配置备份 → 保存 / 恢复默认。
- 模块作用域新增拨号器（`com.android.dialer`）。
- `⋮` 菜单合并重复项：每个进程只留一条「重启 X（先保存）」，新增「重启通话界面」，「重启框架」标注为软重启。
- 锁定名单界面排版：两个勾选项单独一行放在按钮上方，按钮行是「全选 反选 清空 …保存」，「重启桌面」移到右上角；搜索框改圆角，列表行加分隔线并把包名放第二行。
- 设置页去掉底部「当前保存值」状态行（各控件已显示当前值）与「未连接 Xposed 服务」提示（打开瞬间误报）。

## [0.7.5] - 2026-12-10 20:34

### Removed

- 应用分身功能整体删除：`Clones`、`CloneTransaction`、`CloneIdHook`、`CloneAppsLoader`、`CloneAppsActivity`、`CloneByApp`，以及依赖分身用户名的标签类 `AppLabel`、`AppLabelAll`、`BadgeLabelHook`、`SettingsAppLabel`、`RecentsAppLabel`、`BadgeColor` 和自检类 `SafetyCheck`。
- `Config` 移除 `APPNAME_PREFIX` / `CLONENAME_PREFIX`、`appNameKey` / `appDisplayName` / `mapSystemLabel` / `cloneName`；`AppPrefs` 移除 `putCloneLabel` / `getCloneLabel`。
- 设置页移除「应用分身」页签与全部分身操作；`AndroidManifest.xml` 移除 `CloneAppsActivity` 声明。
- 根命令执行从 `Clones.run` 迁到独立的 `RootShell`，`ConfigIO` 改用 `RootShell`。

### Changed

- 快捷方式图标改为自适应图标 `mipmap/ic_lock`：前景复用抽屉「一键锁屏」的 `lock_closed` 路径，背景 `#1e3a5f`，无 tint；锁体占可见区 55%，最远点距中心 25.1dp，落在 66dp 安全圆内。
- `ic_settings` 重做为三档滑杆（轨道 y=41/54/67，把手 x=62/46/58），底色由 `#243447` 改为 `#1e3a5f`，与锁图标同族。
- `ic_launcher` / `ic_launcher_round` 前景统一为 `ic_lock_shortcut_fg`。
- 设置页结构：标题行与副标题移出 tab 内容容器，固定在 tab 之上；标题行保留右上角 `⋮` 菜单入口。
- 设置页主题改为 `Theme.DeviceDefault.NoActionBar`，`onCreate` 中用 `setStatusBarColor` / `setNavigationBarColor` 把状态栏与导航栏刷成内容底色 `#0F0F18`。
- `SettingsActivity` 的 `android:label` 由「LOS Enhance 设置」改为「LOS Enhance」。
- 桌面空白处菜单注入的兜底图标由 108dp 视口的 `ic_lock_fg` 改为 24dp 视口的 `lock_closed`（菜单项按 24dp 渲染，108dp 前景缩放后偏小偏位）。
- `build_win.py` 去掉本机绝对路径，改读 `ANDROID_SDK` / `JAVA_HOME` / `KEYDIR`。
- 版本号管理改为 `VERSION` 单一真源，`versionCode` 按 `MAJOR*10000 + MINOR*100 + PATCH` 推导，不再手写、不再写进 `AndroidManifest.xml`；`build.sh` 同步。0.7.5 的 `versionCode` 因此由 64 变为 705，高于所有历史版本，可直接覆盖安装。

### 验证

- 验证环境：Android 16 (sdk 36)，LineageOS 自带 Launcher3。
- 装机（`pm install -r --user 0`）：`versionCode=705`、`versionName=0.7.5`，仅 `User 0` 为 `installed=true`，其余用户空间为 `false`。
- 设置页无「应用分身」页签与任何分身选项；标题行与 `⋮` 菜单在顶部，状态栏与内容同色，无重复标题。
- 长按图标菜单与桌面空白处菜单均出现「一键锁屏」且图标正常；快捷方式记录 `iconRes=[mipmap/ic_lock]`。
- 已删除的类在 logcat 中无 `NoClassDefFoundError` / `ClassNotFoundException`。
- 覆盖安装后 LSPosed 会提示「模块已更新，需要重启」；重启前 hook 侧仍跑旧 dex 缓存。

## [0.7.4] - 2026-11-03 21:49

### Fixed

- `META-INF/xposed/{module.prop,java_init.list,scope.list}` 打包位置由 `assets/META-INF/xposed/` 修正为 APK 根目录 `META-INF/xposed/`，存储方式 `ZIP_STORED`。写入 `assets/` 会导致模块在 LSPosed 管理器中完全不显示（签名变化只会显示「未启用」）。
- 桌面空白处长按菜单「一键锁屏」注入：
  - 图标资源 id 由硬编码 `android.R.drawable.ic_lock_idle_lock`（Android 16 已移除）改为探测 launcher 自带 `ic_lock`，失败则遍历候选 framework 锁图标，全部失败则放弃注入。
  - `OptionsPopupView$OptionItem` 构造参数顺序修正为 `(Context, int labelRes, int icon, EventEnum, OnLongClickListener)`，只构造一次，失败即弃。
  - 防重入标志 `sInOptions` 在 `finally` 中复位（此前仅异常路径复位，正常路径只注入一次、菜单项不显示）。
- 补上 LAUNCHER activity 的 `<meta-data android:name="android.app.shortcuts" android:resource="@xml/shortcuts"/>`，长按图标菜单的「一键锁屏」快捷方式生效。

### Removed

- 全部媒体处理：`CloneMedia` / `CloneMediaStore` 类、相关 hook、设置项、配置键，以及作用域中的 `com.android.providers.media.module`。

## [0.7.3] - 2026-11-03 15:44

### Fixed

- `Clones.syncWhitelist()` / `trim()` 改为安全空操作，不再无差别删除分身系统包（v0.7.2 / vc61 会删掉 `com.android.providers.settings` 等命脉包，导致 system_server 崩溃、进桌面无限重启）。
- `CloneTransaction` 移除「精简非白名单系统应用」步骤。
- 保留 `ensureRequired`（增量补装 permissioncontroller / webview）。

### Changed

- 签名更换为新 keystore（原 keystore 已丢失）。旧包需卸载后重装，或依赖核心破解覆盖安装。

## [0.5.1] - 2026-10-11

构建 md5 `b28bf63a4e8dd8df19fed041e62e70df`，`versionName=0.5.1` / `versionCode=52`。

### Fixed —— 桌面卡顿 / ANR

现象：单指上滑进最近任务、回桌面变卡，要按几下才响应，中间弹过「桌面无响应」。
关掉设置里「屏幕截图」与「显示『清除所有』按钮」两项没有改善——那两项是 system_server 侧路径，与卡顿无关。

证据（`/data/anr`）：

- `anr_2026-10-11-22-40-28-050`：`Input dispatching timed out (com.android.launcher3/QuickstepLauncher is not responding...)`
- `anr_2026-10-11-22-40-43-421`、`anr_2026-10-11-23-00-17-622`：`[Gesture Monitor] swipe-up is not responding. Waited 5000ms for MotionEvent`

三份的桌面主线程栈是同一条：

```
RecentsLock$20.after(2411) -> updateLockBadge -> taskViewPackage -> pkgFromIconView
  -> extractPkg -> Xp.findField / Xp.getObjectField   （正在构造 NoSuchFieldError）
  <- TaskView.onFinishInflate <- RecentsView.applyLoadPlan
```

即上滑装载卡片时，桌面主线程一直在靠抛异常猜字段解析包名。

改动：

1. `Xp`：`findField` / `findMethodExact` / `findMethodByArgs` 加缓存，未命中结果也缓存（不再反复构造 `NoSuchFieldError` / `NoSuchMethodException`）。
2. `RecentsLock`：卡片包名走缓存；解析失败最多重试 3 次，之后记「未知」不再重试。
3. 删除 `pkgFromIconView` 中遍历 chip 全部字段的分支，以及 `taskViewPackage` 的视图树 dump。
4. 锁标识刷新合并（一帧内多次回调只算一次），并记住已施加状态，状态未变则不触碰视图。
5. 去掉重复挂载（`bind` / `onBind` 各挂两次），不再挂 `onFinishInflate`。
6. 日志 `L` 改为入队 + 后台线程批量落盘，调用线程不做文件 IO；热路径日志走 `L.hot`，默认静默。
7. `FolderBg`：不再挂 `onDraw` / `dispatchDraw` / `draw`，每个 FolderIcon 最多施加 3 次；`PreviewBackground` 字段表缓存。
8. 设置界面新增「在卡片上显示锁标识」（`lock_badge_enabled`，默认开）。

### 装机

- APK：`Eta/builds/los-enhance.apk`，md5 `b28bf63a4e8dd8df19fed041e62e70df`；`versionName=0.5.1` / `versionCode=52`（`aapt2 dump badging` 与设备 `dumpsys package` 双向核对一致）。
- `pm install -r` 成功，APK 需先复制到 `/data/local/tmp/`（system_server 读不了 `/sdcard` 的 FUSE 文件，会报 `Unable to open file`）。

### 未验证

- 装机时 LSPosed 中该模块处于停用状态（`modules_state.enabled=0`），已将数据库改回启用（备份 `Eta/backups/lsposed/modules_config-2026-10-11-2345.sql`），LSPosed 重新读配置需要重启系统框架。
- 重启后的判据：上滑进最近任务不再出现 ANR；日志出现 `hooked TaskView (lock badge, merged refresh)`，且不再有高频 `badge check` 行。
