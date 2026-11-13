#!/bin/sh
# Source this file: everything stays inside the project folder.
#   source tools/env.sh && ./gradlew :app:assembleDebug
_root="$(cd "$(dirname "${BASH_SOURCE:-$0}")/.." && pwd)"
export JAVA_HOME="$_root/toolchain/jdk"
export ANDROID_HOME="$_root/toolchain/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export GRADLE_USER_HOME="$_root/toolchain/gradle-home"
export PATH="$JAVA_HOME/bin:$_root/toolchain/gradle-8.13/bin:$PATH"
mkdir -p "$GRADLE_USER_HOME"
# arm64 aapt2 (sandboxed wrapper); AGP's own Maven aapt2 is x86-64 only.
cat > "$GRADLE_USER_HOME/gradle.properties" <<EOF
android.aapt2FromMavenOverride=$_root/toolchain/aapt2/aapt2
org.gradle.daemon=true
EOF
unset _root
