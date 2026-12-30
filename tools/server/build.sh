#!/usr/bin/env bash
# Builds anfitrion.jar, the program that starts the servers. Needs a JDK (21 or newer).
set -euo pipefail
cd "$(dirname "$0")"
rm -rf build && mkdir -p build/classes
javac --release 21 -encoding UTF-8 -Xlint:all -d build/classes src/anfitrion/*.java
printf 'Main-Class: anfitrion.Host\n' > build/manifest
jar --create --file build/anfitrion.jar --manifest build/manifest -C build/classes .
echo "$PWD/build/anfitrion.jar"
