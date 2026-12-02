package com.wharzc.prime.farmer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wharzc.prime.R
import com.wharzc.prime.model.AppLanguage
import com.wharzc.prime.model.LanguageState
import com.wharzc.prime.theme.*

private data class GuideSectionItem(
    val number: Int,
    val icon: ImageVector,
    val titleEn: String,
    val bodyEn: String,
    val titleTl: String,
    val bodyTl: String
)

@Composable
fun UserGuideScreen(onBack: () -> Unit) {
    val currentLang = LanguageState.currentLanguage.value
    val isTagalog = currentLang == AppLanguage.TAGALOG

    val sections = listOf(
        GuideSectionItem(
            number = 1,
            icon = Icons.Filled.PlayCircleOutline,
            titleEn = "1. Getting Started",
            bodyEn = "Open PRIME after registering or signing in to view your rice field status right away. Make sure your ESP32 hardware node in the paddy has power and Wi-Fi connectivity so live telemetry syncs automatically.",
            titleTl = "1. Pagsisimula (Getting Started)",
            bodyTl = "Buksan ang PRIME pagkatapos mag-sign in upang makita agad ang lagay ng iyong palayan. Siguraduhing may kuryente at koneksyon sa Wi-Fi ang ESP32 hardware node sa bukid para tuloy-tuloy ang live data."
        ),
        GuideSectionItem(
            number = 2,
            icon = Icons.Filled.Dashboard,
            titleEn = "2. Understanding the Dashboard",
            bodyEn = "The Dashboard summarizes your farm's current health at a glance. Check your farm location, select a day on the weekly calendar, inspect the Overall Status indicator, review nutrient trend charts, and jump directly to Fertilizer or Monitoring actions.",
            titleTl = "2. Pag-unawa sa Dashboard",
            bodyTl = "Ipinapakita ng Dashboard ang kabuuang kalagayan ng palayan sa isang sulyap. Makikita rito ang lokasyon ng bukid, lingguhang kalendaryo, Overall Status, mga trend chart, at mabilisang link papunta sa Monitoring at Fertilizer."
        ),
        GuideSectionItem(
            number = 3,
            icon = Icons.Filled.Sensors,
            titleEn = "3. Using the Monitoring Page",
            bodyEn = "Switch to the Monitoring tab for full sensor gauges and collapsible telemetry cards. Selecting today's date shows LIVE FEED values, while choosing a past calendar date displays recorded HISTORICAL data for that day.",
            titleTl = "3. Paggamit ng Monitoring Page",
            bodyTl = "Pumunta sa Monitoring tab upang makita ang detalyadong sukat ng mga sensor. Kapag pinili ang petsa ngayon, ipapakita ang LIVE FEED; kapag nakaraang petsa sa kalendaryo, lalabas ang naka-save na HISTORICAL data."
        ),
        GuideSectionItem(
            number = 4,
            icon = Icons.Filled.Grass,
            titleEn = "4. Understanding NPK Readings",
            bodyEn = "Nitrogen (N) supports leaf growth and tillering, Phosphorus (P) strengthens root development, and Potassium (K) builds sturdy stems and heavier grains. Readings in mg/kg are color-coded as Low, Optimal, or High.",
            titleTl = "4. Pag-unawa sa NPK Readings",
            bodyTl = "Ang Nitrogen (N) ay para sa paglago ng dahon at suwi, ang Phosphorus (P) para sa matibay na ugat, at ang Potassium (K) para sa malakas na puno at mabigat na butil. May kulay na Low, Optimal, at High ang bawat sukat sa mg/kg."
        ),
        GuideSectionItem(
            number = 5,
            icon = Icons.Filled.Opacity,
            titleEn = "5. Water Quality Readings",
            bodyEn = "Track paddy water temperature (°C), turbidity (NTU), and pH (0–14). Neutral water between pH 6.0 and 7.5 with clear-to-moderate turbidity helps rice roots absorb soil nutrients efficiently.",
            titleTl = "5. Kalidad ng Tubig (Water Quality Readings)",
            bodyTl = "Subaybayan ang temperatura (°C), labo o turbidity (NTU), at pH (0–14) ng tubig. Ang pH na nasa pagitan ng 6.0 hanggang 7.5 at malinaw na tubig ay tumutulong sa maayos na pagsipsip ng sustansya ng palay."
        ),
        GuideSectionItem(
            number = 6,
            icon = Icons.Filled.Water,
            titleEn = "6. Irrigation Water Level",
            bodyEn = "The ultrasonic depth gauge measures the distance in centimeters from the sensor down to the paddy water surface. A reading of 999.0 cm or Sensor Error means the probe wiring or echo path needs inspection.",
            titleTl = "6. Lebel ng Tubig sa Irigasyon",
            bodyTl = "Sinusukat ng ultrasonic sensor ang layo ng tubig sa sentimetro. Kapag lumabas ang 999.0 cm o Sensor Error, suriin ang kable ng sensor o kung may nakaharang sa ilalim nito."
        ),
        GuideSectionItem(
            number = 7,
            icon = Icons.Filled.Memory,
            titleEn = "7. Hardware and Device Overview",
            bodyEn = "Your field unit runs on an ESP32 controller (PrimeNode1) connected to soil NPK, DS18B20 temperature, pH, turbidity, ultrasonic water level, and GPS modules. Status indicators confirm whether telemetry is online and active.",
            titleTl = "7. Kagamitan at Hardware (Device Overview)",
            bodyTl = "Ang hardware sa bukid ay pinapatakbo ng ESP32 controller (PrimeNode1) na may nakakabit na soil NPK, DS18B20 temperature, pH, turbidity, ultrasonic water level, at GPS module na nagpapadala ng data sa app."
        ),
        GuideSectionItem(
            number = 8,
            icon = Icons.Filled.Eco,
            titleEn = "8. Understanding Fertilizer Recommendations",
            bodyEn = "Based on live soil NPK readings, PRIME computes tailored fertilizer rates in kg/ha and 50-kg sacks for Urea (46-0-0), Solophos (0-18-0), and MOP (0-0-60). You can also add custom reminder schedules for timely application.",
            titleTl = "8. Rekomendasyon sa Pataba (Fertilizer)",
            bodyTl = "Batay sa sukat ng NPK, kinakalkula ng PRIME ang saktong dami ng Urea (46-0-0), Solophos (0-18-0), at MOP (0-0-60) sa kg/ha at sako (50 kg). Maaari ka ring magdagdag ng paalala para sa iskedyul ng paglalagay."
        ),
        GuideSectionItem(
            number = 9,
            icon = Icons.AutoMirrored.Filled.ShowChart,
            titleEn = "9. Viewing Historical Data and Trends",
            bodyEn = "Use the Trend & Analysis chart on the Dashboard to inspect hourly, daily, or weekly changes across any sensor parameter, or open the History tab and pick a specific date to inspect archived monitoring logs.",
            titleTl = "9. Makasaysayang Data at Trends",
            bodyTl = "Gamitin ang Trend & Analysis sa Dashboard para makita ang pagbabago ng bawat sensor kada oras, araw, o linggo, o pumunta sa History tab upang pumili ng petsa at silipin ang mga nakaraang tala."
        ),
        GuideSectionItem(
            number = 10,
            icon = Icons.Filled.Notifications,
            titleEn = "10. Understanding Notifications",
            bodyEn = "Tap the notification bell icon in the top header to check nutrient deficiency warnings, abnormal pH or turbidity alerts, irrigation warnings, and hardware error notices, or mark alerts as read once addressed.",
            titleTl = "10. Pag-unawa sa mga Abiso (Notifications)",
            bodyTl = "Pindutin ang bell icon sa itaas upang makita ang mahahalagang alerto tulad ng kulang na sustansya, mataas na labo o maling pH ng tubig, at error sa sensor."
        ),
        GuideSectionItem(
            number = 11,
            icon = Icons.Filled.Map,
            titleEn = "11. Using the GPS Deployment Map",
            bodyEn = "Located on the Monitoring page, the Leaflet map pins your registered hardware node using its GPS coordinates or configured deployment address. Maximize the map to pan, zoom, recenter, and switch between Street, Satellite, and Terrain views.",
            titleTl = "11. Paggamit ng GPS Deployment Map",
            bodyTl = "Sa Monitoring page, ipinapakita ng Leaflet map ang lokasyon ng hardware node gamit ang GPS o naka-save na address. I-maximize ang mapa upang mag-zoom, mag-drag, at magpalit ng Street, Satellite, o Terrain view."
        ),
        GuideSectionItem(
            number = 12,
            icon = Icons.Filled.ManageAccounts,
            titleEn = "12. Account and Profile Management",
            bodyEn = "View your registered farmer name, email, role, and connected hardware node on the Profile page. Switch between English and Tagalog anytime via the top language selector, and use Log Out only when you want to end your session.",
            titleTl = "12. Pamamahala ng Account at Profile",
            bodyTl = "Tingnan ang iyong pangalan, email, tungkulin, at nakakonektang hardware sa Profile page. Maaaring magpalit ng wikang English o Tagalog sa itaas anumang oras, at pindutin lamang ang Log Out kung nais isara ang session."
        )
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Blurred green, yellow, and white gradient background image
        Image(
            painter = painterResource(id = R.drawable.auth_wave_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle scrim so foreground cards and dark green typography remain crisp and legible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = 0.65f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar with Back Button
            Surface(
                color = PrimeGreenDark,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        PrimeChevron(
                            PrimeChevronDirection.BACK,
                            PrimeWhite,
                            if (isTagalog) "Bumalik" else "Back to Profile",
                            fontSize = 24.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = PrimeGreenPale,
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTagalog) "Gabay sa Paggamit ng PRIME" else "PRIME User Guide",
                            color = PrimeWhite,
                            fontFamily = CenturyGothicFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = if (isTagalog)
                                "Kumpletong gabay sa pagbabantay ng palayan at irigasyon"
                            else
                                "Complete guide to monitoring, nutrients & farm hardware",
                            color = PrimeGreenPale,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Responsive Scrollable Content Area (works cleanly on mobile and desktop screens)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 860.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sections.forEach { section ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = PrimeCardWhite.copy(alpha = 0.94f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = PrimeGreenPale,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = section.icon,
                                            contentDescription = null,
                                            tint = PrimeGreenDark,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Text(
                                    text = if (isTagalog) section.titleTl else section.titleEn,
                                    color = PrimeGreenDark,
                                    fontFamily = CenturyGothicFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = if (isTagalog) section.bodyTl else section.bodyEn,
                                color = PrimeTextDark,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
