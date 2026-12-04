# Stato del progetto

Aggiornato: 2026-12-05 00:10 (Europe/Rome), Claude: B5 nella #189.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #188 (R6 concluso).
- **Database:** versione 34 con la PR di B5 (ultima migrazione `33.sqm`); su `main` senza B5 è 33.
- **Ultima pre-release:** `0.2.0-alpha.2` (`v0.2.0-alpha.2`, 2026-12-01; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** re-ingegnerizzazione incrementale approvata da Matteo, passi R0-R7 in [PIANO.md](PIANO.md). Le funzioni B4 (progetti in modulo) e B6 (Inbox verso altri tipi) sono su `main`; il seguito di B4 è il passo R2.

## In corso

- **Chi e dove:** Claude, B5, branch `claude/b5-campi-attivita`, #189 in attesa del merge di Matteo.
- **Prossimo punto:** dopo il merge, il primo punto non spuntato di PIANO.md (R5 solo se serve, poi B2 che richiede l'ADR 0016).
- **Passaggio di consegne:** la vecchia bozza non tracciata del test del timer è stata sostituita dal test vero; è conservata nel clone di Matteo accanto a esso come `TimerViewModelTest.kt.bozza`, non compilata e fuori dal repository. Si può cancellare quando Matteo vuole.

## In attesa di Matteo

- Dire se vuole detekt (R7): è una dipendenza nuova.
- Unire la #189 (B5).
- Prove manuali accumulate in [QA-manuale.md](QA-manuale.md), comprese quelle di B6 in §3.2 e di B5 in §4.4.
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
