# Design system

Aggiornato il 28 dicembre 2026: stile approvato dal proprietario il 26 ([`app-ui/nuovo-stile.md`](app-ui/nuovo-stile.md)) e correzioni dopo la prova su Fire TV ([`app-ui/nuovo-stile-correzioni.md`](app-ui/nuovo-stile-correzioni.md), [`app-ui/perfezionamenti.md`](app-ui/perfezionamenti.md)). I valori stanno in `ui/redesign/NewLook.kt`, `RedesignTokens.kt`, `Motion.kt`, `NamedKeys.kt`, `PageBackdrop.kt` e `ui/playback/personal/PlayerTheme.kt`. Il comportamento del player è in [`PLAYBACK_UI.md`](PLAYBACK_UI.md).

Vale per tutta l'app: dal 30 dicembre 2026 la nuova interfaccia è l'unica. Tutte le pagine nuove hanno lo stesso stile, comprese librerie, raccolte, playlist, Scopri, ricerca, persone e finestre ([`app-ui/stile-altre-pagine.md`](app-ui/stile-altre-pagine.md)). La finestra del programma TV non è rivista. La guida TV è descritta più sotto.

## Caratteri

**Instrument Sans**, in `personal/res/font/`, un file per peso (400, 500, 600 e un 600 più stretto per i titoli): Android 7 non sa scegliere il peso di un carattere variabile. Licenza SIL OFL 1.1 in `personal/res/raw/instrument_sans_license.txt`, dentro l'APK. Gli alfabeti che mancano usano il carattere di sistema.

| Ruolo | Misura | Uso |
|---|---|---|
| Titolo | 54 sp, scende a 46, 40, 36 se non entra | film, serie, evidenza, pausa |
| Titolo piccolo | 36 sp | scheda con il focus |
| Intestazione | 20 sp | righe, menu, episodio successivo (18 le stagioni) |
| Testo | 16 sp, riga 23 | trama, dati, tasti principali, voci dei pannelli |
| Nota | 14 sp, riga 18 | nomi sotto le icone, etichette, dati tecnici |

Niente sotto i 14 sp nelle pagine già riviste. Durate in parole («2 h 14 min»), dati separati da un punto a mezza altezza.

## Colori

| Nome | Valore | Uso |
|---|---|---|
| `PageBackground` | `#0B0C0E` nel tema Neutro | fondo delle pagine |
| `Veil` | `#08090B` | scurisce le immagini; con «Colore dinamico» prende un accenno del colore dell'immagine, sempre altrettanto scuro |
| Pannelli | `#0F1012` al 95% nel player, pieno altrove, nel tema Neutro | |
| Focus | bianco, testo `#111214` | tasti, righe |
| `MainKeySurface` | `#53575D` all'85% | Play/Pausa, Salta |
| Tasto lungo | bianco all'11% | Riproduci/Riprendi della scheda, Riproduci e Dettagli in evidenza |
| Testo | bianco; dati al 72%, secondario al 70% | |

**L'accento del tema non colora più** focus, avanzamento, scelte e funzioni attive, né nel player né nelle pagine riviste: ciò che è attivo ha l'icona piena. Sottotitoli non cambia mai colore. I tasti squadrati `#555555` al 42% (`ControlSurface`) restano solo in ciò che non è rivisto.

### Tema applicazione e Colore secondario

**Tema applicazione** (`PageTheme.kt`, campo 102) cambia fondo, pannelli, menu, superfici, veli e immagini mancanti: Neutro (predefinito), Nero OLED, Viola, Blu, Verde, Rosso, Marrone. I colori si leggono da `LocalPageColors.current`, mai da costanti. Toni scuri e poco saturi; testi con contrasto di almeno 4,5:1 in ogni tema (`PageThemeTest`). Focus e barra di avanzamento restano bianchi; player e immagini a tutto schermo non prendono dominanti.

**Colore secondario** è l'impostazione di sempre (il «Tema dell'applicazione» di Wholphin), con gli stessi valori. Chi aveva scelto Nero OLED ha il tema Nero OLED finché non ne sceglie un altro.

