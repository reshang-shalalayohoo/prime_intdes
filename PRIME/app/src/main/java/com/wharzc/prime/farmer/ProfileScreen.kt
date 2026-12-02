package com.wharzc.prime.farmer

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.wharzc.prime.model.AppStrings
import com.wharzc.prime.model.LanguageState
import com.wharzc.prime.theme.*

@Composable
fun ProfileScreen(
    onOpenUserGuide: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val sessionPrefs = remember { context.getSharedPreferences("prime_auth_session", Context.MODE_PRIVATE) }
    var farmerName by remember {
        mutableStateOf(sessionPrefs.getString("user_name", null)?.takeIf { it.isNotBlank() } ?: "Farmer")
    }
    var farmerEmail by remember {
        mutableStateOf(sessionPrefs.getString("user_email", null)?.takeIf { it.isNotBlank() } ?: "Loading...")
    }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val currentLang = LanguageState.currentLanguage.value

    LaunchedEffect(Unit) {
        val user = FirebaseAuth.getInstance().currentUser
        val userId = user?.uid
        if (userId != null) {
            farmerName = user.displayName?.takeIf { it.isNotBlank() } ?: "Farmer"
            farmerEmail = user.email ?: ""

            FirebaseFirestore.getInstance().collection("users").document(userId)
                .get().addOnSuccessListener { doc ->
                    val firestoreName = doc.getString("name")
                    val firestoreEmail = doc.getString("email")
                    if (!firestoreName.isNullOrBlank()) farmerName = firestoreName
                    if (!firestoreEmail.isNullOrBlank()) farmerEmail = firestoreEmail
                }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    AppStrings.get("confirm_logout", currentLang),
                    color = PrimeTextDark,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CenturyGothicFontFamily
                )
            },
            text = {
                Text(
                    AppStrings.get("logout_message", currentLang),
                    color = PrimeTextMedium
                )
            },
            containerColor = PrimeCardWhite,
            shape = RoundedCornerShape(16.dp),
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimeErrorRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(AppStrings.get("logout", currentLang), color = PrimeWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(AppStrings.get("cancel", currentLang), color = PrimeGreenDark, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimeBgScreen)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimeGreenDark, PrimeGreen)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(68.dp),
                    shape = CircleShape,
                    color = PrimeWhite,
                    shadowElevation = 3.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Profile",
                            tint = PrimeGreen,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = farmerName,
                    color = PrimeWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CenturyGothicFontFamily
                )
                Text(
                    text = farmerEmail,
                    color = PrimeGreenPale,
                    fontSize = 11.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Account Details Card
        Card(
            colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = AppStrings.get("account_details", currentLang),
                    color = PrimeGreenDark,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CenturyGothicFontFamily,
                    fontSize = 14.sp
                )

                HorizontalDivider(color = PrimeDivider)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(AppStrings.get("full_name", currentLang), color = PrimeTextLight, fontSize = 10.5.sp)
                        Text(farmerName, color = PrimeTextDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Email, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(AppStrings.get("email_address", currentLang), color = PrimeTextLight, fontSize = 10.5.sp)
                        Text(farmerEmail, color = PrimeTextDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(AppStrings.get("system_role", currentLang), color = PrimeTextLight, fontSize = 10.5.sp)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = PrimeGreenPale,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                AppStrings.get("farmer_role", currentLang),
                                color = PrimeGreenDark,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Smartphone, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(AppStrings.get("connected_node", currentLang), color = PrimeTextLight, fontSize = 10.5.sp)
                        Text("PrimeNode1 (Active)", color = PrimeTextDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // PRIME User Guide Button Card -> Navigates to full-page UserGuideScreen
        Card(
            onClick = onOpenUserGuide,
            colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = PrimeGreenPale,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = PrimeGreen, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = AppStrings.get("open_guide", currentLang),
                            color = PrimeGreenDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = AppStrings.get("open_guide_sub", currentLang),
                            color = PrimeTextLight,
                            fontSize = 10.5.sp
                        )
                    }
                }

                PrimeChevron(PrimeChevronDirection.FORWARD, PrimeGreen, null, fontSize = 24.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Redesigned Logout Button - clean, full-width, rounded, subtle pale-red background
        Button(
            onClick = { showLogoutDialog = true },
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimeErrorRed.copy(alpha = 0.10f),
                contentColor = PrimeErrorRed
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = "Log Out",
                tint = PrimeErrorRed,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Log Out",
                color = PrimeErrorRed,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(84.dp))
    }
}
