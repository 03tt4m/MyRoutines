# ADR 0033: audio personale e volume del timer

Stato: accettato (2026-12-07). Funzione chiesta da Matteo (spec §6); le scelte sotto sono tecniche e completano l'ADR 0027.

## Decisioni

- Un solo file personale e un solo volume per dispositivo, in Impostazioni > Audio del timer. Il file non entra in sync né in backup. Un file per preset richiederebbe di sincronizzare file: rimandato.
- Il volume è una quota (10-100%) di quello di sistema. Il silenzio resta il profilo "Silenzioso".
- Il file sostituisce il suono dei profili che suonano; vibrazione e silenzio restano come nel profilo. Massimo 5 MB, si sentono al più 8 secondi.
- Android: un canale di notifica non cambia suono né volume, quindi con file o volume ridotto il canale è muto e suona l'app, sul flusso delle notifiche (sveglia per il profilo "Deciso"). Con le impostazioni predefinite tutto resta com'era.
- Windows: formati letti da Java (WAV, AIFF, AU), senza librerie nuove. Il volume vale anche per il segnale sintetizzato del timer.
- Il suono ambientale resta fuori.

## Compatibilità

Schema, sync e backup invariati. Due canali di notifica nuovi su Android.
