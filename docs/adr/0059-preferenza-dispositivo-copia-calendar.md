# ADR 0059: coda condivisa e subentro nelle sincronizzazioni Google

Stato: proposto (2026-12-12, Codex; da confermare con Matteo).

## Contesto

Le modifiche dell'app vengono salvate in SQLite e registrate nella `sync_outbox`. La sync cloud pubblica e scarica le righe in un flusso; la copia Google Calendar e Google Tasks parte da coordinatori separati. Non c'è quindi un ordine garantito per cui la modifica interna sia già condivisa prima della chiamata a Google.

Calendar elegge un solo copiatore per account da `google_copy_device.ready` e `seen_at`; l'origine dell'ultima modifica non ha precedenza. Le righe di presenza vecchie possono restare nel database locale anche quando il dispositivo non è più usato. Tasks ha un dispositivo scelto manualmente nelle impostazioni sincronizzate (`google_tasks.device`), quindi la sync resta ferma quando quello designato è offline.

Le copie Calendar hanno un ID Google derivato dall'elemento e un collegamento condiviso. Google Tasks, invece, genera l'ID del task quando il client lo inserisce. In entrambi i servizi una chiamata remota e una scrittura Firestore/SQLite non possono essere un'unica transazione atomica.

## Obiettivi

- Mostrare subito sul dispositivo che opera ogni modifica locale, anche senza rete, e accodare il lavoro esterno senza bloccare l'interfaccia.
- Pubblicare prima nel cloud lo stato canonico dell'elemento; dopo la conferma, eseguire la modifica Calendar/Tasks.
- Dare la prima opportunità al dispositivo che ha generato l'ultima modifica e fare subentrare un dispositivo pronto quando l'origine non è disponibile o non riesce a completare l'operazione.
- Garantire un solo writer attivo per operazione, con riconciliazione idempotente e recupero dopo riavvii.
- Togliere i dispositivi non più attivi dall'elenco operativo e permettere di rimuovere o revocare quelli obsoleti.

## Alternative

1. **Elezione account-wide attuale per Calendar e proprietario fisso per Tasks.** Semplice, ma non dà precedenza al dispositivo che ha appena operato e lascia Tasks dipendente da una scelta manuale potenzialmente obsoleta.
2. **Ogni dispositivo scrive subito su Google e sincronizza in seguito.** Offre bassa latenza, ma consente operazioni concorrenti, duplicati e scritture basate su uno stato vecchio.
3. **Attendere che tutti i dispositivi sincronizzino prima di Google.** Ordine forte, ma un dispositivo spento o senza rete bloccherebbe l'operazione; non soddisfa il requisito di continuità.
4. **Coda condivisa, prima l'origine, writer con presa in carico e backup.** Mantiene la reattività locale, rende visibile il dato condiviso prima di Google e non aspetta dispositivi offline. Richiede un protocollo di presa in carico, versioni delle operazioni e compatibilità per Calendar e Tasks.

## Proposta

Adottare l'alternativa 4 per Calendar e Tasks, con questa sequenza per ogni modifica:

1. Il repository salva subito l'elemento e la relativa voce di sync nella stessa transazione SQLite. La UI aggiorna subito il dispositivo che ha operato.
2. Un trigger locale rapido avvia la sync interna. Questa scarica e fonde lo stato remoto più recente, poi pubblica la modifica in sospeso. I peer connessi ricevono il segnale e aggiornano le proprie copie; non serve attendere quelli offline.
3. Solo dopo che la versione dell'operazione è visibile nello stato condiviso, il dispositivo d'origine prova a scrivere su Google. Le modifiche successive allo stesso elemento incrementano la versione e rendono superato il lavoro precedente.
4. Una presa in carico condivisa e con scadenza impedisce a più dispositivi di elaborare contemporaneamente la stessa versione. Se l'origine non è pronta, è offline o fallisce, un dispositivo di riserva già autorizzato può acquisirla dopo il timeout. Il tentativo fallito resta visibile e ritentabile; un errore di credenziali non deve produrre cicli rapidi di subentro.
5. Dopo l'esito Google, il writer pubblica il collegamento/risultato nella sync cloud. Tutti i dispositivi aggiornano lo stato; un passaggio ripetuto trova l'operazione già allineata e non crea una nuova copia.

