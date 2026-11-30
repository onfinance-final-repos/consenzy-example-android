package com.example.consenzy.journeys

import `in`.onfinance.consent.core.Consent
import `in`.onfinance.consent.core.ConsentSession
import `in`.onfinance.consent.core.Language
import `in`.onfinance.consent.core.Notice

/**
 * Consent collection (first-run "Your privacy choices", the offers nudge and the Privacy switches). These are the only
 * SDK calls used to show the notice and record consent.
 */
object ConsentCollection {
    /** The language control offers English and Hindi. The server falls back to English for unpublished languages. */
    val LANGUAGES = listOf(Language.EN, Language.HI)

    /** `GET /v1/me/notice?language=…`: the latest published notice; the server falls back to English. */
    suspend fun loadNotice(session: ConsentSession, language: Language): Notice = session.currentNotice(language)

    /** True when the server answered in another language than the one asked for (no translation published). */
    fun isFallback(requested: Language, notice: Notice): Boolean = notice.languageCode != requested.wire

    /**
     * `POST /v1/me/consents`: records consent for exactly the purposes the customer switched on (channel
     * `mobile_app`, with an automatic Idempotency-Key, so a retry never duplicates the record).
     */
    suspend fun recordConsent(session: ConsentSession, notice: Notice, selectedPurposeIds: Set<String>): List<Consent> {
        val chosen = notice.purposes.map { it.id }.filter { it in selectedPurposeIds }
        return session.giveConsent(notice.id, chosen)
    }

    /** Records consent for the purposes with these codes only, e.g. just `marketing` from the offers nudge. */
    suspend fun recordPurposeCodes(session: ConsentSession, notice: Notice, codes: Set<String>): List<Consent> {
        val ids = notice.purposes.filter { it.code in codes }.map { it.id }.toSet()
        require(ids.isNotEmpty()) { "this notice has no ${codes.joinToString()} purpose" }
        return recordConsent(session, notice, ids)
    }

    /**
     * The first-run screen is shown right after sign-in while `listConsents()` (every status) is empty: the customer
     * has never answered. "Not now" records nothing, so it shows again next time.
     */
    suspend fun hasNeverConsented(session: ConsentSession): Boolean = session.listConsents().isEmpty()
}
