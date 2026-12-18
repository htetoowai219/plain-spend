package com.plainsuite.plainspend.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.plainsuite.plainspend.AppContainer
import com.plainsuite.plainspend.ui.components.PlainDivider
import com.plainsuite.plainspend.ui.components.PlainIcons
import com.plainsuite.plainspend.ui.overview.OverviewScreen
import com.plainsuite.plainspend.ui.overview.OverviewViewModel
import com.plainsuite.plainspend.ui.savings.SavingsScreen
import com.plainsuite.plainspend.ui.savings.SavingsViewModel
import com.plainsuite.plainspend.ui.settings.SettingsScreen
import com.plainsuite.plainspend.ui.settings.SettingsViewModel
import com.plainsuite.plainspend.ui.spend.SpendScreen
import com.plainsuite.plainspend.ui.spend.SpendViewModel
import com.plainsuite.plainspend.ui.theme.PlainMotion
import com.plainsuite.plainspend.ui.theme.PlainSpacing
import com.plainsuite.plainspend.ui.theme.PlainTheme

object PlainRoutes {
    const val SPEND = "spend"
    const val SAVINGS = "savings"
    const val OVERVIEW = "overview"
    const val SETTINGS = "settings"
}

private enum class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    SPEND(PlainRoutes.SPEND, "Spend", PlainIcons.Spend),
    SAVINGS(PlainRoutes.SAVINGS, "Savings", PlainIcons.Savings),
    OVERVIEW(PlainRoutes.OVERVIEW, "Overview", PlainIcons.Overview)
}

@Composable
fun PlainNavHost(
    container: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute in setOf(
        PlainRoutes.SPEND,
        PlainRoutes.SAVINGS,
        PlainRoutes.OVERVIEW
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlainTheme.colors.background)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            NavHost(
                navController = navController,
                startDestination = PlainRoutes.SPEND,
                enterTransition = { fadeIn(animationSpec = tween(durationMillis = PlainMotion.STATE_CHANGE_MS)) },
                exitTransition = { fadeOut(animationSpec = tween(durationMillis = PlainMotion.STATE_CHANGE_MS)) },
                popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = PlainMotion.STATE_CHANGE_MS)) },
                popExitTransition = { fadeOut(animationSpec = tween(durationMillis = PlainMotion.STATE_CHANGE_MS)) }
            ) {
                composable(PlainRoutes.SPEND) {
                    val vm: SpendViewModel = viewModel(
                        factory = SpendViewModel.Factory(
                            spendRepository = container.spendRepository,
                            preferencesRepository = container.preferencesRepository,
                            secureApiKeyStorage = container.secureApiKeyStorage,
                            geminiReceiptScanner = container.geminiReceiptScanner,
                            voiceAudioRecorder = container.voiceAudioRecorder,
                            onDeviceExpenseExtractor = container.onDeviceExpenseExtractor,
                            onDeviceSpeechController = container.onDeviceSpeechController
                        )
                    )
                    SpendScreen(
                        viewModel = vm,
                        onNavigateSettings = { navController.navigate(PlainRoutes.SETTINGS) }
                    )
                }

                composable(PlainRoutes.SAVINGS) {
                    val vm: SavingsViewModel = viewModel(
                        factory = SavingsViewModel.Factory(
                            spendRepository = container.spendRepository,
                            preferencesRepository = container.preferencesRepository
                        )
                    )
                    SavingsScreen(viewModel = vm)
                }

                composable(PlainRoutes.OVERVIEW) {
                    val vm: OverviewViewModel = viewModel(
                        factory = OverviewViewModel.Factory(
                            spendRepository = container.spendRepository,
                            preferencesRepository = container.preferencesRepository
                        )
                    )
                    OverviewScreen(viewModel = vm)
                }

                composable(PlainRoutes.SETTINGS) {
                    val vm: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.Factory(
                            preferencesRepository = container.preferencesRepository,
                            spendRepository = container.spendRepository,
                            secureApiKeyStorage = container.secureApiKeyStorage,
                            geminiReceiptScanner = container.geminiReceiptScanner
                        )
                    )
                    SettingsScreen(
                        viewModel = vm,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }

        if (showBottomBar) {
            PlainBottomNavBar(
                currentRoute = currentRoute,
                onSelectTab = { tab ->
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@Composable
private fun PlainBottomNavBar(
    currentRoute: String?,
    onSelectTab: (BottomTab) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.navSurface)
            .navigationBarsPadding()
    ) {
        PlainDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val tint = if (selected) colors.primary else colors.mutedText

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = tab.label,
                        style = typography.labelMd,
                        color = tint
                    )
                }
            }
        }
    }
}
