# ADR 0020: Registro più ricco: quantità, qualità, energia, attribuzione e import

Stato: accettato (2026-12-05) su delega di Matteo ("scrivi tu gli ADR decidendo in autonomia, in linea generale").

## Contesto

Spec §5: una voce del registro può avere quantità e unità, qualità, energia; può contare per più attività, progetti, routine o obiettivi con pesi espliciti, senza doppi conteggi; il registro si importa da CSV e JSON con convalida, anteprima, doppioni e annullamento.

## Decisione

### Dettagli di una voce

Tutti facoltativi: quantità (numero non negativo, con unità libera), qualità da 1 a 5, energia da 1 a 3.

### Attribuzione

- Una voce può contare per uno o più elementi (`TASK`, `PROJECT`, `ROUTINE`, `GOAL`), ognuno con un peso in percentuale; nel salvataggio i pesi fanno 100 e nessun elemento si ripete.
- Senza righe di attribuzione valgono `task_id`, `routine_id` e `goal_id` come oggi. Con righe valgono **solo** le righe.
- **Totali** (tempo di un periodo, mappa oraria, Focus, diario, calendario) sommano le voci: mai le attribuzioni.
- **Suddivisioni e tempo di un elemento** (statistiche per categoria, progetto e attività; tempo di attività, progetti e obiettivi; revisione; apprendimento delle durate) usano le quote. Un'unica vista SQL, `activity_share`, le calcola per tutti.
- Quota = durata × peso / somma dei pesi, arrotondata per difetto; il resto va alla prima riga per id. Dividere per la somma, e non per 100, fa sì che due dispositivi che aggiungono righe diverse alla stessa voce non contino mai più della sua durata.

### Dati

Migrazione `35.sqm` (database 36): colonne `quantity`, `quantity_unit`, `quality`, `energy` su `activity_entry`; tabella `activity_attribution` con id `<voce>:<tipo>:<elemento>`, uguale su ogni dispositivo, sincronizzata e nei backup; vista `activity_share`. Payload del registro alla versione 5. Una versione vecchia ignora campi e righe nuovi; conviene aggiornare tutti i dispositivi prima di usarli (vedi la nota sulle colonne nuove in PIANO.md).

### Import ed export del registro

- Formato con intestazione `started_at,ended_at,title,duration_ms,pause_ms,outcome,notes,quantity,quantity_unit,quality,energy`, istanti ISO 8601 in UTC; in JSON una lista di oggetti con gli stessi nomi. Obbligatori inizio, fine e titolo; il resto ha un valore predefinito. Il CSV si legge con virgola o punto e virgola, nell'ordine di colonne che ha.
- Prima di scrivere: anteprima con voci da creare, doppioni (stessi inizio, fine e titolo, nel registro o nel file) e righe scartate con il motivo. L'import si può annullare subito dopo.
- Le voci importate sono voci manuali con id nuovo. Attribuzioni e legami con attività non si esportano né si importano: gli id non hanno senso altrove.

## Alternative scartate

Quote calcolate in Kotlin in ogni schermata (cinque implementazioni da tenere uguali); una riga di registro per elemento (i totali conterebbero due volte).

## Conseguenze

- Il tempo di attività, progetti e obiettivi cambia solo per le voci a cui si aggiunge un'attribuzione.
- La correzione delle voci conserva nello storico solo orari, durata ed esito, come oggi.
