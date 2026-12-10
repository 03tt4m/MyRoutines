package it.matteopinna.myroutines.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.graphics.vector.ImageVector
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.destination_calendar
import it.matteopinna.myroutines.app.resources.destination_checklist
import it.matteopinna.myroutines.app.resources.destination_goals
import it.matteopinna.myroutines.app.resources.destination_inbox
import it.matteopinna.myroutines.app.resources.destination_menu
import it.matteopinna.myroutines.app.resources.destination_notifications
import it.matteopinna.myroutines.app.resources.destination_places
import it.matteopinna.myroutines.app.resources.destination_planner
import it.matteopinna.myroutines.app.resources.destination_projects
import it.matteopinna.myroutines.app.resources.destination_review
import it.matteopinna.myroutines.app.resources.destination_routines
import it.matteopinna.myroutines.app.resources.destination_settings
import it.matteopinna.myroutines.app.resources.destination_statistics
import it.matteopinna.myroutines.app.resources.destination_tasks
import it.matteopinna.myroutines.app.resources.destination_timer
import it.matteopinna.myroutines.app.resources.destination_today
import it.matteopinna.myroutines.app.resources.destination_week
import it.matteopinna.myroutines.app.resources.group_habits
import it.matteopinna.myroutines.app.resources.group_main
import it.matteopinna.myroutines.app.resources.group_planning
import it.matteopinna.myroutines.app.resources.group_tools
import it.matteopinna.myroutines.app.resources.group_work
import it.matteopinna.myroutines.feature.analytics.presentation.StatisticsIcon
import it.matteopinna.myroutines.feature.goals.presentation.GoalsIcon
import org.jetbrains.compose.resources.StringResource

enum class DestinationGroup(
    val label: StringResource,
) {
    MAIN(Res.string.group_main),
    PLANNING(Res.string.group_planning),
    WORK(Res.string.group_work),
    HABITS(Res.string.group_habits),
    TOOLS(Res.string.group_tools),
}

enum class Destination(
    val label: StringResource,
    val icon: ImageVector,
    val group: DestinationGroup,
    val inMobileBar: Boolean,
    val onDesktop: Boolean = true,
) {
    TODAY(Res.string.destination_today, Icons.Rounded.Home, DestinationGroup.MAIN, inMobileBar = true),
    INBOX(Res.string.destination_inbox, Icons.Rounded.MailOutline, DestinationGroup.MAIN, inMobileBar = true),
    PLANNER(Res.string.destination_planner, Icons.Rounded.Star, DestinationGroup.PLANNING, inMobileBar = false),
    WEEK(Res.string.destination_week, Icons.Rounded.Create, DestinationGroup.PLANNING, inMobileBar = false),
    REVIEW(Res.string.destination_review, Icons.Rounded.Done, DestinationGroup.PLANNING, inMobileBar = false),
    TASKS(Res.string.destination_tasks, Icons.Rounded.CheckCircle, DestinationGroup.WORK, inMobileBar = true),
    PROJECTS(
        Res.string.destination_projects,
        Icons.AutoMirrored.Rounded.List,
        DestinationGroup.WORK,
        inMobileBar = false,
    ),
    GOALS(Res.string.destination_goals, GoalsIcon, DestinationGroup.WORK, inMobileBar = false),
    CALENDAR(
        Res.string.destination_calendar,
        Icons.Rounded.DateRange,
        DestinationGroup.MAIN,
        inMobileBar = false,
    ),
    TIMER(Res.string.destination_timer, Icons.Rounded.PlayArrow, DestinationGroup.HABITS, inMobileBar = true),
    ROUTINES(Res.string.destination_routines, Icons.Rounded.Refresh, DestinationGroup.HABITS, inMobileBar = false),
    STATISTICS(Res.string.destination_statistics, StatisticsIcon, DestinationGroup.HABITS, inMobileBar = false),
    NOTIFICATIONS(
        Res.string.destination_notifications,
        Icons.Rounded.Notifications,
        DestinationGroup.TOOLS,
        inMobileBar = false,
    ),
    SETTINGS(Res.string.destination_settings, Icons.Rounded.Settings, DestinationGroup.TOOLS, inMobileBar = false),
    CHECKLIST(
        Res.string.destination_checklist,
        Icons.AutoMirrored.Rounded.List,
        DestinationGroup.WORK,
        inMobileBar = false,
    ),
    PLACES(Res.string.destination_places, Icons.Rounded.Home, DestinationGroup.TOOLS, inMobileBar = false),

    /** Phone only: lists every section, in the same order as the desktop sidebar. */
    MENU(
        Res.string.destination_menu,
        Icons.Rounded.Menu,
        DestinationGroup.TOOLS,
        inMobileBar = true,
        onDesktop = false,
    ),
}
