package com.example.consenzy

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.consenzy.brand.Branding
import com.example.consenzy.content.BankingContent
import com.example.consenzy.content.BankingContents
import com.example.consenzy.format.Names
import com.example.consenzy.journeys.ConsentCheck
import com.example.consenzy.journeys.ConsentCollection
import com.example.consenzy.journeys.GuardianConsent
import com.example.consenzy.journeys.Preferences
import com.example.consenzy.journeys.RightsRequests
import com.example.consenzy.session.ConsentCheckResult
import com.example.consenzy.session.DemoCustomer
import com.example.consenzy.session.SignedInSession
import com.example.consenzy.ui.common.userMessage
import `in`.onfinance.consent.core.ActingAs
import `in`.onfinance.consent.core.Consent
import `in`.onfinance.consent.core.ConsentSession
import `in`.onfinance.consent.core.DataRequest
import `in`.onfinance.consent.core.Language
import `in`.onfinance.consent.core.Notice
import `in`.onfinance.consent.core.NoticePurpose
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The backend consent check for `marketing`, as Home and Offers show it. */
sealed interface MarketingState {
    data object Checking : MarketingState

    /** Allowed, with the ledger evidence the backend returned. */
    data class Allowed(val check: ConsentCheckResult) : MarketingState

    data object NotAllowed : MarketingState

    /** The check failed: offers stay off (fail closed). */
    data class Failed(val message: String) : MarketingState
}

/**
 * Everything about the signed-in customer that the tabs share: who it is, the fake banking content, the notice, the
 * consents and requests from Consenzy (through the SDK), and the backend's marketing check. Lives until logout.
 */
