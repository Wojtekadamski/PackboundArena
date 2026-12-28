#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -encoding UTF-8 -source 17 -target 17 -d "$out" $(find core/src/main/java -name '*.java') tests/CoreTest.java tests/CraftingTest.java tests/CreatureTest.java tests/TacticalTest.java tests/ClassTest.java tests/ModeTest.java tests/TradeTest.java tests/CraftGuideTest.java tests/UpgradeTest.java tests/RivalTest.java tests/ContractTest.java tests/ActiveItemTest.java tests/TalentTest.java tests/LegendaryTest.java tests/UpdateTransferTest.java tests/EquipmentTutorialTest.java tests/AffinityTest.java
java -cp "$out" pl.packbound.arena.CoreTest
java -cp "$out" pl.packbound.arena.CraftingTest

java -cp "$out" pl.packbound.arena.CreatureTest


java -cp "$out" pl.packbound.arena.TacticalTest
java -cp "$out" pl.packbound.arena.ClassTest
java -cp "$out" pl.packbound.arena.ModeTest

java -cp "$out" pl.packbound.arena.TradeTest

java -cp "$out" pl.packbound.arena.CraftGuideTest
java -cp "$out" pl.packbound.arena.UpgradeTest

java -cp "$out" pl.packbound.arena.RivalTest
java -cp "$out" pl.packbound.arena.ContractTest
java -cp "$out" pl.packbound.arena.ActiveItemTest
java -cp "$out" pl.packbound.arena.TalentTest
java -cp "$out" pl.packbound.arena.LegendaryTest
java -cp "$out" pl.packbound.arena.UpdateTransferTest
java -cp "$out" pl.packbound.arena.EquipmentTutorialTest
java -cp "$out" pl.packbound.arena.AffinityTest
