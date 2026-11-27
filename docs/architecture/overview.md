# Architettura

Flusso: UI (Compose) → ViewModel (StateFlow) → use case → repository → SQLDelight / sync / adapter.

- Local-first: ogni modifica si salva subito in SQLite. La sync legge la `sync_outbox` (spec §17).
- Il dominio non dipende da UI, piattaforma o SDK esterni (SOLID, Dependency Inversion).
- Due stili grafici, un solo codice: `PlatformStyle.DESKTOP` ("Cruscotto") e `PlatformStyle.MOBILE`. Vedi `shared/designsystem`.
- Dati desktop in `%APPDATA%\MyRoutines`. Si può spostare con `-Dmyroutines.dataDir=...`.

Baseline di prodotto: `docs/requirements/spec_v0.3.md`. Stato e copertura: `docs/STATO.md` e `docs/requirements/implementation-map-v0.3.md`. Decisioni: `docs/adr/`.
