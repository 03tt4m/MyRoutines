# Changelog

Formato basato su [Keep a Changelog](https://keepachangelog.com/it/1.1.0/), versioni [SemVer](https://semver.org/lang/it/).

## [Unreleased]

### Aggiunto
- Annota al volo: pulsante + su Android, pulsante "Annota" e Ctrl+N su Windows. Salva subito nell'Inbox.
- Inbox: trasforma una voce in attività o eliminala, con annulla.
- Attività: elenco diviso in In ritardo, Oggi, Appena possibile, Prossime, Senza data e Completate. Su Windows elenco e dettaglio affiancati.
- Editor dell'attività: stato, priorità, ASAP, scadenza (anche rigida), data pianificata, stima, note, checklist ordinabile e sotto-attività. Salva mentre scrivi.
- Oggi: attività in ritardo, in scadenza o pianificate oggi e quelle ASAP, con il numero di voci da sistemare nell'Inbox.
- Database versione 2 con migrazione dalla 1: Inbox, attività, checklist e storico degli stati. Ogni modifica entra nella coda di sync.

## [0.1.0-alpha.1]

### Aggiunto
- Progetto Kotlin Multiplatform con app Android (15+) e Windows (10+).
- Tema dalle linee guida grafiche: stile "Cruscotto" su Windows, grigi neutri su Android, tema chiaro, scuro e AMOLED.
- Navigazione: barra laterale su Windows, barra in basso con Menu su Android. Il tasto e la gesture indietro tornano alla sezione precedente; l'app si chiude solo da Oggi.
- Database SQLite con identità del dispositivo, preferenze locali e coda della sync.
- Impostazioni di aspetto salvate sul dispositivo.
- CI su GitHub Actions: formattazione, test, APK di debug, build desktop.
