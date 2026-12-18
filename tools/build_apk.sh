#!/usr/bin/env bash
# Compila Trazo GP SIN Gradle, solo con las herramientas del SDK de Android
# (aapt2, javac, d8, zipalign, apksigner). Resultado: build/out/TrazoGP.apk
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
PKG="com.trazogp"
MIN_SDK=24
TARGET_SDK=35
VERSION_CODE="${VERSION_CODE:-5}"
VERSION_NAME="${VERSION_NAME:-1.4}"
KS_PASS="trazogp123"

[ -d "$SDK" ] || { echo "No encuentro el SDK de Android en: $SDK"; exit 1; }

# --- plataforma (android.jar): la 35 si existe, si no la mas alta
if [ -f "$SDK/platforms/android-$TARGET_SDK/android.jar" ]; then
  ANDROID_JAR="$SDK/platforms/android-$TARGET_SDK/android.jar"
else
  P="$(ls -1 "$SDK/platforms" | sed 's/^android-//' | grep -E '^[0-9]+$' | sort -n | tail -n 1)"
  ANDROID_JAR="$SDK/platforms/android-$P/android.jar"
fi
# --- build-tools: la 35.0.0 si existe, si no la mas alta
if [ -x "$SDK/build-tools/35.0.0/aapt2" ]; then
  BT="$SDK/build-tools/35.0.0"
else
  BT="$SDK/build-tools/$(ls -1 "$SDK/build-tools" | sort -V | tail -n 1)"
fi
echo "SDK:         $SDK"
echo "android.jar: $ANDROID_JAR"
echo "build-tools: $BT"
echo "java:        $(java -version 2>&1 | head -n 1)"

OUT="$ROOT/build/manual"
FINAL="$ROOT/build/out"
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/pkg" "$FINAL"

echo "== 1/6 Recursos"
"$BT/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$OUT/res.zip"

echo "== 2/6 Manifiesto y enlace de recursos"
# El manifiesto de Gradle no lleva 'package'; aapt2 lo necesita.
sed "s|<manifest |<manifest package=\"$PKG\" |" "$ROOT/app/src/main/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$ANDROID_JAR" --manifest "$OUT/AndroidManifest.xml" \
  --min-sdk-version "$MIN_SDK" --target-sdk-version "$TARGET_SDK" \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" -A "$ROOT/app/src/main/assets" "$OUT/res.zip"

echo "== 3/6 Compilar Java"
find "$ROOT/app/src/main/java" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -bootclasspath "$ANDROID_JAR" \
  -d "$OUT/classes" @"$OUT/sources.txt"
(cd "$OUT/classes" && jar cf ../classes.jar .)

echo "== 4/6 Convertir a DEX"
"$BT/d8" --release --min-api "$MIN_SDK" --lib "$ANDROID_JAR" --output "$OUT/dex" "$OUT/classes.jar"
[ -f "$OUT/dex/classes.dex" ] || { echo "d8 no genero classes.dex"; exit 1; }

echo "== 5/6 Empaquetar y alinear"
(cd "$OUT/pkg" && unzip -q "$OUT/base.apk")
cp "$OUT/dex/classes.dex" "$OUT/pkg/classes.dex"
# resources.arsc debe ir SIN comprimir (Android 11 o superior lo exige)
(cd "$OUT/pkg" && zip -q -X -0 "$OUT/unaligned.apk" resources.arsc \
  && zip -q -X -D -r "$OUT/unaligned.apk" . -x resources.arsc)
"$BT/zipalign" -f -p 4 "$OUT/unaligned.apk" "$OUT/aligned.apk"

echo "== 6/6 Firmar"
KS="$ROOT/keystore/trazogp.jks"
if [ ! -f "$KS" ]; then
  echo "No hay clave de firma: genero una nueva"
  mkdir -p "$ROOT/keystore"
  keytool -genkeypair -keystore "$KS" -alias trazogp -keyalg RSA -keysize 2048 -validity 36500 \
    -storepass "$KS_PASS" -keypass "$KS_PASS" -dname "CN=Trazo GP, O=Trazo GP, C=ES"
fi
"$BT/apksigner" sign --ks "$KS" --ks-key-alias trazogp --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$FINAL/TrazoGP.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose "$FINAL/TrazoGP.apk"
"$BT/aapt2" dump badging "$FINAL/TrazoGP.apk" | head -n 6 || true
unzip -v "$FINAL/TrazoGP.apk" | grep -E "resources.arsc|classes.dex|AndroidManifest" || true
ls -l "$FINAL/TrazoGP.apk"
echo "LISTO: $FINAL/TrazoGP.apk"
