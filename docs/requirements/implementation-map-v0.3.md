# Mappa di implementazione rispetto alla specifica v0.3

Aggiornata: 2026-11-28. Riferimento di codice: `main` a `68393a5` (DB 24, migrazione `23.sqm`). Le PR #43–#83 risultano integrate.

## Come leggere questo documento

La [specifica v0.3](spec_v0.3.md) è la baseline di prodotto. Le regole operative comuni sono in `CLAUDE.md`; la mappa non le duplica. Un requisito descritto non è automaticamente implementato o validato. Per le decisioni vigenti valgono codice, ADR, stato su main e verifiche registrate.

## Copertura sintetica

| Area v0.3 | Stato osservabile | Riferimenti e note |
|---|---|---|
| Fondazioni, KMP, moduli, UI condivisa, SQLite, CI, backup | Implementati in più step su main | `docs/STATO.md`, ADR 0001–0004. Le verifiche di compatibilità reale restano distinte dai build CI. |
| Inbox, cattura rapida, attività, progetti, categorie/tag | Implementati su main | Step 2, 5, 13, 19 e step successivi; schema Inbox conserva `raw_text` e `source`. Viste §3: Tutte, Pronte (Next Actions), In attesa, Bloccate (step 2b); contesto ed energia come campi, filtri Contesto ed Energia e fattori del Planner (step 2c, lista fissa di contesti della spec, niente contesti personalizzati né focus/difficoltà/luogo); Raggruppa per Priorità, Progetto, Durata e Stato e Bacheca Kanban con Sposta in (step 2d, #76); Timeline per giorni e viste salvate condivise (step 2e, anticipo delle "Custom saved views later" della spec). Trascinamento di schede della bacheca e barre della timeline (step 2f). Progetti: panoramica (step 5b, #79) e progetti completi (step 5c, #80): sezioni Attività per tappa o stato con Bacheca e Timeline filtrate, Tappe, Calendario, Registro, Documenti (link, Drive, routine, obiettivi collegati), Analisi; DB 22. Modelli e campi personalizzati (step 5d, #81, DB 23): campi di undici tipi su attività e progetti con formula per i calcolati, modelli di attività e di progetto come copie indipendenti con date relative (la spec non chiede modelli collegati per attività e progetti; per le routine valgono ADR e step 4a), tag sui progetti, storico del progetto, sottoprogetti facoltativi. Restano modelli completi da zero (ora sono disponibili modelli minimi), regole automatiche e criteri composti nei modelli, eventi del calendario legati a un progetto e il trascinamento tra corsie della timeline. |
| Calendario interno e Planner giornaliero/settimanale | Implementati su main | Step 6–8, 19; conflitti di orario con gravità e orari alternativi nell'editor (step 6b), anche nella scheda degli eventi Google e dopo il trascinamento (step 6c, #74). Nel Planner energia e posti del giorno pesano nel punteggio (step 2c). Gli eventi Google entrano nel calendario e nel Planner dallo step 22 (#47) e si trascinano dallo step 22b (#50); dallo step 22c (#52) si spostano tra calendari. |
| Ricorrenze, dipendenze, ritardi | Funzioni base, step 13b e dipendenze AND/OR implementati su main (PR #29, #39 e #83): le ricorrenze ereditano tipo e operatore delle dipendenze. Restano differiti i gruppi annidati e le condizioni basate su campi o stato; le regole RRULE non supportate restano non modificabili. |
| Routine, timer, Focus, registro attività | Implementati su main | Step 3–4 e 19; il segnale realtime facoltativo è su main dalla PR #46; il timer multi-dispositivo (ADR 0009: comandi concorrenti, transizioni automatiche, un solo timer attivo) è su main dalla PR #62 con test automatici a due dispositivi; prova manuale su dispositivi reali da fare. |
| Obiettivi e analytics | Implementati con confini espliciti | Step 9, 9b, 9c e 9d integrati su main (PR #13, #41, #49, #55): obiettivi base, consistenza, risultato misurato, insiemi con sotto-obiettivi, link per tag, fattore "aiuta un obiettivo a rischio" nel punteggio del Planner (contratto `GoalSignals`, ADR 0002). Criteri composti annidati restano differiti. |
| Sync Android–Windows e account Google | Implementati su main | Step 21, ADR 0007; test manuali con account e dispositivi reali ancora pendenti. Elenco dei dispositivi ripulibile (logout e "rimuovi dalla lista", su main dalla PR #62): è ordine, non revoca di accesso. |
| Sync Android in background | Fatto, su main | PR Claude #40 (WorkManager, 30 min + coda piena). Resta la prova manuale su dispositivo (vedi `docs/QA-manuale.md`). |
| Notifica individuale attività in ritardo | Implementata su main | PR Codex #43 integrata; richiede prova manuale Android. |
| Quick Settings, widget, scorciatoie, tray Windows, accessibilità | Implementati in parte su main | Step 17–19 e prove manuali elencate in `docs/QA-manuale.md`; i gate v0.3 richiedono evidenze sulle piattaforme, non solo il codice. |
| Google Calendar | Implementato su main (#47, #50, #52, #54, #56, #65, #66, #69, #71, #83), da provare manualmente | Step 22, ADR 0008, DB 20: serie intera per titolo e note (22d), orari (22f), ripetizione (22g), data (22h); lettura incrementale, scrittura per calendari abilitati, privacy, Planner e conflitti. PR #83 aggiunge COUNT e alcune regole mensili ordinali/BYSETPOS, copia manuale di un'occorrenza Google come evento locale indipendente e copia facoltativa delle routine in serie settimanali. Default prudente come da E2-E3: nessun calendario modificabile finché l'utente non lo abilita. Prove con account reale pendenti. Aggiornamento ad app chiusa su Android (22i, #71). |
| Integrazioni esterne, automazioni avanzate, viste personalizzate | Incompleti o differiti | Google Tasks e integrazioni future sono fuori dal lavoro corrente. |

## Scostamenti o decisioni già implementate da preservare

- **Sync e merge per riga:** l'ADR 0007 e lo step 21 su main adottano documenti/righe interi con merge last-write-wins e conservazione della versione perdente in `sync_conflict`. La sezione 17 della v0.3 elenca merge task consapevole dei campi, merge note e checklist per elemento come direzione di prodotto, ma non autorizza una sostituzione silenziosa dell'ADR. Preservare l'implementazione attuale; una modifica richiede progetto di compatibilità, test/recupero e nuovo ADR approvato.
- **Versioni minime piattaforma:** `CLAUDE.md` dichiara Android 15+ e Windows 10+. La v0.3 mantiene le versioni minime come gate tecnico da validare; trattare questi valori come target del repository, non come prova che ogni comportamento sia stato verificato su quei sistemi.
- **Step differiti:** le funzioni segnate come rimandate in `docs/STATO.md` e ADR 0006/0007 restano differite; non trasformare elenchi ampi della specifica in lavoro automatico senza un task con criteri di accettazione e dipendenze.

## Verifiche locali e artefatti di prova

Scegliere i controlli locali pertinenti seguendo `docs/WORKFLOW_LOCALE.md`. Quando un gruppo di modifiche è abbastanza maturo per una prova, la CI manuale può generare un APK debug e il distributable Windows temporanei; non avviarla a ogni task. Le prove su account, dispositivi e sistemi reali restano distinte e si registrano solo dopo averle svolte. Una build riuscita non valida da sola piattaforma o prodotto (vedi Appendice F).

## Verifiche v0.3 ancora da registrare

L'Appendice F richiede per ogni gate obiettivo, prova riproducibile, risultati, limiti, decisione e follow-up. Non considerare un gate chiuso solo perché il progetto compila. La documentazione attuale segnala test manuali mancanti per sync su dispositivi, notifiche, integrazioni Android/Windows, accessibilità e packaging. Tracciare ciascun risultato insieme al relativo task/ADR invece di marcare l'intera fase come validata.
