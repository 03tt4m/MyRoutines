# Frammenti del changelog

Ogni PR che cambia qualcosa per chi usa l'app aggiunge un file qui, senza toccare `CHANGELOG.md`. Così due PR in parallelo non vanno in conflitto.

Nome: `<tipo>-<argomento>.md`, con tipo `aggiunto`, `modificato`, `corretto` o `rimosso` (per esempio `aggiunto-widget-oggi.md`).
Contenuto: una o più righe che iniziano con `- `, scritte come le voci del changelog (italiano parlato, cosa cambia per l'utente).

Al rilascio `scripts/release-changelog.sh <versione>` unisce i frammenti in una nuova sezione di `CHANGELOG.md` e li cancella.
