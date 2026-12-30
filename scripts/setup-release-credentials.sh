#!/usr/bin/env bash
# Run ONCE on a trusted computer. Creates the permanent key and stores it as GitHub secrets.
# Usage: scripts/setup-release-credentials.sh /safe/path/outside/the/repo/drivevideo.p12
set -euo pipefail
repo=Archimede-Automotive/DriveVideo
keystore=${1:?Give a keystore path outside the repository}
[[ ! -e "$keystore" ]] || { echo "Keystore already exists: refusing to overwrite or rotate"; exit 1; }
gh auth status >/dev/null
existing=$(gh secret list -R "$repo")
if grep -q '^DRIVEVIDEO_KEYSTORE_BASE64' <<<"$existing"; then echo "Signing already configured"; exit 1; fi
read -rsp "New keystore password (min 12 characters): " PASS; echo
[[ ${#PASS} -ge 12 ]] || { echo "Too short"; exit 1; }
export PASS
mkdir -p "$(dirname "$keystore")"
umask 077
keytool -genkeypair -keystore "$keystore" -storetype PKCS12 -storepass:env PASS -keypass:env PASS \
  -alias drivevideo -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=DriveVideo, O=Archimede Automotive"
pin=$(keytool -exportcert -keystore "$keystore" -storepass:env PASS -alias drivevideo | openssl dgst -sha256 -r | cut -d' ' -f1)
base64 < "$keystore" | tr -d '\n' | gh secret set DRIVEVIDEO_KEYSTORE_BASE64 -R "$repo"
printf '%s' "$PASS" | gh secret set DRIVEVIDEO_STORE_PASSWORD -R "$repo"
printf '%s' "$PASS" | gh secret set DRIVEVIDEO_KEY_PASSWORD -R "$repo"
gh variable set DRIVEVIDEO_CERT_SHA256 -R "$repo" --body "$pin"
echo "Done. Public certificate SHA-256: $pin"
echo "Back up $keystore and its password: without them the app cannot be updated."
