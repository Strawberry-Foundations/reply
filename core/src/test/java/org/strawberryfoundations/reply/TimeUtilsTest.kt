package org.strawberryfoundations.reply

import org.junit.Assert.assertEquals
import org.junit.Test
import org.strawberryfoundations.reply.core.util.formatDuration
import org.strawberryfoundations.reply.core.util.formatDurationCompact
import java.util.Locale

class TimeUtilsTest {

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("00:00", formatDuration(-5L, Locale.US))
        assertEquals("00:09", formatDuration(9L, Locale.US))
        assertEquals("02:05", formatDuration(125L, Locale.US))
        assertEquals("1:01:05", formatDuration(3665L, Locale.US))
    }

    @Test
    fun formatDurationCompact_omitsLeadingMinuteZero() {
        assertEquals("0:00", formatDurationCompact(0L, Locale.US))
        assertEquals("2:05", formatDurationCompact(125L, Locale.US))
        assertEquals("1:01:05", formatDurationCompact(3665L, Locale.US))
    }
}
