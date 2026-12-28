# Packbound Arena
Oryginalny, graficzny autobattler tactical roguelike na Androida. Gracz wybiera stworzenie, buduje drużynę do czterech stworzeń, kupuje i obraca przedmioty na siatce plecaka, wykorzystuje synergie, a następnie ogląda automatyczne starcia z AI. Inspiracją są mechaniki autobattlerów i gier przestrzennego ekwipunku, nie ich grafiki ani gotowy kod.

## Grywalna alpha 0.14.0
- 12 specjalizacji sprzętowych dla wszystkich 42 stworzeń. Jeden główny typ sprzętu daje premię statystyk, a jego sąsiadujący składnik w tej samej strefie aktywuje zestaw (+moc lub −odnowienie głównego przedmiotu, tylko raz na stworzenie). AI uwzględnia te same synergie. Panel Specjalizacja pokazuje aktywny bonus, zestaw i brakujący składnik. Info → Dopasuj do drużyny porównuje legalne miejsca i obroty w zajętych strefach, rzeczywistą zmianę statystyk i aktywację; pozwala przenieść, kupić lub umieścić z magazynu jednym dotknięciem. Zapis V14, zasady walki 12, wcześniejsze replay zachowane.
- Sześć unikalnych legendarnych reliktów (54 przedmioty ogółem) z własną grafiką, kształtem i aktywacją: Serce puszczy (regeneracja i puls życia), Korona feniksa (podpalenie), Perła przypływu (leczenie drużyny), Pióro burzy (przyspieszenie ataków), Pryzmat astralny (przebicie i osłabienie), Zegar mistrza (przyspieszenie do dwóch sąsiadujących przedmiotów). Po pokonaniu danego specjalnego rywala po raz pierwszy w wyprawie, łup czeka w przycisku Łup w sklepie: odbierz do plecaka/magazynu albo wymień na do 4 G (limit 20). Jeśli brak miejsca, nagroda nie przepada. Relikt nie występuje w zwykłym sklepie, nie łączy się i nie można dostać duplikatu. Zachowano +2 G za zwycięstwo z rywalem. Zapis V13, zasady walki 11.
- Samouczek plecaka w menu i w pustym wyborze plecaka: przenoszenie wielopolowego ostrza między strefami właścicieli, obrót, aktywacja sąsiadującej runy z pustej strefy, okno Info z odnowieniem i automatyczna walka z raportem ekwipunku. Trening nie modyfikuje prawdziwego zapisu.
- 12 talentów w czterech specjalizacjach: ofensywa, obrona, wsparcie, ekwipunek. Punkty w rundach 2, 5, 8, 11, 14 (maks. 5 również w trybie bez końca); każdy wybór z trzech deterministycznych opcji jest trwały w tej wyprawie, punkty można odłożyć i wydać później. Talenty realnie zmieniają statystyki, leczenie, pancerz, osłonę i odnowienie sprzętu. AI dobiera własne talenty do wyposażenia (na łatwym ma o jeden mniej); podgląd zwiadu pokazuje ich listę. Zapis V12, zasady walki 10; zachowano replay starszych starć.
- Aktywny ekwipunek: wszystkie 54 przedmioty działa także niezależnie od ataku stworzenia. Broń (cios), tarcze (reakcja po utracie HP), jedzenie (leczenie właściciela), zioła (oczyszczenie/leczenie), runy (pocisk ignorujący pancerz), narzędzia (przyspieszenie sąsiedniego przedmiotu). Każdy ma odnowienie, część ograniczoną liczbę użyć na walkę; ranga i typ wpływają na siłę. Magazyn, wolna strefa i martwy właściciel są nieaktywne. Ogłuszenie blokuje aktywowanie, mróz wydłuża odnowienie. Jeden przedmiot na właściciela na tyknięcie. Info pokazuje warunki, aktywacja ikonkę na arenie, raport Ekwipunek rzeczywisty wkład obu stron. Zasady walki 9, zapis V11 i stare replay zachowane.
- Zwiad za 1 G (2 G na trudnych poziomach): jednorazowe ujawnienie rzeczywistej drużyny, formacji, klas, statystyk i sprzętu przeciwnika na daną rundę. Przeciwnik pozostaje ten sam mimo odświeżeń sklepu, raport można ponownie otworzyć bez kosztu.
- Kontrakty karawany co trzecią rundę: trzy deterministyczne opcjonalne wyzwania spośród dziewięciu (frakcje, ewolucje, synergie, aktywny sprzęt, crafting, pancerz i ryzykowny duet). Stawka 1–2 G, wypłata 4–6 G za wygraną w następnej rundzie z limitem 20 G; stawkę można odzyskać anulując lub zmieniając kontrakt przed walką. Wymagania są na bieżąco sprawdzane, magazyn i puste strefy nie liczą się.
- 42 ilustrowane stworzenia i 24 odmienne zdolności. Trzy pozycje drużyny na start, od rundy 6 czwarta po zakupie rozbudowy za 8 G, rekrutacja, sprzedaż, zamiana miejsc i ewolucje (3 kopie = ranga 2, 5 kopii = ranga 3 z dodatkowym pancerzem i szybkością).
- Interaktywny samouczek w menu: osiem kroków z prawdziwymi akcjami, niezależny od zapisu kampanii. Bestiariusz 6 frakcji po 7 stworzeń. Dwa różne stworzenia tej samej frakcji aktywują premię, trzy ją podwajają (HP, atak, osłona, szybkość, regeneracja lub pancerz).
- 12 nowych stworzeń (po 2 na frakcję), zdolności oczyszczania, podpalenia, przyciągania ataków, leczenia z obrażeń, ogłuszenia i przebijania pancerza. Bestiariusz ma dwie strony na frakcję.
- Co 4 rundy specjalny rywal z określoną frakcją, formacją i typem ekwipunku. Przed walką można otworzyć podgląd jego strategii, a wygrana daje +2 G w kolejnej rundzie.
- Pięć rotujących modyfikatorów dziennych UTC: kompaktowy plecak, drogi targ, święto kuźni, sztandar frakcji i złoty targ. Modyfikator jest widoczny przed startem i zapisany razem z rozgrywką.
- Cztery nowe receptury, w tym zębatka + żelazny grot, zębatka + kamienny amulet oraz ziołowe pożywienie.
- Rangi przedmiotów: I (1 kopia), II (2 kopie; trzecia dalej zwiększa statystyki), III (4 kopie). Zakup automatyczny ulepsza istniejący przedmiot, przeciąganie do wolnego pola pozwala zachować osobne kopie, a upuszczenie na duplikat lub przycisk Ulepsz scala kopie. Statystyki podstawowe rosną, specjalne efekty zachowują swoje działanie; crafting dziedziczy wyższy poziom składników. Magazyn przechowuje rangę. Przeciwnicy AI również ulepszają ekwipunek.
- Osobny interaktywny samouczek kuźni dostępny w oknie Receptury; nie modyfikuje prawdziwego zapisu. Gotowe receptury wyświetlane na górze, pozostałe wskazują brak składnika, magazyn, konieczność przysunięcia, brak miejsca lub złota. Dotknij karty, by podświetlić składniki, a obrazka wyniku, by poznać jego działanie. Szczegóły Info pokazują statystyki, efekty i właściciela przedmiotu.
- Zakup przez przeciąganie ze sklepu: stworzenie na dokładny slot drużyny, przedmiot na konkretne pole plecaka z podglądem kolizji. Można także wybrać kartę, obrócić przed zakupem i stuknąć miejsce docelowe.
- Magazyn 4 przedmiotów: przeciągnij z plecaka lub sklepu na przycisk Magazyn; otwórz go, aby przeciągać przedmioty z powrotem, obracać, zmieniać miejsca i sprzedawać. Przedmioty w magazynie nie dają statystyk, synergii ani receptur. Gdy plecak pełny, zakup automatyczny korzysta z wolnego miejsca w magazynie; gdy oba pełne, transakcja nie pobiera złota.
- Skupienie sklepu: mieszane (2/2), stworzenia (3/1) i ekwipunek (1/3); działa na kolejne odświeżenie lub rundę. Zamrożone oferty nie znikają.
- Cztery tryby: klasyczny (10 wygranych / 16 rund), bez końca (brak limitu rund; rosnące zagrożenie po 16), wyzwanie dnia UTC (deterministyczne losowanie, normalna trudność, najlepszy wynik na dzień), ranking lokalny (trudny poziom, rywalizacja z AI). Cztery poziomy trudności zmieniają ekonomię i tempo rozwoju przeciwników.
- Lokalny profil z 10 osiągnięciami, statystykami i oddzielnymi rekordami TOP 3 dla trybów i trudności. Ukończone wyprawy naliczają postęp tylko raz; trening nie nalicza. Po 10 wygranych walkach odblokowuje się 3 alternatywnych starterów do trybu klasycznego i bez końca. Wyzwanie dnia i ranking zachowują stałą pulę.
- Pięć klas gracza: Wędrowiec, Kowal, Alchemik, Druid i Mag. Klasa wybierana przed towarzyszem; unikalne pola z premią za dopasowaną kategorię przedmiotu, dodatkowe złoto, rabaty lub premie statystyk.
- Cztery formacje: Równowaga, Bastion, Flanka i Osłona, zmieniane w sklepie. Czwarty slot od rundy 6, rozszerzenie plecaka o dwie kolumny. Do 56 pól.
- 54 przedmioty o różnych kształtach i trzech poziomach, w tym 20 unikalnych receptur craftingu. Plecak rozbudowywany z 6×5 do 8×7 z obrotem i przeciąganiem, kolizjami oraz sąsiednimi synergiami (runy–broń, zioła–jedzenie, narzędzia–broń, tarcza–narzędzie, jedzenie–tarcza). Właścicielem jest stworzenie ze strefy, w której znajduje się punkt zaczepienia przedmiotu (każde dwa słupki to jeden slot).
- Kuźnia: 20 receptur, składniki muszą stykać się bokiem, przegląd receptur, podświetlanie partnera i koszt przed połączeniem. Dodatkowe efekty ekwipunku: podpalenie, początkowa osłona, regeneracja i zamrożenie.
- Sklep z kupowaniem, sprzedażą, odświeżaniem i zamrażaniem ofert. Ekonomia rund, pięć żyć, cel dziesięciu wygranych w maksymalnie 16 rundach.
- Deterministyczny silnik walki, losowani przeciwnicy offline, animowany HUD, regulacja tempa i pomijanie walki; statusy trucizny, osłony, leczenie, odbicia obrażeń i różne cele ataku.
- Kombinacje: ogień + mróz = szok termiczny; trucizna + krwawienie = infekcja. Każda frakcja skraca jeden efekt; odtrutka, płaszcz termiczny i dzwon oczyszczenia zapewniają dodatkowe kontry. Ogłuszenie ma okres odporności po zadziałaniu. Otwórz EFEKTY I KONTRY z menu.
- Taktyczne AI losuje styl (zbalansowany, frakcja, kontrola, ofensywa), wybiera jednostki i wyposażenie w ramach dostępnych poziomów i ograniczonego budżetu; wykorzystuje realne synergie sąsiedztwa.
- Raport po walce: obrażenia HP, otrzymane obrażenia, leczenie, blok osłony, liczba efektów i kombinacji na drużynę i stworzenie; przewijalny stronami dziennik zdarzeń.
- Zapis lokalny po każdej zaakceptowanej akcji, wznawianie gry i odtwarzanie niezakończonego starcia z tego samego ziarna. Zgodność z zapisami i trwającymi walkami z 0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 0.10, 0.11 i 0.12.
- Oryginalna grafika areny i 42 stworzenia, ikony rodzajów przedmiotów oraz wektorowa ikona aplikacji. Bez wymogu konta lub internetu do samej gry.

