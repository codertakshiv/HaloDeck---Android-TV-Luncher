package com.auratv.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeSyncRepositoryTest {

    @Test
    fun formatOffsetSummary_formatsDaysHoursSecondsCorrectly() {
        assertEquals("+5s", TimeSyncRepository.formatOffsetSummary(5_000L))
        assertEquals("-3h", TimeSyncRepository.formatOffsetSummary(-3 * 3_600_000L))
        assertEquals("+2d 4h", TimeSyncRepository.formatOffsetSummary((2 * 86400L + 4 * 3600L) * 1000L))
    }
}
