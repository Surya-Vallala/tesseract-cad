#!/bin/bash
# Installs the debuggable test APK on the emulator and drives the app through Chrome DevTools (ci/cdp-test.mjs).
set -x
mkdir -p out
adb install -r out/test.apk > out/install.txt 2>&1
adb logcat -c
# The launcher icon in the app list, and Android's own launch screen (shows the app icon), as pictures
SIZE=$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1); W=${SIZE%x*}; H=${SIZE#*x}
adb shell input keyevent KEYCODE_HOME; sleep 3
adb shell input swipe $((W/2)) $((H*85/100)) $((W/2)) $((H*20/100)) 400; sleep 3
adb exec-out screencap -p > out/shot-launcher.png
adb shell input keyevent KEYCODE_HOME; sleep 2
adb shell am start -n co.tesseractstudio.cad/.MainActivity; sleep 0.35
adb exec-out screencap -p > out/shot-launch-screen.png
sleep 4; adb shell am force-stop co.tesseractstudio.cad; sleep 1
adb shell am start -W -n co.tesseractstudio.cad/.MainActivity
sleep 12
PID=$(adb shell pidof co.tesseractstudio.cad | tr -d '\r')
echo "pid=$PID" > out/emu.txt
adb shell cat /proc/net/unix | grep -o 'webview_devtools_remote_[0-9]*' >> out/emu.txt || true
SOCK=$(adb shell cat /proc/net/unix | grep -o 'webview_devtools_remote_[0-9]*' | head -1 | tr -d '\r')
adb forward tcp:9222 localabstract:${SOCK:-webview_devtools_remote_$PID}
timeout 600 node ci/cdp-test.mjs > out/cdp-test.log 2> out/cdp-test.err || echo "cdp test failed" >> out/emu.txt
adb exec-out screencap -p > out/shot-last.png
adb logcat -d -v brief TesseractCAD:V chromium:V cr_*:V AndroidRuntime:E ActivityManager:I '*:S' > out/logcat.txt
true
