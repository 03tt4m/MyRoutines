
## Installazione e aggiornamento

- Android: scarica l'APK e aprilo; sopra una versione già installata si aggiorna senza perdere i dati. Serve Android 15 o successivo. Prima di aggiornare, esegui un backup da Impostazioni, Backup.
- Windows: esegui l'MSI (Windows 10 o successivo); aggiorna sul posto e conserva i dati. In alternativa decomprimi lo zip portatile.
- Windows può mostrare l'avviso SmartScreen: l'installer non è firmato (nessun certificato a pagamento). Scegli "Maggiori informazioni", poi "Esegui comunque".
- Le somme di controllo sono nei file `.sha256` e `SHA256SUMS-windows.txt`.

## Se qualcosa va storto

- Il database si aggiorna da solo al primo avvio, dopo una copia automatica. Se l'app non parte o i dati sono sbagliati, reinstalla la versione precedente da questa pagina e ripristina il backup (Impostazioni, Backup).
- Prove manuali ancora da fare: `docs/QA-manuale.md`; copertura delle funzioni: `docs/requirements/implementation-map-v0.3.md`.
