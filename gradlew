#!/usr/bin/env sh
set -eu
VERSION=8.10.2
BASE="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
HOME_DIR="$BASE/.gradle-dist/gradle-$VERSION"
if [ ! -x "$HOME_DIR/bin/gradle" ]; then
  mkdir -p "$BASE/.gradle-dist"
  ZIP="$BASE/.gradle-dist/gradle-$VERSION-bin.zip"
  URL="https://services.gradle.org/distributions/gradle-$VERSION-bin.zip"
  echo "Downloading Gradle $VERSION..." >&2
  if command -v curl >/dev/null 2>&1; then curl -fL "$URL" -o "$ZIP";
  elif command -v wget >/dev/null 2>&1; then wget -O "$ZIP" "$URL";
  else echo "Install curl or wget, or use the GitHub Actions build." >&2; exit 1; fi
  unzip -q -o "$ZIP" -d "$BASE/.gradle-dist"
fi
exec "$HOME_DIR/bin/gradle" "$@"
