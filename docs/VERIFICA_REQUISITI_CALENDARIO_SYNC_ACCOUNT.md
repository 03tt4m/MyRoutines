# Verifica requisiti — Calendario, Sync, Account

Data: 28/11/2026, branch `main` (dopo PR #95/#97/#100/#101/#102/#103/#104/#106/#107/#108/#109/#110/#111/#112/#113/#114/#115/#116/#117/#118).
Fonte requisiti: `requirements/spec_v0.3.md` (§8, §17, §18, §C6, §C14). Stato implementato: `STATO.md`.

Legenda: ✅ implementato e testato · ⚠️ parziale/di secondo passo · ❌ mancante.

## 1. Organizzazione calendario (§8, §7, §3)
| Requisito | Stato | Evidenza |
|---|---|---|
| Calendario interno (eventi, tipi, blocchi, buffer, viaggio) | ✅ | step 6, `feature/calendar` |
| Distinzione evento esterno/interno, scadenza, blocco, sessione, attività reale, viaggio, buffer | ✅ | `CalendarEvent`/`EventKind`, `task` date separate |
| Scadenza/blocco/sessione/tempo reale separati; più blocchi per task | ✅ | `calendar_event.task_id`, blocks |
| Occorrenza routine in calendario/planner | ✅ | step 4/5, `RoutineVariant` |
| Conflitti: severità, alternative, conferma configurabile | ✅ | 6b/6c, `TimeConflicts`/`ConflictFinder`/`ConflictConfirmationPolicy` |
| Viste giorno/settimana/mese/agenda/timeline/multi-day | ✅ | step 6/7 |
| Posti e stime di viaggio/mode/buffer | ⚠️ | `DayProfile.TRAVEL` + `Availability.bufferMinutes` (buffer tra blocchi) e luoghi/contesti nel Planner; **stima punto-punto del trasferimento** non implementata: richiede una sorgente di routing (mappe) non disponibile offline → decisione di prodotto rimandata |
| Disponibilità = calendario + regole + eccezioni + profilo + buffer + vincoli | ✅ | `DayPlanner`/`PlannerScoring` |

## 2. Sincronizzazione calendario (§8 Google + §17)
| Requisito | Stato | Evidenza |
|---|---|---|
| Selezione calendari, direzione read/write | ✅ | 22, `writable`/`selected` |
| Incrementale, cache, debounce, batch, dedup, loop prevention | ✅ | `GoogleCalendarSync` (sync token), `google_calendar`/`google_event` |
| Regole modifica evento esterno (read-only/editable/conferma/protetto) | ✅ | 22, `writable`, conferme |
| Risoluzione conflitti (source/timestamp/version/origin/manuale) | ✅ | `ConflictReason`, colonna `conflict`, `setAside` |
| Offline: cache utilizzabile, code locali | ✅ | `google_event` + outbox |
| Timezone/DST/date-only/evento locale/fuso originale | ✅ | `time_zone`, all-day |
| Privacy full/title/freebusy/excluded | ✅ | `SqlGoogleEventRepository`: `PRIVACY_FULL`/`PRIVACY_BUSY` con maschera di titolo/luogo e edit solo se full |
| Cancellazione: locale/esterno, tombstone/recovery | ✅ | `deleted_at`, `resetSyncState` |
| RRULE estese, serie (solo questa/tutta) | ✅ | 22g/22h, `series_rule`/`pending_rule` |
| Copia interno→Google (una via), regole di copia | ✅ | 22e, `google_copy` |
| Sync in background (Android, rete, coda) | ✅ | 22i, `SyncScheduler`/`SyncWorker` |
| Spostamento evento Google tra calendari | ✅ | 22c, `move` |

## 3. Account e cloud (§18, §17)
| Requisito | Stato | Evidenza |
|---|---|---|
| Firebase Auth + Firestore (REST, local-first) | ✅ | step 21, `FirestoreCloudStore`, `SyncEngine` |
| Refresh token / revoca | ✅ | `refreshToken`, `revoke` |
| Device registry, ultima attività/stato, sessione/revoke | ✅ | 21d, elenco dispositivi |
| Revoca blocca sync, comportamento locale configurabile | ✅ | `SyncCoordinator` |
| Quota esaurita sospende cloud (free-only, no Blaze) | ✅ | `CloudException.QuotaExceeded`, test `anExhaustedQuotaIsReportedAsSuch` |
| Nuovo dispositivo: auth, recovery, integrità, backup locale | ✅ | 21, backup |
| Segnale realtime (RTDB/SSE) opzionale | ✅ | 21c, `FirebaseRealtimeSyncSignal` |
| Cloud non disponibile: locale/coda/retry/stato | ✅ | `SyncCoordinator`, outbox |
| Coda persistente (op, payload/version, device, retries, checkpoint) | ✅ | `SyncRows`, `sync_outbox` |

## 4. Esito
- **Calendario (organizzazione):** ✅ completo; ⚠️ solo la stima punto-punto del trasferimento (richiede routing esterno).
- **Sync calendario:** ✅ completo (incrementale, conflitti, serie, copia, background).
- **Account:** ✅ completo (Firebase, device registry, revoke, quota, realtime).

Nessun requisito ❌ critico. L'unico ⚠️ rimasto (travel point-to-point) è bloccato da una dipendenza esterna (mappe/routing), non da codice mancante.