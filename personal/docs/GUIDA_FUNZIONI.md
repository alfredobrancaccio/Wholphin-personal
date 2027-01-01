# Guida per aggiungere funzioni

Per l'agente che realizza le funzioni delle schede A–O. Le regole stanno in [`CLAUDE.md`](../../CLAUDE.md), l'aspetto in [`DESIGN_SYSTEM.md`](DESIGN_SYSTEM.md), il player in [`PLAYBACK_UI.md`](PLAYBACK_UI.md): qui c'è solo ciò che serve per orientarsi. Parte 1 e schede A–F verificate leggendo il codice il 29 dicembre 2026 (`e3e4b0e7b`); schede G–O lo stesso giorno, sul codice con C passo 2. Lo stato di ogni funzione della parte 2 è scritto in cima alla sua scheda; nessuna è stata provata sulla TV.

`P/` = `app/src/main/java/com/github/damontecres/wholphin/`. I punti del codice sono indicati per nome, perché i numeri di riga cambiano.

**Fatte: A, B, C, D, E. Esclusa: F. Da fare, in quest'ordine: L, G, I, H, J, M, N, O, K.** Una funzione alla volta, un commit ciascuna. **Non affidare a Sonnet: K, e il passo 2 di M.**

---

# Parte 1. Regole pratiche

## Componenti da riutilizzare

| Serve | Usare | Esempio reale |
|---|---|---|
| Tasto nella riga del player | `ActionKey` (`P/ui/redesign/ActionKey.kt`), disegnato da `NamedKeys` | `panelKeys()` in `P/ui/playback/overlay/PlaybackOverlay.kt` |
| Valore ordinato sulla riga (rotella) | `SelectorRow` (`P/ui/redesign/settings/Selector.kt`) | volume della musica tema, Numero di titoli |
| Popup con scelte in vista | `PopupBox`, `PopupKey` (`settings/Popups.kt`) | `GenresPopup`, `YearPopup` |
| Pannello del player | `PlayerPanel`, `PanelList`, `PanelRow` (`P/ui/playback/personal/PlayerPanel.kt`) | pannello Audio in `PlayerPanels.kt` |
| Interruttore in un pannello | `PanelRow(checked = …)` | riga `setting_debug` in `PlayerPanels.kt` |
| Azione del player | `PlaybackAction` (`overlay/PlaybackControls.kt`), eseguita in `onPlaybackActionClick` di `PlaybackPage.kt` | `ToggleCaptions` |
| Pannello di una libreria | `PanelWindow`, `FilterPanel` (`P/ui/redesign/library/LibraryPanels.kt`) | filtro Genere |
| Voce delle impostazioni | un `App…Preference` in `P/preferences/AppPreference.kt`: la riga si disegna da sola | `SkipRecaps`, `ShowNextUpTiming` |

Il nome di un tasto del player sta su una riga: dev'essere corto anche in italiano. «In uso» si mostra con l'icona piena (`active`, `activeIcon`), mai con un colore.

## Aggiungere un'impostazione

1. **Proto** (`app/src/main/proto/WholphinDataStore.proto`). Campi personali **da 100 in su** nel messaggio interessato, con il commento `// Wholphin-Personal:`. La numerazione è separata per ogni messaggio. Mai copiare il numero di una PR: upstream può averlo già usato (`avc_level = 15` e la PR 2251 ne è un caso). Mai cambiare un numero esistente.
2. **Preferenze già salvate.** In proto3 un campo mai scritto vale `false` o `0`. Scegliere quindi il campo in modo che zero sia il predefinito: `home_featured_hidden` è al negativo per questo. Se non si può, il getter tratta 0 come «mai impostato», come `PAGE_UNSET` in `PageTheme.kt`. Così non serve nessuna migrazione. Non usare `AppUpgradeHandler`: ragiona sulle versioni di upstream e da noi il passaggio può non scattare.
3. **Predefinito.** `defaultValue` nella preferenza, e la scrittura in `AppPreferencesSerializer.kt` se il predefinito non è zero.
4. **Voce.** `AppSwitchPreference`, `AppChoicePreference`, `AppSliderPreference`… In una scelta, `indexToValue` e `valueToIndex` devono usare una lista esplicita, come `ShowNextUpDisplayOrder`: mai `.number` come posizione.
5. **Posizione.** Aggiungerla alla lista giusta in `AppPreference.kt` (`ExoPlayerSettings`, `SkipSegmentPreferences`, `advancedPreferences`…). La nuova interfaccia e l'originale leggono le stesse liste. Dal 29 dicembre 2026: audio e sottotitoli (lingue preferite, lingua originale, cambio audio, tornando indietro, stile) stanno nel gruppo «Audio e sottotitoli» di `basicPreferences`, il salto dei segmenti in «Riproduzione» e i contenuti in evidenza in «Impostazioni profilo utente» della pagina principale, non più in Avanzate. `SettingsListsTest` controlla che mostrino le stesse righe.
6. **Testi.** Inglese in `personal/res/values/personal_strings.xml`, italiano in `personal/res/values-it/personal_strings.xml`, nomi `personal_…`. Non toccare gli `strings.xml` di upstream; riusare i testi che esistono già. La spiegazione dice che cosa cambia per chi guarda, in una frase. `summaryOn`/`summaryOff` servono solo se dicono più di «attivato/disattivato».

## Icone delle librerie e copertine nelle schede

- Un'icona nuova: il drawable e la voce in `LibraryIcon` (`P/ui/redesign/menu/LibraryIcons.kt`); l'`id` salvato non si cambia mai. Le regole automatiche sono in `automaticIcon` (`MenuIcons.kt`) e `libraryContent` (`AnimationLibraries.kt`).
- Nelle schede di film e serie le copertine sono senza scritte (`MovieRows.kt`): una riga nuova di copertine lì segue la stessa regola.

## Focus, telecomando, testi, fluidità

- **Focus**: PLAYBACK_UI «Focus» e «Pannelli». Il primo tasto della riga ha `left = FocusRequester.Cancel`, tutti hanno `up = focus.play`. Un pannello si apre sulla voce in uso e, chiudendosi, rende il focus al suo tasto. Non togliere mai dallo schermo l'elemento che ha il focus.
- **Telecomando**: PLAYBACK_UI «Telecomando a controlli nascosti»; DESIGN_SYSTEM «Tasto ☰». ☰ apre il menu principale ovunque, tranne sugli episodi della scheda di una serie: non usarlo per altro. Ogni azione secondaria va su OK tenuto (`onLongClick` o `onHoldOk`); le finestre usano `PlayerPanel`, `CenterPanel` o `Modifier.menuKey()`.
- **Testi interi**: nelle impostazioni nessun `maxLines` e nessun «…». Li controlla `WholeTextsTest.kt`, in italiano e in inglese.
- **Spiegazione o stato**: in `SettingRow` la spiegazione va in `description` (si vede solo con il focus); valori, stato e avvisi vanno in `state` o a destra, sempre in vista.
- **Fluidità**: la Fire TV ha poca memoria. Niente letture dal server o dal disco mentre si disegna o si sposta il focus, niente immagini grandi tenute in memoria, nessuna animazione nuova. DESIGN_SYSTEM «Righe e posizione verticale» e «Animazioni».
- **Caricamento**: finché il video non parte i tasti di salto sono fermi (`personal/SeekGate.kt`). Non aggirarlo.

## Guarda insieme: cosa rispettare

- Un comando dato dall'utente al player passa da `userPlay`, `userPause`, `userPlayPause`, `userSeekTo`, `jumpTo`, `seekForward`/`seekBack` (`services/personal/together/PlayerCommands.kt`), mai da `play()`, `pause()`, `seekTo()` diretti. Le pause del sistema restano dirette.
- Chi cambia video in un gruppo passa dalla coda del gruppo (`PlaybackViewModel.openGroupItem`), senza chiudere il player: chiuderlo significa uscire.
- Una lista (`PanelList`) dentro `CenterPanel`, che scorre, ha bisogno di un'altezza massima, o l'app si chiude.
- Nei registri mai nomi di utenti, di gruppi o indirizzi.

## Errori da evitare

- **Applicare una PR con `merge` o `cherry-pick`.** Leggerla e riscrivere la parte che serve. Le PR si scaricano in sola lettura:
  ```bash
  git fetch upstream refs/pull/2251/head:refs/pr/2251
  ```
- Modificare solo le schermate originali: la nuova interfaccia ha le sue in `P/ui/redesign/`.
- Dare per buono che un'impostazione cambi il video in corso: il ViewModel del player legge le preferenze all'apertura.
- Aggiungere un valore a un enum o a un array condiviso senza cercarne tutti gli usi.
- Scrivere nel codice nomi di server, librerie o titoli.

## Da non toccare

Schema Room (`P/data/AppDatabase.kt`), numeri dei campi proto, `applicationId`, firma, `PERSONAL_REVISION`, icona e banner, barra senza pallino, transizioni e proporzioni di Up Next, valori predefiniti di Next Up, righe della Home (salvo ciò che dice la scheda L), musica, Live TV, foto, ramo `feature/app-ui-stile-precedente`.

## Prima di consegnare

