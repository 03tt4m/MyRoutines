# Regole di progetto

Queste regole valgono per Codex e Claude. `AGENTS.md` descrive il protocollo del clone condiviso; qui sono raccolte le decisioni e le pratiche di sviluppo. Per orientarsi tra i documenti, vedi [docs/README.md](docs/README.md).

## Riferimenti e decisioni

- La baseline di prodotto è `docs/requirements/spec_v0.3.md`. La v0.2 è storica. Prima di intervenire, controlla `docs/requirements/implementation-map-v0.3.md`, `docs/STATO.md`, il codice e gli ADR pertinenti.
- La specifica esprime requisiti e direzioni, non certifica che una funzione sia implementata o validata. Distingui ciò che è su `main`, ciò che è proposto, ciò che è verificato con prove, ciò che resta da provare e ciò che è differito.
- Non cambiare per conformità letterale una decisione implementata o un comportamento presente. Valuta compatibilità e dati, documenta lo scostamento e proponi un ADR quando cambia una decisione tecnica o di prodotto.
- Una modifica visibile all'utente richiede l'aggiornamento di `docs/manuale.md` nella stessa PR. Il manuale descrive solo ciò che è integrato su `main`.

## Vincoli di prodotto e codice

- Nessun costo: usare solo servizi gratuiti. Firebase resta sul piano Spark; niente billing e niente Cloud Functions. Dimensionare l'uso sulle quote gratuite.
- L'app è local-first: ogni scrittura persiste subito in SQLite; le modifiche da sincronizzare entrano in `sync_outbox` nella stessa transazione.
- Seguire SOLID e Clean Code con soluzioni semplici; non introdurre astrazioni o moduli senza necessità.
- UI: seguire `docs/design/linee-guida-stile.md`, usare icone Material Rounded, evitare emoji e scrivere in italiano parlato.
- Target del repository: Android 15+ (minSdk 35) e Windows 10+. Un target non equivale a una validazione manuale della piattaforma.
- Per nuove tabelle usare ID UUID v7 e timestamp UTC in millisecondi; applicare soft delete dove serve.
- Rispettare i confini dei moduli e le decisioni registrate negli ADR. Ogni modifica a sync, schema, sicurezza, architettura o dipendenze principali richiede una valutazione esplicita di compatibilità.

## Modifiche, verifiche e pubblicazione

- Prima di una modifica sostanziale definire perimetro, criteri di accettazione e dipendenze. Tenere le task piccole e indipendenti.
- Coordinare le migrazioni: una per task, senza accorpare cambi di schema non correlati. Rispettare i confini dei moduli dell'ADR 0002; le scritture condivise passano da `shared/database`.
- Per le task normali aggiungere un frammento in `changelog.d/` secondo le istruzioni della cartella; non modificare `CHANGELOG.md`. Versionamento e release seguono `docs/adr/0003-versioning.md` e `docs/release.md`.
- `docs/STATO.md` è il riepilogo di `main`, non il piano della task. Evitare di duplicare lì checklist QA, assegnazioni o istruzioni per agenti.
- Scegliere i controlli locali in base ai file e al rischio modificati. Su Windows usare Git Bash e il wrapper `./gradlew`; i comandi e i prerequisiti sono in `docs/WORKFLOW_LOCALE.md`. Se un controllo non è stato eseguito, dichiararlo. Una build non prova da sola un comportamento di prodotto o piattaforma.
- Le AI eseguono le classi di test automatiche pertinenti. L'esecuzione dell'app e le prove manuali sui dispositivi e sulle installazioni reali spettano a Matteo, salvo sua richiesta esplicita di svolgerle.
- La CI manuale su GitHub può generare APK debug e distributable Windows di prova quando l'AI valuta che lo stato sia abbastanza utile da provare; non avviarla a ogni modifica. Non aggiungere o riattivare trigger automatici senza una decisione esplicita.
- A fine lavoro l'AI valuta esplicitamente sì o no se sia il momento di preparare una pre-release aggiornata con APK ed EXE, e comunica la motivazione. La pubblicazione resta coordinata con Matteo; a progetto completato la responsabilità principale di questo passaggio è di Matteo.
- Il workflow GitHub `Release` pubblica davvero una release GitHub: usarlo solo dopo la decisione sul rilascio e l'esplicito via libera di Matteo. Per requisiti e passaggi vedere `docs/release.md`.
- Al termine aggiornare `docs/REGISTRO_ATTIVITA.md` con riepilogo, esiti e follow-up. Creare un commit Conventional Commit e fare un solo push della branch, senza push intermedi. `docs/STATO.md` si aggiorna dopo l'integrazione su `main`.
