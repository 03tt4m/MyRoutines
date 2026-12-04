# ADR 0018: Modulo progetti separato (feature/projects)

Stato: accettato (Matteo, 2026-12-03, alternativa A; riscritto lo stesso giorno dopo il controllo del codice). Si esegue in due PR: prima il taglio dei legami dalle attività verso i progetti, poi il nuovo modulo. Eseguito: su `main` con le PR #169 e #170; il seguito è il passo R2 di [PIANO.md](../PIANO.md).

## Contesto

La decisione di prodotto S4 chiede i progetti in un modulo proprio, `shared/feature/projects`, senza cambi per l'utente e senza migrazioni.

La prima bozza di questo ADR (2026-12-02, solo sul branch `feat/b4-projects-module`) dava per scontato che bastasse spostare i file e mettere un contratto in `shared/core`. Il codice dice altro: il legame va nei due sensi.

Il codice dei progetti usa dalle attività:
- il dominio `Task`, `TaskState`, `TaskDetails`, `Priority`, `Progress`, `Label`, i campi personalizzati e i modelli;
- i repository `TaskRepository`, `DependencyRepository`, `LabelRepository`, `CustomFieldRepository`, `TemplateRepository`;
- la logica `TaskActions`, `ParentCompletionSettings`, `CustomValues`;
- i composable `TaskRow`, `EditorCard`, `DateRow`, `LinkPicker`, `MoreMenu`, `PrioritySelector`, `TagsEditor`, `CustomFieldsCard`, `CaptureField`, `TemplateNameDialog`, `BypassDialog`, `ParentCompletionDialog`, `StateReasonDialog`.

Le attività usano dai progetti: `Project` e `ProjectState` (filtri, gruppi, selettori), le tappe nell'editor (`ProjectDetailsRepository.observeMilestones`) e i modelli di progetto (`SqlTemplateRepository` inserisce progetti, tappe e collegamenti tramite `SqlProjectRepository` e `SqlProjectDetailsRepository`).

## Alternative

| | A. Dipendenza a senso unico `projects` verso `tasks` (consigliata) | B. Modulo base `shared:taskkit` | C. Solo contratti in `shared/core` |
|---|---|---|---|
| Cosa si sposta | schermate, ViewModel, repository e dominio dei progetti | in più, dominio, interfacce e composable delle attività nel modulo base | in più, copie ridotte dei tipi attività in `core` e slot composable passati dalla shell |
| Rispetta l'ADR 0002 | no, serve un'eccezione scritta | sì | sì |
| Dimensione | circa 20 file | la maggior parte di `feature/tasks` | grande, con molte astrazioni nuove |
| Rischio | basso | medio: molti package cambiati | alto |

## Decisione: A

1. `shared/feature/projects` dipende da `shared/feature/tasks`. `feature/tasks` non dipende mai da `feature/projects`, nemmeno nei test.
2. L'ADR 0002 riceve una riga: "Unica eccezione: `feature/projects` estende `feature/tasks` (ADR 0018). Il verso opposto è vietato".
3. Ciò che le attività devono sapere dei progetti sono interfacce in `feature/tasks/domain`, implementate da `feature/projects` e collegate da Koin: `ProjectCatalog` (elenco dei progetti), `MilestoneSource` (tappe di un progetto), `ProjectTemplateStore` (scrittura di un progetto creato da modello, dentro la transazione del modello).
4. `Project`, `ProjectState`, `ProjectMilestone`, `MilestoneStatus` e `ProjectLinkKind` restano in `feature/tasks/domain`: sono il vocabolario comune.
5. Nessuna migrazione; tabelle, payload di sync, backup e testi per l'utente restano identici.

Se Matteo preferisce non avere eccezioni all'ADR 0002, si sceglie B: stessi passi, ma i tipi comuni e i composable vanno in `shared:taskkit`, da cui dipendono entrambi.

## Conseguenze

- I criteri di B4 diventano: "`feature/tasks` non dipende da `feature/projects`; nessun'altra feature dipende da un'altra feature".
- Cambiano package e import: chi ha branch aperti avrà conflitti.
- I composable e le classi usati dai progetti passano da `internal` a pubblici.

## Seguito (R2, 2026-12-04)

I payload di sync delle tabelle che scrivono solo i progetti (`project`, `project_milestone`, `project_link`, `project_event`) sono passati in `ProjectPayloads` di `feature/projects`, con lo stesso testo (fissato da `ProjectPayloadsTest`) e la stessa versione `SyncPayloads.VERSION`.

Il resto resta in `feature/tasks` per le decisioni 3 e 4, che non cambiano: `ProjectCatalog`, `MilestoneSource` e `ProjectTemplateStore`; `Project`, `ProjectState`, `ProjectMilestone`, `MilestoneStatus` e `ProjectLinkKind`; il payload di `project_tag`, scritto dal repository delle etichette; campi personalizzati e modelli, usati anche dalle attività. Spostare il vocabolario in `shared/core` non toglierebbe legami tra i due moduli: non si fa.

Le istruzioni di esecuzione (`docs/piano/B4-progetti.md`) sono state rimosse a lavoro concluso e restano nella storia di Git.
