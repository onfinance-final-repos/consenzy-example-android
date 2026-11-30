package com.example.consenzy.ui.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.consenzy.AppViewModel
import com.example.consenzy.SignedInCustomer
import com.example.consenzy.format.Dates
import com.example.consenzy.journeys.ConsentCollection
import com.example.consenzy.journeys.Preferences
import com.example.consenzy.journeys.RightsRequests
import com.example.consenzy.journeys.RightsRequests.Right
import com.example.consenzy.ui.common.AppCard
import com.example.consenzy.ui.common.CenteredProgress
import com.example.consenzy.ui.common.IconBadge
import com.example.consenzy.ui.common.InlineError
import com.example.consenzy.ui.common.LanguageControl
import com.example.consenzy.ui.common.LinkButton
import com.example.consenzy.ui.common.ListRow
import com.example.consenzy.ui.common.PrimaryButton
import com.example.consenzy.ui.common.RowDivider
import com.example.consenzy.ui.common.ScreenTitle
import com.example.consenzy.ui.common.SectionTitle
import com.example.consenzy.ui.common.Spacing
import com.example.consenzy.ui.common.TonePill
import com.example.consenzy.ui.common.WarningCard
import com.example.consenzy.ui.common.switchColors
import com.example.consenzy.ui.theme.AppShapes
import com.example.consenzy.ui.theme.AppType
import com.example.consenzy.ui.theme.colors
import `in`.onfinance.consent.core.DataRequest
import `in`.onfinance.consent.core.Language
import kotlinx.coroutines.launch

/** Index of the "My requests" item in the list, for Profile → Help and support. */
private const val REQUESTS_ITEM = 4

