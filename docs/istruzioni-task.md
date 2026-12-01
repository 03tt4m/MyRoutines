# Istruzioni per le prossime task

Data: 2026-12-01. Nascono dalle decisioni registrate in [VERIFICA_REQUISITI.md](VERIFICA_REQUISITI.md) (sezione "Decisioni di Matteo"). Le task semplici (A) sono pensate per un altro agente; quelle complesse (B) le gestisce Claude.

Quando una task è integrata su `main`, toglila da qui e registrala in `REGISTRO_ATTIVITA.md`. Il file si cancella quando è vuoto.

## Regole comuni per ogni task

1. Leggi `AGENTS.md` e `CLAUDE.md` per intero. Controlla `git status --short --branch` e `.lavoro-corrente.md`; scrivi lì che stai lavorando.
2. Crea un branch da `main` aggiornato. Una task, un branch, una PR.
3. Nessuna migrazione e nessuna nuova dipendenza nelle task A. Se ti sembra necessaria, fermati e chiedi.
4. UI: segui `docs/design/linee-guida-stile.md`; usa icone Material Rounded, niente emoji, testi in italiano parlato nelle risorse `strings.xml` del modulo.
5. Aggiorna `docs/manuale.md` nella sezione indicata. Aggiungi un frammento in `changelog.d/` (vedi il README della cartella).
6. Controlli: `./gradlew spotlessCheck` (o `spotlessApply`), i test indicati nella task e `KoinGraphTest` se tocchi la DI. Comandi in `docs/WORKFLOW_LOCALE.md` (Git Bash su Windows).
7. A fine lavoro aggiorna `docs/REGISTRO_ATTIVITA.md` e fai un commit Conventional Commit, un solo push, una PR. Il merge lo fa Matteo.
8. Non dichiarare provato a mano niente che non hai provato. Scrivi nella PR cosa resta da provare sul dispositivo.

## A. Task semplici (altro agente)

A1 e A2 risultavano già in lavorazione nel clone condiviso il 1° dicembre: prima di iniziarle controlla `.lavoro-corrente.md` e le PR aperte.

### A1. Dall'Inbox si apre l'attività da completare (S2, prima parte)

**Obiettivo.** Quando si tocca "Trasforma in attività", l'attività viene creata come oggi e subito dopo si apre il suo editor nella sezione Attività. Così la si completa (data, durata, progetto…) senza cercarla.

**File.**
- `shared/feature/tasks/.../presentation/inbox/InboxViewModel.kt`: `convertToTask` riceve già l'id della nuova attività (`outcome.value`). Esponi un evento "apri questa attività", per esempio un `Channel<String>` letto come `Flow`, senza perdere il messaggio con Annulla che c'è oggi.
- `shared/feature/tasks/.../presentation/inbox/InboxScreen.kt`: aggiungi il parametro `onOpenTask: (String) -> Unit`. Raccogli l'evento in un `LaunchedEffect` e chiama `onOpenTask(id)`.
- `shared/app/.../shell/DestinationContent.kt`, ramo `Destination.INBOX`: passa `onOpenTask`, che esiste già e porta ad Attività con l'editor aperto tramite `pendingTaskId`, come fanno Oggi e la ricerca.

**Criteri di accettazione.**
- Tocco "Trasforma in attività": la voce sparisce dall'Inbox, si apre Attività con l'editor della nuova attività e il titolo uguale al testo della voce.
- Annulla nel messaggio funziona come prima: l'attività viene tolta e la voce torna nell'Inbox.
- Se la conversione fallisce non si apre niente e compare l'errore come oggi.
- Indietro dall'editor riporta alla sezione precedente (comportamento attuale del back stack).

**Test.** Aggiungi un test del ViewModel (`desktopTest` nel modulo tasks, sul modello degli altri test di ViewModel) che verifica l'emissione dell'id dopo una conversione riuscita e nessuna emissione su errore.

**Manuale.** §3.2 Inbox: spiega che la trasformazione apre l'attività da completare.

**Fuori perimetro.** La seconda parte di S2 (attività senza durata come elemento di Google Tasks, con durata come evento) dipende da Google Tasks ed è nella B3.

