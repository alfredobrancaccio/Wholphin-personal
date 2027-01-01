# Prova sulla TV

Da spuntare dopo l'installazione, in ordine di importanza. Tutto questo è stato controllato solo con i test, non su una Fire TV.

## Ultime funzioni (1 gennaio 2027): prima di tutto

- [ ] **Collezioni**: «Mostra altro» solo in fondo a una riga piena (mai dopo pochi titoli), e apre la collezione; episodi con la locandina della serie, OK apre la serie su quell'episodio; righe dalla più piccola; ordine uguale in riga, pagina e riproduzione (anche una collezione in ordine di lista, con una serie dentro); nessuna riga che si sposta sotto il focus
- [ ] **Menu**: Impostazioni in fondo, con poche e molte voci; giù e su dall'ultima voce
- [ ] **Icone**: nuova Home; Kitsune nella griglia; chi aveva il fantasmino ha l'icona automatica
- [ ] **Lingue** (Fire TV, Android 7.1): nei filtri di librerie e contenuti in evidenza ogni lingua una volta sola; le scelte di prima restano e trovano tutti i titoli; nelle lingue preferite nomi in italiano, ricerca «tedesco», «German», «ger»; tracce nel player e nelle schede
- [ ] **Persona, collezione e librerie con «Mostra dettagli», consigliati della musica**: sole copertine, nessuno spazio vuoto; «Mostra titoli» non c'è nel pannello; con «Mostra dettagli» spento torna come prima; episodi di una serie tra i dati in alto
- [ ] **Aggiorna i titoli**: «Ogni ora» e poi un ritorno dopo un'ora, da un'altra pagina e dall'app in background; mai mentre guardi la Home; «A ogni apertura dell'app» e «Solo a mano»; dopo un cambio la fascia parte dal primo e il focus c'è
- [ ] **Rotazione**: con più cambi di fila i titoli non si ripetono finché ce ne sono altri; con Dinamico cambia «Perché hai visto…»
- [ ] **Scheda di film e serie**: «Simili a questo», raccolta e «Scopri» senza scritte e senza spazio vuoto; titolo in alto segue il focus, anche sulla card finale della raccolta; senza locandina il nome è nel riquadro; episodi ed extra hanno ancora il nome; Indietro e menu accanto come prima
- [ ] **Cambia titoli adesso** (ordine Casuale e Dinamico): «Titoli aggiornati»; tornando alla Home titoli nuovi dal primo, senza salti e con il focus; restano dopo il riavvio
- [ ] **Classificazione per età**: una e più sigle; i titoli in evidenza le rispettano
- [ ] **Qualità minima dello sfondo** 1080p e 4K: quanto ci mettono i titoli la prima volta e dopo un riavvio; la Home non scatta
- [ ] **Durata di ogni titolo**: 5, 30 e «Mai» (lineetta piena, ← → funzionano)
- [ ] **Icone automatiche**: dopo la Home, riaprendo il menu: cartoni, anime, documentari, famiglia
- [ ] **Icone a mano**: Impostazioni → profilo → «Icone delle librerie»; scegline una, riavvia, torna ad «Automatica»; cambia utente; bordi della griglia
- [ ] **Disegni dal divano**: occhiali 3D, palla, fiore di ciliegio

## Funzioni nuove (provale per prime)

