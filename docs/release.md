# Come si rilascia

Il processo è locale: si compila e si verifica sul PC Windows, poi si pubblica manualmente su GitHub Releases. Non usare `.github/workflows/release.yml` o GitHub Actions. Versioni e tag seguono `docs/adr/0003-versioning.md`; prerequisiti e comandi locali sono in `docs/WORKFLOW_LOCALE.md`.

## Una tantum: chiave di firma Android

1. Da Git Bash, eseguire `scripts/create-keystore.sh` (richiede JDK 21 e `keytool`).
2. Conservare il file `.jks` e la password fuori dal clone, con una copia di backup. La perdita della chiave impedisce gli aggiornamenti in-place dell'APK.
3. Per un APK release firmato, definire solo nell'ambiente locale:
   - `MYROUTINES_KEYSTORE_FILE`: percorso al file JKS;
   - `MYROUTINES_KEYSTORE_PASSWORD`;
   - `MYROUTINES_KEY_ALIAS` (di norma `myroutines`);
   - `MYROUTINES_KEY_PASSWORD`.
4. Non committare la chiave, le password o file `local.properties` che contengono credenziali.

L'MSI Windows non è firmato, per evitare costi. SmartScreen mostrerà l'avviso descritto nelle note di rilascio.

## Per ogni rilascio

1. Scegliere i contenuti e i gate di rilascio con Matteo. Aprire una branch release dal `main` aggiornato.
2. Aggiornare `myroutines.version` in `gradle.properties`. Da Git Bash unire i frammenti con `scripts/release-changelog.sh <versione> [AAAA-MM-GG]`; controllare `CHANGELOG.md`, `docs/STATO.md` e le prove manuali pendenti in `docs/QA-manuale.md`.
3. Sul PC Windows eseguire i controlli locali completi descritti in `docs/WORKFLOW_LOCALE.md`; generare:
   - APK firmato con `./gradlew :apps:android:assembleRelease`;
   - MSI con `./gradlew :apps:desktop:packageMsi`;
   - distributable portabile con `./gradlew :apps:desktop:createDistributable`.
4. Verificare nome/versione e firma dell'APK con `apksigner`. Calcolare SHA-256 di APK, MSI e archivio portabile. Annotare gli esiti e non pubblicare pacchetti con controlli falliti.
5. Dopo la revisione del diff, fare il commit Conventional Commit e un solo push della branch. Integrare la branch in `main` secondo il flusso concordato.
6. Su GitHub, creare manualmente una Release dal tag `vX.Y.Z[-stadio.N]`, allegando APK, MSI, archivio portabile, checksum e note della sezione corrispondente di `CHANGELOG.md`. Segnare alpha, beta e rc come pre-release. Non premere “Run workflow”.

Se la release è sbagliata, correggere il problema in una nuova task e pubblicare una versione successiva secondo SemVer; non sovrascrivere un tag già pubblicato. Per il ripristino lato utente, reinstallare la versione precedente e usare il backup.

## Changelog senza conflitti

Le task aggiungono un frammento in `changelog.d/` con il prefisso previsto dal README della cartella. Non modificare `CHANGELOG.md` durante le normali task. Il coordinatore unisce i frammenti al rilascio e aggiorna `docs/STATO.md` dopo l'integrazione in `main`.
