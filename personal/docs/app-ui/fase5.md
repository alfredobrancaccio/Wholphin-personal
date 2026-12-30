> **Grafica superata: non usare come riferimento.**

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

## Blocco 2: raccolte e playlist

Prima l'inventario, poi le scelte.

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

### Come è fatto

- **Raccolta** (`LibraryCollection.kt`): con «Tipi separati» è `LiftLayout` con una riga per tipo; spento, è il racconto con i comandi sopra la griglia delle librerie. Scendendo nella griglia i comandi lasciano il posto e ↑ dalla prima riga li riporta. I risultati già a schermo restano finché arrivano quelli nuovi (il ViewModel intanto li svuota), così un pannello aperto non si chiude.
- **Playlist** (`LibraryPlaylist.kt`): la barra, i pannelli e le regole di uscita sono quelli delle librerie (`LibraryScaffold`). Le righe sono identificate dalla posizione, come nell'app: dopo uno spostamento il focus è sul posto in cui la voce arriva. Finché un server lento non ha risposto, un secondo spostamento è ignorato (al massimo per 5 s), altrimenti sposterebbe la voce sbagliata. Muovendosi non si ricompone nessuna riga.
- **Playlist musicale**: se il server dice `Audio`, oppure non lo dice e le voci (fino a 50) sono tutte brani, si apre la schermata di prima.

### Differenze da segnalare

- OK su una voce di playlist apre la scheda del titolo, come nell'app (la prima versione riproduceva: il mandato era sbagliato ed è stato corretto dal proprietario); tornando, il focus è sulla voce di partenza. Il tasto Play del telecomando riproduce da quell'elemento.

- ▶ sul telecomando riproduce da quell'elemento anche in elenco (nell'app funziona solo nella vista a griglia).
- «Elimina» della raccolta è nel menu Altro, non ha più un tasto proprio.
- Nella raccolta la riga con un errore di caricamento mostra il nome del tipo e il messaggio.
- Da upstream, invariato: con un filtro o un ordine diverso da quello della playlist, Su e Giù usano la posizione nell'elenco mostrato.

## File

Tutti nuovi in `ui/redesign/library/` (`LibraryRoutes` sceglie vecchio o nuovo, `LibraryTabs`, `LibraryPages`, `LibraryScaffold`, `LibraryBody`, `LibraryGrid`, `LibraryCards`, `LibraryPanels`, `LibraryModel`, `LibraryCollection`, `LibraryPlaylist`), cinque icone e stringhe in `personal/res/`. Di upstream sono toccati `ui/nav/DestinationContent.kt`, nelle righe di queste destinazioni, e `ui/components/CollectionFolderView.kt`, solo per annullare la richiesta superata. `ui/redesign/` e `ui/playback/` non sono modificati. Il profilo di avvio copre già `ui/redesign/**`.

## Test

`app/src/testDebug/.../ui/redesign/library/LibraryTest.kt`: tasti presenti e assenti, uscita dai pannelli (anche griglia vuota, caricamento, errore dei valori), filtri singoli e multipli, ordine, voci di Vista, vista salvata, riga in cima, lettere, ritorno in cima, posizione ricordata, tasti del telecomando, schede, vista a elenco, risultati nuovi col focus, nessuna ricomposizione delle schede in 40 spostamenti, una sola richiesta di fondale scorrendo veloce, 200 pressioni casuali (con e senza schede). Il caso della richiesta più lenta che risponde per ultima è in `app/src/test/.../ui/components/CollectionFolderViewModelTest.kt`. `LibraryShotsTest.kt`: schermate e filmato con `LIBRARY_SHOTS=<cartella>`.

Blocco 2, `CollectionPlaylistTest.kt`: righe e griglia, tutti i comandi, uscita dai pannelli (anche mentre i risultati cambiano), «Tipi separati» dal pannello, raccolta vuota (nei due modi) e con un solo elemento, ritorno allo stesso elemento, spostamento con il primo e l'ultimo, permesso mancante, tipo sconosciuto, playlist musicale, nessuna ricomposizione muovendosi, interfaccia nuova spenta (la scelta delle tre destinazioni), pressioni casuali. `CollectionPlaylistShotsTest.kt`: schermate e filmato. Il dialogo «Riproduci come…» dell'app è sostituito nel test: sotto Robolectric non smette di misurarsi.

Schermate e filmati in `fase5/`: `1`–`9` e `blocco1_pannelli.mp4` (librerie), `10`–`16` e `blocco2_playlist.mp4` (raccolta e playlist).

**Non coperto da test automatici**: la scelta fra schermate vecchie e nuove (un `if` per destinazione in `LibraryRoutes`; le schermate richiedono Hilt) e le pagine che usano i ViewModel veri.

## Controlli

| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | 767 test, 0 falliti, 4 saltati |
| `assembleDefaultDebug`, `assembleDefaultRelease` | riusciti (APK eliminati) |
| `lintDefaultRelease` | 252 errori (come il riferimento upstream), 108 avvisi; nessuno nei file di questa fase. Fallisce come su upstream |
| ktlint sui file modificati | 0 violazioni |

