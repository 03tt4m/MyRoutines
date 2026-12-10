# Stato del progetto

Aggiornato: 2026-12-10 11:00 (Europe/Rome), Claude: «Da sistemare» e liste dei progetti per Google Tasks (PR aperta).

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #303 (più la PR della release 0.11.0-alpha.1 appena aperta).
- **Database:** versione 61 con la PR in corso (`60.sqm`, colonna `task.needs_review`).
- **Ultima pre-release:** `0.10.0-alpha.2` (`v0.10.0-alpha.2`, 2026-12-09). Candidata: `0.11.0-alpha.1` (versione e CHANGELOG pronti nella PR di release; il tag nasce dal workflow `Release`). Vedi [release.md](release.md).
- **Fase:** release 0.11.0-alpha.1; poi prove manuali di Matteo.

## In corso

- **Richiesta di Matteo del 2026-12-10 mattina** (Claude, branch `claude/project-thread-957pty`): Google Tasks automatico unito (#305); «Da sistemare» e liste dei progetti in PR (§89). Poi: etichette personalizzate di Calendar (confermate da Matteo; prima una prova sul suo account) e calendario principale come predefinito.

- **Blocchi 1-7 (editor in pagine, Luoghi, Planner, Oggi, Calendari e conferme, Sync e Tasks, esecuzione):** uniti in `main` (#293-#303).

- **Chi e dove:** Claude, correzioni Windows C1-C6 in [PIANO.md](PIANO.md) (grafica fedele ai mockup, Impostazioni nuove, Planner) sul branch `claude/project-thread-sb3ihv`; C1-C3 in PR. Blocco 9 chiuso (#278, #279). G1 in PR. Posticipato: audio ambientale con campioni CC0.
- **Passaggio di consegne:** le bozze non committate di Cline sono nei branch locali `wip/cline-p2-20261205` (P2.1-P2.3) e `wip/cline-p3-20261205` (P3.2), non pubblicati. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Merge della PR di release 0.11.0-alpha.1; poi Claude lancia il workflow `Release` da `main` (§87 di QA-manuale per la prova di aggiornamento).
- Prove di [QA-manuale.md](QA-manuale.md) §55-§65.
- Scorciatoie dall'icona: se dopo la correzione non vanno, dire cosa succede toccandole.
- Provare la 0.9.0-alpha.2 ([QA-manuale.md](QA-manuale.md)), dopo un backup; per il segnale immediato servono le regole di `firebase/database.rules.json` pubblicate (§9 e §35).
- Pubblicare `firebase/database.rules.json` nel Realtime Database (ADR 0042).
- Creare la chiave openrouteservice (manuale, Tempo di tragitto).
- Prove della revoca ([QA-manuale.md](QA-manuale.md) §10): le regole `firebase/firestore.rules` sono pubblicate (detto da Matteo il 2026-12-07).
- Posticipata su sua indicazione (2026-12-06): B3 parte 2 (IA nel Planner). Le prove manuali ([QA-manuale.md](QA-manuale.md)) iniziano ora.
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3).
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
