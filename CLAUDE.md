# Istruzioni per agenti

Leggi prima `docs/requirements/spec_v0.2.md` (specifica completa) e `docs/adr/`.

Regole fisse del progetto:
- NESSUN COSTO: solo servizi gratuiti. Firebase solo piano Spark, mai billing, mai Cloud Functions. Dimensiona letture e scritture sulle quote gratuite.
- Funzionalità complete, design curato, app fluida.
- SOLID e Clean Code. Soluzioni semplici, niente moduli o astrazioni senza motivo.
- Versioning secondo `docs/adr/0003-versioning.md`, commit Conventional Commits, CHANGELOG aggiornato.
- UI secondo `docs/design/linee-guida-stile.md`: icone Material Rounded, niente emoji, testi in italiano parlato.
- Android 15+ (minSdk 35), Windows 10+.
- Local-first: ogni scrittura va in SQLite subito. Le modifiche da sincronizzare entrano in `sync_outbox` nella stessa transazione.
- Ogni nuova tabella: UUID v7 come ID, timestamp in millisecondi UTC, soft delete dove serve.

Prima di consegnare: `./gradlew spotlessApply desktopTest`, poi build Android e desktop.
