package com.example.consenzy.ui.firstrun

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.consenzy.SignedInCustomer
import com.example.consenzy.format.Names
import com.example.consenzy.journeys.ConsentCollection
import com.example.consenzy.ui.common.AppCard
import com.example.consenzy.ui.common.CenteredProgress
import com.example.consenzy.ui.common.DataChip
import com.example.consenzy.ui.common.IconBadge
import com.example.consenzy.ui.common.InlineError
import com.example.consenzy.ui.common.LanguageControl
import com.example.consenzy.ui.common.LinkButton
import com.example.consenzy.ui.common.PrimaryButton
import com.example.consenzy.ui.common.Spacing
import com.example.consenzy.ui.common.WarningCard
import com.example.consenzy.ui.common.switchColors
import com.example.consenzy.ui.theme.AppType
import com.example.consenzy.ui.theme.colors
import `in`.onfinance.consent.core.NoticePurpose

/**
 * First-run "Your privacy choices": shown after sign-in while the customer has never consented. Every switch starts
 * off (no pre-ticked boxes). Allow → `giveConsent(noticeId, selectedPurposeIds)`; Not now records nothing.
 * A minor's own session sees a guardian notice instead; a guardian session gives consent for the child.
 */
@Composable
fun PrivacyChoicesScreen(customer: SignedInCustomer, onDone: () -> Unit) {
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(customer) { if (customer.notice == null && !customer.noticeLoading) customer.loadNotice() }
    BackHandler(onBack = onDone)

    val notice = customer.notice
    val blocked = customer.guardianRequired

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            Surface(color = colors.surface) {
                Column(Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = colors.hairline)
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = Spacing.side, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        InlineError(customer.firstRunError, Modifier.padding(bottom = 8.dp))
                        if (blocked) {
                            PrimaryButton("Continue", onClick = onDone, modifier = Modifier.testTag("first-run-continue"))
                        } else {
                            PrimaryButton(
                                text = "Allow selected (${selected.size})",
                                onClick = { customer.allowSelected(selected, onDone) },
                                enabled = selected.isNotEmpty() && notice != null,
                                loading = customer.allowing,
                                modifier = Modifier.testTag("allow-selected"),
                            )
                            LinkButton("Not now", onClick = onDone, enabled = !customer.allowing, modifier = Modifier.testTag("not-now"))
                        }
                        Text("You can change this anytime in Privacy.", style = AppType.caption, color = colors.secondaryText)
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.side, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                IconBadge(if (customer.isGuardian) Icons.Outlined.FamilyRestroom else Icons.Outlined.Shield, size = 64.dp, iconSize = 32.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    if (customer.isGuardian) "Privacy choices for ${customer.firstName}" else "Your privacy choices",
                    style = AppType.title,
                    color = colors.text,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (customer.isGuardian) {
                        "You are giving consent as ${customer.firstName}'s parent or guardian."
                    } else {
                        "${customer.branding.orgName} asks before using your data."
                    },
                    style = AppType.body,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(4.dp))
            LanguageControl(ConsentCollection.LANGUAGES, customer.language, customer::selectLanguage, enabled = !customer.noticeLoading)

            when {
                notice == null && customer.noticeError != null -> {
                    InlineError(customer.noticeError)
                    LinkButton("Try again", onClick = customer::loadNotice)
                }
                notice == null -> CenteredProgress()
                else -> {
                    AppCard {
                        Text(notice.title, style = AppType.headline, color = colors.text)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            notice.body,
                            style = AppType.body,
                            color = colors.secondaryText,
                            maxLines = if (expanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        LinkButton(
                            if (expanded) "Show less" else "Read full notice",
                            onClick = { expanded = !expanded },
                            modifier = Modifier.testTag("read-full-notice"),
                        )
                    }
                    if (blocked) {
                        WarningCard(customer.guardianRequiredMessage, Icons.Outlined.FamilyRestroom, Modifier.testTag("guardian-required"))
                    } else {
                        notice.purposes.forEach { purpose ->
                            PurposeCard(
                                purpose = purpose,
                                checked = purpose.id in selected,
                                enabled = !customer.allowing,
                                onCheckedChange = { on -> selected = if (on) selected + purpose.id else selected - purpose.id },
                            )
                        }
                    }
                    if (customer.noticeLoading) CenteredProgress()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PurposeCard(purpose: NoticePurpose, checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(purpose.name, style = AppType.headline, color = colors.text)
                Spacer(Modifier.height(4.dp))
                Text(purpose.description, style = AppType.body, color = colors.secondaryText)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = switchColors(),
                modifier = Modifier.testTag("consent-switch-${purpose.code}").semantics { contentDescription = purpose.name },
            )
        }
        if (purpose.dataCategories.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                purpose.dataCategories.forEach { DataChip(Names.dataCategory(it)) }
            }
        }
        purpose.retentionDays?.let {
            Spacer(Modifier.height(10.dp))
            Text("Kept for $it days", style = AppType.caption, color = colors.secondaryText)
        }
    }
}
