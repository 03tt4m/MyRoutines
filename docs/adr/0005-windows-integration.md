# ADR 0005: Integrazione Windows (scorciatoie globali, avvio, mini finestra)

Stato: accettato (2026-11-26)

Nota sul numero: 0005 è usato anche da `0005-notifications.md` per un errore di numerazione. I due file restano così per non rompere i riferimenti già presenti. Il numero 0016 è riservato a Google Tasks (`docs/PIANO.md`).

## Decisione

- Scorciatoie globali con `RegisterHotKey` di `user32.dll`, chiamata tramite JNA (`net.java.dev.jna:jna`, Apache-2.0/LGPL, solo in `apps/desktop`). Approvata da Matteo il 2026-11-26. Se user32 non si carica, l'app funziona senza scorciatoie e le impostazioni lo dicono.
- `RegisterHotKey` fallisce se un altro programma ha già la combinazione: è il rilevamento dei conflitti con il sistema. I conflitti tra azioni di MyRoutines si bloccano in `ShortcutBindings.assign`.
- Modello, validazione e impostazioni stanno in `shared/app` (`app/windows`, scope DEVICE, nessuna migrazione). La logica di registrazione (`HotkeyManager`) è in `desktopMain` dietro `HotkeyBackend`, quindi testabile con un finto backend. JNA resta in un solo file (`Win32HotkeyBackend`).
- Una combinazione valida ha Ctrl, Alt o Win più lettera, cifra, F1-F12 o Spazio.
- Avvio con il sistema: voce `HKCU\...\Run` scritta con `reg.exe` (niente JNA, niente admin). Solo l'app installata (`jpackage.app-path`) si registra. "Solo nel tray" aggiunge `--tray`.
- Chiusura: tray (predefinito) o esci. Il caso "background senza icona" della spec §23 non è previsto: senza icona l'app non sarebbe raggiungibile.
- Mini finestra (annota, timer): finestra senza bordo, sempre sopra, si chiude con Esc o perdendo il focus. Disattivabile: allora le scorciatoie portano alla finestra principale.
- Android non vede nulla di questo: `WindowsIntegration` è nullo e la sezione Windows non compare.
