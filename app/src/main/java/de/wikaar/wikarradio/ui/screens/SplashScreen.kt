package de.wikaar.wikarradio.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.ui.components.AudioVisualizer
import de.wikaar.wikarradio.ui.components.BottomGlowWaves

/**
 * Design screen 01 — Splash: microphone in headphones with the metallic W, "Radio", an animated
 * equalizer and a loading indicator over orange light waves. Always dark: it continues the system
 * splash (values-v31/themes.xml), which uses the same background colour.
 */
@Composable
fun WSplashScreen(modifier: Modifier = Modifier) {
    val appName = stringResource(R.string.app_name)
    Box(
        modifier.fillMaxSize().background(Color(0xFF08090B)).semantics { contentDescription = appName }
    ) {
        BottomGlowWaves(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.36f))
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painterResource(R.drawable.w_radio_logo), contentDescription = null,
                modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).aspectRatio(720f / 565f)
            )
            Text(
                "Radio",
                style = TextStyle(
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFAEB7C4), Color(0xFFEEF2F8))),
                    fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                )
            )
            Spacer(Modifier.height(18.dp))
            AudioVisualizer(active = true, bars = 17, modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth().height(64.dp))
            Spacer(Modifier.height(36.dp))
            Text(appName, color = Color(0xFFD8DDE5), fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator(color = Color(0xFFAEB4BE), strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
        }
    }
}
