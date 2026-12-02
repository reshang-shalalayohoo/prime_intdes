package com.wharzc.prime.auth

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.GoogleAuthProvider
import com.wharzc.prime.R
import com.wharzc.prime.theme.*
import com.wharzc.prime.viewmodel.AuthViewModel

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateAdmin: () -> Unit,
    onNavigateFarmer: () -> Unit,
    onSignUpClick: () -> Unit
) {
    val context = LocalContext.current
    var emailOrUsername by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isGoogleLoading by remember { mutableStateOf(false) }

    // Google Sign-In Setup using OAuth 2.0 Web Client ID
    val webClientId = "572055314446-d55f876561b394ef7b9c5f.apps.googleusercontent.com"
    val gso = remember {
        GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()
    }

    val googleSignInClient = remember { GoogleSignIn.getClient(context, gso) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken != null) {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                viewModel.signInWithGoogle(
                    credential = credential,
                    onSuccess = {
                        isGoogleLoading = false
                        onNavigateFarmer()
                    },
                    onError = { err ->
                        isGoogleLoading = false
                        errorMessage = err
                    }
                )
            } else {
                isGoogleLoading = false
                errorMessage = "Google authentication did not provide an ID token."
            }
        } catch (e: ApiException) {
            isGoogleLoading = false
            Log.e("PRIME_AUTH", "Google Sign-In status code: ${e.statusCode}, msg: ${e.message}")
            errorMessage = if (e.statusCode == 12500 || e.statusCode == 10) {
                "Google Sign-In configuration note: Please register SHA-1 in Firebase."
            } else {
                e.localizedMessage ?: "Google Sign-In was cancelled or failed."
            }
        } catch (e: Exception) {
            isGoogleLoading = false
            errorMessage = e.localizedMessage ?: "Authentication error."
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Preserved Green Abstract Wave Background
        Image(
            painter = painterResource(id = R.drawable.auth_wave_bg),
            contentDescription = "Wave Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(28.dp))

            // Transparent PRIME Logo
            Image(
                painter = painterResource(id = R.drawable.prime_logo),
                contentDescription = "PRIME Logo",
                modifier = Modifier
                    .size(130.dp)
                    .padding(4.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "PRIME",
                color = PrimeGreen,
                fontFamily = CenturyGothicFontFamily,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Text(
                text = "Palay Resource & Irrigation Monitoring Efficiency",
                color = PrimeGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp, bottom = 22.dp)
            )

            // Main Authentication Card
            Card(
                colors = CardDefaults.cardColors(containerColor = PrimeCardWhite),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Heading: Log in
                    Text(
                        text = "Log in",
                        color = PrimeGreenDark,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Sign in to access your farm portal",
                        color = PrimeTextLight,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                    )

                    // Username or Email
                    OutlinedTextField(
                        value = emailOrUsername,
                        onValueChange = {
                            emailOrUsername = it
                            errorMessage = null
                        },
                        label = { Text("Username or Email") },
                        leadingIcon = {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = PrimeGreen)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimeGreen,
                            unfocusedBorderColor = PrimeDivider,
                            focusedTextColor = PrimeTextDark,
                            unfocusedTextColor = PrimeTextDark,
                            focusedLabelColor = PrimeGreen,
                            cursorColor = PrimeGreen
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Password
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                        },
                        label = { Text("Password") },
                        leadingIcon = {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = PrimeGreen)
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            val img = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(imageVector = img, contentDescription = null, tint = PrimeTextLight)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimeGreen,
                            unfocusedBorderColor = PrimeDivider,
                            focusedTextColor = PrimeTextDark,
                            unfocusedTextColor = PrimeTextDark,
                            focusedLabelColor = PrimeGreen,
                            cursorColor = PrimeGreen
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = PrimeErrorRed,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Sign In Button (WITHOUT icon beside text)
                    Button(
                        onClick = {
                            viewModel.loginUser(
                                emailOrUsername = emailOrUsername,
                                pass = password,
                                onNavigateAdmin = onNavigateAdmin,
                                onNavigateFarmer = onNavigateFarmer,
                                onError = { errorMessage = it }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimeGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                    ) {
                        Text(
                            text = "Sign In",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimeWhite
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Optional "Continue with Google" button directly below Sign In button
                    Button(
                        onClick = {
                            isGoogleLoading = true
                            errorMessage = null
                            googleSignInLauncher.launch(googleSignInClient.signInIntent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimeCardWhite),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, PrimeDivider),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                modifier = Modifier.size(22.dp),
                                shape = CircleShape,
                                color = Color.Transparent
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "G",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = Color(0xFF4285F4)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = "Continue with Google",
                                color = PrimeTextDark,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isGoogleLoading) {
                        Spacer(modifier = Modifier.height(8.dp))
                        CircularProgressIndicator(
                            color = PrimeGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = PrimeDivider)
                    Spacer(modifier = Modifier.height(14.dp))

                    // Clickable "Don't have an account? Sign Up"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Don't have an account? ", color = PrimeTextLight, fontSize = 13.sp)
                        Text(
                            text = "Sign Up",
                            color = PrimeGreenDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { onSignUpClick() }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(16.dp))

            // Copyright footer at bottom
            Text(
                text = "© 2026 PRIME. All Rights Reserved.",
                color = PrimeWhite.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }
}
