package it.matteopinna.myroutines.feature.tasks.domain

private const val MAX_CAPTURE_LENGTH = 2000

/**
 * Turns what another app shares (a subject and a body, often a link) into one Inbox capture.
 * The subject comes first, unless the body already contains it. Returns null when nothing is left.
 */
fun sharedCaptureText(subject: String?, text: String?): String? {
    val head = subject?.trim().orEmpty()
    val body = text?.trim().orEmpty()
    val combined =
        when {
            head.isEmpty() -> body
            body.isEmpty() || body.contains(head) -> body.ifEmpty { head }
            else -> "$head\n$body"
        }
    return combined.take(MAX_CAPTURE_LENGTH).takeIf { it.isNotBlank() }
}
