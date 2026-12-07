package it.matteopinna.myroutines.sync.auth

import it.matteopinna.myroutines.core.i18n.AppLanguage

/** Why the Firebase sign-in cannot work with the current setup, in the app's language. */
internal object FirebaseSetupText {
    private fun pick(italian: String, english: String, spanish: String) =
        AppLanguage.current().pick(italian, english, spanish)

    fun missingClient() =
        pick(
            "Questa build non ha la sincronizzazione cloud configurata (Web client ID mancante). " +
                "Installa l'APK firmato della release o compila con MYROUTINES_GOOGLE_WEB_CLIENT_ID impostato.",
            "This build has no cloud sync configured (missing Web client ID). " +
                "Install the signed release APK or build with MYROUTINES_GOOGLE_WEB_CLIENT_ID set.",
            "Esta compilación no tiene la sincronización configurada (falta el Web client ID). " +
                "Instala el APK firmado de la versión o compila con MYROUTINES_GOOGLE_WEB_CLIENT_ID definido.",
        )

    fun otherMethod() =
        pick(
            "L'account Google esiste già in Firebase con un altro metodo di accesso. " +
                "Accedi con quel metodo e collega Google al profilo esistente.",
            "The Google account already exists in Firebase with another sign-in method. " +
                "Sign in with that method and link Google to the existing profile.",
            "La cuenta de Google ya existe en Firebase con otro método de acceso. " +
                "Accede con ese método y vincula Google al perfil existente.",
        )

    fun signUpDisabled() =
        pick(
            "In Firebase la creazione di nuovi account è disattivata e questo account Google non esiste ancora. " +
                "Crea l'account in Authentication > Users (stessa email) " +
                "oppure abilita temporaneamente le nuove registrazioni in Authentication > Settings.",
            "Creating accounts is disabled in Firebase and this Google account does not exist yet. " +
                "Create it in Authentication > Users (same email) " +
                "or temporarily enable sign-up in Authentication > Settings.",
            "En Firebase la creación de cuentas está desactivada y esta cuenta de Google aún no existe. " +
                "Créala en Authentication > Users (mismo correo) " +
                "o activa temporalmente los registros en Authentication > Settings.",
        )

    fun noLocalId(reason: String?, fields: String): String {
        val why = reason?.let { " ($it)" }.orEmpty()
        return pick(
            "Firebase ha risposto senza localId$why. Campi: $fields. Controlla che il Web client ID " +
                "configurato in Firebase coincida con MYROUTINES_GOOGLE_WEB_CLIENT_ID e che Google sia abilitato.",
            "Firebase answered without localId$why. Fields: $fields. Check that the Web client ID " +
                "set in Firebase matches MYROUTINES_GOOGLE_WEB_CLIENT_ID and that Google is enabled.",
            "Firebase respondió sin localId$why. Campos: $fields. Comprueba que el Web client ID " +
                "de Firebase coincida con MYROUTINES_GOOGLE_WEB_CLIENT_ID y que Google esté activado.",
        )
    }
}
