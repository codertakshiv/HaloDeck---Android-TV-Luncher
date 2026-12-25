package com.auratv.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureDiagnosticsTest {
    @Test
    fun lifecycleTransitionsTrackStateAndActiveTasks() {
        FeatureDiagnostics.enabled = true
        FeatureDiagnostics.markInitialized("TestFeature", durationMs = 12L)
        FeatureDiagnostics.markActive("TestFeature", tasks = 2)
        val activeEntry = FeatureDiagnostics.snapshot().firstOrNull { it.name == "TestFeature" }
        assertTrue(activeEntry != null)
        assertEquals(FeatureState.ACTIVE, activeEntry!!.state)
        assertEquals(12L, activeEntry.initDurationMs)
        assertEquals(2, activeEntry.activeTasks)

        FeatureDiagnostics.markReleased("TestFeature")
        val releasedEntry = FeatureDiagnostics.snapshot().firstOrNull { it.name == "TestFeature" }
        assertEquals(FeatureState.RELEASED, releasedEntry!!.state)
        assertEquals(0, releasedEntry.activeTasks)
    }
}
