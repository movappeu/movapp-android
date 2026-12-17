#!/usr/bin/env bash
# Run on a dedicated Android 8+ test device. Set ANDROID_SERIAL when several are connected.
set -euo pipefail
cd "$(dirname "$0")/.."
adb get-state
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

package=cz.movapp.app.debug
output=$(mktemp -d app/build/screenshots-XXXXXX)
echo "Saving screenshots and test results in $output"
adb shell run-as "$package" rm -rf cache/page-screenshots
adb shell am instrument -w \
    -e class cz.movapp.app.PageScreenshotTest,cz.movapp.app.AboutShadowTest \
    "$package.test/androidx.test.runner.AndroidJUnitRunner" | tee "$output/results.txt"

# Keep partial captures available for diagnosis if one of the journeys failed.
adb exec-out run-as "$package" tar -C cache/page-screenshots -cf - . |
    tar -xf - -C "$output"
grep -q '^OK (' "$output/results.txt"
count=$(find "$output" -name '*.png' | wc -l)
echo "Captured $count pages in $output"
test "$count" -eq 22
