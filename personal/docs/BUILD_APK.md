# Preparare l'APK

Per l'agente che compila, firma e consegna l'APK. Le regole generali sono in [`CLAUDE.md`](../../CLAUDE.md).

## Che cosa compilare

| | |
|---|---|
| Repository | `alfredobrancaccio/Wholphin-personal` (pubblico) |
| Ramo | `feature/app-ui-redesign`, **non** `main` |
| Commit | `26acec871a27536e3220abf15d168a14108d5b28` |
| Tag `v*`/`p*` | **63** (upstream `993188dd`, ultimo tag `v1.1.2`) |
| Variante | `defaultRelease`; mai `firetv` o `appstore` |

I commit successivi contengono solo documenti. Per controllarlo (non deve stampare nulla):

```bash
git diff --stat 26acec871a27536e3220abf15d168a14108d5b28 origin/feature/app-ui-redesign -- . ':!*.md'
```

Se stampa qualcosa, chiedere al proprietario quale commit usare.

**Controlli su questo commit** (2 gennaio 2027: stagione non ancora caricata con le frecce):

- Solo i test delle parti toccate (pagina della serie e schede delle stagioni), 73 passati. `ktlint` 1.8.0 sui file cambiati.
- **Non ripetute** suite completa e lint (vedi sotto); build release e debug non eseguite. Non provato su TV.

**Controlli precedenti** (2 gennaio 2027: cambio di episodio e di stagione, barra dentro il tasto, curva di finestre e pannelli):

- Suite completa `testDefaultDebugUnitTest`: 1774 test, 0 falliti, 31 saltati.
- `lintDefaultRelease`: 252 errori (il limite), 152 avvisi, 3 suggerimenti. `ktlint` 1.8.0 sui file cambiati.
- Build release e debug non eseguite. Non provato su TV.

