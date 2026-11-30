package com.example.consenzy.session

import `in`.onfinance.consent.core.ActingAs
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.io.IOException

/**
 * The app's backend: the only place that may hold a Consenzy org API key (`cdm_…`).
 *
 * The app needs two things from it, mirroring the example session server
 * (https://github.com/never2average/consenzy-example-session-server), plus who it is for branding:
 *
 * - `POST /session {external_ref, acting_as?}` → a short-lived principal session token (`cps_…`) plus the base URL
 *   the SDK must talk to. In a real app your backend derives the customer from its own login.
 * - `POST /consent-check {external_ref, purpose_code}` → whether the ledger allows processing for a purpose, with
 *   evidence (`consent_id`, `ledger_hash`). Consent checks happen on your backend, never in the app.
 * - `GET /organization` → `{slug, name, re_type}`, so the app can show the organisation's name and colours.
 * - `POST /signup {full_name, phone, email?, preferred_language}` → a new customer ("Open an account").
 *
 * Two implementations: [SessionServerBackend] (HTTP to the session server) and
 * [com.example.consenzy.demo.DemoBackend] (in-app demo, no network at all).
 */
interface SessionBackend {
    val mode: AppMode

    /** OkHttp client the SDK should derive from (the demo uses it to plug in its fake transport). */
    val sdkHttpClient: OkHttpClient?

    suspend fun demoCustomers(): List<DemoCustomer>

    /** `GET /organization`: the organisation this backend serves (name and regulated-entity type), never a key. */
    suspend fun organization(): Organization

    /** Whether "Open an account" is available (the session server only; the in-app demo has a fixed customer list). */
    val supportsSignUp: Boolean

    /**
     * `POST /signup`: opens an account (creates a Data Principal) and returns the new customer, ready to sign in as.
     * Refusals (422 invalid details, 429 too many, 502 upstream) arrive as [BackendException] with a plain message.
     */
    suspend fun signUp(request: SignUpRequest): DemoCustomer

    suspend fun mintSession(externalRef: String, actingAs: ActingAs = ActingAs.DATA_PRINCIPAL): MintedSession

    suspend fun consentCheck(externalRef: String, purposeCode: String): ConsentCheckResult
}

enum class AppMode(val label: String, val description: String) {
    IN_APP_DEMO(
        "In-app demo",
        "Zero setup. A fake HTTP transport inside the app answers /v1/me with synthetic data, so the real SDK code runs.",
    ),
    SESSION_SERVER(
        "Session server",
        "The app asks the example session server for cps_ tokens and consent checks. The server runs in demo or live mode.",
    ),
    ;

    companion object {
        /** The build default (gradle.properties): the host machine as seen from the Android emulator. */
        const val EMULATOR_SESSION_SERVER_URL = "http://10.0.2.2:8787"

        /**
         * Session server when a session server URL was given at build time (anything but the emulator default),
         * otherwise the zero-setup in-app demo.
         */
        fun defaultFor(buildSessionServerUrl: String): AppMode =
            if (buildSessionServerUrl.trim().trimEnd('/') == EMULATOR_SESSION_SERVER_URL) IN_APP_DEMO else SESSION_SERVER
    }
}

/** `GET /organization`: who the app is talking to. `re_type` is Bank, NBFC, Insurer, AMC or Payments (null → Bank). */
@Serializable
data class Organization(
    val slug: String? = null,
    val name: String,
    @SerialName("re_type") val reType: String? = null,
) {
    companion object {
        /** In-app demo mode, and the fallback whenever `GET /organization` fails. */
        val DEMO = Organization(slug = "demo", name = "Demo Bank", reType = "Bank")
    }
}

/** `POST /session` response. `token` is a principal session token (`cps_…`), never an org key. */
@Serializable
data class MintedSession(
    val token: String,
    @SerialName("base_url") val baseUrl: String,
    @SerialName("principal_id") val principalId: String,
    @SerialName("acting_as") val actingAs: String = "data_principal",
    val capabilities: List<String> = emptyList(),
    @SerialName("expires_at") val expiresAt: String,
    val mode: String = "demo",
)

/** `POST /consent-check` response (Consenzy's ConsentCheckOut). */
@Serializable
data class ConsentCheckResult(
    val allowed: Boolean,
    val basis: String? = null,
    @SerialName("consent_id") val consentId: String? = null,
    @SerialName("ledger_event_id") val ledgerEventId: Long? = null,
    @SerialName("ledger_hash") val ledgerHash: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
)

/** `GET /demo-customers`: synthetic customers offered on the sign-in screen. */
@Serializable
data class DemoCustomer(
    @SerialName("external_ref") val externalRef: String,
    val label: String,
    @SerialName("acts_through_guardian") val actsThroughGuardian: Boolean = false,
)

/** `POST /signup` body. `phone` is the 10 digits the customer typed; the server adds +91. */
@Serializable
data class SignUpRequest(
    @SerialName("full_name") val fullName: String,
    val phone: String,
    val email: String? = null,
    @SerialName("preferred_language") val preferredLanguage: String,
)

/** The backend refused or failed. An IOException, so the SDK UI treats a failed token fetch as a network error. */
class BackendException(val status: Int, message: String) : IOException(message)

internal val BackendJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}
