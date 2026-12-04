# Stato del progetto

Aggiornato: 2026-12-04 23:32 (Europe/Rome), Claude: R6, prima PR.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #186.
- **Database:** versione 33 (ultima migrazione `32.sqm`).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** re-ingegnerizzazione incrementale approvata da Matteo, passi R0-R7 in [PIANO.md](PIANO.md). Le funzioni B4 (progetti in modulo) e B6 (Inbox verso altri tipi) sono su `main`; il seguito di B4 è il passo R2.

## In corso

- **Chi e dove:** Claude, R6, branch `claude/project-thread-d961q6`.
- **Prossimo punto:** R6 seconda PR (presentation, composable e test di guardia sul fuso), poi B5 (ADR 0019 accettato).
- **Passaggio di consegne:** la vecchia bozza non tracciata del test del timer è stata sostituita dal test vero; è conservata nel clone di Matteo accanto a esso come `TimerViewModelTest.kt.bozza`, non compilata e fuori dal repository. Si può cancellare quando Matteo vuole.

## In attesa di Matteo

- Dire se vuole detekt (R7): è una dipendenza nuova.
- Prove manuali accumulate in [QA-manuale.md](QA-manuale.md), comprese quelle di B6 in §3.2.
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