- [ ] **Home senza aver cambiato nulla**: stessi titoli in evidenza, stesso ordine e stessi tempi di prima
- [ ] **Distribuzione tra le librerie**: con «Valutazione più alta» ogni libreria ha i suoi titoli; con «Proporzionale» la grande ne ha di più e la piccola almeno uno
- [ ] **Casuale**: restano gli stessi entrando e uscendo da schede e player (quello visto viene sostituito); dopo le 4 ore di «Aggiorna i titoli» sono nuovi
- [ ] **Generi da escludere**: nessun titolo di quel genere, anche se è tra quelli inclusi
- [ ] **Dinamico**: le etichette sono giuste («Nuovi episodi» sulle serie che segui, «Perché hai visto…»), la Home non rallenta all'apertura; con il server spento all'apertura restano i titoli salvati
- [ ] **Impostazioni**: gruppo «Audio e sottotitoli», salto dei segmenti in Riproduzione, contenuti in evidenza sotto «Personalizza home page»; i valori sono quelli di prima
- [ ] **PIN**: quello di prima funziona ancora; cinque errori di fila: compare l'attesa, che resta anche chiudendo l'app; «accesso al server» entra comunque
- [ ] **Schermata iniziale di Android TV**: le righe hanno ancora le immagini
- [ ] **Forzati**: un video con una traccia «Forzati» o «Signs» non segnata nel file è trattato come forzato (nome, scelta automatica, icona)
- [ ] **Lingua alla riaccensione**: cambia l'audio, spegni e riaccendi: completi nella lingua scelta dall'impostazione
- [ ] **Home**: guarda un episodio da «Continua a guardare» e torna: la selezione è sulla stessa serie
- [ ] **Niente spoiler** (Impostazioni → Interfaccia): serie a metà. Scheda serie, Home, Up Next, coda, ricerca, «Dettagli»: gli episodi non visti hanno immagine sfocata e nessuna trama; segnane uno visto e torna: è nitido. Ripeti con «Nascondi anche i titoli», con l'interfaccia originale e nella schermata iniziale di Android TV (cambia al passaggio successivo, non subito). Guarda se la riga degli episodi resta fluida
- [ ] **Sottotitoli tornando indietro** (Impostazioni → Audio e sottotitoli; video in riproduzione diretta, sottotitoli interni spenti, non con MPV): 10 s indietro, compaiono e spariscono al punto lasciato senza attese in più; scorrimento veloce; ripresa dalla pausa (niente); anche con ASS e libass
- [ ] **Sottotitoli che seguono l'audio** (film con due lingue, completi e forzati): cambia audio e torna, partendo da spenti e da completi; scegline uno a mano nel mezzo: resta; episodio successivo; con un sottotitolo esterno e con MPV
- [ ] **Sottotitoli, pressione lunga**: tenendo OK su «Sottotitoli» si accendono e spengono senza aprire l'elenco al rilascio, e il focus resta lì; lo stesso con ☰; icona piena solo con i completi; partendo dai forzati ci si torna; anche nell'episodio successivo
- [ ] **Audio in lingua originale** (controlla in Jellyfin che il titolo abbia la lingua originale): film e serie stranieri; un titolo con audio scelto a mano non cambia
- [ ] **Sigle di lingua**: annota audio e sottotitoli di tre titoli scelti a mano prima di installare: dopo sono uguali; la lingua preferita è in cima (`it`/`ita`)
- [ ] **Stai ancora guardando?** (1 ora senza telecomando): domanda a fine video; Continua riparte; Esci e Indietro tornano alla pagina di partenza
- [ ] **Timer di spegnimento** (player → Impostazioni): 15 minuti con avviso e «Altri 15 minuti»; «Fine episodio»; rientrando è Spento
- [ ] **Visto passando al prossimo**: «Successivo» sui titoli di coda: il primo è visto; a metà episodio resta da riprendere
- [ ] **Salta riassunti → Solo se continuo la serie**: nel successivo il riassunto si salta; rientrando nello stesso episodio compare il pulsante
- [ ] **Una voce per serie** in «Continua a guardare», anche nella schermata iniziale di Android TV
- [ ] **Filtro per lingua** nelle librerie: risultati giusti per film e serie; «Azzera filtri»
- [ ] **Riduci memoria video** (opzioni di ExoPlayer): un film pesante da spento e da acceso, con salti

## Focus sui tasti

- [ ] Film iniziato: focus su «Visto», OK: «Dall'inizio» sparisce e il focus resta su «Visto»; di nuovo OK: ricompare e il focus resta
- [ ] Player: sali su «Salta» e aspetta la fine del segmento: il focus va su Play/Pausa

## Motivo nei contenuti in evidenza

- [ ] Impostazioni → Contenuti in evidenza: «Mostra il motivo» compare sotto Ordine solo con «Dinamico», spento
- [ ] Acceso: scritta sopra il titolo, leggibile anche su immagini chiare; i titoli in evidenza non cambiano
- [ ] Titolo molto lungo (con e senza logo): titolo, dati e scritta restano nella larghezza della trama

## Il punto di «Riprendi»

