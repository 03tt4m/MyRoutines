# Regole di progetto

Questo è l'unico file delle regole di MyRoutines. Valgono per chiunque lavori sul repository: persone, Claude, Codex e qualunque altro modello. `CLAUDE.md` e `AGENTS.md` sono solo rimandi a questo file. Se un altro documento contraddice queste regole, valgono queste.

Indice dei documenti: [docs/README.md](README.md).

## 1. Procedura obbligatoria

Ogni intervento segue questi passi, in questo ordine. Non saltarne nessuno e non cambiare l'ordine.

1. **Leggi le regole.** Questo file, per intero, a ogni sessione. Controlla anche `git status --short --branch` e la sezione "In corso" di [STATO.md](STATO.md): nel clone condiviso scrive un solo agente alla volta e le modifiche altrui non si toccano.
2. **Leggi cosa bisogna fare.** Il punto da fare in [PIANO.md](PIANO.md) (o la richiesta di Matteo), l'ADR o la sezione della specifica collegati, e il codice interessato. Non fidarti solo della documentazione: verifica nel codice cosa c'è davvero (vedi §3).
3. **Fase di progettazione o di esecuzione.**
   - Se il punto è una **progettazione** (ADR, scelta di architettura, schema, formato di sync): analizza il problema, elenca le alternative con pro e contro, proponi una soluzione consigliata e scrivila come ADR in `docs/adr/` con stato "proposto". Fermati: nessun codice di produzione finché Matteo non approva per iscritto.
   - Se è un'**esecuzione**: segui le istruzioni del punto in PIANO.md e gli ADR approvati. Non cambiare perimetro. Se serve una decisione che le istruzioni non coprono, fermati e chiedila.
4. **Controllo ridondante e test.** Rileggi tutto il codice scritto come se fosse di un altro: logica, nomi, effetti collaterali, regressioni, gestione degli errori. Poi esegui tutti i test pertinenti (§6), compresi i casi al limite (§6.2). Se qualcosa fallisce, correggi e ripeti da capo il controllo.
5. **Aggiorna lo stato del progetto.** Aggiungi la voce in `docs/REGISTRO_ATTIVITA.md` e aggiorna `docs/STATO.md` (§7), con data e ora del fuso di Roma e con scritto chi ha fatto cosa.
6. **Segna i punti eseguiti.** In `docs/PIANO.md` spunta i punti completati (`[x]`) con data, autore e riferimento al commit o alla PR. Se hai scoperto altro lavoro, aggiungilo come nuovo punto.
7. **Commit e push.** Uno o più commit (uno per ogni parte coerente se il lavoro è complesso), con dettagli in ogni messaggio (§8); un push finale sul branch; PR con la descrizione completa. Il merge lo fa Matteo, o l'agente solo con suo ok scritto nel thread.

Per le task piccole i passi restano gli stessi, ma ognuno può essere breve.

## 2. Fonti e decisioni

- La baseline di prodotto è [requirements/spec_v0.3.md](requirements/spec_v0.3.md). La spec esprime requisiti e direzioni: non certifica che una funzione sia implementata o validata.
- Per sapere cosa c'è davvero valgono, in quest'ordine: codice su `main`, ADR, [STATO.md](STATO.md), [mappa di implementazione](requirements/implementation-map-v0.3.md).
- Distingui sempre ciò che è su `main`, ciò che è proposto, ciò che è verificato con prove, ciò che resta da provare e ciò che è differito.
- Non cambiare una decisione implementata solo per conformità letterale alla spec. Valuta compatibilità e dati, documenta lo scostamento e proponi un ADR quando cambia una decisione tecnica o di prodotto.
- Ogni ADR ha uno stato: proposto, accettato, sostituito. Un ADR con codice già su `main` non resta "proposto": segnalalo a Matteo e aggiornalo dopo la sua risposta. I numeri non si riusano; i due ADR 0005 si citano per nome intero.

## 3. Vincoli di prodotto e di codice

