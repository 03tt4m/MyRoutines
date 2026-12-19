# ADR 0058: destinazione delle attività programmate e dispositivi Calendar

Stato: accettato (2026-12-12, Matteo; scelta confermata nel thread).

## Contesto

L'ADR 0057 stabilisce quando un'attività lascia Google Tasks e diventa un evento Google Calendar, ma il codice continua a usare il calendario generale per le attività con giorno. La schermata separata «Attività con orario» suggerisce invece una destinazione diversa e il suo selettore non governa tutte le attività programmate. Le regole per categoria e per singolo elemento sono già condivise e permettono destinazioni più specifiche.

La copia su Google è eletta in base a un ordine manuale dei dispositivi. Ogni dispositivo registra già nel database condiviso se può scrivere nel calendario (`google_copy_device.ready`) e l'ultimo heartbeat (`seen_at`).

## Decisione

- Il calendario scelto in «Attività programmate» è la destinazione predefinita per tutte le attività con giorno, sia giornaliere sia con orario, comprese le serie.
- Se questo selettore è vuoto, si usa il calendario scelto in «Copia su Google».
- La scelta per il singolo elemento prevale sulla categoria; la categoria prevale sul calendario predefinito. Un override non scrivibile viene ignorato e si usa il livello successivo. Un dispositivo è pronto solo se può scrivere nei calendari predefiniti selezionati; altrimenti può subentrare un altro dispositivo.
- La schermata distingue chiaramente la destinazione generale da quella delle attività programmate; l'opzione vuota del secondo selettore significa «Usa il calendario di Copia su Google».
- I dispositivi hanno pari priorità configurabile. Tra quelli pronti e con heartbeat entro il timeout, l'app sceglie in modo deterministico un solo dispositivo; gli altri sono riserve automatiche. A parità di disponibilità si usa l'ID stabile del dispositivo come spareggio.
- Non si introduce una nuova colonna: `google_copy_device` contiene già stato di disponibilità e heartbeat per dispositivo, sincronizzati tramite outbox.

## Alternative

1. **Usare sempre il calendario generale per le attività programmate.** Mantiene il routing attuale, ma rende fuorviante la sezione dedicata alle attività.
2. **Usare il calendario dedicato come destinazione predefinita, con override per elemento e categoria.** Chiarisce la scelta e mantiene il routing esistente più specifico; è la soluzione scelta.
3. **Far scrivere tutti i dispositivi contemporaneamente.** Può creare richieste duplicate e conflitti sulle stesse copie Google; non è scelto.
4. **Mantenere una priorità manuale del dispositivo.** Consente di fissare un principale, ma richiede intervento quando il dispositivo cambia o resta offline; viene sostituita dall'elezione automatica.

## Compatibilità e conseguenze

- L'ordine salvato dalle versioni precedenti non viene più usato. I dispositivi devono essere aggiornati insieme: una versione vecchia può eleggersi con il vecchio ordine mentre quella nuova sceglie senza priorità, causando due copie concorrenti.
- Le preferenze di destinazione restano impostazioni condivise; il registro di disponibilità resta per dispositivo. Nessuna migrazione di database e nessun nuovo payload.
- Gli eventi già copiati vengono spostati al calendario predefinito nuovo al passaggio successivo; gli override per categoria e singolo elemento continuano a valere.

## Verifiche previste

- Attività non ricorrente e serie con solo giorno o giorno e ora sulla destinazione dedicata.
- Fallback al calendario generale, override per categoria e per singolo elemento.
- Destinazione non scrivibile, nessun dispositivo pronto, un dispositivo pronto, più dispositivi pronti e passaggio al successivo dopo il timeout.
- Due dispositivi che calcolano l'elezione dallo stesso insieme di stati devono scegliere lo stesso dispositivo.
- Prova manuale della selezione di un calendario diverso e dell'elezione con almeno due dispositivi.

## Aggiornamento 2026-12-19: testo e colore delle attività

Questa decisione aveva tolto il testo «Attività: » davanti al titolo e il colore delle attività (ADR 0048 e 0056). Il 2026-12-19 Matteo ha scelto di rimetterli come impostazione facoltativa, spenta di default (domanda 9 del rapporto errori). In «Calendario attività programmate» un interruttore aggiunge il testo davanti al titolo di ogni attività copiata, anche nelle serie; un colore di Google vale per le attività il cui progetto non ha un colore, prima di quello della categoria. Impostazioni condivise `google_calendar.task_prefix` e `google_calendar.task_color`, nessuna migrazione.
