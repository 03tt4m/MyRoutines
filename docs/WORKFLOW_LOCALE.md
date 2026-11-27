# Lavoro locale, verifiche e rilasci

## Regola di collaborazione

C'è un solo clone Windows della repository, usato da Codex e Claude in alternanza.

1. Matteo assegna una task a un solo agente, che ne diventa il responsabile della scrittura.
2. Il responsabile controlla `git status --short --branch`. Se ci sono modifiche non sue o non registrate, si ferma e le segnala: non le ripristina e non le sovrascrive.
3. Durante la task, l'altro agente lavora solo in lettura: può esaminare codice, requisiti e diff, ma non salva modifiche nel clone.
4. Il responsabile dichiara il passaggio di consegne. Solo allora l'altro agente può diventare responsabile della scrittura.
5. Una task alla volta. Se serve davvero lavoro parallelo, si concordano prima cartelle/branch isolate; non si lavora contemporaneamente nello stesso checkout.
6. Prima di concludere si rivede il diff completo, si eseguono i controlli locali pertinenti e si aggiornano changelog, manuale, ADR e mappa quando servono.
7. A task conclusa si crea un commit Conventional Commit e si fa un solo push della branch di lavoro. Niente push intermedi. La branch viene integrata in `main` dopo la revisione concordata.
8. Non fare commit o push di modifiche dell'altro agente senza il suo passaggio di consegne esplicito.

All'inizio di una task sostanziale, annotare perimetro, criteri di accettazione, dipendenze, responsabile e branch in `docs/requirements/implementation-map-v0.3.md`. Lo stato in `docs/STATO.md` descrive `main` e si aggiorna dopo l'integrazione, non mentre una task è solo proposta.

## GitHub Actions

Non avviare workflow, neppure quelli manuali di CI, Firebase o Release. Non aggiungere trigger `push`, `pull_request` o `schedule`; non consumare minuti Actions. Le verifiche, i pacchetti e i rilasci si producono sul PC. Un push o una PR non devono essere usati come richiesta di build remota.

## Verifiche sul PC Windows

Usare Git Bash per i comandi `./gradlew` e gli script Bash.

Per una modifica Kotlin/Gradle, eseguire i test mirati e, prima del push, i controlli di progetto pertinenti:

```bash
./gradlew spotlessCheck
./gradlew -p build-logic test
./gradlew desktopTest
./gradlew :apps:desktop:createDistributable
./gradlew :apps:desktop:packageMsi
./gradlew :apps:android:assembleDebug
```

Si può eseguire `./gradlew spotlessApply` per correggere la formattazione; poi controllare il diff e rieseguire `spotlessCheck`. Non serve ricostruire piattaforme non coinvolte per una modifica solo documentale o a uno script: indicare quali controlli sono stati fatti e perché gli altri non erano pertinenti. Prima di una release eseguire la verifica completa, inclusi pacchetti Windows e Android release. Registrare esiti reali, errori e prove manuali mancanti; non segnare come superato un controllo non eseguito.

Nessun test o build si lancia su GitHub Actions. Le prove su Android reale/emulato e Windows reale sono verifiche locali, distinte dai test JVM.

## Roadmap proposta

La roadmap è per gate, non per date: una data di calendario sarà fissata solo quando Matteo e il responsabile della task avranno stimato il lavoro.

1. **Preparare il PC e il clone:** installare gli strumenti elencati sotto, clonare `main`, controllare che il checkout sia pulito e fare un primo controllo locale della build.
2. **Riallineare lo stato e fare QA mirato:** correggere i riferimenti obsoleti a PR già integrate e chiudere, o registrare con esito e limite, le prove manuali prioritarie in `docs/STATO.md` (sync, realtime, notifiche, Google Calendar, widget e funzioni Windows).
3. **Revoca dispositivi:** task autonoma, prima definendo il comportamento di sicurezza e i criteri di accettazione; valutare ADR e compatibilità dati prima di cambiare protocollo o schema.
4. **Timer multi-dispositivo:** task distinta, dopo aver stabilito semantica di avvio/pausa/stop, conflitti e comportamento offline. Una migrazione per volta se necessaria.
5. **Rivalutare i differimenti v0.3:** scegliere il prossimo lavoro solo dopo aver aggiornato mappa, stato, prove e dipendenze. Non iniziare automaticamente tutte le funzionalità rimandate.

