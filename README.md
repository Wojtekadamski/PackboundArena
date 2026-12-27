# Packbound Arena
Oryginalny, graficzny autobattler tactical roguelike na Androida. Gracz wybiera stworzenie, buduje trzyosobową drużynę, kupuje i obraca przedmioty na siatce plecaka, wykorzystuje synergie, a następnie ogląda automatyczne starcia z AI. Inspiracją są mechaniki autobattlerów i gier przestrzennego ekwipunku, nie ich grafiki ani gotowy kod.

## Grywalna alpha 0.2.0
- 12 ilustrowanych stworzeń i 12 odmiennych zdolności. Trzy pozycje drużyny, rekrutacja, sprzedaż, zamiana miejsc i awanse przez łączenie kopii.
- 32 przedmioty o różnych kształtach i trzech poziomach, w tym 10 unikalnych receptur craftingu. Plecak rozbudowywany z 6×5 do 6×7 z obrotem i przeciąganiem, kolizjami oraz sąsiednimi synergiami (runy–broń, zioła–jedzenie, narzędzia–broń, tarcza–narzędzie, jedzenie–tarcza). Właścicielem jest stworzenie ze strefy, w której znajduje się punkt zaczepienia przedmiotu (każde dwa słupki to jeden slot).
- Kuźnia: 10 receptur, składniki muszą stykać się bokiem, przegląd receptur, podświetlanie partnera i koszt przed połączeniem. Dodatkowe efekty ekwipunku: trucizna, początkowa osłona, regeneracja, spowolnienie.
- Sklep z kupowaniem, sprzedażą, odświeżaniem i zamrażaniem ofert. Ekonomia rund, pięć żyć, cel dziesięciu wygranych w maksymalnie 16 rundach.
- Deterministyczny silnik walki, losowani przeciwnicy offline, animowany HUD, regulacja tempa i pomijanie walki; statusy trucizny, osłony, leczenie, odbicia obrażeń i różne cele ataku.
- Zapis lokalny po każdej zaakceptowanej akcji, wznawianie gry i odtwarzanie niezakończonego starcia z tego samego ziarna. Zgodność z zapisami i trwającymi walkami z 0.1.
- Oryginalna grafika areny i 12 stworzeń, ikony rodzajów przedmiotów oraz wektorowa ikona aplikacji. Bez wymogu konta lub internetu do samej gry.

## Uruchomienie
Otwórz główny katalog w Android Studio (JDK 17 i Android SDK 35), zsynchronizuj Gradle i uruchom moduł app na urządzeniu w poziomie.
```bash
./scripts/test-core.sh
./gradlew :app:assembleDebug
```
Na GitHub Actions znajdziesz APK debug po testach, a podpisane wydania pojawią się w Releases po skonfigurowaniu niezależnego klucza wydawniczego. Aplikacja zawiera mechanizm sprawdzania aktualizacji na GitHubie.

## Oprawa
Oryginalne zasoby ImageGen: jasna arena karawany w leśnym miasteczku (1100×650 WebP), atlas dwunastu stworzeń w siatce 4×3 (192 px na pole). Grafiki tworzone specjalnie dla gry, bez zapożyczonych assetów. Ikony przedmiotów i interfejs rysowane natywnym Canvas.

## Następne etapy
Dalsze receptury, specjalne kształty plecaka, więcej zwierząt i archetypów, balans zaawansowany, tryby rozgrywki, ewentualnie asynchroniczne pojedynki z drużynami graczy. Pierwsza wersja działa offline przeciwko AI – nie jest grą multiplayer.

