> **Grafica superata: non usare come riferimento.**

# Fase 1: correzioni dopo l'approvazione dell'aspetto

23 dicembre 2026, ramo `feature/app-ui-redesign`. Modificati solo file in `ui/redesign/` (app, debug, test) e la documentazione. `LiftLayout` cambia solo per il punto 1; nessun file upstream o del player.

| # | Richiesta | Soluzione |
|---|---|---|
| 1 | Etichetta della riga successiva tagliata | Ogni riga occupa anche lo spazio che serve perché il titolo di quella dopo sia intero o fuori schermo (`rowExtents`). Vale a riposo e con la riga sollevata |
| 2 | Titolo grande troppo lungo | 66, 58, 50, 44 sp: il primo in cui sta in due righe; a 44 si tronca. Il titolo compatto resta di 36 sp su una riga |
| 3 | Avanzamento su Riprendi con il focus | `progressOnFocus`: accento se il contrasto sul bianco è almeno 3:1, altrimenti il colore scuro |
| 4 | Titolo e trama seguono la scheda | La struttura lo permetteva già (il racconto è contenuto passato dal chiamante). Aggiunto nell'anteprima, senza modificare la struttura |

**Capsule.** Colore, altezza, tasti e spaziature arrivano da `PlayerTheme` e `ControlsCapsule`. C'era una copia, l'altezza di Riprendi (46), ora letta da `PlayerTheme.CapsuleHeight`. Lo stile dei badge tecnici invece riproduce quello scritto dentro `TechnicalInfoRow` del player, che non è un componente richiamabile.

**Effetto del punto 3.** Con il focus diventa scuro nei temi **verde, arancio e OLED**. Negli altri resta l'accento. Verificato da un test su tutti i temi.

## Da decidere all'inizio della fase 2

- Nella scheda film, con il focus su un film simile, il titolo in alto cambia ma Riprendi e capsule restano del film della pagina. Per la Home il mandato dice che Riprendi segue la scheda; per la scheda film non è detto.
- Cosa mostra il racconto per persone e capitoli, che non hanno trama.

## Controlli

`assembleDefaultDebug` riuscita; 13 test mirati, 0 falliti; ktlint 1.8.0: 0 violazioni. Non eseguiti suite completa, lint, build release. Nessun dispositivo reale.

## Schermate e video

| | |
|---|---|
| ![](fase1-correzioni/01_riposo.jpg) | ![](fase1-correzioni/02_capsule.jpg) |
| ![](fase1-correzioni/03_trama.jpg) | ![](fase1-correzioni/04_riga_sollevata.jpg) |
| ![](fase1-correzioni/05_scorrimento_riga.jpg) | ![](fase1-correzioni/06_seconda_riga.jpg) |
| ![](fase1-correzioni/07_dati_mancanti.jpg) | ![](fase1-correzioni/08_titolo_lungo.jpg) |
| ![](fase1-correzioni/09_titolo_lungo_compatto.jpg) | ![](fase1-correzioni/10_schede_grandi.jpg) |
| ![](fase1-correzioni/11_tema_oled.jpg) | ![](fase1-correzioni/12_tema_oled_sollevata.jpg) |
| ![](fase1-correzioni/13_destra_sinistra.jpg) | ![](fase1-correzioni/14_titolo_ridotto.jpg) |

[Video della navigazione](fase1-correzioni/navigazione.mp4)
