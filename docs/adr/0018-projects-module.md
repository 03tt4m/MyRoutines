# ADR 0018: Modulo progetti separato (feature/projects)

Stato: proposto (2026-12-02, in attesa dell'ok di Matteo prima di ogni codice)

## Contesto

Oggi `shared/feature/tasks` contiene sia il dominio/repository/ViewModel delle attività sia quello dei progetti (editor progetti, lista progetti, milestone, collegamenti progetto-evento). La spec §4 e l'ADR 0002 prevedono che i progetti possano diventare un modulo a sé stante (`shared/feature/projects`), con il contratto verso le attività che resta un'interfaccia in `shared/core`.

Per l'utente non cambia nulla: progetti e attività restano visibili insieme come oggi. Non serve nessuna migrazione di schema.

## Decisione

### 1. Nuovo modulo `shared/feature/projects`

Accoglie dominio, repository, schermate e ViewModel dei progetti:
- `Project`, `ProjectDetails`, `ProjectMilestone` (domain)
- `ProjectRepository`, `ProjectDetailsRepository` (domain + implementazione SQL)
- `ProjectsViewModel`, `ProjectEditorViewModel` (presentation)
- Schermate `ProjectsScreen`, `ProjectEditor`

Il modulo dipende da `shared/database` (schema condiviso) e da `shared/core` (contratto verso le attività), seguendo la direzione app → feature → database/designsystem → core dell'ADR 0002.

### 2. Contratto verso le attività in `shared/core`

L'interfaccia che le attività espongono verso i progetti (e viceversa) viene spostata o definita in `shared/core`, così nessun modulo feature dipende da un altro modulo feature. I progetti possono leggere le attività (es. per contare quelle collegate) attraverso questo contratto, senza dipendere da `feature/tasks`.

### 3. `feature/tasks` conserva solo le attività

Dopo lo split, `shared/feature/tasks` contiene dominio, repository, schermate e ViewModel delle sole attività (e sottoattività). I riferimenti ai progetti restano tramite `project_id` sullo schema condiviso di `shared/database`.

### 4. Refactor a passi, test verdi dopo ognuno

Il refactor procede a passi piccoli, ognuno con:
- `KoinGraphTest` verde (grafo DI valido)
- `desktopTest` dei moduli toccati verde
- `spotlessCheck` verde
- compilazione desktop e Android verde

Ogni passo è su un branch dedicato e senza altre task che tocchino gli stessi file.

## Conseguenze

- Nessuna migrazione di database: lo schema condiviso (`shared/database`) resta invariato.
- Nessun cambiamento visibile all'utente.
- `KoinGraphTest` deve continuare a costruire il grafo di produzione Windows e risolvere tutte le schermate.
- Il modulo `shared/feature/projects` viene aggiunto ai moduli Gradle e al wiring Koin (`AppModule` / `CalendarModule` / `TasksModule` come appropriato).

## Stato implementazione

Nessuno: in attesa di approvazione dell'ADR da Matteo. Nessun file di produzione modificato.