`MaterialTheme` di tv-material modifica sempre la stessa istanza di `ColorScheme`: un `remember` che ha i colori come chiave non si aggiorna.

## Forme e spazi

**Tasti e righe** hanno una curva continua (`PlayerTheme.RowShape`, `ContinuousShape.kt`), senza stacco tra angolo e lato: |x/(w/2)|^nx + |y/(h/2)|^ny = 1, con r il minore tra w, h e 46 dp, nx = 4,6·w/r, ny = 4,6·h/r. Stessa forma a riposo, con il focus, premuti e nei bordi. Mai un angolo scritto a mano; il contorno si calcola una volta per misura. Attorno a un tasto o una riga, la zona illuminata dietro un menu ha la stessa forma (`keyShaped()`).

Angoli: copertine, finestre, pannelli, riquadri a comparsa e riquadro della trama hanno la stessa curva continua (`PlayerTheme.PanelShape` = `ImageShape`, massimo 23 dp: un solo punto, mai valori nelle pagine); segni sulle copertine e lettere dell'indice 4 dp (`SmallShape`); video 4 dp (`StageShape`). Spazi 4, 8, 16, 24, 48; margine dello schermo 48 dp. Nessun bordo e nessuna sfocatura.

## Tasti

| Tasto | Misura | A riposo |
|---|---|---|
| Riprendi/Riproduci (scheda) | tasto lungo (`LongKey`): 36 dp, almeno 220 di larghezza, icona 16, testo 16 sp; il tempo rimasto è accanto al nome | bianco all'11% |
| Gli altri comandi della scheda | 56 dp, almeno 84 | icona e nome sotto, **niente fondo, bordo o contorno** |
| Audio, Sottotitoli, Capitoli, Coda, Impostazioni (player) | 46 dp, almeno 62 | icona e nome **sempre visibile**, niente fondo |
| Play/Pausa | **cerchio** di 52 dp nello spazio di uno da 46, così la barra non si sposta; triangolo 1 dp a destra | `MainKeySurface` |
| Riproduci e Dettagli (in evidenza) | tasto lungo: 220×36 dp, **uno sotto l'altro** | bianco all'11% |
| Esci, Riavvia, Successivo | 42×42 dp | senza fondo |

**Motivo nei contenuti in evidenza** (a scelta, spento di base): **solo testo**, senza fondo, bordo o icona. 14 sp Medium, bianco al 72% come la riga dei dati, una riga, allineato a sinistra con titolo o logo e circa 10 dp sopra di loro (del logo conta la parte visibile). Si legge con la sola sfumatura della pagina. Al massimo 300 dp: se «Perché hai visto <titolo>» non ci sta intero diventa «Scelto per te», senza puntini. Se non c'è spazio sotto il nome della sezione non compare, e nulla si sposta.

Nei contenuti in evidenza titolo e riga dei dati non superano la larghezza della trama (`PlotWidth`, 500 dp): il titolo si rimpicciolisce e sta in due righe, i dati in una.

**Durata e filtri**: ogni titolo resta da 5 a 30 secondi (8 di base) oppure non passa da solo («Mai»: lineetta piena, si cambia con ← e →). Quando un filtro è controllato dopo (qualità dello sfondo) il numero dei titoli non si mostra.

**Il focus resta sul tasto scelto** finché non lo muove l'utente, anche se il tasto si sposta perché altri compaiono o spariscono (ogni tasto e voce del menu principale ha la sua identità, `FocusKeeper.kt`). Se sparisce proprio quello, va al più vicino della stessa riga, salvo dove la pagina sceglie già (Scopri: il tasto principale). Una riga nuova con tasti che cambiano usa `NamedKeys` o `rememberFocusKeeper`.

Con il focus: bianco pieno, senza ingrandimento. Con un pannello aperto il suo tasto resta bianco e gli altri scendono al 45%. Ciò che non è disponibile non compare.

## Schede

