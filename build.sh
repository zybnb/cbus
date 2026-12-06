#!/bin/bash
# Cbus 手工打包（无 Gradle）：aapt2 -> javac -> d8 -> zip(arsc stored) -> zipalign -> apksigner
# 两个风味，同一份源码：
#   pen   词典笔横屏版：包名 com.gubhost.cbus，横屏，WiFi 定位，30 秒自动刷新，保留「服务器」设置
#   watch 手表圆屏版：包名 com.gubhost.cbus.watch，竖屏，融合定位优先（GPS + WiFi 兜底），30 秒自动刷新，无「服务器」入口
# 用法：./build.sh [pen|watch|all]，默认 all
# 风味开关 Flavor.java 由本脚本在构建期生成（WATCH=true/false），构建结束即删除，不提交进仓库。
# 专用 keystore: signing/cbus.jks（不用 debug key，避免 VM 替换后签名变化）
# 融合定位（只给手表用，词典笔不走这条路）要 Play Services：
#   play-services-location 21.0.1（依赖 base 18.1.0、basement 18.1.0、tasks 18.0.2，
#   按 location 21.0.1 的 POM 锁定；Google Maven 直链见下面 ensure_gms_libs，带 SHA-256 校验）。
#   首次构建自动下载 AAR 并解出 classes.jar 到 libs/；jar 不提交进仓库（构建时下载），
#   libs/ 已在 .gitignore 思路里不进仓库（仓库里没有 libs 目录）。
set -e
export JAVA_HOME=~/jdk-17.0.21+9
export PATH=$JAVA_HOME/bin:$PATH
SDK=~/android-sdk
BT=$SDK/build-tools/33.0.2
PROJ=~/workspace/cbus
VERSION_CODE=10
VERSION_NAME=1.9
LIBS="$PROJ/libs"
GMS_JARS="$LIBS/play-services-location-21.0.1.jar:$LIBS/play-services-base-18.1.0.jar:$LIBS/play-services-basement-18.1.0.jar:$LIBS/play-services-tasks-18.0.2.jar"

# 下载 Play Services AAR（Google Maven）并解出 classes.jar；已存在且校验通过就跳过。
ensure_gms_libs() {
  mkdir -p "$LIBS"
  local base="https://dl.google.com/dl/android/maven2/com/google/android/gms"
  fetch_aar() { # $1=artifact $2=version $3=sha256
    local aar="$LIBS/$1-$2.aar" jar="$LIBS/$1-$2.jar"
    if [ -f "$jar" ]; then return 0; fi
    if [ ! -f "$aar" ]; then
      echo "下载 $1-$2.aar ..."
      curl -s --max-time 120 -o "$aar" "$base/$1/$2/$1-$2.aar"
    fi
    echo "$3  $aar" | sha256sum -c - >/dev/null
    (cd "$LIBS" && unzip -o -q "$aar" classes.jar && mv classes.jar "$jar")
    echo "已解出 $jar"
  }
  fetch_aar play-services-location 21.0.1 bc89f1a6118965216b45439e7e9360a6f2054654e4823354768e7884fb3b6b0c
  fetch_aar play-services-base 18.1.0 4eca56ceecd4325a376cd843af56377e2376ce284d0c6f05a5d0a82f4c1bf8cd
  fetch_aar play-services-basement 18.1.0 03ba15f386cf260bde72fc4010fb89a820c47d51ce63bc09297eabe6cce09bdd
  fetch_aar play-services-tasks 18.0.2 03465cf53680da23d3d4a3995c0329b7f73b211d38791ecb36e591febb896664
}
ensure_gms_libs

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
    -cp "$SDK/platforms/android-33/android.jar:$GMS_JARS" \
    -d "$OUT/classes" @"$OUT/sources.txt"
  echo "JAVAC OK ($flavor)"

  jar cf "$OUT/app-classes.jar" -C "$OUT/classes" .
  # d8 输入里加上 Play Services 的 4 个 jar（融合定位只给手表用，但笔版也一起编进来，
  # 省得两套编译路径；笔版 APK 会因此变大约 1.4MB，功能不变）。
  # 注意：gms 的类引用了 androidx（base/basement 的 POM 依赖），d8 会报 Missing class 警告，
  # 但只影响用不到的类（Lifecycle/Fragment 相关），不影响 dex 生成；若 d8 因此失败再补 androidx。
  "$BT/d8" --min-api 21 --lib "$SDK/platforms/android-33/android.jar" \
    --output "$OUT/dex" "$OUT/app-classes.jar" \
    "$LIBS/play-services-location-21.0.1.jar" \
    "$LIBS/play-services-base-18.1.0.jar" \
    "$LIBS/play-services-basement-18.1.0.jar" \
    "$LIBS/play-services-tasks-18.0.2.jar"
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
