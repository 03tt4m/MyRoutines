# ADR 0003: Versioning e rilasci

Stato: accettato (2026-11-25)

## Decisione

- Una sola fonte: `myroutines.version` in `gradle.properties`, in SemVer `MAJOR.MINOR.PATCH` con `-alpha.N`, `-beta.N`, `-rc.N`.
- Android `versionCode` = `MAJOR·10⁷ + MINOR·10⁵ + PATCH·10³ + stadio·100 + N` (alpha 1, beta 2, rc 3, stabile 9). Cresce sempre, quindi gli aggiornamenti si installano sopra.
- Versione MSI Windows = `MAJOR.MINOR.(PATCH·1000 + stadio·100 + N)`, perché MSI accetta solo tre numeri. L'`upgradeUuid` non cambia mai, così l'installer aggiorna sul posto.
- Limiti: MINOR < 100, PATCH < 64, N < 100. `AppVersion.parse` li controlla e la build fallisce se si sforano.
- Commit secondo Conventional Commits (`feat:`, `fix:`, `refactor:`, `docs:`, `build:`, `test:`, `chore:`).
- Ogni rilascio: aggiorna `CHANGELOG.md`, alza la versione, tag `vX.Y.Z[-stadio.N]`.
- Database: lo schema ha una versione propria (SQLDelight `.sqm`). Le migrazioni sono verificate in CI.
