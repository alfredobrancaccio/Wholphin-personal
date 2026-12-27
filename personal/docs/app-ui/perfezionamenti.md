# Perfezionamenti dopo la prova sulla Fire TV

27 dicembre 2026, ramo `feature/app-ui-redesign`, da `0f688aee`. Regole e misure in [`../DESIGN_SYSTEM.md`](../DESIGN_SYSTEM.md) e [`../PLAYBACK_UI.md`](../PLAYBACK_UI.md). Vale con «Nuova interfaccia» accesa; il punto 12 riguarda il player, sempre.

## Difetti

**1. Righe che saltellano** (`4bb72911`). Causa confermata: la colonna seguiva la scheda con il focus, che ingrandendosi si spostava. Nel test il salto era di 2 pixel (580 → 578 nelle serie, 460 → 458 nei film). Ora segue la riga.

**2. Indietro nelle impostazioni** (`3525e2a7`). Dalle voci alle sezioni, poi alla pagina precedente. Il menu si apre solo con ☰.

## Impostazioni

**3. Freccia e titolo** (`d0e67da0`). Tasto con la destinazione sopra il titolo, che è solo testo.

![Impostazioni](perfezionamenti/impostazioni.jpg)
![Freccia con il focus](perfezionamenti/impostazioni_freccia.jpg)
![Impostazioni avanzate](perfezionamenti/impostazioni_avanzate.jpg)

**4. Valori in un pannello** (`0bb0cf9f`). Stessi limiti, passi e unità.

![Elenco](perfezionamenti/pannello_elenco.jpg)
![Numero](perfezionamenti/pannello_numero.jpg)

| Pannello | Voci che usavano `SliderRow` |
|---|---|
| Elenco | giorni massimi in Prossimi episodi, salto indietro alla ripresa, attesa del prossimo episodio, controllo «stai ancora guardando», opacità di carattere e fondo dei sottotitoli |
| Numero | Salta avanti, Torna indietro, durata dei controlli, passi della barra, elementi per riga della Home, bitrate massimo, cache delle immagini, durata delle foto, attenuazione, dimensione del carattere, spessore del bordo, margine, opacità delle immagini nei sottotitoli |
| L'uno o l'altro, secondo quanti valori hanno | attesa, durata ed età massima del salvaschermo |

Non usavano `SliderRow` e restano com'erano: colonne e spaziatura nel pannello «Vista» delle librerie, e la pagina originale che personalizza le righe della Home.

**5. Tema applicazione e Colore secondario** (`2cef3300`). Le cause erano due: `NewLook` imponeva il fondo, come indicato, e teneva in memoria i colori letti la prima volta, per cui il cambio si vedeva solo uscendo. Il pannello resta aperto e non scurisce la pagina.

| | |
|---|---|
| ![Neutro](perfezionamenti/tema_neutro.jpg) | ![Nero OLED](perfezionamenti/tema_nero.jpg) |
| ![Viola](perfezionamenti/tema_viola.jpg) | ![Blu](perfezionamenti/tema_blu.jpg) |
| ![Verde](perfezionamenti/tema_verde.jpg) | ![Rosso](perfezionamenti/tema_rosso.jpg) |
| ![Marrone](perfezionamenti/tema_marrone.jpg) | ![Colore secondario](perfezionamenti/colore_secondario.jpg) |

## Menu e tasti

**6. Menu di un titolo** (`a71241a0`). Accanto a ciò che si è premuto. Trovato e corretto un altro difetto: ☰ non richiudeva questo menu.

![A sinistra dello schermo](perfezionamenti/menu_titolo_a_sinistra.jpg)
![A destra dello schermo](perfezionamenti/menu_titolo_a_destra.jpg)
![Altro](perfezionamenti/menu_altro.jpg)

**7. ☰ nella Home** (`f7f4aef3`) apre e chiude il menu principale.

**8. Profilo in alto** (`b44eeb34`), con la foto se esiste.

**9. Ritocchi del menu** (`c5bdd225`): trasparenza delle voci a riposo da .70 a .64; peso della sezione corrente da medio a semi grassetto. Controllati e lasciati: righe di 34 dp, 16 dp tra i gruppi, testo allineato a 48 dp come la foto, nomi lunghi con i puntini, elenco che scorre.

![Menu principale](perfezionamenti/menu_principale.jpg)
![Nomi lunghi e molte librerie](perfezionamenti/menu_principale_lungo.jpg)

## Ingresso e player

**10. Server e profili** (`25e93673`).

| | |
|---|---|
| ![Profili](perfezionamenti/accesso_utenti.jpg) | ![Nome e password](perfezionamenti/accesso_accesso.jpg) |
| ![PIN](perfezionamenti/accesso_pin.jpg) | ![Quick Connect](perfezionamenti/accesso_quick_connect.jpg) |
| ![Server](perfezionamenti/accesso_server.jpg) | ![Ricerca](perfezionamenti/accesso_server_ricerca.jpg) |
| ![Indirizzo](perfezionamenti/accesso_server_indirizzo.jpg) | ![Errore](perfezionamenti/accesso_errore.jpg) |

**11. Caricamento iniziale** (`d13f4db1`). Lo stesso cerchio, fermo al suo posto, dal lancio alla Home. Con un tema colorato il fondo passa da neutro al colore quando si leggono le preferenze. L'attesa di 500 ms prima di mostrare il cerchio è quella di prima.

**12. Avanti e indietro** (`9da01d5a`). [Filmato](perfezionamenti/avanti-indietro.mp4), montato dai fotogrammi dei test.

![Avanti e indietro](perfezionamenti/avanti-indietro.gif)

- Il player non usa `SkipIndicator` (che gira, ed è rimasto nella musica) ma le tre punte di `SkipSeconds`. «Rotazione continua» è quindi la luce che le attraversa: premendo ancora prosegue, senza ripartire.
- Compare in 120 ms e svanisce negli ultimi 200 degli 800 di prima. Barra e anteprima hanno la stessa dissolvenza.
- Con Trickplay l'anteprima copriva i secondi vicino all'inizio e alla fine del video: ora i secondi stanno poco più in alto.

## Controlli

- `testDefaultDebugUnitTest`: 1179 test, 0 falliti, 12 saltati (servono solo a produrre immagini o filmati, o lo erano già). Dopo, è cambiato solo l'ordine di un parametro del menu: rieseguiti i suoi test, tutti verdi.
- `ktlint`: 0. `lintDefaultRelease`: 252 errori, 127 avvisi, 3 suggerimenti, come prima.
- `assembleDefaultDebug` e `assembleDefaultRelease` riusciti; APK eliminati.

## Non verificato

- Fire TV vera: fluidità, tempi del tasto tenuto, colori dei temi sul televisore, avvio reale.
- Server vero: ricerca in rete, accesso, Quick Connect, foto profilo.
- Tastiera a schermo del dispositivo con i nuovi campi.
