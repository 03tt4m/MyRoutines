package it.matteopinna.myroutines.app.navigation

import it.matteopinna.myroutines.feature.search.domain.SearchKind
import kotlin.test.Test
import kotlin.test.assertTrue

class SearchTargetsTest {
    @Test
    fun everyKindOpensASectionThatExistsOnBothPlatforms() {
        SearchKind.entries.forEach { kind -> assertTrue(kind.destination().onDesktop, kind.name) }
    }
}
