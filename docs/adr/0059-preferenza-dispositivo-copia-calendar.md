# ADR 0059: coda condivisa e subentro nelle sincronizzazioni Google

Stato: accettato (2026-12-12, Matteo; approvato nel thread, implementazione iniziata dopo il merge della PR #360).

## Contesto

Le modifiche dell'app vengono salvate in SQLite e registrate nella `sync_outbox`. La sync cloud pubblica e scarica le righe in un flusso; la copia Google Calendar e Google Tasks parte da coordinatori separati. Non c'è quindi un ordine garantito per cui la modifica interna sia già condivisa prima della chiamata a Google.

Calendar elegge un solo copiatore per account da `google_copy_device.ready` e `seen_at`; l'origine dell'ultima modifica non ha precedenza. Le righe di presenza vecchie possono restare nel database locale anche quando il dispositivo non è più usato. Tasks ha un dispositivo scelto manualmente nelle impostazioni sincronizzate (`google_tasks.device`), quindi la sync resta ferma quando quello designato è offline.

Le copie Calendar hanno un ID Google derivato dall'elemento e un collegamento condiviso. Google Tasks, invece, genera l'ID del task quando il client lo inserisce. In entrambi i servizi una chiamata remota e una scrittura Firestore/SQLite non possono essere un'unica transazione atomica.

## Obiettivi

- Mostrare subito sul dispositivo che opera ogni modifica locale, anche senza rete, e accodare il lavoro esterno senza bloccare l'interfaccia.
- Pubblicare prima nel cloud lo stato canonico dell'elemento; dopo la conferma, eseguire la modifica Calendar/Tasks.
- Dare la prima opportunità al dispositivo che ha generato l'ultima modifica e fare subentrare un dispositivo pronto quando l'origine non è disponibile o non riesce a completare l'operazione.
- Garantire un solo writer attivo per operazione, con riconciliazione idempotente e recupero dopo riavvii.
- Permettere a Matteo di escludere manualmente un dispositivo dai writer Google, senza revocargli l'accesso alla sync cloud dell'app.
- Togliere i dispositivi non più attivi dall'elenco operativo e mantenere una revoca completa per i dispositivi ritirati o non più fidati.
- Evitare che la sync Google Tasks crei o importi una seconda attività con lo stesso titolo e la stessa scadenza esplicita.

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

Separare lo stato **attivo**, **offline**, **escluso dalla copia Google** e **rimosso/revocato**. La schermata dei dispositivi di copia permette di escludere o riabilitare manualmente un dispositivo: l'esclusione, sincronizzata tra i client, lo rende ineleggibile per Calendar e Tasks anche se torna online, ma non ne revoca la sync cloud. Il pulsante già presente «Revoca» in Account e sincronizzazione resta l'azione più forte: rimuove il dispositivo dall'account e blocca la sua sessione. Un dispositivo offline non è eleggibile; superato il periodo di conservazione operativo non appare più tra i candidati, ma può riapparire quando torna, a meno che sia escluso o revocato. La soglia va scelta e resa comprensibile nell'interfaccia.

L'esclusione deve essere un dato condiviso e indipendente dall'heartbeat locale: un'applicazione che si riavvia non deve riabilitarsi da sola annunciandosi nuovamente. L'elenco deve mostrare chiaramente esclusi e offline e offrire la riabilitazione esplicita.

### Doppioni in Google Tasks

La deduplicazione riguarda i task Google e le attività senza orario sincronizzate con Google Tasks; non si applica agli eventi Calendar, dove due eventi con lo stesso titolo e giorno ma orari diversi possono essere intenzionali.

Per il confronto automatico, usare una chiave composta da titolo normalizzato (spazi esterni rimossi, spazi consecutivi collassati e confronto senza distinzione tra maiuscole/minuscole) e data di scadenza esplicita. Se la scadenza manca, il titolo da solo non basta per deduplicare. Le note non distinguono due task con la stessa chiave. Applicare la regola sia quando si abbina un task Google a un'attività già esistente, sia prima di inserire su Google una nuova attività priva di collegamento.

Una corrispondenza deve riutilizzare l'attività app esistente e il suo collegamento, senza creare un'altra attività locale o un altro task Google. Un singolo ID Google non può essere collegato a più attività indipendenti: se il task omonimo è già collegato a un'altra attività, la nuova occorrenza non va importata né inviata come nuovo task e va mostrata come doppione da risolvere. La regola vale per la sync; non impedisce all'utente di creare manualmente attività omonime nell'app. I task già collegati a ID Google diversi non vanno uniti o cancellati automaticamente: rimuovere uno dei task Google può perdere modifiche o riferimenti. La politica proposta è segnalare questi doppioni e lasciare la risoluzione esplicita all'utente; cancellare automaticamente le copie esistenti richiede conferma di prodotto.

### Reattività e garanzie

La reattività percepita è immediata sul dispositivo che salva; la latenza Google dipende da rete e API e il subentro richiede la scadenza della presa in carico. Il sistema può offrire operazioni idempotenti e recupero automatico, non una garanzia exactly-once tra SQLite, Firestore, Google Calendar e Google Tasks: non condividono una transazione. L'identificativo dell'operazione, lo stato della presa in carico e la riconciliazione devono evitare duplicati nei casi ripetibili e rendere esplicito il recupero dei casi ambigui.

## Compatibilità e verifiche richieste

- Versioni vecchie non conoscono presa in carico e origine dell'ultima modifica e potrebbero continuare a copiare con la logica precedente. L'implementazione deve stabilire una soglia minima/versione di protocollo o una migrazione progressiva che eviti writer misti. Aggiornare insieme tutti i dispositivi prima dell'attivazione, se non è possibile una transizione sicura.
- Verificare regole Firestore, limiti e costo sul piano Spark, semantica delle transazioni REST, uso di `sync_outbox`, backup e ripristino, payload e ripresa dopo interruzioni.
- Provare due dispositivi che modificano lo stesso elemento, passaggio d'origine, due writer che tentano insieme, crash prima/dopo la chiamata Google, rete assente, token scaduto, cancellazione e serie, import/export Tasks e versioni vecchie.
- Provare esclusione/riabilitazione manuale del writer, revoca completa distinta, task con stesso titolo e stessa scadenza ma note diverse, task senza scadenza, e due eventi Calendar omonimi a orari diversi.
- Definire nel dettaglio la durata della presa in carico, i tempi di retry/backoff, il periodo di conservazione dei dispositivi offline e cosa mostrare per un risultato Google ambiguo.
- Definire nel codice e nell'interfaccia come presentare e risolvere i doppioni Tasks già collegati a ID Google distinti, senza cancellazione automatica.

Le scelte di prodotto sopra sono approvate. Implementazione nella PR draft #361 sul branch `codex/google-sync-queue-failover`; le verifiche manuali sono ancora da fare (§132).

## Implementazione

- Ogni pass Google con Firebase collegato aspetta che `sync_outbox` sia vuota e acquisisce una presa esclusiva condivisa per servizio con scrittura Firestore condizionale su `updateTime`/`exists`.
- La presa scade dopo 2 minuti, viene rinnovata ogni 30 secondi e un writer in attesa ritenta ogni 10 secondi. Dopo il passaggio Google il writer pubblica i collegamenti e gli esiti app nel cloud prima di rilasciare la presa. L'origine ha una prima opportunità perché completa il pass Google prima di inviare il segnale realtime ai peer; il coordinamento non garantisce exactly-once con versioni precedenti dell'app.
- `google_copy_device.tasks_ready` e `excluded` sono campi condivisi. L'esclusione ferma Calendar e Tasks, non la sync cloud; i dispositivi non visti da oltre 30 giorni spariscono dall'elenco, quelli esclusi restano visibili. Il comando «Revoca» conserva la semantica attuale di revoca completa.
- Le migrazioni 63 e 64 portano il database dalla versione 63 alla 65: readiness/esclusione dei dispositivi e indicatore locale `duplicate_of` per i task in attesa.
- Tasks confronta titolo normalizzato e data esplicita, senza usare le note; senza scadenza non deduplica il solo titolo. I doppioni Google con ID distinti sono mostrati in Impostazioni > Google Tasks, con scelta esplicita per lasciare la copia o rimuoverla. L'upload salta task locali con una chiave già presente su Google.

Compatibilità: aggiornare tutti i dispositivi prima delle prove: le versioni precedenti non acquisiscono la presa condivisa e non rispettano l'esclusione. Se un inserimento Tasks riesce su Google ma il processo si chiude prima di salvare il collegamento, il passaggio successivo prova a riabbinarlo; senza scadenza non esiste una chiave sicura per farlo. Le prove con rete, token e due account/dispositivi sono in [QA-manuale.md §132](../QA-manuale.md).
