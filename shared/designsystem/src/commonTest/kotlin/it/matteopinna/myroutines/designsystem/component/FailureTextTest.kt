package it.matteopinna.myroutines.designsystem.component

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.error_end_before_start
import it.matteopinna.myroutines.designsystem.resources.error_invalid
import it.matteopinna.myroutines.designsystem.resources.error_missing_text
import it.matteopinna.myroutines.designsystem.resources.error_save
import kotlin.test.Test
import kotlin.test.assertEquals

class FailureTextTest {
    @Test
    fun validationReasonsPickTheirOwnSentence() {
        assertEquals(
            Res.string.error_missing_text,
            failureText(AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT)),
        )
        assertEquals(
            Res.string.error_end_before_start,
            failureText(
                AppError.Validation("end", "Ends before it starts", AppError.Validation.Reason.END_BEFORE_START),
            ),
        )
        assertEquals(Res.string.error_invalid, failureText(AppError.Validation("x", "Anything")))
    }

    @Test
    fun aStorageFailureKeepsTheGenericRetryMessage() {
        assertEquals(Res.string.error_save, failureText(AppError.Storage("disk full")))
    }
}
