package com.example.consenzy.content

import com.example.consenzy.brand.ReType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The fake banking content must match the shared design spec exactly (all four example apps show the same). */
class BankingContentTest {
    private fun rows(type: ReType) = BankingContents.forType(type, "Asha").activity.map { listOfNotNull(it.title, it.whenText, it.amountText).joinToString(" · ") }

    @Test
    fun `every type has a hero, four actions, five activity rows and three offers`() {
        ReType.entries.forEach { type ->
            val c = BankingContents.forType(type, "Asha")
            assertEquals(type.name, 4, c.actions.size)
            assertEquals(type.name, 5, c.activity.size)
            assertEquals(type.name, 3, c.offers.size)
        }
    }

    @Test
    fun bank() {
        val c = BankingContents.forType(ReType.BANK, "Asha")
        assertEquals("Savings account ••4821", c.hero.label)
        assertEquals("₹2,45,80,560.50", c.hero.amount)
        assertEquals("Available balance", c.hero.sub)
        assertEquals(listOf("Send money", "Pay bills", "Cards", "Statements"), c.actions.map { it.label })
        assertEquals(
            listOf(
                "Salary credit · 25 Nov · +₹12,50,000.00",
                "Food order · Today · −₹486.00",
                "Electricity bill · 24 Nov · −₹2,140.00",
                "UPI to Ravi · 23 Nov · −₹1,200.00",
                "Interest credit · 21 Nov · +₹1,62,312.40",
            ),
            rows(ReType.BANK),
        )
        assertEquals(listOf("Pre-approved personal loan", "Cashback credit card", "Fixed deposit at 7.4%"), c.offers.map { it.title })
        assertEquals("Up to ₹50,00,000 at 10.5% p.a., money in your account in minutes", c.offers[0].text)
        assertEquals("444-day deposit, start with ₹1,00,000", c.offers[2].text)
        assertTrue(c.activity[0].isCredit)
        assertEquals(Glyph.ARROW_DOWN_LEFT, c.activity[0].glyph)
        assertEquals(Glyph.ARROW_UP_RIGHT, c.activity[1].glyph)
    }

    @Test
    fun nbfc() {
        val c = BankingContents.forType(ReType.NBFC, "Asha")
        assertEquals("Home loan ••7710", c.hero.label)
        assertEquals("₹1,18,45,800.00", c.hero.amount)
        assertEquals("Outstanding · next EMI ₹1,12,450 on 5 Dec", c.hero.sub)
        assertEquals(listOf("Pay EMI", "Loan statement", "Top-up loan", "Foreclose"), c.actions.map { it.label })
        assertEquals(
            listOf(
                "EMI paid · 5 Nov · −₹1,12,450.00",
                "EMI paid · 5 Oct · −₹1,12,450.00",
                "Part prepayment · 18 Sep · −₹10,00,000.00",
                "Loan disbursed · 2 Jul · +₹1,50,00,000.00",
                "Processing fee · 2 Jul · −₹29,500.00",
            ),
            rows(ReType.NBFC),
        )
        assertEquals("Up to ₹25,00,000 more on your current loan, same EMI date", c.offers[0].text)
        assertEquals("Up to ₹2,00,00,000 for your business", c.offers[2].text)
        assertEquals(listOf("Top-up loan", "Gold loan at 0.9% a month", "Business loan"), c.offers.map { it.title })
    }

    @Test
    fun `insurer, with rows that have no amount`() {
        val c = BankingContents.forType(ReType.INSURER, "Asha")
        assertEquals("Term life cover", c.hero.label)
        assertEquals("₹5,00,00,000", c.hero.amount)
        assertEquals("Policy ••5521 · premium ₹62,400 due 12 Jan", c.hero.sub)
        assertEquals(
            listOf(
                "Premium paid · 12 Jan · −₹62,400.00",
                "Claim settled · 3 Dec · +₹18,240.00",
                "Health check-up booked · 28 Nov",
                "Policy renewed · 12 Jan",
                "Wellness reward · 20 Nov · +₹500.00",
            ),
            rows(ReType.INSURER),
        )
        assertNull(c.activity[2].amountText)
        assertEquals(Glyph.CALENDAR, c.activity[3].glyph)
        assertEquals(listOf("Pay premium", "File a claim", "Policy documents", "Add nominee"), c.actions.map { it.label })
        assertEquals("₹1 crore extra cover from ₹1,499 a month", c.offers[0].text)
    }

    @Test
    fun amc() {
        val c = BankingContents.forType(ReType.AMC, "Asha")
        assertEquals("Portfolio value", c.hero.label)
        assertEquals("₹3,48,25,310.75", c.hero.amount)
        assertEquals("+₹42,18,420.10 (13.8%) all time", c.hero.sub)
        assertEquals(
            listOf(
                "SIP · Flexi Cap Fund · 5 Nov · −₹50,000.00",
                "Dividend · Balanced Advantage · 1 Nov · +₹1,24,000.00",
                "Redemption · Liquid Fund · 20 Oct · +₹10,00,000.00",
                "SIP · Midcap Fund · 5 Oct · −₹25,000.00",
                "Lump sum · Index Fund · 12 Sep · −₹25,00,000.00",
            ),
            rows(ReType.AMC),
        )
        assertEquals(listOf("Invest", "Start SIP", "Redeem", "Statements"), c.actions.map { it.label })
        assertEquals("Save up to ₹46,800 in tax under section 80C", c.offers[1].text)
    }

    @Test
    fun `payments, with the UPI ID from the first name`() {
        val c = BankingContents.forType(ReType.PAYMENTS, "Asha")
        assertEquals("Linked bank balance", c.hero.label)
        assertEquals("₹1,32,48,900.00", c.hero.amount)
        assertEquals("UPI ID: asha@onfipay", c.hero.sub)
        assertEquals("UPI ID: kabir@onfipay", BankingContents.forType(ReType.PAYMENTS, "Kabir").hero.sub)
        assertEquals(listOf("Scan & pay", "Pay contacts", "Recharge", "Bills"), c.actions.map { it.label })
        assertEquals(
            listOf(
                "Paid to Tea stall · Today · −₹30.00",
                "Received from Ravi · Today · +₹500.00",
                "Mobile recharge · 26 Nov · −₹299.00",
                "Cashback · 26 Nov · +₹25.00",
                "Electricity bill · 24 Nov · −₹1,840.00",
            ),
            rows(ReType.PAYMENTS),
        )
        assertEquals(listOf("10% cashback on bills", "Refer and earn", "Wallet top-up bonus"), c.offers.map { it.title })
    }
}
