# 仓库恢复说明

本仓库不是原始工程仓库：2026-10-15 之前 `/sdcard` 被误删，项目原始文件目录丢失，以下内容为事后还原产物。
当前版本与用法见根目录 [README.md](../README.md)，变更记录见 [CHANGELOG.md](../CHANGELOG.md)。

## 还原依据

| 证据源 | 内容 | 时间戳 |
|---|---|---|
| `/data/local/tmp/eta/los.bak` | 488 行技术文档（`docs/项目索引.md`） | 2026-10-12 23:19 |
| 已装 APK 反编译 | 38 个 `.java` + 15 个资源 XML | 2026-10-14 17:47 装机 |
| `/data/local/tmp/eta/` 残留 | 34 个 patch 脚本 | 2026-10-11 ~ 10-12 |
| APK 内 `META-INF/xposed/` | 模块声明原件（3 个文件） | 从 v0.7.2 提取 |
| `aapt2 dump xmltree` | AndroidManifest 完整结构 | 从 v0.7.2 提取 |

未使用猜测、模板或补全内容，所有文件都有明确来源。

## 还原出的结构

```
los-enhance/
├── mod/
│   ├── AndroidManifest.xml      ← 从 v0.7.2 反编译重建
│   ├── META-INF/xposed/         ← 模块声明（从 APK 提取，原件）
│   ├── libs/libxposed/          ← 依赖 jar
│   └── src/                     ← 38 个 .java + 资源 XML
├── patches/                     ← 34 个历史补丁脚本
├── docs/
│   ├── 项目索引.md              ← 488 行技术文档
│   ├── 应用分身-官方实现分析.md
│   └── RECOVERY.md              ← 本文件
├── refs/lsposed-backup/         ← LSPosed 配置备份
└── apks/                        ← 历史构建产物（未入库）
```

## Java 类清单（38 个，与历史文档核对无缺失）

- 核心 hook：`LOSEnhanceHook`、`Xp`、`L`、`ALog`
- 文件夹：`FolderBg`
- 任务锁：`RecentsLock`、`BadgeColor`、`BadgeLabelHook`、`RecentsAppLabel`
- 截图：`ThreeFingerShot`
- 5G / 卡槽：`Net5G`、`SimSlots`
- 后台白名单：`BgWhitelist`
- 锁屏：`LockActivity`、`LockShortcutActivity`、`LockAdmin`
- 运行服务：`RunningServices`、`OpenServicesActivity`
- 分身：`Clones`、`CloneByApp`、`CloneIdHook`、`CloneTransaction`、`CloneMedia`、`CloneMediaStore`、`CloneAppsActivity`、`CloneAppsLoader`
- 设置：`SettingsActivity`、`SettingsHook`、`Config`、`ConfigIO`、`Ui`、`AppPrefs`、`AppLabel`、`AppLabelAll`、`SettingsAppLabel`、`IconProbe`、`SafetyCheck`、`R`

注：`CloneMedia` / `CloneMediaStore` 已在 0.7.4 移除。

## 还原时的版本信息（v0.7.2 / vc61）

```
包名     : io.github.huxc573.losenhance
版本     : 0.7.2 (versionCode 61)
minSdk   : 30    targetSdk: 34
编译SDK  : 34
签名     : 已装 APK，md5 28203dd9265a7770a3d518142962f3f9
装机时间 : 2026-10-14 17:47:37
```

作用域（`scope.list`，5 项）：

```
system
com.android.launcher3
com.android.systemui
com.android.settings
com.android.providers.media.module
```

注：当前作用域为 4 项，`com.android.providers.media.module` 已在 0.7.4 移除。

## 缺失内容

| 缺失项 | 影响 |
|---|---|
| `signing/` 下签名材料 | 无法用原签名构建，现用新 keystore |
| `build.sh` | 无法一键构建（现有 `build.sh` 为重写版本） |
| `scripts/pack_payload.py` | 打包步骤缺失（现有构建链已不含该步骤） |
| `libs/r8.jar` | 无法 D8（现用 build-tools 自带 d8） |
| 历史 `CHANGELOG.md` / `README.md` | 仅存 0.5.1 部分 |
| `refs/official-rom/` | 固件提取物（4274 文件），与模块功能无关 |
| `.git/` | 无原始提交历史 |

## 关键技术事实（摘自 `docs/项目索引.md`）

- 构建链：javac → D8 → aapt2 compile → aapt2 link → 补 `META-INF/xposed/*` → apksigner
- 装机：`pm install -r`，APK 需先复制到 `/data/local/tmp`（`/sdcard` 是 FUSE，system_server 读不到）
- 生效：桌面侧改动 `killall -9 com.android.launcher3`；system_server 侧须重启框架
- 读私有文件：`nsenter -t 1 -m -- cmd sh -c`（普通 root shell 读不到 `/data/data`）
- 配置通道：libxposed 102 的 RemotePreferences（`XposedInterface.getRemotePreferences`）

## 各部分可信度

| 路径 | 可信度 | 来源 |
|---|---|---|
| `patches/*.py` | 高 | 原始文件，未改动 |
| `docs/项目索引.md` | 高 | 原始文档转存 |
| `refs/lsposed-backup/` | 高 | 原始备份 |
| `mod/META-INF/xposed/` | 高 | 从 APK 直接提取 |
| `mod/libs/libxposed/` | 中 | 同款依赖，取自另一项目 |
| `mod/AndroidManifest.xml` | 中 | 反编译重建，符号引用需还原 |
| `mod/src/**/*.java` | 中 | 反编译产物，已通过编译与装机验证（vc64） |
| `mod/src/res/*.xml` | 中 | 反编译产物，已通过编译与装机验证（vc64） |

## 重建方法

1. 反编译的 `.java` 可直接编译，变量名可能与原始不同。
2. `patches/` 记录了从 vc52 到 v0.7.2 的修改逻辑。
3. 最终版 APK 可作为编译验证基准。
