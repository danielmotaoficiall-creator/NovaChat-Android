package com.novachat.security

import com.novachat.model.AvatarStyle
import kotlin.math.abs

enum class PasswordStrength(val label: String, val score: Float) {
    WEAK("Fraca", 0.30f),
    MEDIUM("Boa", 0.65f),
    STRONG("Forte", 1.0f)
}

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val message: String) : ValidationResult()
    val isValid: Boolean get() = this is Valid
}

object AuthValidator {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val HANDLE_REGEX = Regex("^[a-z0-9_.]{3,24}$")
    private val RESERVED_HANDLES = setOf("admin", "root", "system", "support", "novachat")

    private val AVATAR_PALETTES = listOf(
        0xFF3B47E0L to 0xFF6366F1L,
        0xFF0D9488L to 0xFF2DD4BFL,
        0xFF2563EBL to 0xFF60A5FAL,
        0xFFD97706L to 0xFFFBBF24L,
        0xFF7C3AEDL to 0xFFA78BFAL,
        0xFF059669L to 0xFF34D399L,
        0xFFEC4899L to 0xFFF472B6L,
        0xFF475569L to 0xFF94A3B8L
    )

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun sanitizeHandle(raw: String): String =
        raw.trim().lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.' }.take(24)

    fun validateEmail(raw: String): ValidationResult {
        val email = normalizeEmail(raw)
        if (email.isEmpty()) return ValidationResult.Invalid("Informe seu e-mail.")
        if (email.length > 120) return ValidationResult.Invalid("E-mail muito longo.")
        if (!EMAIL_REGEX.matches(email)) return ValidationResult.Invalid("Formato de e-mail inválido.")
        return ValidationResult.Valid
    }

    fun validateDisplayName(raw: String): ValidationResult {
        val name = raw.trim()
        if (name.length < 2) return ValidationResult.Invalid("Nome precisa ter ao menos 2 caracteres.")
        if (name.length > 40) return ValidationResult.Invalid("Nome deve ter no máximo 40 caracteres.")
        if (name.any { it.isISOControl() }) return ValidationResult.Invalid("Nome contém caracteres inválidos.")
        return ValidationResult.Valid
    }

    fun validateHandle(raw: String): ValidationResult {
        val handle = raw.trim().lowercase()
        if (handle.length < 3) return ValidationResult.Invalid("Mínimo de 3 caracteres.")
        if (handle.length > 24) return ValidationResult.Invalid("Máximo de 24 caracteres.")
        if (!HANDLE_REGEX.matches(handle)) return ValidationResult.Invalid("Use apenas letras minúsculas, números, _ ou .")
        if (handle in RESERVED_HANDLES) return ValidationResult.Invalid("Este @usuario é reservado.")
        return ValidationResult.Valid
    }

    fun validatePassword(password: String): ValidationResult {
        if (password.length < 8) return ValidationResult.Invalid("A senha precisa ter no mínimo 8 caracteres.")
        if (password.length > 128) return ValidationResult.Invalid("Senha muito longa.")
        if (!password.any { it.isLetter() }) return ValidationResult.Invalid("Inclua pelo menos 1 letra.")
        if (!password.any { it.isDigit() }) return ValidationResult.Invalid("Inclua pelo menos 1 número.")
        return ValidationResult.Valid
    }

    fun passwordStrength(password: String): PasswordStrength {
        if (password.length < 8 || !password.any { it.isLetter() } || !password.any { it.isDigit() }) {
            return PasswordStrength.WEAK
        }
        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }
        return if (password.length >= 10 && hasUpper && hasLower && hasSymbol) {
            PasswordStrength.STRONG
        } else {
            PasswordStrength.MEDIUM
        }
    }

    fun validatePasswordConfirmation(password: String, confirm: String): ValidationResult {
        if (confirm.isEmpty()) return ValidationResult.Invalid("Confirme sua senha.")
        if (password != confirm) return ValidationResult.Invalid("As senhas não conferem.")
        return ValidationResult.Valid
    }

    fun validateMessageText(raw: String): ValidationResult {
        val text = raw.trim()
        if (text.isEmpty()) return ValidationResult.Invalid("Digite uma mensagem.")
        if (text.length > 4000) return ValidationResult.Invalid("Mensagem excede o limite de 4000 caracteres.")
        return ValidationResult.Valid
    }

    fun validateGroupTitle(raw: String): ValidationResult {
        val title = raw.trim()
        if (title.length < 2) return ValidationResult.Invalid("Nome do grupo precisa ter ao menos 2 caracteres.")
        if (title.length > 60) return ValidationResult.Invalid("Nome do grupo muito longo.")
        return ValidationResult.Valid
    }

    fun validateStatusCaption(raw: String): ValidationResult {
        val caption = raw.trim()
        if (caption.isEmpty()) return ValidationResult.Invalid("Escreva algo para publicar seu momento.")
        if (caption.length > 280) return ValidationResult.Invalid("Máximo de 280 caracteres.")
        return ValidationResult.Valid
    }

    fun directConversationId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA, uidB).sorted()
        return "direct_${sorted[0]}_${sorted[1]}"
    }

    fun initialsFrom(name: String): String =
        name.trim()
            .split(Regex("\\s+"))
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifEmpty { "NC" }

    fun avatarFor(name: String, seed: String): AvatarStyle {
        val idx = abs(seed.hashCode()) % AVATAR_PALETTES.size
        val (start, end) = AVATAR_PALETTES[idx]
        return AvatarStyle(initialsFrom(name), start, end)
    }
}
