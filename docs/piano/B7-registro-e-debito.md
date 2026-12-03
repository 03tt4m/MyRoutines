# B7: Registro attività più ricco, e debito tecnico

Direttive per T6 e T7 di [PIANO.md](../PIANO.md). Verificato sul codice di `main` il 2026-12-03.

Percorsi: `DB` = `shared/database/src/commonMain`, `L` = `DB/kotlin/it/matteopinna/myroutines/database/ledger`, `TM` = `shared/feature/timer/src/commonMain/kotlin/it/matteopinna/myroutines/feature/timer`, `AN` = `shared/feature/analytics/src/commonMain/kotlin/it/matteopinna/myroutines/feature/analytics`.

## B7 passo 0. ADR, poi fermarsi

`docs/adr/0020-registro-attribuzione.md` (controlla il numero), stato proposto:
- quantità e unità, qualità (1-5), energia (1-3) facoltative su una voce;
- attribuzione a uno o più elementi (`TASK`, `PROJECT`, `ROUTINE`, `GOAL`) con peso in percentuale, somma 100;
- senza righe di attribuzione valgono `task_id`, `routine_id`, `goal_id` come oggi; con righe valgono solo le righe;
- il totale di un periodo somma le voci, non le attribuzioni: nessun doppio conteggio; nelle suddivisioni ogni elemento riceve `durata * peso / 100`, con il resto dell'arrotondamento al primo;
- compatibilità: stessa nota di sync e backup di B5; una versione vecchia ignora attribuzioni e campi nuovi.

## B7 passo 1. Schema

Prima migrazione libera:

```sql
ALTER TABLE activity_entry ADD COLUMN quantity REAL;
ALTER TABLE activity_entry ADD COLUMN quantity_unit TEXT;
ALTER TABLE activity_entry ADD COLUMN quality INTEGER;
ALTER TABLE activity_entry ADD COLUMN energy INTEGER;

-- id is "<activity_id>/<target_type>/<target_id>": the same on every device.
CREATE TABLE activity_attribution (
    id TEXT NOT NULL PRIMARY KEY,
    activity_id TEXT NOT NULL REFERENCES activity_entry(id),
    target_type TEXT NOT NULL,
    target_id TEXT NOT NULL,
    weight INTEGER NOT NULL,
    created_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL,
    deleted_at INTEGER,
    version INTEGER NOT NULL DEFAULT 1
);

CREATE INDEX activity_attribution_entry ON activity_attribution(activity_id);
```

Le colonne vanno in coda a `CREATE TABLE activity_entry` in `ActivityEntry.sq`; non cambiare la query `insert` (aggiungi `setDetails`, senza nuova versione, da chiamare nella stessa transazione). Nuovo `ActivityAttribution.sq` con `selectForActivity`, `selectBetween`, `insert`, `update`, `setDeleted`. Controlla che il Cestino (`DB/.../database/trash/Purger.kt`) gestisca la nuova chiave esterna e aggiorna `app/settings/backup/TableLabels.kt`.

## B7 passo 2. Dati

In `L/ActivityLedger.kt`:

```kotlin
enum class AttributionTarget { TASK, PROJECT, ROUTINE, GOAL }

data class Attribution(val type: AttributionTarget, val targetId: String, val weight: Int)

/** Empty, or weights from 1 to 100 adding up to 100 with no repeated target. */
fun validAttributions(list: List<Attribution>): Boolean

// in LedgerEntry, in coda con default
val quantity: Double? = null, val quantityUnit: String? = null, val quality: Int? = null, val energy: Int? = null

/** Replaces the attributions of an entry; call inside the transaction of the change. */
fun setAttributions(activityId: String, list: List<Attribution>)
```

Aggiungi i quattro campi ad `ActivityPayload`, `PAYLOAD_VERSION = 5L`. Le righe di attribuzione si registrano con `outbox.record("activity_attribution", id, version, operazione, "", 1L)`.

In `TM/domain/Activity.kt` aggiungi gli stessi campi e `attributions` ad `Activity` e `ActivityDraft` (validazione: pesi validi, quantità non negativa e con unità). `TM/data/SqlActivityRepository.kt` legge e scrive; la correzione (`correct`) aggiorna anche questi campi.

## B7 passo 3. Interfaccia

`TM/presentation/ActivityDialog.kt`: sezione richiudibile "Dettagli" (quantità, unità, qualità, energia) e "Conta per": elenco di elementi scelti con percentuale, pulsante Dividi in parti uguali, Salva disattivato se la somma non è 100. Il dialogo è già grande: metti la sezione in `ActivityDetailsFields.kt`.

## B7 passo 4. Statistiche e obiettivi

