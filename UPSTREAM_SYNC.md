# UPSTREAM_SYNC.md — registro delle sincronizzazioni con damontecres/Wholphin

Aggiornare questo file a ogni sincronizzazione (aggiungere una nuova sezione in cima, mantenere la precedente come storico sintetico).

## Sincronizzazione corrente — 2026-12-28 (sul ramo `feature/app-ui-redesign`, `main` non toccato)

- **Upstream integrato**: `main` @ `993188ddde026df7a4e5338cf82d2f57d78a48fe` (`v1.1.2-77`). **È l'hash di partenza della prossima sincronizzazione.** Tag `v*`/`p*`: 63.
- **Commit da compilare**: `a5d1337d7e90d09a6cf5d617c69c8089c3cb693a` ([`personal/docs/BUILD_APK.md`](personal/docs/BUILD_APK.md)).
- **Novità**: `33b7acc9` credenziali cifrate nel database e nelle preferenze; `f048c368` «Riproduci» nel menu di album e brani; `993188dd` limite di canali audio anche nella transcodifica. Nessun altro commit.
- **Conflitti**: nessuno nel testo. Adattati a mano: test di accesso (`accessToken` è un `EncryptedString`), `ContextMenuMusicPlayTest` (il nostro menu ha `onDismiss`), menu della nuova interfaccia per la musica.
- **Difetti trovati nell'aggiornamento e corretti**: password vuota inviata a Seerr, doppia chiave al primo avvio, chiave illeggibile (`PERSONAL_CHANGES.md`, voce 16).
- **Chi aggiorna resta collegato**: un token in chiaro si legge e viene riscritto cifrato; uno cifrato resta uguale; uno non decifrabile viene rifiutato dal server e porta al login. Provato con un database vero nei test e un archivio di chiavi finto; **non su un dispositivo**.
- **Personalizzazioni**: tutte mantenute, nessuna diventata ufficiale. Invariati Next Up (numeri, ordine, predefiniti, traduzioni), `showGoToSeries`, proto, schema Room, `applicationId`, icona e banner, updater disattivato.
- **Controlli**: `testDefaultDebugUnitTest` 1217 test, 19 saltati (producono solo schermate o filmati, su richiesta), 1 fallito: `MovieContentTest.theMenuOpensBesideWhatWasPressed` pretendeva ancora che il menu non coprisse la trama; aggiornato alla regola approvata e ripetuta solo la sua classe (24/0). ktlint 1.8.0 sui file Kotlin diversi da upstream: 0. `lintDefaultRelease` 252 errori / 124 avvisi / 3 suggerimenti, nessun errore nei file personali. `assembleDefaultDebug` e `assembleDefaultRelease` riusciti (non firmati per la release, senza MPV né decoder: qui non sono disponibili); APK eliminati. `PERSONAL_REVISION` invariata.
- **Non provato su TV**: elenco in [`personal/docs/PROVA_TV.md`](personal/docs/PROVA_TV.md).

## Interventi dopo la sincronizzazione del 2026-12-21

### 2027-01-02 — Cambio di episodio e di stagione, barra, curva di finestre e pannelli (nessuna nuova sync upstream)

- Voci 64–67 di `PERSONAL_CHANGES.md` (la 67 ritoccata per le stagioni non ancora caricate). Nessun dato salvato cambiato. Nuovo punto di attrito: `ui/components/VoiceSearchButton.kt`. Controlli in `personal/docs/BUILD_APK.md`.

### 2027-01-02 — Trama dell'episodio, barra di «Riprendi», curva delle copertine (nessuna nuova sync upstream)

- Voci 61, 62 e 63 di `PERSONAL_CHANGES.md`. Nessun dato salvato cambiato. Nuovo punto di attrito: `ui/cards/ItemCardImage.kt`. Controlli in `personal/docs/BUILD_APK.md`.

### 2027-01-02 — «Mostra altro» solo dopo una riga piena (nessuna nuova sync upstream)

- Voce 58 di `PERSONAL_CHANGES.md` aggiornata. Nessun dato salvato cambiato. Solo i test delle parti toccate.

### 2027-01-02 — Collezioni, Impostazioni in fondo al menu, icone (nessuna nuova sync upstream)

- Voci 58, 59 e 60 di `PERSONAL_CHANGES.md`. Nessuna preferenza proto né schema Room cambiati; `PERSONAL_REVISION` invariata.
- Punti nuovi di attrito con upstream: `PlaylistCreator.kt`, `HomeDataService.kt` (`fetchDataForByParent`), `LoadingState.kt`, `PlaybackViewModel.kt` (ordine predefinito di una collezione).
- Suite completa 1743 test, 0 falliti, 31 saltati; `lintDefaultRelease` 252 / 149 / 3. Build release e debug non eseguite; niente provato su TV.

### 2027-01-02 — Lingue: una sola voce per ogni lingua (nessuna nuova sync upstream)

- Voce 57 di `PERSONAL_CHANGES.md`. Nessuna preferenza proto né schema Room cambiati; `PERSONAL_REVISION` invariata.
- Suite completa 1738 test, 31 saltati, 1 fallito poi corretto e ripetuto; `lintDefaultRelease` 252 / 149 / 3. Build release e debug non eseguite; niente provato su TV.

### 2027-01-01 — Copertine senza scritte (correzione) e aggiornamento dei titoli in evidenza (nessuna nuova sync upstream)

- Voci 55–56 di `PERSONAL_CHANGES.md`. Nessuna preferenza proto né schema Room cambiati; nessuna libreria aggiornata; `PERSONAL_REVISION` invariata.
- Eseguiti solo i test delle parti toccate e `ktlint`; non eseguiti suite completa, lint, build di rilascio; niente provato su TV.

### 2027-01-01 — Copertine nelle schede, contenuti in evidenza, icone delle librerie (nessuna nuova sync upstream)

- Voci 51–54 di `PERSONAL_CHANGES.md`. Nessuna preferenza proto né schema Room cambiati; nessuna libreria aggiornata; `PERSONAL_REVISION` invariata.
- Suite completa 1726 test, 31 saltati, 0 falliti; `lintDefaultRelease` 252 errori / 149 avvisi / 3 suggerimenti; build di rilascio e debug non eseguite; niente provato su TV.

### 2027-01-01 — Sotto la copertina con il menu aperto non resta chiaro niente (nessuna nuova sync upstream)

- Di copertine ed episodi è chiara solo l'immagine con il filo bianco.
- Eseguiti solo i test della parte toccata e `ktlint`; non eseguiti suite completa, lint, build di rilascio; niente provato su TV.

### 2026-12-31 — Parte chiara attorno all'elemento con il menu aperto (nessuna nuova sync upstream)

- La parte non scurita segue la forma dell'elemento premuto (`PERSONAL_CHANGES.md`).
- Eseguiti solo i test della parte toccata e `ktlint` sui file cambiati; non eseguiti suite completa, lint, build di rilascio; niente provato su TV.

### 2026-12-31 — Tasto ☰, bussola e stella per l'animazione (nessuna nuova sync upstream)

- ☰ apre il menu principale, tranne sugli episodi nella scheda di una serie; bussola per «Scopri»; stella per le librerie di animazione (`PERSONAL_CHANGES.md`).
- Eseguiti solo i test delle parti toccate e `ktlint` sui file cambiati; non eseguiti suite completa, lint, build di rilascio; niente provato su TV.

### 2026-12-31 — Menu principale e Indietro nelle schede (nessuna nuova sync upstream)

`PERSONAL_CHANGES.md`, voci 49 e 50. Eseguiti solo i test delle parti toccate; non eseguiti suite completa, `ktlint`, lint e build release; non provato su TV.

