package com.example.consenzy.ui.signin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.consenzy.AppViewModel
import com.example.consenzy.BuildConfig
import com.example.consenzy.format.Names
import com.example.consenzy.session.AppMode
import com.example.consenzy.session.DemoCustomer
import com.example.consenzy.ui.common.AppCard
import com.example.consenzy.ui.common.Avatar
import com.example.consenzy.ui.common.CenteredProgress
import com.example.consenzy.ui.common.InlineError
import com.example.consenzy.ui.common.Pill
import com.example.consenzy.ui.common.PrimaryButton
import com.example.consenzy.ui.common.RowDivider
import com.example.consenzy.ui.common.Spacing
import com.example.consenzy.ui.theme.AppShapes
import com.example.consenzy.ui.theme.AppType
import com.example.consenzy.ui.theme.colors
import `in`.onfinance.consent.core.ActingAs
import kotlinx.coroutines.launch

/**
 * Sign-in: the organisation's logo, name and tagline, then "Log in as" one of the demo customers from
 * `demoCustomers()`. A minor asks whether the child or a parent / guardian is signing in.
 */
@Composable
fun SignInScreen(app: AppViewModel) {
    var minor by remember { mutableStateOf<DemoCustomer?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val branding = app.branding

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.side),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(48.dp))
            Box(
                Modifier.size(56.dp).clip(AppShapes.card).background(colors.primary).testTag("org-logo"),
                contentAlignment = Alignment.Center,
            ) {
                Text(branding.initials, style = AppType.headline, color = Color.White)
            }
            Spacer(Modifier.height(16.dp))
            Text(branding.orgName, style = AppType.title, color = colors.text, textAlign = TextAlign.Center, modifier = Modifier.testTag("org-name"))
            Spacer(Modifier.height(4.dp))
            Text(branding.tagline, style = AppType.body, color = colors.secondaryText, textAlign = TextAlign.Center)
            Spacer(Modifier.height(32.dp))

            AppCard(Modifier.widthIn(max = 520.dp), padding = 0.dp) {
                Text(
                    "Log in as",
                    style = AppType.label,
                    color = colors.secondaryText,
                    modifier = Modifier.padding(start = Spacing.card, end = Spacing.card, top = Spacing.card, bottom = 4.dp),
                )
                val list = app.customers
                when {
                    list == null -> CenteredProgress()
                    list.isEmpty() -> Box(Modifier.padding(Spacing.card)) {
                        InlineError(app.customersError ?: "No demo customers on this server.")
                    }
                    else -> list.forEachIndexed { index, customer ->
                        if (index > 0) RowDivider(startIndent = 68.dp)
                        CustomerRow(
                            customer = customer,
                            busy = app.signingIn == customer,
                            enabled = app.signingIn == null,
                            onClick = {
                                if (customer.actsThroughGuardian) minor = customer else app.signIn(customer, ActingAs.DATA_PRINCIPAL)
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(Spacing.gap))
            if (app.canSignUp) {
                PrimaryButton(
                    text = "Open an account",
                    onClick = app::openSignUp,
                    enabled = app.signingIn == null,
                    modifier = Modifier.widthIn(max = 520.dp).testTag("open-account"),
                )
            } else {
                Text(
                    "Opening an account needs a session server (Developer settings).",
                    style = AppType.caption,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().testTag("open-account-unavailable"),
                )
            }
            Spacer(Modifier.height(Spacing.gap))
            app.signingIn?.let { customer ->
                PrimaryButton(
                    text = "Signing in as ${Names.firstName(customer.label)}…",
                    onClick = {},
                    loading = true,
                    modifier = Modifier.widthIn(max = 520.dp).testTag("signing-in"),
                )
            }
            InlineError(app.signInError, Modifier.widthIn(max = 520.dp).padding(top = 8.dp))
            Spacer(Modifier.height(24.dp))
        }

        Row(
            Modifier.fillMaxWidth().padding(start = Spacing.side, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Secured by Consenzy · DPDP Act, 2023",
                style = AppType.caption,
                color = colors.secondaryText,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showSettings = true }, modifier = Modifier.testTag("developer-settings")) {
                Icon(Icons.Outlined.Settings, contentDescription = "Developer settings", tint = colors.secondaryText)
            }
        }
    }

    minor?.let { child ->
        MinorChoiceDialog(
            child = child,
            onDismiss = { minor = null },
            onChoose = { actingAs ->
                minor = null
                app.signIn(child, actingAs)
            },
        )
    }

    if (showSettings) DeveloperSettingsSheet(app, onDismiss = { showSettings = false })
}

