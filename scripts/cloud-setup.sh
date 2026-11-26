#!/usr/bin/env bash
# Prepara l'ambiente cloud per compilare MyRoutines: Android SDK e mirror Maven.
# Idempotente. Uso: scripts/cloud-setup.sh [--warm]
#   --warm  scarica anche Gradle e le dipendenze (serve la repo clonata)
# Host usati: dl.google.com, maven-central.storage-download.googleapis.com, services.gradle.org.
set -euo pipefail

SDK="${ANDROID_HOME:-/opt/android-sdk}"
COMPILE_SDK="${COMPILE_SDK:-37}"
MIRROR="https://maven-central.storage-download.googleapis.com/maven2/"
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." 2>/dev/null && pwd || true)"

log() { printf '[cloud-setup] %s\n' "$*"; }

install_cmdline_tools() {
  [ -x "$SDK/cmdline-tools/latest/bin/sdkmanager" ] && return
  log "scarico cmdline-tools"
  local build tmp
  build=$(curl -fsS https://dl.google.com/android/repository/repository2-3.xml \
    | grep -o 'commandlinetools-linux-[0-9]*_latest.zip' | grep -o '[0-9]\+' | sort -n | tail -1)
  tmp=$(mktemp -d)
  curl -fsS -o "$tmp/cmdline.zip" "https://dl.google.com/android/repository/commandlinetools-linux-${build}_latest.zip"
  unzip -q "$tmp/cmdline.zip" -d "$tmp"
  mkdir -p "$SDK/cmdline-tools"
  rm -rf "$SDK/cmdline-tools/latest"
  mv "$tmp/cmdline-tools" "$SDK/cmdline-tools/latest"
  rm -rf "$tmp"
}

install_sdk_packages() {
  local sm="$SDK/cmdline-tools/latest/bin/sdkmanager"
  log "accetto le licenze e installo platform-tools e android-$COMPILE_SDK"
  yes | "$sm" --sdk_root="$SDK" --licenses >/dev/null 2>&1 || true
  "$sm" --sdk_root="$SDK" "platform-tools" >/dev/null
  # Le versioni recenti si chiamano android-37.0, le vecchie android-37.
  "$sm" --sdk_root="$SDK" "platforms;android-$COMPILE_SDK.0" >/dev/null 2>&1 \
    || "$sm" --sdk_root="$SDK" "platforms;android-$COMPILE_SDK" >/dev/null
  # I build-tools li scarica AGP alla prima build, nella versione che gli serve.
}

persist_env() {
  log "salvo ANDROID_HOME"
  local line="export ANDROID_HOME=$SDK ANDROID_SDK_ROOT=$SDK"
  grep -qsF "$line" "$HOME/.bashrc" || echo "$line" >> "$HOME/.bashrc"
  if [ -w /etc/profile.d ]; then echo "$line" > /etc/profile.d/android-sdk.sh; fi
  if [ -w /etc/environment ] && ! grep -qs '^ANDROID_HOME=' /etc/environment; then
    printf 'ANDROID_HOME=%s\nANDROID_SDK_ROOT=%s\n' "$SDK" "$SDK" >> /etc/environment
  fi
  if [ -n "$REPO_ROOT" ] && [ -f "$REPO_ROOT/settings.gradle.kts" ]; then
    echo "sdk.dir=$SDK" > "$REPO_ROOT/local.properties"   # ignorato da git
  fi
}

# Maven Central risponde spesso 429 dai container: lo reindirizzo al mirror Google.
install_gradle_mirror() {
  log "configuro il mirror Maven per Gradle"
  mkdir -p "$HOME/.gradle/init.d"
  cat > "$HOME/.gradle/init.d/maven-mirror.init.gradle.kts" <<KTS
import java.net.URI

val central = setOf("https://repo.maven.apache.org/maven2", "https://repo1.maven.org/maven2")

fun RepositoryHandler.redirectCentral() = withType<MavenArtifactRepository>().configureEach {
    if (url.toString().trimEnd('/') in central) url = URI("$MIRROR")
}

beforeSettings {
    pluginManagement.repositories.redirectCentral()
    dependencyResolutionManagement.repositories.redirectCentral()
}
KTS
}

warm_gradle() {
  [ -f "$REPO_ROOT/gradlew" ] || { log "repo non trovata, salto il warm-up"; return; }
  log "warm-up Gradle (wrapper e dipendenze)"
  (cd "$REPO_ROOT" && ANDROID_HOME="$SDK" ./gradlew --max-workers=2 --console=plain :apps:android:assembleDebug)
}

install_cmdline_tools
install_sdk_packages
persist_env
install_gradle_mirror
[ "${1:-}" = "--warm" ] && warm_gradle
log "fatto. ANDROID_HOME=$SDK"
