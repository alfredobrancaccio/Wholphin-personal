# Correzioni dalla prova su Fire TV — 24 dicembre 2026

Ramo `feature/app-ui-redesign`. Tutto vale solo con "Nuova interfaccia" accesa. Riferimento: le due immagini del proprietario (menu a gruppi, Home in evidenza). Ogni difetto dei punti 1–3 è stato riprodotto con un test fallito prima della correzione.

| Commit | Contenuto |
|---|---|
| `3960aa0f` | 1. Back e focus del menu |
| `46de89d0` | 2. Loghi |
| `5e1b3139` | 3. Cast sopra i capitoli |
| `8ae37e50` | Sfondo di Wholphin (richiesta aggiunta durante il lavoro) |
| `8b294674` | 4 e 5. Nome della sezione e menu a gruppi |
| `56d1078f` | 6. Contenuti in evidenza |

## 1. Back con il menu
- **Back**: la regola "secondo Back esce" era nel codice (`leaving`). Tolta: nel menu Back chiude solo il menu; in Home a menu chiuso lo apre; dalla Home non si esce con Back. La pressione tenuta valeva già una volta: ora c'è il test.
- **Focus perso sul nome "Home"**: il nome sporge 12 dp a sinistra delle schede, quindi ← dalla prima scheda lo trovava come vicino. Ora il nome non accetta il focus da quella direzione: apre il menu e il focus resta sulla scheda.
- Test: `MainMenuTest`, `HomeRowsTest.theMenuGivesTheFocusBackToTheCard`, `theNameOfTheSectionStillTakesTheFocusFromAbove`.

## 2. Loghi che lampeggiano
- Causa confermata: la cache di 12 MB non conteneva i loghi precaricati di più righe; il precaricamento non finiva mai e scartava anche il logo sullo schermo.
- Ora il precaricamento carica 6 schede per riga una sola volta per insieme di schede, poi si ferma; un logo disegnato resta fino al cambio di titolo. La memoria non è aumentata.
- Test: `LogosTest` (tre righe da 20 loghi, focus fermo: nessuna nuova richiesta, logo sempre presente).

## 3. Cast nascosto sopra i capitoli
- Causa confermata: `LazyColumn` restava ancorata alla riga già visibile.
- Corretto in `LiftLayout` (film, serie, Scopri): finché il focus non è entrato nelle righe, la prima è in cima; dopo, una riga aggiunta sopra non sposta ciò che si guarda.
- Test: `LiftLayoutTest` (persone, extra e raccolte in ordini diversi).

## Sfondo
- Le pagine nuove usano `ui/nav/Backdrop.kt`, come la Home originale. Tolti `RedesignBackdrop` e tutte le attese nostre (riposo, attesa, trattenimento).
- L'immagine sparisce al primo spostamento e restano i colori. L'unica differenza dall'originale: `BackdropService` annulla la richiesta superata, quindi per i titoli di passaggio non scarica né immagine né colori. Lo stesso per le valutazioni di Scopri (`SeerrDiscoverPage`). Entrambi sono file di upstream.
- Toccate, solo per lo sfondo, anche le chiamate in librerie, raccolte, Scopri e Consigliati.
- Test: `BackdropServiceTest` (10 spostamenti rapidi: immagine assente, poi solo l'ultima, una richiesta), `theBackdropIsToldAtEveryMove` in Home e librerie.
- Con i colori dinamici l'immagine finale è chiesta due volte a Coil (colori e disegno), come nell'originale: la seconda arriva dalla cache.

## 4. Nome della sezione
Sempre le tre linee (`personal_ic_menu`), 18 dp, testo 14 sp, stesso spazio visibile ai due lati, angoli 12 dp.

## 5. Menu a gruppi
- Misure del mandato; tre gruppi, titoletti non selezionabili, nessuna riga "Altro" da espandere, Back a un solo livello.
- "In riproduzione" è nel primo gruppo, come dice il testo del mandato; nell'immagine è sotto "Altro".
- "Scopri" è nel primo gruppo, salvo che l'utente l'abbia messo in "Altro".
- Le icone delle voci sono quelle di prima (nell'immagine alcune sono diverse).
- Test: `MainMenuTest` (ordine, indici, gruppo vuoto, misure, scorrimento interno).

## 6. Contenuti in evidenza
- Fino a 6 film e serie non visti con sfondo, dalle righe "Aggiunti di recente", alternando le librerie. Senza quelle righe, una sola richiesta, dopo le righe; la pagina aspetta al massimo 3 secondi, così non ci sono salti.
- Comandi, cambio ogni 8 secondi e arresti come da mandato. Interruttore "Contenuti in evidenza" accanto a "Nuova interfaccia", acceso (nel protobuf è salvato al contrario, campo 101).
- Ai campi richiesti dalle righe della Home è stato aggiunto il genere (`UiConstants.kt`), per la riga dei dati: nessuna richiesta in più.
- Test: `FeaturedTest` (scelta dei titoli), `HomeRowsTest` (posizione, tasti, ritorno, cambio automatico).

## Transizione del menu (dopo l'approvazione)
- Apertura 320 ms da fuori schermo, sfondo scurito in 280 ms; chiusura 200 ms, sfondo insieme. Tempi e curve in `ui/redesign/Motion.kt`.
- Alla chiusura la finestra (`Dialog`) viene tolta subito, così focus e tasti sono della pagina. A uscire è una copia solo disegnata del pannello, senza focus, già presente sotto la finestra da quando il menu è aperto. Vale con Back, → e scegliendo una voce.
- Riaperto mentre esce, riparte da dove si trova. Con le animazioni di sistema disattivate è tutto immediato. Si ridisegna soltanto, senza ricomporre a ogni fotogramma.
- Per questo la lista del menu è una colonna che scorre, non più una `LazyColumn` (le voci sono poche).
- Test in `MainMenuTest`: apertura, chiusura con Back, con →, scegliendo una voce, riapertura durante l'uscita, animazioni disattivate. Il percorso vero dei tasti tra finestre si vede solo sulla TV.

## Verifiche
- Test di nuova interfaccia, servizi, Home e preferenze: 613, 0 falliti. ktlint: 0.
- Dopo la transizione del menu: suite completa sul codice di tutti, 1064 test, 0 falliti, 14 saltati.
- Build `assembleDefaultRelease`: riuscita (APK cancellati, nessuno preparato). Dopo la build è cambiata solo l'interlinea della fascia, ricontrollata con i test della Home e ktlint.

## Schermate e differenze dalle immagini
In `correzioni-prova2/`: `nome_a_riposo`, `nome_con_focus`, `menu`, `evidenza`, `evidenza_dopo_giu`, `film_con_cast`. Sono rese di prova con immagini finte e senza orologio; `evidenza` è precedente all'ultimo ritocco dell'interlinea della trama e del corpo dei dati.

- Il nome della sezione è circa 9 dp più in alto che nell'immagine: è rimasto allineato all'orologio, che è quello di Wholphin.

## Non verificato
- Niente è stato provato sulla Fire TV: lampeggio dei loghi, memoria e fluidità della fascia vanno guardati lì.
- Le schermate di prova non disegnano l'immagine dello sfondo di Wholphin (solo i colori): la leggibilità dei testi sopra un'immagine vera va controllata sulla TV.