Nelle schede di film e serie (anche aperte da Scopri) le copertine di «Simili a questo», delle raccolte e di «Scopri» **non hanno titolo e anno sotto**: li dice la parte alta per la copertina con il focus, e il lettore dello schermo li legge. Senza locandina il nome è dentro il riquadro. La riga di una raccolta finisce con la card «Mostra altro» della Home solo se è piena e manca qualcosa; in alto non si ripete il nome della raccolta; le righe delle raccolte vanno dalla più piccola alla più grande e compaiono insieme.

**Regola generale**: dove in alto compaiono titolo e informazioni della copertina con il focus, sotto non ci sono scritte: vale anche per la pagina di una persona, per collezioni e librerie a griglia con «Mostra dettagli» e per i consigliati della musica. Dove in alto non compaiono (ricerca, generi, «Vedi tutti», griglie di Scopri, album, artisti), e per episodi, extra, capitoli, cast e righe della Home con «Mostra titoli», le scritte restano.

**Contenuti in evidenza, «Aggiorna i titoli»**: con Casuale e Dinamico, sopra «Cambia titoli adesso»; i titoli non cambiano mentre la Home è a schermo, e dopo un cambio la fascia riparte dal primo.

- Focus: ingrandimento 1,06, filo bianco di 2 dp attorno all'immagine, altre schede della riga al 62%. È solo disegno: nessuna nuova composizione.
- **Tasto tenuto**: la riga scorre a velocità costante, una scheda ogni 150 ms, e al rilascio frena su una scheda intera. La pressione singola risponde subito (`FocusRow.kt`).
- **Anticipo**: una riga in movimento tiene pronte circa cinque copertine nella direzione di marcia, una riga ferma una sola; più le due righe seguenti e quella appena lasciata. Poi i loghi, poi lo sfondo (`ImageQueue.kt`, `RowPrefetch.kt`). Le misure chieste al server sono quelle di Wholphin.
- **Un solo segno**, bianco, in alto a destra: visto, altrimenti quanti episodi restano, preferito, versioni, numero dell'episodio. Quali si vedono lo decidono le impostazioni di sempre. L'avanzamento è una linea bianca di 3 dp in basso.

## Righe e posizione verticale

Muovendosi lungo una riga niente si sposta in verticale, nemmeno di un pixel. La colonna segue la **riga** con il focus, mai la scheda: la scheda si ingrandisce e trascinerebbe tutto con sé. Vale per Home, schede e Scopri (`StayingSpec` più `PageScroll`).

**Cambio di riga** (`PageScroll.kt`): un solo movimento, che una nuova pressione prolunga dalla velocità attuale. A tasto tenuto una riga ogni 150 ms, a velocità costante; al rilascio frena su una riga intera. Finché la pagina si muove o il tasto è premuto non si caricano trama, logo e immagine di sfondo. Vale in Home, Consigliati, film, serie, raccolte, persone, Scopri e ricerca; le griglie hanno già il loro scorrimento continuo. Un contenitore nuovo tra la pagina e le schede di una riga deve avere `readyAgain`. Misure: `app-ui/scorrimento-verticale.md`.

## Tasto ☰

Regola del 31 dicembre 2026: ☰ **apre sempre il menu principale**, qualunque elemento abbia il focus (copertine, stagioni, Ordina e Filtra, comandi, trama, righe di playlist e musica, capitoli, persone, canali); premuto di nuovo lo chiude e il focus torna sull'elemento di partenza. Unica eccezione: **gli episodi nella scheda di una serie**, dove apre il menu dell'episodio. Tenuto premuto agisce una volta sola.

Restano come prima: player, foto a tutto schermo e «In riproduzione» della musica (pagine senza menu principale), campi di testo, menu e finestre aperte (Cast compreso), scelta del server e del profilo. Lì ☰ fa ciò che fa OK tenuto premuto, o chiude il menu aperto. Nelle impostazioni è l'unico modo di aprire il menu principale.

