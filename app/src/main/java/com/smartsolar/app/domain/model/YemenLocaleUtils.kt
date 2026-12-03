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

    /**
     * Formats server-provided MySQL/PHP timestamps (`yyyy-MM-dd HH:mm:ss`, ISO-8601, or `yyyy-MM-dd`)
     * into a clear Arabic-friendly date and 12-hour time string without relying on device clock.
     */
    fun formatServerDateTime(raw: String?): String {
        val clean = normalizeDigits(raw.orEmpty()).trim()
        if (clean.isBlank()) return ""

        val dateTimePatterns = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy/MM/dd HH:mm:ss",
            "yyyy/MM/dd HH:mm"
        )
        val isoTzPatterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ"
        )

        for (pattern in isoTzPatterns) {
            val parsed = runCatching {
                val sdf = java.text.SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    if (pattern.endsWith("'Z'")) {
                        timeZone = java.util.TimeZone.getTimeZone("UTC")
                    }
                }
                sdf.parse(clean)
            }.getOrNull()
            if (parsed != null) {
                return formatParsedDateAndTime(parsed)
            }
        }

        val normalizedInput = clean.substringBefore(".").replace("T", " ").trim()
        for (pattern in dateTimePatterns) {
            val parsed = runCatching {
                java.text.SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                }.parse(clean) ?: java.text.SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                }.parse(normalizedInput)
            }.getOrNull()
            if (parsed != null) {
                return formatParsedDateAndTime(parsed)
            }
        }

        val dateOnly = runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
            }.parse(clean.take(10))
        }.getOrNull()
        if (dateOnly != null) {
            return java.text.SimpleDateFormat("yyyy/MM/dd", Locale.US).format(dateOnly)
        }

        return clean
    }

    fun formatPreferredDate(raw: String?): String {
        val clean = normalizeDigits(raw.orEmpty()).trim()
        if (clean.isBlank()) return ""
        val parsed = runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
            }.parse(clean.take(10))
        }.getOrNull()
        return if (parsed != null) {
            java.text.SimpleDateFormat("yyyy/MM/dd", Locale.US).format(parsed)
        } else {
            clean
        }
    }

    fun parseIsoDateToUtcMillis(raw: String?): Long? {
        val clean = normalizeDigits(raw.orEmpty()).trim().take(10)
        if (clean.isBlank()) return null
        return runCatching {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            sdf.parse(clean)?.time
        }.getOrNull()
    }

    fun formatUtcMillisToIsoDate(utcMillis: Long): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        return sdf.format(java.util.Date(utcMillis))
    }

    private fun formatParsedDateAndTime(date: java.util.Date): String {
        val cal = java.util.Calendar.getInstance().apply { time = date }
        val datePart = java.text.SimpleDateFormat("yyyy/MM/dd", Locale.US).format(date)
        val hour24 = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val minute = cal.get(java.util.Calendar.MINUTE)
        val period = if (hour24 < 12) "ص" else "م"
        val hour12 = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }
        return String.format(Locale.US, "%s • %02d:%02d %s", datePart, hour12, minute, period)
    }
}
