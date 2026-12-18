# ADR 0045: livelli di automazione del Planner

Stato: accettato (2026-12-07, unito su `main` da Matteo con la #253); proposto (2026-12-07, Claude). Estende l'[ADR 0017](0017-planner-ai-automation.md), parte senza IA.

## Decisione

Quattro livelli, per dispositivo: Manuale, Assistito (il vecchio "proponi ogni mattina"), Semiautomatico (scrive il piano di oggi se tutto ci sta, altrimenti lo propone), Automatico (lo scrive sempre).

Limiti (E2): agisce alla prima apertura del Planner nella giornata, solo se non ci sono già blocchi del Planner per oggi; aggiunge solo blocchi del Planner, non sposta attività, scadenze o eventi; c'è Annulla. La ripianificazione dei ritardi resta una proposta.

## Cosa non c'è

Un livello diverso per categoria, progetto o attività (spec §7): le singole attività si possono già escludere dalla proposta del giorno. L'esecuzione ad app chiusa.

## Compatibilità

Nuova impostazione del dispositivo `planner.automation`; senza, vale il vecchio interruttore. Nessun cambio di schema o sync.

Aggiornamento 2026-12-10 (richiesta di Matteo): solo il livello Automatico riscrive anche i blocchi già applicati del giorno mostrato quando la proposta cambia. Manuale, Assistito e Semiautomatico non modificano mai blocchi già scritti.
