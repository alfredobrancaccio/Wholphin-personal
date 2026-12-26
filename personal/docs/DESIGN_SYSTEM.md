# Design system

Aggiornato il 26 dicembre 2026 con lo stile approvato dal proprietario (rapporto in [`app-ui/nuovo-stile.md`](app-ui/nuovo-stile.md)). I valori stanno in `ui/redesign/NewLook.kt`, `RedesignTokens.kt`, `Motion.kt`, `NamedKeys.kt`, `PageBackdrop.kt` e `ui/playback/personal/PlayerTheme.kt`. Il comportamento del player è in [`PLAYBACK_UI.md`](PLAYBACK_UI.md).

Vale per il player (sempre) e per le pagine con «Nuova interfaccia». Home, film, serie e menu sono già nello stile nuovo. Librerie, pannelli, Scopri, playlist, impostazioni e accesso prendono caratteri, fondo, schede e focus comuni, ma la loro revisione è **da fare**. Musica, Live TV e foto restano con l'aspetto originale (`OriginalLook`).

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
| `PageBackground` | `#0B0C0E` (nero con il tema OLED) | fondo delle pagine |
| `Veil` | `#08090B` | scurisce le immagini; con «Colore dinamico» prende un accenno del colore dell'immagine, sempre altrettanto scuro |
| Pannelli | `#0F1012` al 95% nel player, pieno altrove | |
| Focus | bianco, testo `#111214` | tasti, righe |
| `MainKeySurface` | `#53575D` all'85% | Riprendi, Riproduci, Play/Pausa, Salta, icona di pausa |
| `SideKeySurface` | `#2F3338` al 78% | Dettagli |
| Testo | bianco; dati al 72%, secondario al 70% | |

**L'accento del tema non colora più** focus, avanzamento, scelte e funzioni attive, né nel player né nelle pagine riviste: ciò che è attivo ha l'icona piena. Sottotitoli non cambia mai colore. I tasti squadrati `#555555` al 42% (`ControlSurface`) restano solo nelle pagine ancora da rivedere.

## Forme e spazi

Raggi 4 (immagini), 6 (tasti e righe), 8 (pannelli). Spazi 4, 8, 16, 24, 48; margine dello schermo 48 dp. Nessun bordo e nessuna sfocatura.

## Tasti

| Tasto | Misura | A riposo |
|---|---|---|
| Riprendi/Riproduci (scheda) | 56 dp, almeno 130 di larghezza | `MainKeySurface` |
| Gli altri comandi della scheda | 56 dp, almeno 84 | icona e nome sotto, **niente fondo, bordo o contorno** |
| Audio, Sottotitoli, Capitoli, Coda, Impostazioni (player) | 46 dp, almeno 62 | icona e nome **sempre visibile**, niente fondo |
| Play/Pausa | 46×46 dp | `MainKeySurface` |
| Esci, Riavvia, Successivo | 42×42 dp | senza fondo |

Con il focus: bianco pieno, senza ingrandimento. Con un pannello aperto il suo tasto resta bianco e gli altri scendono al 45%. Ciò che non è disponibile non compare.

## Schede

- Focus: ingrandimento 1,06, filo bianco di 2 dp attorno all'immagine, altre schede della riga al 62%. È solo disegno: nessuna nuova composizione. Le persone sono come le altre.
- **Un solo segno**, bianco, in alto a destra: visto, altrimenti quanti episodi restano, preferito, versioni, numero dell'episodio. Quali si vedono lo decidono le impostazioni di sempre. L'avanzamento è una linea bianca di 3 dp in basso.

## Sfondo

A tutto schermo in Home, film e serie (`PageBackdrop.kt`):

- resta l'ultima immagine finché la nuova non è pronta, poi dissolvenza di 400 ms;
- si chiede solo dopo 200 ms di focus fermo, alla misura dello schermo; mai più di due in memoria, fuori dalla cache delle immagini; nessuna dietro il player;
- senza immagine, il fondo.

«Stile sfondo»: *Colore dinamico* tinge il velo, *Solo immagine* lo tiene neutro, *Nessuno* lascia il fondo. Le altre pagine tengono il fondale di prima.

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
| Pannelli | 200 ms |
| Schermata di pausa | attesa 2 s, comparsa 600 ms, scomparsa 220 ms |
| Scorrimento veloce: cambio di anteprima | immediato, 18 al secondo |
| Up Next | 400 ms; espansione serie 650 ms; dissolvenza film 400 ms |

Si anima solo in disegno. Compose applica la scala di sistema; il countdown di Up Next segue l'orologio dei fotogrammi. Patina del countdown: bianco al 35%.

## Icone

`personal/res/drawable/personal_ic_*`: a contorno; piene quando la funzione è attiva.
