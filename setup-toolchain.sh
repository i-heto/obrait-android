#!/bin/bash
# Rebuilds the Android build toolchain from scratch. ~1 minute on a fast link.
set -e
TC="$HOME/tc"; mkdir -p "$TC/dl" "$TC/android-sdk"
cd "$TC/dl"
[ -d jdk-17* ] || { curl -sSL -o jdk.tgz "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse"; tar xzf jdk.tgz; }
[ -d "$TC/gradle-8.7" ] || { curl -sSL -o g.zip "https://services.gradle.org/distributions/gradle-8.7-bin.zip"; unzip -q g.zip -d "$TC"; }
[ -f "$TC/android-sdk/cmdline-tools/latest/lib/sdkmanager-classpath.jar" ] || {
  curl -sSL -o ct.zip "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
  unzip -q ct.zip -d /tmp/ct && mkdir -p "$TC/android-sdk/cmdline-tools" && mv /tmp/ct/cmdline-tools "$TC/android-sdk/cmdline-tools/latest"; }
[ -f "$TC/android-sdk/platforms/android-34/android.jar" ] || {
  curl -sSL -o p.zip "https://dl.google.com/android/repository/platform-34-ext7_r03.zip"
  unzip -q p.zip -d /tmp/plat && mkdir -p "$TC/android-sdk/platforms" && rm -rf "$TC/android-sdk/platforms/android-34" && mv /tmp/plat/android-34 "$TC/android-sdk/platforms/android-34"; }
[ -x "$TC/android-sdk/build-tools/34.0.0/aapt2" ] || {
  curl -sSL -o bt.zip "https://dl.google.com/android/repository/build-tools_r34-linux.zip"
  unzip -q bt.zip -d /tmp/bt && mkdir -p "$TC/android-sdk/build-tools" && rm -rf "$TC/android-sdk/build-tools/34.0.0" && mv /tmp/bt/android-14 "$TC/android-sdk/build-tools/34.0.0"; }
echo "JAVA_HOME=$(ls -d "$TC"/dl/jdk-17*)"
echo "ANDROID_HOME=$TC/android-sdk"