La presa in carico deve essere acquisita con un'operazione atomica condizionale sul cloud (transazione o precondizione con versione). Il protocollo attuale di `FirestoreCloudStore.push` scrive snapshot con commit batch e non implementa questa presa in carico: va esteso o sostituito con una chiamata REST transazionale/condizionale compatibile con le regole e il piano Firebase Spark. Non basta eleggere un writer da heartbeat: due dispositivi che leggono snapshot diversi durante un passaggio potrebbero entrambi agire.

### Calendar e Tasks

- **Calendar:** conservare gli ID deterministici e il reconciler esistente; collegare la copia a una versione dell'elemento e usare la presa in carico condivisa per serializzare inserimenti, aggiornamenti, cancellazioni e serie.
- **Tasks:** sostituire il proprietario manuale con la stessa politica di disponibilità e failover, ma solo tra dispositivi che hanno collegato Tasks e possiedono credenziali valide. Il token OAuth resta locale al dispositivo, non viene mai trasferito. Prima di inserirlo, rendere recuperabile il risultato di un'interruzione tra l'inserimento Google e il salvataggio del suo ID: l'API Tasks assegna l'ID server-side, quindi una presa in carico da sola non garantisce exactly-once dopo un arresto in quel punto. Valutare un marcatore idempotente e la sua compatibilità con note e importazioni, oppure dichiarare e gestire il raro esito ambiguo senza creare un duplicato silenzioso.
- **Rete assente sul dispositivo d'origine:** la modifica resta salvata e visibile localmente; Google non può essere aggiornato finché il dato non raggiunge il cloud e un writer connesso. È il limite necessario per rispettare l'ordine richiesto.

### Dispositivi obsoleti

Separare lo stato **attivo**, **offline** e **rimosso/revocato**. Un dispositivo senza heartbeat non è eleggibile; superato il periodo di conservazione operativo non appare più tra i dispositivi candidati. La rimozione definitiva o la revoca invalida l'accesso, mentre un dispositivo semplicemente offline può riapparire quando torna e annuncia la propria presenza. La soglia va scelta e resa comprensibile nell'interfaccia; la lista non deve dipendere solo dal vecchio record di presenza locale.

### Reattività e garanzie

La reattività percepita è immediata sul dispositivo che salva; la latenza Google dipende da rete e API e il subentro richiede la scadenza della presa in carico. Il sistema può offrire operazioni idempotenti e recupero automatico, non una garanzia exactly-once tra SQLite, Firestore, Google Calendar e Google Tasks: non condividono una transazione. L'identificativo dell'operazione, lo stato della presa in carico e la riconciliazione devono evitare duplicati nei casi ripetibili e rendere esplicito il recupero dei casi ambigui.

## Compatibilità e verifiche richieste

- Versioni vecchie non conoscono presa in carico e origine dell'ultima modifica e potrebbero continuare a copiare con la logica precedente. L'implementazione deve stabilire una soglia minima/versione di protocollo o una migrazione progressiva che eviti writer misti. Aggiornare insieme tutti i dispositivi prima dell'attivazione, se non è possibile una transizione sicura.
- Verificare regole Firestore, limiti e costo sul piano Spark, semantica delle transazioni REST, uso di `sync_outbox`, backup e ripristino, payload e ripresa dopo interruzioni.
- Provare due dispositivi che modificano lo stesso elemento, passaggio d'origine, due writer che tentano insieme, crash prima/dopo la chiamata Google, rete assente, token scaduto, cancellazione e serie, import/export Tasks e versioni vecchie.
- Definire nel dettaglio la durata della presa in carico, i tempi di retry/backoff, il periodo di conservazione dei dispositivi offline e cosa mostrare per un risultato Google ambiguo.

Nessuna modifica al codice o allo schema è autorizzata da questo ADR proposto.
