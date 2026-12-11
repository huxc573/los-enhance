# 版本与发布

## 版本号

SemVer，`MAJOR.MINOR.PATCH`，当前 `0.x`（初始开发阶段，不承诺接口稳定）。

| 变更 | 进位 |
|---|---|
| 用户能说出多了什么新能力 | MINOR |
| 只修 bug、改文案、改呈现 | PATCH |
| 不兼容的配置/数据变更 | MAJOR（0.x 阶段走 MINOR） |

**真源只有一处**：仓库根 `VERSION`（内容形如 `0.7.5`）。构建脚本读它，其它地方不写版本号。
开发期改代码不抬版本号，收版时才改 `VERSION`。

## versionCode

由版本号推导，不手写，也不出现在 `AndroidManifest.xml` 里（写死了 `aapt2` 会忽略 `--version-code`）。

```
versionCode = MAJOR*10000 + MINOR*100 + PATCH
```

| 版本 | versionCode |
|---|---|
| `0.7.4` | 704 |
| `0.7.5` | 705 |
| `0.8.0` | 800 |
| `1.0.0` | 10000 |

- `MINOR`、`PATCH` 各占两位，必须小于 100，构建脚本会校验。
- 预发布（`-dev.N` / `-alpha.N` / `-beta.N` / `-rc.N`）与同号正式版**共用同一个 versionCode**，靠 versionName 后缀区分：装过预发布可以直接覆盖装正式版，不必先卸载。
- 只认 `dev` / `alpha` / `beta` / `rc` 四种后缀，其它后缀构建直接失败。
- `N` 是「这个版本号下第几次出包」，每出一次包 +1。
- 预发布构建在 versionName 末尾附 `+<短提交号>`（有未提交改动带 `-dirty`）；正式版不带，发给用户的包必须干净。

> 0.7.5 之前的版本用的是手工 versionCode（52 / 61 / 62 / 63 / 64），与本公式不对应。
> 切到本公式后 0.7.5 的 versionCode 由 64 变为 705，高于所有历史版本，可直接覆盖安装。

## 分支

| 分支 | 用途 | 生命周期 |
|---|---|---|
| `main` | 永远可安装；小改直接提交 | 常驻 |
| `feat/<短名>`、`fix/<短名>` | 单次改动 | 合进 main 后删 |
| `release/<版本号>` | 收版：验证 → 打 tag → 合回 main | 发完即删 |

远端常态只有 `main`，tag 才是版本的永久锚点。回补旧版补丁从 tag 切分支，不保留 per-version 分支。

## 发布

1. 改 `VERSION` → `python build_win.py`（或 `sh build.sh`）→ 确认输出的 versionCode。
2. 装真机验证（判定人：仓库所有者；判据：三个一键锁屏入口、文件夹网格、任务锁定、设置页均正常）。
3. 验证通过：`CHANGELOG.md` 把 `[Unreleased]` 条目搬到新版本号下并补时间（`YYYY-MM-DD HH:MM`，本地时区，精确到分钟）→ 提交 → 打 tag → `gh release create`。
4. 主仓 tag 为 `v<版本>`；Xposed-Modules-Repo 仓的 tag 按官方要求写成 `<versionCode>-<versionName>`。
5. Release 正文从 CHANGELOG 生成，两者保持一致：`python tools/mk_release_notes.py <版本> -o build/release-<版本>.md`，安装步骤模板在 `docs/release-template.md`。
6. CHANGELOG 面向用户：只写看得见的变化（功能、行为、修复后的现象）。文件路径、类名、内部文档、调试记录一律不写，这些留在代码注释与开发文档里。

**tag 与 release 只在第 3 步、验证通过之后做**，不出现在「出包」环节。

## 提交消息

Conventional Commits：`<type>(<scope>): <描述>`，类型用
`feat` `fix` `docs` `style` `refactor` `perf` `test` `build` `ci` `chore`。
描述写结果，不写内部动作与人名。

## 产物

| 场景 | 文件 |
|---|---|
| 正式版 | `build/los-enhance-<版本>.apk` |
| 测试包 | `build/los-enhance-<版本>+<短提交号>.apk` |

`build/` 在 `.gitignore` 里，不入库；同版本的旧测试包当场删掉。
签名材料不入库：`build_win.py` / `build.sh` 从 `KEYDIR`（默认仓库内 `signing/`）读 `los-enhance.ks` 与 `ks.pass`。
