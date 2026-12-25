package com.auratv.launcher.data

import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Test

class PerformancePresetTest {
    @Test
    fun autoModeResolvesAppropriateTierForHardware() {
        assertEquals(PerformancePreset.LITE, PerformancePreset.resolveEffective(isLowRam = true, totalMemMb = 2048L, sdkInt = Build.VERSION_CODES.R))
        assertEquals(PerformancePreset.LITE, PerformancePreset.resolveEffective(isLowRam = false, totalMemMb = 1536L, sdkInt = Build.VERSION_CODES.R))
        assertEquals(PerformancePreset.BALANCED, PerformancePreset.resolveEffective(isLowRam = false, totalMemMb = 3072L, sdkInt = Build.VERSION_CODES.R))
        assertEquals(PerformancePreset.ULTRA, PerformancePreset.resolveEffective(isLowRam = false, totalMemMb = 4096L, sdkInt = Build.VERSION_CODES.TIRAMISU))
    }
}
