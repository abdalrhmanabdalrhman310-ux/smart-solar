package com.smartsolar.app.domain.model

import java.util.Locale

object YemenLocaleUtils {

    val YEMEN_GOVERNORATES: List<String> = listOf(
        "صنعاء",
        "عدن",
        "تعز",
        "الحديدة",
        "إب",
        "ذمار",
        "المكلا - حضرموت",
        "مأرب",
        "عمران",
        "حجة",
        "صعدة",
        "البيضاء",
        "لحج",
        "أبين",
        "شبوة",
        "الضالع",
        "المحويت",
        "ريمة",
        "المهرة",
        "الجوف",
        "سقطرى"
    )

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun cleanPhone(raw: String): String {
        return normalizeDigits(raw)
            .trim()
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")
    }

    /**
     * Supports Yemeni mobile numbers (70, 71, 73, 77, 78 + 7 digits, with optional 967 / +967 / 00967 / leading 0)
     * and Yemeni landline numbers (01-07 + 6-7 digits).
     */
    fun isValidYemeniPhone(raw: String): Boolean {
        val cleaned = cleanPhone(raw)
        if (cleaned.isEmpty()) return false
        val mobileRegex = Regex("^(?:00967|\\+?967)?0?7[01378]\\d{7}$")
        val landlineRegex = Regex("^(?:00967|\\+?967)?0[1-7]\\d{6,7}$")
        return mobileRegex.matches(cleaned) || landlineRegex.matches(cleaned)
    }

    @Volatile
    var activeCurrencyCode: String = "YER"
        private set

    fun updatePlatformCurrency(currencyCode: String?) {
        val normalized = currencyCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() } ?: return
        activeCurrencyCode = normalized
    }

    fun currencyLabel(currencyCode: String = activeCurrencyCode): String {
        return when (currencyCode.trim().uppercase()) {
            "SAR", "ر.س" -> "ر.س"
            "USD", "$" -> "$"
            "EUR", "€" -> "€"
            "YER", "ر.ي", "" -> "ر.ي"
            else -> currencyCode.trim()
        }
    }

    fun formatMoney(amount: Double, currencyCode: String = activeCurrencyCode): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val rounded = kotlin.math.round(safe)
        val unit = currencyLabel(currencyCode)
        return if (kotlin.math.abs(safe - rounded) < 0.01) {
            String.format(Locale.US, "%,.0f %s", rounded, unit)
        } else {
            String.format(Locale.US, "%,.2f %s", safe, unit)
        }
    }

    fun formatYer(amount: Double): String = formatMoney(amount, activeCurrencyCode)
}
