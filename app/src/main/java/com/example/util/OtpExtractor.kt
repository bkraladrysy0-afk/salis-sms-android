package com.example.util

import com.example.data.MessageCategory
import com.example.data.SpamRuleEntity

object OtpExtractor {

    private val arabicOtpKeywords = listOf(
        "رمز التحقق", "رمز التفعيل", "كود التحقق", "كود التفعيل", "كلمة مرور مؤقتة",
        "رمز الدخول", "الرمز السري", "رمز التأكيد", "رمز otp", "كود الدخول",
        "رمزك هو", "الكود:", "الرمز:", "لا تشارك"
    )

    private val englishOtpKeywords = listOf(
        "otp", "verification code", "verify", "security code", "one-time",
        "one time password", "passcode", "auth code", "login code", "pin code",
        "code is", "use code", "confirmation code"
    )

    private val bankingKeywords = listOf(
        "خصم", "إيداع", "ايداع", "رصيد", "حوالة", "بطاقة", "شراء", "مدى", "فيزا",
        "ماستركارد", "سحب", "مصرف", "بنك", "الراجحي", "الأهلي", "الإنماء", "الرياض",
        "البلاد", "الجزيرة", "stc pay", "urpay", "apple pay", "فاتورة", "سداد",
        "sar", "usd", "aed", "egp", "transaction", "debited", "credited", "balance",
        "transfer", "purchase", "payment", "invoice", "bank", "card", "atm"
    )

    private val bankingSenders = listOf(
        "alrajhi", "snb", "alinma", "riyadbank", "albilad", "aljazira", "sabb",
        "anb", "stcpay", "urpay", "mada", "sadad", "absher", "nafath", "tawakkalna",
        "qnb", "cib", "emiratesnbd", "adcb", "fab", "bank", "pay"
    )

    // Normalize Arabic-Indic digits (٠١٢٣٤٥٦٧٨٩) to ASCII digits for reliable copying
    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> sb.append((ch - '٠' + '0'.code).toChar())
                in '۰'..'۹' -> sb.append((ch - '۰' + '0'.code).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private val contextualCodeRegex = Regex(
        """(?i)(?:otp|code|pin|passcode|رمز|كود|الرمز|الكود|التحقق|التفعيل|الدخول|التأكيد|هو|is|:|\s)\D{0,18}\b(\d{4,8})\b"""
    )

    private val standaloneCodeRegex = Regex("""\b(\d{4,8})\b""")

    private val urlRegex = Regex("""(?i)(?:https?://|www\.)[^\s]+|\b[a-z0-9-]+\.(?:xyz|top|tk|ml|click|shop|vip|info|ru|link)\b[^\s]*""")

    fun extractOtp(rawBody: String): String? {
        if (rawBody.isBlank()) return null
        val normalized = normalizeDigits(rawBody)
        val lower = normalized.lowercase()
        val hasOtpContext = arabicOtpKeywords.any { lower.contains(it) } ||
            englishOtpKeywords.any { lower.contains(it) }
        if (!hasOtpContext) return null

        // Ignore obvious currency amounts like 1500.00 by excluding numbers followed by decimals/currency
        val candidates = contextualCodeRegex.findAll(normalized)
            .map { it.groupValues[1] }
            .filter { code -> !isLikelyYearOrAmount(normalized, code) }
            .toList()

        if (candidates.isNotEmpty()) {
            // Prefer 6-digit then 4-digit then first match
            return candidates.firstOrNull { it.length == 6 }
                ?: candidates.firstOrNull { it.length == 4 }
                ?: candidates.first()
        }

        return standaloneCodeRegex.findAll(normalized)
            .map { it.value }
            .firstOrNull { code -> !isLikelyYearOrAmount(normalized, code) }
    }

    private fun isLikelyYearOrAmount(text: String, code: String): Boolean {
        val idx = text.indexOf(code)
        if (idx < 0) return false
        val after = text.substring((idx + code.length).coerceAtMost(text.length)).trimStart()
        if (after.startsWith(".") || after.startsWith("ر.س") || after.startsWith("ريال") ||
            after.startsWith("SAR", ignoreCase = true) || after.startsWith("USD", ignoreCase = true)
        ) {
            return true
        }
        if (code.length == 4 && (code.startsWith("202") || code.startsWith("199")) && after.startsWith("-")) {
            return true
        }
        return false
    }

    fun isSpam(body: String, address: String, rules: List<SpamRuleEntity>): Boolean {
        val lowerBody = body.lowercase()
        val lowerAddress = address.lowercase()
        for (rule in rules) {
            if (!rule.isEnabled) continue
            val pat = rule.pattern.trim().lowercase()
            if (pat.isEmpty()) continue
            if (rule.isUrlPattern) {
                if (lowerBody.contains(pat) || lowerAddress.contains(pat)) return true
            } else {
                if (lowerBody.contains(pat) || lowerAddress.contains(pat)) return true
            }
        }
        return false
    }

    fun containsSuspiciousUrl(body: String): Boolean = urlRegex.containsMatchIn(body)

    fun classifyMessage(
        body: String,
        address: String,
        spamRules: List<SpamRuleEntity>
    ): Pair<MessageCategory, String?> {
        if (isSpam(body, address, spamRules)) {
            return MessageCategory.SPAM to null
        }
        val otp = extractOtp(body)
        if (otp != null) {
            return MessageCategory.OTP to otp
        }
        val lowerBody = body.lowercase()
        val lowerAddr = address.lowercase()
        val isBanking = bankingKeywords.any { lowerBody.contains(it) } ||
            bankingSenders.any { lowerAddr.contains(it) }
        if (isBanking) {
            return MessageCategory.BANKING to null
        }
        return MessageCategory.PERSONAL to null
    }
}
