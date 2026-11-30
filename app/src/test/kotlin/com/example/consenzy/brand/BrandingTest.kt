package com.example.consenzy.brand

import com.example.consenzy.session.AppMode
import com.example.consenzy.session.Organization
import org.junit.Assert.assertEquals
import org.junit.Test

class BrandingTest {
    @Test
    fun `logo initials drop a leading OnFi and take the first two words`() {
        assertEquals("DB", Branding.logoInitials("Demo Bank"))
        assertEquals("DB", Branding.logoInitials("OnFi Demo Bank"))
        assertEquals("DL", Branding.logoInitials("OnFi Demo Life Insurance"))
        assertEquals("DF", Branding.logoInitials("onfi demo finance"))
        assertEquals("C", Branding.logoInitials("Consenzy"))
        assertEquals("O", Branding.logoInitials("OnFi"))
        assertEquals("?", Branding.logoInitials(" "))
    }

    @Test
    fun `re_type picks colours and tagline, unknown or null is a bank`() {
        assertEquals(ReType.BANK, ReType.from(null))
        assertEquals(ReType.BANK, ReType.from("Credit union"))
        assertEquals(ReType.NBFC, ReType.from("nbfc"))
        assertEquals(ReType.INSURER, ReType.from("Insurer"))
        assertEquals(ReType.AMC, ReType.from(" AMC "))
        assertEquals(ReType.PAYMENTS, ReType.from("Payments"))

        assertEquals(0xFF1D4ED8, ReType.BANK.primary)
        assertEquals(0xFF1E3A8A, ReType.BANK.primaryDark)
        assertEquals(0xFFEFF4FF, ReType.BANK.tint)
        assertEquals(0xFF0F766E, ReType.NBFC.primary)
        assertEquals(0xFF15803D, ReType.INSURER.primary)
        assertEquals(0xFF6D28D9, ReType.AMC.primary)
        assertEquals(0xFFC2410C, ReType.PAYMENTS.primary)
        assertEquals(0xFFFFF3EC, ReType.PAYMENTS.tint)

        assertEquals("Banking that respects your data", ReType.BANK.tagline)
        assertEquals("Loans in minutes, on your terms", ReType.NBFC.tagline)
        assertEquals("Cover for every stage of life", ReType.INSURER.tagline)
        assertEquals("Invest with clarity", ReType.AMC.tagline)
        assertEquals("Pay anyone, instantly", ReType.PAYMENTS.tagline)
    }

    @Test
    fun `branding from an organisation, with the demo fallback`() {
        assertEquals(Branding("Demo Bank", ReType.BANK), Branding.DEMO)
        assertEquals("DB", Branding.DEMO.initials)
        val nbfc = Branding.from(Organization(slug = "onfi-demo-nbfc", name = "OnFi Demo Finance", reType = "NBFC"))
        assertEquals("DF", nbfc.initials)
        assertEquals("Loans in minutes, on your terms", nbfc.tagline)
        assertEquals("Demo Bank", Branding.from(Organization(name = "  ", reType = null)).orgName)
    }

    @Test
    fun `session server is the default only when a URL was given at build time`() {
        assertEquals(AppMode.IN_APP_DEMO, AppMode.defaultFor("http://10.0.2.2:8787"))
        assertEquals(AppMode.IN_APP_DEMO, AppMode.defaultFor("http://10.0.2.2:8787/"))
        assertEquals(AppMode.SESSION_SERVER, AppMode.defaultFor("https://sessions.example.test/o/onfi-demo-bank"))
        assertEquals(AppMode.SESSION_SERVER, AppMode.defaultFor("http://192.168.1.20:8787"))
    }
}
