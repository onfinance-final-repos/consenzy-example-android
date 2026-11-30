package com.example.consenzy.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.consenzy.AppViewModel
import com.example.consenzy.SignedInCustomer
import com.example.consenzy.Tab
import com.example.consenzy.ui.home.HomeScreen
import com.example.consenzy.ui.offers.OffersScreen
import com.example.consenzy.ui.privacy.PrivacyScreen
import com.example.consenzy.ui.profile.ProfileScreen
import com.example.consenzy.ui.profile.SessionDetailsScreen
import com.example.consenzy.ui.theme.AppType
import com.example.consenzy.ui.theme.colors

/** The signed-in app: four tabs (Home, Offers, Privacy, Profile) with a bottom navigation bar and snackbars. */
@Composable
fun MainTabs(app: AppViewModel, customer: SignedInCustomer, snackbar: SnackbarHostState) {
    if (app.showSessionDetails) {
        SessionDetailsScreen(app, customer, onBack = { app.showSessionDetails = false })
        return
    }
    BackHandler(enabled = app.tab != Tab.HOME) { app.tab = Tab.HOME }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Column {
                HorizontalDivider(color = colors.hairline)
                NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
                    Tab.entries.forEach { tab ->
                        val selected = app.tab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { app.tab = tab },
                            icon = { Icon(tab.icon(selected), contentDescription = null) },
                            label = { Text(tab.label, style = AppType.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.primary,
                                selectedTextColor = colors.primary,
                                indicatorColor = colors.tint,
                                unselectedIconColor = colors.secondaryText,
                                unselectedTextColor = colors.secondaryText,
                            ),
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (app.tab) {
                Tab.HOME -> HomeScreen(app, customer)
                Tab.OFFERS -> OffersScreen(app, customer)
                Tab.PRIVACY -> PrivacyScreen(app, customer)
                Tab.PROFILE -> ProfileScreen(app, customer)
            }
        }
    }
}

private fun Tab.icon(selected: Boolean): ImageVector = when (this) {
    Tab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    Tab.OFFERS -> if (selected) Icons.Filled.LocalOffer else Icons.Outlined.LocalOffer
    Tab.PRIVACY -> if (selected) Icons.Filled.Shield else Icons.Outlined.Shield
    Tab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
}
