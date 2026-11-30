package com.example.consenzy.journeys

import com.example.consenzy.session.ConsenzySessions
import com.example.consenzy.session.SessionBackend
import com.example.consenzy.session.SignedInSession
import `in`.onfinance.consent.core.ActingAs
import `in`.onfinance.consent.core.Consent
import `in`.onfinance.consent.core.ConsentApiException
import `in`.onfinance.consent.core.DataRequest
import `in`.onfinance.consent.core.DataRequestDetails
import `in`.onfinance.consent.core.Notice
import `in`.onfinance.consent.core.Principal

/**
 * Consent for a child (DPDP Act s.9), plus nomination (s.14).
 *
 * Consent for a child or a person with disability can only be given by a parent or lawful guardian. Your backend
 * authenticates the guardian and mints the session with `acting_as = guardian`. A session minted for the child itself
 * is refused with HTTP 422, which the SDK exposes as `ConsentApiException.isGuardianRequired`.
 */
object GuardianConsent {
    /** The synthetic minor in the demo data (and the session server's default allow-list). */
    const val CHILD_REF = "CUST-DEMO-CHILD-7"

    /** True when the server refused because only a guardian session may give consent for this principal (HTTP 422). */
    fun isGuardianRefusal(e: Throwable): Boolean = e is ConsentApiException && e.isGuardianRequired

    /** What a child's own session shows instead of consent switches, and after a guardian-required refusal. */
    fun guardianRequiredMessage(childFirstName: String): String =
        "A parent or guardian must give consent for $childFirstName (DPDP Act s.9)."

    /** What happened when the child's own session tried to give consent. */
    data class ChildAttempt(val me: Principal, val refusal: ConsentApiException?)

    /**
     * Step 1: a session minted as the child (`acting_as = data_principal`). `me().needsGuardianSession` is true, and
     * `giveConsent` fails with HTTP 422 "…must be minted with acting_as=guardian (s.9)".
     */
    suspend fun tryAsChild(backend: SessionBackend): ChildAttempt {
        val child = ConsenzySessions.open(backend, CHILD_REF, ActingAs.DATA_PRINCIPAL)
        try {
            val me = child.consent.me()
            val notice = child.consent.currentNotice()
            return try {
                child.consent.giveConsent(notice.id, listOf(notice.purposes.first().id))
                ChildAttempt(me, refusal = null) // not expected: the server should have refused
            } catch (e: ConsentApiException) {
                if (!e.isGuardianRequired) throw e
                ChildAttempt(me, refusal = e)
            }
        } finally {
            child.logout()
        }
    }

    /** Step 2: after your backend has authenticated the parent, it mints `acting_as = guardian` for the child. */
    suspend fun openGuardianSession(backend: SessionBackend): SignedInSession =
        ConsenzySessions.open(backend, CHILD_REF, ActingAs.GUARDIAN)

    /** Step 3: the guardian records consent for the purposes they switched on. */
    suspend fun consentAsGuardian(guardian: SignedInSession, notice: Notice, purposeIds: Set<String>): List<Consent> {
        check(guardian.consent.me().isGuardianSession) { "not a guardian session" }
        return guardian.consent.giveConsent(notice.id, notice.purposes.map { it.id }.filter { it in purposeIds })
    }

    /** s.14: nominate someone to exercise the principal's rights on death or incapacity (email or E.164 phone). */
    suspend fun nominate(
        session: SignedInSession,
        nomineeName: String,
        relationship: String,
        nomineePhone: String?,
        nomineeEmail: String?,
    ): DataRequest = session.consent.fileDataRequest(
        DataRequestDetails.Nomination(
            nomineeName = nomineeName,
            relationship = relationship,
            nomineeEmail = nomineeEmail?.trim()?.takeIf { it.isNotEmpty() },
            nomineePhone = nomineePhone?.trim()?.takeIf { it.isNotEmpty() },
        ),
    )
}
