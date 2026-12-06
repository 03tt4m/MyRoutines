# Stato del progetto

Aggiornato: 2026-12-06 16:15 (Europe/Rome), Claude: documento delle schermate per Stitch, branch `claude/project-thread-570hvf`.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #223 (funzione 6, obiettivi avanzati).
- **Database:** versione 43 su `main` (`42.sqm`); la revoca dei dispositivi non cambia lo schema.
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** quattro funzioni posticipate del 2026-12-06 fatte ([PIANO.md](PIANO.md)); revoca dei dispositivi in attesa del merge.

## In corso

- **Chi e dove:** Claude, branch `claude/project-thread-570hvf`: revoca vera dei dispositivi (ADR 0026), in attesa del merge. La successiva parte solo con l'ok di Matteo.
- **Passaggio di consegne:** le bozze non committate di Cline sono nei branch locali `wip/cline-p2-20261205` (P2.1-P2.3) e `wip/cline-p3-20261205` (P3.2), non pubblicati. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Merge della PR della revoca dei dispositivi. Dopo il merge: **pubblicare le regole** `firebase/firestore.rules` ([setup-account.md](setup-account.md) §2.4) e fare le prove di [QA-manuale.md](QA-manuale.md) §10. Senza le regole "Revoca accesso" non blocca nessuno.
- Conferma che l'ADR 0025 (funzione 6, già su `main` con la #223) passa da "proposto" ad "accettato".
- Posticipati su sua indicazione (2026-12-06): B3 parte 2 (IA nel Planner) e le prove manuali ([QA-manuale.md](QA-manuale.md)), che farà alla fine.
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3).
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
