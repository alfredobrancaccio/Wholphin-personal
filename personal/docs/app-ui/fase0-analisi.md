# Fase 0: analisi del redesign dell'interfaccia

> Documento storico, pubblicato senza modifiche al testo. Il mandato è stato poi aggiornato (capsule con i soli comandi disponibili, misure delle schede dell'app): ciò che è stato fatto dopo è nel [rapporto di fase 1](fase1.md).

23 dicembre 2026. Ramo `feature/app-ui-redesign` (locale, da `cb6346cd`). Nessun file del progetto modificato, nessun commit o push, nessuna build.

Riferimenti: mandato e prototipo "Wholphin-personal: una sola app" (artifact, versione `1798037782-ee59`).
Percorsi relativi a `app/src/main/java/com/github/damontecres/wholphin/`.

## 0. Da decidere o sapere subito

1. **`docs/PLAYBACK_UI.md` e `docs/DESIGN_SYSTEM.md` non esistono in questo ambiente.** Non sono nel repository (`docs/` è in `.gitignore`). Vanno cercati sul computer o nell'ambiente dove sono stati scritti, prima che venga eliminato. Poi conviene tracciarli.
2. **Conflitto sul ramo.** Questa sessione cloud è configurata per lavorare e pubblicare su `claude/inspiring-brahmagupta-h12x75` e propone firme dell'agente nei commit. `CLAUDE.md`, `AGENTS.md` e il mandato chiedono `feature/<argomento>`, identità del proprietario e nessuna attribuzione. Seguo le regole del progetto: `feature/app-ui-redesign`. Il contenitore è temporaneo, quindi per conservare il lavoro servirà l'autorizzazione a commit e push.
3. **Proposta per `CLAUDE.md`** (non applicata): sostituire «destinata esclusivamente all'uso del proprietario su Fire TV» con «un fork di Wholphin per Android TV, provato dal proprietario su Fire TV e pensato per funzionare con qualunque server Jellyfin: nessun nome, server o libreria nel codice».
4. Il prototipo non è allegato al repository ed è visibile solo al proprietario.

## 1. Dove mandato o prototipo contraddicono il codice

Per queste parti serve una decisione di design prima di implementarle.

| # | Il mandato o il prototipo dice | Il codice dice | Conseguenza e proposta | Fase |
|---|---|---|---|---|
| C1 | La forma dice cosa fa OK: orizzontale riproduce, verticale apre | La forma delle schede in Home e Librerie è un'impostazione (`HomeRowViewOptions`, `ViewOptions`). Di default in Home sono tutte verticali (172 dp), anche Continua a guardare (`data/model/HomeRowConfig.kt`) | La regola non può valere senza togliere un'impostazione. Proposta: l'azione resta quella di oggi (`clickToPlay` solo nelle righe Continua a guardare e Next Up), la forma è un suggerimento, non una garanzia | 1, 4 |
| C2 | Schede 180×102 e 105×158, spazio 12 | Altezza, spazio e proporzioni sono configurabili per riga e già salvati (default 172 e 16) | Le nuove misure possono valere solo come nuovi valori predefiniti; chi ha già configurato la Home non li vede | 1, 4 |
| C3 | Griglia 113×170 (7 colonne); il prototipo dice che 7 è il predefinito | Il predefinito è **6** colonne, spazio 16 (`ui/components/ViewOptionsDialog.kt`) | Scegliere se cambiare il predefinito | 5 |
| C4 | Titolo del contenuto con focus sopra la griglia; fondale a tutto schermo | Sono due impostazioni, `showDetails` e `showBackdrop`, entrambe **spente** di default | Se il titolo è sempre visibile, `showDetails` cambia significato. Proposta: rispettarle entrambe | 5 |
| C5 | "Menu al passaggio del focus" da rispettare | `NavDrawerSwitchOnFocus` è **disattivato upstream** (`preferences/AppPreference.kt`, riga commentata) e `NavDrawer` non lo legge | Niente da preservare oltre al valore salvato. Non va riattivato senza richiesta | 4 |
| C6 | `BackdropService` attende 500 ms solo per i colori | A ogni focus azzera subito `imageUrl` e lo reimposta dopo 500 ms: anche l'immagine è ritardata, ma **nel frattempo sparisce** | Il rischio è il lampeggio a vuoto durante lo scorrimento. Il nuovo fondale deve tenere l'immagine precedente | 1, 2 |
| C7 | Fondale a tutto schermo nei tre stili | `ui/nav/Backdrop.kt` disegna l'immagine al 70% × 70% in alto a destra | Serve un nuovo composable di fondale; il servizio si può riusare | 1 |
| C8 | La scheda serie parla della serie quando il focus è sui comandi | Oggi nella pagina episodi i comandi agiscono sull'**episodio** (Riprendi, Ricomincia, Versione, Visto, Preferito, Elimina, Altro) | Salendo dalla striscia i comandi diventano quelli della serie: le azioni sull'episodio restano solo con OK tenuto premuto. Confermare | 3 |
| C9 | Il prototipo non ha una trama selezionabile | Film, serie ed episodio aprono con OK sulla trama la finestra con trama completa e informazioni | Sparirebbe una funzione. Proposta: trama selezionabile, oppure voce "Informazioni" in Altro | 2, 3 |
| C10 | Stagioni come schede di testo | Oggi la pagina serie ha le locandine di stagione con episodi non visti e menu con OK tenuto premuto. `TabRow` non gestisce la pressione lunga | Si perdono locandina e conteggio; il menu di stagione va aggiunto alle nuove schede | 3 |
| C11 | Riprendi serie con "S2 E6" | Il prossimo episodio viene chiesto al server solo al momento del clic (`SeriesViewModel.playNextUp`) | Va caricato prima, con modifica al ViewModel. Senza dato: solo "Riproduci" | 3 |
| C12 | Scopri: Richiedi, Richiesto, In arrivo, Riproduci | Sette stati Seerr (`UNKNOWN, PENDING, PROCESSING, PARTIALLY_AVAILABLE, AVAILABLE, DELETED, BLOCKLISTED`), più Annulla richiesta e Lista esclusi secondo i permessi; "parziale" ha due tasti. Il menu Altro è **commentato** | Servono le regole per tutti gli stati. Distinguere Richiesto da In arrivo dà un significato nuovo a PENDING e PROCESSING. Altro in Scopri sarebbe nuovo | 6 |
| C13 | Home: contenuto in evidenza e comandi | Non esiste una fonte "in evidenza", e la Home non ha comandi | Proposta: in evidenza = primo elemento della prima riga. Definire Riprendi per generi, studi, canali, persone, raccolte e "Vedi altro" | 4 |
| C14 | Menu con le stesse voci | Oggi "Altro" è una voce che si espande e si richiude; il prototipo la mostra come sezione sempre aperta. "In riproduzione" compare solo con musica attiva | Proposta: mantenerla espandibile | 4 |
| C15 | Capsule del player per i comandi | `CapsuleControl` non ha lo stato disabilitato né la pressione lunga. Oggi Trailer resta visibile ma spento se non ce ne sono, e in Scopri più tasti sono spenti per permessi | **Componente non riutilizzabile così com'è.** Proposta: parametro `enabled` opzionale, predefinito `true`, senza cambiare la resa del player. Chiedo l'approvazione | 1 |

## 2. Inventario di funzioni, azioni e condizioni

### 2.1 Scheda film (`ui/detail/movie/MovieDetails.kt`, `ui/components/PlayButtons.kt`)

| Elemento | Condizione |
|---|---|
| Riprendi o Riproduci | sempre; Riprendi se posizione > 0 |
| Ricomincia | posizione > 0 |
| Versione | più di una sorgente |
| Visto, Preferito, Altro | sempre |
| Trailer (uno, elenco, o spento) | sempre; app scelta da `trailerApp` |
| Elimina con conferma | `canDelete` (impostazione gestione media e permesso del server) |
| Trama con finestra informazioni | se c'è la trama; percorso del file solo per amministratori |
| Righe: persone, capitoli, extra, collezioni, simili, Scopri | solo con contenuto |
| Pressione lunga su persona o scheda | menu contestuale |
| Musica a tema | secondo impostazione; si ferma uscendo |

La stessa pagina serve anche `VIDEO` e `MUSIC_VIDEO`.

### 2.2 Serie (`ui/detail/series/`)

**Pagina serie:** Riproduci (prossimo episodio), Casuale, Visto su tutta la serie con conferma, Preferito, Trailer, Elimina (permesso), Vai a Scopri (se la serie esiste su Seerr). Righe: stagioni, persone, extra, collezioni, simili, Scopri. Pressione lunga su stagione: vai, riproduci, casuale, visto, altro del menu contestuale, elimina (permesso).

**Pagina episodi:** schede di stagione, trama e dati dell'episodio, striscia (OK riproduce da dove era; tasto Play uguale; OK lungo menu), comandi sull'episodio, cast e troupe, ospiti, extra di stagione, ricordo di stagione ed episodio, scelte di tracce e versione.

`Destination.SeriesOverview` è usata da `BaseItem.destination()` e da `services/IntentService.kt`: la pagina unita deve accettare stagione ed episodio iniziali. `EpisodeDetails.kt` serve solo con «Nuova interfaccia» spenta: con quella accesa un episodio si apre sempre nella scheda della sua serie o, se non ne ha una, in `MovieScreen`; una stagione aperta da sola va nella scheda della serie (`ui/redesign/SeriesPlace.kt`, decisione del proprietario del 28 dicembre 2026).

### 2.3 Menu contestuale (`ui/components/ContextMenu.kt`)

| Azione | Condizione |
|---|---|
| Vai a | `showGoTo`, non per le canzoni |
| Riprendi e Ricomincia, oppure Riproduci | tipo riproducibile |
| Casuale | tipo mescolabile |
| Scegli audio | `showStreamChoices` e più di una traccia |
| Scegli sottotitoli | `showStreamChoices` e almeno una |
| Scegli versione | `showStreamChoices` e più sorgenti |
| Aggiungi alla coda | album o brano |
| Rimuovi dalla playlist | `showRemoveFromPlaylist` |
| Aggiungi a playlist | sempre |
| Elimina con conferma | `canDelete` |
| Togli da Continua a guardare | `canRemoveContinueWatching`, non visto, posizione > 0 |
| Togli da Prossimi episodi | `canRemoveNextUp`, episodio con serie |
| Visto, Preferito | sempre |
| Vai ad album, artista, serie | se l'ID esiste |
| Informazioni sul file | con sorgenti media |
| Azzera scelte delle tracce | `showStreamChoices` e scelte salvate |
| Riproduci con (motore o transcodifica) | tipo riproducibile |
| Invia informazioni al server | con sorgenti media |

Varianti separate: **persona** (vai, preferito), **musica** (riproduci, dopo, coda aggiungi o togli, playlist, elimina, preferito, album, artista), **coda** (riproduci, dopo, togli, album, artista).

### 2.4 Home (`ui/main/HomePage.kt`, `ui/main/settings/`)

- Righe configurabili: Continua a guardare, Next Up, le due unite, aggiunti di recente, usciti di recente, generi, studi, preferiti, registrazioni, programmi TV, canali TV, suggerimenti, per contenitore, ricerca per filtri, endpoint personalizzato.
- Per riga: altezza, spazio, adattamento, proporzioni, tipo immagine, titoli, immagine della serie, e le varianti per episodi.
- OK apre, salvo `clickToPlay` nelle righe Continua a guardare e Next Up. Tasto Play riproduce. OK lungo apre il menu.
- "Vedi altro", righe in caricamento o in errore, indicatore di aggiornamento, orologio, loghi.
- Editor Home: aggiungi, togli, riordina, regola, preset, salva e carica da server, web o plugin, elementi rimossi da Next Up.

### 2.5 Librerie (`ui/components/CollectionFolder*.kt`, `ui/detail/CardGrid.kt`)

- Schede: Film: Consigliati, Libreria, Collezioni, Generi. Serie: Consigliati, Libreria, Generi, Studi. Musica: Consigliati, Album, Artisti, Generi, Brani. Live TV: Guida, Programmazione DVR, cartelle delle registrazioni.
- Comandi: Ordina, Filtri, Vista, a sorpresa (dado), Riproduci e Casuale (solo dove `playEnabled`).
- Filtri: genere, visto, preferito, classificazione, tipo video, anno, decennio, voto, studio.
- Vista: disposizione (griglia, elenco, elenco denso), tipo immagine, proporzioni, dettagli, fondale, titoli, colonne, spazio, adattamento, origine artisti, ripristino.
- Telecomando: lettere (solo con ordine per nome), avanti e indietro veloce saltano pagina, tasto Play riproduce, **Back torna in cima** alla griglia, ultima scheda ricordata.

### 2.6 Scopri, ricerca, persone

- Scopri (`ui/discover/`, `ui/detail/discover/`): tendenze, film e serie, uscite, generi, richieste; filtri e ordine propri; schede film, serie e persona.
- Richiesta: 4K (se consentito), profilo qualità, cartella, stagioni singole o tutte.
- Ricerca (`ui/search/`): voce, libreria e Seerr, risultati combinati o separati, opzioni di vista.
- Persona (`ui/detail/PersonPage.kt`): biografia, date, luogo, preferito, film, serie, episodi, Scopri.

### 2.7 Menu (`ui/nav/NavDrawer.kt`, `services/NavDrawerService.kt`)

Utente e server (apre la scelta utente), In riproduzione (se c'è musica), Cerca, Home (se già in Home ricarica), librerie fissate e Scopri, Altro con le restanti, Impostazioni. Back in Home apre il menu, il secondo esce. Voce corrente evidenziata e ripristinata.

### 2.8 Impostazioni (`preferences/AppPreference.kt`)

| Gruppo | Voci |
|---|---|
| Interfaccia | accesso automatico, ultima scheda, musica a tema, stile sottotitoli, schede, tema, salvaschermo |
| Riproduzione | salto avanti e indietro, riavvolgimento alla ripresa |
| Next Up | momento, collezioni di film, avvio automatico, ritardo, protezione inattività |
| Profilo | PIN, Home, voci del menu, lingua, preferenze utente |
| Info e altro | versione; aggiornamento (solo se attivo, qui no); Seerr (se `DISCOVER_ENABLED`); avanzate |
| Avanzate: interfaccia | orologio, stile fondale, loghi, gestione media, indicatori, presentazione (durata, video) |
| Avanzate: riproduzione | pausa con un clic, timeout comandi, modalità cinema, adattamento, salti, risoluzione e bitrate massimi, frequenza e risoluzione, app trailer, debug |
| Motore | ExoPlayer, MPV, entrambi o esterno, con sottomenu condizionali |
| Avanzate: altro | Quick Connect, log e crash, cache, sperimentali (se attive), licenze |
| Live TV | intestazione, preferiti in testa, ordine per visti, colori |
| Salvaschermo | attivazione, ritardi, orologio, animazione, età, tipi, avvio, oscuramento |

Il redesign non ne tocca nessuna fino alla Fase 7.

**Profondità dell'inventario.** Letti per intero: Home, film, serie, menu, menu contestuale, componenti del player, fondale. Scorsi per punti chiave: librerie, Scopri, ricerca, persone, impostazioni. Live TV, musica, foto, playlist, raccolte, preferiti e configurazione andranno inventariati riga per riga all'inizio delle Fasi 5, 6 e 7.

## 3. Confronto con la mappa del prototipo

**Segnalate dal prototipo stesso come assenti o non disegnate:** extra, consigli Seerr, ospiti, pannelli Filtri, Ordina e Vista, editor Home, ricerca e persone, Live TV, musica e foto.

**Mancanti e non segnalate** (né nel prototipo né nelle fasi del mandato):

- raccolta (`ui/detail/collection/CollectionDetails.kt`)
- playlist (`PlaylistDetails.kt`, `PlaylistList.kt`)
- Preferiti (`FavoritesPage.kt`)
- griglie "Vedi altro" e filtrate (`HomeRowGrid.kt`, `ui/components/ItemGrid.kt`)
- registrazioni, album fotografico, scheda brano, In riproduzione
- finestra informazioni sul file, scelta di versione e tracce, conferme
- accesso, server, PIN, salvaschermo, licenze, debug

Proposta: raccolta, playlist, Preferiti e "Vedi altro" in Fase 5; il resto in Fase 7.

**Perse o cambiate nella versione navigabile:** trama e informazioni (C9), Casuale, Elimina e Vai a Scopri nella serie (vanno assegnati ad Altro, che oggi non esiste per la serie intera), extra, ospiti, tasti Play e avanzamento veloce, Back in cima alla griglia.

## 4. Componenti del player riutilizzabili

| Componente | Senza modifiche | Note |
|---|---|---|
| `PlayerTheme` | Sì | Colori di superficie e testo fissi, non seguono il tema; l'accento sì |
| `CircleButton`, `FloatingLabel` | Sì | Etichette lunghe sull'ultimo tasto possono uscire dallo schermo: da provare |
| `ControlsCapsule` | **No** | Manca lo stato disabilitato (C15). Accetta solo icone drawable: servono nuove `personal_ic_*` (cuore, occhio, trailer, versioni, altro, filtri, ordina, vista, riproduci tutto, casuale, sorpresa) |
| `PlayerPanel`, `PanelList` | Sì per Altro | Icone nello spazio `image`. Larghezza, posizione e velo li mette il chiamante |
| | **Da verificare** | Aperto con OK tenuto premuto, il rilascio potrebbe attivare la prima voce. `DialogPopup` oggi ha un'attesa apposita (`waitToLoad`); il pannello no |
| `PlayButton` | No, non serve | È solo play e pausa: Riprendi è un componente nuovo |
| `TimelineBar` | Non adatta a Riprendi | Altezza e traccia diverse dalla barra sul bordo |

## 5. File upstream da toccare

Strategia proposta: **schermate nuove in file nuovi**, scelte in `DestinationContent.kt`. Le pagine attuali restano intatte. Costo: le novità upstream su quelle pagine vanno riportate a mano. Vantaggio: la scelta sul punto 4 delle decisioni aperte (sostituire o attivare da impostazione) resta reversibile.

| File | Motivo | Rischio di conflitto | Fase |
|---|---|---|---|
| `ui/nav/DestinationContent.kt` | instradare le nuove schermate | basso-medio | 2–6 |
| `ui/nav/ApplicationContent.kt` | fondale a tutto schermo | medio | 2 |
| `ui/detail/series/SeriesViewModel.kt` | pagina unita e prossimo episodio | medio-alto | 3 |
| `ui/nav/NavDrawer.kt` | nuova presentazione del menu | **alto** | 4 |
| `ui/components/TimeDisplay.kt` | posizione dell'orologio | basso | 4 |
| `ui/components/CollectionFolderView.kt`, `ui/detail/CardGrid.kt` | librerie | **alto** | 5 |
| `ui/components/ContextMenu.kt` | riusare `buildContextMenuItems` (oggi privata) nel nuovo pannello | medio | 2 |
| `ui/playback/personal/ControlsCapsule.kt` | parametro `enabled` | basso, ma tocca il player | 1 |

`MovieDetails.kt`, `HomePage.kt` e le pagine serie restano intatte. Testi nuovi in `personal/res/`.

## 6. Parti non realizzabili come scritte, e dubbi tecnici

- **Sollevamento:** 130 dp va bene solo con schede alte fino a circa 185 dp. Oltre, va calcolato dall'altezza reale, come già dice il mandato.
- **Capsule e prima riga:** con comandi a 344 e riga a 412, l'etichetta sotto la capsule ha pochi dp di margine. Da provare con lingue e caratteri grandi.
- **Accento, contrasto misurato** (calcolo sui colori del tema, senza fondale). Per elementi non testuali il riferimento è 3:1.

  | Tema | Sullo sfondo | Sulla capsule |
  |---|---|---|
  | Viola | 2,1 | 1,4 |
  | Blu | 2,9 | 1,7 |
  | Blu intenso | 1,5 | 1,2 |
  | Marrone | 2,0 | 1,2 |
  | Verde | 3,1 | 2,1 |
  | Rosso | 2,9 | 1,6 |
  | Arancio | 7,0 | 4,1 |
  | OLED | 10,7 | 6,9 |

  Il problema non è solo del viola. Una tinta `#9A6BFF` darebbe circa 5:1 sullo sfondo viola. Proposta: un accento "leggibile" calcolato per le sole parti nuove e per il punto, senza cambiare i file dei temi. Da approvare con il ritocco 4.1.
- **Lettura da destra a sinistra:** la struttura va specchiata; la timeline del player resta da sinistra.
- **Prestazioni su AFTMM:** non verificabili qui. Niente dispositivo né video col telecomando da questo ambiente: posso produrre anteprime e schermate, la prova su Fire TV resta al proprietario.

## 7. Fase 1 proposta

In `ui/redesign/` (nuovo): misure e colori, testi, fondale a tutto schermo, Riprendi, schede, focus, pannello Altro, struttura con sollevamento. Solo anteprime, nessuna schermata sostituita.

Prima di iniziare servono: **C15** (capsule), **C1 e C2** (forma e misure delle schede) e la decisione aperta 1 (capsule o tasti separati). Le altre contraddizioni si possono decidere all'inizio della loro fase.

Prima della prima build vanno recuperati i tag upstream (`git fetch upstream --tags`), come da `CLAUDE.md`.
