#!/system/bin/sh
# Build the debug APK on-device with AndroidIDE's bundled toolchain.
# Usage:  sh build.sh            (assembleDebug)
#         sh build.sh install    (assembleDebug + install to this device)
set -e

export JAVA_HOME=/data/data/com.itsaky.androidide/files/usr
export ANDROID_HOME=/data/data/com.itsaky.androidide/files/home/android-sdk
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export GRADLE_USER_HOME=${GRADLE_USER_HOME:-/data/local/tmp/mmx-gh}
export PATH="$JAVA_HOME/bin:$PATH"

GRADLE="/data/data/com.itsaky.androidide/files/home/.cg/gradle-dists/gradle-9.6.1/bin/gradle"

cd "$(dirname "$0")"
sh "$GRADLE" :app:assembleDebug --no-daemon --console=plain "$@"

APK="$(pwd)/app/build/outputs/apk/debug/app-debug.apk"
echo "APK: $APK"

if [ "$1" = "install" ]; then
  cp "$APK" /data/local/tmp/mmx-agent.apk
  pm install -r -t /data/local/tmp/mmx-agent.apk
  echo "installed com.mmx.agent"
fi
