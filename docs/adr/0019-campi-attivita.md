# ADR 0019: Campi mancanti delle attività

Stato: accettato da Matteo il 2026-12-04, con due precisazioni (stime e compatibilità, qui sotto). "Data più anticipata" (earliest) e stime effettiva e rimanente restano fuori e vanno in un ADR successivo.

## Contesto

La decisione di prodotto S2 stabilisce che le attività abbiano campi di pianificazione e sforzo che oggi mancano:
- data di inizio (`start_date`)
- data preferita (`preferred_date`)
- stima minima e massima di durata (`estimate_min_minutes`, `estimate_max_minutes`)
- contrassegno "opportunistica" (`opportunistic`)
- difficoltà facoltativa da 1 a 5 (`difficulty`)

Questi campi servono al Planner per decidere quando proporre un'attività e con quale durata, e all'utente per filtrare le attività per tipo e stato di inizio.

## Schema

Migrazione `33.sqm` sulla tabella `task` (database alla versione 33, passa a 34):

```sql
ALTER TABLE task ADD COLUMN start_date TEXT;
ALTER TABLE task ADD COLUMN preferred_date TEXT;
ALTER TABLE task ADD COLUMN estimate_min_minutes INTEGER;
ALTER TABLE task ADD COLUMN estimate_max_minutes INTEGER;
ALTER TABLE task ADD COLUMN opportunistic INTEGER NOT NULL DEFAULT 0;
ALTER TABLE task ADD COLUMN difficulty INTEGER;
```

Le stesse sei colonne vengono aggiunte in coda a `CREATE TABLE task` in `Task.sq`, nello stesso ordine. Gli `insert` esistenti (molti test li chiamano per posizione) non cambiano: i nuovi campi vengono scritti con una query `UPDATE` separata (`setSchedule`) nella stessa transazione di creazione, sul modello di `setContextEnergy`.

## Dominio

In `Task` e `TaskDetails` si aggiungono, in coda e con default:

```kotlin
val startDate: LocalDate? = null,
val preferredDate: LocalDate? = null,
val estimateMinMinutes: Int? = null,
val estimateMaxMinutes: Int? = null,
val opportunistic: Boolean = false,
/** 1 (facile) to 5 (difficile); null when not said. */
val difficulty: Int? = null,
```

Validazione su `TaskDetails`:
- `startDate <= dueDate` (motivo `END_BEFORE_START`)
- `estimateMinMinutes <= estimateMaxMinutes` quando entrambi presenti
- regola delle stime: `estimateMinutes` (stima fissa) ha la precedenza; minimo e massimo valgono solo quando `estimateMinutes` è vuoto, e il Planner usa la loro media. L'editor presenta un solo blocco "Stima" con due modalità, fissa o intervallo, così i tre campi non convivono valorizzati insieme
- stime maggiori di zero
- `difficulty` in 1..5 quando presente

## Sync

`TaskSync.PAYLOAD_VERSION` passa da 7 a 8 (`SyncPayloads.VERSION`, oggi 8, riguarda altre tabelle e non cambia). Il DTO `TaskSync.TaskPayload` acquisisce i sei campi, tutti opzionali. Il decode di un payload versione < 8 assegna i default (`null` per le date e le stime, `false` per opportunistic, `null` per difficulty); un payload con campi sconosciuti viene ignorato senza errore. Una versione vecchia dell'app ignora le colonne che non conosce; se ricarica la riga nel cloud, la manda senza i campi nuovi. Sui dispositivi già aggiornati i valori locali restano (`SqliteTables.upsert` aggiorna solo le colonne ricevute).

## Backup

Nessuna modifica di codice: `SqliteTables` legge le colonne dallo schema dinamicamente, quindi il backup include automaticamente le nuove colonne. Si aggiunge solo un test di ripristino su un backup di schema 33.

## Planner

Il Planner usa i nuovi campi:
- `startDate`: un'attività con inizio futuro non viene proposta prima di quel giorno (`hasStartedBy`)
- `preferredDate`: peso bonus `Reason.PREFERRED_TODAY` (+15) quando il giorno preferito è oggi
- `estimateMinMinutes` / `estimateMaxMinutes`: durata pianificata = media di min e max solo se `estimateMinutes` è vuoto
- `opportunistic`: proposta solo nei buchi liberi e mai prima di un'attività Essenziale

## Interfaccia

Nell'editor attività, sezione "Avanzate" richiudibile:
- due `DateRow` (Inizio, Giorno preferito)
- due campi numerici (Stima minima, Stima massima)
- `SwitchRow` "Opportunistica"
- selettore Difficoltà da 1 a 5

Filtri liste: "Opportunistiche", "Non ancora iniziate", "Difficoltà N".

## Conseguenze

- Nuova migrazione (33 → 34) e nuova versione del payload di sync delle attività (7 → 8)
- Compatibilità dichiarata: le versioni vecchie dell'app ignorano i campi nuovi e, se ricaricano la riga nel cloud, la mandano senza; una nuova installazione che scarica quella riga non li avrà. Prima di usare i campi si aggiornano tutti i dispositivi. In B5 si verifica che il pull dei payload v<8 assegni i default e che `ignoreUnknownKeys` sia attivo dove si decodifica
- Manuale §4.1 e §4.4; frammento `changelog.d/aggiunto-campi-attivita.md`; QA-manuale
- Nessuna migrazione dei dati esistenti: i campi sono nulli/default per le attività già create

Le istruzioni di esecuzione stavano in `docs/piano/B5-campi-attivita.md`, rimosso a lavoro concluso (PR #189): si leggono nella storia di Git.