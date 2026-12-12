# ADR 0059: dispositivo preferito e subentro nella copia Calendar

Stato: proposto (2026-12-12, Codex; da confermare con Matteo).

## Contesto

La sezione «Dispositivi per la copia» mostra quali dispositivi hanno accesso in scrittura ai calendari selezionati, quale è eletto per la copia e quali sono pronti come riserva. Oggi `CopyElection` elegge un solo dispositivo pronto: quello registrato da più tempo, con spareggio sull'ID; il timeout permette il subentro di un altro dispositivo.

Questa elezione è per account, non per singola attività: il dispositivo che crea o modifica un elemento non diventa per questo il copiatore. L'origine dell'attività non è registrata come dispositivo in un campo dedicato. Google Tasks ha invece una propria scelta del dispositivo di sync, regolata dall'ADR 0016.

## Obiettivo

Preferire, per la copia di un elemento su Google Calendar, il dispositivo che lo ha creato o modificato; se quel dispositivo non è pronto o non conferma la copia entro il timeout, lasciare il lavoro a un dispositivo di riserva. Deve restare un solo dispositivo autorevole per elemento alla volta.

## Alternative

1. **Mantenere l'elezione account-wide attuale.** Non richiede nuovi dati e già supporta il subentro, ma non dà precedenza al dispositivo che ha originato l'elemento.
2. **Preferenza per il dispositivo d'origine, poi subentro deterministico.** Registrare l'origine o il copiatore preferito dell'elemento; se è pronto, gli viene assegnata la copia. Altrimenti tutti i dispositivi eleggono lo stesso candidato di riserva usando disponibilità e timeout. Soddisfa la richiesta senza far scrivere tutti insieme, ma richiede di trasportare lo stato d'origine nella sync e di definire come cambiare preferenza dopo modifiche da un altro dispositivo.
3. **Copia concorrente da tutti i dispositivi.** Può ridurre la latenza, ma introduce inserimenti e aggiornamenti concorrenti, possibili duplicati e conflitti; non è raccomandata.

## Proposta

Valutare l'alternativa 2 per le copie Google Calendar: preferenza legata all'elemento, un singolo writer alla volta, fallback automatico al timeout e riconciliazione idempotente. Il dispositivo preferito dovrebbe rinnovare una presa in carico mentre lavora; gli altri non agiscono finché la presa è valida. Scaduta la presa, tutti devono poter eleggere lo stesso backup dai dati sincronizzati.

Non estendere automaticamente questa scelta a Google Tasks: l'ADR 0016 sceglie un solo dispositivo esplicito perché la Tasks API genera gli ID server-side e il multi-writer può duplicare importazioni o creare conflitti. Per includere Tasks serve una valutazione separata di API, identità, failover e compatibilità.

## Compatibilità e domande da chiudere

- Stabilire se conta il dispositivo di creazione o l'ultimo dispositivo che ha modificato l'elemento.
- Stabilire come rappresentare origine e presa in carico: un campo sincronizzato sull'attività, una tabella di stato per elemento o una preferenza solo per il passaggio corrente. Ogni opzione va valutata rispetto a migrazioni SQLite, payload e versioni miste.
- Definire cosa significa «non ce la fa»: dispositivo non pronto, errore Google, assenza di heartbeat o timeout di una singola operazione. Errori temporanei non devono causare tentativi continui da ogni dispositivo.
- Verificare la concorrenza durante il passaggio di consegne, i riavvii, la rete assente e l'ordine ritardato dei messaggi.
- Verificare inserimento, aggiornamento, spostamento tra calendari, cancellazione e serie con più dispositivi; Google Tasks resta fuori da questa proposta.

Nessuna modifica al codice o allo schema è autorizzata da questo ADR proposto.
