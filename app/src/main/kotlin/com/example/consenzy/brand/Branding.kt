package com.example.consenzy.brand

import com.example.consenzy.session.Organization

/**
 * The regulated-entity type of the organisation the app is connected to (`re_type` from `GET /organization`).
 * It decides the colours, the sign-in tagline and the fake banking content. Colours are ARGB.
 */
enum class ReType(
    val wire: String,
    val primary: Long,
    val primaryDark: Long,
    val tint: Long,
    val tagline: String,
) {
    BANK("Bank", 0xFF1D4ED8, 0xFF1E3A8A, 0xFFEFF4FF, "Banking that respects your data"),
    NBFC("NBFC", 0xFF0F766E, 0xFF134E4A, 0xFFE8FAF6, "Loans in minutes, on your terms"),
    INSURER("Insurer", 0xFF15803D, 0xFF14532D, 0xFFECFBF1, "Cover for every stage of life"),
    AMC("AMC", 0xFF6D28D9, 0xFF4C1D95, 0xFFF4EFFF, "Invest with clarity"),
    PAYMENTS("Payments", 0xFFC2410C, 0xFF7C2D12, 0xFFFFF3EC, "Pay anyone, instantly"),
    ;

    companion object {
        /** Unknown or missing types are shown as a bank. */
        fun from(wire: String?): ReType = entries.firstOrNull { it.wire.equals(wire?.trim(), ignoreCase = true) } ?: BANK
    }
}

/** Colours shared by every organisation type (ARGB). */
object Neutrals {
    const val BACKGROUND = 0xFFF4F6F9
    const val SURFACE = 0xFFFFFFFF
    const val TEXT = 0xFF0F172A
    const val SECONDARY_TEXT = 0xFF5B6B80
    const val HAIRLINE = 0xFFE2E8F0
    const val SUCCESS = 0xFF16A34A
    const val WARNING = 0xFFB45309
    const val WARNING_BG = 0xFFFEF3C7
    const val DANGER = 0xFFDC2626

    // Text-on-light variants of success / danger / neutral that keep 4.5:1 contrast on white and on their pill
    // backgrounds (#16A34A on white is only 3.3:1).
    const val SUCCESS_TEXT = 0xFF15803D
    const val SUCCESS_BG = 0xFFDCFCE7
    const val DANGER_TEXT = 0xFFB91C1C
    const val DANGER_BG = 0xFFFEE2E2
    const val NEUTRAL_TEXT = 0xFF334155
    const val NEUTRAL_BG = 0xFFEEF2F6
}

/** What the app shows for the organisation it is connected to. */
data class Branding(val orgName: String, val reType: ReType) {
    val initials: String get() = logoInitials(orgName)
    val tagline: String get() = reType.tagline

    companion object {
        val DEMO: Branding = from(Organization.DEMO)

        fun from(org: Organization): Branding =
            Branding(org.name.trim().ifEmpty { Organization.DEMO.name }, ReType.from(org.reType))

        private val ONFI_PREFIX = Regex("^onfi\\s+", RegexOption.IGNORE_CASE)
        private val SPACES = Regex("\\s+")

        /**
         * Logo initials: drop a leading "OnFi ", then the first letter of the first two remaining words, upper-case.
         * "Demo Bank" → "DB", "OnFi Demo Life Insurance" → "DL".
         */
        fun logoInitials(orgName: String): String =
            orgName.trim()
                .replaceFirst(ONFI_PREFIX, "")
                .split(SPACES)
                .mapNotNull { word -> word.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() }
                .take(2)
                .joinToString("")
                .ifEmpty { "?" }
    }
}
