# ADR 0036: Criteri di completamento e varianti delle routine

Stato: accettato (2026-12-07, unito su `main` da Matteo); proposto (2026-12-07, Claude). Matteo ha chiesto di fare tutti i punti rimandati; diventa accettato con il suo ok al merge della PR.

## Criteri di completamento

- I criteri sono quattro (passi, tempo, quantità, risultato) e se ne scelgono quanti si vuole: servono tutti, oppure ne basta uno. Nessun criterio vale "quando la termino". Niente gruppi annidati: sproporzionati per una routine.
- Quantità (intera, con unità libera) e risultato (sì o no) si dichiarano quando si termina. La quantità va anche nel Registro attività.
- In `routine.completion` le quattro regole di prima tengono il loro nome; le combinazioni nuove si scrivono `ALL:...` o `ANY:...`.

## Varianti personalizzate

- Fino a quattro per routine, oltre a Breve, Standard e Completa: quattro posti fissi (bit 8-64 di `routine_step.variants`), con il nome in `routine.variant_names`. Un elenco libero avrebbe chiesto una tabella in più e un nuovo modo di legare i passi.
- Si scelgono all'avvio e durante l'esecuzione. La variante di solito resta una delle tre comuni, perché Planner e copia su Google Calendar lavorano su quelle.
- Nelle copie collegate i nomi seguono i passi.

## Compatibilità

- `44.sqm` (database 45): solo colonne nuove. Payload di sync delle routine: versione 5.
- Un'app non aggiornata legge una combinazione nuova come "passi obbligatori" e una variante personalizzata come Standard; se salva quella routine, i passi perdono l'appartenenza alle varianti personalizzate. Conviene aggiornare tutti i dispositivi prima di usarle.
