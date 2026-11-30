package com.example.consenzy

import com.example.consenzy.TestSupport.ADULT
import com.example.consenzy.TestSupport.CHILD
import com.example.consenzy.format.Names
import com.example.consenzy.session.ConsenzySessions
import com.example.consenzy.journeys.ConsentCheck
import com.example.consenzy.journeys.ConsentCollection
import com.example.consenzy.journeys.GuardianConsent
import com.example.consenzy.journeys.Preferences
import com.example.consenzy.journeys.RightsRequests
import com.example.consenzy.journeys.RightsRequests.Right
import com.example.consenzy.journeys.RightsRequests.Tone
import `in`.onfinance.consent.core.ConsentStatus
import `in`.onfinance.consent.core.RequestStatus
import `in`.onfinance.consent.core.Language
import `in`.onfinance.consent.core.RequestType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** The SDK logic behind each screen, end to end against the in-app demo (the real SDK over the demo transport). */
class JourneysTest {
    private val clock = FakeClock()
    private val backend = TestSupport.demoBackend(clock)
    private val adult = runBlocking { ConsenzySessions.open(backend, ADULT) }

    @Test
    fun `journey 1 - notice with language fallback, then consent for the selected purposes only`(): Unit = runBlocking {
        val hi = ConsentCollection.loadNotice(adult.consent, Language.HI)
        assertFalse(ConsentCollection.isFallback(Language.HI, hi))
        val ta = ConsentCollection.loadNotice(adult.consent, Language.TA)
        assertTrue(ConsentCollection.isFallback(Language.TA, ta))

        val marketing = hi.purposes.first { it.code == "marketing" }
        val credit = hi.purposes.first { it.code == "credit_offers" }
        // Selection order does not matter; the notice order is kept.
        val granted = ConsentCollection.recordConsent(adult.consent, hi, linkedSetOf(credit.id, marketing.id))
        assertEquals(listOf("marketing", "credit_offers"), granted.map { it.purposeCode })
    }

    @Test
    fun `journey 2 - offers are sent only while marketing consent is active, with ledger evidence`(): Unit = runBlocking {
        assertTrue(ConsentCheck.sendOffers(adult) is ConsentCheck.Outcome.Blocked)

        val notice = ConsentCollection.loadNotice(adult.consent, Language.EN)
        val consent = ConsentCollection.recordConsent(adult.consent, notice, setOf(notice.purposes.first { it.code == "marketing" }.id)).single()

        val sent = ConsentCheck.sendOffers(adult)
        assertTrue(sent is ConsentCheck.Outcome.Sent)
        assertEquals(consent.id, sent.check.consentId)
        assertEquals("consent", sent.check.basis)
        assertEquals(64, sent.check.ledgerHash!!.length)
        assertNotNull(sent.check.ledgerEventId)

        Preferences.withdraw(adult.consent, consent.id, "No more offers")
        assertTrue(ConsentCheck.sendOffers(adult) is ConsentCheck.Outcome.Blocked)
    }

    @Test
    fun `journey 3 - preferences list active consents and withdraw with a reason`(): Unit = runBlocking {
        val notice = ConsentCollection.loadNotice(adult.consent, Language.EN)
        ConsentCollection.recordConsent(adult.consent, notice, notice.purposes.map { it.id }.toSet())
        val active = Preferences.activeConsents(adult.consent)
        assertEquals(3, active.size)
        assertEquals("Marketing messages", Preferences.purposeNames(adult.consent)["marketing"])

        val withdrawn = Preferences.withdraw(adult.consent, active.first().id, "  ")
        assertEquals(ConsentStatus.WITHDRAWN, withdrawn.status)
        assertEquals(null, withdrawn.withdrawalReason) // blank reason is not sent
        assertEquals(2, Preferences.activeConsents(adult.consent).size)
    }

