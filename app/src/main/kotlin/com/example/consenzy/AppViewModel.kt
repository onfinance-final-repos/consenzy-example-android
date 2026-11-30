package com.example.consenzy

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.consenzy.brand.Branding
import com.example.consenzy.journeys.ConsentCollection
import com.example.consenzy.journeys.SignUp
import com.example.consenzy.session.AppMode
import com.example.consenzy.session.ConsenzySessions
import com.example.consenzy.session.DemoCustomer
import com.example.consenzy.session.Organization
import com.example.consenzy.session.SessionBackend
import com.example.consenzy.ui.common.userMessage
import `in`.onfinance.consent.core.ActingAs
import `in`.onfinance.consent.core.Language
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Where the app is: signing in, the first-run privacy choices, or the tabs. */
enum class Stage { SIGN_IN, FIRST_RUN, TABS }

/** The bottom tabs, with stable test tags. */
enum class Tab(val label: String, val testTag: String) {
    HOME("Home", "tab-home"),
    OFFERS("Offers", "tab-offers"),
    PRIVACY("Privacy", "tab-privacy"),
    PROFILE("Profile", "tab-profile"),
}

/** App-level state: the mode and server, the organisation's branding, sign-in, navigation and snackbar messages. */
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app get() = getApplication<ExampleApplication>()

    // ---- Developer settings ----
    /** Session server when a (valid) URL was given at build time, else the in-app demo. */
    var mode by mutableStateOf(
        if (BuildConfig.SESSION_SERVER_URL.trim().toHttpUrlOrNull() == null) AppMode.IN_APP_DEMO else AppMode.defaultFor(BuildConfig.SESSION_SERVER_URL),
    )
        private set
    var serverUrl by mutableStateOf(BuildConfig.SESSION_SERVER_URL)
        private set
    val backend: SessionBackend get() = app.backend(mode, serverUrl)

    // ---- Sign-in ----
    var branding by mutableStateOf(Branding.DEMO)
        private set

    /** Null while loading. */
    var customers by mutableStateOf<List<DemoCustomer>?>(null)
        private set
    var customersError by mutableStateOf<String?>(null)
        private set
    var signingIn by mutableStateOf<DemoCustomer?>(null)
        private set
    var signInError by mutableStateOf<String?>(null)
        private set
    private var loadJob: Job? = null

    // ---- Open an account ----
    var showSignUp by mutableStateOf(false)
    var signingUp by mutableStateOf(false)
        private set
    var signUpError by mutableStateOf<String?>(null)
        private set

    /** "Open an account" needs the session server (`POST /signup`); the in-app demo has a fixed customer list. */
    val canSignUp: Boolean get() = backend.supportsSignUp

    // ---- Signed in ----
    var customer by mutableStateOf<SignedInCustomer?>(null)
        private set
    var stage by mutableStateOf(Stage.SIGN_IN)
        private set
    var tab by mutableStateOf(Tab.HOME)
    var showSessionDetails by mutableStateOf(false)

    /** Set by Profile → Help and support: the Privacy tab scrolls to "My requests" once. */
    var scrollToRequests by mutableStateOf(false)
    var signingOut by mutableStateOf(false)
        private set

    private val messageChannel = Channel<String>(Channel.BUFFERED)

    /** Snackbar messages ("Demo only: …", "Request sent…"). */
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    fun toast(text: String) {
        messageChannel.trySend(text)
    }

    init {
        reloadOrganisation()
    }

    /** Branding (`GET /organization`, Demo Bank on failure or in the in-app demo) and the demo customers. */
    fun reloadOrganisation() {
        loadJob?.cancel()
        val source = backend
        customers = null
        customersError = null
        signInError = null
        if (mode == AppMode.IN_APP_DEMO) branding = Branding.DEMO
        loadJob = viewModelScope.launch {
            val org = async {
                try {
                    source.organization()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Organization.DEMO
                }
            }
            try {
                customers = source.demoCustomers()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                customers = emptyList()
                customersError = "Could not load customers. ${e.userMessage()}"
            }
            branding = Branding.from(org.await())
        }
    }

    /** Developer settings → Connect. Returns a message when the URL is not usable, else applies and reloads. */
    fun connect(newMode: AppMode, newUrl: String): String? {
        val url = newUrl.trim()
        if (newMode == AppMode.SESSION_SERVER && url.toHttpUrlOrNull() == null) return "Enter a full http:// or https:// URL."
        mode = newMode
        if (url.toHttpUrlOrNull() != null) serverUrl = url
        reloadOrganisation()
        return null
    }

    /**
     * Sign-in: ask the backend for a `cps_` session and build the SDK client (see ConsenzySessions). Then the
     * first-run privacy choices if this customer has never consented, else the tabs.
     */
    fun signIn(demoCustomer: DemoCustomer, actingAs: ActingAs, language: Language = Language.EN) {
        if (signingIn != null) return
        signingIn = demoCustomer
        signInError = null
        viewModelScope.launch {
            try {
                val session = ConsenzySessions.open(backend, demoCustomer.externalRef, actingAs)
                val firstRun = try {
                    ConsentCollection.hasNeverConsented(session.consent)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    false
                }
                val signedIn = SignedInCustomer(session, demoCustomer, branding, viewModelScope, ::toast, initialLanguage = language)
                customer = signedIn
                tab = Tab.HOME
                showSessionDetails = false
                stage = if (firstRun) Stage.FIRST_RUN else Stage.TABS
                if (firstRun) signedIn.loadNotice()
                signedIn.refreshMarketing()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                signInError = "Could not sign in. ${e.userMessage()}"
            } finally {
                signingIn = null
            }
        }
    }

    fun openSignUp() {
        signUpError = null
        showSignUp = true
    }

    /**
     * "Create account": `POST /signup`, then sign in as the new customer (`data_principal`) exactly like a "Log in as"
     * tap. A new customer has no consents, so the first-run privacy choices come next.
     */
    fun signUp(form: SignUp.Form) {
        if (signingUp || signingIn != null) return
        val request = try {
            SignUp.request(form)
        } catch (e: IllegalArgumentException) {
            signUpError = e.message
            return
        }
        signingUp = true
        signUpError = null
        val source = backend
        viewModelScope.launch {
            val created = try {
                source.signUp(request)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                signUpError = e.userMessage()
                null
            } finally {
                signingUp = false
            }
            if (created != null) {
                customers = customers.orEmpty().filterNot { it.externalRef == created.externalRef } + created
                showSignUp = false
                signIn(created, ActingAs.DATA_PRINCIPAL, form.language)
            }
        }
    }

    /** First-run: after Allow selected, Not now or Continue. */
    fun finishFirstRun() {
        stage = Stage.TABS
    }

    /** Profile → Help and support. */
    fun openHelp() {
        tab = Tab.PRIVACY
        scrollToRequests = true
    }

    /** Logout: `ConsentSession.logout()` revokes the `cps_` token on the server, then the app forgets the session. */
    fun signOut() {
        val current = customer ?: return
        if (signingOut) return
        signingOut = true
        viewModelScope.launch {
            try {
                current.session.logout()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Signed out locally anyway; the token expires on its own.
            } finally {
                customer = null
                stage = Stage.SIGN_IN
                tab = Tab.HOME
                showSessionDetails = false
                signingOut = false
            }
        }
    }
}
