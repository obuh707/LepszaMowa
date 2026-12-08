# Lepsza Mowa – trening wymowy

Aplikacja do ćwiczenia wymowy, głosu i mowy spontanicznej – z oceną nagrań, pomiarami głosu
(m.in. drżenie, jitter, shimmer, głośność, tempo) i tygodniowym raportem dla logopedy.

| Folder | Co to jest |
|---|---|
| `android/` | aplikacja na telefon (Kotlin, Android 10+) – szczegóły w [android/README.md](android/README.md) |
| `desktop/` | wersja na Windows (w przygotowaniu) |

## Pobieranie gotowych plików
Po każdej zmianie GitHub sam buduje aplikację. Gotowe pliki są w zakładce
**Releases → „Najnowsza wersja”** (po prawej stronie strony repozytorium).

Aplikacja na Androida jest podpisana stałym kluczem (`android/keystore/debug.jks`), więc kolejne wersje
instalują się jedna na drugiej bez utraty historii ćwiczeń.