La regola è in un punto solo (`ui/redesign/MenuKey.kt`): `mainMenuKey` sulle pagine con il menu principale, `menuKey` su finestre e pagine senza. Un elemento che deve tenere ☰ per il proprio menu si dichiara con `keepsMenuKeyForItsMenu()`. OK tenuto premuto non cambia: **ogni azione deve restare raggiungibile così** (`onLongClick` o `onHoldOk`).

## Menu principale

Aspetto rivisto il 31 dicembre 2026 (`menu/MainMenuPanel.kt`, `menu/MenuIcons.kt`).

- **Sfondo**: la pagina dietro è scurita del 12%. Sopra, dal bordo iniziale, una sfumatura del colore `veil` della pagina, uguale a ogni altezza: 98% fino a 215 dp (o fino alla fine del nome più lungo, se è oltre), poi 1 - t²(3 - 2t) fino a 0 a 650 dp, in 16 passaggi. Si prepara una volta sola.
- **Righe**: icona di 22 dp a 48 dp dal bordo, nome a 83 dp, 17 sp; alte almeno 36 dp; 22 dp sopra il profilo. Fondo bianco da 34 dp, forma dei tasti, largo 220 dp per tutte, fino a 340 se una voce è più lunga, poi puntini. La larghezza cambia solo se una voce compare o sparisce.
- **Colori**: a riposo bianco al 70%; la sezione corrente bianca piena e semigrassetto, anche con il focus altrove; con il focus scuro su bianco.
- **Profilo**: foto tonda di 24 dp centrata sulla colonna delle icone (senza foto, `personal_ic_person`), nome al bianco 85%. Il focus iniziale non è mai lì, ma sulla sezione corrente.
- **Gruppi**: profilo; In riproduzione, Cerca, Home, Scopri; librerie; Preferiti e altre voci; Impostazioni da sola, in fondo allo schermo a 22 dp dal bordo. 12 dp sotto il profilo, 10 tra gli altri (almeno 10 sopra Impostazioni).
- **Icone**: ogni voce ne ha una, decorativa (il lettore dello schermo legge il nome). Disegni smussati su griglia 24, tratto 1,7 (1,5 in occhiali 3D e fiore di ciliegio), un solo colore, vuoti trasparenti; Home e Impostazioni hanno nel menu disegni propri (`personal_ic_menu_home`, `personal_ic_menu_settings`). Scopri: la bussola (`personal_ic_compass`), solo qui.
- **Icona di una libreria**: quella scelta a mano («Icone delle librerie», 25 disegni in griglia 5 × 5, per server e utente); altrimenti la prima regola che vale: nome con «anime» fiore di ciliegio, con «documentar» globo; più di metà dei titoli di animazione: se almeno metà di questi è anime fiore, altrimenti TV che sorride (serie) o palla (film); solo film, più di metà per tutti o più di metà di genere famiglia: mongolfiera; il tipo. La stella si ha solo a scelta.
- **Conteggio** (`menu/AnimationLibraries.kt`): almeno 5 titoli; al server solo numeri, 3 secondi dopo la Home, una volta al giorno per libreria; il risultato resta sul dispositivo. Se il server non risponde resta l'icona di prima. Il menu non aspetta mai e le icone non cambiano mentre è aperto. Nei log nessun nome o indirizzo.

## Indietro nelle schede dei titoli

Film, serie, film e serie di Scopri (`LiftLayout`, `PageStart`): con il focus su una riga sotto i comandi (nella serie anche stagioni ed episodi), Indietro non esce. Con un solo movimento torna la scheda dell'apertura: in cima, focus su Riproduci/Riprendi, righe alla prima copertina, stagione ed episodio di partenza. Dai comandi e dalla trama Indietro esce. Menu e finestre si chiudono prima. Una serie aperta direttamente su un episodio, senza altri tasti premuti, si chiude subito. Home, persone e raccolte non cambiano.

## Menu di un titolo

