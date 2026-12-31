# Riproduzione: comportamento del player

Ricavato dal codice di `feature/app-ui-redesign` il 23 dicembre 2026. Il documento originale in `docs/` non è mai arrivato nel repository (`docs/` è in `.gitignore`) ed è considerato perso: dove il motivo di una scelta non risulta dal codice, dai commit o dalle decisioni note del proprietario, è scritto **motivazione non nota**. L'aspetto grafico è in [`DESIGN_SYSTEM.md`](DESIGN_SYSTEM.md).

**Niente di ciò che segue è stato provato su Fire TV dopo i ritocchi del 23 dicembre 2026** (vedi `player/RITOCCHI_2026-12.md`).

Percorsi relativi ad `app/src/main/java/com/github/damontecres/wholphin/ui/playback/`.

## Dove sta il codice

| File | Contenuto |
|---|---|
| `PlaybackPage.kt` | Pagina: modalità, Back, Up Next, sottotitoli, collegamento tra le parti |
| `PlaybackKeyHandler.kt` | Telecomando a controlli nascosti |
| `ControllerViewState.kt` | Visibilità dei controlli e scomparsa automatica |
| `PlaybackDialog.kt` | Tipi di pannello e impostazioni che ricevono |
| `overlay/PlaybackOverlay.kt` | Controlli, focus, tasti dei pannelli |
| `NextUpEpisode.kt` | Scheda Up Next e countdown |
| `personal/ScrubState.kt`, `ScrubKeyHandler.kt`, `ScrubOverlay.kt`, `DirectionalPressDetector.kt` | Salto e scorrimento veloce |
| `personal/PauseScreen.kt` | Schermata di pausa |
| `personal/PlayerPanel.kt`, `PlayerPanels.kt`, `SubtitleSearchPanel.kt` | Pannelli |
| `personal/PlayerWidgets.kt`, `PlayerTheme.kt`, `TechnicalInfo.kt` | Componenti e valori grafici |
| `personal/SkipSeconds.kt`, `LonePlayKey.kt`, `ControlsMotion.kt`, `PlayerLoading.kt`, `PlayerError.kt`, `PlayerDebugInfo.kt` | Secondi saltati, Play/Pausa da solo, movimento dei controlli, caricamento, errore, informazioni di debug |
| `personal/CinematicExpand.kt`, `FilmCrossfade.kt` | Transizioni di Up Next |

I tasti dei pannelli usano `NamedKeys` di `../redesign/NamedKeys.kt`, lo stesso delle schede di film e serie: icona e nome sempre visibile, senza fondo a riposo. Dal 26 dicembre 2026 è cambiato **solo l'aspetto** (`app-ui/nuovo-stile.md`): disposizione, comandi e funzionamento sono quelli di prima.

## Telecomando a controlli nascosti

- **Sinistra/destra, pressione breve**: salta indietro/avanti di quanto impostato, al rilascio. Compare solo la quantità saltata, sul lato della direzione; le pressioni consecutive nella stessa direzione si sommano. Tre punte sottili e vicine, nella direzione del salto (proposta A, scelta dal proprietario il 27 dicembre 2026), attraversate da una luce a ogni pressione, con sotto il totale («+30 s», «−10 s») a 20 sp semi grassetto; ombra morbida e uniforme sotto punte e cifre, nessun contorno netto né riquadro, 800 ms dall'ultima pressione (`personal/SkipSeconds.kt`). Compare in 120 ms e svanisce negli ultimi 200. Premendo ancora la luce prosegue da dov'è, senza ripartire. Cifre di larghezza uguale e punte ferme mentre il totale cresce. Cambiando direzione un lato svanisce mentre compare l'altro. Lo spostamento parte sempre subito.
  Con la preferenza **«Modalità barra di avanzamento con D-Pad»** (Avanzate, Riproduzione, dopo la scala del contenuto; rimessa dal proprietario il 23 dicembre 2026) alla quantità saltata si aggiunge (`personal/DpadSeekPreview.kt`):

  | Scelta | Cosa si aggiunge |
  |---|---|
  | Minimale (predefinita) | linea di 3 dp sul bordo inferiore, a tutta larghezza, bianca, fino alla posizione di arrivo |
  | Trickplay | barra e tempi (trascorso e rimanente) nello stesso posto dello scorrimento, con **una** anteprima sopra il punto di arrivo, senza vicine, che non esce dallo schermo; senza trickplay, solo la barra |
  | Nessuno | niente |

  La posizione e l'anteprima si aggiornano a ogni pressione; compaiono e spariscono insieme ai secondi saltati, con la stessa dissolvenza (`SkipFade`). Con Trickplay i secondi stanno poco più in alto, così l'anteprima non li copre mai (`seekPreviewLift`). Quando parte lo scorrimento veloce o compaiono i controlli, spariscono subito. Non compaiono con i controlli visibili, durante Up Next, sul fotogramma pulito, né con i tasti multimediali. Sempre da sinistra a destra, anche nelle lingue da destra a sinistra. Il salto in sé è identico nelle tre scelte.
