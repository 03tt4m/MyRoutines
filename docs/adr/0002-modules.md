# ADR 0002: Struttura dei moduli

Stato: accettato (2026-11-25)

## Decisione

```text
apps/android          avvio Android, Activity, DI di piattaforma
apps/desktop          avvio Windows, finestra, percorsi dati
shared/core           ID (UUID v7), errori tipizzati, logging, dispatcher, interfacce di storage
shared/database       schema SQLDelight, driver, migrazioni, outbox della sync
shared/designsystem   tema dalle linee guida MyBudget, componenti base
shared/app            shell di navigazione, impostazioni di aspetto, wiring dei moduli
shared/feature/*      un modulo per area funzionale (dallo step 2)
build-logic           convention plugin Gradle e versioning
```

Regole:
- Un modulo feature contiene domain, data e UI della sua area. Si divide in sottomoduli solo quando cresce.
- Le dipendenze vanno in una direzione: app → feature → database/designsystem → core.
- Un modulo feature non dipende da un altro modulo feature. Se gli servono dati di un'altra area li legge dallo schema condiviso (es. `feature/timer` legge i titoli dei task da `Task.sq`), e la navigazione tra aree passa dalla shell in `shared/app`.
- `feature/timer` contiene timer e Activity Ledger. Il ledger diventa un modulo a sé quando lo useranno anche routine e obiettivi.
- Il codice specifico di piattaforma sta in `androidMain`/`desktopMain`. Diventa un modulo a sé solo se è grande (widget, tray).
- Ogni dato ha un UUID v7 stabile. Le modifiche da sincronizzare entrano nella `sync_outbox` nella stessa transazione.

## Alternative scartate

I 25+ moduli suggeriti dalla spec §16: troppi per lo stato attuale. La build sarebbe più lenta e i confini non porterebbero vantaggi. La spec stessa chiede di non dividere troppo.