Controlli: regola «Controlli» di `CLAUDE.md` (test della parte toccata, una volta, a lavoro finito). Documenti: `PERSONAL_CHANGES.md` (nuova voce, con la condizione di rimozione se c'è una PR ufficiale), `UPSTREAM_SYNC.md`, la tabella di `PLAYBACK_UI.md` se cambia il player, una riga in [`PROVA_TV.md`](PROVA_TV.md). Il codice si pubblica solo con l'autorizzazione del proprietario.

---

# Parte 2. Schede

| | Funzione | Rischio | Adatta a Sonnet |
|---|---|---|---|
| A | Salto del riassunto | medio | sì, seguendo la regola scritta sotto |
| B | Riduci memoria video | basso | sì |
| C | Sigle della stessa lingua | **alto** | **solo il passo 1** (realizzata tutta) |
| D | Sottotitoli sì/no | medio | sì, dopo una risposta del proprietario |
| E | Filtro per lingua | medio | sì, dopo la verifica sul server |
| F | Dimensione sottotitoli a immagine | basso | esclusa |
| G | Visto automatico passando al prossimo | medio | sì: rispettare l'ordine delle due richieste al server |
| H | Timer di spegnimento | medio | sì, dopo I |
| I | «Stai ancora guardando?» | medio | sì |
| J | Audio in lingua originale | medio | sì, con revisione: tocca la scelta delle tracce |
| K | Volume notturno | **alto** | **no**: prova di ascolto prima di tutto |
| L | Continua a guardare, una voce per serie | basso | sì, dopo una risposta del proprietario |
| M | Sottotitoli che seguono l'audio | **alto** | **solo il passo 1** (impostazioni, funzioni pure e test) |
| N | Sottotitoli tornando indietro | medio | sì, dopo M e con una prova sulla TV |
| O | Niente spoiler | medio, per il numero di schermate | sì, in tre passi |

## A. Salto del riassunto «Solo se continuo la serie»

> **Realizzata il 29 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 18). Non provata sulla TV.

**Esiste già.** `AppPreference.SkipRecaps` con Ignora (predefinito), Salta automaticamente, Chiedi se saltare. La logica è in `PlaybackViewModel.listenForSegments`; il pulsante è `personal/SkipButton.kt`. Manca la quarta scelta.

**Come salvarla.** Non aggiungere un valore a `SkipSegmentBehavior`: enum e array `skip_behaviors` servono a cinque impostazioni. Usare un bool `skip_recap_when_continuing = 100` in `PlaybackPreferences`. La quarta scelta scrive `skip_recaps = ASK_TO_SKIP` e il bool a `true`; le altre tre lo rimettono a `false`. Le preferenze salvate restano valide e una versione che non conosce il campo mostra il pulsante.

**File.**
- `WholphinDataStore.proto`
- `AppPreference.kt`: `SkipRecaps` diventa una scelta tra quattro valori propri, con un array personale di quattro voci
- `AppPreferencesSerializer.kt`: oggi usa `SkipRecaps.defaultValue`, il cui tipo cambia
- `PlaybackViewModel.kt`; `personal_strings.xml` nelle due lingue

**Comportamento esatto.** Il riassunto si salta da solo se sono vere tutte queste condizioni; altrimenti compare il pulsante:
1. l'episodio precedente è **finito in questa stessa apertura del player**;
2. è della stessa serie (`seriesId`);
3. è quello subito prima: stessa stagione e numero successivo (contando `indexNumberEnd` degli episodi doppi), oppure primo episodio della stagione dopo.

«Finito» significa: il video è arrivato in fondo (`STATE_ENDED`), oppure è comparso Up Next. Ricordare l'episodio finito in una variabile del ViewModel, **mai salvata**. Decidere all'avvio del nuovo episodio e tenere la decisione per tutto l'episodio. Il confronto va in una funzione pura, da provare da sola.

**Casi limite.**
- «Successivo» premuto a metà episodio, senza Up Next: pulsante. `playNextUp()` serve anche a questo tasto, a Up Next e a saltare gli elementi illeggibili: chiamarla non prova che l'episodio sia finito.
- «Precedente», scelta dalla coda, player chiuso e riaperto, casuale, speciali (stagione 0), numeri mancanti: pulsante.
- Un'introduzione del server (`PlaylistItem.Intro`) tra due episodi non azzera l'episodio finito.
- Se si torna indietro dentro il riassunto già saltato, non si salta di nuovo: `autoSkippedSegments` lo fa già.
- `onPlaybackStateChanged` esce subito se `itemsBeingRead > 0`: registrare la fine dopo quel controllo.

**PR.** Nessuna.

**Test.** `PlaybackViewModelTests`, partendo da `Media segments auto skip`: dopo la fine naturale, dopo Up Next, dopo «Successivo» a metà, serie diversa, introduzione in mezzo. Test della funzione pura con episodi doppi e cambio di stagione. Le quattro scelte lette e scritte, e le tre vecchie invariate.

**Sulla TV.** Serve una serie con segmenti «Recap» sul server. Finire un episodio e lasciar partire il successivo: il riassunto si salta. Uscire, rientrare nello stesso episodio dall'inizio: compare il pulsante. Premere «Successivo» a metà: pulsante.

## B. «Riduci memoria video»

> **Realizzata il 29 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 18). Non provata sulla TV.

**Esiste già.** Niente. `PlayerFactory.createVideoPlayer` crea ExoPlayer con i valori normali di Media3 1.11.1: circa 138 MB per video e audio insieme.

**File.**
- `WholphinDataStore.proto`: bool `reduce_video_memory = 100` in `PlaybackOverrides`
- `AppPreference.kt`: un `AppSwitchPreference` in `ExoPlayerSettings`
- `P/services/PlayerFactory.kt`, solo il ramo `EXO_PLAYER` di `createVideoPlayer`
- `personal_strings.xml` nelle due lingue

**Comportamento esatto.** Spento di base. Spento, il codice che crea il player resta identico a oggi: nessun `LoadControl`. Acceso: `DefaultLoadControl.Builder().setTargetBufferBytes(64 * 1024 * 1024).build()`. Nessuna scelta in base alla memoria del dispositivo. La spiegazione nelle impostazioni dice che vale dal prossimo video e che con file molto pesanti il video può fermarsi a caricare più spesso.

**Casi limite.**
- Le impostazioni non si aprono dal player, quindi il cambio vale alla prossima apertura. Passando all'episodio successivo il player resta lo stesso.
- MPV, player esterno e musica (`createAudioPlayer`) non cambiano.
- Con «Preferisci MPV» la voce sta nella sottopagina di ExoPlayer: è la lista `ExoPlayerSettings` a portarla in entrambi i posti.
- 64 MB sono la memoria per i dati in attesa, non quella di tutta l'app.

**Conflitti della PR 2251.** Conflitto in `AppPreference.kt` e nel proto. Usa `max_buffer_mb = 15`, **che da noi (e ora in upstream) è `avc_level`**: copiarlo farebbe leggere un valore al posto dell'altro. Non portare la scelta automatica, l'elenco di dimensioni e le classi relative.

**Test.** Uno: predefinito spento e preferenze salvate senza il campo lette come spento. `SettingsListsTest` e `WholeTextsTest`, perché c'è una riga nuova.

**Sulla TV.** Stesso film pesante, interruttore spento e poi acceso, uscendo dal player tra una prova e l'altra. Dopo due minuti di visione confrontare il totale:
```bash
adb shell dumpsys meminfo io.github.alfredobrancaccio.wholphin.personal
```
Provare anche salti avanti e indietro: nessuna attesa insolita.

## C. Sigle diverse della stessa lingua

> **Realizzata il 29 dicembre 2026**, passo 1 e passo 2 (`PERSONAL_CHANGES.md`, voce 18). Non provata sulla TV.

**Troppo rischiosa per Sonnet in un colpo solo.** La scelta delle tracce ha molte regole che dipendono l'una dall'altra (scelta del titolo, della serie, preferenze, forzati, modalità Intelligente). Un errore non dà un messaggio: cambia in silenzio l'audio o i sottotitoli di titoli già sistemati. Dividere così:
- **Passo 1, adatto a Sonnet**: la funzione che confronta le sigle, con i suoi test, e i soli punti in cui si mostra o si ordina una lista.
- **Passo 2, per un modello più capace o con una revisione prima di pubblicare**: `StreamChoiceService` e `SavedTracks`.

**Esiste già.** Solo confronti esatti: `it`, `ita` e `it-IT` sono lingue diverse. `languageName` (`P/util/TrackSupport.kt`) serve a mostrare il nome.

**File.**
- Passo 1: nuovo `P/util/LanguageCodes.kt` (dalla PR), `TrackSupport.kt`, `P/ui/components/Dialogs.kt`, `P/ui/playback/CurrentMediaInfo.kt`
- Passo 2: `P/services/StreamChoiceService.kt` (`chooseAudioStream`, `chooseSubtitleStream`, `findForcedTrack`, `equalsLang…`) e `P/services/SavedTracks.kt` (`findIn`, `isLikeThis`)

**Comportamento esatto.**
1. L'ordine non cambia: prima la traccia scelta per il titolo, poi quella della stagione o della serie, poi le preferenze.
2. A ogni passaggio si cerca prima la sigla **identica**, e solo se manca quella equivalente. Con `pt-BR` preferito e tracce `pt-PT` e `pt-BR` vince sempre `pt-BR`.
3. Le scelte salvate non si riscrivono, né nel database né in `personal_saved_tracks`.
4. In `SavedTracks` la traccia identica in tutto vince su una con sigla equivalente.
5. Sigla assente, `und` o sconosciuta: come oggi, non equivale a nessuna lingua.

**Casi limite.**
- La PR considera uguali tutte le varianti: portoghese di Brasile e Portogallo, cinese semplificato e tradizionale. Per questo serve il punto 2.
- Sigle a tre lettere doppie: `ger`/`deu`, `fre`/`fra`, `chi`/`zho`.
- Modalità Intelligente: con audio `ita` e preferenza `it` i sottotitoli non compariranno più. È giusto, ma è un cambiamento visibile: scriverlo nel rapporto.
- Più tracce della stessa lingua (commento, non udenti, forzati): l'ordine tra loro resta quello di oggi.

