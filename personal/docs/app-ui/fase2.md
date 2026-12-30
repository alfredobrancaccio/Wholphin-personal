> **Grafica superata: non usare come riferimento.**

# Fase 2: scheda film

Ramo `feature/app-ui-redesign`. La nuova scheda si attiva da **Impostazioni, Avanzate, Interfaccia, Nuova interfaccia**. È spenta di default: senza attivarla si vede la scheda di prima. Vale per film, video e video musicali.

**Niente è stato provato su un dispositivo né con un server vero.** Tutto quello che segue è verificato con compilazione e prove in simulazione (Robolectric, 960×540 dp), con dati di esempio e immagini finte.

## Cosa c'è

- Schermata nuova in file nuovi (`ui/redesign/`). `MovieDetails.kt` non è modificato; `MovieViewModel` è riusato.
- Logo o titolo, frase di lancio, trama, anno, durata, voti, generi, regia, badge di video, audio e sottotitoli, avanzamento, righe.
- Fondale a tutto schermo nei tre stili (immagine, colori dinamici, nessuno).
- Comandi solo per il titolo aperto: su persone, extra, collezioni, simili e Scopri spariscono in 150 ms e il racconto scende vicino alla riga; con ↑ tornano. Sui capitoli restano, con il titolo del film sopra il nome del capitolo.
- Pannello Altro: stesse voci, condizioni e azioni del menu contestuale attuale. Si apre da Altro e tenendo premuto OK su persone, collezioni e simili. Il rilascio di OK non attiva la prima voce.
- Uscendo e tornando alla pagina si ritrova l'elemento che aveva il focus.

## Righe: immagine e proporzioni, prima e dopo

| Riga | Immagine prima | Proporzioni e misura prima | Dopo | Spazio |
|---|---|---|---|---|
| Persone | immagine principale della persona, ritaglio a cerchio | 1:1, 108 dp | **2:3, alta 172 dp**, ritaglio allineato in alto, angoli delle altre schede (scelta del proprietario). Senza foto, le iniziali | 16 → 16 |
| Capitoli | immagine del capitolo, intera (`Fit`) | alta 120 dp, larga secondo l'immagine (16:9 finché non arriva) | uguali | 16 → 16 |
| Extra | immagine dell'extra, intera | alta 128 dp; proporzione dell'immagine, altrimenti 16:9, mai sotto 2:3 | uguali | 16 → 16 |
| Collezioni | immagine principale, intera | alta 172 dp; proporzione dell'immagine, altrimenti 2:3, mai sotto 2:3 | uguali | 16 → 16 |
| Simili | immagine principale, intera | 172 dp per i film, 128 dp per video e video musicali; proporzione come sopra | uguali | 16 → 16 |
| Scopri | locandina di Seerr, stirata sul riquadro (`FillBounds`) | 2:3, alta 172 dp | uguali | 16 → 16 |

Tra la fine di una riga, focus compreso, e il titolo della successiva ci sono almeno 16 dp. I testi che non stanno in una riga finiscono con i puntini (sulle schede scorrono dopo un attimo di focus, come prima).

Ordine, contenuto, titoli delle righe, condizioni di visibilità, segni sulle schede (visto, preferito, da vedere, versioni, avanzamento, disponibilità Seerr) e impostazioni relative: invariati.

**Cambia solo l'aspetto:**

- Focus: cornice bianca, al posto dell'ingrandimento e del bordo colorato.
- Etichette allineate a sinistra, anche per le persone, che non scivolano più quando la scheda prende il focus.
- Titoli delle righe con la dimensione del player, un po' più piccoli.
- Nome e tempo del capitolo su una fascia larga quanto la scheda, con i caratteri del player.

## Funzioni, prima e dopo

| Prima | Dopo | Provato in simulazione |
|---|---|---|
| Riprendi o Riproduci | tasto Riprendi, con tempo rimasto e avanzamento | sì |
| Ricomincia | tasto, solo se c'è una posizione | sì |
| Versione (più sorgenti) | tasto, stessa finestra di scelta | sì |
| Visto, Preferito | tasti, stesse chiamate | sì |
| Trailer: uno, elenco, spento | tasto solo se ce n'è almeno uno (**lo stato spento non si mostra più**); uno parte subito, più di uno apre lo stesso elenco | sì |
| Elimina con conferma | **spostato in Altro**, stessa conferma e stesso permesso | sì, con Annulla e Conferma |
| Altro | pannello laterale | sì |
| Trama con finestra informazioni | ↑ dai comandi, OK | sì (chiamata, non la finestra) |
| Pressione lunga su persona o scheda | pannello laterale, stesse voci | rilascio di OK sì; dalla riga no |
| OK su persona, simile, capitolo | come prima | sì |
| OK su extra, collezione, Scopri | come prima | sì |
| Frase di lancio, generi, regia | restano | frase e generi sì, regia no |
| Video, codec, audio, sottotitoli | badge con solo contorno, stessi dati e conteggi | sì |
| Musica a tema | stesse chiamate di prima | sì, la richiesta di avvio |
| Scelta tracce, azzera scelte, playlist, informazioni, invia al server, Riproduci con | voci di Altro, finestre successive attuali | no (salvo presenza di playlist e Riproduci con) |
| Orologio, loghi, stile del fondale | rispettati | no |
| `VIDEO`, `MUSIC_VIDEO` | stessa pagina nuova | video musicale sì; per `VIDEO` solo la scelta della pagina |

