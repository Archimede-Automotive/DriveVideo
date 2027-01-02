#!/usr/bin/env bash
# One command, run by the repository owner in GitHub Codespaces:
#   bash scripts/configure-signing.sh
# Creates the signing key, stores secrets and variable, starts the release workflow.
set -euo pipefail
repo=Archimede-Automotive/DriveVideo
here=$(cd "$(dirname "$0")" && pwd)
out=$HOME/drivevideo-signing
backup=${BACKUP_DIR:-/workspaces/backup-firma}

# The Codespaces token cannot write secrets: sign in with your own account.
unset GITHUB_TOKEN GH_TOKEN
gh auth status -h github.com >/dev/null 2>&1 || gh auth login -h github.com -p https -w

existing=$(gh secret list -R "$repo" --json name -q '.[].name')
if [[ ! -e "$out/drivevideo.p12" ]]; then
  if grep -qx DRIVEVIDEO_KEYSTORE_BASE64 <<<"$existing"; then
    echo "A signing key is already configured: refusing to replace it."; exit 1
  fi
  bash "$here/setup-release-credentials.sh" "$out" >/dev/null
fi

umask 077
mkdir -p "$backup"
cp "$out/drivevideo.p12" "$backup/"
# Temporary download page, reachable only through your private Codespaces port.
python3 -m http.server 8765 --bind 127.0.0.1 --directory "$backup" >/dev/null 2>&1 &
server=$!
trap 'kill $server 2>/dev/null || true' EXIT
echo
echo "DOWNLOAD NOW: open the PORTS tab, open port 8765 (keep it Private), tap drivevideo.p12."
echo "Keep it with the password. Without them the app can never be updated."
read -rp "Type SAVED when you have downloaded it: " answer
kill $server 2>/dev/null || true
[[ "$answer" == SAVED ]] || { echo "Stopped. Run this command again."; exit 1; }

for name in KEYSTORE_BASE64 STORE_PASSWORD KEY_PASSWORD KEY_ALIAS; do
  gh secret set "DRIVEVIDEO_$name" -R "$repo" < "$out/DRIVEVIDEO_$name"
done
gh variable set DRIVEVIDEO_CERT_SHA256 -R "$repo" < "$out/DRIVEVIDEO_CERT_SHA256"

stored=$(gh secret list -R "$repo" --json name -q '.[].name')
for name in KEYSTORE_BASE64 STORE_PASSWORD KEY_PASSWORD KEY_ALIAS; do
  grep -qx "DRIVEVIDEO_$name" <<<"$stored" || { echo "Missing secret DRIVEVIDEO_$name"; exit 1; }
done
[[ "$(gh variable get DRIVEVIDEO_CERT_SHA256 -R "$repo")" == "$(cat "$out/DRIVEVIDEO_CERT_SHA256")" ]] \
  || { echo "Certificate fingerprint not saved"; exit 1; }
echo "Secrets and certificate fingerprint verified."

gh workflow run android.yml -R "$repo" --ref main
rm -rf "$out" "$backup"
gh auth logout -h github.com >/dev/null 2>&1 || true
echo "Release started: https://github.com/$repo/actions/workflows/android.yml"
echo "Now delete this Codespace."
