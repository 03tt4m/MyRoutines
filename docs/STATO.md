# Stato del progetto

Aggiornato: 2026-12-07 12:20 (Europe/Rome), Claude: mini finestra completa e file di testo verso l'Inbox pronti per la revisione.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #228 (widget configurabili, scorciatoie, accessibilità, ADR 0028).
- **Database:** versione 44 su `main` (`43.sqm`).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** quattro funzioni posticipate del 2026-12-06 fatte ([PIANO.md](PIANO.md)); revoca dei dispositivi unita, da provare con le regole pubblicate.

## In corso

- **Chi e dove:** Claude, branch `claude/project-thread-6vkeyz`: punto 11 del piano, in attesa di merge.
- **Passaggio di consegne:** le bozze non committate di Cline sono nei branch locali `wip/cline-p2-20261205` (P2.1-P2.3) e `wip/cline-p3-20261205` (P3.2), non pubblicati. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Scegliere cosa fare con foto, PDF e altri file verso l'Inbox ([ADR 0029](adr/0029-file-allegati-inbox.md)).
- **Pubblicare le regole** (Matteo ha detto il 2026-12-07 che lo sta facendo) `firebase/firestore.rules` ([setup-account.md](setup-account.md) §2.4) e fare le prove di [QA-manuale.md](QA-manuale.md) §10. Senza le regole "Revoca accesso" non blocca nessuno.
- Posticipati su sua indicazione (2026-12-06): B3 parte 2 (IA nel Planner) e le prove manuali ([QA-manuale.md](QA-manuale.md)), che farà alla fine.
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3).
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
