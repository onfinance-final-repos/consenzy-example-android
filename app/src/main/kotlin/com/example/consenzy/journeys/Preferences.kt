package com.example.consenzy.journeys

import `in`.onfinance.consent.core.Consent
import `in`.onfinance.consent.core.ConsentSession
import `in`.onfinance.consent.core.Notice
import `in`.onfinance.consent.core.NoticePurpose

/**
 * The Privacy centre's "Your consents": one switch per notice purpose. Withdrawing must be as easy as giving
 * (DPDP s.6(4)).
 */
object Preferences {
    /** `GET /v1/me/consents?active_only=true`, newest first. */
    suspend fun activeConsents(session: ConsentSession): List<Consent> = session.listConsents(activeOnly = true)

    /** `GET /v1/me/consents`: every status (active, withdrawn, superseded), newest first. */
    suspend fun allConsents(session: ConsentSession): List<Consent> = session.listConsents()

    /** Purpose code → display name from the current notice, so lists show names rather than codes. */
    suspend fun purposeNames(session: ConsentSession): Map<String, String> =
        session.currentNotice().purposes.associate { it.code to it.name }

    /** `POST /v1/me/consents/{id}/withdraw` with an optional reason. Never retried automatically by the SDK. */
    suspend fun withdraw(session: ConsentSession, consentId: String, reason: String?): Consent =
        session.withdrawConsent(consentId, reason = reason?.trim()?.takeIf { it.isNotEmpty() })

    /** One switch: a notice purpose and its active consent, if any (on when there is one). */
    data class PurposeRow(val purpose: NoticePurpose, val active: Consent?) {
        val isOn: Boolean get() = active != null
    }

    /** The notice's purposes in notice order, each with its newest active consent. */
    fun rows(notice: Notice, consents: List<Consent>): List<PurposeRow> = notice.purposes.map { purpose ->
        PurposeRow(
            purpose,
            consents.filter { it.isActive && (it.purposeCode == purpose.code || it.purposeId == purpose.id) }.maxByOrNull { it.givenAt },
        )
    }
}