**Controlli precedenti** (2 gennaio 2027: trama dell'episodio, barra di «Riprendi», curva delle copertine):

- Suite completa `testDefaultDebugUnitTest`: 1753 test, 0 falliti, 31 saltati.
- `lintDefaultRelease`: 252 errori (il limite), 149 avvisi, 3 suggerimenti. `ktlint` 1.8.0 sui file cambiati.
- Build release e debug non eseguite. Non provato su TV.

**Controlli precedenti** (2 gennaio 2027: «Mostra altro» solo dopo una riga piena):

- Solo i test delle parti toccate (collezioni, schede di film e serie, righe della Home, riproduzione), passati. `ktlint` 1.8.0 sui file cambiati.
- **Non ripetute** suite completa e lint (vedi sotto); build release e debug non eseguite. Non provato su TV.

**Controlli precedenti** (2 gennaio 2027: collezioni, Impostazioni in fondo al menu, nuove icone):

- Suite completa `testDefaultDebugUnitTest`: 1743 test, 0 falliti, 31 saltati.
- `lintDefaultRelease`: 252 errori (il limite), 149 avvisi, 3 suggerimenti; nessun errore nei file cambiati. `ktlint` 1.8.0 sui file cambiati.
- Ordine delle collezioni verificato su un Jellyfin 12.4.0 locale con file inventati.
- **Non eseguite**: build release e debug. Non provato su TV né con un server vero.

**Controlli precedenti** (2 gennaio 2027: lingue, una sola voce per ogni lingua):

- Suite completa `testDefaultDebugUnitTest` eseguita una volta: 1738 test, 31 saltati, 1 fallito (`GetItemsFilterLanguagesTest`, aspettativa vecchia); corretto il test e ripetuta solo quella classe, passata.
- `lintDefaultRelease`: 252 errori (il limite), 149 avvisi, 3 suggerimenti, nessuno nei file cambiati. `ktlint` 1.8.0 sui file cambiati.
- **Non eseguite**: build release e debug. Non provato su TV.

**Controlli precedenti** (1 gennaio 2027: copertine senza scritte, aggiornamento dei titoli in evidenza):

- Solo i test delle parti toccate (persona, librerie e collezioni, musica, ricerca, schede, Home, contenuti in evidenza, impostazioni) e `ktlint` sui file cambiati.
- **Non eseguiti**: suite completa, lint, build release e debug. Non provato su TV.

**Controlli precedenti** (1 gennaio 2027: copertine senza scritte, contenuti in evidenza, icone delle librerie):

- Suite completa `testDefaultDebugUnitTest` **passata**: 1726 test, 31 saltati, 0 falliti (`maxHeapSize = "4g"`, `forkEvery = 25`, con uno script esterno al repository).
- `lintDefaultRelease`: 252 errori (il limite), 149 avvisi, 3 suggerimenti; il comando termina con errore per i 252 già presenti. `ktlint` 1.8.0 sui file cambiati.
- **Non eseguite**: build release e debug. Non provato su TV.

**Controlli precedenti** (1 gennaio 2027, sotto la copertina non resta chiaro niente):

- Test di menu accanto, schede di film e serie e librerie **passati**; `ktlint` 1.8.0 sui file cambiati. Copertina ed episodio controllati su immagini ingrandite.
- **Non eseguite** su questo commit: suite completa, lint, build release e debug. Non provato su TV.

**Controlli precedenti** (31 dicembre 2026, parte chiara attorno all'elemento con il menu aperto):

- Test di menu accanto, schede di film e serie, librerie, musica, TV, profili e «Guarda insieme» **passati**; `ktlint` 1.8.0 sui file cambiati. Bordi controllati su immagini ingrandite.
- **Non eseguite** su questo commit: suite completa, lint, build release e debug. Non provato su TV.
- Sul commit precedente (`c2e74950`, stesso codice di `bc92fcac`): suite completa **passata** (1676 test, 31 saltati, 0 falliti) e `lintDefaultRelease` con 252 errori (il limite), 149 avvisi, 3 suggerimenti.

**Controlli precedenti** (31 dicembre 2026, `PERSONAL_CHANGES.md`, voci 49 e 50):

- Test di menu, scheda di film e serie, Scopri, righe in salita e raccolte **passati**.
- **Non eseguite** su questo commit: suite completa, `ktlint`, lint, build release e debug. Non provato su TV.

**Controlli precedenti** (31 dicembre 2026, voce 48):

- Test della scheda della serie, delle righe di Home e delle collezioni, di raccolte, playlist e menu **passati**; `ktlint` 1.8.0 sui file cambiati.
- **Non eseguite** su questo commit: suite completa, lint, build release e debug. Non provato su TV.

**Controlli precedenti** (31 dicembre 2026, voce 47):

- Suite completa `testDefaultDebugUnitTest` **passata**: 1623 test, 27 saltati, 0 falliti (`maxHeapSize = "4g"`, `forkEvery = 25`, con uno script esterno al repository). Eseguita sul codice di `03085bd1`; dopo è cambiata solo la lettura dei gruppi in `TogetherMenu.kt`, con i test di menu e di Guarda insieme ripetuti.
- `lintDefaultRelease` sul commit di allora: **252 errori** (il limite), 152 avvisi, 3 suggerimenti; nessun errore nei file di Guarda insieme, del focus o personali. Il comando termina con errore per i 252 già presenti.
- `ktlint` 1.8.0 sui file cambiati.
- Dopo suite e lint: corretto il numero delle persone quando esce un altro dispositivo dello stesso utente e aggiunte due citazioni di Tally. Ripetuti solo i test di Guarda insieme e del menu dei titoli (27 passati) e `ktlint`; suite completa e lint non ripetuti.
- Dopo ancora: tre correzioni a Guarda insieme (attesa durante le ricerche, prossimo episodio, «Mai»). Ripetuti solo i test di Guarda insieme e del player (158 passati) e `ktlint`; suite completa e lint non ripetuti.
- Infine: versioni di durata diversa in gruppo. Ripetuti solo i test di Guarda insieme, player e menu dei titoli (169 passati) e `ktlint`; suite completa e lint non ripetuti.
- **Non eseguite**: `assembleDefaultRelease` (la fa chi prepara l'APK) e `assembleDefaultDebug`.
- Niente è provato su una TV vera, con un server o con MPV.

## Strumenti

- JDK 21; Android SDK con `platforms;android-37.1` e `build-tools;37.0.0`; Gradle 9.9.3 dal wrapper (AGP 9.5.3, Kotlin 2.4.21).
- `local.properties` con `sdk.dir=...` (ignorato da git).
- Clone **completo**, non shallow, con i tag ufficiali: non sono su `origin`.

```bash
git remote add upstream https://github.com/damontecres/Wholphin
```

```bash
git fetch upstream --tags
```

```bash
git rev-parse --is-shallow-repository; git tag --list 'v*' 'p*' | wc -l
```

Deve rispondere `false` e `63`. Se i tag sono **meno**, fermarsi: `versionCode` calerebbe. Se sono di più, è uscita una versione nuova: va bene, `versionCode` cresce.

### MPV e decoder: da non dimenticare

MPV e i decoder ffmpeg e AV1 non sono nel repository. Se mancano, **la build riesce lo stesso**, con un avviso, ma l'APK ha un MPV finto (sceglierlo dà errore) e meno formati audio e video. Servono, in uno dei due modi:

- in `~/.gradle/gradle.properties`, `WholphinExtensionsUsername` (utente GitHub) e `WholphinExtensionsPassword` (token GitHub con il solo permesso `read:packages`), come spiega `damontecres/wholphin-extensions`;
- oppure i tre file `.aar` in `app/libs/` (`lib-decoder-ffmpeg-release`, `lib-decoder-av1-release`, `wholphin-mpv-release`).

Se non si possono avere, dirlo al proprietario **prima** di consegnare. Dopo la build, nel registro non deve comparire `was NOT found`.

## Versione

`versionCode = numero di tag × 1000 + PERSONAL_REVISION` (`personal/personal.gradle`). `versionName` viene da `git describe`.

`PERSONAL_REVISION` si imposta in `personal/version.properties` (da 1 a 999; nel repository vale 1). Dev'essere **più alta di quella installata sulla TV**: il numero si chiede al proprietario o si legge dalla TV. Esempio: se è installata 63007, serve almeno 8.

```bash
adb shell dumpsys package io.github.alfredobrancaccio.wholphin.personal | grep versionCode
```

## Firma

Serve la chiave di produzione del proprietario, la stessa dell'app installata. Quattro valori, in `personal/signing.properties` (ignorato da git, modello in `signing.properties.example`) o in variabili d'ambiente, che hanno la precedenza:

| File | Variabile |
|---|---|
| `storeFile` (percorso del keystore) | `PERSONAL_KEYSTORE_FILE` |
| `storePassword` | `PERSONAL_KEYSTORE_PASSWORD` |
| `keyAlias` | `PERSONAL_KEY_ALIAS` |
| `keyPassword` | `PERSONAL_KEY_PASSWORD` |

Mai creare una chiave nuova, mai scrivere questi valori in commit, registri o messaggi. Senza chiave l'APK esce non firmato e non va consegnato.

## Compilare

```bash
./gradlew clean assembleDefaultRelease
```

Un comando alla volta: lanciando insieme debug, release e lint la build si è bloccata. Da sola la release richiede qualche minuto.

Da consegnare, in `app/build/outputs/apk/default/release/`, il file **senza** suffisso di architettura:
`Wholphin-Personal-default-release-<versione>-r<revisione>.apk`

## Verifiche sull'APK

`aapt2` e `apksigner` sono in `build-tools/37.0.0`.

```bash
aapt2 dump badging <file.apk> | grep -E "^package|application-label:|application-icon|leanback|native-code"
```

```bash
apksigner verify --print-certs <file.apk>
```

- [ ] `applicationId`: `io.github.alfredobrancaccio.wholphin.personal`
- [ ] nome: `Wholphin Personal`; icona: il delfino della versione personale
- [ ] `versionCode` = tag × 1000 + revisione, maggiore di quello installato
- [ ] `leanback-launchable-activity` presente
- [ ] librerie native di MPV nell'APK: `unzip -l <file.apk> | grep -i mpv` non è vuoto
- [ ] updater disattivato: `UPDATING_ENABLED = false` nel `BuildConfig.java` sotto `app/build/generated/source/buildConfig/default/release/`
- [ ] firma uguale all'app installata: stesso SHA-256 del certificato nei due file. Per avere quello installato:

```bash
adb shell pm path io.github.alfredobrancaccio.wholphin.personal
```

```bash
adb pull <percorso di base.apk> installato.apk
```

```bash
apksigner verify --print-certs installato.apk
```

## Installare

Sopra la versione esistente: impostazioni e accessi restano.

```bash
adb install -r <file.apk>
```

**Se viene rifiutata, fermarsi e riferire il messaggio. Non disinstallare e non cancellare i dati dell'app**: si perderebbero accessi e impostazioni. `INSTALL_FAILED_UPDATE_INCOMPATIBLE` = firma diversa; `INSTALL_FAILED_VERSION_DOWNGRADE` = revisione troppo bassa.

Dal primo avvio di questa versione le credenziali vengono cifrate. Tornando poi a un APK precedente bisognerebbe rifare l'accesso.

Dopo l'installazione: [`PROVA_TV.md`](PROVA_TV.md), e annotare la revisione distribuita in `UPSTREAM_SYNC.md`.