**Conflitti della PR 2384.** Nel nostro `StreamChoiceService.kt` c'è `savedTracks.find`, che la PR non conosce: le sue modifiche vanno riportate a mano. Non conosce nemmeno `SavedTracks.kt`: senza adattarlo, una traccia la cui sigla cambia da `ita` a `it` si perderebbe. La PR sposta `languageName` di file, ma nello stesso package: chi la usa non cambia.

**Test.** `LanguageCodesTest` e i nuovi casi di `StreamChoiceServiceTest` dalla PR. In più: `pt-BR` accanto a `pt-PT` in entrambi gli ordini; scelta salvata con `ita` e traccia ora `it`; scelta salvata che resta tale con un'equivalente messa prima. `SavedTracksTest`, `TestTrackSelection` e `TestSeriesTrackChoice` devono passare **senza modificarli**.

**Sulla TV.** Prima di installare, annotare audio e sottotitoli di tre titoli già scelti a mano: dopo devono essere uguali. Poi un titolo con sigle miste (sottotitolo esterno `it`, traccia interna `ita`) e una serie con la scelta ricordata.

## D. Pulsante che accende e spegne i sottotitoli

> **Realizzata il 29 dicembre 2026, poi cambiata** (`PERSONAL_CHANGES.md`, voce 20): il tasto «Sì/No» non c'è più, la funzione è la pressione lunga di OK su «Sottotitoli», e la lingua segue l'impostazione sul cambio di audio. La scheda qui sotto descrive la prima versione. Non provata sulla TV.

**Esiste già.** Il tasto Sottotitoli, sempre presente, apre il pannello con «Nessuno». Anche il tasto del telecomando apre il pannello. Nessun interruttore, e **l'ultima traccia si perde**: `changeSubtitleStream` salva ogni scelta, e con «Nessuno» `SavedTracks.save` cancella la traccia ricordata.

**Da chiedere prima al proprietario.** In una serie «Nessuno» oggi vale anche per gli altri episodi. Il pulsante deve fare lo stesso? Proposta: sì, perché due modi di spegnere con effetti diversi confondono.

**File.**
- `overlay/PlaybackOverlay.kt` (`panelKeys`, `OverlayFocus`), `overlay/PlaybackControls.kt` (nuova `PlaybackAction`), `PlaybackPage.kt`
- `PlaybackViewModel.kt`, `P/services/SavedTracks.kt`
- icona piena `personal/res/drawable/personal_ic_subtitles_filled.xml`; `personal_strings.xml` nelle due lingue

**Comportamento esatto.**
- Un tasto subito dopo Sottotitoli, che resta com'è. Nome corto e fisso, per esempio «Sì/No»; per l'accessibilità `description` dice «Attiva sottotitoli» o «Disattiva sottotitoli». Icona piena quando sono accesi.
- Compare solo se il video ha almeno un sottotitolo.
- **Spegnere**: prima si ricorda la traccia in uso, poi `changeSubtitleStream(TrackIndex.DISABLED)`.
- **Accendere**, in quest'ordine: la traccia ricordata, cercata con `TrackIdentity.findIn` tra quelle del video attuale; la scelta normale dell'app; se nessuna delle due dà una traccia, si apre il pannello.
- Il focus resta sul tasto, i controlli restano aperti, il video non cambia stato.
- L'ultima traccia si salva in `personal_saved_tracks` con una chiave nuova, per utente e serie (o film). Non toccare le chiavi esistenti né il database.

**Casi limite.**
- «Solo forzati» (`TrackIndex.ONLY_FORCED`) non è una traccia: ricordarlo a parte. `changeStreams` lo sostituisce poi con il numero della traccia trovata.
- Cambio di episodio: i numeri cambiano, quindi mai ricordare solo il numero.
- Traccia esterna o video convertito dal server: il video si ricarica per un momento, come dal pannello.
- Pressioni ripetute: ignorarle finché il cambio precedente non è finito, altrimenti due richieste si accavallano.
- Con audio, capitoli e coda la riga ha sei tasti: controllare che non copra le informazioni tecniche a destra.
- Una traccia scelta dal pannello diventa quella da ricordare.

**PR.** Nessuna.

**Test.** `PlaybackViewModelTests`: spegnere e riaccendere, episodio successivo con numeri diversi, «Solo forzati», doppia pressione. `SavedTracksTest`: la nuova chiave non altera la scelta del titolo. `PlaybackPageInteractionTest`: tasto assente senza sottotitoli, focus che resta dopo OK.

**Sulla TV.** Film con due lingue: scegliere la seconda, spegnere, riaccendere: torna la seconda. Uscire a sottotitoli spenti, rientrare, accendere: ancora la seconda. Ripetere con l'episodio successivo, con un sottotitolo esterno e con MPV.

## E. Filtro librerie per lingua di audio e sottotitoli

> **Realizzata il 29 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 18), per film e serie, nella nuova interfaccia. Il supporto del server è verificato nel sorgente di Jellyfin 12.4, non su un server vero; non provata sulla TV.

**Esiste già.** Niente. Il kit Jellyfin in uso (1.9.4) ha i campi necessari: `audioLanguages` e `subtitleLanguages` in `GetItemsRequest` e nella risposta di `getQueryFilters`.

**Da verificare per primo.** Che il server del proprietario risponda davvero con gli elenchi e filtri. La versione minima **non è stata verificata**: un server che non conosce il filtro può ignorarlo e mostrare tutto. Se non funziona, fermarsi e dirlo.

**File.**
- `P/data/filter/ItemFilterBy.kt`: due filtri a scelta multipla, nuove liste
- `P/data/model/GetItemsFilter.kt`: due campi facoltativi e `applyTo(GetItemsRequest)`
- `P/services/FilterOptionCache.kt`: lettura degli elenchi, con i tipi richiesti anche nella chiave
- `P/ui/components/FilterByButton.kt`: `isFilterOptionSelected`, `updateFilter`
- chi chiama `getFilterOptionValues`: `CollectionFolderView.kt`, `FavoritesViewModel.kt`, `CollectionViewModel.kt`, `DiscoverRequestGrid.kt`, `FilterRowUi.kt` e il nostro `redesign/home/FeaturedFilters.kt`
- nuova interfaccia: `P/ui/redesign/library/LibraryTabs.kt` (dove si passano le liste a film e serie) e `LibraryPanels.kt`

**Comportamento esatto.** Due voci nel pannello Filtri di film e serie, «Lingua audio» e «Lingua sottotitoli». Si possono scegliere più lingue: basta che il titolo ne abbia una. I due filtri insieme devono valere entrambi. La scelta compare sotto i tasti come gli altri filtri e «Azzera filtri» la toglie. Il conteggio e il salto alla lettera devono seguire il filtro. Se il server non dà lingue, la voce non compare.

**Casi limite.**
- Raccolte e playlist: niente filtro, come nella PR.
- Le tracce appartengono agli episodi: verificare se per le serie il server filtra anche le serie. Se non lo fa, tenere il filtro solo nei film e scriverlo.
- `und` e nomi vuoti: non mostrarli.
- Se C è già fatta, `it` e `ita` diventano una voce sola e la richiesta le invia entrambe.
- I filtri salvati prima non hanno i nuovi campi: devono restare facoltativi (`null`).

**Conflitti della PR 2363.** Dalla PR si prendono i due filtri, i campi e la lettura degli elenchi.
- `git` non segnala conflitti, ma non basta. La PR aggiunge le lingue a `DefaultFilterOptions`, che da noi usano anche raccolte, playlist, foto, cartelle generiche e impostazioni delle righe Home. **Lasciare quella lista com'è** e creare liste con le lingue solo per film e serie, da passare in `LibraryTabs.kt`. Nemmeno `DefaultTvFilterOptions` va cambiata: la usano le righe Home (`filterOptionsFor`). Cercare prima tutti gli usi:
  ```bash
  grep -rnE 'Default(Tv)?FilterOptions|filterOptionsFor' app/src/main/java
  ```
- `getFilterOptionValues` cambia firma: `FeaturedFilters.kt` non è nella PR e non compilerebbe.
- La PR cambia anche `HomeDataService.kt` e `HomeSettingsViewModel.kt`: **non portarli**, le righe della Home devono restare come sono. Non aggiungere il filtro nemmeno ai «Contenuti in evidenza».

**Test.** `LibraryTest` (il server finto risponde con le lingue): scelta multipla, testo sotto i tasti, azzeramento, voce assente con elenco vuoto. `CollectionPlaylistTest`: nessun filtro lingua. Un test su `GetItemsFilter`: un filtro salvato senza i campi si legge, e la richiesta contiene le lingue scelte.

**Sulla TV.** Libreria di film: scegliere una lingua, aprire tre risultati e controllarne le tracce. Aggiungere una seconda lingua: il conteggio non deve calare. Combinare con un genere, saltare a una lettera, azzerare. Ripetere con le serie. In raccolte e playlist la voce non c'è.

## F. Dimensione dei sottotitoli a immagine

> **Esclusa dal proprietario il 29 dicembre 2026: non realizzarla.**

**Esiste già.** Solo l'opacità (`SubtitleSettings.ImageOpacity`). La dimensione del testo non ha effetto sui sottotitoli a immagine (PGS, VobSub).

**File.**
- `WholphinDataStore.proto`: `image_subtitle_scale = 100` in `SubtitlePreferences`
- `P/ui/preferences/subtitle/SubtitleSettings.kt`: slider accanto a `ImageOpacity`
- `AppPreferencesSerializer.kt`: `resetSubtitles()`
- nuovo `P/util/ImageSubtitleScale.kt` (dalla PR)
- `P/ui/playback/PlaybackPage.kt`: dove si chiama `subtitleView.setCues`
- anteprime: `P/ui/redesign/settings/LinkedPages.kt` (`SubtitlePreview`) e l'originale `SubtitleStylePage.kt`
- `personal_strings.xml` nelle due lingue

