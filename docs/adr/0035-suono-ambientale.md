# ADR 0035: suono ambientale del timer

Stato: accettato (2026-12-07). Funzione chiesta da Matteo (spec §6); le scelte sotto sono tecniche.

## Decisioni

- Tre suoni generati dall'app (rumore bianco, rumore marrone, pioggia), senza file né librerie. Scelta e volume per dispositivo.
- Suona mentre un timer è in corso; si ferma in pausa, nelle pause del Pomodoro e alla fine.
- Android: servizio in primo piano di tipo riproduzione, perché continui a schermo spento. Il sistema permette di avviarlo solo con l'app visibile: un timer avviato da widget resta muto finché non si apre l'app.
- Windows: suona finché il processo vive, anche nel tray.

## Compatibilità

Schema, sync e backup invariati. Due permessi Android nuovi (servizio in primo piano per la riproduzione).
