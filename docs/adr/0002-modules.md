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
- Il codice specifico di piattaforma sta in `androidMain`/`desktopMain`. Diventa un modulo a sé solo se è grande (widget, tray).
- Ogni dato ha un UUID v7 stabile. Le modifiche da sincronizzare entrano nella `sync_outbox` nella stessa transazione.

## Alternative scartate

I 25+ moduli suggeriti dalla spec §16: troppi per lo stato attuale. La build sarebbe più lenta e i confini non porterebbero vantaggi. La spec stessa chiede di non dividere troppo.
