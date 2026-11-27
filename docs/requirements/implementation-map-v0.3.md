# Mappa di implementazione rispetto alla specifica v0.3

Aggiornata: 2026-11-27. Riferimento di codice: `main` a `99367913e39bfe4683fe3ce1636e0f73f2942848` (DB 19, migrazione `18.sqm`). Le PR #43–#57 risultano integrate; le PR aperte non contano come funzionalità presenti su main.

## Come leggere questo documento

La [specifica v0.3](spec_v0.3.md) è la baseline di prodotto. Le sue istruzioni agli agenti sono state trasformate in regole operative in `CLAUDE.md`; non sostituiscono le regole del repository o le decisioni tecniche già registrate. Un requisito descritto non è automaticamente implementato o validato. Per le decisioni vigenti valgono codice, ADR, stato su main e verifiche registrate.

## Copertura sintetica

| Area v0.3 | Stato osservabile | Riferimenti e note |
|---|---|---|
| Fondazioni, KMP, moduli, UI condivisa, SQLite, CI, backup | Implementati in più step su main | `docs/STATO.md`, ADR 0001–0004. Le verifiche di compatibilità reale restano distinte dai build CI. |
| Inbox, cattura rapida, attività, progetti, categorie/tag | Implementati su main | Step 2, 5, 13, 19 e step successivi; schema Inbox conserva `raw_text` e `source`. La provenienza di Share Intent, widget, tile Quick Settings e shortcut è registrata separatamente nella branch Codex; in corso. |
| Calendario interno e Planner giornaliero/settimanale | Implementati su main | Step 6–8, 19. Gli eventi Google entrano nel calendario e nel Planner dallo step 22 (#47) e si trascinano dallo step 22b (#50); dallo step 22c (#52) si spostano tra calendari. |
| Ricorrenze, dipendenze, ritardi | Funzioni base e step 13b implementati su main (PR #29 e #39 integrate): ricorrenze, dipendenze, riepilogo ritardi, ripianificazione proposta. Restano differite regole condizionali/composte, secondo ADR 0006 e PR #42. |
| Routine, timer, Focus, registro attività | Implementati su main | Step 3–4 e 19; il segnale realtime facoltativo fra dispositivi è in PR #46; il timer multi-dispositivo resta da completare. |
| Obiettivi e analytics | Implementati con confini espliciti | Step 9, 9b, 9c e 9d integrati su main (PR #13, #41, #49, #55): obiettivi base, consistenza, risultato misurato, insiemi con sotto-obiettivi, link per tag, fattore "aiuta un obiettivo a rischio" nel punteggio del Planner (contratto `GoalSignals`, ADR 0002). Criteri composti annidati restano differiti. |
| Sync Android–Windows e account Google | Implementati su main | Step 21, ADR 0007; test manuali con account e dispositivi reali ancora pendenti. |
| Sync Android in background | Fatto, su main | PR Claude #40 (WorkManager, 30 min + coda piena). Resta la prova manuale su dispositivo (STATO.md, test pendenti). |
| Notifica individuale attività in ritardo | Implementata su main | PR Codex #43 integrata; richiede prova manuale Android. |
| Quick Settings, widget, scorciatoie, tray Windows, accessibilità | Implementati in parte su main | Step 17–19 e prove manuali elencate in `docs/STATO.md`; i gate v0.3 richiedono evidenze sulle piattaforme, non solo il codice. |
| Google Calendar | Implementato su main (#47, #50, #52, #54, #56), da provare manualmente | Step 22, ADR 0008, DB 15: lettura incrementale, scrittura per calendari abilitati, privacy, Planner, conflitti. Default prudente come da E2-E3: nessun calendario modificabile finché l'utente non lo abilita. Prove con account reale pendenti. |
| Integrazioni esterne, automazioni avanzate, viste personalizzate | Incompleti o differiti | Google Tasks e integrazioni future sono fuori dal lavoro corrente. |

## Scostamenti o decisioni già implementate da preservare

- **Sync e merge per riga:** l'ADR 0007 e lo step 21 su main adottano documenti/righe interi con merge last-write-wins e conservazione della versione perdente in `sync_conflict`. La sezione 17 della v0.3 elenca merge task consapevole dei campi, merge note e checklist per elemento come direzione di prodotto, ma non autorizza una sostituzione silenziosa dell'ADR. Preservare l'implementazione attuale; una modifica richiede progetto di compatibilità, test/recupero e nuovo ADR approvato.
- **Versioni minime piattaforma:** `CLAUDE.md` dichiara Android 15+ e Windows 10+. La v0.3 mantiene le versioni minime come gate tecnico da validare; trattare questi valori come target del repository, non come prova che ogni comportamento sia stato verificato su quei sistemi.
- **Step differiti:** le funzioni segnate come rimandate in `docs/STATO.md` e ADR 0006/0007 restano differite; non trasformare elenchi ampi della specifica in lavoro automatico senza un task con criteri di accettazione e dipendenze.

## Regola di verifica senza CI (dal 2026-11-27)

GitHub Actions è disattivato (minuti gratuiti esauriti). Ogni agente (Claude, Codex) esegue in locale prima del merge i comandi elencati in `docs/STATO.md`, sezione "CI e verifica locale" (`spotlessCheck`, `-p build-logic test`, `desktopTest`, `createDistributable`, `:apps:android:assembleDebug`), scrive esiti e cosa non è eseguibile (MSI, Windows, dispositivi) nella descrizione della PR e unisce senza CI. Una build locale riuscita non valida piattaforma o prodotto (vedi Appendice F).

## Verifiche v0.3 ancora da registrare

L'Appendice F richiede per ogni gate obiettivo, prova riproducibile, risultati, limiti, decisione e follow-up. Non considerare un gate chiuso solo perché il progetto compila. La documentazione attuale segnala test manuali mancanti per sync su dispositivi, notifiche, integrazioni Android/Windows, accessibilità e packaging. Tracciare ciascun risultato insieme al relativo task/ADR invece di marcare l'intera fase come validata.

## Lavoro Codex in corso

- **PR #46 — segnale realtime per la sync:** branch `codex/realtime-sync-signal`, allineata a `main`. Firebase RTDB/SSE trasporta solo l'invalidazione; Firestore resta autorevole e la sync periodica resta il fallback. Verificata prima del merge. La prova tra due dispositivi richiede l'URL RTDB configurato da Matteo.
- **Lavori Codex integrati:** provenienza Inbox e baseline v0.3 in PR #44; notifiche individuali di ritardo in PR #43. Le prove manuali Android sono elencate in `docs/STATO.md`.

## Stato del lavoro Claude

- **Step 22e — copia degli eventi interni su Google Calendar (decisione di Matteo, 2026-11-27), PR #56 integrata:** calendario di destinazione e ordine dei dispositivi nelle impostazioni condivise; copia un dispositivo alla volta, il principale e poi le riserve in cascata quando il principale tace oltre il timeout (24 ore di default). Id Google deterministico (`mr` + UUID) contro i doppioni, legame `google_copy` sincronizzato, presenza dei dispositivi in `google_copy_device`. Migrazione `18.sqm` (DB 19). File: `18.sqm`, `GoogleCopy.sq`, `EventCopy.kt`, `GoogleCopier.kt`, `GoogleCalendarApi.kt` (`upsert`), `EventMapping.kt`, `GoogleCalendarSync.kt`, `CalendarCoordinator.kt`, `GoogleCopyViewModel.kt`, `GoogleCopySection.kt`, `SettingKeys.kt`. Agente Claude, branch `claude/project-thread-i4eh1n`. Verifiche: `GoogleCopierTest`, `EventCopiesTest`, `CopyElectionTest`; prova manuale in `docs/STATO.md`.
- **Revoca dei dispositivi e timer multi-dispositivo:** ancora da fare. Claude non li ha iniziati e non sono presi in carico: liberi per chi li prende, dichiarandolo qui.

## Passaggio di consegne tra agenti

Prima di iniziare, controllare questo registro e le PR aperte. Aprire una branch propria, lavorare su un perimetro che non sovrascriva quello dell'altro agente e aggiornare la riga del task con branch/PR, avanzamento, file, verifiche e limiti. Nel riepilogo della PR dichiarare cosa è stato fatto e quali prove mancano. Rimuovere la riga di lavoro attivo quando la PR è stata integrata o abbandonata, aggiornando lo stato su main.