- **Sinistra/destra, pressione lunga** (alla prima ripetizione del tasto): scorrimento veloce. Lo stesso gesto non salta mai due volte.
- **OK**: mette in pausa e mostra i controlli, con il focus su Play/Pausa. Se il video è già in pausa, o non è ancora comparso, li mostra soltanto. Con «pausa con un clic» attiva, o con il cerchio a schermo, mette in pausa o riprende senza aprirli (con l'eventuale salto indietro alla ripresa).
- **Su, giù** e gli altri tasti direzionali: mostrano i controlli, senza mettere in pausa.
- **Tasti multimediali**: Pausa, Play e Play/Pausa mostrano solo il cerchio; avanti/indietro saltano; successivo/precedente cambiano titolo; sottotitoli e audio aprono il pannello; stop esce.

## Controlli

In alto a sinistra: **Esci**, **Riavvia** (diventa **Precedente** nei primi secondi, se esiste un precedente), **Successivo** (solo se esiste; l'etichetta dice se episodio, film o elemento). In alto a destra: titolo, episodio oppure anno e durata, ora di fine, orologio se attivo.

In basso: riga con **Play/Pausa** (l'unico tasto rotondo), tempo trascorso, barra, tempo rimanente; sotto, le informazioni tecniche a sinistra (dai dati reali della sessione, ciò che non è noto non compare) e i tasti dei pannelli a destra: Audio, Sottotitoli, Sì/No (sottotitoli), Capitoli, Coda, Impostazioni. Compaiono solo quelli con qualcosa da offrire; Sottotitoli c'è sempre, perché permette anche di cercarli e scaricarli.

**Pulsante Salta** (intro, sigla finale, riassunto, anteprima, pubblicità): **un solo componente** (`personal/SkipButton.kt`, deciso dal proprietario il 23 dicembre 2026), **nello stesso posto** con e senza controlli: a destra sopra la barra, col margine `PlayerTheme.ScreenPadding`. Quando i controlli compaiono o spariscono non si sposta e non è mai doppio.

- Aspetto dei tasti del player: altezza 46 dp, raggio 6, icona `personal_ic_next` a 22 dp e testo; a riposo `MainKeySurface`, con il focus bianco pieno e testo scuro, senza ingrandimento né ombra. Niente alone né lampeggio.
- A controlli nascosti: compare in dissolvenza (250 ms, uscita 150 ms), senza scurire il video, già con il focus, per 10 secondi; OK salta, Back lo chiude senza uscire. Con «ignora» e «salta da solo» niente cambia. Non compare durante i secondi saltati e la barra del D-Pad, quindi non si sovrappongono.
- A controlli visibili: si raggiunge con ↑ da Play/Pausa; dopo il salto il focus torna lì.
- **Mai sopra il caricamento** (difetto visto sulla Fire TV con un'intro dal secondo 0): con o senza controlli il pulsante compare solo dopo il primo fotogramma dell'elemento e a riproduzione partita (`presentationState.coverSurface` falso e stato `READY`), anche passando all'episodio successivo. I 10 secondi partono da quando è visibile. Se il video si ferma a caricare a pulsante già comparso, il pulsante resta e il conto si sospende. Se la superficie torna coperta (nuovo elemento o ricarica del flusso) il pulsante sparisce subito e il conto riparte quando ricompare.
- Il file upstream `overlay/SkipSegmentButton.kt` resta, inutilizzato.

### Focus

- Ogni volta che i controlli compaiono, il focus va su **Play/Pausa**.
- La barra **non riceve mai il focus**. Con il focus su Play/Pausa diventa più spessa e sinistra/destra muovono il video (breve: salto; lunga: scorrimento veloce).
- ← dal primo tasto in basso non sposta il focus.
- Da Play/Pausa: giù va ai tasti dei pannelli (all'ultimo usato), su va a Salta se presente, altrimenti a Esci.
- Dai tasti in alto si scende a Play/Pausa; dai tasti dei pannelli si sale a Play/Pausa.
- Chiuso un pannello, il focus torna sul tasto che l'ha aperto.

### Scomparsa e Back

- **Entrata e uscita**: tasti, titolo e informazioni di debug scendono dall'alto e risalgono; barra e tasti in basso salgono e riscendono. Stessa distanza e stessi tempi (`personal/ControlsMotion.kt`). Il velo sfuma senza muoversi. Quando parte lo scorrimento veloce tutto sparisce subito.
- I controlli si nascondono da soli dopo il tempo impostato. Restano in pausa, con un pannello aperto e con il focus nelle informazioni di debug.
- **Back** a controlli visibili li nasconde. In pausa lascia il **solo fotogramma**, senza alcuna icona, finché non si preme un altro tasto o la riproduzione riprende.
- Back con un pannello aperto chiude il pannello.

## Schermata di pausa

Dopo **2 secondi** di pausa con i controlli visibili, il video si scurisce (di più a sinistra) in circa 600 ms e compare il logo del film o della serie; se il logo manca, non si carica o i loghi sono disattivati, compare il titolo. Sta sotto i controlli, che restano utilizzabili.

- Spostarsi tra i tasti non fa ripartire l'attesa.
- La fanno sparire e ripartire: ripresa, salto nel video, controlli nascosti, apertura di un pannello (compreso il ritardo sottotitoli). Chiuso il pannello, l'attesa di 2 secondi ricomincia.
- Non compare durante lo scorrimento veloce, il caricamento, Up Next, con un pannello aperto o con le informazioni di debug.

## Il cerchio di Play/Pausa da solo

`personal/LonePlayKey.kt`, deciso dal proprietario il 27 dicembre 2026; sostituisce l'icona di pausa al centro. A controlli nascosti compare solo il cerchio del player, bianco pieno, nello stesso posto e della stessa misura.

- **Quando**: con i tasti Pausa, Play e Play/Pausa del telecomando, e con OK se è attiva «pausa con un clic». Mai per avvio, caricamenti, salti, cambio di titolo o pause decise da altri. Il tasto lo esegue la sessione multimediale: la pagina lo osserva e aspetta l'effetto (al massimo un secondo), così il cerchio nasce con l'icona giusta.
- **Tempi**: resta 2 s dopo la pausa e 1,3 s dopo la ripresa, da ogni pressione. Sale come i comandi in basso (180 ms) ma è opaco in 90; esce come loro.
- **OK con il cerchio a schermo**, anche mentre esce: mette in pausa o riprende, con l'eventuale salto indietro alla ripresa. L'icona cambia sul posto e il tempo riparte.
- **Aprendo i controlli** resta fermo dov'è e copre il tasto vero, che non si disegna finché tutto è al suo posto; poi gli lascia il posto.
- Sparisce in dissolvenza quando si salta con ← o →, subito con scorrimento veloce, Up Next, schermo di caricamento e ricerca dei sottotitoli. Il pulsante Salta può stare insieme al cerchio e ha la precedenza su OK.

## Scorrimento veloce

Si avvia con la pressione lunga (a controlli nascosti o su Play/Pausa). Il video va in pausa, i controlli spariscono **subito, senza dissolvenza** (con sfumatura e schermata di pausa, altrimenti si vedrebbero due barre sovrapposte) e restano la pellicola di anteprime e la barra.

**Tenendo premuto**, come su Netflix (indicazione del proprietario, 23 dicembre 2026; sostituisce gli scatti ogni 40 s):

- il riquadro al centro è fisso e al suo interno si susseguono **tutte** le anteprime, una dopo l'altra: con intervallo trickplay di 10 s sono 18 al secondo, cioè **180 s di video al secondo**, qualunque sia la frequenza di ripetizione del telecomando;
- nessuno scorrimento orizzontale: ogni immagine sostituisce la precedente, senza movimento né dissolvenza;
- le vicine sono le anteprime adiacenti, cambiano insieme a quella centrale e hanno opacità 45%;
- tempo e barra indicano sempre l'anteprima al centro;
- il ritmo segue il tempo reale. Avanza **al massimo di un'anteprima per fotogramma**: dopo un fotogramma in ritardo recupera una alla volta, senza saltarne;
- si ferma all'inizio e alla fine; si ferma anche se per 500 ms non arrivano ripetizioni del tasto.

La velocità è `SCRUB_SPEED` in `personal/ScrubState.kt`. L'intervallo tra le anteprime è quello di `scrubStepMs`: il primo multiplo dell'intervallo trickplay di almeno 10 s.

**Al rilascio** si resta sull'anteprima mostrata e le vicine tornano al 100% in 150 ms. Poi:

- **sinistra/destra, pressione singola**: un'anteprima (10 s);
- **OK o Play**: va a quel punto e riproduce;
- **Back**: annulla e torna com'era prima (posizione, riproduzione, controlli). La pellicola sparisce **subito, senza dissolvenza**, per non sovrapporsi ai controlli che ricompaiono.

Se la riproduzione riparte da un altro comando, o cambia titolo, lo scorrimento termina senza saltare. Senza immagini trickplay la velocità è la stessa e si vede solo la barra.

**Fogli di anteprime** (`rememberTrickplaySheets`): il foglio della posizione attuale e il successivo si caricano appena compaiono i controlli, poi seguono la direzione di marcia; al massimo 3 in memoria. Sono decodificati in RGB_565 fuori dal thread principale e preparati per la GPU (`prepareToDraw`) prima di servire. Se un foglio non è pronto resta l'ultima immagine disponibile, mentre tempo e barra continuano; il riquadro scuro compare solo se non c'è ancora nessuna immagine. A controlli nascosti il caricamento parte **alla prima pressione di ← o →**, prima di sapere se sarà lunga; anche una pressione breve quindi decodifica un foglio. Con la modalità D-Pad «Trickplay» il foglio del punto di arrivo resta finché l'anteprima è a schermo. Senza scorrimento né controlli i fogli vengono liberati dopo un secondo.

**Scaricamento in anticipo** (`PlaybackViewModel.prefetchTrickplay`, `personal/TrickplayPrefetch.kt`): a inizio riproduzione tutti i fogli finiscono **solo nella cache su disco**, senza essere decodificati né tenuti in memoria, **uno alla volta** perché il video abbia la precedenza sulla rete, partendo da quello della posizione di avvio e poi in avanti fino alla fine e dal principio. Con la cache su disco disattivata non si scarica niente in anticipo. Cambiando titolo o uscendo lo scaricamento si interrompe. In memoria restano quindi solo i fogli del player (al massimo 3).

## Pannelli

Si aprono sopra i controlli, a destra. Il D-pad non ne esce; Back li chiude (le sottopagine delle impostazioni tornano alle impostazioni).

| Impostazione o funzione | Dove | Quando è disponibile |
|---|---|---|
| Traccia audio | Audio | se ci sono tracce |
| Sottotitoli: Nessuno, Solo forzati, tracce | Sottotitoli | sempre |
| Sottotitoli completi accesi e spenti, senza pannello | OK tenuto (o ☰) sul tasto «Sottotitoli»: con i completi li spegne, o torna ai forzati se c'erano; altrimenti accende i completi. Icona piena solo con i completi; avviso «Sottotitoli: …» | il tasto c'è sempre; senza sottotitoli lo dice; se non trova una traccia apre l'elenco |
| Cerca e scarica sottotitoli (lingua, risultati, download) | Sottotitoli | attivo con il permesso di gestione sottotitoli |
| Capitoli (miniatura, orario, capitolo in corso) | Capitoli | se ci sono capitoli |
| Coda completa, compresi gli elementi già visti, con avanzamento | Coda | con più di un elemento, intro escluse; gli elementi hanno solo i dati da mostrare (`QueueItemFields`), il resto si legge quando stanno per partire |
| Velocità di riproduzione | Impostazioni | disattivata con il passthrough audio (salvo MPV) |
| Adattamento video | Impostazioni | non con MPV |
| Ritardo sottotitoli | Impostazioni | solo con MPV; durante la regolazione si vede solo il suo pannello |
| Guarda insieme: persone del gruppo, «Esci dal gruppo» | tasto «Insieme» | solo in un gruppo |
| Bitrate massimo | Impostazioni | sempre |
| Informazioni di debug | Impostazioni | sempre |
| Timer di spegnimento: Spento, 15, 30, 45, 60, 90 minuti, Fine episodio o film | Impostazioni (tempo rimasto anche accanto all'orologio) | sempre; non salvato, vale fino all'uscita dal player. A un minuto dalla fine un avviso con «Altri 15 minuti», al posto del pulsante Salta (sopra, se c'è); scaduto, pausa |

«Modalità barra di avanzamento con D-Pad» non sta nei pannelli: è nelle impostazioni dell'app (Avanzate, Riproduzione), come in upstream. Era stata nascosta nel commit `cb6346cd` (motivazione non nota) e rimessa il 23 dicembre 2026. I valori salvati non sono mai cambiati.

Cambiando l'audio verso un'altra lingua, i sottotitoli si adeguano secondo l'impostazione «Quando cambio la lingua dell'audio, i sottotitoli» (Impostazioni, Audio e sottotitoli), con un avviso breve («Audio: … · Sottotitoli: …»). Un secondo cambio durante il primo è ignorato.

Con «Sottotitoli tornando indietro» acceso (Impostazioni, Audio e sottotitoli), un salto indietro a sottotitoli spenti li mostra fino al punto lasciato; per l'app restano spenti (la pressione lunga su «Sottotitoli» li accende davvero). Solo entro «Salto massimo» (riga sotto, visibile con l'interruttore acceso; 1:00 di partenza): conta la distanza dal punto lasciato più avanzato, anche con più pressioni.

Durante la ricerca dei sottotitoli la riproduzione è in pausa e riprende all'uscita se era attiva.

## Guarda insieme (SyncPlay)

Compare solo se server e utente lo permettono, e mai con il player esterno. Restano fuori musica, Live TV e foto. Fuori da un gruppo il player è identico a prima.

- **Entrare**: «Guarda insieme» nel menu di un film, episodio o video (dopo «Riproduci»), con «Crea un gruppo» (se già iniziato: «da …» o «dall'inizio») e i gruppi aperti; oppure dalla voce del menu principale, che c'è solo se esiste un gruppo. Con il solo permesso di entrare non si crea. Il nome del gruppo è il film o la serie, mai l'episodio.
- **Nel gruppo**: play, pausa e salti (tasti, barra, capitoli, «Salta», dispositivo remoto) si chiedono al gruppo. Durante lo scorrimento veloce o la ricerca dei sottotitoli gli altri proseguono e non aspettano questa TV, neanche se intanto saltano; alla conferma si salta tutti, annullando la TV torna dove è il gruppo. Le pause del sistema restano solo su questa TV. Tasti e barra come sempre, più il tasto «Insieme» (persone ed «Esci dal gruppo»).
- **Episodio successivo**: si muove tutto il gruppo, una volta sola. Il conto alla rovescia parte solo a video finito: nei titoli di coda la scheda può comparire, senza conto, e passa solo con OK (per tutti). Con «Mostra prossimo» su Mai e senza avvio automatico, a fine episodio la TV resta nel player e segue il gruppo finché la coda continua. «Stai ancora guardando?» si vede solo a te: se il gruppo va avanti senza risposta, esci. Il timer di spegnimento ti fa uscire e mette in pausa solo la tua TV.
- **Versioni**: se le versioni di un film durano in modo diverso (oltre 2 s), nel gruppo si apre la principale (la sorgente con l'id dell'elemento in coda), anche se ne avevi scelta un'altra: compare «In gruppo si usa la versione principale». La scelta salvata non cambia; audio e sottotitoli si scelgono sulla versione aperta, e ciò che cambi lì non si salva. Con durate uguali, tutto come sempre.
- **Restano tuoi**: visto e punto, audio, sottotitoli, qualità (mentre la TV ricarica gli altri non aspettano), niente spoiler. I salti automatici diventano il tasto «Salta». I sottotitoli tornando indietro compaiono solo se torni indietro tu. Velocità nascosta, ripresa senza passo indietro, niente intro del cinema.
- **Numero delle persone**: con i comandi è accanto all'ora; a comandi nascosti compare per 3 s quando entri e quando qualcuno entra o esce, poi sfuma.
- **Avvisi**: uno alla volta in alto al centro (pausa, salto con freccia, chi entra e chi esce). L'attesa è al centro con il cerchio. Il server non dice chi ha messo in pausa o saltato.
- **Rete caduta**: il video continua con un avviso breve; dopo 15 s una finestra in alto con «Riprova ora» e «Continua senza gruppo», che si chiude da sola al ritorno.
- **Uscire** dal player è uscire dal gruppo, senza fermare gli altri.

## Up Next

- I controlli vengono chiusi e non esistono: restano il video rimpicciolito (66% della larghezza per le serie, 60% per i film) e la scheda del successivo sotto.
- La scheda mostra la miniatura (episodi) o il poster (film), nome della serie, titolo, dati e trama. Il countdown riempie l'immagine da sinistra con una patina bianca, con i secondi al centro; senza riproduzione automatica c'è l'icona play.
- Selezionare il video riporta a schermo intero. **Back**: ferma il countdown; poi, se il video è in riproduzione, chiude Up Next, altrimenti esce. I tasti di salto e traccia non raggiungono il player.
- Passaggio al successivo: **serie**, l'immagine si espande a schermo intero (Cinematic Expand, 650 ms); **film**, solo dissolvenza incrociata di 400 ms, senza zoom né deformazioni (decisione del proprietario).

Nella ricerca il campo della lingua ha l'aspetto di una voce del pannello (bianco pieno con il focus); tastiera e tasto Cerca sono quelli di un normale campo di testo. Dopo «Cerca» la tastiera viene chiusa con `LocalSoftwareKeyboardController.hide()` (voce 3 di `PERSONAL_CHANGES.md`) e il focus va al primo risultato; senza risultati resta sul campo, a tastiera chiusa.
- **«Stai ancora guardando?»** (30 dicembre 2026): se il prossimo video partirebbe da sé ma il telecomando non è toccato da più delle ore scelte in «Chiedi se stai ancora guardando», Up Next non si apre nei titoli di coda; a video finito la scheda ha il titolo «Stai ancora guardando?» e due tasti, **Continua** (già scelto) ed **Esci**. Nessun conto, nessun velo, video non selezionabile; Indietro esce. Con un'introduzione in mezzo si chiede prima di essa. Con «Mostra prossimo» su Mai non si chiede.

## Caricamento, errore, informazioni di debug

`LoadingPage`, `ErrorMessage`, `PlaybackDebugOverlay`, `PauseIndicator` e `SkipIndicator` di upstream restano intatti: il player usa i componenti di `personal/`.

- **Nessun salto durante il caricamento** (`personal/SeekGate.kt`): finché non compare il primo fotogramma dell'elemento, anche passando al successivo, ←/→ e i tasti avanti/indietro del telecomando non fanno nulla, a controlli nascosti e su Play/Pausa. Una pressione iniziata prima vale solo dopo il rilascio. Se il video è partito e si ferma a caricare, il salto funziona.
- **Caricamento** (lo stesso anello delle altre pagine della nuova interfaccia): anello di 40 dp, tratto 3 dp, bianco su traccia bianca al 20%, solo se l'attesa supera **400 ms**. All'avvio su nero (l'attesa non riparte tra una schermata di caricamento e la successiva), durante il film senza scurire lo schermo. Sotto il tratto c'è un bordo scuro fermo (nero 50%) per le scene bianche.
- **Errore**: a sinistra con i margini del player su fondo scuro; titolo, tasto squadrato «Invia i log» (con il focus), poi messaggio e tutte le cause.
- **Informazioni di debug**: stessi dati, con fondo, raggio e carattere dei pannelli. Se upstream aggiunge righe a `PlaybackDebugOverlay`, vanno riportate in `PlayerDebugInfo`. Le righe delle tracce restano `PlaybackTrackInfo` di upstream.

## Sottotitoli a schermo

Con i controlli visibili l'area dei sottotitoli si riduce al 70% per non finire sotto i controlli. Durante lo scorrimento veloce sono nascosti.

## Test

`app/src/test/java/.../ui/playback/`: `PlaybackPageInteractionTest` (telecomando sulla pagina vera), `PlayerPanelsTest` (pannelli), `personal/SeekInputTest` (pressioni e scorrimento).
