# Workflow locale Windows

Questo file raccoglie le istruzioni operative condivise per l'ambiente Windows. Non inserirvi credenziali, segreti o configurazioni che devono restare sul singolo PC; questi restano in `local.properties` o nell'ambiente locale.

- Lanciare i controlli dal repository con Git Bash e il wrapper `./gradlew`; non serve un Gradle installato globalmente.
- Il daemon Gradle usa JDK 25 (`gradle/gradle-daemon-jvm.properties`); la toolchain di compilazione desktop usa JDK 21 (`build-logic/convention/build.gradle.kts`). La voce `java` sul `PATH` può puntare a una versione diversa da `JAVA_HOME`.
- Per i task Android serve l'Android SDK configurato tramite `ANDROID_HOME`.
- Esempi: `./gradlew :shared:feature:tasks:desktopTest` per i test della feature Attività e `./gradlew spotlessCheck` per controllare la formattazione.
- `local.properties` e le credenziali di sviluppo restano locali e non vanno aggiunti a Git.
