> **Grafica superata: non usare come riferimento.**

# Fase 3: collezioni, focus delle schede e scheda serie

Tutto è attivo solo con **Nuova interfaccia**. Spenta, restano `SeriesDetails.kt`, `SeriesOverview.kt` e `MovieDetails.kt`, non modificati. Verificato in simulazione (Robolectric), **non su un dispositivo né con un server vero**.

## Commit

| Commit | Cosa |
|---|---|
| `ae05ef5a` | Contorno di 3 dp delle schede |
| `765fcede` | Una riga per ogni collezione (film) |
| `b0757e61` | Persone: base bianca con nome e ruolo; il racconto resta quello del titolo |
| `d85f6176` | Scheda serie |
| `6bc1ac12` | Niente doppio caricamento all'apertura; prove degli ingressi |

## Schermate e video

| File | Cosa mostra |
|---|---|
| ![](fase3/serie_01_apertura.jpg) | Apertura |
| ![](fase3/serie_02_stagioni.jpg) | Stagioni |
| ![](fase3/serie_03_episodio.jpg) | Episodio |
| ![](fase3/serie_04_ospiti.jpg) | Ospiti e troupe dell'episodio, nella riga delle persone |
| ![](fase3/serie_05_senza_trama_una_stagione.jpg) | Senza logo né trama, una sola stagione |
| ![](fase3/serie_07_altro_serie.jpg) | Altro della serie (pannello fotografato da solo) |
| ![](fase3/serie_08_altro_episodio.jpg) | Altro dell'episodio (pannello fotografato da solo) |
| ![](fase3/film_due_collezioni.jpg) | Scheda film con due collezioni |

Video: [`fase3/serie.mp4`](fase3/serie.mp4). Immagini e titoli sono di prova.

## Contorno delle schede

Contorno bianco di 3 dp all'esterno della sola immagine (`Modifier.focusOutline` in `FocusOutline.kt`, riusabile nelle librerie: va su un elemento che non ritaglia, con 3 dp liberi intorno). Raggio 8 dp per l'immagine, 11 per il contorno. Il margine interno delle schede (`CardInset`) è stato tolto: misure e spazi sono quelli delle impostazioni. Il disegno avviene in fase di disegno, senza ricomporre la scheda. Tasti e pannelli restano a riempimento. **Persone** (decisione del proprietario): base bianca, 3 dp intorno alla foto e più alta sotto, con nome e ruolo scuri.

## Collezioni

Una riga per collezione, col suo nome, al posto di «Collezioni»: film e serie in ordine di visualizzazione della collezione (altrimenti di uscita, la regola di `PlaylistCreator`), senza il titolo aperto, al massimo 25, poi «Apri collezione». Il contenuto è chiesto quando la riga sta per entrare, una collezione alla volta. In caso di errore resta la sola scheda «Apri collezione», e la richiesta si ripete alla successiva comparsa.

## Scheda serie: funzioni prima e dopo

| Prima (`SeriesDetails` e `SeriesOverview`) | Dopo | Provato |
|---|---|---|
| Logo o titolo, dati, studi, generi, trama | racconto in alto | schermata |
| OK sulla trama della serie: finestra informazioni | ↑ dai comandi, OK | chiamata |
| Riproduci (prossimo episodio) | «Riprendi S2 E6» o «Riproduci S2 E7», tempo rimasto e avanzamento, larghezza fissa | sì |
| Casuale, Preferito | tasti | visibili |
| Visto su tutta la serie, con conferma | tasto, stessa finestra | sì, Annulla e Conferma (finestra sostituita nel test, vedi sotto) |
| Trailer | tasto se ce n'è almeno uno | no |
| Elimina serie, con conferma | **in Altro** | sì |
| Tasto Scopri (serie su Seerr) | **in Altro, «Vai a Scopri»** | sì |
| Stagioni come locandine con conteggio; OK apre la stagione | pastiglie con nome ed episodi non visti; OK sceglie e va al primo episodio. **La locandina della stagione e il cuore dei preferiti sulla stagione non si vedono più** | sì |
| Pressione lunga su stagione | stesse voci. «Vai a» non c'è: OK fa la stessa cosa | sì |
| Righe persone, extra, simili, Scopri, pressioni lunghe | uguali | in parte |
| Riga collezioni | una riga per collezione | sì |
| Schede episodio: immagine 120 dp, mai sotto 4:3, visto, avanzamento, numero | uguali | schermata |
| OK e tasto Play sull'episodio | uguali | sì |
| Pressione lunga sull'episodio (Riprendi, Ricomincia, audio, sottotitoli, versione, azzera scelte, visto, preferito, playlist, elimina, informazioni, Riproduci con, invio al server) | stesso menu; «Trama e informazioni» se l'episodio non ha file | voci principali; scelta di tracce e versione no |
| Tasti dell'episodio scelto (Riprendi, Ricomincia, Visto, Preferito, Versione, Elimina, Altro) | **nel menu della pressione lunga**: sotto restano solo i comandi della serie (mandato) | menu |
| OK sulla trama dell'episodio | **menu, voce informazioni** (o «Trama e informazioni») | voce presente |
| Titolo, dati, badge delle tracce dell'episodio | racconto in alto con il focus sull'episodio | sì |
| «Cast e troupe» e «Ospiti» dell'episodio | riga Persone (decisione del proprietario) | sì |
| Extra della stagione | riga Extra, insieme a quelli della serie | no |
| Tema musicale, fondale, aggiornamento al ritorno | uguali | ritorno sì, gli altri no |
| Stagione ed episodio di partenza (Home, libreria, episodio, stagione, link esterni) | come da sezione 7 del mandato | sì |

