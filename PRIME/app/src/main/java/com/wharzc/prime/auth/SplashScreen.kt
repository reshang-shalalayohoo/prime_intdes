package com.wharzc.prime.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.R
import com.wharzc.prime.theme.CenturyGothicFontFamily
import com.wharzc.prime.theme.PrimeGreenDark
import com.wharzc.prime.theme.PrimeTextLight
import com.wharzc.prime.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    authViewModel: AuthViewModel,
    onNavigateNext: (String) -> Unit
) {
    val rotationY = remember { Animatable(0f) }
    val extrudeOffset = remember { Animatable(3.5f) }
    val titleAlpha = remember { Animatable(0f) }

    var resolvedRoute by remember { mutableStateOf<String?>(null) }
    var navigated by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Resolve persisted session in parallel with splash animation
        authViewModel.resolveStartupDestination { destination ->
            resolvedRoute = destination
        }

        // Step 1: Smooth 360-degree 3D rotation (1400ms)
        rotationY.animateTo(
            targetValue = 360f,
            animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing)
        )
        extrudeOffset.animateTo(0f, animationSpec = tween(250))
        rotationY.snapTo(0f)

        // Step 2: Reveal "PRIME" and subtitle
        titleAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 600, easing = LinearEasing)
        )

        delay(550)

        // Wait briefly if session verification is still completing
        var waitedMs = 0
        while (resolvedRoute == null && waitedMs < 2000) {
            delay(50)
            waitedMs += 50
        }

        if (!navigated) {
            navigated = true
            onNavigateNext(resolvedRoute ?: "welcome_screen")
        }
    }

    // Plain White Background with 3D Logo Rotation exclusively on Splash Screen
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(190.dp)
                    .graphicsLayer {
                        this.rotationY = rotationY.value
                        this.cameraDistance = 12f * density
                    }
            ) {
                if (extrudeOffset.value > 0f) {
                    Image(
                        painter = painterResource(id = R.drawable.prime_logo),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .size(185.dp)
                            .offset(
                                x = extrudeOffset.value.dp,
                                y = (extrudeOffset.value * 0.7f).dp
                            )
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.prime_logo),
                    contentDescription = "PRIME Logo 3D",
                    modifier = Modifier.size(185.dp)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "PRIME",
                color = PrimeGreenDark,
                fontFamily = CenturyGothicFontFamily,
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                modifier = Modifier.alpha(titleAlpha.value)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Palay Resource & Irrigation Monitoring Efficiency",
                color = PrimeGreenDark.copy(alpha = 0.85f),
                fontFamily = CenturyGothicFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .alpha(titleAlpha.value)
            )
        }

        Text(
            text = "@ 2026 PRIME. All Rights Reserved.",
            color = PrimeTextLight.copy(alpha = 0.75f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
        )
    }
}
