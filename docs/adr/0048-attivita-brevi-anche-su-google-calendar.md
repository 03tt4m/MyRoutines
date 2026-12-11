# ADR 0048: attività brevi con orario anche su Google Calendar

Data: 2026-12-10. Stato: accettata (richiesta di Matteo); la parte "la task resta in Google Tasks" è sostituita dall'ADR 0056.

## Contesto
Le attività fino a 15 minuti sono Google Tasks (ADR 0046). L'API di Tasks ignora l'ora e l'API di Calendar non crea task: non c'è modo ufficiale di avere in Google una task con orario.

## Decisione
Facoltativa e comune a tutti i dispositivi: ogni attività breve con giorno e ora diventa anche un evento in un calendario scelto (o creato dall'app, «Attività MyRoutines»), con un testo davanti al titolo («Attività: » se non cambiato) e un colore o un'etichetta di quel calendario. La task resta in Google Tasks: la spunta si fa lì o nell'app.

L'evento è una copia come le altre (stesso id derivato dall'attività, stesso dispositivo che copia): segue giorno, ora, durata e titolo; sparisce se l'attività perde l'orario, viene annullata, archiviata o eliminata, o se l'opzione viene spenta. Cancellato su Google, toglie giorno e ora all'attività (come per le copie delle attività lunghe). Le modifiche fatte su Google all'evento non tornano nell'attività.

## Conseguenze
In Google Calendar un'attività breve compare due volte se è attiva la vista Tasks. Le attività lunghe non cambiano.
