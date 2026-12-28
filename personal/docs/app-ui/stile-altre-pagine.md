# Stile definitivo: librerie, playlist, Scopri, ricerca, persone e finestre

28 dicembre 2026. Disegni approvati dal proprietario prima del lavoro. Vale solo con «Nuova interfaccia». Funzioni, voci, ordine e valori salvati non cambiano.

## Che cosa cambia

| Pagina | Prima | Adesso |
|---|---|---|
| Librerie | icone in riquadri, nomi nascosti | comandi con icona e nome sempre visibile; sotto, accanto al numero di titoli, ordine e filtri in uso |
| Ordina, Filtri, Vista | riquadri grigi | gli stessi pannelli delle impostazioni; i valori si aprono in un pannello; «Azzera filtri» sempre visibile, attenuato se non serve |
| Raccolte | comandi vecchi | racconto, tasti e righe come nella scheda film |
| Playlist | un riquadro per ogni azione della riga | una riga sola per titolo, immagine larga; «Finisce alle…» solo per il titolo con il focus; le azioni sono tutte raggiungibili |
| Scopri | colori e bordi per stato | un solo segno bianco per scheda, stato in parole con il focus; nessun titolo o anno sotto le schede principali |
| Ricerca | campo e finestra vocale di Wholphin | campo comune (`FormField`), finestra vocale nuova (`search/VoicePanel.kt`) |
| Persone | testo e sfondo vecchi | foto, dati in una riga, biografia di tre righe, colori della persona come sfondo |

**Immagine di una riga di playlist**: quella larga; se manca, lo sfondo del titolo; se manca anche quello, la locandina intera nello stesso spazio. Le righe restano allineate.

**Segni di Scopri** (`DiscoverStatus.kt`): disponibile, disponibile solo in parte ed escluso hanno un segno proprio. Richiesto e in arrivo hanno lo stesso segno, come prima, e si distinguono dalle parole con il focus.

## Altre finestre sistemate

- «Aggiungi a playlist» (con ricerca e creazione) e «Riproduci come?»
- domande di conferma, elenchi, testi lunghi, trama e informazioni, errori
- spostamento degli elementi nelle impostazioni
- campi di accesso, server, profili e PIN: superfici comuni al posto del grigio
- licenze, aggiornamento, scaricamento, informazioni tecniche

Restano com'erano, per scelta: finestra del programma TV, musica, Live TV, foto, personalizzazione della Home. Il rosso di errori e cancellazioni nelle impostazioni e nell'accesso è rimasto.

La pagina del singolo episodio non è stata rifatta: vedi «Episodi e stagioni aperti da soli» nella voce 15 di `PERSONAL_CHANGES.md`.

## Controlli

Eseguiti a gruppi, solo sulle parti toccate: librerie, raccolte, playlist, pannelli, Scopri, ricerca, persone, ☰, menu, temi, sfondo, scheda serie, impostazioni, accesso, pannelli e comandi del player, righe della Home e scorrimento verticale: 471 test, 1 saltato. Quattro non passavano:

- tre avevano misure vecchie (margine delle librerie, distanza tra tasto e pannello): aggiornate;
- uno ha trovato un difetto vero. In Scopri ogni pressione di su o giù ricomponeva tutte le righe. Corretto in `DiscoverRowsTab.kt`; le schede non preparano più scritte che non si vedono.

Dopo le correzioni le classi interessate sono state rieseguite e passano. Il codice compila (`compileDefaultDebugKotlin`). Schermate con dati inventati in `stile-altre-pagine/`.

**Da fare prima del prossimo APK**, per decisione del proprietario: suite completa, ktlint, `lintDefaultRelease` (non oltre 252 errori), `assembleDefaultRelease` e `assembleDefaultDebug`.

## Solo sulla TV

- leggibilità dei comandi e delle note da lontano, in tutti i temi
- fluidità di griglie, playlist lunghe e Scopri su Fire TV Stick 4K, e memoria dopo un uso lungo
- ☰, Indietro e OK tenuto premuto con il telecomando vero nelle pagine e nelle finestre riviste
- ricerca vocale e tastiera di Fire TV
- immagini mancanti o di forma insolita con una libreria vera
- stati e richieste di Scopri con un server Seerr vero
- episodi e stagioni aperti dalle righe della home di Android TV
