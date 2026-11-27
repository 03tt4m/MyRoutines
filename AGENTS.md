# Istruzioni per gli agenti

Le regole comuni a Codex e Claude sono in `CLAUDE.md`: leggilo per intero prima di iniziare. Per alternanza, verifiche locali, release e prerequisiti del PC consulta anche `docs/WORKFLOW_LOCALE.md`.

Il repository si lavora in un solo clone Windows condiviso, un agente scrive alla volta. L'altro può revisionare in sola lettura. Non iniziare se il clone contiene modifiche non attribuite o non salvate. Non sovrascrivere, ripristinare o riformattare il lavoro dell'altro.

I controlli si eseguono sul PC. Non avviare GitHub Actions e non riattivare trigger automatici: i minuti Actions non vanno usati. Al termine della task, dopo revisione e controlli locali pertinenti, registrare il risultato, creare il commit Conventional Commit e fare un solo push della branch di lavoro. Nessun push intermedio.