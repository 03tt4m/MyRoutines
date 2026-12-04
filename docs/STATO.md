# Stato del progetto

Aggiornato: 2026-12-04 22:03 (Europe/Rome), Claude: B6, conversione dall'Inbox verso gli altri tipi (branch `claude/project-thread-77adxw`). Codice incluso: `main` a `6be2a30`, PR fino alla #172, più questa PR. Ultima pre-release pubblicata: `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Database: versione 33 (ultima migrazione `32.sqm`). Vedi `docs/release.md`.

Questo file descrive il prodotto e le verifiche su `main` più il lavoro in corso, e si aggiorna nella stessa PR di ogni lavoro (REGOLE.md §7). Le attività concluse, con autore, data e ora, sono in `docs/REGISTRO_ATTIVITA.md`; le prossime cose da fare in `docs/PIANO.md`.

## In corso

- **Chi e dove:** Claude su `claude/project-thread-77adxw`, B6 (T3), completo con test; PR in attesa del merge di Matteo.
- **Prossimo punto:** da scegliere con Matteo (B5 richiede prima l'approvazione dell'ADR 0019).
- **Passaggio di consegne:** le prove manuali di B6 sono in QA-manuale §3.2. Nel clone locale restano, fuori da questa PR, un commit non pubblicato su `claude/project-thread-vtnxah` (`a443ca5`, stato di T7 in PIANO.md) e la bozza non tracciata `TimerViewModelTest.kt`, che non supera `spotlessApply`.

## Fatto (su main)

