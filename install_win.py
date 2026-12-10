#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""把 LOS Enhance 安装到设备，且**只装主空间（user 0）**。

为什么不用 `adb install -r`：adb 的 install 没有 --user 参数，会装到所有用户空间，
之后必须再 pm uninstall --user 逐个清理，中途窗口期分身里能看到应用。
这里用 `pm install --user 0` 一步到位。

用法：
    python install_win.py                 # 装 build/ 下最新 vc 的 apk，设备取 adb 默认序列号
    python install_win.py <apk> [serial]  # 指定 apk 与设备（serial 形如 192.0.2.10:5555 或 USB 序列号）
"""
import glob
import os
import re
import subprocess
import sys

PKG = "io.github.huxc573.losenhance"
REMOTE = "/data/local/tmp/los-enhance.apk"
DEFAULT_SERIAL = os.environ.get("ANDROID_SERIAL") or None
REPO = os.path.dirname(os.path.abspath(__file__))


def sh(args, serial=None):
    cmd = ["adb"] + (["-s", serial] if serial else []) + args
    p = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace")
    return p.returncode, (p.stdout or "") + (p.stderr or "")


def latest_apk():
    apks = glob.glob(os.path.join(REPO, "build", "los-enhance-v*-vc*.apk"))
    apks = [a for a in apks if "unsigned" not in a]
    if not apks:
        sys.exit("build/ 下没有找到 apk，先跑 build_win.py")

    def vc(p):
        m = re.search(r"-vc(\d+)\.apk$", p)
        return int(m.group(1)) if m else -1

    return max(apks, key=vc)


def main():
    apk = sys.argv[1] if len(sys.argv) > 1 else latest_apk()
    serial = sys.argv[2] if len(sys.argv) > 2 else DEFAULT_SERIAL
    if not os.path.isfile(apk):
        sys.exit("apk 不存在: " + apk)

    if serial:
        sh(["connect", serial])
    rc, out = sh(["shell", "getprop", "ro.product.model"], serial)
    if rc != 0 or not out.strip():
        sys.exit("设备未连接: " + (serial or "adb 默认设备"))
    print("设备:", out.strip(), "|", serial or "adb 默认设备")
    print("APK :", os.path.basename(apk))

    rc, out = sh(["push", apk, REMOTE], serial)
    if rc != 0:
        sys.exit("push 失败: " + out.strip())

    rc, out = sh(["shell", "pm", "install", "-r", "--user", "0", REMOTE], serial)
    print("install --user 0:", out.strip().splitlines()[-1] if out.strip() else rc)
    if "Success" not in out:
        sys.exit("安装失败")

    sh(["shell", "rm", "-f", REMOTE], serial)

    rc, out = sh(["shell", "dumpsys", "package", PKG], serial)
    users = re.findall(r"User (\d+):.*?installed=(true|false)", out)
    extra = [u for u, st in users if st == "true" and u != "0"]
    for u in extra:
        sh(["shell", "pm", "uninstall", "--user", u, PKG], serial)
        print("清理多余空间: user", u)
    users = re.findall(r"User (\d+):.*?installed=(true|false)", out)
    state = ", ".join("user%s=%s" % (u, st) for u, st in users)
    ok = all(st == "false" for u, st in users if u != "0")
    print("结果:", state)
    print("OK：仅主空间已安装" if ok else "警告：仍有其他空间安装着，请复查")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
