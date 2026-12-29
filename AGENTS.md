# AGENTS.md — Wholphin-Personal

Versione personale e non ufficiale (repository pubblico) di [damontecres/Wholphin](https://github.com/damontecres/Wholphin) per Fire TV.

Leggere, nell'ordine:

1. [`CLAUDE.md`](CLAUDE.md): regole permanenti (valgono per **ogni** agente, non solo Claude), build, sync.
2. [`PERSONAL_CHANGES.md`](PERSONAL_CHANGES.md): differenze rispetto all'upstream.
3. [`UPSTREAM_SYNC.md`](UPSTREAM_SYNC.md): stato della sincronizzazione, controlli, limitazioni.
4. [`personal/docs/PLAYBACK_UI.md`](personal/docs/PLAYBACK_UI.md) e [`personal/docs/DESIGN_SYSTEM.md`](personal/docs/DESIGN_SYSTEM.md): **prima di toccare la riproduzione** (overlay, pannelli, impostazioni del player, coda, seeking, scrubbing, Back, Up Next).

Il player è in iterazione di design: vedi in `CLAUDE.md` cosa è approvato e quali controlli fare ora.

Le differenze documentate sono volute: non trattarle come bug. Nessuna revisione grafica può rimuovere o compromettere impostazioni o funzioni del player senza autorizzazione del proprietario.

Ogni modifica significativa aggiorna la documentazione nello stesso intervento.

Ogni funzione o correzione visibile aggiunta, cambiata o tolta aggiorna anche `README.md` (regola in `CLAUDE.md`, anche per le sincronizzazioni: il README ufficiale non sovrascrive il nostro).

## Git

- Niente commit, push, merge o PR senza autorizzazione esplicita del proprietario, salvo i commit di sola documentazione in `personal/docs/` sul ramo di lavoro (regola completa in `CLAUDE.md`).
- Commit e push a nome del proprietario e con il suo account; nessuna attribuzione facoltativa all'agente; niente prefissi come `claude/` nei branch.
- Dettagli e verifiche obbligatorie: `CLAUDE.md`, sezione "Identità Git e attribuzione".
