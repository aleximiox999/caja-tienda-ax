#!/usr/bin/env bash
set -euo pipefail
cd android-pendientes
gradle :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
APP=com.amphx.pendientes.panel.v23
adb shell appwidget grantbind --package "$APP" --user 0
# Disposable emulator: never contact the production backend with synthetic test data.
adb shell svc wifi disable
adb shell svc data disable
adb shell am instrument -w -r -e class com.amphx.pendientes.WidgetNavigationTest "$APP.test/androidx.test.runner.AndroidJUnitRunner" | tee widget-test-result.txt
if ! grep -q 'OK (1 test)' widget-test-result.txt; then
  adb logcat -d -t 1200 | grep -E 'AMPHX_WIDGET_TEST|RemoteViews|AppWidget|AndroidRuntime|ActivityTaskManager|Failed to' || true
  exit 1
fi
