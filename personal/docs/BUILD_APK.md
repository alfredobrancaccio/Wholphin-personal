# Preparare l'APK

Per l'agente che compila, firma e consegna l'APK. Le regole generali sono in [`CLAUDE.md`](../../CLAUDE.md).

## Che cosa compilare

| | |
|---|---|
| Repository | `alfredobrancaccio/Wholphin-personal` (pubblico) |
| Ramo | `feature/app-ui-redesign`, **non** `main` |
| Commit | `21e3e5620bbb77a0911232cb419e1c8c2f6feb0f` |
| Tag `v*`/`p*` | **63** (upstream `993188dd`, ultimo tag `v1.1.2`) |
| Variante | `defaultRelease`; mai `firetv` o `appstore` |

I commit successivi contengono solo documenti. Per controllarlo (non deve stampare nulla):

```bash
git diff --stat 21e3e5620bbb77a0911232cb419e1c8c2f6feb0f origin/feature/app-ui-redesign -- . ':!*.md'
```

Se stampa qualcosa, chiedere al proprietario quale commit usare.

**Controlli su questo commit** (30 dicembre 2026, dettagli in `PERSONAL_CHANGES.md`, voce 44):

- Passati: suite completa dei test unitari; `ktlint` 1.8.0 sui file cambiati; `lintDefaultRelease` al limite noto (252 errori, nessuno nei file personali).
- Non eseguiti su questo commit: `assembleDefaultRelease` (compilata poco prima, senza le ultime correzioni) e `assembleDefaultDebug`; i test dopo la correzione della durata nelle playlist musicali.
- Niente è provato su una TV vera.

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
