> **Grafica superata: non usare come riferimento.**

# Fase 1: correzioni 5–7

23 dicembre 2026, ramo `feature/app-ui-redesign`. Modificati solo i file del redesign, un'icona nuova e la documentazione. Nessun file upstream o del player.

| # | Richiesta | Soluzione |
|---|---|---|
| 5 | Tasti squadrati al posto della capsule | `ActionKeys.kt`, generico; Riprendi con lo stesso raggio, l'avanzamento segue l'angolo |
| 6 | Fluidità del sollevamento | Comandi e righe sono disposti una volta sola nella posizione sollevata e poi solo spostati: il valore animato si legge in fase di posizionamento e di disegno |
| 7 | Titolo compatto fermo | Il racconto compatto ha un'altezza riservata (`compactStoryHeight`) e parte dall'alto; lo spazio che avanza resta sopra i comandi |

Per il punto 6 il racconto, che cambia forma, passa subito alla nuova disposizione e compare in dissolvenza; tornando a riposo è ritagliato sul bordo dei comandi, per non finirci sotto durante il movimento.

Per il punto 7, da compatto resta riservata anche la riga sopra il titolo (vuota se non serve), dove andrà il titolo del film per persone e capitoli.

## Come usare i tasti

```kotlin
ActionKeys(
    listOf(
        ActionKey(
            icon = R.drawable.personal_ic_favorite,
            activeIcon = R.drawable.personal_ic_favorite_filled, // solo per icone con forma piena
            label = "Preferito",          // sotto il tasto con il focus, e per l'accessibilità
            testTag = "control_favorite",
            modifier = Modifier,          // qui focusRequester e proprietà del focus
            active = true,                // riempito con l'accento
            open = false,                 // il suo pannello è aperto
            onClick = { },
        ),
    ),
)
```

- Si elencano solo le azioni disponibili: non esiste uno stato disabilitato. Non c'è la pressione lunga.
- `ActionKeyButton(key)` disegna un tasto singolo, per disposizioni diverse dalla riga.
- Dipende solo da `PlayerTheme` e `FloatingLabel`. Non conosce la scheda film.
- L'etichetta esce dai limiti del tasto, 4 dp sotto: lasciare circa 20 dp liberi e non ritagliare il contenitore. Un'etichetta lunga sull'ultimo tasto a destra può uscire dallo schermo.
- Per il player: `ActionKey` ha gli stessi campi di `CapsuleControl`, più `activeIcon`. La riga ha il tag `action_keys` invece di `controls_capsule`.

**Colori.** Fondo `PlayerTheme.ControlSurface`; focus bianco con icona scura, scala 1,04; attivo pieno nel colore d'accento. Icona attiva scura in verde e arancio, bianca negli altri temi; in OLED, dove l'accento è quasi bianco, il fondo attivo è bianco al 28%. Con il focus un tasto attivo è bianco come gli altri: lo distinguono l'etichetta e, per il preferito, il cuore pieno.

## Deciso per la fase 2, non implementato

- Nelle schede film e serie Riprendi e i comandi appartengono sempre alla pagina.
- Con il focus su simili, collezioni, extra, Scopri o persone si attenuano al 35%; su capitoli ed episodi restano pieni.
- Persone: titolo del film sopra, poi nome e ruolo. Capitoli: titolo del film sopra, poi nome e tempo. Nessuna trama.
- Il pannello Altro si fa in fase 2.

## Controlli

`assembleDefaultDebug` riuscita; 16 test mirati, 0 falliti; ktlint 1.8.0: 0 violazioni. Non eseguiti suite completa, lint, build release. La fluidità non è misurata e nulla è stato provato su un dispositivo.

## Schermate e video

[Video della navigazione](fase1-correzioni-2/navigazione.mp4)

| | |
|---|---|
| ![01_riposo](fase1-correzioni-2/01_riposo.jpg) | ![02_capsule](fase1-correzioni-2/02_capsule.jpg) |
| ![03_trama](fase1-correzioni-2/03_trama.jpg) | ![04_riga_sollevata](fase1-correzioni-2/04_riga_sollevata.jpg) |
| ![05_scorrimento_riga](fase1-correzioni-2/05_scorrimento_riga.jpg) | ![06_seconda_riga](fase1-correzioni-2/06_seconda_riga.jpg) |
| ![07_dati_mancanti](fase1-correzioni-2/07_dati_mancanti.jpg) | ![08_titolo_lungo](fase1-correzioni-2/08_titolo_lungo.jpg) |
| ![09_titolo_lungo_compatto](fase1-correzioni-2/09_titolo_lungo_compatto.jpg) | ![10_schede_grandi](fase1-correzioni-2/10_schede_grandi.jpg) |
| ![11_tema_oled](fase1-correzioni-2/11_tema_oled.jpg) | ![12_tema_oled_sollevata](fase1-correzioni-2/12_tema_oled_sollevata.jpg) |
| ![13_destra_sinistra](fase1-correzioni-2/13_destra_sinistra.jpg) | ![14_titolo_ridotto](fase1-correzioni-2/14_titolo_ridotto.jpg) |
| ![15_attivo_arancio](fase1-correzioni-2/15_attivo_arancio.jpg) | ![16_attivo_con_focus](fase1-correzioni-2/16_attivo_con_focus.jpg) |
