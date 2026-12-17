#!/usr/bin/env bash
# Yerel HIPPI Android uygulamasını derler: kaynak H: sürücüsünde, derleme ~/hippi-native içinde
set -e
K="/mnt/h/22.11.26 hippi aşamaları/hippi-app/android-yerel"
export JAVA_HOME=$(dirname $(dirname $(readlink -f $(which javac)))) ANDROID_HOME=$HOME/android-sdk
mkdir -p ~/hippi-native && cd ~/hippi-native
rsync -a --delete --exclude build --exclude .gradle --exclude derle.sh "$K/" ./ 2>/dev/null || cp -r "$K/." ./
for d in mipmap-hdpi mipmap-mdpi mipmap-xhdpi mipmap-xxhdpi mipmap-xxxhdpi; do mkdir -p app/src/main/res/$d; cp ~/hippi-android/app/src/main/res/$d/ic_launcher.png app/src/main/res/$d/; done
cp -n ~/hippi-android/hippi.keystore app/hippi.keystore
[ -f gradlew ] || { cp -r ~/hippi-android/gradle ~/hippi-android/gradlew .; }
echo "sdk.dir=$ANDROID_HOME" > local.properties
if ! HIPPI_KS_PASS=hippi-yerel ./gradlew -q assembleRelease > /tmp/hippi-derle.log 2>&1; then grep -v "^w:" /tmp/hippi-derle.log | tail -40; echo "DERLEME BASARISIZ"; exit 1; fi
cp app/build/outputs/apk/release/app-release.apk "$K/HIPPI-yerel.apk" && ls -la "$K/HIPPI-yerel.apk"