Si apre accanto alla scheda premuta (`MenuBeside.kt`): a destra se c'è spazio, altrimenti a sinistra; sotto o sopra per gli elementi larghi come la pagina. Larghezza secondo le voci, da 180 a 320 dp, a 12 dp dalla scheda e almeno 24 dal bordo; se è lungo scorre. Non copre la scheda né il testo in alto: ciò che va tenuto libero lo dichiara `keptClear()`. Ciò che è premuto resta illuminato, il resto della pagina va sotto un nero al 60%. **La parte chiara ha esattamente la forma di ciò che è premuto, senza margine**: tasti, stagioni e righe la forma dei tasti (`keyShaped()`); copertine ed episodi fino al bordo esterno del filo bianco, con l'ingrandimento (`coverShaped()`, in `MediaCard`): titolo, anno e testi sotto si scuriscono con la pagina; i profili il cerchio con il suo bordo (`roundShaped()`). Si disegna riempiendo tutto ciò che sta attorno, non con un ritaglio, per avere il bordo sfumato. **Ogni elemento nuovo che apre un menu deve dichiarare la sua forma.** Entra in 160 ms dal lato della scheda. «Altro» si apre allo stesso modo accanto al suo tasto.

**Altezza**: «Altro», «Cast» e i pannelli aperti da un tasto usano l'altezza che serve, fino allo schermo meno i margini, anche sopra i testi (già scuriti). Il menu di una scheda evita i testi solo se gli restano almeno 340 dp. In fondo e in cima ci si ferma: nessun giro continuo.

**Cast**: attori, ospiti, regia, sceneggiatura, ogni persona una volta. Nel menu di un episodio è la prima voce e riguarda quell'episodio; in Altro della serie riguarda la stagione scelta («Cast · Stagione 2») o, se non ha persone, la serie («Cast della serie»). La voce c'è sempre: il pannello mostra caricamento, elenco o un breve messaggio, mai le persone di un altro episodio o stagione. «Vai alla serie» non compare per episodi e stagioni nella scheda della loro serie.

## Comandi e pannelli delle librerie

- I comandi hanno icona e nome sempre visibile (`NamedKeys`). In uso, l'icona di Filtri diventa piena.
- **Testata su due righe** (`LibraryHeader`, condivisa con Scopri): nome e, 12 dp dopo, numero e ordine in grigio e filtri in uso in bianco grassetto, **sulla stessa linea di scrittura** (allineamento sulla linea di base, mai uno spostamento in dp); centro a circa 37 dp. Sotto, schede a sinistra e tasti a destra centrati a circa 78 dp; il nome dell'ultimo tasto finisce col bordo dell'ultima locandina; le locandine iniziano a circa 122 dp. Se manca spazio si accorciano i filtri, non il nome; scorrono le schede, i tasti restano interi. Cerca ha la stessa altezza, col campo sulla seconda riga. I pannelli si aprono sotto la seconda riga.
- I pannelli (`PanelWindow`) finiscono sul margine dei tasti. Un sottomenu ha in alto da dove viene. Il valore scelto dall'utente risalta, gli altri sono attenuati.
- «Azzera filtri» è sempre la prima voce, attenuata se non c'è niente da azzerare: può comunque avere il focus, così l'elenco non si sposta.

## Playlist

Una riga per titolo: immagine 16:9 (larga, poi sfondo, poi locandina intera nello stesso spazio), titolo, dati. «Finisce alle…» solo con il focus.

## Stati di Scopri

Un solo segno bianco per scheda: disponibile, disponibile in parte, richiesto o in arrivo (lo stesso segno), escluso. Il nome dello stato si legge in alto quando la scheda ha il focus. Mai colori per distinguere.

## Finestre

Domande e testi in `CenterPanel` e `PanelScrollableDialog`, elenchi in `PlayerPanel`. Nessun bordo; tasti `PanelButton`.

**I tasti delle finestre non hanno fondo a riposo**: solo il testo; con il focus il fondo è bianco. Un tasto non disponibile ha il testo più tenue, senza fondo. Vale anche per «Invia» della richiesta in Scopri e per l'accesso con il server nella finestra del PIN. Restano con il loro fondo i campi di testo. Chi scrive in una finestra comune con gli stili del tema ha le misure di questa pagina (`WindowText`).

