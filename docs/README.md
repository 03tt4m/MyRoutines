# Documentazione

Indice dei documenti. Le regole sono in un unico file: [REGOLE.md](REGOLE.md). `CLAUDE.md` e `AGENTS.md` nella radice rimandano solo a quello.

## Per lavorare al progetto

1. Leggi [REGOLE.md](REGOLE.md) e segui la procedura in ordine.
2. Leggi cosa fare in [PIANO.md](PIANO.md); controlla lo stato e chi sta lavorando in [STATO.md](STATO.md).
3. Per i requisiti: [specifica v0.3](requirements/spec_v0.3.md) e [mappa di implementazione](requirements/implementation-map-v0.3.md). Per le decisioni tecniche: [ADR](adr/).

## Documenti

| Documento | Scopo |
|---|---|
| [REGOLE.md](REGOLE.md) | Regole uniche: procedura, vincoli, controlli, git, documentazione, release |
| [PIANO.md](PIANO.md) | Prossime cose da fare, in ordine, con istruzioni e spunte |
| [STATO.md](STATO.md) | Situazione di `main`, lavoro in corso, passaggio di consegne e cosa aspetta Matteo |
| [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md) | Cronologia del lavoro concluso, con data, ora, autore ed esiti; in fondo le funzioni integrate per step |
| [Specifica v0.3](requirements/spec_v0.3.md) | Baseline dei requisiti di prodotto; non certifica lo stato implementato |
| [Mappa di implementazione](requirements/implementation-map-v0.3.md) | Copertura della specifica, lacune, scostamenti e decisioni di Matteo |
| [ADR](adr/) | Decisioni tecniche. I numeri 0005 sono due: citarli per nome intero. 0016 è Google Tasks |
| [Stile UI](design/linee-guida-stile.md) | Convenzioni visive e di testo |
| [Schermate per Stitch](design/schermate-stitch.md) | Elenco delle schermate con contenuti ed elementi, per ridisegnare la grafica |
| [Manuale d'uso](manuale.md) | Per chi usa l'app; descrive le funzioni presenti su `main` |
| [QA manuale](QA-manuale.md) | Prove manuali; segna un esito solo dopo aver eseguito la prova |
| [Setup account](setup-account.md) | Configurazione Firebase e Google per le integrazioni |
| [Release](release.md) | Procedura di pre-release e release; `release-footer.md` è il testo fisso delle note di rilascio |
| [Pagine per la verifica OAuth](../pagine%20web%20per%20verifica/index.html) | Home, privacy e termini per la schermata di consenso Google |

Nella radice: `CHANGELOG.md` (storico delle release, aggiornato a ogni release) e `changelog.d/` (un frammento per ogni PR con novità per l'utente, uniti al rilascio).

La specifica v0.2 e gli altri documenti rimossi si ritrovano nella storia di Git (vedi la PR di riordino della documentazione).

Direttive di esecuzione delle funzioni ancora da fare: cartella `piano/`, richiamata da [PIANO.md](PIANO.md). Il file di una funzione conclusa si rimuove. [piano/ricerca-errori.md](piano/ricerca-errori.md) è la direttiva per la ricerca di bug e contrasti, da dare a una sessione di sola analisi.
