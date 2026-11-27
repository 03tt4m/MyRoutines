# Stato del progetto

Aggiornato: 2026-11-27. Versione: 0.1.0-alpha.2 (pre-release pubblicata, vedi `docs/release.md`). Database: versione 19 (ultima migrazione `18.sqm`).

Questo file è la fonte di verità per chi lavora sulla repo, persone o agenti. Si aggiorna a ogni merge.

## Lavoro in corso

- **ChatGPT Codex — PR #46, branch `codex/realtime-sync-signal`**: segnale facoltativo Firebase RTDB/SSE dopo gli upload Firestore; i peer attivi avviano il pull Firestore. verificata in locale; prova manuale dopo la configurazione RTDB.
- **Claude Code**: step 9d e 22e integrati in #55–#57 (DB 19). Prossimo lavoro dichiarato: revoca dispositivi e timer multi-dispositivo, dopo la chiusura di #46; coordinamento in `docs/requirements/implementation-map-v0.3.md`.

## Fatto (su main)

| Step | Contenuto | PR | DB |
|---|---|---|---|
| 1 | Scheletro KMP, moduli, tema, CI | #1 | 1 |
| 2 | Inbox, Quick Capture, attività, Oggi | #2 | 2 |
| 3a-c | Timer, Activity Ledger, notifiche Android, tray Windows, preset, Focus, interruzioni | #3-#5 | 3-4 |
| 4a | Routine: modelli, varianti, esecuzione | #6 | 5 |
| 5 | Progetti, categorie, tag | #7 | 6 |
| 6 | Calendario interno (`shared/feature/calendar`) | #8 | 7 |
| 7 | Planner giornaliero, livelli Essenziale/Normale/Facoltativa | #9 | 8 |
| 8 | Revisione della giornata, pianificazione della settimana | #10 | 9 |
| 9 | Obiettivi e tappe (`shared/feature/goals`): progresso dal registro, previsione, rischio spiegato, storico | #13 | 10 |
| 11 | Backup JSON, ripristino verificato, copie automatiche e prima delle migrazioni, export CSV (ADR 0004) | #14 | 10 |
| 10 | Statistiche (`shared/feature/analytics`): periodi, confronto, drill-down, Focus, piano contro realtà, routine, suggerimenti | #15 | 10 |
| CI | Job paralleli con path filter, `scripts/cloud-setup.sh` | #16 | - |
| 15 | Obiettivi in Oggi (slot `goals` di TodayScreen) e nelle statistiche | #18 | 10 |
| 14 | Ricerca universale e Command Palette (Ctrl+K su Windows) | #19 | 10 |
| 16 | Impostazioni cercabili, temi (anche AMOLED), densità, Home personalizzabile; KeyValueStore con scope DEVICE/SHARED | #23 | 10 |
| 12 | Promemoria su attività, eventi e routine, ore di silenzio, centro notifiche (`shared/notifications`, ADR 0005) | #21 | 11 |
| 13 | Attività ricorrenti, dipendenze, gestione del ritardo (ADR 0006) | #29 | 12 |
| 17 | Android: widget Oggi, Timer e Annota, riquadri Impostazioni rapide (Timer, Focus, Annota), scorciatoie statiche e dinamiche, condivisione verso l'Inbox (RemoteViews, nessuna nuova dipendenza) | #25 | 12 |
| 18 | Windows: scorciatoie globali, avvio con il sistema, chiusura configurabile, mini finestra (ADR 0005) | #26 | 12 |
| 19 | Interazioni e accessibilità: selezione multipla e azioni in blocco, swipe su Android, drag nel calendario e nel Planner, scorciatoie da tastiera, Riduci movimento, contrasti verificati da test | #28 | 12 |
| 21 | Sync cloud (`shared/sync`, ADR 0007): Firebase Auth e Firestore via REST, righe intere con merge LWW, versioni perse in `sync_conflict`, accesso Google (Credential Manager, loopback PKCE), sessione in Keystore/DPAPI, impostazioni condivise, Impostazioni > Account e sincronizzazione | #36 | 13 |
| 13b | Attività (ADR 0006, "Aggiunto dopo"): mensile per giorno della settimana ("il secondo giovedì", "l'ultimo venerdì"), riepilogo giornaliero dei ritardi (`OverdueSource`, `reminders.overdue_minute`), proposta di ripianificazione nel Planner (`Replanner`, `TaskSync.reschedule`) | #39 | 13 |
| 9b | Obiettivi: Giorni di fila, Risultato misurato (anche %), Insieme con sotto-obiettivi (tutti o almeno N, un livello), collegamento per tag | #41 | 14 |
| 21b | Sync in background su Android: WorkManager periodico (30 min) e una tantum con la coda piena, `SyncScheduler`/`SyncWorker` in `shared/sync`, `SyncCoordinator.syncOnce()` (ADR 0007) | #40 | 13 |
| 22 | Google Calendar (ADR 0008): accesso per dispositivo (AuthorizationClient su Android, loopback PKCE con refresh token DPAPI su Windows), cache `google_calendar`/`google_event` fuori da sync e backup, download incrementale e coda di invio, conflitti messi da parte, eventi in Calendario, Oggi, Planner e Settimana, privacy e Nel Planner per calendario, nessun calendario modificabile finché l'utente non lo abilita, Impostazioni > Google Calendar | #47 | 15 |
| 9c | Obiettivi nel Planner: le attività aperte collegate a un obiettivo A rischio o Fuori strada salgono nel punteggio (+25/+15) e il Perché dice quale obiettivo aiutano. Contratto `GoalSignals` in `shared/core` (ADR 0002) | #49 | 15 |
| 22b | Eventi Google trascinabili in Calendario e Planner: solo calendari modificabili, eventi senza invitati e con dettagli visibili; passa dalla coda di invio come l'editor, con Annulla (ADR 0008) | #50 | 15 |
| 22c | Spostare un evento Google in un altro calendario modificabile dalla sua scheda: `events.move` nella sync, ritorno e modifica messa da parte se Google rifiuta, non per le occorrenze (ADR 0008) | #52 | 16 |
| 22d | Serie Google: dalla scheda di un'occorrenza, Solo questa volta oppure Tutta la serie per titolo, luogo e note (patch del master con etag; orari della serie da Google) (ADR 0008) | #54 | 17 |
| 9d | Blocchi del Planner per gli obiettivi di tempo, frequenza o giorni di fila A rischio o Fuori strada senza attività aperte: evento legato con `goal_id` (sincronizzato), Segna come fatto registra il tempo nel Ledger con `activity_entry.goal_id`, che conta per l'obiettivo una volta per occorrenza (ADR 0002) | #55 | 18 |
| 22e | Copia degli eventi interni su un calendario Google scelto, un verso solo: id Google deterministico contro i doppioni, legame `google_copy` sincronizzato, un dispositivo alla volta (principale e riserve in cascata da `google_copy_device`, timeout configurabile) (ADR 0008) | #56 | 19 |
| 20 | Rilascio: workflow `release.yml` (APK firmato, MSI, zip portatile, note dal CHANGELOG), frammenti di changelog (`changelog.d/`), `docs/release.md`; versione 0.1.0-alpha.2 | #32 | 12 |

