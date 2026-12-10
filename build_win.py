#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
LOS Enhance Windows 构建脚本（无 Gradle，仅 SDK 命令行工具）。
等价于 build.sh，但适配 Windows 工具链，并规避 MSYS 路径/classpath 分隔符问题。

用法：python build_win.py
产出：build/los-enhance-<版本>.apk（已签名）

版本号真源是仓库根 VERSION，versionCode 按 MAJOR*10000 + MINOR*100 + PATCH 推导，
不手写，也不出现在 AndroidManifest.xml 里。规则见 docs/VERSIONING.md。
VER_NAME=0.7.6-dev.1 python build_win.py 可出预发布包。

环境变量：
    ANDROID_SDK   SDK 根目录，默认依次取 ANDROID_SDK / ANDROID_HOME / ANDROID_SDK_ROOT
    JAVA_HOME     JDK 根目录（需含 bin/javac.exe），默认取 PATH 里的 javac
    KEYDIR        签名材料目录，默认仓库内 signing/
    VER_NAME      覆盖 VERSION，用于出预发布包
"""
import os
import re
import glob
import shutil
import zipfile
import secrets
import string
import subprocess

REPO = os.path.dirname(os.path.abspath(__file__))

BUILD_TOOLS = "35.0.0"
PLATFORM_API = "android-36"


def _sdk():
    for k in ("ANDROID_SDK", "ANDROID_HOME", "ANDROID_SDK_ROOT"):
        v = os.environ.get(k)
        if v:
            return v
    raise SystemExit("未找到 Android SDK，请设置 ANDROID_SDK / ANDROID_HOME / ANDROID_SDK_ROOT")


def _java_bin():
    home = os.environ.get("JAVA_HOME")
    if home:
        return os.path.join(home, "bin")
    javac = shutil.which("javac")
    if not javac:
        raise SystemExit("未找到 JDK，请设置 JAVA_HOME 或把 javac 放进 PATH")
    return os.path.dirname(javac)


SDK = _sdk()
JAVA_BIN = _java_bin()
AAPT2 = os.path.join(SDK, "build-tools", BUILD_TOOLS, "aapt2.exe")
D8_JAR = os.path.join(SDK, "build-tools", BUILD_TOOLS, "lib", "d8.jar")
AS_JAR = os.path.join(SDK, "build-tools", BUILD_TOOLS, "lib", "apksigner.jar")
PLATFORM = os.path.join(SDK, "platforms", PLATFORM_API, "android.jar")

JAVA = os.path.join(JAVA_BIN, "java.exe")
JAVAC = os.path.join(JAVA_BIN, "javac.exe")
KEYTOOL = os.path.join(JAVA_BIN, "keytool.exe")
JAR = os.path.join(JAVA_BIN, "jar.exe")

MOD = os.path.join(REPO, "mod")
SRC = os.path.join(MOD, "src")
OUT = os.path.join(REPO, "build")
WORK = os.path.join(OUT, "work")
RES = os.path.join(WORK, "res")
GEN = os.path.join(WORK, "gen")
CLASSES = os.path.join(WORK, "classes")
DEX = os.path.join(WORK, "dex")
SIGNING = os.environ.get("KEYDIR") or os.path.join(REPO, "signing")
KS = os.path.join(SIGNING, "los-enhance.ks")
KS_PASS_FILE = os.path.join(SIGNING, "ks.pass")

KS_ALIAS = "los-enhance"

# ---- 版本号：VERSION 一处写死，versionCode 推导（见 docs/VERSIONING.md）----
PRE_SUFFIXES = ("dev", "alpha", "beta", "rc")


def resolve_version():
    """读 VERSION（或 VER_NAME 覆盖），推导 versionCode。

    versionCode = MAJOR*10000 + MINOR*100 + PATCH；预发布与同号正式版共用一个码，
    靠 versionName 后缀区分。预发布额外附 +<短提交号>（有未提交改动带 -dirty）。
    """
    ver_name = (os.environ.get("VER_NAME")
                or open(os.path.join(REPO, "VERSION"), encoding="utf-8").read()).strip()
    base, _, pre = ver_name.partition("-")
    parts = base.split(".")
    if len(parts) != 3 or not all(p.isdigit() for p in parts):
        raise SystemExit("版本号格式不对: %s（应为 MAJOR.MINOR.PATCH[-dev.N]）" % ver_name)
    major, minor, patch = (int(p) for p in parts)
    if minor > 99 or patch > 99:
        raise SystemExit("MINOR/PATCH 必须小于 100: %s" % ver_name)
    ver_code = major * 10000 + minor * 100 + patch
    if pre:
        suffix, _, num = pre.partition(".")
        if not num:
            raise SystemExit("预发布要带序号: %s（如 %s-dev.1）" % (ver_name, base))
        if suffix not in PRE_SUFFIXES:
            raise SystemExit("不支持的预发布后缀: %s（只认 %s）"
                             % (suffix, " / ".join(PRE_SUFFIXES)))
        if not num.isdigit():
            raise SystemExit("预发布序号必须是数字: %s" % pre)
        sha = "nogit"
        try:
            sha = subprocess.run(["git", "rev-parse", "--short", "HEAD"],
                                 cwd=REPO, capture_output=True, text=True).stdout.strip() or "nogit"
            if subprocess.run(["git", "diff", "--quiet"], cwd=REPO).returncode != 0:
                sha += "-dirty"
        except OSError:
            pass
        ver_name = "%s+%s" % (ver_name, sha)
    return ver_name, ver_code


VN, VC = resolve_version()
print("版本 %s（versionCode %d）" % (VN, VC))


_SECRETS = set()


def run(cmd, **kw):
    shown = " ".join(cmd) if isinstance(cmd, list) else str(cmd)
    for s in _SECRETS:
        if s:
            shown = shown.replace(s, "***")
    print("+", shown)
    return subprocess.run(cmd, **kw)


def ensure_keystore():
    """读取 KEYDIR 下的 keystore；不存在时生成一个新的，密码写入同目录 ks.pass。"""
    os.makedirs(SIGNING, exist_ok=True)
    if os.path.exists(KS):
        if not os.path.exists(KS_PASS_FILE):
            raise SystemExit("!! 存在 keystore 但缺少 ks.pass，请补上密码文件或删除 signing/ 重来")
        pw = open(KS_PASS_FILE).read().strip()
        _SECRETS.add(pw)
        return pw
    alphabet = string.ascii_letters + string.digits
    pw = "".join(secrets.choice(alphabet) for _ in range(24))
    dname = "CN=LOS Enhance, OU=Dev, O=los-enhance, L=Unknown, ST=Unknown, C=CN"
    run([KEYTOOL, "-genkeypair", "-v",
         "-keystore", KS, "-alias", KS_ALIAS,
         "-keyalg", "RSA", "-keysize", "2048", "-validity", "10950",
         "-storepass", pw, "-keypass", pw,
         "-dname", dname], check=True)
    with open(KS_PASS_FILE, "w") as f:
        f.write(pw)
    _SECRETS.add(pw)
    print("==> 已生成新 keystore:", KS)
    return pw


def manifest_replace(content):
    repl = [
        ("@0x7f020000", "@mipmap/ic_launcher"),
        ("@0x7f020001", "@mipmap/ic_launcher_round"),
        ("@0x7f020002", "@mipmap/ic_settings"),
        ("@0x7f030002", "@string/module_description"),
        ("@0x01030010", "@android:style/Theme.Translucent.NoTitleBar"),
        ("@0x01030055", "@android:style/Theme.Translucent.NoTitleBar"),
    ]
    for a, b in repl:
        content = content.replace(a, b)
    return content


def main():
    if not os.path.exists(PLATFORM):
        raise SystemExit("missing android.jar: " + PLATFORM)
    for p in (AAPT2, D8_JAR, AS_JAR):
        if not os.path.exists(p):
            raise SystemExit("missing: " + p)

    pw = ensure_keystore()

    shutil.rmtree(WORK, ignore_errors=True)
    for d in (RES, GEN, CLASSES, DEX, os.path.join(WORK, "assets")):
        os.makedirs(d, exist_ok=True)

    # 1) aapt2 compile 资源
    print("==> aapt2 compile")
    flat_files = []
    for f in glob.glob(os.path.join(SRC, "res", "**", "*"), recursive=True):
        if not os.path.isfile(f):
            continue
        if f.endswith((".xml", ".png")):
            run([AAPT2, "compile", "-o", RES, f], check=True)
    flat_files = glob.glob(os.path.join(RES, "*.flat"))

    # 2) aapt2 link
    print("==> aapt2 link")
    mf_src = os.path.join(MOD, "AndroidManifest.xml")
    mf = open(mf_src, encoding="utf-8").read()
    mf = manifest_replace(mf)
    tmp_mf = os.path.join(WORK, "AndroidManifest.xml")
    with open(tmp_mf, "w", encoding="utf-8") as f:
        f.write(mf)

    base_apk = os.path.join(WORK, "base.apk")
    run([AAPT2, "link", "-o", base_apk,
         "-I", PLATFORM, "--manifest", tmp_mf, "--java", GEN,
         "--version-code", str(VC), "--version-name", VN,
         "--min-sdk-version", "30", "--target-sdk-version", "34"] + flat_files,
        check=True)

    # 3) 打包 META-INF/xposed（libxposed 要求的正确位置，且不压缩）
    #    必须在 APK 根目录 META-INF/xposed/，LSPosed 按此路径读 module.prop + java_init.list；
    #    放错到 assets/ 会导致模块在 LSPosed 管理器里整个不显示。
    print("==> META-INF/xposed")
    xposed_dir = os.path.join(MOD, "META-INF", "xposed")
    with zipfile.ZipFile(base_apk, "a") as z:
        for name in os.listdir(xposed_dir):
            z.write(os.path.join(xposed_dir, name),
                    "META-INF/xposed/" + name,
                    compress_type=zipfile.ZIP_STORED)

    # 4) javac 编译
    print("==> javac")
    r_src = os.path.join(SRC, "io", "github", "huxc573", "losenhance", "R.java")
    if not os.path.exists(r_src):
        raise SystemExit("missing R.java: " + r_src)
    cp_parts = [PLATFORM]
    for j in glob.glob(os.path.join(MOD, "libs", "libxposed", "*.jar")):
        cp_parts.append(j)
    cp = ";".join(cp_parts)
    sources = glob.glob(os.path.join(SRC, "io", "**", "*.java"), recursive=True)
    run([JAVAC, "-encoding", "UTF-8", "-source", "17", "-target", "17",
         "-nowarn", "-Xlint:-options",
         "-classpath", cp, "-d", CLASSES] + sources, check=True)

    hook_cls = os.path.join(CLASSES, "io", "github", "huxc573", "losenhance", "LOSEnhanceHook.class")
    if not os.path.exists(hook_cls):
        raise SystemExit("javac 未产出 LOSEnhanceHook.class")

    # 5) 提取 libxposed service/interface 类
    print("==> bundle libxposed")
    libx_out = os.path.join(WORK, "libx")
    shutil.rmtree(libx_out, ignore_errors=True)
    os.makedirs(libx_out, exist_ok=True)
    for j in (os.path.join(MOD, "libs", "libxposed", "service.jar"),
              os.path.join(MOD, "libs", "libxposed", "interface.jar")):
        with zipfile.ZipFile(j) as z:
            z.extractall(libx_out)
    libx_classes = glob.glob(os.path.join(libx_out, "**", "*.class"), recursive=True)
    if not libx_classes:
        raise SystemExit("libxposed 未提取到任何 class")

    # 6) d8 → classes.dex（jar 化后传入，避免命令行过长）
    print("==> d8")
    classes_jar = os.path.join(WORK, "classes.jar")
    libx_jar = os.path.join(WORK, "libx.jar")
    with zipfile.ZipFile(classes_jar, "w", zipfile.ZIP_DEFLATED) as z:
        for f in glob.glob(os.path.join(CLASSES, "**", "*.class"), recursive=True):
            z.write(f, os.path.relpath(f, CLASSES))
    with zipfile.ZipFile(libx_jar, "w", zipfile.ZIP_DEFLATED) as z:
        for f in libx_classes:
            z.write(f, os.path.relpath(f, libx_out))
    run([JAVA, "-cp", D8_JAR, "com.android.tools.r8.D8",
         "--release", "--min-api", "30", "--output", DEX,
         "--lib", PLATFORM, classes_jar, libx_jar], check=True)
    classes_dex = os.path.join(DEX, "classes.dex")
    if not os.path.exists(classes_dex):
        raise SystemExit("d8 未产出 classes.dex")

    # 7) assemble
    print("==> assemble")
    unsigned = os.path.join(OUT, "los-enhance-%s-unsigned.apk" % VN)
    shutil.copy(base_apk, unsigned)
    with zipfile.ZipFile(unsigned, "a") as z:
        z.write(classes_dex, "classes.dex")

    # 8) sign
    print("==> sign")
    apk = os.path.join(OUT, "los-enhance-%s.apk" % VN)
    run([JAVA, "-jar", AS_JAR, "sign",
         "--ks", KS, "--ks-key-alias", KS_ALIAS,
         "--ks-pass", "pass:" + pw, "--key-pass", "pass:" + pw,
         "--v1-signing-enabled", "true", "--v2-signing-enabled", "true",
         "--out", apk, unsigned], check=True)
    run([JAVA, "-jar", AS_JAR, "verify", "--print-certs", apk], check=True)
    os.remove(unsigned)

    print("==> done:", apk)
    print("    size:", os.path.getsize(apk))


if __name__ == "__main__":
    main()
