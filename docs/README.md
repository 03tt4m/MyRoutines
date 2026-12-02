# Documentazione

Questa pagina indica quale documento consultare e quale fonte fa fede. Le istruzioni di collaborazione sono in `AGENTS.md` e `CLAUDE.md`.

## Per lavorare al progetto

1. Leggi `CLAUDE.md` per vincoli e pratiche comuni; `AGENTS.md` per il clone condiviso.
2. Controlla [lo stato su main](STATO.md) e [la mappa v0.3](requirements/implementation-map-v0.3.md).
3. Consulta la [specifica v0.3](requirements/spec_v0.3.md) per requisiti e gli [ADR](adr/) per le decisioni tecniche.
4. Usa le istruzioni operative condivise `WORKFLOW_LOCALE.md` per ambiente e comandi Windows. Credenziali e configurazioni specifiche del PC restano fuori dal repository, in `local.properties` o nell'ambiente locale.

## Documenti per argomento

| Documento | Scopo e fonte di verità |
|---|---|
| [Specifiche v0.3](requirements/spec_v0.3.md) | Baseline dei requisiti di prodotto e direzioni future; non certifica lo stato implementato. |
| [Mappa di implementazione](requirements/implementation-map-v0.3.md) | Copertura della specifica, differenze deliberate e gate da validare. |
| [Stato del progetto](STATO.md) | Funzioni integrate su `main` e verifiche di prodotto ancora pendenti. Si aggiorna dopo l'integrazione. |
| [Registro attività](REGISTRO_ATTIVITA.md) | Lavoro concluso e follow-up, con autore ed esiti. Non sostituisce lo stato di `main`. |
| [QA manuale](QA-manuale.md) | Lista di prove manuali. Segna un esito solo dopo avere eseguito la prova. |
| [Manuale d'uso](manuale.md) | Documentazione rivolta a chi usa l'app; descrive le funzioni presenti su `main`. |
| [Guida ai controlli](guida-controlli.md) | Guida breve e semplice per orientarsi nell'app e nelle Impostazioni. |
| [Setup account](setup-account.md) | Configurazione Firebase e Google richiesta per le integrazioni. |
| [Verifica requisiti](VERIFICA_REQUISITI.md) | Confronto della spec v0.3 con il codice e decisioni di Matteo sugli scostamenti (dicembre 2026). |
| [Architettura](architecture/overview.md) e [ADR](adr/) | Struttura tecnica e decisioni approvate. Gli ADR chiariscono le scelte quando la specifica lascia alternative. |
| [Guida alle release](release.md) | Artefatti di test con CI manuale e pre-release/release tramite GitHub Actions. `release-footer.md` è il testo fisso aggiunto dal workflow alle note di rilascio. |
| [Workflow locale](WORKFLOW_LOCALE.md) | Comandi e prerequisiti dell'ambiente Windows condiviso; niente credenziali. |
| [Stile UI](design/linee-guida-stile.md) | Convenzioni visive e di testo. |
| [Registro del debito tecnico](debito-tecnico.md) | Debiti tecnici noti, test rotti e scelte da risolvere in futuro. |
| [Promemoria del clone](../.lavoro-corrente.md) | Chi sta lavorando nel clone condiviso e il passaggio di consegne; la cronologia sta nel registro attività. |
| [Pagine per la verifica OAuth](../pagine%20web%20per%20verifica/index.html) | Home, privacy e termini da pubblicare per la schermata di consenso Google; l'hosting è a cura di Matteo. |

La directory `changelog.d/` contiene frammenti per le modifiche non ancora incluse in una release; `CHANGELOG.md` è lo storico pubblicato e si aggiorna durante il rilascio.

Numerazione ADR: i numeri 0005 sono due, `0005-notifications` e `0005-windows-integration`. Non sono stati rinumerati per non rompere i riferimenti esistenti; citarli con il nome per intero.

## Archivio

La [specifica v0.2](archive/requirements/spec_v0.2.md) è conservata solo come riferimento storico. Per il lavoro corrente usare la v0.3.