**Comportamento esatto.** Da 30% a 100%, a passi di 10, predefinito 100%. Cambia solo i sottotitoli a immagine; il testo non cambia, e la dimensione del testo non cambia le immagini. Ogni riga si riduce restando ferma in basso al centro. Con lo stile HDR separato il valore è proprio. L'anteprima mostra l'effetto. «Ripristina» riporta a 100%.

**Casi limite.**
- **Il valore 0 delle preferenze già salvate vale 100**, nel getter e nella riproduzione: altrimenti i sottotitoli sparirebbero. Una sola funzione per entrambi.
- A 100% passare i sottotitoli così come sono, senza copie.
- MPV e sottotitoli impressi dal server nel video non cambiano: dirlo nella spiegazione.
- I conteggi e il riconoscimento «è un'immagine» restano sui sottotitoli originali.
- Con i controlli aperti l'area dei sottotitoli è già ridotta: le due riduzioni si sommano, va controllato a occhio.

**Conflitti della PR 2343.** Conflitto in `AppUpgradeHandler.kt`: non portare quel passaggio, lo sostituisce la regola sul valore 0. La PR usa il campo 15, da noi libero ma che upstream può assegnare ad altro: usare 100. Non conosce l'anteprima della nuova interfaccia.

**Test.** `TestImageSubtitleScale` dalla PR. In più: valore 0 letto come 100; valore HDR separato; testo invariato. `SettingsListsTest` e `WholeTextsTest` per la riga nuova.

**Sulla TV.** Film con sottotitoli PGS riprodotto senza conversione, a 100%, 70% e 30%: posizione giusta anche con righe in alto. Poi un film con sottotitoli di testo: identico a prima. Riprovare con un video HDR e con lo stile separato.

## G. Visto automatico passando al prossimo

> **Realizzata il 30 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 19). Non provata sulla TV.

**Esiste già.** Il server segna da sé come visto un video lasciato oltre il 90% (soglia sua, modificabile); sotto salva il punto. Oggi chi passa al prossimo durante i titoli di coda, all'80%, lascia l'episodio in «Continua a guardare». `FavoriteWatchManager.setWatched` segna come visto ma il ViewModel del player non lo usa. Nessuna impostazione: vale sempre.

**File.**
- nuovo `P/ui/playback/personal/WatchedOnNext.kt`: funzione pura che decide
- `PlaybackViewModel.kt`: `playNextUp`, `listenForSegments`, `refreshLeftItem`, `disconnectPlayer`; nuovo parametro `FavoriteWatchManager`
- `P/util/TrackActivityPlaybackListener.kt`: `release()`

**Comportamento esatto.**
1. Vale per ogni passaggio al prossimo chiesto o automatico: tasto «Successivo», Up Next (con OK o alla fine del conto), tasto del telecomando o comando remoto. Tutti chiamano `playNextUp()`.
2. **Il punto si legge quando si passa**, prima di cambiare `playlistIndex`: titolo, posizione, durata, segmenti.
3. Con almeno un segmento `OUTRO` che comincia nella seconda metà del video: visto se la posizione è all'inizio del primo di questi o oltre. La soglia del 75% allora **non** conta.
4. Senza un segmento così: visto se la posizione supera il 75% della durata (`player.duration`, altrimenti `runTimeTicks`). Senza durata: niente.
5. **Si segna dopo il resoconto di fine del video lasciato.** `TrackActivityPlaybackListener.release()` lo manda senza aspettare, e solo quando il prossimo è già caricato: se arriva dopo il segno, tra il 5% e il 90% il server riscrive il punto e il titolo torna in «Continua a guardare». Quindi `release` riceve un blocco da eseguire nella stessa coroutine, dopo la risposta (anche se il resoconto fallisce).
6. Poi `refreshQueueItem`, che oggi aspetta due secondi fissi: per il video segnato va chiamata dopo il segno, così la coda mostra «Visto».

**Casi limite.**
- `playNextUp()` richiama sé stessa se un elemento non si può riprodurre: quel giro non segna niente. Separare la richiesta dal nuovo tentativo.
- Uscire subito dopo aver premuto «Successivo», prima che il prossimo parta: il resoconto lo manda `disconnectPlayer`, e il segno deve partire lo stesso. La coroutine non può quindi essere quella del ViewModel, che muore: usare quella del listener.
- **Uscire dal player**, STOP da remoto, «Precedente» e scelta dalla coda: come oggi, niente segno.
- Introduzioni del server (`PlaylistItem.Intro`) e Live TV: mai. Con un'introduzione tra due episodi, l'episodio si segna quando si passa all'introduzione.
- Segmenti non ancora arrivati o lettura fallita: valgono come «non li conosce», cioè 75%. Tenere l'elenco in una variabile legata all'`itemId`: oggi vive solo dentro `segmentJob`, e `resetSegmentState` la deve azzerare solo **dopo** il punto 2.
- Già visto: stessa regola (corretto il 30 dicembre 2026). Senza il segno, chi lo riguarda e passa al prossimo tra il 5% e il 90% lo ritrova in «Continua a guardare»: Jellyfin 12.4 conserva la visione ma salva il punto.
- Errore del server: una riga nel log, nessun messaggio, il prossimo parte comunque.

**PR.** Nessuna.

**Test.** Funzione pura: prima e dopo l'inizio dei titoli, titoli al 95% con posizione all'80% (no), senza titoli al 75% esatto (no) e al 76% (sì), durata assente, `OUTRO` nella prima metà. `PlaybackViewModelTests`: ordine «resoconto di fine, poi visto»; «Successivo», Up Next, «Precedente», coda, uscita, elemento illeggibile, uscita subito dopo «Successivo».

**Sulla TV.** Serie con titoli di coda segnalati: «Successivo» appena iniziano, uscire, controllare che il primo sia visto e non in «Continua a guardare». Ripetere a metà episodio: resta da riprendere. Ripetere con una serie senza segmenti, all'80%. Infine uscire con Indietro all'80%: come oggi.

## H. Timer di spegnimento

> **Realizzata il 30 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 19). Non provata sulla TV.

**Esiste già.** Niente. Mettere in pausa salva già il punto: `TrackActivityPlaybackListener.onIsPlayingChanged` manda la posizione al server, e `screensaverService.keepScreenOn(false)` libera lo schermo.

**File.**
- nuovi `P/ui/playback/personal/SleepTimer.kt` (stato e conto, senza Android) e `SleepTimerNotice.kt` (avviso)
- `PlaybackViewModel.kt`: possiede il timer; `playNextUp`, `onPlaybackStateChanged`, `listenForSegments`
- `PlaybackDialog.kt`: nuovo `PlaybackDialogType.SLEEP_TIMER`; `personal/PlayerPanels.kt`: riga in `SettingsRoot` e pannello
- `PlaybackPage.kt`, `overlay/PlaybackOverlay.kt`; `personal_strings.xml` nelle due lingue

**Comportamento esatto.**
1. Riga «Timer di spegnimento» in Altro del player, con il valore in uso. Pannello: Spento, 15, 30, 45, 60, 90 minuti, Fine episodio (con un film «Fine film»). Si apre sulla voce in uso; scegliere di nuovo la stessa voce riparte da capo.
2. Il timer conta il tempo reale (`SystemClock.elapsedRealtime`), anche in pausa e mentre carica. Non è salvato: vive nel ViewModel, quindi continua tra gli episodi e sparisce uscendo dal player.
3. **Tempo rimasto**: nella riga («23 min») e, a controlli aperti, in piccolo accanto all'orologio. Mai sul video a controlli nascosti.
4. **A un minuto dalla fine** compare un avviso piccolo, al posto e con lo stile del pulsante Salta (`personal/SkipButton.kt`): «Pausa tra 1 minuto» e il tasto «Altri 15 minuti». Resta fino alla scadenza. A controlli nascosti prende il focus, quindi OK aggiunge 15 minuti alla scadenza; Indietro lo chiude senza fermare il timer. A controlli o pannello aperti compare **senza** prendere il focus.
5. **Alla scadenza**: `player.pause()`, controlli visibili, timer su Spento. Riproduci riprende normalmente.
6. **Fine episodio**: finito il video in corso non parte niente. Up Next può comparire, senza conto alla rovescia; il timer torna su Spento quando il video finisce o quando si sceglie a mano un altro video. Nessun avviso a un minuto.

**Casi limite.**
- Tutto ciò che parte da solo deve passare dallo stesso controllo: conto di Up Next (`shouldAutoPlayNextUp`), fine del video con introduzione dopo (`PlaylistItem.Intro` in `onPlaybackStateChanged` chiama `playNextUp()` subito).
- Scadenza con Up Next aperto: il conto si ferma (stessa strada di Indietro: `autoPlayEnabled = false`) e, se il video scorre ancora sotto, va in pausa. Il velo bianco del conto non cambia aspetto.
- Scadenza **mentre si carica** il prossimo: `player.pause()` prima che il nuovo video parta non basta, perché il caricamento lo avvia. Ricordare la scadenza e avviare il video in pausa.
- Avviso e pulsante Salta insieme: il focus resta a Salta, l'avviso sta sopra.
- Avviso e Up Next insieme: l'avviso non si mostra; decide il controllo sul conto.
- Durante lo scorrimento veloce l'avviso aspetta.
- App in secondo piano: `LifecycleStartEffect` rilascia il player; al ritorno il timer, se scaduto, non mette in pausa un video che non sta andando.
- Player esterno: la voce non esiste, il pannello non si apre.
- Il tempo rimasto si aggiorna una volta al minuto (ogni secondo solo nell'ultimo minuto): deve ridisegnare solo il suo testo.

**PR.** Nessuna.

**Test.** `SleepTimer` con orologio finto: scelte, avviso a 60 s, altri 15 minuti, scadenza, scadenza in pausa. `PlaybackViewModelTests`: continua con `playNextUp`, «Fine episodio» con e senza introduzione, scadenza durante il caricamento. `PlaybackPageInteractionTest`: focus dell'avviso a controlli nascosti e aperti, con Salta visibile.

**Sulla TV.** Timer a 15 minuti: controllare tempo rimasto, avviso, «Altri 15 minuti» (30 minuti in tutto), pausa, salvaschermo dopo la pausa, punto salvato rientrando. Timer che attraversa due episodi. «Fine episodio» con l'avvio automatico acceso. Uscire e rientrare: Spento.

## I. «Stai ancora guardando?»

> **Realizzata il 30 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 19). Non provata sulla TV.

