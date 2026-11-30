package com.example.consenzy.journeys

import com.example.consenzy.session.ConsentCheckResult
import com.example.consenzy.session.SignedInSession

/**
 * Check consent before using data for a purpose (Home's offers nudge and the Offers tab).
 *
 * The check runs on **your backend** (`POST /consent-check` on the session server, which calls Consenzy's
 * `POST /v1/consents/check` with its org key). The app never decides on its own that processing is allowed.
 */
object ConsentCheck {
    const val PURPOSE = "marketing"

    sealed class Outcome {
        abstract val check: ConsentCheckResult

        /** Allowed: show offers; your backend keeps `consent_id` and `ledger_hash` with the processing as evidence. */
        data class Sent(override val check: ConsentCheckResult) : Outcome()

        /** No active consent for the purpose: do not process. */
        data class Blocked(override val check: ConsentCheckResult) : Outcome()
    }

    /** Ask the backend about `marketing`, and only proceed when the ledger says `allowed`. */
    suspend fun sendOffers(signedIn: SignedInSession): Outcome {
        val check = signedIn.backend.consentCheck(signedIn.externalRef, PURPOSE)
        if (!check.allowed) return Outcome.Blocked(check)
        // ...your backend would now personalise the offers, storing check.consentId and check.ledgerHash with them.
        return Outcome.Sent(check)
    }

    /** "ledger 3f9a0c1b2d…": the first 10 characters of the ledger hash, as shown under the offers. */
    fun ledgerPreview(ledgerHash: String?): String? = ledgerHash?.takeIf { it.isNotBlank() }?.let { it.take(10) + "…" }
}
