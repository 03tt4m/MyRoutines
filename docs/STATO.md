# Stato del progetto

Aggiornato: 2026-12-15 23:50 (Europe/Rome), Claude: `main` a `9fb69469` (#365 unita). Candidata `0.13.3-alpha.5` preparata nella PR del branch `claude/project-thread-icun9r` (ora programmata e Si salta in Oggi, giorni scorsi, catena, revisione serale, banner offline, Cosa finisce dove, Planner telefono, notifiche che seguono gli elementi, promemoria automatici). In attesa dell'ok di Matteo al merge, poi workflow Release a suo carico. Prove manuali: QA §134, §135, §136.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #364 (`44549f33`), con sync Google failover e fix per gli eventi che terminano a mezzanotte.
- **Database:** versione 65 (`64.sqm`).
- **Ultima pre-release:** `0.13.3-alpha.3` (`v0.13.3-alpha.3`, 2026-12-12), con APK, MSI e portable ZIP. Vedi [release](https://github.com/03tt4m/MyRoutines/releases/tag/v0.13.3-alpha.3).
- **Fase:** preparazione `0.13.3-alpha.4`; beta da valutare dopo QA §132 con backup e due dispositivi.

## In corso

- **Blocchi 1-7 (editor in pagine, Luoghi, Planner, Oggi, Calendari e conferme, Sync e Tasks, esecuzione):** uniti in `main` (#293-#303).

- **Claude:** PR dal branch `claude/project-thread-icun9r` sulla revisione delle logiche del calendario (storico delle non eseguite, tocco, arresti Android); il merge aspetta l'ok di Matteo.
- **Passaggio di consegne:** le bozze non committate di Cline sono nei branch locali `wip/cline-p2-20261205` (P2.1-P2.3) e `wip/cline-p3-20261205` (P3.2), non pubblicati. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Ok al merge della PR della revisione (storico, tocco, arresti senza rete), poi QA §133. Se ricapita che la fine non segue l'inizio, dire in quale schermata.
- Fare QA §132 sulla `0.13.3-alpha.3` con backup, account Google reale e tutti i dispositivi aggiornati a database 65; verificare ordine cloud-Google, failover, esclusione e doppioni Tasks prima della beta.
- Fare QA §130 e §131 con account Google reale e due dispositivi aggiornati; verificare a schermo i testi nelle celle piccole del Calendario.
- PR senza «Crea in anticipo» e con ripetizioni di solo giorno come evento ricorrente: ok al merge, poi QA §129.
- PR serie con ora e domanda alla creazione: ok al merge, poi QA §128.
- PR liste dei progetti, scadute e Togli dal calendario: ok al merge, poi QA §127.
- PR delle attività programmate come evento (ADR 0056): ok al merge, poi QA §125 e §126.
- PR della correzione del doppione sulla prima volta di una serie: ok al merge, poi QA §125.
- Provare la 0.13.0-alpha.1 (include #345, ADR 0055): QA §122, §123 e §124.
- Dopo la #342: un backup, aggiornare PC e telefono insieme e QA §121.
- Serie in Google Calendar (#341, unita): QA §120.
- Prima di aggiornare alla 0.12.0-alpha.5, un backup (database 62). Provare anche QA §108-§111.
- Luoghi da Google Calendar (#340, unita; database 63): un backup e QA §119. Provare anche QA §118.
- Provare la 0.12.0-alpha.5: QA §112-§117.
- Prove di [QA-manuale.md](QA-manuale.md) §55-§65.
- Scorciatoie dall'icona: se dopo la correzione non vanno, dire cosa succede toccandole.
- Provare la 0.9.0-alpha.2 ([QA-manuale.md](QA-manuale.md)), dopo un backup; per il segnale immediato servono le regole di `firebase/database.rules.json` pubblicate (§9 e §35).
- Pubblicare `firebase/database.rules.json` nel Realtime Database (ADR 0042).
- Creare la chiave openrouteservice (manuale, Tempo di tragitto).
- Prove della revoca ([QA-manuale.md](QA-manuale.md) §10): le regole `firebase/firestore.rules` sono pubblicate (detto da Matteo il 2026-12-07).
- Posticipata su sua indicazione (2026-12-06): B3 parte 2 (IA nel Planner). Le prove manuali ([QA-manuale.md](QA-manuale.md)) iniziano ora.
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3).
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
