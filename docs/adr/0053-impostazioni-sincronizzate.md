# 0053. Le impostazioni viaggiano tra i dispositivi, salvo quelle della macchina

Data: 2026-12-11. Stato: accettata (richiesta di Matteo: le impostazioni si sincronizzano; accettata con il merge #342, che conferma anche le esclusioni).

## Contesto

Viaggiavano solo le chiavi dichiarate con ambito condiviso. Quelle scritte dalle funzioni, spesso una per giorno o per colore, restavano sul dispositivo.

## Decisione

- Sono condivise le chiavi dichiarate condivise e le famiglie per prefisso (`SettingKeys.sharedPrefixes`), meno quelle in `SettingKeys.deviceOnly`.
- Restano sul dispositivo: lingua, blocco dell'app, Windows, sincronizzazione, suoni del timer, promemoria attivi e notifica di partenza, account collegati, viste di Calendario e Attività, eventi Google tolti solo dall'app.
- L'aspetto diventa condiviso, densità e dimensione del testo comprese.
- Stesso canale e stesso conflitto di prima (vince l'ultima modifica). Un solo ripasso completo per dispositivo porta nel cloud i valori mai inviati: una lettura di tutti i documenti, dentro il piano Spark.

## Conseguenze

- Una chiave nuova sotto un prefisso condiviso viaggia da sola: se riguarda la macchina va aggiunta a `deviceOnly`.
- Al primo aggiornamento, se due dispositivi hanno valori diversi, vince il più recente.
