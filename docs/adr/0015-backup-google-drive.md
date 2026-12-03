# ADR 0015: Backup su Google Drive

Stato: accettato (2026-12-03, coerente con il codice su main dalla PR #147, salvo la frequenza della copia automatica, corretta sotto)

## Contesto

Il backup (ADR 0004) è locale: copie automatiche nell'app e file JSON salvati a mano. Se il dispositivo si perde, le copie si perdono con lui; la sync non è un backup, perché propaga anche cancellazioni ed errori. Matteo ha chiesto il backup su Google Drive (S13, la mappa di implementazione (`docs/requirements/implementation-map-v0.3.md`)); la spec §20 prevede un backup cloud facoltativo e separato dalla sync.

## Decisione

- **Scope `drive.file`**: l'app vede e tocca solo i file che ha creato lei, non il resto del Drive. Google non lo considera "sensitive", quindi non serve la verifica dell'app.
- **Accesso per dispositivo**, separato da Calendar e dall'account di sync, con lo stesso meccanismo dell'ADR 0008: Play services su Android, flusso loopback con refresh token protetto da DPAPI (`drive.bin`) su Windows. `DesktopGoogleTokens` e `AndroidGoogleTokens` ora prendono l'elenco degli scope; Calendar resta invariato.
- **Contenuto**: lo stesso JSON di "Salva un backup su file" (`BackupService.exportJson`), con checksum e controlli invariati. Il download conserva i byte esatti (`textCall`), quindi il ripristino passa dalla stessa anteprima e conferma di un file.
- **Dove**: cartella `MyRoutines` nella radice del Drive, creata dall'app; un file per copia, `myroutines-<dispositivo>-<data_ora>.json`, con `appProperties.device` = id del dispositivo. Se la cartella viene cancellata a mano, l'app ne crea una nuova.
- **Quando**: "Salva ora su Drive" a mano, e una copia automatica all'avvio dell'app (dopo la copia locale) quando l'ultima ha più di 20 ore (di fatto una al giorno), se il dispositivo è collegato e l'opzione è attiva (predefinita sì). Gli errori della copia automatica sono silenziosi: si riprova all'avvio successivo.
- **Conservazione**: dopo ogni upload restano le ultime 10 copie di quel dispositivo; quelle degli altri dispositivi non si toccano.
- **Ripristino**: elenco dei backup di tutti i dispositivi, dal più recente; scegliendone uno parte il ripristino normale.

## Conseguenze

- Costo zero: la Drive API è gratuita e il volume (un file al giorno per dispositivo) è lontano dalle quote.
- Matteo deve abilitare la **Google Drive API** nel progetto Google Cloud e aggiungere lo scope `drive.file` alla schermata di consenso (`docs/setup-account.md` §3). Finché il progetto è in Testing, il permesso scade dopo 7 giorni come per Calendar.
- I file su Drive non sono cifrati dall'app: sono protetti dall'account Google, come i file salvati a mano. La cifratura dei backup resta da valutare (spec §19).
- Le preferenze di Drive sono impostazioni del dispositivo e non si sincronizzano; un ripristino da backup può riportare quelle del dispositivo che l'ha creato.
- Scollegare revoca il permesso su questo dispositivo e lascia i file su Drive.
