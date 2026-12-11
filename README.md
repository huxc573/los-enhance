# LOS Enhance

[![Release](https://img.shields.io/github/v/release/huxc573/los-enhance?label=Release)](https://github.com/huxc573/los-enhance/releases)
[![Downloads](https://img.shields.io/github/downloads/huxc573/los-enhance/total)](https://github.com/huxc573/los-enhance/releases)
[![License](https://img.shields.io/github/license/huxc573/los-enhance)](LICENSE)
[![API](https://img.shields.io/badge/libxposed%20API-102-blue)](https://github.com/libxposed/api)

LineageOS 桌面（Launcher3 / Quickstep）增强模块：文件夹网格自定义、最近任务锁定、一键锁屏、三指截图、5G 开关、通话自动录音。

| 项 | 值 |
|---|---|
| 包名 | `io.github.huxc573.losenhance` |
| 框架 | LSPosed，libxposed API 102 |
| 系统 | LineageOS（自带 Launcher3 / Quickstep），Android 11+（minSdk 30） |
| 权限 | `QUERY_ALL_PACKAGES`；配置备份与重启桌面需要 root（`su`）；未授权 root 时名单仍可保存，重启桌面后生效 |
| 许可 | [MIT](LICENSE) |
| 版本 | 0.8.0（[SemVer](https://semver.org/lang/zh-CN/)） |
| 依赖 | 无第三方运行时依赖，不联网 |

## 特性

| 功能 | 说明 |
|---|---|
| 文件夹网格 | 列数 / 行数 1–10 自定义（默认 3 x 5），对所有网格档位生效 |
| 文件夹背景 | 透明度 0–100% 可调，只作用于桌面上闭合的文件夹 |
| 任务锁定 | 最近任务卡片菜单加「锁定」，「全部清除」时保留锁定项；可同时设为后台无限制 |
| 锁标识 | 锁定的卡片上显示锁标识，可关 |
| 一键锁屏 | 三个入口独立开关：桌面空白处长按菜单、长按应用图标菜单、抽屉独立图标 |
| 三指截图 | 任意界面三指下滑整屏截图，可选不带动页面滚动 |
| 5G 开关 | 按 SIM 卡槽分别关闭 5G，只动 5G 这一档 |
| 清除所有 | 可隐藏底部「清除所有」按钮；长按它可打开「正在运行的服务」 |
| 配置备份 | 设置 + 桌面锁定名单导出为 JSON，可导入并自动重启桌面 |
| 锁定名单编辑 | 设置页内搜索应用、多选/全选/反选，直接增删锁定名单 |
| 恢复默认 | 除锁定名单外全部设置回到默认值 |
| 通话自动录音 | 接通后自动开系统拨号器自带的通话录音，视频通话与紧急呼叫不录，同一通电话只触发一次 |

## 作用域

| 进程 | 用途 |
|---|---|
| `com.android.launcher3` | 文件夹网格、任务锁定、锁标识、一键锁屏菜单、桌面重启 |
| `com.android.systemui` | 5G 状态显示 |
| `com.android.settings` | 长按「清除所有」跳转「正在运行的服务」 |
| `system`（Android 系统） | 三指截图、后台白名单 |
| `com.android.dialer` | 通话自动录音（事件在主进程，录音服务在 `com.android.incallui` 进程，两处都装 hook） |

## 安装

1. 安装 APK
2. LSPosed 管理器启用模块，作用域勾选 **系统**、**桌面**、**系统界面**、**设置**、**拨号器**
3. 重启设备

## 使用

- 打开「LOS Enhance」进入设置页（副标题显示当前版本号），改完点底部「保存」，再从右上角 `⋮` 菜单重启对应进程（菜单项会先自动保存）；「重启框架」等于软重启，`system` 侧的改动也可直接重启设备。
- 「通话」卡片里的「打开录音文件夹」直接跳到 `/sdcard/Recordings/Call recordings/`。
- 通话自动录音默认开，改完从 `⋮` 菜单「重启通话界面（先保存）」或重启设备生效；录音文件在 `/sdcard/Recordings/Call recordings/`。机制与国家白名单见 [docs/call-recording.md](docs/call-recording.md)。
- 改快捷方式或图标后要清掉系统缓存的快捷方式记录，否则不生效：

```bash
adb shell cmd shortcut clear-shortcuts io.github.huxc573.losenhance
```

- 按包名搜索可能命中「一键锁屏」：抽屉里有两个 LAUNCHER 入口（主程序与 `LockActivity`）。长按菜单的快捷方式走 `LockShortcutActivity`，摘掉 `LockActivity` 的 LAUNCHER intent-filter 不影响快捷方式。

## 构建

Windows：

```bash
python build_win.py
```

依赖 JDK 17+、Android SDK build-tools 35.0.0、platforms/android-36；产物 `build/los-enhance-<版本>.apk`（已 git 忽略）。
`build_win.py` 读三个环境变量：`ANDROID_SDK`（默认依次取 `ANDROID_SDK` / `ANDROID_HOME` / `ANDROID_SDK_ROOT`）、
`JAVA_HOME`（默认取 PATH 里的 `javac`）、`KEYDIR`（签名材料目录，默认仓库内 `signing/`，内含 `los-enhance.ks` 与 `ks.pass`）。
签名材料不入库（`signing/`、`*.ks`、`*.keystore` 已在 `.gitignore`）。

Linux 用 `build.sh`，环境变量见脚本头部注释。

版本号真源是仓库根 `VERSION`，`versionCode` 按 `MAJOR*10000 + MINOR*100 + PATCH` 推导，不手写。
预发布包用 `VER_NAME=0.7.6-dev.1 python build_win.py`，与同号正式版共用 versionCode。
规则、分支模型与发版流程见 [docs/VERSIONING.md](docs/VERSIONING.md)。

`META-INF/xposed/*` 必须打包在 APK 根目录且不压缩；写到 `assets/` 下会导致模块在 LSPosed 管理器里整个不显示。

## 目录

```
mod/
  AndroidManifest.xml
  META-INF/xposed/                API 102 模块声明（module.prop / java_init.list / scope.list）
  libs/libxposed/                 API 102 编译期 jar
  src/io/github/huxc573/losenhance/
    LOSEnhanceHook.java           模块入口，按进程分发 hook
    Config.java                   RemotePreferences 读取
    AppPrefs.java                 XposedService 绑定与配置写入
    RecentsLock.java              任务锁定、锁标识、一键锁屏菜单注入
    FolderBg.java                 文件夹背景透明度
    ThreeFingerShot.java          三指截图
    Net5G.java                    5G 状态与开关
    CallRecord.java               通话自动录音
    BgWhitelist.java              后台白名单
    SettingsHook.java             「正在运行的服务」跳转
    RunningServices.java          运行中服务列表
    SimSlots.java                 SIM 卡槽探测
    ConfigIO.java                 配置导出 / 导入、锁定名单读写
    RootShell.java                root 命令执行
    LockActivity.java             一键锁屏（抽屉入口）
    LockShortcutActivity.java     一键锁屏（快捷方式入口）
    SettingsActivity.java         设置页
    Ui.java / Xp.java / L.java / ALog.java / R.java   界面、反射、日志、资源 id
  src/res/                        图标、字符串、shortcuts.xml
build.sh                          Linux 构建脚本
build_win.py                      Windows 构建脚本
VERSION                            版本号真源
docs/VERSIONING.md                 版本、分支与发版规则
docs/call-recording.md             通话自动录音的机制与边界
CHANGELOG.md                      变更记录
LICENSE
```

## 第三方组件

| 组件 | 用途 | 许可 |
|---|---|---|
| [libxposed API](https://github.com/libxposed/api) | 模块接口，`mod/libs/libxposed/` 下的 jar | Apache-2.0 |
| Android SDK build-tools 35.0.0 | aapt2 / d8 / apksigner | Android SDK |

## 相关项目

应用分身请用 [CubClone](https://github.com/cubsync/CubClone)：基于系统多用户建真实 clone profile，Shizuku 或 root 驱动。本模块 0.7.5 起不再提供分身功能。

## 免责声明

仅供学习研究，请勿用于商业用途。使用本模块造成的任何后果由使用者自行承担。

## License

[MIT](LICENSE)
