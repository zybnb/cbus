#!/bin/bash
# PenBus 手工打包（无 Gradle）：aapt2 -> javac -> d8 -> zip(arsc stored) -> zipalign -> apksigner
# 专用 keystore: signing/penbus.jks（不用 debug key，避免 VM 替换后签名变化）
set -e
export JAVA_HOME=~/jdk-17.0.21+9
export PATH=$JAVA_HOME/bin:$PATH
SDK=~/android-sdk
BT=$SDK/build-tools/33.0.2
PROJ=~/workspace/penbus
OUT=$PROJ/build-out
rm -rf "$OUT"
mkdir -p "$OUT/compiled" "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$BT/aapt2" compile --dir "$PROJ/app/src/main/res" -o "$OUT/compiled/res.zip"
"$BT/aapt2" link \
  -o "$OUT/base.apk" \
  --manifest "$PROJ/app/src/main/AndroidManifest.xml" \
  -I "$SDK/platforms/android-33/android.jar" \
  --java "$OUT/gen" \
  --min-sdk-version 21 \
  --target-sdk-version 25 \
  --version-code 5 \
  --version-name 1.4 \
  --auto-add-overlay \
  -R "$OUT/compiled/res.zip"
echo "LINK OK"

find "$PROJ/app/src/main/java" -name "*.java" > "$OUT/sources.txt"
find "$OUT/gen" -name "*.java" >> "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -nowarn \
  -cp "$SDK/platforms/android-33/android.jar" \
  -d "$OUT/classes" @"$OUT/sources.txt"
echo "JAVAC OK"

jar cf "$OUT/app-classes.jar" -C "$OUT/classes" .
"$BT/d8" --min-api 21 --lib "$SDK/platforms/android-33/android.jar" \
  --output "$OUT/dex" "$OUT/app-classes.jar"
echo "D8 OK"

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
"$BT/apksigner" sign --ks "$PROJ/signing/penbus.jks" \
  --ks-pass file:"$PROJ/signing/keystore-password.txt" \
  --key-pass file:"$PROJ/signing/key-password.txt" \
  --out "$PROJ/PenBus.apk" aligned.apk
"$BT/apksigner" verify "$PROJ/PenBus.apk"
echo "SIGNED OK"
ls -lh "$PROJ/PenBus.apk"
