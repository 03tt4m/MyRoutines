# ADR 0001: Stack tecnologico

Stato: accettato (2026-11-25)

## Contesto

MyRoutines gira su Android e Windows, è local-first, funziona offline e non deve avere costi (spec v0.2, §1 e §16).

## Decisione

- Kotlin Multiplatform 2.4.21, con target Android e desktop JVM.
- Compose Multiplatform 1.12.2 per la UI condivisa. Material3 `1.12.0-alpha03`, la versione abbinata a CMP 1.12 nella documentazione JetBrains.
- Android Gradle Plugin 9.3.1 con `com.android.kotlin.multiplatform.library` per i moduli condivisi. È l'AGP più recente testato con Kotlin 2.4.2x.
- Gradle 9.9.3 (wrapper), JDK 21 per la toolchain di compilazione e bytecode Java 17; il daemon Gradle gira su JDK 25 (`gradle/gradle-daemon-jvm.properties`).
- SQLDelight 2.4.1 su SQLite (dialetto 3.38), driver Android e JDBC.
- Koin 4.2.2 per la DI, solo ai bordi: il dominio non chiama il container.
- Coroutines e Flow. ViewModel con StateFlow immutabile.
- Ktor e Kotlin Serialization quando arrivano sync e integrazioni.
- Spotless con ktlint per lo stile del codice.

Versioni minime: Android 15 (minSdk 35), compileSdk 37 (richiesto da Compose 1.12), targetSdk 36. Windows 10 o successivo.

## Conseguenze

- L'app non si installa sotto Android 15. Va bene per l'uso personale.
- Material3 è in alpha: si aggiorna alla prima stabile compatibile.
- Il cloud (Firebase Spark) resta dietro un'interfaccia. La sync non dipende da Firebase (ADR futura dopo il PoC).
