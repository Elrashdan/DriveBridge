#!/usr/bin/env sh
# Small bootstrap wrapper. The standard Gradle wrapper JAR is omitted from this hand-built source package;
# this script downloads the pinned distribution on first run, or uses an installed Gradle if available.
set -eu
GRADLE_VERSION="9.6.0"
BASE_DIR="${GRADLE_USER_HOME:-${HOME}/.gradle}/drivebridge-wrapper"
DIST_DIR="$BASE_DIR/gradle-$GRADLE_VERSION"
if [ -x "$DIST_DIR/bin/gradle" ]; then
  exec "$DIST_DIR/bin/gradle" "$@"
fi
if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
fi
mkdir -p "$BASE_DIR"
ZIP="$BASE_DIR/gradle-$GRADLE_VERSION-bin.zip"
if [ ! -f "$ZIP" ]; then
  URL="https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fL "$URL" -o "$ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget -O "$ZIP" "$URL"
  else
    echo "Install Gradle $GRADLE_VERSION or curl/wget to bootstrap Gradle." >&2
    exit 1
  fi
fi
unzip -q -o "$ZIP" -d "$BASE_DIR"
exec "$DIST_DIR/bin/gradle" "$@"