    @Test
    fun `journey 4 - file access, correction, erasure, grievance and track them with the WhatsApp request`(): Unit = runBlocking {
        val access = RightsRequests.fileAccess(adult.consent, note = " ")
        val correction = RightsRequests.fileCorrection(adult.consent, "address_line_1", "12 MG Road", note = null)
        val erasure = RightsRequests.fileErasure(adult.consent, reason = "Closed my account")
        val grievance = RightsRequests.fileGrievance(adult.consent, "My erasure request was not completed", relatedRequestId = erasure.id)
        assertEquals(RequestType.CORRECTION, correction.requestType)
        assertEquals(RequestType.GRIEVANCE, grievance.requestType)

        val history = RightsRequests.history(adult.consent)
        assertEquals(5, history.size)
        assertEquals(setOf(access.id, correction.id, erasure.id, grievance.id), history.filter { it.channel == "app" }.map { it.id }.toSet())
        val whatsapp = history.single { it.channel == "whatsapp" }
        assertTrue(RightsRequests.summary(whatsapp).startsWith("erasure · in_progress · whatsapp · "))

        clock.advanceSeconds(61)
        assertTrue(RightsRequests.history(adult.consent).filter { it.channel == "app" }.all { !it.status.isOpen })
    }

    @Test
    fun `journey 5 - child refused, guardian consents, guardian files a nomination`(): Unit = runBlocking {
        val attempt = GuardianConsent.tryAsChild(backend)
        assertTrue(attempt.me.needsGuardianSession)
        assertNotNull(attempt.refusal)
        assertTrue(attempt.refusal!!.isGuardianRequired)

        val guardian = GuardianConsent.openGuardianSession(backend)
        val notice = guardian.consent.currentNotice()
        val granted = GuardianConsent.consentAsGuardian(guardian, notice, setOf(notice.purposes[1].id))
        assertEquals(listOf("analytics"), granted.map { it.purposeCode })

        val nomination = GuardianConsent.nominate(guardian, "Asha Rao", "mother", nomineePhone = "+919812345678", nomineeEmail = "")
        assertEquals(RequestType.NOMINATION, nomination.requestType)
        assertEquals("+919812345678", nomination.details["nominee_phone"].toString().trim('"'))
        guardian.logout()
    }

    @Test
    fun `first run - shown until the customer has answered, and the offers nudge records marketing only`(): Unit = runBlocking {
        assertTrue(ConsentCollection.hasNeverConsented(adult.consent)) // the seeded WhatsApp request is not a consent
        val notice = ConsentCollection.loadNotice(adult.consent, Language.EN)
        val granted = ConsentCollection.recordPurposeCodes(adult.consent, notice, setOf(ConsentCheck.PURPOSE))
        assertEquals(listOf("marketing"), granted.map { it.purposeCode })
        assertFalse(ConsentCollection.hasNeverConsented(adult.consent))
        val sent = ConsentCheck.sendOffers(adult)
        assertTrue(sent is ConsentCheck.Outcome.Sent)
        assertEquals(sent.check.ledgerHash!!.take(10) + "…", ConsentCheck.ledgerPreview(sent.check.ledgerHash))

        // A withdrawn consent still counts as answered: the first-run screen does not come back.
        Preferences.withdraw(adult.consent, granted.single().id, reason = null)
        assertFalse(ConsentCollection.hasNeverConsented(adult.consent))
        assertTrue(ConsentCheck.sendOffers(adult) is ConsentCheck.Outcome.Blocked)
    }

    @Test
    fun `privacy - one switch per notice purpose, on while its consent is active`(): Unit = runBlocking {
        val notice = ConsentCollection.loadNotice(adult.consent, Language.EN)
        val analytics = notice.purposes.first { it.code == "analytics" }
        val consent = ConsentCollection.recordConsent(adult.consent, notice, setOf(analytics.id)).single()

        val rows = Preferences.rows(notice, Preferences.allConsents(adult.consent))
        assertEquals(listOf("marketing", "analytics", "credit_offers"), rows.map { it.purpose.code })
        assertEquals(listOf(false, true, false), rows.map { it.isOn })
        assertEquals(consent.id, rows[1].active!!.id)

        // The Hindi notice has the same purposes, so the switches still match.
        val hindi = ConsentCollection.loadNotice(adult.consent, Language.HI)
        assertEquals(listOf(false, true, false), Preferences.rows(hindi, Preferences.allConsents(adult.consent)).map { it.isOn })

        Preferences.withdraw(adult.consent, consent.id, "Not needed")
        assertTrue(Preferences.rows(notice, Preferences.allConsents(adult.consent)).none { it.isOn })
    }

