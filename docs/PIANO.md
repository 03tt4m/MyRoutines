# Piano: prossime cose da fare

Ultimo aggiornamento: 2026-12-03 11:56 (Europe/Rome), Claude. Sostituisce `istruzioni-task.md`, `debito-tecnico.md` e le liste "Da fare" sparse negli altri documenti.

Come si usa: leggi [REGOLE.md](REGOLE.md) (procedura in ordine), poi prendi il primo punto non spuntato. Un punto fatto si spunta così: `**Stato:** [x] (AAAA-MM-GG, <chi>, #PR)`. Le istruzioni sono pensate per essere eseguite senza altro contesto che il repository. Una task alla volta; finita una, aspetta l'ok di Matteo.

## Decisioni già prese (2026-12-03)

- Ordine: T0.4, T0.5, T0.6; poi una PR di soli documenti con le direttive di implementazione per B4, B5, B6, B2, B7 e il debito tecnico (fatta, cartella `docs/piano/`; B3 con l'IA esclusa); poi le funzioni: B4 (progetti in modulo), B5 (campi attività), B6 (Inbox verso altri tipi), B2 (Google Tasks), B3 parte 2 (IA), B7 (registro più ricco), debito tecnico.
- ADR 0014 (Cestino) e 0015 (backup su Drive): accettati, coerenti con il codice su `main` (nell'ADR 0015 corretta la frequenza della copia automatica: all'avvio se l'ultima ha più di 20 ore).
- ADR 0017 (Planner con IA): accettato come quadro di regole per la parte 2 (modelli gratuiti, 200 richieste al giorno, chiave locale, consenso, proposte da confermare). La parte 1 è completa dal 2026-12-03 (T0.6). La parte 2 non parte finché non è verificato che OpenRouter sia gratuito senza carta.
- Ordine dal 2026-12-03 (Matteo): T0.7, T0.8, T0.9, poi B4 in due PR (prima il taglio dei legami dalle attività verso i progetti, poi il modulo), poi B5 e il resto. Matteo ha approvato l'ADR 0018 con la strada A.
- La pre-release la pubblica solo Matteo. `0.2.0-alpha.3` per ora è saltata (decisione di Matteo del 2026-12-03): le funzioni non aspettano la release.
- Decisioni di prodotto S1-S15 (2026-12-01): nella [mappa di implementazione](requirements/implementation-map-v0.3.md).

## Cosa resta da implementare, in ordine

Solo i passaggi; i dettagli sono nel punto indicato e nei file di `piano/`. Ogni passaggio è una PR.

1. B4, PR 1: interfacce `ProjectCatalog`, `MilestoneSource`, `ProjectTemplateStore`, tipi comuni e selettore colore in `feature/tasks` (T1, passi 1 e 2).
2. B4, PR 2: modulo `shared/feature/projects`, spostamento di file e test, Koin, eccezione nell'ADR 0002 (T1, passi da 3 a 6).
3. B5: ADR dei campi attività da approvare; poi migrazione, dominio, dati e sync, Planner, interfaccia (T2).
4. [x] B6: tipi e repository, shell, editor precompilati, suggerimenti locali (T3). (2026-12-04 21:59, Claude)
5. B2: ADR 0016 da approvare; Tasks API e scope abilitati da Matteo; poi schema, regola senza durata, accesso, sync, Android, impostazioni (T4).
6. B7: ADR di attribuzione da approvare; poi schema, dati, interfaccia, statistiche, import ed export (T6).
7. Debito tecnico: test di `TimerViewModel` e `TasksViewModel`, divisione di `TasksViewModel` e `GoalEvaluator` (T7).

Fuori da questa sequenza: B3 parte 2 con l'IA (T5), non pianificata nel dettaglio; release (R1), solo su richiesta di Matteo; Fase 3.

## Fatti da conoscere prima di lavorare

- Ultima migrazione: `shared/database/src/commonMain/sqldelight/migrations/32.sqm` (Cestino, tabella `purged_row`): il database è alla versione 33. Una nuova migrazione si chiama `33.sqm` e porta il database a 34.
- Payload sync delle attività: `shared/feature/tasks/.../data/SyncPayloads.kt` (`const val VERSION`).
- Backup: `shared/database/src/commonMain/kotlin/.../database/backup/` (`BackupSnapshot.kt`, `SqliteTables.kt`, `BackupCodec.kt`).
- Moduli Gradle: `:apps:android`, `:apps:desktop`, `:shared:core`, `:shared:database`, `:shared:designsystem`, `:shared:app`, `:shared:notifications`, `:shared:sync`, `:shared:feature:{tasks,timer,routines,calendar,goals,analytics,search}`.
- Test del grafo DI: `shared/app/src/desktopTest/.../app/di/KoinGraphTest.kt`. Ingresso delle impostazioni: `shared/app/src/commonMain/.../app/settings/SettingsHub.kt`.
- Git tratta come binario un file di testo salvato in UTF-16: un "Bin" nel diff di un `.md` o `.kt` è un errore di codifica.

---

## Fase 0. Correzioni

#### T0.1 Codifica e BOM

**Stato:** [x] (2026-12-03 11:41, Claude, commit `bb0eae5`; ADR 0017 già corretto con la PR #160). Oltre ai file elencati: BOM tolto anche da `gradle.properties`, doppia codifica corretta in `Task.sq` e `SqlTaskRepository.kt`, il nuovo `RepositoryEncodingTest.kt` sostituisce `StringResourcesEncodingTest.kt`. Corretto a parte un test degli obiettivi che su `main` non compilava (commit `4d3bf10`).

**Obiettivo.** Nessun BOM e nessuna doppia codifica nel repository, con un test che lo impedisce.

**Passi.**
1. Togli i primi tre byte `EF BB BF` da `CHANGELOG.md`, `.github/workflows/release.yml`, `Task.sq`, `TaskEditor.kt`, `PlaceSelector.kt`, `SqlTaskRepository.kt`, `Destination.kt`, `DestinationContent.kt`, `AppModule.kt`, `StandaloneChecklistViewModel.kt`, `StandaloneChecklistDetailScreen.kt`, `StandaloneChecklistScreen.kt`. Da Git Bash: `sed -i '1s/^\xEF\xBB\xBF//' <file>`. Non cambiare altro.
2. Estendi `shared/app/src/desktopTest/kotlin/it/matteopinna/myroutines/app/resources/StringResourcesEncodingTest.kt` (o aggiungi un test accanto) in modo che scorra `docs/**/*.md`, `changelog.d/*.md`, `*.kt`, `*.sq`, `*.sqm`, `*.kts`, `*.yml`, `*.xml` del repository e fallisca se: il file inizia con BOM o con `FF FE`/`FE FF` (UTF-16); non è UTF-8 valido; contiene i marcatori di doppia codifica U+252C, U+251C, U+00C3 seguito da un carattere accentato, U+00E2 seguito da U+20AC. Escludi `build/`, `.gradle/`, `.kotlin/` e il test stesso. Il test trova la radice risalendo fino a `settings.gradle.kts`.

**Criteri.** `git grep -lI $'\xEF\xBB\xBF'` non trova nulla; il test è verde; con un file di prova che contiene U+252C seguito da U+00BA il test fallisce (verificalo una volta, poi ripristina).

**Verifiche.** `spotlessCheck`, `:shared:app:desktopTest`, build Android e desktop. Nessun cambio di comportamento; controlla che `release.yml` inizi con `name:`.

#### T0.2 Stato degli ADR

**Stato:** [x] (2026-12-03 11:30, Claude, PR di riordino documentazione)

ADR 0014 e 0015 accettati; 0017 accettato come quadro con parte 1 incompleta; nota sul doppio 0005 in entrambi gli ADR 0005. 0017 ricodificato in UTF-8 (era UTF-16 con doppia codifica).

#### T0.3 Allineare STATO, mappa, documenti di lavoro

**Stato:** [x] (2026-12-03 11:30, Claude, PR di riordino documentazione)

`STATO.md` e mappa v0.3 riallineati a `main` (`6746cba`, PR fino alla #159, database 33). `.lavoro-corrente.md` assorbito nella sezione "In corso" di `STATO.md`. `debito-tecnico.md` assorbito in questo piano (sezione "Debito tecnico").

#### T0.4 Manuale d'uso

**Stato:** [x] (2026-12-03 10:50, Claude, PR di T0.4). Luoghi, spostamenti e checklist sono descritti come stanno nel codice; i difetti trovati sono in T0.7 e T0.8.

**Obiettivo.** `docs/manuale.md` descrive tutto ciò che è su `main`.

**Passi.**
1. Cambia la riga 3 "Versione descritta: 0.1.0-alpha.2" nella versione dell'ultima pre-release pubblicata (oggi `0.2.0-alpha.2`; se prima è uscita alpha.3, quella).
2. Aggiungi la sezione "Luoghi e spostamenti" in 4.4 o in una sottosezione dedicata: cos'è un luogo, come si creano luoghi e spostamenti tipici con durata (`shared/app/.../settings/PlacesScreen.kt`), selettore luogo e "luogo successivo" nell'editor attività (`presentation/editor/PlaceSelector.kt`). Leggi il codice per descrivere solo ciò che c'è.
3. Controlla che esistano e siano corretti i paragrafi su: checklist standalone, istanza unica Windows e ripristino della finestra (§8), scorciatoie Ctrl+K, Ctrl+Z, Ctrl+N, Ctrl+/, Ctrl+1…9 (§9), pulsante Sincronizza nella barra laterale, Cestino (§10), backup su Drive (§10: Salva ora, copia giornaliera, ultime 10 copie, ripristino), riquadri Sincronizza/Attività (§7), sync solo Wi-Fi (§10), tema programmato (§5.2), conversione e completamento del padre (§4.4). Dove manca, aggiungilo. Durate abituali e "Proponi ogni mattina" si descrivono in T0.6, non qui.
4. §11 "Funzioni non ancora disponibili": aggiorna con ciò che resta davvero (Google Tasks, IA, campi attività, Inbox verso altri tipi, PIN/biometria, export, lingue, timer a intervalli).

**Criteri.** Ogni funzione elencata in STATO come su `main` ha un paragrafo nel manuale; il manuale non descrive funzioni assenti dal codice.

#### T0.5 Test mancanti di A6 e A7

**Stato:** [x] (2026-12-03 10:53, Claude, PR di T0.5). Il lavoro era già su `main` dal commit `dcbd43a` (A7): `BackgroundNetwork.kt` in `commonMain`, usato dai due scheduler, con `BackgroundNetworkTest`; le prove A6 e A7 sono in `docs/QA-manuale.md`. Verificato con `:shared:sync:desktopTest` (82 test, 0 falliti). Trovato il difetto T0.9.

**Obiettivo.** Il vincolo di rete di A7 ha un test, A6 ha prove in QA.

**Passi.**
1. Apri `shared/sync/src/androidMain/kotlin/.../sync/background/SyncScheduler.kt` e `CalendarScheduler.kt`. Estrai la scelta `NetworkType.UNMETERED` o `CONNECTED` in una funzione pura in `commonMain` (per esempio `fun backgroundNetworkType(wifiOnly: Boolean): BackgroundNetwork`, con un enum proprio non legato ad Android) e falla chiamare dagli scheduler. Test in `desktopTest` di `shared/sync`: `wifiOnly=true` dà solo Wi-Fi, `false` qualunque rete.
2. Se estrarla complica troppo, lascia il codice com'è e aggiungi in `docs/QA-manuale.md` le prove di A7 su dispositivo; scrivi nella PR quale scelta hai fatto.
3. In `docs/QA-manuale.md` controlla che A6 abbia le prove: riquadri visibili in "Modifica riquadri", Sincronizza disattivato senza account con "Non collegato", Attività apre la sezione.

**Criteri.** Test verde oppure prova manuale scritta. `./gradlew :shared:sync:desktopTest` verde.

#### T0.6 Completare B3 parte 1 (durate apprese e "Proponi ogni mattina")

**Stato:** [x] (2026-12-03 11:10, Claude, PR di T0.6). Somiglianza lasciata a stessa attività o stesso titolo (ADR 0017 §8); contano solo le voci completate collegate a un'attività. La chiave `planner.duration_learning_enabled` è rispettata (spenta solo se vale `false`) ma non ha un interruttore.

**Perché.** La PR #159 ha lasciato logica senza interfaccia e senza test: `TaskDurationLearner` (`shared/database/.../ledger/TaskDurationLearner.kt`) è usato solo da `TaskEditorViewModel.suggestedEstimateMinutes`, che nessuna schermata legge; `PlannerViewModel.shouldProposeMorningPlan` e `SqlPlannerSource.setProposeEveryMorning`/`setLastProposeDate` non sono chiamati da nessuna UI; non esiste un interruttore in Impostazioni; nessun test copre il learner. Il frammento `changelog.d/b3-apprendimento-durate.md` promette un comportamento che l'utente oggi non vede.

**Obiettivo.** L'utente vede la durata suggerita nell'editor e può far proporre il piano ogni mattina.

**Passi.**
1. Learner: correggi il caso limite per cui una mediana sotto un minuto dà `0` (restituisci almeno 1 minuto, oppure `null` se la mediana è 0). Valuta se estendere la somiglianza a stesso progetto o categoria come dice l'ADR 0017 §8; se non lo fai, l'ADR dice già "stesso task o stesso titolo". Test in `shared/database/src/desktopTest/.../ledger/TaskDurationLearnerTest.kt`: meno di 2 voci (null), 2 voci (media), numero dispari e pari, per id task prima che per titolo, titolo senza distinzione di maiuscole, voci cancellate o non completate escluse, durata sotto un minuto.
2. Editor attività (`presentation/editor/TaskEditor.kt`, `EditorParts.kt`): sotto il campo stima mostra la riga "Di solito ci metti N min" con il pulsante "Usa"; si vede solo se `suggestedEstimateMinutes` non è null e la stima è vuota o diversa. Testi in `strings.xml` del modulo tasks. Rispetta `planner.duration_learning_enabled` se è definito in `SettingKeys.kt` (altrimenti rimuovi la chiave inutilizzata).
3. Impostazioni > Planner (`shared/app/.../settings`, sezione Planner già esistente da A2): interruttore "Proponi il piano ogni mattina" legato a `SettingKeys.plannerProposeEveryMorning`, predefinito spento.
4. Planner (`PlannerScreen.kt`, presentation/planner): quando `shouldProposeMorningPlan` è vero, mostra in alto il riquadro "Piano proposto per oggi" con Applica e Non ora; entrambe chiamano `setLastProposeDate(oggi)` così non riappare lo stesso giorno. Applica usa il flusso di proposta che il Planner ha già per i blocchi (nulla si scrive senza conferma).
5. Test: `PlannerViewModelTest` per `shouldProposeMorningPlan` (spento, acceso senza data, acceso con data di ieri, acceso con data di oggi, cambio di giorno a mezzanotte).
6. Manuale §4.1 e §4.4; correggi il frammento `changelog.d/b3-apprendimento-durate.md` perché descriva anche "Proponi ogni mattina"; voce in `docs/QA-manuale.md`.

**Criteri.** Con almeno due voci completate dello stesso titolo, l'editor mostra la stima e "Usa" la compila; l'interruttore compare, si salva e dopo il riavvio resta; il riquadro appare una volta al giorno e non si ripresenta dopo Applica o Non ora.

**Verifiche.** `:shared:database:desktopTest`, `:shared:feature:tasks:desktopTest`, `:shared:feature:calendar:desktopTest`, `KoinGraphTest`, build Android e desktop.

#### T0.7 Luoghi: la scelta nell'editor non si salva

**Stato:** [x] (2026-12-03 11:44, Claude, PR di T0.7)

**Difetto (dal codice).** In `shared/feature/tasks/.../data/SqlTaskRepository.kt` `updateDetails` passa `placeId = null` e `nextPlaceId = null`, la creazione passa `place_id = null` e `next_place_id = null`, e il mapper `toDomain` non legge le due colonne: la scelta fatta in `PlaceSelector` si perde. In `PlacesScreen.kt` non c'è un modulo per creare spostamenti (`PlaceViewModel.saveMovement` non è chiamato da nessuna schermata) né per modificare un luogo. In `PlaceSelector.kt` non si può tornare a Nessuno, e il cestino accanto al luogo scelto elimina il luogo, non l'assegnazione.

**Passi.**
1. Repository: salva e rileggi `placeId` e `nextPlaceId` in creazione, aggiornamento e mapper; controlla le copie (`TaskRecurrences`, modelli). Test in `SqlTaskRepositoryTest`: salva, rileggi, togli, luogo eliminato.
2. `PlaceSelector`: voce Nessuno per togliere l'assegnazione; niente eliminazione del luogo dall'editor. Testi in `strings.xml`.
3. `PlacesScreen`: modulo per creare uno spostamento (partenza, arrivo, durata maggiore di zero) e modifica di un luogo. Testi in `strings.xml`.
4. Manuale §4.4 e §4.12, frammento `corretto-luoghi.md`, prove in `docs/QA-manuale.md`.

#### T0.8 Checklist: impaginazione dell'elenco

**Stato:** [x] (2026-12-03 11:54, Claude, PR di T0.8)

**Difetto (dal codice, non provato a mano).** In `shared/app/.../settings/StandaloneChecklistScreen.kt` il titolo della pagina e il campo "Nome checklist" hanno `Modifier.width(1.dp)`.

**Passi.** Sostituisci con `Modifier.weight(1f)`, sposta i testi in `strings.xml` di `shared/app`, usa icone Material Rounded al posto dei caratteri di spunta in `StandaloneChecklistDetailScreen.kt`. Manuale §4.11 (togli il limite noto), frammento `corretto-checklist.md`, prova in `docs/QA-manuale.md`.

#### T0.9 Sync solo Wi-Fi: il lavoro una tantum già in coda tiene il vecchio vincolo

**Stato:** [x] (2026-12-03 11:56, Claude, PR di T0.9; non provato su dispositivo). Differenza rispetto ai passi: si sostituisce il lavoro a ogni cambio di preferenza, anche con la coda vuota, perché anche un lavoro di solo scaricamento avrebbe tenuto il vincolo vecchio.

**Difetto (dal codice).** In `shared/sync/src/androidMain/.../sync/background/SyncScheduler.kt` e `CalendarScheduler.kt`, quando cambia `sync.wifi_only` si richiama `scheduleNow()`, che usa `ExistingWorkPolicy.KEEP`: un lavoro "now" già in attesa resta con il vincolo di rete precedente. Il periodico usa `UPDATE` ed è a posto.

**Passi.** Dai a `scheduleNow` un parametro per la policy e usa `ExistingWorkPolicy.REPLACE` solo quando cambia la preferenza, e solo se c'è davvero un lavoro da fare (coda non vuota); negli altri casi resta `KEEP`. Metti la scelta della policy in una funzione pura in `commonMain` accanto a `backgroundNetwork`, con test. Prova su dispositivo in `docs/QA-manuale.md`.

---

### Fase 1. Pre-release di controllo

#### R1 Pre-release `0.2.0-alpha.3`

**Stato:** saltata per ora (decisione di Matteo del 2026-12-03): non blocca B4 né le altre funzioni. Si riprende solo se Matteo la chiede.

Motivo per farla, quando servirà: Dopo `0.2.0-alpha.2` sono arrivati Cestino, backup su Drive, A1-A9 e B3 parte 1, e nessuno è provato a mano. Una pre-release dà a Matteo una base per la QA e un punto di ritorno prima del refactor.

**Passi.** Segui `docs/release.md` e `docs/adr/0003-versioning.md`: `scripts/release-changelog.sh 0.2.0-alpha.3` unisce i frammenti di `changelog.d/`, poi workflow GitHub `Release`. Il workflow pubblica davvero una release: lo lancia solo Matteo, con il suo ok esplicito. L'agente prepara tutto (versione in `gradle.properties`, `scripts/release-changelog.sh`, controlli) e si ferma. Il CHANGELOG aggiornato è obbligatorio (REGOLE.md §9). Non avviare la CI manuale per altro.

---

### Fase 2. Funzioni

#### T1. B4: Progetti in un modulo separato

**Direttive di esecuzione:** [piano/B4-progetti.md](piano/B4-progetti.md). Si esegue in due PR: la prima con i passi 1 e 2, la seconda con i passi da 3 a 6. Il controllo del codice mostra dipendenze nei due sensi: l'[ADR 0018](adr/0018-projects-module.md), riscritto e da approvare, propone che `projects` dipenda da `tasks` (eccezione all'ADR 0002). Con l'approvazione, il criterio qui sotto "nessun modulo feature dipende da un altro" vale con questa sola eccezione, e i passi del file sostituiscono quelli elencati qui.

**Stato:** [ ] da fare


**Obiettivo.** Nuovo modulo `:shared:feature:projects` con tutto ciò che riguarda i progetti, senza alcun cambio per l'utente e senza migrazioni.

**Prima del codice.** Correggi e fai approvare l'ADR 0018 (`docs/adr/0018-projects-module.md`, ora solo in locale; aggiungilo al branch). Deve contenere: elenco file per file di cosa si sposta (vedi problema 7, ricontrolla con `grep -rln "Project" shared/feature/tasks/src/commonMain`), i contratti in `shared/core` (nomi e firme: per esempio un'interfaccia che permetta ai progetti di leggere e contare le attività e alle attività di conoscere nome e stato del progetto), l'ordine dei passi, i punti dove `calendar`, `analytics`, `search`, `goals` o `app` usano oggi classi di progetto, e come si evita che un modulo feature dipenda da un altro (ADR 0002). Fermati per l'approvazione.

**Passi (dopo l'approvazione).** Ogni passo è un commit con i controlli verdi (controlli di REGOLE.md §6, più `:shared:feature:tasks:desktopTest`):
1. Crea il modulo: cartella `shared/feature/projects`, `build.gradle.kts` sul modello di `shared/feature/goals`, riga `include(":shared:feature:projects")` in `settings.gradle.kts`, dipendenze solo da `:shared:core`, `:shared:database`, `:shared:designsystem`.
2. Definisci in `shared/core` i contratti (interfacce, tipi di dato semplici) che oggi i progetti prendono direttamente da `feature/tasks`. Fai implementare le interfacce a `feature/tasks`. Nessun file ancora spostato.
3. Sposta il dominio: `ProjectContent`, `ProjectOverview`, `ProjectHistory`, `CustomFields`, `Templates` (solo la parte progetto; se i campi personalizzati servono anche alle attività, lasciali dove sono e esponili con un contratto in `shared/core`) e i modelli `Project`, `ProjectDetails`, `ProjectMilestone`. Mantieni i nomi dei package coerenti con il nuovo modulo.
4. Sposta i repository e i payload di sync progetto (`SqlProjectRepository`, `SqlProjectDetailsRepository`, `ProjectEvents`, e ciò che serve di `SyncPayloads.kt`/`TemplatePayloads.kt`). Il formato di sync e di backup non cambia: stessi nomi di tabelle e di payload, stessa versione.
5. Sposta `presentation/projects/*` (12 file) e i ViewModel.
6. Moduli Koin: crea `ProjectsModule` nel nuovo modulo; togli le registrazioni dal `TasksModule`; registra il nuovo modulo dove oggi si registrano gli altri (`shared/app/.../di/AppModule.kt`).
7. Aggiorna gli import in `shared/app` (schermata Progetti e navigazione) e negli altri moduli.
8. Sposta anche i test dei progetti nel nuovo modulo.

**Criteri.** `shared/feature/tasks` non contiene più file con "Project" nel nome né le schermate di progetto (restano i riferimenti `project_id`); nessun modulo feature dipende da un altro modulo feature; `KoinGraphTest` costruisce il grafo Windows e risolve tutte le schermate; stesso numero di test verdi di prima; nessuna migrazione, nessun cambio di backup o sync.

**Verifiche.** `spotlessCheck`, `desktopTest` di tasks, projects, calendar, analytics, goals, search e app, `KoinGraphTest`, `:apps:android:assembleDebug`, `:apps:desktop:createDistributable` se disponibile.

**Effetti.** Cambiano package e import: segnalalo come breaking per chi ha branch aperti. Una task e nessun'altra sugli stessi file.

**Manuale.** Nessuna modifica: non cambia nulla per l'utente. Aggiorna `docs/adr/0002-modules.md` con il nuovo modulo.

#### T2. B5: Campi mancanti delle attività

**Direttive di esecuzione:** [piano/B5-campi-attivita.md](piano/B5-campi-attivita.md).

**Stato:** [ ] da fare


**Obiettivo.** Le attività hanno data di inizio, data preferita, stima minima e massima, contrassegno "opportunistica", difficoltà facoltativa.

**Prima del codice.** ADR breve (numero libero successivo, controlla `docs/adr/`) con lo schema, la nuova versione del payload e la compatibilità con le versioni precedenti (che ignorano i campi nuovi). Approvazione di Matteo.

**Passi.**
1. Migrazione `shared/database/src/commonMain/sqldelight/migrations/33.sqm`: `ALTER TABLE task ADD COLUMN` per `start_date TEXT`, `preferred_date TEXT`, `estimate_min_minutes INTEGER`, `estimate_max_minutes INTEGER`, `opportunistic INTEGER NOT NULL DEFAULT 0`, `difficulty INTEGER` (valori da 1 a 5, nullo se non indicato). Aggiorna la definizione di `task` e le query in `Task.sq`, mantenendo l'ordine delle colonne coerente con le insert esistenti (controlla tutte le `insert` che riempiono `task`: `SqlTaskRepository`, `TaskRecurrences`, `ReminderCopier`, `GoogleCopier`, `TemplatePayloads`, backup e test).
2. Dominio: aggiungi i campi a `domain/Task.kt` con default (`null`/`false`); validazione: inizio non dopo la scadenza, minima non sopra la massima, `estimate_minutes` (stima attuale) resta il valore principale.
3. `SqlTaskRepository`: lettura e scrittura dei nuovi campi, `recordTask` nella stessa transazione (outbox). Le ricorrenze copiano i campi nelle istanze nuove.
4. Sync: in `SyncPayloads.kt` incrementa `VERSION`; il decode di un payload vecchio assegna i default; un payload con campi sconosciuti viene ignorato senza errore. Test per entrambi i versi.
5. Backup: `BackupSnapshot`/`SqliteTables` includono le nuove colonne; il ripristino di un backup vecchio funziona (test).
6. UI: nell'editor, parte "Avanzate" (`presentation/editor/TaskEditor.kt`, `EditorParts.kt`): selettori di data (riusa quelli condivisi), campi stima min/max, interruttore "Opportunistica", scelta difficoltà. Filtri in `TaskListFilters.kt` per opportunistiche, con inizio nel futuro ("Non ancora iniziate") e difficoltà.
7. Planner (`shared/feature/calendar/.../domain/planner/DayPlanner.kt`): una attività con `start_date` futura non viene proposta; la data preferita pesa come un bonus (nuovo fattore spiegato nel "Perché"); le opportunistiche sono proposte solo nei buchi e mai sopra le Essenziali. Tutti i test esistenti del Planner passano senza modifiche con i valori di default.
8. Il Planner usa la stima: media di min e max solo se `estimate_minutes` è vuoto; documentalo.

**Criteri.** Migrazione applicata su un database della 32 conserva i dati; payload vecchio e nuovo si leggono; backup vecchio si ripristina; nessuna opportunistica sopra una Essenziale nel piano; filtri funzionanti.

**Verifiche.** Test di migrazione (cerca come sono fatti quelli esistenti con `grep -rn "migrat" shared/database/src/*Test`), `SqlTaskRepositoryTest`, test sync, test backup, `DayPlannerTest`, `KoinGraphTest`, build Android e desktop.

**Effetti.** Cambia lo schema e il payload di sync: versioni vecchie dell'app ignorano i campi nuovi (da dichiarare nell'ADR). Manuale §4.4 e §4.1; frammento `aggiunto-campi-attivita.md`.

#### T3. B6: Conversione dall'Inbox verso gli altri tipi

**Direttive di esecuzione:** [piano/B6-inbox-altri-tipi.md](piano/B6-inbox-altri-tipi.md). Verificato sul codice di `main` il 2026-12-03.

**Stato:** [x] (2026-12-04 21:59, Claude, #173): editor precompilati, suggerimenti locali, test e documenti; corretti i difetti del core integrato con la #172. Prove manuali in QA-manuale §3.2.


**Obiettivo.** Da una voce dell'Inbox, "Trasforma in" offre Attività, Progetto, Evento, Routine, Obiettivo. Ogni tipo apre il proprio editor precompilato col testo, e `inbox_item.converted_type` registra il tipo scelto.

**Passi.**
1. Leggi `presentation/inbox/InboxViewModel.kt` (oggi `convertToTask` e `openTaskEvents`), `InboxScreen.kt`, `domain/Repositories.kt` (InboxRepository), `InboxItem.sq` e il codice che già scrive `converted_type`.
2. Nuovo evento di navigazione in `InboxViewModel`: `data class OpenConversion(type, itemId, text)` in un `Channel`, sul modello di `openTaskEvents`. L'Inbox non dipende dagli altri moduli feature: passa il comando fuori con callback `onConvert(type, itemId, text)` in `InboxScreen`.
3. `shared/app/.../shell/DestinationContent.kt`: ramo Inbox riceve le callback e porta alla destinazione giusta con una bozza precompilata, come per `pendingTaskId`: aggiungi uno stato `pendingDraft` (tipo, testo, id voce) in `AppViewModel`/navigazione. Gli editor da precompilare: `ProjectEditor` (progetti; dopo B4 nel nuovo modulo), `EventEditor` (`shared/feature/calendar/.../presentation/EventEditor.kt`, titolo), `RoutineEditor` (`shared/feature/routines/.../presentation/RoutineEditor.kt`, nome), `GoalEditor` (`shared/feature/goals/.../presentation/GoalEditor.kt`, titolo).
4. La voce risulta convertita (sparisce dall'Inbox, `converted_type` valorizzato) solo quando l'elemento è stato salvato; se l'utente annulla l'editor la voce resta nell'Inbox. Prevedi un callback `onSaved(id)` verso l'Inbox o una funzione dell'`InboxRepository` `markConverted(itemId, type)` chiamata dal punto di salvataggio. Annulla (undo) deve riportare la voce com'era.
5. Menu "Trasforma in": voci con icone Material Rounded e testi in `strings.xml`.
6. Secondo passo, suggerimenti locali senza IA: nel testo della voce riconosci date e orari italiani ("domani", "venerdì", "alle 15", "tra 2 giorni", "15/12"), e parole che coincidono con nomi di progetti. Una funzione pura `InboxHints.suggest(text, projects, today)` in `feature/tasks/domain` con test che coprono almeno dieci frasi. Il suggerimento è solo proposto (chip "Proposta: Evento domani alle 15") e si applica con un tocco; mai in automatico.

**Criteri.** Per ogni tipo: l'editor si apre col testo, salvando la voce sparisce e `converted_type` è registrato, annullando la voce resta. Su errore non si apre niente. Indietro riporta alla sezione precedente.

**Verifiche.** Test del ViewModel (tipo scelto, nessun evento su errore), test di `InboxHints`, `KoinGraphTest`, desktop e Android.

**Effetti.** Nessuna migrazione prevista (la colonna esiste). Manuale §3.2; frammento `aggiunto-inbox-altri-tipi.md`.

#### T4. B2: Google Tasks bidirezionale e attività senza durata

**Direttive di esecuzione:** [piano/B2-google-tasks.md](piano/B2-google-tasks.md). Cambiano un punto: i legami tra task Google e attività vanno sincronizzati, altrimenti due dispositivi creano doppioni.

**Stato:** [ ] da fare


**Prima del codice: ADR 0016** (sostituisce 0013, segna 0013 come "sostituito da 0016"). Deve fissare:
- scope `https://www.googleapis.com/auth/tasks` e accesso per dispositivo con lo stesso meccanismo di Calendar e Drive (`AndroidGoogleTokens`, `DesktopGoogleTokens` prendono già l'elenco degli scope; Windows tiene il refresh token in DPAPI, file `tasks.bin`);
- quali liste si sincronizzano, con interruttore per ogni lista;
- corrispondenza lista Google ↔ progetto o categoria (una lista può essere legata a un progetto o a una categoria; scelta in Impostazioni);
- corrispondenza task ↔ attività: titolo, note, scadenza solo come data, completata, un solo livello di sottotask; gli altri campi restano solo nell'app;
- classificazione all'importazione: regole per lista (progetto, categoria, priorità proposti) e conferma dell'utente;
- conflitti: vince l'ultima modifica, la versione persa resta da parte (come `google_calendar`);
- eliminazioni con tombstone coerenti con il Cestino (ADR 0014);
- limiti: Google Tasks non ha orari né ricorrenze;
- regola S2: un'attività senza durata va a Google Tasks (nella lista scelta) e compare nel calendario come elemento di giornata senza orario; con durata diventa un blocco o un evento del calendario come oggi, con la copia su Google Calendar se attiva; vale anche per la conversione dall'Inbox;
- quote gratuite della Tasks API e come si resta sotto (verifica sul sito Google al momento di scrivere l'ADR, non a memoria).

Fermati per l'approvazione. Matteo deve abilitare la Tasks API nel progetto Google e aggiungere lo scope nella schermata di consenso (`docs/setup-account.md` §3): ricordaglielo nella PR.

**Passi (dopo l'approvazione).**
1. Cartella `shared/sync/src/commonMain/kotlin/.../sync/tasks/` sul modello di `sync/calendar/` (`GoogleCalendarApi.kt`, `GoogleCalendarSync.kt`, `CalendarCoordinator.kt`, `GoogleCalendarSettingsStore.kt`): `GoogleTasksApi` (liste, task, insert, patch, delete, sottotask con `parent`), `GoogleTasksSync` (download incrementale con `updatedMin`, coda di invio), `TasksCoordinator`, `GoogleTasksSettingsStore`.
2. Schema: una migrazione sola (`33.sqm` o la prima libera dopo B5) per le tabelle locali `google_task_list` e `google_task_link` (id task Google ↔ id attività, etag, ultimo aggiornamento). Come `google_calendar`/`google_event`, le tabelle della cache stanno fuori da sync e backup (vedi come lo fa `GoogleCalendar.sq` e dove è escluso in `SqliteTables.kt`).
3. Android: lavoro WorkManager sul modello di `CalendarScheduler`, rispettando `sync.wifi_only`.
4. Impostazioni: schermata Google Tasks (collega, scegli le liste, legame lista-progetto/categoria, interruttore importazione) sul modello di Impostazioni > Google Calendar.
5. Regola S2: in `shared/feature/calendar` (elementi di giornata nel calendario e nel Planner) e in `TaskRepository` (invio): quando un'attività senza durata viene creata, modificata o convertita dall'Inbox, finisce nella coda verso Google Tasks; quando ottiene una durata smette di essere inviata e passa come blocco; prevedi la regola come funzione pura con test.
6. Importazione: le task nuove entrano come attività con classificazione proposta dalle regole della lista; conflitti messi da parte in `sync_conflict`.
7. Cancellazioni: tombstone coerenti col Cestino.
8. Test con server finto: stesso schema di `GoogleCalendarSyncTest` (`shared/sync/src/desktopTest/.../calendar/`): scaricamento, invio, conflitto, cancellazione, sottotask, lista disattivata.

**Criteri.** Un'attività senza durata compare in Google Tasks e come elemento di giornata; con durata diventa un blocco; modifiche da Google arrivano nell'app e viceversa; conflitti e cancellazioni gestiti come da ADR; nessun costo (nessuna chiamata oltre le quote).

**Verifiche.** `:shared:sync:desktopTest`, `:shared:feature:tasks:desktopTest`, `:shared:feature:calendar:desktopTest`, `KoinGraphTest`, build Android e desktop. Prova con account reale: a Matteo.

**Effetti.** Nuova migrazione, nuovo scope OAuth (richiede un nuovo consenso). Manuale §10 (nuova sezione Google Tasks) e §4.4; QA-manuale con le prove su account reale.

#### T5. B3 parte 2: Planner con IA via OpenRouter

**Stato:** [ ] da fare


**Prima del codice.** Rileggi `docs/adr/0017-planner-ai-automation.md` e chiedi l'approvazione della parte 2. L'ADR deve dire e verificare: solo modelli gratuiti (lista codificata nell'app, controllata sulla pagina prezzi di OpenRouter al momento della scrittura); un account senza carta (verifica sul sito, non a memoria: se serve la carta, l'IA è esclusa dal progetto e la task si ferma); limite di 200 richieste al giorno contato nell'app (contatore del dispositivo, azzerato a mezzanotte locale); la chiave la inserisce Matteo, custodita in Android Keystore o DPAPI, mai nel repository e mai sincronizzata; dati inviati minimi (titoli e durate, nessuna nota); consenso esplicito e interruttore; l'app funziona del tutto anche senza IA; ogni proposta è spiegata e va confermata (E2 della spec).

**Passi (dopo l'approvazione).**
1. Modulo o cartella `shared/sync/.../ai/` (o un modulo dedicato se l'ADR lo decide): `OpenRouterClient` con Ktor (già presente), un'interfaccia `PlanAdvisor` in `shared/core` così il Planner non dipende dal client, e un'implementazione "nessuna IA" che restituisce vuoto.
2. Custodia della chiave: stesso meccanismo dei token Google (`DesktopGoogleTokens` usa DPAPI; Android usa Keystore). File `ai.bin` su Windows.
3. Contatore giornaliero: chiave del dispositivo in `KeyValueStore` (scope DEVICE), testato con un orologio finto (mezzanotte, 199 → 200 → blocco).
4. Impostazioni > Planner > Assistente IA: interruttore, campo chiave (mascherato), consenso con testo chiaro su cosa viene inviato, contatore delle richieste usate oggi.
5. Proposta del piano della giornata o della settimana: la richiesta contiene solo titoli e durate; la risposta viene validata (formato, id esistenti, durate plausibili) e mostrata come proposta con spiegazione; nulla viene applicato senza conferma.
6. Classificazione delle voci dell'Inbox: proposta di tipo, progetto, priorità; mai applicata in automatico.
7. Fallimenti (rete, limite raggiunto, risposta non valida): messaggio italiano, l'app continua senza IA.
8. Test con client finto: limite, risposta non valida, nessuna chiave, consenso spento (nessuna chiamata di rete).

**Criteri.** Con IA spenta o senza chiave tutto funziona come oggi; con IA accesa nessuna proposta viene applicata senza conferma; nessun dato oltre titoli e durate esce dal dispositivo; mai oltre 200 richieste al giorno.

**Verifiche.** Test del modulo, `KoinGraphTest`, desktop e Android; controllo a mano con `grep` che nessuna chiave sia nel repository.

**Effetti.** Nuova dipendenza di rete verso OpenRouter (nessuna nuova libreria). Manuale §4.1 e §5.2 (Assistente IA, privacy); QA-manuale.

#### T6. B7: Registro attività più ricco

**Direttive di esecuzione:** [piano/B7-registro-e-debito.md](piano/B7-registro-e-debito.md).

**Stato:** [ ] da fare


**Prima del codice: ADR** per il modello di attribuzione e per contare il tempo senza doppioni nelle statistiche. Deve fissare: tabella di attribuzione `activity_attribution(activity_id, target_type, target_id, weight)`; regola dei pesi (somma 100%, minimo un elemento; senza attribuzioni vale `task_id`/`routine_id`/`goal_id` come oggi); regola nelle statistiche (`shared/feature/analytics`): il tempo di una voce si divide per peso, mai contato due volte nel totale; compatibilità con sync e backup. Approvazione di Matteo.

**Passi.**
1. Migrazione (prima libera): colonne `quantity REAL`, `quantity_unit TEXT`, `quality INTEGER`, `energy INTEGER` su `activity_entry` (`ActivityEntry.sq`) e nuova tabella di attribuzione.
2. Repository del Ledger (`shared/feature/timer` e `shared/database/.../ledger`): lettura e scrittura, `recordX` per la sync, nuova versione del payload, backup.
3. UI: campi facoltativi nel modulo di aggiunta e correzione di una voce; attribuzione a più elementi con peso (selettore multiplo con percentuali).
4. Statistiche: `Analytics.sq` e le sorgenti in `shared/feature/analytics` usano i pesi; test che dimostrano che il totale non cambia con voci a più elementi.
5. Import CSV e JSON: anteprima (cosa verrà creato, scartato, duplicato), deduplica per `(started_at, ended_at, title)`, report finale. Esporta lo stesso formato (`database/export`) per il round-trip.
6. Test: attribuzione, statistiche, import con duplicati, backup/ripristino, sync.

**Criteri.** Nessun doppio conteggio; l'import non crea doppioni rilanciandolo; round-trip export/import identico.

**Effetti.** Migrazione e nuova versione di payload; manuale §4.8 e §4.10; frammento `aggiunto-registro-ricco.md`.

#### T7. Debito tecnico

**Direttive di esecuzione:** seconda parte di [piano/B7-registro-e-debito.md](piano/B7-registro-e-debito.md).

**Stato:** [ ] parzialmente fatto (2026-12-04 22:07, Claude): restano i passi 1-4


**Obiettivo.** Test e struttura per i ViewModel più grandi, senza cambiare comportamento.

**Passi.**
1. Test di `TimerViewModel` (`shared/feature/timer/.../presentation/TimerViewModel.kt`): **da fare**. Esiste una bozza `TimerViewModelTest.kt` solo nel clone locale di Matteo, non tracciata e non nel repository, con fake dei repository sul modello di `RunViewModelTest`: non supera `spotlessApply` e i test non passano a runtime (`StateFlow.combine` con `UnconfinedTestDispatcher` non emette correttamente). Va riscritto con un approccio diverso (es. `advanceUntilIdle` dopo ogni azione).
2. Test di `TasksViewModel` per i casi principali (filtri, selezione, azioni in blocco, viste salvate): **non scritto**.
3. Dividi `TasksViewModel.kt` (585 righe) in tre classi con responsabilità separate: filtri e viste, selezione, azioni in blocco (esistono già `TaskBatchRunner.kt` e `TaskSelectionBar.kt`: riusa). Non cambiare i comportamenti: i test del punto 2 devono restare verdi prima e dopo. **Non fatto**.
4. `GoalEvaluator.kt` (602 righe): i test esistono (`shared/feature/goals/src/commonTest/.../domain/GoalEvaluatorTest.kt`) e passano; la divisione per tipo di obiettivo **non è fatta**.
5. Aggiorna la sezione "Debito tecnico" di questo piano togliendo le voci chiuse.

**Verifiche.** `desktopTest` di tasks, timer e goals, `KoinGraphTest`, spotless.

---

### Fase 3. Più avanti (decisioni di Matteo del 2026-12-01, non ora)

PIN o biometria (S11, poi Privacy Center e cifratura con ADR), Duplica con nuove date per i modelli (S6), export selettivi ICS, Excel e PDF e ripristino selettivo (S13), altre lingue (S7), motore Trigger → Azioni ed escalation dei promemoria (S12, insieme a T5), timer a intervalli e progressivi e profili audio, gamification e feature flag. Tragitto punto-punto (§8): decisione di prodotto aperta, richiede una fonte di routing esterna non disponibile offline.

---


---

## Debito tecnico

Voci note, da trattare in T7 o quando si tocca il codice interessato:

- `TasksViewModel.kt` (585 righe): filtri, selezione e azioni in blocco insieme; senza test.
- `TimerViewModel.kt` (388 righe): senza test (la bozza locale non passa).
- `GoalEvaluator.kt` (602 righe): oltre il limite pratico di 600.
- Due ADR con numero 0005 (non rinumerati, si citano per nome intero).

## A carico di Matteo

- QA manuale su dispositivi reali ([QA-manuale.md](QA-manuale.md)): sync su due dispositivi, notifiche, Google Calendar reale, timer multi-dispositivo, widget, funzioni Windows, Drive, Cestino, A1-A9.
- Approvare gli ADR delle task con ADR (B4, B5, B2, B7, parte IA).
- Abilitare la Tasks API e aggiungere lo scope (B2); inserire la chiave OpenRouter (parte IA); schermata OAuth "In production" se non già fatta.
- Decidere quando lanciare le prossime release (`0.2.0-alpha.3` saltata per ora, R1).
