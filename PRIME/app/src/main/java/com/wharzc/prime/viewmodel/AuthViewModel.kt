package com.wharzc.prime.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Admin configuration
    private val ADMIN_USERNAME = "prime_admin"
    private val ADMIN_PASS_HASH = "04712f79a0258803aa9e91b6032f94be179fbbc8370f518cb35856de0404ed6e"

    companion object {
        private const val PREFS_NAME = "prime_auth_session"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_USER_UID = "user_uid"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_HAS_EVER_SIGNED_IN = "has_ever_signed_in"
        private const val KEY_EXPLICITLY_LOGGED_OUT = "explicitly_logged_out"

        const val ROLE_FARMER = "farmer"
        const val ROLE_ADMIN = "admin"
    }

    private fun saveSession(role: String, uid: String, name: String, email: String) {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_USER_ROLE, role)
            .putString(KEY_USER_UID, uid)
            .putString(KEY_USER_NAME, name)
            .putString(KEY_USER_EMAIL, email)
            .putBoolean(KEY_HAS_EVER_SIGNED_IN, true)
            .putBoolean(KEY_EXPLICITLY_LOGGED_OUT, false)
            .apply()
    }

    fun clearSession() {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .remove(KEY_USER_ROLE)
            .remove(KEY_USER_UID)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_EMAIL)
            .putBoolean(KEY_EXPLICITLY_LOGGED_OUT, true)
            .apply()
    }

    fun getCachedUserName(): String = prefs.getString(KEY_USER_NAME, "") ?: ""
    fun getCachedUserEmail(): String = prefs.getString(KEY_USER_EMAIL, "") ?: ""

    /**
     * Resolves the startup destination after the Splash screen:
     * - Valid authenticated admin session -> admin_dashboard
     * - Valid authenticated farmer session (verified via FirebaseAuth + Firestore profile sync) -> farmer_dashboard
     * - Expired/revoked session -> clears session and goes to login_screen
     * - Explicitly logged out previously -> login_screen
     * - Never registered/signed in on device -> welcome_screen
     */
    fun resolveStartupDestination(onResolved: (String) -> Unit) {
        val isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        val savedRole = prefs.getString(KEY_USER_ROLE, null)
        val explicitlyLoggedOut = prefs.getBoolean(KEY_EXPLICITLY_LOGGED_OUT, false)
        val hasEverSignedIn = prefs.getBoolean(KEY_HAS_EVER_SIGNED_IN, false)

        // 1. Check persisted Admin session
        if (isLoggedIn && savedRole == ROLE_ADMIN && !explicitlyLoggedOut) {
            onResolved("admin_dashboard")
            return
        }

        // 2. Check persisted Firebase Farmer session
        val currentUser = auth.currentUser
        if (currentUser != null && !explicitlyLoggedOut) {
            currentUser.reload()
                .addOnSuccessListener {
                    val refreshedUser = auth.currentUser
                    if (refreshedUser != null) {
                        hydrateFarmerProfileAndNavigate(
                            uid = refreshedUser.uid,
                            fallbackName = refreshedUser.displayName ?: getCachedUserName().ifBlank { "Farmer" },
                            fallbackEmail = refreshedUser.email ?: getCachedUserEmail(),
                            onComplete = { onResolved("farmer_dashboard") }
                        )
                    } else {
                        clearSession()
                        onResolved("login_screen")
                    }
                }
                .addOnFailureListener { exception ->
                    when (exception) {
                        is FirebaseAuthInvalidUserException,
                        is FirebaseAuthInvalidCredentialsException -> {
                            // Session expired, disabled, or revoked on Firebase backend
                            logout()
                            onResolved("login_screen")
                        }
                        is FirebaseNetworkException -> {
                            // Device is offline; keep valid cached session and proceed to dashboard
                            onResolved("farmer_dashboard")
                        }
                        else -> {
                            // Non-fatal or transient error: keep valid cached Firebase user if token present
                            val msg = exception.localizedMessage?.lowercase() ?: ""
                            if (msg.contains("expired") || msg.contains("revoked") || msg.contains("disabled") || msg.contains("no user record")) {
                                logout()
                                onResolved("login_screen")
                            } else {
                                onResolved("farmer_dashboard")
                            }
                        }
                    }
                }
            return
        }

        // 3. No active session
        if (explicitlyLoggedOut || hasEverSignedIn) {
            onResolved("login_screen")
        } else {
            onResolved("welcome_screen")
        }
    }

    private fun hydrateFarmerProfileAndNavigate(
        uid: String,
        fallbackName: String,
        fallbackEmail: String,
        onComplete: () -> Unit
    ) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: fallbackName
                val email = doc.getString("email")?.takeIf { it.isNotBlank() } ?: fallbackEmail
                saveSession(role = ROLE_FARMER, uid = uid, name = name, email = email)
                onComplete()
            }
            .addOnFailureListener {
                saveSession(role = ROLE_FARMER, uid = uid, name = fallbackName, email = fallbackEmail)
                onComplete()
            }
    }

    /**
     * Explicit logout: terminates Firebase & local session and clears cached credentials.
     */
    fun logout() {
        auth.signOut()
        try {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
            GoogleSignIn.getClient(getApplication(), gso).signOut()
        } catch (_: Exception) {
            // Ignore if Google Play Services isn't active for email/password sessions
        }
        clearSession()
    }

    /**
     * Standard Username & Password Login for Farmers & Administrators
     */
    fun loginUser(
        emailOrUsername: String,
        pass: String,
        onNavigateAdmin: () -> Unit,
        onNavigateFarmer: () -> Unit,
        onError: (String) -> Unit
    ) {
        // 1. Admin Intercept Check
        if (emailOrUsername == ADMIN_USERNAME) {
            if (hashString(pass) == ADMIN_PASS_HASH) {
                saveSession(role = ROLE_ADMIN, uid = ADMIN_USERNAME, name = "PRIME Administrator", email = ADMIN_USERNAME)
                onNavigateAdmin()
            } else {
                onError("Invalid admin credentials.")
            }
            return
        }

        // 2. Farmer Firebase Email & Password Authentication
        auth.signInWithEmailAndPassword(emailOrUsername, pass)
            .addOnSuccessListener { result ->
                val user = result.user
                if (user != null) {
                    hydrateFarmerProfileAndNavigate(
                        uid = user.uid,
                        fallbackName = user.displayName ?: "Farmer",
                        fallbackEmail = user.email ?: emailOrUsername,
                        onComplete = onNavigateFarmer
                    )
                } else {
                    onNavigateFarmer()
                }
            }
            .addOnFailureListener { exception ->
                onError(exception.localizedMessage ?: "Authentication failed")
            }
    }

    /**
     * Google Sign-In with ID Token validation and Firestore role verification.
     * Google-authenticated users are strictly assigned/associated with the Farmer role.
     * Admin rights cannot be acquired through Google OAuth.
     */
    fun signInWithGoogle(
        credential: AuthCredential,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.signInWithCredential(credential)
            .addOnSuccessListener { result ->
                val user = result.user
                if (user == null) {
                    onError("Google authentication returned empty user.")
                    return@addOnSuccessListener
                }

                val userId = user.uid
                val userDocRef = db.collection("users").document(userId)

                // Verify and register/load user record in Firestore
                userDocRef.get()
                    .addOnSuccessListener { doc ->
                        if (doc.exists()) {
                            val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: (user.displayName ?: "Farmer")
                            val email = doc.getString("email")?.takeIf { it.isNotBlank() } ?: (user.email ?: "")
                            saveSession(role = ROLE_FARMER, uid = userId, name = name, email = email)
                            onSuccess()
                        } else {
                            // First-time registration with Farmer role
                            val farmerName = user.displayName ?: "Farmer"
                            val farmerEmail = user.email ?: ""
                            val farmerData = hashMapOf(
                                "name" to farmerName,
                                "email" to farmerEmail,
                                "role" to "farmer",
                                "authProvider" to "google",
                                "createdAt" to com.google.firebase.Timestamp.now()
                            )
                            saveSession(role = ROLE_FARMER, uid = userId, name = farmerName, email = farmerEmail)
                            userDocRef.set(farmerData)
                                .addOnSuccessListener { onSuccess() }
                                .addOnFailureListener { onSuccess() }
                        }
                    }
                    .addOnFailureListener {
                        val farmerName = user.displayName ?: "Farmer"
                        val farmerEmail = user.email ?: ""
                        val farmerData = hashMapOf(
                            "name" to farmerName,
                            "email" to farmerEmail,
                            "role" to "farmer",
                            "authProvider" to "google"
                        )
                        saveSession(role = ROLE_FARMER, uid = userId, name = farmerName, email = farmerEmail)
                        userDocRef.set(farmerData).addOnCompleteListener {
                            onSuccess()
                        }
                    }
            }
            .addOnFailureListener { exception ->
                onError(exception.localizedMessage ?: "Google sign-in failed")
            }
    }

    /**
     * Preserved Farmer Registration (Email & Password)
     */
    fun signUpFarmer(
        fullName: String,
        email: String,
        pass: String,
        onNavigateFarmer: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (fullName.isBlank() || email.isBlank() || pass.isBlank()) {
            onError("Please fill out all fields.")
            return
        }

        auth.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener { result ->
                val userId = result.user?.uid ?: return@addOnSuccessListener
                val userData = hashMapOf(
                    "name" to fullName,
                    "email" to email,
                    "role" to "farmer",
                    "createdAt" to com.google.firebase.Timestamp.now()
                )
                saveSession(role = ROLE_FARMER, uid = userId, name = fullName, email = email)
                db.collection("users").document(userId)
                    .set(userData)
                    .addOnSuccessListener {
                        onNavigateFarmer()
                    }
                    .addOnFailureListener { e ->
                        onError("Failed to setup profile: ${e.localizedMessage}")
                    }
            }
            .addOnFailureListener { exception ->
                onError(exception.localizedMessage ?: "Registration failed")
            }
    }

    fun hashString(input: String): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }
}
