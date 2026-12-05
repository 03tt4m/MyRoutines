# Stato del progetto

Aggiornato: 2026-12-05 17:29 (Europe/Rome), Claude: divise le schermate delle attività (blocco 1 dei file lunghi), branch `refactor/file-lunghi-1`.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #196. Dalla #193 il modulo obiettivi non compila (import mancante); la correzione è nella PR del branch `fix/main-compilazione-e-test-p2`.
- **Database:** versione 34 (ultima migrazione `33.sqm`, B5).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** pulizia del codice per parti, [piano/pulizia-codice.md](piano/pulizia-codice.md). P1 è su `main`, P2.1-P2.3 nella PR in corso.

## In corso

- **Chi e dove:** Claude. PR di `fix/main-compilazione-e-test-p2` in attesa di merge; il branch `refactor/file-lunghi-1` parte da lì e si pubblica dopo. Poi gli altri file lunghi di produzione e di test.
- **Passaggio di consegne:** il lavoro non committato trovato nel clone (bozze P2.1-P2.3) è conservato nel branch locale `wip/cline-p2-20261205`, non compilabile e non pubblicato. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Merge della #197 (correzione di `main`).
- Dopo il blocco 1: prova a mano di Attività (elenco, Kanban, Timeline, editor) e dei campi e modelli nelle Impostazioni.
- Dire se vuole detekt (R7): è una dipendenza nuova.
- Prove manuali accumulate in [QA-manuale.md](QA-manuale.md), comprese quelle di B6 in §3.2, di B5 in §4.4, di R3 (§2, §4.1, §4.4-§4.6), di R4 e R6 in §5.2.
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
