package com.example.consenzy.ui.signup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.consenzy.AppViewModel
import com.example.consenzy.journeys.ConsentCollection
import com.example.consenzy.journeys.SignUp
import com.example.consenzy.ui.common.InlineError
import com.example.consenzy.ui.common.LanguageControl
import com.example.consenzy.ui.common.PrimaryButton
import com.example.consenzy.ui.common.Spacing
import com.example.consenzy.ui.theme.AppShapes
import com.example.consenzy.ui.theme.AppType
import com.example.consenzy.ui.theme.colors
import `in`.onfinance.consent.core.Language

/**
 * "Open an account": name, +91 mobile, optional email and preferred language, validated on the device with the
 * session server's rules. Create account → `POST /signup` → sign in as the new customer → first-run privacy choices.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignUpScreen(app: AppViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var language by rememberSaveable { mutableStateOf(Language.EN) }
    var attempted by rememberSaveable { mutableStateOf(false) }

    val form = SignUp.Form(name, phone, email, language)
    // Field messages appear after the first "Create account", then follow the typing.
    val problems = if (attempted) SignUp.problems(form) else emptyMap()
    val busy = app.signingUp || app.signingIn != null
    val orgName = app.branding.orgName

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("signup-back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background, navigationIconContentColor = colors.text),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.side, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            Box(
                Modifier.size(56.dp).clip(AppShapes.card).background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(app.branding.initials, style = AppType.headline, color = Color.White)
            }
            Text("Open your $orgName account", style = AppType.title, color = colors.text, textAlign = TextAlign.Center)
            Text(
                "Takes a minute. We ask for your privacy choices next, and share nothing until you agree.",
                style = AppType.body,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))

            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(SignUp.NAME_MAX + 20) },
                    label = { Text("Full name") },
                    singleLine = true,
                    isError = SignUp.Field.NAME in problems,
                    supportingText = problems[SignUp.Field.NAME]?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    shape = AppShapes.button,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("signup-name"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = SignUp.cleanPhoneInput(it) },
                    label = { Text("Mobile number") },
                    prefix = { Text("+91 ", color = colors.text) },
                    singleLine = true,
                    isError = SignUp.Field.PHONE in problems,
                    supportingText = problems[SignUp.Field.PHONE]?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    shape = AppShapes.button,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("signup-phone"),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(254) },
                    label = { Text("Email (optional)") },
                    singleLine = true,
                    isError = SignUp.Field.EMAIL in problems,
                    supportingText = problems[SignUp.Field.EMAIL]?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                    shape = AppShapes.button,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("signup-email"),
                )
                Text("Preferred language", style = AppType.label, color = colors.secondaryText)
                LanguageControl(
                    ConsentCollection.LANGUAGES,
                    language,
                    onSelect = { language = it },
                    enabled = !busy,
                    testTagPrefix = "signup-lang-",
                )
                InlineError(app.signUpError, Modifier.testTag("signup-error"))
                Spacer(Modifier.height(4.dp))
                PrimaryButton(
                    text = if (app.signingIn != null) "Signing in…" else "Create account",
                    onClick = {
                        attempted = true
                        if (SignUp.firstProblem(form) == null) app.signUp(form)
                    },
                    loading = busy,
                    modifier = Modifier.testTag("signup-submit"),
                )
                Text(
                    "Your details are stored by $orgName in Consenzy (demo).",
                    style = AppType.caption,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
                )
            }
        }
    }
}