| Step | Contenuto | PR | DB |
|---|---|---|---|
| 1 | Scheletro KMP, moduli, tema, CI | #1 | 1 |
| 2 | Inbox, Quick Capture, attività, Oggi | #2 | 2 |
| 3a-c | Timer, Activity Ledger, notifiche Android, tray Windows, preset, Focus, interruzioni | #3-#5 | 3-4 |
| 4a | Routine: modelli, varianti, esecuzione | #6 | 5 |
| 5 | Progetti, categorie, tag | #7 | 6 |
| 5b | Panoramica del progetto (spec §3 Projects overview): salute con i motivi, conteggi, scaduti, ferme, stima rimasta, tempo del Ledger, prossime scadenze e attività da cui partire. Nessuna migrazione | #79 | 21 |
| 5c | Progetti completi (spec §3 Projects, Notes/files): scheda a sezioni Panoramica, Attività (per tappa o stato, Bacheca e Timeline filtrate sul progetto), Tappe (`project_milestone`, `task.milestone_id`), Calendario del mese, Registro del Ledger, Documenti (`project_link`: link e Drive, routine; obiettivi collegati da `goal_link`), Analisi di 8 settimane. Payload task v6 | #80 | 22 |
| 5d | Modelli e campi personalizzati (spec §3 Templates/custom fields, Projects): campi delle attività e dei progetti di undici tipi con formula per i calcolati (`custom_field`, `custom_field_value`), modelli di attività e di progetto come copie indipendenti con date relative (`item_template`), tag sui progetti (`project_tag`), storico del progetto (`project_event` più le attività completate), sottoprogetti (`project.parent_id`). Impostazioni > Modelli e campi, Da modello in Attività e Progetti. Payload v7 | #81 | 23 |
| 5e | Seguiti di Attività e Progetti (Copilot): filtri e raggruppamento per campi personalizzati in Elenco, Bacheca e Timeline (2g, 2h), trascinamento tra le corsie della Timeline, eventi interni e occorrenze Google collegati al Calendario del progetto (`project_link`), modelli di attività e di progetto creati da zero con i campi personalizzati. Nessuna migrazione | #84, #86, #87 | 24 |
| 6 | Calendario interno (`shared/feature/calendar`) | #8 | 7 |
| 6b | Conflitti di orario nell'editor degli eventi: Grave o Lieve, anche con eventi Google e routine, fino a tre orari liberi della stessa durata, conferma prima di salvare sopra un impegno (`TimeConflicts`) | #72 | 20 |
| 6c | Stessi conflitti nella scheda degli eventi Google (riga, orari liberi, conferma; in Tutta la serie senza proposte) e dopo il trascinamento in Calendario e Planner (avviso "Spostato sopra un impegno" con Annulla). `ConflictFinder` condiviso; nessuna migrazione | #74 | 20 |
| 7 | Planner giornaliero, livelli Essenziale/Normale/Facoltativa | #9 | 8 |
| 8 | Revisione della giornata, pianificazione della settimana | #10 | 9 |
| 9 | Obiettivi e tappe (`shared/feature/goals`): progresso dal registro, previsione, rischio spiegato, storico | #13 | 10 |
| 11 | Backup JSON, ripristino verificato, copie automatiche e prima delle migrazioni, export CSV (ADR 0004) | #14 | 10 |
| 10 | Statistiche (`shared/feature/analytics`): periodi, confronto, drill-down, Focus, piano contro realtà, routine, suggerimenti | #15 | 10 |
| CI | Job paralleli con path filter, `scripts/cloud-setup.sh` | #16 | - |
| 15 | Obiettivi in Oggi (slot `goals` di TodayScreen) e nelle statistiche | #18 | 10 |
| 14 | Ricerca universale e Command Palette (Ctrl+K su Windows) | #19 | 10 |
| 16 | Impostazioni cercabili, temi (anche AMOLED), densità, Home personalizzabile; KeyValueStore con scope DEVICE/SHARED | #23 | 10 |
| 12 | Promemoria su attività, eventi e routine, ore di silenzio, centro notifiche (`shared/notifications`, ADR 0005 notifiche) | #21 | 11 |
| 2b | Viste della lista Attività: Tutte, Pronte, In attesa, Bloccate (spec §3 Views), combinabili con i filtri per progetto e tag; nessuna migrazione | #73 | 20 |
| 2c | Contesto ed energia (spec §3 Context/energy, §7): `task.context` e `task.energy` facoltativi (`WorkContext`, `Energy` in `shared/core`), editor, riga, filtri Contesto/Energia nella lista, ripetute che li ereditano; nel Planner "Come stai e dove sei" per giorno (impostazioni del dispositivo) con fattori spiegati nel punteggio. Payload task v5 | #75 | 21 |
| 2d | Raggruppa per (spec §3 Views By Project, Priority, Duration) Data, Priorità, Progetto, Durata, Stato e Bacheca Kanban con le stesse colonne; Sposta in per priorità, progetto e stato con Annulla (completa e riapre come la spunta). Scelte salvate sul dispositivo (`tasks.list.*`). Nessuna migrazione | #76 | 21 |
| 2e | Timeline per giorni (spec §3 Views Timeline) e viste salvate condivise (anticipo delle "Custom saved views later" della spec): barre dal giorno pianificato alla scadenza, finestra da 7 a 14 giorni, viste con nome sincronizzate. Nessuna migrazione | #77 | 21 |
| 2f | Trascinamento nella lista Attività: schede della Bacheca tra le colonne (stessa regola di Sposta in, con scorrimento ai bordi) e barre della Timeline per spostare insieme pianificata e scadenza (`shiftedDates`, scadenze rigide escluse), con Annulla. Nessuna migrazione | #78 | 21 |
| 13 | Attività ricorrenti, dipendenze, gestione del ritardo (ADR 0006); dipendenze obbligatorie AND/OR e loro eredità nelle ricorrenze; orizzonte mobile anche per le serie contate dal completamento (#84) | #29, #83, #84 | 24 |
| 17 | Android: widget Oggi, Timer e Annota, riquadri Impostazioni rapide (Timer, Focus, Annota), scorciatoie statiche e dinamiche, condivisione verso l'Inbox (RemoteViews, nessuna nuova dipendenza) | #25 | 12 |
| 18 | Windows: scorciatoie globali, avvio con il sistema, chiusura configurabile, mini finestra (ADR 0005 integrazione Windows) | #26 | 12 |
| 19 | Interazioni e accessibilità: selezione multipla e azioni in blocco, swipe su Android, drag nel calendario e nel Planner, scorciatoie da tastiera, Riduci movimento, contrasti verificati da test | #28 | 12 |
| 21 | Sync cloud (`shared/sync`, ADR 0007): Firebase Auth e Firestore via REST, righe intere con merge LWW, versioni perse in `sync_conflict`, accesso Google (Credential Manager, loopback PKCE), sessione in Keystore/DPAPI, impostazioni condivise, Impostazioni > Account e sincronizzazione | #36 | 13 |
| 13b | Attività (ADR 0006, "Aggiunto dopo"): mensile per giorno della settimana ("il secondo giovedì", "l'ultimo venerdì"), riepilogo giornaliero dei ritardi (`OverdueSource`, `reminders.overdue_minute`), proposta di ripianificazione nel Planner (`Replanner`, `TaskSync.reschedule`) | #39 | 13 |
| 9b | Obiettivi: Giorni di fila, Risultato misurato (anche %), Insieme con sotto-obiettivi (tutti o almeno N, un livello), collegamento per tag | #41 | 14 |
| 21b | Sync in background su Android: WorkManager periodico (30 min) e una tantum con la coda piena, `SyncScheduler`/`SyncWorker` in `shared/sync`, `SyncCoordinator.syncOnce()` (ADR 0007) | #40 | 13 |
| 22 | Google Calendar (ADR 0008): accesso per dispositivo (AuthorizationClient su Android, loopback PKCE con refresh token DPAPI su Windows), cache `google_calendar`/`google_event` fuori da sync e backup, download incrementale e coda di invio, conflitti messi da parte, eventi in Calendario, Oggi, Planner e Settimana, privacy e Nel Planner per calendario, nessun calendario modificabile finché l'utente non lo abilita, Impostazioni > Google Calendar; RRULE estese, copia manuale di un'occorrenza e copie di routine (PR #83), collegamenti a eventi di progetto, regole di copia, importazione aggiornabile di un'occorrenza (`google_event_import`, locale, fuori da sync e backup) e conferme configurabili dei conflitti (PR #84 e #85) | #47, #83, #84, #85 | 25 |
| 9c | Obiettivi nel Planner: le attività aperte collegate a un obiettivo A rischio o Fuori strada salgono nel punteggio (+25/+15) e il Perché dice quale obiettivo aiutano. Contratto `GoalSignals` in `shared/core` (ADR 0002) | #49 | 15 |
| 22b | Eventi Google trascinabili in Calendario e Planner: solo calendari modificabili, eventi senza invitati e con dettagli visibili; passa dalla coda di invio come l'editor, con Annulla (ADR 0008) | #50 | 15 |
| 22c | Spostare un evento Google in un altro calendario modificabile dalla sua scheda: `events.move` nella sync, ritorno e modifica messa da parte se Google rifiuta, non per le occorrenze (ADR 0008) | #52 | 16 |
| 22d | Serie Google: dalla scheda di un'occorrenza, Solo questa volta oppure Tutta la serie per titolo, luogo e note (patch del master con etag; orari della serie da Google) (ADR 0008) | #54 | 17 |
| 9d | Blocchi del Planner per gli obiettivi di tempo, frequenza o giorni di fila A rischio o Fuori strada senza attività aperte: evento legato con `goal_id` (sincronizzato), Segna come fatto registra il tempo nel Ledger con `activity_entry.goal_id`, che conta per l'obiettivo una volta per occorrenza (ADR 0002) | #55 | 18 |
| 9e | Scheda obiettivo personalizzabile: sezioni sotto Progressi da mostrare, nascondere e riordinare, preset Completa ed Essenziale, una scelta per tutti gli obiettivi nelle impostazioni condivise (`goals.dashboard.*`), nessuna migrazione | #63 | 19 |
| 10b | Statistiche personalizzabili: sezioni sotto i riquadri da mostrare, nascondere e riordinare, preset Completa ed Essenziale, chiavi condivise `analytics.layout.*`. `SectionLayout` in `shared/core` e `SectionLayoutDialog` nel design system, riusati dalla scheda obiettivo (9e) e dalla Home (`TodayLayout`, PR #68). Nessuna migrazione | #64, #68 | 19 |
| 22e | Copia degli eventi interni su un calendario Google scelto, un verso solo: id Google deterministico contro i doppioni, legame `google_copy` sincronizzato, un dispositivo alla volta (principale e riserve in cascata da `google_copy_device`, timeout configurabile) (ADR 0008) | #56 | 19 |
| 21c | Segnale realtime facoltativo: RTDB/SSE invalida i peer attivi, Firestore resta autorevole e WorkManager/sync periodica restano il fallback | #46 | 19 |
| 21d | Timer su più dispositivi (ADR 0009): lo stato della sessione si ricava dai comandi, vince il primo Ferma, una sola voce del registro per sessione, fasi automatiche con id derivati uguali su ogni dispositivo, avviso "C'è un altro timer acceso". Elenco dei dispositivi ripulibile al logout e a mano (non è una revoca di accesso) | #62 | 19 |
| 22f | Orari di una serie Google intera dalla scheda di un'occorrenza: ora di inizio e di fine, ogni volta nel suo giorno (ADR 0008) | #65 | 19 |
| 22g | Ripetizione di una serie Google intera: ogni giorno, settimana con i giorni, mese, anno, intervallo e fino a; regole lette dall'evento padre in `series_rule`, scelta in `pending_rule`, EXDATE conservate; supportati COUNT e alcune regole mensili ordinali/BYSETPOS, le combinazioni non riconosciute restano da Google (ADR 0008) | #66, #83 | 20 |
| 22h | Data di una serie Google intera dalla scheda di un'occorrenza: primo giorno, giorni settimanali, fino a, EXDATE e RDATE spostati dello stesso scarto; solo regole riconosciute (ADR 0008) | #69 | 20 |
| 22i | Google Calendar ad app chiusa su Android: WorkManager ogni 30 minuti e appena torna la rete con modifiche da inviare, stesso passaggio dell'app con la copia 22e, solo con Calendar collegato (ADR 0008) | #71 | 20 |
| - | Licenza proprietaria con tutti i diritti riservati, richiamo nel README, fixture anonimizzati | #70 | - |
| 4b | Motore delle routine (spec §4, ADR 0010): ripetizione ogni N settimane o giorni con eccezioni (`RoutineSchedule` in `shared/core`), passi consigliati, criteri di completamento, esecuzione con cambio di variante, riordino e passi tolti, Salva nel modello, proposta di aggiornamento quando il modello cambia, serie con tolleranza e obiettivo settimanale, storico con metriche, durata abituale, Duplica | #88 | 26 |
| 7b | Varianti di routine nel Planner (ADR 0010): `RoutineSignals` in `shared/core`, `RoutineVariantAdvisor`, scelte per giorno sul dispositivo, Avvia/Riprendi dal Planner di oggi. Nessuna migrazione | #89, #91, #93, #94 | 26 |
| 4c | Trigger e condizioni delle routine (ADR 0011): tipo di giornata, energia, orario, completamento di un'altra routine, luogo, evento in calendario; modo Tutte/Almeno una, prevenzione dei cicli; Planner, calendario e promemori | #90, #101 | 27 |
| 9f | Widget Note nella scheda obiettivo e layout per singolo obiettivo, con ritorno al layout condiviso | #92 | 27 |
| 13c | Motore di regole unificato (ADR 0012): `RuleNode`/`RuleEvaluator` in `shared/core` per trigger, dipendenze e ricorrenze; dipendenze annidate AND/OR con condizioni su stato, campi, luogo e calendario (`task.dependency_tree`); ricorrenze condizionali (`task_recurrence.condition`); un modello di condizioni condiviso e contesto dei giorni con eventi fornito dal Calendario | #95, #98–#104, #117, #118, #121 | 29 |
| - | Messaggi italiani per gli errori di validazione; registro diagnostico locale con rotazione e registrazione degli arresti, esportabile senza dati personali | #122 | 29 |
| - | Design system: spaziature legate alla densità, larghezze condivise, Oggi e modulo eventi a due colonne su finestre larghe, colore principale selezionabile | #123 | 29 |
| - | Test del grafo Koin su Windows e correzione del ciclo nel contesto delle regole; nessuna modifica di schema | #123 | 29 |
| - | Manutenzione: schermate divise in file più piccoli, query SQL delle impostazioni Google Calendar estratta in `GoogleCalendarSettingsStore` e test per i ViewModel di routine e Google Calendar | #124 | 29 |
| - | Pulizia (Cline): codec inutilizzati rimossi, `PlannerContextFactory` estratto, picker di data e ora condivisi, `rememberSaveable` per i dialoghi, testi della scheda obiettivo separati; Gradle 9.9.3 con daemon JDK 25 | #105–#116 | 29 |
| 20 | Release: APK firmato, MSI, zip portatile, note e checksum; frammenti `changelog.d/`, `docs/release.md`; prima pre-release pubblicata 0.1.0-alpha.3 | #32 | 12 |
| - | Accesso Google e installazione (alpha.4–alpha.6): login Windows con audience del client Web e redirect loopback su porta fissa, messaggio chiaro per `ADMIN_ONLY_OPERATION`, task Android unica (`singleTask`), installazione Windows in `C:\Program Files\MyRoutines` | #131–#136 | 29 |
| - | Windows: struttura dei messaggi Win32 resa pubblica per le scorciatoie globali; Impostazioni a categorie con sottomenu (alpha.7) | #137, #138 | 29 |
| 24 | Checklist standalone (spec §3): sezione indipendente dagli impegni, con voci e stato di completamento (`standalone_checklist`) | #141 | 31 |
| 25 | Luoghi e spostamenti (spec §3): `place` e spostamenti tipici con durate, selettore luogo e luogo successivo nell'editor attività, schermata dedicata. Scelta salvata, modifica dei luoghi e creazione degli spostamenti con T0.7 | #141 | 32 |
| - | Windows e GUI (0.2.0-alpha.1): istanza unica con ripristino della finestra, scorciatoie di tastiera di nuovo funzionanti (Ctrl+K, Ctrl+Z, Ctrl+N, Ctrl+/, Ctrl+1…9), pulsante Sincronizza nella barra laterale; correzione dell'editor attività | #141 | 32 |
| - | Correzioni (0.2.0-alpha.2): accenti ripristinati nelle risorse Android e desktop (doppia codifica), scorrimento del dettaglio attività nella sezione Luogo; CI con heap Gradle a 4 GB | #142, #143 | 32 |
| - | Cestino (ADR 0014): vista in Impostazioni, Ripristina, Elimina definitivamente e Svuota cestino, conservazione 30 giorni, marcatore sincronizzato `purged_row` | #146 | 33 |
| - | Backup su Google Drive (ADR 0015): scope `drive.file` per dispositivo, Salva ora, copia automatica, ultime 10 copie, ripristino da Drive | #147 | 33 |
| - | Attività, rifiniture (A1-A5): dall'Inbox si apre l'attività da completare, stile del punteggio del Planner, conversione tra sottoattività e attività, completamento del padre configurabile, motivo del cambio stato | #149-#153 | 33 |
| - | Inbox, Trasforma in (B6, spec §2): attività, progetto, evento, routine e obiettivo con il modulo precompilato, conversione solo al salvataggio con Annulla, suggerimenti locali di giorno, ora e progetto. Nessuna migrazione | #172 e la PR di B6 | 33 |
| - | Android e sync (A6-A7): riquadri Sincronizza e Attività, sync in background solo Wi-Fi | #154, #155 | 33 |
| - | Tema programmato (A8) e correzione dei test del calendario (A9) | #156, #157 | 33 |
| - | B3 parte 1: durata abituale suggerita nell'editor (`TaskDurationLearner`) e "Proponi il piano ogni mattina" in Impostazioni > Planner, con test (T0.6). ADR 0018 accettato | #158, #159, #164 | 33 |
| - | Codifica dei file (T0.1): BOM e doppia codifica rimossi, `RepositoryEncodingTest` li blocca; `gradle.properties` di nuovo letto per intero; test degli obiettivi di nuovo compilabili | #161 | 33 |

## Da fare

Il piano ordinato, con le istruzioni di ogni punto, è in [PIANO.md](PIANO.md). Restano da eseguire le prove di QA manuale di [QA-manuale.md](QA-manuale.md), comprese quelle delle funzioni nuove. Per le release e i gate, vedi `docs/release.md`.

Step che richiedono Matteo:

- Google Calendar per l'uso continuo: pubblicare la schermata di consenso "In production" (`docs/setup-account.md` §3.3, altrimenti il consenso scade dopo 7 giorni) e controllare che Google Calendar API sia abilitata nel progetto.

Seguiti di Google Calendar (ADR 0008): COUNT e alcune regole mensili ordinali/BYSETPOS (#83), collegamenti agli eventi di progetto, regole di copia per categoria/progetto, importazione aggiornabile di una singola occorrenza e conferme configurabili dei conflitti (#84 e #85) sono su main. Restano le prove manuali con account reali; la schermata OAuth "In production" e l'abilitazione dell'API richiedono Matteo.

Seguiti della sync (ADR 0007, "Conseguenze"): il segnale realtime facoltativo della PR #46 è già su main; l'elenco dei dispositivi si ripulisce a mano e al logout (PR #62, non è una revoca di accesso: una revoca vera richiede un backend, fuori dai vincoli Spark); il timer multi-dispositivo (ADR 0009) è su main dalla PR #62; restano merge per campo e cifratura end-to-end da valutare.

Parti della spec §9 rimandate (lo schema dello step 9 non le blocca):

- Criteri AND/OR annidati su più livelli; livelli bonus e massimo.
- Collegamenti per modelli, regole automatiche di collegamento; tappe condizionali.
- Widget personalizzabili della dashboard: fatti la scheda personalizzabile (9e), il widget Note e i layout per obiettivo (9f); restano altri widget nuovi.

Parti della spec §3 rimandate (ADR 0006): occorrenze in anticipo per le serie dal completamento. Ricorrenze condizionali e dipendenze condizionali sono su main dallo step 13c (ADR 0012).

Parti della spec §3 Projects e Templates/custom fields ancora rimandate dopo lo step 5e: nei modelli le regole automatiche e i criteri di completamento composti; l'aggiornamento delle copie già create non si fa per decisione di Matteo (le copie restano indipendenti).

## QA manuale

La lista unica delle prove manuali ancora da fare è in [docs/QA-manuale.md](QA-manuale.md). Registra lì gli esiti dopo aver eseguito le prove.

## Manuale d'uso

Il manuale rivolto a chi usa l'app è in [docs/manuale.md](manuale.md).
