#!/usr/bin/env bash
# Installs the test APK on a running emulator, walks Home -> lesson card -> plays a clip,
# and saves screenshots + evidence that images and audio are really there.
# Usage: emulator_check.sh <apk> <out_dir>
set -uo pipefail
APK="$1"; OUT="$2"; PKG=vn.camviet.app
mkdir -p "$OUT"
log() { echo "== $*"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; log "screenshot $1"; }
dump() { adb shell rm -f /sdcard/ui.xml; timeout 25 adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml > "$OUT/ui.xml" 2>/dev/null || echo "<hierarchy/>" > "$OUT/ui.xml"; }
# Tap the centre of the first node whose text or content-desc contains $1.
tap_text() {
  dump
  local b
  b=$(python3 - "$1" "$OUT/ui.xml" <<'PY'
import re, sys, xml.etree.ElementTree as ET
needle, path = sys.argv[1], sys.argv[2]
for n in ET.parse(path).iter('node'):
    if needle in (n.get('text') or '') or needle in (n.get('content-desc') or ''):
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', n.get('bounds')))
        print((x1 + x2) // 2, (y1 + y2) // 2); break
PY
)
  if [ -z "$b" ]; then log "not found: $1"; return 1; fi
  log "tap '$1' at $b"; adb shell input tap $b; sleep "${2:-3}"
}

# Emulator system apps sometimes raise "isn't responding" dialogs on slow CI machines: dismiss them.
dismiss_anr() {
  for _ in 1 2 3; do
    dump
    grep -q "isn't responding" "$OUT/ui.xml" || return 0
    log "dismissing system ANR dialog"; tap_text "Wait" 2 || adb shell input keyevent KEYCODE_BACK
  done
}

sleep 30  # let the freshly booted system settle
adb install -r "$APK" || exit 1
log "APK assets"; unzip -l "$APK" | awk '{print $4}' | grep '^assets/' | cut -d/ -f1-2 | sort | uniq -c | tee "$OUT/apk_assets.txt"
adb logcat -c
# Stream logcat to the host so a crash or a dying emulator still leaves a trace.
adb logcat -v time > "$OUT/live_logcat.txt" 2>&1 &
timeout 60 adb shell am start -W -n $PKG/.MainActivity
sleep 12
dismiss_anr
shot 01_home
adb shell input swipe 540 1600 540 700 400; sleep 2
shot 02_home_scrolled
adb shell input swipe 540 1600 540 400 400; sleep 2
shot 03_home_culture
adb shell am force-stop $PKG; timeout 60 adb shell am start -W -n $PKG/.MainActivity; sleep 8
dismiss_anr
tap_text "Học tiếp" 5 || tap_text "Xin chào" 5
shot 04_lesson_intro
# Next until the first vocabulary card (it has the "Nghe phát âm" speaker button).
for i in 1 2 3 4 5 6; do
  dismiss_anr
  grep -q 'Nghe phát âm' "$OUT/ui.xml" && break
  tap_text "· Tiếp" 3 || break
done
shot 05_vocab_card
log "text on the card screen"; grep -o 'text="[^"]*"\|content-desc="[^"]*"' "$OUT/ui.xml" | grep -v '=""' | head -40 | tee "$OUT/card_nodes.txt"
log "play audio"
dismiss_anr
tap_text "Nghe phát âm" 0
sleep 0.5
adb shell dumpsys audio > "$OUT/audio_during.txt"
grep -i -A12 "players:" "$OUT/audio_during.txt" | head -30
grep -i "state:started\|state:3" "$OUT/audio_during.txt" | head -5 && log "AUDIO PLAYING: yes" || log "AUDIO PLAYING: not seen in dumpsys audio"
shot 06_audio_playing
APP_PID=$(adb shell pidof $PKG | tr -d '\r')
adb logcat -d --pid="$APP_PID" > "$OUT/app_logcat.txt" 2>/dev/null
log "player log"; adb logcat -d | grep -i -E "ExoPlayer|PlaybackException|AudioTrack|AudioSink|MediaCodec|CCodec|opus|Media3|bad_assets" | grep -v -i "AppsFilter" | tail -40 | tee "$OUT/player_log.txt"
log "integrity bad files"; adb shell run-as vn.camviet.app cat files/integrity/bad_assets.txt 2>&1 | head -10 | tee "$OUT/bad_assets.txt"
sleep 2
tap_text "· Tiếp" 3; shot 07_next_card
log "app log (errors, ExoPlayer)"
adb logcat -d | grep -i -E "camviet|ExoPlayer|AndroidRuntime|FATAL|opus|MediaCodec" | tail -80 | tee "$OUT/logcat.txt"
if adb logcat -d | grep -q "FATAL EXCEPTION"; then log "CRASH"; exit 2; fi
log "done"
