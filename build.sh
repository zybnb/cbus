#!/bin/bash
# Cbus 手工打包（无 Gradle）：aapt2 -> javac -> d8 -> zip(arsc stored) -> zipalign -> apksigner
# 两个风味，同一份源码：
#   pen   词典笔横屏版：包名 com.gubhost.cbus，横屏，WiFi 定位，30 秒自动刷新，保留「服务器」设置
#   watch 手表圆屏版：包名 com.gubhost.cbus.watch，竖屏，GPS + WiFi 并行定位，30 秒自动刷新，无「服务器」入口
# 用法：./build.sh [pen|watch|all]，默认 all
# 风味开关 Flavor.java 由本脚本在构建期生成（WATCH=true/false），构建结束即删除，不提交进仓库。
# 专用 keystore: signing/cbus.jks（不用 debug key，避免 VM 替换后签名变化）
set -e
export JAVA_HOME=~/jdk-17.0.21+9
export PATH=$JAVA_HOME/bin:$PATH
SDK=~/android-sdk
BT=$SDK/build-tools/33.0.2
PROJ=~/workspace/cbus
VERSION_CODE=9
VERSION_NAME=1.8

FLAVOR_JAVA="$PROJ/app/src/main/java/com/gubhost/cbus/Flavor.java"
cleanup_flavor() { rm -f "$FLAVOR_JAVA"; }
trap cleanup_flavor EXIT

build_one() {
  local flavor="$1" pkg="$2" orient="$3" watch="$4" apk="$5"
  local OUT="$PROJ/build-out-$flavor"
  rm -rf "$OUT"
  mkdir -p "$OUT/compiled" "$OUT/gen" "$OUT/classes" "$OUT/dex"

  # 风味开关（构建期生成）
  cat > "$FLAVOR_JAVA" <<EOF
package com.gubhost.cbus;
public final class Flavor {
    public static final boolean WATCH = $watch;
}
EOF
  # 风味 Manifest：改包名 + 方向。Activity 全部用全限定名，改包名不影响类查找。
  sed -e "s/package=\"com.gubhost.cbus\"/package=\"$pkg\"/" \
      -e "s/android:screenOrientation=\"landscape\"/android:screenOrientation=\"$orient\"/g" \
      "$PROJ/app/src/main/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"

  "$BT/aapt2" compile --dir "$PROJ/app/src/main/res" -o "$OUT/compiled/res.zip"
  "$BT/aapt2" link \
    -o "$OUT/base.apk" \
    --manifest "$OUT/AndroidManifest.xml" \
    -I "$SDK/platforms/android-33/android.jar" \
    --java "$OUT/gen" \
    --min-sdk-version 21 \
    --target-sdk-version 25 \
    --version-code $VERSION_CODE \
    --version-name $VERSION_NAME \
    --auto-add-overlay \
    -R "$OUT/compiled/res.zip"
  echo "LINK OK ($flavor)"

  find "$PROJ/app/src/main/java" -name "*.java" > "$OUT/sources.txt"
  find "$OUT/gen" -name "*.java" >> "$OUT/sources.txt"
  javac -encoding UTF-8 -source 8 -target 8 -nowarn \
    -cp "$SDK/platforms/android-33/android.jar" \
    -d "$OUT/classes" @"$OUT/sources.txt"
  echo "JAVAC OK ($flavor)"

  jar cf "$OUT/app-classes.jar" -C "$OUT/classes" .
  "$BT/d8" --min-api 21 --lib "$SDK/platforms/android-33/android.jar" \
    --output "$OUT/dex" "$OUT/app-classes.jar"
  echo "D8 OK ($flavor)"

  cd "$OUT"
  mkdir -p apk_work && cd apk_work
  unzip -q -o ../base.apk
  cp ../dex/classes.dex .
  rm -f ../unsigned.apk
  # resources.arsc 必须不压缩存储
  zip -qr0 ../unsigned.apk resources.arsc
  zip -qr ../unsigned.apk . -x resources.arsc
  cd ..
  "$BT/zipalign" -f -p 4 unsigned.apk aligned.apk
  "$BT/apksigner" sign --ks "$PROJ/signing/cbus.jks" \
    --ks-pass file:"$PROJ/signing/keystore-password.txt" \
    --key-pass file:"$PROJ/signing/key-password.txt" \
    --out "$PROJ/$apk" aligned.apk
  "$BT/apksigner" verify "$PROJ/$apk"
  echo "SIGNED OK ($flavor)"
  ls -lh "$PROJ/$apk"
  cd "$PROJ"
}

case "${1:-all}" in
  pen)   build_one pen com.gubhost.cbus landscape false Cbus-Pen.apk ;;
  watch) build_one watch com.gubhost.cbus.watch portrait true Cbus-Watch.apk ;;
  all)   build_one pen com.gubhost.cbus landscape false Cbus-Pen.apk
         build_one watch com.gubhost.cbus.watch portrait true Cbus-Watch.apk ;;
  *) echo "用法: $0 [pen|watch|all]"; exit 1 ;;
esac