La suite completa, le build e il lint sono girati insieme (10 min 22 s). Il lint aveva trovato cinque avvisi e un suggerimento nei file delle librerie (plurali italiani senza `many`, `screenWidthDp`, `mutableStateOf` per un intero): corretti, poi ripetuti solo lint, compilazione, test delle librerie e del ViewModel (5 min 12 s).

### Controlli a fine blocco 2

| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | 918 test, 0 falliti, 15 saltati (4 min 50 s) |
| `assembleDefaultDebug`, `assembleDefaultRelease` | riusciti (APK eliminati); dopo è cambiato solo l'ordine di due parametri in `LibraryCollection.kt` |
| `lintDefaultRelease` | 252 errori (come il riferimento upstream), 109 avvisi; nessuno in `ui/redesign/library/` (4 min 10 s). Fallisce come su upstream |
| ktlint sui file modificati | 0 violazioni |

Test, build e lint lanciati insieme hanno esaurito la memoria del processo di test, che è rimasto appeso; anche da solo, con la memoria predefinita, la suite intera non finisce in questo ambiente. È passata dando 3 GB al processo di test con uno script di inizializzazione temporaneo, senza modificare il progetto. Se succede anche in CI, andrà impostato `maxHeapSize` (file di upstream: non toccato).

### Margini nel menu nuovo

Raccolte e playlist prendevano ancora i margini delle pagine vecchie. In `ui/redesign/menu/MainMenuScaffold.kt` (`pagePadding`): la raccolta è a tutta larghezza con `LocalStartMargin` a 48 dp; l'elenco delle playlist ha i margini delle librerie; la pagina di una playlist non riceve margini dal menu, perché dalla destinazione non si sa se è musicale, e li mette `PlaylistPage`: quelli delle librerie se è video, quelli di prima se è musicale. In `LibraryCollection.kt` è tolto il margine di 8 dp che compensava quello vecchio, la griglia segue il racconto e i pannelli si fermano a 48 dp dal bordo, come nelle librerie.

Controlli: test di librerie e menu superati, ktlint 0. Le schermate `10`–`14` mostrano i margini nuovi.

## Correzioni dalla prova su Fire TV

- **Tasti che si restringevano cambiando ordine** (causa confermata dal test, prima della correzione): Riproduci tutto, Casuale, Sorprendimi e il numero dei titoli dipendevano dai risultati riusciti, che durante un ricaricamento tornano in caricamento. Ora, con ordine, filtri, «Azzera filtri» e inversione con OK tenuto, restano quelli dell'ultimo risultato; premuti in quel momento i tre tasti non fanno nulla. Al primo caricamento, con un errore e con un risultato vuoto è come prima. Nelle raccolte i tasti non dipendevano dall'elenco: Riproduci e Casuale ora sono ignorati finché i risultati non sono arrivati. Le schede a schermo durante il caricamento non sono cambiate: il tasto Play su una di esse agisce ancora (in una playlist parte dalla stessa posizione nel nuovo ordine).
- **Ordine dei tasti**: Ordina, Filtri, Vista, poi gli altri. Nella raccolta il tasto grande Riproduci resta per primo, con il focus iniziale; seguono Ordina, Filtri, Vista, Casuale, Preferito, Altro. Dove valgono, le frasi sopra che elencano Filtri prima di Ordina descrivono l'ordine di prima.

Controlli: test di librerie, raccolte e playlist 0 falliti, ktlint 0; schermate `1`–`16` rigenerate (i filmati mostrano l'ordine di prima).

### Pressioni durante un ricaricamento e nome della sezione

- Mentre nuovi risultati si caricano, sullo schermo restano i vecchi: ora ogni pressione che agisce su un loro posto è ignorata (OK, OK tenuto, Play, spostamento e menu di una voce di playlist, lettere), in griglie, elenchi, playlist e raccolte.
- Nelle pagine che si aprono dal menu (librerie di film, serie e generiche, elenco delle playlist, Preferiti) il titolo è il componente comune `SectionName`: ↑ dalla riga di schede e tasti ci arriva, OK apre il menu, ↓ torna dove si era. Dalla griglia ↑ va alla riga, non al nome. L'icona è sul margine della pagina e occupa lo spazio del vecchio titolo, quindi nulla si sposta; il focus iniziale è lo stesso. In raccolte, playlist, «Mostra tutto», librerie filtrate e sottocartelle il titolo resta un testo. `SectionName.kt` non è modificato.

Controlli: test di librerie, raccolte e playlist 0 falliti, ktlint 0; schermate `1`–`9` rigenerate.

## Non verificato

Nulla è provato su Fire TV o su una TV: server vero, migliaia di titoli, fluidità, tasto tenuto premuto su un telecomando, tasto Home con un pannello aperto, menu laterale e orologio sopra le pagine nuove, lingue da destra a sinistra. Le schermate sono del banco di prova, con immagini finte e senza menu laterale.
