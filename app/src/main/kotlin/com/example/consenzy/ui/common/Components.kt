package com.example.consenzy.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.example.consenzy.journeys.RightsRequests
import com.example.consenzy.session.BackendException
import com.example.consenzy.ui.theme.AppShapes
import com.example.consenzy.ui.theme.AppType
import com.example.consenzy.ui.theme.colors
import `in`.onfinance.consent.core.ConsentApiException
import `in`.onfinance.consent.core.Language
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Screen side padding, card padding and the gap between cards (4-pt grid). */
object Spacing {
    val side = 20.dp
    val card = 16.dp
    val gap = 12.dp
}

/** A short, readable message for an SDK, backend or network failure. */
fun Throwable.userMessage(): String = when (this) {
    is ConsentApiException -> detail
    is BackendException -> message ?: "The server answered HTTP $status."
    is UnknownHostException, is ConnectException, is SocketTimeoutException ->
        "Could not reach the server. Check your connection and try again."
    is IllegalArgumentException -> when {
        message.orEmpty().startsWith("nomineeEmail") -> "Enter a valid email address."
        message.orEmpty().startsWith("nomineePhone") -> "Enter a valid mobile number, e.g. +91 98123 45678."
        else -> message?.replaceFirstChar { it.uppercase() } ?: "Check the details and try again."
    }
    is IOException -> message ?: "Network error. Try again."
    else -> message ?: javaClass.simpleName
}

/** A white card with a hairline border, radius 16 and padding 16. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    background: Color = colors.surface,
    border: Color? = colors.hairline,
    padding: Dp = Spacing.card,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.card,
        color = background,
        border = border?.let { BorderStroke(1.dp, it) },
    ) {
        Column(Modifier.padding(padding), content = content)
    }
}

/** Screen title (22/700) with the side padding. */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = AppType.title,
        color = colors.text,
        modifier = modifier.semantics { heading() },
    )
}

/** Section title above a card. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().defaultMinSize(minHeight = 32.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = AppType.headline, color = colors.text, modifier = Modifier.weight(1f).semantics { heading() })
        trailing?.invoke()
    }
}

/** A circle (or other shape) in the tint colour with a primary icon. Decorative unless [contentDescription] is set. */
@Composable
fun IconBadge(
    icon: ImageVector,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    shape: Shape = CircleShape,
    background: Color = colors.tint,
    tint: Color = colors.primary,
    contentDescription: String? = null,
) {
    Box(Modifier.size(size).clip(shape).background(background), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** A circle with initials. */
@Composable
fun Avatar(
    initials: String,
    size: Dp = 40.dp,
    background: Color = colors.tint,
    color: Color = colors.primary,
    style: TextStyle = AppType.headline,
) {
    Box(Modifier.size(size).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Text(initials, style = style, color = color, maxLines = 1)
    }
}

/** A fully rounded pill. */
@Composable
fun Pill(text: String, background: Color, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = AppType.caption.copy(fontWeight = AppType.label.fontWeight),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.clip(CircleShape).background(background).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** A request status pill: Received neutral, In progress warning, Completed success, Rejected / Withdrawn danger. */
@Composable
fun TonePill(text: String, tone: RightsRequests.Tone, modifier: Modifier = Modifier) {
    val c = colors
    val (bg, fg) = when (tone) {
        RightsRequests.Tone.NEUTRAL -> c.neutralBg to c.neutralText
        RightsRequests.Tone.WARNING -> c.warningBg to c.warning
        RightsRequests.Tone.SUCCESS -> c.successBg to c.successText
        RightsRequests.Tone.DANGER -> c.dangerBg to c.dangerText
    }
    Pill(text, bg, fg, modifier)
}

/** Full-width primary button (radius 12, 52 tall) with an optional spinner while [loading]. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    container: Color = colors.primary,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = AppShapes.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = Color.White,
            disabledContainerColor = if (loading) container else colors.hairline,
            disabledContentColor = if (loading) Color.White else colors.secondaryText,
        ),
        modifier = modifier.fillMaxWidth().height(52.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = AppType.button, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Text button in the primary colour with a 48-dp touch target. */
@Composable
fun LinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = colors.primary) {
    TextButton(onClick = onClick, enabled = enabled, modifier = modifier.defaultMinSize(minHeight = 48.dp), shape = AppShapes.button) {
        Text(text, style = AppType.button, color = if (enabled) color else colors.secondaryText)
    }
}

/** A tappable row: icon badge, title, optional subtitle, chevron. At least 56 tall. */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    titleColor: Color = colors.text,
    iconBackground: Color = colors.tint,
    iconTint: Color = colors.primary,
    showChevron: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = Spacing.card, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) IconBadge(icon, size = 36.dp, iconSize = 20.dp, background = iconBackground, tint = iconTint)
        Column(Modifier.weight(1f)) {
            Text(title, style = AppType.body.copy(fontWeight = AppType.label.fontWeight), color = titleColor)
            if (subtitle != null) Text(subtitle, style = AppType.caption, color = colors.secondaryText)
        }
        if (showChevron) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = colors.secondaryText)
        }
    }
}

