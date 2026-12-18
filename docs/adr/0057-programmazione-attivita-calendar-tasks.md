# 0057. Programmazione delle attività tra Calendar e Tasks

Data: 2026-12-11. Stato: accettato (2026-12-11, Matteo; approvazione nel thread).

## Contesto

Gli ADR 0046 e 0056 mandano su Google Calendar le attività con giorno e ora, mentre quelle con il solo giorno restano in Google Tasks. L'ADR 0052 manda già le serie con il solo giorno su Calendar come eventi di giornata intera. Le cancellazioni delle copie di serie da Google non aggiornano le attività locali.

La nuova regola richiesta tratta la presenza di una data o di un'ora come programmazione. La scadenza resta un dato distinto: può provenire da una scadenza impostata nell'app o dalla data importata da Google Tasks.

## Decisione

### Destinazione

- Senza giorno programmato: l'attività resta in Google Tasks, con note, progetto e scadenza esplicita. Se appartiene a un progetto, usa la lista Tasks associata al progetto.
- Con giorno e senza ora: l'attività diventa un evento Google Calendar di giornata intera e lascia Tasks.
- Con giorno e ora: l'attività diventa un evento Calendar indipendentemente dalla durata e lascia Tasks.
- Togliere l'ora mantiene l'evento in Calendar come giornata intera. Togliere il giorno riporta l'attività in Tasks senza data di programmazione.
- Il completamento aggiunge la spunta al titolo della copia Calendar; le attività in Tasks vengono completate come normali task.

### Fine della giornata e scadenze

- Dal giorno successivo a quello programmato, un'attività aperta torna disponibile in Google Tasks. L'evento non completato resta in Calendar come storico; non si aggiunge una spunta.
- Eccezione (2026-12-18, scelta di Matteo): l'evento di giornata intera di un'attività ancora aperta, la cui scadenza esplicita è lo stesso giorno programmato, viene tolto da Calendar dal giorno dopo. Su Google Calendar le attività di Tasks con scadenza compaiono già da sole nello stesso giorno: tenerli entrambi mostrava la stessa cosa due volte. Gli eventi con ora restano come storico (Tasks non porta l'ora), così come quelli completati e quelli con scadenza in un altro giorno. Implementata in `source()` di `TaskCopies.kt`: la copia non c'è più e il normale ciclo di riconciliazione la cancella.
- La data inviata come scadenza a Google Tasks è solo la scadenza esplicita (`due_date`), manuale o importata. Il giorno programmato non diventa automaticamente una scadenza.
- Se non esiste una scadenza esplicita, l'attività tornata in Tasks non ha una data. Se la scadenza esplicita è passata e l'attività non è programmata per una data successiva, resta in Tasks come scaduta con la scadenza originale.
- Importando un task da Google Tasks si conserva la sua data come scadenza e l'attività viene segnata da programmare. Google Tasks non fornisce un orario.

### Serie e cancellazioni da Google Calendar

- Le serie con il solo giorno sono eventi ricorrenti di giornata intera; quelle con giorno e ora sono eventi ricorrenti con orario.
- Un'occorrenza di serie saltata perché non completata è persa: resta in Calendar come storico non barrato e non torna in Tasks. Se viene corretta a posteriori come completata, la sua copia Calendar riceve la spunta; non viene creata una task separata.
- Cancellare una singola occorrenza da Google Calendar toglie la programmazione solo a quell'occorrenza e la riporta in Tasks; le occorrenze successive restano attive. L'eccezione resta registrata dalla serie su Google Calendar, e la copia locale non ricrea l'occorrenza cancellata.
- Cancellare «questa e le successive» interrompe la serie dalla data scelta. Le occorrenze future già materializzate tornano in Tasks senza programmazione, invece di essere eliminate; le occorrenze passate restano storia. La serie terminata e le occorrenze staccate sono registrate nell'outbox in modo idempotente.
- Cancellare una singola copia Calendar di un'attività non ricorrente la riporta in Tasks senza giorno e ora, conservando l'eventuale scadenza esplicita.
- Togliere la programmazione dall'app lascia l'attività aperta e non programmata. Eliminare l'attività da Tasks o dall'app la manda nel Cestino.

### Liste dei progetti

Ogni attività aperta con progetto usa la lista Tasks associata al progetto, incluse le occorrenze di una serie quando rientrano in Tasks. Le regole di destinazione sono applicate a ogni occorrenza in base al suo stato corrente di programmazione.

## Alternative

1. **Mantenere la distinzione attuale tra breve e lunga e lasciare in Tasks le attività con il solo giorno.** Non richiede cambiamenti al routing, ma contraddice la nuova regola e non consente di gestire il giorno intero come evento.
2. **Applicare il routing in base alla programmazione e recepire le cancellazioni di serie.** Copre i comportamenti richiesti e conserva la scadenza come dato indipendente. Richiede modifiche coordinate a Calendar, Tasks e ricorrenze, oltre a una gestione idempotente delle eccezioni remote. È la soluzione consigliata.
3. **Importare e risincronizzare ogni evento Calendar come attività locale.** Darebbe a Calendar autorità più ampia sui dati dell'app, ma introdurrebbe duplicati e conflitti con gli impegni Google già gestiti separatamente; va oltre la richiesta.

## Compatibilità e conseguenze

- Gli ADR 0046 e 0056 vanno aggiornati o sostituiti per il routing delle attività con il solo giorno e per la priorità della scadenza esplicita. L'ADR 0052 resta valido per le serie in uscita, ma la sua regola unidirezionale va aggiornata per le cancellazioni remote.
- Le attività esistenti con solo giorno inizieranno ad apparire come eventi di giornata intera dopo la sync. Il primo aggiornamento può creare copie Calendar; va verificato che dispositivi con copie già presenti non creino duplicati.
- Tutti i dispositivi devono usare una versione compatibile prima di attivare il nuovo routing: una versione precedente può riportare in Tasks attività che la nuova versione considera su Calendar.
- Le cancellazioni remote distinguono l'ID dell'evento ricorrente dall'ID dell'istanza e correlano l'istanza alla sua attività tramite i segmenti salvati e la data originale. Google conserva l'eccezione nella serie; la fine di una serie locale viaggia nel payload esistente della ricorrenza, senza migrazione.
- Le scritture locali e le relative eccezioni devono restare atomiche con `sync_outbox`. Nessun nuovo servizio o dipendenza è previsto.

## Verifiche previste

Test automatici per attività senza giorno, con solo giorno e con giorno e ora; rientro dopo mezzanotte con e senza scadenza esplicita; scadenza futura distinta dal giorno programmato; scadenza importata; occorrenza di serie saltata, poi completata retroattivamente; cancellazione di una singola occorrenza; interruzione «questa e le successive» con occorrenze già create; ripetizione della stessa notifica remota; due dispositivi; fusi orari e passaggio all'ora legale. Servono inoltre prove manuali con un account Google reale.