### 2026-12-31 — Episodio scelto in una collezione (nessuna nuova sync upstream)

`PERSONAL_CHANGES.md`, voce 48. Nessun file upstream in più (`HomeDataService.kt` era già personalizzato). Test della scheda della serie, delle righe di Home e delle collezioni, di raccolte, playlist e menu passati; `ktlint` sui file cambiati. Non eseguiti suite completa, lint e build release; non provato su TV. `PERSONAL_REVISION` invariata.

### 2026-12-31 — «Guarda insieme» (SyncPlay) (nessuna nuova sync upstream)

`PERSONAL_CHANGES.md`, voce 47. Punti di attrito nuovi alla prossima sync: `PlaybackViewModel.kt`, `PlaybackPage.kt`, `ContextMenu.kt`, `Destination.kt`, `MediaSessionPlayer.kt`. Ogni nuovo comando di riproduzione dell'upstream deve passare da `PlayerCommands`. Poi suite completa (1623 test, 27 saltati, 0 falliti) e `lintDefaultRelease` (252 errori, 152 avvisi, 3 suggerimenti); build release e debug non eseguite; non provato con un server, su TV o con MPV. `PERSONAL_REVISION` invariata.

### 2026-12-31 — Focus sempre presente e crash al tasto durante il caricamento (nessuna nuova sync upstream)

`PERSONAL_CHANGES.md`, voce 46. Toccato in più il file upstream `MainActivity.kt` (tre righe in `dispatchKeyEvent`). Test di menu, librerie, raccolte e playlist, Consigliati, righe di Home, contenuti in evidenza e linguette passati; `ktlint` pulito sui file cambiati. Non eseguiti suite completa, lint e build release; non provato su TV; crash non riprodotto. `PERSONAL_REVISION` invariata.

### 2026-12-31 — Finestre e guida TV (nessuna nuova sync upstream)

`PERSONAL_CHANGES.md`, voce 45. Solo test mirati e `ktlint`; suite completa, lint e build release non eseguiti; non provato su TV. `PERSONAL_REVISION` invariata.

### 2026-12-31 — Rotella infinita nelle raccolte e sfondo rimasto (nessuna nuova sync upstream)

`PERSONAL_CHANGES.md`, voce 35. Suite `testDefaultDebugUnitTest` 1527 test, 19 saltati, nessun fallimento; `ktlint` pulito sui file toccati; `assembleDefaultRelease` riuscita (senza chiave, APK eliminati); `lintDefaultRelease` 252 errori / 139 avvisi / 3 suggerimenti, come prima. Build debug non eseguita; non provato su TV. `PERSONAL_REVISION` invariata.

### 2026-12-31 — Testata delle librerie, lingue in evidenza, correzioni a rotella e popup (nessuna nuova sync upstream)

`PERSONAL_CHANGES.md`, voci 32–34. Suite `testDefaultDebugUnitTest` 1520 test, 19 saltati, nessun fallimento; `ktlint` pulito sui file toccati; `assembleDefaultRelease` riuscita (senza chiave, APK eliminati); `lintDefaultRelease` 252 errori / 139 avvisi / 3 suggerimenti (corretto un errore rimasto dai sottotitoli tornando indietro; gli avvisi non sono stati confrontati uno per uno con la base). Dopo suite e build è cambiata solo un'annotazione, controllata con il lint. Build debug non eseguita; non provato su TV né con un server vero. `PERSONAL_REVISION` invariata.

### 2026-12-31 — Rotella dei valori e Contenuti in evidenza (nessuna nuova sync upstream)

`PERSONAL_CHANGES.md`, voci 27–31. Suite `testDefaultDebugUnitTest` 1507 test, 19 saltati, nessun fallimento; `ktlint` pulito; `assembleDefaultRelease` riuscita (APK non distribuito). Non eseguiti lint e build debug; non provato su TV né con un server vero.

### 2026-12-31 — Spiegazioni sulla riga scelta e sottotitoli tornando indietro (nessuna nuova sync upstream)

`PERSONAL_CHANGES.md`, voci 25 e 26. Controlli sulle parti toccate: `PlaybackViewModelTests` 122, `RewindSubtitlesTest` 4, test delle impostazioni della nuova interfaccia 93 (1 saltato, solo schermate), nessun fallimento; ktlint sui file modificati: nessun rilievo; `assembleDefaultRelease` riuscito (senza chiave, senza MPV né decoder; APK eliminati). Suite completa e lint non ripetuti. `PERSONAL_REVISION` invariata. Non provato su TV.

### 2026-12-30 — Il punto di «Riprendi» (nessuna nuova sync upstream)

- Voce 24 di `PERSONAL_CHANGES.md`.
- **Riferimenti upstream** (damontecres/Wholphin): issue 2280 (copertine vecchie al risveglio della TV; qui coperto dal punto chiesto al server) e PR 1611 «Update views from user data changes», non unita: letta come riferimento, senza merge né cherry-pick. Da noi l'equivalente è `PlaybackReports.changes`; il suo servizio sui cambi di «visto» e preferiti fatti dalle pagine non è stato ripreso. Se la PR entra in upstream ci saranno conflitti in `HomeViewModel`, `MovieViewModel`, `SeriesViewModel`, `CollectionFolderView`, `FavoritesViewModel` e `RequestPager`: valutare di usare il suo flusso.
- Comportamento del server controllato leggendo il sorgente di Jellyfin (`SessionManager`, `UserDataManager`), non con un server vero.
- Controlli finali: suite completa `testDefaultDebugUnitTest` 1462 test, 19 saltati, 2 falliti (`MovieScreenTest.musicVideo`, `SeriesPlaceTest.anEpisodeAloneInTheVideoPage`: attendevano il tasto Play senza il segno di ripresa); attese aggiornate e ripetute solo le loro classi, 23 test, 0 falliti. ktlint 0 sui file Kotlin toccati. `assembleDefaultRelease` riuscito (senza chiave di firma, APK eliminati). Lint non eseguito. `PERSONAL_REVISION` invariata.
- **Non provato su TV né con un server vero.**

### 2026-12-29 — Contenuti in evidenza e ordine delle impostazioni (nessuna nuova sync upstream)

- Voce 21 di `PERSONAL_CHANGES.md`. Controlli finali: suite completa `testDefaultDebugUnitTest` 1437 test, 19 saltati, 0 falliti (con `maxHeapSize = "4g"` da uno script esterno al repository); ktlint 0 sui file Kotlin toccati; `lintDefaultRelease` 252 errori / 128 avvisi / 3 suggerimenti (i 2 avvisi in più: i due testi upstream di «Altre impostazioni del profilo utente», non più usati); `assembleDefaultRelease` riuscito (senza chiave di firma, APK eliminati). Dopo lint e build sono cambiati solo tre test. `PERSONAL_REVISION` invariata.
- **Non provato su TV né con un server vero.**

### 2026-12-29 — Sottotitoli, sicurezza e Home (nessuna nuova sync upstream)

- Voce 20 di `PERSONAL_CHANGES.md`. Controlli finali: suite completa `testDefaultDebugUnitTest` 1406 test, 19 saltati, 0 falliti (con `maxHeapSize = "4g"` da uno script esterno al repository); ktlint 0 sui file Kotlin toccati; `lintDefaultRelease` 252 errori / 126 avvisi / 3 suggerimenti, come prima; `assembleDefaultRelease` riuscito (senza chiave di firma, APK eliminati), e nel manifest risultante i tre permessi dell'aggiornamento non ci sono. Dopo la suite è cambiato solo il testo dell'attesa del PIN (ripetuto il lint). `PERSONAL_REVISION` invariata.
- **Non provato su TV né con un server vero.**