**Esiste già.** `AppPreference.PassOutProtection`, da 0 (spenta) a 3 ore, predefinito 2, nel gruppo del prossimo episodio delle impostazioni principali. `shouldAutoPlayNextUp()` la confronta con `lastInteractionDate`: passato quel tempo, Up Next compare senza conto alla rovescia. Il titolo italiano di upstream («Protezione dallo spegnimento») non fa capire che cosa sia.

**File.**
- `AppPreference.kt`: solo titolo e spiegazione di `PassOutProtection`; `personal_strings.xml` nelle due lingue
- `PlaybackViewModel.kt`: `shouldAutoPlayNextUp`, `listenForSegments`, `onPlaybackStateChanged`, `PlaybackState`
- `PlaybackPage.kt` (Up Next) e `NextUpEpisode.kt`

**Comportamento esatto.**
1. Titolo «Chiedi se stai ancora guardando», spiegazione «Dopo queste ore senza toccare il telecomando il prossimo episodio non parte da solo». Testi `personal_…`: non modificare `strings.xml` di upstream. Valore salvato (`passOutProtectionMs`), scelte e predefinito non cambiano.
2. `shouldAutoPlayNextUp()` diventa una scelta tra tre: **parte da solo**, **chiede** (avvio automatico acceso ma tempo superato), **non parte** (avvio automatico spento: come oggi).
3. Quando **chiede**, Up Next non si apre durante i titoli di coda, nemmeno con «Adattivo» o «Durante i titoli»: il video arriva in fondo e solo allora (`STATE_ENDED`) compare la scheda. La decisione si prende quando Up Next si aprirebbe, e si ripete a fine video: se intanto si è toccato il telecomando, vale la regola normale.
4. La scheda è quella di Up Next, con il titolo «Stai ancora guardando?», il prossimo video, e due tasti: **Continua**, già selezionato, ed **Esci**. Nessun conto, nessun velo.
5. **Continua** usa `startNext(…, null, …)`, l'unica strada con cui Up Next avvia il prossimo: chiama già `reportInteraction()`, che azzera il conteggio, e mantiene le transizioni.
6. **Esci** e **Indietro** chiamano `navigationManager.goBack()`.
7. Senza risposta non parte nulla. A video finito il player non riproduce, quindi `onIsPlayingChanged` ha già chiamato `keepScreenOn(false)`: il salvaschermo può partire e non serve altro.

**Casi limite.**
- Prima introduzione, poi episodio: a fine video l'introduzione oggi parte subito. Quando **chiede**, la domanda viene prima dell'introduzione e mostra l'episodio dopo di essa.
- «Mostra prossimo» su Mai: oggi a fine video non parte niente da solo. Resta così, nessuna domanda.
- Ultimo della coda: nessuna domanda, si esce come oggi.
- Il tasto che chiude il salvaschermo non deve premere anche Continua: verificarlo nel test.
- Up Next di una raccolta di film segue `autoPlayNextMovies`: la domanda vale anche lì.
- `reportInteraction()` conta i tasti: i comandi remoti non passano di lì. Non cambiarlo.
- Selezionare il video riporta a schermo intero in Up Next; a video finito non serve: nella domanda il video non è selezionabile.

**PR.** Nessuna.

**Test.** `PlaybackViewModelTests`: le tre risposte; tempo superato durante i titoli, con «Adattivo» e «Durante i titoli» (nessun Up Next prima della fine); tasto premuto nel frattempo; introduzione in mezzo; Mai. `PlaybackPageInteractionTest`: Continua ha il focus e avvia una volta sola; Esci e Indietro escono; il tempo passa e non succede niente. `SettingsListsTest`, `WholeTextsTest`.

**Sulla TV.** La scelta più breve è un'ora: mettere 1 ora e lasciar andare gli episodi senza toccare nulla. Controllare domanda, Continua, conteggio ripartito, poi di nuovo ed Esci. Una volta non rispondere: deve comparire il salvaschermo.

## J. Audio in lingua originale

> **Realizzata il 30 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 19). Non provata sulla TV. La lingua originale è verificata solo nel sorgente di Jellyfin 12.4, non su un server vero.

**Verificato nel codice pubblico di Jellyfin 12.4** (non su un server vero).
- Ogni titolo ha `OriginalLanguage`, mandato in `BaseItemDto` senza chiederlo; il kit in uso (1.9.4) lo legge (`originalLanguage`).
- Lo riempiono TMDb per **film e serie** (sigla a due lettere, affidabile), i file NFO e la modifica a mano. Se manca, OMDb scrive la **prima lingua del suo elenco, con il nome in inglese** («English»): non è una sigla e può non essere quella originale.
- Per episodi e stagioni di solito è vuoto. Il server risale a stagione e serie, ma solo per i propri calcoli: nella risposta l'episodio resta senza. Va letta la **serie**.
- La colonna è nata con una versione recente del database: i titoli già presenti restano senza dato finché non se ne aggiornano i metadati.
- `MediaStream.isOriginal` viene dal file e quasi nessun file lo indica: da usare solo per scegliere tra più tracce della lingua giusta.
- Nel profilo Jellyfin la lingua audio può valere `OriginalLanguage`. La nostra app oggi la prende per una sigla e non trova niente.

**Conclusione.** Affidabile quando è una sigla riconosciuta. Se manca o è un nome, l'app fa come oggi.

**Esiste già.** `StreamChoiceService.chooseAudioStream`: titolo, poi stagione o serie, poi lingua del profilo, poi traccia predefinita, poi la prima.

**File.**
- `WholphinDataStore.proto`: bool `original_language_audio = 101` in `PlaybackPreferences`
- `AppPreference.kt`: un `AppSwitchPreference` accanto alle altre voci della riproduzione; `personal_strings.xml` nelle due lingue
- `StreamChoiceService.kt`: `chooseAudioStream` e chi la chiama
- nuovo `P/services/OriginalLanguage.kt`: legge e ricorda la lingua della serie

**Comportamento esatto.**
1. Spento di base. Spento, nessuna lettura in più e stessa scelta di oggi.
2. Acceso, il passaggio nuovo sta **dopo** le scelte a mano (titolo, poi stagione o serie) e **prima** della lingua del profilo.
3. Lingua: quella del titolo; se manca ed è un episodio, quella della serie (`seriesId`). La stagione si salta: quasi mai ha un dato proprio.
4. Tracce: prima la sigla identica, poi `sameLanguage`. Tra più tracce della lingua: non commento, poi `isOriginal`, poi predefinita, poi più canali.
5. Dato assente, nome al posto della sigla o nessuna traccia in quella lingua: come oggi.
6. I sottotitoli seguono le regole di oggi con il nuovo audio: in modalità Intelligente potranno comparire. Dirlo nella spiegazione.

**Casi limite.**
- `chooseAudioStream` è usata anche dalle schede, per mostrare la traccia che partirà: scheda e player devono dire la stessa cosa, e la lettura della serie non deve rallentare la scheda. Una lettura per serie, tenuta in memoria per la sessione e per utente; se fallisce o supera 2 secondi, come oggi, senza ricordare l'errore.
- **La scelta automatica non si salva mai**: diventerebbe «a mano» e resterebbe spegnendo l'interruttore.
- Una serie doppiata in cui si è scelto l'italiano a mano: resta italiano.
- Cinese: TMDb usa `zh`, ma anche `cn` per il cantonese, che non è una sigla di lingua. Non trovandola, come oggi.
- Titoli senza lingua (`xx`, `und`): come oggi.
- Commento del regista nella lingua originale: escluderlo solo se il titolo della traccia lo dice; se è l'unica, sceglierla no: come oggi.

**PR.** Nessuna nota.

**Test.** `StreamChoiceServiceTest` o un file nuovo, sul modello di `EquivalentLanguageChoiceTest`: spento; film; episodio con la lingua della serie; scelta del titolo e della serie che vincono; `ja`/`jpn`; «English» ignorato; traccia mancante; lettura fallita; niente salvato. Preferenza salvata senza il campo letta come spenta. `SettingsListsTest`, `WholeTextsTest`.

**Sulla TV.** Prima controllare in Jellyfin, nella modifica dei metadati di tre titoli, che la lingua originale ci sia; se manca, aggiornare i metadati. Film straniero con due lingue; serie straniera; titolo con audio già scelto a mano (non cambia); titolo senza dato (come prima).

## K. Volume notturno

> **Rimandata** (proprietario, 29 dicembre 2026) a una prova di ascolto sulla TV: non realizzarla prima.

