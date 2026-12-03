# B4: Progetti in un modulo separato

Direttive per T1 di [PIANO.md](../PIANO.md). [ADR 0018](../adr/0018-projects-module.md) approvato con l'alternativa A. Due PR: PR 1 = passi 1 e 2; PR 2 = passi da 3 a 6. Verificato sul codice di `main` il 2026-12-03.

Percorsi usati sotto:
- `T` = `shared/feature/tasks/src/commonMain/kotlin/it/matteopinna/myroutines/feature/tasks`
- `P` = `shared/feature/projects/src/commonMain/kotlin/it/matteopinna/myroutines/feature/projects`

Regole: un commit per passo, ognuno compila e ha i test verdi. Non cambiare logica, testi, tabelle, payload.

Prima di iniziare annota il numero di test: `./gradlew desktopTest` (al 2026-12-03: 737).

## Passo 1. Interfacce in `T/domain` (nessun file spostato)

Crea `T/domain/ProjectContracts.kt`:

```kotlin
/** What tasks need to know about projects (ADR 0018); implemented by feature/projects. */
interface ProjectCatalog {
    fun observeAll(): Flow<List<Project>>
}

interface MilestoneSource {
    fun observeMilestones(projectId: String): Flow<List<ProjectMilestone>>
}
```

Crea anche `ProjectTemplateStore`: copia le firme esatte, oggi usate da `SqlTemplateRepository`, di `insertProject` (in `SqlProjectRepository`), `insertMilestone` e `insertLinkRow` (in `SqlProjectDetailsRepository`). Sono funzioni non sospese chiamate dentro una transazione: restano tali.

Poi:
- in `T/domain/Repositories.kt`: `interface ProjectRepository : ProjectCatalog` (togli `observeAll` dal corpo), `interface ProjectDetailsRepository : MilestoneSource` (togli `observeMilestones`);
- `SqlProjectRepository` e `SqlProjectDetailsRepository` implementano `ProjectTemplateStore` (una sola classe adattatore `ProjectTemplates(projects, details)` va bene);
- `TasksViewModel`: il parametro `projects: ProjectRepository` diventa `ProjectCatalog`;
- `TaskEditorViewModel`: `projectRepository` diventa `ProjectCatalog`, `projectDetails` diventa `MilestoneSource`;
- `TemplateParts` (in `T/data/SqlTemplateRepository.kt`): `projects: SqlProjectRepository` e `details` diventano `ProjectTemplateStore`;
- `T/di/TasksModule.kt`: registra `single<ProjectCatalog> { get<SqlProjectRepository>() }`, `single<MilestoneSource> { get<SqlProjectDetailsRepository>() }`, `single<ProjectTemplateStore> { ... }`.

Controllo: `:shared:feature:tasks:desktopTest`, `KoinGraphTest`.

## Passo 2. Tipi comuni e selettore colore

- Crea `T/domain/Milestones.kt` con `ProjectMilestone`, `MilestoneStatus` (da `ProjectContent.kt`) e `ProjectLinkKind` (da `ProjectContent.kt`), senza modificarli.
- `ColorPicker` oggi sta in `T/presentation/projects` ed è usato da `T/presentation/labels/LabelsManager.kt`: trova il file con `grep -rn "fun ColorPicker" T` e spostalo in `T/presentation/common/ColorPicker.kt`.
- Controlla se `LinkedGoal`, `RoutineChoice`, `ProjectTime`, `ProjectHistoryItem`, `ProjectEntry` sono usati fuori dai file dei progetti (`grep -rn "<Nome>" T`). Se sì, restano in `tasks`; se no, si spostano al passo 4.

## Passo 3. Nuovo modulo

- `settings.gradle.kts`: `include(":shared:feature:projects")`.
- `shared/feature/projects/build.gradle.kts`: copia quello di `shared/feature/tasks`, aggiungi `implementation(projects.shared.feature.tasks)`, imposta `packageOfResClass = "it.matteopinna.myroutines.feature.projects.resources"`.
- `shared/app/build.gradle.kts`: `implementation(projects.shared.feature.projects)`.
- `docs/adr/0002-modules.md`: aggiungi la riga dell'eccezione; ADR 0018 in stato accettato.

