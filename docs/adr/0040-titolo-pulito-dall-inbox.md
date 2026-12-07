# ADR 0040: Titolo ricavato da una frase libera

Stato: accettato (2026-12-07, unito su `main` da Matteo); proposto (2026-12-07, Claude). Diventa accettato con l'ok di Matteo al merge della PR. Estende l'[ADR 0024](0024-inbox-appunti-e-suggerimenti.md).

- Quando si applica la proposta di una voce dell'Inbox, ciò che diventa un campo (giorno, ora per gli eventi, durata, urgenza, luogo, tag esistenti) esce dal titolo.
- Nomi di progetti e categorie e la parola "importante" restano: fanno parte della frase.
- Se non resta nulla si tiene il testo intero. Il testo originale resta nella voce dell'Inbox.
- Con "Trasforma in" scelto a mano non cambia niente.
- Solo regole sul dispositivo, in italiano come le proposte. Nessuna migrazione.
