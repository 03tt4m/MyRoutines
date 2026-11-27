# Registro condiviso delle attività

Registro delle attività concluse e da fare. Ogni voce indica il proprio autore o referente. Il promemoria dell'attività in corso e le istruzioni operative del PC restano file locali non versionati.

## Concluse

- **2026-11-27 — Codex (GPT-6):** selezionata JDK 25 per il daemon Gradle con i criteri JVM del progetto; riutilizzata l'installazione Microsoft 25.0.5 presente sul PC (`JAVA_HOME`). È presente anche Microsoft JDK 21.0.13, necessaria per la toolchain di compilazione e il runtime desktop. Gradle conferma launcher 25.0.5 e daemon compatibile con Java 25.
- **2026-11-27 — Codex (GPT-6):** inventario locale: Git 2.56.1 e Git Bash; Node 26.13.1 e npm 12.2.3; Python e Gradle globale non trovati; wrapper Gradle 9.7.0 presente. `java` sul `PATH` risolve a Zulu 11, mentre `JAVA_HOME` punta alla JDK 25; sono presenti anche JDK 21 e Android Studio. Android SDK è configurato con `ANDROID_HOME`; `adb` e WiX non sono sul `PATH` (il packaging MSI ha scaricato WiX nel cache Gradle). Nessuna JDK aggiuntiva installata.
- **2026-11-27 — Codex (GPT-6):** spostate le istruzioni operative fuori da Git e separato il promemoria locale agente/modello/task dal registro condiviso. Aggiornati `AGENTS.md`, `CLAUDE.md`, `docs/STATO.md` e la mappa tecnica per rinviare al registro e non ospitare assegnazioni di agenti.
- **2026-11-27 — Codex (GPT-6):** controlli locali passati con Gradle 9.7.0 e JDK 25: `spotlessCheck`, `desktopTest`, `:apps:desktop:createDistributable`, `:apps:desktop:packageMsi`, `:apps:android:assembleDebug` e `-p build-logic test`. Build e test hanno prodotto solo avvisi/deprecazioni già presenti.
- **Integrate — Codex:** PR #43, #44 e #46; il segnale realtime introdotto dalla #46 è presente su `main`. Prova manuale tra dispositivi con RTDB configurato ancora da eseguire (vedi `docs/STATO.md`).
- **Integrata — Claude:** step 22e, PR #56, copia degli eventi interni su Google Calendar. Implementati calendario di destinazione e ordine dei dispositivi nelle impostazioni condivise, elezione a cascata dopo il timeout (24 ore predefinite), ID Google deterministici e legami sincronizzati; migrazione `18.sqm` (DB 19). Verifiche automatiche: `GoogleCopierTest`, `EventCopiesTest`, `CopyElectionTest`. Prova manuale in `docs/STATO.md`.
- **2026-11-27 — Codex (GPT-6):** aggiunta la pulizia dell'elenco dei dispositivi collegati. Il logout prova a rimuovere la voce corrente; gli altri dispositivi si possono rimuovere manualmente. La rimozione non disconnette sessioni né cancella dati; nomi uguali sono ammessi e disambiguati con l'ID. Nessuno storico delle rimozioni. Verifiche locali: `spotlessCheck`, `desktopTest`, `:apps:android:assembleDebug`.

## Da fare

- **Autore/referente: Matteo, da assegnare —** selezionare il prossimo gruppo e fare QA locale dei flussi pendenti indicati in `docs/STATO.md`, inclusi sync, realtime, notifiche, Google Calendar, widget e funzioni Windows; registrare prove ed esiti.
- **Autore/referente: Claude (assegnato da Matteo il 2026-11-27) —** timer multi-dispositivo: regole per avvio, pausa, stop, transizioni automatiche, uso offline e comandi concorrenti in `docs/adr/0009-timer-multi-dispositivo.md` (proposto, da approvare), poi implementazione e test.
- **Decisa — revoca dei dispositivi (Matteo con Codex, 2026-11-27):** non serve come funzione di sicurezza; basta tenere ordinato l'elenco ("rimuovi dalla lista", fatto in `ad411b8`). Una revoca vera per dispositivo richiede un'autorità server ed è fuori dai vincoli (Spark, niente Cloud Functions). Uno storico dei dispositivi rimossi si aggiunge solo se servirà.
