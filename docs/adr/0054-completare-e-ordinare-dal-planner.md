# 0054. Completare dal Planner e dal Calendario, e ordinare le priorità a mano

Data: 2026-12-11. Stato: accettata (richiesta di Matteo; accettata con il merge #343).

## Contesto

Il mockup del Planner ha in ogni priorità una casella e una maniglia. Il Calendario non dipende dal modulo delle attività (ADR 0002).

## Decisione

- Contratto `TaskCheck` in `core`, realizzato da `feature/tasks`: completa e riapre con le regole di sempre (storico, serie, sincronizzazione). Se il completamento chiede qualcosa (prerequisiti, criteri, sottoattività da chiudere, o quando è stata fatta se è prevista più avanti) non cambia nulla e si apre l'attività, dove ci sono già le domande.
- La casella sta nelle priorità, nelle righe del Piano e sugli elementi attività del Calendario (blocchi, tutto il giorno, mese, agenda). Eventi, routine e ripetizioni non ancora create non l'hanno. Nelle celle più strette di 72 dp non compare, per lasciare il titolo.
- L'ordine a mano vale per il singolo giorno, nelle impostazioni condivise (`planner.order.<giorno>`, ADR 0053): nessuna modifica al database. Il piano lo segue prima di livello e punteggio; le scadenze rigide del giorno restano davanti.
- Si salva solo fino all'ultima riga toccata: il resto continua a seguire il punteggio. "Ordine automatico" lo cancella.
- Attività completate: nell'app il titolo è barrato e ha una spunta davanti, solo in lettura (non entra mai nel titolo salvato). Google Calendar non permette di formattare il titolo di un evento: la copia di un'attività completata porta "✓ " davanti al titolo e lo perde se l'attività viene riaperta. Il prefisso si aggiunge a ogni scrittura della copia, quindi non si accumula; le copie non tornano mai nell'app come attività, quindi non può rientrare nei titoli. Le singole volte di una serie scritta come evento ricorrente non lo ricevono.
