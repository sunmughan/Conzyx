package com.codeair.mhe.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationEventGateTest {

    @Test
    fun `run finished fires when enabled, stays silent when off`() {
        assertTrue(
            NotificationPolicy.shouldPostNotification(
                NotificationPolicy.NotificationEvent.RUN_FINISHED, enabled = true, failed = false,
            ),
        )
        assertFalse(
            NotificationPolicy.shouldPostNotification(
                NotificationPolicy.NotificationEvent.RUN_FINISHED, enabled = false, failed = false,
            ),
        )
    }

    @Test
    fun `a failed run always alerts even when its toggle is off`() {
        assertTrue(
            NotificationPolicy.shouldPostNotification(
                NotificationPolicy.NotificationEvent.RUN_FINISHED, enabled = false, failed = true,
            ),
        )
    }

    @Test
    fun `streak reminder fires only in the evening, once a day, when enabled`() {
        assertTrue(shouldSendStreakReminder(hourOfDay = 19, ranTrickToday = false, remindedToday = false, enabled = true))
        assertFalse(shouldSendStreakReminder(hourOfDay = 10, ranTrickToday = false, remindedToday = false, enabled = true))
        assertFalse(shouldSendStreakReminder(hourOfDay = 19, ranTrickToday = true, remindedToday = false, enabled = true))
        assertFalse(shouldSendStreakReminder(hourOfDay = 19, ranTrickToday = false, remindedToday = true, enabled = true))
        assertFalse(shouldSendStreakReminder(hourOfDay = 19, ranTrickToday = false, remindedToday = false, enabled = false))
    }
}
