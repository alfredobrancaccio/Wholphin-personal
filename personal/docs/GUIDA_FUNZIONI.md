# Guida per aggiungere funzioni

Per l'agente che realizza le funzioni A–F. Le regole stanno in [`CLAUDE.md`](../../CLAUDE.md), l'aspetto in [`DESIGN_SYSTEM.md`](DESIGN_SYSTEM.md), il player in [`PLAYBACK_UI.md`](PLAYBACK_UI.md): qui c'è solo ciò che serve per orientarsi. Verificata leggendo il codice il 29 dicembre 2026 (`e3e4b0e7b`). Lo stato di ogni funzione della parte 2 è scritto in cima alla sua scheda; nessuna è stata provata sulla TV.

`P/` = `app/src/main/java/com/github/damontecres/wholphin/`. I punti del codice sono indicati per nome, perché i numeri di riga cambiano.

**Ordine consigliato: B, F, A, D, C, E.** Una funzione alla volta, un commit ciascuna.

---

# Parte 1. Regole pratiche

## Componenti da riutilizzare

| Serve | Usare | Esempio reale |
|---|---|---|
| Tasto nella riga del player | `ActionKey` (`P/ui/redesign/ActionKey.kt`), disegnato da `NamedKeys` | `panelKeys()` in `P/ui/playback/overlay/PlaybackOverlay.kt` |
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
5. **Posizione.** Aggiungerla alla lista giusta in `AppPreference.kt` (`ExoPlayerSettings`, `SkipSegmentPreferences`, `advancedPreferences`…). La nuova interfaccia e l'originale leggono le stesse liste. `SettingsListsTest` controlla che mostrino le stesse righe.
6. **Testi.** Inglese in `personal/res/values/personal_strings.xml`, italiano in `personal/res/values-it/personal_strings.xml`, nomi `personal_…`. Non toccare gli `strings.xml` di upstream; riusare i testi che esistono già. La spiegazione dice che cosa cambia per chi guarda, in una frase. `summaryOn`/`summaryOff` servono solo se dicono più di «attivato/disattivato».

## Focus, telecomando, testi, fluidità

- **Focus**: PLAYBACK_UI «Focus» e «Pannelli». Il primo tasto della riga ha `left = FocusRequester.Cancel`, tutti hanno `up = focus.play`. Un pannello si apre sulla voce in uso e, chiudendosi, rende il focus al suo tasto. Non togliere mai dallo schermo l'elemento che ha il focus.
- **Telecomando**: PLAYBACK_UI «Telecomando a controlli nascosti»; DESIGN_SYSTEM «Tasto ☰». Se una voce ha un'azione con OK tenuto, dichiararla con `onLongClick`: ☰ la usa da sola.
- **Testi interi**: nelle impostazioni nessun `maxLines` e nessun «…». Li controlla `WholeTextsTest.kt`, in italiano e in inglese.
- **Fluidità**: la Fire TV ha poca memoria. Niente letture dal server o dal disco mentre si disegna o si sposta il focus, niente immagini grandi tenute in memoria, nessuna animazione nuova. DESIGN_SYSTEM «Righe e posizione verticale» e «Animazioni».
- **Caricamento**: finché il video non parte i tasti di salto sono fermi (`personal/SeekGate.kt`). Non aggirarlo.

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

Schema Room (`P/data/AppDatabase.kt`), numeri dei campi proto, `applicationId`, firma, `PERSONAL_REVISION`, icona e banner, barra senza pallino, transizioni e proporzioni di Up Next, valori predefiniti di Next Up, righe della Home, musica, Live TV, foto, ramo `feature/app-ui-stile-precedente`.

## Prima di consegnare

Controlli: regola «Controlli» di `CLAUDE.md` (test della parte toccata, una volta, a lavoro finito). Documenti: `PERSONAL_CHANGES.md` (nuova voce, con la condizione di rimozione se c'è una PR ufficiale), `UPSTREAM_SYNC.md`, la tabella di `PLAYBACK_UI.md` se cambia il player, una riga in [`PROVA_TV.md`](PROVA_TV.md). Il codice si pubblica solo con l'autorizzazione del proprietario.

---

# Parte 2. Schede

| | Funzione | Rischio | Adatta a Sonnet |
|---|---|---|---|
| A | Salto del riassunto | medio | sì, seguendo la regola scritta sotto |
| B | Riduci memoria video | basso | sì |
| C | Sigle della stessa lingua | **alto** | **solo il passo 1** |
| D | Sottotitoli sì/no | medio | sì, dopo una risposta del proprietario |
| E | Filtro per lingua | medio | sì, dopo la verifica sul server |
| F | Dimensione sottotitoli a immagine | basso | sì |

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

> **Passo 1 realizzato il 29 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 18). **Passo 2 da fare** (un altro agente): `StreamChoiceService` e `SavedTracks` non sono stati toccati per il confronto. Non provata sulla TV.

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

> **Realizzata il 29 dicembre 2026** (`PERSONAL_CHANGES.md`, voce 18); il proprietario ha deciso: per le serie vale per tutta la serie, per i film solo per il film. Non provata sulla TV.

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

---

## Perché quest'ordine

**B** e **F** sono piccole, isolate e servono a prendere pratica con impostazioni, proto e testi. **A** tocca solo il salto dei segmenti. **D** lavora su `SavedTracks`, che **C** poi modifica: farle nell'ordine opposto obbligherebbe a rivedere C. **E** viene per ultima perché riusa le sigle di C e dipende dal server.
