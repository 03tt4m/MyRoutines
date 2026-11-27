# Istruzioni per agenti

Leggi prima `docs/requirements/spec_v0.3.md` (baseline di prodotto), `docs/requirements/implementation-map-v0.3.md` (stato, scostamenti e validazioni), `README.md` e gli ADR pertinenti in `docs/adr/`. La v0.2 è storica e non è più la baseline.

Regole fisse del progetto:
- NESSUN COSTO: solo servizi gratuiti. Firebase solo piano Spark, mai billing, mai Cloud Functions. Dimensiona letture e scritture sulle quote gratuite.
- Funzionalità complete, design curato, app fluida.
- SOLID e Clean Code. Soluzioni semplici, niente moduli o astrazioni senza motivo.
- Versioning secondo `docs/adr/0003-versioning.md`, commit Conventional Commits, voce di changelog come frammento in `changelog.d/` (mai `CHANGELOG.md` nelle PR, vedi `docs/release.md`).
- UI secondo `docs/design/linee-guida-stile.md`: icone Material Rounded, niente emoji, testi in italiano parlato.
- Android 15+ (minSdk 35), Windows 10+.
- Manuale d'uso `docs/manuale.md`: se lo step cambia qualcosa di visibile all'utente (sezioni, menu, impostazioni, scorciatoie, funzioni), aggiornalo nella stessa PR.
- Local-first: ogni scrittura va in SQLite subito. Le modifiche da sincronizzare entrano in `sync_outbox` nella stessa transazione.
- Ogni nuova tabella: UUID v7 come ID, timestamp in millisecondi UTC, soft delete dove serve.

GitHub Actions non si usa per questo progetto: non avviare workflow manuali, non aggiungere trigger automatici e non usare Actions per verifiche, pacchetti o release. Tutto viene verificato e prodotto sul PC Windows. Le istruzioni operative sono nel file locale non versionato `docs/WORKFLOW_LOCALE.md`.

Prima del push, eseguire sul PC Windows i controlli pertinenti: test mirati, `./gradlew spotlessCheck`, `./gradlew -p build-logic test`, `./gradlew desktopTest`, `./gradlew :apps:desktop:createDistributable`, `./gradlew :apps:desktop:packageMsi` e `./gradlew :apps:android:assembleDebug`. Prima di una release eseguire anche il packaging release firmato. Nessun workflow Actions.

Le verifiche si eseguono nel clone Windows usando Git Bash e il Gradle wrapper. Non usare `scripts/cloud-setup.sh`: è destinato agli ambienti Linux cloud, non al PC Windows.

Non installare Gradle separatamente. Gradle 9.7.0 via wrapper usa JDK 25 per il daemon, come definito in `gradle/gradle-daemon-jvm.properties`; mantenere installata la JDK 21 richiesta come toolchain di compilazione e runtime desktop. Non installare un'altra JDK se la 25 è già presente. Configurare Android SDK Platform 37 e `ANDROID_HOME`/`ANDROID_SDK_ROOT` tramite Android Studio. Elenco installazioni e passaggi: file locale `docs/WORKFLOW_LOCALE.md`.
`./gradlew spotlessApply desktopTest :apps:android:assembleDebug :apps:desktop:createDistributable --max-workers=2`.
Se Maven risponde 429, ripeti il comando: la cache si riempie a ogni tentativo.

## Allineamento alla baseline v0.3 e collaborazione

- La specifica v0.3 descrive requisiti e direzioni di prodotto; non certifica che una tecnologia o una funzione sia stata validata. Controlla lo stato reale in `docs/requirements/implementation-map-v0.3.md`, `docs/STATO.md`, codice e ADR prima di intervenire.
- Se un comportamento già implementato differisce dalla v0.3, non rimuoverlo o riscriverlo automaticamente. Verifica l'ADR e lo stato, registra lo scostamento e la motivazione, poi proponi un nuovo ADR solo se serve cambiare la decisione.
- Distingui sempre: presente su `main`; proposto in PR aperta; validato con prove; da provare manualmente; differito; scelta tecnica ancora da validare. Una build riuscita non basta a dichiarare una validazione di prodotto o di piattaforma.
- Prima di modifiche sostanziali scrivi perimetro, criteri di accettazione e dipendenze. Procedi per task piccoli e indipendenti; il registro condiviso `docs/REGISTRO_ATTIVITA.md` contiene attività concluse e da fare, con autore. La mappa di implementazione descrive il prodotto e le sue verifiche, non assegna agenti o branch.
- Codex e Claude usano lo stesso clone in alternanza: un solo responsabile modifica alla volta; l'altro revisiona in sola lettura. Mantieni aggiornato il promemoria locale ignorato `.lavoro-corrente.md` e dichiara esplicitamente il passaggio di consegne. Per i dettagli seguire il file locale `docs/WORKFLOW_LOCALE.md`.
- Per ogni task pubblicata: riepilogo, controlli locali con esito, verifiche manuali mancanti, scostamenti/decisioni, limiti e follow-up. Aggiornare il frammento `changelog.d/`; aggiornare manuale e ADR quando pertinenti. `docs/STATO.md` resta riferito a `main` e lo aggiorna il coordinatore dopo l'integrazione.
- Non modificare una strategia di sync, schema dati, sicurezza, architettura o dipendenze principali per conformarla alla lettera senza prima valutare la compatibilità e chiedere approvazione quando la decisione cambia il prodotto o può impattare i dati.


## Flusso di lavoro e pubblicazione

Usare il clone locale Windows condiviso seguendo l'alternanza descritta nel file locale `docs/WORKFLOW_LOCALE.md`. Non salvare modifiche mentre l'altro agente è responsabile. Aggiornare il promemoria locale `.lavoro-corrente.md` durante il lavoro e il registro condiviso `docs/REGISTRO_ATTIVITA.md` alla conclusione. Fare revisione e verifiche locali pertinenti, commit Conventional Commit e un solo push della branch; niente push intermedi. Non usare GitHub Actions. Le release si compilano e pubblicano manualmente dai pacchetti verificati localmente.
