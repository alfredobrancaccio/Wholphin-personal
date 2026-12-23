# Ritocchi del player — dicembre 2026

Rapporto aggiornato il 23 dicembre 2026. Ramo `feature/app-ui-redesign`, partendo da `339bfceb`.

**Non ho provato niente su Fire TV, né su un altro dispositivo o emulatore.** Tutte le prove sono test Robolectric sulla pagina di riproduzione, con un player finto; schermate e video sono la loro resa a 1920×1080, con scene, logo e anteprime inventati.

## Controlli eseguiti

- `testDefaultDebugUnitTest`: 637 test, 0 falliti (135 di `ui.playback`).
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
| `116dd290` | Scorrimento a scatti di 40 s (superato) |
| `6e29d60c` | Tasti squadrati al posto della capsule |
| `01d49be9` | Test del focus dopo Salta |
| `e64fdaf2`, `17a09420` | Riferimenti, documenti e regole |
| `2ba12d5e` | Scorrimento a riquadro fisso, ← dal primo tasto |
| `7ad2ba90` | Controlli nascosti subito, foglio caricato alla prima pressione |
| ultimo commit del ramo | Fogli in anticipo solo su disco, pellicola via subito con Back |

`ui/redesign/` non è stato modificato da questo lavoro.

## Scorrimento veloce (sostituisce la sezione 6)

L'indicazione di un'anteprima ogni 40 s era sbagliata. Tenendo premuto, il riquadro centrale è fisso e mostra tutte le anteprime una dopo l'altra. `SCRUB_FAST_STEP_MS`, `SCRUB_SHIFT_MS` e `shift` sono stati eliminati.

| Richiesta | Prova | Senza prova |
|---|---|---|
| 18 anteprime al secondo, nessuna saltata | test: in 3 s le anteprime da 1 a 54, con ripetizioni ogni 30, 50, 100 ms. Video: da 10:10 a 21:00 tutte consecutive | frequenza reale della Fire TV |
| Riquadro fermo, nessuno scorrimento | test sulla funzione che dispone le anteprime; video | — |
| Vicine al 45%, poi 100% in 150 ms | video | nessun test automatico sull'opacità |
| Il rilascio non cambia anteprima; pressione singola di una | test | — |
| Ritardo recuperato senza salti | test | comportamento con fotogrammi persi sul dispositivo |
| Un solo tracciato per gli angoli | codice (`drawWithCache`) | guadagno non misurato |
| RGB_565 fuori dal thread principale, `prepareToDraw`, massimo 3 fogli | codice; test sulla scelta dei fogli | tempi di caricamento e memoria; nessun test sul formato |
| Fogli caricati alla comparsa dei controlli; ultima immagine se il foglio manca | codice; nel video il passaggio di foglio (16:40) non mostra riquadri scuri | rete vera |
| ← dal primo tasto in basso | il focus si spostava: test fallito prima della correzione, superato dopo | — |

Fotogrammi in ritardo: si avanza al massimo di un'anteprima per fotogramma, quindi sotto i 18 fotogrammi al secondo lo scorrimento rallenta invece di saltare immagini (**confermato dal proprietario**). Lo scorrimento è approvato.

## Ultimi due ritocchi

| Ritocco | Modifica | Prova |
|---|---|---|
| Due barre sovrapposte all'avvio della pressione lunga | controlli, sfumatura e schermata di pausa spariscono senza dissolvenza | test: dopo due fotogrammi non esistono più; fallisce senza la correzione |
| Caricamento a controlli nascosti | il foglio si carica alla prima pressione di ← o → | test: richiesto prima che la pressione sia riconosciuta come lunga; fallisce senza la correzione |

- Anche una pressione breve ora decodifica un foglio (circa 11 MB), liberato dopo un secondo: **approvato**.

I due ritocchi sono approvati dal proprietario.

## Ultime due modifiche (chiusura del lavoro sul player)

| Modifica | Cosa fa | Prova | Senza prova |
|---|---|---|---|
| Fogli scaricati in anticipo | solo cache su disco, senza decodifica, uno alla volta dalla posizione di avvio; niente senza cache su disco | test con un vero `ImageLoader` e una rete finta: nessuna decodifica, memoria vuota, file su disco, ordine; nessuna richiesta senza disco | rete e server veri; la chiamata da `PlaybackViewModel` non ha un test proprio |
| Back durante lo scorrimento | la pellicola sparisce senza dissolvenza | test sulla pagina; fallisce senza la correzione | resa sul dispositivo |

Per la conferma con OK la dissolvenza resta, perché i controlli non ricompaiono.

## Altri punti

| Punto | File principali | Prova | Cosa resta senza prova |
|---|---|---|---|
| Barra senza focus, salto e scorrimento da Play/Pausa | `PlaybackOverlay.kt`, `PlayerWidgets.kt` | test sulla pagina | sensazione col telecomando vero |
| Icone | `personal/res/drawable/personal_ic_{settings,restart}.xml` | schermate | resa sul televisore |
| Schermata di pausa | `PauseScreen.kt`, `PlaybackOverlay.kt`, `PlaybackPage.kt` | test: non subito, dopo 2 s, ripresa, Back, scorrimento, pannello aperto e chiuso | logo vero dal server; caricamento reale |
| Tasti squadrati (fondo 42% in tutta l'app) | `PlaybackOverlay.kt`, `PlayerWidgets.kt`, `PlayerTheme.kt`; `ControlsCapsule.kt` eliminato | test dei pannelli; schermate su scena chiara e scura; anteprime dell'interfaccia rigenerate | contrasto su un televisore vero |
| Focus dopo Salta | `PlaybackPageInteractionTest.kt` | test dedicato | — |
| Documenti | `personal/docs/PLAYBACK_UI.md`, `DESIGN_SYSTEM.md`, `CLAUDE.md`, `AGENTS.md`, `PERSONAL_CHANGES.md`, `UPSTREAM_SYNC.md` | ricavati dal codice | dove il motivo non è noto è scritto |

## Dubbi e limiti

1. **Anteprime sulla Fire TV**: ogni foglio occupa circa 11 MB in RGB_565 e con 10 s di intervallo basta per circa 5,5 s di pressione. Se il caricamento non tiene il passo, al centro resta ferma l'ultima immagine mentre tempo e barra avanzano.
2. **Memoria**: in memoria restano solo i fogli tenuti dal player, al massimo 3. Finché un foglio è in ritardo, l'ultima immagine può tenere il precedente come quarto.
3. RGB_565 può mostrare bande di colore nelle sfumature delle anteprime.
4. `PlayerTheme.CapsuleHeight` conserva il vecchio nome perché lo usa `ui/redesign/`.
5. Gli APK installabili sopra quello attuale richiedono `PERSONAL_REVISION` ≥ 3.

## Da provare sulla Fire TV

1. Pressione breve e lunga su Play/Pausa e a controlli nascosti: nessuna barra doppia all'avvio.
2. Scorrimento tenuto premuto: fluidità a 18 al secondo, immagini ferme, prime immagini a controlli nascosti, bande di colore.
3. Pausa: comparsa dopo 2 s, logo, pannelli, Back.
4. Tasti su scene chiare, con sottotitoli attivi e pannello aperto.
5. Salta e ritorno del focus.