### 2026-12-30 — Controlli finali delle funzioni nuove, con N e O (nessuna nuova sync upstream)

- Voci 18 e 19 di `PERSONAL_CHANGES.md`; sottotitoli che seguono l'audio uniti al ramo.
- **Suite completa**: `testDefaultDebugUnitTest` 1382 test, 19 saltati, 8 falliti (7 `SettingsTest`, 1 `HomeImagesTest`), tutti per le funzioni nuove; corretti e ripetute solo le classi interessate. Serve più memoria per il processo dei test: con quella predefinita va in `OutOfMemoryError` e non finisce (usato `maxHeapSize = "4g"` da uno script di Gradle esterno al repository).
- **ktlint** 0 sui file Kotlin toccati dalle funzioni nuove. **`lintDefaultRelease`** 252 errori / 126 avvisi / 3 suggerimenti (errori come prima; anche la base `5cd0c215d` dà oggi 126 avvisi). Corretto un errore nuovo (timer di spegnimento). Resta un avviso nuovo, non correggibile senza toccare i testi di upstream: `pass_out_protection` non più usata.
- **`assembleDefaultRelease`**: riuscito (senza chiave di firma, APK eliminati). `PERSONAL_REVISION` invariata.
- **Non provato su TV né con un server vero.**

### 2026-12-30 — Funzioni delle schede L, G, I, H, J, M (nessuna nuova sync upstream)

- Voce 19 di `PERSONAL_CHANGES.md`.
- **Eseguito per funzione**: compilazione debug e i test indicati nella scheda. **Non eseguiti**: suite completa, lint, build release.
- Scheda M passo 2: sul ramo `feature/sottotitoli-seguono-audio`, non unito.

### 2026-12-29 — Funzioni dalle schede della guida (nessuna nuova sync upstream)

- Voce 18 di `PERSONAL_CHANGES.md`. F esclusa dal proprietario.
- **Eseguito per funzione**: compilazione debug e i soli test indicati nella scheda; per C passo 2 anche ktlint sui file modificati. **Non eseguiti**: suite completa, lint, build release (prima del prossimo APK).
- **Alla prossima sync**: `StreamChoiceService.kt` è cambiato in più punti (C passo 2). Se la PR 2384 è unita, confrontare il comportamento con `EquivalentLanguageChoiceTest` prima di togliere la nostra versione.

### 2026-12-28 — Sei correzioni: coda, tracce, voce, sottotitolo mancante, testi, «Adattivo» (nessuna nuova sync upstream)

- Voce 17 di `PERSONAL_CHANGES.md`. Issue di origine 2393, 2029, 2401; pull request 2030 e 2252, adattate e non unite.
- **Alla prossima sync**: per ognuna controllare se upstream l'ha corretta e seguire la sua *Rimozione*. Punti di attrito: `PlaylistCreator.kt`, `PlaybackViewModel.kt` (`play`, `changeStreams`, `onPlayerError`), `StreamChoiceService.kt`, `VoiceInputManager.kt`. Se upstream aggiunge campi mostrati dalla coda, aggiungerli a `QueueItemFields`, mai versioni, tracce, capitoli o trickplay.
- **Controlli**: `testDefaultDebugUnitTest` 1263 test, 0 falliti, 19 saltati (producono solo schermate); ktlint 0 sui file modificati; `assembleDefaultRelease` riuscito (senza chiave di firma, APK eliminato); `lintDefaultRelease` 252 errori / 124 avvisi / 3 suggerimenti, come prima.
- **Non provato su TV né con un server vero**: `personal/docs/PROVA_TV.md`.

### 2026-12-28 — Nove correzioni dopo la prova su Fire TV (nessuna nuova sync upstream)
- Player fermo fino al primo fotogramma, altezza dei menu, fine del giro continuo, sfondo nella pagina delle persone, sfondi che non arrivano, cast dell'episodio e della stagione, «Vai alla serie», volume della musica tema: `PERSONAL_CHANGES.md` (voce 15).
- **Eseguito**: compilazione debug e i test delle parti toccate (player, menu, sfondo, persone, film, serie). Suite completa, `ktlint`, lint e build: eseguiti dopo la sincronizzazione qui sopra.
- **Aperto**: lo sfondo PNG 3840×2160 che non compariva non è stato riprodotto (serve il server vero). Il timeout di 10 s resta un'ipotesi: la conferma viene dal log `Backdrop failed`.

### 2026-12-28 — Stile definitivo di librerie, playlist, Scopri, ricerca, persone e finestre (nessuna nuova sync upstream)

- Voce 15 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/stile-altre-pagine.md`.
- Controlli: solo compilazione e test delle parti toccate, per decisione del proprietario. Eseguiti poi dopo la sincronizzazione qui sopra: `testDefaultDebugUnitTest` completa, ktlint, `lintDefaultRelease` (non oltre 252 errori), `assembleDefaultRelease`, `assembleDefaultDebug`. **Non provato su TV.**
- Alla prossima sync: conservare i rami della nuova interfaccia in `PlaylistList.kt`, `PlaylistDetails.kt`, `DebugPage.kt`, `InstallUpdatePage.kt` e `submitColors` in `BackdropService.kt`.

### 2026-12-28 — Episodi e stagioni aperti da soli (nessuna nuova sync upstream)

- Voce 15 di `PERSONAL_CHANGES.md`. Test della parte toccata: `SeriesPlaceTest`, `IntentServiceTest`, `NavigationManagerTest`, `MovieScreenTest`, `MovieContentTest`, `MenuBesideTest`, 74/0 falliti. Suite completa, ktlint, lint e build release: da fare prima del prossimo APK. **Non provato su TV né con un server vero.**
- Alla prossima sync: conservare in `DestinationContent.kt` i rami `EPISODE` e `SEASON` con `InSeriesPage`; se upstream crea una pagina per le stagioni, passarla come `original`.

### 2026-12-28 — Scorrimento verticale tra le righe (nessuna nuova sync upstream)

- Voce 15 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/scorrimento-verticale.md`. Nessun file upstream toccato.
- Controlli: `testDefaultDebugUnitTest` 1182/0 falliti (19 saltati); `assembleDefaultDebug` e `assembleDefaultRelease` riusciti (APK eliminati); `lintDefaultRelease` 252 errori / 127 avvisi / 3 suggerimenti; ktlint 0. **Non provato su TV.**
- Alla prossima sync: se cambia la versione di Compose, ricontrollare che `RowPrefetch.kt` venga ancora trovato dalle liste (`compose_prefetch_scheduler`) e rieseguire `VerticalScrollTest`; `readyAgain` si può togliere quando Compose misurerà da solo le righe riusate.

### 2026-12-27 — Player: entrata dei comandi, cerchio di Play/Pausa e icone di avanti e indietro (nessuna nuova sync upstream)

- Voce 15 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/player-comandi.md`.
- Controlli: `testDefaultDebugUnitTest` 1174/0 falliti (19 saltati: le classi che producono solo schermate contano per uno se non richieste); `assembleDefaultDebug` e `assembleDefaultRelease` riusciti (APK eliminati); `lintDefaultRelease` 252 errori / 127 avvisi / 3 suggerimenti; ktlint 0. **Non provato su TV.**
- Alla prossima sync: conservare in `PlaybackKeyHandler.kt` `onOk`, in `PlaybackPage.kt` `showPlay`, `mediaKey` e `loneKey`, in `overlay/PlaybackOverlay.kt` `ControlsMotion` e il passaggio dal cerchio al tasto.

### 2026-12-27 — Perfezionamenti dopo la prova su Fire TV (nessuna nuova sync upstream)

- Voce 15 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/perfezionamenti.md`.
- Controlli: `testDefaultDebugUnitTest` 1179/0 falliti (12 saltati); `assembleDefaultDebug` e `assembleDefaultRelease` riusciti (APK eliminati); `lintDefaultRelease` 252 errori / 127 avvisi / 3 suggerimenti; ktlint 0. **Non riprovato su TV.**
- Alla prossima sync: conservare il campo proto 102 `page_theme` (mai rinumerarlo), in `MainActivity.kt` e `MainContent.kt` `StartLoading`, in `CircularProgress.kt` il ramo `isNewLook()`, in `PlaybackPage.kt` `skipFade`, in `PlaylistList.kt` il fondo del tema. Ogni nuova impostazione di upstream con `AppSliderPreference` va controllata nel pannello (`ValueRow`).

