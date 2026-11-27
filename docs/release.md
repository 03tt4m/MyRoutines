# Come si rilascia

Per provare uno stato intermedio, la CI manuale su GitHub genera un APK debug e il distributable Windows come artefatti temporanei. Usarla solo quando il lavoro è abbastanza maturo da meritare una prova, non a ogni modifica. La procedura qui sotto riguarda invece una pre-release o release pubblicata: il workflow GitHub `Release` compila, verifica e pubblica APK, MSI e archivio portabile. Versioni e tag seguono `docs/adr/0003-versioning.md`; i controlli locali sono in `docs/WORKFLOW_LOCALE.md`.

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

## Per ogni pre-release o rilascio

1. A fine task l'AI valuta esplicitamente sì o no se sia il momento di una pre-release aggiornata e comunica la motivazione. Scegliere contenuti e gate con Matteo; non pubblicare una release senza il suo esplicito via libera.
2. Dopo l'approvazione, portare su `main` il codice e la versione candidata. Aggiornare `myroutines.version` in `gradle.properties`. Da Git Bash unire i frammenti con `scripts/release-changelog.sh <versione> [AAAA-MM-GG]`; controllare `CHANGELOG.md`, `docs/STATO.md` e le prove manuali pendenti in `docs/QA-manuale.md`.
3. Eseguire i controlli locali pertinenti descritti in `docs/WORKFLOW_LOCALE.md`. Il workflow `Release` ripete i controlli automatici e genera l'APK firmato, l'MSI e il distributable portabile; verifica la firma e calcola i checksum.
4. Dopo la decisione di rilascio di Matteo, avviare manualmente su GitHub Actions il workflow `Release` dal branch `main`. Il workflow crea il tag `vX.Y.Z[-stadio.N]` e la GitHub Release, segnando alpha, beta e rc come pre-release.
5. Controllare la release pubblicata e i relativi artefatti. Non pubblicare pacchetti con controlli falliti.

Se la release è sbagliata, correggere il problema in una nuova task e pubblicare una versione successiva secondo SemVer; non sovrascrivere un tag già pubblicato. A progetto completato, la gestione delle pre-release e delle release ricade principalmente su Matteo.

## Changelog senza conflitti

Le task aggiungono un frammento in `changelog.d/` con il prefisso previsto dal README della cartella. Non modificare `CHANGELOG.md` durante le normali task. Il coordinatore unisce i frammenti al rilascio e aggiorna `docs/STATO.md` dopo l'integrazione in `main`.
