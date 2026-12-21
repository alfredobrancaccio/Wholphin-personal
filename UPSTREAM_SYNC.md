# UPSTREAM_SYNC.md — registro delle sincronizzazioni con damontecres/Wholphin

Aggiornare questo file a ogni sincronizzazione (aggiungere una nuova sezione in cima, mantenere la precedente come storico sintetico).

## Sincronizzazione corrente — 2026-12-21 (inizializzazione del repository)

- **Upstream di riferimento**: `damontecres/Wholphin` `main` @ `0c2b871a63bc11360d4237c0f87a314c5709c60e` ("Improved start/stop activity tracking for music (#2377)", 2026-12-20), `git describe`: `v1.1.2-74-g0c2b871a`. Ultimo tag: `v1.1.2`.
- **Hash upstream da usare come punto di partenza della prossima sync**: `0c2b871a63bc11360d4237c0f87a314c5709c60e`.
- **Stato di `main` privato**: `c81e470c` (+ commit di documentazione), `git describe`: `v1.1.2-82-gc81e470c` (il contenuto è identico agli APK verificati, costruiti prima della riscrittura dei messaggi di commit: il loro `versionName` riporta `g98128581`; l'hash cambia con ogni commit).
- **Pubblicazione**: *non ancora pubblicato* su `origin` (`alfredobrancaccio/Wholphin-personal`); in attesa di autorizzazione.

### Modifiche integrate
Primo import: cronologia upstream completa (2035+ commit, 63 tag `v*/p*`) più, nell'ordine, `personal/next-up-movie-collections`, `personal/next-up-automatic`, `personal/search-keyboard-dismissal`, `personal/branding`.
I tre commit funzionali provengono dal fork pubblico (`ce77acec`, `11525717`, `7235557c`) e sono stati cherry-pickati con `-x`, senza riscrittura. Due erano basati su `b4d635dd`, uno su `0c2b871a`; upstream/main aveva solo un commit in più (`0c2b871a`, musica) rispetto a `b4d635dd`, non correlato.

### Conflitti risolti
- `app/src/test/.../ui/playback/PlaybackViewModelTests.kt`: conflitto negli import tra Next Up collezioni (`android.widget.Toast`) e Automatic (`androidx.media3.common.C`); mantenuti entrambi, nessuna differenza di comportamento. `WholphinDataStore.proto` e `strings.xml` si sono uniti automaticamente (campi proto distinti: 27/28 e `AUTOMATIC = 3`).

### Personalizzazioni
- **Mantenute**: Next Up collezioni, Automatic, chiusura tastiera ricerca, identità/logo/versione/firma (dettagli in `PERSONAL_CHANGES.md`).
- **Adattate**: nessuna. **Rimosse**: nessuna (nessuna è ancora disponibile ufficialmente: l'upstream a questa data non contiene Next Up per collezioni, opzione Automatic né la chiusura esplicita della tastiera).

### Risultati dei controlli (JDK 21, SDK 37.1, build-tools 37.0.0)
| Controllo | Esito |
|---|---|
| `testDefaultDebugUnitTest` | **557 test, 0 falliti, 0 errori, 0 ignorati** |
| ktlint 1.8.0 sui 14 file `.kt` modificati | **0 violazioni** |
| `assembleDefaultDebug` | OK |
| `assembleFiretvRelease` (firmato con chiave temporanea di prova) | OK, APK universale + arm64-v8a, armeabi-v7a, x86_64 |
| `lintFiretvRelease` | **FALLISCE: 252 errori, 106 avvisi — identico a upstream puro `0c2b871a`** (baseline); nessun problema in file personalizzati (`personal/res` e i 14 file `.kt` inclusi). Errori preesistenti: `NewApi` (minSdk 24) nel codice generato Seerr, `RestrictedApi` in `TvProviderWorker.kt`, traduzioni, ecc. |
| Metadati APK (`aapt2 dump badging`) | package `io.github.alfredobrancaccio.wholphin.personal`, label "Wholphin Personal", icona e banner personalizzati, `leanback-launchable-activity`, `UPDATING_ENABLED = false` |
| Aggiornabilità (due build firmate r1 → r2 con la stessa chiave) | stesso package, stesso certificato V2 (SHA-256 `dbd370a8…a1ebe4`), `versionCode` 63001 → 63002, `apksigner verify` OK |

### Versione dell'APK personale
- `versionName` = `git describe` (es. `1.1.2-82-gc81e470c`), `PERSONAL_REVISION = 1`, `versionCode = 63 × 1000 + 1 = 63001`.
- Nome file: `Wholphin-Personal-firetv-release-<versionName>-r1[-<abi>].apk`.
- **Nessun APK di produzione è stato prodotto**: la chiave di firma personale non è disponibile in questo ambiente. Gli APK costruiti per i test usavano una chiave temporanea eliminabile e non vanno installati.

### Limitazioni e problemi aperti
1. **Chiave di firma di produzione da creare/fornire dal proprietario** (vedi `personal/signing.properties.example`). Va conservata con backup: se persa, nessun APK potrà più aggiornare quelli installati.
2. **Installazione sopra l'app personale precedente non provata su dispositivo/emulatore** (nessuno disponibile): verificate solo le condizioni (package, certificato, `versionCode`). Prima installazione = app nuova: impostazioni e login dell'app ufficiale non vengono migrati.
3. **Aggiornamenti integrati disattivati** per scelta; si aggiorna via `adb install -r`/sideload del nuovo APK.
4. Lint fallisce anche su upstream: confrontare sempre con la baseline sopra (252/106).
5. Verifica grafica: le risorse sono quelle fornite dal proprietario; non controllate su Fire TV reale. `ic_launcher-playstore.png` è in `personal/branding/` ma non usato dall'app.
6. I workflow CI di upstream (`.github/workflows`) non è adattato al repository privato; non fa parte del flusso personale.
7. Numeri di campo proto (27, 28, `AUTOMATIC = 3`) potrebbero essere reclamati dall'upstream in futuro: controllare a ogni sync.