### 2026-12-27 — Altezze, tasti lunghi, trama nelle righe, filtri dell'evidenza, tasto ☰ (nessuna nuova sync upstream)

- Voce 15 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/evidenza-e-menu.md`.
- Controlli: `testDefaultDebugUnitTest` 1136/0 falliti (13 saltati); `assembleDefaultDebug` e `assembleDefaultRelease` riusciti (APK eliminati); `lintDefaultRelease` 252 errori / 127 avvisi / 3 suggerimenti; ktlint 0. **Non provato su TV.**
- Alla prossima sync: conservare in `MainContent.kt` `LocalMenuKey` e `Modifier.menuKey`, in `Dialogs.kt` le righe per ☰ di `DialogPopup`, in `Destination.kt` `FeaturedSettings`, in `MovieViewModel.kt` il genere nei campi di Simili; ricontrollare `GetItemsFilter.applyTo`, da cui passano i filtri dell'evidenza.

### 2026-12-27 — Nuovo stile, correzioni dopo la prova su Fire TV (nessuna nuova sync upstream)

- Voce 15 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/nuovo-stile-correzioni.md`.
- Controlli: `testDefaultDebugUnitTest` 1103/0 falliti (13 saltati); `assembleDefaultDebug` e `assembleDefaultRelease` riusciti (APK eliminati); `lintDefaultRelease` 252 errori / 127 avvisi / 3 suggerimenti; ktlint 0. **Non riprovato su TV.**
- Alla prossima sync: conservare in `CoilConfig.kt` `ImageQueue.listener()` e in `ContextMenu.kt` `firstItems`.

### 2026-12-26 — Nuovo stile, prima parte (nessuna nuova sync upstream)

- Voce 15 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/nuovo-stile.md`.
- Controlli: `testDefaultDebugUnitTest` 1077/0 falliti (14 saltati); `assembleDefaultDebug` e `assembleDefaultRelease` riusciti (APK eliminati); `lintDefaultRelease` 252 errori / 127 avvisi; ktlint 0. **Non verificato su TV.**
- Alla prossima sync: conservare in `BackdropService.kt` `wanted` e `fullScreen`, in `ApplicationContent.kt` `AppBackground` ed `EntryLook`, in `ItemCardImage.kt` il ramo `isNewLook()`, in `ContextMenu.kt` `onPage`.

### 2026-12-24 — Redesign dell'interfaccia: impostazioni, accesso e finestre, fase 7 (nessuna nuova sync upstream)

- Voce 14 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/fase7-impostazioni.md`.
- Controlli: `testDefaultDebugUnitTest` 1050/0 falliti (14 saltati); `assembleDefaultDebug` e `assembleDefaultRelease` riusciti (APK eliminati); `lintDefaultRelease` 252 errori / 113 avvisi dopo la correzione di 2 errori in `PinPanels.kt`; ktlint 0. **Non verificato su TV.**
- Alla prossima sync: riportare in `ui/redesign/{settings,setup}/` le novità di impostazioni (voci, condizioni), accesso, PIN e Seerr; se cambiano `DialogPopup`, `ScrollableDialog`, `BasicDialog`, `ConfirmDialog`, `ConfirmDeleteDialog`, `ErrorMessage` o `PlaylistList`, conservare il ramo della nuova interfaccia.

### 2026-12-24 — Librerie: pressioni durante i ricaricamenti e nome della sezione (nessuna nuova sync upstream)
- Voce 10 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/fase5.md`; nessun file upstream toccato.
- Controlli: compilazione, test di librerie, raccolte e playlist, ktlint 0. **Non verificato su TV.**

### 2026-12-24 — Librerie: tasti fermi durante i ricaricamenti, Ordina prima di Filtri (nessuna nuova sync upstream)
- Voce 10 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/fase5.md`; nessun file upstream toccato.
- Controlli: compilazione, test di librerie, raccolte e playlist, ktlint 0. **Non verificato su TV** dopo la correzione.

### 2026-12-24 — Redesign dell'interfaccia: Consigliati nelle librerie (nessuna nuova sync upstream)
- Voce 13 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/consigliati.md`. File upstream toccati: `ui/components/{RecommendedContent,RecommendedMovie,RecommendedTvShow,ItemGrid}.kt`; il raggruppamento per serie è attivo solo con "Nuova interfaccia".
- Alla prossima sync: se cambiano le righe consigliate, controllare `services/personal/RecommendedSeries.kt` (riconosce le righe dal tipo di richiesta) e `ui/redesign/recommended/`.
- Controlli: `testDefaultDebugUnitTest` 977/0 falliti (11 saltati); ktlint 0; `assembleDefaultDebug` e `assembleDefaultRelease` OK (APK eliminati); `lintDefaultRelease` 252 errori (quelli di Wholphin) / 113 avvisi. **Non verificato su TV.**

### 2026-12-24 — Playlist: OK apre la scheda, come nell'app (nessuna nuova sync upstream)
- Voce 10 di `PERSONAL_CHANGES.md`; nessun file upstream toccato.
- Controlli: test di raccolte e playlist 27/0, ktlint 0; schermate `10`–`14` rigenerate. **Non verificato su TV.**

### 2026-12-24 — Margini di raccolte e playlist nel menu nuovo (nessuna nuova sync upstream)
- Voce 10 di `PERSONAL_CHANGES.md`; nessun file upstream toccato.
- Controlli: compilazione, test di librerie e menu, ktlint 0; suite completa, build e lint non ripetuti. **Non verificato su TV.**

### 2026-12-24 — Redesign dell'interfaccia: raccolte e playlist, fase 5 blocco 2 (nessuna nuova sync upstream)
- Voce 10 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/fase5.md`. File upstream toccato: solo `ui/nav/DestinationContent.kt` (tre destinazioni). Nessuna modifica di visibilità.
- Alla prossima sync: riportare in `LibraryCollection.kt` e `LibraryPlaylist.kt` le novità di `detail/collection/`, `CollectionFolderPlaylist.kt` e `PlaylistDetails.kt`.
- Controlli: `testDefaultDebugUnitTest` 918/0 falliti (15 saltati, fra cui i generatori di schermate), eseguito da solo con 3 GB per il processo di test; `assembleDefaultDebug` e `assembleDefaultRelease` riusciti (APK eliminati); `lintDefaultRelease` 252 errori / 109 avvisi, nessuno in `ui/redesign/library/`; ktlint 0. **Non verificato su TV.**

