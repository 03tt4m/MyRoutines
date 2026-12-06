# Mappa di implementazione rispetto alla specifica v0.3

Aggiornata: 2026-12-04 22:16 (Europe/Rome), Claude. Riferimento di codice: `main` a `fa278b7` (database 33, ultima migrazione `32.sqm`), PR fino alla #174. La storia per funzione è in `docs/REGISTRO_ATTIVITA.md`.

## Come leggere questo documento

La [specifica v0.3](spec_v0.3.md) è la baseline di prodotto. Le regole operative comuni sono in `docs/REGOLE.md`; la mappa non le duplica. Un requisito descritto non è automaticamente implementato o validato. Per le decisioni vigenti valgono codice, ADR, stato su main e verifiche registrate.

## Copertura sintetica

| Area v0.3 | Stato osservabile | Riferimenti e note |
|---|---|---|
| Fondazioni, KMP, moduli, UI condivisa, SQLite, CI, backup | Implementati in più step su main | `docs/REGISTRO_ATTIVITA.md`, ADR 0001–0004 e 0018 (progetti in `feature/projects`, #169 e #170). Le verifiche di compatibilità reale restano distinte dai build CI. |
| Inbox, cattura rapida, attività, progetti, categorie/tag | Implementati su main | Step 2, 5, 13, 19 e step successivi; schema Inbox conserva `raw_text` e `source`. Viste §3: Tutte, Pronte (Next Actions), In attesa, Bloccate (step 2b); contesto ed energia come campi, filtri Contesto ed Energia e fattori del Planner (step 2c, lista fissa di contesti della spec, niente contesti personalizzati né focus/difficoltà/luogo); Raggruppa per Priorità, Progetto, Durata e Stato e Bacheca Kanban con Sposta in (step 2d, #76); Timeline per giorni e viste salvate condivise (step 2e, anticipo delle "Custom saved views later" della spec). Trascinamento di schede della bacheca e barre della timeline (step 2f). Progetti: panoramica (step 5b, #79) e progetti completi (step 5c, #80): sezioni Attività per tappa o stato con Bacheca e Timeline filtrate, Tappe, Calendario, Registro, Documenti (link, Drive, routine, obiettivi collegati), Analisi; DB 22. Modelli e campi personalizzati (step 5d, #81, DB 23): campi di undici tipi su attività e progetti con formula per i calcolati, modelli di attività e di progetto come copie indipendenti con date relative (la spec non chiede modelli collegati per attività e progetti; per le routine valgono ADR e step 4a), tag sui progetti, storico del progetto, sottoprogetti facoltativi. I collegamenti agli eventi del calendario per progetto, i filtri e i raggruppamenti per campi personalizzati (PR #84), il trascinamento tra corsie della Timeline (PR #86) e i modelli di attività e di progetto creati da zero con i campi (PR #87) sono su main. Restano regole automatiche e criteri composti nei modelli. |
| Calendario interno e Planner giornaliero/settimanale | Implementati su main | Step 6–8, 19; conflitti di orario con gravità e orari alternativi nell'editor (step 6b), anche nella scheda degli eventi Google e dopo il trascinamento (step 6c, #74). Nel Planner energia e posti del giorno pesano nel punteggio (step 2c). Gli eventi Google entrano nel calendario e nel Planner dallo step 22 (#47) e si trascinano dallo step 22b (#50); dallo step 22c (#52) si spostano tra calendari. |
| Ricorrenze, dipendenze, ritardi | Implementati su main | PR #29, #39, #83 e motore di regole unificato (ADR 0012, PR #95–#104, #117, #118, #121): dipendenze annidate AND/OR con condizioni su stato, campi, luogo e calendario; ricorrenze condizionali; ereditarietà di tipo e operatore nelle ricorrenze; contesto condiviso dei giorni con eventi. Le regole RRULE non supportate restano non modificabili. |
| Routine, timer, Focus, registro attività | Implementati su main; motore delle routine (step 4b, PR #88), varianti nel Planner (7b) e trigger (4c) | Step 3–4 e 19. Step 4b: ripetizione ogni N settimane o giorni con eccezioni (`RoutineSchedule` in `shared/core`), passi consigliati, criteri di completamento, esecuzione con cambio di variante, riordino e passi tolti, Salva nel modello, proposta di aggiornamento quando il modello cambia, serie con tolleranza e obiettivo settimanale, storico con metriche, durata abituale, Duplica; trigger e condizioni su main dallo step 4c (ADR 0011, PR #90, #101); rimandati passi condizionali, varianti personalizzate, modelli collegati con propagazione; il segnale realtime facoltativo è su main dalla PR #46; il timer multi-dispositivo (ADR 0009: comandi concorrenti, transizioni automatiche, un solo timer attivo) è su main dalla PR #62 con test automatici a due dispositivi; prova manuale su dispositivi reali da fare. |
| Obiettivi e analytics | Implementati con confini espliciti | Step 9, 9b, 9c e 9d integrati su main (PR #13, #41, #49, #55): obiettivi base, consistenza, risultato misurato, insiemi con sotto-obiettivi, link per tag, fattore "aiuta un obiettivo a rischio" nel punteggio del Planner (contratto `GoalSignals`, ADR 0002). Criteri composti annidati restano differiti. |
| Sync Android–Windows e account Google | Implementati su main | Step 21, ADR 0007 e 0021 (campi di versioni diverse conservati); test manuali con account e dispositivi reali ancora pendenti. Elenco dei dispositivi ripulibile (logout e "rimuovi dalla lista", su main dalla PR #62): è ordine, non revoca di accesso. |
| Sync Android in background | Fatto, su main | PR Claude #40 (WorkManager, 30 min + coda piena). Resta la prova manuale su dispositivo (vedi `docs/QA-manuale.md`). |
| Notifica individuale attività in ritardo | Implementata su main | PR Codex #43 integrata; richiede prova manuale Android. |
| Errori e diagnostica | Implementati su main | PR #122: messaggi italiani per gli errori di validazione, registro locale con rotazione, registrazione degli arresti ed esportazione diagnostica. Prove manuali ancora da fare (vedi `docs/QA-manuale.md`). |
| Layout e aspetto | Implementati su main | PR #123: spaziature che seguono la densità, larghezze condivise, Oggi e editor eventi a due colonne su finestre larghe e scelta del colore principale. Prove manuali ancora da fare (vedi `docs/QA-manuale.md`). |
| Quick Settings, widget, scorciatoie, tray Windows, accessibilità | Implementati in parte su main | Step 17–19 e M3 (widget Routine e In arrivo, tray configurabile, mini finestra Oggi, dimensione del testo); restano le voci in PIANO "Più avanti" e prove manuali elencate in `docs/QA-manuale.md`; i gate v0.3 richiedono evidenze sulle piattaforme, non solo il codice. |
| Google Calendar | Implementato su main (#47, #50, #52, #54, #56, #65, #66, #69, #71, #83, #84, #85), da provare manualmente | Step 22, ADR 0008, DB 20: serie intera per titolo e note (22d), orari (22f), ripetizione (22g), data (22h); lettura incrementale, scrittura per calendari abilitati, privacy, Planner e conflitti. PR #83 aggiunge COUNT e alcune regole mensili ordinali/BYSETPOS, copia manuale di un'occorrenza Google come evento locale indipendente e copia facoltativa delle routine in serie settimanali. PR #84 e #85 aggiungono collegamenti agli eventi dei progetti, regole di copia per categoria/progetto, importazione aggiornabile di un'occorrenza e conferme configurabili dei conflitti. Default prudente come da E2-E3: nessun calendario modificabile finché l'utente non lo abilita. Prove con account reale pendenti. Aggiornamento ad app chiusa su Android (22i, #71). |
| Integrazioni esterne, automazioni avanzate, viste personalizzate | Parziali o differiti | Backup su Google Drive implementato (ADR 0015, #147). Google Tasks bidirezionale con più liste (ADR 0016, B2): liste legate a progetti o categorie, importazione con conferma, fusione per campo; non provato con un account reale. Automazione del Planner con IA: ADR 0017 accettato come quadro, parte 1 (senza IA) su main (#164), parte 2 non iniziata. Motore generico Trigger→Condizioni→Azioni per le notifiche (spec §13) non presente, rimandato. |

## Lacune note rispetto alla v0.3

Verificate leggendo il codice il 2026-12-03. Sono lavoro da pianificare, non difetti da correggere in silenzio. Il piano è in `docs/PIANO.md`.

- §2 Inbox: la conversione verso attività, progetto, evento, routine e obiettivo, con suggerimenti locali di giorno, ora e progetto, è su main (B6, #172 e #173). Mancano i tipi idea, nota, link e riferimento, e i suggerimenti di priorità, categoria, tag, contesto e durata.
- §3 Attività: date di inizio e preferita, stime minima e massima, attività opportunistiche e difficoltà ci sono (B5, ADR 0019); mancano la data più anticipata e le stime effettiva e rimanente, rinviate a un ADR successivo. Stati personalizzati sostituiti dai campi personalizzati (decisione S14). Cestino, completamento configurabile del padre e conversione tra sottoattività e attività sono su `main`.
- §5 Registro: quantità, qualità, energia, attribuzione con pesi e import/export CSV e JSON fatti (ADR 0020, B7), non provati a mano. Restano mappatura libera delle colonne all'importazione e gestione configurabile delle sovrapposizioni.
- §7 Planner: stile e pesi del punteggio sono su `main` (A2). La durata appresa e "proponi ogni mattina" si usano dall'interfaccia (#164); l'IA non c'è (B3 parte 2).
- §12 Impostazioni: solo italiano; mancano feature flag, export della configurazione, precedenze per modulo/categoria/progetto, controlli della sync per rete.
- §19 Sicurezza: mancano blocco app con PIN o biometria e Privacy Center.
- §10 e §20: mancano export Excel, PDF e ICS e il ripristino selettivo.
- §6 Timer: mancano timer a intervalli e progressivi e i profili audio.
- §8 Calendario: manca la stima punto-punto del tragitto; serve una sorgente di routing esterna non disponibile offline, quindi è una decisione di prodotto prima che di codice (restano buffer tra blocchi, luoghi e spostamenti tipici con durata).

## Scostamenti o decisioni già implementate da preservare

- **Sync e merge per riga:** l'ADR 0007 e lo step 21 su main adottano documenti/righe interi con merge last-write-wins e conservazione della versione perdente in `sync_conflict`. La sezione 17 della v0.3 elenca merge task consapevole dei campi, merge note e checklist per elemento come direzione di prodotto, ma non autorizza una sostituzione silenziosa dell'ADR. Preservare l'implementazione attuale; una modifica richiede progetto di compatibilità, test/recupero e nuovo ADR approvato.
- **Versioni minime piattaforma:** `docs/REGOLE.md` dichiara Android 15+ e Windows 10+. La v0.3 mantiene le versioni minime come gate tecnico da validare; trattare questi valori come target del repository, non come prova che ogni comportamento sia stato verificato su quei sistemi.
- **Step differiti:** le funzioni segnate come rimandate in `docs/PIANO.md` ("Più avanti") e ADR 0006/0007 restano differite; non trasformare elenchi ampi della specifica in lavoro automatico senza un task con criteri di accettazione e dipendenze.

## Verifiche locali e artefatti di prova

Scegliere i controlli locali pertinenti seguendo `docs/REGOLE.md` §6. Quando un gruppo di modifiche è abbastanza maturo per una prova, la CI manuale può generare un APK debug e il distributable Windows temporanei; non avviarla a ogni task. Le prove su account, dispositivi e sistemi reali restano distinte e si registrano solo dopo averle svolte. Una build riuscita non valida da sola piattaforma o prodotto (vedi Appendice F).

## Verifiche v0.3 ancora da registrare

L'Appendice F richiede per ogni gate obiettivo, prova riproducibile, risultati, limiti, decisione e follow-up. Non considerare un gate chiuso solo perché il progetto compila. La documentazione attuale segnala test manuali mancanti per sync su dispositivi, notifiche, integrazioni Android/Windows, accessibilità e packaging. Tracciare ciascun risultato insieme al relativo task/ADR invece di marcare l'intera fase come validata.

## Decisioni di Matteo sugli scostamenti (2026-12-01)

S1 (sync per riga intera LWW invece di merge per campo, §17) resta com'è: ADR 0007 accettato, la versione persa resta in `sync_conflict`.

| # | Scostamento | Decisione | Seguito |
|---|---|---|---|
| S2 | Inbox entità separata invece degli stati Inbox e Unorganized (§3) | L'Inbox resta un'entità separata. Convertire una voce in attività apre l'editor dell'attività da compilare. Un'attività senza durata va in calendario come un elemento di Google Tasks (in giornata, senza orario); con una durata va in calendario come evento | Fatto (conversione con editor e B2, ADR 0016) |
| S4 | Moduli diversi da quelli suggeriti (§16) | Moduli separati e fatti bene nel codice (progetti distinti dalle attività); nella UI le attività di progetto e quelle libere restano insieme come oggi | Fatto (ADR 0018, #169 e #170); il seguito è il passo R2 del piano |
| S3 | Google Tasks rimandato (§14, MVP+) | Google Tasks va reintegrato, bidirezionale: import e classificazione dei task, attività inviate come task, gestione delle diverse liste | Fatto (ADR 0016, B2); prova con account reale da fare |
| S5 | Revoca dei dispositivi come rimozione dalla lista (§17) | "Rimuovi dalla lista" e data dell'ultima sincronizzazione di ogni dispositivo | Già presenti in `SyncSection.kt`: nessuna task |
| S6 | Modelli di attività e progetto come copie indipendenti (§3, §4) | Priorità bassa. Utile Duplica con nuove date e parametri; i modelli restano | Task di codice, più avanti |
| S7 | Lingue italiano, inglese, spagnolo (§12) contro solo italiano | Altre lingue in una release successiva | Spec: lingue dopo l'italiano |
| S9 | Modalità di automazione del Planner (§7, E2) | Più automazione nel Planner, anche con un modello di IA via OpenRouter (limite 1000 richieste al giorno, al massimo 200 per l'app) | ADR su modelli gratuiti, privacy, chiave e limite giornaliero prima del codice |
| S10 | Cestino ed eliminazione definitiva (§3, §20, E5) | Cestino necessario | Fatto (#146) |
| S11 | Sicurezza locale: PIN o biometria, Privacy Center, cifratura del DB (§12, §19) | Importante ma non prioritario | Più avanti |
| S12 | Motore generico Trigger → Azioni (§13) | Motore di regole Trigger → Azioni rimandato, da fare tutto insieme in una release successiva | Spec: release successiva, insieme a S9 |
| S13 | Ripristino selettivo, backup su cloud, Excel e PDF (§10, §20) | Backup su Google Drive; export selettivi ICS, Excel e PDF in release successive | Backup su Drive fatto (#147); export più avanti |
| S14 | Stati personalizzati delle attività (§3) | Al posto degli stati personalizzati, i campi personalizzati (già presenti, step 5d). Aggiungere un campo direttamente dalla scheda dell'attività: da valutare in futuro | Nessuna task ora |
| S8 | Pesi del punteggio del Planner fissi (§7); capacità e buffer sono già modificabili | Impostazioni > Planner con tre stili (Bilanciato, Prima le scadenze, Prima gli obiettivi) e pesi negli Avanzate; capacità e margine per profilo sono già modificabili | Fatta (#150) |
| S15 | ADR 0010 "proposto" pur essendo su main; due ADR 0005 | Corretto: ADR 0010 accettato, nota sul doppio 0005 | Fatto |