## Uruchomienie
Otwórz główny katalog w Android Studio (JDK 17 i Android SDK 35), zsynchronizuj Gradle i uruchom moduł app na urządzeniu w poziomie.
```bash
./scripts/test-core.sh
./gradlew :app:assembleDebug
```
Na GitHub Actions znajdziesz APK debug po testach, a podpisane wydania są w [Releases](https://github.com/Wojtekadamski/PackboundArena/releases). Instaluj wersje podpisane, aby kolejne aktualizacje zachowywały zapis. Aplikacja zawiera mechanizm sprawdzania aktualizacji na GitHubie. Od 0.13.1 APK pobierane jest w grze (progres, do trzech prób, anulowanie, limity i weryfikacja SHA-256/rozmiaru/pakietu/numeru wersji/podpisu). Gotowy plik pozostaje w prywatnym katalogu do instalacji. Android może wymagać jednorazowego zezwolenia na instalowanie z tego źródła i zawsze wyświetla systemowe potwierdzenie. W razie problemu dostępny jest link GitHub. Pierwszą aktualizację do 0.13.1 należy zainstalować ręcznie na poprzedniej podpisanej wersji bez odinstalowywania.

## Oprawa
Oryginalne zasoby ImageGen: jasna arena karawany w leśnym miasteczku (1100×650 WebP), trzy atlasy stworzeń: 4×3, 6×3 i 4×3 (192 px na pole). Grafiki tworzone specjalnie dla gry, bez zapożyczonych assetów. 54 indywidualnie ilustrowane przedmioty (atlasy WebP 8×6, 2×2 i 3×2; relikty 192 px); interfejs i znaczniki rysowane natywnym Canvas.

## Następne etapy
Dalsze rozszerzanie offline, zawartość, balans i wyzwania. Multiplayer odłożony. Gra działa offline przeciwko AI.






