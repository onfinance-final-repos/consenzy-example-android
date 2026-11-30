package com.example.consenzy.ui.offers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.consenzy.AppViewModel
import com.example.consenzy.MarketingState
import com.example.consenzy.SignedInCustomer
import com.example.consenzy.content.Offer
import com.example.consenzy.journeys.ConsentCheck
import com.example.consenzy.ui.common.AppCard
import com.example.consenzy.ui.common.CenteredProgress
import com.example.consenzy.ui.common.IconBadge
import com.example.consenzy.ui.common.LinkButton
import com.example.consenzy.ui.common.PrimaryButton
import com.example.consenzy.ui.common.ScreenTitle
import com.example.consenzy.ui.common.Spacing
import com.example.consenzy.ui.common.icon
import com.example.consenzy.ui.theme.AppShapes
import com.example.consenzy.ui.theme.AppType
import com.example.consenzy.ui.theme.colors

/**
 * Offers: shown only while the backend consent check for `marketing` allows it (checked on open and on
 * pull-to-refresh). Otherwise a locked state with "Turn on offers"; a failed check keeps offers off (fail closed).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OffersScreen(app: AppViewModel, customer: SignedInCustomer) {
    LaunchedEffect(customer) { customer.refreshMarketing() }

    PullToRefreshBox(
        isRefreshing = customer.marketingRefreshing,
        onRefresh = { customer.refreshMarketing(pulled = true) },
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.side, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            ScreenTitle("Offers")
            when (val state = customer.marketing) {
                MarketingState.Checking -> CenteredProgress(Modifier.padding(top = 48.dp))
                is MarketingState.Allowed -> {
                    customer.content.offers.forEach { offer -> OfferCard(offer) { app.toast("Demo only: ${offer.title}") } }
                    val ledger = ConsentCheck.ledgerPreview(state.check.ledgerHash)
                    Text(
                        if (ledger != null) "Personalised with your consent · ledger $ledger" else "Personalised with your consent",
                        style = AppType.caption,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("offers-evidence"),
                    )
                }
                MarketingState.NotAllowed -> LockedState(busy = customer.turningOnMarketing, onTurnOn = customer::turnOnMarketing)
                is MarketingState.Failed -> FailedState(onRetry = { customer.refreshMarketing() })
            }
        }
    }
}

@Composable
private fun OfferCard(offer: Offer, onView: () -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(offer.glyph.icon(), size = 44.dp, iconSize = 22.dp, shape = AppShapes.button)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(offer.title, style = AppType.headline, color = colors.text)
                Spacer(Modifier.height(4.dp))
                Text(offer.text, style = AppType.body, color = colors.secondaryText)
            }
        }
        LinkButton("View offer", onClick = onView, modifier = Modifier.align(Alignment.End))
    }
}

@Composable
private fun LockedState(busy: Boolean, onTurnOn: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp).testTag("offers-locked"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconBadge(Icons.Outlined.Lock, size = 72.dp, iconSize = 32.dp)
        Spacer(Modifier.height(20.dp))
        Text("Personalised offers are off", style = AppType.headline, color = colors.text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "We use your data for offers only if you agree (DPDP Act s.6). You can turn this off again anytime.",
            style = AppType.body,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 360.dp),
        )
        Spacer(Modifier.height(24.dp))
        PrimaryButton("Turn on offers", onClick = onTurnOn, loading = busy, modifier = Modifier.widthIn(max = 360.dp).testTag("turn-on-offers"))
    }
}

@Composable
private fun FailedState(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp).testTag("offers-error"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconBadge(Icons.Outlined.CloudOff, size = 72.dp, iconSize = 32.dp, background = colors.dangerBg, tint = colors.dangerText)
        Spacer(Modifier.height(20.dp))
        Text(
            "Could not check your consent. Offers stay off.",
            style = AppType.body,
            color = colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 360.dp),
        )
        Spacer(Modifier.height(8.dp))
        LinkButton("Try again", onClick = onRetry)
    }
}
