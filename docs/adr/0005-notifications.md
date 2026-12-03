# ADR 0005: Promemoria e centro notifiche

Stato: accettato (2026-11-26)

Nota sul numero: 0005 è usato anche da `0005-windows-integration.md`. I due file non sono stati rinumerati per non rompere i riferimenti; citarli con il nome per intero.

## Decisione

- Modulo condiviso `shared/notifications`, non un modulo feature: promemoria, motore, centro notifiche e consegna di piattaforma. I moduli feature dipendono da lui come da `shared/database`, e lui non dipende da nessuna feature (ADR 0002).
- Ogni feature implementa `ReminderSource` per i suoi elementi (attività, eventi, routine) e lo registra in Koin con `bind ReminderSource::class`. Il motore chiede alle sorgenti quando cadono le scadenze, gli inizi e le occorrenze delle serie, senza conoscere tabelle o regole di ricorrenza. Completare un'attività da una notifica passa dalla sorgente.
- Tabelle (DB 11, `10.sqm`): `reminder` e `quiet_period` sono sincronizzate (UUID v7, soft delete, outbox); `notification_entry` è lo storico del dispositivo, non sincronizzato: ogni dispositivo consegna i suoi promemoria. Le preferenze (attivi, ora predefinita, rinvio, promemoria predefinito degli eventi) stanno in `app_setting`, quindi per dispositivo.
- Un promemoria è un anticipo in minuti rispetto a un'ancora (`DUE`, `PLANNED`, `START`). Le ancore senza orario (scadenze, eventi di tutto il giorno, routine senza ora) usano `at_minute` o l'ora predefinita: "il giorno prima alle 9:00". Anticipo massimo una settimana.
- Il motore lavora a passate: consegna ciò che è scaduto dall'ultima passata (al massimo un giorno indietro) e dice quando serve la prossima. La chiave `reminder id@istante` è unica nello storico, quindi due passate contemporanee (allarme e supervisore) non duplicano. La prima passata in assoluto non recupera il passato.
- Android: un solo allarme esatto (`USE_EXACT_ALARM`, già concesso per il timer) per la prossima passata, rimesso dopo riavvio, aggiornamento e cambio di ora o fuso. Due canali: con suono e senza suono. Windows: il processo resta nella tray, basta l'attesa del supervisore; toast dalla tray e un suono, azioni nel centro.
- Ore di silenzio: in fascia i promemoria arrivano senza suono, tranne gli importanti. Anche i promemoria in ritardo di oltre 15 minuti arrivano senza suono.
- Storico tenuto 60 giorni.

## Rimandato

Motore di regole (trigger, condizioni, azioni), ripetizione ed escalation, profili e integrazione con il Non disturbare del sistema, gerarchia di configurazione per modulo, categoria e progetto, promemoria per obiettivi e Planner, azioni dirette dai toast di Windows.
