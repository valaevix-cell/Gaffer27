#!/usr/bin/env bash
# Creates your private upload key in keystore/ (ignored by git). Back up the whole keystore/ folder:
# without it you cannot publish updates to the same app on Google Play.
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p keystore
if [ -f keystore/keystore.properties ]; then
  echo "keystore/keystore.properties already exists - not overwriting it."
  exit 1
fi
PASS=$(head -c 24 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 24)
keytool -genkeypair -keystore keystore/upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass "$PASS" -keypass "$PASS" -dname "CN=Grove Tycoon, O=Grove Tycoon"
cat > keystore/keystore.properties <<EOF
storeFile=upload.jks
keyAlias=upload
storePassword=$PASS
keyPassword=$PASS
EOF
chmod 600 keystore/upload.jks keystore/keystore.properties
echo "Created keystore/upload.jks and keystore/keystore.properties. Keep copies somewhere safe."
