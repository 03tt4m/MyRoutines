# Istruzioni per gli agenti

Le regole comuni a Codex e Claude sono in `CLAUDE.md`: leggilo per intero prima di iniziare. Le istruzioni operative del PC sono nel file locale `docs/WORKFLOW_LOCALE.md` (non versionato); attività concluse e da fare sono nel registro condiviso `docs/REGISTRO_ATTIVITA.md`.

Il repository si lavora in un solo clone Windows condiviso, un agente scrive alla volta. L'altro può revisionare in sola lettura. Prima di iniziare controlla `git status --short --branch` e `.lavoro-corrente.md`; non iniziare se il clone contiene modifiche non attribuite o non salvate. Durante il lavoro aggiorna `.lavoro-corrente.md` con agente/modello, attività e file interessati. Non sovrascrivere, ripristinare o riformattare il lavoro dell'altro.

I controlli si eseguono sul PC. Non avviare GitHub Actions e non riattivare trigger automatici: i minuti Actions non vanno usati. Al termine della task, dopo revisione e controlli locali pertinenti, registrare il risultato, creare il commit Conventional Commit e fare un solo push della branch di lavoro. Nessun push intermedio.
