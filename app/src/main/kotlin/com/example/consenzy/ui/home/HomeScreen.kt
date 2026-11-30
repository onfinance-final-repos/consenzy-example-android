package com.example.consenzy.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.consenzy.AppViewModel
import com.example.consenzy.MarketingState
import com.example.consenzy.SignedInCustomer
import com.example.consenzy.content.Activity
import com.example.consenzy.content.Hero
import com.example.consenzy.content.QuickAction
import com.example.consenzy.format.Dates
import com.example.consenzy.ui.common.AppCard
import com.example.consenzy.ui.common.AutoShrinkText
import com.example.consenzy.ui.common.Avatar
import com.example.consenzy.ui.common.IconBadge
import com.example.consenzy.ui.common.RowDivider
import com.example.consenzy.ui.common.SectionTitle
import com.example.consenzy.ui.common.Spacing
import com.example.consenzy.ui.common.icon
import com.example.consenzy.ui.theme.AppShapes
import com.example.consenzy.ui.theme.AppType
import com.example.consenzy.ui.theme.colors
import java.util.Calendar

/** Home: greeting, the hero balance card, quick actions, the offers nudge (when marketing is off) and recent activity. */
@Composable
fun HomeScreen(app: AppViewModel, customer: SignedInCustomer) {
    val content = customer.content
    var hidden by rememberSaveable { mutableStateOf(false) }
    val greeting = remember { Dates.greeting(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.side, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.gap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(customer.initials, size = 40.dp)
            Spacer(Modifier.size(12.dp))
            Text(
                if (customer.firstName.isEmpty()) greeting else "$greeting, ${customer.firstName}",
                style = AppType.headline,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).testTag("greeting"),
            )
            IconButton(onClick = { app.toast("No new notifications") }, modifier = Modifier.testTag("notifications")) {
                Icon(Icons.Outlined.NotificationsNone, contentDescription = "Notifications", tint = colors.text)
            }
        }

        if (customer.isGuardian) {
            Row(
                Modifier.fillMaxWidth().clip(AppShapes.button).background(colors.tint).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.FamilyRestroom, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                Text("Managing ${customer.firstName}'s account as guardian", style = AppType.label, color = colors.primaryDark)
            }
        }

        HeroCard(content.hero, hidden, onToggle = { hidden = !hidden })
        QuickActions(content.actions) { app.toast("Demo only: ${it.label}") }

        if (customer.marketing is MarketingState.NotAllowed) {
            OffersNudge(busy = customer.turningOnMarketing, onTurnOn = customer::turnOnMarketing)
        }

        SectionTitle("Recent activity", Modifier.padding(top = 8.dp))
        AppCard(padding = 0.dp) {
            content.activity.forEachIndexed { index, activity ->
                if (index > 0) RowDivider(startIndent = 64.dp)
                ActivityRow(activity)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Primary card with two translucent circles in the top-right corner and a show / hide eye. */
@Composable
private fun HeroCard(hero: Hero, hidden: Boolean, onToggle: () -> Unit) {
    val soft = Color.White.copy(alpha = 0.8f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(AppShapes.hero)
            .background(colors.primary)
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.08f), radius = 104.dp.toPx(), center = Offset(size.width - 4.dp.toPx(), -28.dp.toPx()))
                drawCircle(Color.White.copy(alpha = 0.12f), radius = 56.dp.toPx(), center = Offset(size.width - 20.dp.toPx(), 58.dp.toPx()))
            }
            .padding(20.dp)
            .testTag("hero-card"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(hero.label, style = AppType.label, color = soft, modifier = Modifier.weight(1f))
            IconButton(onClick = onToggle, modifier = Modifier.size(44.dp).testTag("toggle-amount")) {
                Icon(
                    if (hidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    contentDescription = if (hidden) "Show amount" else "Hide amount",
                    tint = Color.White,
                )
            }
        }
        AutoShrinkText(
            if (hidden) "••••••" else hero.amount,
            style = AppType.display,
            color = Color.White,
            modifier = Modifier.fillMaxWidth().testTag("hero-amount"),
        )
        Spacer(Modifier.height(6.dp))
        Text(hero.sub, style = AppType.caption, color = soft)
    }
}

@Composable
private fun QuickActions(actions: List<QuickAction>, onClick: (QuickAction) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        actions.forEachIndexed { index, action ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(AppShapes.button)
                    .clickable(role = Role.Button) { onClick(action) }
                    .padding(vertical = 6.dp)
                    .testTag("quick-action-$index"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconBadge(action.glyph.icon(), size = 52.dp, iconSize = 24.dp)
                Spacer(Modifier.height(8.dp))
                Text(
                    action.label,
                    style = AppType.caption,
                    color = colors.text,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun OffersNudge(busy: Boolean, onTurnOn: () -> Unit) {
    AppCard(background = colors.tint, border = null, modifier = Modifier.testTag("offers-nudge")) {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(Icons.Outlined.AutoAwesome, size = 40.dp, iconSize = 22.dp, background = colors.surface)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Offers picked for you", style = AppType.headline, color = colors.text)
                Spacer(Modifier.height(2.dp))
                Text("Turn on marketing messages to see personalised offers.", style = AppType.body, color = colors.neutralText)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onTurnOn,
                    enabled = !busy,
                    shape = AppShapes.button,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        disabledContainerColor = colors.primary,
                        disabledContentColor = Color.White,
                    ),
                    modifier = Modifier.height(44.dp).testTag("home-turn-on"),
                ) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                    }
                    Text("Turn on", style = AppType.button)
                }
            }
        }
    }
}

@Composable
private fun ActivityRow(activity: Activity) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(activity.glyph.icon(), size = 36.dp, iconSize = 18.dp)
        Column(Modifier.weight(1f)) {
            Text(activity.title, style = AppType.body.copy(fontWeight = AppType.label.fontWeight), color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(activity.whenText, style = AppType.caption, color = colors.secondaryText)
        }
        activity.amountText?.let {
            Text(
                it,
                style = AppType.body.copy(fontWeight = AppType.label.fontWeight),
                color = if (activity.isCredit) colors.successText else colors.text,
            )
        }
    }
}