## Prossime release

Versione corrente: `0.1.0-alpha.2`, già pubblicata. Le release non seguono un calendario fisso.

- **Prossima: `0.1.0-alpha.3`** quando almeno un gruppo coerente di task successivo è integrato, le verifiche locali Android e Windows sono verdi, le prove manuali relative al gruppo sono documentate e il changelog è pronto. Se prima emergono blocchi di dati/sicurezza, si risolvono prima di pubblicarla.
- **`0.1.0-beta.1`** dopo che i flussi principali scelti per la prima versione sono completi e provati su Android e Windows; sync, backup/ripristino, notifiche e aggiornamento installato devono avere evidenze registrate.
- **`0.1.0` stabile** dopo una fase beta senza problemi bloccanti aperti sui flussi principali e con migrazioni, backup, aggiornamento in-place e recovery verificati.

I numeri sono una proposta da confermare al momento di pianificare il contenuto. Seguire sempre `docs/adr/0003-versioning.md`.

## Procedura di release locale

1. Creare una branch di release dopo aver scelto il contenuto. Aggiornare `myroutines.version`, unire i frammenti `changelog.d/` con `scripts/release-changelog.sh <versione> [AAAA-MM-GG]` da Git Bash e aggiornare documentazione/stato.
2. Eseguire la verifica completa sul PC Windows e le prove manuali richieste. Per l'APK firmato, configurare le variabili `MYROUTINES_KEYSTORE_FILE`, `MYROUTINES_KEYSTORE_PASSWORD`, `MYROUTINES_KEY_ALIAS`, `MYROUTINES_KEY_PASSWORD` solo nell'ambiente locale; mai salvarle o committarle.
3. Produrre localmente APK release, MSI e distributable portabile; verificare firma e versione, calcolare SHA-256 e conservare un backup della chiave fuori dal clone.
4. Revisionare i file generati e il changelog, poi fare commit e un solo push della branch. Dopo l'integrazione, creare manualmente la GitHub Release/tag e allegare APK, MSI, archivio portabile, note e checksum. Non usare `release.yml` o Actions.

Per dettagli sulla firma e sui file da allegare vedere `docs/release.md`.

## PC che ospita il clone

### Necessario

- Windows 10 o successivo; Windows 11 consigliato per una nuova macchina.
- Git for Windows, includendo Git Bash e Git Credential Manager, con accesso di push alla repository.
- JDK 21 x64. Il progetto usa Gradle 9.7.0 via wrapper e la configurazione di build di Windows usa un runtime desktop JDK 21.
- Android Studio per installare e gestire l'SDK Android; SDK Platform 37 (compileSdk), Platform Tools e gli strumenti che Gradle/AGP richiede. `ANDROID_HOME` o `ANDROID_SDK_ROOT` deve puntare all'SDK.
- Connessione Internet per il primo download del wrapper Gradle, plugin, dipendenze e componenti SDK.

Non installare Gradle, Kotlin, SQLDelight o Compose separatamente: le versioni sono gestite dal wrapper e dai file Gradle del progetto.

### Per prove e pacchetti

- Emulatore Android con immagine API 35+ oppure un dispositivo Android 15+ per le prove manuali. L'emulatore è opzionale per le build.
- WiX Toolset compatibile con il packaging MSI di Compose Desktop, se si deve generare l'MSI in locale.
- Chiave Android `.jks` e password solo se si produce un APK release firmato. Sono credenziali personali: conservarle fuori dal clone e non inviarle in chat.
- Android Studio è l'IDE consigliato ma non è strettamente necessario se SDK e variabili d'ambiente sono configurati. GitHub CLI è facoltativo: la pubblicazione della release si può fare dal sito GitHub.

Per Gradle il repo richiede fino a 4 GB di heap; è consigliato un PC con almeno 16 GB di RAM e SSD con spazio libero per SDK, emulatori, cache Gradle e build.
