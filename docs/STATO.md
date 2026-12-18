# Stato del progetto

Aggiornato: 2026-12-18 11:50 (Europe/Rome), Claude: scorciatoie Windows, luoghi, approva sovrapposizione, scadenze (PR in attesa di ok); `main` con #374.

Questo file dice solo a che punto è il progetto, chi sta lavorando e cosa aspetta Matteo (REGOLE.md §7). Il resto sta in un posto solo:

| Cosa cerchi | Dove |
|---|---|
| Cosa resta da fare, in ordine | [PIANO.md](PIANO.md) |
| Cosa è stato fatto, da chi e quando, funzione per funzione | [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) |
| Quanto della specifica è coperto e le lacune | [mappa di implementazione](requirements/implementation-map-v0.3.md) |
| Prove manuali ancora da fare | [QA-manuale.md](QA-manuale.md) |

## Situazione

- **`main`:** PR fino alla #372 (`ba20cfd3`, 2026-12-18).
- **Database:** versione 65 (ultima migrazione `64.sqm`).
- **Ultima pre-release:** `0.13.3-alpha.5` (`v0.13.3-alpha.5`, 2026-12-15), con APK, MSI e portable ZIP. Vedi [release](https://github.com/03tt4m/MyRoutines/releases/tag/v0.13.3-alpha.5). Dopo di lei sono in `main` #367-#370 (frammenti in `changelog.d/`, non ancora in `CHANGELOG.md`).
- **Fase:** pre-release alpha; beta da valutare dopo QA §132 con backup e due dispositivi.

## In corso

- **Claude:** PR con la correzione dei due rilievi detekt (`SyncRows`, `SyncCoordinator.runOnce`), dal branch `claude/project-thread-r0a78q`; il merge aspetta l'ok di Matteo.
- **Claude:** PR con scorciatoie Windows, luoghi (nome di Maps, unione, elenco per zona), «Approva sovrapposizione» e scadenze fuori da «tutto il giorno», dal branch `claude/project-thread-p8msu9`; il merge aspetta l'ok di Matteo. Resta aperta la scelta sul doppione evento/scadenza Tasks (PIANO.md).
- **Passaggio di consegne:** le bozze non committate di Cline sono nei branch locali `wip/cline-p2-20261205` (P2.1-P2.3) e `wip/cline-p3-20261205` (P3.2), non pubblicati. La bozza `TimerViewModelTest.kt.bozza` resta nel clone, fuori dal repository.

## In attesa di Matteo

- **Prove manuali ([QA-manuale.md](QA-manuale.md)).** Quasi tutte le caselle dal §36 al §141 non hanno ancora un esito; le più recenti sono §137-§141 (doppioni, completate, Calendario e Inbox, sync dopo la revisione, scorciatoie Windows e luoghi). Prima delle prove un backup. Prove che richiedono un account Google reale e più dispositivi aggiornati a database 65: §130-§132 (programmazione tra Calendar e Tasks, dispositivi di copia, coda cloud e failover; verificare anche ordine cloud-Google, esclusione e doppioni Tasks prima della beta) e §133 (se la fine non segue l'inizio, dire in quale schermata).
- **Account e servizi (a suo carico):** pubblicare `firebase/database.rules.json` nel Realtime Database (ADR 0042; serve anche per il segnale immediato, QA §9 e §35); abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3); creare la chiave openrouteservice (manuale, Tempo di tragitto).
- **Scorciatoie dall'icona:** se non vanno, dire cosa succede toccandole.
- Il resto delle cose a suo carico è in fondo a [PIANO.md](PIANO.md).