**Esiste già.** Niente. Media3 1.11.1 permette di elaborare l'audio (`AudioProcessor`, da passare in `buildAudioSink` di `WholphinRenderersFactory`) ma non ha un compressore pronto. `DynamicsProcessing` di Android richiede la versione 9; la Fire TV Stick 4K di riferimento ha la 7.1. `LoudnessEnhancer` alza soltanto: non riduce i suoni forti. Di MPV l'app usa solo il ritardo dei sottotitoli: il suo codice è in una libreria a parte, e nel nostro repository non c'è modo di mettervi un filtro audio.

**File.**
- nuovo `P/util/audio/NightVolumeProcessor.kt`: estende `BaseAudioProcessor`
- `P/services/PlayerFactory.kt`: `WholphinRenderersFactory.buildAudioSink`, solo per il video
- `PlaybackViewModel.kt`, `PlaybackDialog.kt`, `personal/PlayerPanels.kt`; `personal_strings.xml` nelle due lingue

**Comportamento esatto.**
1. Interruttore «Volume notturno» in Altro del player. Effetto immediato, senza fermare il video.
2. Riduce i picchi (soglia, rapporto, attacco rapido, rilascio lento) con lo stesso guadagno su tutti i canali, recupera un po' di volume e un limitatore impedisce la distorsione. Con 5.1 o 7.1 in PCM alza di poco il canale centrale, dove stanno i dialoghi. In stereo la voce non è separabile: si riduce solo la differenza tra forte e piano.
3. Spento, l'audio passa **identico, bit per bit**. L'elaboratore resta inserito ma non attivo.
4. **Non disponibile** (riga `enabled = false` con la spiegazione sotto) in questi casi:
   - audio diretto alla soundbar o al televisore: «L'audio va direttamente alla soundbar: usa la sua modalità notte»;
   - MPV: «Non disponibile con questo player».
5. Dura fino all'uscita dal player, anche tra gli episodi; non si salva.

**Casi limite.**
- Non forzare **mai** la decodifica per rendere possibile l'effetto: si perderebbe Dolby Atmos o il surround. Nessun cambio di traccia, nessuna conversione chiesta al server.
- Riconoscere l'audio diretto: oggi il menu usa `currentPlayback.audioDecoder == null` per disattivare la velocità. Va bene come partenza, ma verificare anche il formato di uscita dell'`AudioSink`: con la decodifica in offload o in tunneling gli elaboratori non lavorano. Il tunneling è un'impostazione sperimentale: se acceso, non disponibile.
- Il tipo di audio può cambiare tra un episodio e l'altro o cambiando traccia: la riga si aggiorna, l'interruttore resta com'era e riprende effetto quando può.
- PCM a 16 bit e in virgola mobile, mono, stereo, 5.1, 7.1; l'ordine dei canali va letto dal formato, non supposto. Formato non previsto: passa invariato.
- Fluidità: nessuna memoria allocata a ogni blocco. Misurare fotogrammi persi e temperatura con un 4K HDR.
- Audio e video restano allineati: niente ritardo oltre pochi millisecondi (guardare avanti al massimo 5 ms).
- La musica (`createAudioPlayer`) non cambia.
- `WholphinRenderersFactory` è avvolto da `AssRenderersFactory` quando i sottotitoli ASS usano libass: controllare che l'uscita audio resti la nostra.

**PR.** Nessuna.

**Test.** Sull'elaboratore, con campioni finti: spento identico, picchi ridotti, parti piane non abbassate, nessun campione oltre il massimo, tutti i formati, salto che azzera lo stato. Menu: riga disponibile, con audio diretto, con MPV.

**Sulla TV.** Una scena con esplosioni e dialoghi: AAC stereo, 5.1 decodificato, Dolby diretto alla soundbar (voce non disponibile e suono invariato). Dieci minuti di 4K HDR con l'effetto acceso: nessuno scatto e labiale giusto.

## L. Continua a guardare: una voce per serie

> **Realizzata il 30 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 19). Non provata sulla TV. Fatti i punti 1, 2, 3 e 5; le due righe separate non cambiano. Se sotto il focus cambia episodio, la scheda è cercata ancora per id dell'episodio: se non c'è più, il focus resta nella stessa posizione, che può essere di un'altra serie.

**Esiste già.** Con «Nuova interfaccia» `HomeDataService.fetchDataForRow` applica `onePerSeries()` (`services/personal/SeriesGrouping.kt`) alle tre righe:
- **Continua a guardare e Prossimi insieme** (`ContinueWatchingCombined`, la riga predefinita della Home): `LatestNextUpService.buildCombined` ordina per data e resta l'elemento più recente di ogni serie, da riprendere o prossimo. È la regola chiesta;
- **Continua a guardare** (`ContinueWatching`): solo gli episodi iniziati, uno per serie;
- **Prossimi episodi** (`NextUp`): uno per serie.

**Che cosa manca davvero.**
1. Chi tiene le due righe **separate** può vedere la stessa serie in entrambe, se l'episodio iniziato non è quello che il server considera il prossimo.
2. La riga unita chiede `limit` episodi da riprendere: se molti sono della stessa serie, resta più corta del dovuto. La riga separata ne chiede già il doppio.
3. La riga «Continua a guardare» della schermata iniziale di Android TV (`TvProviderWorker.getPotentialItems`) può mostrare due episodi iniziati della stessa serie.
4. Interfaccia originale: non raggruppa. Resta com'è, la regola è della nuova.

**File.** `HomeDataService.kt`, `LatestNextUpService.kt` (solo se serve), `P/services/tvprovider/TvProviderWorker.kt`. È la sola eccezione alla regola «righe della Home da non toccare», autorizzata dal proprietario il 29 dicembre 2026.

**Comportamento esatto.**
1. Riga unita: una scheda per serie. Vince l'elemento con la data di visione più recente; a parità o senza date vince quello da riprendere. Un episodio lasciato a metà mesi fa **non** vince su una serie poi continuata.
2. Riga unita: chiedere al server `limit * 2` da riprendere quando si raggruppa, poi `take(limit)`.
3. Riga di Android TV: stesso `onePerSeries()`, dopo `buildCombined`, solo con «Nuova interfaccia».
4. Righe separate: vedi la domanda al proprietario. Senza risposta non cambiarle.
5. Film: stesso elenco, stesso ordine, nessuna perdita. `seriesKey` di un film è il suo id.

**Da chiedere prima al proprietario.** Usa la riga unita o le due separate? Se separate, vuole che diventino una? Esiste già il modo: Impostazioni della Home, «Combina Continua a Guardare & Prossimo Episodio». Proposta: usare quello, senza cambiare le righe da soli.

**Casi limite.**
- «Vedi altro» passa dalla stessa `fetchDataForRow`: controllare che resti raggruppato e che `showViewMore`, calcolato sul numero di schede, compaia ancora.
- «Togli da Continua a guardare» sull'unica scheda di una serie può far comparire un altro suo episodio lasciato a metà: è giusto, ma va provato.
- Riguardare una serie (`enableRewatchingNextUp`): il server può dare due prossimi per la stessa serie; ne resta uno.
- La stessa serie in due librerie ha due `seriesId`: due schede, come oggi.
- Il focus dopo l'aggiornamento della riga resta sulla stessa serie anche se l'episodio cambia: oggi si cerca per id dell'episodio. Verificare, senza rifare il meccanismo.

**PR.** Nessuna.

**Test.** `SeriesGroupingTest` ha già il caso base. Aggiungere: da riprendere più recente, prossimo più recente, stessa data, senza data, tre episodi iniziati della stessa serie con riga ancora piena, film tra le serie. Un test per `TvProviderWorker` solo se la parte si può isolare in una funzione.

**Sulla TV.** Lasciare a metà due episodi della stessa serie e finirne uno di un'altra: una scheda ciascuna, con l'episodio giusto. Film iniziati: tutti presenti. «Vedi altro» e «Togli».

## M. Sottotitoli che seguono l'audio

> **Realizzata il 30 dicembre 2026**, passo 1 e passo 2 (`PERSONAL_CHANGES.md`, voce 19), il passo 2 sul ramo `feature/sottotitoli-seguono-audio`, **da controllare prima di unirlo**. Non provata sulla TV. Precisazioni: (a) se il video non ha più la traccia di partenza (episodio successivo), tornando a quella lingua decide la tabella, con lo stato di partenza; (b) se l'audio in uso è già quello di partenza, la partenza ricordata è superata e si riparte da ciò che si vede; (c) anche una scelta di sottotitoli dalla scheda del titolo o dalla ricerca cancella la partenza. **Limite**: se la regola spegne i sottotitoli, negli episodi successivi restano spenti anche dove i forzati esistono, come dal pannello.

**Esiste già.** `PlaybackViewModel.changeAudioStream` salva l'audio e chiama `changeStreams` con i sottotitoli in uso; solo «Solo forzati» viene ricalcolato sulla nuova lingua. `changeSubtitleStream` ricorda (`rememberSubtitles`) e salva (`saveTrackSelection`). `isForcedOrSigns` riconosce i forzati, `sameLanguage` le sigle equivalenti.

**File.**
- *Passo 1*: `WholphinDataStore.proto`, `AppPreference.kt`, `personal_strings.xml` nelle due lingue, nuovo `P/services/SubtitlesAfterAudio.kt` (funzioni pure) con i suoi test
- *Passo 2*: `PlaybackViewModel.kt` (`changeAudioStream`, `changeSubtitleStream`, `toggleSubtitles`), `P/data/ItemPlaybackRepository.kt` (salvare le due scelte insieme), `P/services/SavedTracks.kt` (chiave nuova)

