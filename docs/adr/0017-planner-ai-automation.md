# ADR 0017: Automazione del Planner con IA via OpenRouter

Stato: accettato come quadro di regole (2026-12-03). La parte 1 (senza IA) è su `main` e completa: vedi "Stato implementazione". La parte 2 (con IA) non parte prima della verifica del punto 7.

## Contesto

La spec v0.3 (§7 Planner, E2 suggerimenti) e S9 (decisioni di Matteo del 2026-12-01 nella mappa di implementazione) prevedono più automazione nel Planner, anche con un modello di IA via OpenRouter (limite 1000 richieste al giorno per la chiave, al massimo 200 per l'app). Oggi il Planner propone già blocchi e spiegazioni, ma tutto è assistito con conferma esplicita dell'utente; non c'è apprendimento dalle durate reali né modalità di ripianificazione automatica.

Matteo ha chiesto di valutare l'IA via OpenRouter per:
- proporre il piano della giornata o della settimana;
- classificare le voci dell'Inbox.

Prima di scrivere codice serve un ADR che fissi modelli, costi, privacy, chiave, limiti e comportamento senza IA, coerente con il vincolo di progetto "nessun costo" (`docs/REGOLE.md` §3: Firebase resta sul piano Spark, niente billing, niente Cloud Functions).

## Decisione

### 1. Modelli: solo gratuiti su OpenRouter

L'app può chiamare OpenRouter solo con modelli dichiarati gratuiti (nessun prezzo per input/output). La lista dei modelli ammessi è codificata nell'app e non è configurabile dall'utente. Prima di ogni rilascio che usi un modello, si verifica sulla pagina prezzi di OpenRouter che il modello sia ancora gratuito e che non richieda carta di credito.

### 2. Limite di richieste: 200 al giorno per l'app

L'app conta le richieste IA effettuate sul dispositivo (contatore device-local, resetta a mezzanotte locale). Il limite è 200 richieste al giorno per l'app, ben sotto le 1000 della chiave OpenRouter. Raggiunto il limite, le funzioni IA sono disabilitate fino al giorno successivo e l'app continua a funzionare senza IA.

### 3. Chiave API: inserita da Matteo, mai nel repository

La chiave OpenRouter è inserita manualmente da Matteo su ciascun dispositivo, mai committata nel repository e mai sincronizzata. Viene custodita nello keystore della piattaforma:
- **Windows**: DPAPI (`drive.bin` / `ai.bin`, stesso meccanismo dei token Google dell'ADR 0015);
- **Android**: Android Keystore.

L'app legge la chiave dal keystore al momento dell'uso; se assente, le funzioni IA sono disabilitate senza errore visibile. Nessuna chiave è inviata al backend (non esiste backend) né memorizzata in chiaro nel database o nelle preferenze condivise.

### 4. Dati inviati: minimo indispensabile, consenso esplicito, interruttore

L'app invia a OpenRouter solo:
- titoli e durate di attività, eventi e routine (nessuna nota, nessun contenuto testuale libero, nessun dato personale);

e solo dopo che l'utente ha attivato esplicitamente un interruttore "Automazione IA del Planner" in Impostazioni > Planner. L'interruttore è spento di default. Ogni attivazione mostra una schermata di consenso che spiega quali dati vengono inviati, a chi (OpenRouter), e che l'utente può disattivare in qualsiasi momento.

### 5. App funzionante senza IA

Tutte le funzioni del Planner (punteggio, blocchi, ripianificazione, stile, contesto/energia) funzionano completamente senza IA. L'IA è un'opzione aggiuntiva e disattivabile; la sua assenza non degrada le funzioni di base.

### 6. Proposte IA sempre spiegate e da confermare (E2)

Ogni proposta generata dall'IA (piano del giorno, piano della settimana, classificazione di una voce dell'Inbox) è:
- accompagnata da una spiegazione in italiano dell'origine della proposta (dato del Registro, stima, ipotesi IA) e del livello di affidabilità;
- applicata solo dopo conferma esplicita dell'utente (nessuna scrittura automatica su calendario, attività o Inbox).

Questo rispetta E2 della spec (le proposte dell'IA vanno confermate).

### 7. Verifica "nessun costo" di OpenRouter

Prima di attivare qualsiasi funzione IA, si verifica che OpenRouter permetta un account senza carta di credito e che i modelli scelti rimangano gratuiti. Se OpenRouter richiedesse pagamento o carta, l'IA non viene attivata e si resta sulla sola parte senza IA.

### 8. Prima parte: senza IA (immediata)

- **Apprendimento locale delle durate reali (§7):** la stima suggerita per un'attività è la mediana delle durate reali registrate nel Activity Ledger per attività simili, mostrata nell'editor e modificabile dall'utente. Come implementato in `TaskDurationLearner`: prima le voci completate dello stesso task, poi quelle con lo stesso titolo (senza distinzione di maiuscole); servono almeno due voci. La somiglianza per progetto o categoria non è implementata. Calcolo esclusivamente sul dispositivo, nessun dato esce.
- **Modalità "proponi ogni mattina":** se l'interruttore (chiave del dispositivo `planner.propose_every_morning`, spento di default) è acceso, alla prima apertura del Planner di ogni giorno (`planner.last_propose_date`) il Planner propone un piano per il giorno corrente basato sulle attività aperte, scadenze e disponibilità. La proposta appare come da confermare; nulla viene scritto finché l'utente non applica.

### 9. Seconda parte: con IA (dopo approvazione chiave e modelli)

- **Proposta del piano della giornata o della settimana:** l'IA può suggerire un ordine e una collocazione oraria per le attività del giorno/settimana, partendo dai dati già presenti nell'app.
- **Classificazione delle voci dell'Inbox:** l'IA può suggerire progetto, categoria, priorità o tipo per una voce dell'Inbox, sempre come proposta da confermare.

### 10. Motore di regole Trigger → Azioni (S12)

Rimandato a una release successiva, da progettare insieme come deciso da Matteo (`docs/PIANO.md`). Non è parte di questo ADR.

## Conseguenze

- Nessuna migrazione di schema in questo incremento; le preferenze IA sono device-local (chiave dispositivo `planner.ai_enabled`, `planner.ai_requests_today`, `planner.ai_last_reset`).
- Nessuna nuova dipendenza di rete oltre a OpenRouter (HTTP REST, gratuito, quota sotto i limiti free).
- Il codice di produzione per la parte IA è scritto solo dopo approvazione di questo ADR da Matteo.
- QA manuale a Matteo su: interruttore IA, consenso, limite giornaliero, funzionamento senza IA, proposta "ogni mattina", mediana delle durate.

## Stato implementazione

Aggiornato il 2026-12-04.

- Parte 1, apprendimento delle durate: l'editor attività mostra la durata suggerita con il pulsante Usa; `TaskDurationLearner` è coperto da test.
- Parte 1, "proponi ogni mattina": interruttore in Impostazioni > Planner e riquadro nel Planner.
- Completata il 2026-12-03 (#164). Prove manuali in `docs/QA-manuale.md`.
- Parte 2 (IA): nessun codice.
