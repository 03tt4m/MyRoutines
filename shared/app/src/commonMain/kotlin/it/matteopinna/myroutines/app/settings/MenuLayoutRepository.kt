package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.app.navigation.MenuLayout
import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The order of the menu, shared across devices ([SettingKeys.shared]). */
class MenuLayoutRepository(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<MenuLayout> = store.observe(SettingKeys.menuLayout.key).map(MenuLayout::decode)

    suspend fun set(layout: MenuLayout) = store.put(SettingKeys.menuLayout.key, layout.encode())

    suspend fun reset() = set(MenuLayout())
}
