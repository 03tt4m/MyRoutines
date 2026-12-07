# ADR 0023: Automazioni ed escalation dei promemoria

Stato: accettato (2026-12-07, unito su `main` da Matteo); proposto (2026-12-06, Claude). Matteo ha delegato le scelte di dettaglio; diventa accettato con il suo ok al merge della PR.

Realizza la parte della spec §13 rimandata dall'[ADR 0005 sui promemoria](0005-notifications.md) e dalla decisione S12: motore Trigger, Condizioni, Azioni ed escalation dei promemoria. Nessuna IA (B3 parte 2 resta posticipata) e nessun servizio esterno.

## 1. Ripetizione ed escalation dei promemoria

- `reminder.repeat_minutes` (ogni quanti minuti, nullo = mai), `reminder.repeat_times` (quante volte ancora, 1-10), `reminder.escalate`.
- Le ripetizioni valgono finché nessuno risponde: se una notifica della stessa catena è letta, completata o eliminata, o è in rinvio, o l'elemento non ha più quell'ancora (per esempio è completato), si fermano.
- Con l'escalation l'ultima ripetizione è importante: suona anche nelle ore di silenzio.
- La risposta è per dispositivo, come lo storico delle notifiche: leggere sul telefono non ferma il computer.

## 2. Automazioni

- Una regola ha un innesco, condizioni facoltative, una o più azioni e la scelta "chiedi prima".
- Inneschi: a un orario in certi giorni, attività completata, routine completata, sessione di timer terminata (una precisa o qualunque).
- Condizioni: tipo di giornata, energia, orario, luogo, in Tutte o Almeno una (motore dell'[ADR 0012](0012-unified-rule-engine.md)).
- Azioni: mandare una notifica, creare un'attività, mettere un'attività nel piano di oggi, avviare una routine, impostare il tipo di giornata.
- Nessuna azione completa, elimina o modifica contenuti esistenti oltre al giorno pianificato: una regola non può quindi innescarne un'altra completando qualcosa. In più ogni evento fa scattare una regola una volta sola e una regola scatta al massimo 20 volte al giorno.
- "Chiedi prima": la regola non esegue; mette l'esecuzione in attesa, manda una notifica e aspetta Esegui o Ignora. È la scelta predefinita se la regola cambia dei dati.

## 3. Due dispositivi

Alternative: (a) ogni dispositivo esegue tutto, con il rischio di attività doppie; (b) ID ricavati dall'evento, che non copre routine avviate e orari; (c) le regole che cambiano dati girano su un solo dispositivo. Si sceglie la (c): `automation_rule.device_id` è il dispositivo che la esegue (quello che la salva; si può spostare qui). Le regole di sole notifiche hanno il campo vuoto e girano su tutti.

## 4. Quando gira

- Il motore dei promemoria accetta partecipanti (`PassParticipant`): le automazioni usano gli stessi passaggi, la stessa sveglia di Android e le stesse ore di silenzio.
- Si guardano gli eventi delle ultime 24 ore, successivi all'attivazione della regola su quel dispositivo. Così arrivano anche quelli portati in ritardo dalla sincronizzazione.
- Registro delle esecuzioni locale al dispositivo (`automation_run`), tenuto 60 giorni; la chiave regola più evento è unica.
- Su Android, con il processo fermo, un evento viene visto al passaggio successivo (sveglia, riapertura, sincronizzazione).

## 5. Moduli

Nuovo modulo `shared/automation`, infrastruttura come `shared/notifications` ([ADR 0002](0002-modules.md)): dipende da `core`, `database`, `designsystem` e `notifications`, da nessuna feature. Le feature offrono azioni ed elenchi con le interfacce di `shared/core/automation`.

## Schema e compatibilità

- `39.sqm` (database 40): tre colonne su `reminder`. Payload dei promemoria 2.
- `40.sqm` (database 41): tabelle `automation_rule` (sincronizzata) e `automation_run` (locale, fuori da sync e backup).
- Dispositivi non aggiornati: ignorano ripetizioni e regole; per la tabella nuova non c'è nulla da perdere.
