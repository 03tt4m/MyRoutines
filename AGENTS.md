# Istruzioni per gli agenti

Leggi per intero `CLAUDE.md`: contiene le regole comuni di progetto. Consulta [l'indice della documentazione](docs/README.md) per trovare specifiche, stato, QA e decisioni. Le istruzioni del PC sono in `docs/WORKFLOW_LOCALE.md` (file locale ignorato); se manca, ricrealo seguendo `CLAUDE.md` e le configurazioni versionate del repository.

## Clone condiviso

- Prima di scrivere, controlla `git status --short --branch` e `.lavoro-corrente.md`. Non toccare modifiche altrui o non attribuite; se non è chiaro chi sia responsabile, fermati e chiedi il passaggio di consegne.
- Nel clone Windows condiviso scrive un solo agente alla volta. L'altro fa revisione in sola lettura. Aggiorna `.lavoro-corrente.md` all'inizio e durante il lavoro; non ripristinare né riformattare modifiche preesistenti.
- Alla conclusione aggiorna `docs/REGISTRO_ATTIVITA.md`, rivedi il diff e svolgi i controlli locali pertinenti indicati in `CLAUDE.md` e `docs/WORKFLOW_LOCALE.md`.
- Crea un commit Conventional Commit e fai un solo push della branch di lavoro, senza push intermedi. Non avviare GitHub Actions né riattivare trigger automatici.
