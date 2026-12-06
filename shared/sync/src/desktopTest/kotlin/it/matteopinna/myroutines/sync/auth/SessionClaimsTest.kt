package it.matteopinna.myroutines.sync.auth

import it.matteopinna.myroutines.sync.engine.fakeIdToken
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionClaimsTest {
    @Test
    fun theSignInTimeIsReadFromTheToken() {
        assertEquals(1_765_000_000L, authTimeOf(fakeIdToken(1_765_000_000L)))
    }

    @Test
    fun aTokenWithoutTheClaimHasNoSession() {
        assertNull(authTimeOf(fakeIdToken(null)))
    }

    @Test
    fun anUnreadableTokenHasNoSession() {
        assertNull(authTimeOf(""))
        assertNull(authTimeOf("token"))
        assertNull(authTimeOf("a.b"))
        assertNull(authTimeOf("a.!!!.c"))
        assertNull(authTimeOf("a." + "bm90LWpzb24" + ".c"))
    }

    @Test
    fun aClaimThatIsNotANumberHasNoSession() {
        // {"auth_time":"x"}
        assertNull(authTimeOf("a.eyJhdXRoX3RpbWUiOiJ4In0.c"))
    }
}
