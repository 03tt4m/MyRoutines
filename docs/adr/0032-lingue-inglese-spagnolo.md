# ADR 0032: inglese e spagnolo

Stato: accettato (2026-12-07). Lingue chieste da Matteo (S7); le scelte sotto sono tecniche.

## Decisioni

- L'italiano resta la lingua di base (`values/`), usata anche quando il sistema è in una lingua non prevista. Inglese e spagnolo stanno in `values-en` e `values-es` di ogni modulo. `TranslationsTest` fallisce se manca una voce o cambiano i segnaposto.
- Di default l'app segue il sistema. In Impostazioni > Aspetto si può scegliere la lingua per il singolo dispositivo.
- Android usa la lingua per app di sistema (`LocaleManager`, `locales_config`): la scelta vale subito.
- Windows salva la scelta in `appearance.language` (mai sincronizzata) e la applica all'avvio.
- I pochi testi scritti dal codice (corpo degli avvisi, date brevi, nomi dei profili e delle tabelle) usano `AppLanguage.pick`: spostarli nelle risorse avrebbe reso asincrone funzioni pure.
- I test girano con `user.language=it`.

## Restano in italiano

- Il riconoscimento di date e orari scritti a parole nell'Inbox (ADR 0024).
- I nomi dei preset del timer e gli altri dati già salvati.
- Alcuni messaggi tecnici di accesso a Google.
- Le traduzioni non sono state rilette da un madrelingua.

## Compatibilità

Schema, sync e backup invariati.
