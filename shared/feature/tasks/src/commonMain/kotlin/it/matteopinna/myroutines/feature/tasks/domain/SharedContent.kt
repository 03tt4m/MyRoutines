package it.matteopinna.myroutines.feature.tasks.domain

private const val MAX_CAPTURE_LENGTH = 2000

/** How much of a shared file is worth reading: enough for the longest capture, in the widest characters. */
const val SHARED_FILE_BYTES = MAX_CAPTURE_LENGTH * 4

private const val MAX_CHARACTER_BYTES = 4

/**
 * The capture for a shared text file: its name, then its text, cut to the capture limit. [content] may be
 * only the beginning of the file, so a character cut in half at the end is dropped. Null when the bytes
 * are not UTF-8 text or hold nothing.
 */
fun sharedFileCapture(name: String?, content: ByteArray): String? {
    val text = decodeText(content) ?: return null
    if (text.isBlank()) return null
    return sharedCaptureText(name, text)
}

private fun decodeText(content: ByteArray): String? {
    val cuts = if (content.size >= SHARED_FILE_BYTES) 0 until MAX_CHARACTER_BYTES else 0..0
    for (cut in cuts) {
        val text =
            runCatching { content.decodeToString(0, content.size - cut, throwOnInvalidSequence = true) }.getOrNull()
        if (text != null) return text.removePrefix("\uFEFF").takeUnless { '\u0000' in it }
    }
    return null
}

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
