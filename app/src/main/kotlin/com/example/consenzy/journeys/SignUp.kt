package com.example.consenzy.journeys

import com.example.consenzy.session.SignUpRequest
import `in`.onfinance.consent.core.Language

/**
 * "Open an account": the form, validated on the device with the same rules and messages as the session server's
 * `POST /signup`, and the request sent to it. The server stays the authority: its `detail` is shown when it refuses.
 */
object SignUp {
    const val NAME_MAX = 200

    const val NAME_MISSING = "Enter your full name."
    const val NAME_TOO_LONG = "Your name must be $NAME_MAX characters or fewer."
    const val PHONE_INVALID = "Enter a 10-digit Indian mobile number."
    const val EMAIL_INVALID = "Enter a valid email address, or leave it empty."

    /** Same as the server: optional +91 or 0, then 10 digits starting 6-9 (spaces and dashes ignored). */
    private val PHONE = Regex("^(?:\\+91|0)?([6-9]\\d{9})$")
    private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val SPACES = Regex("\\s+")

    enum class Field { NAME, PHONE, EMAIL }

    data class Form(
        val fullName: String = "",
        val phone: String = "",
        val email: String = "",
        val language: Language = Language.EN,
    )

    /** "  Asha   Verma " → "Asha Verma". */
    fun normaliseName(name: String): String = name.trim().replace(SPACES, " ")

    /** The 10-digit national number, or null when it is not an Indian mobile number. */
    fun phoneDigits(input: String): String? = PHONE.matchEntire(input.replace(Regex("[\\s-]"), ""))?.groupValues?.get(1)

    /**
     * What the +91 mobile field keeps while typing: digits only, at most 10; a pasted "+91…" or "0…" loses its prefix.
     */
    fun cleanPhoneInput(input: String): String {
        val digits = input.filter { it.isDigit() }
        val national = when {
            digits.length > 10 && digits.startsWith("91") -> digits.drop(2)
            digits.length > 10 && digits.startsWith("0") -> digits.drop(1)
            else -> digits
        }
        return national.take(10)
    }

    /** Every problem, field by field, with the server's messages (in the server's order). */
    fun problems(form: Form): Map<Field, String> = buildMap {
        val name = normaliseName(form.fullName)
        when {
            name.isEmpty() -> put(Field.NAME, NAME_MISSING)
            name.length > NAME_MAX -> put(Field.NAME, NAME_TOO_LONG)
        }
        if (phoneDigits(form.phone) == null) put(Field.PHONE, PHONE_INVALID)
        val email = form.email.trim()
        if (email.isNotEmpty() && !EMAIL.matches(email)) put(Field.EMAIL, EMAIL_INVALID)
    }

    /** The first problem, as the server would report it, or null when the form can be sent. */
    fun firstProblem(form: Form): String? = problems(form).values.firstOrNull()

    /** The `POST /signup` body for a valid form: phone as its 10 digits (the server adds +91), no email when empty. */
    fun request(form: Form): SignUpRequest {
        require(firstProblem(form) == null) { firstProblem(form)!! }
        return SignUpRequest(
            fullName = normaliseName(form.fullName),
            phone = phoneDigits(form.phone)!!,
            email = form.email.trim().ifEmpty { null },
            preferredLanguage = if (form.language == Language.HI) "hi" else "en",
        )
    }
}
