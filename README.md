# ⚠️ 本版本不可信 —— 请勿作为可靠源码使用

**本仓库是数据恢复产物，不是原始项目仓库。**

## 为什么不可信

| 事实 | 说明 |
|---|---|
| 源码来自反编译 | 38 个 `.java` 全部由 jadx 从已安装 APK（v0.7.2）反编译而来，**非原始源码** |
| 未通过编译验证 | 这批反编译代码**从未尝试编译**，可用性未知 |
| 结构为推断还原 | 目录结构参照历史文档与 APK 内容重建，**非原始布局** |
| 文档为副本 | `docs/项目索引.md` 是历史记忆文件的转存 |
| 构建链缺失 | 无 `build.sh`、无 `r8.jar`、无签名证书，**无法直接构建** |
| 无历史 | 原项目从未推送过 GitHub，本仓库是全新初始化的，**没有原始提交记录** |

## 准确的说法

- ✅ 可以：作为**线索留存**，用于回溯功能实现、类名、方法签名
- ✅ 可以：作为**证据**说明最后一版（0.7.2 / vc61）有哪些类
- ❌ 不可以：当作**权威源码**修改后直接构建
- ❌ 不可以：据此认为原始项目结构就是这样

## 更可靠的替代来源

按可信度排序：

1. **已装 APK**：`io.github.huxc573.losenhance` v0.7.2 —— 这是唯一"真实运行过"的证据
2. **`docs/项目索引.md`**：488 行技术文档，来自当时的记忆文件，**比反编译源码更接近事实**
3. **本仓库源码**：仅作参考

## 事故背景

2026-10-15 之前，`/sdcard` 被误删，此项目的原始文件目录丢失。
本仓库是在之后尽力恢复的产物，**不代表原始状态**。

---

# LOS Enhance 项目还原包

**包名**：`io.github.huxc573.losenhance`
**最后版本**：0.7.2 (versionCode 61)，装机 2026-10-14 17:47:37
**项目性质**：LineageOS 桌面包（Launcher3 / Quickstep）增强模块，libxposed API 102

## 内容概览

```
├── mod/
│   ├── AndroidManifest.xml      ← 从 APK 反编译重建
│   ├── META-INF/xposed/         ← 模块声明原件（从 APK 提取，可信）
│   ├── libs/libxposed/          ← 依赖 jar（复用同款，可信）
│   └── src/                     ← 38 个反编译 .java + 15 个资源 XML
├── patches/                     ← 34 个历史补丁脚本（真实文件）
├── baseline/                    ← 可回退原版 APK（0.7.2/vc61）
├── build/                       ← 构建输出（git 忽略，只留当次产物）
├── docs/项目索引.md             ← 488 行技术文档（可信）
├── docs/应用分身-官方实现分析.md ← 官方分身逆向结论（必读，勿丢）
└── refs/lsposed-backup/         ← LSPosed 配置备份（真实文件）
```

> 历史构建产物已不入库。发布产物见 GitHub Releases；仅本地参照的原版包放 `baseline/`。

## 目录内各部分的可信度

| 路径 | 可信度 | 来源 |
|---|---|---|
| `baseline/*.apk` | 🟢 高 | 原版备份，未改动 |
| `patches/*.py` | 🟢 高 | 原始文件，未改动 |
| `docs/项目索引.md` | 🟢 高 | 原始文件转存 |
| `docs/应用分身-官方实现分析.md` | 🟢 高 | 旧会话记录提取，分条标注可信度 |
| `refs/lsposed-backup/` | 🟢 高 | 原始备份 |
| `mod/META-INF/xposed/` | 🟢 高 | 从 APK 直接提取 |
| `mod/libs/libxposed/` | 🟡 中 | 同款 jar，来自另一项目 |
| `mod/AndroidManifest.xml` | 🟡 中 | 反编译重建，符号引用需还原 |
| `mod/src/**/*.java` | 🔴 低 | 反编译产物，未经编译验证 |
| `mod/src/res/*.xml` | 🔴 低 | 反编译产物 |

## 关键技术事实（摘自 项目索引.md，原样引用）

- **构建链**：javac → D8 → `aapt2 compile --dir res` → `aapt2 link` → 补 `META-INF/xposed/*` → zipalign → apksigner
- **装机**：必须先 `cp` 到 `/data/local/tmp`（`/sdcard` 是 FUSE，`pm install` 读不到）
- **生效**：桌面侧改动 `killall -9 com.android.launcher3`；system_server 侧须重启框架
- **读私有文件**：`nsenter -t 1 -m -- cmd sh -c`（普通 root shell 读不到 `/data/data`）

详细缺失清单见 `RECOVERY-REPORT.md`。