## Guarda insieme

Stessi pannelli, righe e colori del resto; nessun colore d'accento. Voce del menu principale con la sua icona, come tutte le altre, e il numero dei gruppi. Nei menu dei titoli una sola voce in più; il suo pannello si apre accanto al tasto premuto e Indietro torna al menu. Nel player: numero delle persone vicino all'ora (a comandi nascosti in alto a destra, solo per 3 secondi quando si entra o qualcuno entra o esce, poi sfuma), avvisi in alto al centro, mai sopra i sottotitoli in basso. Persone con l'icona di una sola persona; salto con freccia avanti o indietro. La finestra di connessione persa sta in alto e non scurisce il video.

## Guida TV

Nessuna riga verticale sull'ora attuale (`livetv/GuideContent.kt`, `livetv/GuideNow.kt`).

| Casella | Fondo |
|---|---|
| In onda, parte trascorsa | bianco al 24% |
| In onda, parte da vedere | bianco all'11% |
| Non in onda | bianco al 7% («Nessun dato»: 3%) |
| Con il focus | trascorso `#D6D7DB`, resto bianco |

Il confine è netto, allo stesso punto in tutte le righe. La parte chiara segue la forma della casella e sta dietro a testi, filetto e segni di registrazione.

**Ora attuale**: nella riga delle ore, un'etichetta bianca con testo scuro, forma dei tasti, senza focus, formato 12 o 24 ore del dispositivo, centrata sul confine. Non esce dalla griglia (non copre «Oggi» né i canali) e sparisce quando l'ora attuale non è sullo schermo. Un'ora che la toccherebbe, con 8 dp per lato, scompare; le ore non si spostano. Tutto avanza una volta al minuto.

## Impostazioni

- In alto un tasto con freccia e destinazione; sotto il titolo, che è solo testo.
- **Valori con un ordine naturale: rotella sulla riga** (`Selector.kt`, `SelectorRow`; `ValueRow` la usa per ogni `AppSliderPreference`). OK o → apre, ↑ aumenta e ↓ diminuisce (accelera a tasto tenuto), OK conferma, Indietro o ← rimette il valore di prima; agli estremi si ferma. Con un'anteprima il valore si applica scorrendo, altrove alla conferma. «Nessun limite» in cima, «Qualsiasi» e «Disabilitato» in fondo.
  - Girano solo i numeri, in una colonna di larghezza fissa; l'unità sta ferma dopo il numero (14 sp, grigio scuro). Le parole girano intere. Cifre tutte uguali.
  - Su una riga con spiegazione, mentre si sceglie valore, unità e freccette vanno al centro di tutta la riga (120 ms, subito con le animazioni spente) e tornano su alla conferma o all'annullamento.
  - Scelto 20 sp grassetto nella riga bianca; uno sopra e uno sotto, 16 sp Medium, bianco sfumato, mai sul bianco. Il resto della pagina sbiadisce (titoli al 40%, valori nascosti). La riga non cambia misura né posto.
  - Tocco singolo: uno scatto di 120 ms. A tasto tenuto o tocchi ravvicinati: cambio sul posto, il valore scelto scende a 70% e torna pieno in 100 ms al massimo (`DIM`, `DIM_MS`, da tarare sulla TV); niente effetto con le animazioni di sistema spente.
  - Accanto al titolo, in grigio 13 sp, l'intervallo («Da 5 a 300») o l'effetto della scelta; sparisce se manca spazio.
