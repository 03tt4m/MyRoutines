# Stato del progetto

Aggiornato: 2026-11-27. Versione: 0.1.0-alpha.2 (pre-release pubblicata, vedi `docs/release.md`). Database: versione 20 (ultima migrazione `19.sqm`).

Questo file descrive il prodotto e le verifiche su `main`; si aggiorna a ogni merge. Le attività concluse e da fare, con autore, sono nel registro condiviso `docs/REGISTRO_ATTIVITA.md`.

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
| 9e | Scheda obiettivo personalizzabile: sezioni sotto Progressi da mostrare, nascondere e riordinare, preset Completa ed Essenziale, una scelta per tutti gli obiettivi nelle impostazioni condivise (`goals.dashboard.*`), nessuna migrazione | #63 | 19 |
| 10b | Statistiche personalizzabili: sezioni sotto i riquadri da mostrare, nascondere e riordinare, preset Completa ed Essenziale, chiavi condivise `analytics.layout.*`. `SectionLayout` in `shared/core` e `SectionLayoutDialog` nel design system, usati anche dalla scheda obiettivo (9e). Nessuna migrazione | #64 | 19 |
| 22e | Copia degli eventi interni su un calendario Google scelto, un verso solo: id Google deterministico contro i doppioni, legame `google_copy` sincronizzato, un dispositivo alla volta (principale e riserve in cascata da `google_copy_device`, timeout configurabile) (ADR 0008) | #56 | 19 |
| 21c | Segnale realtime facoltativo: RTDB/SSE invalida i peer attivi, Firestore resta autorevole e WorkManager/sync periodica restano il fallback | #46 | 19 |
| 21d | Timer su più dispositivi (ADR 0009): lo stato della sessione si ricava dai comandi, vince il primo Ferma, una sola voce del registro per sessione, fasi automatiche con id derivati uguali su ogni dispositivo, avviso "C'è un altro timer acceso". Elenco dei dispositivi ripulibile al logout e a mano (non è una revoca di accesso) | #62 | 19 |
| 22f | Orari di una serie Google intera dalla scheda di un'occorrenza: ora di inizio e di fine, ogni volta nel suo giorno (ADR 0008) | #65 | 19 |
| 22g | Ripetizione di una serie Google intera: ogni giorno, settimana con i giorni, mese, anno, intervallo e fino a; regole lette dall'evento padre in `series_rule`, scelta in `pending_rule`, EXDATE conservate; regole con conteggio o posizioni restano da Google (ADR 0008) | da assegnare | 20 |
| 20 | Rilascio locale: APK firmato, MSI, zip portatile, note e checksum; frammenti `changelog.d/`, `docs/release.md`; versione 0.1.0-alpha.2 | #32 | 12 |

## Da fare

La versione `0.1.0-alpha.2` è pubblicata. Le prossime task proposte e i gate per alpha.3, beta e stabile sono in `docs/WORKFLOW_LOCALE.md`.

Step che richiedono Matteo:

- Google Calendar per l'uso continuo: pubblicare la schermata di consenso "In production" (`docs/setup-account.md` §3.3, altrimenti il consenso scade dopo 7 giorni) e controllare che Google Calendar API sia abilitata nel progetto.

Seguiti di Google Calendar (ADR 0008): primo giorno di una serie intera e regole di ripetizione con conteggio o posizioni nel mese (orari dallo step 22f, ripetizione dallo step 22g), regole di copia per entità/categoria/progetto, aggiornamento ad app chiusa, proposte alternative ai conflitti di orario.

Seguiti della sync (ADR 0007, "Conseguenze"): il segnale realtime facoltativo della PR #46 è già su main; l'elenco dei dispositivi si ripulisce a mano e al logout (PR #62, non è una revoca di accesso: una revoca vera richiede un backend, fuori dai vincoli Spark); il timer multi-dispositivo (ADR 0009) è su main dalla PR #62; restano merge per campo e cifratura end-to-end da valutare.

Parti della spec §9 rimandate (lo schema dello step 9 non le blocca):

