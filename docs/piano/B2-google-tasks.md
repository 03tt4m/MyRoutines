# B2: Google Tasks bidirezionale e attività senza durata

Direttive per B2 di [PIANO.md](../PIANO.md). Struttura del codice verificata su `main` il 2026-12-03. Le regole dell'API Google Tasks citate qui vanno ricontrollate sulla documentazione ufficiale prima di scrivere l'ADR: non sono state verificate in questa stesura.

Percorsi: `S` = `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync`, `DB` = `shared/database/src/commonMain`.

## Passo 0. ADR 0016, poi fermarsi

Scrivi `docs/adr/0016-google-tasks.md` (il numero è libero; segna 0013 "sostituito da 0016"). Deve fissare:
- lo scope `https://www.googleapis.com/auth/tasks` e l'accesso per dispositivo con lo stesso meccanismo di Calendar e Drive (`AndroidGoogleTokens` e `DesktopGoogleTokens` prendono già l'elenco degli scope; Windows tiene il refresh token in DPAPI, file `tasks.bin`);
- quali liste si sincronizzano, con un interruttore per lista, e il legame di una lista con un progetto o una categoria;
- la corrispondenza tra task e attività: titolo, note, scadenza solo come data, completata, un solo livello di sotto-attività; gli altri campi restano nell'app;
- la classificazione all'importazione: regole per lista (progetto, categoria, priorità proposti) e conferma dell'utente;
- i conflitti (vince l'ultima modifica, la versione persa resta da parte) e le eliminazioni coerenti con il Cestino (ADR 0014);
- i limiti: Google Tasks non ha orari né ricorrenze;
- la regola S2: un'attività senza durata va a Google Tasks e compare nel calendario come elemento di giornata; con una durata diventa un blocco o un evento come oggi, con la copia su Google Calendar se attiva; vale anche per la conversione dall'Inbox;
- le quote gratuite della Tasks API e come si resta sotto;
- le decisioni proposte nella tabella qui sotto. Verifica e riporta con il link: quota gratuita giornaliera della Tasks API; che `due` conserva solo la data; limiti di lunghezza di titolo e note; sottotask a un solo livello; parametri `updatedMin`, `showDeleted`, `showHidden`, `showCompleted`. Aspetta l'approvazione. Matteo deve abilitare la Tasks API e aggiungere lo scope (`docs/setup-account.md` §3).

Decisioni proposte:

| Tema | Proposta |
|---|---|
| Quale attività va a Google | aperta, senza stima (`estimate_minutes`, minima e massima tutte nulle), in una lista abilitata; le sotto-attività seguono il padre |
| Quando ottiene una durata | smette di essere inviata; su Google il task viene eliminato e il legame resta marcato |
| Quale lista | quella legata al progetto dell'attività, poi quella legata alla categoria, poi la lista predefinita scelta nelle impostazioni |
| Doppioni tra dispositivi | Google non accetta id scelti dal client: il legame è una tabella sincronizzata e i task nuovi li crea un solo dispositivo, con la stessa regola "Chi copia" di Google Calendar |
| Conflitti | vince la modifica più recente; la versione persa resta nel legame finché non è applicata o scartata |
| Eliminazioni | eliminata o cestinata nell'app: delete su Google; eliminata su Google: l'attività va nel Cestino |
| Campi | titolo, note, scadenza (solo data), completata, padre. Tutto il resto resta solo nell'app e non viene mai azzerato da Google |

I legami non possono stare fuori dalla sync come la cache di Calendar: due dispositivi creerebbero due task. La cache delle liste invece resta locale.

## Passo 1. Schema

Prima migrazione libera (34.sqm se B5 ha usato la 33). Nuovo file `DB/sqldelight/it/matteopinna/myroutines/database/GoogleTasks.sq` con le stesse tabelle:

```sql
-- Device-local cache of the account's task lists: out of sync and backups.
CREATE TABLE google_task_list (
    id TEXT NOT NULL PRIMARY KEY,
    title TEXT NOT NULL,
    updated_min TEXT,
    synced_at INTEGER,
    removed_at INTEGER
);

-- Synced: which list is used and what it is bound to. id is Google's list id.
CREATE TABLE google_task_binding (
    id TEXT NOT NULL PRIMARY KEY,
    enabled INTEGER NOT NULL DEFAULT 0,
    project_id TEXT,
    category_id TEXT,
    is_default INTEGER NOT NULL DEFAULT 0,
    created_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL,
    deleted_at INTEGER,
    version INTEGER NOT NULL DEFAULT 1
);

-- Synced: id is the task id. No foreign key: the link outlives the task until Google is told.
CREATE TABLE google_task_link (
    id TEXT NOT NULL PRIMARY KEY,
    list_id TEXT NOT NULL,
    google_id TEXT NOT NULL,
    etag TEXT,
    remote_updated INTEGER NOT NULL,
    pushed_version INTEGER NOT NULL,
    conflict TEXT,
    created_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL,
    deleted_at INTEGER,
    version INTEGER NOT NULL DEFAULT 1
);
```

Query minime: `selectAll`, `selectById`, `insert`, `update`, `setDeleted` per le tre tabelle; in `Task.sq` `selectForGoogleTasks` (attività con le tre stime nulle, comprese quelle cestinate che hanno un legame).

- `DB/kotlin/.../database/backup/SqliteTables.kt`: aggiungi `google_task_list` a `LOCAL_ONLY_TABLES`. Le altre due entrano da sole in sync e backup (chiave testo singola).
- `A/settings/backup/TableLabels.kt` (`shared/app`): etichette delle tabelle nuove.
- Ogni scrittura sulle tabelle sincronizzate fa `outbox.record(<nome tabella>, id, version, operazione, "", 1L)` nella stessa transazione, come `SqlPlaceRepository`.

## Passo 2. Regola S2 come funzione pura

`shared/core/src/commonMain/kotlin/it/matteopinna/myroutines/core/task/GoogleTasksRule.kt`:

```kotlin
data class TaskPlacement(val open: Boolean, val deleted: Boolean, val estimate: Int?, val estimateMin: Int?, val estimateMax: Int?)

enum class GoogleTaskAction { NONE, INSERT, PATCH, DELETE }

fun googleTaskAction(task: TaskPlacement, linked: Boolean, changed: Boolean): GoogleTaskAction
```

Tabella di verità, da coprire per intero nei test: con durata e legata = DELETE; con durata e non legata = NONE; eliminata e legata = DELETE; aperta senza durata e non legata = INSERT; legata e cambiata = PATCH (anche completata: si manda lo stato); legata e non cambiata = NONE; chiusa e non legata = NONE.

Nel calendario e nel Planner le attività con una data compaiono già come elementi di giornata (`SqlCalendarFeed`): verifica che un'attività senza durata non diventi un blocco con orario e non aggiungere altro.

## Passo 3. Accesso

- `S/tasks/TasksAccess.kt`: `internal val TASKS_SCOPES = listOf("https://www.googleapis.com/auth/tasks")`, interfaccia `TasksTokens` sul modello di `DriveTokens` (`S/drive/DriveAccess.kt`).
- `AndroidGoogleTokens` (androidMain `sync/calendar`) implementa anche `TasksTokens`; in `AndroidSyncModule`: `single<TasksTokens> { AndroidGoogleTokens(androidContext(), TASKS_SCOPES) }`.
- Desktop: `DesktopTasksTokens` come `DesktopDriveTokens`; in `DesktopSyncModule` con `DpapiSessionStore(File(dataDirectory, "tasks.bin"))`.
- Consenso: copia `PlatformCalendarConsent` per lo scope Tasks (file `.android.kt` e `.desktop.kt`).

## Passo 4. API e sync

`S/tasks/GoogleTasksApi.kt`, sul modello di `GoogleCalendarApi` (stessi `call`/`send` e stessa gestione errori). Base `https://tasks.googleapis.com/tasks/v1`:

```kotlin
internal class GoogleTasksApi(http: HttpClient, tokens: TasksTokens) {
    suspend fun lists(): List<RemoteTaskList>                       // GET users/@me/lists, paginato
    suspend fun tasks(listId: String, updatedMin: Instant?): List<RemoteTask>
    suspend fun insert(listId: String, body: JsonObject, parent: String?): RemoteTask
    suspend fun patch(listId: String, taskId: String, body: JsonObject, etag: String?): RemoteTask?  // null = 412
    suspend fun delete(listId: String, taskId: String)              // 404 = già fatto
}
```

`S/tasks/TaskMapping.kt`: funzioni pure `toBody(task)` e `fromRemote(remote)`. La scadenza si scrive come `<data>T00:00:00.000Z` e si legge prendendo i primi 10 caratteri, senza conversione di fuso.

`S/tasks/GoogleTasksSync.kt`, un passaggio:
1. aggiorna `google_task_list`;
2. per ogni lista abilitata scarica con `updatedMin` salvato (meno 5 minuti di margine);
3. applica: task sconosciuto = nuova attività (con progetto o categoria della lista) in stato "da confermare" secondo il passo 6; noto e più recente = aggiorna i soli campi mappati; `deleted` = sposta nel Cestino;
4. invia secondo `googleTaskAction`; INSERT solo se questo dispositivo è quello che copia (riusa la logica di `GoogleCopier` / `google_copy_device`);
5. salva `updated_min` solo se il passaggio è andato a buon fine.

Le scritture sulle attività passano da `shared/database` (`TaskSync.record` dopo ogni modifica); servono in `Task.sq` le query `applyRemote` (titolo, note, scadenza, stato) e l'inserimento con `insert`.

`S/tasks/TasksCoordinator.kt` e `GoogleTasksSettingsStore.kt` sul modello di quelli di Calendar (stato, `start`, `connect`, `disconnect`, `syncOnce`, intervallo 10 minuti, mutex). Alla disconnessione si svuota solo `google_task_list`; legami e attività restano.

## Passo 5. Android in background

`androidMain/.../sync/background/TasksScheduler.kt` e `TasksWorker.kt`, copie di quelli di Calendar, con `backgroundNetwork(wifiOnly)` e nomi lavoro `tasks-periodic`, `tasks-now`. Non ripetere il difetto T0.9: alla modifica di "solo Wi-Fi" il lavoro in coda va sostituito.

## Passo 6. Impostazioni

Categoria Google Tasks in `SettingsHub` (nuova voce di `SettingsSection`, titolo, descrizione, parole di ricerca). `S/presentation/TasksSection.kt` e `TasksAccountViewModel.kt`: Collega, elenco liste con interruttore, legame (Nessuno, un progetto, una categoria), lista predefinita, "Chiedi conferma per le attività importate" (acceso), Aggiorna ora, Scollega. Le attività importate in attesa di conferma si mostrano in questa schermata con Accetta (con progetto, categoria e priorità modificabili) e Scarta; finché non sono accettate non vengono create.

## Test

`shared/sync/src/desktopTest/.../tasks/GoogleTasksSyncTest.kt`, con `MockEngine` come `GoogleCalendarSyncTest`: scaricamento, paginazione, invio, 412, 404, cancellazione nei due versi, sottotask, lista disattivata, attività che ottiene una durata, secondo dispositivo che non inserisce, risposta non valida, quota esaurita (403/429): il passaggio si ferma senza perdere la coda. Test di migrazione, backup e Cestino (`Purger`) con le tabelle nuove. `KoinGraphTest`.

## Documenti

Manuale (nuova sezione in §10 e §4.4), `docs/setup-account.md`, `changelog.d/aggiunto-google-tasks.md`, QA-manuale con account reale, mappa v0.3.

## Criteri ed effetti

Un'attività senza durata compare in Google Tasks e come elemento di giornata; con una durata diventa un blocco; le modifiche passano nei due versi; conflitti e cancellazioni si comportano come dice l'ADR; nessuna chiamata oltre le quote gratuite. Effetti: nuova migrazione e nuovo scope OAuth (serve un nuovo consenso). Controlli: comando completo di REGOLE.md §6.1; la prova con account reale spetta a Matteo.
