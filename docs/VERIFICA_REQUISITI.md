# Verifica dei requisiti v0.3 rispetto al codice

Data: 2026-12-01. Codice: `main` a `66f5edc` (PR fino alla #143, DB 32, ultima migrazione `31.sqm`). Fonte: [spec v0.3](requirements/spec_v0.3.md) §1–§29 e appendici E–G, ADR 0001–0013, [mappa di implementazione](requirements/implementation-map-v0.3.md).

Sostituisce `VERIFICA_REQUISITI_CALENDARIO_SYNC_ACCOUNT.md` (28/11, solo §8, §17, §18), che la PR #144 rimuove. Il viaggio lì segnato come parziale ora ha luoghi e spostamenti (`31.sqm`).

## Metodo e limiti

- Verifica statica: schema SQLDelight, enum di dominio, risorse stringa, schermate e ADR. Nessuna build, nessun test eseguito, nessuna prova sui dispositivi.
- "Implementato" significa presente nel codice su `main`, non provato a mano. Le prove manuali restano in [QA-manuale.md](QA-manuale.md).
- Le voci FUTURE della spec (GitHub, Notion, Keep, Health, IA, MCP) sono "Differito" e non contano come lacune.
- Le voci "da verificare" indicano punti che la lettura statica non chiude.

Legenda: **Impl.** implementato · **Parz.** parziale · **Manca** mancante · **Diverso** implementato diversamente · **Diff.** differito per decisione o FUTURE.

## Riepilogo

| Esito | Voci |
|---|---|
| Implementato | 132 |
| Parziale | 33 |
| Mancante | 42 |
| Implementato diversamente | 5 |
| Differito | 7 |
| **Totale** | **219** |

Le funzioni "Must-have" della §26 sono tutte presenti nel codice. Le lacune stanno soprattutto in 1.x/Advanced: impostazioni avanzate (§12), sicurezza locale (§19), export e ripristino selettivo (§20), automazioni (§13), personalizzazione del Planner (§7). Nessuna lacuna tocca i vincoli non negoziabili (costo zero, local-first, offline, account facoltativo).

## Verifica per sezione

### §2 Cattura e Inbox

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Inbox con testo grezzo e sorgente | Impl. | `InboxItem.sq` (`raw_text`, `source`) |
| Conversione verso Attività | Impl. | `SqlTaskRepository` (`convertedType = TASK`) |
| Conversione verso Idea, Nota, Progetto, Evento, Routine, Obiettivo, Link | Manca | solo `TASK`; il campo `converted_type` è già generico |
| Quick Capture Android: app, widget, Impostazioni rapide, scorciatoie, condivisione | Impl. | `InboxSource`, `QuickTiles.kt`, `QuickWidgets.kt`, `QuickIntents.kt` |
| Quick Capture Windows: scorciatoia globale, tray, mini finestra, Palette | Impl. | `Shortcuts.kt` (`CAPTURE`), `MiniWindowContent.kt` |
| Cattura vocale | Manca | nessun `RecognizerIntent`; resta la dettatura della tastiera |
| Suggerimenti di classificazione | Manca | nessun parser locale; l'Appendice G lo lascia da valutare |

### §3 Attività e progetti

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Modello base: titolo, note, stato, priorità, ASAP, scadenza rigida o flessibile, pianificata, stima | Impl. | `Task.sq` |
| Date di inizio, più presto, preferita | Manca | `task` ha solo `planned_date`, `due_date`, `original_due_date` |
| Stime minima e massima, tempo rimanente | Manca | solo `estimate_minutes`; il reale viene dal Ledger |
| Sottoattività annidate | Impl. | `task.parent_id` |
| Conversione sottoattività ↔ attività | Manca | già in mappa |
| Comportamento del padre al completamento configurabile | Manca | già in mappa |
| Checklist con voci obbligatorie e riordino | Impl. | `ChecklistItem.sq` (`required`, `position`) |
| Checklist indipendenti | Impl. | `StandaloneChecklist.sq` (`30.sqm`) |
| Checklist riutilizzabili come modelli | Parz. | solo dentro i modelli di attività (`item_template`) |
| Progresso da sottoattività, checklist, quantità, %; criteri composti | Parz. | checklist e sottoattività sì; quantità, % e criteri AND/OR no |
| Stati di default | Diverso | `TaskState` non ha Inbox e Unorganized: l'Inbox è un'entità separata (`inbox_item`) |
| Stati personalizzati e transizioni | Manca | già in mappa |
| Storico degli stati | Impl. | `TaskStateChange.sq` |
| Priorità manuale separata dal punteggio, con spiegazione | Impl. | `DayPlanner`, "Perché" nel Planner |
| Livelli Essenziale, Obiettivo, Facoltativa | Impl. | `task.tier` |
| Più blocchi per attività, scadenza separata dal blocco | Impl. | `calendar_event.kind = BLOCK` con `task_id` |
| Ricorrenze: giorni, ogni N settimane, mese, anno, dal completamento, condizionali | Impl. | ADR 0006, ADR 0012, `TaskRecurrence.sq` |
| Ritardo: segnalazione, notifica, riepilogo, proposta di ripianificazione | Impl. | `OverdueSource`, `Replanner` |
| Ripianificazione automatica approvata dei ritardi | Manca | solo proposta con conferma |
| Dipendenze rigide, consigliate, condizionali; bypass con motivo; cicli | Impl. | `dependency_tree`, ADR 0012, stringhe `bypass_*` |
| Contesto ed energia | Impl. | `task.context`, `task.energy` (lista fissa) |
| Focus, difficoltà, preferenza, conseguenza, disponibilità | Manca | già in mappa |
| Luogo e luogo successivo | Impl. | `task.place_id`, `next_place_id` (`31.sqm`) |
| Viste: Tutte, Pronte, In attesa, Bloccate, raggruppamenti, Bacheca, Timeline, viste salvate | Impl. | step 2b–2h |
| Modelli e campi personalizzati (11 tipi, calcolati) | Impl. | `CustomField.sq`, `ItemTemplate.sq` |
| Modelli con regole, notifiche, criteri composti | Parz. | regole e criteri composti rimandati (STATO) |
| Progetti completi: tappe, viste, documenti, analisi, sottoprogetti | Impl. | step 5b–5e |
| Note e link a Drive senza copia | Impl. | `ProjectLink.sq` |
| Selezione multipla, azioni in blocco, Annulla | Impl. | step 19 |
| Cestino ed eliminazione definitiva | Manca | soft delete con `deleted_at`, nessuna vista Cestino né svuotamento |
| Annulla, sospendi, archivia con motivo e riattivazione | Parz. | stati `CANCELLED`, `SUSPENDED`, `ARCHIVED`; nessun motivo sulle attività |
| Attività opportunistiche | Manca | nessun contrassegno né suggerimento dedicato |

### §4 Routine

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Tipi di routine | Impl. | `RoutineKind` |
| Fasi e passi | Parz. | `routine_step.is_phase`: un livello, niente sottofasi |
| Modelli collegati con propagazione | Parz. | proposta di aggiornamento quando il modello cambia; propagazione rimandata (ADR 0010) |
| Istanza separata dal modello, storico mai riscritto | Impl. | `RoutineRun.sq`, `RoutineRunStep.sq` |
| Ripetizione ogni N giorni o settimane con eccezioni | Impl. | `RoutineSchedule`, `excluded_dates` |
| Trigger e condizioni AND/OR con prevenzione dei cicli | Impl. | ADR 0011, ADR 0012 |
| Passi obbligatori, facoltativi, consigliati | Impl. | `routine_step.requirement` |
| Passi condizionali | Manca | rimandati (mappa) |
| Varianti breve, standard, completa | Impl. | `routine_step.variants` |
| Varianti personalizzate | Manca | rimandate (mappa) |
| Esecuzione: pausa, riordino, salta, cambio variante, Salva nel modello | Impl. | step 4b |
| Durata abituale dallo storico | Impl. | step 4b |
| Serie con tolleranza e obiettivo settimanale | Impl. | `streak_grace`, `weekly_target` |
| Più metriche di serie configurabili | Parz. | una serie e un obiettivo settimanale per routine |
| Routine spontanea nel Ledger | Impl. | `ActivitySource.ROUTINE` |

### §5 Registro attività (Ledger)

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Voci con fonte, inizio e fine, pausa, esito, dispositivo | Impl. | `ActivityEntry.sq` |
| Collegamenti a task, routine, obiettivo | Parz. | uno per tipo; progetto e categoria derivati dal task |
| Attribuzione a più elementi con pesi | Manca | nessuna tabella di attribuzione |
| Sovrapposizioni configurabili, niente doppi conteggi | Parz. | statistiche sul tempo reale; nessuna scelta primaria o secondaria |
| Quantità, qualità, energia, umore | Manca | solo `interruptions` e `notes` |
| Correzioni con valori originali, motivo, dispositivo | Impl. | `ActivityCorrection.sq` |
| Piano e reale separati | Impl. | blocchi in `calendar_event`, reale in `activity_entry` |
| Import CSV/JSON con anteprima e deduplica | Manca | solo export |
| Viste: elenco, calendario, aggregazioni | Impl. | Statistiche e Registro del progetto |

### §6 Timer, Focus, Pomodoro

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Motore a timestamp persistiti | Impl. | `TimerSession.sq`, `TimerEvent.sq` |
| Cronometro, conto alla rovescia, Pomodoro | Impl. | `TimerKind` |
| Timer a intervalli, progressivi, a quantità | Manca | già in mappa |
| Un timer primario con avviso sui timer incompatibili | Impl. | ADR 0009 |
| Multi-dispositivo con comandi idempotenti | Impl. | ADR 0009, PR #62 |
| Offline e recupero dopo il riavvio | Impl. | stato persistito; `forgotten_*` per le sessioni dimenticate |
| Correzioni universali | Parz. | sulle voci del Ledger; non per singola pausa o tempo produttivo |
| Android: notifica in primo piano con controlli | Impl. | step 3 |
| Windows: tray, mini finestra, chiusura configurabile | Impl. | ADR 0005 (Windows), `WindowsSettings.kt` |
| Pomodoro configurabile, preset, straordinario | Impl. | `TimerPreset.sq`, stringa `overtime` |
| Focus con o senza timer, modalità | Impl. | `FocusMode` |
| Interruzioni con categoria e motivo | Impl. | `TimerInterruption.sq` |
| Profili audio, suoni importati, volume | Manca | solo `Chime.kt` su Windows |
| Riepilogo di sessione ed esito della fine anticipata | Impl. | `ActivityOutcome`, `pomodoro_summary` |

### §7 Planner

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Planner giornaliero e settimanale | Impl. | step 7–8 |
| Modalità di automazione e limiti di approvazione | Manca | solo proposte con conferma, cioè modalità "assistita" |
| Fattori del punteggio spiegati | Impl. | `DayPlanner` |
| Pesi del punteggio configurabili | Manca | costanti `*_POINTS` in `DayPlanner.kt` |
| Capacità e buffer configurabili | Parz. | `Availability(capacityPercent, bufferMinutes)` fissi per profilo |
| Tempo libero e recupero distinti | Parz. | profili `FREE` e `RECOVERY`; nessun blocco di tempo libero |
| Profili del giorno | Parz. | `DayProfile` fisso, niente profili personalizzati |
| Revisione della giornata e pianificazione della settimana | Impl. | step 8 |
| Sovraccarico quantificato con proposte | Impl. | `planner_overload`, `week_overload` |
| Ripianificazione con proposte | Impl. | `Replanner`, `planner_replan_*` |
| Trigger di ripianificazione | Parz. | ritardi e modifiche al calendario; non durate reali o interruzioni |
| Apprendimento dalle durate reali | Manca | solo la durata abituale delle routine |
| Luoghi e spostamenti | Impl. | `Place.sq`, `Movement.sq` |
| Suggerimenti opportunistici | Manca | vedi §3 |

### §8 Calendario e Google Calendar

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Tipi distinti: evento, blocco, buffer, viaggio | Impl. | `calendar_event.kind` |
| Selezione dei calendari, direzione, uso nel Planner | Impl. | ADR 0008, step 22 |
| Regole per categoria e progetto | Impl. | PR #84, #85 |
| Sync incrementale, cache, coda, offline | Impl. | `GoogleCalendar.sq`, step 22i |
| Regole di modifica degli eventi esterni e privacy | Impl. | step 22, default prudente (E2–E3) |
| Conflitti con gravità e alternative | Impl. | step 6b, 6c |
| Serie Google: solo questa o tutta la serie | Impl. | step 22d–22h |
| Fusi orari, DST, eventi di un giorno | Impl. | `time_zone` |
| Viste giorno, 3 giorni, settimana, mese, agenda | Impl. | `CalendarView` |
| Vista timeline o personalizzata del calendario | Parz. | timeline solo nella lista Attività |
| Presenza sugli eventi sovrapposti | Impl. | `calendar_event.presence` (`29.sqm`) |
| Disponibilità da calendario, regole, profilo, buffer | Impl. | `DayPlanner` |

### §9 Obiettivi

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Tipi: tempo, quantità, frequenza, consistenza, completamento, risultato, composto | Impl. | `GoalKind` |
| Gerarchia obiettivo, tappa, sotto-obiettivo | Parz. | un livello di sotto-obiettivi (step 9b) |
| Criteri AND/OR annidati | Diff. | rimandati (STATO) |
| Soglie minimo, obiettivo, ideale | Impl. | `minimum_value`, `target_value`, `ideal_value` |
| Bonus e massimo | Diff. | rimandati (STATO) |
| Periodi giorno, settimana, mese, anno | Impl. | `GoalPeriod`; manca il periodo personalizzato |
| Progresso dal Ledger, correzioni, storico | Impl. | `GoalEntry.sq`, `GoalEvent.sq` |
| Collegamenti per regola o modello, tappe condizionali | Diff. | rimandati (STATO) |
| Previsione, rischio, proposte | Impl. | step 9 |
| Ciclo di vita con motivo e valori originali | Impl. | `state_reason`, `original_*` |
| Dashboard personalizzabile | Impl. | step 9e, 9f |
| Integrazione con il Planner | Impl. | step 9c, 9d |

### §10 Statistiche

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Drill-down, periodi, confronti | Impl. | step 10 |
| Fatto, ipotesi, suggerimento con confidenza | Impl. | `section_insights`, nascondibili |
| Grafici, heatmap, serie | Impl. | `Report.kt`, `Charts.kt` |
| Piano contro reale, accuratezza delle stime, interruzioni | Impl. | `Statistics.kt` |
| Dashboard personalizzabile | Impl. | step 10b |
| Export CSV e JSON | Impl. | `CsvExporter.kt`, backup JSON |
| Export Excel e PDF | Manca | già in mappa |
| Gamification facoltativa | Manca | facoltativa per la spec |
| Versioni delle metriche | Manca | nessun versionamento delle formule |

### §11 UI/UX

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Navigazione adattiva e Command Palette | Impl. | step 14 |
| Home personalizzabile | Impl. | step 16, `TodayLayout` |
| Temi chiaro, scuro, sistema, AMOLED, colore principale | Impl. | `ThemeMode`, PR #123 |
| Tema programmato o personalizzato | Manca | `ThemeMode { SYSTEM, LIGHT, DARK }` |
| Densità | Impl. | step 16, PR #123 |
| Interazioni: trascinamento, swipe, menu, multiselezione, Annulla | Impl. | step 19 |
| Ricerca universale | Impl. | step 14 |
| Accessibilità | Parz. | contrasti testati; lettore di schermo da provare (QA) |
| Stati: vuoto, offline, sync, errore, conflitto | Impl. | PR #122, schermata Sync |
| Layout responsive | Impl. | PR #123 |

### §12 Impostazioni

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Hub cercabile a categorie | Impl. | PR #138 |
| Precedenze globale, dispositivo, modulo, categoria, progetto, elemento | Parz. | solo DEVICE e SHARED (`KeyValueStore`) |
| Impostazioni condivise e del dispositivo | Impl. | step 16 |
| Ripristino selettivo dei default | Parz. | per alcuni layout, non generale |
| Feature flag e ciclo di vita delle funzioni | Manca | nessun meccanismo |
| Export e versioni della configurazione | Parz. | impostazioni condivise nel backup JSON; nessun export a sé |
| Lingue italiano, inglese, spagnolo | Manca | solo `values/` in italiano |
| Formati regionali separati dalla lingua | Parz. | formato italiano fisso |
| Backup automatici con conservazione | Impl. | ADR 0004 |
| Diagnostica locale esportabile | Impl. | PR #122 |
| Privacy Center | Manca | già in mappa |
| PIN, biometria, Windows Hello, blocco automatico | Manca | già in mappa |
| Controlli della sync: Wi-Fi, frequenza, moduli | Parz. | Sincronizza ora e realtime; niente solo Wi-Fi né per modulo |
| Modalità solo locale e account facoltativo | Impl. | step 21 |

### §13 Notifiche e automazioni

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Centro notifiche con storico e filtri | Impl. | `NotificationEntry.sq` |
| Più promemoria, anticipo, posticipa | Impl. | `Reminder.sq`, `action_snooze` |
| Escalation e ripetizione | Manca | nessuna logica di escalation |
| Ore di silenzio a più fasce | Impl. | `QuietPeriod.sq` |
| Configurazione per modulo, categoria, progetto | Parz. | globale e per elemento |
| Motore Trigger → Condizioni → Azioni | Manca | il motore ADR 0012 copre trigger delle routine, dipendenze e ricorrenze, non azioni generiche |
| Integrazione con Non disturbare del sistema | Manca | nessuna |

### §14 Integrazioni

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Google Calendar come adapter isolato | Impl. | ADR 0008 |
| Google Tasks bidirezionale | Diverso | rimandato con ADR 0013; la spec lo mette in MVP+ |
| Drive come link | Impl. | `ProjectLink.sq` |
| Hub delle integrazioni | Parz. | impostazioni separate per account e Google Calendar |
| Disconnessione con revoca dei token | Impl. | `revoke` (account e Calendar) |
| GitHub, Notion, Docs, Keep | Diff. | FUTURE |
| Health Connect, Samsung Health | Diff. | FUTURE |
| IA locale e MCP | Diff. | FUTURE |

### §15–§16 Modello dati e architettura

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| UUID v7, timestamp UTC, versione, soft delete | Impl. | `UuidV7Generator.kt`, colonne comuni |
| Storico di transizioni e correzioni | Impl. | `task_state_change`, `project_event`, `goal_event`, `activity_correction` |
| Migrazioni versionate con backup | Impl. | `migrations/*.sqm`, ADR 0004 |
| DTO di sync separati e versionati | Impl. | `SyncPayloads.kt` (`payload_version`) |
| Configurazione tipizzata e versionata | Parz. | chiavi tipizzate in `SettingKeys.kt`, senza versione |
| Stack KMP, Compose, SQLDelight, Koin, Ktor | Impl. | ADR 0001 |
| Moduli suggeriti dalla spec | Diverso | moduli per feature (ADR 0002): progetti in `tasks`, Planner in `calendar`, Focus e Ledger in `timer` |
| Log locale strutturato con redazione | Impl. | PR #122 |

### §17–§18 Sync e Firebase

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Coda persistente con idempotenza, priorità, tentativi | Impl. | `SyncOutbox.sq` |
| Sync incrementale con checkpoint | Impl. | `SyncState.sq`, ADR 0007 |
| Trigger: avvio, rete, manuale, periodico, background | Impl. | step 21, 21b |
| Realtime selettivo | Impl. | step 21c |
| Merge per entità (task per campo, note, checklist per voce) | Diverso | righe intere LWW con la versione persa in `sync_conflict` (ADR 0007) |
| Riconciliazione degli eventi del timer | Impl. | ADR 0009 |
| Stato della sync, conflitti, diagnostica | Impl. | stringhe `sync_*`, `sync_conflicts_*` |
| Registro dei dispositivi e revoca | Diverso | rimozione dalla lista, non revoca vera (serve un backend fuori da Spark) |
| Sync iniziale progressiva, prima l'essenziale | Parz. | coda con priorità; nessuna fase esplicita (da verificare) |
| Quota esaurita: cloud sospeso, coda conservata | Impl. | `CloudException.QuotaExceeded` |
| Firebase Auth e Firestore REST su Spark | Impl. | step 21 |
| Cifratura end-to-end | Diff. | da valutare (STATO) |

### §19 Sicurezza e privacy

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Token in Keystore e DPAPI, nessun segreto nel codice | Impl. | step 21, 22 |
| Nessuna telemetria | Impl. | nessun SDK di analisi |
| Cifratura del database locale | Manca | nessun SQLCipher; per la spec è da valutare |

PIN, biometria e Privacy Center sono contati in §12.

### §20 Backup e portabilità

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Backup separato dalla sync | Impl. | ADR 0004 |
| Automatico, manuale, prima della migrazione e del ripristino | Impl. | stringhe `backup_kind_*` |
| Backup sul cloud facoltativo | Manca | solo file locali |
| Ripristino verificato con controlli di integrità | Impl. | stringhe `backup_reject_*` |
| Ripristino selettivo | Manca | già in mappa |

Cestino ed export Excel e PDF sono contati in §3 e §10.

### §21 Casi limite

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Operazioni atomiche, outbox nella stessa transazione | Impl. | `shared/database` |
| Timer dimenticato | Impl. | `forgotten_*` |
| Errore grave registrato con diagnostica | Impl. | PR #122 |
| Eliminazione di un progetto con anteprima e scelte | Parz. | soft delete; scelte archivia, trasferisci, scollega da verificare |
| Errori ripetuti con backoff e limiti | Impl. | `attempts`, `last_error` |
| Anomalie di orologio e fuso | Parz. | UTC ovunque; nessun rilevamento di anomalie |

### §22–§23 Android e Windows

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| Widget Oggi, Timer, Annota | Impl. | `QuickWidgets.kt` |
| Widget Focus, routine, calendario | Manca | nessuno |
| Riquadri Timer, Focus, Annota | Impl. | `QuickTiles.kt` |
| Riquadri sync e attività | Manca | nessuno |
| Scorciatoie statiche e dinamiche, condivisione | Impl. | step 17 |
| Notifiche interattive | Impl. | step 3, 12 |
| Sync in background con WorkManager | Impl. | step 21b, 22i |
| Guida per batteria e Doze | Parz. | da verificare sul dispositivo |
| Scorciatoie globali di default con rilevamento dei conflitti | Impl. | `Shortcuts.kt` (`ShortcutState.TAKEN`) |
| Avvio con il sistema e chiusura configurabili | Impl. | `StartupMode`, `CloseBehavior` |
| Mini dashboard con preset Timer, Oggi, Completa | Parz. | mini finestra di cattura e timer |
| Protocol handler e deep link dalle notifiche | Manca | nessuno |
| Istanza unica su Windows | Impl. | 0.2.0-alpha.2 |

### §24–§29 Qualità, roadmap, distribuzione

| Requisito | Esito | Riferimenti e note |
|---|---|---|
| CI su GitHub Actions nei limiti gratuiti | Impl. | trigger manuali |
| Test di dominio, database, sync, timer, Planner, grafo Koin | Impl. | test dei moduli, `KoinGraphTest` |
| ADR completi e aggiornati | Parz. | ADR 0010 ancora "proposto" pur essendo su main; due ADR numerati 0005 |
| Registro del debito tecnico | Manca | nessun documento dedicato |
| Gate di Fase 0 (Appendice F) registrati | Parz. | build e test sì; esiti per gate non registrati nel formato richiesto |
| SemVer con alpha, beta, rc | Impl. | ADR 0003 |
| APK firmato, MSI e zip portatile | Impl. | `docs/release.md` |
| Canali alpha, beta, rc, stable | Parz. | solo pre-release alpha finora |
| Scelte di disinstallazione: tieni dati, esporta, cancella tutto | Manca | nessuna |

## Scostamenti: proposta di decisione

Per ogni voce "Diverso" e per le lacune che toccano una scelta di prodotto. **Spec** vuol dire aggiornare la spec (o registrare lo scostamento in un ADR); **Codice** vuol dire pianificare una task.

| # | Scostamento | Proposta | Motivo |
|---|---|---|---|
| S1 | Sync per riga intera LWW invece di merge per campo (§17) | Spec | ADR 0007 accettato; la versione persa resta in `sync_conflict`, quindi nessun dato si perde. Merge per campo solo se l'uso reale mostra conflitti frequenti sui task. |
| S2 | Inbox entità separata invece degli stati Inbox e Unorganized (§3) | Spec | Più semplice e coerente con la §2 ("capture immediately, classify later"). |
| S3 | Google Tasks rimandato (§14, MVP+) | Spec | ADR 0013 accettato; spostarlo in 1.x nella §26. |
| S4 | Moduli diversi da quelli suggeriti (§16) | Spec | La spec li dice "proposta"; basta un rimando all'ADR 0002. |
| S5 | Revoca dei dispositivi come rimozione dalla lista (§17) | Spec | Una revoca vera richiede Cloud Functions, escluse dal vincolo Spark. |
| S6 | Modelli di attività e progetto come copie indipendenti (§3, §4) | Spec | Decisione di Matteo già presa; per le routine resta la proposta di aggiornamento (ADR 0010). |
| S7 | Lingue italiano, inglese, spagnolo (§12) contro solo italiano | Spec | Uso personale e regola di `CLAUDE.md`; le stringhe sono già in risorse, quindi la traduzione resta possibile. |
| S8 | Pesi, capacità e buffer del Planner fissi (§7) | Codice | La spec li vuole configurabili; il lavoro è contenuto (valori nelle impostazioni condivise) e utile ogni giorno. |
| S9 | Modalità di automazione del Planner (§7, E2) | Spec | Oggi tutto è assistito con conferma, che rispetta E2; le modalità automatiche aggiungono rischio senza un bisogno espresso. |
| S10 | Cestino ed eliminazione definitiva (§3, §20, E5) | Codice | Il soft delete c'è già; manca la vista per ripristinare e svuotare. Riduce il rischio di perdere dati. |
| S11 | Sicurezza locale: PIN o biometria, Privacy Center, cifratura del DB (§12, §19) | Codice, a fasi | PIN o biometria è il pezzo con più valore; la cifratura va prima valutata con un ADR (SQLCipher su Windows). |
| S12 | Motore generico Trigger → Azioni (§13) | Spec (Advanced) | Il motore ADR 0012 copre i casi usati; un motore di azioni è complesso e fuori dall'MVP. |
| S13 | Ripristino selettivo, backup su cloud, Excel e PDF (§10, §20) | Spec (1.x) | Il backup completo verificato copre il bisogno principale; il cloud su Drive richiede una valutazione delle quote. |
| S14 | Stati personalizzati delle attività (§3) | Spec (Advanced) | Toccano sync, filtri e Planner; i dieci stati di default coprono l'uso attuale. |
| S15 | ADR 0010 "proposto" pur essendo su main; due ADR 0005 | Doc | Segnare 0010 come accettato e annotare il doppio 0005. |

## Decisioni di Matteo (2026-12-01)

Lo scostamento puramente tecnico S1 (sync per riga) resta com'è, senza modifiche alla spec.

| # | Decisione | Seguito |
|---|---|---|
| S2 | L'Inbox resta un'entità separata. Convertire una voce in attività apre l'editor dell'attività da compilare. Un'attività senza durata va in calendario come un elemento di Google Tasks (in giornata, senza orario); con una durata va in calendario come evento | Task di codice; la parte "come Google Tasks" dipende da S3 |
| S4 | Moduli separati e fatti bene nel codice (progetti distinti dalle attività); nella UI le attività di progetto e quelle libere restano insieme come oggi | Refactor tecnico con ADR che aggiorna lo 0002, senza cambi visibili |
| S3 | Google Tasks va reintegrato, bidirezionale: import e classificazione dei task, attività inviate come task, gestione delle diverse liste | Nuovo ADR che sostituisce lo 0013, poi task di codice |
| S5 | Rinominare "Rimuovi dalla lista" e mostrare la data dell'ultima sincronizzazione di ogni dispositivo | Task di codice, piccola |
| S6 | Priorità bassa. Utile Duplica con nuove date e parametri; i modelli restano | Task di codice, più avanti |
| S7 | Altre lingue in una release successiva | Spec: lingue dopo l'italiano |
| S9 | Più automazione nel Planner, anche con un modello di IA via OpenRouter (limite 1000 richieste al giorno, al massimo 200 per l'app) | ADR su modelli gratuiti, privacy, chiave e limite giornaliero prima del codice |
| S10 | Cestino necessario | Task di codice, priorità alta |
| S11 | Importante ma non prioritario | Più avanti |
| S12 | Motore di regole Trigger → Azioni rimandato, da fare tutto insieme in una release successiva | Spec: release successiva, insieme a S9 |
| S13 | Backup su Google Drive; export selettivi ICS, Excel e PDF in release successive | Task di codice (Drive), poi export |
| S14 | Al posto degli stati personalizzati, i campi personalizzati (già presenti, step 5d). Aggiungere un campo direttamente dalla scheda dell'attività: da valutare in futuro | Nessuna task ora |
| S8 | Impostazioni > Planner con tre stili (Bilanciato, Prima le scadenze, Prima gli obiettivi), pesi negli Avanzate, capacità e margine modificabili per profilo del giorno | Task di codice |
| S15 | Corretto: ADR 0010 accettato, nota sul doppio 0005 | Fatto in questa PR |

## Prossimi passi

1. Aggiornare spec e mappa di implementazione con le decisioni (S2, S3, S4, S5, S7, S8, S9, S12, S13).
2. Le task di codice entrano nel registro una alla volta. Ordine proposto: Cestino (S10), Planner configurabile (S8), Inbox → editor dell'attività (S2, prima parte), dispositivi (S5), backup su Drive (S13). Poi gli ADR per Google Tasks (S3), IA nel Planner (S9) e moduli (S4).
4. Dopo il merge della PR #144, collegare questo documento da `docs/README.md`.
