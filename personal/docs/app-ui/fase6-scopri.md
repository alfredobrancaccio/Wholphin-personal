> **Grafica superata: non usare come riferimento.**

# Fase 6: Scopri

24 dicembre 2026, ramo `feature/app-ui-redesign`. Vale solo con **Nuova interfaccia** accesa. Parte 1: schede e richieste (approvata, con i sei ritocchi). Parte 2: pagina principale di Scopri e «Mostra altro», in fondo.

# Parte 1: schede e richieste

## Inventario delle schermate di prima

Letto da `ui/detail/discover/`.

**Scheda film** (`DiscoverMovieDetails`): logo o titolo; data, durata, classificazione, voto del pubblico e della critica; generi; motto; trama (OK apre la finestra con trama e generi); regia; tasto di stato; Richiedi per i disponibili in parte; Annulla (solo se la richiesta si può annullare); Escludi (solo con il permesso, non sui già esclusi); Trailer; righe Persone, Simili, Consigliati. I dati del titolo si rileggono quando la pagina torna in primo piano.

**Scheda serie** (`DiscoverSeriesDetails`): le stesse cose per le serie; nessuna riga delle stagioni (sono nella finestra di richiesta); nessuna rilettura al ritorno.

**Pagina persona** (`DiscoverPersonPage`): nome e griglia dei titoli nell'ordine di Seerr, con la posizione ricordata.

**Richiesta** (`RequestMovieDialog`, `RequestSeasonsDialog`): 4K solo se si possono chiedere entrambe le qualità; profilo e cartella con il predefinito (e lo spazio libero) se Seerr li fornisce; per le serie stagioni singole e tutte insieme, con quelle disponibili bloccate.

**Permessi e condizioni**: richiesta (`canRequestMovies` / `canRequestTv`), gestione esclusi (`MANAGE_BLOCKLIST`), qualità normale e 4K (`requestEnabled`, `request4kEnabled`), annullamento (`canCancelRequest`), stato del titolo (`SeerrAvailability`).

## Funzioni prima e dopo

«Provata»: c'è un test con il telecomando simulato e dati di prova (`DiscoverTest`).

| Funzione | Prima | Ora | Provata |
|---|---|---|---|
| Richiedi (non richiesto, con permesso) | tasto, finestra | tasto principale, pannello | sì |
| Senza permesso | tasto disattivato | **Non disponibile**, tenue, raggiungibile | sì |
| In attesa / in lavorazione, film | tasto senza effetto | **Richiesto** / **In arrivo**, tenue | sì |
| In attesa / in lavorazione, serie | tasto senza effetto | stessi testi, **apre il pannello** (deciso nel mandato) | sì |
| Disponibile | Vai a | **Vai alla scheda** | sì |
| Disponibile in parte | Vai a + Richiedi | **Vai alla scheda** + tasto Richiedi | sì |
| Eliminato | tasto disattivato | **Non più disponibile**, tenue | sì |
| Escluso | «Blocklisted», toglie con permesso | **Escluso**, o **Togli dagli esclusi** con permesso | sì |
| Annulla richiesta | subito | **con conferma** | sì |
| Escludi | subito | **con conferma** | sì |
| Trailer | tasto | tasto squadrato, finestra se più d'uno | solo presenza e assenza |
| Trama completa | OK sulla trama | ↑ dai comandi, OK | no |
| Persone, simili, consigliati, apertura | righe | righe, stesso ordine, solo se hanno contenuto | sì |
| Indicatori di stato sulle schede | sì | sì | solo nelle schermate |
| Ritorno alla stessa scheda | sì | sì | sì |
| Pagina persona: ordine, apertura, posizione | sì | griglia di `LibraryGrid`, 6 colonne | sì |
| 4K, profilo, cartella, spazio libero | finestra | pannello | sì |
| Stagioni, tutte le stagioni, già disponibili | finestra | pannello, con stato e numero di episodi | sì |
| Invio fallito | messaggio, stato di prima | invariato (lo gestisce il ViewModel) | solo il ritorno allo stato di prima |

## Scelte

