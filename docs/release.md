# Come si rilascia

Versioni e tag: `docs/adr/0003-versioning.md`. Tutto gratuito: GitHub Actions e GitHub Releases.

## Una tantum: chiave di firma Android

1. `scripts/create-keystore.sh` (serve `keytool`, cioè un JDK). Crea `myroutines-release.jks`.
2. Conserva il `.jks` e la password fuori dalla repo (gestore di password, backup): se si perde, gli aggiornamenti non si installano più sopra e va reinstallata l'app. Il file è ignorato da git.
3. In GitHub, Settings, Secrets and variables, Actions, crea:
   - `ANDROID_KEYSTORE_BASE64`: `base64 -w0 myroutines-release.jks`
   - `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` (`myroutines`), `ANDROID_KEY_PASSWORD`.

Il Windows MSI non è firmato: la firma costa. SmartScreen mostra un avviso, descritto nelle note di rilascio.

## Per ogni rilascio

1. Branch `release/X.Y.Z[-stadio.N]`:
   - `myroutines.version` in `gradle.properties`;
   - `scripts/release-changelog.sh <versione>` unisce i frammenti di `changelog.d/` in `CHANGELOG.md`;
   - aggiorna `docs/STATO.md` (versione, test manuali pendenti).
2. PR con CI verde, merge su main.
3. Actions, Release, Run workflow su main. Il workflow controlla versione, tag e changelog, esegue `spotlessCheck` e `desktopTest`, costruisce l'APK firmato (verificato con `apksigner`) e l'MSI più lo zip portatile, poi crea la release `vX.Y.Z...` con tag, note dal changelog e somme SHA-256. Le versioni con `-alpha`, `-beta` o `-rc` sono segnate come pre-release.
4. Se la release è sbagliata: cancellala con il suo tag da GitHub, correggi su main, rilancia. Per tornare indietro lato utente: reinstalla la versione precedente e ripristina il backup.

## Changelog senza conflitti

Le PR non toccano `CHANGELOG.md`: aggiungono un frammento in `changelog.d/` (vedi il suo README). `docs/STATO.md` lo aggiorna chi coordina dopo il merge, non le PR di funzionalità.