## Schermate e video

| | |
|---|---|
| ![](fase2/film_01_riposo.jpg) | ![](fase2/film_02_persone.jpg) |
| A riposo | Persone: comandi spariti |
| ![](fase2/film_03_capitoli.jpg) | ![](fase2/film_04_simili.jpg) |
| Capitoli: comandi presenti | Simili |
| ![](fase2/film_05_dati_mancanti.jpg) | ![](fase2/film_06_tema_blu.jpg) |
| Senza trama né fondale, titolo lungo, tema nero | Tema blu |
| ![](fase2/film_07_tema_blu_simili.jpg) | ![](fase2/film_08_altro.jpg) |
| Tema blu, simili | Pannello (voci di prova) |

Video della navigazione: [`fase2/scheda_film.mp4`](fase2/scheda_film.mp4).

Le schermate non mostrano il menu laterale né l'orologio dell'app, che restano quelli di oggi.

## Differenze da segnalare

- Il menu laterale è ancora quello attuale (cambierà in una fase successiva): il contenuto parte subito a destra delle sue icone, non a 48 dp dal bordo come nelle schermate.
- Il fondale resta quello del film anche quando il racconto parla di un'altra scheda.
- Le finestre che si aprono da una voce di Altro (tracce, versione, Riproduci con, conferma di eliminazione) sono ancora quelle attuali.
- A riposo, se il titolo va su due righe, la trama mostra meno righe.

## File toccati fuori da `ui/redesign/`

| File | Perché |
|---|---|
| `ui/nav/DestinationContent.kt` | sceglie la pagina film secondo l'impostazione |
| `ui/nav/ApplicationContent.kt` | la pagina nuova disegna il proprio fondale |
| `ui/components/ContextMenu.kt` | le due liste principali passano da `ContextMenuPopup`, che senza la pagina nuova apre la finestra di sempre |
| `ui/components/Dialogs.kt` | `DialogItem` conserva il testo della voce, per il pannello |
| `preferences/AppPreference.kt` | voce Nuova interfaccia |
| `proto/WholphinDataStore.proto` | `InterfacePreferences.new_interface = 100`, numero lontano da quelli upstream |
| `personal/res/values*/personal_strings.xml` | testo della voce |

`PlayerPanel`, `PanelList` e `ActionKeys` sono riusati senza modifiche.

## Prestazioni (sezione 7.1)

| Punto | Cosa c'è | Come è stato verificato |
|---|---|---|
| Fondale | richiesto solo dopo 250 ms che è quello voluto | **misurato in test**: 20 cambi ogni 50 ms, una sola richiesta, alla fine |
| `RedesignBackdrop` | richiesta conservata, decodifica allo schermo e al massimo 1920×1080, un cambio aspetta la fine della dissolvenza | solo nel codice |
| `MediaRow` e righe | chiavi stabili, rese uniche, e `contentType` | codice; unicità delle chiavi in test |
| Titolo grande | dimensione conservata per titolo, larghezza, scala e stile | solo nel codice |
| Racconto | durante lo scorrimento cambia il titolo; trama, dati e badge dopo 120 ms, senza spostare nulla | solo nel codice |
| Ricomposizioni | lo stato del focus è letto solo dal racconto | **misurato in test** su una pagina fatta con la base comune: 20 spostamenti, pagina 0, righe 0, racconto 20 |
| Logo al posto del titolo | vedi «Logo e scorrimento» | **test** |
| Righe fuori schermo | liste pigre | **test**: 30 righe da 100 elementi, al massimo 3 righe e 30 schede composte |
| Focus | | **test**: 200 pressioni con seme fisso sulla scheda film, sempre un elemento con il focus |
| Animazioni, immagini, thread principale | spostamenti e dissolvenze in posizionamento o disegno; immagini decodificate alla dimensione della scheda; nessuna lettura nella composizione | solo nel codice |

**Non misurato:** fluidità, tempi e memoria su un dispositivo. Il conteggio delle ricomposizioni non è fatto sulla scheda film con dati veri. L'estrazione dei colori dal fondale resta quella di `BackdropService`: la scheda film non la richiede al cambio di focus; nella Home andrà ritardata anche quella. Il Baseline Profile è descritto sotto.

## Logo e scorrimento (dopo la prova sulla Fire TV)

