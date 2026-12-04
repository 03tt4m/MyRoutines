# B6: Conversione dall'Inbox verso gli altri tipi

Direttive per T3 di [PIANO.md](../PIANO.md). Verificato sul codice di `main` il 2026-12-03. Da fare dopo B4 (i percorsi dei progetti sono quelli del nuovo modulo). Nessuna migrazione: `inbox_item.converted_type` e `converted_id` esistono già, con la query `markProcessed`.

**Stato:** completato (2026-12-04 21:59, Claude, branch `claude/project-thread-77adxw`). La bozza passa alle sezioni con `InboxConversion` (design system) invece dei parametri separati descritti nel passo 4; le note restano nelle note anche per progetti e obiettivi.

Percorsi: `T` = `shared/feature/tasks/src/commonMain/kotlin/it/matteopinna/myroutines/feature/tasks`, `A` = `shared/app/src/commonMain/kotlin/it/matteopinna/myroutines/app`.

## Comportamento

- "Trasforma in": Attività (come oggi), Progetto, Evento, Routine, Obiettivo.
- Prima riga del testo = titolo; il resto = note (o obiettivo/descrizione del tipo).
- Per i quattro tipi nuovi si apre l'editor della sezione con la bozza. La voce diventa convertita solo quando l'elemento è salvato. Chiudendo l'editor senza salvare non cambia niente.
- Dopo il salvataggio compare l'avviso con Annulla: elimina l'elemento creato e riapre la voce.

## Passo 1. Tipi comuni

`shared/core/src/commonMain/kotlin/it/matteopinna/myroutines/core/inbox/InboxDraft.kt`:

```kotlin
/** What an Inbox capture can become besides a task; the name is stored in inbox_item.converted_type. */
enum class ConversionType { PROJECT, EVENT, ROUTINE, GOAL }

data class InboxDraft(val itemId: String, val type: ConversionType, val title: String, val notes: String) {
    companion object {
        fun of(itemId: String, type: ConversionType, text: String): InboxDraft {
            val lines = text.trim().lines()
            return InboxDraft(itemId, type, lines.first().trim(), lines.drop(1).joinToString("\n").trim())
        }
    }
}
```

