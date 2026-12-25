package com.auratv.launcher.data

import android.service.dreams.DreamService
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import java.time.format.DateTimeFormatter
import java.util.Locale

class HaloDreamService : DreamService() {

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true

        val timeSync = TimeSyncRepository(this)
        val now = timeSync.getCorrectedZonedDateTime(LauncherPreferences())
        val text = now.format(DateTimeFormatter.ofPattern("hh:mm a\nEEEE, d MMMM yyyy", Locale.getDefault()))

        val tv = TextView(this).apply {
            this.text = text
            textSize = 36f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
        }
        val container = FrameLayout(this).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            addView(tv)
        }
        setContentView(container)
    }
}
