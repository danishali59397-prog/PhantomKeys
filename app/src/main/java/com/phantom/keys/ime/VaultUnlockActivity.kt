package com.phantom.keys.ime

import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import com.example.R
import com.phantom.keys.PhantomApplication

/**
 * Translucent bridge activity allowing the InputMethodService Vault to invoke hardware BiometricPrompt.
 */
class VaultUnlockActivity : ComponentActivity() {

    private var cancellationSignal: CancellationSignal? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            finish()
            return
        }

        val app = application as? PhantomApplication
        val repo = app?.container?.repository ?: run {
            finish()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = getSystemService(BiometricManager::class.java)
            val canAuth = bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
            if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
                finish()
                return
            }
        }

        val signal = CancellationSignal()
        cancellationSignal = signal

        val prompt = BiometricPrompt.Builder(this)
            .setTitle(getString(R.string.vault_biometric_title))
            .setSubtitle(getString(R.string.vault_biometric_subtitle))
            .setNegativeButton(getString(R.string.vault_biometric_negative), mainExecutor) { _, _ ->
                finish()
            }
            .build()

        prompt.authenticate(
            signal,
            mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    repo.unlockVault()
                    finish()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    finish()
                }

                override fun onAuthenticationFailed() {
                    // Prompt stays open for retry
                }
            }
        )
    }

    override fun onDestroy() {
        cancellationSignal?.cancel()
        super.onDestroy()
    }
}