- **Nessun costo.** Solo servizi gratuiti. Firebase resta sul piano Spark: niente billing e niente Cloud Functions. Dimensiona l'uso sulle quote gratuite e verificale sulla documentazione ufficiale, non a memoria.
- **Local-first.** Ogni scrittura persiste subito in SQLite; le modifiche da sincronizzare entrano in `sync_outbox` nella stessa transazione.
- **Target.** Android 15 o successivo (minSdk 35) e Windows 10 o successivo. Un target non equivale a una validazione manuale della piattaforma.
- **Codice.** Segui SOLID e Clean Code con soluzioni semplici; non introdurre astrazioni o moduli senza necessità. Commenti solo dove il perché non è ovvio. Rispetta i confini dei moduli dell'ADR 0002: le scritture condivise passano da `shared/database`, nessun modulo feature dipende da un altro modulo feature.
- **Dati.** Nuove tabelle con ID UUID v7 e timestamp UTC in millisecondi; soft delete dove serve. Una migrazione per task, senza accorpare cambi di schema non correlati. Ogni modifica a sync, schema, sicurezza, architettura o dipendenze principali richiede una valutazione esplicita di compatibilità (versioni precedenti, backup, payload di sync).
- **Dipendenze.** Nessuna nuova libreria senza chiedere.
- **UI.** Segui [design/linee-guida-stile.md](design/linee-guida-stile.md): icone Material Rounded, niente emoji, testi in italiano parlato nelle risorse `strings.xml` del modulo.
- **Codifica dei file.** Tutti i file di testo sono UTF-8 senza BOM, con fine riga LF. Non salvare file con PowerShell (`Out-File`, `>`, `Set-Content` senza codifica esplicita): producono UTF-16 o doppia codifica e Git li tratta come binari. Prima del commit controlla `git diff --stat`: un file di testo mostrato come "Bin" è un errore. Il test `RepositoryEncodingTest` (`shared/app/src/desktopTest`) fa fallire `desktopTest` se un file di testo del repository ha BOM, UTF-16, byte non validi in UTF-8 o doppia codifica. Nei documenti i caratteri della doppia codifica si citano con il code point (per esempio U+252C), non scritti per esteso.
- **Segreti.** Mai nel repository chiavi, password, token, `local.properties` con credenziali. Restano nell'ambiente locale.
- **File lunghi.** Se un file modificato supera le 200 righe dopo la modifica, va suddiviso in più file rispettando i principi Clean Code e SOLID (Single Responsibility, separazione delle responsabilità). La divisione avviene nello stesso commit, senza cambiare il comportamento.

## 4. Documentazione da aggiornare

| Quando | Cosa |
|---|---|
| Cambia qualcosa per chi usa l'app | `docs/manuale.md` nella stessa PR (descrive solo ciò che è su `main` più questa PR) e un frammento in `changelog.d/` che descrive solo ciò che l'utente può fare davvero con la PR integrata (mai funzioni parziali o non raggiungibili) |
| Si prende o cambia una decisione tecnica o di prodotto | ADR in `docs/adr/` |
| Serve una prova su dispositivo reale, account reale o piattaforma | Voce in `docs/QA-manuale.md` |
| Cambia la copertura della spec | `docs/requirements/implementation-map-v0.3.md` |
| A ogni fine lavoro | `docs/REGISTRO_ATTIVITA.md`, `docs/STATO.md`, `docs/PIANO.md` (§7) |

Non creare un documento nuovo per ogni task: aggiorna quello esistente. Non duplicare nei documenti ciò che è già scritto altrove: rimanda.

## 5. Modifiche

