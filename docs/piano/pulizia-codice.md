# Piano di pulizia del codice, per parti

Per chi lo esegue: un modello AI che segue istruzioni alla lettera. Per questo ogni task dice file, passi, cosa non toccare, comando di verifica e quando è finita. Se un'istruzione non torna con il codice che vedi, fermati e chiedi a Matteo: non improvvisare.

Basato sul codice di `main` a `9eb92cf` (PR #188), letto il 2026-12-04; parte P7 aggiunta il 2026-12-05 su `80bf92d` (B5 già unita, PR #189). I numeri sono conteggi statici (grep e script): nessuna build o test è stata eseguita per scrivere questo piano. Prima di ogni task verifica nel file che quanto scritto sia ancora vero.

## 1. Regole che valgono per ogni task

1. Leggi per intero `docs/REGOLE.md`. Questo piano non la sostituisce: ne applica la procedura (§1 di REGOLE) a ogni task.
2. Obiettivo di tutto il piano: stesso comportamento, codice più semplice. **Nessuna task cambia ciò che l'utente vede o i dati salvati.** Niente nuove librerie, niente nuovi moduli Gradle, niente migrazioni, niente cambi ai payload di sync o al formato del backup.
3. Una task, un branch da `main` aggiornato, una PR. Nome del branch: `refactor/<id-task>-<parola>` (esempio `refactor/p1-1-costanti-tempo`). Finita la task, ferma e aspetta l'ok di Matteo prima della successiva.
4. Prima di toccare un file controlla `git status --short --branch`. Se un file della task risulta modificato da altri e non committato, fermati.
5. Per ogni task fai nell'ordine: (a) leggi i file elencati e verifica i numeri di riga; (b) esegui il comando di verifica **prima** di modificare, per avere la base verde; (c) modifica solo quanto scritto; (d) rileggi il diff come se fosse di un altro; (e) esegui la verifica; (f) aggiorna i documenti (punto 7); (g) commit e push.
6. Se la base non è verde prima di cominciare, non è colpa tua e non è tua da sistemare: scrivi a Matteo quale test fallisce e fermati.
7. Alla fine di ogni task: voce in `docs/REGISTRO_ATTIVITA.md` e riga "Aggiornato" in `docs/STATO.md` (data e ora di Roma con `TZ=Europe/Rome date '+%Y-%m-%d %H:%M'`, e il tuo nome come autore); in questo file (o in `docs/piano/pulizia-codice.md` se è già nel repository) spunta la task con `[x] (AAAA-MM-GG, <chi>, #PR)`. Non servono manuale né changelog: nulla cambia per l'utente. Scrivilo nella PR ("nessun effetto per l'utente").
8. Commit Conventional (`refactor`, `test`, `chore`). Corpo del messaggio: cosa è cambiato e perché, file principali, controlli eseguiti con esito, cosa non eseguito. Un solo push a fine task. Prima del push: `git fetch origin main` e, se `main` è avanzato, `git merge origin/main` nel tuo branch (mai rebase, mai force push). Se il merge ha conflitti in file che non hai toccato, fermati.
9. Descrizione della PR: obiettivo, branch, file, decisioni, effetti collaterali (di solito "nessuno"), verifiche con comando ed esito, prove manuali mancanti, follow-up. Il merge lo fa Matteo.
10. Se un test fallisce: rilancia solo quel test mentre correggi. Mai disattivare, saltare o allentare un test per farlo passare. Dopo il quinto lancio dello stesso comando fermati e chiedi.
11. File di testo: UTF-8 senza BOM, fine riga LF. Non scrivere file con PowerShell (`>`, `Out-File`). Prima del commit `git diff --stat`: un file mostrato come "Bin" è un errore.
12. Non fare "di passaggio" altri miglioramenti. Se trovi altro, aggiungilo in fondo alla PR come follow-up.

### Livelli di verifica

| Livello | Quando | Comandi |
|---|---|---|
| V0 | solo documenti | `git diff --check` |
| V1 | task su un solo modulo | `./gradlew spotlessApply` poi `./gradlew spotlessCheck`, poi `./gradlew :<modulo>:desktopTest` |
| V2 | task che tocca più moduli, il DI o un file pubblico condiviso | V1 su ogni modulo toccato più `./gradlew :shared:app:desktopTest --tests '*KoinGraphTest*'` e `./gradlew :shared:app:desktopTest --tests '*ModuleBoundariesTest*'` |
| V3 | ultima verifica prima di chiedere il merge, sempre per le task con V2 | `./gradlew spotlessApply desktopTest :apps:android:assembleDebug :apps:desktop:createDistributable --max-workers=2` |

I moduli si scrivono `:shared:core`, `:shared:database`, `:shared:designsystem`, `:shared:app`, `:shared:notifications`, `:shared:sync`, `:shared:feature:tasks` (e gli altri `feature`: `projects`, `timer`, `routines`, `calendar`, `goals`, `analytics`, `search`). Se `:<modulo>:desktopTest` non esiste, cerca il nome giusto con `./gradlew :<modulo>:tasks --all`. Su Windows usa Git Bash e `./gradlew`.

Se il comando richiesto non si può eseguire (manca Android SDK, JDK sbagliato), scrivilo nella PR: "Test: non eseguito, motivo". Non scrivere mai "passato" per ciò che non hai lanciato.

## 2. Fotografia del codice (da conteggi statici)

- 547 file Kotlin di produzione, 137 file di test con 874 `@Test`. Moduli e dipendenze rispettano l'ADR 0002. Nessun `GlobalScope`, nessun `runBlocking`, nessun TODO.
- Il codice è già abbastanza pulito: i problemi sono pochi e concentrati. Non cercare problemi dove non ci sono.
- Funzioni con corpo a graffe oltre 100 righe: 39; oltre 60: 108. Quasi tutte sono `@Composable` (schermate e dialog); le altre sono `main()` del desktop e `observe()` di `SqlAnalyticsSource`.
- Duplicazioni vere: `Boolean.toLong()` privata copiata in 5 file; `LocalTime.minuteOfDay()` in 5 file (tre con tipo diverso); costanti `MS_PER_MINUTE` ×3 e `MINUTES_PER_DAY` ×2; `Hint(text)` composable in 7 file; `Card` in 5 file (3 identiche, 2 con spaziature diverse).
- Cinque ViewModel senza test: `WindowsSettingsViewModel`, `DriveBackupViewModel`, `TrashViewModel`, `GoalDetailViewModel`, `RoutineHistoryViewModel`. Classi dati senza test: `SqlPlaceRepository`, `SqlStandaloneChecklistRepository`, `SqliteTables`, `SqlDependencyBlocker`, `SqlTaskOptions`.
- `GoogleCopyViewModel` (in `shared/sync`) usa direttamente le Queries SQLDelight: è l'unico ViewModel che lo fa.
- Due stringhe italiane scritte nel codice in `TaskLinks.kt` (le altre sono già in `strings.xml`).
- Dodici `!!` in produzione fuori da `SqliteTables.kt`.
- Già fatto, da non ripetere: R0-R4 e R6 (PIANO.md): `TasksViewModel`, `GoalEvaluator`, `PlannerViewModel`, `ProjectsViewModel` già divisi; orologio e fuso già iniettati (`TimeSourcesTest` fa da guardia); impostazioni registrate dai moduli.

## 3. Zona B5

**Aggiornamento 2026-12-05:** B5 è su `main` (PR #189, `80bf92d`). La zona sotto è libera e la parte P5 può cominciare, ma solo dopo P1-P4 o con l'ok di Matteo. I numeri di riga di P5 vanno ricontrollati: B5 ha cambiato quei file. Per P1-P4 l'elenco resta utile: sono i file cambiati da poco.

B5 (campi mancanti delle attività) ha modificato, tra gli altri, questi file. Nessuna task delle parti P1-P4 li tocca. Le task che li riguardano sono nella parte P5.

- `shared/database/**/Task.sq`, `migrations/` (nuova `33.sqm`), `database/task/TaskSync.kt`, `MigrationTest.kt`
- tutto `shared/feature/tasks/.../domain/Task.kt`, `SavedTaskView.kt`
- `shared/feature/tasks/.../data/`: `SqlTaskRepository.kt`, `TaskRecurrences.kt`, `TemplatePayloads.kt`, `SqlTemplateRepository.kt`, `SavedViewStore.kt`
- `shared/feature/tasks/.../presentation/editor/` (tutta la cartella) e `presentation/tasks/` (tutta la cartella)
- `shared/feature/calendar/.../domain/planner/` (tutta la cartella), `data/SqlPlannerSource.kt`, `presentation/planner/` (tutta la cartella)
- `docs/manuale.md`, `changelog.d/`, `shared/sync/.../SyncEngineTest.kt`

Controlla prima di ogni task della parte P1-P4 che il tuo diff non includa nulla da questo elenco, salvo dove la task lo dice (`git diff --stat origin/main`).

## 4. Parti e ordine

| Parte | Contenuto | Rischio | Task |
|---|---|---|---|
| P0 | Preparazione e base verde | nullo | 1 |
| P1 | Duplicazioni e piccole pulizie meccaniche | basso | 6 |
| P2 | Test mancanti (solo test nuovi) | nullo sul prodotto | 7 |
| P3 | Divisione dei composable troppo lunghi | basso-medio | 16 |
| P4 | Piccole correzioni strutturali | medio | 3 |
| P5 | Dopo B5 | medio | 6 |
| P6 | Lasciate indietro: non per questo modello | alto | - |
| P7 | Funzioni da sviluppare, con decisioni e task (dopo la pulizia) | vario | 3 funzioni |

Fai le parti in ordine. Dentro una parte l'ordine è quello scritto.

---

## P0. Preparazione

#### P0.1 Base verde

- **Obiettivo.** Sapere cosa passa prima di cominciare.
- **Passi.** `git switch main && git pull`; `git status --short --branch` deve essere pulito; esegui V3 senza modifiche.
- **Fatto quando.** Hai annotato in una riga nella tua prima PR l'esito della base (quanti test, quanto tempo). Se qualcosa fallisce: fermati e scrivi a Matteo.
- **Rischio.** Nullo. Nessun commit.

---

## P1. Duplicazioni e piccole pulizie

#### P1.1 Costanti di tempo e `minuteOfDay` in `core` [x] (2026-12-05, Cline, #191)

- **Obiettivo.** Una sola definizione di `MS_PER_MINUTE`, `MINUTES_PER_DAY` e di `LocalTime.minuteOfDay(): Int`.
- **File.** Nuovo `shared/core/src/commonMain/kotlin/it/matteopinna/myroutines/core/time/TimeUnits.kt`. Modifiche in:
  - `shared/feature/projects/.../data/SqlProjectRepository.kt` (riga ~226, `MS_PER_MINUTE = 60_000L`)
  - `shared/feature/projects/.../data/SqlProjectDetailsRepository.kt` (~447)
  - `shared/feature/projects/.../domain/ProjectContent.kt` (~132)
  - `shared/feature/calendar/.../domain/EventMove.kt` (~57, `MINUTES_PER_DAY`)
  - `shared/feature/calendar/.../domain/TimeConflicts.kt` (~139, `minuteOfDay` privata)
  - `shared/notifications/.../domain/Reminder.kt` (~88, `minuteOfDay` pubblica) e chi la importa: `QuietHours.kt`, `AddReminderDialog.kt`, `NotificationSettingsSection.kt`
- **Passi.**
  1. Crea `TimeUnits.kt` (package `it.matteopinna.myroutines.core.time`) con `const val MS_PER_MINUTE = 60_000L`, `const val MINUTES_PER_DAY = 24 * 60` e `fun LocalTime.minuteOfDay(): Int = hour * 60 + minute`, ognuna con una riga di KDoc.
  2. In ciascun file elencato togli la definizione locale e aggiungi l'import da `core.time`. Per `Reminder.kt` togli la funzione e correggi gli import dei tre file che la usavano (`notifications.domain.minuteOfDay` diventa `core.time.minuteOfDay`).
  3. Compila: se un file non vede più il simbolo, manca solo l'import.
- **Non toccare.** `SqlGoalRepository.kt` (la sua `MS_PER_MINUTE` è `Double`), `SqlRoutineRepository.kt` e `SqlEventRepository.kt` (le loro `minuteOfDay` restituiscono `Long`), `ScheduledTheme.kt`, `GoogleEventImportSync.kt`, tutta la cartella `domain/planner/` e `PlannerStateBuilder.kt` (zona B5; ci pensa P5.5).
- **Verifica.** V2 su `:shared:core`, `:shared:feature:projects`, `:shared:feature:calendar`, `:shared:notifications`.
- **Fatto quando.** `grep -rn "fun LocalTime.minuteOfDay" shared --include=*.kt` mostra solo le copie lasciate di proposito (routines, calendar `SqlEventRepository`, `DayPlanner`, `ScheduledTheme` se presente) e quella di `core`; i test dei quattro moduli passano.
- **Rischio.** Basso. Tipo `Int` e formula sono identici.

#### P1.2 `Boolean.toLong()` in `shared/database` [x] (2026-12-05, Cline, #192)

- **Obiettivo.** Una sola funzione `Boolean.toLong()` al posto di quattro copie private.
- **File.** Nuovo `shared/database/src/commonMain/kotlin/it/matteopinna/myroutines/database/SqlValues.kt` con `fun Boolean.toLong(): Long = if (this) 1L else 0L`. Da cui togliere la copia privata: `shared/sync/.../calendar/GoogleCalendarSync.kt` (~540), `GoogleCalendarSettingsStore.kt` (~151, è dentro la classe), `shared/feature/timer/.../data/SqlPresetRepository.kt` (~146), `shared/feature/routines/.../data/SqlRoutineRepository.kt` (~215).
- **Passi.** Crea il file; in ciascun file elimina la funzione privata e aggiungi `import it.matteopinna.myroutines.database.toLong`. Compila.
- **Non toccare.** `SqlTaskRepository.kt` (zona B5, vedi P5.3).
- **Verifica.** V2 su `:shared:database`, `:shared:sync`, `:shared:feature:timer`, `:shared:feature:routines`.
- **Fatto quando.** `grep -rn "fun Boolean.toLong" shared --include=*.kt` mostra due risultati (database e `SqlTaskRepository`).
- **Rischio.** Basso. Se un modulo non vede `shared/database` il compilatore lo dice subito: in quel caso fermati e chiedi (non aggiungere dipendenze).

#### P1.3 `Hint` nel design system [x] (2026-12-05, Cline, #193, import corretto dopo)

- **Obiettivo.** Un solo composable per il testo di aiuto.
- **File.** Nuovo `shared/designsystem/src/commonMain/kotlin/it/matteopinna/myroutines/designsystem/component/Hint.kt`:
  ```kotlin
  @Composable
  fun Hint(text: String, modifier: Modifier = Modifier) {
      Text(text, modifier = modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
  ```
  Copie da togliere: `notifications/.../RemindersField.kt` (~178; questa ha `Modifier.padding(vertical = 4.dp)`: nei punti d'uso passa `modifier = Modifier.padding(vertical = 4.dp)`), `sync/.../presentation/SyncSection.kt` (~492, `internal`: la usano anche gli altri file del package, aggiungi loro l'import), `feature/goals/.../GoalEditor.kt` (~114, `internal`), `feature/calendar/.../EventEditor.kt` (~358, `internal`), `feature/tasks/.../presentation/labels/LabelsManager.kt` (~138).
- **Passi.** Crea `Hint.kt`; elimina le copie locali; compila e aggiungi gli import dove manca il simbolo. Ricontrolla a occhio che le copie eliminate fossero davvero identiche (stile `bodySmall`, colore `onSurfaceVariant`); se una differisce, passa la differenza come `modifier` o lasciala com'è.
- **Non toccare.** `DependencyEditor.kt` (zona B5, vedi P5.2) e `TemplatesManager.kt` (P5.4).
- **Verifica.** V2 su `:shared:designsystem`, `:shared:notifications`, `:shared:sync`, `:shared:feature:goals`, `:shared:feature:calendar`, `:shared:feature:tasks`.
- **Fatto quando.** Il comando `grep -rn "fun Hint(" shared --include=*.kt` mostra: `designsystem`, `DependencyEditor`, `TemplatesManager`.
- **Rischio.** Basso. Nessuna prova manuale richiesta oltre a un'occhiata a una schermata per modulo, se Matteo vuole.

#### P1.4 `SectionCard` nel design system (solo le tre uguali) [x] (2026-12-05, Cline, #194)

- **Obiettivo.** Una sola `Card` per le schermate di impostazioni, che hanno già codice identico.
- **File.** Nuovo `.../designsystem/component/SectionCard.kt`:
  ```kotlin
  @Composable
  fun SectionCard(content: @Composable () -> Unit) {
      Column(
          Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
              .background(MaterialTheme.colorScheme.surfaceContainerLow)
              .padding(AppTheme.spacing.cardPadding),
          verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sectionGap),
      ) { content() }
  }
  ```
  Sostituiscono la loro copia: `notifications/.../NotificationSettingsSection.kt` (~352), `sync/.../SyncSection.kt` (~479, `internal`: usata anche da `CalendarSection.kt`, `GoogleCopySection.kt` e altri file del package), `app/.../settings/backup/BackupSection.kt` (~194), `app/.../settings/SettingsRows.kt` (`SettingsCard`, ~41).
- **Passi.** Crea il file. Nei file elencati cancella la funzione locale e sostituisci ogni chiamata `Card {` o `SettingsCard {` con `SectionCard {`, aggiungendo l'import. Compila.
- **Non toccare.** La `Card` di `GoalDetailSections.kt` (usa `Surface` e 16.dp/10.dp) e quella di `StatisticsSections.kt` (spaziatura `item`): hanno aspetto diverso, unificarle cambierebbe lo schermo. Non unirle.
- **Verifica.** V2 su `:shared:designsystem`, `:shared:notifications`, `:shared:sync`, `:shared:app`.
- **Fatto quando.** `grep -rn "fun Card(\|fun SettingsCard(" shared --include=*.kt` mostra solo goals e analytics; i test passano.
- **Rischio.** Basso. Aspetto identico per costruzione.
- **Prova manuale (la fa Matteo).** Aprire Impostazioni > Notifiche, Sincronizzazione, Backup e controllare che i riquadri siano uguali a prima.

#### P1.5 Stringhe italiane fuori da `strings.xml` [x] (2026-12-05, Cline, #195)

- **Obiettivo.** Nessun testo per l'utente scritto nel codice.
- **File.** `shared/feature/tasks/src/commonMain/kotlin/.../presentation/editor/TaskLinks.kt` righe ~102 (`"Nuova categoria…"`) e ~118 (`"Nuova categoria"`), e `shared/feature/tasks/src/commonMain/composeResources/values/strings.xml`.
- **Passi.** La risorsa `label_new_category` ("Nuova categoria", riga ~210 di `strings.xml`) esiste già: usala per il titolo del dialog. Per la voce del menu aggiungi `label_new_category_action` = `Nuova categoria…` accanto a quella. Nel codice: `Text(stringResource(Res.string.label_new_category))` ecc., con gli import `org.jetbrains.compose.resources.stringResource` e `it.matteopinna.myroutines.feature.tasks.resources.*` come negli altri file del package.
- **Nota.** `TaskLinks.kt` sta in `editor/`, che B5 ha toccato. B5 è unita (#189): rileggi il file e fai la task normalmente; è anche P5.1, non farla due volte.

#### P1.6 Togliere i `!!` della produzione [x] (2026-12-05, Cline, #196)

- **Obiettivo.** Nessun `!!` fuori da `SqliteTables.kt` e dalla zona B5.
- **File e righe (verifica con `grep -rn '!!' shared --include=*.kt`).**
  - `notifications/.../data/NotificationCenter.kt:97`: `.filter { it.snoozedUntil!! <= now }` diventa `.filter { (it.snoozedUntil ?: return@filter false) <= now }`.
  - `feature/routines/.../domain/RoutineInsights.kt:40` e `:75` (`it.endedAt!!`): sostituisci con `mapNotNull { run -> run.endedAt?.let { run.activeTimeAt(it).inWholeMinutes... } }` mantenendo lo stesso calcolo.
  - `feature/routines/.../domain/RunReshape.kt:122` e `:131` (`stepId!!`): usa `mapNotNull { it.stepId }` e, dove serve il valore, `requireNotNull(runStep.stepId) { "passo senza stepId" }` (se il dato fosse davvero assente prima crashava: ora crasha con un messaggio chiaro, stesso comportamento).
  - `feature/projects/.../domain/ProjectContent.kt:161`, `:162` e `:163` (`plannedDate!!`, `dueDate!!` dopo un `filter`): sostituisci con `mapNotNull { item -> item.dueDate?.let { it to item } }` poi `groupBy`/`groupBy({ it.first }, { it.second })`.
  - `feature/analytics/.../data/SqlAnalyticsSource.kt:145` (`reached_at!!`) e `domain/Statistics.kt:184,192,197` (`estimateMinutes!!`, `dueDate!!`): stessa tecnica, filtra e trasforma in un solo passaggio con `mapNotNull`.
- **Non toccare.** `SqliteTables.kt` (i `!!` sono sull'API del cursore, con colonne `NOT NULL` di `sqlite_master`), `TaskRecurrences.kt:279` (zona B5).
- **Passi.** Un file alla volta, ogni volta eseguendo i test del modulo. Il risultato dei calcoli deve restare identico: se un test fallisce, hai cambiato il comportamento.
- **Verifica.** V1 su `:shared:notifications`, `:shared:feature:routines`, `:shared:feature:projects`, `:shared:feature:analytics`.
- **Casi al limite da provare.** Lista vuota, un elemento senza data, tutti senza data (ogni funzione deve restituire come prima). Se non c'è un test per il caso, aggiungilo al test esistente del file.
- **Rischio.** Basso-medio: sono righe di logica. Fai commit separati per modulo.

---

## P2. Test mancanti

Solo file di test nuovi: non toccare la produzione. Se per scrivere il test servirebbe modificare la produzione, fermati e chiedi. Modello da copiare per l'impostazione: `shared/feature/timer/src/desktopTest/kotlin/.../presentation/TimerViewModelTest.kt` (database JDBC in memoria, repository veri, `UnconfinedTestDispatcher`, stato atteso con `state.first { ... }`, `Dispatchers.setMain/resetMain` in `@BeforeTest/@AfterTest`). Nei test dei moduli la libreria grafica nativa manca: non chiamare codice che legge una risorsa di testo (`getString`); si controlla l'invio del messaggio, non il testo.

#### P2.1 `WindowsSettingsViewModelTest` [x] (2026-12-05, Claude)

- **Dove.** `shared/app/src/desktopTest/kotlin/it/matteopinna/myroutines/app/windows/WindowsSettingsViewModelTest.kt`. Il ViewModel (54 righe) dipende solo da `WindowsSettingsRepository`: scrivi un finto in memoria nel file di test.
- **Casi.** Stato iniziale `null` poi i valori; `onShortcutRecorded` valido; `onShortcutRecorded` rifiutato (`rejected` valorizzato) e poi `onRecordingStarted` lo azzera; `onShortcutRecorded` prima che le impostazioni siano caricate (nessun effetto, nessuna eccezione); `onShortcutsReset`, `onReset` azzerano `rejected`; `onStartupSelected`, `onCloseBehaviorSelected`, `onMiniWindowChanged` arrivano al repository.
- **Verifica.** V1 su `:shared:app`.
- **Rischio.** Nullo.

#### P2.2 `DriveBackupViewModelTest` [x] (2026-12-05, Claude)

- **Dove.** `shared/sync/src/desktopTest/kotlin/it/matteopinna/myroutines/sync/drive/` (cartella già esistente) o `.../presentation/`. Il ViewModel dipende da `DriveBackups` (guarda se è interfaccia o classe; se è classe chiusa, usa i test di `drive/` come modello di costruzione).
- **Casi.** `connect` ok e con consenso annullato (`SignInCancelled`: nessun messaggio di errore); `disconnect` azzera `files`; `uploadNow` aggiorna `files` solo se già mostrati; `showFiles`; `restore` consegna i byte; `busy` è vero durante l'operazione e una seconda chiamata nello stesso momento viene ignorata; un errore generico produce un messaggio e riporta `busy` a falso; la cancellazione della coroutine non produce messaggio.
- **Verifica.** V1 su `:shared:sync`.
- **Rischio.** Nullo.

#### P2.3 `RoutineHistoryViewModelTest` [x] (2026-12-05, Claude)

- **Dove.** `shared/feature/routines/src/desktopTest/kotlin/.../presentation/`. Il ViewModel sta in `RoutineHistory.kt` (235 righe, insieme a composable): leggi prima il file, poi scrivi i test sullo stato che espone (filtri, periodi, aggregati), con repository finto o database in memoria come nei test esistenti di `feature/routines`.
- **Casi.** Nessuna esecuzione; una sola; esecuzioni a cavallo della mezzanotte; esecuzioni senza fine (`endedAt` nullo); filtro che non trova nulla.
- **Verifica.** V1 su `:shared:feature:routines`.
- **Rischio.** Nullo. Se il ViewModel non è costruibile senza dipendenze pesanti, scrivi in PR cosa blocca e fermati.

#### P2.4 `GoalDetailViewModelTest`

- **Dove.** `shared/feature/goals/src/desktopTest/kotlin/.../presentation/` (182 righe, vedi `GoalDetailViewModel.kt`).
- **Casi.** Obiettivo senza voci; con voci; collegamenti; chiusura dell'obiettivo; override del cruscotto (`isOverride`); obiettivo cancellato mentre la pagina è aperta.
- **Verifica.** V1 su `:shared:feature:goals`.
- **Rischio.** Nullo.

#### P2.5 `SqlPlaceRepositoryTest` e `SqlStandaloneChecklistRepositoryTest`

- **Dove.** `shared/database/src/desktopTest/kotlin/.../database/`. Le classi sono `internal` nel modulo `database`: il test sta nello stesso modulo. Copia la costruzione del database in memoria dai test esistenti (`trash/`, `ledger/`).
- **Casi.** Creazione; modifica; cancellazione logica (soft delete) e ripristino; ordinamento; nome vuoto o duplicato (guarda cosa fa oggi la validazione e fissa quello); ogni scrittura mette la riga in `sync_outbox` nella stessa transazione.
- **Verifica.** V1 su `:shared:database`.
- **Rischio.** Nullo.

#### P2.6 `SqliteTablesTest`

- **Dove.** `shared/database/src/desktopTest/.../backup/`. `SqliteTables.kt` (243 righe) legge schema, chiavi primarie e chiavi esterne: usa un database in memoria con tabelle create nel test.
- **Casi.** Tabella senza chiave primaria; con chiave composta; con chiave esterna obbligatoria e facoltativa; `foreign_key_check` su una riga orfana; `upsert` che aggiorna solo le colonne ricevute (REGOLE §3, compatibilità delle versioni).
- **Verifica.** V1 su `:shared:database`.
- **Rischio.** Nullo. È la base per cambiare in sicurezza lo schema.

#### P2.7 `SqlDependencyBlockerTest` e `SqlTaskOptionsTest`

- **Dove.** `shared/feature/tasks/src/desktopTest/.../data/`. Sono due classi corte (44 e 23 righe): una attività bloccata da una dipendenza aperta; sbloccata quando la dipendenza si chiude; dipendenza cancellata; ciclo (se la classe lo gestisce, altrimenti non inventare: annota in PR).
- **Attenzione.** Tocca `feature/tasks` ma solo la cartella `desktopTest/.../data`, non i file di zona B5. Se B5 ha aggiunto file di test con lo stesso nome, usa un nome diverso.
- **Verifica.** V1 su `:shared:feature:tasks`.
- **Rischio.** Nullo.

---

## P3. Divisione dei composable troppo lunghi

**Ricetta unica per tutte le task di questa parte.** Una task = una funzione `@Composable`.

1. Leggi il file. Individua i blocchi: ogni `Card { ... }`, `AlertDialog(...)`, `if (xxxDialog) { ... }`, riga di editing o intestazione è un candidato. Elenca nel messaggio di commit i blocchi estratti.
2. Estrai ogni blocco in un composable `private` nello **stesso file** (se il file supera ~450 righe, in un nuovo file nella stessa cartella e `internal`). Nome: sostantivo di ciò che mostra (`NotificationQuietHoursCard`), non `Part1`.
3. I parametri sono solo ciò che il blocco legge o chiama: valori e lambda. **Non passare il ViewModel** ai composable estratti (solo il composable di ingresso lo riceve). Gli stati `remember` e `collectAsStateWithLifecycle` restano dove sono oggi, nella funzione di ingresso, e arrivano agli estratti come parametri.
4. Non cambiare: firma pubblica del composable di ingresso, ordine dei composable, `Modifier`, spaziature, testi, chiavi di `remember` e `rememberSaveable`. Se un `remember` si sposta, cambia il comportamento sulla rotazione o sul ritorno indietro: lascialo dov'è.
5. Obiettivo: la funzione di ingresso sotto 80 righe; nessun estratto oltre 80. Se un blocco da solo supera 80, estrai un secondo livello.
6. Verifica V1 sul modulo, più `V2` se tocchi `shared/app`. Non esistono test Compose: la verifica è che compili, che `spotlessCheck` passi e che il diff sia solo spostamento. **Rileggi il diff cercando che ogni riga originale compaia una volta sola** (nessuna riga persa, nessuna duplicata).
7. Prova manuale (la fa Matteo): aprire la schermata e usare ogni controllo. Scrivi nella PR il nome della schermata e della voce di `docs/QA-manuale.md` più vicina.

Rischio per tutte: basso-medio (nessun test copre l'aspetto). Per questo sono piccole e una alla volta.

Ordine: dal più semplice al più delicato.

| Task | Funzione e file | Righe | Come tagliare |
|---|---|---|---|
| P3.1 | `BackupSection`, `shared/app/.../settings/backup/BackupSection.kt` (~70) | 122 | due `SectionHeader`+`SectionCard` (backup JSON, CSV) in due composable; i due `AlertDialog` (~150, ~173) in due composable di dialog |
| P3.2 | `NotificationSettingsSection`, `shared/notifications/.../NotificationSettingsSection.kt` (~82) | 175 | le due `Card` (~101 e ~188) in `DefaultRemindersCard` e `QuietHoursCard`; i due `TimePickDialog` (~218, ~229) in un composable `NotificationDialogs` |
| P3.3 | `AddReminderDialog`, `shared/notifications/.../AddReminderDialog.kt` (~63) | 143 | corpo del dialog (~89) in `ReminderFormBody`; selettore di unità e di anchor in composable propri; `TimePickDialog` (~194) resta |
| P3.4 | `SyncSection`, `shared/sync/.../presentation/SyncSection.kt` (~116) | 182 | blocchi: account, dispositivi, solo Wi-Fi, conflitti, dialog (`confirmSignOut`, `deviceToRemove`, `linkCalendar`): un composable per blocco |
| P3.5 | `CalendarSection`, `shared/sync/.../presentation/CalendarSection.kt` (~103) | 144 | card di collegamento (~121), elenco calendari (~161), conflitti (~170), dialog di disconnessione (~225) |
| P3.6 | `RoutineEditor`, `shared/feature/routines/.../presentation/RoutineEditor.kt` (~96) | 131 | ogni `EditorCard` (~146, 156, 165, 170, 174) in un composable; intestazione e titolo (~114-145) in `EditorHeader` |
| P3.7 | `ProjectEditor`, `shared/feature/projects/.../presentation/ProjectEditor.kt` (~94) | 196 | sezioni per `ProjectSection`: un composable per sezione; i dialog (bypass, completamento padre, motivo, eliminazione, salva come modello) in `ProjectEditorDialogs` |
| P3.8 | `GoalDetail`, `shared/feature/goals/.../presentation/GoalDetail.kt` (~85) | 204 | gli stati raccolti (~92-97) restano; intestazione, `ProgressCard`, sezioni e `DetailDialog` (~99) in composable propri |
| P3.9 | `ProjectCalendarPanel`, `shared/feature/projects/.../presentation/ProjectCalendarPanel.kt` (~95) | 167 | navigazione del mese (~122-146), griglia (~148-170), elenco del giorno (~177), dialog di aggiunta evento |
| P3.10 | `RecurrenceFields`, `shared/feature/calendar/.../presentation/EventRecurrenceFields.kt` (~75) | 171 | frequenza (~83), intervallo (~102), giorni della settimana (~118), ordinale mensile (~130), posizione (~162), fine ripetizione |
| P3.11 | `ActivityDialog`, `shared/feature/timer/.../presentation/ActivityDialog.kt` (~98) | 128 | campi del modulo e gestione dell'errore (~126): `ActivityFormFields`, `ActivityErrorText`. Gli stati `remember` (~111-119) restano nella funzione di ingresso |
| P3.12 | `FocusView`, `shared/feature/timer/.../presentation/FocusView.kt` (~67) | 147 | i rami del `when` (~84) in un composable ciascuno; `notes` (~91) resta nella funzione di ingresso |
| P3.13 | `TimerScreen`, `shared/feature/timer/.../presentation/TimerScreen.kt` (~66) | 173 | i `LaunchedEffect` (~88-109) **restano** nella funzione di ingresso con lo stesso ordine; estrai solo il contenuto dell'albero UI e i dialog (`Editing`, `PresetEditing`) |
| P3.14 | `GoogleEventEditor`, `shared/feature/calendar/.../presentation/GoogleEventEditor.kt` (~101) | 129 | intestazione (~137), blocco "solo nuovo evento" (~163), invitati (`GuestAction`), dialog di conferma |
| P3.15 | `DestinationContent`, `shared/app/.../shell/DestinationContent.kt` (~43) | 164 | un solo `when (destination)` (~70): un composable privato per ogni ramo che superi 15 righe; i rami corti restano |
| P3.16 | `AppShell`, `shared/app/.../shell/AppShell.kt` (~48) | 141 | gli stati `pending*` (~59-64) e i `LaunchedEffect` **restano** nella funzione di ingresso; estrai barra, overlay (cattura, ricerca, scorciatoie) e gestione dei collegamenti. Da fare per ultima: richiede anche `KoinGraphTest` (V2) |

---

## P4. Piccole correzioni strutturali

Servono più attenzione: lascia queste a dopo che P1-P3 sono unite.

#### P4.1 `GoogleCopyViewModel` senza Queries dirette

- **Obiettivo.** Nessun ViewModel parla con SQLDelight (REGOLE §3: le scritture condivise passano da `shared/database`; oggi è l'unico caso).
- **File.** `shared/sync/src/commonMain/kotlin/.../sync/presentation/GoogleCopyViewModel.kt` (righe ~107-140: `googleCopyQueries.selectCopyRuleCategories()`, `selectCopyRuleProjects()`, `selectDevices()`, `countLiveCopies()`); il repository esistente più vicino in `shared/sync/src/commonMain/.../sync/calendar/` (cerca dove sono già usate le `googleCopyQueries`: `grep -rn googleCopyQueries shared --include=*.kt`).
- **Passi.**
  1. Se esiste già una classe di dati del modulo che legge `googleCopyQueries`, aggiungi lì quattro metodi che restituiscono `Flow` con gli stessi `asFlow().mapToList(dispatchers.io)` / `mapToOne`. Se non esiste, crea `GoogleCopyOptions` (classe, interfaccia solo se serve un finto nei test) in `sync/calendar/`, registrata in Koin nel modulo di sync come gli altri repository.
  2. Il ViewModel riceve la nuova classe al posto di `database` e chiama i metodi. Il resto del codice del ViewModel non cambia.
  3. Adegua il binding Koin (`get()` espliciti, REGOLE e PIANO.md) e i test che costruiscono il ViewModel.
- **Non toccare.** Query `.sq`, altri ViewModel.
- **Verifica.** V2 su `:shared:sync`, poi V3.
- **Fatto quando.** `grep -rn "Queries" shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/presentation` non dà risultati.
- **Rischio.** Medio (wiring Koin). `KoinGraphTest` lo protegge.

#### P4.2 `SqlAnalyticsSource.observe()` in funzioni più piccole

- **Obiettivo.** `observe()` ha 138 righe (`shared/feature/analytics/.../data/SqlAnalyticsSource.kt`, riga ~42).
- **Passi.** Individua i `combine`/`map` per fonte (attività, obiettivi, pianificazione, timer) e porta ogni mappatura in una funzione `private` che prende le righe e restituisce il modello (`mapActivities(rows)`, ecc.). Il `combine` resta in `observe()`. Nessun cambio di query, di ordine o di tipo.
- **Verifica.** V1 su `:shared:feature:analytics` (ci sono 6 file di test sul dominio: se la mappatura non è coperta, aggiungi un test con database in memoria per righe con `reached_at` nullo, lista vuota, tutte le righe fuori periodo).
- **Rischio.** Medio-basso.

#### P4.3 `main()` del desktop in funzioni

- **Obiettivo.** `main()` in `apps/desktop/src/main/kotlin/.../desktop/Main.kt` (riga ~70) ha 172 righe.
- **Passi.** Estrai nell'ordine esistente: `startContainer(dataDirectory)` (Koin), `startSupervisors(koin)`, `createHotkeys(...)`, `createWindowsIntegration(...)`, `runApplication(...)`. Ogni funzione prende e restituisce ciò che serve; l'ordine delle chiamate resta identico (l'ordine di avvio conta: `SingleInstance.acquire()` per primo, `CrashLogging.install` subito dopo Koin).
- **Verifica.** V3 (`createDistributable` deve compilare). Non esistono test per questo file.
- **Prova manuale (la fa Matteo).** Avviare l'app: finestra, tray, scorciatoia globale, secondo avvio che ripristina la finestra esistente.
- **Rischio.** Medio: nessun test. Falla solo se Matteo accetta di provare a mano.

---

## P5. Dopo il merge di B5

B5 è su `main` dal 2026-12-05: si può cominciare dopo P1-P4. Prima rileggi i file: B5 li avrà cambiati e i numeri di riga qui sotto non valgono più.

| Task | Cosa | Come |
|---|---|---|
| P5.1 | `TaskLinks.kt`, stringhe | come P1.5 |
| P5.2 | `Hint` in `DependencyEditor.kt` e `TemplatesManager.kt` | come P1.3, usando `designsystem.component.Hint` |
| P5.3 | `Boolean.toLong` e `now()` in `SqlTaskRepository.kt` | come P1.2: `import ...database.toLong` e tolta la copia privata |
| P5.4 | `TemplatesManager` (254-390), `TaskTemplateDialog` (169 righe), `ProjectTemplateDialog` (110) | ricetta di P3; sono in `feature/tasks/presentation/templates/` |
| P5.5 | `minuteOfDay` e `MINUTES_PER_DAY` in `domain/planner/DayPlanner.kt` e `presentation/planner/PlannerStateBuilder.kt` | usa `core.time.minuteOfDay` e `MINUTES_PER_DAY` di P1.1 (stesso tipo `Int`); V1 su `:shared:feature:calendar` |
| P5.6 | `TaskEditor` (274 righe), `TasksScreen`/`TaskListContent` (133 e 130), `TaskRow` (133), `TaskBoard.kt`, `PlannerScreen.kt` (604 righe) | ricetta di P3, una funzione per task; per `PlannerScreen` prima divide il file in due (`PlannerScreen.kt` e `PlannerDialogs.kt`) senza cambiare altro |

---

## P6. Lasciate indietro (non per questo modello)

Sono interventi che richiedono giudizio di progetto, un ADR o prove su dispositivi. Non assegnarli a questo modello.

- **R5, divisione di `feature/tasks`** (15 mila righe, 90 file): serve ADR 0002 aggiornato, tocca Gradle, source set e Koin. Da decidere dopo B5.
- **R7, detekt**: dipendenza nuova, aspetta l'ok di Matteo (REGOLE §3).
- **`SyncRows.kt`** (522 righe, elenca le tabelle a mano) e **`SyncPayloads.kt`** (326): ogni cambio può rompere la compatibilità di sync e di backup.
- **`GoogleCalendarSync.kt`** (589) e **`GoogleCopier.kt`** (383): logica di rete e conflitti, servono account reali per provare.
- **`SqlTimerRepository.kt`** (564) e **`SqlRunRepository.kt`** (473): scritture transazionali multi-tabella e timer multi-dispositivo (ADR 0009).
- **Classi con 15-27 parametri** (`TaskPayload`, `GoalPayload`, `TimerSessionPayload`, `CalendarEventPayload`): sono i payload di sync, il formato non si tocca.
- **Test Compose UI** (0 su 549 composable) e **test d'integrazione dei ViewModel di Trash**: richiedono un'infrastruttura di test nuova.
- **Sostituire i 20 `private fun now()`** con un'estensione di `Clock`: vantaggio minimo per il numero di file toccati. Non farlo.
- **Le `@Suppress`** rimaste (`SqlGoalRepository`, `RoutineTrigger`, ktlint sui nomi delle API Win32, cast in `SqlAnalyticsSource`) hanno un motivo (firme imposte da SQLDelight, nomi del sistema operativo): non toglierle.

---

## P7. Funzioni da sviluppare

Queste non sono pulizia: sono le funzioni ancora mancanti della specifica. Vanno **dopo** P1-P4 (e P5), una alla volta, solo quando la funzione ha un ADR accettato. Matteo ha chiesto: passi semplici, indicazioni chiare, decisioni già prese. Per questo ogni funzione ha tre cose: cosa è già deciso (con la fonte), cosa ancora no (con la risposta consigliata, che Matteo può approvare con un "ok"), e le task.

### Regole speciali per questa parte

1. **Il modello che esegue il piano non scrive ADR e non prende decisioni.** Le task "ADR" le fa un modello più capace con Matteo (REGOLE §1, fase di progettazione: si propone, ci si ferma, si aspetta l'approvazione scritta). Il modello debole parte solo con l'ADR in stato "accettato".
2. **Se una task ha un'etichetta "capace"**, non è per il modello debole: lascia la task e passa alla successiva solo se non dipende da essa, altrimenti fermati e scrivi a Matteo.
3. Ogni funzione si chiude solo quando l'utente la raggiunge dall'interfaccia (REGOLE §5). Una funzione a metà si scrive "parziale" nel registro.
4. Ogni PR di funzione aggiorna anche: `docs/manuale.md` (solo ciò che l'utente può fare), un frammento in `changelog.d/`, la voce in `docs/QA-manuale.md` (prove a carico di Matteo), `docs/requirements/implementation-map-v0.3.md`. Se tocca schema, sync o backup: test di migrazione, di sync e di backup (REGOLE §6.1), e la nota di compatibilità nella PR.
5. Migrazione: **una per task**, la prima libera. L'ultima è `33.sqm` (B5, se non è già stata usata una successiva controlla con `ls shared/database/src/commonMain/sqldelight/migrations | sort -V | tail -1`).
6. Ordine consigliato: P7.1 Google Tasks, poi P7.2 Registro ricco, poi P7.3 IA. Motivo: Google Tasks e Registro hanno decisioni già quasi complete; l'IA dipende da una verifica esterna (account OpenRouter senza carta) e dalla chiave di Matteo.

### Funzioni senza decisione: non pianificabili ora

Per queste Matteo ha deciso solo "più avanti" o "release successiva"; senza un requisito preciso un modello non può partire, e nemmeno uno capace. Restano fuori dal piano finché Matteo non risponde alla domanda indicata.

| Funzione | Cosa è deciso | Cosa manca (domanda per Matteo) |
|---|---|---|
| PIN o biometria, Privacy Center, cifratura del database (S11) | "Importante ma non prioritario" | Vuoi PIN all'apertura, biometria, o solo cifratura del database? Su Windows e su Android? Cosa succede se il PIN si dimentica (solo il ripristino da backup)? |
| Export ICS, Excel, PDF e ripristino selettivo (S13) | In release successive | Quali dati si esportano in ciascun formato (attività, eventi, registro, statistiche)? Quali librerie sono ammesse (nessuna nuova senza chiederti)? |
| Lingue inglese e spagnolo (S7) | Dopo l'italiano | Quando? Le traduzioni le scrive un modello? |
| Motore Trigger -> Azioni generale (S12) | Da progettare tutto insieme, con S9 | Quali trigger e quali azioni ci sono nella prima versione? |
| Timer a intervalli e progressivi, profili audio (§6) | Nessuna decisione trovata | Quali schemi (per esempio 40 secondi di lavoro e 20 di pausa, ripetuti)? Quanti profili audio? |
| Stima del tragitto (§8) | Serve una fonte di routing esterna | Quale servizio gratuito? Il vincolo "nessun costo" lo permette? |
| Date più anticipate, stime effettiva e rimanente (B5) | Rinviate a un ADR successivo (mappa v0.3) | Servono davvero? |
| Duplica modelli con nuove date e parametri (S6) | Priorità bassa | Quali parametri si chiedono al momento di duplicare? |
| Aggiungere un campo personalizzato dalla scheda attività (S14) | "Da valutare in futuro" | Lo vuoi? |

---

### P7.1 Google Tasks bidirezionale (B2)

**Stato delle decisioni.** Parziali. Il dettaglio tecnico è già in [B2-google-tasks.md](B2-google-tasks.md): da lì le task prendono schema, API e test. Serve prima l'ADR 0016.

**Già deciso (fonte: mappa v0.3, S2 e S3, decisioni di Matteo del 2026-12-01).**
- Google Tasks va reintegrato, bidirezionale: import e classificazione dei task, invio delle attività come task, gestione delle diverse liste. L'ADR 0013 ("rimandato") viene sostituito dal nuovo.
- Un'attività senza durata va in calendario come elemento di giornata, senza orario, e a Google Tasks; con una durata diventa un evento come oggi (con la copia su Google Calendar se è attiva). Vale anche per la conversione dall'Inbox (che apre l'editor).
- Nessun costo: la Tasks API è gratuita; le quote vanno verificate sulla documentazione ufficiale e riportate nell'ADR.

**Da decidere: la tabella dell'ADR 0016 (proposta in B2, risposta consigliata = quella scritta).** Se Matteo approva "tutto come proposto", l'ADR si scrive così:

| # | Tema | Risposta consigliata | Alternativa scartata |
|---|---|---|---|
| 1 | Quali attività vanno a Google | aperte, senza stima, in una lista abilitata; le sotto-attività seguono il padre | tutte le attività: gonfia la quota e duplica i blocchi di calendario |
| 2 | L'attività ottiene una durata | smette di essere inviata; su Google il task viene eliminato, il legame resta marcato | lasciare il task su Google: due copie in disaccordo |
| 3 | Quale lista | prima quella legata al progetto, poi quella legata alla categoria, poi la predefinita | una sola lista fissa: perde la classificazione |
| 4 | Doppioni tra dispositivi | un solo dispositivo crea i task nuovi (stessa regola di Google Calendar: "Chi copia"); i legami sono sincronizzati | tutti i dispositivi creano: Google non accetta id scelti dal client, nascerebbero doppioni |
| 5 | Conflitti | vince la modifica più recente; la versione persa resta nel legame finché non è applicata o scartata | sempre Google: perde modifiche locali |
| 6 | Eliminazioni | eliminata nell'app: delete su Google; eliminata su Google: l'attività va nel Cestino (ADR 0014) | cancellazione definitiva: perde dati |
| 7 | Campi sincronizzati | titolo, note, scadenza (solo data), completata, padre; il resto resta nell'app e Google non lo azzera mai | tutti: Google non ha ricorrenze né orari |
| 8 | Task importati da Google | restano "da confermare" in Impostazioni > Google Tasks finché l'utente non li accetta (progetto, categoria, priorità modificabili) | creazione automatica: riempie l'app di attività non volute |
| 9 | Aggiornamento | ogni 10 minuti in primo piano; in background solo Android, con la stessa regola "solo Wi-Fi" di Calendar | tempo reale: non esiste per questa API |

**Cose che solo Matteo può fare.** Abilitare la Tasks API nel progetto Google e aggiungere lo scope `https://www.googleapis.com/auth/tasks` alla schermata di consenso (`docs/setup-account.md` §3). Dopo il rilascio: nuovo consenso su ogni dispositivo e prova con un account reale.

**Task.** Ogni task = una PR. "Capace" = non per il modello debole.

| Task | Contenuto | Livello | Note |
|---|---|---|---|
| P7.1.0 | ADR 0016 con la tabella sopra, verifica delle regole dell'API sul sito Google (quota giornaliera, `due` solo data, limiti di lunghezza, un solo livello di sottotask, parametri `updatedMin`, `showDeleted`, `showHidden`, `showCompleted`), ADR 0013 segnato "sostituito" | capace | si ferma: aspetta l'approvazione di Matteo |
| P7.1.1 | Schema (B2 passo 1): migrazione, `GoogleTasks.sq` con tre tabelle, `selectForGoogleTasks`, `LOCAL_ONLY_TABLES`, `TableLabels`, test di migrazione e di backup | semplice | copia lo schema da B2, non cambiarlo |
| P7.1.2 | Regola S2 come funzione pura `googleTaskAction` e test dell'intera tabella di verità (B2 passo 2) | semplice | 7 casi scritti in B2: ognuno un test |
| P7.1.3 | Accesso ai token Android e Windows, consenso (B2 passo 3), modulo Koin | semplice | modello: `DriveTokens`, `AndroidGoogleTokens`, `DesktopDriveTokens` |
| P7.1.4 | `GoogleTasksApi` e `TaskMapping` con `MockEngine`: paginazione, 404, 412, 403 e 429 (B2 passo 4, prima metà) | media | modello: `GoogleCalendarApi` e il suo test |
| P7.1.5 | `GoogleTasksSync`: solo import (scarica, applica, nuova attività "da confermare", eliminata su Google = Cestino) | capace | tocca le scritture sulle attività e il Cestino |
| P7.1.6 | `GoogleTasksSync`: invio (INSERT, PATCH, DELETE), conflitti, regola "chi copia" | capace | rischio di doppioni tra dispositivi |
| P7.1.7 | `TasksCoordinator` e `GoogleTasksSettingsStore` | media | modello: quelli di Calendar |
| P7.1.8 | Android in background: `TasksScheduler`, `TasksWorker`, sostituzione del lavoro in coda al cambio di "solo Wi-Fi" (B2 passo 5) | media | modello: i due di Calendar |
| P7.1.9 | Impostazioni > Google Tasks: collega, liste con interruttore, legame lista-progetto/categoria, lista predefinita, Aggiorna ora, Scollega, elenco "da confermare" con Accetta e Scarta (B2 passo 6) | media | una voce nuova di `SettingsSection` |
| P7.1.10 | Documenti: manuale (§4.4 e §10), `setup-account.md`, changelog, QA, mappa | semplice | |

**Criterio finale.** Un'attività senza durata compare in Google Tasks e come elemento di giornata; con una durata diventa un blocco; le modifiche passano nei due versi; conflitti ed eliminazioni si comportano come dice l'ADR; nessuna chiamata oltre le quote gratuite. **Effetti:** una migrazione, un nuovo scope OAuth.

---

### P7.2 Registro attività più ricco (B7)

**Stato delle decisioni.** Il dettaglio tecnico è in [B7-registro.md](B7-registro.md); l'ADR 0020 non esiste ancora.

**Già deciso (fonte: spec v0.3 §5, riportata nella mappa v0.3).** Voci con quantità, qualità ed energia; attribuzione di una voce a più elementi senza doppi conteggi; import CSV e JSON.

**Da decidere: contenuto dell'ADR 0020 (risposte consigliate = quelle di B7 passo 0).**

| # | Tema | Risposta consigliata | Alternativa scartata |
|---|---|---|---|
| 1 | Quantità e unità | numero decimale facoltativo con unità libera (testo breve) | unità da un elenco fisso: troppo rigido |
| 2 | Qualità ed energia | qualità da 1 a 5, energia da 1 a 3, facoltative | scale diverse: incoerenti con il Planner (energia 1-3) |
| 3 | Attribuzione | a uno o più elementi (attività, progetto, routine, obiettivo) con peso in percentuale, somma 100 | pesi liberi: difficili da spiegare |
| 4 | Senza righe di attribuzione | valgono `task_id`, `routine_id`, `goal_id` come oggi | migrare i vecchi dati: rischio inutile |
| 5 | Totali | il totale di un periodo somma le voci, non le attribuzioni; nelle suddivisioni ogni elemento riceve `durata * peso / 100`, il resto dell'arrotondamento va al primo | altro: doppi conteggi |
| 6 | Import | un doppione è la stessa terna inizio, fine, titolo; l'import ripetuto non crea nulla la seconda volta; anteprima e conferma | import diretto senza anteprima: errori irreversibili |
| 7 | Compatibilità | una versione vecchia ignora i campi nuovi e le attribuzioni (stessa nota di B5) | |

**Task.**

| Task | Contenuto | Livello | Note |
|---|---|---|---|
| P7.2.0 | ADR 0020 con la tabella sopra | capace | si ferma: aspetta l'approvazione |
| P7.2.1 | Schema (B7 passo 1): migrazione, colonne, tabella `activity_attribution`, query, Cestino (`Purger`), `TableLabels`; test di migrazione e di backup | semplice | copia dallo schema di B7 |
| P7.2.2 | `splitDuration(durationMs, weights)` e `validAttributions`, funzioni pure con test: pesi 0, 100, somma 99, ripetuti, resti, somma sempre uguale alla durata | semplice | |
| P7.2.3 | Dati (B7 passo 2): `Attribution`, `setAttributions`, campi in `LedgerEntry` e `ActivityPayload` (`PAYLOAD_VERSION = 5`), test di sync con riga vecchia | media | modello: B5 passo 3 |
| P7.2.4 | Dominio e repository del timer: `Activity`, `ActivityDraft`, `SqlActivityRepository`, `correct` | media | |
| P7.2.5 | Interfaccia: `ActivityDetailsFields.kt` (Dettagli e Conta per), usata da `ActivityDialog` | media | se P3.11 non è fatta, falla prima: il dialog è già grande |
| P7.2.6 | Statistiche con le quote (B7 passo 4: `Share`, `Breakdown.kt`) | capace | tocca anche progetti, obiettivi, ricerca, Planner e durata appresa: nessun doppio conteggio |
| P7.2.7 | Esportazione CSV e JSON del registro | media | |
| P7.2.8 | Importazione con anteprima, doppioni e resoconto; parser CSV (virgolette, ritorni a capo, BOM, prefisso anti formula) | capace | |
| P7.2.9 | Documenti: manuale, changelog, QA, mappa | semplice | |

**Criterio finale.** Nessun doppio conteggio; l'import rilanciato non crea doppioni; esportazione e importazione di seguito restituiscono gli stessi dati. **Effetti:** una migrazione e una nuova versione del payload del registro.

---

### P7.3 Planner con IA via OpenRouter (B3 parte 2)

**Stato delle decisioni.** L'[ADR 0017](../adr/0017-planner-ai-automation.md) è accettato come quadro; la parte 2 aspetta la verifica del punto 7.

**Già deciso (ADR 0017).** Solo modelli gratuiti, lista codificata nell'app; limite 200 richieste al giorno nell'app (contatore del dispositivo, azzerato a mezzanotte locale); chiave inserita da Matteo su ogni dispositivo, mai nel repository né sincronizzata (DPAPI su Windows, Android Keystore); si inviano solo titoli e durate; interruttore spento di default con schermata di consenso; il Planner funziona sempre senza IA; ogni proposta è spiegata in italiano e applicata solo dopo conferma; due usi: piano della giornata o della settimana, classificazione dell'Inbox.

**Da decidere (non nell'ADR; risposta consigliata).**

| # | Tema | Risposta consigliata |
|---|---|---|
| 1 | Verifica "nessun costo" | prima di ogni altra cosa un modello capace verifica sul sito che OpenRouter permetta un account senza carta e che il modello scelto sia gratuito; se no, l'IA esce dal progetto e questa funzione si chiude |
| 2 | Lista dei modelli | un solo modello gratuito predefinito, scelto al momento della verifica e scritto nell'ADR; nessun menu di scelta |
| 3 | Formato della risposta | JSON con schema fisso; ogni risposta che non lo rispetta viene scartata con un messaggio, senza ritentare più di una volta |
| 4 | Contenuto della richiesta | solo titoli e durate (ADR 0017 §4); gli id sono numeri locali della richiesta, mai gli id reali |
| 5 | Tentativi e attese | timeout di 30 secondi; ogni tentativo conta nel limite giornaliero |
| 6 | Dove vive il codice | cartella `ai/` nel modulo `shared/sync` e interfaccia `PlanAdvisor` in `shared/core` (nessun modulo nuovo) |

**Task.**

| Task | Contenuto | Livello | Note |
|---|---|---|---|
| P7.3.0 | Verifica OpenRouter (punto 1) e aggiornamento di ADR 0017 con la lista del modello e i punti 2-6; approvazione di Matteo | capace | si ferma |
| P7.3.1 | `PlanAdvisor` in `shared/core` e `NoAdvisor` (restituisce vuoto), con test | semplice | |
| P7.3.2 | Contatore giornaliero in `KeyValueStore` (scope DEVICE), con orologio finto: mezzanotte, 199, 200, blocco | semplice | usa `Clock` e `ZoneProvider` iniettati (R6) |
| P7.3.3 | Validazione della risposta, funzione pura con test: formato, id esistenti, durate plausibili, voci duplicate | media | |
| P7.3.4 | `OpenRouterClient` (Ktor, già presente) con `MockEngine`: limite, risposta non valida, nessuna chiave, consenso spento (nessuna chiamata di rete) | media | |
| P7.3.5 | Custodia della chiave: Windows con DPAPI (`ai.bin`), Android con Keystore | capace | |
| P7.3.6 | Impostazioni > Planner > Assistente IA: interruttore, campo chiave mascherato, schermata di consenso, contatore delle richieste di oggi | media | |
| P7.3.7 | Proposta del piano giorno o settimana, mostrata come proposta con spiegazione | capace | |
| P7.3.8 | Classificazione delle voci dell'Inbox (tipo, progetto, priorità), mai applicata in automatico | media | |
| P7.3.9 | Documenti: manuale §4.1 e §5.2 (privacy), changelog, QA; `grep` che nessuna chiave sia nel repository | semplice | |

**Criterio finale.** Con IA spenta o senza chiave tutto funziona come oggi; con l'IA accesa nessuna proposta viene applicata senza conferma; nessun dato oltre titoli e durate esce dal dispositivo; mai oltre 200 richieste al giorno.

---

## 8. Come si ricava un nuovo elenco

Per aggiornare il piano dopo qualche settimana, con i comandi usati qui:
- File grandi: `find shared apps -name '*.kt' -path '*main*' -not -path '*/build/*' | xargs wc -l | sort -rn | head -40`
- Funzioni lunghe: cerca le `fun` con corpo a graffe e misura fino alla graffa di chiusura.
- `!!`: `grep -rn '!!' shared --include=*.kt`
- ViewModel senza test: per ogni `class *ViewModel` cerca il nome nelle cartelle `*Test`.
- Duplicati: `grep -rhoE '^\s*(private |internal )?fun [A-Za-z.<>]+' shared --include=*.kt | sort | uniq -c | sort -rn`

---

## 9. File ancora oltre le 200 righe

Richiesta di Matteo del 2026-12-05: nessun file oltre le 200 righe, divisione per responsabilità senza cambiare comportamento. Restano questi.

| Righe | File |
|---|---|
| 548 | `shared/feature/timer/src/commonMain/kotlin/it/matteopinna/myroutines/feature/timer/data/SqlTimerRepository.kt` |
| 525 | `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/calendar/GoogleCalendarSync.kt` |
| 472 | `shared/database/src/commonMain/kotlin/it/matteopinna/myroutines/database/sync/SyncRows.kt` |
| 350 | `shared/feature/timer/src/commonMain/kotlin/it/matteopinna/myroutines/feature/timer/presentation/TimerViewModel.kt` |
| 332 | `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/calendar/GoogleCopier.kt` |
| 305 | `shared/feature/calendar/src/commonMain/kotlin/it/matteopinna/myroutines/feature/calendar/presentation/GoogleEventEditorViewModel.kt` |
| 273 | `shared/feature/projects/src/commonMain/kotlin/it/matteopinna/myroutines/feature/projects/presentation/ProjectEditorViewModel.kt` |
| 271 | `shared/feature/tasks/src/commonMain/kotlin/it/matteopinna/myroutines/feature/tasks/presentation/editor/TaskEditorViewModel.kt` |
| 267 | `shared/feature/calendar/src/commonMain/kotlin/it/matteopinna/myroutines/feature/calendar/presentation/review/WeekPlanViewModel.kt` |
| 260 | `shared/feature/projects/src/commonMain/kotlin/it/matteopinna/myroutines/feature/projects/presentation/ProjectEditor.kt` |
| 252 | `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/presentation/SyncSection.kt` |
| 251 | `apps/desktop/src/main/kotlin/it/matteopinna/myroutines/desktop/Main.kt` |
| 248 | `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/engine/SyncCoordinator.kt` |
| 243 | `shared/feature/calendar/src/commonMain/kotlin/it/matteopinna/myroutines/feature/calendar/presentation/planner/PlannerViewModel.kt` |
| 234 | `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/presentation/GoogleCopyViewModel.kt` |
| 226 | `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/remote/FirestoreCloudStore.kt` |
| 224 | `shared/feature/tasks/src/commonMain/kotlin/it/matteopinna/myroutines/feature/tasks/presentation/templates/TaskTemplateDialog.kt` |
| 223 | `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/calendar/CalendarCoordinator.kt` |
| 221 | `shared/feature/timer/src/commonMain/kotlin/it/matteopinna/myroutines/feature/timer/presentation/TimerScreen.kt` |
| 213 | `shared/feature/timer/src/commonMain/kotlin/it/matteopinna/myroutines/feature/timer/presentation/FocusView.kt` |
| 211 | `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/calendar/GoogleCalendarApi.kt` |
| 209 | `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/calendar/GoogleEventImportSync.kt` |
| 208 | `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/presentation/CalendarSection.kt` |
| 207 | `shared/feature/tasks/src/commonMain/kotlin/it/matteopinna/myroutines/feature/tasks/presentation/tasks/TasksViewModel.kt` |