- Criteri AND/OR annidati su più livelli; livelli bonus e massimo.
- Collegamenti per modelli, regole automatiche di collegamento; tappe condizionali.
- Widget personalizzabili della dashboard (l'integrazione con il Planner è fatta: step 9c e 9d). Fatta la parte della scheda obiettivo (step 9e); restano widget nuovi oltre alle sezioni esistenti e layout diversi per obiettivo.

Parti della spec §3 rimandate (ADR 0006): ricorrenze condizionali e regole composte, dipendenze condizionali, occorrenze in anticipo per le serie dal completamento.

## Modelli (regola di Matteo, 2026-11-26)

- Sonnet 5.5: step a perimetro chiaro (UI, CRUD, statistiche, backup ed export, test).
- Opus 5.5: orchestrazione e parti difficili (sync, timer multi-device, Planner, migrazioni, OAuth).
- Ogni nuovo thread indica il modello consigliato.

## Regole per task sequenziali

- Una task alla volta nel clone condiviso; gli agenti lavorano in alternanza. Se una migrazione è necessaria, completare e integrare prima quella task.
- Una sola migrazione per volta: solo lo step che la dichiara nella tabella aggiunge `N.sqm`. Gli altri non toccano lo schema; se serve, lo dicono prima di farlo.
- File ad alto rischio di conflitto: `Destination.kt`, `DestinationContent.kt`, strings dell'app, `AppModule`, `settings.gradle.kts`; rivedere sempre il diff completo prima del push.
- `CHANGELOG.md` e questo file non si toccano nelle PR di funzionalità (erano la fonte dei conflitti): la voce di changelog è un frammento in `changelog.d/<tipo>-<argomento>.md`; questo file lo aggiorna chi coordina dopo il merge.
- Un modulo feature non dipende da un altro (ADR 0002): legge le tabelle altrui dallo schema condiviso. Le scritture condivise stanno in `shared/database` (`ActivityLedger`, `TaskSync`).
- Prima del push: controlli locali pertinenti, esito registrato, frammento in `changelog.d/` quando richiesto. Nessuna CI o Actions.

## Verifica locale (Windows)

Nessuna GitHub Actions: non lanciare workflow manuali e non aggiungere trigger. Le task si verificano nel clone Windows secondo il workflow locale non versionato.

Per modifiche Kotlin/Gradle, usare Git Bash e i controlli pertinenti: `spotlessCheck`, `-p build-logic test`, `desktopTest`, distributable desktop, MSI Windows e APK Android debug. Prima di una release eseguire anche i pacchetti release firmati e registrare le verifiche manuali. Un controllo non eseguito va indicato come tale.

## Test manuali pendenti (Matteo)

- Step 22g (dopo il merge): da un'occorrenza di una serie Google settimanale, Tutta la serie e un giorno in più (per esempio martedì e giovedì), poi Fino a una data. Su Google la serie cambia e i giorni tolti a parte restano tolti; nell'app le volte nuove arrivano dopo il passaggio. Una serie creata su Google con "Dopo 5 volte" mostra la frase "Questa ripetizione si cambia da Google Calendar". Solo questa volta non cambia la ripetizione.
- Step 22f (dopo il merge): su un'occorrenza di una serie Google con orario, Tutta la serie e nuovo orario (per esempio dalle 10 alle 11:30). Su Google tutta la serie cambia orario nei suoi giorni, nell'app le altre volte si spostano subito e dopo il download restano giuste. Le volte modificate a parte non cambiano. Una serie tutto il giorno non mostra gli orari.
- Timer multi-dispositivo (ADR 0009, dopo il merge): con telefono e PC collegati, avviare sul telefono e fermare dal PC; fermare la stessa sessione su entrambi offline e poi rete (una sola voce nel registro, alla prima fermata); Pomodoro con pausa automatica arrivato al traguardo con l'app aperta su entrambi (una sola pausa, nessuna voce in Versioni messe da parte); due avvii offline e l'avviso C'è un altro timer acceso con le tre scelte; notifica e tray che spariscono quando la sessione viene fermata dall'altro dispositivo.
- Step 22 (APK release firmato e Windows reale): collega Google Calendar (consenso, account giusto), elenco calendari, Mostra/Nel Planner/privacy; eventi in Calendario, Oggi e Planner, libero e occupato, tutto il giorno su più giorni, fuso orario; creazione, modifica, eliminazione e Annulla su un calendario abilitato, evento con invitati (conferma), occorrenza di una serie; modifica offline poi rete; conflitto cambiando lo stesso evento su Google; Scollega e ricollega.
- Step 13b: ripetizione "il secondo giovedì" e "l'ultimo venerdì" (scelte nell'editor in base alla data), riepilogo dei ritardi all'ora scelta (Android ad app chiusa compreso), proposta del Planner con Sposta così e Non ora.
- Step 9b: obiettivo Giorni di fila (serie che regge fino a sera, si interrompe dopo un giorno saltato), Risultato misurato in discesa (peso) e in salita, Insieme con due sotto-obiettivi e Quanti ne servono 1 o 2, collegamento a un tag.

- Formato delle notifiche di ritardo (PR #43): provare riepilogo e notifica singola, apertura diretta dell'attività, azione Completa su Android, ore di silenzio e caso senza attività in ritardo.
- PR #46: configurare RTDB e provare una modifica su un dispositivo e la ricezione/pull Firestore con l'app attiva sull'altro; ripetere senza URL per verificare il fallback. Android ad app chiusa resta coperto da WorkManager.
- Step 21b: modifica da un widget ad app chiusa, in modalità aereo poi rete; controllo che la periodica parta (adb shell cmd jobscheduler o log "Sync"). Step 21 (serve l'APK firmato della release): accesso Google su Android e Windows, prima sync con dati già presenti, modifica su un dispositivo e arrivo sull'altro, modifica offline e invio al ritorno della rete, conflitto (stesso elemento cambiato sui due dispositivi) e Ripristina, Esci e nuovo accesso, elenco dei dispositivi.

- Step 12: promemoria Android ad app chiusa e schermo spento, dopo un riavvio, azioni Completa e Rinvia dalla notifica; toast e suono dalla tray su Windows.
- Step 13: ripetizione di un'attività (completa, annulla, salta, non ripetere più), conferma su un'attività bloccata, riquadro del ritardo in Oggi, impostazione "Spostale da sole" alla prima apertura del giorno.
- Step 17 (Android): widget Oggi (spunta di un'attività, numero di righe al ridimensionamento), widget Timer (avvia Focus e cronometro, pausa, riprendi, ferma, tempo che scorre) e Annota; riquadri Timer, Focus e Annota nelle Impostazioni rapide; scorciatoie dal launcher (Annota, Cronometro, un Focus per preset, build debug compresa); condivisione di testo e link da un'altra app verso l'Inbox.
- Step 18 (Windows): scorciatoie globali e rilevamento dei conflitti, avvio con il sistema (completo, tray, spento), chiusura configurabile, mini finestra di cattura e timer. Non provato su Windows reale.
- Step 9c: nel Planner, con un obiettivo A rischio collegato a un progetto o tag, le attività collegate salgono e Perché mostra "Aiuta un obiettivo a rischio (titolo)".
- Step 22b: trascinare un evento Google modificabile senza invitati (arriva su Google, Annulla lo rimette); uno con invitati non si trascina; di una serie si sposta solo l'occorrenza.
- Step 22c: con due calendari Google modificabili, spostare un evento (stesso link su Google nell'altro calendario), spostarlo e riportarlo indietro prima della sync, caso in cui Google rifiuta.
- Step 22d: su un'occorrenza di una serie Google, Tutta la serie cambia titolo, luogo e note su Google per tutte le volte non modificate a parte; Solo questa volta tocca solo quella.
- Step 10b: Statistiche > Personalizza; nascondere e spostare sezioni, Essenziale e Completa, periodo senza routine o revisioni (la sezione non compare), arrivo sull'altro dispositivo.
- Step 9e: Personalizza la scheda da Altre azioni di un obiettivo; nascondere e spostare sezioni, preset Essenziale e Completa, controllo su un insieme e su un Risultato misurato; la scelta arriva sull'altro dispositivo dopo la sync.
- Step 9d: con un obiettivo di tempo A rischio senza attività aperte, il Planner propone il blocco; Metti nel calendario, Segna come fatto nella scheda del blocco, il progresso dell'obiettivo sale e un secondo tocco non conta di nuovo; il blocco arriva sull'altro dispositivo con il legame.
- Step 22e: scegliere il calendario in Copia su Google, creare un evento settimanale con un giorno tolto e controllare su Google (ripetizione, giorno escluso, niente promemoria Google, nessun doppione nell'app); modificarlo e cancellarlo; con due dispositivi, spegnere il principale oltre il timeout e vedere subentrare la riserva senza doppioni; Togli le copie da Google.
- Step 19: selezione multipla e azioni in blocco con annulla, swipe sulle righe su Android, drag di eventi e blocchi nel calendario e nel Planner, Ctrl+1..9, Ctrl+Z, Ctrl+/, lettore di schermo (TalkBack e Narrator), Riduci movimento.

## Manuale d'uso

`docs/manuale.md` descrive l'app per chi la usa, sezione per sezione nell'ordine del menu. Chi chiude uno step che cambia qualcosa di visibile (sezione, menu, impostazione, scorciatoia, funzione che passa da "non disponibile" a disponibile) aggiorna il manuale nella stessa PR: la sezione della funzione, il percorso nel menu, l'indice, la tabella delle scorciatoie e la sezione 11 (Funzioni non ancora disponibili). Il manuale descrive solo ciò che c'è su main.