## Passo 4. Spostamento (usa `git mv`)

| Da `T/...` | A `P/...` |
|---|---|
| `domain/ProjectContent.kt` (ciò che resta), `domain/ProjectHistory.kt`, `domain/ProjectOverview.kt` | `domain/` |
| `ProjectRepository`, `ProjectDetailsRepository` da `domain/Repositories.kt` | `domain/Repositories.kt` |
| `data/SqlProjectRepository.kt`, `data/SqlProjectDetailsRepository.kt`, `data/ProjectEvents.kt` | `data/` |
| `presentation/projects/*` (12 file) | `presentation/` |

Se `observeTime` o altri tipi restituiti da un'interfaccia rimasta in `tasks` impediscono lo spostamento di un file di dominio, lascia quel tipo in `T/domain/Milestones.kt` e annotalo nella PR.

Restano in `tasks`: `data/SyncPayloads.kt`, `data/TemplatePayloads.kt`, `data/SqlLabelRepository.kt`, `data/SqlTemplateRepository.kt`, tutto `presentation/templates` (compreso `ProjectTemplateDialog`). `ProjectFromTemplateDialog` (in `presentation/templates/TemplateDialogs.kt`) diventa pubblico.

Dopo lo spostamento compila e risolvi gli errori solo in questi modi:
1. `internal` diventa pubblico per ciò che i progetti usano da `tasks` (elenco nell'ADR 0018, più `STOP_TIMEOUT_MS`, `TaskActions`, `CustomValues`, le estensioni `label()`).
2. `SyncPayloads` e ogni altra classe `internal` usata dai repository spostati diventa pubblica; non spostarne il contenuto.
3. Le stringhe: per ogni `Res.string.x` nei file spostati, copia la voce in `shared/feature/projects/src/commonMain/composeResources/values/strings.xml`; toglila da `tasks` solo se `grep -rn "Res.string.x" T` non trova più nulla.

## Passo 5. Koin e shell

- Crea `P/di/ProjectsModule.kt` con `val projectsModule = module { ... }`: sposta da `TasksModule` le righe `ProjectEvents`, `SqlProjectDetailsRepository`, `ProjectDetailsRepository`, `ProjectCalendarLinkRepository`, `SqlProjectRepository`, `ProjectRepository`, `ProjectCatalog`, `MilestoneSource`, `ProjectTemplateStore`, `viewModelOf(::ProjectsViewModel)` e la factory di `ProjectEditorViewModel`.
- `shared/app/.../di/AppModule.kt`: aggiungi `projectsModule` accanto agli altri.
- Aggiorna gli import in `DestinationContent.kt` (`ProjectsScreen`), `app/settings/trash/TrashViewModel.kt` (`ProjectRepository`), `KoinGraphTest.kt`.

## Passo 6. Test

Sposta in `shared/feature/projects/src/{commonTest,desktopTest}`: `ProjectContentTest`, `ProjectHistoryTest`, `ProjectOverviewTest`, `SqlProjectAndLabelRepositoryTest`, `SqlProjectDetailsRepositoryTest`, `TemplatesAndFieldsTest` (usa i repository dei progetti). Copia gli helper di test che servono. Se un test di `tasks` rimasto usa un repository dei progetti, spostalo anch'esso.

## Criteri e controlli

- `grep -rn "feature.projects" shared/feature/tasks` non trova nulla.
- Nessun file `*Project*` in `T/presentation/projects`; la cartella non esiste più.
- Stesso numero di test di prima, tutti verdi.
- `./gradlew spotlessApply desktopTest :apps:android:assembleDebug :apps:desktop:createDistributable --max-workers=2`.
- Nessun file `.sq` o `.sqm` modificato.
- Manuale: invariato. Niente frammento in `changelog.d/`.
