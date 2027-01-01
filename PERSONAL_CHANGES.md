# PERSONAL_CHANGES.md — differenze di Wholphin-Personal rispetto a damontecres/Wholphin

Stato ricavato dal codice di `main` (base upstream `0c2b871a`, v1.1.2-74). Per ogni voce: scopo, comportamento, file, dipendenze, test, origine, condizione di rimozione.
Convenzione: ogni personalizzazione è un branch `personal/*` (basato su upstream/main) unito in `main` con merge `--no-ff`; i commit originali sono cherry-pickati con `-x` (l'hash originale è nel messaggio).

## Indice

| # | Personalizzazione | Branch locale | Commit su `main` | Origine (fork pubblico) |
|---|---|---|---|---|
| 1 | Next Up per le saghe cinematografiche | `personal/next-up-movie-collections` | `af7c0b59` (merge `9cdbac80`) | `movie-collection-next-up` @ `ce77acec` |
| 2 | Modalità «Adattivo» (`AUTOMATIC`) per Next Up | `personal/next-up-automatic` | `c75bdbba` (merge `4e19c13a`) | `automatic-next-up` @ `11525717` |
| 3 | Chiusura tastiera dopo la ricerca | `personal/search-keyboard-dismissal` | `e6a00dbc` (merge `cc0bc7fc`) | `fix-search-keyboard-dismissal` @ `7235557c` |
| 4–6 | Identità, logo, versione, firma, updater | `personal/branding` | `ecb12c6a` (merge `c81e470c`) | — (solo nostra) |
| 7 | Predefiniti, ordine e traduzioni italiane delle impostazioni Next Up | — (direttamente su `main`) | vedi `UPSTREAM_SYNC.md` | — (solo nostra) |
| 8 | Overlay di riproduzione, scrubbing e Up Next in stile Netflix | `feature/playback-ui-redesign` | non ancora committato | — (solo nostra) |
| 9 | Redesign dell'interfaccia: base comune e scheda film (fasi 1 e 2) | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo nostra) |
| 10 | Redesign dell'interfaccia: librerie (fase 5, blocco 1) | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo nostra) |
| 12 | Redesign dell'interfaccia: Scopri (fase 6) | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo nostra) |
| 13 | Redesign dell'interfaccia: Consigliati nelle librerie di film e serie | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo nostra) |
| 14 | Redesign dell'interfaccia: impostazioni, accesso e finestre (fase 7) | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo nostra) |
| 15 | Nuovo stile: caratteri, sfondo, focus, Home, film, serie, menu e player | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo nostra) |
| 16 | Correzioni agli aggiornamenti ufficiali del 22–23 dicembre 2026 | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo nostra) |
| 17 | Correzioni a difetti dell'originale: coda, tracce, voce, sottotitolo mancante; testi interi nelle impostazioni | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | issue 2393, 2029, 2401; PR 2030, 2252 di upstream |
| 18 | Funzioni dalle schede di `personal/docs/GUIDA_FUNZIONI.md` | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | PR 2251 e 2363 di upstream, in parte |
| 19 | Funzioni delle schede L, G, I, H, J, M della stessa guida | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 20 | Sottotitoli (forzati, pressione lunga, icona), sicurezza (PIN, backup, workflow, log, immagini, permessi), selezione in Home | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 31 | Generi in un solo popup | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 32 | Correzioni a rotella e popup | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 33 | In evidenza: lingue e «Ripristina tutto» | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 34 | Testata delle librerie su due righe | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 46 | Una pagina aperta non resta mai senza focus; frecce e OK senza focus | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 48 | Un episodio scelto apre la serie su quell'episodio | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 37 | Il focus entrando in una pagina | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 36 | Sottotitoli tornando indietro solo per i salti brevi | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 35 | Lo sfondo non fa più aspettare le pagine | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 30 | Anno minimo su tabella | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 29 | Contenuti in evidenza: gruppi, qualità dalle librerie, conteggi | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 28 | Rotella per i valori ordinati | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | basso |
| 27 | Ascolto dei salti sempre rilasciato | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 26 | Sottotitoli tornando indietro, in più casi | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 25 | Spiegazioni solo sulla riga scelta | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 24 | Il punto di «Riprendi» | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 23 | Motivo nei contenuti in evidenza (a scelta) | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 22 | Il focus resta sul tasto scelto | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |
| 21 | Contenuti in evidenza (distribuzione, Casuale, generi esclusi, Dinamico) e ordine delle impostazioni | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | nessuno |

---

## 1. Next Up per le saghe cinematografiche

- **Scopo**: dopo un film appartenente a una collezione, proporre il film successivo come Next Up, come per gli episodi.
- **Comportamento atteso**:
  - Nuova preferenza `MovieCollectionNextUp`, "Next up for movies in collections" (predefinita **attiva** per le nuove installazioni, vedi voce 7).
  - Usa solo la collezione corrispondente alla collezione TMDb del film; collezioni manuali o tematiche sono ignorate.
  - I film vengono accodati dal film selezionato, nell'ordine della collezione come sulla sua pagina (voce 58); le parti aggiuntive di un film restano accodate come prima.
  - "Auto play next up" diventa a 3 valori: disabilitato / solo episodi / episodi e film. Le impostazioni esistenti mantengono il comportamento (mappate su `auto_play_next` + `auto_play_next_movies`). Predefinito per le nuove installazioni: Disabilitato (vedi voce 7).
  - Dopo essere passati a un altro film della collezione, tornando indietro si vedono i dettagli dell'ultimo film riprodotto, non del primo (`NavigationManager`).
- **File** (`app/src/main/java/com/github/damontecres/wholphin/`): `data/model/Playlist.kt`, `preferences/AppPreference.kt`, `preferences/AppPreferencesSerializer.kt`, `services/NavigationManager.kt`, `services/PlaylistCreator.kt`, `ui/playback/PlaybackViewModel.kt`; `app/src/main/proto/WholphinDataStore.proto` (`PlaybackPreferences.movie_collection_next_up = 27`, `auto_play_next_movies = 28`); `app/src/main/res/values/strings.xml` (stringhe e array `auto_play_next_*`, `movie_collection_next_up*`).
- **Dipendenze**: condivide `PlaybackViewModel.kt` e `PlaybackViewModelTests.kt` con la voce 2 (conflitto di soli import risolto: tenere entrambi). Nessuna dipendenza da modifiche del server.
- **Test**: `preferences/AutoPlayNextPreferenceTest`, `services/NavigationManagerTest`, `services/PlaylistCreatorTest`, `ui/playback/PlaybackViewModelTests`.
- **Attenzione sync**: i numeri di campo proto 27/28 sono salvati nelle preferenze sulla Fire TV. Se l'upstream dovesse usarli per altro, non rinumerare senza una migrazione dei dati.
- **Rimozione**: quando l'upstream offre Next Up (e auto play) per i film di una collezione con comportamento equivalente (stessa selezione per collezione TMDb, ordinamento, impostazioni esistenti preservate). Verificare equivalenza funzionale prima di eliminare; mantenere il mapping delle preferenze proto già salvate.

## 2. Modalità «Adattivo» (`AUTOMATIC`) per Next Up

