#!/usr/bin/env bash
set -euo pipefail
umask 077

KEYSTORE_FILE="${KEYSTORE_PATH:-my-upload-key.jks}"
KEY_ALIAS="${KEY_ALIAS:-upload}"
DNAME="${KEYSTORE_DNAME:-CN=Vishal AI Agent, O=Vishal, L=Ahmedabad, ST=Gujarat, C=IN}"

if ! command -v keytool >/dev/null 2>&1; then
  echo "Error: 'keytool' not found. Install Java JDK 11+." >&2
  exit 1
fi

if [[ -e "$KEYSTORE_FILE" ]]; then
  echo "Error: '$KEYSTORE_FILE' already exists. Remove or move it first." >&2
  exit 1
fi

if [[ -z "${STORE_PASSWORD:-}" || -z "${KEY_PASSWORD:-}" ]]; then
  echo "Error: STORE_PASSWORD and KEY_PASSWORD environment variables must be set." >&2
  exit 1
fi

if (( ${#STORE_PASSWORD} < 6 || ${#KEY_PASSWORD} < 6 )); then
  echo "Error: STORE_PASSWORD and KEY_PASSWORD must each be at least 6 characters." >&2
  exit 1
fi

export STORE_PASSWORD KEY_PASSWORD

keytool -genkeypair -v \
  -storetype JKS \
  -keystore "$KEYSTORE_FILE" \
  -alias "$KEY_ALIAS" \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -dname "$DNAME" \
  -storepass:env STORE_PASSWORD \
  -keypass:env KEY_PASSWORD

chmod 600 "$KEYSTORE_FILE"

echo "Verifying keystore..."
keytool -list -v \
  -keystore "$KEYSTORE_FILE" \
  -alias "$KEY_ALIAS" \
  -storepass:env STORE_PASSWORD | grep -E "Alias name:|Entry type:|Owner:|Valid from:|SHA1:|SHA256:"

echo "Keystore generated and verified at: $KEYSTORE_FILE"
