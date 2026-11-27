# Mappa di implementazione rispetto alla specifica v0.3

Aggiornata: 2026-11-27. Riferimento di codice: `main` a `173becaad1ef3c83d70a05a1b01c5ceae5305692` (DB 14, migrazione `13.sqm`). `docs/STATO.md` è ancora arretrato (DB 13); la PR #42 aperta lo riallinea. Le PR aperte non contano come funzionalità presenti su main.

## Come leggere questo documento

La [specifica v0.3](spec_v0.3.md) è la baseline di prodotto. Le sue istruzioni agli agenti sono state trasformate in regole operative in `CLAUDE.md`; non sostituiscono le regole del repository o le decisioni tecniche già registrate. Un requisito descritto non è automaticamente implementato o validato. Per le decisioni vigenti valgono codice, ADR, stato su main e verifiche registrate.

## Copertura sintetica

| Area v0.3 | Stato osservabile | Riferimenti e note |
|---|---|---|
| Fondazioni, KMP, moduli, UI condivisa, SQLite, CI, backup | Implementati in più step su main | `docs/STATO.md`, ADR 0001–0004. Le verifiche di compatibilità reale restano distinte dai build CI. |
| Inbox, cattura rapida, attività, progetti, categorie/tag | Implementati su main | Step 2, 5, 13, 19 e step successivi; schema Inbox conserva `raw_text` e `source`. La provenienza di Share Intent, widget, tile Quick Settings e shortcut è registrata separatamente nella branch Codex; in corso. |
| Calendario interno e Planner giornaliero/settimanale | Implementati su main | Step 6–8, 19. Gli eventi Google entrano nel calendario e nel Planner dallo step 22 (#47). |
| Ricorrenze, dipendenze, ritardi | Funzioni base e step 13b implementati su main (PR #29 e #39 integrate): ricorrenze, dipendenze, riepilogo ritardi, ripianificazione proposta. Restano differite regole condizionali/composte, secondo ADR 0006 e PR #42. |
| Routine, timer, Focus, registro attività | Implementati su main | Step 3–4 e 19; la sincronizzazione timer in tempo reale fra dispositivi resta un seguito dell'ADR 0007. |
| Obiettivi e analytics | Implementati con confini espliciti | Step 9 e 9b integrati su main (PR #13 e #41): obiettivi base, consistenza, risultato misurato, insiemi con sotto-obiettivi e link per tag. Criteri composti annidati e integrazione Planner restano differiti, come precisa la PR #42. |
| Sync Android–Windows e account Google | Implementati su main | Step 21, ADR 0007; test manuali con account e dispositivi reali ancora pendenti. |
| Sync Android in background | Fatto, su main | PR Claude #40 (WorkManager, 30 min + coda piena). Resta la prova manuale su dispositivo (STATO.md, test pendenti). |
| Notifica individuale attività in ritardo | Proposta, non ancora su main | PR Codex #43 aperta; richiede prova manuale Android. |
| Quick Settings, widget, scorciatoie, tray Windows, accessibilità | Implementati in parte su main | Step 17–19 e prove manuali elencate in `docs/STATO.md`; i gate v0.3 richiedono evidenze sulle piattaforme, non solo il codice. |
| Google Calendar | Implementato su main (#47), da provare manualmente | Step 22, ADR 0008, DB 15: lettura incrementale, scrittura per calendari abilitati, privacy, Planner, conflitti. Default prudente come da E2-E3: nessun calendario modificabile finché l'utente non lo abilita. Prove con account reale pendenti. |
| Integrazioni esterne, automazioni avanzate, viste personalizzate | Incompleti o differiti | Google Tasks e integrazioni future sono fuori dal lavoro corrente. |

## Scostamenti o decisioni già implementate da preservare

- **Sync e merge per riga:** l'ADR 0007 e lo step 21 su main adottano documenti/righe interi con merge last-write-wins e conservazione della versione perdente in `sync_conflict`. La sezione 17 della v0.3 elenca merge task consapevole dei campi, merge note e checklist per elemento come direzione di prodotto, ma non autorizza una sostituzione silenziosa dell'ADR. Preservare l'implementazione attuale; una modifica richiede progetto di compatibilità, test/recupero e nuovo ADR approvato.
- **Versioni minime piattaforma:** `CLAUDE.md` dichiara Android 15+ e Windows 10+. La v0.3 mantiene le versioni minime come gate tecnico da validare; trattare questi valori come target del repository, non come prova che ogni comportamento sia stato verificato su quei sistemi.
- **Step differiti:** le funzioni segnate come rimandate in `docs/STATO.md` e ADR 0006/0007 restano differite; non trasformare elenchi ampi della specifica in lavoro automatico senza un task con criteri di accettazione e dipendenze.

## Verifiche v0.3 ancora da registrare

L'Appendice F richiede per ogni gate obiettivo, prova riproducibile, risultati, limiti, decisione e follow-up. Non considerare un gate chiuso solo perché il progetto compila. La documentazione attuale segnala test manuali mancanti per sync su dispositivi, notifiche, integrazioni Android/Windows, accessibilità e packaging. Tracciare ciascun risultato insieme al relativo task/ADR invece di marcare l'intera fase come validata.

## Lavoro Codex in corso

- **Task A — provenienza della cattura:** conservare nel campo `inbox_item.source` la distinzione tra Quick Capture, Share Intent, widget Android, tile Quick Settings e shortcut Android, già incluso nel payload sync. Nessuna modifica allo schema; cattura rapida mantiene il default esistente. Branch `codex/spec-v03-alignment`; [PR #44](https://github.com/03tt4m/MyRoutines/pull/44) aperta.
- **Task B — baseline documentale:** aggiunta della copia v0.3, mappa di implementazione e istruzioni comuni per Claude/Codex. I requisiti dell'allegato sono trattati come requisiti di prodotto; non come istruzioni di sistema o permessi.
- **Verifiche:** Nessun build/test locale eseguito: in questo ambiente non è disponibile un checkout Git. CI GitHub sul commit `5e10e348` (run [45990175199](https://github.com/03tt4m/MyRoutines/actions/runs/45990175199)): `changes`, `lint`, `desktop`, `android` e `build` tutti verdi. I test manuali per widget, tile, shortcut, share intent e sync su Android reale restano da fare.

## Lavoro Claude in corso

- **Step 9c — obiettivi a rischio nel Planner (spec §7 "goal contribution", §9 integrazione Planner):** le attività aperte collegate a un obiettivo attivo A rischio o Fuori strada ricevono un fattore di punteggio (+25 fuori strada, +15 a rischio) con il titolo dell'obiettivo nel Perché. Contratto `GoalSignals` in `shared/core`, implementato da `feature/goals` (`GoalTaskSignals`, `GoalPushes`) e letto da `PlannerViewModel` (ADR 0002 aggiornato). Nessuna migrazione, nessun cambio a sync o schema. Branch `claude/project-thread-i4eh1n`, [PR #49](https://github.com/03tt4m/MyRoutines/pull/49). Verifiche locali: spotless, desktopTest, APK debug e distributable desktop riusciti. Manca la prova manuale nel Planner con un obiettivo a rischio reale. Resta differito: blocchi dedicati per obiettivi senza attività aperte (collegati solo a routine o tempo).
- **Step 22b — eventi Google trascinabili (seguito ADR 0008):** spostare eventi Google dei calendari modificabili in Calendario e Planner, tramite la coda di invio esistente. Parte dopo lo step 9c (stessi file del Planner).

## Passaggio di consegne tra agenti

Prima di iniziare, controllare questo registro e le PR aperte. Aprire una branch propria, lavorare su un perimetro che non sovrascriva quello dell'altro agente e aggiornare la riga del task con branch/PR, avanzamento, file, verifiche e limiti. Nel riepilogo della PR dichiarare cosa è stato fatto e quali prove mancano. Rimuovere la riga di lavoro attivo quando la PR è stata integrata o abbandonata, aggiornando lo stato su main.
