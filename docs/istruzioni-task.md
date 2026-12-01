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

### Già fatto: S5 dispositivi

"Rimuovi dalla lista" e "ultima sincronizzazione" ci sono già in Impostazioni > Account e sincronizzazione > Dispositivi collegati (`SyncSection.kt`). Nessuna task; se Matteo non li vede è da verificare con la QA.

## B. Task complesse (Claude)

In ordine, una alla volta.

1. **Cestino (S10).** Vista unica degli elementi eliminati (attività, progetti, eventi, routine, obiettivi, voci dell'Inbox) con ripristina ed elimina definitivamente, e conservazione automatica (per esempio 30 giorni). Delicata: l'eliminazione definitiva deve restare coerente con i tombstone della sync (ADR 0007) e con i legami tra tabelle.
2. **Backup su Google Drive (S13).** Copia del backup JSON in una cartella dell'app su Drive, con scope `drive.file` e accesso per dispositivo come per Calendar (ADR 0008). Richiede un ADR (scope, quote, conservazione, ripristino da Drive).
3. **Google Tasks bidirezionale (S3, S2 seconda parte).** Nuovo ADR che sostituisce lo 0013: liste, mappatura task ↔ attività, classificazione all'importazione, attività senza durata come task Google e con durata come evento, conflitti ed eliminazioni.
4. **IA nel Planner via OpenRouter (S9).** ADR prima del codice: solo modelli gratuiti, limite di 200 richieste al giorno, chiave in archivio protetto, dati inviati ridotti al minimo e consenso esplicito, funzionamento completo senza IA.
5. **Moduli separati (S4).** ADR che aggiorna lo 0002 e refactor senza cambi visibili: progetti fuori dal modulo `tasks`.

Rimandati a una release successiva: motore di regole Trigger → Azioni (S12, insieme all'IA), altre lingue (S7), PIN o biometria (S11), export ICS, Excel e PDF (S13).
