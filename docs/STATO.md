# Stato del progetto

Aggiornato: 2026-12-10 18:49 (Europe/Rome), Claude: pubblicata la 0.12.0-alpha.1; PR aperta con Inbox, Timer, Checklist e menu riordinabile, che chiudono il redesign.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #325 (Luoghi con Google Maps).
- **Database:** versione 62 (`61.sqm`, etichette di Google Calendar).
- **Ultima pre-release:** `0.11.0-alpha.2` (`v0.11.0-alpha.2`, 2026-12-10). Vedi [release.md](release.md).
- **Fase:** release 0.12.0-alpha.1 in preparazione, poi prove manuali di Matteo e il resto del redesign.

## In corso

- **Redesign leggibilità** (Claude): mancano il resto delle schermate e per ultimo il menu riordinabile, vedi [PIANO.md](PIANO.md).

- **Blocchi 1-7 (editor in pagine, Luoghi, Planner, Oggi, Calendari e conferme, Sync e Tasks, esecuzione):** uniti in `main` (#293-#303).

- **Chi e dove:** Claude, correzioni Windows C1-C6 in [PIANO.md](PIANO.md) (grafica fedele ai mockup, Impostazioni nuove, Planner) sul branch `claude/project-thread-sb3ihv`; C1-C3 in PR. Blocco 9 chiuso (#278, #279). G1 in PR. Posticipato: audio ambientale con campioni CC0.
- **Passaggio di consegne:** le bozze non committate di Cline sono nei branch locali `wip/cline-p2-20261205` (P2.1-P2.3) e `wip/cline-p3-20261205` (P3.2), non pubblicati. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Merge della PR di release 0.12.0-alpha.1; poi il workflow `Release` da `main`. Prima di aggiornare, un backup (database 62).
- Prove di [QA-manuale.md](QA-manuale.md) §55-§65.
- Scorciatoie dall'icona: se dopo la correzione non vanno, dire cosa succede toccandole.
- Provare la 0.9.0-alpha.2 ([QA-manuale.md](QA-manuale.md)), dopo un backup; per il segnale immediato servono le regole di `firebase/database.rules.json` pubblicate (§9 e §35).
- Pubblicare `firebase/database.rules.json` nel Realtime Database (ADR 0042).
- Creare la chiave openrouteservice (manuale, Tempo di tragitto).
- Prove della revoca ([QA-manuale.md](QA-manuale.md) §10): le regole `firebase/firestore.rules` sono pubblicate (detto da Matteo il 2026-12-07).
- Posticipata su sua indicazione (2026-12-06): B3 parte 2 (IA nel Planner). Le prove manuali ([QA-manuale.md](QA-manuale.md)) iniziano ora.
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3).
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