### A2. Stile del punteggio del Planner (S8)

Capacità, margine tra impegni e orari per profilo del giorno sono già modificabili dal Planner (dialogo della disponibilità in `PlannerScreen.kt`). Manca solo la scelta di quanto pesa ogni fattore del punteggio.

**Obiettivo.** In Impostazioni > Planner l'utente sceglie uno stile:
- Bilanciato (default, identico a oggi)
- Prima le scadenze
- Prima gli obiettivi

In "Avanzate" può regolare quattro cursori, uno per gruppo di fattori. Scegliere uno stile imposta i cursori; muovere un cursore porta lo stile a "Personalizzato".

**Gruppi di fattori** (enum `Reason` in `DayPlanner.kt`):

| Gruppo | Reason | Bilanciato | Prima le scadenze | Prima gli obiettivi |
|---|---|---|---|---|
| Scadenze | OVERDUE, DUE_TODAY, DUE_SOON, DUE_THIS_WEEK, HARD_DEADLINE, PLANNED_TODAY, PLANNED_EARLIER | 100% | 150% | 80% |
| Priorità | ASAP, PRIORITY, IN_PROGRESS, ESSENTIAL, OPTIONAL | 100% | 100% | 100% |
| Obiettivi | GOAL_OFF_TRACK, GOAL_AT_RISK | 100% | 60% | 200% |
| Contesto ed energia | CONTEXT_HERE, CONTEXT_ELSEWHERE, ENERGY_FITS, ENERGY_TOO_HIGH | 100% | 100% | 100% |

Cursori da 0% a 200% a passi di 10%.

**File.**
- `shared/feature/calendar/.../domain/planner/DayPlanner.kt`: aggiungi `data class ScoreWeights(deadlines, priority, goals, fit)` (interi in percento, default 100) con `encode`/`decode` come `Availability`, e un `enum class PlannerStyle(val weights)`. `PlannerScoring.score` prende un parametro `weights: ScoreWeights = ScoreWeights()` e moltiplica i punti di ogni `Factor` del gruppo, arrotondando all'intero. Con il default il risultato è identico a oggi.
- `PlannerSource` (`domain/Repositories.kt`) e `SqlPlannerSource.kt`: `observeWeights()` e `setWeights()` sulla chiave `planner.weights`, nello stesso `KeyValueStore` usato per `planner.availability.*` (impostazione del dispositivo, come la disponibilità).
- Chi chiama `PlannerScoring.score` (`DayPlanner`, `Replanner`, `PlannerViewModel`, `WeekPlanner` se lo usa): passa i pesi letti dalla sorgente. Cerca tutte le chiamate con grep.
- UI: una voce Planner nell'hub delle impostazioni (`shared/app/.../settings`), sul modello delle altre sezioni a categorie (PR #138), con la scelta dello stile e gli Avanzate richiudibili. Il "Perché" del Planner mostra già i punti dei fattori: devono essere quelli pesati.

**Criteri di accettazione.**
- Con lo stile Bilanciato tutti i test esistenti del Planner passano senza modifiche.
- Con "Prima gli obiettivi" un'attività legata a un obiettivo a rischio supera una con scadenza tra tre giorni che oggi la precede.
- La scelta resta dopo il riavvio dell'app.
- Un valore salvato illeggibile torna a Bilanciato senza errori.

**Test.** Estendi `DayPlannerTest` o aggiungi `ScoreWeightsTest` in `commonTest` del modulo calendar: default invariato, moltiplicazione per gruppo, arrotondamento, encode/decode, decode di un valore rotto. Lancia anche `PlannerViewModelTest`, `ReplannerTest`, `WeekPlannerTest` e `KoinGraphTest`.

**Manuale.** §4.1 Planner: nuova parte "Stile del punteggio".

### A3. Conversione tra sottoattività e attività (§3)

**Obiettivo.** Dal menu di un'attività, "Rendi attività indipendente" per una sottoattività e "Sposta sotto un'altra attività" per un'attività senza figli. Identità, storico, checklist e tempo nel Registro restano invariati.

