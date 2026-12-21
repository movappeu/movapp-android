SHELL := /bin/bash
.SHELLFLAGS := -eo pipefail -c
ANDROID_HOME ?= $(HOME)/Android/Sdk
export ANDROID_HOME

# Set SERIAL explicitly to use an existing SDK emulator without the local launcher.
ifdef SERIAL
ADB := "$(ANDROID_HOME)/platform-tools/adb" -s "$(SERIAL)"
else
ADB := movapp-emulator adb
endif

.PHONY: help emulator-status emulator-start emulator-stop release-apks release-smoke

help:
	@echo "emulator-status   Check the dedicated emulator"
	@echo "emulator-start    Start or reuse Android 15 and wait for boot"
	@echo "emulator-stop     Stop the local launcher service"
	@echo "release-apks      Build the release and UI Automator APKs"
	@echo "release-smoke     Install both APKs and test (clears Movapp data)"

emulator-status:
ifdef SERIAL
	$(ADB) get-state
else
	movapp-emulator status
endif

emulator-start:
ifndef SERIAL
	movapp-emulator start
endif
	@echo "Waiting for Android 15 to finish booting..."
	@timeout 1200 $(ADB) wait-for-device shell 'until [ "$$(getprop sys.boot_completed)" = 1 ]; do sleep 3; done; \
		test "$$(getprop ro.kernel.qemu)" = 1 && test "$$(getprop ro.build.version.sdk)" = 35' \
		|| { echo "Expected a booted API 35 emulator. Check make emulator-status." >&2; exit 1; }

emulator-stop:
ifdef SERIAL
	@echo "Stop the external emulator with its own launcher." >&2
	@exit 1
else
	movapp-emulator stop
endif

release-apks:
	./gradlew -PtestReleaseApk :app:assembleRelease :releaseSmoke:assembleRelease

release-smoke: release-apks emulator-start
	$(ADB) shell input keyevent 82
	$(ADB) install -r app/build/outputs/apk/release/app-release.apk
	$(ADB) install -r -t releaseSmoke/build/outputs/apk/release/releaseSmoke-release.apk
	mkdir -p app/build/release-smoke
	$(ADB) shell am instrument -w cz.movapp.smoke/androidx.test.runner.AndroidJUnitRunner | tee app/build/release-smoke/results.txt
	grep -q '^OK (3 tests)' app/build/release-smoke/results.txt
