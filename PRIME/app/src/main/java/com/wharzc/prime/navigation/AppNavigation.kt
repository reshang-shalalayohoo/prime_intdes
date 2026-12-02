package com.wharzc.prime.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.wharzc.prime.admin.AdminDashboard
import com.wharzc.prime.auth.LoginScreen
import com.wharzc.prime.auth.SignUpScreen
import com.wharzc.prime.auth.SplashScreen
import com.wharzc.prime.auth.WelcomeScreen
import com.wharzc.prime.farmer.FarmerDashboard
import com.wharzc.prime.farmer.UserGuideScreen
import com.wharzc.prime.viewmodel.AdminViewModel
import com.wharzc.prime.viewmodel.AuthViewModel
import com.wharzc.prime.viewmodel.SensorViewModel

@Composable
fun AppNavigation(
    authViewModel: AuthViewModel,
    sensorViewModel: SensorViewModel,
    adminViewModel: AdminViewModel
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "splash_screen",
        enterTransition = {
            fadeIn(animationSpec = tween(400)) + slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(400)
            )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(350)) + slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(350)
            )
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(400)) + slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(400)
            )
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(350)) + slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(350)
            )
        }
    ) {

        composable(
            route = "splash_screen",
            exitTransition = {
                fadeOut(animationSpec = tween(380))
            }
        ) {
            SplashScreen(
                authViewModel = authViewModel,
                onNavigateNext = { destination ->
                    navController.navigate(destination) {
                        popUpTo("splash_screen") { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "welcome_screen",
            exitTransition = {
                fadeOut(animationSpec = tween(450, easing = androidx.compose.animation.core.FastOutSlowInEasing)) +
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(450, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                )
            }
        ) {
            WelcomeScreen(
                onGetStarted = {
                    navController.navigate("login_screen")
                }
            )
        }

        composable(
            route = "login_screen",
            enterTransition = {
                fadeIn(animationSpec = tween(450, easing = androidx.compose.animation.core.FastOutSlowInEasing)) +
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(450, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                )
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(400, easing = androidx.compose.animation.core.FastOutSlowInEasing)) +
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(400, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                )
            }
        ) {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateAdmin = {
                    navController.navigate("admin_dashboard") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateFarmer = {
                    navController.navigate("farmer_dashboard") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onSignUpClick = {
                    navController.navigate("signup_screen")
                }
            )
        }

        composable("signup_screen") {
            SignUpScreen(
                viewModel = authViewModel,
                onNavigateFarmer = {
                    navController.navigate("farmer_dashboard") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateBackToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable("farmer_dashboard") {
            FarmerDashboard(
                viewModel = sensorViewModel,
                onOpenUserGuide = {
                    navController.navigate("user_guide")
                },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate("login_screen") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable("user_guide") {
            UserGuideScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("admin_dashboard") {
            AdminDashboard(
                viewModel = adminViewModel,
                onLogout = {
                    authViewModel.logout()
                    navController.navigate("login_screen") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
