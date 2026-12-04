#!/usr/bin/env bash
# Records docs/demo.gif on a running emulator, with live NHTSA data (so it needs internet).
# Every step is a real tap or keystroke, found in the UI by its text.
#
#   ./gradlew :app:assembleDebug && ADB_SERIAL=emulator-5554 ./scripts/record_demo.sh
set -euo pipefail
cd "$(dirname "$0")/.."
ADB=(adb -s "${ADB_SERIAL:-emulator-5554}")
PKG=dev.namdev.garage
OUT=docs/demo.gif
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

# Centre of the n-th (default first) view whose attribute matches, from a UI dump.
center() {
  "${ADB[@]}" shell uiautomator dump /sdcard/ui.xml >/dev/null
  "${ADB[@]}" shell cat /sdcard/ui.xml | python3 -c '
import re, sys
xml, attr, value, nth = sys.stdin.read(), sys.argv[1], sys.argv[2], int(sys.argv[3])
hits = [n for n in re.findall(r"<node [^>]*>", xml) if f"{attr}=\"{value}\"" in n]
x1, y1, x2, y2 = map(int, re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", hits[nth]).groups())
print((x1 + x2) // 2, (y1 + y2) // 2)
' "$1" "$2" "${3:-0}"
}
tap() {
  local at
  at=$(center "$@" 2>/dev/null) || { echo "Not on screen: $*" >&2; exit 1; }
  "${ADB[@]}" shell input tap $at
}
type_text() { "${ADB[@]}" shell input text "$1"; }

"${ADB[@]}" install -r app/build/outputs/apk/debug/app-debug.apk >/dev/null
"${ADB[@]}" shell pm clear "$PKG" >/dev/null
"${ADB[@]}" shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS
"${ADB[@]}" shell settings put system show_touches 1
"${ADB[@]}" shell am start -n "$PKG/.MainActivity" >/dev/null
sleep 4

"${ADB[@]}" shell screenrecord --bit-rate 6000000 --time-limit 120 /sdcard/demo.mp4 &
REC=$!
sleep 1
tap text "Add vehicle"; sleep 1.2
tap class android.widget.EditText; type_text 1HGCM82633A004353; sleep 2.2     # one character off: check digit
"${ADB[@]}" shell input keyevent KEYCODE_DEL; type_text 2; sleep 0.8
tap text "Look up"; sleep 3                                                    # live vPIC decode
tap text "Add to garage"; sleep 3.5                                            # saves, fetches recalls
tap text "Vehicle speed control › Accelerator pedal"; sleep 1.5
"${ADB[@]}" shell input swipe 540 1900 540 1000 500; sleep 1
tap text "Mark as done"; sleep 1.5
"${ADB[@]}" shell input keyevent KEYCODE_BACK; sleep 1.8                       # garage: open recall count
tap text "Add vehicle"; sleep 1
tap text "By make and model"; sleep 1.5
tap class android.widget.EditText 0; sleep 0.8; tap text "2022"; sleep 0.8
tap class android.widget.EditText 1; type_text toyota; sleep 1.2               # a full name selects the make
"${ADB[@]}" shell input keyevent KEYCODE_ENTER; sleep 2
tap class android.widget.EditText 2; sleep 1.2; tap text "Corolla"; sleep 0.8
tap text "Add to garage"; sleep 3
"${ADB[@]}" shell input keyevent KEYCODE_BACK; sleep 1.5
tap content-desc "Settings"; sleep 1.2
tap text "Dark"; sleep 1.2
"${ADB[@]}" shell input keyevent KEYCODE_BACK; sleep 2.5
"${ADB[@]}" shell pkill -INT screenrecord || true
wait $REC || true
sleep 1
"${ADB[@]}" shell settings put system show_touches 0
"${ADB[@]}" pull /sdcard/demo.mp4 "$TMP/demo.mp4" >/dev/null

mkdir -p docs
ffmpeg -loglevel error -y -i "$TMP/demo.mp4" \
  -vf "setpts=0.8*PTS,fps=10,scale=360:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=128[p];[b][p]paletteuse=dither=bayer:bayer_scale=4" \
  "$OUT"
echo "Wrote $OUT ($(du -h "$OUT" | cut -f1))"
