package com.phantom.keys.engine

/**
 * Rolling key buffer for triggering a silent user-configured app launch combo from the keyboard.
 */
class SecretComboTracker(private val idleResetMs: Long = 4_500L) {
    private val buffer = StringBuilder()
    private var lastKeyAt: Long = 0L

    fun onText(text: String, configuredCombo: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val combo = configuredCombo.trim()
        if (combo.length < 3) {
            buffer.setLength(0)
            return false
        }

        if (nowMs - lastKeyAt > idleResetMs) {
            buffer.setLength(0)
        }
        lastKeyAt = nowMs

        buffer.append(text)
        if (buffer.length > 24) {
            buffer.delete(0, buffer.length - 24)
        }

        val current = buffer.toString()
        return if (current.endsWith(combo, ignoreCase = false)) {
            buffer.setLength(0)
            true
        } else {
            false
        }
    }

    fun onBackspace() {
        if (buffer.isNotEmpty()) {
            buffer.deleteCharAt(buffer.length - 1)
        }
    }

    fun clear() {
        buffer.setLength(0)
        lastKeyAt = 0L
    }
}
