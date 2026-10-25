#!/bin/sh
# LOS Enhance build script (no Gradle; Android SDK command-line tools only)
#
# usage:
#   sh build.sh                      full build + sign
#   sh build.sh --no-sign            unsigned APK only
#   sh build.sh -vc 62 -vn 0.7.3     override version
#
# deps (Debian rootfs): java/javac(17+), keytool, zip, unzip,
#   aapt2, d8.jar, apksigner.jar
#
# env:
#   ETA_SDK       SDK root, default /workspace/sdk
#   ETA_KS        keystore path, default <repo>/signing/los-enhance.ks
#   ETA_KS_PASS   keystore pass, default read from signhere/ks.pass
#   ETA_KS_ALIAS  key alias, default los-enhance

set -eu

L=$(cd "$(dirname "$0")" && pwd)
SDK=${ETA_SDK:-/workspace/sdk}
BT=${ETA_AAPT2_DIR:-/usr/lib/android-sdk/build-tools/debian}
PLATFORM=$SDK/android-34/android.jar
D8_JAR=${ETA_D8:-$SDK/tools/d8-35.jar}
AS_JAR=${ETA_APKSIGNER:-$SDK/tools/apksigner-35.jar}

MOD=$L/mod
SRC=$MOD/src
OUT=$L/build
WORK=$OUT/work
RES=$WORK/res
GEN=$WORK/gen
CLASSES=$WORK/classes
DEX=$WORK/dex

VC=""
VN=""
SIGN=1

while [ $# -gt 0 ]; do
    case "$1" in
        --no-sign) SIGN=0; shift ;;
        -vc) VC=$2; shift 2 ;;
        -vn) VN=$2; shift 2 ;;
        -h|--help) sed -n '2,20p' "$0"; exit 0 ;;
        *) echo "unknown arg: $1" >&2; exit 2 ;;
    esac
done

need() { command -v "$1" >/dev/null 2>&1 || { echo "missing command: $1" >&2; exit 1; }; }
need java; need javac; need zip; need unzip
[ -x "$BT/aapt2" ] || { echo "missing aapt2: $BT/aapt2" >&2; exit 1; }
[ -f "$PLATFORM" ] || { echo "missing android.jar: $PLATFORM" >&2; exit 1; }
[ -f "$D8_JAR" ]   || { echo "missing d8.jar: $D8_JAR" >&2; exit 1; }

MF_VC=$(sed -n 's/.*android:versionCode="\([0-9]*\)".*/\1/p' "$MOD/AndroidManifest.xml" | head -1)
MF_VN=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' "$MOD/AndroidManifest.xml" | head -1)
[ -n "$VC" ] || VC=$MF_VC
[ -n "$VN" ] || VN=$MF_VN
[ -n "$VC" ] && [ -n "$VN" ] || { echo "cannot determine version" >&2; exit 1; }

echo "==> LOS Enhance v$VN (vc$VC)"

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
sed -i -e "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$VC\"/" \
       -e "s/android:versionName=\"[^\"]*\"/android:versionName=\"$VN\"/" "$TMPMF"

"$BT/aapt2" link \
    -o "$WORK/base.apk" \
    -I "$PLATFORM" \
    --manifest "$TMPMF" \
    --java "$GEN" \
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
APK_UNSIGNED=$OUT/los-enhance-v$VN-vc$VC-unsigned.apk
cp "$WORK/base.apk" "$APK_UNSIGNED"
(cd "$DEX" && zip -q -X "$APK_UNSIGNED" classes.dex)

APK=$OUT/los-enhance-v$VN-vc$VC.apk
if [ "$SIGN" = "1" ]; then
    KS=${ETA_KS:-$L/signing/los-enhance.ks}
    if [ ! -f "$KS" ]; then
        echo "!! keystore not found: $KS -> unsigned only" >&2
        SIGN=0
    fi
fi

if [ "$SIGN" = "1" ]; then
    KS_PASS=${ETA_KS_PASS:-$(cat "${ETA_KS_PASS_FILE:-$L/signing/ks.pass}")}
    KS_ALIAS=${ETA_KS_ALIAS:-los-enhance}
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
