# ADR 0030: blocco dell'app con la protezione del dispositivo

Stato: accettato (2026-12-07, risposte di Matteo alla prima proposta). Il nome del file ricorda la proposta iniziale, che prevedeva anche la cifratura.

## Contesto

La specifica chiede blocco con PIN, biometria o Windows Hello e blocco automatico (§12, §19) e di valutare la cifratura del database. La prima proposta prevedeva un PIN dell'app e il database cifrato con due librerie nuove.

## Decisioni di Matteo

- Nessun PIN dell'app: si usa la protezione del dispositivo (Windows Hello sul PC; biometria o blocco schermo su Android).
- Il blocco si accende e si spegne su ogni singolo dispositivo.
- Il database resta in chiaro: nessuna libreria di cifratura.
- Widget e notifiche si comportano in modo diverso a schermo bloccato e sbloccato.

## Realizzazione

- Impostazione locale (`lock.enabled`, `lock.delay_minutes`), mai sincronizzata. Spenta di default. Accenderla e spegnerla chiede l'autenticazione.
- Il blocco copre l'interfaccia principale all'avvio e dopo un'assenza di 1, 5, 15 o 60 minuti. Su Windows contano finestra nel tray o ridotta a icona e sessione di Windows bloccata.
- Android: `BiometricPrompt` di sistema, nessuna libreria. L'anteprima nelle app recenti è nascosta.
- Windows Hello: `UserConsentVerifier` chiamato con la Windows PowerShell di sistema, nessuna libreria.
- Senza protezione sul dispositivo il blocco non si accende; se viene tolta dopo, l'app si apre. Un errore della verifica invece lascia l'app bloccata.
- Notifiche, con il blocco acceso: su Android hanno una versione generica per la schermata di blocco, che il sistema mostra se nelle sue impostazioni i contenuti sensibili sono nascosti; su Windows il testo è generico se la sessione è bloccata nel momento dell'avviso.
- Widget Android: stanno sulla schermata Home, visibile solo a telefono sbloccato, e restano come prima.
- Windows, a app bloccata: la mini finestra apre solo la cattura.

## Limiti

- Non è cifratura: chi accede ai file dell'app legge il database.
- Cattura, condivisione verso l'app, scelta di scorciatoie e configurazione dei widget su Android non passano dal blocco; le ultime due mostrano nomi di elementi. Le voci del menu nel tray restano disponibili.
- Spec: Privacy Center e cifratura restano fuori.

## Compatibilità

Schema, payload di sync e formato dei backup invariati.
