# Istruzioni per agenti

Leggi prima `docs/requirements/spec_v0.2.md` (specifica completa) e `docs/adr/`.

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

Prima di consegnare: `./gradlew spotlessApply desktopTest`, poi build Android e desktop.

Verifica in locale (ambiente cloud): se `ANDROID_HOME` è vuoto, esegui `scripts/cloud-setup.sh` (installa l'SDK Android e un mirror Maven contro i 429 di Maven Central; idempotente, `--warm` scarica anche le dipendenze). Poi:
`./gradlew spotlessApply desktopTest :apps:android:assembleDebug :apps:desktop:createDistributable --max-workers=2`.
Se Maven risponde 429, ripeti il comando: la cache si riempie a ogni tentativo.
