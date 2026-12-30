> **Grafica superata: non usare come riferimento.**

# Nuovo stile, prima parte

26 dicembre 2026, ramo `feature/app-ui-redesign`. Caratteri, colori e misure; sfondo e focus; Home, film, serie e menu; aspetto del player. Regole e valori in [`../DESIGN_SYSTEM.md`](../DESIGN_SYSTEM.md). Librerie, pannelli, Scopri, playlist e accesso sono la seconda parte.

## Cosa è cambiato

| Dove | Prima | Adesso |
|---|---|---|
| Caratteri | quello di sistema, molte misure | Instrument Sans, cinque misure, mai sotto 14 sp |
| Sfondo | in alto a destra, spariva a ogni spostamento | a tutto schermo, resta finché il nuovo non è pronto |
| Focus delle schede | contorno | la scheda viene avanti con un filo bianco, le vicine si abbassano |
| Segni sulle schede | anche tre insieme, colorati | uno solo, bianco |
| Home | contenuti in evidenza senza tasti | Riproduci e Dettagli; i titoli cambiano ogni 8 secondi |
| Film e serie | tasti squadrati, nome solo con il focus | icona e nome sotto, senza fondo; solo Riprendi ha il suo |
| Menu | pannello sospeso, icone e titoli dei gruppi | solo nomi, gruppi separati da uno spazio |
| Player | barra viola, tasti squadrati | barra bianca, nomi sempre visibili, niente riquadri |

## Schermate

Dai test, con immagini e titoli inventati.

| | |
|---|---|
| ![Home, in evidenza](nuovo-stile/home_1_evidenza.jpg) | ![Home, una riga](nuovo-stile/home_2_riga.jpg) |
| ![Film](nuovo-stile/film_1.jpg) | ![Film, simili](nuovo-stile/film_2_simili.jpg) |
| ![Serie](nuovo-stile/serie_1.jpg) | ![Episodi](nuovo-stile/serie_2_episodi.jpg) |
| ![Menu](nuovo-stile/menu.jpg) | ![Player](nuovo-stile/player_1_comandi.jpg) |
| ![Pannello](nuovo-stile/player_2_pannello.jpg) | ![Pausa](nuovo-stile/player_3_pausa.jpg) |

## Scelte da confermare

1. **Riproduci su una serie in evidenza** avvia il prossimo episodio; se non ce n'è uno, apre la scheda.
2. **OK mentre il titolo in evidenza cambia da solo** vale per quello che si stava guardando.
3. **Stile sfondo**: i tre valori restano. Colore dinamico tinge appena il velo, Solo immagine lo tiene neutro, Nessuno lascia il fondo.
4. **Film**: i tasti si nascondono in tutte le righe, capitoli compresi. Nella serie restano visibili sugli episodi.
5. **Frase, regia e ora di fine** sono in Altro, «Trama e informazioni». Altro non ripete i comandi già presenti nella pagina.
6. **Il colore del tema** non si vede più su focus, avanzamento e funzioni attive. Il tema OLED tiene il fondo nero.
7. **Una riga della Home che non si carica** offre Riprova.
8. **Le pagine da rivedere** prendono già caratteri, schede, segni e focus comuni: fino alla seconda parte convivono i due stili.

## Prestazioni

- Immagine chiesta dopo 200 ms di focus fermo, alla misura dello schermo; al massimo due, solo durante la dissolvenza; nessuna durante la riproduzione. Coperto da `PageBackdropTest`.
- I titoli di passaggio non scaricano nulla: resta l'ultima immagine.
- Focus e dissolvenze cambiano solo il disegno.

## Controlli

Sul codice del commit `c7b20a65`; dopo ci sono solo documenti.

- `testDefaultDebugUnitTest`: 1077 test, 0 falliti, 14 saltati (sono i test che producono schermate, attivi solo su richiesta).
- `ktlint` 1.8.0 sui file modificati: 0 violazioni.
- `lintDefaultRelease`: **252 errori, invariati** (il comando termina quindi in errore, come prima); 127 avvisi, erano 113. Nei file toccati gli avvisi riguardano forma del codice, plurali italiani e un testo non più usato (`personal_menu_libraries`).
- `assembleDefaultDebug` e `assembleDefaultRelease`: riuscite. Release non firmata, APK eliminati, `PERSONAL_REVISION` non cambiato.
- Aggiornati i test sull'aspetto. Nella Home cambia anche la navigazione: → passa da Riproduci a Dettagli, poi al titolo seguente. I singoli commit non sono stati compilati uno per uno.

## Non verificato

- **Nulla è stato provato su una Fire TV**: fluidità, memoria, leggibilità a distanza, nitidezza del filo di 2 dp, telecomando vero.
- Server vero: immagini, loghi, titoli molto lunghi, tempi di rete.
- Barra bianca e nomi del player sopra un filmato vero, soprattutto con scene chiare.
- Schermate del player su fondo nero: nei test non c'è video.