/**
 * Privacy centre: the notice, one switch per purpose (give / withdraw with confirmation), the five rights as forms
 * (`fileDataRequest`) and "My requests" with status. Pull to refresh.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(app: AppViewModel, customer: SignedInCustomer) {
    val listState = rememberLazyListState()
    var showNotice by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf<Preferences.PurposeRow?>(null) }
    var right by remember { mutableStateOf<Right?>(null) }

    LaunchedEffect(customer) { customer.refreshPrivacy() }
    LaunchedEffect(app.scrollToRequests) {
        if (app.scrollToRequests) {
            listState.animateScrollToItem(REQUESTS_ITEM)
            app.scrollToRequests = false
        }
    }

    PullToRefreshBox(
        isRefreshing = customer.privacyRefreshing,
        onRefresh = { customer.refreshPrivacy(pulled = true) },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Spacing.side, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            item { ScreenTitle("Privacy") }
            item { HeaderCard(customer, onRead = { showNotice = true }) }
            item { ConsentsSection(customer, onTurnOff = { confirming = it }) }
            item { RightsSection(onOpen = { right = it }) }
            item { RequestsSection(customer) }
        }
    }

    if (showNotice) NoticeSheet(customer, onDismiss = { showNotice = false })
    confirming?.let { row ->
        TurnOffDialog(
            purposeName = row.purpose.name,
            orgName = customer.branding.orgName,
            onDismiss = { confirming = null },
            onConfirm = { reason ->
                confirming = null
                customer.turnOff(row, reason)
            },
        )
    }
    right?.let { RightsFormSheet(customer, it, onDismiss = { right = null }) }
}

@Composable
private fun HeaderCard(customer: SignedInCustomer, onRead: () -> Unit) {
    val notice = customer.notice
    AppCard(background = colors.tint, border = null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Outlined.Shield, size = 44.dp, iconSize = 24.dp, background = colors.surface)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Your data, your choice", style = AppType.headline, color = colors.text)
                if (notice != null) {
                    val language = Language.fromCode(notice.languageCode)?.englishName ?: notice.languageCode
                    Text("Notice v${notice.version} · $language", style = AppType.caption, color = colors.neutralText)
                }
            }
        }
        LinkButton("Read privacy notice", onClick = onRead, modifier = Modifier.testTag("read-privacy-notice"))
    }
}

@Composable
private fun ConsentsSection(customer: SignedInCustomer, onTurnOff: (Preferences.PurposeRow) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Your consents", Modifier.padding(top = 8.dp))
        val notice = customer.notice
        val consents = customer.consents
        AppCard(padding = 0.dp) {
            when {
                notice != null && consents != null -> Preferences.rows(notice, consents).forEachIndexed { index, row ->
                    if (index > 0) RowDivider()
                    ConsentRow(
                        row = row,
                        pending = row.purpose.code in customer.pendingPurposes,
                        onChange = { on -> if (on) customer.turnOn(row.purpose) else onTurnOff(row) },
                    )
                }
                customer.noticeError != null || customer.consentsError != null -> Column(Modifier.padding(Spacing.card)) {
                    InlineError(customer.noticeError ?: customer.consentsError)
                    LinkButton("Try again", onClick = { customer.refreshPrivacy() })
                }
                else -> CenteredProgress()
            }
        }
    }
}

@Composable
private fun ConsentRow(row: Preferences.PurposeRow, pending: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.card, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(row.purpose.name, style = AppType.body.copy(fontWeight = AppType.label.fontWeight), color = colors.text)
            val since = row.active?.let { Dates.dayMonthYear(it.givenAt) }
            Text(
                when {
                    row.active == null -> "Off"
                    since != null -> "On since $since"
                    else -> "On"
                },
                style = AppType.caption,
                color = colors.secondaryText,
            )
        }
        if (pending) {
            CircularProgressIndicator(Modifier.padding(end = 8.dp).size(16.dp), color = colors.primary, strokeWidth = 2.dp)
        }
        Switch(
            checked = row.isOn,
            onCheckedChange = onChange,
            enabled = !pending,
            colors = switchColors(),
            modifier = Modifier.testTag("privacy-switch-${row.purpose.code}").semantics { contentDescription = row.purpose.name },
        )
    }
}

@Composable
private fun RightsSection(onOpen: (Right) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Your rights", Modifier.padding(top = 8.dp))
        AppCard(padding = 0.dp) {
            Right.entries.forEachIndexed { index, right ->
                if (index > 0) RowDivider(startIndent = 64.dp)
                ListRow(right.title, icon = right.icon(), modifier = Modifier.testTag(right.testTag), onClick = { onOpen(right) })
            }
        }
    }
}

private fun Right.icon(): ImageVector = when (this) {
    Right.ACCESS -> Icons.Outlined.FileDownload
    Right.CORRECTION -> Icons.Outlined.Edit
    Right.ERASURE -> Icons.Outlined.DeleteOutline
    Right.GRIEVANCE -> Icons.Outlined.ReportProblem
    Right.NOMINATION -> Icons.Outlined.PersonAdd
}

@Composable
private fun RequestsSection(customer: SignedInCustomer) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("my-requests")) {
        SectionTitle("My requests", Modifier.padding(top = 8.dp))
        val requests = customer.requests
        AppCard(padding = 0.dp) {
            when {
                requests == null && customer.requestsError != null -> Box(Modifier.padding(Spacing.card)) { InlineError(customer.requestsError) }
                requests == null -> CenteredProgress()
                requests.isEmpty() -> Text(
                    "No requests yet. Requests you send appear here with their status.",
                    style = AppType.body,
                    color = colors.secondaryText,
                    modifier = Modifier.padding(Spacing.card),
                )
                else -> requests.forEachIndexed { index, request ->
                    if (index > 0) RowDivider()
                    RequestRow(request)
                }
            }
        }
        Text("Pull down to refresh.", style = AppType.caption, color = colors.secondaryText, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun RequestRow(request: DataRequest) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.card, vertical = 12.dp).testTag("request-${request.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(RightsRequests.typeLabel(request.requestType), style = AppType.body.copy(fontWeight = AppType.label.fontWeight), color = colors.text)
            Text("via ${RightsRequests.channelLabel(request.channel)}", style = AppType.caption, color = colors.secondaryText)
            Dates.dayMonthYear(request.dueAt)?.let { Text("Reply due $it", style = AppType.caption, color = colors.secondaryText) }
        }
        TonePill(RightsRequests.statusLabel(request.status), RightsRequests.statusTone(request.status))
    }
}

/** Confirm before withdrawing, with an optional reason that is stored on the consent record. */
@Composable
private fun TurnOffDialog(purposeName: String, orgName: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Turn off $purposeName?", style = AppType.title, color = colors.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "$orgName will stop using your data for this. This is recorded in your consent history.",
                    style = AppType.body,
                    color = colors.secondaryText,
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(500) },
                    label = { Text("Reason (optional)") },
                    shape = AppShapes.button,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().testTag("turn-off-reason"),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason) }, modifier = Modifier.testTag("confirm-turn-off")) {
                Text("Turn off", style = AppType.button, color = colors.danger)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("cancel-turn-off")) {
                Text("Cancel", style = AppType.button, color = colors.primary)
            }
        },
    )
}

