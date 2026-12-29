#!/usr/bin/env bash
# Called only by the approved Play job on a fresh runner.
set -euo pipefail
umask 077
for name in PRIVACY_POLICY_URL PLAY_RECIPIENT_CERT RELEASE_KEYSTORE_BASE64 KEYSTORE_PASSWORD KEY_ALIAS KEY_PASSWORD GOOGLE_CALENDAR_ID GOOGLE_CALENDAR_API_KEY PCLOUD_FOLDER_ENDPOINT PCLOUD_DOWNLOAD_ENDPOINT; do
  [[ -n "${!name:-}" ]] || { echo "Missing Play configuration: $name" >&2; exit 1; }
done
[[ "$GITHUB_RUN_ATTEMPT" == 1 ]] || { echo "Start a new workflow to allocate a fresh versionCode"; exit 1; }
python3 - <<'PY'
import os
from urllib.parse import urlsplit
url = urlsplit(os.environ["PRIVACY_POLICY_URL"])
if url.scheme != "https" or not url.hostname or url.username is not None:
    raise SystemExit("Invalid PROD_PRIVACY_POLICY_URL")
PY
tag=$(git describe --tags --match 'v[0-9]*' --exclude '*-*' --abbrev=0)
[[ "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "Invalid production tag"; exit 1; }
tool="$RUNNER_TEMP/bundletool.jar"
curl -fsSL --retry 3 https://github.com/google/bundletool/releases/download/1.18.3/bundletool-all-1.18.3.jar -o "$tool"
echo "a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29  $tool" | sha256sum -c -
cert="$RUNNER_TEMP/recipient.pem"
printf '%s\n' "$PLAY_RECIPIENT_CERT" > "$cert"
openssl x509 -in "$cert" -checkend 0 -noout
[[ ! -e release.keystore && ! -e .env ]] || { echo "Play build requires a clean runner"; exit 1; }
trap 'unlink release.keystore; unlink .env' EXIT
printf '%s' "$RELEASE_KEYSTORE_BASE64" | base64 --decode > release.keystore
unset RELEASE_KEYSTORE_BASE64
for name in PRIVACY_POLICY_URL GOOGLE_CALENDAR_ID GOOGLE_CALENDAR_API_KEY PCLOUD_FOLDER_ENDPOINT PCLOUD_DOWNLOAD_ENDPOINT; do
  printf '%s=%s\n' "$name" "${!name}" >> .env
done
./gradlew :composeApp:bundleProdRelease -PplayVersionCode="$GITHUB_RUN_NUMBER" --no-daemon --no-configuration-cache
python3 scripts/verify-play-bundle.py "$tool" "${tag#v}"
openssl cms -encrypt -binary -aes-256-gcm -outform DER \
  -in composeApp/build/outputs/bundle/prodRelease/*.aab \
  -out "$RUNNER_TEMP/play.aab.cms" "$cert"
