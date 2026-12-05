# Stato del progetto

Aggiornato: 2026-12-05 02:24 (Europe/Rome), Cline: P1.6 del piano di pulizia (rimozione `!!` produzione), branch `refactor/p1-6-double-bang`, controlli verdi, commit/push in preparazione.
Aggiornato: 2026-12-05 02:09 (Europe/Rome), Cline: P1.5 del piano di pulizia (stringhe italiane in `TaskLinks.kt`), branch `refactor/p1-5-strings-tasklinks`, controlli verdi, commit/push in preparazione.
Aggiornato: 2026-12-05 01:44 (Europe/Rome), Cline: P1.4 del piano di pulizia (`SectionCard` in `designsystem.component`), branch `refactor/p1-4-sectioncard`, controlli verdi, commit/push in preparazione.
Aggiornato: 2026-12-05 01:21 (Europe/Rome), Cline: P1.3 del piano di pulizia (`Hint` in `designsystem.component`), branch `refactor/p1-3-hint`, controlli verdi, commit/push in preparazione.
Aggiornato: 2026-12-05 01:02 (Europe/Rome), Cline: P1.2 del piano di pulizia (`Boolean.toLong()` in `shared/database`), branch `refactor/p1-2-boolean-tolong`, controlli verdi, commit/push in preparazione.
Aggiornato: 2026-12-05 00:52 (Europe/Rome), Cline: P1.1 del piano di pulizia (costanti di tempo in `shared/core/time`), branch `refactor/p1-1-costanti-tempo`, controlli verdi, commit/push in preparazione.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #189 (B5 unita).
- **Database:** versione 34 (ultima migrazione `33.sqm`, B5).
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** re-ingegnerizzazione incrementale approvata da Matteo, passi R0-R7 in [PIANO.md](PIANO.md). R0-R4 e R6 sono su `main`, come B4, B5 e B6.

## In corso

- **Chi e dove:** nessuno; audit dei documenti (solo documenti) in una PR a parte.
- **Prossimo punto:** il primo non spuntato di PIANO.md (R5 solo se serve, poi B2 che richiede l'ADR 0016).
- **Passaggio di consegne:** la vecchia bozza non tracciata del test del timer è stata sostituita dal test vero; è conservata nel clone di Matteo accanto a esso come `TimerViewModelTest.kt.bozza`, non compilata e fuori dal repository. Si può cancellare quando Matteo vuole.

## In attesa di Matteo

- Dire se vuole detekt (R7): è una dipendenza nuova.
- Prove manuali accumulate in [QA-manuale.md](QA-manuale.md), comprese quelle di B6 in §3.2, di B5 in §4.4, di R3 (§2, §4.1, §4.4-§4.6), di R4 e R6 in §5.2.
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
