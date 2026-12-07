# ADR 0031: export in Excel, PDF e ICS e ripristino selettivo

Stato: accettato (2026-12-07). Perimetro deciso da Matteo il 2026-12-01 (S13); le scelte sotto sono tecniche e prese in esecuzione, su sua richiesta di procedere con il codice.

## Export

- Excel, PDF e ICS scritti a mano, senza librerie: .xlsx è uno ZIP di XML (si riusa `ZipWriter`), il PDF è solo testo con Helvetica, l'ICS segue RFC 5545.
- Excel ha gli stessi dati del CSV, un foglio per tabella; i testi non sono mai formule. Il PDF è una lista leggibile senza id e colonne tecniche, con i nomi dei campi come nel database; i caratteri fuori dal latino occidentale diventano "?".
- L'ICS contiene gli eventi interni. Le ore usano `TZID` con il nome IANA, senza blocco `VTIMEZONE`.

## Ripristino selettivo

| Alternativa | Pro | Contro |
|---|---|---|
| Sostituire le tabelle scelte | Torna esattamente com'era | Cancella lavoro recente e rompe i collegamenti con le altre parti |
| **Recuperare senza cancellare** (scelta) | Non perde nulla; i collegamenti restano validi | Gli elementi creati dopo il backup restano |

- Per aree (attività, progetti, calendario e così via). Gli elementi mancanti tornano; quelli cambiati riprendono la versione del backup; con loro tornano i genitori mancanti.
- Ogni riga recuperata è una modifica locale nuova (data attuale, versione maggiore) e va in `sync_outbox`, così vince sugli altri dispositivi.
- Lo storico senza `updated_at` non si sovrascrive. Gli elementi eliminati definitivamente (ADR 0014) restano eliminati. Delle impostazioni tornano solo quelle condivise.
- Prima si salva una copia `PRE_RESTORE`. Il ripristino completo resta com'era.

## Compatibilità

Schema, payload di sync e formato dei backup invariati. I backup vecchi passano dalle migrazioni come nel ripristino completo.
