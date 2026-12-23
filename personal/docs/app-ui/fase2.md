# Fase 2: scheda film

Ramo `feature/app-ui-redesign`. **Il codice di questa fase non è ancora pubblicato**: attende l'autorizzazione. La nuova scheda si attiva da **Impostazioni, Avanzate, Interfaccia, Nuova interfaccia**. È spenta di default: senza attivarla si vede la scheda di prima. Vale per film, video e video musicali.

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
| Persone | immagine principale della persona, ritaglio a cerchio | 1:1, 108 dp | uguali | 16 → 16 |
| Capitoli | immagine del capitolo, intera (`Fit`) | alta 120 dp, larga secondo l'immagine (16:9 finché non arriva) | uguali | 16 → 16 |
| Extra | immagine dell'extra, intera | alta 128 dp; proporzione dell'immagine, altrimenti 16:9, mai sotto 2:3 | uguali | 16 → 16 |
| Collezioni | immagine principale, intera | alta 172 dp; proporzione dell'immagine, altrimenti 2:3, mai sotto 2:3 | uguali | 16 → 16 |
| Simili | immagine principale, intera | 172 dp per i film, 128 dp per video e video musicali; proporzione come sopra | uguali | 16 → 16 |
| Scopri | locandina di Seerr, stirata sul riquadro (`FillBounds`) | 2:3, alta 172 dp | uguali | 16 → 16 |

Ordine, contenuto, titoli delle righe, condizioni di visibilità, segni sulle schede (visto, preferito, da vedere, versioni, avanzamento, disponibilità Seerr) e impostazioni relative: invariati.

**Cambia solo l'aspetto:**

- Focus: cornice bianca, al posto dell'ingrandimento e del bordo colorato.
- Etichette allineate a sinistra (centrate per le persone), che non scivolano più quando la scheda prende il focus.
- Titoli delle righe con la dimensione del player, un po' più piccoli.
- Nome e tempo del capitolo su una fascia larga quanto la scheda, con i caratteri del player.

## Funzioni, prima e dopo

| Prima | Dopo | Provato in simulazione |
|---|---|---|
| Riprendi o Riproduci | tasto Riprendi, con tempo rimasto e avanzamento | sì |
| Ricomincia | tasto, solo se c'è una posizione | presenza sì, pressione no |
| Versione (più sorgenti) | tasto, stessa finestra di scelta | no |
| Visto, Preferito | tasti, stesse chiamate | focus sì, effetto no |
| Trailer: uno, elenco, spento | tasto solo se ce n'è almeno uno (**lo stato spento non si mostra più**); uno parte subito, più di uno apre lo stesso elenco | solo assenza |
| Elimina con conferma | **spostato in Altro**, stessa conferma e stesso permesso | voce presente o assente sì, conferma no |
| Altro | pannello laterale | sì |
| Trama con finestra informazioni | ↑ dai comandi, OK | sì (chiamata, non la finestra) |
| Pressione lunga su persona o scheda | pannello laterale, stesse voci | rilascio di OK sì; dalla riga no |
| OK su persona, simile, capitolo | come prima | sì |
| OK su extra, collezione, Scopri | come prima | no |
| Frase di lancio, generi, regia | restano | frase e generi sì, regia no |
| Video, codec, audio, sottotitoli | badge con solo contorno, stessi dati e conteggi | sì |
| Musica a tema | stesse chiamate di prima | no |
| Scelta tracce, azzera scelte, playlist, informazioni, invia al server, Riproduci con | voci di Altro, finestre successive attuali | no (salvo presenza di playlist e Riproduci con) |
| Orologio, loghi, stile del fondale | rispettati | no |
| `VIDEO`, `MUSIC_VIDEO` | stessa pagina nuova | no |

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

## APK di prova per la Fire TV

La variante **debug** ha identificativo `io.github.alfredobrancaccio.wholphin.personal.debug`: si installa **accanto** all'app attuale, senza toccarne dati e impostazioni. Richiede un accesso al server a parte e la sua firma è quella di debug.

```bash
git fetch upstream --tags
```

```bash
./gradlew assembleDefaultDebug
```

```bash
adb install -r app/build/outputs/apk/default/debug/<file senza suffisso ABI>.apk
```

Per aggiornare invece l'app di tutti i giorni serve una `defaultRelease` firmata con la chiave di produzione, che custodisce il proprietario, e `PERSONAL_REVISION` almeno 3: non è stato cambiato e va deciso dal proprietario.

## Controlli

Eseguiti sul ramo aggiornato a `57e8a788`, cioè insieme ai ritocchi del player:

| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | 632 test, 0 falliti (26 del redesign) |
| ktlint 1.8.0 sui file modificati o nuovi | 0 violazioni |
| `lintDefaultRelease` | 252 errori, 103 avvisi; riferimento upstream 252 e 107. Fallisce come su upstream; nessun errore nei file nuovi |
| `assembleDefaultDebug`, `assembleDefaultRelease` | riusciti; la release non è firmata ed è stata cancellata |

## Proposta per `CLAUDE.md` (non applicata)

Tra le regole permanenti: «L'interfaccia deve restare usabile da chiunque abbia un proprio server: nessun nome di server, libreria o contenuto nel codice, e ogni elemento senza dati si nasconde.»