**File.**
- `TaskRepository` e `SqlTaskRepository` (`shared/feature/tasks`): aggiungi `setParent(id, parentId: String?)`.
- In `Task.sq` serve solo una query, non una migrazione: `UPDATE task SET parent_id = ?, updated_at = ?, version = version + 1 WHERE id = ?`, con `recordTask` nella stessa transazione.
- C'è un solo livello di sottoattività. Rifiuta con `AppError.Validation` (motivo `CYCLE`) un padre che sia la stessa attività, un suo discendente o un'attività che è già una sottoattività.
- Aggiungi le due voci al menu della riga in `TaskActions.kt` e all'editor. "Sposta sotto…" apre un selettore delle attività aperte, sul modello di quello delle dipendenze.

**Criteri.** La sottoattività resa indipendente compare nella lista principale con la sua checklist. Spostata sotto un'altra attività, compare tra i suoi figli. Annulla ripristina il padre di prima.

**Test.** `desktopTest` su `SqlTaskRepository`: cambio del padre, rifiuto dei cicli e del secondo livello, outbox registrata.

**Manuale.** §4.4 Attività.

### A4. Completamento del padre configurabile (§3)

**Obiettivo.** In Impostazioni > Attività, una scelta condivisa "Quando completi un'attività con sottoattività aperte" con tre valori:
- Chiedi (predefinito);
- Completa anche le sottoattività;
- Lascia aperte le sottoattività.

**File.**
- Nuova chiave condivisa `tasks.parent_completion`, da aggiungere a `SharedSettings` come le altre chiavi condivise.
- Nuova sezione delle impostazioni accanto a `OverdueSettingsSection` (`shared/feature/tasks/.../presentation/settings`).
- In `TaskActions.kt`, prima di `completeNow`, leggi la scelta. Con Chiedi mostra un dialogo con le due azioni più Annulla. Con Completa chiama un nuovo `TaskRepository.completeWithChildren(id)`, transazionale.

**Criteri.** Le tre scelte funzionano dalla lista, dalla Bacheca e con lo swipe. Annulla riapre insieme il padre e i figli completati.

**Test.** Sul repository: `completeWithChildren` completa solo i figli aperti e registra lo storico degli stati.

**Manuale.** §4.4 e §5.2.

### A5. Motivo facoltativo quando annulli, sospendi o archivi (§3)

**Obiettivo.** Quando un'attività passa ad Annullata, Sospesa o Archiviata, un dialogo chiede un motivo facoltativo, con un campo di testo e "Salta". Il motivo compare nello storico degli stati.

**File.**
- Esistono già la colonna `task_state_change.reason` e il parametro `reason` di `TaskRepository.setState(id, state, reason)`.
- Riusa la forma di `BypassDialog.kt`, con lo stesso limite di lunghezza, e chiamalo da `TaskActions.kt` per gli stati `CANCELLED`, `SUSPENDED` e `ARCHIVED`.
- Mostra il motivo nello storico dell'editor, accanto alle transizioni.

**Criteri.** "Salta" salva senza motivo. Il motivo resta solo sul dispositivo, come il resto dello storico degli stati.

**Test.** Sul repository: il motivo salvato si rilegge.

**Manuale.** §4.4.

### A6. Riquadri Impostazioni rapide Sincronizza e Attività (§22)

**Obiettivo.** Due nuovi riquadri Android:
- "Sincronizza" avvia un passaggio di sync e mostra l'esito nel sottotitolo;
- "Attività" apre la sezione Attività.

**File.**
- `apps/android/.../tile/QuickTiles.kt`, sul modello di `CaptureTileService`. Registra i servizi in `AndroidManifest.xml` con icone Material Rounded vettoriali.
- Per la sync usa lo stesso ingresso del pulsante Sincronizza di Windows (`SyncCoordinator`, vedi `QuickSyncAction`) oppure un `SyncScheduler` una tantum.
- Per Attività usa un intent come in `QuickIntents`.

**Criteri.** I riquadri compaiono in "Modifica riquadri". Senza account il riquadro Sincronizza è disattivato e mostra "Non collegato".

**Test.** Non c'è un test automatico realistico: dichiaralo nella PR e aggiungi le prove in `QA-manuale.md`.

**Manuale.** Sezione Android.

### A7. Sync in background solo con Wi-Fi su Android (§12)

