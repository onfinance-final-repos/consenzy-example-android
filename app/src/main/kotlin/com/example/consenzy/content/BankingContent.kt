package com.example.consenzy.content

import com.example.consenzy.brand.ReType
import com.example.consenzy.format.Inr

/**
 * The fake banking content of the demo: balances, activity and offers for each organisation type. It lives in the
 * app and never goes to Consenzy. Every number is fictional (the demo customers are wealthy: amounts in crores). Icons are named by meaning ([Glyph]) and mapped to
 * Material icons in the UI layer.
 */
enum class Glyph {
    SEND, RECEIPT, CARD, DOCUMENT, CALENDAR, PLUS_CIRCLE, LOCK_OPEN, DOCUMENT_PLUS, FOLDER, PERSON_PLUS, PLUS, REPEAT,
    ARROW_DOWN_LEFT, ARROW_UP_RIGHT, QR, PEOPLE, PHONE, LOAN, SAVINGS, GOLD, STORE, HEALTH, HEART, WALK, ROCKET, TAX,
    TRENDING_UP, PERCENT, GIFT, WALLET,
}

/** The big card at the top of Home. */
data class Hero(val label: String, val amountPaise: Long, val showPaise: Boolean, val sub: String) {
    val amount: String get() = Inr.format(amountPaise, showPaise)
}

data class QuickAction(val label: String, val glyph: Glyph)

/** One row of Recent activity; [amountPaise] is positive for credits, negative for debits, null for no amount. */
data class Activity(val title: String, val whenText: String, val amountPaise: Long?) {
    val isCredit: Boolean get() = (amountPaise ?: 0) > 0
    val amountText: String? get() = amountPaise?.let(Inr::signed)
    val glyph: Glyph get() = when {
        amountPaise == null -> Glyph.CALENDAR
        amountPaise > 0 -> Glyph.ARROW_DOWN_LEFT
        else -> Glyph.ARROW_UP_RIGHT
    }
}

data class Offer(val title: String, val text: String, val glyph: Glyph)

data class BankingContent(
    val hero: Hero,
    val actions: List<QuickAction>,
    val activity: List<Activity>,
    val offers: List<Offer>,
)

object BankingContents {
    private fun rupees(r: Long, paise: Long = 0) = r * 100 + paise

