# LOS Enhance

LineageOS 桌面包（Launcher3 / Quickstep）增强模块，基于 libxposed API 102。

| | |
|---|---|
| 包名 | `io.github.huxc573.losenhance` |
| 当前版本 | 0.7.5 (versionCode 64) |
| 最低系统 | Android 11 (minSdk 30) |
| 最新 release | `v0.7.3-vc62` |

## 功能

- 文件夹网格列数 / 行数自定义
- 最近任务锁定（「全部清除」时保留锁定项）
- 应用分身：新建 / 删除分身、指定分身 ID、改名、分身内应用管理
- 一键锁屏（桌面空白处长按菜单、长按图标菜单、抽屉独立入口）
- 应用标签、后台白名单、5G 状态显示、三指截图、SIM 卡槽状态

## 要求

- LineageOS（自带 Launcher3 / Quickstep）
- LSPosed，且支持 libxposed API 102
- 分身相关功能需要 root（`su`）

## 安装

> **v0.7.2 (vc61) 禁止安装。** 该版本含 `Clones.syncWhitelist()` 删包逻辑，建分身后会 `pm uninstall --user`
> 删掉 `com.android.providers.settings` 等命脉系统包，导致 system_server 崩溃、进桌面无限重启且无法恢复。
> 只装 0.7.5 (vc64) 或 release 中的 v0.7.3-vc62。

1. 安装 APK。本仓库自 0.7.3 起使用全新签名，覆盖安装旧版需要核心破解，或先卸载旧版。
2. 在 LSPosed 中启用模块，作用域勾选 `system`、`com.android.launcher3`、`com.android.systemui`、`com.android.settings`。
3. 重启系统。

只装主空间（`adb install` 没有 `--user` 参数，会装到所有用户空间）：

```bash
python install_win.py
```

验证：`adb shell dumpsys package io.github.huxc573.losenhance | grep installed=`，应只有 `User 0` 为 `true`。

## 使用

- 打开「LOS Enhance」进入设置页，分「桌面与任务」「应用分身」两个页签。
- 改完桌面侧配置后，从设置页右上角 `⋮` 菜单重启对应进程；system_server 侧的改动需要重启系统。
- 一键锁屏有三个入口：桌面空白处长按菜单、长按应用图标菜单、抽屉中的独立「一键锁屏」图标。
- 修改快捷方式或图标后，需要清掉系统缓存的快捷方式记录，否则改动不生效：

```bash
adb shell cmd shortcut clear-shortcuts io.github.huxc573.losenhance
```

## 构建

Windows：

```bash
python build_win.py
```

依赖 JDK 21、Android SDK build-tools 35.0.0、platforms/android-36；产物输出到 `build/`（已 git 忽略）。

Linux 用 `build.sh`。`META-INF/xposed/*` 必须打包在 APK 根目录且不压缩，写到 `assets/` 下会导致模块在 LSPosed 中不显示。

## 已知问题

- **分身存储卷不可用（ROM 层，与模块无关）**：LOS 的 vold 对 CLONE 分身的 `emulated;<id>` 卷 `UNMOUNTABLE`，`/data/media/<id>` 属主带 uid 偏移导致 FUSE 挂载失败。分身内直接读存储的应用拿不到文件，走 SAF 文件选择器的应用可读主用户存储。
- **分身空间缺少系统设置会导致主空间设置闪退**：主空间「设置 → 应用」会遍历所有用户为自身包建 context，分身里没有 `com.android.settings` 时抛 `IllegalStateException: Own package not found for user <id>`。补包：
  ```bash
  adb shell pm install-existing --user <id> com.android.settings
  ```
- **按包名搜索可能命中「一键锁屏」**：抽屉里有两个 LAUNCHER 入口（主程序与 `LockActivity`）。长按菜单的快捷方式走 `LockShortcutActivity`，摘掉 `LockActivity` 的 LAUNCHER intent-filter 不影响快捷方式。

## 目录

```
├── mod/                    模块源码（AndroidManifest、META-INF/xposed、libs、src）
├── docs/                   技术文档与恢复说明
├── patches/                历史补丁脚本（vc52 → v0.7.2 时期的修改记录）
├── refs/                   LSPosed 配置备份
├── build.sh                Linux 构建脚本
├── build_win.py            Windows 构建脚本
├── install_win.py          安装脚本（仅主空间）
├── CHANGELOG.md            变更记录
└── README.md
```

## 第三方组件

| 组件 | 用途 |
|---|---|
| [libxposed API 102](https://github.com/libxposed/api) | 模块接口，`mod/libs/libxposed/` 下的 jar |
| Android SDK build-tools 35.0.0 | aapt2 / d8 / apksigner |

## 文档

- [CHANGELOG.md](CHANGELOG.md) — 版本变更、验证方式、遗留问题
- [docs/项目索引.md](docs/项目索引.md) — 技术索引（0.5.1 / vc52 时期）
- [docs/应用分身-官方实现分析.md](docs/应用分身-官方实现分析.md) — AOSP 分身机制分析
- [docs/RECOVERY.md](docs/RECOVERY.md) — 仓库恢复说明

本仓库源码由 v0.7.2 APK 反编译重建，非原始工程源码；结构与变量名可能与原项目不同。