La scheda provata sulla Fire TV (dal proprietario) va bene ed è abbastanza fluida. Poi:

**Logo al posto del titolo.** Regola nuova, sostituisce quella dei 300 ms: con un logo il testo non compare in attesa.

- Logo già in memoria: disegnato nello stesso fotogramma, senza dissolvenza, anche sul titolo principale della scheda aperta da un simile.
- Non ancora pronto: il suo spazio resta vuoto. Se fallisce, o dopo 1,5 s, compare il testo e resta finché il focus non cambia.
- Senza logo: testo subito.
- Le righe di collezioni, simili e Scopri caricano i loghi delle schede visibili e delle 6 successive nella direzione di marcia, due richieste alla volta. Partono quando le locandine visibili sono in memoria, o dopo 600 ms. Una richiesta del focus non aspetta la coda.
- Al server si chiede il logo alto quanto sullo schermo (90 dp). I loghi di Scopri vengono da un indirizzo esterno senza misura: sono ridotti solo in decodifica. In memoria se ne tengono fino a 12 MB.

**Lavoro tolto a ogni spostamento.**

| Trovato | Correzione |
|---|---|
| `memory.element` creava un modificatore nuovo a ogni composizione, quindi la scheda non si poteva saltare | un modificatore per elemento, riusato |
| `MediaCard` si ricomponeva per intero quando, dopo mezzo secondo di focus, il testo comincia a scorrere | lo stato è letto solo dalle etichette |
| Foto delle persone e immagini degli extra chieste al server senza misura (originale) | chieste all'altezza della scheda |

Controllati senza modifiche: le locandine sono già decodificate alla dimensione della scheda; `RowStory` compone trama e dati solo a focus fermo; `QuickDetails` usa testi preparati con l'elemento; le animazioni interne di `Surface` sono del componente e non sono state sostituite.

**Schede oltre il bordo.** Le righe tengono pronte circa 3 locandine (2 schede larghe) davanti e 2 dietro.

**Baseline Profile.** `app/src/main/baseline-prof.txt`, scritto a mano con regole jolly per la nuova interfaccia, il player, le schede, la navigazione, i componenti della scheda film e l'avvio. Verificato nella build release: `assets/dexopt/baseline.prof` è nell'APK (19 KB) e R8 riscrive le regole con i nomi offuscati; restano classi e metodi di tutti i pacchetti indicati.

**Non misurato:** fluidità dopo queste modifiche. Sulla Fire TV il profilo non agisce subito: Android compila in anticipo quando il dispositivo è inattivo, e l'effetto di un APK installato a mano non è stato provato.

## Controlli sulla Fire TV

Circa 10 minuti. L'APK lo prepara un altro agente dal commit indicato in consegna.

1. Con «Nuova interfaccia» spenta la scheda film è quella di prima; accesa, è quella nuova.
2. Aprire un film iniziato: compaiono fondale, Riprendi con il tempo rimasto e i badge.
3. Tenere premuto → su Simili o Persone: niente scatti evidenti, focus mai perso, il titolo segue e la trama arriva appena ci si ferma.
4. Scendere e risalire tra le righe: i tasti spariscono e tornano, nessun titolo tocca le schede.
5. Persone: foto verticali con i visi interi; chi non ha foto mostra le iniziali.
6. Altro, dal tasto e tenendo premuto OK su una scheda: il rilascio di OK non attiva la prima voce.
7. Avviare il film e tornare con Indietro, poi lo stesso da una persona o da un simile: il focus è dov'era.
8. Trailer e Versione (dove ci sono): si aprono e partono.

## Controlli

| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | 672 test, 0 falliti (49 del redesign), con i commit del player fino a `db386c2a` |
| ktlint 1.8.0 sui file modificati o nuovi | 0 violazioni |
| `lintDefaultRelease` | 252 errori, 103 avvisi; riferimento upstream 252 e 107. Fallisce come su upstream; nulla nei file nuovi |
| `assembleDefaultDebug`, `assembleDefaultRelease` | riusciti; APK cancellati |

## Tempi

| Cosa | Prima | Dopo |
|---|---|---|
| Ciclo dopo una modifica | circa 7–9 minuti (formattazione, test del redesign, `assembleDefaultDebug`) | 56 secondi (`compileDefaultDebugKotlin` e test del redesign) |
| Lo stesso, primo giro | non misurato | 157 secondi |
| Controlli finali (suite, debug, release, lint) | circa 30 minuti | 17 minuti, in un solo comando |

I tempi «prima» sono stimati dall'andamento dei comandi, quelli «dopo» cronometrati. La configurazione di Gradle è nell'ambiente di lavoro, non nel repository.

## Regola in `CLAUDE.md`

Applicata, tra le regole permanenti: «L'interfaccia deve restare usabile da chiunque abbia un proprio server: nessun nome di server, libreria o contenuto nel codice, e ogni elemento senza dati si nasconde.»
