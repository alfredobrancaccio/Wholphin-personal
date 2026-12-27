# Altezze, tasti lunghi, trama nelle righe, filtri dell'evidenza e tasto ☰

27 dicembre 2026, ramo `feature/app-ui-redesign`. Regole e misure in [`../DESIGN_SYSTEM.md`](../DESIGN_SYSTEM.md).

## Altezze e tasti

Approvati dal proprietario: `c62d0dfa` (altezze) ed `ea502744` (tasti). Tutto è a metà strada tra la prima versione e quella delle otto correzioni. Riproduci/Riprendi e Dettagli sono lunghi e sottili, con il tempo rimasto accanto al nome.

## Trama nelle righe di film e serie (`676f0fa6`)

| Riga con il focus | In alto |
|---|---|
| Capitoli, extra | logo o titolo, dati e trama del film o della serie aperti; il nome del capitolo resta sotto la sua immagine |
| Simili, collezioni, Scopri | logo, dati e trama del titolo con il focus, che cambiano spostandosi |
| Episodi | come prima |

**Causa.** Lo spazio dei tasti nascosti che toglieva la trama era vero fino alle otto correzioni; per le righe di altri titoli `624f5eee` lo aveva già tolto, ma con altre misure. Per capitoli ed extra la trama mancava per scelta: si mostrava solo il loro nome. Ora le misure sono quelle della Home.

La trama era già nella richiesta delle righe. Mancava il genere, aggiunto alla stessa richiesta: nessuna in più.

## Contenuti in evidenza (`b543d6fa`)

Avanzate, Interfaccia, Contenuti in evidenza. Spento «Mostra», le altre voci si nascondono.

| | Valori | Predefinito |
|---|---|---|
| Mostra | acceso, spento | acceso, o come era |
| Librerie | una o più di film, di serie o miste | tutte |
| Tipo | film e serie, solo film, solo serie | film e serie |
| Valutazione minima della community | qualsiasi, da 5 a 9 | qualsiasi |
| Qualità minima, solo per i film | qualsiasi, HD, 4K | qualsiasi |
| Generi | uno o più | qualsiasi |
| Anno minimo | gli ultimi cinque, poi ogni 5 e ogni 10 fino al 1950 | qualsiasi |
| Solo non visti | acceso, spento | acceso |
| Ordine | aggiunti di recente, valutazione più alta, casuale | aggiunti di recente |
| Numero di titoli | da 3 a 10 | 6 |

- **Predefiniti**: stesso percorso di prima, nessuna richiesta in più. Anche cambiando solo il numero di titoli.
- **Richieste**: una sola per tutte le librerie; una per ogni libreria scelta; due, film e serie, se c'è una qualità minima. Filtra il server, con `GetItemsFilter`. Partono dopo le righe.
- **Niente salti**: finché i titoli non arrivano, il loro posto è vuoto e tiene il focus. Se intanto si scende nelle righe, si resta lì.
- **Nessun titolo**: le righe salgono al posto dell'evidenza e la pagina delle impostazioni lo dice in alto.
- **Casuale**: cambia quando la Home viene ricreata o cambiano i filtri. Tornando da un film l'ordine resta; esce solo ciò che si è appena visto.
- **Salvataggio** per utente e server. Librerie e generi che non esistono più sono ignorati.

Eccezioni:

- **Libreria mista con qualità minima**: il server scarterebbe le serie. Si chiedono al massimo 30 titoli con la larghezza del video e la qualità si controlla nell'app. Se tra quei 30 nessuno va bene, l'evidenza resta vuota.
- **Genere cancellato dal server, senza altri risultati**: servono l'elenco dei generi e una seconda ricerca. Finisce quando si cambia una voce della pagina, che lo dimentica.

## Tasto ☰ (`ed3f2385`)

Fa ciò che fa OK tenuto premuto, ovunque ci sia un'azione, pannelli compresi. È un punto solo (`MenuKey.kt`): legge l'azione dichiarata dall'elemento con il focus, quindi non può mai valere come OK. La finestra principale e ogni pannello lo usano, perché i pannelli sono finestre separate.

- Agisce alla pressione, una volta sola.
- A menu dell'elemento aperto, lo chiude. Un elenco di scelte aperto con un tasto resta aperto.
- Fuori: player, foto a tutto schermo, campi di testo, «Nuova interfaccia» spenta.
- Il salvaschermo riceve i tasti prima di tutti, come già faceva: la prima pressione lo chiude soltanto. Quel codice non è cambiato e non ha un test per ☰.

## Schermate

Dai test, con immagini e titoli inventati.

| | |
|---|---|
| ![Film, Capitoli](evidenza-e-menu/film_capitoli.jpg) | ![Film, Simili](evidenza-e-menu/film_simili.jpg) |
| ![Serie, Simili](evidenza-e-menu/serie_simili.jpg) | ![Home, in evidenza](evidenza-e-menu/home_evidenza.jpg) |
| ![Contenuti in evidenza](evidenza-e-menu/impostazioni.jpg) | ![Scelta dei generi](evidenza-e-menu/impostazioni_generi.jpg) |
| ![Nessun titolo](evidenza-e-menu/impostazioni_nessuno.jpg) | ![Film](evidenza-e-menu/film.jpg) |
| ![Serie](evidenza-e-menu/serie.jpg) | |

## Controlli

Sul codice del commit `a236a1b6`; dopo ci sono solo documenti.

- `testDefaultDebugUnitTest`: 1136 test, 0 falliti, 13 saltati (generano schermate e filmati, attivi solo su richiesta).
- `ktlint` 1.8.0 sui file modificati: 0 violazioni.
- `lintDefaultRelease`: **252 errori, invariati** (il comando termina quindi in errore, come prima), 127 avvisi e 3 suggerimenti, invariati.
- `assembleDefaultDebug` e `assembleDefaultRelease`: riuscite, release non firmata. APK eliminati, `PERSONAL_REVISION` non cambiato.

## Non verificato

- **Nulla è stato provato su una Fire TV**, telecomando compreso: che ☰ arrivi all'app come `KEYCODE_MENU` e non lo prenda Fire OS va controllato lì.
- **Nessun server vero**: risposte ai filtri (HD, 4K, generi, anni), tempi con librerie grandi, raccolte raggruppate.
- ☰ è provato sui componenti comuni (schede, righe, tasti, menu, pannelli), non pagina per pagina.
