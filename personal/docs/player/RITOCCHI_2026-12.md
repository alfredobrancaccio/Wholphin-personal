# Ritocchi del player — dicembre 2026

Rapporto finale, 23 dicembre 2026. Ramo `feature/app-ui-redesign`, partendo da `339bfceb`.

**Non ho provato niente su Fire TV, né su un altro dispositivo o emulatore.** Tutte le prove sono test Robolectric sulla pagina di riproduzione, con un player finto; schermate e video sono la loro resa a 1920×1080, con scene, logo e anteprime inventati.

## Controlli eseguiti

- `testDefaultDebugUnitTest`: 622 test, 0 falliti (130 di `ui.playback`).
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
| `116dd290` | Scorrimento a scatti |
| `6e29d60c` | Tasti squadrati al posto della capsule |
| `01d49be9` | Test del focus dopo Salta |
| `e64fdaf2` | Riferimenti ai documenti nei commenti |
| `17a09420` | Documenti e regole |

`ui/redesign/` non è stato modificato.

## Punto per punto

| Punto | File principali | Prova | Cosa resta senza prova |
|---|---|---|---|
| Barra senza focus, salto e scorrimento da Play/Pausa | `PlaybackOverlay.kt`, `PlayerWidgets.kt` | test sulla pagina | sensazione col telecomando vero |
| Icone | `personal/res/drawable/personal_ic_{settings,restart}.xml` | schermate | resa sul televisore |
| Schermata di pausa | `PauseScreen.kt` (nuovo), `PlaybackOverlay.kt`, `PlaybackPage.kt` | test: non subito, dopo 2 s, ripresa, Back, scorrimento, pannello aperto e chiuso | logo vero dal server; caricamento reale (buffering) |
| Scorrimento a scatti | `ScrubState.kt`, `ScrubOverlay.kt` | test: ripetizioni ogni 30, 50, 100 ms; ferma e centrata tra due scatti; fotogramma in ritardo; rilascio; pressione singola; inizio e fine. Video | fluidità, ritmo percepito, caricamento dei fogli veri |
| Tasti squadrati | `PlaybackOverlay.kt`, `PlayerWidgets.kt`, `PlayerTheme.kt`; `ControlsCapsule.kt` eliminato | test dei pannelli; schermate su scena chiara e scura; anteprime dell'interfaccia rigenerate | contrasto su un televisore vero |
| Focus dopo Salta | `PlaybackPageInteractionTest.kt` | il test nuovo | — |
| Documenti | `personal/docs/PLAYBACK_UI.md`, `DESIGN_SYSTEM.md`, `CLAUDE.md`, `AGENTS.md`, `PERSONAL_CHANGES.md`, `UPSTREAM_SYNC.md` | ricavati dal codice | dove il motivo non è noto è scritto |

## Cosa è cambiato rispetto a prima, in breve

- **Scorrimento**: un'anteprima ogni 40 s, uno scatto ogni 222 ms circa, 60 ms di movimento. In un secondo di pressione si arriva a circa 170 s dal punto di partenza (10 s subito, poi 4 scatti), più il ritardo di riconoscimento della pressione lunga; sulle pressioni più lunghe la media è 180 s al secondo. Le costanti sono in testa a `ScrubState.kt`.
- **Sfondo dei tasti**: 42% in tutta l'app, quindi anche il tasto Riprendi e i tasti dell'interfaccia nuova.
- **Icone sulla scena chiara**: si leggono, la sfumatura in basso non è stata rafforzata.

## Dubbi e limiti

1. **Anteprime sulla Fire TV**: ogni foglio trickplay occupa circa 23 MB decodificato e con 10 s di intervallo copre 25 scatti, circa 5,5 s di scorrimento. Se il caricamento non tiene il passo compaiono riquadri scuri. Da provare sul dispositivo.
2. **Sinistra dal primo tasto in basso**: con la capsule il focus poteva spostarsi altrove per vicinanza. Non l'ho ricontrollato con i tasti nuovi e non l'ho modificato.
3. `PlayerTheme.CapsuleHeight` conserva il vecchio nome perché lo usa `ui/redesign/`.
4. Gli APK installabili sopra quello attuale richiedono `PERSONAL_REVISION` ≥ 3.

## Da provare sulla Fire TV

1. Pressione breve e lunga su Play/Pausa e a controlli nascosti.
2. Scorrimento tenuto premuto: ritmo, arresto al rilascio, riquadri scuri.
3. Pausa: comparsa dopo 2 s, logo, pannelli, Back.
4. Tasti su scene chiare, con sottotitoli attivi e pannello aperto.
5. Salta e ritorno del focus.