- **Niente da scegliere, una sola qualità**: senza profili né cartelle la richiesta parte subito al primo OK, senza pannello, come fa la finestra di prima (confermato dal proprietario).
- **Richiedi sui disponibili in parte** non controlla il permesso, come oggi.
- **Data**: nel formato della lingua dell'utente, come nella pagina persona; se non si legge resta com'è.
- **Uscita dal pannello**: Indietro e ← chiudono un livello; una pressione tenuta ne chiude uno solo; il focus torna sul tasto che l'ha aperto, o sul principale se quel tasto non c'è più.
- **Righe in ritardo**: se una riga arriva sopra le altre mentre il focus è sui comandi, resta in ordine e non finisce fuori vista; se il focus è su una riga, non si sposta.
- **Seerr lento**: dopo 8 secondi compare un messaggio; la pagina tiene il focus e Indietro funziona.
- **Immagini**: i manifesti TMDB sono chiesti nella misura più vicina alla scheda (mai l'originale).
- **Margini**: le schede hanno tutta la larghezza (`MainMenuScaffold`) e usano `LocalStartMargin` come la scheda film.

## File

Nuovi, in `ui/redesign/discover/`: `DiscoverRoutes` (pagina nuova o di prima), `DiscoverScreens` (dati dai ViewModel esistenti), `DiscoverContent` (scheda), `DiscoverCards`, `DiscoverPanels`, `DiscoverPersonScreen`, `DiscoverStatus` (tabella del tasto principale). Test in `app/src/testDebug/.../ui/redesign/discover/`. Icone `personal/res/drawable/personal_ic_{request,pending,open,excluded,cancel_request}.xml`; testi `personal_discover_*` in italiano e inglese.

Modificati:
- `ui/nav/DestinationContent.kt`: solo le righe di `Destination.DiscoveredItem`.
- `ui/redesign/NewInterface.kt`: solo `hasOwnBackdrop`.
- `ui/redesign/menu/MainMenuScaffold.kt` (di A, autorizzato): le schede di Scopri hanno tutta la larghezza.
- `ui/detail/discover/DiscoverUtils.kt`, `DiscoverMovieViewModel.kt`, `DiscoverSeriesViewModel.kt`: correzione degli esclusi (ritocco 2), valida anche con «Nuova interfaccia» spenta.

## Difetti visti nel codice di Wholphin

- `toggleBlocklist` usava il tipo «serie» anche per i film: **corretto** (`BlocklistTest`).
- `DiscoverPersonViewModel` non ha uno stato di errore: se la lettura fallisce la pagina resta in attesa (con il messaggio di lentezza; Indietro funziona).

## Non verificato

- **Nessuna prova su Fire TV** e nessuna misura di fluidità.
- **Nessun server Seerr**: solo dati di prova. Invio, annullamento ed esclusione sono verificati fino alla chiamata al ViewModel.
- Con «Nuova interfaccia» spenta: verificati il fondale (`hasOwnBackdrop`) e, leggendo il codice, la scelta in `DiscoverRoutes`; le pagine di prima non sono state aperte in un test perché creano i ViewModel con Hilt.
- Menu aperto con ← da queste schede: provato nel contenitore con dati di prova (`DiscoverMenuTest`), non su TV.
- La scheda film già esistente potrebbe avere lo stesso caso delle righe in ritardo: non provato, non è un file di questa fase.

## Schermate e video

In [`fase6/`](fase6/), 1920 × 1080, con immagini sfumate al posto di quelle vere: `01_film`, `02_film_simili`, `03_richiedi_film`, `04_profilo`, `05_serie_parziale`, `06_richiedi_serie`, `07_annulla_richiesta`, `08_persona`, e `scopri.mp4` (scheda, righe, pannello). Sono prodotte dai test, non da un televisore: il pannello è disegnato nell'angolo in alto a destra.

## Controlli

Sul ramo con il lavoro di A e B fino a `a6b8061a`, una sola suite completa:

| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | 914 test, 0 falliti, 11 saltati (di questa fase: 41 eseguiti; la classe delle schermate è saltata senza cartella di destinazione) |
| `assembleDefaultDebug`, `assembleDefaultRelease` | riuscite; release non firmata, APK eliminati |
| `lintDefaultRelease` | 252 errori (quelli di Wholphin), 114 avvisi; nessuno nei file di questa fase |
| `ktlint` 1.8.0 sui file di questa fase | 0 |

I test nuovi all'inizio facevano finire la memoria alla suite completa (schermate create anche quando la classe era saltata): corretto, la suite passa con le impostazioni di sempre.

## Prova sulla Fire TV (quando si farà)

1. Nuova interfaccia accesa, Scopri, un film non richiesto: Richiedi, cambiare profilo, inviare.
2. Una serie con stagioni già presenti: Richiedi, scorrere fino in fondo, ← per uscire tenendolo premuto.
3. Un titolo richiesto: Annulla richiesta, «Mantieni», poi annullare.
4. ← dal tasto principale: si apre il menu; Indietro lo chiude.

# Parte 2: pagina principale e «Mostra altro»

## Inventario della pagina di prima

Letto da `ui/discover/`. Cinque schede (Scopri, Richiedi, Cerca, Film, Serie TV), aperta quella ricordata; le schede si nascondono scendendo.

- **Scopri**: tendenze, film, generi dei film, film in arrivo, serie, generi delle serie, serie in arrivo; «Mostra altro»; racconto e fondale della scheda con il focus.
- **Richiedi**: griglia delle richieste, OK apre la scheda di Scopri. Pressione lunga e Play: nessuna azione.
- **Cerca**: campo, tasto voce (se c'è il riconoscimento e l'opzione è accesa), griglia dei risultati; OK apre la libreria se il titolo c'è, altrimenti la scheda di Scopri.
- **Film, Serie TV, «Mostra altro»**: griglia a pagine con Filtri e Ordina (solo per film e serie), valori salvati per utente. Nessuna pressione lunga, salto o lettera.

## Funzioni prima e dopo

«Provata»: test con telecomando simulato e dati di prova (`DiscoverMainTest`, `DiscoverRequestViewModelTest`).

| Funzione | Ora | Provata |
|---|---|---|
| Cinque schede, OK per aprire, scheda ricordata | `LibraryTabRow` sotto `SectionName` | sì, con un `TabViewModel` finto |
| Schede nascoste scendendo | come prima | sì sulla scheda Scopri |
| Sette righe, stesso ordine, «Mostra altro», generi | aspetto e movimento della Home | sì |
| Racconto: logo o titolo, trama, anno, voti | voti a focus fermo, sulla riga dell'anno | sì |
| Generi delle serie | nome preso dall'elenco delle serie | sì |
| Riga lenta, in errore, vuota | le altre non aspettano; la vuota non c'è | sì |
| Richieste | griglia a 6 colonne; vuota «Nessuna richiesta» con il focus sulla scheda | sì |
| Filtri e Ordina | tasti e pannelli come le librerie; «Azzera filtri»; OK tenuto azzera | sì (scelta di un genere, ordine) |
| Griglia vecchia finché arriva la nuova | sì | sì |
| Ricerca, voce presente o assente, nessun risultato, errore | campo e tasto voce dell'agente D | sì, senza tastiera vera né riconoscimento |
| Ritorno allo stesso elemento | righe e griglie | sì |
| 200 pressioni a seme fisso, pannelli compresi | il focus non si perde | sì |

## Scelte

- `StoryRows` accetta solo `BaseItem`: le righe sono in `DiscoverRowsTab`, con le misure di `StoryRowsMetrics`, i tempi e lo scorrimento della Home e il suo `FocusRow`. File di A non modificati, salvo `MainMenuScaffold`.
- I generi sono tessere senza immagine, con il solo nome; le immagini dei generi non erano mostrate come manifesti e restano solo per il fondale.
- Le etichette delle schede sono quelle dell'app, tranne «Richieste» («Requests»): «Richiedi» in italiano è l'azione, non l'elenco.
- Nella pagina di un genere il genere resta applicato, non è offerto tra i filtri e non viene salvato tra i filtri della scheda.
- Seerr lento o irraggiungibile: messaggio al posto della riga o della griglia; schede, menu e Indietro restano.

## Difetti di Wholphin corretti (valgono anche con «Nuova interfaccia» spenta)

- **«Mostra altro» di un genere**: i filtri salvati, anche quando non ce n'erano (valore predefinito vuoto), sostituivano il genere della pagina, che mostrava titoli non filtrati; salvando da lì il genere poteva finire nei filtri della scheda Film o Serie (`DiscoverRequestGrid.kt`).
- **Risposte fuori ordine** nei filtri e nell'ordine: la scelta precedente, ancora in attesa delle impostazioni, poteva arrivare dopo (stesso file).
- **Ricerca di Seerr**: una ricerca nuova ora annulla la precedente (`DiscoverSearchPage.kt`).

## File

Nuovi, in `ui/redesign/discover/`: `DiscoverMain` (pagina, schede, «Mostra altro»), `DiscoverRowsTab`, `DiscoverGrid`, `DiscoverFilterPanels` (ricalca i pannelli delle librerie, che lavorano con i filtri di Jellyfin). `DiscoverRoutes` sceglie pagina nuova o di prima. Testo `personal_discover_no_requests`.

Modificati: `ui/nav/DestinationContent.kt` (righe `Discover` e `DiscoverMoreResult`), `ui/redesign/menu/MainMenuScaffold.kt` e `ui/redesign/NewInterface.kt` (tutta larghezza e fondale proprio per le due pagine), `ui/discover/DiscoverRequestGrid.kt` e `DiscoverSearchPage.kt` (correzioni sopra).

## Non verificato

- **Nessuna prova su Fire TV**, nessun server Seerr, nessuna misura di fluidità.
- Con «Nuova interfaccia» spenta la scelta della pagina di prima (`DiscoverRoutes`) è verificata solo leggendo il codice, perché le pagine di prima creano i ViewModel con Hilt.
- Tastiera dello schermo e riconoscimento vocale veri.
- Seerr scollegato mentre la pagina è aperta: simulato solo come errore di riga, griglia o ricerca.

## Schermate e video

In [`fase6-parte2/`](fase6-parte2/), con immagini sfumate: `1_scopri`, `2_generi`, `3_richieste`, `4_film`, `5_filtri`, `6_ricerca`, `7_mostra_altro`, `scopri.mp4`. Prodotte dai test, non da un televisore; il menu laterale non c'è.

## Controlli

Sul ramo fino a `a4a853b8`, una sola suite completa:

| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | 964 test, 0 falliti, 11 saltati (di Scopri: 77 eseguiti) |
| `assembleDefaultDebug`, `assembleDefaultRelease` | riuscite; APK eliminati |
| `lintDefaultRelease` | 252 errori (quelli di Wholphin), 114 avvisi, 2 suggerimenti. Nei file di Scopri nessun errore; un suggerimento (`DiscoverRowsTab`, `mutableIntStateOf`) e un avviso `MissingQuantity` sul plurale italiano delle stagioni, della parte 1 |
| `ktlint` 1.8.0 sui file di questa parte | 0 |