class SignedInCustomer(
    val session: SignedInSession,
    val customer: DemoCustomer,
    val branding: Branding,
    private val scope: CoroutineScope,
    private val toast: (String) -> Unit,
    initialLanguage: Language = Language.EN,
) {
    val consent: ConsentSession get() = session.consent
    val isGuardian: Boolean = session.actingAs == ActingAs.GUARDIAN

    /** A minor signed in as themself: only a parent or guardian can give consent for them (s.9). */
    val isChildSelf: Boolean = customer.actsThroughGuardian && !isGuardian

    val firstName: String = Names.firstName(customer.label)
    val displayName: String = Names.displayName(customer.label)
    val initials: String = Names.initials(customer.label)
    val content: BankingContent = BankingContents.forType(branding.reType, firstName)
    val guardianRequiredMessage: String get() = GuardianConsent.guardianRequiredMessage(firstName)

    // ---- Notice (first-run, Privacy header and notice sheet) ----
    var language by mutableStateOf(initialLanguage)
        private set
    var notice by mutableStateOf<Notice?>(null)
        private set
    var noticeLoading by mutableStateOf(false)
        private set
    var noticeError by mutableStateOf<String?>(null)
        private set
    private var noticeJob: Job? = null

    // ---- Consents and requests (Privacy) ----
    var consents by mutableStateOf<List<Consent>?>(null)
        private set
    var consentsError by mutableStateOf<String?>(null)
        private set
    var requests by mutableStateOf<List<DataRequest>?>(null)
        private set
    var requestsError by mutableStateOf<String?>(null)
        private set
    var privacyRefreshing by mutableStateOf(false)
        private set

    /** Purpose codes whose switch is waiting for the server. */
    var pendingPurposes by mutableStateOf(emptySet<String>())
        private set

    // ---- First-run ----
    var allowing by mutableStateOf(false)
        private set
    var firstRunError by mutableStateOf<String?>(null)
        private set

    /** True for a child's own session, and after the server refused with guardian-required. */
    var guardianRequired by mutableStateOf(isChildSelf)
        private set

    // ---- Marketing check (Home nudge, Offers) ----
    var marketing by mutableStateOf<MarketingState>(MarketingState.Checking)
        private set
    var marketingRefreshing by mutableStateOf(false)
        private set
    var turningOnMarketing by mutableStateOf(false)
        private set
    private var marketingJob: Job? = null

    // ---- Rights requests ----
    var filing by mutableStateOf(false)
        private set

    fun selectLanguage(newLanguage: Language) {
        if (newLanguage == language && notice != null) return
        language = newLanguage
        loadNotice()
    }

    fun loadNotice() {
        noticeJob?.cancel()
        val requested = language
        noticeLoading = true
        noticeError = null
        noticeJob = scope.launch {
            try {
                notice = ConsentCollection.loadNotice(consent, requested)
                noticeLoading = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                noticeError = "Could not load the privacy notice. ${e.userMessage()}"
                noticeLoading = false
            }
        }
    }

    private suspend fun currentNotice(): Notice =
        notice ?: ConsentCollection.loadNotice(consent, language).also { notice = it }

    /** Privacy: notice (once), every consent, every request. Each part fails on its own. */
    fun refreshPrivacy(pulled: Boolean = false) {
        if (pulled) privacyRefreshing = true
        if (notice == null && !noticeLoading) loadNotice()
        scope.launch {
            reloadConsents()
            try {
                requests = RightsRequests.history(consent)
                requestsError = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                requestsError = "Could not load your requests. ${e.userMessage()}"
            }
            privacyRefreshing = false
        }
    }

    private suspend fun reloadConsents() {
        try {
            consents = Preferences.allConsents(consent)
            consentsError = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            consentsError = "Could not load your consents. ${e.userMessage()}"
        }
    }

    /** First-run "Allow selected (n)": `giveConsent(noticeId, selectedPurposeIds)`. */
    fun allowSelected(purposeIds: Set<String>, onDone: () -> Unit) {
        val n = notice ?: return
        if (allowing || purposeIds.isEmpty()) return
        allowing = true
        firstRunError = null
        scope.launch {
            try {
                ConsentCollection.recordConsent(consent, n, purposeIds)
                reloadConsents()
                refreshMarketing()
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (GuardianConsent.isGuardianRefusal(e)) guardianRequired = true else firstRunError = e.userMessage()
            } finally {
                allowing = false
            }
        }
    }

    /** Privacy switch on: `giveConsent(noticeId, [purposeId])`. */
    fun turnOn(purpose: NoticePurpose) {
        val n = notice ?: return
        changePurpose(purpose) { ConsentCollection.recordConsent(consent, n, setOf(purpose.id)) }
    }

    /** Privacy switch off, after the confirmation dialog: `withdrawConsent(consentId, reason)`. */
    fun turnOff(row: Preferences.PurposeRow, reason: String) {
        val active = row.active ?: return
        changePurpose(row.purpose) { Preferences.withdraw(consent, active.id, reason) }
    }

    private fun changePurpose(purpose: NoticePurpose, call: suspend () -> Unit) {
        if (purpose.code in pendingPurposes) return
        pendingPurposes = pendingPurposes + purpose.code
        scope.launch {
            try {
                call()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(if (GuardianConsent.isGuardianRefusal(e)) guardianRequiredMessage else "Could not update ${purpose.name}. ${e.userMessage()}")
            }
            reloadConsents()
            pendingPurposes = pendingPurposes - purpose.code
            if (purpose.code == ConsentCheck.PURPOSE) refreshMarketing()
        }
    }

    /** The backend consent check for `marketing` (`POST /consent-check`). Fails closed. */
    fun refreshMarketing(pulled: Boolean = false) {
        if (pulled) marketingRefreshing = true
        if (marketing is MarketingState.Failed) marketing = MarketingState.Checking
        marketingJob?.cancel()
        marketingJob = scope.launch {
            marketing = try {
                when (val outcome = ConsentCheck.sendOffers(session)) {
                    is ConsentCheck.Outcome.Sent -> MarketingState.Allowed(outcome.check)
                    is ConsentCheck.Outcome.Blocked -> MarketingState.NotAllowed
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                MarketingState.Failed(e.userMessage())
            }
            marketingRefreshing = false
        }
    }

    /** "Turn on" / "Turn on offers": consent for the `marketing` purpose only, then re-check. */
    fun turnOnMarketing() {
        if (turningOnMarketing) return
        turningOnMarketing = true
        scope.launch {
            try {
                ConsentCollection.recordPurposeCodes(consent, currentNotice(), setOf(ConsentCheck.PURPOSE))
                reloadConsents()
                refreshMarketing()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(if (GuardianConsent.isGuardianRefusal(e)) guardianRequiredMessage else "Could not turn on offers. ${e.userMessage()}")
            } finally {
                turningOnMarketing = false
            }
        }
    }

    /** Files a rights request through the SDK (`fileDataRequest`), then refreshes "My requests". */
    fun fileRequest(form: RightsRequests.Form, onFiled: () -> Unit, onError: (String) -> Unit) {
        if (filing) return
        filing = true
        scope.launch {
            try {
                RightsRequests.file(consent, form)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e.userMessage())
                return@launch
            } finally {
                filing = false
            }
            onFiled()
            toast("Request sent. We reply within 90 days.")
            refreshPrivacy()
        }
    }
}
