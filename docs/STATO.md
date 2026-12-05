# Stato del progetto

Aggiornato: 2026-12-05 19:02 (Europe/Rome), Claude: test mancanti e pulizia rimasta, branch `refactor/pulizia-rimasta`.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #205 (file sotto le 200 righe e correzione dei tre rilievi della revisione).
- **Database:** versione 34 (ultima migrazione `33.sqm`, B5).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** pulizia del codice per parti, [piano/pulizia-codice.md](piano/pulizia-codice.md). P1, P2 e P4 fatte (P2.4-P2.7 e P4.2 nel branch in corso).

## In corso

- **Chi e dove:** Claude, branch `refactor/pulizia-rimasta`: test mancanti, `observe()` delle statistiche, duplicati rimasti e correzione delle voci di checklist non sincronizzate. In attesa del merge. Restano P3, P5.4 e P5.6 di [piano/pulizia-codice.md](piano/pulizia-codice.md).
- **Passaggio di consegne:** il lavoro non committato trovato nel clone (bozze P2.1-P2.3) è conservato nel branch locale `wip/cline-p2-20261205`, non compilabile e non pubblicato. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Merge della PR del branch `refactor/pulizia-rimasta`.
- Dire se serve "Questo e i successivi" per gli eventi Google.
- Dopo il blocco 1: prova a mano di Attività (elenco, Kanban, Timeline, editor) e dei campi e modelli nelle Impostazioni.
- Dire se vuole detekt (R7): è una dipendenza nuova.
- Prove manuali accumulate in [QA-manuale.md](QA-manuale.md), comprese quelle di B6 in §3.2, di B5 in §4.4, di R3 (§2, §4.1, §4.4-§4.6), di R4 e R6 in §5.2.
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
