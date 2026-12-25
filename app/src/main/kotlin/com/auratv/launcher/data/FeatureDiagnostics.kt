package com.auratv.launcher.data

import android.util.Log
import java.util.concurrent.ConcurrentHashMap

enum class FeatureState {
    UNINITIALIZED,
    INITIALIZED,
    ACTIVE,
    RELEASED,
}

data class FeatureDiagnosticEntry(
    val name: String,
    val state: FeatureState,
    val initDurationMs: Long = 0L,
    val activeTasks: Int = 0,
)

/**
 * Lightweight development-only diagnostics for tracking lazy feature initialization,
 * active background tasks, and resource release. No-op when disabled (e.g., release builds).
 */
object FeatureDiagnostics {
    private const val TAG = "HaloDiagnostics"

    @Volatile
    var enabled: Boolean = false

    private val entries = ConcurrentHashMap<String, FeatureDiagnosticEntry>()

    inline fun <T> measureInit(feature: String, block: () -> T): T {
        if (!enabled) return block()
        val start = System.nanoTime()
        val result = block()
        val durationMs = (System.nanoTime() - start) / 1_000_000L
        markInitialized(feature, durationMs)
        return result
    }

    fun markInitialized(feature: String, durationMs: Long = 0L) {
        if (!enabled) return
        val prev = entries[feature]
        val next = FeatureDiagnosticEntry(
            name = feature,
            state = FeatureState.INITIALIZED,
            initDurationMs = if (durationMs > 0L) durationMs else (prev?.initDurationMs ?: 0L),
            activeTasks = prev?.activeTasks ?: 0,
        )
        entries[feature] = next
        runCatching { Log.d(TAG, "$feature -> INITIALIZED (${next.initDurationMs}ms)") }
    }

    fun markActive(feature: String, tasks: Int = 1) {
        if (!enabled) return
        val prev = entries[feature]
        entries[feature] = FeatureDiagnosticEntry(
            name = feature,
            state = FeatureState.ACTIVE,
            initDurationMs = prev?.initDurationMs ?: 0L,
            activeTasks = tasks,
        )
        runCatching { Log.d(TAG, "$feature -> ACTIVE (tasks=$tasks)") }
    }

    fun markReleased(feature: String) {
        if (!enabled) return
        val prev = entries[feature]
        entries[feature] = FeatureDiagnosticEntry(
            name = feature,
            state = FeatureState.RELEASED,
            initDurationMs = prev?.initDurationMs ?: 0L,
            activeTasks = 0,
        )
        runCatching { Log.d(TAG, "$feature -> RELEASED") }
    }

    fun snapshot(): List<FeatureDiagnosticEntry> {
        if (!enabled) return emptyList()
        return entries.values.sortedBy { it.name }
    }
}
