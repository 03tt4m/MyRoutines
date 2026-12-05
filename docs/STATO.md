# Stato del progetto

Aggiornato: 2026-12-06 00:40 (Europe/Rome), Claude: M2, proposta sulla sync tra versioni diverse, branch `claude/project-thread-9cyjir`.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #216 ("Questo e i successivi" per le serie Google).
- **Database:** versione 36 (ultima migrazione `35.sqm`).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** i quattro lavori chiesti il 2026-12-05 (M1-M4 in [PIANO.md](PIANO.md)); M2 in attesa di una decisione.

## In corso

- **Chi e dove:** Claude, branch `claude/project-thread-9cyjir`: M2, solo documenti finché l'[ADR 0021](adr/0021-sync-versioni-diverse.md) non è approvato.
- **Passaggio di consegne:** le bozze non committate di Cline sono nei branch locali `wip/cline-p2-20261205` (P2.1-P2.3) e `wip/cline-p3-20261205` (P3.2), non pubblicati. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Decidere sull'[ADR 0021](adr/0021-sync-versioni-diverse.md) (consigliata la strada B).
- Posticipati su sua indicazione (2026-12-06): B3 parte 2 (IA nel Planner) e le prove manuali ([QA-manuale.md](QA-manuale.md)), che farà alla fine.
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3).
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
