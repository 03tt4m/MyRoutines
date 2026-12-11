# ADR 0051: luoghi dagli eventi di Google Calendar

Stato: proposto (2026-12-11, Claude), su richiesta di Matteo dello stesso giorno ("i luoghi inseriti da GCal devono essere convertiti in luoghi nell'app"). Diventa accettato con il suo ok al merge. Estende l'ADR 0050.

- Dopo ogni sincronizzazione del calendario riuscita, l'app guarda il campo luogo degli eventi Google ancora da venire, solo dei calendari scelti e con dettagli completi. Link e testi sotto i 3 caratteri non contano. Un testo che è già un luogo salvato (nome o indirizzo) non si cerca.
- Il testo si cerca con il servizio dell'ADR 0050. Si accetta un risultato solo se è sicuro: ha via e comune, e il testo nomina quella via o quell'attività senza dubbi sulla sede.
- Stesso indirizzo di un luogo salvato: si riusa quello. Altrimenti si crea un luogo (nome dell'attività se il testo inizia con quello, altrimenti il testo intero). Nessun luogo senza indirizzo.
- Altrimenti il testo finisce in Luoghi, tra quelli da completare a mano o da ignorare.
- La corrispondenza testo, luogo sta nella tabella `place_alias` (database 63). È locale al dispositivo, come la cache di Google: niente sync né backup. I luoghi creati si sincronizzano come gli altri.
- In Calendario, Oggi e Planner l'evento mostra il nome del luogo e conta per i tragitti. Su Google il testo non cambia; la pagina dell'evento mostra quello originale.
- Quota: al massimo 40 testi nuovi nelle 24 ore per dispositivo (la fascia gratuita di Places è 5.000 al mese); dopo un rifiuto o una mancata risposta si ferma per 6 ore. Un testo già cercato non si richiede più.

## Limiti

- Con due dispositivi collegati allo stesso Google, se entrambi leggono un evento nuovo prima che la sincronizzazione porti il luogo, possono nascere due luoghi uguali: uno si elimina a mano.
- Un luogo creato e poi eliminato non si ricrea.
- Vale il limite delle condizioni di Google sulla conservazione dei risultati, già descritto nell'ADR 0050: qui il salvataggio è automatico.
- Non provato con una chiave vera.
