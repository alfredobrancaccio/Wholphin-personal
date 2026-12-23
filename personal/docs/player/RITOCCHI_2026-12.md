# Ritocchi del player — dicembre 2026

Rapporto finale, 23 dicembre 2026. Ramo `feature/app-ui-redesign`, partendo da `339bfceb`.

**Non ho provato niente su Fire TV, né su un altro dispositivo o emulatore.** Tutte le prove sono test Robolectric sulla pagina di riproduzione, con un player finto; schermate e video sono la loro resa a 1920×1080, con scene, logo e anteprime inventati.

## Controlli eseguiti

- `testDefaultDebugUnitTest`: 621 test, 0 falliti (129 di `ui.playback`), dopo il rifacimento dello scorrimento.
- `assembleDefaultDebug`: riuscito.
- ktlint 1.8.0 sui file `.kt` modificati: 0 violazioni.
- Non eseguiti: `lintDefaultRelease`, `assembleDefaultRelease` (manca la chiave di firma). Nessun APK distribuito, `PERSONAL_REVISION` invariato.

## Commit

| Commit | Contenuto |
|---|---|
| `e4dc87c5` | D-pad spostato su Play/Pausa, barra senza focus |
| `85fae9fd` | Icone di Impostazioni e Riavvia |
| `c83381cc` | Schermata di pausa |
| `ed5f90db` | Scorrimento a 180 s al secondo |
| `5e8314c4` | Pausa nascosta con un pannello aperto |
| `116dd290` | Scorrimento veloce | vedi sopra | vedi sopra | vedi sopra |
| Tasti squadrati | `PlaybackOverlay.kt`, `PlayerWidgets.kt`, `PlayerTheme.kt`; `ControlsCapsule.kt` eliminato | test dei pannelli; schermate su scena chiara e scura; anteprime dell'interfaccia rigenerate | contrasto su un televisore vero |
| Focus dopo Salta | `PlaybackPageInteractionTest.kt` | il test nuovo | — |
| Documenti | `personal/docs/PLAYBACK_UI.md`, `DESIGN_SYSTEM.md`, `CLAUDE.md`, `AGENTS.md`, `PERSONAL_CHANGES.md`, `UPSTREAM_SYNC.md` | ricavati dal codice | dove il motivo non è noto è scritto |

## Cosa è cambiato rispetto a prima, in breve

- **Sfondo dei tasti**: 42% in tutta l'app, quindi anche il tasto Riprendi e i tasti dell'interfaccia nuova.
- **Icone sulla scena chiara**: si leggono, la sfumatura in basso non è stata rafforzata.

## Dubbi e limiti

1. **Anteprime sulla Fire TV**: ogni foglio occupa circa 11 MB in RGB_565 e con 10 s di intervallo basta per circa 5,5 s di pressione. Se il caricamento non tiene il passo, al centro resta ferma l'ultima immagine mentre tempo e barra avanzano.
2. RGB_565 può mostrare bande di colore nelle sfumature delle anteprime.
3. `PlayerTheme.CapsuleHeight` conserva il vecchio nome perché lo usa `ui/redesign/`.
4. Gli APK installabili sopra quello attuale richiedono `PERSONAL_REVISION` ≥ 3.

## Da provare sulla Fire TV

1. Pressione breve e lunga su Play/Pausa e a controlli nascosti.
2. Scorrimento tenuto premuto: fluidità a 18 al secondo, immagini ferme, bande di colore, arresto al rilascio.
3. Pausa: comparsa dopo 2 s, logo, pannelli, Back.
4. Tasti su scene chiare, con sottotitoli attivi e pannello aperto.
5. Salta e ritorno del focus.
