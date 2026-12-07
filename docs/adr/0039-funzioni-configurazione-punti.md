# ADR 0039: Aree disattivabili, file delle impostazioni, precedenze e punti

Stato: accettato (2026-12-07, unito su `main` da Matteo); proposto (2026-12-07, Claude). Diventa accettato con l'ok di Matteo al merge della PR.

## Aree disattivabili (spec §12)

Impostazioni > Funzioni spegne Planner (con Settimana e Revisione), Progetti, Obiettivi, Calendario, Timer, Routine, Statistiche, Checklist e Luoghi. L'area esce da menu, barre e comandi; i dati, i promemoria e i riquadri in Oggi restano. Scelta condivisa tra i dispositivi (`features.off`). Il ciclo di vita delle funzioni (sperimentale, deprecata) non serve a un utente solo.

## File delle impostazioni

Un JSON con versione e le chiavi dichiarate dall'app in `SettingKeys`; l'importazione scrive solo quelle. Il blocco dell'app resta fuori. Non contiene dati né credenziali.

## Precedenze

La spec chiede globale, dispositivo, modulo, categoria, progetto, elemento. Le impostazioni per dispositivo e per modulo esistono già. Si aggiunge il livello progetto dove ha un senso concreto oggi: cosa succede alle sotto-attività quando si completa un'attività (`tasks.parent_completion.projects`). Vince la scelta del progetto. Altri livelli si aggiungono quando serve davvero, senza un motore generico.

## Punti

Spenti all'inizio (decisione di Matteo: sobri e calcolati sul dispositivo). Attività completata 10, routine completata 15 e in parte 5, 5 ogni 25 minuti di Focus; il livello n parte da 100·(n−1)². In Statistiche una riga con livello, punti e giorni di fila. Nulla si salva e nulla si perde saltando un giorno.

## Compatibilità

Nessuna migrazione. Le chiavi nuove sono ignorate dalle versioni precedenti.
