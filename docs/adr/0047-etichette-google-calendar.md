# ADR 0047: etichette personalizzate di Google Calendar

Stato: accettato (2026-12-10, Matteo). Implementata la prima parte (etichette per calendario, selettore, tabella nelle impostazioni).

## Contesto

Matteo usa più calendari con significati diversi e vuole chiamare i colori con le proprie categorie ("Scadenze") e sceglierle quando crea un evento. Dal 2026-07 le API di Google Calendar offrono etichette per calendario (`labelProperties.eventLabels`: id, nome fino a 50 caratteri, colore libero, fino a 200) e il campo `eventLabelId` sugli eventi, che sostituisce `colorId`.

## Decisione

- Le etichette stanno su Google. L'app ne tiene una copia locale (`google_label`, `61.sqm`), fuori da sync e backup come il resto della cache di Calendar.
- Si leggono con `calendars.get` per i calendari mostrati di cui si è proprietari o redattori; si scrivono (solo proprietari) con `calendars.get` seguito da `calendars.update` della risorsa intera, perché l'aggiornamento sostituisce tutto.
- Nuovo permesso `calendar.calendars`. Chi aveva già collegato Calendar deve ricollegarlo; finché non lo fa il resto della sincronizzazione continua e le etichette non compaiono.
- `google_event.label_id`: NULL nessuna etichetta, stringa vuota etichetta da togliere, altrimenti l'id. Le scritture con `eventLabelId` dichiarano `eventLabelVersion=1`.
- Nell'editor dell'evento Google il selettore mostra le etichette del calendario, se ne ha; altrimenti gli undici colori di prima.

## Conseguenze e limiti

- La disponibilità sugli account personali non è documentata da Google: si verifica con la prova sull'account di Matteo. Se Google rifiuta, il salvataggio dice che non è riuscito e restano i colori di prima.
- Restano per la seconda parte: legare le etichette ai progetti (più progetti per etichetta) e assorbire la pagina "Colori degli eventi" (nomi e categorie dei colorId).

## Aggiunta 2026-12-10: progetti accanto alle etichette
Una etichetta può avere più progetti; un progetto ha al massimo un'etichetta per calendario (impostazione condivisa, per id Google del calendario). Prendono l'etichetta le copie su Google di eventi e attività del progetto in quel calendario (vince sul colore della categoria; il colore dei viaggi resta) e gli eventi Google collegati al progetto che **non hanno già un colore**: un colore scelto a mano non viene mai sostituito. Gli eventi con invitati o non modificabili non si toccano.
