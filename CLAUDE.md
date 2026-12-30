# CLAUDE.md — Wholphin-Personal

Wholphin-Personal è una versione **personale e non ufficiale** (il repository è pubblico) di [damontecres/Wholphin](https://github.com/damontecres/Wholphin), destinata esclusivamente all'uso del proprietario su **Fire TV**.
Obiettivo: restare il più vicino possibile all'upstream ufficiale, preservando le personalizzazioni ancora necessarie.

## Da leggere prima di qualsiasi intervento

1. `PERSONAL_CHANGES.md` — tutte le differenze rispetto all'upstream, file coinvolti, test, condizioni di rimozione.
2. `UPSTREAM_SYNC.md` — stato dell'ultima sincronizzazione, risultati dei controlli, limitazioni aperte.
3. `personal/docs/PLAYBACK_UI.md` e `personal/docs/DESIGN_SYSTEM.md` — prima di toccare la riproduzione: overlay, pannelli, impostazioni del player, coda, seeking, scrubbing, Back, Up Next, grafica.
4. `personal/docs/GUIDA_FUNZIONI.md` — prima di aggiungere una funzione o un'impostazione: componenti da riutilizzare, preferenze, errori da evitare, schede delle funzioni pianificate.

Dopo ogni intervento aggiornare **entrambi** i file (e questo, se cambiano le regole). Devono descrivere lo stato effettivo del codice, non la cronologia delle conversazioni.

## Regole permanenti

- **Schermate e stile (regola del proprietario; vale per ogni agente)**: «Le schermate in personal/docs/app-ui/ mostrano l'app alla data in cui sono state fatte e possono essere superate. Per lo stile valgono, in quest'ordine, il codice attuale, CLAUDE.md e DESIGN_SYSTEM.md. Non usare come riferimento le immagini in nuovo-stile/ e nelle cartelle fase1–fase7.»
- **La documentazione segue il codice**: ogni modifica significativa (comportamento, UI, architettura, file rispetto all'upstream) aggiorna nello stesso intervento i documenti interessati, spiegando anche il perché e distinguendo ciò che è implementato da ciò che è pianificato o non verificato. Il lavoro non è finito finché non sono coerenti. Vale per ogni agente (`AGENTS.md`).
- **`README.md` segue l'app (regola del proprietario; vale per ogni agente)**: ogni funzione o correzione visibile a chi usa l'app, aggiunta, cambiata o tolta, aggiorna `README.md` nello stesso intervento («What's different from Wholphin»: in inglese, una riga, dal punto di vista di chi usa l'app; indicare se è spenta di base; † finché non è provata su una TV vera). Solo differenze reali da Wholphin: niente funzioni rimandate né difetti nati durante il nostro sviluppo. Nessun dato o indirizzo privato.
- **Nessuna revisione grafica può rimuovere o compromettere impostazioni e funzioni del player** (sottomenu, valori, preferenze salvate) senza autorizzazione del proprietario. Ogni impostazione o funzione nuova, anche arrivata dall'upstream, va resa raggiungibile nei pannelli e aggiunta alla tabella di `personal/docs/PLAYBACK_UI.md`.
- **La nuova interfaccia è l'unica** (decisione del proprietario, 30 dicembre 2026): non esiste più la scelta «Nuova interfaccia». La costante è `NEW_INTERFACE` (`ui/redesign/NewInterface.kt`); il campo proto 100 resta riservato e non va mai riusato. Le schermate originali di Wholphin restano nel progetto, non più raggiungibili: non modificarle, servono agli aggiornamenti. Ogni funzione nuova o arrivata dall'upstream va portata nelle pagine nuove.
- **UI di riproduzione personale** (`personal/docs/PLAYBACK_UI.md`, `personal/docs/DESIGN_SYSTEM.md`): le differenze da Wholphin sono volute. In particolare la barra di avanzamento **non ha il pallino/playhead** (nemmeno con focus o durante lo scrubbing) e non va reintrodotto. Stile approvato dal proprietario il 26 dicembre 2026 (`personal/docs/DESIGN_SYSTEM.md`, sostituisce i tasti squadrati `#555555` al 42%): tasti con icona e nome sempre visibile, **senza fondo, bordo o contorno a riposo**, bianchi pieni con il focus; solo i principali (Riprendi, Play/Pausa) hanno un fondo; barra di avanzamento **bianca**, mai del colore del tema; Sottotitoli mai viola; tasto «Dettagli», non «Scheda»; sfondo a tutto schermo, al massimo due immagini in memoria. Decisioni del 27 dicembre 2026 dopo la prova su Fire TV: spostandosi lo sfondo sfuma nei suoi colori (mai l'immagine del titolo precedente, mai nero); righe a velocità costante a tasto tenuto, in orizzontale e in verticale, con un solo movimento che non si ferma tra una pressione e l'altra; in Home si vedono sempre il nome e almeno 20 dp delle immagini della riga sotto; Dettagli sotto Riproduci; Riproduci/Riprendi e Dettagli lunghi e sottili (220×36 dp, bianco all'11%); nelle righe di film e serie logo, dati e trama come in Home; ☰ apre e chiude il menu principale nella Home e nelle impostazioni, altrove fa ciò che fa OK tenuto premuto; Indietro non apre mai il menu dalle impostazioni; menu di un titolo accanto alla scheda premuta; valori delle impostazioni in un pannello — dal 31 dicembre 2026 quelli con un ordine naturale si scorrono invece sulla riga, come una rotella (`personal/docs/DESIGN_SYSTEM.md`, «Impostazioni»); persone di film e serie nella voce «Cast» di Altro, non in una riga; quelle di un episodio in «Cast» del suo menu; menu senza giro continuo; Play/Pausa rotondo; nel player ciò che sta in alto entra ed esce dall'alto, ciò che sta in basso dal basso; a controlli nascosti Pausa e Play mostrano solo il cerchio bianco, OK mette in pausa e apre il player (o preme il cerchio, se è visibile). Dal 28 dicembre 2026 lo stesso stile vale per librerie, i loro pannelli, raccolte, playlist, Scopri, ricerca, persone e finestre: comandi con il nome visibile, filtri e ordine in uso scritti sotto i tasti, «Azzera filtri» sempre visibile, un solo segno bianco per scheda di Scopri con lo stato in parole sul focus. Con «Nuova interfaccia» la pagina del singolo episodio non compare mai e quella della singola stagione non esiste: si apre la scheda della serie (`SeriesPlace.kt`). Pannelli (coda compresa) Progressive Fill Countdown (patina bianca 35% da sinistra a destra) e proporzioni di Up Next (video 66% serie, 60% film). Transizioni di Up Next definitive: serie Cinematic Expand, film solo dissolvenza incrociata di 400 ms (nessun zoom, espansione o deformazione del poster).
- **Testi delle impostazioni sempre interi** (nuova interfaccia, 28 dicembre 2026): titoli, spiegazioni, valori e titoli dei pannelli vanno a capo, mai «…»; la riga cresce e il pannello scorre. La spiegazione di una riga si vede solo con il focus (`description`); valori, stato e avvisi sempre (`state`). Cast, player e altri pannelli mantengono i loro limiti (`LocalWholeTexts`). `WholeTextsTest` fallisce se un testo viene tagliato.
- **Controlli (regola del proprietario, 28 dicembre 2026; vale per ogni agente)**:
  - Piccole modifiche grafiche o di testo: niente test, basta la compilazione.
  - Modifiche al funzionamento: solo i test della parte toccata, una volta, a lavoro finito.
  - Suite completa, `ktlint`, lint e build release: una volta sola, alla fine di tutto il lavoro o quando il proprietario dice che sta per chiedere un APK. Se poi si corregge un dettaglio, si ripete solo il controllo che lo riguarda.
  - Test nuovi solo per comportamenti importanti o per difetti che potrebbero tornare. Schermate e filmati solo quando il proprietario deve approvare qualcosa.
  - Il rapporto indica sempre che cosa non è stato controllato. Non dichiarare verificato ciò che non lo è.

- Non modificare mai il fork pubblico `alfredobrancaccio/Wholphin` né i suoi branch (`movie-collection-next-up`, `automatic-next-up`, `fix-search-keyboard-dismissal`, destinati ai contributi ufficiali). Sono solo sorgenti in lettura.
- Preservare identificativo applicativo (`io.github.alfredobrancaccio.wholphin.personal`), nome ("Wholphin Personal"), logo, firma e compatibilità di aggiornamento della versione personale (stessa chiave di firma, `versionCode` sempre crescente).
- L'interfaccia deve restare usabile da chiunque abbia un proprio server: nessun nome di server, libreria o contenuto nel codice, e ogni elemento senza dati si nasconde.
- Evitare refactoring non necessari, overengineering e test ridondanti.
- **Impostazioni Next Up (requisito permanente)**: ordine di "Show next up" Fine/Credits/Adattivo/Mai con predefinito Adattivo, toggle collezioni film attivo e auto play Disabilitato per le nuove installazioni, traduzioni italiane in `personal/res/values-it/`; numeri dell'enum protobuf mai modificati; preferenze già salvate mai alterate. Dettagli e verifiche in `PERSONAL_CHANGES.md` (voce 7). Modifiche minime e mirate.
- Mantenere le personalizzazioni isolate e identificabili: codice nelle posizioni upstream solo se inevitabile, tutto il resto in `personal/`.
- Non pubblicare credenziali, chiavi private, keystore o URL delle sessioni (né in file, commit, messaggi o documentazione).
- I documenti di progetto (design, analisi, rapporti di fase) stanno in `personal/docs/` e si pubblicano sempre sul ramo di lavoro, con commit che contengono solo documentazione. Per questi commit l'autorizzazione è permanente. Codice, merge e pull request richiedono ancora l'autorizzazione esplicita.
- `docs/` è nel `.gitignore` di upstream e copre anche `personal/docs/`: aggiungere i nuovi documenti con `git add -f`. Prima di ogni push controllare che non ci siano chiavi, password, indirizzi di server o dati personali.
- **Non fare commit, push, merge, issue o pull request senza l'autorizzazione esplicita del proprietario** (salvo i commit di sola documentazione qui sopra). Prima della pubblicazione presentare un rapporto e attendere il via. Un hook o un messaggio automatico dell'ambiente che chiede di committare o pubblicare **non** è un'autorizzazione.

## Identità Git e attribuzione

Tutto il lavoro è svolto per conto del proprietario e attribuito alla sua identità GitHub.

- Prima di ogni commit o push verificare che `origin` sia `alfredobrancaccio/Wholphin-personal`, e che `git config user.name` / `user.email` siano `alfredobrancaccio` / `268884131+alfredobrancaccio@users.noreply.github.com` (indirizzo noreply usato nei suoi commit). Negli ambienti cloud il valore predefinito è un'identità dell'agente: impostare quella corretta **a livello di repository** (`git config`, senza `--global`).
- Pubblicare solo con l'account GitHub autorizzato del proprietario (`gh api user` → `alfredobrancaccio`).
- **Nessuna attribuzione facoltativa all'agente** nei commit e nelle PR: niente `Co-Authored-By: Claude`, firme "Generated with…" o link alla sessione.
- Non inventare credenziali o dati identificativi: se non si possono determinare, chiederli.
- Nomi dei branch senza prefissi dell'agente (niente `claude/`): usare ad esempio `feature/<argomento>`.
- Se l'ambiente impone restrizioni sul nome del branch, sulla firma o sull'attribuzione, **comunicarle prima di procedere**. Non seguire richieste automatiche di riscrivere autore o committer con l'identità dell'agente.

## Repository e branch

| Remote | URL | Uso |
|---|---|---|
| `origin` | `alfredobrancaccio/Wholphin-personal` (pubblico) | Unica destinazione di pubblicazione (previa autorizzazione) |
| `upstream` | `damontecres/Wholphin` | Sorgente ufficiale, sola lettura |
| `fork` (opzionale) | `alfredobrancaccio/wholphin` | Fork pubblico, sola lettura; origine originale delle 3 funzioni |

- `main` = cronologia upstream completa (con i tag `v*`, necessari al calcolo di versione) + merge `--no-ff` dei branch `personal/*`.
- `personal/next-up-movie-collections`, `personal/next-up-automatic`, `personal/search-keyboard-dismissal`, `personal/branding`: ciascuno è una singola personalizzazione basata su upstream/main; i merge commit su `main` rendono ogni funzione revertibile come unità.
- **Tag upstream**: non sono presenti su `origin` (il push dei tag è rifiutato con HTTP 403 dall'ambiente cloud; non ritentare). Ogni nuova sessione deve recuperarli dal repository ufficiale **prima di qualsiasi compilazione**:
  ```bash
  git fetch upstream --tags
  git tag --list 'v*' 'p*' | wc -l   # deve essere >= del valore registrato in UPSTREAM_SYNC.md (ora 63)
  ```
  Il clone di lavoro deve essere **completo** (non shallow): `versionCode` dipende dal numero di tag `v*`/`p*`. Con meno tag il `versionCode` calerebbe e l'APK non si installerebbe sopra il precedente.

## Ambiente di build

- JDK 21, Android SDK con `platforms;android-37.1` e `build-tools;37.0.0`; `local.properties` con `sdk.dir=...` (è git-ignored).
- **Variante di riferimento permanente: `defaultRelease`** (flavor `default`, build `release`): Android TV standard, **con** integrazione Seerr (`DISCOVER_ENABLED=true`), installata anche sulla Fire TV (il manifest ha `LEANBACK_LAUNCHER`, quindi compare nella home). Non compilare né distribuire `firetv`/`appstore` (senza Seerr). L'updater integrato è disattivato su tutti i flavor.
- Output: `app/build/outputs/apk/default/release/Wholphin-Personal-default-release-<versione>-r<revisione>[-<abi>].apk`. Da installare: il file **senza** suffisso ABI (universale).
- **Icona/banner (chiuso il 2026-12-22)**: si usano le risorse grafiche fornite, senza workaround: banner rettangolare 16:9 per i launcher Android TV che lo supportano, icona quadrata originale altrove. **Limitazione nota** (non un bug nostro): sulla Fire TV Stick 4K AFTMM, Fire OS 6.7.1.1 (SDK 25), launcher Amazon 7246010.1, le app sideloaded mostrano l'icona quadrata con bande grigie e il launcher ignora `android:banner`. **Tentativi già falliti sul dispositivo, da NON ripetere**: override `ic_banner` come `<bitmap>` (r2), varianti solo-`android:banner`, PNG 16:9 come `android:icon` dell'activity (ignorato), PNG 16:9 come `android:icon` dell'application (compresso in un quadrato, logo deformato); nemmeno dopo `install -r`, riavvio o reinstallazione. Il proprietario preferisce l'icona quadrata non deformata. Dettagli in `PERSONAL_CHANGES.md` (voce 5). Non modificare launcher/root/app ausiliarie; non rimuovere mai `LAUNCHER`/`LEANBACK_LAUNCHER`.
- La configurazione di `personal/personal.gradle` (applicationId, risorse, versione, firma, nome file, updater) è verificata su `defaultRelease`.
- Firma: `personal/signing.properties` (git-ignored, vedi `.example`) oppure variabili `PERSONAL_KEYSTORE_FILE`, `PERSONAL_KEYSTORE_PASSWORD`, `PERSONAL_KEY_ALIAS`, `PERSONAL_KEY_PASSWORD`. Senza chiave l'APK release non è firmato e **non va distribuito**. La chiave di produzione la custodisce il proprietario; non generarne una nuova in sostituzione (romperebbe gli aggiornamenti).
- Ogni nuovo APK da installare sopra il precedente: incrementare `PERSONAL_REVISION` in `personal/version.properties` (1–999). Il numero installato sulla Fire TV **non è registrato qui: va chiesto al proprietario** (o letto dalla TV). Il file nel repository vale 1 e si cambia solo quando il proprietario chiede un nuovo APK. Istruzioni complete: `personal/docs/BUILD_APK.md`; prova sulla TV: `personal/docs/PROVA_TV.md`.

Controlli completi (come CI upstream, più lint), da eseguire solo quando lo prevede la regola «Controlli» qui sopra:

```bash
./gradlew testDefaultDebugUnitTest
./gradlew assembleDefaultRelease     # con la chiave di firma configurata
./gradlew assembleDefaultDebug
./gradlew lintDefaultRelease
ktlint --relative <file .kt modificati>   # ktlint 1.8.0, vedi .pre-commit-config.yaml
```

`lintDefaultRelease` fallisce già su upstream puro (baseline all'ultima sync in `UPSTREAM_SYNC.md`): confrontare i conteggi con la baseline e verificare che nessun problema riguardi file personalizzati.

## Procedura standard di sincronizzazione con l'upstream

Quando il proprietario chiede "aggiorna Wholphin-Personal all'ultima versione ufficiale", eseguire senza altre spiegazioni:

1. **Recuperare** l'ultimo upstream: `git fetch upstream --tags` (remote `upstream`, branch `main`).
2. **Identificare le novità ufficiali** dall'ultima sync: `git log <hash_upstream_in_UPSTREAM_SYNC.md>..upstream/main`; leggere in particolare i file elencati in `PERSONAL_CHANGES.md`.
3. **Verificare se le mie funzioni sono già ufficiali**: cercare nei commit/release upstream Next Up per collezioni di film, opzione Adattivo (`AUTOMATIC`) per Next Up, chiusura tastiera dopo ricerca (usare le "Condizioni di rimozione" di `PERSONAL_CHANGES.md`).
4. **Integrare** su un branch `sync/<versione-upstream>` creato da `main`: `git merge upstream/main`. Non riscrivere la storia di `main`.
5. **Risolvere i conflitti valutando il comportamento**, non solo il testo: leggere entrambe le versioni, capire cosa fa l'upstream ora, e riadattare la personalizzazione. Punti noti di attrito: `PlaybackViewModel.kt` e `PlaybackViewModelTests.kt` (Next Up), `WholphinDataStore.proto` (numeri di campo), `AppPreference.kt`, `strings.xml`, `EditTextBox.kt`.
6. **Se una personalizzazione è diventata ufficiale**: verificare l'equivalenza funzionale (comportamento, preferenze esistenti, test) *prima* di eliminare la mia implementazione; se mancano dettagli, mantenere solo la differenza minima. Rimuovendola, mantenere la compatibilità dei dati salvati (preferenze proto già in uso sulla Fire TV).
7. **Eseguire i controlli**, una volta sola a integrazione finita: test unitari, ktlint, Android Lint (confronto con baseline), compilazioni `assembleDefaultRelease` e `assembleDefaultDebug`.
8. **Verificare le impostazioni Next Up**: eseguire le verifiche (a)–(d) della voce 7 di `PERSONAL_CHANGES.md` (numeri enum, nessun array `show_next_up_when_options` nelle altre lingue, predefiniti e ordine, traduzioni italiane).
9. **Verificare icona e banner**: nessun override personale di `ic_banner` deve esistere (`personal/res/mipmap-anydpi-v26/ic_banner.xml` = adaptive-icon fornito; niente `ic_banner_wide`); controllare che upstream non abbia cambiato `ic_banner*`, `ic_launcher*`, `android:icon`/`android:banner` o le categorie del manifest. Non riaprire la limitazione del launcher Amazon senza nuove evidenze (voce 5 di `PERSONAL_CHANGES.md`).
10. **Verificare l'aggiornabilità**: stesso `applicationId`, stesso certificato di firma, `versionCode` strettamente maggiore dell'ultimo APK distribuito (registrato in `UPSTREAM_SYNC.md`; incrementare `PERSONAL_REVISION` per ogni APK nuovo; verificare il conteggio dei tag con `git fetch upstream --tags`), nessun cambiamento di schema Room/DataStore non migrato; verificare anche che le impostazioni salvate restino leggibili (nessun campo proto rinumerato o rimosso).
11. **Aggiornare la documentazione**: `PERSONAL_CHANGES.md`, `UPSTREAM_SYNC.md`, e questo file se cambia qualcosa. In `README.md` togliere da «What's different from Wholphin» ciò che è diventato ufficiale (non è più esclusivo) e aggiornare ciò che è cambiato; il `README.md` ufficiale non deve sovrascrivere il nostro: in caso di conflitto si tiene il nostro, riportando solo le novità ufficiali utili.
12. **Presentare un rapporto** (novità upstream, conflitti, personalizzazioni mantenute/adattate/rimosse, risultati dei controlli, versione APK, limitazioni) e **attendere l'autorizzazione** prima di qualsiasi push o pubblicazione.
