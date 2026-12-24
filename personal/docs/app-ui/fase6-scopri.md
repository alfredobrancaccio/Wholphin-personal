# Fase 6: Scopri, parte 1 (schede e richieste)

24 dicembre 2026, ramo `feature/app-ui-redesign`. Vale solo con **Nuova interfaccia** accesa. La pagina principale di Scopri (parte 2) non è iniziata.

## Inventario delle schermate di prima

Letto da `ui/detail/discover/`.

**Scheda film** (`DiscoverMovieDetails`): logo o titolo; data, durata, classificazione, voto del pubblico e della critica; generi; motto; trama (OK apre la finestra con trama e generi); regia; tasto di stato; Richiedi per i disponibili in parte; Annulla (solo se la richiesta si può annullare); Escludi (solo con il permesso, non sui già esclusi); Trailer; righe Persone, Simili, Consigliati. I dati del titolo si rileggono quando la pagina torna in primo piano.

**Scheda serie** (`DiscoverSeriesDetails`): le stesse cose per le serie; nessuna riga delle stagioni (sono nella finestra di richiesta); nessuna rilettura al ritorno.

**Pagina persona** (`DiscoverPersonPage`): nome e griglia dei titoli nell'ordine di Seerr, con la posizione ricordata.

**Richiesta** (`RequestMovieDialog`, `RequestSeasonsDialog`): 4K solo se si possono chiedere entrambe le qualità; profilo e cartella con il predefinito (e lo spazio libero) se Seerr li fornisce; per le serie stagioni singole e tutte insieme, con quelle disponibili bloccate.

**Permessi e condizioni**: richiesta (`canRequestMovies` / `canRequestTv`), gestione esclusi (`MANAGE_BLOCKLIST`), qualità normale e 4K (`requestEnabled`, `request4kEnabled`), annullamento (`canCancelRequest`), stato del titolo (`SeerrAvailability`).

## Funzioni prima e dopo

«Provata»: c'è un test con il telecomando simulato e dati di prova (`DiscoverTest`).

| Funzione | Prima | Ora | Provata |
|---|---|---|---|
| Richiedi (non richiesto, con permesso) | tasto, finestra | tasto principale, pannello | sì |
| Senza permesso | tasto disattivato | **Non disponibile**, tenue, raggiungibile | sì |
| In attesa / in lavorazione, film | tasto senza effetto | **Richiesto** / **In arrivo**, tenue | sì |
| In attesa / in lavorazione, serie | tasto senza effetto | stessi testi, **apre il pannello** (deciso nel mandato) | sì |
| Disponibile | Vai a | **Vai alla scheda** | sì |
| Disponibile in parte | Vai a + Richiedi | **Vai alla scheda** + tasto Richiedi | sì |
| Eliminato | tasto disattivato | **Non più disponibile**, tenue | sì |
| Escluso | «Blocklisted», toglie con permesso | **Escluso**, o **Togli dagli esclusi** con permesso | sì |
| Annulla richiesta | subito | **con conferma** | sì |
| Escludi | subito | **con conferma** | sì |
| Trailer | tasto | tasto squadrato, finestra se più d'uno | solo presenza e assenza |
| Trama completa | OK sulla trama | ↑ dai comandi, OK | no |
| Persone, simili, consigliati, apertura | righe | righe, stesso ordine, solo se hanno contenuto | sì |
| Indicatori di stato sulle schede | sì | sì | solo nelle schermate |
| Ritorno alla stessa scheda | sì | sì | sì |
| Pagina persona: ordine, apertura, posizione | sì | griglia di `LibraryGrid`, 6 colonne | sì |
| 4K, profilo, cartella, spazio libero | finestra | pannello | sì |
| Stagioni, tutte le stagioni, già disponibili | finestra | pannello, con stato e numero di episodi | sì |
| Invio fallito | messaggio, stato di prima | invariato (lo gestisce il ViewModel) | solo il ritorno allo stato di prima |

## Scelte

