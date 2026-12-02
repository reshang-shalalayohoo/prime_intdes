package com.wharzc.prime.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.R
import com.wharzc.prime.theme.*

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    val welcomeAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        welcomeAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
        )
    }

    // ─── WELCOME PAGE: EXACT LAYOUT BASED ON GUIDE IMAGE (NO 3D ROTATION) ───
    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(welcomeAlpha.value)
    ) {
        // Natural rice field image background
        Image(
            painter = painterResource(id = R.drawable.welcome_rice_bg),
            contentDescription = "Rice Field Background",
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Upper portion: Centered Logo + PRIME Title + Full Subtitle
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.prime_logo),
                    contentDescription = "PRIME Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(150.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "PRIME",
                    color = PrimeGreenDark,
                    fontFamily = CenturyGothicFontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Palay Resource & Irrigation Monitoring Efficiency",
                    color = PrimeGreenDark,
                    fontFamily = CenturyGothicFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }

            // Flexible responsive spacer pushing statement down into the golden crop area
            Spacer(modifier = Modifier.weight(1f))

            // Statement: "Know Your Soil.\nManage Your Water.\nGrow Better Rice."
            Text(
                text = "Know Your Soil.\nManage Your Water.\nGrow Better Rice.",
                color = Color.White,
                fontFamily = CenturyGothicFontFamily,
                fontSize = 26.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Start,
                letterSpacing = 0.5.sp,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.70f),
                        offset = Offset(1.5f, 2.5f),
                        blurRadius = 8f
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Start)
                    .padding(start = 12.dp, end = 12.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Get Started Button: Centered, dark green pill container, white bold text
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = onGetStarted,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimeGreenDark
                    ),
                    shape = RoundedCornerShape(28.dp),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 2.dp
                    ),
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Get Started",
                        color = Color.White,
                        fontFamily = CenturyGothicFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(38.dp))

            // Footer copyright notice
            Text(
                text = "@ 2026 PRIME. All Rights Reserved.",
                color = Color.White.copy(alpha = 0.95f),
                fontFamily = CenturyGothicFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.60f),
                        offset = Offset(1f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )
        }
    }
}
