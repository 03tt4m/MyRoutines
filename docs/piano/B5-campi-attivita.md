# B5: Campi mancanti delle attività

Direttive per B5 di [PIANO.md](../PIANO.md). Verificato sul codice di `main` il 2026-12-03. Il passo 0 è fatto (#171): l'[ADR 0019](../adr/0019-campi-attivita.md) aspetta l'approvazione di Matteo.

Percorsi: `DB` = `shared/database/src/commonMain`, `T` = `shared/feature/tasks/src/commonMain/kotlin/it/matteopinna/myroutines/feature/tasks`, `C` = `shared/feature/calendar/src/commonMain/kotlin/it/matteopinna/myroutines/feature/calendar`.

## Passo 0. ADR, poi fermarsi

Scrivi `docs/adr/0019-campi-attivita.md` (controlla che il numero sia libero), stato proposto, con lo schema del passo 1 e questa nota di compatibilità: sync e backup lavorano sulle righe, colonna per colonna; una versione vecchia ignora le colonne che non conosce e, se ricarica la riga nel cloud, la manda senza i campi nuovi; sui dispositivi già aggiornati i valori locali restano (`SqliteTables.upsert` aggiorna solo le colonne ricevute), un'installazione nuova che scarica quella riga non li avrà. Aspetta l'approvazione.

## Passo 1. Migrazione

`DB/sqldelight/migrations/33.sqm`:

```sql
ALTER TABLE task ADD COLUMN start_date TEXT;
ALTER TABLE task ADD COLUMN preferred_date TEXT;
ALTER TABLE task ADD COLUMN estimate_min_minutes INTEGER;
ALTER TABLE task ADD COLUMN estimate_max_minutes INTEGER;
ALTER TABLE task ADD COLUMN opportunistic INTEGER NOT NULL DEFAULT 0;
ALTER TABLE task ADD COLUMN difficulty INTEGER;
```

In `DB/sqldelight/it/matteopinna/myroutines/database/Task.sq`:
- aggiungi le sei colonne in coda a `CREATE TABLE task`, nello stesso ordine;
- **non** cambiare `insert` né `insertOccurrence` (molti test le chiamano per posizione); aggiungi, sul modello di `setContextEnergy`:

```sql
-- Schedule and effort of a row just inserted, in the same transaction: no new version.
setSchedule:
UPDATE task SET start_date = :startDate, preferred_date = :preferredDate,
    estimate_min_minutes = :estimateMin, estimate_max_minutes = :estimateMax,
    opportunistic = :opportunistic, difficulty = :difficulty
WHERE id = :id;
```

- in `updateDetails` aggiungi le sei assegnazioni con gli stessi nomi di parametro;
- in `selectPlannable` aggiungi `t.start_date, t.preferred_date, t.estimate_min_minutes, t.estimate_max_minutes, t.opportunistic`.

## Passo 2. Dominio

In `T/domain/Task.kt`, in `Task` e `TaskDetails`, in coda e con default; aggiorna `details()`:

```kotlin
val startDate: LocalDate? = null,
val preferredDate: LocalDate? = null,
val estimateMinMinutes: Int? = null,
val estimateMaxMinutes: Int? = null,
val opportunistic: Boolean = false,
/** 1 (facile) to 5 (difficile); null when not said. */
val difficulty: Int? = null,
```

Validazione (nella funzione che oggi valida `TaskDetails`, cerca `validate(details)` in `T/data/SqlTaskRepository.kt`): `startDate <= dueDate` (`END_BEFORE_START`); `estimateMin <= estimateMax`; stime maggiori di zero; `difficulty` in 1..5. Usa i motivi di `AppError.Validation.Reason` già esistenti.

## Passo 3. Dati

- `SqlTaskRepository`: la creazione chiama `setSchedule` prima di `recordTask`; `updateDetails` passa i campi; il mapper in fondo al file li legge (`opportunistic != 0L`). Non lasciare `null` fissi come è successo con `place_id` (T0.7).
- `T/data/TaskRecurrences.kt`: accanto a `setContextEnergy` chiama `setSchedule`; `start_date` e `preferred_date` si spostano degli stessi giorni della scadenza tra modello e nuova volta.
- `T/data/TemplatePayloads.kt` e `SqlTemplateRepository.kt`: nel blueprint aggiungi i campi con default; le date diventano offset in giorni come la scadenza (`TemplateDates.offset`).
- `shared/database/.../database/task/TaskSync.kt`: aggiungi i sei campi a `TaskPayload`; `PAYLOAD_VERSION = 8L` e riga nel commento.
- Backup: nessuna modifica di codice (le colonne si leggono dallo schema). Aggiungi solo il test.

## Passo 4. Planner

`C/domain/planner/DayPlanner.kt`:

```kotlin
// in Candidate, in coda
val startDate: LocalDate? = null,
val preferredDate: LocalDate? = null,
val estimateMinMinutes: Int? = null,
val estimateMaxMinutes: Int? = null,
val opportunistic: Boolean = false,

// nel corpo di Candidate
val plannedLength: Int?
    get() = estimateMinutes
        ?: listOfNotNull(estimateMinMinutes, estimateMaxMinutes).takeIf { it.isNotEmpty() }?.average()?.roundToInt()

fun hasStartedBy(day: LocalDate): Boolean = startDate?.let { it <= day } ?: true
```

- `Reason.PREFERRED_TODAY`; in `PlannerScoring.score`, gruppo scadenze: se `preferredDate == day`, `weightedFactor(Reason.PREFERRED_TODAY, 15, weights.deadlines)`.
- In `DayPlanner.plan`: `length = candidate.plannedLength ?: availability.defaultTaskMinutes`; primo criterio di ordinamento `it.candidate.opportunistic && it.candidate.tier != PlanTier.ESSENTIAL` (false prima di true), poi quelli attuali.
- `PlannerViewModel.build` (`C/presentation/planner`): filtra `candidates` con `hasStartedBy(day)` prima del punteggio; stesso filtro in `Replanner` per il giorno proposto e nella distribuzione della settimana (`grep -rn "estimateMinutes" C` per trovare i punti che usano la durata: usano `plannedLength`).
- `C/data/SqlPlannerSource.kt`: mappa le nuove colonne.
- Testo `reason_preferred_today` = "Preferita per oggi" e ramo nella funzione che traduce `Reason` in `PlannerScreen.kt`.

## Passo 5. Interfaccia

- `T/presentation/editor/TaskEditor.kt`: nuova `EditorCard` richiudibile "Avanzate" in un file `AdvancedFields.kt`: due `DateRow` (Inizio, Giorno preferito), due campi numerici (Stima minima, Stima massima; stesso filtro cifre del campo stima), `SwitchRow` "Opportunistica" (spiegazione: "Da fare solo se avanza tempo"), selettore Difficoltà da 1 a 5 con secondo tocco per togliere.
- `T/presentation/tasks/TaskListFilters.kt` e `TasksViewModel.kt`: filtro `ScheduleFilter(opportunisticOnly: Boolean = false, notStartedOnly: Boolean = false, difficulty: Int? = null)` con chip "Opportunistiche", "Non ancora iniziate", "Difficoltà N" (solo i valori usati); si combina con gli altri filtri; entra nelle viste salvate (`T/domain/SavedTaskView.kt`, `T/data/SavedViewStore.kt`) con default per le viste vecchie.
- Testi in `strings.xml` del modulo.

## Test

- `shared/database/src/desktopTest/.../MigrationTest.kt`: `migratedTaskTableHasTheSameColumnsAsAFreshOne` resta verde; aggiungi un test che migra da 33 con una riga e la ritrova con i default.
- `SqlTaskRepositoryTest`: salva, rileggi, togli; validazioni; ricorrenza che sposta le date.
- `shared/sync` (`SyncEngineTest`): una riga remota senza le colonne nuove non azzera quelle locali.
- `BackupServiceTest`: ripristino di un backup di schema 33.
- `DayPlannerTest`: futura esclusa; preferita +15; opportunistica dopo le facoltative e mai prima di un'Essenziale; durata da minima e massima (solo una, entrambe, nessuna).

## Documenti

Manuale §4.1 e §4.4, `changelog.d/aggiunto-campi-attivita.md`, QA-manuale, mappa v0.3.

## Criteri ed effetti

La migrazione di un database alla versione 33 conserva i dati; i payload vecchi e nuovi si leggono; un backup vecchio si ripristina; nel piano nessuna attività opportunistica sta sopra una Essenziale; i filtri funzionano. Effetti: cambiano lo schema e il payload di sync, le versioni vecchie dell'app ignorano i campi nuovi. Controlli: comando completo di REGOLE.md §6.1.
