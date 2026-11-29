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
| [Architettura](architecture/overview.md) e [ADR](adr/) | Struttura tecnica e decisioni approvate. Gli ADR chiariscono le scelte quando la specifica lascia alternative. |
| [Guida alle release](release.md) | Artefatti di test con CI manuale e pre-release/release tramite GitHub Actions. |
| [Stile UI](design/linee-guida-stile.md) | Convenzioni visive e di testo. |

La directory `changelog.d/` contiene frammenti per le modifiche non ancora incluse in una release; `CHANGELOG.md` è lo storico pubblicato e si aggiorna durante il rilascio.

## Archivio

La [specifica v0.2](archive/requirements/spec_v0.2.md) è conservata solo come riferimento storico. Per il lavoro corrente usare la v0.3.