### 2026-12-24 — Redesign dell'interfaccia, fase 6: pagina principale di Scopri (nessuna nuova sync upstream)
- Voce 12 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/fase6-scopri.md`. File upstream toccati: `ui/nav/DestinationContent.kt` (righe `Discover` e `DiscoverMoreResult`), `ui/discover/DiscoverRequestGrid.kt` (il genere di «Mostra altro» non è sostituito né salvato dai filtri; una scelta nuova annulla la precedente anche durante l'aggiornamento delle impostazioni), `ui/discover/DiscoverSearchPage.kt` (una ricerca nuova annulla la precedente). Le correzioni valgono anche con "Nuova interfaccia" spenta.
- Alla prossima sync: riportare in `ui/redesign/discover/` le novità di `ui/discover/`; se upstream corregge gli stessi difetti, tenere la sua versione.
- Controlli: `testDefaultDebugUnitTest` 964/0 falliti (11 saltati); ktlint 0; `assembleDefaultDebug` e `assembleDefaultRelease` OK (APK eliminati); `lintDefaultRelease` 252 errori / 114 avvisi / 2 suggerimenti (nessun errore nei file di questa parte). **Non verificato su TV.**

### 2026-12-24 — Correzione: esclusi di Seerr con il tipo giusto (file upstream)
- `ui/detail/discover/DiscoverUtils.kt`: `toggleBlocklist` mandava sempre «serie», anche per i film. TMDB numera film e serie separatamente, quindi escludendo un film si poteva escludere una serie diversa. Ora ha il parametro `series`, passato da `DiscoverMovieViewModel` e `DiscoverSeriesViewModel`, per escludere e per togliere. Vale anche con "Nuova interfaccia" spenta. Test `BlocklistTest`.
- Alla prossima sync: se upstream corregge lo stesso difetto, tenere la sua versione.

### 2026-12-24 — Redesign dell'interfaccia, fase 6: Scopri, schede e richieste (nessuna nuova sync upstream)
- Voce 12 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/fase6-scopri.md`. File upstream toccato: `ui/nav/DestinationContent.kt` (solo le righe di `DiscoveredItem`).
- Alla prossima sync: riportare in `ui/redesign/discover/` le novità di `ui/detail/discover/` (stati e condizioni dei tasti, finestre di richiesta, pagina persona).
- Controlli: `testDefaultDebugUnitTest` 914/0 falliti (11 saltati); ktlint 0; `assembleDefaultDebug` e `assembleDefaultRelease` OK (APK eliminati); `lintDefaultRelease` 252 errori / 114 avvisi (nessuno nei file di questa fase). **Non verificato su TV.**

