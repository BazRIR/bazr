package ir.bazr.tv.domain

object PhoneNumberValidator {
    const val OTP_LENGTH: Int = 5
    const val RESEND_COOLDOWN_SEC: Int = 60

    private val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private val ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"
    private val IRAN_NATIONAL_REGEX = Regex("^9\\d{9}$")
    private val OTP_REGEX = Regex("^\\d{$OTP_LENGTH}$")

    fun toAsciiDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            val pIdx = PERSIAN_DIGITS.indexOf(ch)
            if (pIdx != -1) {
                append(pIdx)
                continue
            }
            val aIdx = ARABIC_DIGITS.indexOf(ch)
            if (aIdx != -1) {
                append(aIdx)
                continue
            }
            append(ch)
        }
    }

    /**
     * Normalizes Iranian mobile numbers to E.164 (`+989xxxxxxxxx`).
     * Returns null when the input is not a valid Iranian mobile number.
     */
    fun normalizeIranMobile(raw: String): String? {
        val cleaned = toAsciiDigits(raw)
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")

        val national = when {
            cleaned.startsWith("+98") -> cleaned.removePrefix("+98")
            cleaned.startsWith("0098") -> cleaned.removePrefix("0098")
            cleaned.startsWith("98") && cleaned.length == 12 -> cleaned.removePrefix("98")
            cleaned.startsWith("0") -> cleaned.removePrefix("0")
            else -> cleaned
        }

        if (!IRAN_NATIONAL_REGEX.matches(national)) return null
        return "+98$national"
    }

    fun toLocalFormat(e164: String): String =
        if (e164.startsWith("+98") && e164.length == 13) "0${e164.removePrefix("+98")}" else e164

    fun maskIranMobile(rawOrE164: String): String {
        val normalized = normalizeIranMobile(rawOrE164) ?: return "***"
        val local = toLocalFormat(normalized)
        return "${local.take(4)}***${local.takeLast(4)}"
    }

    fun normalizeOtp(raw: String): String =
        toAsciiDigits(raw).filter { it.isDigit() }.take(OTP_LENGTH)

    fun isValidOtp(raw: String): Boolean =
        OTP_REGEX.matches(toAsciiDigits(raw).trim())
}
