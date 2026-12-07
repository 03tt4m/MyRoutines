# ADR 0024: Appunti nell'Inbox e suggerimenti locali

Stato: accettato (2026-12-07, unito su `main` da Matteo); proposto (2026-12-06, Claude). Matteo ha delegato le scelte di dettaglio; diventa accettato con il suo ok al merge della PR.

Completa la spec §2 (Inbox universale: idee, note, link, riferimenti; suggerimenti di tipo, titolo, data, scadenza, priorità, categoria, tag, progetto, contesto e durata).

## 1. Appunti

- Nuova tabella sincronizzata `note_item` (id UUID v7, eliminazione logica) con tipo `IDEA`, `NOTE`, `LINK` o `REFERENCE`, titolo, testo, indirizzo, la voce dell'Inbox da cui viene. Vive nel modulo attività, accanto all'Inbox ([ADR 0002](0002-modules.md)): nessun modulo nuovo.
- "Trasforma in" ha quattro voci in più. La voce dell'Inbox risulta convertita (`converted_type` = il tipo, `converted_id` = l'appunto) e l'appunto conserva il testo scritto. Annulla elimina l'appunto e riapre la voce.
- Gli appunti si vedono e si modificano in una scheda **Appunti** dell'Inbox, con filtro per tipo. Si possono eliminare (con Annulla) e, per i link, aprire. Un appunto non diventa attività da lì: per quello si riscrive nell'Inbox.
- Titolo e testo: per un link l'indirizzo è il primo `http(s)://` del testo e il titolo il resto (o l'indirizzo); per gli altri tipi il titolo è la prima riga senza la parola iniziale (`idea:`, `nota:`, `rif:`) e il testo le righe seguenti.
- Il testo originale dell'Inbox non si perde: la voce resta nello storico dell'Inbox come ogni voce convertita.
- Non si tocca `ConversionType` di `shared/core`: descrive i moduli con un editor proprio.

## 2. Suggerimenti locali

Solo regole del dispositivo, nessuna IA, nessuna rete. Si aggiungono a data, ora e progetto già presenti; ogni proposta si applica con un tocco e si può ignorare.

| Cosa | Regola |
|---|---|
| Link | un indirizzo `http(s)://` nel testo |
| Idea, Nota, Riferimento | parola iniziale `idea`, `nota` o `appunto`, `rif` o `riferimento`, seguita da due punti o trattino (per `rif` anche dal punto) |
| Priorità | `urgente`, `importante`, `subito`: alta; `quando puoi`, `senza fretta`: bassa |
| Durata | `per`, `da` o `circa` seguiti da minuti, ore, `un'ora` o `mezz'ora` |
| Categoria | il nome di una categoria nel testo |
| Tag | `#nome` di un tag che esiste già |
| Posto | frasi come `a casa`, `in palestra`, `in biblioteca`, `al computer`, `al telefono`, `online` |

Per un'attività le proposte entrano nella creazione (priorità, stima, categoria, posto, tag); per un appunto la proposta è il tipo.

## Schema e compatibilità

- `41.sqm` (database 42): tabella `note_item`. Solo una tabella nuova.
- Payload di sync `note_item` versione 1. Un dispositivo non aggiornato ignora la voce; una voce convertita in un appunto compare lì come convertita in un tipo che non conosce, quindi non torna nell'Inbox.
