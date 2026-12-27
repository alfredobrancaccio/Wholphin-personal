# Comandi del player: entrata, uscita, cerchio di Play/Pausa e secondi saltati

27 dicembre 2026, ramo `feature/app-ui-redesign`, da `a7425776`. Comportamento completo in [`../PLAYBACK_UI.md`](../PLAYBACK_UI.md). Vale sempre nel player.

[Filmato](player-comandi/player-comandi.mp4), montato dai fotogrammi dei test: apertura e chiusura, pausa e ripresa con il solo cerchio, OK con cerchio visibile e non visibile.

## 1. Entrata e uscita

Ciò che sta in alto scende e risale, ciò che sta in basso sale e riscende: 45 dp, 180 ms in entrata e 220 in uscita per entrambi. Il velo sfuma soltanto. Anche le informazioni di debug, che stanno in alto, seguono la parte alta.

![Apertura](player-comandi/apertura.jpg)

## 2. Pausa e Play a comandi nascosti

![Il cerchio](player-comandi/cerchio.jpg)
![Mentre sale](player-comandi/cerchio_entrata.jpg)

| A comandi nascosti | Effetto |
|---|---|
| Pausa, Play, Play/Pausa | solo il cerchio, 2 s dopo la pausa e 1,3 dopo la ripresa |
| OK, cerchio visibile | pausa o ripresa, l'icona cambia sul posto |
| OK, cerchio non visibile | pausa e player completo; se era già in pausa resta in pausa |
| OK con «pausa con un clic» | pausa o ripresa, solo il cerchio |
| ↑ e ↓ | player completo senza pausa |

Scelte e casi limite:

- **Risposta alla pressione**: nel player il tasto premuto non si rimpicciolisce né cambia colore, cambia l'icona. Il cerchio fa lo stesso.
- Mentre il cerchio sta uscendo, OK lo preme ancora: torna indietro senza rifare l'entrata.
- Prima del primo fotogramma OK apre il player senza mettere in pausa, come prima.
- Con ← o → il cerchio lascia il posto ai secondi saltati, che con Trickplay occupano la stessa zona.
- Pause che non vengono dal telecomando (un altro dispositivo, l'audio preso da un'altra app) non mostrano niente. Prima compariva l'icona al centro.
- Corretto anche un difetto di «pausa con un clic»: premendo OK durante un caricamento metteva in pausa ma saltava anche indietro.

## 3. Icone di avanti e indietro

Il proprietario ha scelto la proposta A il 27 dicembre 2026, tra tre. Cambia solo il disegno: tempi, posizione, luce e somma dei secondi restano.

Prima (a sinistra) e dopo:

![Prima e dopo](player-comandi/secondi_prima_dopo.png)

- Il contorno nero netto faceva sembrare vuote punte e cifre sulle scene chiare. Ora c'è un'ombra che sfuma, fatta di sei linee sovrapposte: la sfocatura vera esiste solo da Android 12, la Fire TV è più vecchia.
- Le punte erano alte, sottili e distanti: ora 8×16 dp ogni 13, con tratto di 2,75 dp, più vicino al peso delle cifre.
- L'ombra è una sola per le tre punte e resta ferma mentre passa la luce. Prima si scuriva e schiariva con loro.
- Le cifre usano il carattere del player. Prima, per errore, quello di sistema.

## Non verificato

Su una Fire TV vera: tempi e fluidità, e che i tasti Pausa e Play arrivino all'app come nei test (il comando a voce passa da un'altra strada e non mostra il cerchio).
