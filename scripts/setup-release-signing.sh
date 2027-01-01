#!/usr/bin/env bash
set -euo pipefail

# Interactive local setup for Wird Android Release Keystore.
# Run this script ONLY on your private computer (NEVER inside a shared cloud repo).

KEY_DIR="${HOME}/.android-keys/wird"
KEYSTORE_PATH="${KEY_DIR}/wird-release.jks"
KEY_ALIAS="wird-release"
BACKUP_PATH="${KEY_DIR}/wird-release-backup.jks"
PROPS_FILE="keystore.properties"

if ! command -v keytool >/dev/null 2>&1; then
  echo "Error: keytool not found. Install JDK 17+ or Android Studio first."
  exit 1
fi

mkdir -p "${KEY_DIR}"
chmod 700 "${KEY_DIR}"

if [[ -f "${KEYSTORE_PATH}" ]]; then
  echo "Keystore already exists at: ${KEYSTORE_PATH}"
  echo "Aborting so your existing release key is never overwritten."
  exit 1
fi

echo "=== Wird Release Keystore Generator ==="
echo "Keystore will be stored safely outside the repo at:"
echo "  ${KEYSTORE_PATH}"
echo

read -r -s -p "Enter a strong store password (min 12 chars): " STORE_PASS
echo
read -r -s -p "Confirm store password: " STORE_PASS_CONFIRM
echo
if [[ "${STORE_PASS}" != "${STORE_PASS_CONFIRM}" || ${#STORE_PASS} -lt 12 ]]; then
  echo "Error: Passwords do not match or are shorter than 12 characters."
  exit 1
fi

read -r -s -p "Enter key password (press Enter to reuse store password): " KEY_PASS
echo
if [[ -z "${KEY_PASS}" ]]; then
  KEY_PASS="${STORE_PASS}"
fi

keytool -genkeypair -v \
  -storetype PKCS12 \
  -keystore "${KEYSTORE_PATH}" \
  -alias "${KEY_ALIAS}" \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -storepass "${STORE_PASS}" \
  -keypass "${KEY_PASS}" \
  -dname "CN=Wird, O=Dhiakaddai01, C=DZ"

chmod 600 "${KEYSTORE_PATH}"
cp "${KEYSTORE_PATH}" "${BACKUP_PATH}"
chmod 600 "${BACKUP_PATH}"

if [[ -f "app/build.gradle.kts" ]]; then
  cat > "${PROPS_FILE}" <<EOF
storeFile=${KEYSTORE_PATH}
storePassword=${STORE_PASS}
keyAlias=${KEY_ALIAS}
keyPassword=${KEY_PASS}
EOF
  chmod 600 "${PROPS_FILE}"
  echo "Created git-ignored ${PROPS_FILE}"
fi

echo
echo "=== Fingerprint (save this in your password manager!) ==="
keytool -list -v -keystore "${KEYSTORE_PATH}" -alias "${KEY_ALIAS}" -storepass "${STORE_PASS}" | grep -E "SHA1:|SHA256:"

echo
echo "Done! Next steps:"
echo "  1. Copy ${BACKUP_PATH} to an encrypted USB drive or password manager vault."
echo "  2. Save both passwords securely (losing the keystore prevents future app updates)."
echo "  3. Confirm 'git status' does NOT list *.jks or ${PROPS_FILE}."