Controlla in `T/data/SqlInboxRepository.kt` quale stringa si scrive oggi in `converted_type` per le attività e usa lo stesso stile (nome dell'enum).

## Passo 2. Repository e ViewModel

- `InboxRepository` (`T/domain/Repositories.kt`): `suspend fun markConverted(id: String, type: ConversionType, convertedId: String): Outcome<Unit>`. In `SqlInboxRepository` usa `markProcessed` e registra la riga nell'outbox nella stessa transazione, come fa `createFromInbox`. Voce inesistente o già processata: nessuna scrittura, `Outcome.Success`.
- `InboxViewModel`: `private val _conversionEvents = Channel<InboxDraft>(Channel.UNLIMITED)`, `val conversionEvents`, `fun convertTo(item: InboxItem, type: ConversionType)`. Testo vuoto: nessun evento.
- `InboxScreen`: nuovo parametro `onConvert: (InboxDraft) -> Unit`; raccoglie `conversionEvents` come `openTaskEvents`. Il pulsante di ogni voce diventa un menu "Trasforma in" con icone Material Rounded.

## Passo 3. Shell

Completato:
- `shared/app/src/commonMain/kotlin/it/matteopinna/myroutines/app/shell/AppShell.kt`: `pendingDraft: InboxDraft?` via `rememberSaveable`; `onConvert` imposta lo stato e naviga a `PROJECTS`, `CALENDAR`, `ROUTINES` o `GOALS`.
- `shared/app/src/commonMain/kotlin/it/matteopinna/myroutines/app/shell/DestinationContent.kt`: accetta `draft: InboxDraft?`, `onDraftHandled`, `onDraftSaved`.
- `shared/app/src/commonMain/kotlin/it/matteopinna/myroutines/app/shell/InboxConversionViewModel.kt` (registrato in `AppModule.kt`): `saved(draft, createdId)` con `markConverted` + avviso Annulla; `undo(draft, createdId)` elimina l'elemento creato e riapre la voce.

Manca:
- Registrare `InboxConversionViewModel` in `AppModule.kt` (verificato già presente?) e aggiornare `KoinGraphTest`.

## Passo 4. Editor precompilati

Per ognuno la schermata riceve la bozza, apre l'editor "nuovo", chiama `onDraftHandled()`, e al primo salvataggio riuscito chiama `onDraftSaved(id)`. L'id della bozza aperta va tenuto in `rememberSaveable`, azzerato se l'editor si chiude senza salvare.

| Tipo | Schermata | Dove precompilare |
|---|---|---|
| Progetto | `ProjectsScreen` (`selected = NEW`) | `ProjectEditorViewModel`: nuovo parametro `initialName`, `initialNotes`; nel ramo `isNew` `Project(id = "", name = initialName, notes = initialNotes)` |
| Evento | `CalendarScreen` (`editing = EditorTarget("", "", "").encode()`) | `EventEditorViewModel`: parametri `initialTitle`, `initialNotes` in coda a `parametersOf` (non metterli nella stringa di `EditorTarget`: il testo può contenere `\|`). `save(scope, onSaved: () -> Unit)` deve passare l'id: cambia in `(String) -> Unit` usando l'id restituito da `events.save` (se non lo restituisce, fallo restituire) |
| Routine | `RoutinesScreen` (`selection = EDIT`) | `RoutineEditorViewModel`: `Routine(id = "", title = initialTitle, ...)` nel ramo `isNew`; note nel campo note della routine |
| Obiettivo | `GoalsScreen` (`selected = NEW; editing = true`) | `GoalEditorViewModel`: `GoalForm(title = initialTitle, ...)` |

Aggiorna le factory Koin di ogni ViewModel (`viewModel { ... }` nei rispettivi moduli) e `KoinGraphTest`.

## Passo 5. Suggerimenti locali, senza IA

`T/domain/InboxHints.kt`:

```kotlin
data class InboxHint(val type: ConversionType?, val date: LocalDate?, val time: LocalTime?, val projectId: String?)

object InboxHints {
    /** Null when nothing in [text] is recognised. type == null means "task". */
    fun suggest(text: String, projects: List<Project>, today: LocalDate): InboxHint?
}
```

Regole, senza distinzione di maiuscole, con parole intere:
- "oggi", "domani", "dopodomani";
- "lunedì" ... "domenica" (anche senza accento): il prossimo giorno con quel nome, mai oggi;
- "tra N giorni" e "tra N settimane", N da 1 a 365;
- "15/12" e "15/12/2027": data non valida ignorata; senza anno, se già passata vale l'anno dopo;
- "alle 15", "alle 15:30", "alle 9.45": ora 0-23, minuti 0-59;
- nome di un progetto aperto contenuto nel testo; se più nomi, il più lungo;
- tipo `EVENT` solo se ci sono sia data sia ora.

Il suggerimento compare come chip sotto la voce ("Proposta: Evento domani alle 15") e si applica con un tocco: apre l'editor del tipo (o crea l'attività) con data, ora o progetto compilati; aggiungi a `InboxDraft` i campi facoltativi `date`, `time`, `projectId`. Mai in automatico.

## Test

- `InboxViewModelTest`: evento con tipo e testo giusti, nessun evento con testo vuoto.
- `SqlInboxRepositoryTest` (o il test esistente dell'Inbox): `markConverted`, ripetuto due volte, `reopen`.
- `InboxHintsTest` (commonTest): almeno 14 frasi, compresi "venerdi" senza accento, "31/02", "alle 25", fine anno, nessun riconoscimento, due progetti.
- `KoinGraphTest`.

## Documenti

Manuale §3.2, `changelog.d/aggiunto-inbox-altri-tipi.md`, QA-manuale (per ogni tipo: salva, annulla, chiudi senza salvare, Indietro).