    /** The content for an organisation type. [firstName] is used for the payments UPI ID. */
    fun forType(type: ReType, firstName: String): BankingContent = when (type) {
        ReType.BANK -> BankingContent(
            Hero("Savings account ••4821", rupees(24_580_560, 50), true, "Available balance"),
            listOf(
                QuickAction("Send money", Glyph.SEND),
                QuickAction("Pay bills", Glyph.RECEIPT),
                QuickAction("Cards", Glyph.CARD),
                QuickAction("Statements", Glyph.DOCUMENT),
            ),
            listOf(
                Activity("Salary credit", "25 Nov", rupees(1_250_000)),
                Activity("Food order", "Today", -rupees(486)),
                Activity("Electricity bill", "24 Nov", -rupees(2_140)),
                Activity("UPI to Ravi", "23 Nov", -rupees(1_200)),
                Activity("Interest credit", "21 Nov", rupees(162_312, 40)),
            ),
            listOf(
                Offer("Pre-approved personal loan", "Up to ₹50,00,000 at 10.5% p.a., money in your account in minutes", Glyph.LOAN),
                Offer("Cashback credit card", "5% back on groceries and bills, no joining fee", Glyph.CARD),
                Offer("Fixed deposit at 7.4%", "444-day deposit, start with ₹1,00,000", Glyph.SAVINGS),
            ),
        )
        ReType.NBFC -> BankingContent(
            Hero("Home loan ••7710", rupees(11_845_800), true, "Outstanding · next EMI ₹1,12,450 on 5 Dec"),
            listOf(
                QuickAction("Pay EMI", Glyph.CALENDAR),
                QuickAction("Loan statement", Glyph.DOCUMENT),
                QuickAction("Top-up loan", Glyph.PLUS_CIRCLE),
                QuickAction("Foreclose", Glyph.LOCK_OPEN),
            ),
            listOf(
                Activity("EMI paid", "5 Nov", -rupees(112_450)),
                Activity("EMI paid", "5 Oct", -rupees(112_450)),
                Activity("Part prepayment", "18 Sep", -rupees(1_000_000)),
                Activity("Loan disbursed", "2 Jul", rupees(15_000_000)),
                Activity("Processing fee", "2 Jul", -rupees(29_500)),
            ),
            listOf(
                Offer("Top-up loan", "Up to ₹25,00,000 more on your current loan, same EMI date", Glyph.PLUS_CIRCLE),
                Offer("Gold loan at 0.9% a month", "Cash against gold in 30 minutes at a branch near you", Glyph.GOLD),
                Offer("Business loan", "Up to ₹2,00,00,000 for your business", Glyph.STORE),
            ),
        )
        ReType.INSURER -> BankingContent(
            Hero("Term life cover", rupees(50_000_000), false, "Policy ••5521 · premium ₹62,400 due 12 Jan"),
            listOf(
                QuickAction("Pay premium", Glyph.CARD),
                QuickAction("File a claim", Glyph.DOCUMENT_PLUS),
                QuickAction("Policy documents", Glyph.FOLDER),
                QuickAction("Add nominee", Glyph.PERSON_PLUS),
            ),
            listOf(
                Activity("Premium paid", "12 Jan", -rupees(62_400)),
                Activity("Claim settled", "3 Dec", rupees(18_240)),
                Activity("Health check-up booked", "28 Nov", null),
                Activity("Policy renewed", "12 Jan", null),
                Activity("Wellness reward", "20 Nov", rupees(500)),
            ),
            listOf(
                Offer("Health top-up", "₹1 crore extra cover from ₹1,499 a month", Glyph.HEALTH),
                Offer("Critical illness rider", "Lump sum on diagnosis of 34 illnesses", Glyph.HEART),
                Offer("Wellness rewards", "Walk 8,000 steps a day, save up to 10% on renewal", Glyph.WALK),
            ),
        )
        ReType.AMC -> BankingContent(
            Hero("Portfolio value", rupees(34_825_310, 75), true, "+₹42,18,420.10 (13.8%) all time"),
            listOf(
                QuickAction("Invest", Glyph.PLUS),
                QuickAction("Start SIP", Glyph.REPEAT),
                QuickAction("Redeem", Glyph.ARROW_DOWN_LEFT),
                QuickAction("Statements", Glyph.DOCUMENT),
            ),
            listOf(
                Activity("SIP · Flexi Cap Fund", "5 Nov", -rupees(50_000)),
                Activity("Dividend · Balanced Advantage", "1 Nov", rupees(124_000)),
                Activity("Redemption · Liquid Fund", "20 Oct", rupees(1_000_000)),
                Activity("SIP · Midcap Fund", "5 Oct", -rupees(25_000)),
                Activity("Lump sum · Index Fund", "12 Sep", -rupees(2_500_000)),
            ),
            listOf(
                Offer("New fund offer: Midcap Opportunities", "Open till 15 Dec, start with ₹500", Glyph.ROCKET),
                Offer("Tax saver (ELSS)", "Save up to ₹46,800 in tax under section 80C", Glyph.TAX),
                Offer("Step-up SIP", "Raise your SIP 10% a year automatically", Glyph.TRENDING_UP),
            ),
        )
        ReType.PAYMENTS -> BankingContent(
            Hero("Linked bank balance", rupees(13_248_900), true, "UPI ID: ${upiHandle(firstName)}@onfipay"),
            listOf(
                QuickAction("Scan & pay", Glyph.QR),
                QuickAction("Pay contacts", Glyph.PEOPLE),
                QuickAction("Recharge", Glyph.PHONE),
                QuickAction("Bills", Glyph.RECEIPT),
            ),
            listOf(
                Activity("Paid to Tea stall", "Today", -rupees(30)),
                Activity("Received from Ravi", "Today", rupees(500)),
                Activity("Mobile recharge", "26 Nov", -rupees(299)),
                Activity("Cashback", "26 Nov", rupees(25)),
                Activity("Electricity bill", "24 Nov", -rupees(1_840)),
            ),
            listOf(
                Offer("10% cashback on bills", "Up to ₹100 on your next electricity or gas bill", Glyph.PERCENT),
                Offer("Refer and earn", "₹100 for you and a friend on their first payment", Glyph.GIFT),
                Offer("Wallet top-up bonus", "Add ₹2,000, get ₹50 back", Glyph.WALLET),
            ),
        )
    }

    /** "Asha" → "asha". */
    fun upiHandle(firstName: String): String =
        firstName.lowercase().filter { it.isLetterOrDigit() }.ifEmpty { "customer" }
}
