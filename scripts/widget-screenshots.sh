#!/usr/bin/env bash
# Renders the widget with WidgetScreenshotTest in dark and light mode and copies the
# PNGs to ./screenshots. Installs the APKs itself, because Gradle's connected tests
# uninstall the app, and its files with it, when they finish.
set -euo pipefail
pkg=com.jarzeckil.widgets
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
mkdir -p screenshots
for mode in dark light; do
  if [ "$mode" = dark ]; then adb shell cmd uimode night yes; else adb shell cmd uimode night no; fi
  sleep 3
  result=$(adb shell am instrument -w -e class $pkg.WidgetScreenshotTest $pkg.test/androidx.test.runner.AndroidJUnitRunner)
  echo "$result"
  echo "$result" | grep -q 'OK (1 test)'
  for f in $(adb shell run-as $pkg ls files/screenshots | tr -d '\r'); do
    adb exec-out run-as $pkg cat "files/screenshots/$f" > "screenshots/$mode-$f"
  done
done
ls -la screenshots