- **Scelte senza ordine** (colori, lingue, tema, scelte con spiegazione, multiple): pannello a destra. Valori e comandi del player: come prima.
- **Popup** (`Popups.kt`: Generi 660 dp, Anno minimo 590 dp): fondo `#18191C`, pagina scurita, margini 24 dp (18 sopra). Prima riga titolo e tasti alti 30 dp; la frase sta **sotto tutta la riga**, mai accanto ai tasti. Nei Generi caselle di 39 dp distanti 8, legenda fissa in fondo, scorrono solo le caselle.
- **La spiegazione solo sulla riga scelta** (`SettingsRow.kt`): la riga mostra titolo e valore o interruttore. La spiegazione si apre nella stessa riga bianca quando il focus si ferma (circa 150 ms, animazione di 160 ms), non con ↑ o ↓ tenuto; con le animazioni di sistema spente subito e senza animazione. Riga chiusa 38 dp; titolo fermo; spiegazione 14 sp, interlinea 18, 4 dp sotto il titolo, 8 dp dal bordo, 16 dp ai lati e 48 dp liberi a destra; interruttore e valore restano in alto. La riga aperta si porta tutta in vista. Lo schermo legge la spiegazione anche a riga chiusa.
- **Sempre in vista** (`state`, non `description`): valori scritti o scelti, stato attuale (cache, «Automatico»), versione e licenza delle librerie, indirizzi dei server, avvisi ed errori.
- **Testo piccolo**: 14 sp sempre con `AppText.NoteLine`.
- **Nessun testo tagliato**: titoli, spiegazioni, valori e titoli dei pannelli vanno a capo (percorsi e indirizzi anche a metà parola), la riga cresce e il pannello scorre. Vale solo qui (`LocalWholeTexts`): Cast, player e altri pannelli hanno ancora un limite di righe. Controllo: `WholeTextsTest`.

## Accesso

Server e profili usano gli stessi caratteri, colori e campi (`FormField`: 44 dp, angoli della riga, contorno bianco con il focus). Profili tondi; PIN con le posizioni in vista, almeno quattro e sempre una libera: quante sono non dice quanto è lungo il PIN.

## Caricamento

Un solo cerchio, quello del player (`PlayerSpinner`), dal lancio alla Home. L'angolo viene dall'orologio dei fotogrammi: passando da una schermata alla successiva il giro continua. Prima di leggere le preferenze il fondo è neutro per tutti.

## Sfondo

- Nessuna pagina aspetta lo sfondo per avere i suoi dati. Una pagina che non mostra le immagini delle locandine toglie quello della pagina precedente, entrando e tornando.
A tutto schermo in Home, film e serie (`PageBackdrop.kt`):

- al primo spostamento l'immagine sfuma in 280 ms e restano i suoi colori, a tutto schermo e mai neri: mai l'immagine di un altro titolo. La nuova entra in 400 ms;
- si chiede solo dopo 200 ms di focus fermo, alla misura dello schermo; mai più di due in memoria, fuori dalla cache delle immagini; nessuna dietro il player;
- senza immagine propria restano i colori di prima; senza titolo, il fondo.

«Stile sfondo»: *Colore dinamico* tinge il velo, *Solo immagine* lo tiene neutro, *Nessuno* lascia il fondo. Le altre pagine tengono il fondale di prima.

**Persone**: con il focus su un titolo c'è il suo sfondo, con le regole della Home; sui comandi e su «Vedi altro» i colori della foto.

**Quando non arriva**: attesa fino a 30 s e due nuovi tentativi, solo se il titolo è ancora quello; ogni errore finisce nel log (`Backdrop failed`).

## Posizioni

Su 540 dp. In Home, in evidenza e dentro una riga, si vedono sempre il nome della riga sotto e almeno 20 dp delle sue immagini: se manca spazio si accorcia la trama, mai le schede.

| | Tasti | Prima riga | Riga con il focus |
|---|---|---|---|
| Home, in evidenza | l'ultimo finisce a 400 | 424 | |
| Home, righe | | | 262, meno con schede alte |
| Film | 360 | 444 | 262, meno con schede alte |
| Serie | 210 | 290 | episodi 290, le altre 262, meno con schede alte |

