# Fase 6: ricerca e pagina di una persona

Solo con **Avanzate, Interfaccia, Nuova interfaccia** (spenta di default). Spenta, `PersonRoute` e `SearchRoute` mostrano `PersonPage` e `SearchPage` di prima. Stessi ViewModel, dati e impostazioni salvate.

## Inventario: pagina persona

| Funzione | Prima | Dopo |
|---|---|---|
| Foto, o niente | in alto | 2:3 a sinistra, iniziali se manca |
| Nome, nascita con età, luogo, morte | testo | gli stessi; le righe senza dato mancano |
| Biografia, OK apre la finestra completa | scheda | 3 righe, ↑ dal comando; stessa finestra |
| Preferito | pulsante | tasto squadrato |
| Film, Serie, Episodi | tre righe | Film e Serie TV; gli episodi entrano nella loro serie |
| Scopri e «Vedi altro» (Seerr) | riga | invariati nell'ordine e nei limiti |
| Numero nei titoli | sì | sì; in Serie TV conta le serie |
| OK su un titolo, Play | apre o riproduce | invariati |
| OK tenuto sulle righe | nessun menu | nessun menu (come prima) |
| Attesa ed errore | pagina intera | la pagina compare con il nome; messaggi nelle righe |

Con il focus su una riga foto e comando lasciano il posto al racconto della scheda.

## Inventario: ricerca

| Funzione | Prima | Dopo |
|---|---|---|
| Campo: OK apre la tastiera, ricerca 750 ms dopo l'ultima lettera o subito alla conferma | sì | sì |
| Tastiera chiusa dopo la ricerca (personalizzazione) | sì | sì |
| Ricerca vocale, se attivata | pulsante | tasto squadrato, stessa finestra |
| Risultati combinati, pulsante voce, tipi da cercare, Scopri incluso | due finestre | un solo pannello Opzioni, effetto immediato, stessi valori salvati |
| Righe per tipo, ordine di oggi, vuote nascoste | sì | sì |
| Combinati: griglia, schede Libreria e Scopri | sì | `LibraryGrid`, linguette comuni, si aprono con OK |
| OK, OK tenuto (menu), Play, finestra del programma TV | sì | invariati |
| Ricerca in corso, errore, nessun risultato | messaggi | sempre un messaggio, il focus non si perde |
| Testo vuoto | pagina vuota | pagina vuota |
| Riga Episodi | c'è | non c'è: le serie prendono il loro posto |
| `SearchForDialog` | c'è | invariata |

## Mai episodi sfusi

Regola in `ui/redesign/search/EpisodeGrouping.kt`. Una serie trovata per nome viene prima e si comporta normalmente; una trovata da un episodio mostra «S5 E14 · titolo» (anche con i titoli nascosti) e OK la apre su quell'episodio (il primo, cioè il più rilevante). Se Serie TV è escluso ma Episodi no, la riga contiene solo queste. Nella pagina persona il sottotitolo è «1 episodio» o «N episodi» e OK apre sul più recente. Le serie si chiedono in una richiesta sola; un episodio senza serie resta.

Non ho riusato `services/personal/SeriesGrouping.kt` (Home): lavora su righe con un limite e scarta gli episodi, che qui servono per il sottotitolo e per aprire la serie nel punto giusto.

## Modifiche a file upstream

- `ui/search/SearchViewModel.kt`: **due difetti corretti, validi anche per la schermata vecchia**. Una ricerca nuova annulla la precedente (una risposta lenta poteva sostituire quella nuova); un errore di Seerr diventa un messaggio (restava «ricerca in corso»). Test in `SearchViewModelRaceTest`.
- `ui/components/VoiceSearchButton.kt`: `VoiceSearchOverlay` da private a internal.
- `ui/nav/DestinationContent.kt`: le righe di Search e PERSON.

## Cosa serve dai componenti comuni

- `pagePadding`: ricerca e persona sono pagine con righe a tutta larghezza; oggi prendono 48 dp a sinistra più 4 miei (52), e le righe finiscono al margine destro della pagina invece che al bordo.
- Un componente comune per la riga Scopri con «Vedi altro» e per il tasto voce squadrato (ora ne ho di miei).

## Schermate e video

In `fase6-ricerca/`: otto schermate 1920×1080 e `navigazione.mp4`, con dati di esempio e sfumature al posto delle immagini (`SearchPagesShotsTest`, `SEARCH_SHOTS=<cartella>`). Il video è fatto di un fotogramma per tasto: non mostra animazioni o fluidità.

## Non verificato

- Fire TV o altro dispositivo, server e Seerr veri, tastiera di sistema, riconoscimento vocale.
- Prestazioni: non misurati i ricomponimenti su 20 spostamenti né il caso di 30 righe da 100 elementi. Le righe sono pigre, ma non è una misura.
- L'interruttore tra schermata vecchia e nuova non ha un test proprio: è una condizione in `SearchRoute` e `PersonRoute`.
- Nel campo di testo le frecce sono gestite esplicitamente quando la tastiera è chiusa: va provato col telecomando.
- Il disegno citato nell'incarico non mi è arrivato: la disposizione segue il testo del mandato.
