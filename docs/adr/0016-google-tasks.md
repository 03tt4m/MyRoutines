# ADR 0016: Google Tasks bidirezionale e attività senza durata

Stato: accettato (2026-12-05) su delega di Matteo ("scrivi tu gli ADR decidendo in autonomia, in linea generale"). Le scelte che toccano i dati sono in "Da rivedere prima del merge". Sostituisce l'[ADR 0013](0013-google-tasks-rimandato.md).

> Aggiornamento 2026-12-10 (richiesta di Matteo): le liste sono accese da sole, anche quelle nuove (una spenta dall'utente resta spenta); "Chiedi conferma" è spento all'inizio. Superano "Niente viene inviato finché l'utente non abilita una lista" e il valore iniziale di "Importazione". L'ora di un task di Google resta non importabile: l'API conserva solo la data.

> Secondo aggiornamento 2026-12-10 (richiesta di Matteo): un'attività importata ha `task.needs_review` (migrazione `60.sqm`, database 61, payload attività 15) e sta in "Da sistemare" finché non viene modificata nell'app. Scelto un campo e non l'Inbox: l'Inbox non è un'attività e romperebbe il legame con Google. Un'attività di primo livello, aperta e senza sotto-attività su Google, passa con `tasks.move` nella lista legata al suo progetto (supera "Un'attività già legata resta nella sua lista"). Compatibilità: una versione precedente ignora il campo nuovo e lo conserva; i dati vecchi valgono "già sistemata".

## Contesto

Spec §14 e decisioni S2 e S3 del 2026-12-01: Google Tasks va reintegrato, bidirezionale e con più liste; un'attività senza durata si comporta come un elemento di Google Tasks (in giornata, senza orario), con una durata diventa un blocco o un evento. L'Inbox resta un'entità separata e la conversione apre l'editor dell'attività: la stessa regola vale per le attività nate lì. Vincoli: costo zero, nessun backend, local-first.

Dati della Tasks API verificati il 2026-12-05 sulla documentazione ufficiale:

- limite di cortesia di 50.000 richieste al giorno per progetto ([limiti](https://developers.google.com/workspace/tasks/limits)); il limite al minuto dell'API REST non è dichiarato;
- `due` conserva solo la data; titolo fino a 1024 caratteri, note fino a 8192; stato `needsAction` o `completed` ([risorsa Task](https://developers.google.com/workspace/tasks/reference/rest/v1/tasks));
- elenco con `updatedMin`, `showDeleted`, `showHidden`, `showCompleted`, `maxResults` fino a 100 ([tasks.list](https://developers.google.com/workspace/tasks/reference/rest/v1/tasks/list));
- l'ID non è scelto dal client e `If-Match` non è documentato; il padre si indica all'inserimento ([tasks.insert](https://developers.google.com/workspace/tasks/reference/rest/v1/tasks/insert)). La documentazione non dice quanti livelli di sotto-attività sono ammessi: l'app ne usa uno, come Google Tasks nella sua interfaccia.

## Decisione

### Accesso

Scope `https://www.googleapis.com/auth/tasks`, concesso per dispositivo e a parte da Calendar e Drive: Play services su Android, refresh token cifrato con DPAPI in `tasks.bin` su Windows. Niente viene inviato finché l'utente non abilita una lista.

### Chi sincronizza: un solo dispositivo

Parla con Google un dispositivo alla volta, scritto nelle impostazioni condivise `google_tasks.device` e `google_tasks.device_name`. Lo diventa il primo che collega Google Tasks; dagli altri si può prendere il posto con un pulsante. Gli altri vedono i risultati tramite la sync cloud.

Alternative scartate: tutti i dispositivi sincronizzano (Google non accetta ID del client, quindi doppioni, doppie importazioni e conflitti falsi); elezione automatica con timeout come per le copie di Calendar (una tabella di presenza in più e due dispositivi attivi nei passaggi). Costo della scelta: se quel dispositivo è spento, Google si aggiorna quando torna.

### Quali liste e quali attività

- Ogni lista ha un interruttore e può essere legata a un progetto o a una categoria; una sola lista è la predefinita per le attività nuove.
- Va a Google un'attività aperta, non eliminata e **senza durata** (stima fissa, minima e massima tutte vuote). La lista è quella del suo progetto, poi della sua categoria, poi la predefinita; senza nessuna delle tre non viene inviata. Un'attività già legata resta nella sua lista.
- Le sotto-attività seguono il padre, un solo livello: vanno solo se il padre di primo livello è su Google. I livelli più profondi restano nell'app. Cambiare il padre di un'attività già legata non viene riportato su Google.
- Quando un'attività ottiene una durata viene **eliminata da Google** e il legame resta marcato: da quel momento è un blocco o un evento, con la copia su Google Calendar se attiva (ADR 0008). Se perde la durata torna su Google.
- Nel calendario e nel Planner un'attività senza durata con una data resta un elemento di giornata, come oggi.

### Campi

| App | Google Tasks |
|---|---|
| titolo | `title`, troncato a 1024 caratteri |
| note | `notes`, troncate a 8192 |
| scadenza (solo giorno; l'eventuale ora resta nell'app) | `due` |
| completata, annullata o archiviata | `status = completed` |
| padre | `parent` all'inserimento |

Tutto il resto resta solo nell'app. Un troncamento verso Google non accorcia mai il testo nell'app. Un completamento da Google passa dalla stessa logica dell'app (storico, serie ricorrenti, promemoria). Google Tasks non ha orari né ricorrenze: di una serie va su Google ogni occorrenza aperta, come attività singola.

### Conflitti ed eliminazioni

- Il legame conserva l'ultima versione concordata dei campi (`base`). La fusione è **campo per campo**: cambiato da una parte sola, vince quella; cambiato da entrambe in modo diverso, vince la modifica più recente e il valore perso resta nel legame finché l'utente lo applica o lo scarta.
- Eliminata o cestinata nell'app: eliminata su Google. Eliminata su Google: l'attività va nel Cestino (ADR 0014), da cui si può ripristinare e allora torna su Google.
- Un'attività che sul dispositivo non c'è ancora (sync cloud in ritardo) non provoca eliminazioni: si elimina da Google solo se è cestinata o eliminata per sempre.

### Importazione

- Un task di Google sconosciuto, aperto e con del testo, diventa un'attività con il progetto o la categoria della lista. Con "Chiedi conferma" (acceso all'inizio) aspetta in Impostazioni > Google Tasks, dove si accetta, scegliendo la priorità, o si scarta. I task già completati su Google non si importano.
- Niente doppioni: se esiste un'attività aperta non ancora legata con gli stessi titolo, note e scadenza, viene collegata a quel task. L'ID delle attività importate si calcola dall'ID di Google, quindi una ripetizione dopo un'interruzione non ne crea una seconda.
- Il progetto e la categoria di un'attività importata si cambiano poi dal suo editor, che non la sposta di lista.

### Quando

All'avvio, 3 secondi dopo una modifica alle attività o alle liste, ogni 10 minuti con l'app attiva, a mano, e su Android ogni 30 minuti con l'app chiusa (WorkManager, rispettando "solo Wi-Fi"). Rete ed errori di Google: attesa crescente; quota o limite di frequenza: il passaggio si ferma e quello che manca resta da fare. Con tre liste un passaggio senza modifiche usa 4 richieste, circa 600 al giorno.

### Dati

Migrazione `34.sqm` (database 35):

- `google_task_list` e `google_task_pending`: cache e importazioni in attesa del dispositivo che sincronizza, fuori da sync e backup;
- `google_task_binding` (id = lista di Google) e `google_task_link` (id = attività): sincronizzate e nei backup, senza chiavi esterne perché il legame deve sopravvivere all'attività finché Google non è avvisato.

Scollegare revoca l'accesso, svuota le due tabelle locali e libera il ruolo; attività, legami e scelte restano.

## Da rivedere prima del merge

Riguardano i dati, e sono state decise così:

1. Titoli e note delle attività senza durata delle liste abilitate escono verso Google.
2. Dare una durata a un'attività la toglie da Google Tasks, anche se era nata lì.
3. Eliminare un task su Google manda l'attività nel Cestino dell'app.

## Conseguenze

- Nuovo scope OAuth: Matteo abilita la Tasks API e aggiunge lo scope ([setup-account.md](../setup-account.md) §3); in modalità Testing il consenso scade dopo 7 giorni, come per Calendar.
- Nuove tabelle sincronizzate: una versione vecchia dell'app le ignora. Conviene aggiornare tutti i dispositivi prima di usare la funzione.
- Con liste condivise o task assegnati (da Documenti o Chat) l'app non fa nulla di particolare: non li chiede (`showAssigned` spento).
