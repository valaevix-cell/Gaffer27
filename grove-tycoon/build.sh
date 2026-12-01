#!/usr/bin/env bash
# Builds Grove Tycoon as a signed APK (install on a phone) and a signed AAB (upload to Google Play)
# using the command-line Android tools packaged by Debian/Ubuntu - no Android Studio or SDK manager.
#
#   sudo apt-get install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 openjdk-17-jdk
#   ./make-keystore.sh        # once: creates your upload key in keystore/
#   ./build.sh                # writes dist/GroveTycoon-<version>.apk and .aab
#
# Prefer Android Studio? Open this folder instead: the Gradle files build the same sources.
set -euo pipefail
cd "$(dirname "$0")"

ANDROID_JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
BUNDLETOOL=${BUNDLETOOL:-tools/bundletool.jar}
BUNDLETOOL_URL=https://github.com/google/bundletool/releases/download/1.17.2/bundletool-all-1.17.2.jar
PROPS=keystore/keystore.properties
OUT=build
GRADLE=app/build.gradle
gradle_val() { grep -E "^\s*$1\s" "$GRADLE" | head -1 | sed -E "s/^\s*$1\s+['\"]?([^'\"]*)['\"]?\s*$/\1/"; }
APP_ID=$(gradle_val applicationId)
VERSION=$(gradle_val versionName)
VERSION_CODE=$(gradle_val versionCode)
MIN_SDK=$(gradle_val minSdk)
TARGET_SDK=$(gradle_val targetSdk)

for tool in aapt2 javac dalvik-exchange zipalign apksigner jarsigner java zip unzip; do
  command -v "$tool" >/dev/null || { echo "missing tool: $tool (see the apt-get line at the top)"; exit 1; }
done
[ -f "$ANDROID_JAR" ] || { echo "android.jar not found at $ANDROID_JAR"; exit 1; }
[ -f "$PROPS" ] || { echo "no signing key yet: run ./make-keystore.sh first"; exit 1; }
prop() { grep "^$1=" "$PROPS" | cut -d= -f2-; }
KS_FILE=keystore/$(prop storeFile)
KS_ALIAS=$(prop keyAlias)
export KS_PASS=$(prop storePassword)
if [ ! -f "$BUNDLETOOL" ]; then
  echo "downloading bundletool..."
  curl -fsSL -o "$BUNDLETOOL" "$BUNDLETOOL_URL"
fi

rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/module/manifest" "$OUT/module/dex" dist
echo "Grove Tycoon $VERSION ($VERSION_CODE)  $APP_ID  minSdk $MIN_SDK  targetSdk $TARGET_SDK"
MANIFEST=$OUT/AndroidManifest.xml
sed "s|<manifest |<manifest package=\"$APP_ID\" |" app/src/main/AndroidManifest.xml > "$MANIFEST"
LINK_FLAGS=(-I "$ANDROID_JAR" --manifest "$MANIFEST" -A app/src/main/assets --min-sdk-version "$MIN_SDK"
  --target-sdk-version "$TARGET_SDK" --version-code "$VERSION_CODE" --version-name "$VERSION")

echo "1/5 resources"
aapt2 compile --dir app/src/main/res -o "$OUT/res.zip"
aapt2 link -o "$OUT/base.apk" "${LINK_FLAGS[@]}" "$OUT/res.zip"
aapt2 link --proto-format -o "$OUT/proto.apk" "${LINK_FLAGS[@]}" "$OUT/res.zip"

echo "2/5 compile"
javac --release 8 -Xlint:-options -nowarn -encoding UTF-8 -cp "$ANDROID_JAR" -d "$OUT/classes" \
  $(find app/src/main/java -name '*.java')
dalvik-exchange --dex --min-sdk-version="$MIN_SDK" --output="$OUT/dex/classes.dex" "$OUT/classes"

echo "3/5 apk"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q ../unsigned.apk classes.dex)
zipalign -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
APK=dist/GroveTycoon-$VERSION.apk
apksigner sign --ks "$KS_FILE" --ks-key-alias "$KS_ALIAS" --ks-pass env:KS_PASS --key-pass env:KS_PASS \
  --out "$APK" "$OUT/aligned.apk"
rm -f "$APK.idsig"
apksigner verify "$APK"

echo "4/5 app bundle"
(cd "$OUT/module" && unzip -q ../proto.apk && mv AndroidManifest.xml manifest/ && cp ../dex/classes.dex dex/ \
  && zip -qr ../base.zip .)
java -jar "$BUNDLETOOL" build-bundle --modules="$OUT/base.zip" --output="$OUT/unsigned.aab"
AAB=dist/GroveTycoon-$VERSION.aab
jarsigner -keystore "$KS_FILE" -storepass:env KS_PASS -keypass:env KS_PASS -sigalg SHA256withRSA \
  -digestalg SHA-256 -signedjar "$AAB" "$OUT/unsigned.aab" "$KS_ALIAS" >/dev/null
jarsigner -verify "$AAB" | head -1

echo "5/5 done"
ls -l "$APK" "$AAB"
