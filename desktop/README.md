# Lepsza Mowa – wersja na Windows

Program na komputer (Windows 10/11) z tym samym „silnikiem” co aplikacja na telefon:
analiza głosu, ocena wymowy i treści ćwiczeń pochodzą wprost z `../android/app/src/main/java`
(te pliki nie zależą od Androida) – poprawka w jednym miejscu działa w obu wersjach.

## Co jest w tej wersji
- **Słowa i zdania** – czytanie na głos z oceną wymowy, lektor, zestawy głosek, własna lista, powtórka nieudanych.
- **Ćwiczenia głosu** – długie „aaa”, **drżenie głosu** (drżenie tonu i głośności, jitter, shimmer, wykres),
  zielona strefa głośności, pa-ta-ka, zjeżdżalnia tonu, pytanie/stwierdzenie, test zmęczenia głosu.
- **Test tygodniowy** – te same 4 próby co w telefonie; raport otwierany w przeglądarce
  („Drukuj / zapisz jako PDF”), zapisywany w `Dokumenty\LepszaMowa`.
- **Postępy** – wykresy wyników.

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