    @Test
    fun `rights - each form validates its required fields and files through fileDataRequest`(): Unit = runBlocking {
        assertNull(RightsRequests.Form(Right.ACCESS).missing)
        assertNull(RightsRequests.Form(Right.ERASURE).missing)
        assertNotNull(RightsRequests.Form(Right.CORRECTION, fieldName = "Address").missing)
        assertNotNull(RightsRequests.Form(Right.GRIEVANCE).missing)
        assertEquals(
            "Add a mobile number or an email for your nominee.",
            RightsRequests.Form(Right.NOMINATION, nomineeName = "Meera Rao", relationship = "Sister").missing,
        )

        val forms = listOf(
            RightsRequests.Form(Right.ACCESS, note = "Please send a summary"),
            RightsRequests.Form(Right.CORRECTION, fieldName = "Address line 1", value = "12 MG Road"),
            RightsRequests.Form(Right.ERASURE),
            RightsRequests.Form(Right.GRIEVANCE, note = "My card was blocked without notice"),
            RightsRequests.Form(Right.NOMINATION, nomineeName = "Meera Rao", relationship = "Sister", phone = "98123 45678"),
        )
        forms.forEach { assertNull(it.right.name, it.missing) }
        val filed = forms.map { RightsRequests.file(adult.consent, it) }
        assertEquals(Right.entries.map { it.type }, filed.map { it.requestType })
        assertTrue(filed.all { it.channel == "app" && it.status == RequestStatus.RECEIVED })
        assertEquals("\"12 MG Road\"", (filed[1].details["fields"] as kotlinx.serialization.json.JsonObject)["address_line_1"].toString())
        assertEquals("+919812345678", filed[4].details["nominee_phone"].toString().trim('"'))
        assertEquals(6, RightsRequests.history(adult.consent).size) // five filed + the seeded WhatsApp erasure
    }

    @Test
    fun `rights - labels, field names, phone numbers and status pills`() {
        assertEquals("address_line_1", RightsRequests.fieldKey("Address line 1"))
        assertEquals("email", RightsRequests.fieldKey("  Email "))
        assertEquals("field_2nd_phone", RightsRequests.fieldKey("2nd phone"))
        assertNull(RightsRequests.fieldKey(" -- "))

        assertEquals("+919812345678", RightsRequests.normalisePhone("98123 45678"))
        assertEquals("+919812345678", RightsRequests.normalisePhone("09812345678"))
        assertEquals("+919812345678", RightsRequests.normalisePhone("91 98123-45678"))
        assertEquals("+447700900123", RightsRequests.normalisePhone("+44 7700 900123"))
        assertNull(RightsRequests.normalisePhone(" "))

        assertEquals("Received" to Tone.NEUTRAL, RightsRequests.statusLabel(RequestStatus.RECEIVED) to RightsRequests.statusTone(RequestStatus.RECEIVED))
        assertEquals("In progress" to Tone.WARNING, RightsRequests.statusLabel(RequestStatus.IN_PROGRESS) to RightsRequests.statusTone(RequestStatus.IN_PROGRESS))
        assertEquals("Completed" to Tone.SUCCESS, RightsRequests.statusLabel(RequestStatus.COMPLETED) to RightsRequests.statusTone(RequestStatus.COMPLETED))
        assertEquals(Tone.DANGER, RightsRequests.statusTone(RequestStatus.REJECTED))
        assertEquals(Tone.DANGER, RightsRequests.statusTone(RequestStatus.WITHDRAWN))

        assertEquals("WhatsApp", RightsRequests.channelLabel("whatsapp"))
        assertEquals("app", RightsRequests.channelLabel("app"))
        assertEquals("app", RightsRequests.channelLabel(null))
        assertEquals("branch", RightsRequests.channelLabel("branch"))
        assertEquals(
            listOf("rights-row-access", "rights-row-correction", "rights-row-erasure", "rights-row-grievance", "rights-row-nomination"),
            Right.entries.map { it.testTag },
        )
    }

    @Test
    fun `a minor signed in as the child is refused with guardian-required, shown as the s9 message`(): Unit = runBlocking {
        val customer = backend.demoCustomers().single { it.externalRef == CHILD }
        assertTrue(customer.actsThroughGuardian)
        val child = ConsenzySessions.open(backend, CHILD)
        val notice = ConsentCollection.loadNotice(child.consent, Language.EN)
        try {
            ConsentCollection.recordConsent(child.consent, notice, setOf(notice.purposes[0].id))
            fail("a child's own session must be refused")
        } catch (e: Exception) {
            assertTrue(GuardianConsent.isGuardianRefusal(e))
        }
        assertEquals(
            "A parent or guardian must give consent for Kabir (DPDP Act s.9).",
            GuardianConsent.guardianRequiredMessage(Names.firstName(customer.label)),
        )
    }
}
