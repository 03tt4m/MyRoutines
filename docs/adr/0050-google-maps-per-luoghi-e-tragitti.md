# ADR 0050: Google Maps per luoghi e tragitti

Stato: scelto da Matteo (2026-12-10, "GMaps come primario e OpenStreet come secondario"); proposto (2026-12-10, Claude) per i dettagli. Diventa accettato con il suo ok al merge. Estende l'ADR 0041.

- Ricerca per indirizzo o nome commerciale: Places API (New), Text Search, una richiesta per ogni pressione di Cerca, solo i campi nome e componenti dell'indirizzo (fascia Pro, 5.000 gratis al mese).
- Tempi: Routes API, Compute Routes senza traffico (fascia Essentials, 10.000 gratis al mese), con gli indirizzi come testo.
- Riserva: openrouteservice, quando manca la chiave Google, o Google rifiuta, non risponde o non trova nulla.
- Chiave: `MYROUTINES_GOOGLE_MAPS_KEY`, solo nella compilazione (secret GitHub o `local.properties`), mai nel repository. È estraibile da APK ed eseguibile: la difesa sono la restrizione alle due API e le quote giornaliere (setup-account.md §4).
- Dati inviati: il testo cercato e i due indirizzi del tragitto.
- Quota (2026-12-10, richiesta di Matteo): si chiedono solo i tragitti che servono (luoghi consecutivi della giornata, partenza e luogo di un evento, scelta del mezzo), mai tutte le coppie. Al cambio di indirizzo i tempi in auto di quel luogo si eliminano e si richiedono al bisogno. Un indirizzo che il servizio non riconosce non si richiede di nuovo fino al riavvio. "Vicino a" usa solo i tempi già salvati.
- Nessuna migrazione.

## Limite da conoscere

Le condizioni di Google chiedono di non copiare e conservare nomi e indirizzi presi dai risultati, e di non tenere in cache gli altri contenuti. L'app compila le caselle con il risultato scelto e salva i minuti calcolati: per la lettera delle condizioni non è consentito. Informato, Matteo ha scelto di tenere Google (2026-12-10, "non è a uso commerciale"); la regola vale comunque anche senza uso commerciale. L'alternativa resta cercare solo su OpenStreetMap, i cui dati si possono conservare citando la fonte.

Non verificato con una chiave vera: formato delle risposte provato solo con un servizio finto.
