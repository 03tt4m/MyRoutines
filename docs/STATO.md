# Stato del progetto

Aggiornato: 2026-12-05 19:25 (Europe/Rome), Claude: Google Tasks (B2), branch `claude/project-thread-qzpdo0`.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #206 (pulizia rimasta e sync delle checklist eliminate).
- **Database:** versione 34 su `main`; la PR di B2 porta a 35 (`34.sqm`).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** funzioni mancanti (B2, poi B7). Della pulizia restano P3, P5.4 e P5.6 di [piano/pulizia-codice.md](piano/pulizia-codice.md).

## In corso

- **Chi e dove:** Claude, branch `claude/project-thread-qzpdo0`: B2 Google Tasks, in attesa del merge. Poi B7 sullo stesso branch.
- **Passaggio di consegne:** il lavoro non committato trovato nel clone (bozze P2.1-P2.3) è conservato nel branch locale `wip/cline-p2-20261205`, non compilabile e non pubblicato. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Merge della PR di Google Tasks (B2) e rilettura delle tre scelte sui dati in fondo all'[ADR 0016](adr/0016-google-tasks.md).
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3).
- Dire se serve "Questo e i successivi" per gli eventi Google.
- Dopo il blocco 1: prova a mano di Attività (elenco, Kanban, Timeline, editor) e dei campi e modelli nelle Impostazioni.
- Dire se vuole detekt (R7): è una dipendenza nuova.
- Prove manuali accumulate in [QA-manuale.md](QA-manuale.md), comprese quelle di B6 in §3.2, di B5 in §4.4, di R3 (§2, §4.1, §4.4-§4.6), di R4 e R6 in §5.2.
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
