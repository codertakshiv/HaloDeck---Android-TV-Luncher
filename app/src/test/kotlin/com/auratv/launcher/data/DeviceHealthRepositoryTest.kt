package com.auratv.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceHealthRepositoryTest {

    @Test
    fun formatUptime_formatsMinutesHoursDays() {
        assertEquals("45m", DeviceHealthRepository.formatUptime(45 * 60_000L))
        assertEquals("2h 15m", DeviceHealthRepository.formatUptime((2 * 60 + 15) * 60_000L))
        assertEquals("3d 4h 10m", DeviceHealthRepository.formatUptime(((3 * 1440) + (4 * 60) + 10) * 60_000L))
    }
}
