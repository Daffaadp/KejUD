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
import com.kejud.app.ui.profile.ProfileSetupRoute
import com.kejud.app.ui.screens.DashboardScreen
import com.kejud.app.ui.screens.HospitalRecommendationScreen
import com.kejud.app.ui.screens.RiskAnalysisDetailScreen
import com.kejud.app.ui.seizure.SeizureLogFormRoute
import com.kejud.app.ui.timer.SeizureTimerRoute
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
    const val PROFILE_SETUP = "profile_setup"
    const val RISK_DETAIL = "risk_analysis_detail"
    const val HOSPITALS = "hospital_recommendation"
    const val FIRST_AID = "first_aid_guide"
    const val SUMMARY = "clinical_summary"
    const val LOG_FORM = "seizure_log_form"
    const val LOG_FORM_PATTERN = "$LOG_FORM?durationSeconds={durationSeconds}&startMillis={startMillis}"
    fun logForm(durationSeconds: Int, startMillis: Long) =
        "$LOG_FORM?durationSeconds=$durationSeconds&startMillis=$startMillis"

    const val OTP_VERIFY_PATTERN = "$OTP_VERIFY/{${OtpViewModel.PHONE_ARG}}"
    fun otpVerify(phoneDigits: String) = "$OTP_VERIFY/$phoneDigits"
}

@Composable
fun AppNavHost(
    startDestination: String = Routes.MAIN,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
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
                onUseWithoutAccount = { navController.enterDashboard() },  // TODO: userMode = ANONIM
                onCaregiver = { navController.navigate(Routes.CAREGIVER) },
                onDoctorLogin = { navController.navigate(Routes.LOGIN_DOKTER) }
            )
        }

        composable(
            route = Routes.OTP_VERIFY_PATTERN,
            arguments = listOf(navArgument(OtpViewModel.PHONE_ARG) { type = NavType.StringType })
        ) {
            OtpVerifyRoute(onVerified = {
                navController.navigate(Routes.PROFILE_SETUP) {
                    popUpTo(Routes.MAIN) { inclusive = true }
                    launchSingleTop = true
                }
            })
        }

        composable(Routes.PROFILE_SETUP) {
            ProfileSetupRoute(onDone = { navController.enterDashboard() })
        }

        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onStartTimer = { navController.navigate(Routes.TIMER) },
                onOpenRisk = { navController.navigate(Routes.RISK_DETAIL) },
                onOpenHospitals = { navController.navigate(Routes.HOSPITALS) },
                onOpenFirstAid = { navController.navigate(Routes.FIRST_AID) },
                onOpenSummary = { navController.navigate(Routes.SUMMARY) }
            )
        }

        composable(Routes.TIMER) {
            SeizureTimerRoute(
                onStopped = { seconds, start ->
                    navController.navigate(Routes.logForm(seconds, start)) {
                        popUpTo(Routes.TIMER) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.LOG_FORM_PATTERN,
            arguments = listOf(
                navArgument("durationSeconds") { type = NavType.IntType; defaultValue = 0 },
                navArgument("startMillis") { type = NavType.LongType; defaultValue = 0L }
            )
        ) {
            SeizureLogFormRoute(
                onSaved = { navController.enterDashboard() },
                onClose = { navController.enterDashboard() }
            )
        }

        composable(Routes.RISK_DETAIL) {
            RiskAnalysisDetailScreen(
                onFindHospital = { navController.navigate(Routes.HOSPITALS) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.HOSPITALS) { HospitalRecommendationScreen() }
        composable(Routes.FIRST_AID) {
            PlaceholderScreen("Pertolongan pertama", "Isi panduan harus disalin dari desain Figma (belum dibuat).")
        }
        composable(Routes.SUMMARY) {
            PlaceholderScreen("Ringkasan 30 hari", "Layar ringkasan untuk dokter belum dibuat.")
        }

        // Placeholder: layar berikut dikerjakan pada tahap berikutnya.
        composable(Routes.LOGIN_DOKTER) {
            PlaceholderScreen("Masuk Dokter", "Layar login dokter belum dibuat.")
        }
        composable(Routes.CAREGIVER) {
            PlaceholderScreen("Hubungkan Pendamping", "Layar kode pasien belum dibuat.")
        }
    }
}

/** Masuk dashboard dan buang seluruh alur login dari back stack. */
private fun NavHostController.enterDashboard() {
    navigate(Routes.DASHBOARD) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
