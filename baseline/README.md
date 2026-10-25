# 基线版本（可回退）

- 文件：`los-enhance-v0.7.2-vc61-baseline.apk`
- 来源：用户 DataBackup 备份（2026-10-14 17:47 的 app 状态）
- versionCode 61 / versionName 0.7.2 / minSdk 30 / targetSdk 34
- SHA-256：`ac1439b739e0172f04e7bc049f87b35d8c757b31e9889e29ef8953b5daf2b7dc`
- 大小：345590 字节
- 签名：旧证书（ETA.RSA，CN=Eta）

## 说明

这是模块在“JADX 反编译损耗修复 + 手写构建脚本”之前能正常工作的版本。
它包含完整的 `io.github.libxposed.service.*`（30 个类），配置通道正常。

回退方式：直接 `pm install -r` 覆盖安装本文件即可。签名与新版不同，
需要核心破解等允许换签名安装的机制；若被拒，先卸载新版再装本包。
