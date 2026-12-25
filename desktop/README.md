# Lepsza Mowa – wersja na Windows

Program na komputer (Windows 10/11) z tym samym „silnikiem” co aplikacja na telefon:
analiza głosu, ocena wymowy i treści ćwiczeń pochodzą wprost z `../android/app/src/main/java`
(te pliki nie zależą od Androida) – poprawka w jednym miejscu działa w obu wersjach.

## Co jest w tej wersji
Ekrany wykorzystują całą szerokość okna: menu to siatka kafelków (liczba kolumn zależy od szerokości), tekst zawija się do okna.

- **Słowa i zdania** – czytanie na głos z oceną wymowy, lektor, zestawy głosek, własna lista, powtórka nieudanych;
  **ćwiczenie akcentu w zdaniu** (jak w telefonie: lektor czyta z naciskiem, kliknięciem wybierasz inne słowo).
- **Mowa spontaniczna** – wszystkie zadania z telefonu (podstawy, plany wypowiedzi, opowiadanie, rozmowa, humor,
  słowa i pamięć); w „Opisie obrazka” obrazy z muzeum (bez klucza), zdjęcia z Unsplash
  (ten sam klucz co w telefonie) i z Picsum (bez klucza), zdjęcia z dysku albo mieszane – przycisk „Źródło obrazków”.
  Opcjonalnie **ocena składni i sensu przez AI** (Gemini, Claude, serwer zgodny z OpenAI albo lokalnie Ollama /
  LM Studio) – przycisk „Składnia i sens (AI)” w menu; opis w [android/README.md](../android/README.md).
- **Głos lektora** – oprócz głosu Windows (Paulina) naturalne głosy Piper (pobierane raz, ok. 20 MB, bez internetu);
  przycisk „Głos lektora” na ekranie głównym.
- **Ćwiczenia głosu** – oddech (wydech, płomień, słowa na oddechu, liczenie), głos (aaa, zielona strefa),
  melodia i rytm (emocje, zjeżdżalnia, intonacja, mowa śpiewana, mówienie w rytm, tablica tempa – klik lub spacja),
  artykulacja (logotomy, pa-ta-ka, łamańce), mowa w hałasie i dłuższy tekst, pomiary (**drżenie głosu**, zmęczenie).
  Bez scenek (na razie tylko telefon) i mówienia w ruchu (potrzebny czujnik ruchu telefonu).
- **Oddech i luz** – sesje z lektorem i kołem oddechu; **przypomnienie o przełykaniu** (sygnał i dymek przy zegarze,
  działa, dopóki program jest otwarty).
- **Test tygodniowy** – te same 4 próby co w telefonie; raport otwierany w przeglądarce
  („Drukuj / zapisz jako PDF”), zapisywany w `Dokumenty\LepszaMowa`.
- **Postępy** – wykresy wszystkich ćwiczeń z historii.
- **Drabinka głoski** (od 2.0) – jedna głoska od sylab po rozmowę; głoskę, sylaby i rozmowę oceniasz sam
  (wzór, nagranie, odsłuch), resztę ocenia rozpoznawanie mowy. „Lusterko” otwiera aplikację Kamera Windows.
- **Rozmowa i porady** (od 2.0) – tablica liter (też z klawiatury), „powiedz za mnie”, sygnały na cały ekran
  z licznikiem prób, zasady wyraźnej mowy, porady dla rodziny (do schowka lub pliku), lista kontrolna z pomiarem szumu.
- Nowe ćwiczenia głosu (od 2.0): szeregi na oddechu, pół wdechu i zdanie, pchanie dłoni, miękki początek;
  w „Dłuższym tekście” znaczniki oddechu „/” i tryb „dużo · głośno · krótko”.

- Od 2.5.0: partytura tekstu, stopniowanie emocji, uśmiech w głosie, „Gdzie pada akcent?”, pułapki wymowy, zoo głosowe,
  reklama radiowa 30 s, test przed wideorozmową i tryb „bez patrzenia na ekran” w słowach i zdaniach.
- Od 2.4.0: nowe ćwiczenia dykcji i oddechu (syk z przerwami, rosnące serie, crescendo, ślimak – spiralę prowadzi się myszą,
  akcent w wyrazie, samogłoski, pary samogłoskowe, rozziew, siatka sylab, ą i ę), w mowie spontanicznej cztery style mówcy,
  liczby, cecha – zaleta – korzyść, generator metafor i **próba wystąpienia** z własnym planem; „strzały w stopę”
  i trzy cele mówcy – szczegóły w [android/README.md](../android/README.md).

Ocena ćwiczeń (`VoiceExerciseAnalyzer`, `SpontaneousAnalyzer`) i treści są wspólne z telefonem.

Dane: `%APPDATA%\LepszaMowa` (historia, ustawienia, model rozpoznawania mowy).

## Pobranie gotowego programu
Zakładka **Releases → „Najnowsza wersja”**: `LepszaMowa-windows.msi` (instalator) albo
`LepszaMowa-windows.zip` (bez instalacji – rozpakuj i uruchom `LepszaMowa.exe`).
Przy pierwszym uruchomieniu program pobiera polski model rozpoznawania mowy (ok. 50 MB).

**Lektor** korzysta z polskiego głosu Windows. Jeśli go nie ma: Ustawienia → Czas i język → Mowa →
Zarządzaj głosami → Dodaj głosy → Polski.

## Budowanie u siebie
Potrzebna Java (JDK 17 lub nowsza). W folderze `desktop`:

```
gradlew.bat run              uruchomienie do testów
gradlew.bat windowsApp       folder z LepszaMowa.exe  (build\windows\LepszaMowa)
gradlew.bat windowsMsi       instalator .msi (wymaga WiX Toolset 3)
```
