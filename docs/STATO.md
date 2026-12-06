# Stato del progetto

Aggiornato: 2026-12-06 13:10 (Europe/Rome), Claude: funzione 8, Inbox con appunti e suggerimenti, branch `claude/project-thread-aom4xz`.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #221 (automazioni ed escalation dei promemoria).
- **Database:** versione 41 su `main`; 42 con la PR della funzione 8 (`41.sqm`).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** prima delle quattro funzioni posticipate scelte il 2026-12-06 ([PIANO.md](PIANO.md)), in attesa del merge.

## In corso

- **Chi e dove:** Claude, branch `claude/project-thread-aom4xz`: funzione 8, in attesa del merge. La successiva parte solo con l'ok di Matteo.
- **Passaggio di consegne:** le bozze non committate di Cline sono nei branch locali `wip/cline-p2-20261205` (P2.1-P2.3) e `wip/cline-p3-20261205` (P3.2), non pubblicati. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Merge della PR della funzione 8 (con il merge l'ADR 0024 diventa accettato). Dopo l'aggiornamento al database 42 conviene aggiornare tutti i dispositivi e sincronizzare prima di modificare.
- Posticipati su sua indicazione (2026-12-06): B3 parte 2 (IA nel Planner) e le prove manuali ([QA-manuale.md](QA-manuale.md)), che farà alla fine.
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3).
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
