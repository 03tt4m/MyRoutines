# ADR 0022: Attività e routine avanzate

Stato: accettato (2026-12-07, unito su `main` da Matteo); proposto (2026-12-06, Claude). Matteo ha delegato le scelte di dettaglio; diventa accettato con il suo ok al merge della PR.

Completa ciò che l'[ADR 0019](0019-campi-attivita.md) e l'[ADR 0010](0010-routine-engine.md) avevano rimandato (spec §3 Dates/scheduling e Duration/time, §4 Mandatory steps e Reference/copy).

## 1. Data "non prima del"

`task.earliest_date`: il primo giorno in cui l'attività si può fare. La data di inizio dice da quando la si vuole in vista; questa è un vincolo.

- Il Planner non propone l'attività prima del più avanzato fra inizio e "non prima del".
- Se è impostata una scadenza deve essere uguale o successiva.
- Pianificare a mano un giorno precedente resta possibile: l'editor avvisa.

## 2. Tempo registrato e rimanente

- Il tempo effettivo non è un campo: è la somma delle sessioni del registro attività collegate all'attività. La correzione manuale si fa sulle voci del registro, come già oggi.
- `task.remaining_minutes` è la stima rimanente scritta a mano, facoltativa; `task.remaining_baseline_minutes` è il tempo registrato in quel momento. Il rimanente mostrato è il valore scritto meno il tempo registrato dopo.
- Senza valore scritto, il rimanente è stima meno tempo registrato.
- Se l'attività è aperta e il rimanente arriva a zero, il Planner prevede comunque 15 minuti: l'attività non è finita finché non la si completa.
- Il Planner usa il rimanente come durata quando c'è del tempo registrato o un valore scritto; altrimenti la stima, come oggi.
- Le nuove occorrenze, le copie e i modelli non ereditano il rimanente.

## 3. Passi condizionali

- `Requirement.CONDITIONAL` e `routine_step.condition` (albero di regole dell'[ADR 0012](0012-unified-rule-engine.md), stessi tipi dei trigger: profilo del giorno, energia, ora, luogo, evento in calendario, routine completata).
- La condizione si valuta quando il passo entra nell'esecuzione (avvio, cambio variante, aggiornamento dal modello). Il risultato non cambia da solo durante l'esecuzione.
- Se vale, il passo è obbligatorio. Se non vale, entra come saltato: non blocca il completamento e si può fare comunque, e allora torna richiesto.
- Un passo condizionale deve avere almeno una condizione; una routine non può dipendere dal proprio completamento.
- Profilo ed energia del giorno arrivano da `RuleContextProvider` (`shared/core`), che il calendario già implementa.

## 4. Copie collegate

Alternative per la propagazione: (a) unione a tre vie con una fotografia del modello salvata in ogni copia; (b) il modello vince sui passi che vengono da lui, la copia tiene i propri. La (a) conserva le modifiche locali ai passi ereditati ma raddoppia i dati sincronizzati e chiede una schermata di conflitti: sproporzionata. Si sceglie la (b), con la richiesta di conferma come impostazione predefinita.

- `routine.source_id`, `routine.source_version`, `routine.link_mode` (`ASK` o `AUTO`); `routine_step.source_step_id`.
- Si propagano solo i passi (testo, tipo, obbligo, condizione, minuti, varianti, ordine). Nome, programmazione, orario, trigger, criterio di completamento e serie restano della copia: sono il motivo per cui esiste.
- Passi aggiunti nella copia: restano, dopo il passo che li precedeva. Passi tolti nella copia: non ritornano. Passi tolti dal modello: escono dalla copia. Passi ereditati e modificati nella copia: l'aggiornamento li riporta al modello.
- `ASK`: la copia mostra "Il modello è cambiato" con Aggiorna e Tieni com'è. `AUTO`: si aggiorna nella stessa transazione in cui si salva il modello. Scollega la rende indipendente.
- Eliminare il modello lascia le copie come sono.
- Lo storico non cambia. Un'esecuzione in corso della copia propone l'aggiornamento come per ogni cambio di modello (ADR 0010).
- Le catene sono possibili e acicliche per costruzione: il collegamento si crea solo con una routine nuova.

## Schema e compatibilità

- `37.sqm` (database 38): `task.earliest_date`, `task.remaining_minutes`, `task.remaining_baseline_minutes`.
- `38.sqm` (database 39): `routine.source_id`, `routine.source_version`, `routine.link_mode`, `routine_step.source_step_id`, `routine_step.condition`.
- Payload di sync: attività 9, routine 4. Colonne nuove tutte facoltative o con default; i backup precedenti si ripristinano con i default.
- Dispositivi non aggiornati: conservano le colonne sconosciute da questa versione in poi per chi ha l'ADR 0021; leggono un passo condizionale come obbligatorio (chiudendo lì un'esecuzione con un passo condizionale saltato risulta "Fatta in parte") e non propagano le modifiche alle copie, che si aggiornano dalla proposta sul dispositivo aggiornato.
