#!/usr/bin/env bash
set -euo pipefail
mkdir -p gameplay screenshots
command -v ffmpeg >/dev/null || { sudo apt-get update -qq; sudo apt-get install -y ffmpeg; }
adb shell pm clear pl.packbound.arena.debug
adb shell am start -n pl.packbound.arena.debug/pl.packbound.arena.MainActivity
adb shell settings put system show_touches 1
sleep 1
adb shell rm -f /sdcard/packbound-demo.mp4
adb shell screenrecord --size 1280x720 --bit-rate 3000000 --time-limit 45 /sdcard/packbound-demo.mp4 >gameplay/record.log 2>&1 &
rec=$!
cleanup(){ adb shell pkill -INT screenrecord >/dev/null 2>&1 || true; adb shell settings put system show_touches 0 >/dev/null 2>&1 || true; }
trap cleanup EXIT
sleep 1
adb shell am instrument -w -r -e gameplay true pl.packbound.arena.debug.test/pl.packbound.arena.SmokeInstrumentation | tee gameplay/instrumentation.log
grep -q 'PACKBOUND_GAMEPLAY_PASS' gameplay/instrumentation.log
adb shell pkill -INT screenrecord || true
wait "$rec" || true
sleep 1
adb pull /sdcard/packbound-demo.mp4 gameplay/raw.mp4
ffmpeg -hide_banner -loglevel error -y -ss 0.5 -i gameplay/raw.mp4 -vf "scale=1280:-2" -c:v libx264 -preset fast -crf 24 -pix_fmt yuv420p -movflags +faststart -an gameplay/PackboundGameplay.mp4
ffprobe -v error -show_entries format=duration,size:stream=width,height,codec_name -of json gameplay/PackboundGameplay.mp4 | tee gameplay/video-info.json
python - <<'PY'
import json
j=json.load(open("gameplay/video-info.json")); d=float(j["format"]["duration"]); s=j["streams"][0]
assert 15<=d<=50 and s["width"]>s["height"] and s["codec_name"]=="h264",j
print("PACKBOUND_VIDEO_VERIFIED", d, "seconds")
PY
for t in 4 10 17 24; do ffmpeg -hide_banner -loglevel error -y -ss "$t" -i gameplay/PackboundGameplay.mp4 -frames:v 1 "screenshots/gameplay-${t}s.jpg" || true; done
rm -f gameplay/raw.mp4
