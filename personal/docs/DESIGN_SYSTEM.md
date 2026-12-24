# Design system del player

Ricavato dal codice il 23 dicembre 2026 (`ui/playback/personal/PlayerTheme.kt`, `PlayerWidgets.kt`, `PlayerPanel.kt`, `ui/redesign/ActionKeys.kt`). Il comportamento è in [`PLAYBACK_UI.md`](PLAYBACK_UI.md). Dove il motivo di un valore non è noto, non è indicato.

## Colori

| Nome | Valore | Uso |
|---|---|---|
| Accento | `MaterialTheme.colorScheme.border` (viola di default, segue il tema) | avanzamento, funzione attiva, spunte |
| `ControlSurface` | `#555555` al **42%** | tutti i tasti senza focus, in tutta l'app (decisione del 23 dicembre 2026; prima 66%) |
| `FocusContainer` / `FocusContent` | bianco / `#141317` | elemento con il focus |
| `Content` / `ContentMuted` | bianco / bianco al 70% | testi e icone |
| `Surface` | `#141317` al 90% | pannelli |
| `SurfaceSoft` | `#141317` al 60% | nessun uso nel player |
| `Hairline` | bianco al 12% | bordo dei pannelli, tasto con pannello aperto |
| `Stage` | `#0E0D10` | sfondo di Up Next |
| `CountdownFill` | bianco al 35% | riempimento del countdown |

## Forme e misure

- Raggi: tasti e righe **12 dp** (`RowShape`), pannelli 20 dp, immagini 8 dp, video e scheda di Up Next 12 dp. Interruttori e punti restano tondi.
- Margini dello schermo: 48 dp ai lati, 24 dp in alto, 28 dp in basso; i pannelli stanno a 92 dp dall'alto e 8 dp sopra i controlli.
- Testi: titolo 18 sp, corpo 14 sp, didascalie 12 sp.

## Tasti

| Tasto | Misura | A riposo |
|---|---|---|
| Audio, Sottotitoli, Capitoli, Coda, Impostazioni (`ActionKey`) | 52×46 dp, icona 22, spazio 6, ancorati in basso a destra | `ControlSurface` |
| Play/Pausa | 46×46 dp, icona 28 | `ControlSurface` |
| Esci, Riavvia, Successivo | 42×42 dp, spazio 14 | senza sfondo |
| Salta | testo, altezza dal contenuto | `ControlSurface` |

- **Focus**: fondo bianco pieno, icona scura, ingrandimento massimo 1,04; etichetta sotto il tasto, senza spostare nulla (Play/Pausa e Salta non ne hanno).
- **Funzione attiva** (per esempio Preferito, Visto o un filtro in uso): tasto pieno nel colore di accento, nessun punto; l'icona resta a contorno, bianca o scura secondo il contrasto. Con un accento quasi bianco il tasto è bianco al 28%.
- **Pannello aperto**: il suo tasto resta riconoscibile (`Hairline` sopra `ControlSurface`), se non è già attivo.
- Non ci sono tasti disattivati: ciò che non è disponibile non compare.

## Barra di avanzamento

4 dp, **8 dp quando Play/Pausa ha il focus**. Fondo bianco al 35%, buffer al 60%, avanzamento nell'accento. **Nessun pallino o playhead**, mai, nemmeno con il focus o durante lo scorrimento: decisione del proprietario, non reintrodurlo.

## Sfumature

- Sotto i controlli: nero 75% in alto, trasparente tra 30% e 50%, nero 90% in basso.
- Schermata di pausa: da sinistra, nero 86% → 74% (al 30%) → 34% (al 60%) → 10% (dall'85%).
- Scorrimento veloce: nero 85% in basso, dal 45% dell'altezza.

## Pannelli

Larghezze: audio, sottotitoli e scelte 320 dp; impostazioni e ritardo 340; capitoli 420; coda 470; ricerca sottotitoli 480. Riga con focus bianca, senza ingrandimento. La scelta in uso ha la spunta nel colore del testo della riga (bianca, scura sulla riga con il focus), indipendente dal focus; se la riga ha un'immagine, un punto nell'accento. Il tasto Sottotitoli non cambia mai colore, né con i sottotitoli accesi né con quelli forzati.

## Animazioni

| Cosa | Durata |
|---|---|
| Focus / etichetta | 150 / 120 ms |
| Controlli: comparsa / scomparsa | 180 / 220 ms |
| Pannelli | 200 ms |
| Schermata di pausa | attesa 2 s, comparsa 600 ms, scomparsa 220 ms |
| Scorrimento veloce: cambio di anteprima | immediato, 18 al secondo |
| Anteprima singola / vicine al rilascio | scorrimento 120 ms / opacità da 45% a 100% in 150 ms |
| Up Next | 400 ms; espansione serie 650 ms; dissolvenza film 400 ms |

Compose applica a queste animazioni la scala di sistema; il countdown di Up Next segue invece l'orologio dei fotogrammi.

## Icone

`personal/res/drawable/personal_ic_*`: a contorno, disegnate per il player.

## Pulsante Salta

Tasto con etichetta: 46 dp, raggio 12, icona 22 dp, `ControlSurface` a riposo, bianco pieno con focus, scala 1,04, ombra ferma (nero 50%) solo con il focus. Comportamento in `PLAYBACK_UI.md`.