- Prima di una modifica sostanziale definisci perimetro, criteri di accettazione e dipendenze. Task piccole e indipendenti: una task, un branch da `main` aggiornato, una PR.
- Una task alla volta, nessun lavoro in parallelo sugli stessi file. Finita una task, aspetta l'ok di Matteo prima della successiva.
- Non modificare codice che funziona per miglioramenti estetici o architetturali non richiesti.
- Segnala sempre breaking changes ed effetti collaterali (schema, payload di sync, backup, API tra moduli) nella descrizione della PR.
- **Una funzione è finita solo se l'utente la raggiunge dall'interfaccia.** Logica, chiavi e ViewModel senza schermata, interruttore o punto d'ingresso non contano come funzione fatta: nel registro e nello stato vanno scritti come "parziale" e il completamento resta un punto del piano.
- Non dichiarare mai provato a mano ciò che non lo è stato. L'esecuzione dell'app e le prove manuali su dispositivi e installazioni reali spettano a Matteo, salvo sua richiesta esplicita. Dopo ogni PR di codice Matteo esegue le prove manuali che la riguardano (voci di `docs/QA-manuale.md`) e registra l'esito lì; l'agente nella PR le elenca per nome.

## 6. Controlli e test

### 6.1 Comandi

Su Windows usa Git Bash e il wrapper `./gradlew`; non serve un Gradle installato. Il daemon Gradle usa JDK 25 (`gradle/gradle-daemon-jvm.properties`); la toolchain di compilazione desktop usa JDK 21 (`build-logic/convention/build.gradle.kts`). La voce `java` sul `PATH` può puntare a una versione diversa da `JAVA_HOME`. I task Android richiedono l'Android SDK in `ANDROID_HOME`. `local.properties` e le credenziali restano locali.

| Controllo | Comando |
|---|---|
| Formattazione | `./gradlew spotlessApply` poi `./gradlew spotlessCheck` |
| Analisi statica (detekt) | `./gradlew detekt` (soglie in `config/detekt/detekt.yml`; i rilievi già presenti sono in `baseline.xml` e non si aggiungono rilievi nuovi alla baseline per far passare una PR) |
| Test di un modulo | `./gradlew :shared:feature:tasks:desktopTest` (sostituisci il modulo) |
| Tutti i test condivisi | `./gradlew desktopTest` |
| Grafo DI | `./gradlew :shared:app:desktopTest --tests '*KoinGraphTest*'` |
| APK debug | `./gradlew :apps:android:assembleDebug` |
| App desktop | `./gradlew :apps:desktop:run` |
| Pacchetti Windows | `./gradlew :apps:desktop:createDistributable`, `:apps:desktop:packageMsi` |

Comando completo prima del merge di una PR di codice: `./gradlew spotlessApply detekt desktopTest :apps:android:assembleDebug :apps:desktop:createDistributable --max-workers=2`.

Scegli i controlli in base ai file e al rischio. Tocchi la DI: `KoinGraphTest`. Tocchi schema o sync: test di migrazione, di sync e di backup. Tocchi solo documenti: `git diff --check`. Se un controllo non è stato eseguito, dichiaralo e dì perché. Una build non prova da sola un comportamento di prodotto o di piattaforma.

### 6.2 Casi al limite

Per ogni funzione scritta o modificata elenca e prova, per quanto applicabile: valori vuoti, nulli e zero; minimo e massimo; durate sotto un minuto o a cavallo della mezzanotte; fusi orari e ora legale; liste vuote e molto lunghe; dati vecchi (database o payload di una versione precedente); dati corrotti o illeggibili; errori di rete e risposte non valide; operazioni ripetute due volte; annulla e ripristina; due dispositivi che scrivono insieme. Un caso al limite trovato e non coperto da test si aggiunge al test della task.

### 6.3 Esecuzione dei test

- Se un test fallisce, rilancia solo quelli falliti mentre correggi. Rilancia tutta la suite solo se falliscono più di un quinto dei test, se il runner non sa selezionarli o se lo chiede il punto del piano.
- Se nessun file o dipendenza è cambiato dall'ultimo esito verde, non rilanciare: cita l'esito precedente.
- Dopo il quinto avvio dello stesso comando nella stessa sessione, fermati e chiedi a Matteo come procedere.
- La CI su GitHub è solo manuale (`workflow_dispatch`): i minuti gratuiti sono limitati. Non aggiungere né riattivare trigger automatici senza una decisione esplicita di Matteo. Avvia la CI manuale per un APK debug e un distributable Windows di prova solo quando lo stato è abbastanza maturo, non a ogni modifica.

