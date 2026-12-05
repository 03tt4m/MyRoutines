package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.database.sync.SyncRow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

abstract class SyncEngineFixture {
    internal val cloud = FakeCloud()

    internal val clock = TestClock()

    internal val phone = SyncTestDevice("phone", cloud, clock)

    internal val pc = SyncTestDevice("pc", cloud, clock)

    /** A task as a version without the schedule columns uploads it. */
    internal fun oldTaskRow(id: String, title: String) =
        SyncRow(
            table = "task",
            id = id,
            updatedAt = 50,
            version = 5,
            deleted = false,
            row =
                buildJsonObject {
                    put("id", id)
                    put("title", title)
                    put("notes", "")
                    put("state", "TODO")
                    put("priority", 0)
                    put("asap", 0)
                    put("hard_deadline", 0)
                    put("position", 1)
                    put("created_at", 1)
                    put("updated_at", 50)
                    put("version", 5)
                    put("tier", "TARGET")
                    put("dependency_tree", "")
                },
        )
}