- **Scopo**: scegliere automaticamente quando mostrare Next Up usando i segmenti media (Outro) del server.
- **Comportamento atteso**: nuovo valore `ShowNextUpWhen.AUTOMATIC` (=3, etichetta «Adattivo» / "Adaptive"; fino al 28 dicembre 2026 "Automatic"). Visualizzato prima di "Mai" e predefinito per le nuove installazioni (vedi voce 7). Se un Outro termina entro 5 secondi dalla fine del video, Next Up compare all'inizio dell'Outro e l'Outro non viene saltato automaticamente mentre Next Up è visibile. Altrimenti (es. scena post-credits) gli Outro seguono l'impostazione di skip e Next Up compare a fine riproduzione.
- **File**: `ui/playback/PlaybackViewModel.kt`, `ui/playback/TerminalOutro.kt` (nuovo, `findTerminalOutro`, tolleranza 5 s), `app/src/main/proto/WholphinDataStore.proto` (`ShowNextUpWhen.AUTOMATIC = 3`), `res/values/strings.xml` (voce nell'array delle opzioni; il nome è `personal_next_up_adaptive`, non `automatic`, che serve ad altre opzioni).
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
- **Comportamento**: icone launcher adattive/legacy/tonde (mdpi–xxxhdpi, restano quadrate: `ic_launcher`, `ic_launcher_round`), banner TV Fire TV 320×180 **rettangolare a tutto riquadro** (vedi sotto), colori di sfondo `#0B0932`, tutti forniti dal proprietario (`Wholphin-assets.zip`) senza ritocchi. Sono sovrapposti alle risorse upstream come source set dei flavor (`default`, `appstore`, `firetv`), quindi **nessun file di `app/src/main/res` è modificato**.
- **File**: `personal/res/mipmap-*/`, `personal/res/mipmap-anydpi-v26/*.xml`, `personal/res/values/ic_*_background.xml`; sorgenti in `personal/branding/` (`logo-source.webp`, `dolphin-source.webp`, `ic_launcher-playstore.png`, quest'ultima non usata dall'app).
- **Requisito (rivisto il 2026-12-22): banner rettangolare 16:9 dove il launcher lo supporta, icona quadrata originale altrove.** Le risorse sono quelle del pacchetto grafico fornito, **senza override né workaround**: `ic_banner` (adaptive-icon su Android 8+, PNG 320×180 `mipmap-xhdpi/ic_banner.png` su Android < 8), riferito da `android:banner` nel manifest upstream (invariato), e icona quadrata `ic_launcher`. Nessun file extra (`ic_banner_wide.png` e l'override `<bitmap>` della r2 sono stati **rimossi**; `personal/res/mipmap-anydpi-v26/ic_banner.xml` è tornato all'adaptive-icon della r1).
  - **LIMITAZIONE NOTA (launcher Amazon, configurazione testata)**: Fire TV Stick 4K **AFTMM (mantis)**, **Fire OS 6.7.1.1**, Android 7.1.2 (SDK 25), launcher Amazon 7246010.1. Per le app **sideloaded** il launcher mostra l'icona quadrata `android:icon` centrata su un riquadro 16:9 con bande grigie, non il banner. Non si generalizza ad altre versioni di Fire OS o ad altri launcher (Android TV standard/Google TV usano `android:banner`; su Fire OS 7/8 non è stato provato da noi). **Accettata dal proprietario** (preferisce l'icona quadrata non deformata a un banner compresso). Nessun intervento di codice è previsto: non riaprire il problema senza nuove evidenze.
  - **Verificato su dispositivo reale (2026-12-21/22)**:
    - Wholphin ufficiale da GitHub, Televizo e TizenTube mostrano lo stesso difetto; le app dell'Amazon Appstore mostrano correttamente i banner. Il difetto non dipende dal nostro APK.
    - r1 (adaptive-icon upstream) e r2 (override `<bitmap>`): nessuna differenza. Su SDK 25 le risorse `mipmap-anydpi-v26` non sono usate: il dispositivo ha sempre avuto il PNG corretto `ic_banner.png`, ignorato dal launcher.
    - Il manifest di Wholphin è identico all'upstream e non è la causa (`LAUNCHER` + `LEANBACK_LAUNCHER`, `android:icon`/`android:banner` a livello application).
  - **Soluzioni sperimentate e FALLITE — non ripeterle**:
    1. *Override `ic_banner` come `<bitmap>` verso `ic_banner_wide.png` (r2)*: nessun effetto (risorsa non usata su SDK 25; il launcher ignora comunque il banner).
    2. *Qualsiasi variante solo-`android:banner`/`ic_banner`* (nel manifest, a livello activity, PNG in altre densità): il launcher non lo usa per le app sideloaded.
    3. *App di prova indipendenti* `test.bannerprobe.a|b|c` (SDK 22–25, nessun permesso, stesso manifest di Wholphin), installate sulla Fire TV:
       - **A** (controllo: icona application quadrata + banner dichiarato): icona quadrata con bande grigie (difetto riprodotto).
       - **B** (icona application quadrata + `android:icon` dell'**activity** = PNG 16:9): identica ad A; **l'icona dell'activity viene ignorata**.
       - **C** (PNG 16:9 come `android:icon` dell'**application** e dell'activity): il launcher la legge ma la **comprime in un quadrato**, deformando il logo e mantenendo le bande grigie. Peggiore dell'icona quadrata.
       - **A v2** (A aggiornato con PNG 16:9 sull'activity, `adb install -r`, poi riavvio e reinstallazione pulita): nessun miglioramento.
       Tutte le app di prova sono state disinstallate; Wholphin-Personal r2 è rimasta intatta.
    4. *Esclusi dal proprietario*: modificare il launcher, root, app ausiliarie permanenti.
  - **Non rimuovere mai** le categorie `LAUNCHER`/`LEANBACK_LAUNCHER` (l'app sparirebbe dal launcher).
  - **Evidenze esterne (segnalazioni della comunità, non documentazione Amazon; smentite in parte dal nostro test)**: la home usa per le app sideloaded `android:icon` quadrato su fondo grigio; le app Appstore ricevono l'immagine dall'inserzione Amazon. Cinette PR #365 riportava il PNG 16:9 come icona dell'activity funzionante su una Fire TV Stick (Fire OS non indicata): **su Fire OS 6.7.1.1 non funziona**.
  - **Se l'upstream cambia** `ic_banner*`, `ic_launcher*`, `android:icon`/`android:banner` o le categorie del manifest: adeguare le risorse personali, controllare che l'icona quadrata e il banner restino quelli forniti e **non** riaprire i tentativi falliti qui sopra. Rimozione di questa voce: non prevista.
- **Dipendenze**: i nomi dei file in `personal/res` devono restare identici a quelli upstream (`ic_launcher`, `ic_launcher_round`, `ic_launcher_foreground`, `ic_banner` `ic_banner_foreground`, colori `ic_*_background`). Se l'upstream rinomina o aggiunge icone, adeguare.
- **Test**: nessun test automatico; verifica con `aapt2 dump badging` (label, icon, banner) e controllo visivo (icona quadrata, nessuna deformazione).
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

## 7. Impostazioni di riproduzione: valori predefiniti, ordine e traduzioni italiane (requisito permanente)

- **Scopo**: per una nuova installazione, Next Up funziona come desiderato dal proprietario senza configurazioni, e le opzioni sono leggibili in italiano.
- **Requisiti da preservare**:
  1. **Show next up / "Mostra prossimo episodio"** (`AppPreference.ShowNextUpTiming`): ordine visualizzato **Fine riproduzione, Durante i titoli di coda, Adattivo, Mai**; predefinito **Adattivo** (`ShowNextUpWhen.AUTOMATIC`). Cambia solo l'ordine di visualizzazione: i numeri dell'enum protobuf restano `END_OF_PLAYBACK=0`, `DURING_CREDITS=1`, `NEXT_UP_NEVER=2`, `AUTOMATIC=3` e **non vanno mai modificati**. L'ordine è definito in due punti da tenere allineati: `ShowNextUpDisplayOrder` in `AppPreference.kt` (mappa indice → valore) e l'array `show_next_up_when_options` in `res/values/strings.xml`. Sotto «Adattivo» c'è la spiegazione (`personal_next_up_when_summaries`, stesso ordine): sono tre i punti da tenere allineati.
  2. **Next up for movies in collections** (`AppPreference.MovieCollectionNextUp`): predefinito **attivo**.
  3. **Auto play next up / "Riproduci automaticamente il prossimo episodio"** (`AppPreference.AutoPlayNextUp`): predefinito **Disabilitato** (0). Etichette italiane: **Disabilitato**, **Solo episodi**, **Episodi e film**.
  4. Traduzioni italiane di titolo, descrizione e opzioni di (2) e (3) in `personal/res/values-it/personal_strings.xml` (sovrapposto come le altre risorse personali; l'inglese in `values/strings.xml` è invariato, le altre lingue ricadono sull'inglese). Terminologia coerente con `values-it` upstream: "Disabilitato", "Episodi", "Collezione", "Film", "Prossimo episodio".
- **Logica**: invariata (voci 1 e 2). Cambiano solo `defaultValue` (usati da `AppPreferencesSerializer.defaultValue`) e la presentazione.
- **Effetto sui dati esistenti**: i nuovi predefiniti valgono **solo per un DataStore nuovo** (prima installazione o dati app cancellati). Un'installazione già avviata ha il file delle preferenze già scritto e conserva i valori salvati; non è stata aggiunta nessuna migrazione in `AppUpgradeHandler`. In proto3 un valore uguale al default del campo (`false`, enum `0`) non è distinguibile da "mai impostato": una migrazione "solo per i non configurati" non è quindi affidabile senza un marcatore di versione.
- **File**: `app/src/main/java/com/github/damontecres/wholphin/preferences/AppPreference.kt`, `app/src/main/res/values/strings.xml` (ordine dell'array), `personal/res/values-it/personal_strings.xml`.
- **Test**: `ui/playback/TerminalOutroTest` (numeri enum stabili, ordine di visualizzazione, predefinito Adattivo), `preferences/AutoPlayNextPreferenceTest` (predefiniti di una nuova installazione).
- **Verifiche nelle sync upstream**: (a) i numeri di `ShowNextUpWhen` non sono cambiati; (b) nessuna lingua definisce un proprio `show_next_up_when_options` (`grep -l show_next_up_when_options app/src/main/res/values-*/strings.xml` deve restare vuoto: una traduzione Weblate con l'ordine upstream sfaserebbe indici e valori); (c) i `defaultValue` e l'ordine sono ancora quelli sopra; (d) le stringhe italiane upstream non sono state sostituite da traduzioni diverse per le stesse chiavi (se upstream aggiunge `movie_collection_next_up*` o `auto_play_next_*` in `values-it`, confrontare e uniformare).
- **Rimozione**: non prevista. I predefiniti e l'ordine sono scelte permanenti del proprietario.

## 8. Overlay di riproduzione, pannelli, scrubbing e Up Next

- **Scopo**: interfaccia di riproduzione minimale e immersiva per TV, con seeking e Up Next prevedibili.
- **Comportamento, file, motivazioni, bug corretti, test e verifiche pendenti**: [`personal/docs/PLAYBACK_UI.md`](personal/docs/PLAYBACK_UI.md) e [`personal/docs/DESIGN_SYSTEM.md`](personal/docs/DESIGN_SYSTEM.md) (fonti uniche, non duplicare qui).
- **Differenze volute principali**: design proprio con tasti separati e squadrati e pannelli contestuali al posto dei dialoghi (tutte le impostazioni conservate); fogli trickplay scaricati in anticipo solo su disco, uno alla volta (`PlaybackViewModel.prefetchTrickplay`); un solo pulsante Salta (`personal/SkipButton.kt`, al posto di `SkipSegmentButton`, che resta inutilizzato; compare solo a video visibile, mai sopra il caricamento); secondi saltati, icona di pausa, caricamento (dopo 400 ms), errore e informazioni di debug con componenti propri (`personal/`; i file upstream restano intatti e inutilizzati dal player); coda completa in un pannello, anche con episodi e film precedenti (`PlaylistCreator`, `PlaybackViewModel`); ricerca sottotitoli in un pannello; aspetto del 26 dicembre 2026 (voce 15); la barra non riceve il focus e il salto si fa da Play/Pausa; schermata di pausa con logo dopo 2 s; scorrimento veloce come su Netflix (180 s al secondo, tutte le anteprime una dopo l'altra in un riquadro fisso); Up Next con thumbnail (serie) o poster (film), countdown a riempimento, Cinematic Expand per le serie, dissolvenza di 400 ms per i film (definitive); informazioni tecniche dai dati reali; "Successivo" solo se esiste; niente pulsanti di salto; barra **senza pallino/playhead** (da preservare); breve pressione = solo salto, lunga = scrubbing con filmstrip che non riprende da solo; Back in pausa mostra il solo fotogramma; in pausa l'overlay non si nasconde da solo; Up Next senza intestazione e con anteprima non interattiva; preferenza "D-pad seek mode" di upstream (stesse scelte, testi, posto e valori salvati) con disegno proprio (`personal/DpadSeekPreview.kt`; i file upstream `DpadSeekOverlay` e `TrickplayPreview` restano eliminati).
- **Impatto sul merge**: a differenza delle altre voci tocca pesantemente file upstream ed elimina sette file di `ui/playback/overlay/` (oltre ai dialoghi di `PlaybackDialog.kt`): aspettarsi conflitti.
- **Rimozione**: solo su richiesta del proprietario.

## 9. Redesign dell'interfaccia: base comune, scheda film e scheda serie (fasi 1–3)

- **Scopo**: una sola struttura e un solo stile per Home, schede film e serie e Scopri, coerenti con il player. Lavoro per fasi su `feature/app-ui-redesign` (da `feature/playback-ui-redesign` @ `cb6346cd`).
- **Stato**: le schede nuove di film e serie si attivano con **Avanzate, Interfaccia, Nuova interfaccia**, spenta di default; spenta, l'app è quella di prima. Le librerie sono la voce 10; Home e Scopri non usano ancora questi componenti.
- **Scheda film** (anche `VIDEO` e `MUSIC_VIDEO`): in `ui/redesign/` `NewInterface` (impostazione e scelta della pagina), `MovieScreen` (dati e finestre, riusa `MovieViewModel`; ricalca `MovieDetails()`: **ricontrollarlo quando upstream cambia quella funzione**), `MovieContent`, `MovieRows` (stesse immagini, proporzioni e misure delle schede upstream: **tenerle allineate**), `ContextMenuPanel`, `FocusMemory`, `StreamBadges`. I tasti si vedono solo per il titolo aperto (regola del proprietario). Persone 2:3 alte 172 dp in tutta la nuova interfaccia, iniziali se manca la foto (scelta del proprietario); almeno 16 dp tra le righe. Regole di prestazione della sezione 7.1 del mandato nella base comune (fondale dopo 250 ms, chiavi nelle liste, racconto dopo 120 ms) con test in `PerformanceTest`. Il focus delle schede è un contorno bianco di 3 dp attorno alla sola immagine (`ui/redesign/FocusOutline.kt`, `Modifier.focusOutline`, riusabile: va messo su qualcosa che non ritaglia, con 3 dp liberi intorno); tasti e pannelli restano a riempimento. Con «Nuova interfaccia» serie ed episodi sono una pagina sola (`SeriesScreen`/`SeriesContent`/`SeriesPageViewModel`, al posto di `SeriesDetails` e `SeriesOverview`, che restano per l'interfaccia attuale): stagioni come linguette comuni (`FocusTabs`, aperte dal focus, animazione in `TabMotion`, tempi in `Motion.kt`) sopra gli episodi, righe di schede spostate sotto il focus (`FocusRow`: tutte le righe nuove), comandi sempre della serie, una riga persone (4 attori della stagione, poi tutti quelli dell'episodio scelto) e una riga extra (serie e stagione). Le azioni di `SeriesPageViewModel` rispecchiano quelle di `SeriesViewModel`: **tenerle allineate**. `ContextMenu.ForBaseItem` ha in più `extraItems` («Vai a Scopri», «Trama e informazioni»). Eccezione voluta dal proprietario: le persone non hanno il contorno ma una base bianca che comprende nome e ruolo (`Modifier.focusBase`), e sulla riga delle persone il racconto in alto resta quello del titolo aperto. Al posto della riga «Collezioni» c'è una riga per ogni collezione (`CollectionRows`, richiesta propria: film e serie, senza il titolo aperto, al massimo 25, ordine come `PlaylistCreator`: **tenerli allineati**), con «Apri collezione» come ultima scheda. Il logo, se esiste, compare senza passare dal testo (testo solo se fallisce o dopo 1,5 s); i loghi vicini sono caricati in anticipo (`Logos`). `app/src/main/baseline-prof.txt` (nuovo, fuori da `personal/` perché lo richiede AGP): profilo scritto a mano, da controllare se upstream ne aggiunge uno.
- **File upstream toccati**: `ui/nav/DestinationContent.kt` (scelta della pagina), `ui/nav/ApplicationContent.kt` (menu della nuova interfaccia), `ui/components/ContextMenu.kt` (le due liste principali passano da `ContextMenuPopup`), `ui/components/Dialogs.kt` (`DialogItem.label`), `preferences/AppPreference.kt` (voce), `proto/WholphinDataStore.proto` (`InterfacePreferences.new_interface = 100`: non rinumerare), stringhe in `personal/res/values*/`. `MovieDetails.kt` è intatto.
- **Differenza di funzioni nella pagina nuova**: Elimina è nel pannello Altro (stessa conferma e permesso); senza trailer il tasto non compare.
- **File nuovi**:
  - `app/src/main/java/.../ui/redesign/`: `RedesignTokens` (solo i valori che il player non ha, il resto viene da `PlayerTheme`), `LiftLayout` e `LiftMetrics` (racconto, comandi, righe che si sollevano), `Story` (logo o titolo, trama, dati, badge), `ResumeButton`, `ActionKeys` (tasti squadrati generici, da usare in tutta l'app al posto della capsule), `DetailControls` (comandi film per `ActionKeys`), `MediaCard`/`MediaRow`. Lo sfondo è quello di Wholphin (`ui/nav/Backdrop.kt`).
  - `app/src/debug/.../ui/redesign/RedesignPreview.kt`: anteprime con dati di esempio, escluse dalle build release.
  - `app/src/testDebug/.../ui/redesign/`: navigazione col telecomando e calcolo del sollevamento. Schermate con `REDESIGN_SHOTS=<cartella>`, fotogrammi per il video con `REDESIGN_FRAMES=<cartella>`.
  - `personal/res/drawable/personal_ic_{favorite,favorite_filled,watched,trailer,versions,more}.xml`.
- **Scelte**: tasti separati e squadrati al posto della capsule (decisione del proprietario), con i soli comandi disponibili e l'attivo riempito con l'accento; il sollevamento sposta soltanto ciò che è già disposto; il titolo compatto ha altezza fissa; la forma della scheda non decide cosa fa OK; le misure delle schede sono quelle dell'app e le preferenze salvate non vengono toccate; se la riga non entra sotto il racconto compatto si tolgono prima la trama e poi i dati, mai la scheda; lo sfondo è quello originale di Wholphin, per aspetto e comportamento (decisione del proprietario, 24 dicembre 2026): l'immagine precedente sparisce al primo spostamento, restano i colori, e in `services/BackdropService.kt` (upstream) la richiesta superata viene annullata, così per i titoli di passaggio non si scarica nulla; lo stesso per le valutazioni di Scopri (`ui/discover/SeerrDiscoverPage.kt`); sul focus bianco l'avanzamento di Riprendi usa l'accento solo se ha contrasto di almeno 3:1, altrimenti il colore scuro; il titolo grande scende da 66 a 44 sp prima di troncarsi; il titolo di una riga è intero o fuori schermo.
- **Correzioni dalla prova su Fire TV (24 dicembre 2026)**, dettagli in `personal/docs/app-ui/correzioni-prova2.md`: Back non esce mai dalla Home; menu in tre gruppi (principali, Librerie, Altro) sospeso sopra la pagina; nome della sezione con l'icona del menu; contenuti in evidenza come prima riga della Home, interruttore "Contenuti in evidenza" (`InterfacePreferences.home_featured_hidden = 101`, salvato al contrario: non rinumerare). File di upstream toccati in più: `preferences/AppPreference.kt` (voce), `proto/WholphinDataStore.proto`, `ui/UiConstants.kt` (genere nei campi delle righe Home), `services/BackdropService.kt`, `ui/discover/SeerrDiscoverPage.kt`.
- **Rapporti di fase**: `personal/docs/app-ui/` (aggiunti con `git add -f`, perché `docs/` nel `.gitignore` di upstream copre anche quel percorso).
- **Non verificato**: dati, immagini e logo da un server vero, tasto tenuto premuto su un telecomando, prestazioni, qualunque dispositivo reale. Dettaglio in `personal/docs/app-ui/fase2.md` e, per collezioni, focus e scheda serie, in `fase3.md` (con la tabella delle funzioni).
- **Rimozione**: eliminare le cartelle e le icone elencate e annullare le modifiche ai file upstream; il campo proto 100 va lasciato riservato.
- **Menu e margini (fase 4, 24 dicembre 2026)**: con "Nuova interfaccia" la colonna di icone non c'è più. `ui/redesign/menu/` (`MainMenuPage`, `MainMenuPanel`) usa `NavDrawerViewModel` e mostra le stesse voci in un pannello di 240 dp sopra la pagina, in una finestra propria: il focus della pagina resta dov'era. Si apre con ← dal bordo (mai tenendolo premuto), con Back in Home (il secondo esce) e dal nome della sezione (`ui/redesign/SectionName.kt`, comune anche alle librerie); si chiude con → o Back. Il contenuto ha tutto lo schermo: 48 dp nelle pagine di film e serie (`LocalStartMargin`), 32 per lato nelle librerie (che ne hanno 16 interni), 48 a sinistra e 16 a destra nelle altre.
- **Ritocchi alla serie (fase 4)**: accanto alla stagione resta solo il cuore dei preferiti (niente numero dei non visti), il nome è sul margine della pagina e il cuore si aggiorna senza ricaricare gli episodi.
- **Mai episodi o stagioni sfusi (fase 4, decisione del proprietario, diversa da Wholphin)**: con "Nuova interfaccia", nelle righe di aggiunti e usciti di recente, suggerimenti, filtro, contenitore ed endpoint personalizzato (e nei loro "Vedi altro") ogni episodio o stagione è sostituito dalla sua serie, una volta per riga, al posto dell'elemento più recente. Le serie si chiedono insieme; una riga chiede al più 3 volte per tornare al suo limite; un episodio senza serie resta. Se la richiesta delle serie fallisce la riga è in errore. Continua a guardare e Prossimi episodi tengono l'episodio più recente di ogni serie. Escluse: playlist, registrazioni, programmi TV, preferiti di tipo stagione o episodio; i canali della Fire TV non cambiano. Test: `SeriesGroupingTest`.
- **Home (fase 4)**: con "Nuova interfaccia" la Home è `ui/redesign/home/` (`HomeRoute`, `HomeScreen`, `StoryRows`, `StoryRow`, `FocusedStory`). Usa `HomeViewModel` come quella di Wholphin (`HomePage.kt`, intatta): stesse righe, ordine, contenuti, misure, immagini, titoli, azioni, menu Altro e indicatori. Cambiano la disposizione (nome della sezione, racconto della scheda con il focus, riga attiva a circa 286 dp, fondale a tutto schermo) e il movimento. Con schede alte la riga sale e il racconto si riduce (prima la trama, poi i dati), mai la scheda. Al ritorno da un'altra pagina e negli aggiornamenti il focus segue la stessa scheda, o la più vicina. `StoryRows` prende gli stessi ingressi di `HomePageContent`, per le pagine con le stesse righe. Differenze volute: il fondale parte dopo 180 ms di focus fermo; sulle schede degli episodi il visto sta accanto al numero. Test: `HomeRowsTest`.

## 10. Redesign dell'interfaccia: librerie, raccolte e playlist (fase 5)

- **Scopo**: le librerie nello stile delle schede nuove, senza cambiare cosa mostrano o come si comportano.
- **Stato**: con «Nuova interfaccia»: librerie di film, serie, generiche e filtrate, Preferiti, Vedi altro, elenco completo, Generi, Studi, pannelli Filtri, Ordina, Vista. E raccolte, elenco delle playlist e playlist video. Playlist musicali, musica, foto e Live TV sono quelli di prima (ricerca, persone e Scopri: voce 11 e successive).
- **File**: nuovi in `ui/redesign/library/`, test in `app/src/testDebug/.../ui/redesign/library/`, icone `personal_ic_{filter,sort,view,play_all,surprise}.xml` e stringhe in `personal/res/`. Di upstream sono toccati `ui/nav/DestinationContent.kt` (scelta della pagina) e `ui/components/CollectionFolderView.kt`: `loadResults` annulla la richiesta precedente, altrimenti una risposta vecchia arrivata per ultima sostituiva i risultati giusti (test in `CollectionFolderViewModelTest`; si può togliere quando upstream fa lo stesso). Riusati senza modifiche `CardGrid`, `CollectionFolderList`, `ItemCardImage`, i ViewModel di Preferiti, Generi, Studi e griglie.
- **Ritocchi**: etichetta dei tasti nascosta con il pannello aperto, fondo dei pannelli al 99%, pannelli allineati ai tasti, contatore come piccola etichetta temporanea (`CardGrid` ha il parametro `showFooter`, acceso di default), «Azzera filtri» come prima voce e con OK tenuto premuto sul tasto Filtri. Nel player: la spunta dei pannelli ha il colore del testo (`PlayerPanel.kt`, con il nuovo campo `PanelRow.endIcon`) e il tasto Sottotitoli non usa mai lo stato attivo (`PlaybackOverlay.kt`).
- **Raccolte e playlist (blocco 2)**: `LibraryCollection.kt` e `LibraryPlaylist.kt`, sugli stessi ViewModel di `CollectionDetails` e `PlaylistDetails`; nessun file upstream in più oltre a `DestinationContent.kt`. OK su una voce di playlist apre la scheda e Play riproduce da lì, come nell'app. Da tenere allineati a `detail/collection/`, `PlaylistDetails.kt` (riproduzione, menu, opzioni di vista predefinite) e `PlaylistViewModel.determineMediaType`.
- **Margini nel menu**: `ui/redesign/menu/MainMenuScaffold.kt` dà tutta la larghezza a raccolte e playlist e tratta l'elenco delle playlist come una libreria; i margini della pagina playlist li mette `PlaylistPage` (quelli di prima per le musicali).
- **Tasti**: ordine Ordina, Filtri, Vista, poi gli altri. Durante un ricaricamento restano tasti e conteggio dell'ultimo risultato, e Riproduci, Casuale, Sorprendimi ignorano la pressione.
- **Ricaricamenti e nome**: finché i risultati non arrivano, le pressioni sui posti dell'elenco sono ignorate. Nelle pagine del menu il titolo è `SectionName` (OK apre il menu).
- **Da tenere allineato**: `LibraryModel`, `LibraryTabs`, `LibraryPages` e `LibraryBody` ricalcano `CollectionFolderView`, `CollectionFolderMovie`, `CollectionFolderTv`, `CollectionFolderGeneric`, `FavoritesPage`, `HomeRowGrid`, `ItemGrid`, `GenreCardGrid`, `StudioCardGrid`: a ogni sync riportare le novità di quei file (schede, filtri, azioni, condizioni). Il pannello Vista legge le voci da `ViewOptions.buildGridOptions`/`buildListOptions`: una voce nuova compare da sola se è di un tipo già gestito.
- **Dettagli, differenze e non verificato**: `personal/docs/app-ui/fase5.md`.
- **Rimozione**: eliminare i file elencati e annullare le righe in `DestinationContent.kt`; la correzione di `loadResults` è indipendente e può restare.

## 11. Redesign dell'interfaccia: ricerca e persone (fase 6)

- **Scopo**: ricerca e pagina di una persona nello stile nuovo, senza mai mostrare un episodio da solo.
- **Stato**: con «Nuova interfaccia»; spenta, restano `SearchPage` e `PersonPage`. Gli episodi trovati, o in cui compare la persona, diventano la loro serie (regola in `ui/redesign/search/EpisodeGrouping.kt`). Le due finestre di opzioni della ricerca sono un pannello solo, con gli stessi valori salvati.
- **File**: nuovi in `ui/redesign/search/` e `ui/redesign/person/`, test nelle stesse cartelle di `app/src/test` e `app/src/testDebug`, `personal/res/drawable/personal_ic_mic.xml`, `personal/res/values*/personal_search_strings.xml`. Di upstream: `ui/nav/DestinationContent.kt` (righe Search e PERSON), `ui/components/VoiceSearchButton.kt` (`VoiceSearchOverlay` internal), `ui/search/SearchViewModel.kt` (una ricerca nuova annulla la precedente; l'errore di Seerr diventa un messaggio; vale anche per la schermata vecchia, test in `SearchViewModelRaceTest`, si può togliere quando upstream fa lo stesso).
- **Da tenere allineato**: `SearchModel` e `SearchContent` ricalcano `SearchPage`, `PersonContent` ricalca `PersonPage`: a ogni sync riportare le novità (tipi cercati, opzioni, righe, condizioni).
- **Dettagli e non verificato**: `personal/docs/app-ui/fase6-ricerca.md`.
- **Rimozione**: eliminare i file nuovi e annullare le righe nei file upstream; la correzione di `SearchViewModel` è indipendente.

## 12. Redesign dell'interfaccia: Scopri (fase 6)

- **Scopo**: pagina principale di Scopri, «Mostra altro», scheda film, scheda serie, pagina persona e richiesta nello stile nuovo, con le stesse funzioni e condizioni.
- **Stato**: con «Nuova interfaccia»; spenta, restano le schermate di `ui/detail/discover/`, non modificate. Differenze volute da Wholphin: un tasto principale con testo secondo lo stato; per le serie richieste o in arrivo il tasto apre il pannello; la richiesta è un pannello a destra; Annulla ed Escludi chiedono conferma. Correzioni di difetti di upstream, valide anche con l'impostazione spenta: tipo giusto negli esclusi di Seerr; il genere di «Mostra altro» non è più sostituito dai filtri salvati; filtri, ordine e ricerche superati non sovrascrivono i nuovi.
- **File**: nuovi in `ui/redesign/discover/`, test in `app/src/testDebug/.../ui/redesign/discover/`, icone `personal_ic_{request,pending,open,excluded,cancel_request}.xml`, testi `personal_discover_*`. Di esistenti: `ui/nav/DestinationContent.kt` (righe di `DiscoveredItem`, `Discover`, `DiscoverMoreResult`), `ui/redesign/menu/MainMenuScaffold.kt` (tutta larghezza), `ui/detail/discover/{DiscoverUtils,DiscoverMovieViewModel,DiscoverSeriesViewModel}.kt`, `ui/discover/{DiscoverRequestGrid,DiscoverSearchPage}.kt`.
- **Da tenere allineato**: `DiscoverStatus`, `DiscoverScreens` e `DiscoverPanels` ricalcano `ExpandableDiscoverButtons`, `DiscoverMovieDetails`, `DiscoverSeriesDetails`, `DiscoverPersonPage`, `RequestMovie` e `RequestSeasons`; `DiscoverMain`, `DiscoverRowsTab`, `DiscoverGrid` e `DiscoverFilterPanels` ricalcano `ui/discover/`, la Home nuova e i pannelli delle librerie.
- **Dettagli, scelte da confermare e non verificato**: `personal/docs/app-ui/fase6-scopri.md`.
- **Rimozione**: eliminare i file nuovi e annullare le righe nei file esistenti; le correzioni si tolgono quando upstream fa lo stesso.

## 13. Redesign dell'interfaccia: Consigliati nelle librerie di film e serie

- **Scopo**: la scheda Consigliati con l'aspetto della Home (`StoryRows`), sotto le schede della libreria, con le stesse righe, «Vedi altro», menu e Play.
- **Stato**: con «Nuova interfaccia»; spenta, nulla cambia. Fondale a tutto schermo solo in questa scheda. Nelle serie mai episodi sfusi: aggiunti e usciti di recente mostrano la serie una volta sola (`SeriesGrouping`), anche in «Vedi altro»; Continua a guardare e Prossimi episodi tengono l'episodio, una scheda per serie.
- **File**: nuovi `ui/redesign/recommended/RecommendedScreen.kt`, `services/personal/RecommendedSeries.kt` e i loro test. Di upstream: `ui/components/RecommendedContent.kt` (aggancio del raggruppamento), `RecommendedMovie.kt` e `RecommendedTvShow.kt` (righe accessibili), `ItemGrid.kt` (`ItemGridViewModel`: raggruppamento in «Vedi altro», una dipendenza in più). Del redesign: `LibraryTabs.kt` (solo la scelta del contenuto).
- **Da tenere allineato**: `RecommendedScreen` ricalca `RecommendedContent`.
- **Dettagli**: `personal/docs/app-ui/consigliati.md`.
- **Rimozione**: eliminare i file nuovi e annullare le righe nei file esistenti.

## 14. Redesign dell'interfaccia: impostazioni, accesso e finestre (fase 7)

- **Scopo**: impostazioni, scelta di server e utente, PIN, accesso e finestre comuni nello stile nuovo, con le stesse voci e funzioni.
- **Stato**: con «Nuova interfaccia»; spenta, restano le schermate di prima. Musica, Live TV, foto e player tengono le loro finestre.
- **File**: nuovi in `ui/redesign/{settings,setup,dialogs}/` con i test. Di esistenti: `ui/nav/DestinationContent.kt`, `MainContent.kt`, `ui/redesign/menu/MainMenuScaffold.kt`, un ramo in testa alle finestre di `ui/components/{Dialogs,ErrorMessage}.kt` e `ui/detail/PlaylistList.kt`, il menu musicale di `ContextMenu.kt` (resta com'è).
- **Da tenere allineato**: le pagine nuove ricalcano `PreferencesContent` e le pagine collegate, `SwitchUserContent`, `SwitchServerContent`, `SetPinFlow` e `SeerrDialog`.
- **Dettagli e non verificato**: `personal/docs/app-ui/fase7-impostazioni.md`.
- **Rimozione**: eliminare i file nuovi e annullare i rami e le righe nei file esistenti.

## 15. Nuovo stile: caratteri, sfondo, focus, Home, film, serie, menu e player

- **Scopo**: aspetto approvato dal proprietario il 26 dicembre 2026. Dal 28 dicembre vale anche per librerie, pannelli, raccolte, playlist, Scopri, ricerca, persone e finestre. **Dove contraddice le voci 8–14 sull'aspetto vale questa.**
- **Stato**: le pagine solo con «Nuova interfaccia»; il player sempre, solo nell'aspetto. Musica, Live TV e foto invariati. Nessuna impostazione, chiave salvata o valore predefinito cambiato.
- **Sostituisce**: tasti squadrati `#555555` nelle schede e nel player, accento sulle funzioni attive e sull'avanzamento, contorno di 3 dp, base bianca delle persone, fondale originale di Wholphin in Home, film e serie, menu sospeso con icone e titoli dei gruppi.
- **File nuovi**: in `ui/redesign/` `NewLook` (caratteri, fondo, `OriginalLook`), `PageBackdrop` (sfondo a tutto schermo e velo), `NamedKeys` (tasti con nome), `CardMarks` (il segno delle schede), `TitleData` (riga dei dati), `ItemDetails` (riga dati di prima, per le librerie); `personal/res/font/`, `personal/res/raw/` (licenza e `personal_keep.xml`), `personal_ic_watched_filled.xml`, testi `personal_key_*`, `personal_time_*`. Test: `PageBackdropTest`, `TitleDataTest`, `Stage` (paesaggi finti per le schermate).
- **File upstream toccati**: `services/BackdropService.kt` (`wanted`, `fullScreen`), `ui/nav/ApplicationContent.kt` (fondo e aspetto della pagina), `ui/cards/ItemCardImage.kt` (segni, solo nel nuovo aspetto), `ui/components/ContextMenu.kt` (`onPage`: niente Riproduci doppio e «Trama e informazioni» nel pannello Altro), `ui/data/ItemDetailsDialogInfo.kt` (frase, regia, durata residua).
- **Correzioni dopo la prova su Fire TV (27 dicembre 2026)**: scorrimento costante, copertine in anticipo, sfondo che lascia i suoi colori, una sola ombra del menu, pagine più in alto, Cast in Altro, Dettagli sotto Riproduci, Play/Pausa tondo. File nuovi: `ImageQueue` (anticipo e precedenze delle immagini), `CastPanel`; test `HomeImagesTest`. File upstream toccati: `ui/CoilConfig.kt` (ascoltatore delle immagini) e `ui/components/ContextMenu.kt` (`firstItems`). Cause, misure e non verificato: `personal/docs/app-ui/nuovo-stile-correzioni.md`.
- **Altezze, tasti lunghi e tre aggiunte (27 dicembre 2026)**, rapporto `personal/docs/app-ui/evidenza-e-menu.md`:
  - **Trama nelle righe** di film e serie, come in Home (`RowPlaces.OfATitle`). File upstream toccato: `ui/detail/movie/MovieViewModel.kt` (genere nei campi di Simili).
  - **«Contenuti in evidenza» è una pagina di impostazioni** (`ui/redesign/settings/FeaturedSettingsPage.kt`, filtri e richieste in `ui/redesign/home/FeaturedFilters.kt`). L'interruttore salvato è quello di prima (campo 101); i filtri stanno in `KeyValueService`, uno per utente e server, chiave `<utente>_featured_<server>`. Con i valori predefiniti, o cambiando solo il numero di titoli, la Home fa ciò che faceva. File upstream toccati: `ui/nav/Destination.kt` (`FeaturedSettings`), `ui/nav/DestinationContent.kt`, `preferences/AppPreference.kt`. Test: `FeaturedFiltersTest`, `FeaturedSettingsTest`, `HomeRowsTest`.
  - **☰ come OK tenuto premuto** (`ui/redesign/MenuKey.kt`), solo con «Nuova interfaccia». File upstream toccati: `MainContent.kt`, `ui/components/Dialogs.kt` (`DialogPopup`). Test: `MenuKeyTest`. **Dal 31 dicembre 2026**: sulle pagine con il menu principale ☰ apre sempre quello, tranne sugli episodi della scheda di una serie (`mainMenuKey`, `keepsMenuKeyForItsMenu` in `EpisodeRow.kt`); «Scopri» nel menu ha la bussola (`personal_ic_compass.xml`, al posto di `personal_ic_discover.xml`). Dettagli in `DESIGN_SYSTEM.md`, «Tasto ☰».
  - **Stella per le librerie di animazione** (31 dicembre 2026): `ui/redesign/menu/AnimationLibraries.kt` (nuovo), `MenuIcons.kt`, `MainMenuScaffold.kt`, chiamata in `home/HomeScreen.kt`; dati in SharedPreferences `personal_menu_icons` (nessun campo proto). Test: `AnimationLibrariesTest`, `MainMenuTest`. *Rimozione*: con la nuova interfaccia.
- **Perfezionamenti dopo la prova su Fire TV (27 dicembre 2026)**, rapporto `personal/docs/app-ui/perfezionamenti.md`. Dove contraddice ciò che precede vale questa voce:
  - **File nuovi** in `ui/redesign/`: `PageTheme`, `MenuBeside`, `FormField`, `StartLoading`, `settings/SettingsBackTo`, `settings/ValueRow`, con i test. Campo proto nuovo: 102 `page_theme` (100 e 101 invariati).
  - **File upstream toccati**: `MainActivity.kt` e `MainContent.kt` (solo l'aspetto del caricamento), `ui/components/CircularProgress.kt` (cerchio del player dentro `NewLook`), `ui/playback/PlaybackPage.kt` (`skipFade`), `ui/detail/PlaylistList.kt` (il fondo della finestra delle playlist segue il tema), `WholphinDataStore.proto`.
  - **Colore secondario** è il nome, solo nella nuova interfaccia, dell'impostazione di upstream per il tema; valori e chiave invariati. **Tema applicazione** è solo nostra.
- **Comandi del player (27 dicembre 2026)**, rapporto `personal/docs/app-ui/player-comandi.md`. Vale sempre, anche con «Nuova interfaccia» spenta. File nuovi: `ui/playback/personal/{LonePlayKey,ControlsMotion}.kt`; tolto `PauseBadge.kt`. File upstream toccati: `PlaybackPage.kt` (OK, tasti Pausa e Play, icona), `PlaybackKeyHandler.kt` (`onOk`, nullo nella musica, che resta com'era), `overlay/PlaybackOverlay.kt`. Test in `PlaybackPageInteractionTest`. Icone di avanti e indietro ridisegnate in `personal/SkipSeconds.kt` (proposta A), test in `SkipSecondsTest`.
- **Scorrimento verticale (28 dicembre 2026)**, rapporto `personal/docs/app-ui/scorrimento-verticale.md`. Un solo movimento tra le righe, velocità costante a tasto tenuto, righe pronte prima che servano, lavoro pesante solo a pagina ferma. File nuovi in `ui/redesign/`: `PageScroll`, `RowPrefetch`; test `VerticalScrollTest`, `RowPrefetchTest`, banco `ScrollBench`. Nessun file upstream toccato.
- **Librerie, playlist, Scopri, ricerca, persone e finestre (28 dicembre 2026)**, rapporto `personal/docs/app-ui/stile-altre-pagine.md`:
  - **File nuovi** in `ui/redesign/`: `search/VoicePanel`, `settings/InfoPages` (licenze e aggiornamento); in `dialogs/PlaylistPanels` anche «Aggiungi a playlist» e «Riproduci come?». Tolto `ResumeButton`; di `ActionKeys` resta solo il dato `ActionKey` (`ActionKey.kt`), usato da `NamedKeys`.
  - **File upstream toccati**, sempre con un ramo per la nuova interfaccia: `ui/detail/PlaylistList.kt` (sostituisce le modifiche precedenti alla stessa finestra), `ui/detail/PlaylistDetails.kt` (`ConfirmMediaTypeDialog`), `ui/detail/DebugPage.kt`, `ui/setup/InstallUpdatePage.kt`, `services/BackdropService.kt` (`submitColors`: solo i colori, per le persone).
  - **Player**: `PlayerPanel.kt` ha in più `parent`, `PanelRow.chosenValue`, `PanelRow.faint` e `PanelList.takeFocus`, facoltativi: i pannelli del player non cambiano.
  - **Da tenere allineato**: `PlaylistPanel` ricalca `PlaylistDialog`, `VoicePanel` ricalca `VoiceSearchOverlay`, `LicenseContent` e `UpdateContent` ricalcano `LicenseInfo` e `InstallUpdatePage`.
- **Episodi e stagioni aperti da soli (28 dicembre 2026, decisione del proprietario)**: con «Nuova interfaccia» non hanno una pagina propria. `ui/redesign/SeriesPlace.kt` li legge dal server, perché chi li apre può non avere tutti i dati (`IntentService`, `BaseItem.destination()`), e mostra la scheda della serie su quella stagione e quell'episodio; se manca la stagione cerca l'episodio nella serie, se non lo trova apre comunque la serie. Un episodio senza serie usa `MovieScreen`, con il proprio nome e senza righe di episodi sfusi né di Scopri (cercherebbe un'altra serie); una stagione senza serie mostra un messaggio. Tutto avviene nella stessa destinazione: nella cronologia c'è una pagina sola e Indietro torna a quella di partenza. Spenta, restano `EpisodeDetails` e il testo di Wholphin per le stagioni. File upstream toccato: `ui/nav/DestinationContent.kt` (rami `EPISODE` e `SEASON`). Test: `SeriesPlaceTest`.
- **Nove correzioni dopo la prova su Fire TV (28 dicembre 2026)**:
  - **Player** (`personal/SeekGate.kt`, `PlaybackPage`, `PlaybackOverlay`): prima del primo fotogramma di ogni elemento nessun tasto salta.
  - **Menu** (`MenuBeside.kt`): quelli aperti da un tasto possono coprire i testi e usare tutta l'altezza; quelli di una scheda hanno almeno 340 dp. Nessun giro continuo in `ContextMenuPanel` e `CastPanel`.
  - **Persone** (`PersonContent.onTold`, `PersonScreen`): sfondo del titolo con il focus.
  - **Sfondi** (`BackdropRequest.kt`; file upstream `CoilConfig.kt`, `BackdropService.kt`): errori nel log (id, misure, durata, codice o tipo di errore, mai indirizzi), attesa di 30 s solo per gli sfondi, due nuovi tentativi se il titolo è ancora quello, immagini chieste in JPEG. Un errore 4xx non si ripete.
  - **Cast** (`CastPanel`, `SeriesPageData`, `SeriesPageViewModel`): «Cast» nel menu dell'episodio e cast della stagione in Altro, legati al loro id (`PeopleOf`); tolti `MAIN_CAST`, `seriesCast` ed `EpisodePeople`.
  - **Menu upstream** (`ContextMenu.ForBaseItem.showGoToSeries`, predefinito `true`): `false` solo per episodi e stagioni nella scheda della loro serie.
  - **Musica tema** (`ThemeSongPlayer.kt`, difetto di upstream): il volume massimo è 0,75, non 75. Da togliere quando upstream lo corregge.
- **Regole e misure**: [`personal/docs/DESIGN_SYSTEM.md`](personal/docs/DESIGN_SYSTEM.md). **Rapporto, scelte e non verificato**: `personal/docs/app-ui/nuovo-stile.md`.
- **Rimozione**: solo su richiesta del proprietario; i commit sono separati per argomento.

## 16. Correzioni agli aggiornamenti ufficiali del 22–23 dicembre 2026

- **Password di Seerr** (`SeerrServerRepository.kt`, difetto di `33b7acc9`): l'accesso con utente e password passava la password appena scritta a `decrypt`, che su un testo in chiaro restituisce nulla, quindi a Seerr arrivava una password vuota. Ora arriva quella scritta; salvata resta cifrata. *Rimozione*: quando upstream lo corregge.
- **Chiave delle credenziali** (`CipherUtils.kt`): la creazione è sincronizzata, perché al primo avvio l'app e i lavori in background potevano creare due chiavi e perdere un token appena cifrato; se la chiave esiste ma non è più leggibile, cifrando se ne crea un'altra, altrimenti non si potrebbe più accedere. *Rimozione*: quando upstream copre entrambi i casi.
- **«Riproduci» per album e brani** (`onClickPlayMusic`): collegato in `HomeScreen`, `RecommendedScreen`, `LibraryPlaylist`; le griglie delle librerie lo hanno da `ContextMenuUtils`. Non nelle raccolte: lì nemmeno l'originale lo offre.
- **Test**: `data/CredentialsTest` (token in chiaro, cifrato, non decifrabile, primo avvio con più thread, password di Seerr), `SetupTest.aTokenWhichIsRefusedOrLostLeadsToTheLogin`; `ContextMenuMusicPlayTest` di upstream ha in più `onDismiss`, parametro del nostro menu.

## 17. Correzioni a difetti dell'originale e testi delle impostazioni (28 dicembre 2026)

Issue e pull request sono di `damontecres/Wholphin`.

- **Coda leggera** (issue 2393): la coda chiedeva fino a 100 elementi con versioni, tracce, capitoli e trickplay; su un server lento superava il limite di tempo e non c'era un episodio successivo. Ora `PlaylistCreator` chiede `QueueItemFields` (trama e proporzioni dell'immagine) per episodi, precedenti, raccolte e playlist; se fallisce, l'errore va nel log e si riprova **una volta** con 25 elementi (`Playlist.RETRY_SIZE`). `PlaybackViewModel.complete` legge l'elemento intero quando sta per partire; `prepareNextItems` legge in anticipo solo il successivo, perché la schermata del prossimo episodio ne mostra la qualità e deve restare uguale. Se un elemento non si legge dopo due tentativi compare l'errore, senza saltare tutta la coda. Se la coda fallisce due volte, il video in corso continua. Anche `PlayExternalPage.kt`. *Rimozione*: quando upstream non chiede più i campi pesanti per tutta la coda; verificare che la schermata del prossimo episodio mostri ancora risoluzione e audio.
- **Tracce rinumerate** (issue 2029, PR 2030): Jellyfin mette per primi i sottotitoli esterni, quindi uno nuovo sposta i numeri di tutte le tracce, e la scelta salvata era un numero. `services/SavedTracks.kt` salva anche quale traccia è (interna o esterna, posizione, lingua, titolo, codec, canali, nome del file) in `personal_saved_tracks`, fuori dal database: nessuna modifica allo schema Room. `StreamChoiceService` cerca quella traccia; se non c'è più, sceglie come se non fosse stato scelto nulla. Dalla PR 2030, riscritta per il nostro `changeStreams`: se il server risponde con numeri diversi da quelli dell'elemento, si traducono e si chiede di nuovo una sola volta. La scelta ricordata per la serie usa già la posizione, non il numero: non era toccata dal difetto. *Limiti*: una scelta salvata prima di questa versione e già spostata non si può riconoscere, va rifatta una volta; il ritardo dei sottotitoli resta salvato per numero. *Rimozione*: la parte in `changeStreams` quando la PR 2030 o equivalente è unita; `SavedTracks` solo se upstream corregge anche le scelte salvate in una sessione precedente.
- **Ricerca vocale** (issue 2401): in `VoiceInputManager.kt` ogni sessione si chiude con il risultato o l'errore (`finished`); ciò che arriva dopo è ignorato. *Rimozione*: quando upstream ignora `onEndOfSpeech` dopo `onResults`.
- **Sottotitolo esterno mancante** (PR 2252): durante la transcodifica, se la traccia non si trova non si richiede più lo stesso video all'infinito; il tipo del sottotitolo viene dall'estensione dell'indirizzo. In più, solo nostro: se è il file del sottotitolo a dare errore, il video riparte una volta senza; in entrambi i casi un breve avviso (`player_subtitle_missing`). *Rimozione*: la prima parte quando la PR 2252 è unita; la seconda quando anche upstream fa partire il video senza sottotitolo.
- **Testi interi nelle impostazioni**: `LocalWholeTexts` in `PlayerPanel.kt`, acceso da `SidePanel` (spento per le playlist) e dal PIN aperto dalle impostazioni; senza limiti di righe `SettingsRow.kt`, `ValueRow.kt`, `SettingsLayout.kt`, `SettingsBackTo.kt`. *Rimozione*: non prevista.
- **Test**: `PlaylistCreatorTest`, `PlaybackViewModelTests`, `PlayExternalViewModelTest`, `SavedTracksTest`, `StreamChoiceServiceTest`, `TestSeriesTrackChoice`, `TestVoiceInputManager`, `WholeTextsItalianTest` e `WholeTextsEnglishTest` (aprono ogni riga e pannello delle impostazioni).

## 18. Funzioni dalle schede della guida (29 dicembre 2026)

Schede in [`personal/docs/GUIDA_FUNZIONI.md`](personal/docs/GUIDA_FUNZIONI.md). Nessuna è provata su TV.

- **B, «Riduci memoria video»**: interruttore nelle opzioni di ExoPlayer, spento di base (`reduce_video_memory = 100` in `PlaybackOverrides`). Acceso, `PlayerFactory` dà a ExoPlayer un `LoadControl` con 64 MB di dati in attesa; spento, il player è creato come prima. Vale dalla prossima apertura del player; MPV, player esterno e musica non cambiano. Idea dalla PR 2251, senza la scelta automatica né il suo numero di campo (15 è `avc_level`). Test: `ReduceVideoMemoryPreferenceTest`. *Rimozione*: quando upstream offre un'impostazione equivalente; mai riusare il campo 100.

- **A, riassunto «Solo se continuo la serie»**: quarta scelta di «Salta riassunti» (`preferences/SkipRecapChoice.kt`), salvata come `skip_recaps = ASK_TO_SKIP` più `skip_recap_when_continuing = 100` in `PlaybackPreferences`; le altre tre lo rimettono a `false`, e le preferenze salvate non cambiano. Il riassunto si salta da sé se, in questa apertura del player, è finito (fine del video o Up Next) l'episodio subito prima della stessa serie (`ui/playback/personal/ContinuingSeries.kt`); altrimenti compare il pulsante. Lo dimenticano «Precedente» e la scelta dalla coda; con l'ordine casuale non si salta mai. L'episodio finito sta solo in memoria. File upstream toccati: `PlaybackViewModel.kt`, `AppPreference.kt`, `AppPreferencesSerializer.kt`. Test: `PlaybackViewModelTests`, `ContinuingSeriesTest`, `SkipRecapPreferenceTest`. *Rimozione*: quando upstream offre la stessa scelta; mai riusare il campo 100.

- **D, sottotitoli sì/no**: tasto dopo «Sottotitoli» (`PlaybackAction.ToggleSubtitles`, `overlay/PlaybackOverlay.kt`), solo se il video ha sottotitoli. Spegnere equivale a «Nessuno» (per le serie vale per tutta la serie, per i film solo per il film). Accendere riprende, in ordine, i sottotitoli ricordati, la scelta normale dell'app (ignorando il «Nessuno» salvato), altrimenti apre il pannello. Si ricordano in `personal_saved_tracks`, chiave nuova `last/<utente>/<serie o film>` (`SavedTracks.lastSubtitle`), anche ciò che è scelto o spento dal pannello; «Solo forzati» è ricordato come tale. Le pressioni durante un cambio sono ignorate. Icona piena `personal_ic_subtitles_filled`. File upstream toccati: `PlaybackViewModel.kt` (nuovo parametro `SavedTracks`), `PlaybackPage.kt`, `PlaybackControls.kt`, `PlaybackOverlay.kt`, `ItemPlayback.kt`. *Limite*: scegliendo una traccia senza lingua, la scelta della serie non si aggiorna (come già dal pannello): se era «Nessuno», nell'episodio successivo restano spenti. Test: `PlaybackViewModelTests`, `SavedTracksTest`, `PlaybackPageInteractionTest`. *Rimozione*: quando upstream offre un interruttore equivalente.

- **C, sigle della stessa lingua**: `util/LanguageCodes.kt` (dalla PR 2384 di upstream) confronta `it`, `ita`, `it-IT`, `ger`/`deu`…
  - *Passo 1*: nome della lingua (`languageName`, tolta da `TrackSupport.kt`) e ordine delle liste di sottotitoli (`ui/components/Dialogs.kt`, `ui/playback/CurrentMediaInfo.kt`): prima la sigla identica, poi quella equivalente.
  - *Passo 2*: la scelta automatica delle tracce (`services/StreamChoiceService.kt`) e le tracce scelte a mano, compresa l'ultima ricordata dal tasto dei sottotitoli (`services/SavedTracks.kt`). A ogni passaggio la sigla identica viene prima; l'equivalente si cerca **solo se nessuna traccia ha quella identica**. L'ordine tra titolo, serie e preferenze non cambia e nessuna scelta salvata viene riscritta. Sigle assenti, `und` o sconosciute non equivalgono a nessuna lingua.
  - *Che cosa si nota*: in modalità Intelligente, con audio `ita` e preferenza `it`, i sottotitoli non compaiono più, perché la lingua è la stessa; dove la sigla era diversa da quella preferita ora si trovano tracce che prima venivano ignorate (audio preferito, sottotitoli, «Solo forzati»).
  - *Scelta voluta*: per una serie ricordata con sigla `ita`, una traccia `ita` vince su una `it` anche se quest'ultima è più adatta (per esempio completa invece che forzata), come prima.
  - Test: `LanguageCodesTest`, `EquivalentLanguageChoiceTest`; `SavedTracksTest`, `TestTrackSelection` e `TestSeriesTrackChoice` passano senza modifiche. *Rimozione*: quando la PR 2384 è unita, verificando l'ordine tra sigla identica ed equivalente; `SavedTracks.kt` resta da noi, la PR non lo conosce.

- **E, filtro librerie per lingua**: «Lingua audio» e «Lingua sottotitoli» nel pannello Filtra delle librerie di film e serie, solo nella nuova interfaccia (idea dalla PR 2363 di upstream). Gli elenchi vengono dal server (`Items/Filters2`); le sigle della stessa lingua (`it`, `ita`) sono una sola voce che le invia tutte, `und` è scartata, e senza lingue il filtro non compare. Più valori valgono «uno qualsiasi»; per le serie il server guarda gli episodi. Verificato nel sorgente di Jellyfin 12.4, **non su un server vero**. File: `data/filter/ItemFilterBy.kt`, `data/model/GetItemsFilter.kt` (due campi nuovi, i filtri salvati restano leggibili), `services/FilterOptionCache.kt`, `ui/components/CollectionFolderView.kt`, `ui/components/FilterByButton.kt`, `ui/redesign/library/LibraryPanels.kt`, `LibraryTabs.kt`. *Limiti*: l'interfaccia originale non ha i due filtri, quindi un filtro per lingua salvato vi resta applicato e il suo «azzera» non lo toglie (si toglie dalla nuova); sotto i tasti si leggono i nomi delle lingue, non se sono audio o sottotitoli. Test: `LibraryTest`, `CollectionPlaylistTest`, `GetItemsFilterLanguagesTest`. *Rimozione*: quando la PR 2363 o un filtro equivalente è in upstream, conservando i filtri salvati.
## 19. Funzioni delle schede L, G, I, H, J, M (30 dicembre 2026)

Schede in [`personal/docs/GUIDA_FUNZIONI.md`](personal/docs/GUIDA_FUNZIONI.md). Nessuna è provata su TV.

- **L, una voce per serie** (solo nuova interfaccia): la riga unita chiede il doppio degli episodi da riprendere (`HomeDataService.kt`), così resta piena; la riga «Continua a guardare» di Android TV (`TvProviderWorker.kt`) tiene un programma per serie. La scelta tra i due (il più recente; a parità o senza date quello da riprendere) c'era già. Righe separate e interfaccia originale invariate. Se cambia l'episodio della scheda col focus, la selezione segue la serie (voce 20). Test: `SeriesGroupingTest`. *Rimozione*: quando upstream raggruppa per serie queste righe.
- **G, visto passando al prossimo**: «Successivo», Up Next e i comandi di salto segnano come visto il video lasciato se si è oltre l'inizio dei titoli di coda segnalati (nella seconda metà), altrimenti oltre il 75% (`ui/playback/personal/WatchedOnNext.kt`). Vale anche per un video già visto e riguardato (altrimenti il server ne salverebbe il punto). Il segno parte dopo il resoconto di fine riproduzione, nella stessa coroutine del listener (`TrackActivityPlaybackListener.release`), quindi anche se si esce subito. Mai per uscita, «Precedente», coda, introduzioni, Live TV, elementi che non partono. Nessuna impostazione. File upstream toccati: `PlaybackViewModel.kt` (nuovo parametro `FavoriteWatchManager`), `TrackActivityPlaybackListener.kt`. Test: `PlaybackViewModelTests`, `WatchedOnNextTest`. *Rimozione*: quando upstream segna allo stesso modo.
- **I, «Stai ancora guardando?»**: la protezione di upstream (`PassOutProtection`, stesso valore e predefinito) ora si chiama «Chiedi se stai ancora guardando» con una spiegazione, e quando scatta chiede invece di mostrare Up Next fermo (vedi `personal/docs/PLAYBACK_UI.md`). `NextUpStart` in `PlaybackState.kt`, `askStillWatching`, `StillWatchingCard` in `NextUpEpisode.kt`. File upstream toccati: `PlaybackViewModel.kt`, `PlaybackPage.kt`, `NextUpEpisode.kt`, `AppPreference.kt`. Test: `PlaybackViewModelTests`, `PlaybackPageInteractionTest`, `SettingsListsTest`, `WholeTextsTest`. *Rimozione*: quando upstream offre la stessa domanda.
- **H, timer di spegnimento**: in Impostazioni del player (vedi la tabella di `PLAYBACK_UI.md`). Conta il tempo reale anche in pausa; scaduto durante un caricamento, il video parte in pausa; con Up Next aperto il conto si ferma. «Fine episodio» non avvia niente da sé, introduzioni comprese, e torna su Spento quando il video finisce o se ne sceglie un altro. File nuovi: `ui/playback/personal/SleepTimer.kt`, `SleepTimerNotice.kt`; toccati `PlaybackViewModel.kt`, `PlaybackPage.kt`, `PlaybackOverlay.kt`, `PlaybackControls.kt`, `PlayerPanels.kt`, `PlaybackState.kt`, `PlaybackDialog.kt`. Test: `SleepTimerTest`, `PlaybackViewModelTests`, `PlaybackPageInteractionTest`. *Rimozione*: quando upstream offre un timer equivalente.
- **J, audio in lingua originale**: interruttore «Audio in lingua originale» nelle impostazioni di riproduzione, spento di base (`original_language_audio = 101`). Vale dopo le scelte a mano e prima della lingua del profilo, per il player e per le schede; la scelta non si salva. La lingua è quella del titolo o, per gli episodi, della serie (`services/OriginalLanguage.kt`, una lettura per serie e utente, al massimo 2 secondi); nomi come «English», commenti al film e lingue senza traccia lasciano la scelta di prima. File upstream toccati: `StreamChoiceService.kt`, `ItemPlaybackRepository.kt`, `AppPreference.kt`. Test: `OriginalLanguageAudioTest` e quelli della scelta delle tracce. *Rimozione*: quando upstream offre la stessa scelta; mai riusare il campo 101.
- **M, sottotitoli che seguono l'audio**: cambiando a mano l'audio verso una lingua conosciuta e diversa, i sottotitoli seguono la nuova lingua («Seguono l'audio», predefinita) o vanno in quella preferita; «Non cambiano» è il comportamento di prima. Impostazioni → Avanzate → Sottotitoli (scelta e interruttore dei completi; campi proto 102 e 103), con la nota se il profilo non ha una lingua. Tornando alla lingua di partenza i sottotitoli tornano com'erano (chiave `before/…` in `personal_saved_tracks`); una scelta a mano la cancella. File nuovi: `services/SubtitlesAfterAudio.kt`, `ui/playback/personal/SubtitlesOnAudioChange.kt`, `ui/preferences/SubtitlesAfterAudioNote.kt`; toccati `PlaybackViewModel.kt`, `ItemPlaybackRepository.kt`, `SavedTracks.kt`, `AppPreference.kt`, `AppSettingsPage.kt`, `PreferencesContent.kt`. `StreamChoiceService` non cambia: la regola non si applica mai all'avvio. Test: `SubtitlesAfterAudioTest`, `PlaybackViewModelTests`, `SavedTracksTest`, `SubtitlesChosenByHandTest`. *Rimozione*: quando upstream offre la stessa regola; mai riusare i campi 102 e 103.
- **N, sottotitoli tornando indietro**: interruttore in Impostazioni → Audio e sottotitoli (voce 21), spento di base (`subtitles_on_rewind = 104`). Comportamento attuale alla voce 26.
- **O, Niente spoiler**: interruttori in fondo a Impostazioni → Interfaccia (campi 103 e 104 di `InterfacePreferences`), spenti di base. Regola in `ui/util/Spoilers.kt`: episodio non segnato come visto → immagine dell'episodio chiesta sfocata al server (`blurredImageUrl` in `ImageUrlService.kt`: `blur=20`, altezza 180), niente trama e, se chiesto, «Episodio N». Passo 1: scheda della serie, Home nuova, finestra dei dettagli. Passo 2: Up Next (testo e immagine, anche nell'espansione), «Stai ancora guardando», coda, titolo nei controlli, sessione multimediale; capitoli e anteprime di scorrimento restano nitidi. Passo 3: librerie, raccolte e playlist, ricerca, persone e la riga degli episodi cercati nella nuova interfaccia; schede (`GridCard`, `SeasonCard`, `BannerCard`, `ItemCardImage`), Home, serie, episodio, elenchi e playlist dell'interfaccia originale; schermata iniziale di Android TV (`TvProviderWorker`: quando la scelta cambia, le voci già pubblicate vengono riscritte al passaggio successivo). Esclusi: salvaschermo e sfondo (per un episodio usano immagine e logo della serie, e il nome della serie); schermata di pausa (solo serie o logo); extra e trailer (non sono episodi); TV in diretta e registrazioni programmate (programmi, non episodi); Scopri (titoli di Seerr, senza stato di visione); Next Up rimossi (solo serie); musica, foto, capitoli, anteprime di scorrimento; menu di un titolo (porta il nome della serie). Test: `SpoilersTest`, `SeriesContentTest`. *Rimozione*: quando upstream offre la stessa opzione; mai riusare i campi 103 e 104.
## 20. Sottotitoli, sicurezza e Home (29 dicembre 2026)

Nessun punto è provato su TV.

- **Una sola regola per i forzati** (`services/ForcedSubtitles.kt`, `isForcedSubtitle`): segno nel file (prevale sempre), oppure titolo o nome del file esterno che lo dicono (parole intere, senza maiuscole, accenti e separatori, nelle principali lingue). «Full», «complete», «dialogue», «completi», «integrali», «unforced», «non forced», «non forzati» valgono completi; SDH e CC senza indicazioni sono completi. Del nome del file esterno contano solo le ultime due parti, e solo se parlano della traccia, così il titolo del film non conta («Signs.srt»). Usata da scelta automatica, scelta della serie, sottotitoli che seguono l'audio, icona, elenchi e dettagli; `SavedTracks` confronta ancora il segno originale. Toccati `StreamChoiceService.kt`, `SeriesTrackChoice.kt`, `RelativeMediaStream.kt`, `SimpleMediaStream.kt`, `StreamFormatting.kt`, `ItemDetailsDialogInfo.kt`, `PlaybackViewModel.kt`. Test: `ForcedSubtitlesTest`.
- **Pressione lunga su «Sottotitoli»** (sostituisce il tasto «Sì/No», su richiesta del proprietario): OK breve apre l'elenco; OK tenuto o ☰ con i completi li spegne, o torna ai forzati se c'erano; da spenti o forzati accende i completi. Avviso «Sottotitoli: …». Dopo un cambio manuale dell'audio la lingua segue «Quando cambio la lingua dell'audio» (mancando i completi: forzati di quella lingua, ultimi usati, elenco); una traccia scelta a mano con quell'audio ha la precedenza. I forzati non sostituiscono l'ultima completa ricordata. Si salva in `personal_saved_tracks`, chiave `last/…`, con campi aggiunti e predefiniti (le chiavi salvate restano leggibili). File nuovo `ui/playback/personal/SubtitlesKey.kt`. Test: `SubtitlesKeyTest`, `PlaybackViewModelTests`, `PlaybackPageInteractionTest`.
- **Icona**: piena solo con i completi attivi; il fondo bianco resta il focus.
- **PIN cifrato** nella stessa colonna (`data/PinProtection.kt`, schema invariato); quelli in chiaro si convertono all'avvio. Dopo 5 errori di fila attesa di 30 s che raddoppia fino a 15 minuti, anche dopo il riavvio (`personal_pin_attempts`). Un «errore» è un tentativo arrivato a 4 segni senza essere giusto. *Limite*: spostando avanti l'orologio della TV l'attesa si salta. Se la chiave si perde il profilo resta protetto e si entra con l'accesso al server. Un APK precedente non legge il PIN cifrato: si entra con l'accesso al server. Test: `CredentialsTest`.
- **Backup**: database e file dell'ultima sessione esclusi da backup e trasferimento (`personal/res/xml/`, due formati: fino ad Android 11 e da Android 12). Il file della sessione è indicato con l'identificativo dell'app: se cambia, vanno cambiate anche le regole.
- **GitHub Actions**: `main.yml` e `release.yml` girano solo in `damontecres/Wholphin`; permessi predefiniti di sola lettura anche in `pr.yml`, che resta il controllo senza pubblicazione.
- **Log e rapporti** (`util/Redact.kt`): token, chiavi API e password tolti dai log dell'app (versione release; la debug, solo per lo sviluppo, non li filtra in logcat), dalla pagina di debug, dai rapporti inviati al server e da quelli di arresto. *Limite*: ciò che le librerie scrivono da sole in logcat resta sul dispositivo com'è (viene ripulito quando l'app lo legge o lo invia).
- **Immagini per la schermata iniziale** (`ImageProvider.kt`): solo dai server salvati (schema, host, porta, percorso), anche per i reindirizzamenti.
- **Permessi**: tolti `REQUEST_INSTALL_PACKAGES`, `WRITE_EXTERNAL_STORAGE`, `READ_EXTERNAL_STORAGE`, usati solo dall'aggiornamento automatico, qui disattivato. Se un giorno si riattiva, vanno ripristinati.
- **Home**: aggiornata una riga, la selezione resta sulla stessa serie anche se cambia l'episodio (`StoryRows.kt`). Corretto anche il ritorno da un'altra pagina quando la scheda ha cambiato posto. Test: `HomeRowsTest`.

*Rimozione*: ciascun punto quando upstream offre lo stesso comportamento.

## 21. Contenuti in evidenza e ordine delle impostazioni (29 dicembre 2026)

Niente è provato su TV né con un server vero. Chi non cambia nulla vede la Home di prima.

- **Distribuzione tra le librerie** (`FeaturedDistribution`, predefinita Equilibrata): librerie scelte, altrimenti quelle con una riga «Aggiunti di recente» nell'ordine della Home, altrimenti tutte. Equilibrata: un titolo a turno con ogni ordine e filtro. Proporzionale: prima uno ciascuna, poi in proporzione ai titoli che possono comparire, posizioni mescolate (stesso ordine per gli stessi titoli). Con più librerie che posti prendono i primi posti le prime della Home. Senza distinzioni: un'unica lista. Regole pure in `FeaturedPick.kt`. *Eccezione voluta*: senza filtri e senza righe «Aggiunti di recente» la Home fa la richiesta di prima (tutte le librerie insieme per data), per non cambiare a chi non ha toccato nulla.
- **Casuale** (`FeaturedVisits.kt`): i titoli sono salvati per utente e server (`featured_drawn_<server>`) e cambiano quando lo dice «Aggiorna i titoli» (voce 56). Quelli visti escono e il posto va a un titolo della stessa libreria. *Limite*: un player esterno conta come uscita dall'app.
- **Generi da escludere**: l'esclusione vince. Il server non li esclude, quindi si chiedono almeno 30 titoli per libreria e si filtra nell'app: con un genere escluso molto frequente possono restare meno titoli del numero scelto. Per la Proporzionale si contano con una richiesta in più; se ci sono anche generi inclusi è una stima.
- **Dinamico** (`FeaturedDynamic.kt` regole, `FeaturedDynamicSource.kt` richieste): posti per tipo 1 Serie che seguo, 2 Novità, 1 Per te, 1 Da riscoprire, 1 Sorpresa. I posti di un tipo vuoto vanno prima alle Novità fino a metà, poi a turno agli altri, poi ancora alle Novità. La distribuzione tra librerie precede i tipi. Rotazione dei titoli: voce 56. Etichetta solo con questo ordine (`FeaturedBand`). Senza risposta: titoli salvati, altrimenti «Aggiunti di recente». Richieste: due per libreria, tre comuni, fino a tre di titoli simili, una per libreria per filtrare; limite 8 secondi.
- **Impostazioni**: nuovo gruppo «Audio e sottotitoli» nella pagina principale; salto dei segmenti in Riproduzione; contenuti in evidenza nel profilo utente; in Avanzate niente più gruppo Sottotitoli. Cambia solo il posto, nessun valore. «Altre impostazioni del profilo utente» ora si chiama «Lingue preferite». File upstream toccati: `AppPreference.kt`, `UserProfilePreferencesPage.kt`, `MainActivity.kt`.

Test: `FeaturedPickTest`, `FeaturedDynamicTest`, `FeaturedFiltersTest`, `FeaturedSettingsTest`, `SettingsListsTest`.

*Rimozione*: quando upstream offre contenuti in evidenza equivalenti.

## 22. Il focus resta sul tasto scelto (30 dicembre 2026)

Non provato su TV.

- **Difetto**: i tasti di `NamedKeys` erano riconosciuti dalla posizione; quando uno spariva (per esempio «Dall'inizio» dopo «Visto») il focus restava al suo posto, sul tasto successivo. Ora ogni tasto ha la sua identità, e così le voci del menu principale. `ui/redesign/FocusKeeper.kt`: se sparisce il tasto col focus, va al più vicino (Scopri conserva la sua scelta).
- **Player** (`overlay/PlaybackOverlay.kt`): «Salta» o l'avviso del timer che spariscono col focus lo rendono a Play/Pausa; «Successivo» a «Riavvia» (prima restava senza o finiva su «Esci»).
- Test: `MovieContentTest`, `PlaybackPageInteractionTest`.

*Rimozione*: con la nuova interfaccia; le correzioni del player quando upstream offre lo stesso.

## 23. «Mostra il motivo» nei contenuti in evidenza (30 dicembre 2026)

Non provato su TV.

- Interruttore sotto «Ordine», solo con «Dinamico», **spento di base** anche per i filtri già salvati (`FeaturedFilters.showReason`). È solo grafica: `FeaturedFilters.chosen` lo esclude da confronti e richieste.
- Acceso: solo testo (14 sp Medium, bianco al 72%, senza fondo) circa 10 dp sopra titolo o logo, senza spostarli (`Story.aboveTitle`, `FeaturedBand.kt`).
- Spiegazione di «Dinamico» corretta: non promette più un motivo per ogni titolo.
- Testi lunghi: scritta entro 300 dp («Scelto per te» se il titolo non ci sta), assente se manca spazio; titolo e dati dei contenuti in evidenza entro la trama. Le altre pagine nuove, controllate leggendo il codice, hanno già limiti: nessuna modifica.
- Test: `FeaturedFiltersTest`, `FeaturedSettingsTest`, `HomeRowsTest`.

*Rimozione*: con la nuova interfaccia.

## 24. Il punto di «Riprendi» (30 dicembre 2026)

Vale anche con la nuova interfaccia spenta. Non provato su TV né con un server vero.

- **Resoconti** (`util/PlaybackReports.kt`, `TrackActivityPlaybackListener.kt`): uno alla volta, nell'ordine; posizione letta quando accade l'evento; la fine scarta quelli in attesa, si manda una volta sola e, se fallisce per la rete, si ritenta dopo 2, 5 e 10 secondi (mai sopra una visione più nuova). Dopo un salto si manda la posizione (500 ms, solo l'ultima). Gli aggiornamenti partono anche se l'inizio fallisce.
- **Posizione sconosciuta** (MPV in caricamento o chiuso): ultima posizione valida, poi il punto di partenza; senza nessuna delle due la fine è inviata con `failed = true`, che chiude la sessione senza toccare il punto. Senza posizione Jellyfin segnava il titolo come visto. La stessa regola vale cambiando traccia, qualità o player.
- **Versioni**: inizio, avanzamento e fine portano `mediaSourceId` (non per la TV in diretta).
- **«Riprendi»**: `Destination.Playback.resume` distingue chi continua da capitoli, «Dall'inizio», extra, trailer e comandi esterni. Chi continua parte dal punto appena lasciato se il server non ha ancora risposto, altrimenti da quello del server.
- **Pagine**: `PlaybackReports.changes`; si cambia solo la scheda del titolo visto (`applying`, `RequestPager.patch`), senza nuove ricerche o caricamenti: scheda film ed episodio, serie, librerie, raccolte, playlist, Preferiti, persone, Consigliati, «Simili», ricerca. La Home si ricarica come prima dopo la risposta.
- Test: `ResumePointTest`, `SearchAfterPlaybackTest`, `PlaybackViewModelTests`.
- Non fatto: cambiando versione sul server o da altri client, l'app sceglie ancora la versione secondo le proprie preferenze, non quella del punto.

*Rimozione*: quando upstream manderà i resoconti in ordine, riprenderà dal punto del server e aggiornerà le pagine (vedi PR 1611 in `UPSTREAM_SYNC.md`).

## 25. Spiegazioni solo sulla riga scelta (31 dicembre 2026)

Solo nuova interfaccia. Non provato su TV.

- `SettingRow`: `description` è la spiegazione (si apre con il focus), `state` ciò che resta sempre in vista. Misure e regole in `personal/docs/DESIGN_SYSTEM.md`.
- `SettingsLayout` segnala ↑/↓ tenuto (`LocalHeldDirection`).
- Interlinea 18 sp per i testi di 14 sp di impostazioni e pannelli, player compreso.
- Test: `SettingsRowTest`, `WholeTextsTest`.

*Rimozione*: con la nuova interfaccia.

## 26. Sottotitoli tornando indietro, in più casi (31 dicembre 2026)

Con i sottotitoli completi spenti (anche con i forzati attivi), un salto indietro di almeno 2 secondi li mostra fino al punto lasciato. Il video non viene mai ricaricato, niente viene salvato. Non provato su TV né con un server vero.

- **Traccia interna, riproduzione diretta**: la accende il player, ExoPlayer o MPV. Con MPV il ritardo salvato per la traccia è applicato.
- **MPV 0.2.4 non segnala i salti**: lo fanno i comandi dell'app (`SeekCommands`, `jumpTo`, `MediaSessionPlayer.handleSeek`); con ExoPlayer quella via è ignorata.
- **File esterni e video convertito o remux**: il testo è letto dal server in VTT (`SubtitleTextStore`) e disegnato sopra il video con stile e ritardo scelti. Una richiesta per traccia e titolo, annullata al cambio di titolo; se arriva tardi serve al salto dopo; se fallisce non si ripete per quel titolo. Lo stile ASS si perde.
- **Forzati**: si tolgono per la durata del pezzo e poi tornano.
- **Esclusi**: solo sottotitoli a immagini quando il player non li ha (video convertito o file esterno) e non c'è una traccia di testo nella stessa lingua; forzati impressi nell'immagine di un video convertito.
- MPV riporta la posizione al secondo: `SmoothPosition` stima le frazioni; il testo letto dal server può scostarsi di circa mezzo secondo.
- File: `ui/playback/personal/RewindSubtitles.kt`, `RewindSubtitleText.kt`; toccati `PlaybackViewModel.kt`, `PlaybackPage.kt`, `MediaSessionPlayer.kt`, `ui/Extensions.kt` (upstream: `seekBack` passa da `jumpTo`).
- Test: `PlaybackViewModelTests`, `RewindSubtitlesTest`.

*Rimozione*: quando upstream offre lo stesso.

## 27. L'ascolto dei salti è sempre rilasciato (31 dicembre 2026)

`PlaybackViewModel`: l'azzeramento di `SeekCommands.listener` era finito dentro `if (refreshRateSwitching)`; con l'opzione spenta il ViewModel restava trattenuto dopo l'uscita. Ora è sempre registrato. Test in `PlaybackViewModelTests`.

## 28. Rotella per i valori ordinati (31 dicembre 2026)

Sostituisce nella nuova interfaccia il pannello numerico e gli elenchi dei valori ordinati (`Selector.kt`; regole in `DESIGN_SYSTEM.md`). Usata da: tutte le `AppSliderPreference` mostrate con `ValueRow` (salti, ritardo del prossimo episodio, «stai ancora guardando», slideshow, nascondi controlli, bitrate, cache, salvaschermo, oscuramento, stile sottotitoli anche HDR, passi della barra, salto alla ripresa), Risoluzione massima, livelli AVC e HEVC, volume della musica tema, Numero, Qualità e Valutazione dei contenuti in evidenza, Elementi per riga, Giorni di Prossimo, Altezza e Spaziatura della Home, Colonne e Spaziatura delle librerie. Toccati `SettingsRow.kt`, `ValueRow.kt`, `SettingsLayout.kt`, `PlayerPanel.kt` (riga personalizzata nei pannelli), `LibraryPanels.kt`, `AppSettingsPage.kt`, `SettingsItems.kt` e, upstream, `ui/main/settings/HomeSettings*.kt`. Limite: in «Personalizza home page», che ha ancora l'aspetto di prima, le altre righe sbiadiscono intere.

## 29. Contenuti in evidenza: gruppi, qualità, conteggi (31 dicembre 2026)

Pagina in quattro gruppi (Generale, Da dove, Filtri, Ordine). Qualità minima con le classi presenti tra i film scelti (8K–480p; HD salvato vale 720p, UHD 4K); solo film. Il server filtra `minWidth` e `minHeight` insieme (E, non O): i film sono chiesti due volte e uniti. Conteggi «X su Y» con richieste senza risultati, dopo 700 ms di quiete; per i generi (scelti ∪ esclusi) − esclusi; nascosti se il server non risponde. Limiti: con più versioni conta la misura che il server assegna al titolo; i video verticali non sono trattati come nelle etichette; 540p vale 480p; si contano solo i titoli con sfondo, come quelli mostrati; se le qualità non si leggono, si offrono tutte. File: `home/FeaturedFilters.kt`, `FeaturedDynamicSource`, `settings/FeaturedSettingsPage.kt`.

## 30. Anno minimo su tabella (31 dicembre 2026)

`YearPopup.kt`: un decennio per riga, dal più recente al più vecchio delle librerie scelte; anni senza titoli saltati; se il server non li dice, tutti selezionabili fino al 1920.

## 31. Generi in un solo popup (31 dicembre 2026)

`GenresPopup.kt` sostituisce «Generi» e «Generi da escludere»: tre stati per genere, tre tasti Azzera. Un genere salvato come scelto ed escluso diventa escluso. Stesse preferenze di prima, nessun cambiamento di schema.

*Rimozione (27–31)*: quando upstream offre lo stesso.

## 32. Correzioni a rotella e popup (31 dicembre 2026)

`Selector.kt`: da OK i tasti sono della riga (niente apertura sulla riga sbagliata né doppia), e una riga tolta o lasciata non resta aperta. Sulle righe con spiegazione il valore va al centro mentre si sceglie (`SettingsRow.kt`). `GenresPopup.kt` mostra «Caricamento…» finché il server non risponde e poi porta il focus al primo genere; `YearPopup.kt` non perde il focus quando arrivano gli anni.

## 33. Contenuti in evidenza: lingue e «Ripristina tutto» (31 dicembre 2026)

Lingua audio e Lingua sottotitoli nel gruppo Filtri, con i filtri del server usati dalle librerie; valgono per scelta, conteggi, «nessun titolo» e ordine Dinamico. Per le serie il server guarda gli episodi (letto nel sorgente di Jellyfin 12.4, non provato su un server vero). «Azzera filtri» di questa pagina è «Ripristina tutto». Una lingua già scelta che il server non offre più (cambiate librerie o tipo) resta elencata nel pannello con il suo nome, e si toglie da sola; la sua riga sparisce alla riapertura.

## 34. Testata delle librerie su due righe (31 dicembre 2026)

Numero, ordine e filtri accanto al nome sulla stessa linea di scrittura; schede e tasti sulla riga sotto (`LibraryScaffold.kt`, `SearchContent.kt`, `FocusTabs.kt`; misure in `DESIGN_SYSTEM.md`).

*Rimozione (32–34)*: quando upstream offre lo stesso.

## 37. Il focus entrando in una pagina (31 dicembre 2026)

Difetto visto sulla TV: una libreria aperta dal menu restava senza focus finché non si premeva →. `tryRequestFocus` risponde `true` anche quando il bersaglio non è ancora disegnato e il focus non è stato preso, quindi i tentativi si fermavano al primo (o ce n'era uno solo). Riprodotto nei test disegnando il bersaglio qualche fotogramma dopo; nei test normali gli effetti girano dopo il disegno e il difetto non si vede, e che sulla TV l'ordine sia quello è la spiegazione ricavata dal codice, non osservata.

`ui/redesign/FocusOnEntry.kt`: `requestFocusUntilTaken` usa la risposta di `requestFocus(FocusDirection.Enter)` e riprova a ogni fotogramma (al massimo 600); non lo fa a menu aperto né, nelle librerie, se l'utente si è spostato durante l'attesa. Usata da librerie (griglie, elenchi, Generi, Studi), raccolte, Scopri, righe di Home e Consigliati, Preferiti vuoti. `tryRequestFocus` non cambia. Errori e griglie vuote che lasciavano la pagina senza focus ora lo prendono (`TakesFocus`; in `LibraryBody` anche quando è la libreria a non leggersi).

*Rimozione*: con la nuova interfaccia.

## 36. Sottotitoli tornando indietro solo per i salti brevi (31 dicembre 2026)

«Salto massimo» («Longest skip»), sotto l'interruttore e visibile solo se è acceso. Conta la distanza tra il punto di partenza più avanzato e l'arrivo, valore esatto compreso (con 0,5 s di margine per il tempo che passa tra comando e salto): oltre, i sottotitoli non compaiono, o si spengono subito se erano accesi. Salti a meno di 3 s l'uno dall'altro sono un salto solo. I salti in avanti sono invariati.

Valori (`preferences/RewindMax.kt`): solo multipli esatti del salto indietro, fino a 5:00. Fino a 1:00 puntano a passi di 5 s (fino a 0:30) e di 10 s; oltre, ogni multiplo con un salto da 20 s in su, mezzi minuti sotto. Di partenza 1:00, o il valore più vicino. Si salvano i secondi (`subtitles_on_rewind_max_seconds = 105`, 0 = 1:00): cambiando il salto indietro vale il più vicino, senza riscrivere nulla. File upstream toccati: `AppPreference.kt`, `PreferencesContent.kt`, `PlaybackViewModel.kt`, `WholphinDataStore.proto`. Non provato su TV.

*Rimozione*: insieme alla voce 26; mai riusare il campo 105.

## 35. Lo sfondo non fa più aspettare le pagine (31 dicembre 2026)

Difetto visto sulla TV: una collezione aperta da una libreria restava sulla rotella, e il suo sfondo dietro la libreria dopo Indietro. `BackdropService.submit()` aspettava i colori, che nella nuova interfaccia non si preparano finché lo sfondo è a tutto schermo. Ora torna subito e prepara in uno scope suo (una richiesta nuova o `clearBackdrop()` annullano la precedente). Erano fermi: raccolte (titoli, opzioni di vista non salvate, musica tema), schede di film e video (trailer locali, cast, extra, collezioni, simili) e schede di Scopri (stato della richiesta, voto, simili, consigliati, persone, trailer). `SeerrDiscoverPage.kt` aspetta per conto suo 500 ms prima di chiedere il voto. Nelle pagine di `LibraryScaffold` che non mostrano le immagini delle locandine quello precedente viene tolto entrando e tornando (`LocalClearBackdrop`, fornito in `ApplicationContent.kt`). Vecchia interfaccia invariata.

*Rimozione*: con la nuova interfaccia; la modifica a `BackdropService` quando upstream non fa più aspettare chi chiama.

## 38. Nuova forma dei tasti (30 dicembre 2026)

Tasti e righe passano dal rettangolo con angoli di 6 dp a una curva continua, chiesta dal proprietario. `ui/playback/personal/ContinuousShape.kt`, usata da `PlayerTheme.RowShape`: cambiano insieme tutti i punti che la usavano, più popup Generi/Anno e il fondo delle righe delle librerie. `MenuBeside` la segue attorno a tasti e righe (non attorno alle locandine). Cambia solo la forma. Test: `ContinuousShapeTest`. Non provata su TV.

*Rimozione*: con la nuova interfaccia.

## 39. Foto e video personali nella nuova interfaccia (30 dicembre 2026)

`ui/redesign/photos/`: album, foto a tutto schermo con tasti con il nome, pannello «Regola» con la rotella, apertura di una foto da Home, Cerca e Preferiti. In più: «Casuale» negli album mescola davvero, il play su un album parte dalla prima foto, le foto vicine si precaricano a misura schermo (l'originale serve solo ingrandendo). Toccati `Destination.Slideshow` (`startId`, `shuffle`), `SlideshowViewModel`, `DestinationContent`, `PanelWindows`, `MainMenuScaffold`, `LibraryBody`. Testi in `personal_strings_photos.xml`. Test `redesign.photos.*`. **Non provata su TV.**

Restano come prima: «Riproduci tutto» e «Casuale» nella radice della libreria usano il player video; cambiando i colori RGB si perde la saturazione; «Azzera» più «Salva per questa foto» non vince sul filtro dell'album; l'avviso «Saved» è in inglese; con ordine casuale della griglia le foto vicine a quella scelta non la seguono; in altre pagine (es. Preferiti in elenco) il play su una foto va al player video.

*Rimozione*: se upstream ridisegna la presentazione.

## 40. Personalizza Home nella nuova interfaccia (30 dicembre 2026)

`ui/redesign/homesettings/`: righe a sinistra, la Home vera a destra, menu accanto alla riga (sposta, modifica, togli), «Aggiungi riga» in fondo, domanda di salvataggio prima di uscire. Tocchi comuni: `StoryRows.follow`, `MainMenu.leaving`, `MainMenuScaffold`, `DestinationContent`; in `HomeSettingsViewModel` corretta la chiusura dell'app spostando o modificando righe durante il ricaricamento. Test `redesign.homesettings`. **Non provata su TV.** Non provate nemmeno dai test: aggiunta effettiva dei vari tipi di riga, titolo/ordine/filtri, aspetti pronti, salvataggio e caricamento con il server.

Restano come prima: «Ripristina» di una riga usa valori generici per Live TV, musica e Studi; Studi ha le opzioni complete, Generi quelle ridotte; ingrandisci e riduci senza limiti; dopo «Salva sul server» uscendo chiede ancora di salvare; un errore di caricamento lascia «in caricamento»; messaggi del ViewModel in inglese; «Scarta» non annulla le opzioni generali. Salendo dalla prima riga il focus va su «Salva e carica».

*Rimozione*: se upstream offre una pagina equivalente.

## 41. Musica nella nuova interfaccia (30 dicembre 2026)

`ui/redesign/music/`: libreria, artista, album, brano e «In riproduzione», con coda e opzioni a pannello; le playlist musicali usano la pagina playlist nuova. Stessi ViewModel e servizi. Corretto: «Riproduci» dal menu di un album simile suona quell'album. Toccati `PanelWindows`, `ContextMenu`, `RecommendedMusic` (`getMusicRecommendedRows`), `DestinationContent`, `MainMenuScaffold`, `LibraryPlaylist`. Test `redesign.music.*`. **Non provata su TV.** Non provate nemmeno dai test: libreria Musica (schede, griglie, Generi, Riproduci tutto, Casuale), playlist musicale con brani, menu di artista e album, «Trama», eliminazione, pagina del brano senza album, testi e permesso del visualizzatore.

Da controllare a ogni sincronizzazione: `ArtistDetailsPage`, `AlbumDetailsPage`, `SongDetailsPage`, `NowPlayingPage`, `CollectionFolderMusic`, `RecommendedMusic`.

*Rimozione*: con la nuova interfaccia.

## 42. Live TV nella nuova interfaccia (30 dicembre 2026)

`ui/redesign/livetv/`: guida, Programmate, finestra del programma, Registrazioni. In diretta il player mostra il programma in onda, senza «Finisce alle», «Cerca sottotitoli» né «fine episodio». «Registra» non compare senza permesso. Ganci in `LiveTvViewModel.refreshGuide`, `DestinationContent`, `PlaybackPage`, `PlaybackOverlay`, `PlayerWidgets`, `PlayerPanels`, `LibraryScaffold`, `SearchScreen`, `MainMenuScaffold`. Con questa parte solo il player resta con finestre proprie (`PanelWindows`). Test: `LiveTvShotsTest`. **Non provata su TV.** Non provate nemmeno dai test: dati veri dei ViewModel, schede delle cartelle e pagina Registrazioni, registrare/annullare/preferiti, salvataggio delle opzioni, errori e «nessun canale», player in diretta, finestra del programma dalla ricerca.

Lavoro a parte, non fatto: audio e tracce in diretta, recupero quando si resta indietro. Nessun cambio di canale nel player.

*Rimozione*: se upstream rifà la Live TV in modo equivalente.

## 43. La nuova interfaccia diventa l'unica (30 dicembre 2026)

Decisione del proprietario. Tolta la voce «Nuova interfaccia»; al posto della preferenza c'è la costante `NEW_INTERFACE`, letta in tutti i punti che prima guardavano la scelta, anche per chi l'aveva spenta. Campo proto 100 `reserved`: il valore salvato resta ignorato. Nessun'altra preferenza cambia. Le schermate originali restano nel progetto, irraggiungibili: la build release le scarta (APK universale da 30,48 a 29,93 MB, circa 0,55 MB in meno). Tolti o adattati i test dell'interfaccia spenta. Dove le voci precedenti dicono «con la nuova interfaccia» o «spenta, resta l'originale», ora vale solo il primo caso.

*Rimozione*: solo se il proprietario torna a volere la scelta.

## 44. Confronto finale con gli elenchi della fase 1 e controlli (30 dicembre 2026)

Confronto fatto leggendo il codice. **Nessuna parte provata su una TV vera.** Corretto un difetto: nelle playlist musicali la durata è ora «3:41» (`LibraryRows.kt`). Nessuna voce, riga o pagina vuota senza le librerie di musica, Live TV o foto.

- **Musica** (38 voci: 28 uguali, 6 cambiate, 1 corretta, 3 da provare su TV). Cambiate: trama di artista e album su 2 righe (intera da Altro); «Elimina» dentro Altro; «In riproduzione» si apre con i comandi visibili; coda in un pannello a destra; «Sorprendimi» nelle griglie. Da provare: visualizzatore e permesso, tasti multimediali, sfondo che cambia.
- **Live TV** (37 voci: 35 uguali, 2 cambiate). Trama nella guida su 2 righe; focus iniziale sul programma in onda del primo canale. Testi rimasti in inglese: «Program has no channel ID» (ricerca), «Recordings», «Live TV» senza nome di libreria, «Error: ...» di registrazione. Da provare: spostamenti Su/Sinistra nella guida, scheda ricordata, griglia delle registrazioni, ritorno dal player, molti canali.
- **Foto** (38 voci: 29 uguali, 5 cambiate, 4 da provare su TV). Cambiata senza una decisione: sulla foto non compaiono più i voti dei dati rapidi. Restano le impostazioni di slideshow e salvaschermo «Foto» anche senza librerie di foto, come in origine.

Residui innocui: in `LiveTvRoutes`, `PhotoPage`, `PhotoAlbumPage` restano rami e commenti della vecchia scelta.

**Controlli** (30 dicembre 2026): suite completa `testDefaultDebugUnitTest` passata; `ktlint` 1.8.0 sui file cambiati senza errori; `lintDefaultRelease` 252 errori e 155 avvisi (limite 252, nessun errore nei file personali). Non eseguiti sull'ultimo commit: `assembleDefaultRelease` e `assembleDefaultDebug` (la release è compilata prima delle ultime correzioni di stile e della durata); i test non sono stati ripetuti dopo la correzione della durata. La suite completa non sta nella memoria di test predefinita: qui è stata lanciata con `maxHeapSize = "4g"` e `forkEvery = 25`, solo sulla macchina.

## 45. Tasti delle finestre senza fondo e ora attuale nella guida TV (31 dicembre 2026)

Sul ramo `feature/app-ui-redesign`. Regole in [`personal/docs/DESIGN_SYSTEM.md`](personal/docs/DESIGN_SYSTEM.md). Solo aspetto, nessuna preferenza.

- **Finestre**: `PanelButton`, «Invia» della richiesta (`DiscoverPanels.kt`) e accesso con il server (`PinPanels.kt`) hanno il fondo solo con il focus. Non cambiati: «Guarda diretta» della finestra del programma (tasto lungo, come Riproduci) e i tasti dei popup Generi e Anno.
- **Guida TV**: tolta la riga verticale; parte trascorsa più chiara ed etichetta con l'ora tra le ore (`GuideNow.kt`, nuovo; `GuideContent.kt`). Test: `LiveTvShotsTest` (21:14, 21:29, 21:31, 21:50; etichetta a inizio guida e fuori schermo).
- **Controlli**: passati i test di finestre, guida, accesso, Scopri e personalizzazione della Home; `ktlint` sui file cambiati. Non eseguiti suite completa, lint e build release. Non provata su TV; non provato il formato a 12 ore.

*Rimozione*: se upstream rifà finestre o guida in modo equivalente.

## 46. Una pagina aperta non resta mai senza focus (31 dicembre 2026)

Difetti visti su Fire TV con la voce 37 già dentro: a volte una libreria restava senza focus finché non si premeva →; una volta l'app si è chiusa premendo un tasto mentre la libreria caricava (`IllegalStateException: Searching for active node in inactive hierarchy`, da `ViewRootImpl` → `View.requestFocus` → Compose). **Nessuno dei due è stato riprodotto: le cause sono dedotte dal codice.**

- **Focus perso** (`ui/redesign/FocusOnEntry.kt`): la richiesta si fermava al primo successo e nessuno la ripeteva. In più la libreria contava come spostamento dell'utente anche il focus arrivato da solo: ora solo le frecce premute (`LibraryScaffold.kt`).
- **Crash**: in Compose UI 1.13.1 (`TwoDimensionalFocusSearch.kt`) la ricerca direzionale scende nel gruppo col focus e, se non trova e intanto il focus ne è uscito, chiede comunque il suo elemento attivo. Quando la vista Android non ha il focus, quella ricerca parte da `View.requestFocus` al primo tasto. Quale richiamata sposti il focus nel passaggio Home → libreria non è accertato. Cercando il messaggio non si è trovata una segnalazione identica; librerie non aggiornate.
- **Protezione** (`menu/MainMenuScaffold.kt`, `PageFocus.kt`): se la pagina in primo piano, senza menu né finestre sopra, resta 300 ms senza focus, lo ridà al contenuto: alle schede o righe (`LibraryBody.kt` allo stesso titolo, `StoryRows.kt`), altrimenti alla pagina. Riconosce anche il focus «fantasma» (la pagina dice di averlo, la vista no): prima svuota quello di Compose. Non sposta un focus presente e non agisce su pagine che stanno uscendo. Registro: `Page left without focus, given back: page=… tab=… phantom=…`, senza titoli.
- **Tasti** (`FocusRescue.kt`, `MainActivity.dispatchKeyEvent`, file upstream): frecce e OK senza focus li prende l'app prima del sistema; la pressione serve solo a ridare il focus al contenuto, e ← non apre il menu. Vale per le pagine con il menu, non per quelle a schermo intero (player, accesso, presentazione foto).
- **Test**: `MainMenuTest` (focus perso, contenuto ridisegnato, pagina non in primo piano, quattro frecce), `LibraryTest` (ritorno allo stesso titolo, titoli in ritardo, ritorno da un'altra pagina, tasti durante il caricamento, anche con il framework Android 7.1 di Robolectric). Non provati il focus «fantasma», un emulatore vero (manca KVM) e la TV.

*Rimozione*: con la nuova interfaccia; la parte sul crash quando Compose lo corregge.

## 47. «Guarda insieme»: SyncPlay di Jellyfin (31 dicembre 2026)

Play, pausa, salti ed episodio successivo valgono per tutto il gruppo, anche con chi usa Jellyfin da browser o telefono. Comportamento in [`personal/docs/PLAYBACK_UI.md`](personal/docs/PLAYBACK_UI.md), «Guarda insieme».

**Origine**: calcoli della sincronizzazione, orologio del server, ingresso, rientro e sequenza «in attesa / pronto» adattati da [Tally](https://github.com/Scdouglas1999/Tally) di **Scdouglas1999**, GPL-2.0 (citato in testa ai file che lo riusano). Grafica non copiata. A differenza di Tally: messaggi tipizzati dell'SDK 1.9.4 (nessuna lettura grezza del socket) e comandi dell'utente intercettati dove partono, non ascoltando il player.

- **Nuovi**: `services/personal/together/` (modelli, `SyncPolicy`, `ServerClock`, `TogetherService`, `GroupSync`, `GroupServer`, `PlayerCommands`), `ui/redesign/together/` (menu, pagina, attesa, avvisi), icone `personal_ic_together|person|jump_forward|jump_back`, `personal_strings_together.xml` (en, it).
- **File upstream toccati**: `PlaybackViewModel.kt` (coda del gruppo, prossimo, segmenti, ricarica, timer, telecomando remoto), `PlaybackPage.kt`, `PlaybackKeyHandler.kt`, `PlaybackOverlay.kt`, `MediaSessionPlayer.kt`, `SubtitleSearchUtils.kt`, `PlaybackDialog.kt`, `Extensions.kt`, `ContextMenu.kt`, `Destination.kt`, `DestinationContent.kt`. Nostri: `PlayerPanels.kt`, `RewindSubtitles.kt`, `ContextMenuPanel.kt`, `MainMenuScaffold.kt` (senza toccare il recupero del focus, voce 46).
- **Regola**: al gruppo arrivano solo i comandi di `PlayerCommands` (telecomando, tasti multimediali, dispositivo che controlla la TV). Le pause del sistema restano locali. Fuori da un gruppo le stesse funzioni chiamano il player come prima.
- **Soglie**: nulla sotto 80 ms; fino a 2 s si corregge con velocità 0,9 o 1,1; oltre si salta. Senza velocità modificabile (passthrough con ExoPlayer) solo salti, da 1 s. Al massimo 4 salti di fila, a 3 s l'uno dall'altro; poi il player non viene più forzato fino al prossimo play.
- **Test**: `GroupSyncTest`, `SyncPolicyTest`, `TogetherUiTest`, `TogetherMenuFocusTest`, `ContextMenuMusicPlayTest`, con `PlayerPanelsTest`, `PlaybackViewModelTests` e `RewindSubtitlesTest` (169 passati, dati inventati); `ktlint` sui file cambiati.
- **Non provato**: server vero, TV vera, MPV (in questo ambiente c'è solo il suo segnaposto). Schermate nuove non confrontate a vista con i disegni. 
- **Controlli completi** (31 dicembre 2026): suite 1623 test, 27 saltati, 0 falliti; `lintDefaultRelease` 252 errori (limite 252), 152 avvisi, 3 suggerimenti. Il lint aveva trovato un errore in `TogetherMenu.kt` (`StateFlow.value` in composizione), corretto. Build release e debug non eseguite.
- **Stesso utente su due dispositivi** (31 dicembre 2026): il server elenca ogni nome una volta, quindi quando qualcuno esce i partecipanti si rileggono dal server invece di togliere il nome; se la lettura fallisce, il proprio nome resta. Test `TogetherMembersTest`.
- **Attesa, prossimo e «Mai»** (31 dicembre 2026): mentre la TV cerca (scorrimento, sottotitoli) o ricarica, il server è avvisato di non aspettarla (`ignoreWait`), e la richiesta si annulla alla fine, al cambio di video e al rientro dopo la rete caduta; le richieste partono nell'ordine dato. In un gruppo il conto del prossimo aspetta la fine del video (`PlaybackState.nextUpBeforeEnd`) e, con «Mai» senza avvio automatico, la TV non esce finché la coda continua. Test in `GroupSyncTest` e `PlaybackViewModelTests`.
- **Versioni di durata diversa** (31 dicembre 2026, server minimo Jellyfin 12.0): in gruppo si apre la sorgente con l'id dell'elemento in coda, se manca la prima (`GroupVersion.kt`). Non la prima dell'elenco: in Jellyfin 12 `SetAlternateVersionResumeStates` mette avanti la versione che l'utente ha lasciato a metà. Non si invia alcun id nuovo. Se è diversa da quella che si aprirebbe da soli, non si salva nulla (tracce, ritardo dei sottotitoli). «Crea un gruppo da…» parte dall'inizio se il punto supera la durata o è di un altro id; nel codice di Jellyfin 12.1 il punto sulla scheda principale è già solo il suo. Limiti: il browser può aprire la versione lasciata a metà; un gruppo creato dalla scheda di una versione usa quella. Test `GroupVersionTest`, `PlaybackViewModelTests`.
- **Limiti**: la voce è su film, episodi e video, non sulla scheda di una serie intera.

*Rimozione*: se upstream aggiunge SyncPlay in modo equivalente.

## 48. Un episodio scelto apre la serie su quell'episodio (31 dicembre 2026)

**Difetto**: un episodio messo in una collezione, scelto, apriva la serie sul primo episodio o sul prossimo da guardare.

**Cause** (lette nel codice):
- nella riga di Home di una collezione, `SeriesGrouping` sostituiva l'episodio con la sua serie (le playlist erano già escluse);
- nella scheda della serie il focus sull'episodio veniva tentato per 600 ms, poi l'ingresso risultava concluso anche se fallito; era saltato anche se il focus si era spostato senza un tasto premuto.

**Correzione**:
- `HomeDataService.kt`: la riga di una collezione, e il suo «Vedi altro», tiene i titoli come sono. Eccezione: una riga «ricorsiva», che legge anche dentro le serie della collezione, continua a raggrupparli. Le altre righe non cambiano.
- `SeriesContent.kt`: il focus insiste fino all'arrivo sull'episodio (circa 10 s) e si ferma solo per un tasto premuto sulla pagina (o il menu aperto). La pagina dichiara l'episodio alla protezione del focus (`PageFocusTarget`, voce 46).
- `SeriesPageViewModel.kt`: l'episodio si cerca per identificativo; un altro con lo stesso numero non lo sostituisce.
- **Altri ingressi**, controllati leggendo il codice: collezione a griglia e a righe, playlist, preferiti e ricerca aprono già l'episodio scelto (`BaseItem.destination()`).

**Test**: `CollectionHomeRowTest` (nuovo), `SeriesContentTest` (episodio lento, focus spostato senza tasto, tasto durante il caricamento), `SeriesPageViewModelTest` (stagione successiva alla prima con numeri mancanti); il ritorno indietro è in `comingBackFindsTheSameEpisode`, già presente. **Non provato** su TV; l'intervento della protezione durante il caricamento non ha un test proprio.

*Rimozione*: con la nuova interfaccia.

## 49. Nuovo aspetto del menu principale (31 dicembre 2026)

Richiesta del proprietario: icone, righe di larghezza uguale, sfumatura al posto dell'oscuramento forte. Solo aspetto: ordine, tasti, apertura, animazioni, focus iniziale e protezione del focus non cambiano. Misure in `personal/docs/DESIGN_SYSTEM.md`, «Menu principale». File: `ui/redesign/menu/MainMenuPanel.kt`, `MainMenuScaffold.kt` (icone e gruppo unico in fondo), `MenuIcons.kt` (nuovo), `personal/res/drawable/personal_ic_star.xml` e `_globe.xml`. «Scopri» usa l'icona `personal_ic_discover` che c'era già (lente con il più). Test: `menu/MainMenuTest`, `TogetherMenuFocusTest`; schermate `MainMenuShotsTest`. **Non provato** su TV.

*Rimozione*: con la nuova interfaccia.

## 50. Indietro nelle schede torna all'inizio della scheda (31 dicembre 2026)

**Prima**: da una riga in basso (per esempio «Simili a questo») Indietro usciva dalla scheda. **Ora** riporta la scheda com'era all'apertura; il successivo esce (`DESIGN_SYSTEM.md`, «Indietro nelle schede dei titoli»). File: `LiftLayout.kt` (parametro `start`), `PageRewind.kt` (nuovo), `FocusRow.kt`, `EpisodeRow.kt`, `MovieContent.kt`, `SeriesContent.kt`, `discover/DiscoverContent.kt`. Dopo il movimento le righe sono ricostruite, perché ciascuna dimentichi dove era (lista e `focusRestorer`); per i circa 280 ms del movimento gli altri tasti sono ignorati. Test: `SeriesContentTest`, `MovieContentTest`, `DiscoverMenuTest`. **Non provato** su TV, né la chiusura di un menu vero con Indietro (è una finestra a sé, che riceve il tasto per prima).

*Rimozione*: con la nuova interfaccia.

**Parte chiara attorno all'elemento con il menu aperto** (31 dicembre 2026). Prima: 3 dp di pagina non scurita attorno a tasti, linguette e righe. Ora la parte chiara segue la forma dell'elemento (`MenuBeside.kt`: `litShape`, `coverShaped`, `roundShaped`; `keyShaped()` aggiunto a brani, coda, programmi e canali TV; `MediaCard.kt`, `ProfileCircle.kt`). Di copertine ed episodi resta chiara solo l'immagine con il filo (1 gennaio 2027): i testi sotto si scuriscono. Scurimento, posizione dei menu e animazioni invariati. Test: `MenuBesideTest`. *Rimozione*: con la nuova interfaccia.

## 51. Copertine senza scritte nelle schede (1 gennaio 2027)

Nelle schede di film e serie (anche aperte da Scopri) le righe «Simili a questo», delle raccolte e «Scopri» mostrano solo le copertine. File in `ui/redesign/`: `MovieRows.kt`, `MediaCard.kt`, `discover/DiscoverCards.kt`; testo italiano `personal_open_collection` («Apri collezione»). Dentro una riga di raccolta anche un eventuale video o episodio resta senza scritte. Test: `CoverOnlyCardsTest`, `MovieContentTest`. **Non provato** su TV.

*Rimozione*: con la nuova interfaccia.

## 52. Contenuti in evidenza: durata e «Cambia titoli adesso» (1 gennaio 2027)

Durata di ogni titolo da 5 a 30 secondi o «Mai» (campo `seconds` in `FeaturedFilters`, fuori dal confronto che decide se estrarre titoli nuovi). «Cambia titoli adesso» (ordini Casuale e Dinamico) estrae subito altri titoli, evitando quelli mostrati. Usa le librerie delle righe «Aggiunti di recente» dell'ultima Home (`homeLibraries` in `DrawnTitles`). Limite di 8 secondi. Test: quelli dei contenuti in evidenza e `FeaturedSettingsTest`. **Non provato** su TV.

*Rimozione*: con la nuova interfaccia.

## 53. Contenuti in evidenza: età e qualità dello sfondo (1 gennaio 2027)

Campi `ratings` e `backdrop` in `FeaturedFilters`; i filtri già salvati restano validi. Nuovo `ui/redesign/home/FeaturedBackdrops.kt`: misure da `/Items/{id}/Images`, al massimo 60 richieste per estrazione, 4 alla volta, salvate sul dispositivo. Il filtro per età c'era già in librerie, preferiti, raccolte, playlist, generi, studi, righe della Home e Scopri: non aggiunto altrove.

**Limiti**: si guardano al massimo 60 candidati, quindi «nessun titolo» può comparire anche se ne esistono di più vecchi; con un server lento il controllo può superare gli 8 secondi (le misure lette restano); cambiando i filtri a server spento la fascia può restare vuota. Test: `FeaturedBackdropsTest` e quelli dei contenuti in evidenza. **Non provato** con un server vero.

*Rimozione*: con la nuova interfaccia.

## 54. Icone delle librerie (1 gennaio 2027)

25 icone smussate, scelta per server e utente (preferenze `personal_menu_icons` sul dispositivo; niente proto né Room), icona automatica da nome, contenuto e tipo (`DESIGN_SYSTEM.md`, «Menu principale»). Sostituisce la regola dell'80% con la stella della voce 49. «Per tutti» = sigle a cui il server dà punteggio 0. File: `ui/redesign/menu/{LibraryIcons,AnimationLibraries,MenuIcons,MainMenuScaffold}.kt`, `ui/redesign/settings/LibraryIconsPanel.kt`, `AppSettingsPage.kt`, `NewInterface.kt`, poche righe in `preferences/AppPreference.kt`, `personal/res/drawable/personal_ic_*`, `personal_strings_icons.xml`. Test: `LibraryIconsTest`, `LibraryIconsPanelTest`, `MainMenuTest`. **Non provato** su TV.

*Rimozione*: con la nuova interfaccia.

## 55. Copertine senza scritte dove in alto si legge il titolo (1 gennaio 2027)

Estende la voce 51. Regola del proprietario: dove in alto compaiono titolo e informazioni della copertina con il focus, sotto non ci sono scritte; altrove restano. Senza scritte: righe Film, Serie TV e Scopri di una persona (il numero di episodi va tra i dati in alto; la card «Vedi altro» tiene il suo testo), collezione (righe e griglia) e librerie a griglia con «Mostra dettagli» acceso (anche se «Mostra titoli» era salvato acceso; la voce sparisce dal pannello), consigliati della musica («Vedi altro» passa dentro il riquadro). Nome dentro il riquadro se manca l'immagine; il lettore dello schermo legge ancora titolo e anno (per le serie di una persona, anche gli episodi). Invariati Home, ricerca, generi, «Vedi tutti», Scopri, album e artisti. «Mostra dettagli» vale per ogni griglia della libreria, quindi anche per le pagine dei titoli di un genere se acceso. File in `ui/redesign/`: `person/PersonContent.kt`, `search/SearchCards.kt`, `library/`, `home/StoryRow.kt`, `music/MusicLibraryPage.kt`, `MovieContent.kt`, `TitleData.kt`. Test: `PersonContentTest`, `CollectionPlaylistTest`, `LibraryTest`. **Non provato** su TV.

*Rimozione*: con la nuova interfaccia.

## 56. Contenuti in evidenza: titoli diversi a ogni aggiornamento (1 gennaio 2027)

Solo ordini Casuale e Dinamico. Sostituisce il riposo di 21 giorni e la regola «4 ore o un altro giorno» della voce 21.

- **Rotazione**: si salva solo quando ogni titolo è stato mostrato l'ultima volta (`featured_seen_<server>`, al massimo 2000). Prima i mai mostrati, poi quelli mostrati da più tempo, anche con «Cambia titoli adesso». La vecchia memoria `featured_shown_<server>` non si legge più. Casuale chiede 100 titoli a caso per richiesta: in librerie molto più grandi un mai mostrato può non capitare nell'estrazione.
- **Dinamico**: la rotazione è dentro ciascun tipo. Novità: solo le 10 più recenti in totale (o il triplo dei posti, se sono più di 3), entro 14 giorni. Per te: ordine di somiglianza del server, partendo dal titolo visto successivo tra gli ultimi 3. Serie che seguo: la stessa resta se non ce n'è un'altra.
- **«Aggiorna i titoli»** (`FeaturedRefresh`, campo `refresh` di `FeaturedFilters`, predefinito ogni 4 ore; i filtri salvati restano): il tempo si conta dall'ultimo cambio (`changedAt` in `DrawnTitles`) e si guarda quando l'app si apre o riprende e quando si torna nella Home, mai mentre è a schermo. «Ogni giorno», «3 giorni», «settimana» contano i giorni di calendario. Un film iniziato viene sostituito senza spostare il conto.

**Limiti**: un player esterno conta come uscita e rientro nell'app; cambiata la voce, al ritorno dalle impostazioni vale subito la nuova regola (se il tempo è già passato i titoli cambiano); i titoli salvati prima di questo aggiornamento cambiano alla prima occasione. File: `ui/redesign/home/Featured*.kt`, `HomeScreen.kt`, `StoryRows.kt`, `settings/FeaturedSettingsPage.kt`. Test: `FeaturedDynamicTest`, `FeaturedFiltersTest`, `FeaturedSettingsTest`. **Non provato** con un server vero né su TV.

*Rimozione*: con la nuova interfaccia.

## 57. Lingue: una sola voce per lingua (2 gennaio 2027)

Sulla Fire TV (Android 7.1.2) comparivano sia «eng»/«ita» sia «inglese»/«italiano». **Causa probabile, non riprodotta** (i test non usano le tabelle di Android): il riconoscimento si affidava alle tabelle del sistema per passare da tre a due lettere e per dare il nome; dove mancano, la sigla a tre lettere resta una lingua a parte. Inoltre i nomi per esteso («Italian») non erano riconosciuti da nessuna parte.

- `util/LanguageTable.kt` (nuovo, generato dai dati del JDK): sigle a 2 e 3 lettere e nomi in inglese, italiano e nella lingua stessa; `LanguageCodes.kt` aggiunge le sigle doppie e altri nomi, ignora maiuscole, spazi, paese e parentesi, mette l'iniziale maiuscola. Una sigla sconosciuta resta com'è. Le regole di scelta delle tracce non cambiano.
- **Richieste al server** (`GetItemsFilter.applyTo`, `languageSpellings`): per ogni lingua scelta vanno le sigle, i nomi e le scritture viste dal server dall'avvio; le scelte salvate restano valide e non vengono riscritte. Una scrittura insolita (per esempio «it-IT») mai salvata è nota solo dopo che l'elenco dei filtri è stato letto.
- **Lingue preferite** (`ServerLanguages.kt`): nome nella lingua dell'app, ordine alfabetico, ricerca per nome italiano, inglese e sigla; le varianti del server restano separate. Si salva la sigla a tre lettere come prima: varianti con la stessa sigla non si distinguono dopo la scelta. La vecchia schermata di upstream non cambia.
- File upstream toccati: `LanguageCodes.kt`, `GetItemsFilter.kt`, `FilterOptionCache.kt`, `UserPreferencesViewModel.kt`, `PreferredLanguage.kt`, `SimpleMediaStream.kt`, `personal/SubtitlesKey.kt`, `SpecialPanels.kt`.

Test: `LanguageCodesTest`, `FeaturedFiltersTest`. **Non provato** su Android 7.1 né con un server vero.

*Rimozione*: quando upstream riconosce le lingue allo stesso modo.

## Modifiche per l'indipendenza dell'applicazione (riepilogo)

Nessun'altra modifica al codice dell'app. L'indipendenza è ottenuta con: applicationId/etichetta propri, chiave propria, updater disattivato. Restano invariati e puntano ancora all'upstream: l'URL di default dell'aggiornamento in `AppPreference.UpdateUrl` e i commenti con link GitHub (inerti con updater disattivato); Discover/Seerr (`DISCOVER_ENABLED`) segue il flavor.

## 58. Collezioni: card «Mostra altro», ordine delle righe e ordine interno (2 gennaio 2027)

**Righe delle schede** di film e serie: tutti gli elementi della collezione, di ogni tipo, tranne il titolo aperto, fino a 25, con una sola forma di copertina. Un episodio ha la locandina della serie, in alto le sue informazioni; OK apre la serie su quell'episodio. Dalla collezione più piccola, a parità l'ordine del server; compaiono insieme, quando si conosce il contenuto di tutte. Senza altro oltre al titolo aperto, o se il caricamento fallisce, la riga non c'è (si riprova alla prossima apertura). Una richiesta per collezione.

**Card finale** «Mostra altro», la stessa della Home: nelle schede solo con più di 25 elementi, dopo il venticinquesimo. Nella Home solo se la riga ha raggiunto il suo limite e lascia fuori qualcosa tra ciò che passa i filtri; nelle righe che guardano dentro le serie si contano le serie (si legge tutto il contenuto, senza immagini, solo a riga piena: prima la card compariva anche con il numero esatto). In alto si legge solo «Mostra altro»; il lettore dello schermo dice anche il nome della collezione. Apre la pagina della collezione. File: `ui/redesign/CollectionRows.kt`, `MovieRows.kt`, `MovieContent.kt`, `SeriesContent.kt`, `home/StoryRow.kt` (`ViewMoreCard`), `home/FocusedStory.kt`, `home/HomeScreen.kt`, `services/HomeDataService.kt`, `util/LoadingState.kt`.

**Ordine dentro una collezione.** Richieste non ricorsive e senza `sortBy`: il server risponde secondo il `displayOrder` (data di uscita, nome, o l'ordine della lista). Verificato su un Jellyfin 12.4.0 ufficiale avviato in locale con file inventati, per i tre valori, con `excludeItemIds` (applicato prima di `limit`) e `startIndex`. Vale per righe, riproduzione della collezione (`PlaylistCreator.createInCollectionOrder`: una serie, al suo posto, diventa i suoi episodi; una collezione annidata i suoi titoli) e prossimo film. Se nella pagina è stato scelto un altro ordine, la riproduzione segue quello. La casuale non cambia. Nel pannello Ordina della collezione «Predefinita» diventa «Ordine della collezione».

**Limiti.** Una riga di Home «ricorsiva» di una collezione (non creabile dalle impostazioni dell'app) tiene la card com'era, ma apre la collezione. Con un filtro attivo, una serie che il filtro esclude a livello di serie non contribuisce episodi alla riproduzione. Il prossimo film resta limitato ai film e alle prime 100 voci, come prima.

## 59. Menu principale: Impostazioni in fondo (2 gennaio 2027)

Impostazioni è un gruppo a sé (`SETTINGS_GROUP`), a 22 dp dal bordo basso, con almeno 10 dp dall'ultima voce; il resto del menu non si sposta. Con troppe voci è l'ultima della lista che scorre. `menu/MainMenuPanel.kt`, `menu/MainMenuScaffold.kt`.

## 60. Icone: nuova Home, Kitsune al posto del fantasmino (2 gennaio 2027)

`personal_ic_menu_home.xml` ridisegnata; nuova `personal_ic_kitsune.xml` (`kitsune`) nello stesso posto della griglia, tracciati da `icone_home_kitsune.svg`. Tolti disegno, testi e identificativo `ghost`: una scelta salvata torna ad «Automatica». Le regole automatiche non cambiano.


## 61. Pagina della serie: trama intera dell'episodio (2 gennaio 2027)

Con il focus su un episodio comandi e nome della serie lasciano il posto all'episodio: titolo (36 sp, una riga, sempre alla stessa altezza), dati, qualità · lingua e canali dell'audio · sottotitoli (riga riservata anche in attesa), trama in tutte le righe intere fino alle stagioni. Larga 500 dp, se non basta 630, 700 o 760 con lo scurimento che si estende altrettanto; oltre, puntini. Scelte dove mancava un dettaglio: i tre passi di larghezza; il codec dell'audio non è nella riga dell'episodio (come nel disegno); al cambio di episodio il nuovo testo entra in dissolvenza di 180 ms; senza un tasto premuto dall'apertura il cambio è immediato. Nel menu dell'episodio «Informazioni sui media» è «Trama e informazioni». File: `ui/redesign/EpisodeStory.kt` (nuovo), `SeriesContent.kt`, `LiftLayout.kt` (`LiftPanel`), `PageBackdrop.kt` (`reach` di `pageVeil`), `StreamBadges.kt`, `Story.kt`, `SeriesScreen.kt`, `ui/components/ContextMenu.kt` (`namesPlot`). Test: `SeriesContentTest`. **Non provato** su TV.

## 62. Barra di avanzamento di «Riprendi» fino al bordo (2 gennaio 2027)

Difetto: la barra era un rettangolo dentro il tasto, e la curva del tasto (alta quanto il tasto) ne tagliava l'inizio: all'1% non si vedeva nulla. Ora è l'intersezione tra la forma del tasto e la sua striscia di 3 dp, disegnata sopra il tasto, lunga almeno 16 dp (`progressBar` in `ui/redesign/NamedKeys.kt`). Test: `KeyProgressTest`.

## 63. Copertine con la curva continua (2 gennaio 2027)

Al posto degli angoli da 4 dp, la curva dei tasti con misura massima 23 dp (`CoverCurve` in `ui/playback/personal/ContinuousShape.kt`, `PlayerTheme.ImageShape`: si cambia lì). Vale per copertine, immagini dello stesso tipo, riquadri senza immagine o in caricamento, «Mostra altro», foto nella griglia; segni sopra le copertine, lettere e riquadro della trama restano a 4 dp (`SmallShape`).

**Bordi.** Prima di Android 9 Compose ritaglia una forma libera con `canvas.clipPath` (`OutlineResolver`), che non sfuma i bordi. Quindi nessun ritaglio: l'immagine è il riempimento della forma (`ui/redesign/CoverImage.kt`, `BitmapShader` dentro `AsyncImage`), fondi, oscuramento e barra sono disegnati con la stessa forma, senza livelli fuori schermo. Il bordo del focus è il contorno con tratto di 4 dp dietro l'immagine (`FocusOutline.kt`); il menu accanto lascia chiara immagine più 2 dp (`MenuBeside.kt`). Nuove immagini di questo tipo: usare `CoverImage`.

**Limiti.** Un'immagine non bitmap (GIF animata) in una copertina resta con gli angoli vivi. Bordi e fluidità **non provati** su TV. File di upstream toccato: `ui/cards/ItemCardImage.kt` (solo con la nuova interfaccia). Test: `CoverCurveTest`, `ContinuousShapeTest`, `MenuBesideTest`.

## 64. Passaggio tra episodi: scorrimento leggero (2 gennaio 2027)

Al posto della dissolvenza: il testo vecchio esce in 70 ms spostandosi di 10 dp dal lato opposto, il nuovo entra in 170 ms da 16 dp dal lato del movimento, curva (.2, 0, 0, 1); solo `graphicsLayer`. Immediato se il cambio arriva entro 260 ms dal precedente, a tasto tenuto, senza animazioni di sistema, o mentre il riquadro sta ancora entrando. File: `ui/redesign/EpisodeStory.kt`, `SeriesContent.kt`. Test: `SeriesStoryChangeTest`.

## 65. «Riprendi»: barra dentro il tasto, grigia con il focus (2 gennaio 2027)

Supera la voce 62 sul metodo: il contorno faceva sporgere la barra. Ora i tasti lunghi disegnano il fondo una volta sola, un percorso e due colori (`BitmapShader`, senza ritaglio né livelli), in `ui/redesign/NamedKeys.kt`; con il focus la barra è il colore del testo al 45%. Sulle copertine la barra resta dentro la curva; sui pixel sfumati del bordo si somma all'immagine. Test: `KeyProgressTest`, `CoverCurveTest`.

## 66. Curva delle copertine su finestre e pannelli (2 gennaio 2027)

`PlayerTheme.PanelShape` è `ImageShape`: finestre, pannelli, menu, popup (prima 12 dp), riquadro della trama, riquadro in caricamento delle griglie di Scopri e ricerca vocale (`components/VoiceSearchButton.kt`, solo nuova interfaccia). Sfondi disegnati con la forma, tolti i `clip` in `dialogs/PanelDialogs.kt`. Invariati tasti, righe, campi, segni, lettere, barre, interruttori, elementi rotondi, menu principale, `StageShape`, celle della guida. Test: `PanelShapeTest`.

## 67. Dall'ultimo episodio alla stagione successiva, e viceversa (2 gennaio 2027)

Destra sull'ultimo episodio apre la stagione successiva sul primo; sinistra sul primo la precedente sull'ultimo, con `TabMotion`. A tasto tenuto ci si ferma a fine stagione. Estremi della serie, Indietro e cambio dai nomi invariati; RTL invertito. Durante il caricamento il focus aspetta su un punto invisibile (`ui/redesign/SeasonCrossing.kt`); stagione vuota o in errore: focus sul nome. Se gli episodi non ci sono ancora, i vecchi escono subito, i nuovi entrano all'arrivo con la normale entrata e i riquadri vuoti compaiono solo dopo 300 ms (`rememberEntering` in `EpisodeRow.kt`; il cambio dai nomi è invariato). Durata misurata uguale a quella dai nomi: 176 ms l'uscita, 608 ms fino a schede ferme. Scelta: le ripetizioni della pressione che ha cambiato stagione sono ignorate. Limite: con moltissime stagioni, se il server non manda la successiva si esce con su, giù o Indietro. File anche: `SeriesContent.kt`, `EpisodeRow.kt`, `FocusTabs.kt` (`TabMotion.enter` con `focused`). Test: `SeriesContentTest`, `SeriesPageTest`.
