package com.example.consenzy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.consenzy.ui.MainTabs
import com.example.consenzy.ui.firstrun.PrivacyChoicesScreen
import com.example.consenzy.ui.signin.SignInScreen
import com.example.consenzy.ui.signup.SignUpScreen
import com.example.consenzy.ui.theme.BankTheme
import com.example.consenzy.ui.theme.colors
import kotlinx.coroutines.launch

/**
 * The app: sign-in (or open an account) → (first-run privacy choices) → tabs Home, Offers, Privacy, Profile. Themed with the connected
 * organisation's colours. Test tags are exposed as resource ids so UI Automator / Appium can find them.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ExampleApp(app: AppViewModel = viewModel()) {
    val signedIn = app.customer
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(app) {
        app.messages.collect { text ->
            snackbar.currentSnackbarData?.dismiss()
            launch { snackbar.showSnackbar(text) }
        }
    }

    BankTheme(signedIn?.branding ?: app.branding) {
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .semantics { testTagsAsResourceId = true },
        ) {
            when {
                (signedIn == null || app.stage == Stage.SIGN_IN) && app.showSignUp -> SignUpScreen(app, onBack = { app.showSignUp = false })
                signedIn == null || app.stage == Stage.SIGN_IN -> SignInScreen(app)
                app.stage == Stage.FIRST_RUN -> PrivacyChoicesScreen(signedIn, onDone = app::finishFirstRun)
                else -> MainTabs(app, signedIn, snackbar)
            }
        }
    }
}
