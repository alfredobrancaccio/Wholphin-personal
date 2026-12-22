# CLAUDE.md — Wholphin-Personal

Wholphin-Personal è una versione **privata e personalizzata** di [damontecres/Wholphin](https://github.com/damontecres/Wholphin), destinata esclusivamente all'uso del proprietario su **Fire TV**.
Obiettivo: restare il più vicino possibile all'upstream ufficiale, preservando le personalizzazioni ancora necessarie.

## Da leggere prima di qualsiasi intervento

1. `PERSONAL_CHANGES.md` — tutte le differenze rispetto all'upstream, file coinvolti, test, condizioni di rimozione.
2. `UPSTREAM_SYNC.md` — stato dell'ultima sincronizzazione, risultati dei controlli, limitazioni aperte.

Dopo ogni intervento aggiornare **entrambi** i file (e questo, se cambiano le regole). Devono descrivere lo stato effettivo del codice, non la cronologia delle conversazioni.

## Regole permanenti

- Non modificare mai il fork pubblico `alfredobrancaccio/Wholphin` né i suoi branch (`movie-collection-next-up`, `automatic-next-up`, `fix-search-keyboard-dismissal`, destinati ai contributi ufficiali). Sono solo sorgenti in lettura.
- Preservare identificativo applicativo (`io.github.alfredobrancaccio.wholphin.personal`), nome ("Wholphin Personal"), logo, firma e compatibilità di aggiornamento della versione personale (stessa chiave di firma, `versionCode` sempre crescente).
- Evitare refactoring non necessari, overengineering e test ridondanti.
- **Impostazioni Next Up (requisito permanente)**: ordine di "Show next up" Fine/Credits/Automatico/Mai con predefinito Automatico, toggle collezioni film attivo e auto play Disabilitato per le nuove installazioni, traduzioni italiane in `personal/res/values-it/`; numeri dell'enum protobuf mai modificati; preferenze già salvate mai alterate. Dettagli e verifiche in `PERSONAL_CHANGES.md` (voce 7). Modifiche minime e mirate.
- Mantenere le personalizzazioni isolate e identificabili: codice nelle posizioni upstream solo se inevitabile, tutto il resto in `personal/`.
- Non pubblicare credenziali, chiavi private, keystore o URL delle sessioni (né in file, commit, messaggi o documentazione).
- **Non fare commit, push, issue o pull request senza l'autorizzazione esplicita del proprietario.** Prima della pubblicazione presentare un rapporto e attendere il via.

## Repository e branch

| Remote | URL | Uso |
|---|---|---|
| `origin` | `alfredobrancaccio/Wholphin-personal` (privato) | Unica destinazione di pubblicazione (previa autorizzazione) |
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
- Ogni nuovo APK da installare sopra il precedente: incrementare `PERSONAL_REVISION` in `personal/version.properties` (1–999). **Ultimo APK installato sulla Fire TV: r2, `versionCode` 63002; il file nel repository vale ancora 1: il prossimo APK richiede `PERSONAL_REVISION` ≥ 3 (`versionCode` ≥ 63003)** e va impostato solo quando il proprietario chiede un nuovo APK.

Controlli standard (come CI upstream, più lint):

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
3. **Verificare se le mie funzioni sono già ufficiali**: cercare nei commit/release upstream Next Up per collezioni di film, opzione Automatic per Next Up, chiusura tastiera dopo ricerca (usare le "Condizioni di rimozione" di `PERSONAL_CHANGES.md`).
4. **Integrare** su un branch `sync/<versione-upstream>` creato da `main`: `git merge upstream/main`. Non riscrivere la storia di `main`.
5. **Risolvere i conflitti valutando il comportamento**, non solo il testo: leggere entrambe le versioni, capire cosa fa l'upstream ora, e riadattare la personalizzazione. Punti noti di attrito: `PlaybackViewModel.kt` e `PlaybackViewModelTests.kt` (Next Up), `WholphinDataStore.proto` (numeri di campo), `AppPreference.kt`, `strings.xml`, `EditTextBox.kt`.
6. **Se una personalizzazione è diventata ufficiale**: verificare l'equivalenza funzionale (comportamento, preferenze esistenti, test) *prima* di eliminare la mia implementazione; se mancano dettagli, mantenere solo la differenza minima. Rimuovendola, mantenere la compatibilità dei dati salvati (preferenze proto già in uso sulla Fire TV).
7. **Eseguire i controlli**: test unitari, ktlint, Android Lint (confronto con baseline), compilazioni `assembleDefaultRelease` e `assembleDefaultDebug`.
8. **Verificare le impostazioni Next Up**: eseguire le verifiche (a)–(d) della voce 7 di `PERSONAL_CHANGES.md` (numeri enum, nessun array `show_next_up_when_options` nelle altre lingue, predefiniti e ordine, traduzioni italiane).
9. **Verificare icona e banner**: nessun override personale di `ic_banner` deve esistere (`personal/res/mipmap-anydpi-v26/ic_banner.xml` = adaptive-icon fornito; niente `ic_banner_wide`); controllare che upstream non abbia cambiato `ic_banner*`, `ic_launcher*`, `android:icon`/`android:banner` o le categorie del manifest. Non riaprire la limitazione del launcher Amazon senza nuove evidenze (voce 5 di `PERSONAL_CHANGES.md`).
10. **Verificare l'aggiornabilità**: stesso `applicationId`, stesso certificato di firma, `versionCode` strettamente maggiore dell'ultimo APK distribuito (registrato in `UPSTREAM_SYNC.md`; incrementare `PERSONAL_REVISION` per ogni APK nuovo; verificare il conteggio dei tag con `git fetch upstream --tags`), nessun cambiamento di schema Room/DataStore non migrato; verificare anche che le impostazioni salvate restino leggibili (nessun campo proto rinumerato o rimosso).
11. **Aggiornare la documentazione**: `PERSONAL_CHANGES.md`, `UPSTREAM_SYNC.md`, e questo file se cambia qualcosa.
12. **Presentare un rapporto** (novità upstream, conflitti, personalizzazioni mantenute/adattate/rimosse, risultati dei controlli, versione APK, limitazioni) e **attendere l'autorizzazione** prima di qualsiasi push o pubblicazione.
