# Setup degli account (Matteo)

Attività manuali di Matteo: predisporre il Realtime Database per i segnali sync, creare i client OAuth (Google Calendar) e conservare/configurare la chiave di firma per i rilasci. Il progetto resta sul piano Firebase Spark: niente carta, mai Blaze.

Stato verifica: i passi sono controllati sulle documentazioni ufficiali di Google e Firebase a novembre 2026. I nomi esatti dei menu delle console cambiano spesso; dove non ho potuto confermare l'etichetta lo segno con (etichetta da confermare).

## Regole per le credenziali

- Mai incollare in chat password, `.jks`, client secret.
- Gli identificatori di Firebase (project ID, API key) e i client ID di Google non sono segreti (la documentazione Firebase lo dice per la API key), ma li trattiamo tutti allo stesso modo per semplicità.
- Nomi fissi, usati da CI e dal codice (lo step di sync li leggerà da variabili d'ambiente o da `local.properties`, che è ignorato da git):

| Nome | Cosa contiene |
|---|---|
| `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` | firma APK (punto 1) |
| `MYROUTINES_FIREBASE_PROJECT_ID` | ID del progetto Firebase |
| `MYROUTINES_FIREBASE_DATABASE_URL` | URL dell'istanza Realtime Database (facoltativo fino alla sua creazione) |
| `MYROUTINES_FIREBASE_API_KEY` | Web API key del progetto |
| `MYROUTINES_GOOGLE_WEB_CLIENT_ID` | client OAuth di tipo Web (creato da Firebase) |
| `MYROUTINES_GOOGLE_DESKTOP_CLIENT_ID` | client OAuth Desktop |
| `MYROUTINES_GOOGLE_DESKTOP_CLIENT_SECRET` | secret del client Desktop |

- Dove vanno i valori `MYROUTINES_*`:
  1. GitHub, repo, Settings, Secrets and variables, Actions, New repository secret: per le build di CI e di rilascio.
  2. Ambiente cloud di Claude: [Project settings](#project-settings/environment), menu Cloud environment, ingranaggio, variabili d'ambiente (o Network secrets se offerti). Li inserisci tu. Una nuova sessione li legge. Serve per far provare a Claude il PoC.
  3. Sul tuo PC, solo se compili in locale: righe `NOME=valore` in `local.properties` (già ignorato), incluso `MYROUTINES_FIREBASE_DATABASE_URL` se attivi lo stream realtime.
- A Claude basta scrivere in chat "fatto" con i nomi creati. Non servono `google-services.json` né file simili: Firestore e Realtime Database usano le API REST, non l'SDK Firebase.
- Il codice che li legge è in `shared/sync/build.gradle.kts` (ADR 0007): li compila nell'app da variabili d'ambiente (CI) o da `local.properties`. Senza valori l'app funziona solo in locale.
- Il workflow "Verifica Firebase" (Actions, Run workflow) controlla che i secret ci siano e appartengano tutti allo stesso progetto, senza stampare i valori.

---

## 1. Pubblicare alpha.2

Il workflow `release.yml` oggi non ha bisogno di altro: `CHANGELOG.md` ha già la sezione 0.1.0-alpha.2 e `changelog.d/` non ha frammenti non uniti.

### 1.1 Prerequisiti su Windows

Servono un JDK (per `keytool`) e Git Bash (per lo script).

```powershell
winget install EclipseAdoptium.Temurin.21.JDK
winget install Git.Git
```

Chiudi e riapri il terminale. Verifica: `keytool -help` (da PowerShell) non deve dare errore. Se Android Studio è installato, `keytool` sta anche in `C:\Program Files\Android\Android Studio\jbr\bin`.

### 1.2 Creare la chiave

Apri Git Bash (menu Start, "Git Bash"), poi:

```bash
git clone https://github.com/03tt4m/MyRoutines.git   # salta se l'hai già
cd MyRoutines
scripts/create-keystore.sh
```

Se `keytool` non è nel PATH di Git Bash: `export PATH="$PATH:/c/Program Files/Eclipse Adoptium/jdk-21*/bin"` (adatta il percorso) e rilancia.

- Scegli una password lunga (min 8 caratteri). Alias `myroutines`. Il file è `myroutines-release.jks` nella cartella corrente.
- Lo script stampa i quattro nomi dei secret. La password della chiave coincide con quella dello store.

### 1.3 Dove conservare il `.jks`

Fuori dalla repo (è già ignorato da git, ma non lasciarlo lì).

1. Sposta `myroutines-release.jks` in una cartella tua, per esempio `C:\Users\<tu>\Documents\Chiavi\`.
2. Salvalo come allegato in un gestore di password (Bitwarden gratuito va bene) insieme alla password.
3. Fai una seconda copia su una chiavetta o su un cloud privato.

Se lo perdi, gli aggiornamenti non si installano più sopra e va reinstallata l'app (con backup/ripristino dati).

### 1.4 SHA-1 della chiave (serve al punto 3)

```powershell
keytool -list -v -keystore "C:\Users\<tu>\Documents\Chiavi\myroutines-release.jks" -alias myroutines
```

Copia la riga `SHA1:` dai "Certificate fingerprints". Non è un segreto.

### 1.5 Creare i secret su GitHub

Contenuto base64 del `.jks` negli appunti (PowerShell):

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\Users\<tu>\Documents\Chiavi\myroutines-release.jks")) | Set-Clipboard
```

Poi su github.com/03tt4m/MyRoutines: Settings, Secrets and variables, Actions, New repository secret. Quattro secret:

| Nome | Valore |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | incolla dagli appunti |
| `ANDROID_KEYSTORE_PASSWORD` | la password scelta |
| `ANDROID_KEY_ALIAS` | `myroutines` |
| `ANDROID_KEY_PASSWORD` | la stessa password |


### 1.6 Lanciare la release

1. GitHub, tab Actions, workflow "Release" nella colonna sinistra.
2. Run workflow, Branch: `main`, Run workflow.
3. Attendi circa 15-30 minuti (Android e Windows in parallelo). A fine corsa compare la pre-release `v0.1.0-alpha.2` in Releases con APK, MSI, zip portatile e SHA-256.

Se fallisce per un secret mancante, il log lo dice (`Manca il secret ANDROID_KEYSTORE_BASE64`). Se la release è sbagliata: cancellala con il suo tag, correggi su main, rilancia (`docs/release.md`).

Installazione: APK sul telefono (consenti origini sconosciute); MSI su Windows, SmartScreen mostra un avviso perché l'MSI non è firmato ("Ulteriori informazioni", "Esegui comunque").

---

## 2. Firebase (sync), piano Spark

Una sola identità per tutto: un unico progetto Google Cloud, quello creato da Firebase. Lo usiamo anche per Calendar (punto 3): una schermata di consenso, un posto solo.

### 2.1 Creare il progetto

1. console.firebase.google.com, Accedi con l'account Google che userai nell'app, Aggiungi progetto (Create a project).
2. Nome: `myroutines`. Prendi nota del **Project ID** (può avere un suffisso, es. `myroutines-ab12c`): è `MYROUTINES_FIREBASE_PROJECT_ID`.
3. Google Analytics: disattivalo (niente tracking, regola della spec).
4. Il piano è Spark per impostazione predefinita. Non aggiungere mai un account di fatturazione: collegarlo porta il progetto in automatico a Blaze. Controlla in basso a sinistra nella console: deve dire "Spark".

### 2.2 Registrare le app

La sync usa REST, quindi le app servono solo per l'associazione dei client Google.

1. Impostazioni progetto (ingranaggio), General, Your apps, icona Android.
2. Package name `it.matteopinna.myroutines`, SHA-1 della chiave di release (punto 1.4). Registra. Non serve scaricare `google-services.json`.
3. Se compili in locale da Android Studio, aggiungi anche un'app Android con package `it.matteopinna.myroutines.debug` e lo SHA-1 della tua chiave debug (vedi 3.5). Il debug usa un applicationId con suffisso `.debug`.
4. Windows: non c'è un'app da registrare. Il desktop usa il client OAuth Desktop (punto 3.4).

### 2.3 Authentication

1. Build, Authentication, Get started, tab Sign-in method, Google, Enable.
2. Email di supporto: la tua. Salva.
3. Riaprendo il provider Google, nella sezione di configurazione dell'SDK per il web compare il **Web client ID**: è `MYROUTINES_GOOGLE_WEB_CLIENT_ID`. Lo trovi anche in Google Cloud Console, API e servizi, Credenziali, client "Web client (auto created by Google Service)".
4. Dopo il tuo primo accesso nell'app, vai in Authentication, Settings, User actions (etichetta da confermare) e disattiva la creazione di nuovi account: così nessun altro può registrarsi nel tuo progetto.

### 2.4 Firestore

1. Build, Firestore Database, Create database.
2. Edizione: Standard. ID database `(default)`.
3. Località: scegli `eur3` (Europa, multi-regione) o `europe-west` a tua scelta. La località non si cambia più dopo la creazione. Verifica nel selettore che la voce scelta non mostri costi: i limiti gratuiti valgono per un database per progetto.
4. Modalità: produzione (regole chiuse), poi incolla le regole.
5. Tab Rules, sostituisci con il contenuto di `firebase/firestore.rules` e Pubblica:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```

Ogni utente accede solo a `users/{suo uid}`. Se lo step di sync cambia la struttura, aggiorna quel file e lo dirà qui.

Quote gratuite Spark per Firestore (dalla pagina prezzi di Firebase): 1 GiB di dati, 50.000 letture, 20.000 scritture e 20.000 cancellazioni al giorno, 10 GiB di traffico in uscita al mese. Oltre le quote l'accesso si interrompe senza costi; la sync dell'app sospende il cloud e tiene tutto in locale (spec §17-18). La documentazione parla sia di reset giornaliero sia di sospensione per il resto del mese: l'effetto esatto va verificato nel PoC.

### 2.5 Realtime Database (segnali di sincronizzazione)

Il Realtime Database trasporta solo un segnale minimo quando un dispositivo ha caricato modifiche su Firestore. I dati applicativi restano in Firestore. La REST API supporta uno stream Server-Sent Events autenticato con il Firebase ID token.

1. Build, Realtime Database, Create database. Scegli una località europea e il piano Spark.
2. Nella scheda Rules pubblica il contenuto di `firebase/database.rules.json`. Il percorso dei segnali è leggibile e scrivibile solo dall'utente autenticato con lo stesso UID.
3. Copia l'URL mostrato dalla console (per esempio `https://<database-name>.europe-west1.firebasedatabase.app`) in `MYROUTINES_FIREBASE_DATABASE_URL` su GitHub Actions e nell'ambiente di build; per compilare in locale aggiungilo a `local.properties`.
4. La build senza questo URL resta compatibile e usa la sync periodica Firestore. Il nuovo stream si avvia solo dopo la configurazione.

Spark include 1 GiB di spazio e 10 GiB di download al mese; oltre i limiti Spark interrompe il servizio senza addebiti. Il limite Spark è 100 connessioni simultanee. Vedi [quote e costi RTDB](https://firebase.google.com/docs/database/usage/billing) e [limiti](https://firebase.google.com/docs/database/usage/limits).

### 2.6 Web API key

Impostazioni progetto, General, Your apps (o Google Cloud Console, API e servizi, Credenziali): copia la **Web API key**: è `MYROUTINES_FIREBASE_API_KEY`. Non è un segreto (identifica solo il progetto); la sicurezza sta nelle regole.

### 2.7 Cosa passare a Claude

Crea i nomi `MYROUTINES_FIREBASE_PROJECT_ID`, `MYROUTINES_FIREBASE_API_KEY`, `MYROUTINES_GOOGLE_WEB_CLIENT_ID` e, se hai attivato i segnali realtime (§2.5), `MYROUTINES_FIREBASE_DATABASE_URL` come descritto in "Regole per le credenziali" (GitHub secret e ambiente cloud). In chat scrivi solo "Firebase pronto".

---

## 3. Google Calendar: client OAuth

Stesso progetto Google Cloud del punto 2. Console: console.cloud.google.com, selettore progetto in alto, scegli `myroutines`.

### 3.1 Abilitare l'API

API e servizi, Libreria, "Google Calendar API", Abilita.

### 3.2 Schermata di consenso (Google Auth Platform)

Menu, Google Auth Platform (etichette da confermare: Branding, Audience, Data Access, Clients).

1. Get started/Branding: nome app `MyRoutines`, email di assistenza e di contatto sviluppatore: la tua.
2. Audience: tipo utente **External** (hai un account gmail.com). Stato di pubblicazione **Testing**. Aggiungi te stesso in Test users.
3. Data Access, Add or remove scopes: aggiungi solo questi. Gli ultimi due servono al login Firebase.

| Scope | Uso |
|---|---|
| `https://www.googleapis.com/auth/calendar.calendarlist.readonly` | elenco dei calendari da scegliere (spec §8) |
| `https://www.googleapis.com/auth/calendar.events` | leggere e scrivere eventi |
| `openid`, `email`, `profile` | accesso all'account |

Se in impostazioni scegli per un calendario solo lettura, l'app non scrive: lo scope resta quello. Una versione solo lettura (`calendar.events.readonly`) si può aggiungere dopo se vuoi un'app con permessi ridotti. L'app non chiede `calendar` (accesso totale). La console segna quali scope sono "sensitive": è normale per quelli di Calendar.

### 3.3 Attenzione: i token in modalità Testing scadono dopo 7 giorni

Dalla documentazione Google: in stato Testing l'autorizzazione di un test user scade dopo sette giorni, refresh token compreso, per ogni app che chiede scope oltre a openid/email/profile. Vuol dire riaccedere a Calendar ogni settimana.

Soluzione a costo zero: dopo che tutto funziona, in Audience premi **Publish app** (stato "In production", senza verifica). Cosa cambia, sempre dalla documentazione: compare l'avviso "App non verificata" (clicca Avanzate, poi vai avanti) e c'è un tetto di 100 nuovi utenti nella vita del progetto, irrilevante per te. Non serve alcuna revisione di Google per l'uso personale. Parti pure in Testing e passa a In production quando la scadenza settimanale diventa fastidiosa.

### 3.4 Client OAuth

Clients, Create client. Crea tre client (più uno di debug se serve):

1. **Desktop app**, nome `MyRoutines Windows`. Copia Client ID e Client secret: `MYROUTINES_GOOGLE_DESKTOP_CLIENT_ID` e `MYROUTINES_GOOGLE_DESKTOP_CLIENT_SECRET`. Per Google i client desktop sono "public clients" e il secret non è davvero riservato, ma lo teniamo comunque come secret. Il flusso è quello standard con redirect su `http://127.0.0.1:porta` e PKCE.
2. **Android**, nome `MyRoutines Android`, package `it.matteopinna.myroutines`, SHA-1 della chiave di release (punto 1.4). Non c'è nulla da copiare nel codice: Android associa il client a package e firma.
3. **Web application**: esiste già, creato da Firebase (punto 2.3). Non crearne un altro.
4. Solo se compili da Android Studio: **Android**, nome `MyRoutines Android debug`, package `it.matteopinna.myroutines.debug`, SHA-1 del tuo debug keystore (3.5). Un client Android lega un solo package a una sola firma, per questo servono client separati.

### 3.5 SHA-1 della chiave debug

```powershell
keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
```

Attenzione: gli APK debug prodotti dalla CI di GitHub sono firmati con una chiave debug diversa a ogni esecuzione, quindi l'accesso Google non funzionerà su quegli APK. Per provare l'accesso su telefono usa l'APK firmato delle release (punto 1.6). Se in futuro servirà un debug stabile in CI, lo si fa con un keystore debug fisso in un secret.

### 3.6 Come l'app ottiene l'accesso (da sapere)

- Windows: loopback con il client Desktop, ottiene anche il refresh token, che l'app terrà nell'archivio protetto di Windows.
- Android: l'Authorization API di Google Play services dà token di accesso di breve durata (un'ora) e rinnova in silenzio; l'app non conserva refresh token sul dispositivo (lo sconsiglia la documentazione Android).
- Il login Firebase usa l'ID token Google, scambiato con l'endpoint REST di Firebase Auth. I dettagli esatti li verifica lo step di sync nel PoC.

### 3.7 Cosa passare a Claude

Crea `MYROUTINES_GOOGLE_DESKTOP_CLIENT_ID` e `MYROUTINES_GOOGLE_DESKTOP_CLIENT_SECRET` (e il web client del punto 2.3, se non l'hai già fatto) in GitHub e nell'ambiente cloud. In chat: "OAuth pronto".

---

## Ordine consigliato

1. Punto 1 (rilascio): sblocca alpha.2 e ti dà lo SHA-1 di release.
2. Punto 2 (Firebase).
3. Punto 3 (Calendar), con lo SHA-1 del punto 1.
4. Avvisa Claude con "Firebase pronto" e "OAuth pronto": parte lo step di sync e poi quello di Calendar.
