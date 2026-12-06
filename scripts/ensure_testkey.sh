#!/usr/bin/env bash
# Downloads the public AOSP testkey (build/target/product/security) and builds a PKCS12 keystore.
# The result lives in keystore/ and is committed to the repo, so this only does work on the first run.
set -euo pipefail
cd "$(dirname "$0")/.."

DIR=keystore
COMMIT=099825f692049771cd73c8855c84ccb2627f8f74
BASE="https://android.googlesource.com/platform/build/+/$COMMIT/target/product/security"
mkdir -p "$DIR"

fetch() { curl -fsSL "$BASE/$1?format=TEXT" | base64 -d > "$DIR/$1"; }

[ -s "$DIR/testkey.pk8" ] || fetch testkey.pk8
[ -s "$DIR/testkey.x509.pem" ] || fetch testkey.x509.pem

if [ "$(stat -c%s "$DIR/testkey.pk8")" -ne 1217 ]; then
  echo "Unexpected testkey.pk8 size" >&2
  exit 1
fi

if [ ! -s "$DIR/testkey.p12" ]; then
  openssl pkcs8 -inform DER -nocrypt -in "$DIR/testkey.pk8" -out "$DIR/testkey.pem"
  openssl pkcs12 -export -in "$DIR/testkey.x509.pem" -inkey "$DIR/testkey.pem" -name testkey -out "$DIR/testkey.p12" -passout pass:android
  rm -f "$DIR/testkey.pem"
fi

echo "AOSP testkey ready in $DIR/"
