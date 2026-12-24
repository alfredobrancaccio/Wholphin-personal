# Fase 5, blocco 1: le librerie nella nuova interfaccia

Attivo solo con **Avanzate, Interfaccia, Nuova interfaccia** (spenta di default). Spenta, restano le schermate di prima. Stessi ViewModel, stessi dati, stesse impostazioni salvate e stessi predefiniti: cambia la presentazione.

## Schermate coperte

Libreria film (schede Libreria, Collezioni, Generi) e serie (Libreria, Generi, Studi), librerie generiche e filtrate, raccolte di raccolte, Preferiti, Vedi altro, elenco completo (`ItemGrid`), pannelli Filtri, Ordina, Vista. La scheda Consigliati è quella di prima, dentro le schede nuove.

Non toccate (blocco 2 o fasi successive): pagina di una raccolta, playlist, musica, foto, Live TV, registrazioni, ricerca, Scopri.

## Inventario: prima e dopo

### Libreria (film, serie, generiche, filtrate)

| Funzione | Prima | Dopo |
|---|---|---|
| Schede, scheda ricordata, apertura con OK | `TabRow` | linguette comuni di A (`FocusTabs`), si aprono con OK come prima |
| Nome della libreria | sopra le schede o nell'intestazione | in alto a sinistra |
| Ordinamento, direzione; OK lungo inverte | pulsante | tasto Ordina e pannello; OK sull'ordine già scelto inverte; Casuale senza direzione; OK lungo sul tasto inverte |
| Filtri (quelli della schermata), valori dal server, scelta singola o multipla, rimuovi tutti | menu a tendina | tasto Filtri (colore d'accento se attivo) e pannello |
| Opzioni di vista (tutte le voci, Ripristina, salvataggio) | finestra | tasto Vista e pannello; scelte con OK, numeri con ← → |
| Riproduci tutto, Casuale (mescola), elemento a caso | pulsanti | tasti Riproduci tutto, Casuale, Sorprendimi, con le stesse condizioni |
| Stato (ordine, filtri, numero) | ordine e filtri nei pulsanti | testo tenue prima dei tasti |
| Griglia: colonne, spazio, proporzioni, immagine, scala, titoli | `ViewOptions` | invariati |
| Elenco e elenco fitto | `CollectionFolderList` | lo stesso, con il focus bianco |
| Dettagli in alto, fondale | `showDetails`, `showBackdrop` | gli stessi: racconto compatto, fondale dopo 250 ms di focus fermo |
| Indicatori: visto, progresso, non visti, preferito, versioni | `ItemCardImage` | lo stesso componente |
| Focus | scheda che si ingrandisce | contorno bianco di 3 dp, nessun ingrandimento |
| Riga con il focus | al centro | in cima, la griglia scorre sotto (250 ms) |
| OK, OK lungo (menu Altro), Play | come prima | invariati; il menu è il pannello usato nelle schede film e serie |
| Indietro in cima, Indietro lungo, avanti e indietro rapido, lettere da tastiera, barra delle lettere, posizione ricordata, contatore | `CardGrid` | lo stesso `CardGrid` |
| Nessun risultato | messaggio | messaggio; i tasti restano raggiungibili |

### Preferiti

Schede per tipo (con il tipo ricordato), Filtri, Ordina, Vista, Sorprendimi, menu contestuale e apertura come prima. Messaggi «Nessun preferito», caricamento ed errore invariati. Riproduci tutto e Casuale non c'erano e non ci sono.

### Generi e Studi

Quattro colonne, lettere, nome sul genere, immagine dello studio (nome se manca), OK apre l'elenco filtrato. Cambia solo il focus.

### Vedi altro ed elenco completo

Titolo, griglia (colonne, spazio, proporzioni della riga di origine), menu contestuale, Play nell'elenco completo (nel «Vedi altro» Play non faceva nulla e non fa nulla). Nessun tasto: non ce n'erano.

## Scelte e differenze da segnalare

- **Linguette**: `FocusTabs` di A apre la scheda al solo focus; per lasciare il comportamento di prima gli è passato `onChoose` vuoto, e apre OK (`onConfirm`). Per aprirle al focus, come le stagioni, basta una riga.
- **OK lungo su Ordina**: `ActionKey` non ha la pressione lunga; è gestita in `LibraryScaffold`. Se A aggiunge `onLongClick` ad `ActionKey`, conviene usarlo.
- **Pannelli**: dietro la superficie del player, pensata per un video, è aggiunto un fondo scuro al 70%, altrimenti sopra le locandine si legge male.
- **Avanti e indietro rapido**: la griglia scorre ma il focus resta sulla scheda di partenza. È il comportamento di `CardGrid`, uguale nelle schermate di prima: non modificato.
- **Chiavi delle liste**: `CardGrid` (upstream) non assegna `key` e `contentType` agli elementi. Non modificato; aggiungerli richiede di toccare quel file.
- **Risultati nuovi**: la griglia precedente resta finché arrivano; se il focus era sulla griglia va sulla prima scheda, o sui tasti se non c'è nulla.
- **Numero nello stato**: «film» nella libreria film, «serie» in quella serie, «elementi» altrove.

## Dopo la revisione del blocco 1

- **Risposte fuori ordine** (difetto anche delle schermate di prima): `CollectionFolderViewModel.loadResults` annulla la richiesta precedente. Ordine e filtri richiesti entrano subito nello stato, così una scelta successiva parte da quelli. Modifica a un file upstream, autorizzata dal proprietario; vale con la nuova interfaccia accesa o spenta.
- **← tenuto premuto nei pannelli**: una pressione chiude un solo livello; le ripetizioni non fanno nulla fino al rilascio, anche dopo la chiusura, e il focus resta sul tasto che aveva aperto il pannello. Sulle voci numeriche di Vista la ripetizione continua a cambiare il numero.
- **Riga in alto**: le linguette restano intere; lo stato ha lo spazio che resta e perde prima il numero, poi i filtri. Verso e ordine restano. Caso provato: libreria film con quattro schede, sei tasti, menu laterale chiuso, ordine «Valutazione della critica» (la voce più lunga) e due filtri, in italiano e in inglese: resta «↓» con il nome intero dell'ordine.
- **Deciso dal proprietario**: le schede si aprono con OK; `CardGrid` non va toccato; il fondo scuro dei pannelli va bene.

## Ritocchi dopo l'approvazione del blocco 1

- **Etichetta dei tasti**: con un pannello aperto non si mostra.
- **Fondo dei pannelli delle librerie**: al 99% (quello del player non cambia). Era già al 97% misurato sui pixel (3% di un titolo bianco dietro) e si leggeva ancora, quindi si è saliti oltre il valore richiesto.
- **Bordo destro**: il pannello finisce dove finisce l'ultimo tasto, misurato sulla schermata.
- **Contatore**: etichetta in basso a destra, visibile mentre ci si sposta e per 1,5 secondi. `CardGrid` ha il solo parametro nuovo `showFooter`. L'elenco non aveva un contatore e non ne ha. Con avanti e indietro rapido, che spostano la griglia senza muovere il focus, il numero è calcolato come in `CardGrid`.
- **Spunta della voce scelta**: ha il colore del testo della riga, in tutti i pannelli, player compreso.
- **Azzera filtri**: prima voce, solo con filtri scelti dall'utente, con icona a fine riga (il testo resta allineato alle altre voci). Il focus parte sul primo filtro. OK tenuto premuto sul tasto Filtri azzera senza aprire il pannello. Restano i filtri che definiscono la pagina (`baseFilter`); ordine e vista non cambiano.
- **Tasto Sottotitoli del player**: non cambia mai colore.

## Blocco 2: raccolte e playlist (inventario)

Tutto attivo solo con "Nuova interfaccia"; spenta, restano le schermate attuali. Nessuna funzione è rimasta senza posto.

| Oggi | Nella nuova interfaccia |
|---|---|
| **Raccolta** (`detail/collection/`): titolo o logo, dati rapidi, generi, tagline, trama (OK = dettagli) | Racconto della scheda film, stessi contenuti; la trama apre lo stesso dialogo |
| Riproduci, Casuale | Tasto Riproduci e tasto Casuale, stesse destinazioni (tipo di ordine e filtri compresi) |
| Preferito | Tasto Preferito |
| Elimina (tasto, con conferma) | Voce "Elimina" di Altro, con conferma, solo se permesso (come nella scheda film) |
| Vista (tipi separati, tipo immagine, proporzioni, dettaglio, titoli, colonne, spaziatura, ritaglio, ripristina) | Pannello Vista, stesse voci e stessi valori salvati |
| Ordina, Filtri | Pannelli delle librerie, con le stesse regole di uscita |
| Altro (menu della raccolta) | Tasto Altro, menu a pannello |
| Tipi separati: una riga per tipo, con il nome del tipo | Righe di `LiftLayout`, stesso ordine e stessi nomi |
| Griglia unica: lettere con ordine per titolo, salti avanti e indietro | La stessa griglia delle librerie (contatore compreso) |
| Dettaglio dell'elemento col focus e sfondo (opzione "Dettaglio") | Racconto compatto dell'elemento col focus e suo sfondo; spenta, resta il racconto della raccolta |
| I comandi spariscono scendendo, ↑ li riporta | Uguale |
| OK apre, pressione lunga apre il menu, ▶ riproduce, "Aggiungi a playlist", sigla | Invariati (stessi view model e stessi menu) |
| Prossimo film della collezione | Non dipende dalla pagina: resta invariato |
| **Elenco playlist** (`CollectionFolderPlaylist`): griglia, filtri, ordine, vista | Griglia delle librerie, stessi valori salvati |
| **Playlist** (`PlaylistDetails`): riproduci tutto, casuale, ordine, filtri, vista, elemento a caso | Tasti delle librerie in alto |
| Voce: numero (solo con ordine predefinito), titolo, sottotitolo, durata, ora di fine, visto, preferito, coda musicale | Riga intera con immagine, stessi dati; fondo bianco col focus |
| Su, giù, menu della voce | Tasti sulla riga; il focus segue la voce spostata |
| Menu (anche musicale), rimuovi dalla playlist | Invariati |
| Playlist mista: "Riproduci come…" | Stesso dialogo |
| Vista a griglia o a elenco (normale o compatto), dettaglio a lato, lettere | Invariate |
| **Playlist musicali** | Schermata attuale |
| Episodi e stagioni in raccolte e playlist | Come oggi |

## File

Tutti nuovi in `ui/redesign/library/` (`LibraryRoutes` sceglie vecchio o nuovo, `LibraryTabs`, `LibraryPages`, `LibraryScaffold`, `LibraryBody`, `LibraryGrid`, `LibraryCards`, `LibraryPanels`, `LibraryModel`), cinque icone e stringhe in `personal/res/`. Di upstream sono toccati `ui/nav/DestinationContent.kt`, nelle righe di queste destinazioni, e `ui/components/CollectionFolderView.kt`, solo per annullare la richiesta superata. `ui/redesign/` e `ui/playback/` non sono modificati. Il profilo di avvio copre già `ui/redesign/**`.

## Test

`app/src/testDebug/.../ui/redesign/library/LibraryTest.kt`: tasti presenti e assenti, uscita dai pannelli (anche griglia vuota, caricamento, errore dei valori), filtri singoli e multipli, ordine, voci di Vista, vista salvata, riga in cima, lettere, ritorno in cima, posizione ricordata, tasti del telecomando, schede, vista a elenco, risultati nuovi col focus, nessuna ricomposizione delle schede in 40 spostamenti, una sola richiesta di fondale scorrendo veloce, 200 pressioni casuali (con e senza schede). Il caso della richiesta più lenta che risponde per ultima è in `app/src/test/.../ui/components/CollectionFolderViewModelTest.kt`. `LibraryShotsTest.kt`: schermate e filmato con `LIBRARY_SHOTS=<cartella>`.

**Non coperto da test automatici**: la scelta fra schermate vecchie e nuove (un `if` per destinazione in `LibraryRoutes`; le schermate richiedono Hilt) e le pagine che usano i ViewModel veri.

## Controlli

| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | 767 test, 0 falliti, 4 saltati |
| `assembleDefaultDebug`, `assembleDefaultRelease` | riusciti (APK eliminati) |
| `lintDefaultRelease` | 252 errori (come il riferimento upstream), 108 avvisi; nessuno nei file di questa fase. Fallisce come su upstream |
| ktlint sui file modificati | 0 violazioni |

La suite completa, le build e il lint sono girati insieme (10 min 22 s). Il lint aveva trovato cinque avvisi e un suggerimento nei file delle librerie (plurali italiani senza `many`, `screenWidthDp`, `mutableStateOf` per un intero): corretti, poi ripetuti solo lint, compilazione, test delle librerie e del ViewModel (5 min 12 s).

## Non verificato

Nulla è provato su Fire TV o su una TV: server vero, migliaia di titoli, fluidità, tasto tenuto premuto su un telecomando, tasto Home con un pannello aperto, menu laterale e orologio sopra le pagine nuove, lingue da destra a sinistra. Le schermate sono del banco di prova, con immagini finte e senza menu laterale.