/** A hairline divider, indented to line up with row text. */
@Composable
fun RowDivider(startIndent: Dp = Spacing.card) {
    HorizontalDivider(Modifier.padding(start = startIndent), thickness = 1.dp, color = colors.hairline)
}

/** A red inline error with an icon. */
@Composable
fun InlineError(text: String?, modifier: Modifier = Modifier) {
    if (text == null) return
    Row(
        modifier
            .fillMaxWidth()
            .clip(AppShapes.button)
            .background(colors.dangerBg)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = colors.dangerText, modifier = Modifier.size(18.dp))
        Text(text, style = AppType.body.copy(fontSize = AppType.label.fontSize), color = colors.dangerText)
    }
}

/** A warning card (warning colours), e.g. the guardian-consent message for a minor. */
@Composable
fun WarningCard(text: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(AppShapes.card)
            .background(colors.warningBg)
            .padding(Spacing.card),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.warning, modifier = Modifier.size(22.dp))
        Text(text, style = AppType.body, color = colors.warning)
    }
}

/** A centred spinner in the primary colour. */
@Composable
fun CenteredProgress(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = colors.primary, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
    }
}

/** The notice language control: `English | हिन्दी`. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageControl(
    languages: List<Language>,
    selected: Language,
    onSelect: (Language) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTagPrefix: String = "language-",
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        languages.forEachIndexed { index, language ->
            SegmentedButton(
                selected = language == selected,
                onClick = { onSelect(language) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, languages.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = colors.tint,
                    activeContentColor = colors.primaryDark,
                    activeBorderColor = colors.primary,
                    inactiveContainerColor = colors.surface,
                    inactiveContentColor = colors.text,
                    inactiveBorderColor = colors.hairline,
                ),
                icon = {},
                modifier = Modifier.testTag("$testTagPrefix${language.wire}"),
            ) { Text(language.nativeName, style = AppType.label) }
        }
    }
}

/** A small chip for a data category. */
@Composable
fun DataChip(text: String) {
    Text(
        text,
        style = AppType.caption,
        color = colors.neutralText,
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, colors.hairline, CircleShape)
            .background(colors.background)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Switches in the organisation's primary colour. */
@Composable
fun switchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = colors.primary,
    checkedBorderColor = colors.primary,
)

/**
 * One line of text that shrinks (down to [minFontSize]) instead of wrapping when it does not fit, e.g. a crore
 * amount on a 320-dp-wide phone or with a large font scale. Compose 1.7 has no built-in auto-size, so it measures.
 */
@Composable
fun AutoShrinkText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSize: TextUnit = 18.sp,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val maxWidth = constraints.maxWidth
        val fitted = remember(text, style, maxWidth, measurer) {
            var size = style.fontSize.value
            fun styleAt(s: Float) = style.copy(fontSize = s.sp, lineHeight = (s * 1.2f).sp)
            while (size > minFontSize.value &&
                measurer.measure(text, styleAt(size), maxLines = 1, softWrap = false).size.width > maxWidth
            ) {
                size -= 1f
            }
            styleAt(size)
        }
        Text(text, style = fitted, color = color, maxLines = 1, softWrap = false)
    }
}