- `DB/.../Analytics.sq`: query `attributionsInRange` (join con `activity_entry` per l'intervallo).
- `AN/domain/AnalyticsData.kt`: `ActivityRecord.shares: List<Share>` con `Share(project: Group?, category: Group?, taskId: String?, routineId: String?, durationMs: Long)`; vuoto = comportamento attuale.
- `AN/domain/Breakdown.kt`: le suddivisioni usano le quote; `Statistics.kt` (totali, mappa oraria, Focus) continua a usare la durata della voce.
- Funzione pura `splitDuration(durationMs: Long, weights: List<Int>): List<Long>` la cui somma è sempre `durationMs`.
- Anche chi conta il tempo di un progetto, di un'attività, di una routine o di un obiettivo deve usare le quote: `grep -rn "activity_entry" DB/sqldelight` (oggi `Task.sq`, `Project.sq`, `Goal.sq`, `Search.sq`, `Analytics.sq`) e `SqlCalendarFeed`, `SqlReviewRepository`, `TaskDurationLearner`.

## B7 passo 5. Import ed export

- Formato CSV con intestazione: `started_at,ended_at,title,duration_ms,pause_ms,outcome,notes,quantity,quantity_unit,quality,energy` (istanti ISO 8601 UTC); JSON: lista di oggetti con gli stessi nomi.
- `DB/.../database/export/ActivityExport.kt` e `ActivityImport.kt`:

```kotlin
data class ImportPreview(val toCreate: List<LedgerEntry>, val duplicates: Int, val rejected: List<RejectedRow>)
data class RejectedRow(val line: Int, val reason: String)
fun preview(text: String, format: ExchangeFormat): ImportPreview
suspend fun apply(preview: ImportPreview): Outcome<Int>
```

Doppione = stessa terna `started_at`, `ended_at`, `title` tra le voci non eliminate o dentro il file. Id nuovo per ogni voce creata, `source = MANUAL`. Il parser CSV gestisce virgolette, ritorni a capo nei campi, BOM e il prefisso anti formula di `CsvExporter`.
- Interfaccia in Impostazioni > Backup e esportazione: Importa registro, anteprima, conferma, resoconto (riusa il trasferimento file di `app/platform/FileTransfer.kt`).

## B7 test

Pesi (0, 100, somma 99, ripetuti), `splitDuration` con resti, totale invariato con voci a più elementi, import rilanciato due volte (zero creati la seconda), andata e ritorno export/import, righe corrotte, migrazione, backup, sync, Cestino.

Documenti: manuale §4.8, §4.10 e §10; `changelog.d/aggiunto-registro-ricco.md`; QA-manuale; mappa v0.3.

---

# T7. Debito tecnico

Nessun cambio di comportamento. Un commit per voce, in quest'ordine.

## 1. Test di `TimerViewModel` (388 righe, nessun test)

Nuovo `shared/feature/timer/src/desktopTest/kotlin/it/matteopinna/myroutines/feature/timer/presentation/TimerViewModelTest.kt`, con database in memoria e repository veri (`TM/data`), orologio finto, `Dispatchers.setMain`, sul modello di `RunViewModelTest` delle routine. Casi: `start` per cronometro, countdown e Pomodoro; `pause`/`resume`; `finish` scrive una voce; `discard` non la scrive; secondo avvio con conflitto e `stopActiveAndStartConflicting`; `startBreak` e `startNextPomodoro`; `finishForgottenAt` con ora prima dell'inizio e oltre la mezzanotte; `savePreset`, `deletePreset` dell'ultimo preset.

## 2. Test di `TasksViewModel` (585 righe)

`.../feature/tasks/presentation/tasks/TasksViewModelTest.kt`: `setView`, `setFilter`, `setFit`, `setGrouping`, `setLayout`; `saveCurrentView`, `applySavedView`, `deleteSavedView` con Annulla; `startSelecting`, `selectAll`, `requestBatch`, `confirmBatch`, `dismissPreview`; `shiftTimeline`, `timelineToday`; `add` con titolo vuoto.

## 3. Divisione di `TasksViewModel`

Solo dopo il punto 2 verde. Stesso package, nessun nuovo ViewModel Koin:
- `TaskListControls(listSettings, scope)`: `view`, `filter`, `fit`, filtri dei campi, raggruppamento, disposizione, posizione della timeline e relativi metodi;
- `SavedViewActions(savedViews, ids, queue, scope)`: le tre operazioni sulle viste salvate;
- `TaskSelectionController(runner: TaskBatchRunner, queue, scope)`: selezione, anteprima, conferma.

`TasksViewModel` le crea nel costruttore e inoltra i metodi pubblici: la schermata non cambia. Obiettivo: sotto 350 righe.

## 4. `GoalEvaluator.kt` (602 righe)

Sposta, senza cambiare firme pubbliche: `evaluateCompound` in `CompoundEvaluator.kt`, `evaluateOutcome` in `OutcomeEvaluator.kt`, `forecast` e `risk` in `GoalForecast.kt`, tutte `internal`. I test di `shared/feature/goals` restano identici e verdi.

## 5. Voci da chiudere nella tabella del debito di PIANO.md

- Codec delle dipendenze: `grep -rniI "legacy" shared/feature/tasks/src/commonMain` non trova formati vecchi; il codec rimasto è quello in uso (ADR 0012). Togli la voce.
- "57 TODO/FIXME": le occorrenze sono il nome dello stato `TaskState.TODO` e stringhe collegate; non risultano commenti TODO o FIXME. Ricontrolla con `grep -rnE "//.*(TODO|FIXME)" --include=*.kt shared apps` e togli la voce.
- Test del calendario (#157): `:shared:sync:desktopTest` è verde al 2026-12-03 (82 test). Togli la voce.

## Controlli

`./gradlew spotlessApply desktopTest :apps:android:assembleDebug :apps:desktop:createDistributable --max-workers=2`, con `KoinGraphTest` compreso.
