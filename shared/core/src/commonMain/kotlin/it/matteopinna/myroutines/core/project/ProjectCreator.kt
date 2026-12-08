package it.matteopinna.myroutines.core.project

import it.matteopinna.myroutines.core.error.Outcome

/** "New project" from a selector, for features that do not depend on the project one. */
interface ProjectCreator {
    /** A new project with just this name. Returns its id. */
    suspend fun createNamed(name: String): Outcome<String>
}
