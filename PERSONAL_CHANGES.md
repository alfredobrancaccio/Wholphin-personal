# PERSONAL_CHANGES.md — differenze di Wholphin-Personal rispetto a damontecres/Wholphin

Stato ricavato dal codice di `main` (base upstream `0c2b871a`, v1.1.2-74). Per ogni voce: scopo, comportamento, file, dipendenze, test, origine, condizione di rimozione.
Convenzione: ogni personalizzazione è un branch `personal/*` (basato su upstream/main) unito in `main` con merge `--no-ff`; i commit originali sono cherry-pickati con `-x` (l'hash originale è nel messaggio).

## Indice

| # | Personalizzazione | Branch locale | Commit su `main` | Origine (fork pubblico) |
|---|---|---|---|---|
| 1 | Next Up per le saghe cinematografiche | `personal/next-up-movie-collections` | `af7c0b59` (merge `9cdbac80`) | `movie-collection-next-up` @ `ce77acec` |
| 2 | Modalità Automatic per Next Up | `personal/next-up-automatic` | `c75bdbba` (merge `4e19c13a`) | `automatic-next-up` @ `11525717` |
| 3 | Chiusura tastiera dopo la ricerca | `personal/search-keyboard-dismissal` | `e6a00dbc` (merge `cc0bc7fc`) | `fix-search-keyboard-dismissal` @ `7235557c` |
| 4–6 | Identità, logo, versione, firma, updater | `personal/branding` | `ecb12c6a` (merge `c81e470c`) | — (solo privato) |

---

## 1. Next Up per le saghe cinematografiche

- **Scopo**: dopo un film appartenente a una collezione, proporre il film successivo come Next Up, come per gli episodi.
- **Comportamento atteso**:
  - Nuova preferenza `MovieCollectionNextUp` (spenta di default), "Next up for movies in collections".
  - Usa solo la collezione corrispondente alla collezione TMDb del film; collezioni manuali o tematiche sono ignorate.
  - I film vengono accodati dal film selezionato, nell'ordine di visualizzazione della collezione, con ripiego sulla data di première; le parti aggiuntive di un film restano accodate come prima.
  - "Auto play next up" diventa a 3 valori: disabilitato / solo episodi / episodi e film. Le impostazioni esistenti mantengono il comportamento (mappate su `auto_play_next` + `auto_play_next_movies`).
  - Dopo essere passati a un altro film della collezione, tornando indietro si vedono i dettagli dell'ultimo film riprodotto, non del primo (`NavigationManager`).
- **File** (`app/src/main/java/com/github/damontecres/wholphin/`): `data/model/Playlist.kt`, `preferences/AppPreference.kt`, `preferences/AppPreferencesSerializer.kt`, `services/NavigationManager.kt`, `services/PlaylistCreator.kt`, `ui/playback/PlaybackViewModel.kt`; `app/src/main/proto/WholphinDataStore.proto` (`PlaybackPreferences.movie_collection_next_up = 27`, `auto_play_next_movies = 28`); `app/src/main/res/values/strings.xml` (stringhe e array `auto_play_next_*`, `movie_collection_next_up*`).
- **Dipendenze**: condivide `PlaybackViewModel.kt` e `PlaybackViewModelTests.kt` con la voce 2 (conflitto di soli import risolto: tenere entrambi). Nessuna dipendenza da modifiche del server.
- **Test**: `preferences/AutoPlayNextPreferenceTest`, `services/NavigationManagerTest`, `services/PlaylistCreatorTest`, `ui/playback/PlaybackViewModelTests`.
- **Attenzione sync**: i numeri di campo proto 27/28 sono salvati nelle preferenze sulla Fire TV. Se l'upstream dovesse usarli per altro, non rinumerare senza una migrazione dei dati.
- **Rimozione**: quando l'upstream offre Next Up (e auto play) per i film di una collezione con comportamento equivalente (stessa selezione per collezione TMDb, ordinamento, impostazioni esistenti preservate). Verificare equivalenza funzionale prima di eliminare; mantenere il mapping delle preferenze proto già salvate.

## 2. Modalità "Automatic" per Next Up

- **Scopo**: scegliere automaticamente quando mostrare Next Up usando i segmenti media (Outro) del server.
- **Comportamento atteso**: nuovo valore `ShowNextUpWhen.AUTOMATIC` (=3, etichetta "Automatic"). Se un Outro termina entro 5 secondi dalla fine del video, Next Up compare all'inizio dell'Outro e l'Outro non viene saltato automaticamente mentre Next Up è visibile. Altrimenti (es. scena post-credits) gli Outro seguono l'impostazione di skip e Next Up compare a fine riproduzione.
- **File**: `ui/playback/PlaybackViewModel.kt`, `ui/playback/TerminalOutro.kt` (nuovo, `findTerminalOutro`, tolleranza 5 s), `app/src/main/proto/WholphinDataStore.proto` (`ShowNextUpWhen.AUTOMATIC = 3`), `res/values/strings.xml` (voce nell'array delle opzioni, usa la stringa `automatic`).
- **Dipendenze**: segmenti media (Outro) forniti dal server Jellyfin; condivide `PlaybackViewModel.kt` con la voce 1.
- **Test**: `ui/playback/TerminalOutroTest`, `ui/playback/PlaybackViewModelTests`.
- **Attenzione sync**: stesso discorso sul numero proto (`AUTOMATIC = 3`).
- **Rimozione**: quando l'upstream ha un'opzione equivalente che sfrutta i segmenti Outro per decidere automaticamente (inclusa la regola "outro terminale ≤ 5 s dalla fine" e il non-skip dell'Outro durante Next Up). Verificare con file con e senza post-credits.

## 3. Chiusura della tastiera dopo una ricerca

- **Scopo**: su Fire OS la tastiera restava aperta dopo la conferma della ricerca; `defaultKeyboardAction(ImeAction.Search)` in Compose non fa nulla.
- **Comportamento atteso**: dopo l'azione IME "Search" la tastiera software viene nascosta esplicitamente (`LocalSoftwareKeyboardController.hide()`).
- **File**: `ui/components/EditTextBox.kt` (`SearchEditTextBox`).
- **Dipendenze**: nessuna.
- **Test**: `ui/components/SearchEditTextBoxTest` (Robolectric).
- **Rimozione**: quando l'upstream nasconde la tastiera dopo l'azione Search (verificare su Fire TV reale/emulatore, non solo nel codice).

## 4. Identificativo e nome dell'applicazione

- **Scopo**: installazione indipendente dall'app ufficiale (coesistenza, nessuna collisione di firma).
- **Comportamento**: `applicationId = io.github.alfredobrancaccio.wholphin.personal` (la variante debug aggiunge `.debug`); etichetta "Wholphin Personal" (`app_name`, `app_name_long`). Il `namespace`/package del codice resta `com.github.damontecres.wholphin` (nessun file sorgente toccato). Provider e authorities usano `${applicationId}` e seguono automaticamente.
- **Conseguenza**: le impostazioni/login dell'app ufficiale **non** vengono ereditate; vengono preservate solo negli aggiornamenti tra versioni personali.
- **File**: `personal/personal.gradle` (applicato dall'ultima riga di `app/build.gradle.kts`), `personal/res/values/personal_strings.xml`.
- **Rimozione**: non prevista (è l'identità del progetto). Non cambiare `applicationId` dopo la prima installazione: si perderebbero impostazioni e aggiornabilità.

## 5. Logo e risorse grafiche

- **Scopo**: icona e banner personalizzati (delfino) al posto del cubo upstream.
- **Comportamento**: icone launcher adattive/legacy/tonde (mdpi–xxxhdpi), banner TV Fire TV 320×180, colori di sfondo `#0B0932`, tutti forniti dal proprietario (`Wholphin-assets.zip`) senza ritocchi. Sono sovrapposti alle risorse upstream come source set dei flavor (`default`, `appstore`, `firetv`), quindi **nessun file di `app/src/main/res` è modificato**.
- **File**: `personal/res/mipmap-*/`, `personal/res/mipmap-anydpi-v26/*.xml`, `personal/res/values/ic_*_background.xml`; sorgenti in `personal/branding/` (`logo-source.webp`, `dolphin-source.webp`, `ic_launcher-playstore.png`, quest'ultima non usata dall'app).
- **Dipendenze**: i nomi dei file in `personal/res` devono restare identici a quelli upstream (`ic_launcher`, `ic_launcher_round`, `ic_launcher_foreground`, `ic_banner`, `ic_banner_foreground`, colori `ic_*_background`). Se l'upstream rinomina o aggiunge icone, adeguare.
- **Test**: nessun test automatico; verifica con `aapt2 dump badging` (label, icon, banner) e controllo visivo.
- **Rimozione**: non prevista.

## 6. Versione, firma, compilazione e aggiornamenti personali

- **Scopo**: APK personali aggiornabili uno sopra l'altro, senza interferenze con le release upstream.
- **Comportamento**:
  - `versionName` = `git describe` upstream (invariato). `versionCode = (numero tag v*/p*) × 1000 + PERSONAL_REVISION`, con `PERSONAL_REVISION` in `personal/version.properties` (1–999). Incrementarlo a ogni APK distribuito.
  - Firma release letta da `personal/signing.properties` (git-ignored) o da variabili `PERSONAL_*`; keystore mai nel repository. Senza chiave l'APK release resta non firmato.
  - `UPDATING_ENABLED=false` su tutti i flavor: l'updater integrato (che punta alle release upstream, con altra chiave e altro applicationId) non offre né installa nulla. Gli aggiornamenti si fanno installando il nuovo APK personale sopra il precedente (`adb install -r`, stessa chiave, `versionCode` maggiore).
  - Nome file: `Wholphin-Personal-<flavor>-<buildType>-<versionName>-r<revisione>[-<abi>].apk`; per la variante di riferimento: `app/build/outputs/apk/default/release/Wholphin-Personal-default-release-<versionName>-r<revisione>.apk` (universale, da installare).
  - **Variante di riferimento: `defaultRelease`** (Android TV standard con Seerr, installata anche sulla Fire TV). Le personalizzazioni sono applicate a tutti i flavor (`default`, `appstore`, `firetv`) ma solo `defaultRelease` va compilata e distribuita: `firetv`/`appstore` sono senza Seerr.
  - **Tag git**: il `versionCode` usa il numero di tag `v*`/`p*`; i tag upstream non sono su `origin` (push rifiutato, HTTP 403) e vanno recuperati con `git fetch upstream --tags` prima di ogni build.
- **File**: `personal/personal.gradle`, `personal/version.properties`, `personal/signing.properties.example`, `.gitignore` (voce `personal/signing.properties`), `app/build.gradle.kts` (una sola riga finale `apply(from = ...)`).
- **Dipendenze**: Android Gradle Plugin (API `androidComponents.onVariants`, `sourceSets.res.directories`); tag git completi (`git fetch upstream --tags`); chiave di firma in possesso del proprietario.
- **Test**: verifica manuale (vedi `UPSTREAM_SYNC.md`): stesso package, stesso certificato, `versionCode` crescente tra due build.
- **Rimozione**: non prevista. Se l'upstream cambiasse il calcolo di `versionCode` o il DSL dei source set, adattare `personal.gradle`.

## Modifiche per l'indipendenza dell'applicazione (riepilogo)

Nessun'altra modifica al codice dell'app. L'indipendenza è ottenuta con: applicationId/etichetta propri, chiave propria, updater disattivato. Restano invariati e puntano ancora all'upstream: l'URL di default dell'aggiornamento in `AppPreference.UpdateUrl` e i commenti con link GitHub (inerti con updater disattivato); Discover/Seerr (`DISCOVER_ENABLED`) segue il flavor.
