package com.solook.mizan.data.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.solook.mizan.R
import java.security.MessageDigest
import java.security.SecureRandom

data class PinHashResult(
    val hashHex: String,
    val saltHex: String
)

/**
 * Handles salted SHA-256 PIN hashing and safe BiometricPrompt execution across API 26–35.
 */
class JournalLockManager {

    private val secureRandom = SecureRandom()

    fun hashPin(pin: String): PinHashResult {
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        val saltHex = salt.toHexString()
        val hashHex = computeSaltedSha256(pin, salt).toHexString()
        return PinHashResult(hashHex = hashHex, saltHex = saltHex)
    }

    fun verifyPin(pin: String, storedHashHex: String, storedSaltHex: String): Boolean {
        if (storedHashHex.isBlank() || storedSaltHex.isBlank()) return false
        val salt = hexToBytes(storedSaltHex) ?: return false
        val expectedHash = hexToBytes(storedHashHex) ?: return false
        val actualHash = computeSaltedSha256(pin, salt)
        return MessageDigest.isEqual(expectedHash, actualHash)
    }

    fun isBiometricAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val status = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        return status == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Launches BiometricPrompt strictly with BIOMETRIC_WEAK + Negative Button ("ورود با رمز عددی")
     * to prevent IllegalArgumentException crashes on API 26–29 devices (SPEC.md Section 6.4).
     */
    fun showBiometricPrompt(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isBiometricAvailable(activity)) {
            onFallbackToPin()
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED -> onFallbackToPin()
                    else -> onError(errString.toString())
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // System prompt stays open for retry; no immediate error needed
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.biometric_prompt_title))
            .setSubtitle(activity.getString(R.string.biometric_prompt_subtitle))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .setNegativeButtonText(activity.getString(R.string.biometric_prompt_negative))
            .build()

        runCatching {
            BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
        }.onFailure {
            onFallbackToPin()
        }
    }

    private fun computeSaltedSha256(pin: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(pin.toByteArray(Charsets.UTF_8))
        return digest.digest()
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xFF) }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        return runCatching {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}
