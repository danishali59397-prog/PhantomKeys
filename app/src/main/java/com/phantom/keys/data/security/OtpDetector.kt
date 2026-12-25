package com.phantom.keys.data.security

/**
 * Detects 4–8 digit OTP / verification codes for automatic 3-minute clipboard expiration.
 */
object OtpDetector {

    const val OTP_TTL_MILLIS: Long = 3 * 60 * 1000L // 3 minutes

    private val PURE_OTP_REGEX = Regex("^\\d{4,8}$")
    private val PREFIXED_OTP_REGEX = Regex("^[A-Za-z]-?\\d{4,8}$")
    private val CONTEXTUAL_OTP_REGEX = Regex(
        "(?i)\\b(?:otp|code|pin|verification|verify|passcode|token)\\b[^0-9]{0,20}(\\d{4,8})\\b"
    )
    private val SPACED_OTP_REGEX = Regex("^\\d{3}[\\s-]\\d{3}$")

    fun isOtp(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > 160) return false
        if (PURE_OTP_REGEX.matches(trimmed)) {
            // Avoid expiring common standalone years unless short or >=5 digits
            val asInt = trimmed.toIntOrNull()
            if (trimmed.length == 4 && asInt != null && asInt in 1900..2099) {
                return false
            }
            return true
        }
        if (SPACED_OTP_REGEX.matches(trimmed)) return true
        if (PREFIXED_OTP_REGEX.matches(trimmed) && trimmed.any { it.isDigit() }) return true
        return CONTEXTUAL_OTP_REGEX.containsMatchIn(trimmed)
    }

    fun expiryFor(text: String, nowMillis: Long = System.currentTimeMillis()): Long? {
        return if (isOtp(text)) nowMillis + OTP_TTL_MILLIS else null
    }
}
