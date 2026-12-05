# Stato del progetto

Aggiornato: 2026-12-06 00:20 (Europe/Rome), Claude: pulizia del codice conclusa, branch `claude/project-thread-xh9zwk`.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #214 (R8, funzioni lunghe e complesse).
- **Database:** versione 36 (ultima migrazione `35.sqm`).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** pulizia del codice conclusa con l'ultimo blocco di R8, in attesa del merge. Poi le prove a mano.

## In corso

- **Chi e dove:** Claude, branch `claude/project-thread-xh9zwk`: ultimo blocco di R8, in attesa del merge.
- **Passaggio di consegne:** le bozze non committate di Cline sono nei branch locali `wip/cline-p2-20261205` (P2.1-P2.3) e `wip/cline-p3-20261205` (P3.2), non pubblicati. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Merge della PR dell'ultimo blocco di R8; poi, a pulizia conclusa, le prove a mano ([QA-manuale.md](QA-manuale.md) §5.1, §15 e §16).
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3).
- Dire se serve "Questo e i successivi" per gli eventi Google.
- Dopo il blocco 1: prova a mano di Attività (elenco, Kanban, Timeline, editor) e dei campi e modelli nelle Impostazioni.
- Prove manuali accumulate in [QA-manuale.md](QA-manuale.md), comprese quelle di B6 in §3.2, di B5 in §4.4, di R3 (§2, §4.1, §4.4-§4.6), di R4 e R6 in §5.2.
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