## 7. Stato del progetto e registro

- **Data e ora.** Ogni voce di stato porta data e ora del fuso di Roma (`TZ=Europe/Rome date '+%Y-%m-%d %H:%M'`), nel formato `AAAA-MM-GG HH:MM`.
- **`docs/REGISTRO_ATTIVITA.md`.** In testa a "Concluse", una voce per intervento: `AAAA-MM-GG HH:MM, <chi>: cosa è stato fatto, file e componenti, controlli eseguiti con esito, prove manuali ancora da fare, follow-up`. Il campo "chi" indica l'agente o la persona (per esempio "Claude", "Cline", "Matteo").
- **`docs/STATO.md`.** Si aggiorna nella stessa PR del lavoro: riga "Aggiornato" con data, ora e autore; situazione di `main` (commit, database, ultima release, fase); sezione "In corso" con chi lavora, su quale branch e il passaggio di consegne; ciò che aspetta Matteo. Resta breve: niente elenco delle funzioni fatte (sta nel registro e nella mappa di implementazione) e niente cose da fare (stanno solo in PIANO.md).
- **`docs/PIANO.md`.** Elenco ordinato delle prossime cose da fare, con istruzioni. Un punto fatto si spunta con `[x] (AAAA-MM-GG, <chi>, #PR)`.

## 8. Git, commit e PR

- Branch da `main` aggiornato. Controlla `git status` prima di iniziare e non sovrascrivere modifiche altrui.
- Commit Conventional Commit (`feat`, `fix`, `docs`, `refactor`, `test`, `chore`). Ogni messaggio ha: riga di titolo, poi un corpo con cosa è stato cambiato e perché, i file o i moduli principali, i controlli eseguiti con esito, ciò che non è stato eseguito. Lavoro complesso: più commit, uno per ogni parte coerente.
- Un solo push a fine lavoro (niente push intermedi), salvo che Matteo chieda altro.
- La descrizione della PR contiene: obiettivo, branch, file interessati, decisioni prese, effetti collaterali e breaking changes, verifiche eseguite con comando ed esito, prove manuali mancanti, follow-up.
- Non riscrivere la storia di branch altrui e non fare force push. Non saltare i controlli per ottenere il verde: mai disattivare o saltare un test per far passare una PR.
- Il merge lo fa Matteo. Un agente unisce solo con l'ok scritto di Matteo nel thread.

## 9. Release e CHANGELOG

- Versionamento: SemVer con alpha, beta e rc, [ADR 0003](adr/0003-versioning.md). Procedura completa: [release.md](release.md).
- **Il CHANGELOG va aggiornato a ogni release, senza eccezioni.** Nelle task normali non si tocca `CHANGELOG.md`: si aggiunge un frammento in `changelog.d/` (vedi il README della cartella). Al rilascio, prima di tutto, `scripts/release-changelog.sh <versione>` unisce i frammenti in una nuova sezione `## [<versione>]` di `CHANGELOG.md`. Il workflow `Release` si ferma se la sezione manca o se restano frammenti non uniti: una release senza CHANGELOG aggiornato non esiste.
- A fine lavoro l'agente valuta esplicitamente sì o no se sia il momento di preparare una pre-release con APK ed EXE e dice il perché. La decisione e il lancio del workflow `Release` spettano a Matteo, con suo via libera esplicito.

## 10. Comunicazione

- Rispondi nella lingua della richiesta; i termini tecnici restano in inglese.
- Scrivi in italiano parlato nelle interfacce e nei documenti; niente emoji.
- Un'ambiguità che cambia il risultato si chiede; una che non lo cambia si risolve dichiarando l'assunzione in una riga.
- Se una premessa o una soluzione indicata è sbagliata, dillo prima di procedere.
- Se non hai verificato qualcosa, dillo. Non inventare API, versioni, citazioni o dati.