- [ ] Salta molto avanti ed esci subito: la scheda e «Riprendi» indicano il punto nuovo, con ExoPlayer e con MPV
- [ ] Esci mentre il video sta ancora caricando: il punto di prima resta e il titolo non diventa visto
- [ ] Ripresa da Home, evidenza, librerie e ricerca: subito dopo l'uscita parte dal punto giusto
- [ ] Tornando a ricerca, librerie o Preferiti il focus non si muove e la pagina non lampeggia
- [ ] Capitoli e «Dall'inizio» partono dove scelto
- [ ] Spegni la TV durante un film, riaccendi e premi Play sul titolo: parte dal punto del server
- [ ] Film con più versioni: guarda la seconda, esci, riprendi

## Spiegazioni nelle impostazioni

- [ ] La spiegazione si apre solo sulla riga scelta, anche in fondo all'elenco e accanto alle anteprime
- [ ] Tenendo premuto giù le righe restano chiuse; l'apertura non fa saltare il focus
- [ ] Leggibile a distanza il grigio sul bianco

## Sottotitoli tornando indietro

- [ ] MPV, sottotitoli interni: si accendono e si spengono senza fermare il video, con telecomando e tasti multimediali
- [ ] File esterno e video convertito: il testo compare a tempo, con lo stile scelto, anche con MPV
- [ ] Con i forzati attivi: non si sovrappongono e tornano dopo

## Rotella dei valori

- [ ] Salta avanti, Qualità minima, Dimensione testo, Colonne: scorrimento, conferma, Indietro, estremi
- [ ] Tasto tenuto: l'affievolirsi si nota senza sfarfallare (opacità 70%, 100 ms)
- [ ] Valori sopra e sotto leggibili a distanza

## Contenuti in evidenza

- [ ] Qualità presenti giuste (anche film in formato largo) e conteggi credibili, con server vero
- [ ] Anno minimo e Generi: focus, Indietro, spazi dei popup

## Testata delle librerie, lingue e correzioni

- [ ] Nome e numero sulla stessa linea di scrittura; schede e tasti allineati; destra, sinistra, su, giù tra nome, schede, tasti e locandine
- [ ] Lingua audio e sottotitoli in evidenza, anche con sole serie, su un server vero
- [ ] Rotella: frecce premute subito dopo OK; valore al centro nelle righe con spiegazione
- [ ] Generi e Anno minimo con server lento: focus

## Sfondo e rotella infinita

- [ ] Da Film > Collezioni aprire una raccolta, tornare, aprirne un'altra: i titoli arrivano e dietro la libreria non resta lo sfondo
- [ ] Con «Mostra sfondo» acceso: tornando nella libreria c'è quello della locandina scelta, senza lampeggi
- [ ] Scheda di un film: cast, extra, simili; scheda di Scopri: simili e persone

## Menu nuovo e Indietro nelle schede (31 dicembre 2026)

