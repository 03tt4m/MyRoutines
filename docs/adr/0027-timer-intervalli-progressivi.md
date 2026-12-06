# ADR 0027: Timer a intervalli e progressivi, profili audio

Stato: accettato (2026-12-07): Matteo ha scelto la funzione (2026-12-06) e lasciato le scelte di dettaglio a Claude, dentro la spec §6. Restano da confermare con le prove di QA-manuale §4.8.

## Problema

La spec §6 elenca tra i tipi di timer "intervalli" e "progressivo", e tra i suoni "profili, importazione di audio personale, per preset e modalità, volume, vibrazione, silenzio". Oggi ci sono solo cronometro, countdown e Pomodoro. La spec non dice cosa siano intervalli e progressivo e nessuna decisione precedente li definisce: le definizioni qui sotto sono scelte di prodotto di Claude, da correggere se non corrispondono all'idea di Matteo.

## Definizioni

- **Intervalli:** `giri` ripetizioni di lavoro e riposo di durata fissa (per esempio 40 s di lavoro e 20 s di riposo per 8 giri). Il riposo c'è tra i giri, non dopo l'ultimo.
- **Progressivo:** come gli intervalli, ma il lavoro del primo giro dura `lavoro` e ogni giro dopo dura `incremento` in più (60 s, poi 90 s, poi 120 s, con riposo fisso). Serve per allenamenti o sessioni che crescono.
- **Profilo audio:** come l'app avvisa (suono, vibrazione, silenzio) a ogni cambio di fase e alla fine.

## Alternative per il modello

### A. Una sessione per fase, come il Pomodoro

Ogni lavoro e ogni riposo è una riga `timer_session` collegata da `series_id`, e `settle()` avvia la fase dopo.

- Contro: con fasi da 20 secondi un allenamento scrive decine di righe e di voci del registro, la sync le manda tutte, e ogni passaggio richiede una scrittura nel database proprio quando l'app può essere in background. Su due dispositivi vale la regola delle fasi automatiche di ADR 0009, ma moltiplicata per ogni fase.

### B. Una sola sessione con uno schema (scelta)

La sessione resta una: il tempo trascorso viene dagli eventi (ADR 0009, `TimerMath`) e la fase corrente si ricava dal tempo trascorso e dallo schema. Una pausa ferma lo schema, un riavvio lo ritrova uguale, due dispositivi calcolano la stessa fase senza scrivere nulla.

- A favore: nessuna scrittura per fase; una sola voce nel registro con la durata totale; pausa, interruzioni, correzione e recupero valgono come per gli altri timer.
- Contro: la fase non è un dato salvato, quindi non si può "saltare" una fase (si ferma e si riavvia). Accettato: lo schema serve ad allenarsi, non a un flusso da gestire a mano.

## Decisione

B.

- **`IntervalPlan`** (dominio): `lavoro`, `riposo`, `giri`, `incremento` in secondi. Un incremento maggiore di zero è il progressivo. Si salva come testo `lavoro,riposo,giri,incremento` (nessuna dipendenza nuova). Limiti: lavoro da 5 s a 2 ore, riposo da 0 a 1 ora, 1-60 giri, incremento da 0 a 30 minuti, durata totale al massimo 12 ore. Il riposo a zero toglie le fasi di riposo.
- **`TimerKind`:** `INTERVALS` e `PROGRESSIVE`. Finiscono da soli al termine dello schema (`autoEnd`), producono una voce di registro (`logsActivity`) e non fanno parte di una serie Pomodoro.
- **`timer_session`:** colonne `plan` (testo, vuoto per gli altri tipi) e `sound_profile`. Lo schema è copiato dal preset all'avvio come `auto_end` e `auto_next`: modificare il preset non cambia un timer già partito. `target_ms` è la durata totale dello schema, così `settle()`, il recupero e il registro non cambiano.
- **Tempo restante:** per queste sessioni `remainingAt` è il tempo che manca alla fine della fase corrente, quindi tutte le schermate che mostrano il conto alla rovescia (scheda, Focus, mini timer, widget) lo mostrano senza altre modifiche. La barra di avanzamento resta quella dell'intero schema.
- **Avvisi:** a ogni cambio di fase e alla fine. Su Android un solo allarme esatto alla volta: quello della prossima fase, riprogrammato dopo ogni avviso (come oggi per il traguardo). Su Windows il processo nella tray attende i punti successivi. Gli avvisi di cambio fase sostituiscono il precedente e non vanno nel centro notifiche (sarebbero decine); entra solo l'avviso di fine.
- **Preset:** `timer_preset` guadagna `plan` e `sound_profile`. Un preset con `plan` vuoto è un Pomodoro come prima; con `plan` è di intervalli (incremento zero) o progressivo. Tre preset di serie con ID fissi, creati sui dispositivi che non li hanno: Intervalli 40/20 (8 giri), Tabata (20 s e 10 s, 8 giri) e Progressivo (60 s più 30 s a giro, riposo 30 s, 5 giri). Non si può eliminare l'ultimo preset Pomodoro; quelli a schema si possono eliminare tutti.
- **Profili audio:** `SoundProfile` con cinque valori: Standard (suono e vibrazione), Delicato (solo suono), Deciso (suono da sveglia e vibrazione lunga), Solo vibrazione, Silenzioso. Si sceglie nel preset (Pomodoro e schemi) e, per il countdown, nella scheda di avvio. Si copia nella sessione all'avvio. Su Android ogni profilo è un canale di notifica (il suono di un canale non cambia dopo la creazione); su Windows il segnale è sintetizzato come oggi, in tre varianti, senza file audio.

## Fuori da questa PR

- **Audio personale importato:** serve un selettore di file, un archivio dei file e la sync dei file; la spec lo chiede ma lo rimandiamo, con il suono ambientale (già "facoltativo/futuro" nella spec).
- **Volume:** sia Android sia Windows usano il volume di sistema; un volume proprio dell'app non è previsto.
- **Quantità e obiettivi di tempo** (altri tipi della §6): restano da fare.

## Compatibilità

- Database: migrazione `43.sqm` (database 44), solo colonne nuove con valori predefiniti. Nessun dato esistente cambia.
- Sync: il payload di sessioni e preset guadagna campi con valore predefinito, versione dei payload 3. Una versione che li ignora li conserva con `SyncExtraStore` (ADR 0021); una più vecchia mostra la sessione come cronometro e perde i campi nuovi se la riscrive. Come per ogni colonna aggiunta, conviene aggiornare tutti i dispositivi.
- Backup: la colonna è nel database, il backup la include (ADR 0004).
- Android: nuovi canali di notifica creati al primo avviso; il canale esistente `timer_alerts` resta quello di Standard, quindi le scelte dell'utente nelle impostazioni di sistema sopravvivono.

## Verifiche

`IntervalPlanTest` (fasi, confini, riposo a zero, un solo giro, progressivo, testo malformato), `TimerSessionPlanTest` (tempo restante di fase, punti di avviso con pausa), test di repository (avvio con schema, fine al termine, preset di serie, eliminazione) e di migrazione. Prove manuali in QA-manuale §4.8: avvisi reali su Android (Doze, canali) e su Windows.