**Obiettivo.** Un interruttore "Sincronizza in background solo con Wi-Fi" in Impostazioni > Account e sincronizzazione, solo su Android e solo per il dispositivo. Spento, tutto funziona come oggi.

**File.**
- In `SyncScheduler` e `CalendarScheduler` (`shared/sync/src/androidMain/.../background`), usa `NetworkType.UNMETERED` al posto di `CONNECTED` quando l'opzione è attiva, e ripianifica i lavori quando cambia.
- Chiave del dispositivo `sync.wifi_only`.
- L'interruttore va in `SyncSection.kt`, visibile solo su Android.

**Criteri.** La sync manuale e quella all'apertura dell'app funzionano anche con i dati mobili; solo i lavori in background aspettano il Wi-Fi.

**Test.** Un test unitario sulla scelta del vincolo, se si può scrivere senza Android; altrimenti prova manuale.

**Manuale.** §10 Sincronizzazione.

### A8. Tema programmato (§11)

**Obiettivo.** Nuova voce di tema "Programmato": chiaro tra due orari, scuro nel resto del giorno. Gli orari predefiniti sono dalle 7 alle 20. AMOLED continua a valere quando il tema è scuro.

**File.**
- `ThemeMode` in `shared/designsystem/.../theme/MyRoutinesTheme.kt` riceve il valore `SCHEDULED`.
- `AppearanceSettings` riceve gli orari, nelle chiavi del dispositivo `appearance.light_from` e `appearance.light_to`, espressi in minuti.
- Il punto in cui oggi si sceglie il tema scuro deve ricalcolare quando arriva l'orario: basta un `LaunchedEffect` che aspetta il confine successivo.
- In Impostazioni > Aspetto due selettori d'ora, riusando quelli condivisi.

**Criteri.** Il tema cambia da solo all'orario scelto anche con l'app aperta. Per chi usa Sistema non cambia nulla.

**Test.** Una funzione pura "è scuro a quest'ora", con casi a cavallo della mezzanotte.

**Manuale.** §5.2, parte Aspetto.

### A9. Registro del debito tecnico e test rotti (§24)

**Obiettivo.**
- Nuovo file `docs/debito-tecnico.md`, collegato da `docs/README.md`. Prime voci:
  - i tre test del calendario che non compilano su `main` dalle PR #142 e #143 (`CalendarCoordinatorTest`, `GoogleCalendarSyncTest`, `GoogleCopierTest`);
  - i codec legacy delle dipendenze;
  - i due ADR con il numero 0005;
  - i ViewModel di Attività e Timer senza test.
- Correggi i tre test: aggiorna costruttori e parametri aggiunti (`presence`, `place_id`, `next_place_id`, `auth`…) senza cambiare quello che verificano.

**Test.** `:shared:sync:desktopTest` completo e verde.

## B. Task complesse (Claude)

In ordine, una alla volta. Ogni task parte da un ADR che Matteo approva prima del codice, salvo dove è indicato diversamente.

### B1. Backup su Google Drive (S13): PR #147

Aspetta il merge e la prova manuale.

### B2. Google Tasks bidirezionale e attività senza durata (S3, S2 seconda parte)

- **ADR 0016**, che sostituisce lo 0013. Deve decidere:
  - scope `tasks` e accesso per dispositivo, con lo stesso meccanismo di Calendar e Drive;
  - quali liste si sincronizzano, con una scelta per ogni lista;
  - la corrispondenza tra lista Google e progetto o categoria;
  - la corrispondenza tra task e attività: titolo, note, scadenza solo come data, completata, sottotask di un livello. Gli altri campi restano solo nell'app;
  - la classificazione all'importazione: regole per lista e proposta di progetto, categoria e priorità;
  - i conflitti: vince l'ultima modifica e la versione persa resta da parte, come per Calendar;
  - le eliminazioni, con tombstone coerenti con il Cestino;
  - i limiti noti: Google Tasks non ha orari e non espone le ricorrenze.
- **Regola di S2:**
  - un'attività senza durata va a Google Tasks, nella lista scelta, e compare nel calendario come elemento della giornata;
  - un'attività con durata diventa un blocco o un evento del calendario come oggi, con la copia su Google Calendar se è attiva;
  - la regola si applica anche alla conversione dall'Inbox, dopo A1.
