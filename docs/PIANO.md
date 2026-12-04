# Piano: prossime cose da fare

Ultimo aggiornamento: 2026-12-04 22:16 (Europe/Rome), Claude. È l'unico elenco di ciò che resta da fare.

Come si usa: leggi [REGOLE.md](REGOLE.md) (procedura in ordine), poi prendi il primo punto non spuntato della sequenza. Un punto fatto si spunta così: `**Stato:** [x] (AAAA-MM-GG, <chi>, #PR)`. Una task alla volta; finita una, aspetta l'ok di Matteo.

## Sequenza

Ogni passo è una o più PR piccole. I passi R sono la re-ingegnerizzazione incrementale approvata da Matteo il 2026-12-04 (analisi del codice dello stesso giorno, tra i file di progetto, fuori dal repository): nessuna riscrittura, comportamento invariato, test prima e dopo.

| # | Passo | PR stimate | Stato |
|---|---|---|---|
| 1 | R0: riallineare i documenti di stato | 1 | [x] (2026-12-04, Claude, #175) |
| 2 | R1: test dei ViewModel e confini tra moduli | 3 | [ ] prossimo |
| 3 | R2: chiusura di B4 | 1-2 | [ ] |
| 4 | R3: divisione di ViewModel e composable grandi | 4-5 | [ ] |
| 5 | B5: campi mancanti delle attività | 1 o più | [ ] bloccato: ADR 0019 da approvare |
| 6 | R4: alleggerire `shared/app` | 2 | [ ] |
| 7 | R6: orologio e fuso iniettati | 2 | [ ] |
| 8 | R5: divisione di `feature/tasks`, solo se R2 non basta | 2-3 | [ ] |
| 9 | B2: Google Tasks | 1 o più | [ ] serve l'ADR 0016 |
| 10 | B7: registro attività più ricco | 1 o più | [ ] serve l'ADR di attribuzione |
| 11 | B3 parte 2: Planner con IA | da pianificare | [ ] |
| - | R7: detekt | 1 | [ ] in attesa dell'ok di Matteo |

R6 si può anticipare dentro le funzioni che toccano le date. La pre-release (REL) si fa solo se Matteo la chiede.

## Fatti da conoscere prima di lavorare

- Ultima migrazione: `shared/database/src/commonMain/sqldelight/migrations/32.sqm` (Cestino, tabella `purged_row`): il database è alla versione 33. Una nuova migrazione si chiama `33.sqm` e porta il database a 34.
- Versioni dei payload di sync: attività in `shared/database/.../database/task/TaskSync.kt` (`PAYLOAD_VERSION = 7`), le altre tabelle del modulo attività e dei progetti in `shared/feature/tasks/.../data/SyncPayloads.kt` (`VERSION = 8`), registro in `database/ledger/ActivityLedger.kt` (`PAYLOAD_VERSION = 4`), modelli in `TemplatePayloads.kt` (`VERSION = 1`).
- Backup: `shared/database/src/commonMain/kotlin/.../database/backup/` (`BackupSnapshot.kt`, `SqliteTables.kt`, `BackupCodec.kt`).
- Moduli Gradle: `:apps:android`, `:apps:desktop`, `:shared:core`, `:shared:database`, `:shared:designsystem`, `:shared:app`, `:shared:notifications`, `:shared:sync`, `:shared:feature:{tasks,projects,timer,routines,calendar,goals,analytics,search}`. L'unica dipendenza tra feature è `projects` verso `tasks` (ADR 0018).
- Test del grafo DI: `shared/app/src/desktopTest/.../app/di/KoinGraphTest.kt`. Ingresso delle impostazioni: `shared/app/src/commonMain/.../app/settings/SettingsHub.kt`.
- Git tratta come binario un file di testo salvato in UTF-16: un "Bin" nel diff di un `.md` o `.kt` è un errore di codifica.

---

## Re-ingegnerizzazione

#### R1 Rete di sicurezza: test dei ViewModel e confini tra moduli

**Stato:** [ ] da fare

**Obiettivo.** Prima di dividere qualcosa, fissare con i test il comportamento di oggi e rendere automatico l'ADR 0002.

**PR 1: `TimerViewModel` e `TasksViewModel`.**
- `shared/feature/timer/src/desktopTest/.../presentation/TimerViewModelTest.kt`, con database in memoria e repository veri (`data/`), orologio finto, `Dispatchers.setMain`, sul modello di `RunViewModelTest` delle routine. Casi: `start` per cronometro, countdown e Pomodoro; `pause`/`resume`; `finish` scrive una voce; `discard` non la scrive; secondo avvio con conflitto e `stopActiveAndStartConflicting`; `startBreak` e `startNextPomodoro`; `finishForgottenAt` con ora prima dell'inizio e oltre la mezzanotte; `savePreset`, `deletePreset` dell'ultimo preset.
- La bozza non tracciata nel clone locale di Matteo non passa `spotlessApply` e i test falliscono a runtime (`StateFlow` di un `combine` con `UnconfinedTestDispatcher` non emette come previsto): va riscritta con un approccio diverso, per esempio `advanceUntilIdle` dopo ogni azione.
- `.../feature/tasks/presentation/tasks/TasksViewModelTest.kt`: `setView`, `setFilter`, `setFit`, `setGrouping`, `setLayout`; `saveCurrentView`, `applySavedView`, `deleteSavedView` con Annulla; `startSelecting`, `selectAll`, `requestBatch`, `confirmBatch`, `dismissPreview`; `shiftTimeline`, `timelineToday`; `add` con titolo vuoto.

**PR 2: ViewModel degli editor.** Test di caratterizzazione per `TaskEditorViewModel`, `EventEditorViewModel`, `GoogleEventEditorViewModel`, `GoalEditorViewModel` e `RoutineEditorViewModel`: caricamento, salvataggio, validazioni, elimina e Annulla.

**PR 3: confini tra moduli.** Un test, sul modello di `RepositoryEncodingTest` e senza nuove dipendenze, che scorre import e `build.gradle.kts` e fallisce se un modulo feature dipende da un altro, con la sola eccezione `projects` verso `tasks`.

**Controlli.** `desktopTest` dei moduli toccati, `KoinGraphTest`, spotless.

#### R2 Chiusura di B4

**Stato:** [ ] da fare

**Obiettivo.** `feature/tasks` tiene dei progetti solo ciò che gli serve davvero. Oggi contiene ancora `domain/ProjectContracts.kt`, `domain/Milestones.kt`, `Project` in `domain/Task.kt`, e `data/SyncPayloads.kt` serializza anche tabelle dei progetti, dei campi e dei modelli.

**Prima del codice.** Per l'ADR 0018 (decisioni 3 e 4) le interfacce lette da `tasks` e il vocabolario comune restano in `tasks`: spostarli in `projects` invertirebbe la dipendenza. Fai l'elenco di cosa si può spostare senza invertirla (a partire dai payload usati solo dai repository dei progetti) e aggiorna l'ADR. Se serve cambiare quelle decisioni, per esempio portando tipi in `shared/core`, chiedi l'ok a Matteo.

**Vincoli.** Formato di sync e di backup identico (nomi di tabelle e payload, versioni), nessuna migrazione, stesso numero di test verdi o di più.

#### R3 Divisione di ViewModel e composable grandi

**Stato:** [ ] da fare. Richiede R1 verde.

**Obiettivo.** Estrarre state holder puri senza cambiare la schermata né registrare nuovi ViewModel in Koin. Solo i 6-8 casi più grandi.

- `TasksViewModel.kt` (585 righe), obiettivo sotto 350: `TaskListControls(listSettings, scope)` per vista, filtri, raggruppamento, disposizione e timeline; `SavedViewActions(savedViews, ids, queue, scope)`; `TaskSelectionController(runner: TaskBatchRunner, queue, scope)`. Il ViewModel le crea nel costruttore e inoltra i metodi pubblici.
- `GoalEvaluator.kt` (602 righe): `evaluateCompound` in `CompoundEvaluator.kt`, `evaluateOutcome` in `OutcomeEvaluator.kt`, `forecast` e `risk` in `GoalForecast.kt`, tutte `internal`, senza cambiare firme pubbliche; i test di `shared/feature/goals` restano identici e verdi.
- Poi `PlannerViewModel` (572), `ProjectsViewModel` (430), `TaskEditorViewModel` (398) e i composable `RecurrenceDialog`, `AppShell`, `GoalEditor`.

**Controlli.** Un commit per voce; comando completo di REGOLE.md §6.1.

#### R4 Alleggerire `shared/app`

**Stato:** [ ] da fare

Le sezioni delle Impostazioni si registrano dai moduli (elenco di sezioni via Koin) e `SettingsHub` resta un elenco; Luoghi, Checklist, Cestino e conversione dall'Inbox vanno nel modulo che possiede i dati, dove la dipendenza lo permette. `KoinGraphTest` protegge il cablaggio.

#### R5 Divisione di `feature/tasks`

**Stato:** [ ] da fare, solo se R2 non basta

Moduli separati per campi personalizzati e modelli e per l'Inbox, con aggiornamento dell'ADR 0002 (le dipendenze tra moduli si decidono nell'ADR prima del codice). Finché non si fa, basta una regola sui package verificata dal test di R1.

#### R6 Orologio e fuso iniettati

**Stato:** [ ] da fare

`Clock` e fornitore del fuso in `shared/core`; si sostituiscono gli usi diretti di `Clock.System` e `TimeZone.currentSystemDefault` man mano che si toccano i moduli, con test sull'ora legale e sulla mezzanotte.

#### R7 Detekt

**Stato:** [ ] in attesa dell'ok di Matteo (dipendenza nuova, REGOLE.md §3)

Detekt con soglie realistiche accanto a ktlint.

---

## Funzioni

Qui l'obiettivo di ciascuna; istruzioni, criteri di accettazione ed effetti collaterali nel file di `piano/`.

#### B5 Campi mancanti delle attività

**Stato:** [ ] bloccato: l'[ADR 0019](adr/0019-campi-attivita.md) è scritto (#171) e aspetta l'approvazione di Matteo.

Le attività hanno data di inizio, data preferita, stima minima e massima, contrassegno "opportunistica", difficoltà facoltativa. Istruzioni: [piano/B5-campi-attivita.md](piano/B5-campi-attivita.md) (il passo 0, l'ADR, è fatto).

#### B2 Google Tasks bidirezionale e attività senza durata

**Stato:** [ ] da fare; prima l'ADR 0016.

Istruzioni: [piano/B2-google-tasks.md](piano/B2-google-tasks.md).

#### B7 Registro attività più ricco

**Stato:** [ ] da fare; prima l'ADR di attribuzione.

Quantità, qualità, energia, attribuzione di una voce a più elementi senza doppi conteggi, import CSV e JSON. Istruzioni: [piano/B7-registro.md](piano/B7-registro.md).

#### B3 parte 2: Planner con IA via OpenRouter

**Stato:** [ ] da fare

**Prima del codice.** Rileggi `docs/adr/0017-planner-ai-automation.md` e chiedi l'approvazione della parte 2. L'ADR deve dire e verificare: solo modelli gratuiti (lista codificata nell'app, controllata sulla pagina prezzi di OpenRouter al momento della scrittura); un account senza carta (verifica sul sito, non a memoria: se serve la carta, l'IA è esclusa dal progetto e la task si ferma); limite di 200 richieste al giorno contato nell'app (contatore del dispositivo, azzerato a mezzanotte locale); la chiave la inserisce Matteo, custodita in Android Keystore o DPAPI, mai nel repository e mai sincronizzata; dati inviati minimi (titoli e durate, nessuna nota); consenso esplicito e interruttore; l'app funziona del tutto anche senza IA; ogni proposta è spiegata e va confermata (E2 della spec).

**Passi (dopo l'approvazione).**
1. Modulo o cartella `shared/sync/.../ai/` (o un modulo dedicato se l'ADR lo decide): `OpenRouterClient` con Ktor (già presente), un'interfaccia `PlanAdvisor` in `shared/core` così il Planner non dipende dal client, e un'implementazione "nessuna IA" che restituisce vuoto.
2. Custodia della chiave: stesso meccanismo dei token Google (`DesktopGoogleTokens` usa DPAPI; Android usa Keystore). File `ai.bin` su Windows.
3. Contatore giornaliero: chiave del dispositivo in `KeyValueStore` (scope DEVICE), testato con un orologio finto (mezzanotte, 199, 200, blocco).
4. Impostazioni > Planner > Assistente IA: interruttore, campo chiave (mascherato), consenso con testo chiaro su cosa viene inviato, contatore delle richieste usate oggi.
5. Proposta del piano della giornata o della settimana: la richiesta contiene solo titoli e durate; la risposta viene validata (formato, id esistenti, durate plausibili) e mostrata come proposta con spiegazione; nulla viene applicato senza conferma.
6. Classificazione delle voci dell'Inbox: proposta di tipo, progetto, priorità; mai applicata in automatico.
7. Fallimenti (rete, limite raggiunto, risposta non valida): messaggio italiano, l'app continua senza IA.
8. Test con client finto: limite, risposta non valida, nessuna chiave, consenso spento (nessuna chiamata di rete).

**Criteri.** Con IA spenta o senza chiave tutto funziona come oggi; con IA accesa nessuna proposta viene applicata senza conferma; nessun dato oltre titoli e durate esce dal dispositivo; mai oltre 200 richieste al giorno.

**Verifiche.** Test del modulo, `KoinGraphTest`, desktop e Android; controllo a mano con `grep` che nessuna chiave sia nel repository.

**Effetti.** Nuova dipendenza di rete verso OpenRouter (nessuna nuova libreria). Manuale §4.1 e §5.2 (Assistente IA, privacy); QA-manuale.

#### REL Pre-release

**Stato:** solo su richiesta di Matteo; `0.2.0-alpha.3` è saltata (decisione del 2026-12-03). Dopo `0.2.0-alpha.2` sono arrivate molte funzioni non provate a mano: una pre-release darebbe una base per la QA e un punto di ritorno.

Segui [release.md](release.md) e l'[ADR 0003](adr/0003-versioning.md). L'agente prepara tutto (versione in `gradle.properties`, `scripts/release-changelog.sh`, controlli) e si ferma: il workflow `Release` lo lancia solo Matteo.

---

## Più avanti

- Decisioni di Matteo del 2026-12-01: PIN o biometria (S11, poi Privacy Center e cifratura con ADR), Duplica con nuove date per i modelli (S6), export selettivi ICS, Excel e PDF e ripristino selettivo (S13), altre lingue (S7), motore Trigger, Condizioni, Azioni ed escalation dei promemoria (S12, insieme a B3 parte 2).
- Spec §6: timer a intervalli e progressivi e profili audio. Spec §12: feature flag, export della configurazione, precedenze per modulo; gamification.
- Spec §8: tragitto punto-punto, decisione di prodotto aperta (richiede una fonte di routing esterna non disponibile offline).
- Spec §9 rimandata: criteri AND/OR annidati su più livelli, livelli bonus e massimo, collegamenti per modelli e regole automatiche di collegamento, tappe condizionali, altri widget della dashboard.
- Spec §3 rimandata: occorrenze in anticipo per le serie dal completamento; nei modelli, regole automatiche e criteri di completamento composti (le copie già create restano indipendenti per decisione di Matteo).
- Spec §4 rimandata: passi condizionali, varianti personalizzate, modelli collegati con propagazione.
- Sync (ADR 0007): merge per campo e cifratura end-to-end da valutare; la revoca vera di un dispositivo richiede un backend, fuori dal piano Spark.

## Note tecniche aperte

- Due ADR con numero 0005 (non rinumerati, si citano per nome intero).

## Decisioni già prese

- 2026-12-04 (Matteo): approvata la re-ingegnerizzazione incrementale con l'ordine della tabella "Sequenza".
- 2026-12-03: ADR 0018 accettato con la strada A. ADR 0014 (Cestino) e 0015 (backup su Drive) accettati. ADR 0017 accettato come quadro di regole per il Planner con IA; la parte 2 non parte finché non è verificato che OpenRouter sia gratuito senza carta. La pre-release la pubblica solo Matteo.
- 2026-12-01: decisioni di prodotto S1-S15 nella [mappa di implementazione](requirements/implementation-map-v0.3.md).

## A carico di Matteo

- Prove manuali su dispositivi e installazioni reali ([QA-manuale.md](QA-manuale.md)): sync su due dispositivi, notifiche, Google Calendar reale, timer multi-dispositivo, widget, funzioni Windows, Drive, Cestino, A1-A9, B6.
- Approvare gli ADR (0019 per B5, poi 0016, attribuzione del registro, parte IA) e dire se vuole detekt (R7).
- Backup su Drive: abilitare la Drive API e lo scope `drive.file`, se non già fatto ([setup-account.md](setup-account.md) §3).
- Abilitare la Tasks API e aggiungere lo scope (B2); inserire la chiave OpenRouter (parte IA).
- Decidere quando lanciare le prossime release.

## Punti chiusi

Le istruzioni dei punti chiusi sono nella storia di Git; esiti e controlli in [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md).

| Punto | Chiuso |
|---|---|
| T0.1 Codifica e BOM | [x] (2026-12-03, Claude, commit `bb0eae5`) |
| T0.2 Stato degli ADR e T0.3 allineamento dei documenti | [x] (2026-12-03, Claude) |
| T0.4 Manuale d'uso, T0.5 test di A6 e A7, T0.6 B3 parte 1 | [x] (2026-12-03, Claude) |
| T0.7 Luoghi, T0.8 impaginazione checklist, T0.9 sync solo Wi-Fi | [x] (2026-12-03, Claude, #166, #167, #168) |
| B4 (T1) Progetti in un modulo separato | [x] (2026-12-04, commit a nome di Matteo Pinna, #169 e #170); il seguito è R2 |
| B6 (T3) Inbox verso gli altri tipi | [x] (2026-12-04, core in #172, completato da Claude in #173) |
| T7 Debito tecnico | assorbito in R1 (test) e R3 (divisioni); nessuna parte è su `main` |
