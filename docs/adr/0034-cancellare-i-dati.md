# ADR 0034: cancellare i dati nel cloud e ricominciare

Stato: accettato (2026-12-07). Richiesta di Matteo: pulsante con doppia conferma, backup automatico prima, Google Calendar e Google Tasks mai toccati, utile anche per ricominciare da zero.

## Decisioni

- In Impostazioni > Privacy due scelte indipendenti: "Cancella i dati nel cloud" (serve l'accesso) e "Azzera questo dispositivo". Conferma in due passi, il secondo scrivendo una parola.
- Prima si salva una copia `PRE_RESTORE`; se non riesce non si cancella niente.
- Cloud: si cancellano i documenti delle righe e l'elenco dei dispositivi. Le sessioni revocate restano revocate. I backup su Drive restano. La cancellazione usa le quote gratuite (una scrittura per riga).
- Resta un solo documento `cloud_reset`. Un dispositivo che aveva già sincronizzato lo vede, si scollega **senza perdere i suoi dati** e lo dice; se rientra, li ricarica. Cancellarli da lontano senza conferma è stato scartato.
- Dispositivo: si svuotano le tabelle senza registrare modifiche, quindi non parte niente verso nessun servizio. Restano le scelte del dispositivo (aspetto, lingua, blocco, Windows, volume del timer) e i file di backup. Calendar e Tasks vengono scollegati prima.

## Limiti

- Le versioni precedenti dell'app non riconoscono l'avviso e ricaricherebbero i dati: aggiornare tutti i dispositivi prima di cancellare.
- Le copie di eventi create dall'app in Google Calendar restano lì; ricollegando e ripristinando il backup potrebbero comparire doppie.

## Compatibilità

Schema, formato dei backup e regole Firestore invariati.
