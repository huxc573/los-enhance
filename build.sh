#!/bin/sh
# LOS Enhance build script (no Gradle; Android SDK command-line tools only)
#
# 版本号真源：仓库根 VERSION（一处）。versionCode 由版本号按公式推导，不手写，
# 也不出现在 AndroidManifest.xml 里。规则见 docs/VERSIONING.md。
#
# usage:
#   sh build.sh                        full build + sign，正式版，取 VERSION
#   sh build.sh --no-sign              unsigned APK only
#   VER_NAME=0.7.6-dev.1 sh build.sh   预发布包
#
# deps (Debian rootfs): java/javac(17+), keytool, zip, unzip,
#   aapt2, d8.jar, apksigner.jar
#
# env:
#   ANDROID_SDK     SDK root, default /workspace/sdk
#   KEYDIR          签名材料目录, default <repo>/signing
#   VER_NAME        覆盖 VERSION，用于出预发布包

set -eu

L=$(cd "$(dirname "$0")" && pwd)
SDK=${ANDROID_SDK:-/workspace/sdk}
BT=${AAPT2_DIR:-/usr/lib/android-sdk/build-tools/debian}
PLATFORM=$SDK/android-34/android.jar
D8_JAR=${D8_JAR:-$SDK/tools/d8-35.jar}
AS_JAR=${APKSIGNER_JAR:-$SDK/tools/apksigner-35.jar}
KEYDIR=${KEYDIR:-$L/signing}

MOD=$L/mod
SRC=$MOD/src
OUT=$L/build
WORK=$OUT/work
RES=$WORK/res
GEN=$WORK/gen
CLASSES=$WORK/classes
DEX=$WORK/dex

SIGN=1

while [ $# -gt 0 ]; do
    case "$1" in
        --no-sign) SIGN=0; shift ;;
        -h|--help) sed -n '2,22p' "$0"; exit 0 ;;
        *) echo "unknown arg: $1" >&2; exit 2 ;;
    esac
done

need() { command -v "$1" >/dev/null 2>&1 || { echo "missing command: $1" >&2; exit 1; }; }
need java; need javac; need zip; need unzip
[ -x "$BT/aapt2" ] || { echo "missing aapt2: $BT/aapt2" >&2; exit 1; }
[ -f "$PLATFORM" ] || { echo "missing android.jar: $PLATFORM" >&2; exit 1; }
[ -f "$D8_JAR" ]   || { echo "missing d8.jar: $D8_JAR" >&2; exit 1; }

# ---- 版本号：VERSION 一处写死，versionCode 推导（见 docs/VERSIONING.md）----
VER_NAME="${VER_NAME:-$(tr -d '[:space:]' < "$L/VERSION")}"
BASE="${VER_NAME%%-*}"
PRE=""
if [ "$BASE" != "$VER_NAME" ]; then
  PRE="${VER_NAME#*-}"
fi
V_MAJ=$(echo "$BASE" | cut -d. -f1)
V_MIN=$(echo "$BASE" | cut -d. -f2)
V_PAT=$(echo "$BASE" | cut -d. -f3)
for v in "$V_MAJ" "$V_MIN" "$V_PAT"; do
  case "$v" in '' | *[!0-9]*) echo "版本号格式不对: $VER_NAME（应为 MAJOR.MINOR.PATCH[-dev.N]）" >&2; exit 1 ;; esac
done
if [ "$V_MIN" -gt 99 ] || [ "$V_PAT" -gt 99 ]; then
  echo "MINOR/PATCH 必须小于 100: $VER_NAME" >&2
  exit 1
fi
VC=$(( V_MAJ * 10000 + V_MIN * 100 + V_PAT ))
if [ -n "$PRE" ]; then
  SUF="${PRE%%.*}"
  NUM="${PRE#*.}"
  if [ "$SUF" = "$PRE" ]; then
    echo "预发布要带序号: $VER_NAME（如 $BASE-dev.1）" >&2
    exit 1
  fi
  case "$SUF" in
    dev | alpha | beta | rc) ;;
    *) echo "不支持的预发布后缀: $SUF（只认 dev / alpha / beta / rc）" >&2; exit 1 ;;
  esac
  case "$NUM" in '' | *[!0-9]*) echo "预发布序号必须是数字: $PRE" >&2; exit 1 ;; esac
  # 预发布与同号正式版同码：versionName 的后缀足以区分，装正式版不用先卸预发布
  SHA=$(git rev-parse --short HEAD 2>/dev/null || echo nogit)
  if ! git diff --quiet 2>/dev/null; then
    SHA="$SHA-dirty"
  fi
  VER_NAME="$VER_NAME+$SHA"
fi
VN="$VER_NAME"

echo "==> LOS Enhance $VN (versionCode $VC)"

rm -rf "$WORK"
mkdir -p "$RES" "$GEN" "$CLASSES" "$DEX" "$WORK/assets"

