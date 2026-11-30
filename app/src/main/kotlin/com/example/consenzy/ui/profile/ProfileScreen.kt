package com.example.consenzy.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.consenzy.AppViewModel
import com.example.consenzy.SignedInCustomer
import com.example.consenzy.Tab
import com.example.consenzy.format.Dates
import com.example.consenzy.session.AppMode
import com.example.consenzy.ui.common.AppCard
import com.example.consenzy.ui.common.Avatar
import com.example.consenzy.ui.common.ListRow
import com.example.consenzy.ui.common.Pill
import com.example.consenzy.ui.common.RowDivider
import com.example.consenzy.ui.common.ScreenTitle
import com.example.consenzy.ui.common.Spacing
import com.example.consenzy.ui.theme.AppType
import com.example.consenzy.ui.theme.colors

/** Profile: who is signed in, shortcuts to the Privacy centre, session details, and Log out. */
@Composable
fun ProfileScreen(app: AppViewModel, customer: SignedInCustomer) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.side, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.gap),
    ) {
        ScreenTitle("Profile")
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(customer.initials, size = 64.dp, style = AppType.title)
                Spacer(Modifier.size(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(customer.displayName, style = AppType.headline, color = colors.text, modifier = Modifier.testTag("profile-name"))
                    Text(customer.customer.externalRef, style = AppType.caption, color = colors.secondaryText)
                    if (customer.isGuardian) Pill("Guardian", colors.tint, colors.primaryDark, Modifier.padding(top = 4.dp).testTag("guardian-pill"))
                }
            }
        }
        AppCard(padding = 0.dp) {
            ListRow("Privacy centre", icon = Icons.Outlined.Shield, modifier = Modifier.testTag("profile-privacy"), onClick = { app.tab = Tab.PRIVACY })
            RowDivider(startIndent = 64.dp)
            ListRow("Help and support", icon = Icons.Outlined.SupportAgent, modifier = Modifier.testTag("profile-help"), onClick = app::openHelp)
            RowDivider(startIndent = 64.dp)
            ListRow("Session details", icon = Icons.Outlined.Info, modifier = Modifier.testTag("profile-session"), onClick = { app.showSessionDetails = true })
            RowDivider(startIndent = 64.dp)
            ListRow(
                if (app.signingOut) "Logging out…" else "Log out",
                icon = Icons.AutoMirrored.Outlined.Logout,
                titleColor = colors.danger,
                iconBackground = colors.dangerBg,
                iconTint = colors.dangerText,
                showChevron = false,
                modifier = Modifier.testTag("log-out"),
                onClick = app::signOut,
            )
        }
        Text(
            "${customer.branding.orgName} · demo app · consents are recorded in Consenzy",
            style = AppType.caption,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}

/** Session details: the mode, URLs, acting_as, capabilities and expiry of the `cps_` session. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailsScreen(app: AppViewModel, customer: SignedInCustomer, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val minted = customer.session.minted
    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text("Session details", style = AppType.headline) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background, titleContentColor = colors.text),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.side, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            AppCard(padding = 0.dp) {
                val rows = listOf(
                    "Mode" to "${app.mode.label} (${minted.mode})",
                    "Session server URL" to if (app.mode == AppMode.SESSION_SERVER) app.serverUrl else "Not used in the in-app demo",
                    "SDK base URL" to minted.baseUrl,
                    "Customer (external_ref)" to customer.session.externalRef,
                    "Acting as" to minted.actingAs,
                    "Capabilities" to minted.capabilities.joinToString(", ").ifEmpty { "(none)" },
                    "Session expires" to (Dates.dateTime(minted.expiresAt) ?: minted.expiresAt),
                )
                rows.forEachIndexed { index, (label, value) ->
                    if (index > 0) RowDivider()
                    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.card, vertical = 12.dp)) {
                        Text(label, style = AppType.caption, color = colors.secondaryText)
                        SelectionContainer { Text(value, style = AppType.body, color = colors.text) }
                    }
                }
            }
            Text(
                "The app holds only a short-lived cps_ session token minted by the backend, never an organisation API key.",
                style = AppType.caption,
                color = colors.secondaryText,
            )
        }
    }
}
