# Stato del progetto

Aggiornato: 2026-12-05 18:11 (Europe/Rome), Claude: blocco 6 dei file lunghi, restano 24 file oltre 200 righe, branch `refactor/file-lunghi-6`.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #202 (blocchi 1-5 dei file lunghi); la #197 ha corretto la compilazione del modulo obiettivi (rotta dalla #193).
- **Database:** versione 34 (ultima migrazione `33.sqm`, B5).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** pulizia del codice per parti, [piano/pulizia-codice.md](piano/pulizia-codice.md). P1 e P2.1-P2.3 sono su `main`.

## In corso

- **Chi e dove:** Claude. Blocco 6 in PR dal branch `refactor/file-lunghi-6`. Restano sincronizzazione, timer, altri ViewModel, due schermate e `Main.kt`: elenco in fondo a [piano/pulizia-codice.md](piano/pulizia-codice.md). Poi gli altri file lunghi di produzione e di test.
- **Passaggio di consegne:** il lavoro non committato trovato nel clone (bozze P2.1-P2.3) è conservato nel branch locale `wip/cline-p2-20261205`, non compilabile e non pubblicato. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Merge della PR del blocco 6 dei file lunghi.
- Dopo il blocco 1: prova a mano di Attività (elenco, Kanban, Timeline, editor) e dei campi e modelli nelle Impostazioni.
- Dire se vuole detekt (R7): è una dipendenza nuova.
- Prove manuali accumulate in [QA-manuale.md](QA-manuale.md), comprese quelle di B6 in §3.2, di B5 in §4.4, di R3 (§2, §4.1, §4.4-§4.6), di R4 e R6 in §5.2.
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
