# QA — Filone trigger/regole (ADR 0011/0012)

Stato verifiche automatiche (28/11/2026, branch `feat/step-7b-planner-routine-variants`):
- `spotlessKotlinCheck`: verde.
- Suite desktop completa (core, database, designsystem, calendar, goals, routines, tasks): verde.
- `verifySqlDelightMigration` (schema generato `databases/29.db`): verde → migrazioni 1→29 coerenti con lo schema.
- `:apps:android:assembleDebug`: APK generato (`android-debug.apk`).
- Schema: `routine.trigger_mode/trigger_conditions` (26.sqm → DB 27), `task.dependency_tree` (27.sqm → DB 28), `task_recurrence.condition` (28.sqm → DB 29).

## Checklist manuale su dispositivo

### Migrazioni (partire da un DB preesistente)
1. Installa l'APK sopra una versione precedente (DB ≤ 26) e avvia: nessuna schermata di errore, dati presenti.
2. Verifica che routine, dipendenze e ricorrenze esistenti restino intatte (nessuna perdita).
3. Controlla che una routine senza trigger segua solo la pianificazione settimanale/giornaliera.

### Routine — trigger (ADR 0011)
4. Crea una routine con trigger "Dopo le 09:00" (T): non compare prima delle 09:00, compare dopo.
5. Trigger "Profilo = RECUPERO" (P) e "Energia = BASSA" (E): comparsa condizionata.
6. Trigger "Routine completata = X" (R): compare solo dopo aver chiuso X; nessun loop su sé stessa.
7. Modalità ANY vs ALL con due condizioni.
8. Condizioni "Dove sei" (H) e "Evento in calendario" (D) in sola lettura: non crasha l'editor.

### Dipendenze annidate (ADR 0006)
9. "Trasforma in gruppi": crea un gruppo AND; aggiungi un ramo OR annidato; salva e riapri (persistente).
10. Il Planner esclude un'attività bloccata da un gruppo non soddisfatto; la riammette quando il gruppo è soddisfatto.
11. Regola "Se <attività> · <stato>": blocca/sblocca al cambio stato.
12. Regola "Se <campo> = <valore>": modifica i valori nel campo di testo (separati da virgola) e verifica il blocco.

### Ricorrenze condizionali (ADR 0012)
13. Crea una serie con condizione (es. Profilo/Configurazione) e verifica che generi solo quando la condizione è vera.
14. Serie senza condizione: comportamento invariato (genera sempre).

### Generale
15. Nessun crash aprendo Planner, editor attività, editor routine, calendario.
16. I backup/restore funzionano con lo schema 29.