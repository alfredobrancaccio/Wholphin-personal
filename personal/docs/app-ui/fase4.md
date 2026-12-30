> **Grafica superata: non usare come riferimento.**

# Fase 4: Home e menu

Tutto è attivo solo con «Nuova interfaccia». Spento, la Home e la colonna di icone sono quelle di Wholphin (`HomePage.kt` e `NavDrawer.kt` non sono stati modificati).

## Home: prima e dopo

| Funzione | Prima | Ora |
|---|---|---|
| Righe, ordine, contenuti, misure, immagini, titoli | Impostazioni della Home | Invariati |
| Testata della scheda con il focus | Logo o titolo, episodio, dati, trama | Lo stesso, sempre alla stessa altezza; trama fino a 3 righe; generi, studi, canali e «Vedi altro» solo il nome |
| Fondale | Secondo lo stile scelto | A tutto schermo, stessi tre stili, dopo il focus fermo |
| OK | Apre; riproduce in Continua a guardare e Prossimi se «clic per riprodurre» | Invariato |
| Play | Riproduce | Invariato |
| OK tenuto | Menu Altro, con le rimozioni da Continua a guardare e Prossimi | Stesse voci, nel pannello della nuova interfaccia |
| Vedi altro | In fondo alla riga | Invariato |
| Righe in caricamento o in errore | Visibili e raggiungibili | Invariate, con un segnaposto della misura delle schede |
| Righe vuote | Nascoste | Invariate |
| Indicatori (visto, avanzamento, non visti, preferito, versioni, numero episodio) | Secondo le impostazioni | Invariati; sugli episodi il visto sta accanto al numero |
| Ritorno e aggiornamento | La Home si aggiorna | Senza svuotarsi: il focus resta sulla stessa scheda, o sulla più vicina |
| Orologio e indicatore di aggiornamento | In alto a destra | Orologio invariato, indicatore piccolo accanto |
| Nome della sezione | Assente | In alto a sinistra: OK apre il menu |
| Comandi nella testata | Assenti | Assenti |

## Menu: prima e dopo

| Funzione | Prima | Ora |
|---|---|---|
| Voci (profilo, In riproduzione, Cerca, Home, librerie, Altro, Impostazioni) | Colonna sempre visibile | Stesse voci, stesso ordine e stesse condizioni, in un pannello sopra la pagina |
| Apertura | ← sulla colonna | ← dal bordo (non tenendolo premuto), Back in Home, nome della sezione |
| Chiusura | → | → o Back; il focus torna dov'era |
| Uscita dall'app | Back in Home | Secondo Back in Home |
| Larghezza delle pagine | Meno la colonna | Tutto lo schermo, margini di 48 dp |

## Mai episodi o stagioni sfusi

Decisione del proprietario, diversa da Wholphin: nelle righe di aggiunti e usciti di recente, suggerimenti, filtri, contenitori ed endpoint personalizzati compare la serie, una volta per riga. Continua a guardare e Prossimi episodi mostrano l'episodio più recente di ogni serie. Dettagli in `PERSONAL_CHANGES.md`, voce 9.

## Da sapere

- **Componente riusabile**: `StoryRows` (`ui/redesign/home/`) ha gli ingressi di `HomePageContent`. Il collegamento alle pagine di librerie, raccolte e Discover non è stato fatto.
- **Fondale**: la richiesta parte dopo 180 ms di focus fermo; l'immagine compare dopo circa 1 secondo, perché il servizio comune aspetta 500 ms (anche nella Home di oggi) e la dissolvenza della nuova interfaccia 250 ms.
- **Righe raggruppate**: «al massimo 3 richieste» è inteso come 3 in tutto per riga; se la richiesta delle serie fallisce la riga è in errore; il conteggio di «Vedi altro» cresce scorrendo.
- **Due raggruppamenti**: la ricerca e le pagine delle persone ne hanno uno proprio (`ui/redesign/search/EpisodeGrouping.kt`); unirli è possibile, non è stato fatto.
- **Editor della Home**: con «Nuova interfaccia» anche la sua anteprima mostra le righe raggruppate.

## Controlli

- Suite completa, build debug, build release e lint: eseguiti dall'agente C sul ramo con tutto il codice di Home e menu (`ac1606bf`): 964 test, 0 falliti.
- `assembleDefaultRelease` con il profilo di avvio per la Home: riuscita (APK poi eliminati).
- ktlint sui file della fase: 0.
- La mia esecuzione della suite completa non è stata portata a termine: la prima si è bloccata per memoria esaurita nei test di Discover (poi corretti), la seconda è stata interrotta.

## Difetto aperto

In Home, ← dalla prima scheda di una riga apre il menu, ma sposta anche il focus sul nome «Home»: alla chiusura il focus resta lì invece di tornare alla scheda (↓ riporta alla scheda). Il mandato chiede che torni dov'era. Riprodotto nei test, non corretto. I test del menu non lo vedono perché nel loro contenuto di prova il nome non sporge a sinistra delle schede.

## Schermate (`fase4/`)

1. Home a riposo. 2. Seconda riga, episodio con logo. 3. Episodio senza logo. 4. Panoramiche con titoli, racconto ridotto. 5. Riga in errore. 6. Menu aperto. 7. «Altro» espanso. 8. Pagina non ridisegnata con i nuovi margini.

Il filmato breve chiesto dal mandato non è stato prodotto.

**Non verificato su TV né con un server reale.** Le immagini sono prodotte dai test con contenuti di prova.

## Da provare sulla TV (circa 10 minuti)

1. Home: scorri una riga e cambia riga, anche tenendo premuto; il racconto e il fondale seguono senza scatti.
2. Continua a guardare: riproduci per un minuto e torna; la Home non si svuota e il focus resta al suo posto.
3. OK tenuto su una scheda: segna come visto; il focus non si perde.
4. Menu: aprilo con ←, dal nome «Home» e con Back; chiudilo con → e controlla di tornare dov'eri (con ← dalla prima scheda è atteso il difetto descritto sopra). Un secondo Back in Home esce.
5. Menu da una scheda film e da una pagina non ridisegnata (es. la libreria musicale): niente finisce sotto il bordo.
6. Aggiunti di recente per le serie: compaiono le serie, non gli episodi.
7. Serie: cambio stagione fluido, persone della stagione stabili, tasti tenuti premuti nelle righe, tasto Riprendi all'apertura.
8. Serie: segna una stagione tra i preferiti; il cuore compare subito e il focus non si muove.
