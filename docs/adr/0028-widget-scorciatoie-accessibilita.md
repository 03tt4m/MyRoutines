# ADR 0028: Widget configurabili, scorciatoie personalizzate, accessibilità

Stato: accettato (2026-12-07): Matteo ha scelto la funzione; i dettagli li ha scelti Claude dentro la spec (widget, riquadri, scorciatoie e accessibilità). Da confermare con le prove di QA-manuale.

## Problema

La spec chiede widget e riquadri configurabili, scorciatoie statiche, dinamiche e create dall'utente, e un'interfaccia usabile con lettore di schermo, tastiera e bersagli di tocco adeguati. Dopo la PR 218 c'erano i widget senza opzioni, solo scorciatoie statiche e dinamiche, e diverse righe cliccabili senza ruolo.

## Decisione

### Widget e riquadro Focus

- Opzioni per singolo widget, scelte in una finestra di configurazione (`configuration_optional` e `reconfigurable`: il widget si aggiunge subito con i valori di sempre e si cambia tenendo premuto).
  - Oggi: tutto, solo in ritardo, senza quelle in ritardo.
  - In arrivo: oggi, 3 giorni, 7 giorni.
  - Routine di oggi: mostrare anche quelle già fatte.
  - Timer: quale preset avvia il pulsante Focus (di serie l'ultimo usato).
  - Annota: nessuna opzione.
- Il riquadro Focus ha la stessa scelta del preset (pressione lunga sul riquadro).
- Le scelte restano sul dispositivo (`SharedPreferences`): descrivono la schermata di quel telefono, non vanno in sync né in backup. Togliendo il widget si cancellano.

### Scorciatoie create dall'utente

- Si creano da Impostazioni > Scorciatoie (solo Android) o dall'elenco di widget e scorciatoie del launcher.
- Azioni: avvia un preset (Pomodoro o Intervalli), avvia un countdown, avvia o metti in pausa il cronometro, annota, apri Attività, Routine o Calendario. Il nome è libero.
- L'app chiede al launcher di fissarle (`requestPinShortcut`): non serve salvarle, le gestisce il sistema.

### Accessibilità

- Ogni elemento cliccabile dichiara un ruolo; le righe di testo cliccabili hanno un'altezza minima di 48 dp. Nelle griglie dense del calendario si aggiunge solo il ruolo, perché l'altezza segue la durata.
- Un test fa fallire `desktopTest` se compare un `clickable` senza ruolo.
- Ordine del focus: segue l'ordine del layout; non si forza senza una prova che sia sbagliato.

## Alternative scartate

- Opzioni dei widget nel database sincronizzato: un widget non esiste sugli altri dispositivi.
- Un elenco interno delle scorciatoie create: duplicherebbe quello del launcher, che l'app comunque non può modificare.
- Widget con Glance: sarebbe una dipendenza nuova e una riscrittura di cinque widget che funzionano.

## Fuori da questa PR

Preset "completo" della mini finestra Windows, condivisione di file verso l'Inbox, configurazione dei riquadri Timer, Attività, Annota e Sincronizza (non hanno nulla da scegliere), verifiche con TalkBack e Narrator (prove manuali).

## Compatibilità

Nessuno schema, payload di sync o backup cambia. I widget già presenti si comportano come prima finché non si configurano.
