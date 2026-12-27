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
| 7 | Predefiniti, ordine e traduzioni italiane delle impostazioni Next Up | — (direttamente su `main`) | vedi `UPSTREAM_SYNC.md` | — (solo privato) |
| 8 | Overlay di riproduzione, scrubbing e Up Next in stile Netflix | `feature/playback-ui-redesign` | non ancora committato | — (solo privato) |
| 9 | Redesign dell'interfaccia: base comune e scheda film (fasi 1 e 2) | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo privato) |
| 10 | Redesign dell'interfaccia: librerie (fase 5, blocco 1) | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo privato) |
| 12 | Redesign dell'interfaccia: Scopri (fase 6) | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo privato) |
| 13 | Redesign dell'interfaccia: Consigliati nelle librerie di film e serie | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo privato) |
| 14 | Redesign dell'interfaccia: impostazioni, accesso e finestre (fase 7) | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo privato) |
| 15 | Nuovo stile: caratteri, sfondo, focus, Home, film, serie, menu e player | `feature/app-ui-redesign` | sul ramo (non unito a `main`) | — (solo privato) |

---

## 1. Next Up per le saghe cinematografiche

- **Scopo**: dopo un film appartenente a una collezione, proporre il film successivo come Next Up, come per gli episodi.
- **Comportamento atteso**:
  - Nuova preferenza `MovieCollectionNextUp`, "Next up for movies in collections" (predefinita **attiva** per le nuove installazioni, vedi voce 7).
  - Usa solo la collezione corrispondente alla collezione TMDb del film; collezioni manuali o tematiche sono ignorate.
  - I film vengono accodati dal film selezionato, nell'ordine di visualizzazione della collezione, con ripiego sulla data di première; le parti aggiuntive di un film restano accodate come prima.
  - "Auto play next up" diventa a 3 valori: disabilitato / solo episodi / episodi e film. Le impostazioni esistenti mantengono il comportamento (mappate su `auto_play_next` + `auto_play_next_movies`). Predefinito per le nuove installazioni: Disabilitato (vedi voce 7).
  - Dopo essere passati a un altro film della collezione, tornando indietro si vedono i dettagli dell'ultimo film riprodotto, non del primo (`NavigationManager`).
- **File** (`app/src/main/java/com/github/damontecres/wholphin/`): `data/model/Playlist.kt`, `preferences/AppPreference.kt`, `preferences/AppPreferencesSerializer.kt`, `services/NavigationManager.kt`, `services/PlaylistCreator.kt`, `ui/playback/PlaybackViewModel.kt`; `app/src/main/proto/WholphinDataStore.proto` (`PlaybackPreferences.movie_collection_next_up = 27`, `auto_play_next_movies = 28`); `app/src/main/res/values/strings.xml` (stringhe e array `auto_play_next_*`, `movie_collection_next_up*`).
- **Dipendenze**: condivide `PlaybackViewModel.kt` e `PlaybackViewModelTests.kt` con la voce 2 (conflitto di soli import risolto: tenere entrambi). Nessuna dipendenza da modifiche del server.
- **Test**: `preferences/AutoPlayNextPreferenceTest`, `services/NavigationManagerTest`, `services/PlaylistCreatorTest`, `ui/playback/PlaybackViewModelTests`.
- **Attenzione sync**: i numeri di campo proto 27/28 sono salvati nelle preferenze sulla Fire TV. Se l'upstream dovesse usarli per altro, non rinumerare senza una migrazione dei dati.
- **Rimozione**: quando l'upstream offre Next Up (e auto play) per i film di una collezione con comportamento equivalente (stessa selezione per collezione TMDb, ordinamento, impostazioni esistenti preservate). Verificare equivalenza funzionale prima di eliminare; mantenere il mapping delle preferenze proto già salvate.

## 2. Modalità "Automatic" per Next Up

