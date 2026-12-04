# Stato del progetto

Aggiornato: 2026-12-04 22:16 (Europe/Rome), Claude: riallineamento dei documenti di stato (R0).

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** `fa278b7`, PR fino alla #174.
- **Database:** versione 33 (ultima migrazione `32.sqm`).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** re-ingegnerizzazione incrementale approvata da Matteo, passi R0-R7 in [PIANO.md](PIANO.md). Le funzioni B4 (progetti in modulo) e B6 (Inbox verso altri tipi) sono su `main`; il seguito di B4 è il passo R2.

## In corso

- **Chi e dove:** Claude, branch `claude/project-thread-4hfa2p`, passo R0 (solo documenti).
- **Prossimo punto:** R1, test dei ViewModel e controllo automatico dei confini tra moduli.
- **Passaggio di consegne:** nel clone locale di Matteo c'è la bozza non tracciata `shared/feature/timer/src/desktopTest/.../presentation/TimerViewModelTest.kt`. Finché resta lì fa fallire `spotlessApply`, `spotlessCheck` e `desktopTest`: per i controlli va spostata fuori dal repository e poi rimessa, senza cancellarla. R1 la riprende.

## In attesa di Matteo

- Approvare o correggere l'[ADR 0019](adr/0019-campi-attivita.md) (campi delle attività): blocca B5.
- Dire se vuole detekt (R7): è una dipendenza nuova.
- Prove manuali accumulate in [QA-manuale.md](QA-manuale.md), comprese quelle di B6 in §3.2.
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
