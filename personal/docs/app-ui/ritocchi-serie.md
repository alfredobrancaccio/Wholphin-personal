# Ritocchi della scheda serie (dopo la fase 3)

Attivi solo con **Nuova interfaccia**. Verificati in simulazione, **non su un dispositivo né con un server vero**.

![](ritocchi-serie/stagioni.jpg)
![](ritocchi-serie/episodi.jpg)

Video con cambio stagione e scorrimento: [`ritocchi-serie/serie.mp4`](ritocchi-serie/serie.mp4). Dati di prova.

## Cosa è cambiato

| Punto | Fatto |
|---|---|
| 1. Stagioni | Il focus apre la stagione; OK e ↓ vanno agli episodi; OK tenuto apre il menu. Fondo bianco con il focus, linea d'accento sull'aperta, le altre al 75%; non visti e cuore. Animazione degli episodi, mai quelli di un'altra stagione |
| 2. Righe | Il focus resta in seconda posizione, con il precedente al margine; alla fine si muove il focus. Tutte le righe della nuova interfaccia che scorrono sotto il focus |
| 3. Apertura | Serie, stagioni e prossimo episodio in parallelo; la pagina compare con la serie, gli episodi hanno già il loro posto |
| 4. Riprendi | Largo quanto il contenuto, si adatta in 150 ms |
| 5. Margine | Riprendi non si ingrandisce più, anche nel film |
| 6. Dati serie | Anni, stagioni, classificazione, voti; niente «Termina alle» |
| 7. Persone | Restano quelle precedenti finché la stagione non risponde; all'apertura si aspetta la stagione |

I tempi sono tutti in `ui/redesign/Motion.kt`.

## Per chi usa il componente comune (librerie)

- `FocusTabs` (`FocusTabs.kt`): aspetto, apertura con il focus, ritmo a tasto tenuto, `onRest` quando è il momento di chiedere i dati.
- `rememberTabMotion` / `TabMotion.enter` / `exit`: il movimento dei contenuti al cambio di scheda.
- `FocusRow` e `rememberRowScroll` (`FocusRow.kt`): lo scorrimento del punto 2.

## Da provare sulla Fire TV

1. ← → sulle stagioni, singoli e tenendo premuto: fluidità e stagione d'arrivo.
2. Una stagione mai aperta: riquadri neutri, poi gli episodi.
3. Scorrimento di episodi, persone e simili, anche tenendo premuto.
4. Apertura di una serie: tempo fino alla pagina e a «Riprendi».

## Controlli

- Test del redesign (librerie dell'agente B comprese) su `a29022e7`: 129, 0 falliti.
- ktlint sui file modificati: 0 violazioni.
- `assembleDefaultRelease` su `a29022e7`: riuscita; APK cancellati.
- Suite completa, build debug e lint non ripetuti (non richiesti per questi ritocchi).
