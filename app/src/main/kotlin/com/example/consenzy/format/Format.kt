package com.example.consenzy.format

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Indian rupee amounts with Indian digit grouping: `₹1,24,560.50`. Amounts are in paise to stay exact. */
object Inr {
    private const val MINUS = '−'

    /** `₹1,24,560.50`, or `₹1,00,00,000` with [paise] = false. Negative amounts get a leading `−`. */
    fun format(amountPaise: Long, paise: Boolean = true): String {
        val abs = Math.abs(amountPaise)
        val rupees = group(abs / 100)
        val text = if (paise) "₹$rupees.${(abs % 100).toString().padStart(2, '0')}" else "₹$rupees"
        return if (amountPaise < 0) "$MINUS$text" else text
    }

    /** Credits `+₹85,000.00`, debits `−₹486.00` (U+2212). */
    fun signed(amountPaise: Long): String = if (amountPaise >= 0) "+" + format(amountPaise) else format(amountPaise)

    /** Indian grouping: the last three digits, then pairs. 12456050 → "1,24,56,050". */
    fun group(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val head = digits.dropLast(3)
        val pairs = head.reversed().chunked(2).joinToString(",").reversed()
        return "$pairs,${digits.takeLast(3)}"
    }
}

/** Names derived from a demo customer's label, e.g. "Kabir, 12 (minor: consent by a verified guardian)". */
object Names {
    private val SPACES = Regex("\\s+")

    /** The first word without punctuation: "Kabir, 12 (minor…)" → "Kabir". */
    fun firstName(label: String): String =
        label.trim().split(SPACES).firstOrNull().orEmpty().trim { !it.isLetterOrDigit() }

    /** The label up to the first "(": "Kabir, 12 (minor…)" → "Kabir, 12"; "Asha (adult customer)" → "Asha". */
    fun displayName(label: String): String =
        label.substringBefore('(').trim().trimEnd(',', '·', '-', ':').trim().ifEmpty { label.trim() }

    /** Avatar initials: the first letter of the first word, upper-case. */
    fun initials(label: String): String = firstName(label).firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    /** A data category code as a chip label: "device_id" → "Device ID", "app_usage" → "App usage". */
    fun dataCategory(code: String): String =
        code.split('_').filter { it.isNotEmpty() }.mapIndexed { i, w ->
            when {
                w.equals("id", ignoreCase = true) -> "ID"
                i == 0 -> w.replaceFirstChar { it.uppercase() }
                else -> w
            }
        }.joinToString(" ")
}

/** Greeting and dates. java.time needs API 26 and this app supports 24, so dates are parsed by hand. */
object Dates {
    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val ISO = Regex(
        "^(\\d{4})-(\\d{2})-(\\d{2})(?:[T ](\\d{2}):(\\d{2})(?::(\\d{2})(?:\\.(\\d{1,9}))?)?)?\\s*(Z|[+-]\\d{2}:?\\d{2})?$",
    )

    /** `Good morning` before 12:00, `Good afternoon` from 12:00 to 17:00, `Good evening` after. */
    fun greeting(hourOfDay: Int): String = when {
        hourOfDay < 12 -> "Good morning"
        hourOfDay < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    /** Epoch milliseconds of an ISO-8601 timestamp ("2026-11-25T10:15:00.000Z", "…+05:30", or a date); null if not one. */
    fun parseIso(text: String?): Long? {
        val m = ISO.matchEntire(text?.trim() ?: return null) ?: return null
        val g = m.groupValues
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(g[1].toInt(), g[2].toInt() - 1, g[3].toInt(), g[4].ifEmpty { "0" }.toInt(), g[5].ifEmpty { "0" }.toInt(), g[6].ifEmpty { "0" }.toInt())
            set(Calendar.MILLISECOND, g[7].take(3).padEnd(3, '0').toInt())
        }
        val offset = g[8]
        val offsetMinutes = when {
            offset.isEmpty() || offset == "Z" -> 0
            else -> {
                val digits = offset.drop(1).replace(":", "")
                val minutes = digits.take(2).toInt() * 60 + digits.drop(2).toInt()
                if (offset[0] == '-') -minutes else minutes
            }
        }
        return cal.timeInMillis - offsetMinutes * 60_000L
    }

    /** "25 Nov 2026" in [zone] (the device's by default); null when [iso] is not a timestamp. */
    fun dayMonthYear(iso: String?, zone: TimeZone = TimeZone.getDefault()): String? {
        val ms = parseIso(iso) ?: return null
        val cal = Calendar.getInstance(zone).apply { timeInMillis = ms }
        return "${cal.get(Calendar.DAY_OF_MONTH)} ${MONTHS[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR)}"
    }

    /** "25 Nov 2026, 10:15" for session details. */
    fun dateTime(iso: String?, zone: TimeZone = TimeZone.getDefault()): String? {
        val ms = parseIso(iso) ?: return null
        val cal = Calendar.getInstance(zone).apply { timeInMillis = ms }
        val time = String.format(Locale.ROOT, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        return "${dayMonthYear(iso, zone)}, $time"
    }
}