- **Niente da scegliere, una sola qualità**: senza profili né cartelle la richiesta parte subito al primo OK, senza pannello, come fa oggi la finestra. **Da confermare**: se si preferisce vedere comunque il pannello con «Invia richiesta», è una riga.
- **Richiedi sui disponibili in parte** non controlla il permesso, come oggi.
- **Data**: mostrata come arriva da Seerr (`2024-03-01`), come oggi.
- **Uscita dal pannello**: Indietro e ← chiudono un livello; una pressione tenuta ne chiude uno solo; il focus torna sul tasto che l'ha aperto, o sul principale se quel tasto non c'è più.
- **Righe in ritardo**: se una riga arriva sopra le altre mentre il focus è sui comandi, resta in ordine e non finisce fuori vista; se il focus è su una riga, non si sposta.
- **Seerr lento**: dopo 8 secondi compare un messaggio; la pagina tiene il focus e Indietro funziona.
- **Immagini**: i manifesti TMDB sono chiesti nella misura più vicina alla scheda (mai l'originale).
- **Margini**: la scheda usa `LocalStartMargin` come la scheda film. Il contenitore del menu non conta Scopri tra le pagine di dettaglio, quindi le pagine nuove si riprendono i margini che lascia (`Modifier.wholeScreen`, che legge `pagePadding`).

## File

Nuovi, in `ui/redesign/discover/`: `DiscoverRoutes` (pagina nuova o di prima), `DiscoverScreens` (dati dai ViewModel esistenti), `DiscoverContent` (scheda), `DiscoverCards`, `DiscoverPanels`, `DiscoverPersonScreen`, `DiscoverStatus` (tabella del tasto principale). Test in `app/src/testDebug/.../ui/redesign/discover/`. Icone `personal/res/drawable/personal_ic_{request,pending,open,excluded,cancel_request}.xml`; testi `personal_discover_*` in italiano e inglese.

Modificati:
- `ui/nav/DestinationContent.kt`: solo le righe di `Destination.DiscoveredItem`.
- `ui/redesign/NewInterface.kt`: solo `hasOwnBackdrop` per film e serie di Scopri.

Nessun file dei ViewModel o di `ui/detail/discover/` è stato modificato.

## Cosa servirebbe da altri

- **Agente A**, `ui/redesign/menu/MainMenuScaffold.kt`: aggiungere film e serie di Scopri (`Destination.DiscoveredItem`) a `isDetailsPage`. Quando c'è, `wholeScreen` non fa più nulla e si può togliere.

## Difetti visti nel codice di Wholphin, non corretti

- `toggleBlocklist` (`DiscoverUtils.kt`) usa il tipo «serie» anche per i film, sia per escludere sia per togliere dagli esclusi. Riguarda anche la schermata di prima; non è stato toccato perché cambierebbe una funzione. Da decidere.
- `DiscoverPersonViewModel` non ha uno stato di errore: se la lettura fallisce la pagina resta in attesa (con il messaggio di lentezza; Indietro funziona).

## Non verificato

- **Nessuna prova su Fire TV** e nessuna misura di fluidità.
- **Nessun server Seerr**: solo dati di prova. Invio, annullamento ed esclusione sono verificati fino alla chiamata al ViewModel.
- Con «Nuova interfaccia» spenta: verificati il fondale (`hasOwnBackdrop`) e, leggendo il codice, la scelta in `DiscoverRoutes`; le pagine di prima non sono state aperte in un test perché creano i ViewModel con Hilt.
- Menu aperto con ← dal bordo di queste pagine, dentro il contenitore vero: non provato.
- La scheda film già esistente potrebbe avere lo stesso caso delle righe in ritardo: non provato, non è un file di questa fase.

## Schermate e video

In [`fase6/`](fase6/), 1920 × 1080, con immagini sfumate al posto di quelle vere: `01_film`, `02_film_simili`, `03_richiedi_film`, `04_profilo`, `05_serie_parziale`, `06_richiedi_serie`, `07_annulla_richiesta`, `08_persona`, e `scopri.mp4` (scheda, righe, pannello). Sono prodotte dai test, non da un televisore: il pannello è disegnato nell'angolo in alto a destra.

## Controlli

Sul ramo con il lavoro di A e B fino a `a6b8061a`, una sola suite completa:

| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | 914 test, 0 falliti, 11 saltati (di questa fase: 41 eseguiti; la classe delle schermate è saltata senza cartella di destinazione) |
| `assembleDefaultDebug`, `assembleDefaultRelease` | riuscite; release non firmata, APK eliminati |
| `lintDefaultRelease` | 252 errori (quelli di Wholphin), 114 avvisi; nessuno nei file di questa fase |
| `ktlint` 1.8.0 sui file di questa fase | 0 |

I test nuovi all'inizio facevano finire la memoria alla suite completa (schermate create anche quando la classe era saltata): corretto, la suite passa con le impostazioni di sempre.

## Prova sulla Fire TV (quando si farà)

1. Nuova interfaccia accesa, Scopri, un film non richiesto: Richiedi, cambiare profilo, inviare.
2. Una serie con stagioni già presenti: Richiedi, scorrere fino in fondo, ← per uscire tenendolo premuto.
3. Un titolo richiesto: Annulla richiesta, «Mantieni», poi annullare.
4. ← dal tasto principale: si apre il menu; Indietro lo chiude.
