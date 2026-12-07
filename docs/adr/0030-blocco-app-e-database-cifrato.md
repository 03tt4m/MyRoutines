# ADR 0030: blocco dell'app e database cifrato

Stato: proposto (2026-12-07). Nessun codice finché Matteo non approva (REGOLE.md §1).

## Contesto

La specifica chiede PIN, biometria o Windows Hello e blocco automatico (§12, §19), e di valutare la cifratura del database. Oggi il database SQLite è in chiaro su entrambe le piattaforme. Widget, notifiche, timer e sync lo leggono anche quando nessuno ha l'app aperta.

## Scelta principale: da dove viene la chiave

| Alternativa | Pro | Contro |
|---|---|---|
| Chiave derivata dal PIN | Senza PIN i dati sono illeggibili | Widget, notifiche e sync si fermano a app bloccata; PIN dimenticato vuol dire dati persi; un PIN breve si indovina provando |
| **Chiave casuale custodita dal sistema** (consigliata) | Tutto continua a funzionare in background; il PIN si può reimpostare; la cifratura è attiva anche senza PIN | Non protegge da chi può già usare il tuo account o telefono sbloccato |

Con la scelta consigliata:

- La chiave è casuale (32 byte), protetta da Android Keystore su Android e da DPAPI su Windows, come i token di accesso (ADR 0007).
- Il PIN è un blocco dell'interfaccia. Si salva solo un hash con sale (PBKDF2), mai il PIN. Dopo alcuni errori l'attesa cresce.
- Il database è cifrato sempre. Alla prima apertura il file esistente si converte, dopo un backup; se la conversione fallisce resta il file di prima.
- Le copie automatiche nella cartella dell'app si cifrano con la stessa chiave. I file esportati a mano e quelli su Drive restano come oggi, altrimenti non si potrebbero ripristinare su un altro dispositivo.

Modello di minaccia: protegge da chi copia i file dell'app o legge il disco; non protegge da un programma che gira con il tuo utente Windows.

## Librerie (da approvare, REGOLE.md §3)

| Uso | Libreria | Costo e licenza |
|---|---|---|
| Database cifrato Android | `net.zetetic:sqlcipher-android` | Gratis, licenza tipo BSD con citazione |
| Database cifrato Windows | `io.github.willena:sqlite-jdbc` al posto del driver SQLite attuale | Gratis, Apache 2.0 (da ricontrollare sul POM) |

Biometria: `BiometricPrompt` di sistema su Android (minSdk 35) e Windows Hello chiamato da Windows, senza altre librerie. Le versioni si fissano in esecuzione, controllate su Maven Central.

## PIN dimenticato (decide Matteo)

- **A, consigliata:** si reimposta confermando con il blocco del dispositivo (impronta, volto o codice del telefono; Windows Hello). Se il dispositivo non ne ha, si cancellano i dati locali e si recuperano da sync o backup.
- B: si cancellano sempre i dati locali e si recuperano da sync o backup. Più severa; senza sync né backup i dati sono persi.

## Widget e notifiche a app bloccata (decide Matteo)

- **Consigliata:** un'opzione "Nascondi i contenuti" mostra solo il numero di attività e testi generici. Spenta di default.
- Alternativa: nessuna opzione, widget e notifiche restano come oggi.

## Compatibilità

- Schema invariato, payload di sync invariato, formato dei backup esportati invariato.
- Una versione precedente dell'app non apre il database cifrato: per tornare indietro serve ripristinare un backup esportato.
- Rischio principale: perdita della chiave (ripristino di Windows con altro profilo, dati dell'app corrotti). L'app lo riconosce e propone il ripristino da backup, senza cancellare il file illeggibile.