### 2026-12-24 — Redesign dell'interfaccia, fase 4: la Home (nessuna nuova sync upstream)
- Voce 9 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/fase4.md`. File upstream toccati: `ui/nav/DestinationContent.kt` (la Home passa da `HomeRoute`) e `app/src/main/baseline-prof.txt` (file personale in una posizione upstream). `HomePage.kt` e `HomeViewModel.kt` sono intatti.
- Alla prossima sync: riportare in `ui/redesign/home/` le novità di `HomePage.kt` (tasti, menu Altro, testata, indicatori delle schede, tipi di riga).

### 2026-12-24 — Redesign dell'interfaccia, fase 6: ricerca e persone (nessuna nuova sync upstream)
- Voce 11 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/fase6-ricerca.md`. File upstream toccati: `ui/search/SearchViewModel.kt` (annullamento delle ricerche superate, errore Seerr), `ui/nav/DestinationContent.kt`, `ui/components/VoiceSearchButton.kt` (solo visibilità).
- Alla prossima sync: riportare in `ui/redesign/search/` e `person/` le novità di `SearchPage` e `PersonPage`.
- Controlli (eseguiti dall'agente C sul ramo fino a `a4a853b8`): 964 test, 0 falliti; build debug e release riuscite; lint 252 errori come la baseline. **Non verificato su TV.**

### 2026-12-24 — Redesign dell'interfaccia, fase 4: mai episodi o stagioni sfusi (nessuna nuova sync upstream)
- Voce 9 di `PERSONAL_CHANGES.md`; la logica è in `services/personal/SeriesGrouping.kt`. File upstream toccati: `services/HomeDataService.kt` (solo l'aggancio nelle righe, attivo con "Nuova interfaccia"; una dipendenza in più, `UserPreferencesService`) e `ui/detail/HomeRowGrid.kt` (dopo visto/preferito si aggiorna anche l'elenco raggruppato).
- Alla prossima sync: se `fetchDataForRow` aggiunge un tipo di riga che può contenere episodi, agganciare anche quello.

### 2026-12-24 — Redesign dell'interfaccia, fase 4: menu e nome della sezione (nessuna nuova sync upstream)
- Voce 9 di `PERSONAL_CHANGES.md`. File upstream toccato: `ui/nav/ApplicationContent.kt`, un ramo in più che con "Nuova interfaccia" usa `MainMenuPage` al posto di `NavDrawer` (intatto).
- Alla prossima sync: riportare in `ui/redesign/menu/` le novità di `NavDrawer.kt` (voci, condizioni, azioni) e, se cambiano, gli indici di `NavDrawerViewModel` (-1 Home, -2 Cerca, -3 In riproduzione) e i margini per destinazione (`pagePadding`) se compaiono pagine nuove.

### 2026-12-24 — Ritocchi alle librerie e tasto Sottotitoli (nessuna nuova sync upstream)
- File upstream toccato: `ui/detail/CardGrid.kt`, solo il parametro `showFooter` (default `true`, comportamento invariato per chi non lo passa) al posto della costante locale con lo stesso nome. `PlaybackOverlay.kt` e `PlayerPanel.kt` sono già file del redesign del player.
- Alla prossima sync: se `CardGrid` cambia il contatore o i salti di avanti e indietro rapido, allineare `ui/redesign/library/LibraryGrid.kt`.
- Controlli: test di librerie, player e `CollectionFolderViewModel` superati; ktlint 0. Suite completa, build e lint a fine blocco 2. **Non verificato su TV.**

### 2026-12-24 — Redesign dell'interfaccia: ritocchi della scheda serie (nessuna nuova sync upstream)
- Voce 9 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/ritocchi-serie.md`.
- Controlli: test del redesign 129/0 falliti; ktlint 0; `assembleDefaultRelease` OK (APK eliminati); suite completa e lint non ripetuti. **Non verificato su TV.**

### 2026-12-24 — Redesign dell'interfaccia: librerie, blocco 1 (nessuna nuova sync upstream)
- Voce 10 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/fase5.md`. File upstream toccati: `ui/nav/DestinationContent.kt` e, con autorizzazione del proprietario, `ui/components/CollectionFolderView.kt`: in `CollectionFolderViewModel.loadResults` il `Job` è tenuto e annullato a ogni nuova richiesta, `CancellationException` è rilanciata e lo stato `Loading` è impostato prima di avviare la coroutine. Nessuna modifica di visibilità.
- Alla prossima sync: se upstream annulla da sé la richiesta precedente, togliere la modifica locale.
- Alla prossima sync: riportare in `ui/redesign/library/` le novità delle schermate di libreria elencate nella voce 10 e le modifiche alle firme di `CardGrid`, `CollectionFolderList`, `CollectionFolderViewActions` e `ViewOptions`.
- Controlli: `testDefaultDebugUnitTest` 767/0 falliti (4 saltati); ktlint 0; `assembleDefaultDebug` e `assembleDefaultRelease` OK (APK eliminati); `lintDefaultRelease` 252 errori / 108 avvisi (nessuno nei file di questa fase). **Non verificato su TV.**

### 2026-12-24 — Redesign dell'interfaccia: collezioni, focus delle schede e scheda serie (nessuna nuova sync upstream)
- Voce 9 di `PERSONAL_CHANGES.md`, rapporto `personal/docs/app-ui/fase3.md`.
- Alla prossima sync: riportare in `ui/redesign/Series*.kt` e `EpisodeRow.kt` le novità di `SeriesDetails.kt`, `SeriesOverview*.kt`, `SeriesViewModel.kt` e `BannerCard`; `ContextMenu.ForBaseItem` ha in più `extraItems`.
- Controlli: `testDefaultDebugUnitTest` 719/0 falliti; ktlint 0; `assembleDefaultDebug` e `assembleDefaultRelease` OK (APK eliminati); `lintDefaultRelease` 252 errori / 103 avvisi. **Non verificato su TV.**

### 2026-12-23 — Elementi del player nel nostro stile (file upstream)
- `ui/playback/PlaybackPage.kt` usa `PlayerError`, `PlayerLoading`, `PauseBadge`, `SkipSeconds` e `overlay/PlaybackOverlay.kt` usa `PlayerDebugInfo` (tutti in `ui/playback/personal/`). `LoadingPage`, `ErrorMessage`, `PauseIndicator`, `SkipIndicator`, `PlaybackDebugOverlay` non sono modificati.
- Alla prossima sync: riportare nei componenti personali le novità di quei cinque file (dati di debug, testi e azioni dell'errore, quando compare la pausa).

### 2026-12-23 — Redesign dell'interfaccia: loghi e fluidità (nessuna nuova sync upstream)
- Voce 9 di `PERSONAL_CHANGES.md`. Nuovo `app/src/main/baseline-prof.txt`: se upstream ne aggiunge uno, unire le regole.
- Controlli: `testDefaultDebugUnitTest` 672/0 falliti; ktlint 0; `assembleDefaultDebug` e `assembleDefaultRelease` OK (profilo presente nell'APK, APK eliminati); `lintDefaultRelease` 252 errori / 103 avvisi. **Non verificato su TV.**

### 2026-12-23 — Fogli trickplay scaricati solo su disco (file upstream)
- `ui/playback/PlaybackViewModel.kt`: `prefetchTrickplay` non fa più `enqueue` di tutti i fogli (scaricati, decodificati e messi in memoria); calcola gli indirizzi dal foglio della posizione di avvio e chiama `prefetchToDiskCache` (`ui/playback/personal/TrickplayPrefetch.kt`: un foglio alla volta, `BlackholeDecoder`, cache in memoria disattivata, niente senza cache su disco). Il lavoro è in `trickplayPrefetchJob`, annullato al cambio di titolo e alla chiusura.
- Alla prossima sync: conflitto possibile in `play()`, `disconnectPlayer()` e `prefetchTrickplay`. Se upstream smette di decodificare i fogli, confrontare e tornare al suo codice.

### 2026-12-23 — Redesign dell'interfaccia, fase 2: scheda film (nessuna nuova sync upstream)
- Voce 9 di `PERSONAL_CHANGES.md`. Attriti alla prossima sync: `DestinationContent.kt`, `ApplicationContent.kt`, `ContextMenu.kt`, `Dialogs.kt`, `AppPreference.kt`, `WholphinDataStore.proto` (campi 100 e 101), `UiConstants.kt` (`HomeItemFields`), `BackdropService.kt` e `SeerrDiscoverPage.kt` (richiesta superata annullata); ricontrollare `MovieDetails.kt` e le schede upstream, che `MovieScreen` e `MovieRows` ricalcano.
- Controlli dopo le correzioni (persone 2:3, spazio tra righe, puntini, prestazioni, test): `testDefaultDebugUnitTest` 648/0 falliti; ktlint 0; `lintDefaultRelease` 252 errori / 103 avvisi (nulla nei file nuovi); `assembleDefaultRelease` OK (non firmata, eliminata). Poi correzione del logo al posto del titolo: 45 test del redesign, ktlint e `assembleDefaultRelease` ripetuti e superati. `PERSONAL_REVISION=1` invariato. **Non verificato su TV né con un server.**

### 2026-12-23 — Ritocchi del player (nessuna nuova sync upstream)
- Voce 8 di `PERSONAL_CHANGES.md`: D-pad spostato su Play/Pausa, icone di Impostazioni e Riavvia, schermata di pausa, scorrimento veloce a riquadro fisso, tasti squadrati al posto della capsule. Documenti ricreati in `personal/docs/`; rapporto in `personal/docs/player/RITOCCHI_2026-12.md`.
- Controlli: test unitari di debug, ktlint sui file modificati, `assembleDefaultDebug`. Non eseguiti lint e build release. **Non verificato su TV.**

### 2026-12-23 — Redesign dell'interfaccia, fase 1: base comune (nessuna nuova sync upstream)
- Voce 9 di `PERSONAL_CHANGES.md`. Solo file nuovi: nessun attrito aggiunto alla prossima sync.
- Controlli: `assembleDefaultDebug` OK; 16 test mirati `ui.redesign`, 0 falliti (dopo le correzioni richieste); ktlint 1.8.0 sui file nuovi: 0 violazioni. Non rieseguiti suite completa, lint e build release (iterazione di design). **Non verificato su TV.**
- Ambiente cloud: il portale dei plugin Gradle reindirizza a `repo.maven.apache.org`, non raggiungibile; risolto con il mirror `https://maven-central.storage-download.googleapis.com/maven2/` in `~/.gradle/init.d/` (non nel repository).

### 2026-12-23 — Validazione completa del player
- `testDefaultDebugUnitTest` 589/0 falliti; ktlint 0; `lintDefaultRelease` 252 errori / 106 avvisi (nessuno nei file modificati); `assembleDefaultDebug` e `assembleDefaultRelease` OK (release non firmata, eliminata). `PERSONAL_REVISION=1` invariato.
- Corretto un errore trovato dai test: scelta del film successivo con la scheda non ancora disegnata (chiusura dell'app).
- Resta da provare sulla Fire TV.

### 2026-12-23 — Transizione dei film in Up Next: dissolvenza (nessuna nuova sync upstream)
- Decisione definitiva del proprietario; `ui/playback/personal/FilmCrossfade.kt`. Controlli: solo compilazione debug e anteprima; validazione completa su richiesta del proprietario.

### 2026-12-23 — Rifinitura del player e iterazione su Up Next (nessuna nuova sync upstream)
- Capsule `#555555` 66%, pannelli uniformati (ritardo e ricerca sottotitoli, metadati tracce, velocità), coda con elementi precedenti, aggiornamenti dal vivo; Up Next: nuove proporzioni, thumbnail/poster, angoli, Progressive Fill Countdown, Cinematic Expand per le serie. Voce 8 di `PERSONAL_CHANGES.md`.
- Controlli: solo compilazione debug e schermate. Ultima suite completa passata **prima** del countdown a riempimento e delle modifiche al layout; ktlint, lint e build da rifare alla validazione finale. Non verificato su TV.
- Attrito in più alla prossima sync: `PlaylistCreator.kt`, `PlaybackViewModel.kt`, `DownloadSubtitlesDialog.kt` (rimosso).

### 2026-12-23 — Redesign completo del player: design system, capsule, pannelli (nessuna nuova sync upstream)
- Voce 8 di `PERSONAL_CHANGES.md`; `personal/docs/DESIGN_SYSTEM.md` (nuovo) e `personal/docs/PLAYBACK_UI.md` (con corrispondenza delle impostazioni). Generazione della coda, schema proto, preferenze e `PERSONAL_REVISION` invariati; nessun APK distribuito.
- Verifiche: `testDefaultDebugUnitTest` **586 test, 0 falliti**; ktlint 1.8.0: 0 violazioni; `assembleDefaultDebug` e `assembleDefaultRelease` OK (release non firmato); `lintDefaultRelease`: 252 errori (baseline invariata), 106 avvisi, nessun problema nei file modificati.
- **Non verificato su TV reale.**

### 2026-12-23 — Overlay di riproduzione, scrubbing e Up Next (nessuna nuova sync upstream)
- Voce 8 di `PERSONAL_CHANGES.md`, dettagli in `personal/docs/PLAYBACK_UI.md`; barra di avanzamento senza pallino. Branch `feature/playback-ui-redesign`.
- Aggiunte in `CLAUDE.md`/`AGENTS.md` le regole su identità Git, attribuzione e nomi dei branch.
- Verifiche: `testDefaultDebugUnitTest` **577 test, 0 falliti**; ktlint 1.8.0 sui `.kt` modificati: 0 violazioni; `lintDefaultRelease`: 252 errori (invariati), **106** avvisi (erano 108), nessun problema nei file modificati; `assembleDefaultDebug` e `assembleDefaultRelease` OK (release non firmato, non distribuito, cancellato). Schema proto invariato; `PERSONAL_REVISION` invariato (1); nessun APK distribuito.
- **Non verificato su TV reale** (elenco in `personal/docs/PLAYBACK_UI.md`).
- **Upstream non integrato**: almeno 3 commit nuovi (`993188dd`, `f048c368`, `33b7acc9`), da valutare alla prossima sync.
- Ambiente cloud: se `repo.maven.apache.org` risponde 404 in modo intermittente, usare come primo repository il mirror `https://gcp.mirrors.maven.org/maven2/` tramite uno script in `~/.gradle/init.d/` (non nel repository).

### 2026-12-22 — Banner Fire TV: sperimentazione conclusa, workaround r2 rimosso (nessuna nuova sync upstream)
- Dispositivo di prova: Fire TV Stick 4K **AFTMM (mantis)**, **Fire OS 6.7.1.1**, Android 7.1.2 (SDK 25), launcher Amazon 7246010.1. Risultati verificati dal proprietario (dettagli e elenco dei tentativi falliti in `PERSONAL_CHANGES.md`, voce 5):
  - r2 installata sopra r1 (aggiornamento riuscito, `versionCode` 63002): banner invariato (icona quadrata con bande grigie), anche dopo riavvio. Wholphin ufficiale, Televizo e TizenTube mostrano lo stesso difetto; le app Appstore no.
  - App di prova `test.bannerprobe.*`: A = difetto; B (icona wide sull'activity) = identica ad A, icona ignorata; C (wide su application+activity) = logo compresso in un quadrato, bande grigie; A v2 = nessun miglioramento dopo `install -r`, riavvio e reinstallazione pulita. App rimosse; Wholphin-Personal r2 intatta.
- Decisione del proprietario: mantenere l'icona quadrata originale non deformata; **limitazione nota** del launcher Amazon **sulla sola configurazione testata** (non generalizzata ad altre versioni di Fire OS).
- **Codice**: rimosso solo il workaround inefficace della r2 (`personal/res/mipmap-nodpi/ic_banner_wide.png` cancellato; `personal/res/mipmap-anydpi-v26/ic_banner.xml` ripristinato all'adaptive-icon della r1, identico a upstream/pacchetto grafico). Eliminata anche la duplicazione grafica (`IconDuplicates`). Invariati: manifest, categorie `LAUNCHER`/`LEANBACK_LAUNCHER`, `ic_banner.png` (banner rettangolare per i launcher che lo usano), `ic_launcher*` (quadrate), tutte le altre personalizzazioni.
- **Nessuna r3**: `PERSONAL_REVISION` resta 1 (a questa data era installata la r2, `versionCode` 63002, poi superata: il numero attuale va chiesto al proprietario). La pulizia sarà inclusa nel prossimo aggiornamento utile.
- Verifiche 2026-12-22: `assembleDefaultRelease` OK (APK non firmato, non distribuito, cancellato); `aapt2 dump badging`: applicationId `io.github.alfredobrancaccio.wholphin.personal`, label "Wholphin Personal", `versionCode` 63001 (revisione 1 invariata), `LAUNCHER`+`LEANBACK_LAUNCHER` presenti; `aapt2 dump resources`: `mipmap/ic_banner` = PNG xhdpi (320×180) + XML `anydpi-v26` (adaptive-icon fornito), nessun `ic_banner_wide`. `lintDefaultRelease`: 252 errori / **108** avvisi (baseline upstream 252/107; +1 = `MonochromeLauncherIcon` contato due volte per l'override dell'icona), `IconDuplicates` assente. Test unitari e ktlint non rieseguiti: nessun codice Kotlin toccato.

### 2026-12-21 — Predefiniti, ordine e traduzioni italiane delle impostazioni Next Up (nessuna nuova sync upstream)
- Requisiti permanenti (voce 7 di `PERSONAL_CHANGES.md`): "Show next up" ordinato Fine/Credits/Automatico/Mai con predefinito Automatico (dal 28 dicembre 2026 si chiama «Adattivo») (numeri enum protobuf invariati); toggle collezioni film attivo; auto play Disabilitato; traduzioni italiane in `personal/res/values-it/personal_strings.xml`. Logica di Next Up invariata.
- **I nuovi predefiniti valgono solo per un DataStore nuovo** (prima installazione o dati app cancellati): le installazioni già avviate conservano i valori salvati (nessuna migrazione aggiunta). Sull'installazione esistente del proprietario restano quindi i valori attuali (tipicamente: Fine riproduzione, toggle spento, auto play "Solo episodi") finché non vengono cambiati a mano in Impostazioni → Riproduzione → Next Up.
- Verifiche: `testDefaultDebugUnitTest` **558 test, 0 falliti** (557 + 1 nuovo per i predefiniti; il test sull'ordine/valori enum è stato adattato); ktlint 1.8.0 sui 3 file `.kt` toccati: 0 violazioni; `lintDefaultRelease`: 252 errori, 109 avvisi (nessun errore nuovo; vedi sotto); stringhe italiane presenti nelle risorse impacchettate di `defaultRelease`; nessuna lingua definisce `show_next_up_when_options`. Nessun APK generato; `PERSONAL_REVISION` invariato (1). Non verificato visivamente su dispositivo.
- **Baseline lint aggiornata**: `lintDefaultRelease` su `main` = 252 errori / **109** avvisi (upstream puro: 252 / 107). (Aggiornamento 2026-12-22: dopo la rimozione del workaround r2 la baseline di `main` è 252 errori / 108 avvisi; `IconDuplicates` non c'è più.)

### 2026-12-21 — Correzione del banner Fire TV (r2; SUPERATA: inefficace e rimossa il 2026-12-22, vedi sopra)
- Upstream di riferimento invariato (`0c2b871a`). `PERSONAL_REVISION` invariato (1): la correzione sarà inclusa nel prossimo APK programmato; **nessun APK con la correzione è stato distribuito**.
- Problema segnalato dal proprietario sulla Fire TV: il launcher Amazon mostrava l'icona quadrata del delfino con bande grigie invece del banner rettangolare.
- Causa: su Android 8+ `@mipmap/ic_banner` si risolveva nell'`adaptive-icon` XML (canvas quadrato) che oscurava il banner PNG 16:9. Soluzione: override `<bitmap>` + `ic_banner_wide.png` in `personal/res` (dettagli e verifica in `PERSONAL_CHANGES.md`, voce 5). Requisito permanente.
- Verifiche eseguite: build `assembleDefaultRelease` (non firmata, non distribuita, APK cancellato); `aapt2 dump resources`: `mipmap/ic_banner` (anydpi-v26) = `bitmap` → `ic_banner_wide` (PNG 320×180 RGB), identico pixel per pixel a `ic_banner.png` fornito; label, `versionCode` 63001, applicationId e icona launcher invariati. Non eseguiti (non necessari): test unitari, ktlint, lint (nessun codice Kotlin toccato). **Non verificato su dispositivo**: la resa finale sul launcher Amazon va controllata sulla Fire TV con il prossimo APK; se persistesse, sospettare un banner a livello di activity/icona usata dal launcher e aggiornare questo registro.

## Sincronizzazione precedente — 2026-12-21 (inizializzazione del repository)

- **Upstream di riferimento**: `damontecres/Wholphin` `main` @ `0c2b871a63bc11360d4237c0f87a314c5709c60e` ("Improved start/stop activity tracking for music (#2377)", 2026-12-20), `git describe`: `v1.1.2-74-g0c2b871a`. Ultimo tag: `v1.1.2`.
- **Stato di `main` nostro**: `c81e470c` (+ commit di documentazione), `git describe`: `v1.1.2-82-gc81e470c` (il contenuto è identico agli APK verificati, costruiti prima della riscrittura dei messaggi di commit: il loro `versionName` riporta `g98128581`; l'hash cambia con ogni commit).
- **Pubblicazione**: *non ancora pubblicato* su `origin` (`alfredobrancaccio/Wholphin-personal`); in attesa di autorizzazione.

### Modifiche integrate
Primo import: cronologia upstream completa (2035+ commit, 63 tag `v*/p*`) più, nell'ordine, `personal/next-up-movie-collections`, `personal/next-up-automatic`, `personal/search-keyboard-dismissal`, `personal/branding`.
I tre commit funzionali provengono dal fork pubblico (`ce77acec`, `11525717`, `7235557c`) e sono stati cherry-pickati con `-x`, senza riscrittura. Due erano basati su `b4d635dd`, uno su `0c2b871a`; upstream/main aveva solo un commit in più (`0c2b871a`, musica) rispetto a `b4d635dd`, non correlato.

### Conflitti risolti
- `app/src/test/.../ui/playback/PlaybackViewModelTests.kt`: conflitto negli import tra Next Up collezioni (`android.widget.Toast`) e Automatic (`androidx.media3.common.C`); mantenuti entrambi, nessuna differenza di comportamento. `WholphinDataStore.proto` e `strings.xml` si sono uniti automaticamente (campi proto distinti: 27/28 e `AUTOMATIC = 3`).

### Personalizzazioni
- **Mantenute**: Next Up collezioni, Automatic, chiusura tastiera ricerca, identità/logo/versione/firma (dettagli in `PERSONAL_CHANGES.md`).
- **Adattate**: nessuna. **Rimosse**: nessuna (nessuna è ancora disponibile ufficialmente: l'upstream a questa data non contiene Next Up per collezioni, opzione Automatic né la chiusura esplicita della tastiera).

### Risultati dei controlli (JDK 21, SDK 37.1, build-tools 37.0.0)
| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | **557 test, 0 falliti, 0 errori, 0 ignorati** |
| ktlint 1.8.0 sui 14 file `.kt` modificati | **0 violazioni** |
| `assembleDefaultDebug` | OK |
| **`assembleDefaultRelease`** (variante di riferimento; firmato con chiave temporanea di prova) | OK, APK universale + arm64-v8a, armeabi-v7a, x86_64 |
| `assembleFiretvRelease` (verifica iniziale, variante non più usata) | OK |
| **`lintDefaultRelease`** | **FALLISCE: 252 errori, 108 avvisi su `main` alla prima sync (ora 109, vedi sopra); 252 errori, 107 avvisi su upstream puro `0c2b871a`** (baseline). L'avviso in più è lo stesso `MonochromeLauncherIcon` già presente upstream su `ic_launcher.xml`, segnalato due volte perché esiste sia l'originale sia l'override in `personal/res`. Nessun errore nuovo. Errori preesistenti: `NewApi` (minSdk 24) nel codice generato Seerr, `RestrictedApi` in `TvProviderWorker.kt`, traduzioni, ecc. |
| `lintFiretvRelease` (verifica iniziale) | 252 errori, 106 avvisi, identico a upstream puro |
| Metadati APK `defaultRelease` (`aapt2 dump badging`, `BuildConfig`) | package `io.github.alfredobrancaccio.wholphin.personal`, label "Wholphin Personal", icona e banner personalizzati, `leanback-launchable-activity` (compare nella home Fire TV), `leanback` non obbligatorio, `UPDATING_ENABLED = false`, `DISCOVER_ENABLED = true` (Seerr incluso), firma con la chiave configurata, `versionCode` 63001 |
| Aggiornabilità (due build `firetv` firmate r1 → r2 con la stessa chiave; la logica di versione e firma è indipendente dal flavor ed è stata verificata anche su `defaultRelease`) | stesso package, stesso certificato V2 (SHA-256 `dbd370a8…a1ebe4`), `versionCode` 63001 → 63002, `apksigner verify` OK |

### Versione dell'APK personale
- Variante di riferimento: **`defaultRelease`** (Android TV standard con Seerr, installata sulla Fire TV).
- `versionName` = `git describe` (es. `1.1.2-83-gc355b095`), `PERSONAL_REVISION = 1`, `versionCode = 63 × 1000 + 1 = 63001` (63 = tag `v*`/`p*` upstream a questa sync).
- **APK installato sulla Fire TV: chiedere il numero al proprietario** (o leggerlo dalla TV, `personal/docs/BUILD_APK.md`). A questa data era la r2 (63002), poi superata. Ogni nuova distribuzione usa una `PERSONAL_REVISION` più alta di quella installata; il file nel repository vale 1.
- Nome file: `app/build/outputs/apk/default/release/Wholphin-Personal-default-release-<versionName>-r1.apk` (universale; esistono anche le varianti `-arm64-v8a`, `-armeabi-v7a`, `-x86_64`).
- Gli APK di produzione sono costruiti dal proprietario sul suo PC con la sua chiave (mai nel repository né in questo ambiente). Gli APK costruiti qui per i test usavano chiavi temporanee eliminate e non vanno installati.

### Limitazioni e problemi aperti
1. **Chiave di firma di produzione da creare/fornire dal proprietario** (vedi `personal/signing.properties.example`). Va conservata con backup: se persa, nessun APK potrà più aggiornare quelli installati.
2. **Installazione sopra l'app personale precedente non provata su dispositivo/emulatore** (nessuno disponibile): verificate solo le condizioni (package, certificato, `versionCode`). Prima installazione = app nuova: impostazioni e login dell'app ufficiale non vengono migrati.
3. **Aggiornamenti integrati disattivati** per scelta; si aggiorna via `adb install -r`/sideload del nuovo APK.
4. Lint fallisce anche su upstream: confrontare sempre con la baseline di `lintDefaultRelease` sopra (252 errori / 107 avvisi su upstream puro; 252 / 108 su `main` dopo la rimozione del workaround banner).
5. Grafica: icona quadrata e banner sono quelli forniti dal proprietario, verificati su Fire TV reale (2026-12-22). **Limitazione nota**: sulla Fire TV Stick 4K AFTMM, Fire OS 6.7.1.1, il launcher Amazon mostra le app sideloaded con icona quadrata e bande grigie, ignorando il banner (non risolvibile, tentativi in `PERSONAL_CHANGES.md` voce 5). `ic_launcher-playstore.png` è in `personal/branding/` ma non usato dall'app.
6. I workflow CI di upstream (`.github/workflows`) non è adattato al nostro repository; non fa parte del flusso personale.
7. Numeri di campo proto (27, 28, `AUTOMATIC = 3`) potrebbero essere reclamati dall'upstream in futuro: controllare a ogni sync.
8. **Tag upstream assenti su `origin`**: il push dei tag è rifiutato (HTTP 403 dall'ambiente cloud). Prima di qualsiasi build: `git fetch upstream --tags` e verificare `git tag --list 'v*' 'p*' | wc -l` ≥ 63. Un conteggio inferiore abbasserebbe il `versionCode` e impedirebbe l'aggiornamento. Non ritentare il push dei tag.
