# ADR 0046: attività, impegni ed eventi

Stato: accettato (2026-12-08, Matteo). Implementata la prima parte (dati, editor, Tasks e copia su Calendar); il resto è in [PIANO.md](../PIANO.md). Nasce dalla richiesta di Matteo del 2026-12-08 ("Ridefiniamo le regole su attività, eventi e promemoria") e dalle sue risposte sul glossario. Sostituisce la sezione "Quali liste e quali attività" dell'[ADR 0016](0016-google-tasks-bidirezionale.md) e precisa l'[ADR 0008](0008-google-calendar.md) e l'[ADR 0045](0045-livelli-di-automazione-del-planner.md).

> Aggiornamento 2026-12-10 (richiesta di Matteo): vanno su Calendar solo le attività con durata sopra i 15 minuti; le rapide e le normali restano su Google Tasks.

## Contesto

Oggi: `task` ha `planned_date` e una stima; un'attività con orario è un blocco `calendar_event` (`kind = BLOCK`, `origin = PLANNER`, `task_id`); gli eventi di Google sono una cache (`google_event`) in sola lettura per il Planner. Un'attività con durata viene tolta da Google Tasks (ADR 0016). Mancano: l'orario fisso scelto dall'utente come cosa distinta dalla proposta del Planner, la conversione di un impegno in attività senza duplicati, e regole di cancellazione coerenti tra app, Tasks e Calendar.

## Decisione

### Glossario (valido in tutta l'app e nel manuale)

| Termine | Che cos'è | Dove vive |
|---|---|---|
| Impegno | Evento di Google Calendar importato (con luogo, note, link). Guida la pianificazione. Non si modifica dal Planner, solo dal Calendario | `google_event` |
| Evento | Impegno creato nell'app, con durata o giornata intera | `calendar_event`, `kind = EVENT`, copia su Google se scelta |
| Attività normale | Circa 10-15 minuti. Il Planner la gestisce liberamente | `task`, `size = NORMAL` |
| Attività rapida | Circa 2-5 minuti. Fino a 3 in uno slot di 15 minuti, a scatti di 5, senza pause fra loro | `task`, `size = QUICK` |
| Attività con durata | Pianificabile dal Planner. È la stessa cosa di un evento: ha una durata e, quando ha data e ora, un blocco in Calendar | `task`, `size = TIMED` (stima 15 minuti o più) |
| Non schedulata | Attività senza giorno né ora | `task` senza `planned_date` |

`size` non è una stima nuova: si imposta dall'editor (rapida, normale, oppure si inserisce una durata e diventa con durata) e la stima resta in `estimate_minutes`. Una durata sotto 15 minuti non rende un'attività "con durata". Il valore predefinito è `NORMAL`.

### Data, ora e orario fisso

- `planned_date` e il nuovo `planned_minute` (minuto del giorno, nullo se solo giorno) sono la **pianificazione scelta dall'utente**: orario fisso. Il Planner non li sposta mai, in nessun livello di automazione (ADR 0045). Può solo suggerire un nuovo orario.
- Le proposte del Planner restano blocchi `origin = PLANNER` e non cambiano `planned_*` finché l'utente non le conferma (conferma = scrive `planned_*`; vedi il blocco Planner per l'aspetto).
- Una pianificazione può cadere solo da adesso in poi; una già trascorsa la inserisce l'utente a mano (risposta di Matteo): il Planner non propone mai il passato e le attività completate indicano quando sono state fatte, modificabile a mano.
- Scadenza con ora: `due_minute` (nullo = solo giorno). Google Tasks conserva solo la data: l'ora resta nell'app, come già per `due`.
- Un'attività con orario fisso non completata a quell'ora resta **ben visibile** in "Da riprogrammare" (Oggi e Planner) e non si sposta da sola. A fine giornata la Revisione chiede cosa farne: riprogrammare, lasciare in "Non schedulata", completare con orario, eliminare.

### Cosa va su Google