@Composable
private fun CustomerRow(customer: DemoCustomer, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("customer-row-${customer.externalRef}")
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "Log in", onClick = onClick)
            .padding(horizontal = Spacing.card, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(Names.initials(customer.label), size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(customer.label, style = AppType.headline, color = colors.text)
            Text(customer.externalRef, style = AppType.caption, color = colors.secondaryText)
            if (customer.actsThroughGuardian) {
                Pill("Minor · guardian consent", colors.warningBg, colors.warning, Modifier.padding(top = 4.dp))
            }
        }
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), color = colors.primary, strokeWidth = 2.dp)
        } else {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = colors.secondaryText)
        }
    }
}

/** A minor: sign in as the child (data principal) or as their parent or guardian. */
@Composable
private fun MinorChoiceDialog(child: DemoCustomer, onDismiss: () -> Unit, onChoose: (ActingAs) -> Unit) {
    val first = Names.firstName(child.label)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Who is using the app?", style = AppType.title, color = colors.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "$first is a minor. Consent for $first must come from a parent or guardian.",
                    style = AppType.body,
                    color = colors.secondaryText,
                )
                ChoiceButton("Continue as $first (child)", Icons.Outlined.ChildCare, "minor-continue-child") { onChoose(ActingAs.DATA_PRINCIPAL) }
                ChoiceButton("Continue as parent or guardian", Icons.Outlined.FamilyRestroom, "minor-continue-guardian") { onChoose(ActingAs.GUARDIAN) }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", style = AppType.button, color = colors.primary) }
        },
    )
}

@Composable
private fun ChoiceButton(text: String, icon: ImageVector, tag: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = AppShapes.button,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag(tag),
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(10.dp))
        Text(text, style = AppType.button, color = colors.text, modifier = Modifier.weight(1f))
    }
}

/** Developer settings: the mode switch (In-app demo / Session server), the session server URL and Connect. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeveloperSettingsSheet(app: AppViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(app.mode) }
    var url by remember { mutableStateOf(app.serverUrl) }
    var error by remember { mutableStateOf<String?>(null) }

    fun close() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = colors.surface) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(start = Spacing.side, end = Spacing.side, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            Text("Developer settings", style = AppType.title, color = colors.text)
            Text("How this demo app reaches Consenzy.", style = AppType.body, color = colors.secondaryText)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                AppMode.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = option == mode,
                        onClick = {
                            mode = option
                            error = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, AppMode.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = colors.tint,
                            activeContentColor = colors.primaryDark,
                            activeBorderColor = colors.primary,
                            inactiveBorderColor = colors.hairline,
                        ),
                        icon = {},
                        modifier = Modifier.testTag(if (option == AppMode.IN_APP_DEMO) "mode-in-app-demo" else "mode-session-server"),
                    ) { Text(option.label, style = AppType.label) }
                }
            }
            Text(mode.description, style = AppType.caption, color = colors.secondaryText)
            OutlinedTextField(
                value = url,
                onValueChange = {
                    url = it
                    error = null
                },
                label = { Text("Session server URL") },
                enabled = mode == AppMode.SESSION_SERVER,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                supportingText = { Text("Build default: ${BuildConfig.SESSION_SERVER_URL}") },
                shape = AppShapes.button,
                modifier = Modifier.fillMaxWidth().testTag("server-url"),
            )
            InlineError(error)
            PrimaryButton(
                text = "Connect",
                onClick = {
                    error = app.connect(mode, url)
                    if (error == null) close()
                },
                modifier = Modifier.testTag("developer-connect"),
            )
        }
    }
}
