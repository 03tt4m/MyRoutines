package it.matteopinna.myroutines.automation.engine

import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.notifications.data.NewNotification
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import kotlin.time.Instant

/** The notifications a rule produces: its own texts, or the request to confirm its actions. */
internal fun notice(rule: AutomationRule, action: AutomationAction, key: String, now: Instant) =
    NewNotification(
        kind = NotificationKind.AUTOMATION,
        title = rule.name,
        body = action.text,
        dueAt = now,
        link = null,
        targetId = null,
        silent = false,
        important = action.important,
        occurrenceKey = key,
    )

internal fun asking(rule: AutomationRule, key: String, now: Instant) =
    notice(rule, AutomationAction(AutomationActionType.NOTIFY, askingText()), "$key#ask", now)

private fun askingText() =
    AppLanguage.current().pick(
        "Vuole eseguire delle azioni: apri Automazioni per confermare.",
        "It wants to run some actions: open Automations to confirm.",
        "Quiere ejecutar acciones: abre Automatizaciones para confirmar.",
    )
