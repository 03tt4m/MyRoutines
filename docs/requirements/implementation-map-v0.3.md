# Mappa di implementazione rispetto alla specifica v0.3

Aggiornata: 2026-12-01. Riferimento di codice: `main` a `66f5edc` (DB 32, migrazione `31.sqm`). Le PR #43–#143 risultano integrate. Dopo la #129 sono arrivati checklist standalone e luoghi e spostamenti (spec §3, PR #141), correzioni e rifiniture Windows/Android; l'elenco è in `docs/STATO.md`.

## Come leggere questo documento

La [specifica v0.3](spec_v0.3.md) è la baseline di prodotto. Le regole operative comuni sono in `CLAUDE.md`; la mappa non le duplica. Un requisito descritto non è automaticamente implementato o validato. Per le decisioni vigenti valgono codice, ADR, stato su main e verifiche registrate.

## Copertura sintetica

| Area v0.3 | Stato osservabile | Riferimenti e note |
|---|---|---|
| Fondazioni, KMP, moduli, UI condivisa, SQLite, CI, backup | Implementati in più step su main | `docs/STATO.md`, ADR 0001–0004. Le verifiche di compatibilità reale restano distinte dai build CI. |
| Inbox, cattura rapida, attività, progetti, categorie/tag | Implementati su main | Step 2, 5, 13, 19 e step successivi; schema Inbox conserva `raw_text` e `source`. Viste §3: Tutte, Pronte (Next Actions), In attesa, Bloccate (step 2b); contesto ed energia come campi, filtri Contesto ed Energia e fattori del Planner (step 2c, lista fissa di contesti della spec, niente contesti personalizzati né focus/difficoltà/luogo); Raggruppa per Priorità, Progetto, Durata e Stato e Bacheca Kanban con Sposta in (step 2d, #76); Timeline per giorni e viste salvate condivise (step 2e, anticipo delle "Custom saved views later" della spec). Trascinamento di schede della bacheca e barre della timeline (step 2f). Progetti: panoramica (step 5b, #79) e progetti completi (step 5c, #80): sezioni Attività per tappa o stato con Bacheca e Timeline filtrate, Tappe, Calendario, Registro, Documenti (link, Drive, routine, obiettivi collegati), Analisi; DB 22. Modelli e campi personalizzati (step 5d, #81, DB 23): campi di undici tipi su attività e progetti con formula per i calcolati, modelli di attività e di progetto come copie indipendenti con date relative (la spec non chiede modelli collegati per attività e progetti; per le routine valgono ADR e step 4a), tag sui progetti, storico del progetto, sottoprogetti facoltativi. I collegamenti agli eventi del calendario per progetto, i filtri e i raggruppamenti per campi personalizzati (PR #84), il trascinamento tra corsie della Timeline (PR #86) e i modelli di attività e di progetto creati da zero con i campi (PR #87) sono su main. Restano regole automatiche e criteri composti nei modelli. |
| Calendario interno e Planner giornaliero/settimanale | Implementati su main | Step 6–8, 19; conflitti di orario con gravità e orari alternativi nell'editor (step 6b), anche nella scheda degli eventi Google e dopo il trascinamento (step 6c, #74). Nel Planner energia e posti del giorno pesano nel punteggio (step 2c). Gli eventi Google entrano nel calendario e nel Planner dallo step 22 (#47) e si trascinano dallo step 22b (#50); dallo step 22c (#52) si spostano tra calendari. |
| Ricorrenze, dipendenze, ritardi | Implementati su main | PR #29, #39, #83 e motore di regole unificato (ADR 0012, PR #95–#104, #117, #118, #121): dipendenze annidate AND/OR con condizioni su stato, campi, luogo e calendario; ricorrenze condizionali; ereditarietà di tipo e operatore nelle ricorrenze; contesto condiviso dei giorni con eventi. Le regole RRULE non supportate restano non modificabili. |
| Routine, timer, Focus, registro attività | Implementati su main; motore delle routine (step 4b, PR #88), varianti nel Planner (7b) e trigger (4c) | Step 3–4 e 19. Step 4b: ripetizione ogni N settimane o giorni con eccezioni (`RoutineSchedule` in `shared/core`), passi consigliati, criteri di completamento, esecuzione con cambio di variante, riordino e passi tolti, Salva nel modello, proposta di aggiornamento quando il modello cambia, serie con tolleranza e obiettivo settimanale, storico con metriche, durata abituale, Duplica; trigger e condizioni su main dallo step 4c (ADR 0011, PR #90, #101); rimandati passi condizionali, varianti personalizzate, modelli collegati con propagazione; il segnale realtime facoltativo è su main dalla PR #46; il timer multi-dispositivo (ADR 0009: comandi concorrenti, transizioni automatiche, un solo timer attivo) è su main dalla PR #62 con test automatici a due dispositivi; prova manuale su dispositivi reali da fare. |
| Obiettivi e analytics | Implementati con confini espliciti | Step 9, 9b, 9c e 9d integrati su main (PR #13, #41, #49, #55): obiettivi base, consistenza, risultato misurato, insiemi con sotto-obiettivi, link per tag, fattore "aiuta un obiettivo a rischio" nel punteggio del Planner (contratto `GoalSignals`, ADR 0002). Criteri composti annidati restano differiti. |
| Sync Android–Windows e account Google | Implementati su main | Step 21, ADR 0007; test manuali con account e dispositivi reali ancora pendenti. Elenco dei dispositivi ripulibile (logout e "rimuovi dalla lista", su main dalla PR #62): è ordine, non revoca di accesso. |
| Sync Android in background | Fatto, su main | PR Claude #40 (WorkManager, 30 min + coda piena). Resta la prova manuale su dispositivo (vedi `docs/QA-manuale.md`). |
| Notifica individuale attività in ritardo | Implementata su main | PR Codex #43 integrata; richiede prova manuale Android. |
| Errori e diagnostica | Implementati su main | PR #122: messaggi italiani per gli errori di validazione, registro locale con rotazione, registrazione degli arresti ed esportazione diagnostica. Prove manuali ancora da fare (vedi `docs/QA-manuale.md`). |
| Layout e aspetto | Implementati su main | PR #123: spaziature che seguono la densità, larghezze condivise, Oggi e editor eventi a due colonne su finestre larghe e scelta del colore principale. Prove manuali ancora da fare (vedi `docs/QA-manuale.md`). |
| Quick Settings, widget, scorciatoie, tray Windows, accessibilità | Implementati in parte su main | Step 17–19 e prove manuali elencate in `docs/QA-manuale.md`; i gate v0.3 richiedono evidenze sulle piattaforme, non solo il codice. |
| Google Calendar | Implementato su main (#47, #50, #52, #54, #56, #65, #66, #69, #71, #83, #84, #85), da provare manualmente | Step 22, ADR 0008, DB 20: serie intera per titolo e note (22d), orari (22f), ripetizione (22g), data (22h); lettura incrementale, scrittura per calendari abilitati, privacy, Planner e conflitti. PR #83 aggiunge COUNT e alcune regole mensili ordinali/BYSETPOS, copia manuale di un'occorrenza Google come evento locale indipendente e copia facoltativa delle routine in serie settimanali. PR #84 e #85 aggiungono collegamenti agli eventi dei progetti, regole di copia per categoria/progetto, importazione aggiornabile di un'occorrenza e conferme configurabili dei conflitti. Default prudente come da E2-E3: nessun calendario modificabile finché l'utente non lo abilita. Prove con account reale pendenti. Aggiornamento ad app chiusa su Android (22i, #71). |
| Integrazioni esterne, automazioni avanzate, viste personalizzate | Incompleti o differiti | Google Tasks rimandato con ADR 0013 fino alla chiusura della QA manuale; Drive solo come link nei progetti. Motore generico Trigger→Condizioni→Azioni per le notifiche (spec §13) non presente. |

## Lacune note rispetto alla v0.3

Verificate leggendo il codice il 2026-11-29. Sono lavoro da pianificare, non difetti da correggere in silenzio.

- §2 Inbox: la conversione porta solo ad Attività; mancano gli altri tipi e i suggerimenti di classificazione.
- §3 Attività: mancano date di inizio e preferita, stime minima e massima, regola di completamento del padre, conversione tra sottoattività e attività, stati personalizzati, cestino con eliminazione definitiva.
- §12 Impostazioni: solo italiano; mancano feature flag, export della configurazione, precedenze per modulo/categoria/progetto, controlli della sync per rete.
- §19 Sicurezza: mancano blocco app con PIN o biometria e Privacy Center.
- §10 e §20: mancano export Excel e PDF e ripristino selettivo.
- §6 Timer: mancano timer a intervalli e progressivi e i profili audio.
- §7 Planner: pesi del punteggio e modalità di automazione non configurabili; nessun apprendimento dalle durate reali.
- §8 Calendario: manca la stima punto-punto del tragitto; serve una sorgente di routing esterna non disponibile offline, quindi è una decisione di prodotto prima che di codice (restano buffer tra blocchi, luoghi e spostamenti tipici con durata).

## Scostamenti o decisioni già implementate da preservare

- **Sync e merge per riga:** l'ADR 0007 e lo step 21 su main adottano documenti/righe interi con merge last-write-wins e conservazione della versione perdente in `sync_conflict`. La sezione 17 della v0.3 elenca merge task consapevole dei campi, merge note e checklist per elemento come direzione di prodotto, ma non autorizza una sostituzione silenziosa dell'ADR. Preservare l'implementazione attuale; una modifica richiede progetto di compatibilità, test/recupero e nuovo ADR approvato.
- **Versioni minime piattaforma:** `CLAUDE.md` dichiara Android 15+ e Windows 10+. La v0.3 mantiene le versioni minime come gate tecnico da validare; trattare questi valori come target del repository, non come prova che ogni comportamento sia stato verificato su quei sistemi.
- **Step differiti:** le funzioni segnate come rimandate in `docs/STATO.md` e ADR 0006/0007 restano differite; non trasformare elenchi ampi della specifica in lavoro automatico senza un task con criteri di accettazione e dipendenze.

## Verifiche locali e artefatti di prova

Scegliere i controlli locali pertinenti seguendo `docs/WORKFLOW_LOCALE.md`. Quando un gruppo di modifiche è abbastanza maturo per una prova, la CI manuale può generare un APK debug e il distributable Windows temporanei; non avviarla a ogni task. Le prove su account, dispositivi e sistemi reali restano distinte e si registrano solo dopo averle svolte. Una build riuscita non valida da sola piattaforma o prodotto (vedi Appendice F).

## Verifiche v0.3 ancora da registrare

L'Appendice F richiede per ogni gate obiettivo, prova riproducibile, risultati, limiti, decisione e follow-up. Non considerare un gate chiuso solo perché il progetto compila. La documentazione attuale segnala test manuali mancanti per sync su dispositivi, notifiche, integrazioni Android/Windows, accessibilità e packaging. Tracciare ciascun risultato insieme al relativo task/ADR invece di marcare l'intera fase come validata.
