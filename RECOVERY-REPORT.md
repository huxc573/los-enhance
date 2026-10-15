# LOS Enhance 还原报告

> 生成时间：2026-10-15
> 目的：`/sdcard` 误删事故后，尽最大可能还原 LOS Enhance 项目文件与结构

## 一、还原依据（实际证据，非推测）

| 证据源 | 内容 | 时间戳 |
|---|---|---|
| `/data/local/tmp/eta/los.bak` | 488 行技术文档（项目索引）| 26-10-12 23:19 |
| 已装 APK 反编译 | 38 个 .java + 15 个资源 XML | 26-10-14 17:47 装机 |
| `/data/local/tmp/eta/` 残留 | 34 个 patch 脚本 | 26-10-11 ~ 10-12 |
| APK 内 `META-INF/xposed/` | 模块声明原件（3 个文件）| 从 v0.7.2 提取 |
| `aapt2 dump xmltree` | AndroidManifest 完整结构 | 从 v0.7.2 提取 |

**未使用**：任何猜测、模板或补全内容。所有文件都有明确来源。

## 二、还原出的完整结构

```
los-enhance/
├── README.md                    ← 本包说明
├── RECOVERY-REPORT.md           ← 本文件
├── mod/
│   ├── AndroidManifest.xml      ← 从 v0.7.2 反编译重建
│   ├── META-INF/xposed/         ← 模块声明（从 APK 提取，原件）
│   │   ├── java_init.list
│   │   ├── module.prop
│   │   └── scope.list
│   ├── libs/libxposed/          ← 依赖 jar（从 fishcoin 同款复用）
│   │   ├── api.jar
│   │   ├── service.jar
│   │   ├── interface.jar
│   │   └── annotation.jar
│   └── src/
│       ├── io/github/huxc573/losenhance/   ← 38 个 .java
│       └── res/                            ← 15 个资源 XML
├── patches/                     ← 34 个历史补丁脚本
├── apks/                        ← 18 个构建产物
└── docs/
    ├── 项目索引.md              ← 488 行完整技术文档（核心）
    ├── CHANGELOG-0.5.1.md
    └── 原来重建说明.md
```

## 三、38 个 Java 类清单（与历史文档核对无缺失）

**核心 hook**：`LOSEnhanceHook`、`Xp`、`L`、`ALog`

**功能模块**：
- 文件夹：`FolderBg`
- 任务锁：`RecentsLock`、`BadgeColor`、`BadgeLabelHook`、`RecentsAppLabel`
- 截图：`ThreeFingerShot`
- 5G：`Net5G`、`SimSlots`
- 后台白名单：`BgWhitelist`
- 锁屏：`LockActivity`、`LockShortcutActivity`、`LockAdmin`
- 运行服务：`RunningServices`、`OpenServicesActivity`

**分身**：`Clones`、`CloneByApp`、`CloneIdHook`、`CloneTransaction`、`CloneMedia`、`CloneMediaStore`、`CloneAppsActivity`、`CloneAppsLoader`

**设置**：`SettingsActivity`、`SettingsHook`、`Config`、`ConfigIO`、`Ui`、`AppPrefs`、`AppLabel`、`AppLabelAll`、`SettingsAppLabel`、`IconProbe`、`SafetyCheck`、`R`

## 四、版本信息（从 APK 提取，确凿）

```
包名     : io.github.huxc573.losenhance
版本     : 0.7.2 (versionCode 61)
minSdk   : 30    targetSdk: 34
编译SDK  : 34
签名     : 已装 APK，md5 28203dd9265a7770a3d518142962f3f9
装机时间 : 2026-10-14 17:47:37
```

**作用域（scope.list，5 项）**：
```
system
com.android.launcher3
com.android.systemui
com.android.settings
com.android.providers.media.module
```

## 五、缺失内容（诚实清单）

| 缺失项 | 影响 |
|---|---|
| `signing/` 下签名材料 | 无法用原签名构建 |
| `build.sh` | 无法一键构建 |
| `scripts/pack_payload.py` | 打包步骤缺失 |
| `libs/r8.jar` | 无法 D8 |
| `CHANGELOG.md` / `README.md` | 历史记录不全，仅存 0.5.1 部分 |
| `refs/official-rom/` | 固件提取物（4274 文件），与模块功能无关 |
| `.git/` | 无原始历史 |

## 六、关键技术事实（摘自 项目索引.md，原样引用）

- **构建链**：javac → D8 → aapt2 compile → aapt2 link → pack_payload → zipalign → apksigner
- **装机**：`pm install -r -d`（**必须先 cp 到 /data/local/tmp**，/sdcard 是 FUSE 装不上）
- **生效**：桌面侧改动 `killall -9 com.android.launcher3`；system_server 侧需重启框架
- **读私有文件**：`nsenter -t 1 -m -- cmd sh -c`（普通 root shell 读不到 /data/data）
- **配置通道**：libxposed 102 的 RemotePreferences（`XposedInterface.getRemotePreferences`）

## 七、包内各部分可信度

| 路径 | 可信度 | 来源 |
|---|---|---|
| `apks/*.apk` | 高 | 原始构建产物，未改动 |
| `patches/*.py` | 高 | 原始文件，未改动 |
| `docs/项目索引.md` | 高 | 原始文档转存 |
| `refs/lsposed-backup/` | 高 | 原始备份 |
| `mod/META-INF/xposed/` | 高 | 从 APK 直接提取 |
| `mod/libs/libxposed/` | 中 | 同款依赖，取自另一项目 |
| `mod/AndroidManifest.xml` | 中 | 反编译重建，符号引用需还原 |
| `mod/src/**/*.java` | 低 | 反编译产物，未经编译验证 |
| `mod/src/res/*.xml` | 低 | 反编译产物 |