## Da fare

Step di codice in questa PR: segnale realtime facoltativo per la sync. La pre-release alpha.2 è già pubblicata; il prossimo rilascio segue la revisione a blocchi.

Step che richiedono Matteo:

- Google Calendar per l'uso continuo: pubblicare la schermata di consenso "In production" (`docs/setup-account.md` §3.3, altrimenti il consenso scade dopo 7 giorni) e controllare che Google Calendar API sia abilitata nel progetto.

Seguiti di Google Calendar (ADR 0008): orari di una serie intera, regole di copia per entità/categoria/progetto, aggiornamento ad app chiusa, proposte alternative ai conflitti di orario.

Seguiti della sync (ADR 0007, "Conseguenze"): PR #46 aggiunge segnali realtime facoltativi per aggiornare i peer con l'app attiva; restano revoca remota dei dispositivi, merge per campo e cifratura end-to-end da valutare.

Parti della spec §9 rimandate (lo schema dello step 9 non le blocca):

- Criteri AND/OR annidati su più livelli; livelli bonus e massimo.
- Collegamenti per modelli, regole automatiche di collegamento; tappe condizionali.
- Widget personalizzabili della dashboard (l'integrazione con il Planner è fatta: step 9c e 9d).

Parti della spec §3 rimandate (ADR 0006): ricorrenze condizionali e regole composte, dipendenze condizionali, occorrenze in anticipo per le serie dal completamento.

## Modelli (regola di Matteo, 2026-11-26)

- Sonnet 5.5: step a perimetro chiaro (UI, CRUD, statistiche, backup ed export, test).
- Opus 5.5: orchestrazione e parti difficili (sync, timer multi-device, Planner, migrazioni, OAuth).
- Ogni nuovo thread indica il modello consigliato.

## Regole per i lavori in parallelo

- Ordine dei merge: prima lo step 9 (migrazione), poi gli altri dopo merge di main nel proprio branch.
- Una sola migrazione per volta: solo lo step che la dichiara nella tabella aggiunge `N.sqm`. Gli altri non toccano lo schema; se serve, lo dicono prima di farlo.
- File condivisi dove i conflitti sono attesi e si risolvono facendo merge di main nel branch: `Destination.kt`, `DestinationContent.kt`, strings dell'app, `AppModule`, `settings.gradle.kts`.
- `CHANGELOG.md` e questo file non si toccano nelle PR di funzionalità (erano la fonte dei conflitti): la voce di changelog è un frammento in `changelog.d/<tipo>-<argomento>.md`; questo file lo aggiorna chi coordina dopo il merge.
- Un modulo feature non dipende da un altro (ADR 0002): legge le tabelle altrui dallo schema condiviso. Le scritture condivise stanno in `shared/database` (`ActivityLedger`, `TaskSync`).
- Prima del merge: verifica locale verde (`spotlessCheck`, `desktopTest`, build Android e desktop, vedi sotto), esito nella descrizione della PR, frammento in `changelog.d/`. Nessuna CI.

## CI e verifica locale

- **GitHub Actions disattivato (2026-11-27, minuti gratuiti finiti).** `ci.yml`, `firebase-check.yml` e `release.yml` hanno solo `workflow_dispatch`: nessun trigger su push, PR o schedule. I workflow non sono stati cancellati; si possono rilanciare a mano da Actions, o riattivare i trigger quando i minuti tornano.
- Verifica locale prima del merge, per Claude e Codex (equivale al job CI `lint` + `desktop` + `android`), da `./gradlew` con `--max-workers=2`:
  1. `./gradlew spotlessCheck` (o `spotlessApply`)
  2. `./gradlew -p build-logic test`
  3. `./gradlew desktopTest`
  4. `./gradlew :apps:desktop:createDistributable`
  5. `./gradlew :apps:android:assembleDebug`
  Se la PR tocca solo `docs/`, `scripts/` o `*.md` bastano i controlli pertinenti (nessuna build). Esiti e comandi vanno nella descrizione della PR; il merge avviene senza CI se tutto è verde.
- Non eseguibile in locale su Linux: `:apps:desktop:packageMsi` (Windows + WiX; solo nel workflow Release, lanciato a mano) e ogni prova su Windows o dispositivi Android reali (test manuali di Matteo). Segnalarlo come non eseguito, non come passato.
- Cache Gradle e build cache: scritte da main, lette dalle PR.
- Ambiente cloud: `scripts/cloud-setup.sh` va incollato in Project settings, ambiente, setup script. Installa SDK Android e un mirror Maven (`maven-central.storage-download.googleapis.com`) per i 429 di Maven Central. Dopo, `./gradlew :apps:android:assembleDebug` funziona in locale.

## Test manuali pendenti (Matteo)

- Step 22 (APK release firmato e Windows reale): collega Google Calendar (consenso, account giusto), elenco calendari, Mostra/Nel Planner/privacy; eventi in Calendario, Oggi e Planner, libero e occupato, tutto il giorno su più giorni, fuso orario; creazione, modifica, eliminazione e Annulla su un calendario abilitato, evento con invitati (conferma), occorrenza di una serie; modifica offline poi rete; conflitto cambiando lo stesso evento su Google; Scollega e ricollega.
- Step 13b: ripetizione "il secondo giovedì" e "l'ultimo venerdì" (scelte nell'editor in base alla data), riepilogo dei ritardi all'ora scelta (Android ad app chiusa compreso), proposta del Planner con Sposta così e Non ora.
- Step 9b: obiettivo Giorni di fila (serie che regge fino a sera, si interrompe dopo un giorno saltato), Risultato misurato in discesa (peso) e in salita, Insieme con due sotto-obiettivi e Quanti ne servono 1 o 2, collegamento a un tag.

- Formato delle notifiche di ritardo (PR #43): provare riepilogo e notifica singola, apertura diretta dell'attività, azione Completa su Android, ore di silenzio e caso senza attività in ritardo.
- PR #46: configurare RTDB e provare una modifica su un dispositivo e la ricezione/pull Firestore con l'app attiva sull'altro; ripetere senza URL per verificare il fallback. Android ad app chiusa resta coperto da WorkManager.
- Step 21b: modifica da un widget ad app chiusa, in modalità aereo poi rete; controllo che la periodica parta (adb shell cmd jobscheduler o log "Sync"). Step 21 (serve l'APK firmato della release, non quello debug della CI): accesso Google su Android e Windows, prima sync con dati già presenti, modifica su un dispositivo e arrivo sull'altro, modifica offline e invio al ritorno della rete, conflitto (stesso elemento cambiato sui due dispositivi) e Ripristina, Esci e nuovo accesso, elenco dei dispositivi.
- Step 21 (serve l'APK firmato della release, non quello debug della CI): accesso Google su Android e Windows, prima sync con dati già presenti, modifica su un dispositivo e arrivo sull'altro, modifica offline e invio al ritorno della rete, conflitto (stesso elemento cambiato sui due dispositivi) e Ripristina, Esci e nuovo accesso, elenco dei dispositivi.

- Step 12: promemoria Android ad app chiusa e schermo spento, dopo un riavvio, azioni Completa e Rinvia dalla notifica; toast e suono dalla tray su Windows.
- Step 13: ripetizione di un'attività (completa, annulla, salta, non ripetere più), conferma su un'attività bloccata, riquadro del ritardo in Oggi, impostazione "Spostale da sole" alla prima apertura del giorno.
- Step 17 (Android): widget Oggi (spunta di un'attività, numero di righe al ridimensionamento), widget Timer (avvia Focus e cronometro, pausa, riprendi, ferma, tempo che scorre) e Annota; riquadri Timer, Focus e Annota nelle Impostazioni rapide; scorciatoie dal launcher (Annota, Cronometro, un Focus per preset, build debug compresa); condivisione di testo e link da un'altra app verso l'Inbox.
- Step 18 (Windows): scorciatoie globali e rilevamento dei conflitti, avvio con il sistema (completo, tray, spento), chiusura configurabile, mini finestra di cattura e timer. Non provato su Windows reale.
- Step 9c: nel Planner, con un obiettivo A rischio collegato a un progetto o tag, le attività collegate salgono e Perché mostra "Aiuta un obiettivo a rischio (titolo)".
- Step 22b: trascinare un evento Google modificabile senza invitati (arriva su Google, Annulla lo rimette); uno con invitati non si trascina; di una serie si sposta solo l'occorrenza.
- Step 22c: con due calendari Google modificabili, spostare un evento (stesso link su Google nell'altro calendario), spostarlo e riportarlo indietro prima della sync, caso in cui Google rifiuta.
- Step 22d: su un'occorrenza di una serie Google, Tutta la serie cambia titolo, luogo e note su Google per tutte le volte non modificate a parte; Solo questa volta tocca solo quella.
- Step 9d: con un obiettivo di tempo A rischio senza attività aperte, il Planner propone il blocco; Metti nel calendario, Segna come fatto nella scheda del blocco, il progresso dell'obiettivo sale e un secondo tocco non conta di nuovo; il blocco arriva sull'altro dispositivo con il legame.
- Step 22e: scegliere il calendario in Copia su Google, creare un evento settimanale con un giorno tolto e controllare su Google (ripetizione, giorno escluso, niente promemoria Google, nessun doppione nell'app); modificarlo e cancellarlo; con due dispositivi, spegnere il principale oltre il timeout e vedere subentrare la riserva senza doppioni; Togli le copie da Google.
- Step 19: selezione multipla e azioni in blocco con annulla, swipe sulle righe su Android, drag di eventi e blocchi nel calendario e nel Planner, Ctrl+1..9, Ctrl+Z, Ctrl+/, lettore di schermo (TalkBack e Narrator), Riduci movimento.

## Manuale d'uso

`docs/manuale.md` descrive l'app per chi la usa, sezione per sezione nell'ordine del menu. Chi chiude uno step che cambia qualcosa di visibile (sezione, menu, impostazione, scorciatoia, funzione che passa da "non disponibile" a disponibile) aggiorna il manuale nella stessa PR: la sezione della funzione, il percorso nel menu, l'indice, la tabella delle scorciatoie e la sezione 11 (Funzioni non ancora disponibili). Il manuale descrive solo ciò che c'è su main.
