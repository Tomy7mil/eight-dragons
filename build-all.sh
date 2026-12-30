#!/usr/bin/env bash
# Builds every mod of this repository in dependency order. Needs JDK 25.
set -euo pipefail
cd "$(dirname "$0")"
for p in uranus jupiter iceandfire spartanweaponry spartanfire elements grimoires skills motion relics olympus arsenal dungeons packs heroes realms legends beasts deep aether thevoid; do
  echo "== $p"
  (cd "$p" && ./gradlew --no-daemon build "$@")
done
echo "Jars: <project>/build/libs"
