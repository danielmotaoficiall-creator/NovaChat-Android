package com.novachat.security

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic PIN hashing (PBKDF2-HMAC-SHA256 + per-user random salt + constant-time verify)
 * and native Android BiometricPrompt bridge (API 28+ with graceful fallback on older devices).
 */
object NovaAppLockManager {
    private const val PBKDF2_ITERATIONS = 60_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    const val MIN_PIN_LENGTH = 4
    const val MAX_PIN_LENGTH = 6
    const val MAX_FAILED_ATTEMPTS = 5
    const val LOCKOUT_DURATION_MS = 30_000L

    data class PinDigest(
        val hashBase64: String,
        val saltBase64: String
    )

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH && pin.all { it.isDigit() }

    fun hashPin(pin: String): PinDigest {
        require(isValidPinFormat(pin)) { "O PIN deve ter de $MIN_PIN_LENGTH a $MAX_PIN_LENGTH dígitos numéricos." }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = deriveKey(pin.toCharArray(), salt)
        return PinDigest(
            hashBase64 = Base64.getEncoder().encodeToString(derived),
            saltBase64 = Base64.getEncoder().encodeToString(salt)
        )
    }

    fun verifyPin(pin: String, storedHashBase64: String?, storedSaltBase64: String?): Boolean {
        if (!isValidPinFormat(pin) || storedHashBase64.isNullOrBlank() || storedSaltBase64.isNullOrBlank()) {
            return false
        }
        return runCatching {
            val expected = Base64.getDecoder().decode(storedHashBase64)
            val salt = Base64.getDecoder().decode(storedSaltBase64)
            val actual = deriveKey(pin.toCharArray(), salt)
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    private fun deriveKey(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    fun isBiometricAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                isBiometricAvailableApi29(context)
            } else {
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
            }
        }.getOrDefault(false)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun isBiometricAvailableApi29(context: Context): Boolean {
        val manager = context.getSystemService(BiometricManager::class.java) ?: return false
        val status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
        } else {
            @Suppress("DEPRECATION")
            manager.canAuthenticate()
        }
        return status == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticateBiometric(
        context: Context,
        title: String = "Desbloquear NovaChat",
        subtitle: String = "Confirme sua biometria para acessar suas conversas",
        negativeLabel: String = "Usar PIN",
        onSuccess: () -> Unit,
        onError: (String?) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Biometria não disponível neste aparelho. Use seu PIN.")
            return
        }
        authenticateBiometricApi28(context, title, subtitle, negativeLabel, onSuccess, onError)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun authenticateBiometricApi28(
        context: Context,
        title: String,
        subtitle: String,
        negativeLabel: String,
        onSuccess: () -> Unit,
        onError: (String?) -> Unit
    ) {
        runCatching {
            val executor = ContextCompat.getMainExecutor(context)
            val cancellationSignal = CancellationSignal()
            val builder = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton(negativeLabel, executor) { _, _ ->
                    onError(null)
                }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                )
            }
            val prompt = builder.build()
            prompt.authenticate(
                cancellationSignal,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        ) {
                            onError(null)
                        } else {
                            onError(errString?.toString() ?: "Não foi possível validar sua biometria.")
                        }
                    }

                    override fun onAuthenticationFailed() {
                        // Framework prompt stays open for retry
                    }
                }
            )
        }.onFailure {
            onError("Use seu PIN para desbloquear.")
        }
    }
}
