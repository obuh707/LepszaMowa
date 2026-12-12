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
- `BetterSpeech-android-en.apk` – angielska wersja na telefon („Better Speech”), instaluje się obok polskiej,
- `LepszaMowa-windows.msi` – instalator dla Windows,
- `LepszaMowa-windows.zip` – Windows bez instalacji (rozpakuj, uruchom `LepszaMowa.exe`).

Aplikacja na Androida jest podpisana stałym kluczem (`android/keystore/debug.jks`), więc kolejne wersje
instalują się jedna na drugiej bez utraty historii ćwiczeń.

Wspólny kod (analiza głosu, ocena wymowy, treści) jest w `android/app/src/main/java/pl/treningwymowy/app`
i jest używany przez obie wersje.

## Wersja angielska (Better Speech)
Aplikacja na Androida ma dwa warianty budowania z tego samego kodu:

| Wariant | Nazwa | Identyfikator | Polecenie |
|---|---|---|---|
| `pl` (domyślny) | Trening wymowy | `pl.treningwymowy.app` | `./gradlew assemblePlDebug` |
| `en` | Better Speech | `pl.treningwymowy.app.en` | `./gradlew assembleEnDebug` |

Obie wersje można mieć na telefonie jednocześnie – mają osobną historię ćwiczeń i ustawienia.

Jak to działa:
- język wybiera plik `AppLanguage.kt` w `android/app/src/pl/java` albo `android/app/src/en/java`; `Lang.kt` udostępnia `Lang.EN`, `Lang.locale` itp.,
- teksty w kodzie: `tr("po polsku", "in English")` – obie wersje obok siebie, łatwo poprawić tłumaczenie,
- teksty z `res/values/strings.xml` mają angielskie odpowiedniki w `android/app/src/en/res/values/strings.xml`,
- treści ćwiczeń po angielsku są w osobnych plikach: `WordSetsEn.kt`, `SpontaneousContentEn.kt`, `VoiceContentEn.kt`,
  `RelaxContentEn.kt` (napisane od nowa pod angielską wymowę – np. pary *ship/sheep*, głoska *th*, angielskie łamańce),
- rozpoznawanie offline: angielski model Vosk `vosk-model-small-en-us-0.15` (ok. 40 MB), Google: `en-US`,
- lektor: angielskie głosy Piper (Amy, Lessac, Kristin, Hannah, Cori, Ryan, Joe, Henry, Alan),
- analiza mowy: angielskie wtrącenia (*um, uh, you know, like…*), liczenie sylab i liczebników po angielsku,
  pytania „tak/nie” (*do you…, is it…*), polecenia dla AI po angielsku.

Wersja na Windows jest na razie tylko po polsku (korzysta z wariantu `pl`).
