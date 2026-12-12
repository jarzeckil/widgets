#!/usr/bin/env bash
# Builds app/src/test/resources/dex/fixture.dex, a real DEX file for DexScannerTest.
# Needs a JDK and Android build-tools (d8). CI runs this before the unit tests.
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Set ANDROID_SDK_ROOT}}
d8=$(find "$sdk/build-tools" -name d8 -type f | sort -V | tail -n 1)
test -x "$d8"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
javac --release 11 -d "$work/classes" "$root"/scripts/dex-fixture/*.java
"$d8" --min-api 31 --output "$work" $(find "$work/classes" -name '*.class')
mkdir -p "$root/app/src/test/resources/dex"
cp "$work/classes.dex" "$root/app/src/test/resources/dex/fixture.dex"
echo "Wrote app/src/test/resources/dex/fixture.dex"