/** The full privacy notice with the language control. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoticeSheet(customer: SignedInCustomer, onDismiss: () -> Unit) {
    val notice = customer.notice
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.side, end = Spacing.side, bottom = 32.dp)
                .testTag("privacy-notice-sheet"),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            Text("Privacy notice", style = AppType.title, color = colors.text)
            LanguageControl(ConsentCollection.LANGUAGES, customer.language, customer::selectLanguage, enabled = !customer.noticeLoading)
            InlineError(customer.noticeError)
            if (notice == null) {
                CenteredProgress()
            } else {
                Text(notice.title, style = AppType.headline, color = colors.text)
                Text("Version ${notice.version}", style = AppType.caption, color = colors.secondaryText)
                Text(notice.body, style = AppType.body, color = colors.text)
                notice.purposes.forEach { purpose ->
                    Column(Modifier.padding(top = 4.dp)) {
                        Text(purpose.name, style = AppType.body.copy(fontWeight = AppType.label.fontWeight), color = colors.text)
                        Text(purpose.description, style = AppType.body, color = colors.secondaryText)
                        purpose.retentionDays?.let { Text("Kept for $it days", style = AppType.caption, color = colors.secondaryText) }
                    }
                }
            }
        }
    }
}

/** One rights form. Files via the SDK's `fileDataRequest`; on success a snackbar says the reply is due in 90 days. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RightsFormSheet(customer: SignedInCustomer, right: Right, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var form by remember(right) { mutableStateOf(RightsRequests.Form(right)) }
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
                .padding(start = Spacing.side, end = Spacing.side, bottom = 24.dp)
                .testTag("rights-form-${right.type.wire}"),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            Text(right.title, style = AppType.title, color = colors.text)
            Text(right.intro(), style = AppType.body, color = colors.secondaryText)
            when (right) {
                Right.ACCESS -> FormField(form.note, { form = form.copy(note = it) }, "Note (optional)", "note", minLines = 2)
                Right.CORRECTION -> {
                    FormField(form.fieldName, { form = form.copy(fieldName = it) }, "Detail to correct", "field", placeholder = "e.g. Address")
                    FormField(form.value, { form = form.copy(value = it) }, "New value", "value")
                }
                Right.ERASURE -> {
                    WarningCard("Some data must be kept by law, e.g. KYC records.", Icons.Outlined.WarningAmber)
                    FormField(form.note, { form = form.copy(note = it) }, "Reason (optional)", "note", minLines = 2)
                }
                Right.GRIEVANCE -> FormField(form.note, { form = form.copy(note = it) }, "What went wrong?", "note", minLines = 4)
                Right.NOMINATION -> {
                    FormField(form.nomineeName, { form = form.copy(nomineeName = it) }, "Nominee's full name", "nominee-name", words = true)
                    FormField(form.relationship, { form = form.copy(relationship = it) }, "Relationship", "relationship", placeholder = "e.g. Spouse")
                    FormField(form.phone, { form = form.copy(phone = it) }, "Mobile number", "phone", placeholder = "+91 98123 45678", keyboard = KeyboardType.Phone)
                    FormField(form.email, { form = form.copy(email = it) }, "Email (optional)", "email", keyboard = KeyboardType.Email)
                    Text("Add a mobile number or an email so we can reach your nominee.", style = AppType.caption, color = colors.secondaryText)
                }
            }
            InlineError(error)
            Spacer(Modifier.height(4.dp))
            PrimaryButton(
                text = "Send request",
                onClick = {
                    error = null
                    customer.fileRequest(form, onFiled = ::close, onError = { error = it })
                },
                enabled = form.missing == null,
                loading = customer.filing,
                modifier = Modifier.testTag("rights-submit"),
            )
        }
    }
}

private fun Right.intro(): String = when (this) {
    Right.ACCESS -> "We will send you a summary of the personal data we hold about you and how we use it."
    Right.CORRECTION -> "Tell us which detail is wrong and what it should be."
    Right.ERASURE -> "We will erase the personal data we no longer need to keep."
    Right.GRIEVANCE -> "Tell us what went wrong. Our Grievance Officer will look into it."
    Right.NOMINATION -> "Choose someone to exercise your data rights if you die or cannot act for yourself."
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tag: String,
    placeholder: String? = null,
    minLines: Int = 1,
    keyboard: KeyboardType = KeyboardType.Text,
    words: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.take(1000)) },
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        minLines = minLines,
        singleLine = minLines == 1,
        shape = AppShapes.button,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboard,
            capitalization = when {
                keyboard != KeyboardType.Text -> KeyboardCapitalization.None
                words -> KeyboardCapitalization.Words
                else -> KeyboardCapitalization.Sentences
            },
        ),
        modifier = Modifier.fillMaxWidth().testTag("rights-field-$tag"),
    )
}
