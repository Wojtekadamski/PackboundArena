#!/usr/bin/env bash
set -euo pipefail
mkdir -p gameplay screenshots
command -v ffmpeg >/dev/null || { sudo apt-get update -qq; sudo apt-get install -y ffmpeg; }
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm clear pl.packbound.arena.debug
# Emulator-only acknowledgement of the OS full-screen guidance.
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell settings put system show_touches 1
adb shell rm -f /sdcard/packbound-demo.mp4
cleanup(){ adb shell pkill -INT screenrecord >/dev/null 2>&1 || true; adb shell settings put system show_touches 0 >/dev/null 2>&1 || true; }
trap cleanup EXIT
adb shell am instrument -w -r -e gameplay true pl.packbound.arena.debug.test/pl.packbound.arena.SmokeInstrumentation >gameplay/instrumentation.log 2>&1 &
inst=$!
for i in $(seq 1 50); do
  if adb shell run-as pl.packbound.arena.debug test -f files/gameplay-ready; then break; fi
  if ! kill -0 "$inst" 2>/dev/null; then cat gameplay/instrumentation.log; exit 1; fi
  sleep 0.3
done
adb shell run-as pl.packbound.arena.debug test -f files/gameplay-ready
# Android orientation and the game menu are now settled.
adb shell screenrecord --size 1280x720 --bit-rate 3000000 --time-limit 45 /sdcard/packbound-demo.mp4 >gameplay/record.log 2>&1 &
rec=$!
sleep 0.6
adb shell run-as pl.packbound.arena.debug touch files/gameplay-recording
wait "$inst" || { cat gameplay/instrumentation.log; exit 1; }
cat gameplay/instrumentation.log
grep -q 'PACKBOUND_GAMEPLAY_PASS' gameplay/instrumentation.log
adb shell pkill -INT screenrecord || true
wait "$rec" || true
sleep 1
adb pull /sdcard/packbound-demo.mp4 gameplay/raw.mp4
ffmpeg -hide_banner -loglevel error -y -i gameplay/raw.mp4 -vf "scale=1280:-2" -c:v libx264 -preset fast -crf 24 -pix_fmt yuv420p -movflags +faststart -an gameplay/PackboundGameplay.mp4
ffprobe -v error -show_entries format=duration,size:stream=width,height,codec_name -of json gameplay/PackboundGameplay.mp4 | tee gameplay/video-info.json
ffmpeg -hide_banner -loglevel error -y -i gameplay/PackboundGameplay.mp4 -vf "fps=1/3,scale=160:90" -f rawvideo -pix_fmt rgb24 gameplay/check.rgb
python - <<'PY'
import json
j=json.load(open("gameplay/video-info.json")); d=float(j["format"]["duration"]); s=j["streams"][0]
assert 15<=d<=50 and s["width"]>s["height"] and s["codec_name"]=="h264",j
# Detect the broad, uniform dark indigo Android immersive-mode guidance overlay
# which previously covered the middle of every frame. Game panels have other colors.
raw=open("gameplay/check.rgb","rb").read(); stride=160*90*3
assert len(raw)>=stride*4
for frame in range(len(raw)//stride):
    base=frame*stride; n=0
    for y in range(10,55):
        for x in range(47,113):
            pos=base+(y*160+x)*3;r,g,b=raw[pos:pos+3]
            if 48<=r<=85 and 65<=g<=112 and 125<=b<=185 and b-g>=35: n+=1
    assert n < 1800, f"Android immersive overlay suspected at {frame*3}s ({n} pixels)"
print("PACKBOUND_VIDEO_VERIFIED", d, "seconds")
print("PACKBOUND_NO_FULLSCREEN_OVERLAY")
PY
for t in 1 4 10 17 24 30; do ffmpeg -hide_banner -loglevel error -y -ss "$t" -i gameplay/PackboundGameplay.mp4 -frames:v 1 "screenshots/gameplay-${t}s.jpg" || true; done
rm -f gameplay/raw.mp4 gameplay/check.rgb
