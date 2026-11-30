package com.example.consenzy.journeys

import com.example.consenzy.journeys.SignUp.Field
import com.example.consenzy.session.SignUpRequest
import `in`.onfinance.consent.core.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** "Open an account" is validated on the device with the session server's rules and messages (`parseSignup`). */
class SignUpTest {
    private val valid = SignUp.Form(fullName = "Asha Verma", phone = "9812345678")

    @Test
    fun `the server's messages, in the server's order`() {
        assertEquals("Enter your full name.", SignUp.firstProblem(SignUp.Form(fullName = "   ", phone = "123")))
        assertEquals("Enter a 10-digit Indian mobile number.", SignUp.firstProblem(valid.copy(phone = "")))
        assertEquals("Enter a valid email address, or leave it empty.", SignUp.firstProblem(valid.copy(email = "asha@example")))
        assertEquals("Your name must be 200 characters or fewer.", SignUp.firstProblem(valid.copy(fullName = "A".repeat(201))))
        assertNull(SignUp.firstProblem(valid))
        assertNull(SignUp.firstProblem(valid.copy(email = "  asha@example.test ")))

        val all = SignUp.problems(SignUp.Form(fullName = "", phone = "12345", email = "nope"))
        assertEquals(listOf(Field.NAME, Field.PHONE, Field.EMAIL), all.keys.toList())
    }

    @Test
    fun `mobile numbers - 10 digits starting 6 to 9, with an optional +91 or 0`() {
        assertEquals("9812345678", SignUp.phoneDigits("9812345678"))
        assertEquals("6123456789", SignUp.phoneDigits("61234 56789"))
        assertEquals("9812345678", SignUp.phoneDigits("+91 98123-45678"))
        assertEquals("9812345678", SignUp.phoneDigits("09812345678"))
        assertNull(SignUp.phoneDigits("5812345678")) // must start 6-9
        assertNull(SignUp.phoneDigits("981234567")) // 9 digits
        assertNull(SignUp.phoneDigits("98123456789")) // 11 digits
        assertNull(SignUp.phoneDigits("+44 7700 900123"))

        // The +91 field keeps 10 digits while typing, and strips a pasted prefix.
        assertEquals("9812345678", SignUp.cleanPhoneInput("98123 45678"))
        assertEquals("9812345678", SignUp.cleanPhoneInput("+91 98123 45678"))
        assertEquals("9812345678", SignUp.cleanPhoneInput("098123-45678"))
        assertEquals("9812345678", SignUp.cleanPhoneInput("981234567890"))
    }

    @Test
    fun `the request carries the typed digits, a tidy name, no empty email, and the language`() {
        assertEquals(
            SignUpRequest(fullName = "Asha Verma", phone = "9812345678", email = null, preferredLanguage = "en"),
            SignUp.request(valid.copy(fullName = "  Asha   Verma ")),
        )
        assertEquals(
            SignUpRequest(fullName = "Asha Verma", phone = "9812345678", email = "asha@example.test", preferredLanguage = "hi"),
            SignUp.request(valid.copy(phone = "+91 98123 45678", email = " asha@example.test", language = Language.HI)),
        )
        try {
            SignUp.request(valid.copy(phone = "12"))
            fail("an invalid form must not become a request")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("10-digit"))
        }
    }
}
