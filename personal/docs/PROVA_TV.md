# Prova sulla TV

Da spuntare dopo l'installazione, in ordine di importanza. Tutto questo è stato controllato solo con i test, non su una Fire TV.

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

## Funzioni del 29 dicembre

- [ ] **Riduci memoria video** (Impostazioni → opzioni di ExoPlayer): stesso film pesante da spento e da acceso, uscendo dal player in mezzo; salti avanti e indietro senza attese insolite
- [ ] **Salta riassunti → Solo se continuo la serie** (serie con segmenti «Recap»): finito un episodio, nel successivo il riassunto si salta; rientrando nello stesso episodio compare il pulsante; con «Successivo» a metà, pulsante
- [ ] **Sottotitoli Sì/No**: film con due lingue, scegli la seconda, spegni, riaccendi: torna la seconda; esci a sottotitoli spenti, rientra, accendi: ancora la seconda. Ripeti con l'episodio successivo, con un sottotitolo esterno e con MPV. Con audio, capitoli e coda (sei tasti) le informazioni tecniche a sinistra si leggono ancora
- [ ] **Sigle di lingua**: nel pannello Sottotitoli e nella scelta delle tracce dalla scheda i nomi delle lingue sono giusti e la lingua preferita è in cima (sottotitolo esterno `it`, traccia interna `ita`). Prima di installare, annotare audio e sottotitoli di tre titoli già scelti a mano: dopo sono uguali. Tasto Sì/No dei sottotitoli su un titolo già usato: torna la stessa traccia. In modalità Intelligente, con audio nella propria lingua, i sottotitoli non compaiono anche se le sigle sono diverse (`it` e `ita`)
- [ ] **Filtro per lingua** (nuova interfaccia, librerie film e serie → Filtra): «Lingua audio» e «Lingua sottotitoli» mostrano le lingue del tuo server; scegliendone una o due i risultati sono giusti, anche per le serie; «Azzera filtri» li toglie
- [ ] **Una voce per serie**: due episodi della stessa serie a metà e uno di un'altra finito: una scheda ciascuna, con l'episodio giusto, anche nella riga della schermata iniziale di Android TV; film tutti presenti; «Vedi altro» e «Togli»
- [ ] **Visto passando al prossimo**: «Successivo» appena iniziano i titoli di coda, esci: il primo è visto e non è in «Continua a guardare»; a metà episodio resta da riprendere; lo stesso riguardando un episodio già visto; serie senza segmenti, all'80%; uscire con Indietro all'80%: come prima
- [ ] **Stai ancora guardando?**: con 1 ora, lascia andare gli episodi senza toccare il telecomando: compare la domanda alla fine del video (non nei titoli di coda); Continua riparte e il conteggio ricomincia; Esci e Indietro tornano alla pagina di partenza; senza risposta parte il salvaschermo, e il tasto che lo chiude non preme Continua
- [ ] **Timer di spegnimento** (player → Impostazioni): 15 minuti: tempo rimasto, avviso, «Altri 15 minuti», pausa, salvaschermo, punto salvato rientrando; timer che attraversa due episodi; «Fine episodio» con l'avvio automatico acceso; uscendo e rientrando è Spento
- [ ] **Audio in lingua originale** (Impostazioni → riproduzione): prima controlla in Jellyfin che tre titoli abbiano la lingua originale; film straniero con due lingue, serie straniera, titolo con audio già scelto a mano (non cambia), titolo senza il dato (come prima)
- [ ] **Sottotitoli che seguono l'audio** (film con due lingue, completi e forzati in entrambe): italiano senza sottotitoli → inglese: forzati inglesi; ritorno: spenti. Da completi: completi, e ritorno. Scegliere un sottotitolo nel mezzo e tornare: resta. Episodio successivo e ritorno. Tasto Sì/No dopo un cambio. Le tre scelte e l'interruttore. Con MPV e con un sottotitolo esterno
- [ ] **Sottotitoli tornando indietro** (film con sottotitoli interni, spenti): 10 s indietro, compaiono e spariscono al punto lasciato, senza attese in più; tre pressioni; scorrimento veloce; ripresa dalla pausa (niente); uscire e rientrare (spenti); sottotitolo solo esterno (niente); con ASS e libass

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
- [ ] ☰ in altre pagine fa ciò che fa OK tenuto premuto
- [ ] Il tasto Home con un pannello aperto, poi il ritorno nell'app
- [ ] Album o brano: OK tenuto → «Riproduci», in Home, Consigliati e playlist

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

## Dopo un uso lungo

- [ ] Un'ora di uso normale: nessun rallentamento, nessuna chiusura, nessun lampeggio di loghi o sfondi
