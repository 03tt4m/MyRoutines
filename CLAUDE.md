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

GitHub Actions è disattivato (minuti gratuiti esauriti): nessun workflow parte su push o PR, tutti sono solo `workflow_dispatch`. Non c'è CI. La verifica è locale, prima del merge, e l'esito va scritto nella descrizione della PR (comandi eseguiti, passati/falliti, cosa non eseguibile). Si unisce senza CI se la verifica locale è verde.

Prima di consegnare (equivale al vecchio job CI): `./gradlew spotlessCheck` (o `spotlessApply`), `./gradlew -p build-logic test`, `./gradlew desktopTest`, `./gradlew :apps:desktop:createDistributable`, `./gradlew :apps:android:assembleDebug`. Non eseguibili su Linux: `:apps:desktop:packageMsi` (serve Windows + WiX; resta nel workflow Release manuale) e le prove su Windows/dispositivi, che restano test manuali di Matteo.

Verifica in locale (ambiente cloud): se `ANDROID_HOME` è vuoto, esegui `scripts/cloud-setup.sh` (installa l'SDK Android e un mirror Maven contro i 429 di Maven Central; idempotente, `--warm` scarica anche le dipendenze). Poi:
`./gradlew spotlessApply desktopTest :apps:android:assembleDebug :apps:desktop:createDistributable --max-workers=2`.
Se Maven risponde 429, ripeti il comando: la cache si riempie a ogni tentativo.


## Allineamento alla baseline v0.3 e collaborazione

- La specifica v0.3 descrive requisiti e direzioni di prodotto; non certifica che una tecnologia o una funzione sia stata validata. Controlla lo stato reale in `docs/requirements/implementation-map-v0.3.md`, `docs/STATO.md`, codice e ADR prima di intervenire.
- Se un comportamento già implementato differisce dalla v0.3, non rimuoverlo o riscriverlo automaticamente. Verifica l'ADR e lo stato, registra lo scostamento e la motivazione, poi proponi un nuovo ADR solo se serve cambiare la decisione.
- Distingui sempre: presente su `main`; proposto in PR aperta; validato con prove; da provare manualmente; differito; scelta tecnica ancora da validare. Una build riuscita non basta a dichiarare una validazione di prodotto o di piattaforma.
- Prima di modifiche sostanziali scrivi perimetro, criteri di accettazione e dipendenze. Procedi per task piccoli e indipendenti; segnala in `docs/requirements/implementation-map-v0.3.md` il task, l'agente, la branch/PR, i file toccati, verifiche e prossimi passi.
- Quando lavori in parallelo con un altro agente, non sovrascrivere il suo branch o modifiche. Controlla le PR aperte e `docs/STATO.md`; comunica nel riepilogo/descrizione della tua PR cosa hai cambiato e dove hai aggiornato il registro. L'altro agente farà lo stesso nel proprio riepilogo o PR: nessuno deve dichiarare il lavoro dell'altro completato.
- Per ogni PR: includi riepilogo, controlli eseguiti con esito, verifiche manuali mancanti, scostamenti/decisioni, limiti e follow-up. Aggiorna il frammento `changelog.d/`; aggiorna manuale e ADR quando pertinenti. `docs/STATO.md` resta riferito a `main` e lo aggiorna il coordinatore al merge, salvo una richiesta esplicita diversa.
- Non modificare una strategia di sync, schema dati, sicurezza, architettura o dipendenze principali per conformarla alla lettera senza prima valutare la compatibilità e chiedere approvazione quando la decisione cambia il prodotto o può impattare i dati.
