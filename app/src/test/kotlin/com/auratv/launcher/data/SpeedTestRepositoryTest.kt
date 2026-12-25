package com.auratv.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedTestRepositoryTest {

    @Test
    fun computeJitter_calculatesMeanAbsoluteDifference() {
        assertEquals(0L, SpeedTestRepository.computeJitter(emptyList()))
        assertEquals(0L, SpeedTestRepository.computeJitter(listOf(20L)))
        assertEquals(5L, SpeedTestRepository.computeJitter(listOf(20L, 25L, 20L, 25L)))
        assertEquals(10L, SpeedTestRepository.computeJitter(listOf(10L, 20L, 30L)))
    }
}