**Una riga con il focus ha in alto logo o titolo, dati e trama**, con le stesse misure in Home e nelle schede (`storyRowsMetrics`, `RowPlaces`). Nelle righe del titolo aperto (capitoli, extra) sono quelli del film o della serie, in quelle di altri titoli (Simili, collezioni, Scopri) quelli della scheda con il focus. Nelle schede della riga dopo basta che si veda il nome.

Nella serie tra tasti ed episodi servono almeno 80 dp: con meno, ↑ dalle stagioni salta i tasti e va alla trama.

## Barra di avanzamento

**Bianca** su bianco al 25%, buffer +30%; 4 dp, **8 dp quando Play/Pausa ha il focus**. **Nessun pallino o playhead**, mai: decisione del proprietario, non reintrodurlo. Per le scene chiare si scurisce lo sfondo: sfumatura unica 80% in alto, 0 tra 40% e 56% dell'altezza, 72% al 78%, 90% in basso.

Schermata di pausa: velo da sinistra 88% → 74% → 34% → 12%, titolo a 54 sp.

## Pannelli del player

Larghezze: audio, sottotitoli e scelte 320 dp; impostazioni e ritardo 340; capitoli 420; coda 470; ricerca sottotitoli 480. Riga con focus bianca; la scelta in uso ha la spunta nel colore del testo, anche in Capitoli e Coda.

## Animazioni

| Cosa | Durata |
|---|---|
| Focus | 180 ms |
| Ciò che cambia posto | 280 ms |
| Immagini | 400 ms |
| Menu: entrata / uscita | 320 / 200 ms |
| Controlli del player: comparsa / scomparsa | 180 / 220 ms |
| | in alto entrano dall'alto ed escono verso l'alto, in basso dal basso e verso il basso; tutti di 1/12 dello schermo (45 dp). Il velo sfuma soltanto |
| Cerchio di Play/Pausa da solo | come i controlli in basso, ma opaco in 90 ms |
| Pannelli | 200 ms |
| Menu di un titolo | 160 ms |
| Avanti e indietro: comparsa / scomparsa | 120 / 200 ms, dentro gli 800 di sempre |
| Schermata di pausa | attesa 2 s, comparsa 600 ms, scomparsa 220 ms |
| Scorrimento veloce: cambio di anteprima | immediato, 18 al secondo |
| Up Next | 400 ms; espansione serie 650 ms; dissolvenza film 400 ms |

Si anima solo in disegno. Compose applica la scala di sistema; il countdown di Up Next segue l'orologio dei fotogrammi. Patina del countdown: bianco al 35%.

## Icone

`personal/res/drawable/personal_ic_*`: a contorno; piene quando la funzione è attiva.

## Copertine e pagina della serie (2 gennaio 2027)

- **Copertine**: curva continua come quella dei tasti, misura massima 23 dp (`PlayerTheme.ImageShape`); tasti e righe 46 dp. Segni e lettere dell'indice 4 dp (`SmallShape`). Anche i pannelli non si ritagliano: il contenuto sta lontano dagli angoli per il proprio margine. Mai `clip` con la forma delle copertine: disegnare con la forma (`CoverImage`, `background(colore, forma)`).
- **Episodio con il focus**: titolo a 36 dp dall'alto, 36 sp; dati; qualità, audio e sottotitoli; trama in righe intere fino a 12 dp sopra le stagioni. Comandi e testi della serie salgono di 8 dp e sfumano nel primo 40% di 280 ms, poi entra l'episodio: mai insieme.
- **Barra dei tasti principali**: è parte del riempimento del tasto (un solo disegno in due colori, senza contorno: niente sporge), almeno 16 dp; con il focus è grigia (testo al 45%).
- **Cambio di episodio**: il testo è un blocco solo; esce in 70 ms verso il lato opposto (10 dp), entra in 170 ms da 16 dp dal lato del movimento, curva (.2, 0, 0, 1). Immediato entro 260 ms, a tasto tenuto o senza animazioni di sistema.
- **Cambio di stagione con le frecce**: la stessa animazione dei nomi (`TabMotion`). Stagione non caricata: gli episodi entrano quando arrivano; riquadri vuoti solo dopo 300 ms.
