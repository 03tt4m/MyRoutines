# ADR 0002: Struttura dei moduli

Stato: accettato (2026-11-25)

## Decisione

```text
apps/android          avvio Android, Activity, DI di piattaforma
apps/desktop          avvio Windows, finestra, percorsi dati
shared/core           ID (UUID v7), errori tipizzati, logging, dispatcher, interfacce di storage
shared/database       schema SQLDelight, driver, migrazioni, outbox della sync
shared/designsystem   tema dalle linee guida MyBudget, componenti base
shared/notifications  promemoria, motore, centro notifiche, consegna Android e Windows (ADR 0005)
shared/automation     regole di automazione, motore e schermata (ADR 0023)
shared/app            shell di navigazione, impostazioni di aspetto, wiring dei moduli
shared/feature/*      un modulo per area funzionale (dallo step 2)
build-logic           convention plugin Gradle e versioning
```

Regole:
- Un modulo feature contiene domain, data e UI della sua area. Si divide in sottomoduli solo quando cresce.
- Le dipendenze vanno in una direzione: app → feature → database/designsystem → core.
- Un modulo feature non dipende da un altro modulo feature. Se gli servono dati di un'altra area li legge dallo schema condiviso (es. `feature/timer` legge i titoli dei task da `Task.sq`), e la navigazione tra aree passa dalla shell in `shared/app`.
- Unica eccezione: `feature/projects` estende `feature/tasks` (ADR 0018). Il verso opposto è vietato.
- Questi confini li controlla `ModuleBoundariesTest` (`shared/app/src/desktopTest`) su `build.gradle.kts` e import: una dipendenza nuova tra moduli si decide qui prima di aggiungerla alla sua tabella.
- `feature/timer` contiene timer e lettura/correzione dell'Activity Ledger. La scrittura di nuove voci (`ActivityLedger`, con il payload di sync) sta in `shared/database` dal 2026-11-26, perché la usano anche le routine e poi gli obiettivi. Un modulo ledger a parte servirà solo se cresce.
- Il payload di sync delle attività (`TaskSync`) sta in `shared/database` dal 2026-11-26: lo usano il modulo attività e il Planner, che sposta i giorni pianificati dalla revisione e dalla settimana.
- `feature/routines` contiene modelli, esecuzioni e serie delle routine. Oggi le mostra tramite uno slot passato dalla shell.
- `shared/automation` è infrastruttura come `shared/notifications`, da cui dipende; le feature gli offrono le azioni con le interfacce di `shared/core/automation` e non dipendono da lui.
- `shared/notifications` è infrastruttura come `shared/database`: le feature ne dipendono e gli forniscono i loro elementi tramite `ReminderSource`. Lui non dipende da nessuna feature.
- Quando una feature ha bisogno di un giudizio calcolato da un'altra (non solo dei dati), il contratto sta in `shared/core` e l'implementazione nella feature che lo calcola, collegata da Koin. Esempio: `GoalSignals` (dal 2026-11-27), scritto dagli obiettivi e letto dal Planner per il fattore "aiuta un obiettivo a rischio" e per i blocchi degli obiettivi senza attività aperte (step 9d).
- Le impostazioni (dal 2026-12-04, R4): ogni modulo registra in Koin le proprie pagine come `SettingsPage` (contratto in `shared/designsystem`) e `SettingsHub` in `shared/app` le elenca. Restano in `app` le pagine che uniscono più moduli o sono dell'applicazione (sync, aspetto, home, Windows, backup, cestino, diagnostica, versione).
- Luoghi e checklist libere stanno in `feature/tasks` (R4), con i dati in `shared/database`. Cestino e conversione dall'Inbox restano in `shared/app` perché toccano più feature insieme.
- Il codice specifico di piattaforma sta in `androidMain`/`desktopMain`. Diventa un modulo a sé solo se è grande (widget, tray).
- Ogni dato ha un UUID v7 stabile. Le modifiche da sincronizzare entrano nella `sync_outbox` nella stessa transazione.

## Alternative scartate

I 25+ moduli suggeriti dalla spec §16: troppi per lo stato attuale. La build sarebbe più lenta e i confini non porterebbero vantaggi. La spec stessa chiede di non dividere troppo.