echo "==> aapt2 compile"
find "$SRC/res" -type f \( -name '*.xml' -o -name '*.png' \) -print | while read -r f; do
    "$BT/aapt2" compile -o "$RES" "$f"
done

echo "==> aapt2 link"
TMPMF=$WORK/AndroidManifest.xml
sed -e 's/@0x7f020000/@mipmap\/ic_launcher/g' \
    -e 's/@0x7f020001/@mipmap\/ic_launcher_round/g' \
    -e 's/@0x7f020002/@mipmap\/ic_settings/g' \
    -e 's/@0x7f030002/@string\/module_description/g' \
    -e 's/@0x01030010/@android:style\/Theme.Translucent.NoTitleBar/g' \
    -e 's/@0x01030055/@android:style\/Theme.Translucent.NoTitleBar/g' \
    "$MOD/AndroidManifest.xml" > "$TMPMF"

"$BT/aapt2" link \
    -o "$WORK/base.apk" \
    -I "$PLATFORM" \
    --manifest "$TMPMF" \
    --java "$GEN" \
    --version-code "$VC" \
    --version-name "$VN" \
    --min-sdk-version 30 \
    --target-sdk-version 34 \
    "$RES"/*.flat

echo "==> META-INF/xposed"
mkdir -p "$WORK/assets/META-INF/xposed"
cp "$MOD/META-INF/xposed/"* "$WORK/assets/META-INF/xposed/"
(cd "$WORK/assets" && zip -q -X -r "$WORK/base.apk" META-INF)

echo "==> javac"
CP="$PLATFORM"
for j in "$MOD"/libs/libxposed/*.jar; do CP="$CP:$j"; done
R_SRC="$SRC/io/github/huxc573/losenhance/R.java"
[ -f "$R_SRC" ] || { echo "missing R.java: $R_SRC" >&2; exit 1; }

find "$SRC/io" -name '*.java' > "$WORK/sources.txt"
javac -encoding UTF-8 \
      -source 17 -target 17 \
      -nowarn -Xlint:-options \
      -classpath "$PLATFORM:$CP" \
      -d "$CLASSES" \
      @"$WORK/sources.txt"

[ -f "$CLASSES/io/github/huxc573/losenhance/LOSEnhanceHook.class" ] || { echo "javac failed" >&2; exit 1; }

echo "==> bundle libxposed service/interface classes"
# libxposed 的 service.jar / interface.jar 是运行时必需的（XposedProvider、IXposedService 等），
# 只放 classpath 不会进 dex，会和 manifest 里的 provider 声明冲突导致 ClassNotFoundException。
LIBX_OUT="$WORK/libx"
rm -rf "$LIBX_OUT"; mkdir -p "$LIBX_OUT"
for j in "$MOD"/libs/libxposed/service.jar "$MOD"/libs/libxposed/interface.jar; do
    [ -f "$j" ] || { echo "missing $j" >&2; exit 1; }
    (cd "$LIBX_OUT" && unzip -o -q "$j")
done
LIBX_N=$(find "$LIBX_OUT" -name '*.class' | wc -l)
echo "    extracted: $LIBX_N classes"
[ "$LIBX_N" -gt 0 ] || { echo "libxposed classes not extracted" >&2; exit 1; }

echo "==> d8"
java -cp "$D8_JAR" com.android.tools.r8.D8 \
     --release --min-api 30 --output "$DEX" \
     --lib "$PLATFORM" \
     $(find "$CLASSES" -name '*.class') \
     $(find "$LIBX_OUT" -name '*.class')
[ -f "$DEX/classes.dex" ] || { echo "d8 produced no classes.dex" >&2; exit 1; }

echo "==> assemble"
APK_UNSIGNED=$OUT/los-enhance-$VN-unsigned.apk
cp "$WORK/base.apk" "$APK_UNSIGNED"
(cd "$DEX" && zip -q -X "$APK_UNSIGNED" classes.dex)

APK=$OUT/los-enhance-$VN.apk
KS=$KEYDIR/los-enhance.ks
if [ "$SIGN" = "1" ] && [ ! -f "$KS" ]; then
    echo "!! keystore not found: $KS -> unsigned only" >&2
    SIGN=0
fi

if [ "$SIGN" = "1" ]; then
    KS_PASS=$(cat "$KEYDIR/ks.pass")
    KS_ALIAS=los-enhance
    echo "==> sign"
    java -jar "$AS_JAR" sign \
        --ks "$KS" --ks-key-alias "$KS_ALIAS" \
        --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
        --v1-signing-enabled true --v2-signing-enabled true \
        --out "$APK" "$APK_UNSIGNED"
    java -jar "$AS_JAR" verify --print-certs "$APK" | head -8
    rm -f "$APK_UNSIGNED"
else
    APK=$APK_UNSIGNED
    echo "==> unsigned artifact: $APK"
fi

echo "==> artifact"
ls -l "$APK"
unzip -l "$APK" | grep -E "classes.dex|META-INF/xposed|resources.arsc" || true
sha256sum "$APK"
echo "==> done: $APK"
