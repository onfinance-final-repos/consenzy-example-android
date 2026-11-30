package com.example.consenzy.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.TimeZone

class FormatTest {
    @Test
    fun `INR amounts use Indian grouping and paise`() {
        assertEquals("₹1,24,560.50", Inr.format(12_456_050))
        assertEquals("₹85,000.00", Inr.format(8_500_000))
        assertEquals("₹312.40", Inr.format(31_240))
        assertEquals("₹30.00", Inr.format(3_000))
        assertEquals("₹0.05", Inr.format(5))
        assertEquals("₹0.00", Inr.format(0))
        assertEquals("₹1,000.00", Inr.format(100_000))
        assertEquals("₹10,00,000.00", Inr.format(100_000_000))
        assertEquals("₹1,00,00,000", Inr.format(1_000_000_000, paise = false))
        assertEquals("₹2,45,80,560.50", Inr.format(2_458_056_050))
        assertEquals("₹1,50,00,000.00", Inr.format(1_500_000_000))
        assertEquals("₹5,00,00,000", Inr.format(5_000_000_000, paise = false))
        assertEquals("1,24,56,050", Inr.group(12_456_050))
        assertEquals("999", Inr.group(999))
    }

    @Test
    fun `credits get a plus, debits a real minus sign`() {
        assertEquals("+₹85,000.00", Inr.signed(8_500_000))
        assertEquals("−₹486.00", Inr.signed(-48_600))
        assertEquals("−₹2,140.00", Inr.signed(-214_000))
    }

    @Test
    fun `names come from the demo customer label`() {
        assertEquals("Asha", Names.firstName("Asha (adult customer)"))
        assertEquals("Kabir", Names.firstName("Kabir, 12 (minor: consent by a verified guardian)"))
        assertEquals("Asha", Names.firstName("Asha (adult customer) · OnFi Demo Bank"))
        assertEquals("CUST-DEMO-0001", Names.firstName("CUST-DEMO-0001"))

        assertEquals("Asha", Names.displayName("Asha (adult customer)"))
        assertEquals("Kabir, 12", Names.displayName("Kabir, 12 (minor: consent by a verified guardian)"))
        assertEquals("Meera Iyer", Names.displayName("Meera Iyer"))

        assertEquals("A", Names.initials("Asha (adult customer)"))
        assertEquals("K", Names.initials("kabir, 12"))
        assertEquals("?", Names.initials("  "))
    }

    @Test
    fun `data categories read as words`() {
        assertEquals("Device ID", Names.dataCategory("device_id"))
        assertEquals("App usage", Names.dataCategory("app_usage"))
        assertEquals("Email", Names.dataCategory("email"))
    }

    @Test
    fun `greeting by hour`() {
        assertEquals("Good morning", Dates.greeting(0))
        assertEquals("Good morning", Dates.greeting(11))
        assertEquals("Good afternoon", Dates.greeting(12))
        assertEquals("Good afternoon", Dates.greeting(16))
        assertEquals("Good evening", Dates.greeting(17))
        assertEquals("Good evening", Dates.greeting(23))
    }

    @Test
    fun `ISO timestamps format as d MMM yyyy in the given zone`() {
        val utc = TimeZone.getTimeZone("UTC")
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        assertEquals("25 Nov 2026", Dates.dayMonthYear("2026-11-25T10:15:00.000Z", utc))
        assertEquals("5 Feb 2027", Dates.dayMonthYear("2027-02-05T00:00:00Z", utc))
        assertEquals("26 Nov 2026", Dates.dayMonthYear("2026-11-25T20:00:00Z", ist)) // 01:30 IST next day
        assertEquals("25 Nov 2026", Dates.dayMonthYear("2026-11-26T01:00:00+05:30", utc))
        assertEquals("1 Jan 2027", Dates.dayMonthYear("2027-01-01", utc))
        assertEquals("25 Nov 2026, 15:45", Dates.dateTime("2026-11-25T10:15:00.123456Z", ist))
        assertNull(Dates.dayMonthYear("not a date"))
        assertNull(Dates.dayMonthYear(null))
    }
}