- **Scopo**: scegliere automaticamente quando mostrare Next Up usando i segmenti media (Outro) del server.
- **Comportamento atteso**: nuovo valore `ShowNextUpWhen.AUTOMATIC` (=3, etichetta "Automatic"). Visualizzato prima di "Mai" e predefinito per le nuove installazioni (vedi voce 7). Se un Outro termina entro 5 secondi dalla fine del video, Next Up compare all'inizio dell'Outro e l'Outro non viene saltato automaticamente mentre Next Up è visibile. Altrimenti (es. scena post-credits) gli Outro seguono l'impostazione di skip e Next Up compare a fine riproduzione.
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
  1. **Show next up / "Mostra prossimo episodio"** (`AppPreference.ShowNextUpTiming`): ordine visualizzato **Fine riproduzione, Durante i titoli di coda, Automatico, Mai**; predefinito **Automatico** (`ShowNextUpWhen.AUTOMATIC`). Cambia solo l'ordine di visualizzazione: i numeri dell'enum protobuf restano `END_OF_PLAYBACK=0`, `DURING_CREDITS=1`, `NEXT_UP_NEVER=2`, `AUTOMATIC=3` e **non vanno mai modificati**. L'ordine è definito in due punti da tenere allineati: `ShowNextUpDisplayOrder` in `AppPreference.kt` (mappa indice → valore) e l'array `show_next_up_when_options` in `res/values/strings.xml`.
  2. **Next up for movies in collections** (`AppPreference.MovieCollectionNextUp`): predefinito **attivo**.
  3. **Auto play next up / "Riproduci automaticamente il prossimo episodio"** (`AppPreference.AutoPlayNextUp`): predefinito **Disabilitato** (0). Etichette italiane: **Disabilitato**, **Solo episodi**, **Episodi e film**.
  4. Traduzioni italiane di titolo, descrizione e opzioni di (2) e (3) in `personal/res/values-it/personal_strings.xml` (sovrapposto come le altre risorse personali; l'inglese in `values/strings.xml` è invariato, le altre lingue ricadono sull'inglese). Terminologia coerente con `values-it` upstream: "Disabilitato", "Automatico", "Episodi", "Collezione", "Film", "Prossimo episodio".
