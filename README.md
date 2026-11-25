# MyRoutines

App personale di produttività per Android e Windows: attività, routine, timer, calendario, planner e obiettivi in un solo sistema. Local-first, funziona offline, nessun costo.

## Requisiti

- JDK 21
- Android SDK con platform 36 (per l'app Android)

## Comandi

```bash
./gradlew :apps:desktop:run                 # avvia l'app Windows/desktop
./gradlew :apps:android:assembleDebug       # APK di debug
./gradlew desktopTest                       # test condivisi
./gradlew spotlessApply                     # formatta il codice
./gradlew :apps:desktop:packageMsi          # installer Windows (solo su Windows)
```

## Documentazione

- Specifica: [docs/requirements/spec_v0.2.md](docs/requirements/spec_v0.2.md)
- Linee guida grafiche: [docs/design/linee-guida-stile.md](docs/design/linee-guida-stile.md)
- Architettura: [docs/architecture/overview.md](docs/architecture/overview.md)
- Decisioni: [docs/adr](docs/adr)
