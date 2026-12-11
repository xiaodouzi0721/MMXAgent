#!/system/bin/sh
# Build MMX Agent on-device with AndroidIDE's bundled toolchain.
#
#   sh build.sh                   → debug APK (~63 MB, fast)
#   sh build.sh install           → debug + silent install
#   sh build.sh release           → R8 release APK (~2.6 MB)
#   sh build.sh install-release   → release + silent install
set -e

export JAVA_HOME=/data/data/com.itsaky.androidide/files/usr
export ANDROID_HOME=/data/data/com.itsaky.androidide/files/home/android-sdk
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export GRADLE_USER_HOME=${GRADLE_USER_HOME:-/data/local/tmp/mmx-gh}
export PATH="$JAVA_HOME/bin:$PATH"

GRADLE="/data/data/com.itsaky.androidide/files/home/.cg/gradle-dists/gradle-9.6.1/bin/gradle"
cd "$(dirname "$0")"

TASK=":app:assembleDebug"
OUT="app/build/outputs/apk/debug/app-debug.apk"

case "$1" in
  release|install-release)
    TASK=":app:assembleRelease"
    OUT="app/build/outputs/apk/release/app-release.apk"
    ;;
esac

sh "$GRADLE" "$TASK" --no-daemon --console=plain

echo "APK: $(pwd)/$OUT"
ls -lh "$OUT" 2>/dev/null || true

case "$1" in
  install|install-release)
    cp "$OUT" /data/local/tmp/mmx-agent.apk
    pm install -r -t -d /data/local/tmp/mmx-agent.apk
    echo "installed com.mmx.agent"
    ;;
esac
