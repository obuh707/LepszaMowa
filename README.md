# Lepsza Mowa – trening wymowy

Aplikacja do ćwiczenia wymowy, głosu i mowy spontanicznej – z oceną nagrań, pomiarami głosu
(m.in. drżenie, jitter, shimmer, głośność, tempo) i tygodniowym raportem dla logopedy.

| Folder | Co to jest |
|---|---|
| `android/` | aplikacja na telefon (Kotlin, Android 10+) – szczegóły w [android/README.md](android/README.md) |
| `desktop/` | wersja na Windows 10/11 – szczegóły w [desktop/README.md](desktop/README.md) |

## Pobieranie gotowych plików
Po każdej zmianie GitHub sam buduje aplikację. Gotowe pliki są w zakładce
**Releases → „Najnowsza wersja”** (po prawej stronie strony repozytorium):

- `LepszaMowa-android.apk` – telefon (Android 10+),
- `LepszaMowa-windows.msi` – instalator dla Windows,
- `LepszaMowa-windows.zip` – Windows bez instalacji (rozpakuj, uruchom `LepszaMowa.exe`).

Aplikacja na Androida jest podpisana stałym kluczem (`android/keystore/debug.jks`), więc kolejne wersje
instalują się jedna na drugiej bez utraty historii ćwiczeń.

Wspólny kod (analiza głosu, ocena wymowy, treści) jest w `android/app/src/main/java/pl/treningwymowy/app`
i jest używany przez obie wersje.
