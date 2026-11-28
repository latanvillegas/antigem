#!/usr/bin/env bash
set -euo pipefail
umask 077

repo="latanvillegas/antigem"
dir="$HOME/.local/share/staff-ai-studio/signing"
key="$dir/release.jks"
pass="$dir/release-password"

for cmd in gh keytool od tr base64; do
    command -v "$cmd" >/dev/null || { printf 'Missing command: %s\n' "$cmd" >&2; exit 1; }
done

gh auth status --hostname github.com
existing="$(gh secret list --repo "$repo" --json name --jq '.[].name')"
if printf '%s\n' "$existing" | grep -Eq '^RELEASE_KEYSTORE_(BASE64|PASSWORD)$'; then
    printf 'Signing secret already exists. Refusing to overwrite it.\n' >&2
    exit 1
fi

mkdir -p "$dir"
chmod 700 "$dir"
if [[ -e "$key" || -e "$pass" ]]; then
    printf 'Local signing material already exists at %s. Refusing to overwrite it.\n' "$dir" >&2
    exit 1
fi

export RELEASE_KEYSTORE_PASSWORD="$(od -An -N32 -tx1 /dev/urandom | tr -d ' \n')"
[[ "${#RELEASE_KEYSTORE_PASSWORD}" -eq 64 ]]
printf '%s' "$RELEASE_KEYSTORE_PASSWORD" > "$pass"
keytool -genkeypair -noprompt -storetype JKS -keystore "$key" \
    -alias antigem -keyalg RSA -keysize 3072 -sigalg SHA256withRSA \
    -validity 10000 -dname 'CN=Staff AI Studio, O=Staff AI Studio' \
    -storepass:env RELEASE_KEYSTORE_PASSWORD -keypass:env RELEASE_KEYSTORE_PASSWORD
chmod 600 "$key"
keytool -list -keystore "$key" -storepass:env RELEASE_KEYSTORE_PASSWORD -alias antigem
unset RELEASE_KEYSTORE_PASSWORD

base64 < "$key" | tr -d '\n' | gh secret set RELEASE_KEYSTORE_BASE64 --repo "$repo"
gh secret set RELEASE_KEYSTORE_PASSWORD --repo "$repo" < "$pass"

printf '\nConfigured signing secrets for %s.\n' "$repo"
printf 'Keep an encrypted backup of both files in %s; never commit or share them.\n' "$dir"
gh secret list --repo "$repo"