- **Codice:** un modulo `sync/tasks` sul modello di `sync/calendar`, con:
  - API REST e cache locale fuori da sync e backup;
  - coda di invio e WorkManager su Android;
  - impostazioni per lista;
  - test con un server finto, come `GoogleCalendarSyncTest`.
- **Matteo:** abilita la Tasks API e aggiunge lo scope.

### B3. Più automazione nel Planner, anche con IA via OpenRouter (S9, insieme a S12)

- **ADR 0017.** Deve fissare:
  - solo modelli gratuiti di OpenRouter;
  - un limite di 200 richieste al giorno contato nell'app, sotto le 1000 della chiave;
  - la chiave inserita da Matteo, tenuta in Keystore o DPAPI e mai nel repository;
  - dati inviati ridotti al minimo (titoli e durate, nessuna nota), consenso esplicito e un interruttore;
  - l'app funziona del tutto anche senza IA;
  - ogni proposta dell'IA è spiegata e va confermata, come chiede E2.

  Nell'ADR va anche verificato che OpenRouter rispetti il vincolo "nessun costo", cioè un account senza carta.
- **Prima parte, senza IA:**
  - apprendimento locale delle durate reali (§7): la stima suggerita è la mediana del Registro per attività simili, mostrata e modificabile;
  - una modalità di ripianificazione "proponi ogni mattina".
- **Seconda parte, con IA:** proposta del piano della giornata o della settimana e classificazione delle voci dell'Inbox, sempre come proposte da confermare.
- **Motore di regole Trigger → Azioni (S12):** si progetta insieme, nella release successiva, come deciso.

### B4. Progetti in un modulo separato (S4)

- **ADR** che aggiorna lo 0002: un nuovo modulo `shared/feature/projects` accoglie dominio, repository, schermate e ViewModel dei progetti, che oggi stanno in `shared/feature/tasks`. Il contratto verso le attività resta un'interfaccia in `shared/core`.
- Per l'utente non cambia nulla e non serve nessuna migrazione.
- Il refactor procede a passi, con i test verdi dopo ognuno (`KoinGraphTest` compreso), su un branch dedicato e senza altre task che tocchino gli stessi file.

### B5. Campi mancanti delle attività (§3)

- **Una migrazione** per: data di inizio e data preferita, stime minima e massima, contrassegno "opportunistica", difficoltà facoltativa.
- I campi vanno nella parte avanzata dell'editor e nei filtri.
- Nel Planner le attività opportunistiche vengono suggerite solo nei buchi, mai sopra le essenziali.
- Il payload di sync passa a una nuova versione e i campi entrano nel backup.
- Va valutata la compatibilità con le versioni precedenti, che ignorano i campi nuovi.

### B6. Conversione dall'Inbox verso gli altri tipi (§2)

- "Trasforma in" offre Progetto, Evento, Routine e Obiettivo oltre ad Attività. Ogni tipo apre il suo editor precompilato con il testo, come in A1, e `inbox_item.converted_type` registra il tipo scelto.
- In un secondo passo arrivano suggerimenti locali di classificazione, senza IA: date e orari scritti nel testo, parole chiave dei progetti. L'eventuale IA arriva con B3.

### B7. Registro attività più ricco (§5)

- Campi facoltativi: quantità con unità, qualità, energia.
- Una voce si può attribuire a più elementi, con un peso per ciascuno.
- Import CSV e JSON con anteprima e deduplica.
- Serve un ADR per il modello dell'attribuzione e per contare il tempo senza doppioni nelle statistiche.

### Rimandati a una release successiva (decisioni del 2026-12-01)

- Motore di regole Trigger → Azioni ed escalation dei promemoria (S12), insieme a B3.
- Altre lingue (S7), insieme ai formati regionali.
- PIN o biometria, Privacy Center e cifratura del database (S11).
- Export selettivi ICS, Excel e PDF (S13).
- Timer a intervalli e progressivi, profili audio (§6).
- Gamification, versioni delle metriche e feature flag (§10, §12): non pianificati finché non servono.
