package com.gallerymind.ai.ai.contextguard

import javax.inject.Inject
import javax.inject.Singleton

data class SensitivityReport(
    val hasSensitiveInfo: Boolean,
    val detectedTypes: List<String>,
)

/**
 * ContextGuard AI — privacy protection engine running 100% on-device.
 * Detects OTPs, Indian IDs (Aadhaar/PAN), Luhn-valid payment cards, bank/UPI details, and credentials.
 */
@Singleton
class ContextGuardEngine @Inject constructor() {

    private val otpRegex = Regex(
        """\b(?:otp|one[\s\-]time[\s\-]password|verification code|security code|passcode|pin)\b[^\d]{0,24}(\d{4,8})\b""",
        RegexOption.IGNORE_CASE
    )
    private val aadhaarRegex = Regex("""\b\d{4}[\s\-]?\d{4}[\s\-]?\d{4}\b""")
    private val panRegex = Regex("""\b[A-Z]{5}\d{4}[A-Z]\b""")
    private val cardCandidateRegex = Regex("""\b(?:\d[ \-]?){13,19}\b""")
    private val ifscRegex = Regex("""\b[A-Z]{4}0[A-Z0-9]{6}\b""")
    private val upiRegex = Regex("""\b[a-zA-Z0-9.\-_]{3,}@(?:oksbi|okaxis|okicici|okhdfcbank|ybl|paytm|upi|ibl|axl)\b""", RegexOption.IGNORE_CASE)
    private val credentialRegex = Regex("""\b(?:password|cvv|secret key|api[_\s\-]?key|account\s*(?:no|number))\b""", RegexOption.IGNORE_CASE)
    private val bankKeywordRegex = Regex("""\b(?:credited|debited|a/c|acct|ifsc|netbanking|wallet balance)\b""", RegexOption.IGNORE_CASE)

    fun scan(text: String): SensitivityReport {
        if (text.isBlank()) return SensitivityReport(false, emptyList())
        val types = mutableSetOf<String>()

        if (otpRegex.containsMatchIn(text)) types.add("OTP")
        if (panRegex.containsMatchIn(text)) types.add("PAN ID")
        if (ifscRegex.containsMatchIn(text) || upiRegex.containsMatchIn(text) || bankKeywordRegex.containsMatchIn(text)) {
            types.add("Financial")
        }
        if (credentialRegex.containsMatchIn(text)) {
            types.add("Credentials")
        }
        // Check Luhn-valid payment card numbers
        val hasCard = cardCandidateRegex.findAll(text).any { match ->
            val digits = match.value.filter { it.isDigit() }
            digits.length in 13..19 && passesLuhnCheck(digits)
        }
        if (hasCard) {
            types.add("Payment Card")
        } else if (aadhaarRegex.findAll(text).any { match ->
                val digits = match.value.filter { it.isDigit() }
                digits.length == 12 && digits[0] in '2'..'9'
            } && (text.contains("aadhaar", ignoreCase = true) || text.contains("uidai", ignoreCase = true) || text.contains("government", ignoreCase = true))
        ) {
            types.add("Personal ID")
        }

        return SensitivityReport(
            hasSensitiveInfo = types.isNotEmpty(),
            detectedTypes = types.toList().sorted()
        )
    }

    fun redactForNotification(originalTitle: String, originalBody: String, isSensitive: Boolean, hideEnabled: Boolean): Pair<String, String> {
        if (!isSensitive || !hideEnabled) return originalTitle to originalBody
        return "GalleryMind AI Reminder" to "Private content hidden by ContextGuard AI. Open app to view."
    }

    fun maskSensitiveText(text: String): String {
        var result = text
        result = otpRegex.replace(result) { m -> m.value.replace(m.groupValues[1], "••••••") }
        result = panRegex.replace(result, "••••••••••")
        result = cardCandidateRegex.replace(result) { m ->
            val digits = m.value.filter { it.isDigit() }
            if (digits.length in 13..19 && passesLuhnCheck(digits)) "•••• •••• •••• ${digits.takeLast(4)}"
            else m.value
        }
        return result
    }

    internal fun passesLuhnCheck(digits: String): Boolean {
        if (digits.length < 13 || !digits.all { it.isDigit() }) return false
        var sum = 0
        var shouldDouble = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (shouldDouble) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            shouldDouble = !shouldDouble
        }
        return sum % 10 == 0
    }
}
