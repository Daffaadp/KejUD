package com.kejud.app.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kejud.app.ui.auth.OtpViewModel
import com.kejud.app.ui.components.PlaceholderScreen
import com.kejud.app.ui.screens.DashboardScreen
import com.kejud.app.ui.screens.LoginPasienRoute
import com.kejud.app.ui.screens.MainScreen
import com.kejud.app.ui.screens.OtpVerifyRoute

object Routes {
    const val MAIN = "main"
    const val LOGIN_PASIEN = "login_pasien"
    const val OTP_VERIFY = "otp_verify"
    const val LOGIN_DOKTER = "login_dokter"
    const val CAREGIVER = "caregiver"
    const val TIMER = "seizure_timer"
    const val DASHBOARD = "dashboard"

    const val OTP_VERIFY_PATTERN = "$OTP_VERIFY/{${OtpViewModel.PHONE_ARG}}"
    fun otpVerify(phoneDigits: String) = "$OTP_VERIFY/$phoneDigits"
}

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(
        navController = navController,
        startDestination = Routes.MAIN,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(Routes.MAIN) {
            MainScreen(
                onPatientClick = { navController.navigate(Routes.LOGIN_PASIEN) },
                onDoctorClick = { navController.navigate(Routes.LOGIN_DOKTER) }
            )
        }

        composable(Routes.LOGIN_PASIEN) {
            LoginPasienRoute(
                onOtpSent = { phone -> navController.navigate(Routes.otpVerify(phone)) },
                onOpenTimer = { navController.navigate(Routes.TIMER) },
                onUseWithoutAccount = { navController.enterDashboard() },
                onCaregiver = { navController.navigate(Routes.CAREGIVER) },
                onDoctorLogin = { navController.navigate(Routes.LOGIN_DOKTER) }
            )
        }

        composable(
            route = Routes.OTP_VERIFY_PATTERN,
            arguments = listOf(navArgument(OtpViewModel.PHONE_ARG) { type = NavType.StringType })
        ) {
            OtpVerifyRoute(onVerified = { navController.enterDashboard() })
        }

        composable(Routes.DASHBOARD) { DashboardScreen() }

        // Placeholder: layar berikut dikerjakan pada tahap berikutnya.
        composable(Routes.LOGIN_DOKTER) {
            PlaceholderScreen("Masuk Dokter", "Layar login dokter belum dibuat.")
        }
        composable(Routes.CAREGIVER) {
            PlaceholderScreen("Hubungkan Pendamping", "Layar kode pasien belum dibuat.")
        }
        composable(Routes.TIMER) {
            PlaceholderScreen("Pewaktu Kejang", "Layar pewaktu belum dibuat.")
        }
    }
}

/** Masuk dashboard dan buang seluruh alur login dari back stack. */
private fun NavHostController.enterDashboard() {
    navigate(Routes.DASHBOARD) {
        popUpTo(Routes.MAIN) { inclusive = true }
        launchSingleTop = true
    }
}
