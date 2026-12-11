package it.matteopinna.myroutines.designsystem.component

import androidx.compose.runtime.compositionLocalOf

/** The tasks that will end after their hard deadline: every screen that lists them says so. */
val LocalLateTasks = compositionLocalOf<Set<String>> { emptySet() }

/** In front of a title where there is no room for words. */
const val LATE_MARK = "⚠"

/** In front of the title of a completed task, which is also struck through. */
const val DONE_MARK = "✓"
