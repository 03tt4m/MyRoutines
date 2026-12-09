# Stato del progetto

Aggiornato: 2026-12-09 08:08 (Europe/Rome), Claude: blocco 9, parte 2 (un solo dispositivo suona, sincronizzazione più rapida) in PR, in attesa di merge.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #278.
- **Database:** versione 58 (`57.sqm`) dal blocco 9.
- **Ultima pre-release:** `0.9.0-alpha.2` (`v0.9.0-alpha.2`, 2026-12-07; APK, MSI, zip portatile e checksum). Vedi [release.md](release.md).
- **Fase:** prove manuali di Matteo sulla 0.9.0-alpha.2.

## In corso

- **Chi e dove:** Claude, blocco 9 (notifiche e timer) sul branch `claude/project-thread-sb3ihv`. Parte 1 unita (#278). Parte 2 in PR: un solo dispositivo suona e sincronizzazione più rapida. Posticipato: audio ambientale con campioni CC0. La grafica si rifà alla fine, dai mockup Stitch.
- **Passaggio di consegne:** le bozze non committate di Cline sono nei branch locali `wip/cline-p2-20261205` (P2.1-P2.3) e `wip/cline-p3-20261205` (P3.2), non pubblicati. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- Merge del blocco 9 e prove di [QA-manuale.md](QA-manuale.md) §55-§64.
- Scorciatoie dall'icona: se dopo la correzione non vanno, dire cosa succede toccandole.
- Provare la 0.9.0-alpha.2 ([QA-manuale.md](QA-manuale.md)), dopo un backup; per il segnale immediato servono le regole di `firebase/database.rules.json` pubblicate (§9 e §35).
- Pubblicare `firebase/database.rules.json` nel Realtime Database (ADR 0042).
- Creare la chiave openrouteservice (manuale, Tempo di tragitto).
- Prove della revoca ([QA-manuale.md](QA-manuale.md) §10): le regole `firebase/firestore.rules` sono pubblicate (detto da Matteo il 2026-12-07).
- Posticipata su sua indicazione (2026-12-06): B3 parte 2 (IA nel Planner). Le prove manuali ([QA-manuale.md](QA-manuale.md)) iniziano ora.
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3).
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