**Impostazioni.** In `PlaybackPreferences`:
- `AudioChangeSubtitles subtitles_after_audio_change = 102`, enum nuovo: `FOLLOW_AUDIO = 0` (predefinita), `PREFERRED_LANGUAGE = 1`, `UNCHANGED = 2`. Zero è il predefinito: al primo cambio di audio chi aggiorna **nota la differenza**: è voluto dal proprietario e va scritto nel rapporto.
- `bool full_subtitles_after_audio_change = 103`, spento.
- Testi: «Quando cambio la lingua dell'audio, i sottotitoli» → «Seguono l'audio», «Usano la lingua preferita», «Non cambiano». Interruttore «Attiva i sottotitoli completi anche se erano spenti», visibile solo con le prime due (`ConditionalPreferences`).
- La lingua preferita si legge con `getPreferredLanguage(SUBTITLE, …)`: è quella del profilo Jellyfin, a meno che nell'app non se ne sia scelta un'altra per quell'utente («Usa il profilo» è il predefinito). Così vale la stessa lingua che l'app usa all'avvio. Se è vuota, sotto l'opzione si legge «Nel profilo Jellyfin non è impostata una lingua per i sottotitoli: non cambia nulla», e così è.

**Comportamento esatto.** Si applica solo in `changeAudioStream`, cioè quando l'audio si cambia a mano, e solo se le due lingue sono **conosciute e diverse** per `sameLanguage`. Altrimenti il codice di oggi, senza differenze.

1. **Stato di prima**, uno tra tre: *completi* (traccia attiva non forzata), *forzati* (traccia per cui vale `isForcedOrSigns`, o scelta «Solo forzati»), *spenti*.
2. **Lingua stabilita**: quella del nuovo audio, o quella preferita del profilo.
3. **Risultato** nella lingua stabilita:

| Prima | Interruttore | Primo tentativo | Poi | Altrimenti |
|---|---|---|---|---|
| completi | qualsiasi | completi | forzati | spenti |
| forzati o spenti | spento | forzati | | spenti |
| forzati o spenti | acceso | completi | forzati | spenti |

4. Tra più tracce adatte: sigla identica prima di quella equivalente; poi, tra i completi, non per non udenti prima; poi predefinita; poi ordine del file. Una traccia senza lingua non vale come lingua stabilita.
5. **Partenza.** Al primo cambio si ricordano lingua dell'audio, stato e traccia (`TrackIdentity`) dei sottotitoli. Tornando a un audio di quella lingua, i sottotitoli tornano esattamente così, compreso «spenti» e «Solo forzati», senza passare dalla tabella. Poi la partenza si dimentica.
6. Cambi in fila (A, B, C): lo stato di prima è sempre quello della **partenza**, non quello calcolato per B. Con completi in A, solo forzati in B e completi in C, in C tornano completi.
7. **Scelta a mano dei sottotitoli nel frattempo** (pannello o tasto Sì/No): vince, la partenza si cancella, e il cambio successivo riparte da lì.
8. **Una sola richiesta**: si calcola tutto prima, si salvano audio e sottotitoli insieme, si aggiorna lo stato una volta e si chiama `changeStreams` una volta.
9. **Avviso breve**: «Audio: Inglese · Sottotitoli: forzati», oppure «completi» o «spenti»; se la lingua dei sottotitoli non è quella dell'audio, la dice («Sottotitoli: Italiano, forzati»). Stesso mezzo dell'avviso di sottotitolo mancante (`showToast`). Nessun avviso se la regola non si è applicata.
10. **Serie**: le scelte si salvano come quelle dal pannello (`saveTrackSelection`), quindi valgono per gli episodi successivi. La partenza si salva in `personal_saved_tracks` con la chiave nuova `before/<utente>/<serie o film>`: così il ritorno alla lingua di partenza funziona anche nell'episodio dopo o riaprendo il player. Room non cambia.

**Convivenza con il tasto Sì/No.** La regola automatica **non** chiama `rememberSubtitles`: la chiave `last/…` cambia solo per scelte a mano. Se la regola ha spento i sottotitoli e si preme Sì, tornano gli ultimi usati a mano, anche se in un'altra lingua. È una scelta a mano, quindi vale il punto 7.

**Casi limite.**
- `currentPlayback.subtitleIndex` contiene il numero già risolto: per sapere se era «Solo forzati» si guarda anche `currentItemPlayback` e la scelta della serie, come fa già `rememberSubtitles`. Estrarre quel calcolo e usarlo in entrambi.
- Risultato «forzati»: salvare la **traccia**, non `ONLY_FORCED`, che cerca prima nella lingua del profilo e darebbe un'altra lingua.
- Risultato «spenti»: si salva `TrackIndex.DISABLED`. Negli episodi successivi restano spenti anche se lì i forzati esistono: è come dal pannello, e la regola non si applica mai all'avvio. Scriverlo tra i limiti.
- Episodio successivo senza la traccia forzata salvata: decidono le regole normali dell'app, che possono mostrare i completi. Coprirlo con un test che fissa il comportamento; non cambiare `StreamChoiceService`.
- Traccia senza lingua: `saveTrackSelection` non aggiorna la scelta della serie (limite già noto).
- Due pressioni rapide: ignorare la seconda finché la prima non è finita, con lo stesso `subtitleJob` del tasto Sì/No.
- Sottotitolo esterno o video convertito: il video si ricarica una volta sola, come oggi cambiando audio.
- `changeStreams` può rinumerare le tracce: passare sempre i due numeri della stessa sorgente.
- Cambio di versione del file o di titolo: la partenza di un film non vale per un altro.
- Audio in lingua originale (J): scelto all'avvio, non è un cambio a mano.

**PR.** Nessuna nota.

**Test.** Uno per combinazione, sulle funzioni pure:
- 3 stati × 2 interruttori × 4 contenuti nella lingua stabilita (completi e forzati, solo completi, solo forzati, nessuno) = 24 casi, per «Seguono l'audio» e per «Usano la lingua preferita»: 48. Un solo test con una tabella dei risultati attesi scritta a mano, non ricavata dal codice;
- «Non cambiano»: i 3 stati restano;
- lingua preferita vuota; audio vecchio o nuovo senza lingua; stessa lingua con sigle diverse; traccia di segni senza la spunta «forzato»; solo sigla equivalente.

`PlaybackViewModelTests`: ritorno alla partenza dai 3 stati; A, B, C; scelta a mano nel mezzo dal pannello e dal tasto; una sola chiamata a `changeStreams` e due scelte salvate; `last/…` invariata; mai all'avvio; episodio successivo; episodio successivo e ritorno; doppia pressione. `SavedTracksTest`: la chiave nuova non altera le altre. `TestTrackSelection` e `TestSeriesTrackChoice` devono passare **senza modificarli**. `SettingsListsTest`, `WholeTextsTest`.

**Sulla TV.** Film con due lingue, completi e forzati in entrambe. Italiano senza sottotitoli → inglese: forzati inglesi; ritorno: spenti. Ripetere partendo da completi. Scegliere un sottotitolo nel mezzo e tornare: resta. Episodio successivo. Tasto Sì/No dopo un cambio. Le tre scelte e l'interruttore. Con MPV e con un sottotitolo esterno.

## N. Sottotitoli tornando indietro

> **Realizzata il 30 dicembre 2026, estesa il 31** (`PERSONAL_CHANGES.md`, voce 26, che fa fede): ora anche MPV, file esterni e video convertito. La scheda qui sotto descrive la prima versione. Ogni nuovo tasto o comando che può tornare indietro deve usare `jumpTo` o `seekBack`, altrimenti con MPV il salto non si vede. Non provata sulla TV.

**Esiste già.** Il tasto Sì/No (`toggleSubtitles`) trova la traccia da accendere con `subtitlesToTurnOn`. `changeStreamsDirectPlay` cambia traccia senza ricaricare, ma sta dentro `changeStreams`, che se non riesce **chiede al server**: qui non va usata.

**File.**
- `WholphinDataStore.proto`: bool `subtitles_on_rewind = 104` in `PlaybackPreferences`; `AppPreference.kt`; `personal_strings.xml` nelle due lingue
- nuovo `P/ui/playback/personal/RewindSubtitles.kt`: punto di arrivo e stato
- `PlaybackViewModel.kt`: `onPositionDiscontinuity`, stato; `PlaybackPage.kt`: `subtitleVisible`

**Comportamento esatto.**
1. Spento di base. Acceso, agisce solo se i sottotitoli sono **spenti** e il video è in riproduzione diretta.
2. Un salto indietro si riconosce in un punto solo, `Player.Listener.onPositionDiscontinuity` con motivo `SEEK` e posizione nuova minore della vecchia: copre tasti, Play/Pausa con sinistra, scorrimento veloce, capitoli e comandi remoti. Restano esclusi i salti sotto 2 secondi e il piccolo ritorno di `SkipBackOnResume` quando si riprende dalla pausa: quest'ultimo va segnalato da chi lo fa.
3. **Punto di partenza**: la posizione da cui si è saltato. Saltando indietro ancora, resta la più avanzata.
4. Traccia: quella che accenderebbe il tasto Sì/No, senza aprire il pannello. Se è esterna, non supportata o non c'è: **non fa nulla**.
5. Si accende con `TrackSelectionUtils.createTrackSelections` e `player.trackSelectionParameters`, senza passare da `changeStreams`. Se `bothSelected` è falso, non fa nulla.
6. **Non si salva niente**: né la scelta del titolo, né della serie, né `last/…`; `currentPlayback.subtitleIndex` resta spento. Uno stato a parte (`rewindSubtitle`) serve solo a disegnarli: `subtitleVisible` oggi richiede `subtitleIndexEnabled`.
7. Quando la posizione raggiunge il punto di partenza si spengono, rimettendo i parametri com'erano. Lo stesso subito, se si salta avanti oltre quel punto, si cambia titolo, audio o sottotitoli, si apre Up Next.

