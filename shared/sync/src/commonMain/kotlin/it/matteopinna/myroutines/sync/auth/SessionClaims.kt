package it.matteopinna.myroutines.sync.auth

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.io.encoding.Base64

private val unpadded = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

/**
 * The `auth_time` of a Firebase ID token: when this sign-in happened, in seconds. It stays the same when the
 * token is refreshed and differs between devices, so the Firestore rules can tell sessions apart (ADR 0026).
 * The token is only read here, not verified: the server does that. Null if it cannot be read.
 */
fun authTimeOf(idToken: String): Long? =
    runCatching {
        val payload = unpadded.decode(idToken.split('.')[1]).decodeToString()
        Json
            .parseToJsonElement(payload)
            .jsonObject["auth_time"]
            ?.jsonPrimitive
            ?.longOrNull
    }.getOrNull()
