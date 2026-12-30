> **Grafica superata: non usare come riferimento.**

# Fase 7: impostazioni, accesso e finestre rimaste

Solo con **Avanzate, Interfaccia, Nuova interfaccia** (spenta di default). Spenta, ogni schermata e finestra è quella di prima. Stessi ViewModel, dati, preferenze salvate e valori predefiniti: nessun campo nuovo.

## Blocco 1: impostazioni

| Cosa | Prima | Dopo |
|---|---|---|
| Sezioni | in un elenco solo | colonna a sinistra, voci a destra |
| Voci, nomi, valori, condizioni, effetto | — | invariati (confronto automatico vecchio/nuovo in `SettingsListsTest`, 12 casi) |
| Interruttore | elenco | interruttore sulla riga |
| Cursore | riga con ← → | invariato |
| Scelta singola o multipla | finestra | pannello a destra |
| Testo, conferme, azioni | finestra | pannello; la conferma parte da Annulla |
| Sottotitoli, schede, profilo | pagine | pagine nello stile nuovo |
| Menu, lingua dell'app, Quick Connect, lingue preferite, PIN, Seerr | finestre | pannelli |

## Blocco 2: accesso

| Funzione | Dopo |
|---|---|
| Scelta utente | «Chi guarda?», nome del server, cerchi; OK entra, OK tenuto: cambia o elimina (conferma, parte da Annulla) |
| PIN | frecce; accesso dal server in alternativa |
| Accesso | Quick Connect o nome e password, aiuto dopo i tentativi |
| Scelta server | cerchi con stato; aggiunta con ricerca in rete o indirizzo |
| Errore di caricamento | «Riprova» (e «Cambia server» fra gli utenti): in più rispetto a prima |

Accesso automatico e navigazione di avvio non sono toccati.

## Blocco 3: finestre rimaste

| Finestra | Dopo |
|---|---|
| Elenchi (versione, audio e sottotitoli, trailer, «Riproduci con», richieste) | pannello a destra, stesse voci; il focus parte dalla voce scelta; l'OK tenuto che apre non agisce |
| Informazioni e trama, novità della versione | pannello al centro, ↑ ↓ scorrono |
| Conferme, «segna tutta la serie», elimina contenuto | pannello, focus su Annulla; in «elimina» non c'è più il cestino rosso |
| Aggiungi a playlist, creazione, ricerca | stesso contenuto, cornice e righe nuove |
| Errori di pagina | stessi testi e «Invia log» nello stile nuovo |
| Attesa | invariata (l'indicatore è già quello delle pagine nuove) |

Back e ← chiudono un livello alla volta (← solo quando a sinistra non c'è altro); una pressione tenuta ne chiude uno solo. Musica, Live TV, foto e player tengono le finestre di prima.

L'aspetto si sceglie **dentro** le finestre comuni (`LocalPanelWindows`), così non si toccano le schermate che le aprono.

## Ritocchi dopo l'approvazione

- Pannelli e finestre della nuova interfaccia con fondo pieno `#141317` (`PlayerTheme.SurfaceSolid`), anche quelli delle pagine che usano `PlayerPanel`; il player resta com'era (`LocalPanelWindows` vi è spento).
- Testi di accesso e Quick Connect in `personal_strings.xml` (inglese di base, italiano).
- «Impostazioni» dal menu mentre ci si è: si chiude solo il menu.

## File

- Nuovi: `ui/redesign/settings/`, `ui/redesign/setup/`, `ui/redesign/dialogs/` e i test nelle stesse cartelle di `app/src/testDebug`; due testi in `personal/res/values*/personal_strings.xml`.
- Esistenti, agganci: `ui/nav/DestinationContent.kt` (destinazioni delle impostazioni; finestre per pagina), `MainContent.kt` (schermate di accesso; aspetto delle finestre), `ui/redesign/menu/MainMenuScaffold.kt` (tutta larghezza).
- Esistenti, un ramo in testa a ogni finestra: `ui/components/{Dialogs,ErrorMessage,ContextMenu}.kt` (nel menu musicale per tenerlo com'è), `ui/detail/PlaylistList.kt`.

## Schermate

In `fase7/` (dati inventati, disegnate dai test): impostazioni (01–03), utenti, PIN, accesso, server (04–07), elenco, conferma, informazioni (08–10) e `impostazioni.mp4`, un fotogramma per pressione.

## Controlli

Sul codice di questa fase (`b9811460`):

- `testDefaultDebugUnitTest`: 1050 test, 0 falliti, 14 saltati (fra cui i generatori di schermate).
- `assembleDefaultDebug` e `assembleDefaultRelease`: riuscite; APK eliminati.
- `lintDefaultRelease`: al primo giro 2 errori nuovi in `PinPanels.kt`, corretti; poi 252 errori (la base) e 113 avvisi. Dopo la correzione ripetuti i test di accesso e impostazioni.
- ktlint: 0 violazioni sui file toccati.

I commit degli altri agenti arrivati dopo (fondale e menu) non sono coperti dalla suite completa.

## Limiti e non verificato

- **Nulla è stato provato su TV.** In particolare: uscire dai campi di testo con le frecce e la tastiera a schermo.
- La finestra «aggiungi a playlist» intera non va in quiete nei test, neanche con l'aspetto di prima: righe e creazione sono provate in una cornice equivalente, la sua cornice e ← su di essa no. Con l'aspetto di prima sono provati solo elenco e testo (conferme e playlist non vanno in quiete).
- Accesso e Quick Connect sono in italiano. Restano in inglese gli avvisi che scrive `SwitchServerViewModel` provando un server (in comune con la schermata attuale) e i messaggi che arrivano dal server.
- Le descrizioni nei pannelli stanno su una riga.
