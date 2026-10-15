import io
import subprocess

NOW = subprocess.check_output(['date', '+%y-%m-%d %H:%M']).decode().strip()
BASE = '/workspace/l3/'


def edit(rel, pairs):
    p = BASE + rel
    s = io.open(p, encoding='utf-8').read()
    for old, new in pairs:
        n = s.count(old)
        assert n == 1, ('%s: count=%d for %r' % (rel, n, old[:70]))
        s = s.replace(old, new)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('updated', rel)


new_section = '''## [0.5.1] - %s（构建 md5 `b28bf63a4e8dd8df19fed041e62e70df`）

### Fixed —— 桌面卡顿 / ANR（用户 26-10-11 22:3x-23:0x 反馈，先定位再改）

现象：单指上滑进最近任务、回桌面变卡，要按几下才响应，中间弹过「桌面无响应」。
关掉设置里「屏幕截图」与「显示『清除所有』按钮」两项**没有改善** —— 那两项是 system_server 侧的路径，和这里的卡顿无关。

证据（`/data/anr`，都落在用户测试的时间窗内）：

- `anr_2026-10-11-22-40-28-050`：`Input dispatching timed out (com.android.launcher3/QuickstepLauncher is not responding...)` —— 就是那个弹窗
- `anr_2026-10-11-22-40-43-421`、`anr_2026-10-11-23-00-17-622`：`[Gesture Monitor] swipe-up is not responding. Waited 5000ms for MotionEvent`

三份的桌面主线程栈是同一条：

```
RecentsLock$20.after(2411) -> updateLockBadge -> taskViewPackage -> pkgFromIconView
  -> extractPkg -> Xp.findField / Xp.getObjectField   （正在构造 NoSuchFieldError）
  <- TaskView.onFinishInflate <- RecentsView.applyLoadPlan
```

也就是：上滑装载卡片时，桌面主线程一直在「靠抛异常猜字段」地解析包名。

改的地方：

1. `Xp`：`findField` / `findMethodExact` / `findMethodByArgs` 加缓存，未命中的结果也缓存（不再反复构造 `NoSuchFieldError` / `NoSuchMethodException`）。
2. `RecentsLock`：卡片包名走缓存；解析不出来最多重试 3 次，之后记「未知」不再重试（原来每次都把最重的分支重跑一遍）。
3. 删掉 `pkgFromIconView` 里「遍历 chip 全部字段」的分支，以及 `taskViewPackage` 里的视图树 dump。
4. 锁标识刷新合并（一帧内多次回调只算一次），并记住已施加状态：状态没变就完全不碰视图（原来每次都 `setCompoundDrawables`，等于每帧请求一次重新布局）。
5. 去掉重复挂载（`bind` / `onBind` 各挂了两次，等于每张卡片的 badge 计算跑四遍），不再挂 `onFinishInflate`。
6. 日志 `L` 改成「入队 + 后台线程批量落盘」，调用线程不做文件 IO（原来每行一次 open/append/close，卡片刷新时一秒十几次写盘）；热路径日志走 `L.hot`，默认静默。
7. `FolderBg`：不再挂 `onDraw` / `dispatchDraw` / `draw`（每帧路径），每个 FolderIcon 最多施加 3 次；`PreviewBackground` 的字段表缓存；删掉自己重复写日志文件的那份代码。
8. 设置界面新增 **「在卡片上显示锁标识」**（`lock_badge_enabled`，默认开）：关掉后卡片完全不加东西，这条开销彻底消失。

### 装机

- APK：`Eta/builds/los-enhance.apk`，md5 `b28bf63a4e8dd8df19fed041e62e70df`；`versionName=0.5.1` / `versionCode=52`（`aapt2 dump badging` 与设备 `dumpsys package` 双向核对一致）。
- 设备侧 `pm install -r` 成功（先把 APK 复制到 `/data/local/tmp/` —— system_server 读不了 `/sdcard` 的 fuse 文件，会报 `Unable to open file`）。

### 未验证（要先让模块跑起来）

- 装机时发现 **LSPosed 里该模块处于停用状态**（`modules_state.enabled=0`，桌面日志重启后没有新记录），已把数据库改回启用
  （备份 `Eta/backups/lsposed/modules_config-2026-10-11-2345.sql`），但 LSPosed 要重新读配置**需要重启系统框架**。
- 重启后的判据：上滑进最近任务不再出现 ANR；日志出现 `hooked TaskView (lock badge, merged refresh)`，且不再有高频 `badge check` 行。

''' % NOW

edit('CHANGELOG.md', [('## [Unreleased]', new_section + '## [Unreleased]')])

edit('README.md', [
    ('''| 模块自带设置界面（数值 + 开关，走 API 102 配置通道） | 已验证（写入后桌面进程读到同一份配置） |''',
     '''| 模块自带设置界面（数值 + 开关，走 API 102 配置通道） | 已验证（写入后桌面进程读到同一份配置） |\n| **性能**：上滑 / 最近任务卡顿与「桌面无响应」 | **已修，待实测确认**（0.5.1 \\/ vc52 已装机）：最近任务锁标识热路径去掉逐次反射与主线程写盘，详见 [CHANGELOG.md](CHANGELOG.md) 0.5.1 段 |'''),
    ('''1. 在 LSPosed 里启用模块，作用域勾选 `com.android.launcher3` 与 `system`。''',
     '''1. 在 LSPosed 里启用模块，作用域勾选 `com.android.launcher3` 与 `system`。\n   （模块被停用时桌面进程不会加载任何 hook，日志里也不会有 `hooked ...` 行 —— 排查「改了没效果」先看这一条。）'''),
])

edit('.memory.md', [
    ('''> 当前版本 **0.5.0 / vc51**''', '''> 当前版本 **0.5.1 / vc52**'''),
])

print('docs done')