- **Logica**: invariata (voci 1 e 2). Cambiano solo `defaultValue` (usati da `AppPreferencesSerializer.defaultValue`) e la presentazione.
- **Effetto sui dati esistenti**: i nuovi predefiniti valgono **solo per un DataStore nuovo** (prima installazione o dati app cancellati). Un'installazione già avviata ha il file delle preferenze già scritto e conserva i valori salvati; non è stata aggiunta nessuna migrazione in `AppUpgradeHandler`. In proto3 un valore uguale al default del campo (`false`, enum `0`) non è distinguibile da "mai impostato": una migrazione "solo per i non configurati" non è quindi affidabile senza un marcatore di versione.
- **File**: `app/src/main/java/com/github/damontecres/wholphin/preferences/AppPreference.kt`, `app/src/main/res/values/strings.xml` (ordine dell'array), `personal/res/values-it/personal_strings.xml`.
- **Test**: `ui/playback/TerminalOutroTest` (numeri enum stabili, ordine di visualizzazione, predefinito Automatico), `preferences/AutoPlayNextPreferenceTest` (predefiniti di una nuova installazione).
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

- **Scopo**: aspetto approvato dal proprietario il 26 dicembre 2026. Prima parte; librerie, pannelli, Scopri, playlist e accesso sono da rivedere. **Dove contraddice le voci 8–14 sull'aspetto vale questa.**
- **Stato**: le pagine solo con «Nuova interfaccia»; il player sempre, solo nell'aspetto. Musica, Live TV e foto invariati. Nessuna impostazione, chiave salvata o valore predefinito cambiato.
- **Sostituisce**: tasti squadrati `#555555` nelle schede e nel player, accento sulle funzioni attive e sull'avanzamento, contorno di 3 dp, base bianca delle persone, fondale originale di Wholphin in Home, film e serie, menu sospeso con icone e titoli dei gruppi.
- **File nuovi**: in `ui/redesign/` `NewLook` (caratteri, fondo, `OriginalLook`), `PageBackdrop` (sfondo a tutto schermo e velo), `NamedKeys` (tasti con nome), `CardMarks` (il segno delle schede), `TitleData` (riga dei dati), `ItemDetails` (riga dati di prima, per le librerie); `personal/res/font/`, `personal/res/raw/` (licenza e `personal_keep.xml`), `personal_ic_watched_filled.xml`, testi `personal_key_*`, `personal_time_*`. Test: `PageBackdropTest`, `TitleDataTest`, `Stage` (paesaggi finti per le schermate).
- **File upstream toccati**: `services/BackdropService.kt` (`wanted`, `fullScreen`), `ui/nav/ApplicationContent.kt` (fondo e aspetto della pagina), `ui/cards/ItemCardImage.kt` (segni, solo nel nuovo aspetto), `ui/components/ContextMenu.kt` (`onPage`: niente Riproduci doppio e «Trama e informazioni» nel pannello Altro), `ui/data/ItemDetailsDialogInfo.kt` (frase, regia, durata residua).
- **Correzioni dopo la prova su Fire TV (27 dicembre 2026)**: scorrimento costante, copertine in anticipo, sfondo che lascia i suoi colori, una sola ombra del menu, pagine più in alto, Cast in Altro, Dettagli sotto Riproduci, Play/Pausa tondo. File nuovi: `ImageQueue` (anticipo e precedenze delle immagini), `CastPanel`; test `HomeImagesTest`. File upstream toccati: `ui/CoilConfig.kt` (ascoltatore delle immagini) e `ui/components/ContextMenu.kt` (`firstItems`). Cause, misure e non verificato: `personal/docs/app-ui/nuovo-stile-correzioni.md`.
- **Altezze, tasti lunghi e tre aggiunte (27 dicembre 2026)**, rapporto `personal/docs/app-ui/evidenza-e-menu.md`:
  - **Trama nelle righe** di film e serie, come in Home (`RowPlaces.OfATitle`). File upstream toccato: `ui/detail/movie/MovieViewModel.kt` (genere nei campi di Simili).
  - **«Contenuti in evidenza» è una pagina di impostazioni** (`ui/redesign/settings/FeaturedSettingsPage.kt`, filtri e richieste in `ui/redesign/home/FeaturedFilters.kt`). L'interruttore salvato è quello di prima (campo 101); i filtri stanno in `KeyValueService`, uno per utente e server, chiave `<utente>_featured_<server>`. Con i valori predefiniti, o cambiando solo il numero di titoli, la Home fa ciò che faceva. File upstream toccati: `ui/nav/Destination.kt` (`FeaturedSettings`), `ui/nav/DestinationContent.kt`, `preferences/AppPreference.kt`. Test: `FeaturedFiltersTest`, `FeaturedSettingsTest`, `HomeRowsTest`.
  - **☰ come OK tenuto premuto** (`ui/redesign/MenuKey.kt`), solo con «Nuova interfaccia». File upstream toccati: `MainContent.kt`, `ui/components/Dialogs.kt` (`DialogPopup`). Test: `MenuKeyTest`.
- **Perfezionamenti dopo la prova su Fire TV (27 dicembre 2026)**, rapporto `personal/docs/app-ui/perfezionamenti.md`. Dove contraddice ciò che precede vale questa voce:
  - **File nuovi** in `ui/redesign/`: `PageTheme`, `MenuBeside`, `FormField`, `StartLoading`, `settings/SettingsBackTo`, `settings/ValueRow`, con i test. Campo proto nuovo: 102 `page_theme` (100 e 101 invariati).
  - **File upstream toccati**: `MainActivity.kt` e `MainContent.kt` (solo l'aspetto del caricamento), `ui/components/CircularProgress.kt` (cerchio del player dentro `NewLook`), `ui/playback/PlaybackPage.kt` (`skipFade`), `ui/detail/PlaylistList.kt` (il fondo della finestra delle playlist segue il tema), `WholphinDataStore.proto`.
  - **Colore secondario** è il nome, solo nella nuova interfaccia, dell'impostazione di upstream per il tema; valori e chiave invariati. **Tema applicazione** è solo nostra.
- **Comandi del player (27 dicembre 2026)**, rapporto `personal/docs/app-ui/player-comandi.md`. Vale sempre, anche con «Nuova interfaccia» spenta. File nuovi: `ui/playback/personal/{LonePlayKey,ControlsMotion}.kt`; tolto `PauseBadge.kt`. File upstream toccati: `PlaybackPage.kt` (OK, tasti Pausa e Play, icona), `PlaybackKeyHandler.kt` (`onOk`, nullo nella musica, che resta com'era), `overlay/PlaybackOverlay.kt`. Test in `PlaybackPageInteractionTest`.
- **Regole e misure**: [`personal/docs/DESIGN_SYSTEM.md`](personal/docs/DESIGN_SYSTEM.md). **Rapporto, scelte e non verificato**: `personal/docs/app-ui/nuovo-stile.md`.
- **Rimozione**: solo su richiesta del proprietario; i commit sono separati per argomento.

## Modifiche per l'indipendenza dell'applicazione (riepilogo)

Nessun'altra modifica al codice dell'app. L'indipendenza è ottenuta con: applicationId/etichetta propri, chiave propria, updater disattivato. Restano invariati e puntano ancora all'upstream: l'URL di default dell'aggiornamento in `AppPreference.UpdateUrl` e i commenti con link GitHub (inerti con updater disattivato); Discover/Seerr (`DISCOVER_ENABLED`) segue il flavor.
