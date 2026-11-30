package com.example.consenzy.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.consenzy.content.Glyph

/** The closest Material icon for each meaning in the banking content. */
fun Glyph.icon(): ImageVector = when (this) {
    Glyph.SEND -> Icons.Outlined.NorthEast
    Glyph.RECEIPT -> Icons.AutoMirrored.Outlined.ReceiptLong
    Glyph.CARD -> Icons.Outlined.CreditCard
    Glyph.DOCUMENT -> Icons.Outlined.Description
    Glyph.CALENDAR -> Icons.Outlined.CalendarMonth
    Glyph.PLUS_CIRCLE -> Icons.Outlined.AddCircleOutline
    Glyph.LOCK_OPEN -> Icons.Outlined.LockOpen
    Glyph.DOCUMENT_PLUS -> Icons.AutoMirrored.Outlined.NoteAdd
    Glyph.FOLDER -> Icons.Outlined.Folder
    Glyph.PERSON_PLUS -> Icons.Outlined.PersonAdd
    Glyph.PLUS -> Icons.Outlined.Add
    Glyph.REPEAT -> Icons.Outlined.Repeat
    Glyph.ARROW_DOWN_LEFT -> Icons.Outlined.SouthWest
    Glyph.ARROW_UP_RIGHT -> Icons.Outlined.NorthEast
    Glyph.QR -> Icons.Outlined.QrCodeScanner
    Glyph.PEOPLE -> Icons.Outlined.People
    Glyph.PHONE -> Icons.Outlined.PhoneAndroid
    Glyph.LOAN -> Icons.Outlined.Payments
    Glyph.SAVINGS -> Icons.Outlined.Savings
    Glyph.GOLD -> Icons.Outlined.WorkspacePremium
    Glyph.STORE -> Icons.Outlined.Storefront
    Glyph.HEALTH -> Icons.Outlined.HealthAndSafety
    Glyph.HEART -> Icons.Outlined.MonitorHeart
    Glyph.WALK -> Icons.AutoMirrored.Outlined.DirectionsWalk
    Glyph.ROCKET -> Icons.Outlined.RocketLaunch
    Glyph.TAX -> Icons.Outlined.RequestQuote
    Glyph.TRENDING_UP -> Icons.AutoMirrored.Outlined.TrendingUp
    Glyph.PERCENT -> Icons.Outlined.Percent
    Glyph.GIFT -> Icons.Outlined.CardGiftcard
    Glyph.WALLET -> Icons.Outlined.AccountBalanceWallet
}