**Casi limite.**
- Un salto in avanti che resta prima del punto di partenza non spegne niente.
- Il tasto Sì/No premuto mentre sono accesi così: per l'app sono spenti, quindi li accende davvero, e restano.
- Il pannello Sottotitoli mostra «Nessuno» selezionato: giusto, la scelta è quella.
- Media3, accendendo una traccia, può dover rileggere un pezzo di file. Un salto indietro lo fa già: accendere **nello stesso momento** del salto, non dopo. Se sulla TV si vede un'attesa in più rispetto al salto di oggi, fermarsi e dirlo.
- Salto indietro di mezz'ora: restano accesi per mezz'ora. È quanto chiesto.
- Sottotitoli forzati attivi: non sono «spenti», quindi non fa nulla.
- MPV: funziona solo se cambia traccia senza ricaricare; da verificare, altrimenti escluderlo.
- Con libass le righe ASS non passano da `SubtitleView`: verificare che si accendano e si spengano.
- Il controllo della posizione usa un giro ogni 250 ms, attivo solo mentre sono accesi.

**PR.** Nessuna.

**Test.** Stato puro: un salto, due salti, avanti prima e oltre il punto, sotto 2 secondi. `PlaybackViewModelTests`: niente salvato e `changeStreams` mai chiamata; traccia esterna, video convertito, sottotitoli già accesi, cambio di titolo, tasto Sì/No nel mezzo. `SettingsListsTest`, `WholeTextsTest`.

**Sulla TV.** Film con sottotitoli interni, spenti: 10 secondi indietro, compaiono e spariscono al punto giusto, senza attese in più. Tre pressioni. Scorrimento veloce. Uscire e rientrare: ancora spenti. Con un sottotitolo solo esterno: non succede niente.

## O. Niente spoiler

> **Passo 1 realizzato il 30 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 19). **Passo 2 (player) realizzato**: Up Next, coda, titolo nei controlli e sessione multimediale; la schermata di pausa mostra solo serie o logo, niente da nascondere. **Passo 3 realizzato**: l'elenco delle schermate fatte ed escluse è in `PERSONAL_CHANGES.md`, voce 19. Non provato sulla TV né con un server vero.
>
> **Deciso dal proprietario**: un episodio iniziato ma non visto resta nascosto.

**Esiste già.** Il server sa sfocare: le immagini accettano `blur`, e nel codice di Jellyfin 12.4 è ancora applicato (`SkiaEncoder`, `CreateBlur`). `ImageUrlService.getItemImageUrl(itemId, …)` ha già il parametro; la versione che riceve un `BaseItem` no. `Modifier.blur` di Compose non fa nulla sotto Android 12: **non usarlo**.

**Metodo.** Chiedere al server l'immagine già sfocata. È il più leggero: la TV riceve un'immagine normale, senza calcoli né memoria in più, su ogni versione di Android. Chiederla anche piccola (altezza al massimo 180 px) e lasciarla ingrandire: scarica meno. Valore di partenza `blur = 20`; provarlo a occhio. L'indirizzo è diverso da quello normale, quindi la cache delle immagini non li confonde.

**File.**
- `WholphinDataStore.proto`, in `InterfacePreferences`: `bool hide_spoilers = 103`, `bool hide_spoiler_titles = 104`; `AppPreference.kt`; `personal_strings.xml` nelle due lingue
- nuovo `P/ui/util/Spoilers.kt`: la regola in un posto solo, con un `CompositionLocal` per le schermate
- `P/services/ImageUrlService.kt`: `blur` nella versione con `BaseItem`
- le schermate qui sotto

**Regola.** È uno spoiler un **episodio non segnato come visto** (`type == EPISODE` e `played == false`), anche se iniziato. Mai film, stagioni e serie. Con «Niente spoiler» acceso:
- immagine **dell'episodio** sfocata; locandina, sfondo e logo della serie restano nitidi (con `useSeriesForPrimary` l'immagine è già della serie: non sfocarla);
- trama nascosta: al suo posto niente, senza riga vuota né testo di avviso; dove la trama è tutto il contenuto, «Trama nascosta»;
- con «Nascondi anche i titoli» (visibile solo con il primo acceso): «Episodio 4», dove serve con la stagione; senza numero, «Episodio».

**Passo 1. Regola, impostazioni, serie e Home nuove.** `ui/redesign/EpisodeRow.kt`, `SeriesContent.kt`, `home/StoryRow.kt`, `home/FocusedStory.kt`, `home/FeaturedBand.kt`; dettagli dell'episodio `ui/data/ItemDetailsDialogInfo.kt`.

**Passo 2. Player.** Up Next (`nextUpImage`, `description` e titolo in `PlaybackPage.kt`), coda (`QueueList` in `PlayerPanels.kt`), schermata di pausa (`PauseScreen.kt`), titolo e dati per la sessione multimediale (`CurrentMediaInfo.kt`). L'espansione di Up Next usa la stessa immagine: riceve quella sfocata e **non va modificata**. Capitoli e anteprime di scorrimento restano nitidi: servono a orientarsi nel video che si sta guardando.

**Passo 3. Tutto il resto.** Librerie, ricerca, persone, raccolte e playlist della nuova interfaccia (`library/`, `search/SearchCards.kt`, `person/`, `CollectionRows.kt`); interfaccia originale (`ItemCardImage.kt`, `BannerCard.kt`, `GridCard.kt`, `FocusedEpisodeHeader.kt`, `EpisodeDetailsHeader.kt`, `HomePage.kt`); schermata iniziale di Android TV (`TvProviderWorker.kt`); salvaschermo, se mostra episodi. Per non dimenticarne:
```bash
grep -rnE 'overview|getItemImageUrl|imageUrlOverride|rememberImageUrl' app/src/main/java --include=*.kt
```
Scrivere nel rapporto l'elenco dei punti trovati, uno per uno: fatto, o perché no.

**Casi limite.**
- Segnato visto (anche da G o dal menu): alla rilettura dell'elemento immagine, trama e titolo tornano. L'URL va calcolato con `remember` anche su `played` e sull'impostazione.
- `imageUrlOverride` ha un indirizzo già pronto: per un episodio non visto non usarlo.
- Elementi senza `userData`: valgono come non visti. Verificare però che le richieste leggere (`SlimItemFields`, `QueueItemFields`) portino lo stato di visione, o si sfocherebbe tutto.
- Sfondo a tutto schermo: per un episodio è di solito quello della serie; se l'indirizzo è dell'episodio, sfocarlo.
- Descrizioni per l'accessibilità: non devono dire il titolo nascosto.
- Server che ignora `blur`: l'immagine arriverebbe nitida. Le versioni diverse dalla 12.4 non sono state verificate; con l'altezza ridotta resta almeno poco leggibile.
- Prima visualizzazione: il server crea una seconda versione di ogni immagine. La riga può riempirsi più lentamente la prima volta.
- La ricerca trova un episodio per titolo: il titolo resta nascosto nel risultato.
- Il testo libero della trama della **serie** non è toccato.

**PR.** Nessuna nota.

**Test.** La regola: visto, non visto, iniziato, film, serie, senza `userData`, senza numero. Un test per ogni passo che disegna una schermata con un episodio visto e uno non visto e controlla che trama e titolo del secondo non ci siano e che il suo indirizzo contenga `blur`. Impostazione spenta: indirizzi identici a oggi. `SettingsListsTest`, `WholeTextsTest`.

**Sulla TV.** Serie a metà: scheda, Home, Up Next, coda, pausa, ricerca, dettagli. Segnare visto un episodio e tornare: nitido. Fluidità della riga degli episodi come prima. Riprovare con i titoli nascosti e con l'interfaccia originale.

---

## Perché quest'ordine

*Prime schede (A–F, concluse).* **B** e **A** erano piccole e isolate; **D** lavorava su `SavedTracks`, che **C** ha poi modificato; **E** riusa le sigle di C. **F** è esclusa.

*Nuove schede (G–O).*
1. **L** è quasi tutta fatta: basta una verifica e una risposta del proprietario.
2. **G** è piccola e tocca `playNextUp`, che I e H usano.
3. **I** divide in tre la decisione «parte da solo»; **H** aggiunge a quella stessa decisione la fine dell'episodio. Nell'ordine opposto si scriverebbe due volte.
4. **J** tocca solo la scelta all'avvio.
5. **M** cambia il cambio di traccia a video aperto; **N** si appoggia al risultato e va dopo.
6. **O** tocca molte schermate ma nessuna logica: può andare in qualunque momento, meglio da sola.
7. **K** per ultima, solo dopo una prova di ascolto.

**Numeri dei campi già assegnati a queste schede**: `PlaybackPreferences` 101 (J), 102 e 103 (M), 104 (N); `InterfacePreferences` 103 e 104 (O). In uso prima: `PlaybackPreferences` 100, `InterfacePreferences` 100–102. Se una scheda non si realizza, il suo numero resta libero ma non va dato a un'altra.

## Copertine senza scritte e contenuti in evidenza che cambiano

- Una pagina nuova con la storia in alto (titolo della copertina con il focus) usa sole copertine: `coverOnly` di `EntryCard`/`LibraryCard`, o `showLabels = false` con `description` per il lettore dello schermo.
- Un nuovo modo di estrarre i titoli in evidenza passa da `FeaturedTitles.draw`, che applica la rotazione; quando cambiarli lo decide `FeaturedRefresh`, solo all'ingresso nella Home o all'apertura dell'app.

## Lingue

Per confrontare o nominare una lingua usare solo `util/LanguageCodes.kt` (`sameLanguage`, `languageName`, `languageOptions`); per chiedere titoli al server, `languageSpellings`. Non affidarsi alle tabelle di `Locale` di Android.