Precisazione di Matteo del 2026-12-08, che prevale sulla tabella: ogni attività con giorno e ora va su Calendar, anche rapida o normale (Tasks non tiene le ore), e lascia Tasks quando la copia esiste; il Planner propone da solo soltanto le attività senza giorno. Seconda precisazione dello stesso giorno: alle attività con il solo giorno il Planner propone un orario in quel giorno, evidenziandolo, senza cambiare il giorno; senza conferma restano "tutto il giorno". Un impegno convertito è controllato dall'app (spostando l'attività si sposta l'evento); gli impegni non convertiti si modificano solo dal Calendario. Non si convertono gli impegni di giornata intera. Gli impegni con invitati si convertono solo dopo una conferma che avvisa che Google manderà loro gli aggiornamenti (2026-12-09, B1.3): l'app ricorda la conferma nel legame `google_copy` (prefisso `g|`), e un impegno che riceve invitati dopo la conversione resta fermo. Una modifica fatta su Google a un impegno convertito (titolo, note, orario, durata) passa nell'attività se l'attività non è cambiata nel frattempo; se sono cambiati entrambi vince l'app.

| Attività | Google Tasks | Google Calendar |
|---|---|---|
| Rapida o normale, senza giorno | sì, senza data | no |
| Rapida o normale, con giorno (e ora) | sì, con `due` = giorno | no |
| Con durata, non schedulata | sì, senza data (cambia l'ADR 0016) | no |
| Con durata, con giorno e ora | no (tolta, come oggi) | sì, copia (ADR 0008) |
| Con durata, con solo il giorno | sì, con `due` | no |

Tornare non schedulata, o perdere la durata, riporta l'attività nella tabella giusta: sparisce da Calendar e torna su Tasks. Eventi, impegni e blocchi di tempo (tragitti, attività, obiettivi) seguono Calendar. Solo gli eventi segnati "solo nell'app" restano fuori; le routine possono essere eventi o attività, secondo la loro scelta.

Instradamento:
- Calendario di destinazione: scelta per evento; regola per categoria (categoria → calendario); se manca, il calendario predefinito.
- Lista Tasks: progetto, poi categoria; le attività senza nessuno dei due vanno nella lista predefinita ("Le mie attività"), invece di non partire come oggi.

### Conversione di un impegno in attività

- Impegno da 15 minuti o più → attività con durata; sotto 15 → attività normale. Entrambe **tengono data e ora** come orario fisso. L'utente può cambiare la scelta in fase di conversione.
- Nuovo campo `task.origin_event` (riferimento versionato al calendario e all'evento di Google, come in `project_link`). Con questo legame l'evento non si mostra due volte: nel Calendario compare una volta sola, come attività con il suo impegno originale.
- Un impegno da 10 minuti non convertito resta com'è, senza modifiche (risposta di Matteo).
- Gli elementi presi da Calendar finiscono in un elenco cronologico in cui ognuno si converte, si collega a un progetto o si lascia come impegno. Dove sta l'elenco (vista nel Calendario o sezione nuova) è una scelta del blocco Planner.

### Cancellazioni

- Eliminare un'attività con copia su Calendar elimina anche la copia.
- Eliminare dal Calendar la copia di un'attività non elimina l'attività: la rende non schedulata (si riprogramma).
- Eliminare dall'app un evento nato nell'app o un impegno importato è consentito. Per gli importati: una sola conferma, con «Solo dall'app» (decisione di Matteo del 2026-12-09, supera la doppia conferma); va nel Cestino (ADR 0014) e il ripristino lo ricrea su Calendar. Da verificare prima del codice: Google consente di ripristinare un evento cancellato solo con la richiesta di aggiornamento sull'evento cancellato, per un tempo limitato; altrimenti si ricrea con un nuovo ID e i collegamenti (`origin_event`) vanno aggiornati.
- Una cancellazione definitiva passa dalla Danger Zone (ADR 0034).

### Tragitto prima degli impegni

Il Planner riserva il tempo di spostamento (ADR 0041, `kind = TRAVEL`) prima di ogni elemento con luogo diverso da quello precedente, **compresi gli impegni di Google** e le attività con orario fisso. Il dettaglio (posizione di partenza al mattino, margine del 20%, minimo 5 minuti, avviso se manca l'indirizzo) è nel blocco Luoghi.

### Dati

Migrazione `48.sqm` (database 49), una sola:
- `task.size TEXT NOT NULL DEFAULT 'NORMAL'`, `task.planned_minute INTEGER`, `task.due_minute INTEGER`, `task.origin_event TEXT`.
- Riempimento: stima ≥ 15 → `TIMED`, stima ≤ 5 → `QUICK`, altrimenti `NORMAL`. `planned_minute` si riempie dal blocco `origin = PLANNER` collegato solo se l'utente lo aveva spostato a mano; in dubbio resta nullo.
- Nuova impostazione `google_calendar.category_map` (categoria → calendario).

### Esito sul ripristino e scelte della chiusura (2026-12-08)

- La documentazione Google dice che gli eventi cancellati, sul calendario dell'organizzatore, restano ripristinabili per un tempo non dichiarato; non descrive la chiamata né il riuso dell'ID. L'app prova `events.patch` con `status = confirmed` (conserva invitati e dettagli); se l'evento non c'è più lo ricrea con un nuovo ID. **Da provare su un account vero.** `origin_event` non è coinvolto: gli impegni convertiti si eliminano dall'attività.
- Il Cestino degli impegni è la tabella locale `google_trash` (migrazione `49.sqm`): vale solo sul dispositivo che ha eliminato, come la cache degli eventi.
- La scelta del calendario per singolo elemento è l'impostazione sincronizzata `google_calendar.item_map`, senza nuove colonne.

## Modifica dal Planner (2026-12-11)

Per richiesta di Matteo la modifica rapida del Planner è la stessa del Calendario, anche per gli eventi: un impegno modificabile si può quindi cambiare dal riquadro rapido del Planner. Resta valido che lo si trascina solo dal Calendario. Questa frase prevale sul "solo dal Calendario" scritto sopra.

## Scelte del blocco Planner (2026-12-08)

- Conferma, trascinamento e scelta dell'ora scrivono `planned_*`; "Metti nel calendario" continua a salvare proposte.
- Orari senza proposte: impostazioni del dispositivo `planner.blocked.*` (data, giorno della settimana, ogni giorno), come la disponibilità.
- `task.can_anticipate` (`51.sqm`, payload attività 13): una versione precedente lo ignora. Spostando prima un'attività, il giorno originale resta in `preferred_date`.
- L'elenco degli impegni da trasformare resta nel Calendario.

## Alternative scartate

- Tipo separato per "attività con durata" e per "evento": Matteo li definisce la stessa cosa, e due tabelle duplicherebbero sync, Google e Planner.
- Dedurre `size` solo dalla stima: una stima di 12 minuti per un impegno importato non lo renderebbe "normale" in modo prevedibile e l'utente non potrebbe dire "rapida" senza cambiare la stima.
- Tenere le attività con durata non schedulate fuori da Google Tasks (ADR 0016): le farebbe sparire da tutte le liste di Google finché non vengono pianificate.

## Compatibilità

- Nuove colonne sincronizzate: una versione precedente dell'app le ignora e non scrive `size`; nei suoi payload il valore mancante vale `NORMAL`. Backup e payload di sync: stesse regole dei campi opzionali (come `start_date`, ADR 0019).
- Cambia l'ADR 0016 per le attività con durata: all'aggiornamento il prossimo passaggio di sync le riporta su Tasks, senza data se non schedulate.
- Nessun nuovo servizio, nessun costo.

## Da rivedere prima di scrivere il codice

1. Le attività con durata non schedulate tornano su Google Tasks (cambia l'ADR 0016).
2. Il ripristino di un impegno importato dal Cestino dipende da come risponde Google (verifica prima).
3. L'ora di un'attività con orario fisso e solo `due` resta solo nell'app: su Google Tasks si vede il giorno.
4. Le tre risposte di Matteo sono recepite così: impegno di 10 minuti non convertito invariato; convertito = attività normale con data e ora fisse; attività con durata = evento; retroattive a mano.
