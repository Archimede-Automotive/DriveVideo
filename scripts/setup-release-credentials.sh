#!/usr/bin/env bash
# Run ONCE, in your own terminal (PC or GitHub Codespaces). Never paste the values into a chat.
# Usage: bash scripts/setup-release-credentials.sh [output-directory-outside-the-repo]
set -euo pipefail
repo=Archimede-Automotive/DriveVideo
out=${1:-$HOME/drivevideo-signing}
keystore="$out/drivevideo.p12"
[[ ! -e "$keystore" ]] || { echo "Key already exists in $out: refusing to overwrite"; exit 1; }
read -rsp "New keystore password (min 12 characters): " PASS; echo
read -rsp "Repeat it: " again; echo
[[ "$PASS" == "$again" && ${#PASS} -ge 12 ]] || { echo "Passwords differ or too short"; exit 1; }
export PASS
umask 077
mkdir -p "$out"
keytool -genkeypair -keystore "$keystore" -storetype PKCS12 -storepass:env PASS -keypass:env PASS \
  -alias drivevideo -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=DriveVideo, O=Archimede Automotive"
base64 < "$keystore" | tr -d '\n' > "$out/DRIVEVIDEO_KEYSTORE_BASE64"
printf '%s' "$PASS" > "$out/DRIVEVIDEO_STORE_PASSWORD"
printf '%s' "$PASS" > "$out/DRIVEVIDEO_KEY_PASSWORD"
printf '%s' drivevideo > "$out/DRIVEVIDEO_KEY_ALIAS"
keytool -exportcert -keystore "$keystore" -storepass:env PASS -alias drivevideo \
  | openssl dgst -sha256 -r | cut -d' ' -f1 | tr -d '\n' > "$out/DRIVEVIDEO_CERT_SHA256"
cat <<MSG

Files are in $out
Add them at https://github.com/$repo/settings/secrets/actions
  Secrets:  DRIVEVIDEO_KEYSTORE_BASE64, DRIVEVIDEO_STORE_PASSWORD, DRIVEVIDEO_KEY_PASSWORD, DRIVEVIDEO_KEY_ALIAS
  Variable: DRIVEVIDEO_CERT_SHA256
Then download drivevideo.p12, keep it with the password in a safe place, and delete $out.
Without that backup the app can never be updated.
MSG
