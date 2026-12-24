# Consigliati nelle librerie di film e serie

24 dicembre 2026, ramo `feature/app-ui-redesign`. Vale solo con **Nuova interfaccia** accesa.

## Funzioni prima e dopo

Prima: `RecommendedMovie`, `RecommendedTvShow`, `RecommendedContent` (`HomePageContent`). Ora: `StoryRows` della Home sotto le schede della libreria, con lo stesso `RecommendedViewModel`.

| Funzione | Ora | Provata (`RecommendedTest`, `RecommendedSeriesTest`, dati di prova) |
|---|---|---|
| Righe e ordine (continua, prossimi, usciti, aggiunti, più votati non visti, suggerimenti) | invariati; le vuote non si vedono | l'ordine è quello del ViewModel, non riprovato |
| OK apre, Play riproduce, «Vedi altro» | invariati | sì |
| Menu (OK tenuto): vai a, visto, preferito, playlist, elimina, informazioni | pannello, come nella Home | apertura e chiusura |
| Schede nascoste scendendo | le righe restano ferme | sì |
| ↑ alle schede, ↓ torna alla stessa scheda | sì | sì |
| Ritorno da un titolo | stessa scheda | sì |
| Fondale a tutto schermo solo qui | sì | la scelta, non il disegno nell'app |
| Aggiunti e usciti di recente: la serie, una volta | anche in «Vedi altro» | la logica, con server finto |
| Continua a guardare, Prossimi: l'episodio, uno per serie | anche in «Vedi altro» di Continua | la logica, con server finto |

## Scelte

- Le righe cominciano alla stessa altezza di Scopri, con le schede sopra, e occupano tutta la larghezza.
- Le righe sono disegnate dietro le schede e il sistema non le cercherebbe scendendo: ↑ e ↓ passano da un punto invisibile nell'intestazione di `StoryRows`, che porta alla scheda ricordata. `StoryRows` non è modificato.
- Fondale: la scheda lo chiede con `ownBackdropTabs` (`NewInterface.kt`), perché dalla destinazione non si sa quale scheda è aperta.
- «Prossimi episodi» in «Vedi altro» resta la richiesta di prima: il server dà già un episodio per serie.

## Limiti

- Come nella scheda di prima, segnare visto o preferito dal menu non aggiorna la riga finché non si rientra.
- «Vedi altro» di Continua a guardare (serie) legge tutto l'elenco in una volta.
- Eliminando un titolo da un «Vedi altro» raggruppato, l'elenco è riletto dall'inizio.

## Non verificato

- Nessuna prova su Fire TV né con un server vero.
- «Vedi altro» dentro l'app (`ItemGridViewModel`): provata la logica, non il ViewModel.
- Fondale e menu laterale dentro l'app vera; la libreria intera (i ViewModel usano Hilt).

## Schermate

In [`consigliati/`](consigliati/), senza manifesti: `1_consigliati`, `2_schede`, `3_riga_successiva`. Prodotte dai test.

## Controlli

Una sola suite completa, sul ramo fino a `ded870dc`:

| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | 977 test, 0 falliti, 11 saltati |
| `assembleDefaultDebug`, `assembleDefaultRelease` | riuscite; APK eliminati |
| `lintDefaultRelease` | 252 errori (quelli di Wholphin), 113 avvisi; nessun errore nei file di questo lavoro (l'avviso `MissingQuantity` sul plurale delle stagioni c'era già) |
| `ktlint` 1.8.0 sui file di questo lavoro | 0 |