## Scelte da segnalare

- Le stagioni e gli episodi sono un'unica riga: le pastiglie prendono il posto del titolo e restano visibili sugli episodi.
- I 4 attori principali sono quelli di tipo «attore» della stagione, altrimenti della serie. Nomi dei ruoli: «Ospite», «Regia», «Sceneggiatura»; gli altri come li dà l'app.
- Alla prima apertura da Home o libreria «l'episodio scelto» è quello di Riprendi, anche se la riga mostra la stagione di un altro.
- Loghi: la richiesta di un logo non in memoria parte dopo 120 ms di focus fermo.
- `ContextMenu.ForBaseItem` ha in più `extraItems`, per le voci proprie della pagina.

## Prove

37 test nuovi: ingressi (pagina e ViewModel), ritorno, cambio stagione (anche lento o in errore), racconto, etichette di Riprendi, menu e conferme, una sola richiesta per 20 episodi scorsi, collezioni, contorno e base delle persone (sui pixel), 200 pressioni casuali.

La finestra di conferma dell'app (`ConfirmDialog`), anche da sola, non finisce mai di disporsi sotto Robolectric: nel test di «Visto» sulla serie è sostituita. **Da controllare sul dispositivo.**

## File toccati fuori da `ui/redesign/`

`ui/nav/DestinationContent.kt` (scelta delle due pagine), `ui/components/ContextMenu.kt` (`extraItems`), `app/src/main/baseline-prof.txt` (`ui/detail/series`), stringhe e icona `personal_ic_shuffle` in `personal/res`.

## Controlli sul dispositivo

1. Aprire una serie: focus su Riprendi, riga già sull'episodio giusto.
2. ↓ stagioni, ↓ episodi, ↑ torna alla stagione scelta; OK su un'altra stagione.
3. Tenere premuto → su una stagione lunga: fluidità, loghi, persone che arrivano da ferme.
4. Riprodurre, lasciare passare all'episodio successivo, tornare: il focus è sul nuovo.
5. Visto su tutta la serie: finestra di conferma.
6. Film e serie con più collezioni: ordine e «Apri collezione».

## Controlli

| Controllo (su `6bc1ac12`) | Esito |
|---|---|
| `testDefaultDebugUnitTest` | 719 test, 0 falliti (86 del redesign) |
| ktlint 1.8.0 sui file modificati o nuovi | 0 violazioni |
| `assembleDefaultDebug`, `assembleDefaultRelease` | riusciti; APK cancellati |
| `lintDefaultRelease` | 252 errori, 103 avvisi, come nella fase 2 (upstream 252 e 107). Fallisce come su upstream; nulla nei file nuovi |

## Tempi di compilazione e test

| Cosa | Fase 2 | Fase 3 |
|---|---|---|
| Ciclo dopo una modifica (compilazione e test del redesign) | circa 1 minuto | 1–2 minuti (i test sono passati da 49 a 86) |
| Controlli finali in un solo comando | 17 minuti | 18 minuti |
