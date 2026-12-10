package it.matteopinna.myroutines.app.navigation

/** One heading of the menu with its pages, in the order the user wants them. */
data class MenuGroup(
    val group: DestinationGroup,
    val items: List<Destination>,
)

/** The order of the menu. Pages can be moved inside a heading or into the next one; headings can be moved too. */
data class MenuLayout(
    val groups: List<MenuGroup> = defaultGroups,
) {
    val destinations: List<Destination> get() = groups.flatMap { it.items }

    /** One place up ([delta] < 0) or down; past the first or last of a heading it enters the nearby one. */
    fun moved(destination: Destination, delta: Int): MenuLayout {
        val from = groups.indexOfFirst { destination in it.items }
        if (from < 0) return this
        val items = groups[from].items
        val target = items.indexOf(destination) + delta
        if (target in items.indices) {
            return withItems(from, items.toMutableList().apply { add(target, removeAt(indexOf(destination))) })
        }
        val to = from + delta
        if (to !in groups.indices) return this
        val neighbour = groups[to].items
        val joined = if (delta < 0) neighbour + destination else listOf(destination) + neighbour
        return withItems(from, items - destination).withItems(to, joined)
    }

    fun moved(group: DestinationGroup, delta: Int): MenuLayout {
        val from = groups.indexOfFirst { it.group == group }
        val to = from + delta
        if (from < 0 || to !in groups.indices) return this
        return MenuLayout(groups.toMutableList().apply { add(to, removeAt(from)) })
    }

    private fun withItems(index: Int, items: List<Destination>): MenuLayout =
        MenuLayout(groups.mapIndexed { at, group -> if (at == index) group.copy(items = items) else group })

    fun encode(): String =
        groups.joinToString(";") { group -> group.group.name + ":" + group.items.joinToString(",") { it.name } }

    companion object {
        private val defaultGroups: List<MenuGroup>
            get() =
                DestinationGroup.entries.map { group ->
                    MenuGroup(group, defaultOrder.filter { it.group == group })
                }

        // The phone's Menu entry is not a page of the menu itself.
        private val defaultOrder: List<Destination>
            get() =
                listOf(
                    Destination.TODAY,
                    Destination.INBOX,
                    Destination.CALENDAR,
                    Destination.PLANNER,
                    Destination.WEEK,
                    Destination.REVIEW,
                    Destination.TASKS,
                    Destination.PROJECTS,
                    Destination.GOALS,
                    Destination.CHECKLIST,
                    Destination.ROUTINES,
                    Destination.TIMER,
                    Destination.STATISTICS,
                    Destination.PLACES,
                    Destination.NOTIFICATIONS,
                    Destination.SETTINGS,
                )

        /** Unknown names are ignored; headings and pages missing from what was stored keep their place. */
        fun decode(text: String?): MenuLayout {
            val used = mutableSetOf<Destination>()
            val stored =
                text
                    .orEmpty()
                    .split(';')
                    .mapNotNull { line ->
                        val group = DestinationGroup.entries.firstOrNull { it.name == line.substringBefore(':') }
                        group?.let {
                            val items =
                                line.substringAfter(':', "").split(',').mapNotNull { name ->
                                    defaultOrder.firstOrNull { it.name == name }?.takeIf(used::add)
                                }
                            MenuGroup(it, items)
                        }
                    }.distinctBy { it.group }
            val all =
                stored +
                    defaultGroups
                        .filter { default -> stored.none { it.group == default.group } }
                        .map { it.copy(items = emptyList()) }
            return MenuLayout(
                all.map { group ->
                    val missing = defaultOrder.filter { it.group == group.group && it !in used }
                    group.copy(items = group.items + missing)
                },
            )
        }
    }
}
