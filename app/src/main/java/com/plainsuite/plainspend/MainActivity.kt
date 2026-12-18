package com.plainsuite.plainspend

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainspend.ui.navigation.PlainNavHost
import com.plainsuite.plainspend.ui.theme.PlainMotion
import com.plainsuite.plainspend.ui.theme.PlainSpacing
import com.plainsuite.plainspend.ui.theme.PlainSpendTheme
import com.plainsuite.plainspend.ui.theme.PlainTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as PlainSpendApplication).container

        setContent {
            val isDarkTheme by appContainer.preferencesRepository.isDarkTheme
                .collectAsStateWithLifecycle(initialValue = true)
            var showBootSplash by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(420L)
                showBootSplash = false
            }

            PlainSpendTheme(darkTheme = isDarkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PlainNavHost(container = appContainer)

                    AnimatedVisibility(
                        visible = showBootSplash,
                        exit = fadeOut(animationSpec = tween(PlainMotion.SURFACE_ENTER_MS))
                    ) {
                        BootSplashOverlay(isDarkTheme = isDarkTheme)
                    }
                }
            }
        }
    }
}

@Composable
private fun BootSplashOverlay(isDarkTheme: Boolean) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = PlainSpacing.pageMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.padding(top = 48.dp))

        Image(
            painter = painterResource(
                id = if (isDarkTheme) {
                    R.drawable.ic_boot_splash_dark
                } else {
                    R.drawable.ic_boot_splash_light
                }
            ),
            contentDescription = "Plain Spend mark",
            modifier = Modifier.size(88.dp)
        )

        Column(
            modifier = Modifier.padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
        ) {
            Text(
                text = "Plain Spend",
                style = typography.titleMd,
                color = colors.onBackground
            )
            Text(
                text = "Plain Suite",
                style = typography.labelSm,
                color = colors.mutedText
            )
        }
    }
}
