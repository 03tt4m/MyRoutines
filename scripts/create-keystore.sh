#!/usr/bin/env bash
# Crea la chiave di firma dell'APK (una volta sola) e stampa i valori da mettere nei secret di GitHub.
# Conserva il file .jks e la password in un posto sicuro: senza la stessa chiave gli aggiornamenti non si installano.
# Uso: scripts/create-keystore.sh [file.jks]
set -euo pipefail
file="${1:-myroutines-release.jks}"
[ -e "$file" ] && { echo "$file esiste già" >&2; exit 1; }
read -rsp "Password della chiave (min 8 caratteri): " pw; echo
keytool -genkeypair -v -keystore "$file" -alias myroutines -keyalg RSA -keysize 4096 -validity 36500 \
  -storepass "$pw" -keypass "$pw" -dname "CN=MyRoutines, O=Matteo Pinna"
echo
echo "Secret da creare in GitHub, Settings, Secrets and variables, Actions:"
echo "  ANDROID_KEYSTORE_BASE64   = $(base64 -w0 "$file" | cut -c1-24)... (contenuto: base64 -w0 $file)"
echo "  ANDROID_KEYSTORE_PASSWORD = la password scelta"
echo "  ANDROID_KEY_ALIAS         = myroutines"
echo "  ANDROID_KEY_PASSWORD      = la stessa password"
