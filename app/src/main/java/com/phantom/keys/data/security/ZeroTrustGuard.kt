package com.phantom.keys.data.security

import android.os.Build
import android.text.InputType
import android.view.inputmethod.EditorInfo

/**
 * Inspects EditorInfo to activate Zero-Trace Shield automatically on passwords, PINs, and OTPs.
 */
object ZeroTrustGuard {

    data class ShieldState(
        val isSensitiveField: Boolean = false,
        val reason: String? = null,
        val disableLearning: Boolean = false,
        val blockClipboardCapture: Boolean = false
    )

    fun evaluate(editorInfo: EditorInfo?): ShieldState {
        if (editorInfo == null) return ShieldState()

        val inputType = editorInfo.inputType
        val cls = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        val isTextPassword = cls == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            )

        val isNumberPassword = cls == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD

        val noLearningFlag = (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        val isOtpHint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val hints = editorInfo.hintText?.toString()?.lowercase().orEmpty()
            hints.contains("otp") ||
                hints.contains("verification") ||
                hints.contains("one-time") ||
                hints.contains("passcode") ||
                hints.contains("2fa") ||
                hints.contains("cvv") ||
                hints.contains("card number") ||
                hints.contains("password") ||
                hints.contains("pin")
        } else {
            false
        }

        return when {
            isTextPassword || isNumberPassword -> ShieldState(
                isSensitiveField = true,
                reason = if (isNumberPassword) "PIN Shield Active" else "Password Shield Active",
                disableLearning = true,
                blockClipboardCapture = true
            )
            isOtpHint -> ShieldState(
                isSensitiveField = true,
                reason = "OTP Zero-Trace Shield",
                disableLearning = true,
                blockClipboardCapture = true
            )
            noLearningFlag -> ShieldState(
                isSensitiveField = true,
                reason = "Incognito Field Shield",
                disableLearning = true,
                blockClipboardCapture = true
            )
            else -> ShieldState()
        }
    }
}
