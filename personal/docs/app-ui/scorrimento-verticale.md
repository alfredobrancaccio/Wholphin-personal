# Scorrimento verticale

28 dicembre 2026. Vale con «Nuova interfaccia» accesa. Non cambia l'aspetto: altezze, posizione delle righe, scheda ricordata, scorrimento orizzontale e passaggio tra contenuti in evidenza e prima riga sono quelli di prima.

## Come si comporta

- **Una pressione**: un solo movimento, che accelera e frena una volta sola. Un'altra pressione sposta l'arrivo più in là e la pagina prosegue dalla velocità che ha.
- **Tasto tenuto**: una riga ogni 150 ms, come le schede in orizzontale. Al rilascio frena su una riga intera.
- **Righe pronte**: circa due righe oltre l'ultima visibile, e quella appena lasciata.
- **Il lavoro pesante aspetta**: finché la pagina si muove, o il tasto è premuto, non si caricano trama, logo e immagine di sfondo. I colori dello sfondo sfumano subito, come prima.
- Vale in Home, Consigliati, film, serie, stagioni ed episodi, raccolte, persone, Scopri e ricerca.

## Cause confermate

Misure in un banco che esegue la pagina vera un fotogramma alla volta (1920×1080, 60 al secondo) e concede alla preparazione anticipata solo il tempo che resta in ogni fotogramma, stimando 0,1 ms per ogni funzione dell'interfaccia. Servono a confrontare prima e dopo: **non sono tempi misurati sulla Fire TV**.

1. **Animazioni interrotte.** Ogni cambio di riga annullava l'animazione in corso e ne avviava una nuova da ferma.
2. **Salti.** Con pressioni ravvicinate la riga di arrivo non era ancora composta, e la pagina ci veniva messa di colpo.
3. **Nessun ritmo a tasto tenuto** in film, serie e ricerca: dettavano legge le ripetizioni del telecomando, una ogni 50 ms.
4. **Preparazione anticipata inefficace.**
   - Da ferma la pagina non preparava la riga successiva.
   - Compose riusa il posto delle righe uscite dallo schermo, ma non misurava di nuovo la riga preparata: risultava pronta senza esserlo, e il lavoro cadeva nel fotogramma in cui compariva. In più la sua stima delle schede da preparare scendeva e non risaliva.
   - Compose ricorda quanto è durato ogni passo della preparazione e non riprova quelli che una volta hanno superato un fotogramma (16,6 ms). Su un dispositivo lento, appena avviata l'app, basta un passo lento perché nessuna riga venga più preparata. Verificato nel codice di Compose e nei test su una macchina carica; che accada sulla Fire TV è probabile, non misurato.
5. **Focus costoso.** Per 180 ms dopo ogni cambio di focus le due schede interessate venivano rifatte a ogni fotogramma, senza che nulla cambiasse alla vista.
6. **Scopri.** Tornando alla prima riga le schede in alto venivano ricreate da zero durante il movimento.

## Misure

| | Home | Film e serie | Scopri | Ricerca |
|---|---|---|---|---|
| Spostamento massimo in un fotogramma, tre pressioni ravvicinate | 626 → 88 px | 173 → 106 px | 752 → 103 px | 137 → 100 px |
| Lo stesso, tasto tenuto | 104 → 59 px | 339 → 70 px | 636 → 70 px | 182 → 70 px |
| Fotogrammi quasi fermi, tasto tenuto in giù | 14 → 2 | 21 → 2 | 22 → 1 | 13 → 2 |
| Schede create durante il movimento, tutta la prova | 74 → 0 | 211 → 0 | 73 → 0 | 55 → 0 |
| Funzioni eseguite nel fotogramma peggiore | 753 → 65 | 793 → 159 | 1229 → 162 | 680 → 93 |

A tasto tenuto la velocità resta tra 48 e 49 px per fotogramma in Home e tra 58 e 59 in film e serie. I fotogrammi quasi fermi rimasti sono tra la prima riga e l'inizio della corsa, quando non si sa ancora se il tasto resterà premuto.

**Griglie delle librerie**: non hanno questo difetto. Conservano la velocità tra una pressione e l'altra e non saltano, quindi il loro scorrimento non è cambiato. Migliorano per la correzione 5: a tasto tenuto le schede create durante il movimento passano da 137 a 0.

**Memoria**: nessuna immagine più grande e nessuna nuova conservazione. Ci sono al massimo una o due righe composte in più oltre lo schermo; una riga ferma, in cambio, tiene pronta una scheda oltre il bordo invece di cinque.

## Dove

- `ui/redesign/PageScroll.kt`: il movimento, il ritmo, l'attesa (`rest`, `allStill`) e la misura delle righe riusate (`readyAgain`). Ogni nuovo contenitore tra la pagina e le schede di una riga deve avere `readyAgain`.
- `RowPrefetch.kt`: prepara nel tempo che avanza a ogni fotogramma, come Compose; a pagina ferma concede via via più tempo a ciò che resta bloccato.
- `ImageQueue.kt`: quanto si prepara in anticipo. `MediaCard.kt`: il focus senza ricomposizioni. `PageBackdrop.kt`: l'attesa dell'immagine. `discover/DiscoverMain.kt`: le schede in alto restano pronte.
- `StoryRows.kt`, `LiftLayout.kt`, `DiscoverRowsTab.kt`, `SearchContent.kt`: le pagine che lo usano.

## Verifiche

- `VerticalScrollTest`: per Home, film, Scopri e ricerca, dal primo passaggio, pressione singola, tre ravvicinate e tasto tenuto nelle due direzioni; a ogni fotogramma nessun salto, nessuna ripartenza, nessuna scheda creata, arrivo su una riga intera. Più: niente trama né sfondo dei titoli di passaggio, righe ferme muovendosi in orizzontale. `RowPrefetchTest`: un passo lento viene comunque completato, ma mai mentre una pagina si muove.
- **Da verificare sulla TV**: la fluidità reale, il primo passaggio dopo l'avvio dell'app, l'arrivo delle copertine dal server, il ritmo a tasto tenuto con il telecomando vero, la memoria dopo un uso lungo.