- [ ] Menu dalla Home, da una libreria e da una pagina senza sfondo: la sfumatura si legge, senza righe dove finisce
- [ ] Icone giuste (Anime, Documentari compresi); nomi lunghi con i puntini; con molte librerie la voce scelta resta in vista
- [ ] Film: da Capitoli e da «Simili a questo» Indietro torna in cima su Riproduci, le righe ricominciano dall'inizio; un altro Indietro esce
- [ ] Serie: lo stesso da stagioni, episodi (anche di un'altra stagione) e righe sotto
- [ ] Il ritorno in cima è fluido; con un menu aperto Indietro chiude prima il menu
- [ ] Serie aperta su un episodio: Indietro esce subito
- [ ] Tornando da un video la posizione è quella di prima
- [ ] Scheda di Scopri: Indietro dalle righe
- [ ] ☰ su una copertina (scheda, libreria scorsa in basso, ricerca, riga scorsa a destra): menu principale; chiudendolo il focus è sulla stessa copertina
- [ ] ☰ su stagioni, Ordina, Filtra e comandi: menu principale, senza cambiare ordine o filtri
- [ ] ☰ su un episodio nella scheda della serie: menu dell'episodio; su un episodio altrove: menu principale
- [ ] ☰ tenuto premuto: il menu si apre una volta e resta aperto; in un menu o finestra non apre il menu principale
- [ ] OK tenuto premuto fa come prima
- [ ] Menu principale: «Scopri» ha la bussola
- [ ] Una libreria quasi tutta di animazione (nome senza «anime») ha la stella: apri la Home, aspetta qualche secondo, poi apri il menu; una libreria mista tiene l'icona del tipo
- [ ] Dopo aver riavviato l'app la stella c'è subito; la Home scorre come prima

## Menu accanto a un elemento (31 dicembre 2026)

- [ ] «Altro» di un film e di una serie, con uno sfondo chiaro: attorno al tasto nessun anello chiaro
- [ ] Lo stesso su una stagione, una riga di libreria a elenco, un brano, un programma della guida
- [ ] Copertina ed episodio: chiari solo l'immagine e il filo bianco, con quattro angoli curvi; titolo e testi sotto scuri
- [ ] Menu di un profilo: chiaro solo il cerchio
- [ ] Bordi curvi e puliti, senza aloni, linee scure o seghettature

## Prima di tutto

- [ ] **Aggiornamento**: l'app si apre già collegata, con lo stesso profilo; PIN e impostazioni sono rimasti
- [ ] Chiudi del tutto l'app e riaprila: sei ancora collegato
- [ ] Scopri: Seerr è ancora collegato
- [ ] **Riproduzione**: un film e un episodio partono; uscendo e rientrando riprendono dal punto giusto
- [ ] Durante il caricamento ←/→ e avanti/indietro non fanno nulla; a video partito saltano
- [ ] Episodio successivo: parte, e anche lì i tasti sono fermi fino alla prima immagine
- [ ] Se usi MPV: un video parte e i tasti funzionano
- [ ] **Fluidità**, anche a tasto tenuto: Home, librerie, Scopri, scheda film, scheda serie
- [ ] **Altro e Cast**: su un titolo con trama lunga si vedono circa 5 persone; da Altro a Cast non si nota uno stacco
- [ ] In fondo e in cima a un menu ci si ferma, anche a tasto tenuto
- [ ] **Sfondo di «Mamma, ho perso l'aereo»**: aprilo e aspetta fino a due minuti

### Se lo sfondo manca

1. Vai subito in Impostazioni e tieni premuto OK su «Versione installata».
2. Cerca una riga con `Backdrop failed` o `No backdrop` e fotografala. Si vedono solo le ultime 500 righe.

Oppure, da un computer collegato alla Fire TV:

```bash
adb logcat -d | grep -i "backdrop"
```

## Le sei correzioni del 28 dicembre

- [ ] **Serie lunga** (più di 100 episodi): a fine episodio compare il prossimo e parte; titolo, immagine e durata giusti
- [ ] Nella coda di quella serie: «Precedente» funziona; dopo il cambio, tracce, capitoli, anteprime e ripresa sono dell'episodio giusto
- [ ] La schermata del prossimo episodio è identica a prima, con risoluzione e audio
- [ ] Prossimo film di una raccolta, e una playlist
- [ ] **Bazarr**: scegli un audio e un sottotitolo, esci, fai aggiungere un sottotitolo, rientra: sono ancora quelli. Prova anche con la scelta ricordata per la serie. Se un titolo era già sbagliato, scegli di nuovo una volta
- [ ] **Ricerca a voce**, più volte di fila: dopo il risultato non resta «in elaborazione»
- [ ] **Sottotitolo esterno mancante** (togli il file dal server durante una conversione): avviso breve e il video va avanti
- [ ] **Impostazioni**: nessun testo finisce con «…», anche in «Riproduci automaticamente il prossimo episodio»; con spiegazioni lunghe il pannello scorre
- [ ] «Mostra prossimo episodio»: chi aveva Automatico trova «Adattivo» già scelto, con la spiegazione

## Schede e menu

- [ ] Serie: OK tenuto su un episodio appena raggiunto → «Cast» è la prima voce e mostra le persone di quell'episodio; Indietro torna al menu, poi all'episodio
- [ ] Serie: cambia stagione in fretta e apri subito Altro → Cast: è della stagione scelta
- [ ] «Vai alla serie» manca nella scheda della serie e c'è in Home
- [ ] Serie: stagioni ed episodi mai aperti si caricano senza salti; il tasto Riprendi è giusto all'apertura
- [ ] Preferiti e visto: il segno compare subito e il focus resta dov'è
- [ ] Persone: lo sfondo segue il titolo con il focus, anche in Scopri; in alto tornano i colori della foto; ricompare tornando da una scheda
- [ ] Episodi e stagioni aperti dalla home di Android TV portano alla scheda della serie

## Player

- [ ] Pressione breve e lunga su Play/Pausa e a controlli nascosti; scorrimento veloce fluido, con le anteprime
- [ ] Tasti Pausa e Play del telecomando: compare solo il cerchio bianco
- [ ] Pausa: schermata con il logo dopo 2 secondi; Indietro
- [ ] Barra bianca e nomi leggibili su scene chiare e con i sottotitoli
- [ ] Pulsante Salta; prossimo episodio e prossimo film, con la loro transizione
- [ ] Audio 5.1 di un video convertito dal server (cambiato nell'aggiornamento ufficiale)
- [ ] Musica tema al volume massimo

## Home, menu e telecomando

- [ ] Guarda un minuto, torna: la Home non si svuota e il focus è al suo posto
- [ ] Aggiunti di recente: serie, non episodi
- [ ] Menu principale con ←, Indietro e ☰; chiudendolo si torna dov'eri
- [ ] ☰ apre il menu principale dalle altre pagine (tranne sugli episodi nella scheda di una serie)
- [ ] Il tasto Home con un pannello aperto, poi il ritorno nell'app
- [ ] Album o brano: OK tenuto → «Riproduci», in Home, Consigliati e playlist

## Salto massimo dei sottotitoli

- [ ] Con «Salto massimo» 1:00: indietro entro un minuto compaiono, oltre no; più pressioni di fila oltre il massimo li spengono e non tornano
- [ ] Lo stesso con la barra, i capitoli, il telecomando di un'altra app, MPV e un video convertito
- [ ] La rotella offre solo multipli del salto indietro; la spiegazione cambia mentre si scorre

## Il focus aprendo una pagina dal menu

- [ ] Film e serie, su ogni scheda (Consigliati, Libreria, Collezioni, Generi, Studi), anche alla prima apertura dopo l'avvio: il focus è già sul contenuto e tutte le frecce rispondono
- [ ] Preferiti, playlist, raccolte, Scopri, Cerca: lo stesso
- [ ] Libreria lenta: premere una freccia durante il caricamento; il focus resta dove si è andati
- [ ] Libreria vuota o con il server spento: c'è un comando con il focus
- [ ] Da una scheda Indietro: il focus torna sul titolo di partenza

## Librerie, Scopri, ricerca

- [ ] Libreria grande: filtri (HD, 4K, generi, anni), ordine, lettere
- [ ] Raccolte e playlist lunghe; Consigliati e «Vedi altro»
- [ ] Scopri: stati dei titoli, una richiesta e il suo annullamento
- [ ] Ricerca con tastiera e a voce; le frecce escono dal campo di testo
- [ ] Locandine mancanti o di forma insolita

## Impostazioni e accesso

- [ ] Esci e rientra con password e con Quick Connect; cambia profilo; profilo con PIN
- [ ] Scollega e ricollega Seerr con utente e password (corretto un difetto dell'aggiornamento ufficiale)
- [ ] Aggiungi un titolo a una playlist, nuova ed esistente
- [ ] Temi: testi leggibili da lontano

## Foto e video personali (mai provati su TV)

- Aprire una foto in un album con sottoalbum: è quella scelta.
- Aprire una foto da Home e da Cerca.
- «Casuale» in un album.
- Zoom tenendo ↑, spostamento, Indietro.
- «Regola»: valori, salvataggio per la foto e per l'album.
- Presentazione con un video.

## Personalizza Home (mai provata su TV)

- Scorrere le righe: l'anteprima segue senza scatti.
- Spostare e togliere una riga dal suo menu.
- Cambiare qualcosa, scegliere un'altra pagina da ☰: chiede se salvare.
- Salvare sul server e ricaricare.

## Guarda insieme (mai provato con un server né su TV)

Serve: la TV, un computer con Jellyfin nel browser con un **secondo utente**, entrambi con il permesso SyncPlay (Dashboard → Utenti → accesso SyncPlay).

La prova si può fare anche con **un solo utente** su TV e browser: il server lo elenca una volta, quindi il numero resta 1 (anche quando il browser esce) e al posto del secondo nome compare il tuo.

- [ ] TV: su un film, Altro → Guarda insieme → Crea un gruppo. Il film parte
- [ ] Browser: icona dei gruppi in alto → entra nel gruppo. Sulla TV compare «… è nel gruppo» e il numero 2, che dopo circa 3 secondi sfuma (con i comandi resta)
- [ ] Pausa e play dalla TV e dal browser: valgono per entrambi
- [ ] Salti dalla TV (breve, scorrimento veloce, capitoli) e dal browser: stesso punto, con al più mezzo secondo di differenza
- [ ] Dieci minuti di visione: restano allineati, senza salti ripetuti. **Ripetere con MPV** e con l'audio in passthrough
- [ ] Serie: a fine episodio si passa al successivo una volta sola
- [ ] TV in scorrimento veloce, salto dal browser: il browser riparte senza aspettare. Poi annullare sulla TV: raggiunge il browser. Ripetere confermando: saltano entrambi al punto della TV
- [ ] Lo stesso con la ricerca dei sottotitoli sulla TV (chiudendo, e scaricandone uno)
- [ ] Serie con titoli di coda riconosciuti e avvio automatico: nei titoli la scheda non conta; il conto parte a video finito; OK sulla scheda durante i titoli porta avanti anche il browser
- [ ] «Mostra prossimo» su Mai, avvio automatico spento: a fine episodio la TV resta nel player; il «successivo» dal browser la porta avanti. All'ultimo episodio esce come sempre
- [ ] Con i sottotitoli «tornando indietro» accesi: indietro dal browser, non compaiono; indietro dalla TV, compaiono
- [ ] Film con due versioni di durata diversa, sulla TV scelta la non principale: fuori dal gruppo si apre la tua; in gruppo la principale, con l'avviso; poi fuori di nuovo la tua
- [ ] Lo stesso film lasciato a metà nell'altra versione: «Crea un gruppo» non propone il suo punto e apre la principale
- [ ] Film con 4K e 1080p di uguale durata: nessuna differenza
- [ ] Dopo il gruppo, «visto» e punto di ripresa sono sul film, e in coda compare una volta
- **Limite, browser**: il browser può aprire un'altra versione se quell'utente l'aveva lasciata a metà; allora si allineano i minuti, non le scene
- **Limite, «Continua a guardare»**: se la scheda da cui crei il gruppo è già un'altra versione, il gruppo usa quella
- [ ] Cambiare audio, sottotitoli e qualità sulla TV: il browser non si ferma, poi la TV si riallinea
- [ ] Gruppo creato dal browser: sulla TV compare la voce nel menu; entrando si apre il video
- [ ] Uscire dal player con Indietro: il browser continua
- [ ] Staccare la rete alla TV: avviso, il video continua, dopo 15 s la finestra; riattaccare: si chiude e si riallinea
- [ ] Permesso tolto all'utente della TV: nessuna voce; con «solo entrare»: niente «Crea un gruppo»
- [ ] Senza gruppo: player come prima

## Serie, Riprendi e copertine (2 gennaio 2027)

- [ ] Serie: da una stagione a un episodio comandi e trama si danno il cambio senza sovrapporsi, senza scatti anche tornando a metà
- [ ] Trama lunga su un'immagine chiara: leggibile; non tocca le stagioni
- [ ] «Riprendi» con poco visto: l'inizio della barra si vede
- [ ] Copertine: angoli lisci (nessuna scaletta), bordo bianco senza fessure, righe fluide

## Passaggi e angoli di finestre (2 gennaio 2027)

- [ ] Episodi: il testo scorre nel verso giusto senza lampeggi; a tasto tenuto cambia subito
- [ ] Destra sull'ultimo e sinistra sul primo episodio: stagione giusta, anche con il server lento; il menu non si apre
- [ ] «Riprendi»: la barra non sporge; con il focus è grigia
- [ ] Finestre, pannelli, accesso e impostazioni: angoli lisci, righe dentro gli angoli, altezza che cambia fluida

## Musica (mai provata su TV)

- Libreria e le sue schede; artista e album; Indietro dopo alcuni brani.
- In riproduzione: Giù apre la coda, spostare e togliere un brano, Su va ai testi, visualizzatore.
- Playlist musicale: riprodurre, spostare, togliere.

## Live TV (mai provata su TV)

- Scorrere la guida in su, in giù e di lato; la linea dell'ora avanza da sola.
- Dalla prima riga Su va alle schede; dai canali Sinistra apre il menu.
- Registrare e annullare un programma e una serie.
- In diretta il player dice il programma, senza «Finisce alle».

## Dopo un uso lungo

- [ ] Un'ora di uso normale: nessun rallentamento, nessuna chiusura, nessun lampeggio di loghi o sfondi
