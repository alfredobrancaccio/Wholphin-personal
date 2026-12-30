> **Grafica superata: non usare come riferimento.**

# Fase 1: base comune

23 dicembre 2026. Ramo `feature/app-ui-redesign`, commit `64bf1ed3` (sopra `cb6346cd`). Aspetto approvato dal proprietario; le correzioni richieste dopo l'approvazione sono in [fase1-correzioni.md](fase1-correzioni.md).

Solo componenti e anteprime: **nessuna schermata dell'app è sostituita** e nessun file upstream o del player è modificato.

## File nuovi

| File (sotto `app/src/`) | Motivo |
|---|---|
| `main/.../ui/redesign/RedesignTokens.kt` | valori che il player non ha |
| `main/.../ui/redesign/LiftLayout.kt`, `LiftMetrics.kt` | racconto, comandi, righe che si sollevano |
| `main/.../ui/redesign/Story.kt` | logo o titolo, trama, dati, badge |
| `main/.../ui/redesign/ResumeButton.kt` | azione principale con avanzamento |
| `main/.../ui/redesign/DetailControls.kt` | comandi del film per `ControlsCapsule`, solo quelli disponibili |
| `main/.../ui/redesign/MediaCard.kt` | schede e righe, con le misure dell'app |
| `main/.../ui/redesign/RedesignBackdrop.kt` | fondale a tutto schermo nei tre stili |
| `debug/.../ui/redesign/RedesignPreview.kt` | anteprime con dati di esempio, escluse dalle release |
| `testDebug/.../ui/redesign/` | navigazione col telecomando e calcolo del sollevamento |

In `personal/res/drawable/`: `personal_ic_favorite`, `_watched`, `_trailer`, `_versions`, `_more`.

## Funzioni della scheda film: prima e nella base

Nessuna schermata è sostituita, quindi "dopo" indica solo ciò che l'anteprima contiene. "Provata" vale per l'anteprima, non per l'app.

| Funzione di oggi | Nell'anteprima | Provata |
|---|---|---|
| Riprendi o Riproduci | tasto Riprendi | focus sì, azione no |
| Ricomincia, Preferito, Visto, Trailer, Versione, Altro | capsule | presenza, assenza e focus sì; azioni no |
| Trama con informazioni | trama selezionabile | focus sì, finestra no |
| Elimina | non ancora (andrà in Altro, fase 2) | no |
| Righe (persone, capitoli, extra, collezioni, simili, Scopri) | due righe di esempio | scorrimento e ritorno del focus sì |
| Menu con OK tenuto premuto | non ancora | no |

## Controlli

- `assembleDefaultDebug`: riuscita.
- 10 test mirati, 0 falliti. ktlint 1.8.0 sui file nuovi: 0 violazioni.
- Non rieseguiti suite completa, lint e build release (iterazione di design).

## Schermate e video

Rese in ambiente di test (Robolectric, 1920 × 1080), non su televisore.

| | |
|---|---|
| A riposo ![](fase1/01_riposo.jpg) | Capsule ![](fase1/02_capsule.jpg) |
| Trama con focus ![](fase1/03_trama.jpg) | Riga sollevata ![](fase1/04_riga_sollevata.jpg) |
| Scorrimento ![](fase1/05_scorrimento_riga.jpg) | Seconda riga ![](fase1/06_seconda_riga.jpg) |
| Dati mancanti ![](fase1/07_dati_mancanti.jpg) | Titolo lungo ![](fase1/08_titolo_lungo.jpg) |
| Titolo lungo compatto ![](fase1/09_titolo_lungo_compatto.jpg) | Schede grandi ![](fase1/10_schede_grandi.jpg) |
| Tema OLED ![](fase1/11_tema_oled.jpg) | OLED sollevata ![](fase1/12_tema_oled_sollevata.jpg) |
| Da destra a sinistra ![](fase1/13_destra_sinistra.jpg) | [Video della navigazione](fase1/navigazione.mp4) |

## Non verificato

- Nessun dispositivo reale: fluidità e resa sulla Fire TV.
- Fondale con immagini del server, logo, scorrimento tenendo premuta una freccia.
- Da destra a sinistra con testo davvero in quella direzione (col testo italiano una riga della trama perde un carattere).
