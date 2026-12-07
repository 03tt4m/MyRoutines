# ADR 0041: Tempo di tragitto con openrouteservice

Stato: proposto (2026-12-07, Claude). Matteo ha scelto openrouteservice con la propria chiave (2026-12-07); diventa accettato con il suo ok al merge della PR.

- In Luoghi, nello spostamento fra due luoghi con indirizzo, "Calcola il tempo" (auto, bici, a piedi) riempie i minuti. Si salva solo quando l'utente aggiunge lo spostamento: il resto dell'app continua a usare i minuti salvati, anche senza rete.
- Servizio: openrouteservice di HeiGIT, su `api.heigit.org` (il vecchio `api.openrouteservice.org` è dismesso). Geocodifica `/pelias/v1/search`, percorsi `/openrouteservice/v2/directions/{profilo}`, chiave nell'intestazione `Authorization`, mai nell'indirizzo. Piano gratuito; superata la quota il servizio rifiuta e non si paga nulla.
- La chiave è personale, custodita con Android Keystore o Windows DPAPI, non sincronizzata e fuori da backup ed export.
- Dati inviati: i due indirizzi (testo e coordinate), solo quando si preme il pulsante. L'app mostra come il servizio li ha interpretati.
- Nessuna migrazione.

Non verificato con una chiave vera: formato delle risposte provato solo con un servizio finto.
