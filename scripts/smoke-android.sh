#!/usr/bin/env bash
set -euo pipefail
mkdir -p screenshots
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm clear pl.packbound.arena.debug
adb logcat -c
adb shell am instrument -w -r pl.packbound.arena.debug.test/pl.packbound.arena.SmokeInstrumentation | tee screenshots/instrumentation.log
for f in 01-menu 02-starters 03-shop 04-pack 05-battle 06-result 07-round-two-resume 08-recipes 09-crafted 10-expanded 11-training 12-training-battle 13-bestiary 14-forge 15-combat-report 16-journal 17-status-guide 18-formation 19-fourth-slot 20-four-fighters 21-four-report 22-mode-selector 23-terminal-score 24-achievements 25-rankings 26-direct-trade 27-stash 28-focused-shop 29-craft-hints 30-recipe-info 31-craft-pair 32-item-info 33-forge-training 34-forge-finished 35-upgraded-item 36-upgraded-info 37-special-rival 38-daily-modifier 39-new-creatures 40-contract-unmet 41-contract-ready 42-scout-report 43-contract-result 44-active-item-info 45-active-item-combat 46-active-item-report 47-talent-choice 48-talent-chosen 49-scout-talents 50-legendary-preview 51-legendary-win 52-legendary-choice 53-legendary-in-pack 54-legendary-info 55-equipment-ownership 56-equipment-rotation 57-equipment-synergy 58-equipment-info 59-equipment-tutorial-report 60-affinity-advice 61-affinity-set 62-affinity-detail 63-advisor-shop 64-advisor-purchase; do
  adb exec-out run-as pl.packbound.arena.debug cat "files/$f.png" > "screenshots/$f.png" || true
done
grep -q 'PACKBOUND_SMOKE_PASS' screenshots/instrumentation.log
! adb logcat -d -s AndroidRuntime:E | grep -q 'FATAL EXCEPTION'






