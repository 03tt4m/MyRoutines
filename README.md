# MyRoutines

App personale di produttività per Android e Windows: attività, routine, timer, calendario, planner e obiettivi in un solo sistema. Local-first, funziona offline, nessun costo.

## Requisiti

- JDK 21 per toolchain e runtime desktop; JDK 25 per il daemon Gradle (vedi `gradle/gradle-daemon-jvm.properties`)
- Android SDK con platform 37 (per l'app Android)

## Comandi

```bash
./gradlew :apps:desktop:run                 # avvia l'app Windows/desktop
./gradlew :apps:android:assembleDebug       # APK di debug
./gradlew desktopTest                       # test condivisi
./gradlew spotlessApply                     # formatta il codice
./gradlew :apps:desktop:packageMsi          # installer Windows (solo su Windows)
```

## Architettura in breve

Flusso: UI (Compose) → ViewModel (StateFlow) → use case → repository → SQLDelight, sync o adapter. Local-first: ogni modifica si salva subito in SQLite e la sync legge la `sync_outbox`. Il dominio non dipende da UI, piattaforma o SDK esterni. Due stili grafici su un solo codice (`PlatformStyle.DESKTOP` e `PlatformStyle.MOBILE`, in `shared/designsystem`). I dati desktop stanno in `%APPDATA%\MyRoutines` e si spostano con `-Dmyroutines.dataDir=...`.

## Documentazione

- [Indice e mappa dei documenti](docs/README.md)
- Baseline di prodotto: [specifica v0.3](docs/requirements/spec_v0.3.md)
- Stato di `main`: [docs/STATO.md](docs/STATO.md)
- Manuale d'uso: [docs/manuale.md](docs/manuale.md)
- Regole di progetto: [docs/REGOLE.md](docs/REGOLE.md); prossime cose da fare: [docs/PIANO.md](docs/PIANO.md)
- Decisioni tecniche: [ADR](docs/adr/)

## Licenza

MyRoutines è software proprietario, con tutti i diritti riservati. La pubblicazione su GitHub non concede un permesso generale di usare, eseguire, modificare o ridistribuire il codice oltre ai diritti previsti dai Termini di servizio di GitHub per il funzionamento della piattaforma. I componenti di terze parti restano soggetti alle rispettive licenze. Vedi [LICENSE](LICENSE).
