> **Grafica superata: non usare come riferimento.**

# Nuovo stile, correzioni dopo la prova su Fire TV

27 dicembre 2026, ramo `feature/app-ui-redesign`, dopo `d0e583d7`. Otto punti, un commit ciascuno, più due rifiniture dopo i controlli. Regole e misure in [`../DESIGN_SYSTEM.md`](../DESIGN_SYSTEM.md).

> Altezze, tasti in evidenza e trama nelle righe sono poi cambiati: vedi [`evidenza-e-menu.md`](evidenza-e-menu.md). Qui sotto lo stato al commit `c89d1b0b`.

## Cause e correzioni

| | Causa | Adesso | Commit |
|---|---|---|---|
| 1. Scorrimento a scatti | **Confermata.** A tasto tenuto la riga si muoveva di 57 px per fotogramma, poi 15, poi zero, a ogni scheda | 23 px costanti finché il tasto è premuto; al rilascio frena su una scheda intera. Vale anche per le stagioni e le altre schede di navigazione | `5f7f7ce9` |
| 2. Copertine lente | **Confermata** per l'anticipo: si chiedevano solo le 7 visibili. **Non confermata** per le misure: erano già identiche a quelle di Wholphin | Circa 5 copertine pronte davanti e la riga seguente; poi i loghi, poi lo sfondo. Tornando indietro non si richiedono | `bd07ba00` |
| 3. Sfondo del titolo precedente | L'immagine restava finché la nuova non era pronta: era una scelta di progetto | Al primo spostamento sfuma nei suoi colori, a tutto schermo e mai neri; la nuova entra dopo 200 ms di sosta | `d490d4af` |
| 4. Ombra del menu | **Confermata.** Un punto della pagina passava da 113 a 50 di luminosità in un fotogramma, a pannello arrivato | Il menu si disegna una volta sola, anche in chiusura. La finestra sopra tiene solo focus e tasti. A menu aperto è scuro quanto prima | `58fb02a8`, `c89d1b0b` |
| 5. Tutto troppo in basso | Misure fisse | Vedi sotto. Scopri e Consigliati, che usano le stesse righe, restano dov'erano | `624f5eee`, `e59f0d22` |
| 6. Cast | — | Prima voce di Altro, con il suo pannello | `4047dcdd` |
| 7. Dettagli sotto Riproduci | — | ↓ e ↑ passano tra i tasti, → e ← cambiano titolo e il focus resta sul tasto | `b0e5a161` |
| 8. Play/Pausa | — | Cerchio di 52 dp nello spazio di prima: la barra non si è mossa. Triangolo spostato di 1 dp a destra | `d7021751` |

## Posizioni, su 540 dp

| | Prima | Adesso |
|---|---|---|
| Home, prima riga sotto l'evidenza | 412 | 392: nome e 110 dp di copertine |
| Home, riga con il focus | 286 | 236, meno con schede alte: sotto restano sempre il nome e almeno 40 dp della riga seguente |
| Film, tasti / prima riga | 402 / 494 | 326 / 418 |
| Serie, tasti / episodi | 222 / 302 | 186 / 266, episodi interi |

## Da sapere

- **Serie**: per alzare tutto senza toccare gli episodi, la trama è di una riga invece di due. Intera con OK sulla trama.
- **Home con schede molto alte**: la trama si accorcia fino a sparire, poi se ne vanno i dati. Il titolo resta.
- **In evidenza**: tenendo premuto → si cambia un titolo solo. Dalle righe ↑ arriva a Dettagli.
- **Cast**: contiene le persone che c'erano nella riga, compresi ospiti, regia e sceneggiatura dell'episodio scelto. Chiudendo il menu di una persona si torna su di lei.
- **Stile sfondo «Solo immagine»**: anche qui, mentre si scorre, restano i colori dell'immagine. Con «Nessuno» non cambia nulla.

## Schermate

Dai test, con immagini e titoli inventati.

| | |
|---|---|
| ![Home, in evidenza](nuovo-stile-correzioni/home_evidenza.jpg) | ![Home, riga di poster alti](nuovo-stile-correzioni/home_poster.jpg) |
| ![Mentre si scorre](nuovo-stile-correzioni/home_scorrendo.jpg) | ![Menu](nuovo-stile-correzioni/menu.jpg) |
| ![Film](nuovo-stile-correzioni/film.jpg) | ![Cast](nuovo-stile-correzioni/cast.jpg) |
| ![Serie](nuovo-stile-correzioni/serie.jpg) | ![Episodi](nuovo-stile-correzioni/serie_episodi.jpg) |
| ![Player, Play/Pausa a riposo](nuovo-stile-correzioni/player_riposo.jpg) | ![Player, Play/Pausa con il focus](nuovo-stile-correzioni/player_focus.jpg) |

## Controlli

Sul codice del commit `c89d1b0b`; dopo ci sono solo documenti.

- `testDefaultDebugUnitTest`: 1103 test, 0 falliti, 13 saltati (generano schermate e filmati, attivi solo su richiesta).
- `ktlint` 1.8.0 sui file modificati: 0 violazioni.
- `lintDefaultRelease`: **252 errori, invariati** (il comando termina quindi in errore, come prima), 127 avvisi e 3 suggerimenti, invariati.
- `assembleDefaultDebug` e `assembleDefaultRelease`: riuscite, release non firmata. APK eliminati, `PERSONAL_REVISION` non cambiato.

## Non verificato

- **Nulla è stato provato su una Fire TV**: fluidità a tasto tenuto, memoria, telecomando vero.
- Tempi di caricamento con un server vero. Nei test l'anticipo delle liste è spento e viene azionato a mano: sono verificati quali immagini si chiedono e in che ordine, non la velocità.
- Il passaggio tra Altro e Cast sono due finestre che si danno il cambio: sul dispositivo va controllato che non si noti.
