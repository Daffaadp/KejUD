package com.kejud.app.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kejud.app.KejudApplication
import com.kejud.app.ui.auth.OtpViewModel
import com.kejud.app.ui.caregiver.ConnectPatientRoute
import com.kejud.app.ui.components.PlaceholderScreen
import com.kejud.app.ui.firstaid.FirstAidScreen
import com.kejud.app.ui.history.HistoryScreen
import com.kejud.app.ui.medication.MedicationScreen
import com.kejud.app.ui.profile.ProfileSetupRoute
import com.kejud.app.ui.screens.DashboardScreen
import com.kejud.app.ui.screens.HospitalRecommendationScreen
import com.kejud.app.ui.screens.HospitalViewModel
import com.kejud.app.ui.screens.LoginPasienRoute
import com.kejud.app.ui.screens.MainScreen
import com.kejud.app.ui.screens.OtpVerifyRoute
import com.kejud.app.ui.screens.RiskAnalysisDetailScreen
import com.kejud.app.ui.seizure.SeizureDetailRoute
import com.kejud.app.ui.seizure.SeizureDetailViewModel
import com.kejud.app.ui.seizure.SeizureLogFormRoute
import com.kejud.app.ui.seizure.SeizureLogViewModel
import com.kejud.app.ui.settings.ReminderSettingsScreen
import com.kejud.app.ui.share.ShareWithDoctorScreen
import com.kejud.app.ui.summary.ClinicalSummaryScreen
import com.kejud.app.ui.theme.KejudPink
import com.kejud.app.ui.theme.KejudSurface
import com.kejud.app.ui.timer.SeizureTimerRoute

object Routes {
    const val MAIN = "main"
    const val LOGIN_PASIEN = "login_pasien"
    const val OTP_VERIFY = "otp_verify"
    const val LOGIN_DOKTER = "login_dokter"
    const val CAREGIVER = "connect_patient"
    const val TIMER = "seizure_timer"
    const val DASHBOARD = "dashboard"
    const val PROFILE_SETUP = "profile_setup"
    const val RISK_DETAIL = "risk_analysis_detail"
    const val FIRST_AID = "first_aid_guide"
    const val SUMMARY = "clinical_summary"
    const val SHARE = "share_doctor"
    const val HISTORY = "history"
    const val MEDICATION = "medication"
    const val SETTINGS = "settings_medication"

    const val HOSPITALS = "hospital_recommendation"
    const val HOSPITALS_PATTERN = "$HOSPITALS?${HospitalViewModel.ARG_IGD}={${HospitalViewModel.ARG_IGD}}"
    fun hospitals(emergencyOnly: Boolean = false) = "$HOSPITALS?${HospitalViewModel.ARG_IGD}=$emergencyOnly"

    const val DETAIL = "seizure_detail"
    const val DETAIL_PATTERN = "$DETAIL/{${SeizureDetailViewModel.ARG_ID}}"
    fun detail(id: Long) = "$DETAIL/$id"

    const val LOG_FORM = "seizure_log_form"
    const val LOG_FORM_PATTERN =
        "$LOG_FORM?${SeizureLogViewModel.ARG_DURATION}={${SeizureLogViewModel.ARG_DURATION}}" +
                "&${SeizureLogViewModel.ARG_START}={${SeizureLogViewModel.ARG_START}}" +
                "&${SeizureLogViewModel.ARG_EDIT}={${SeizureLogViewModel.ARG_EDIT}}"
    fun logForm(durationSeconds: Int = 0, startMillis: Long = 0L, editId: Long = -1L) =
        "$LOG_FORM?${SeizureLogViewModel.ARG_DURATION}=$durationSeconds" +
                "&${SeizureLogViewModel.ARG_START}=$startMillis&${SeizureLogViewModel.ARG_EDIT}=$editId"

    const val OTP_VERIFY_PATTERN = "$OTP_VERIFY/{${OtpViewModel.PHONE_ARG}}"
    fun otpVerify(phoneDigits: String) = "$OTP_VERIFY/$phoneDigits"

    /** Rute yang menampilkan bilah navigasi bawah (4 tab sesuai desain). */
    val TABS = listOf(DASHBOARD, HISTORY, MEDICATION, SETTINGS)
}

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

private val tabItems = listOf(
    TabItem(Routes.DASHBOARD, "Beranda", Icons.Filled.Home),
    TabItem(Routes.HISTORY, "Riwayat", Icons.Filled.Menu),
    TabItem(Routes.MEDICATION, "Obat", Icons.Filled.Medication),
    TabItem(Routes.SETTINGS, "Pengaturan", Icons.Filled.Settings)
)

@Composable
fun AppNavHost(
    startDestination: String = Routes.MAIN,
    navController: NavHostController = rememberNavController()
) {
    val attachmentStore = (LocalContext.current.applicationContext as KejudApplication).container.attachmentStore
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = com.kejud.app.ui.theme.KejudBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentRoute in Routes.TABS) {
                NavigationBar(containerColor = KejudSurface) {
                    tabItems.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                if (currentRoute != tab.route) navController.navigate(tab.route) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = KejudPink,
                                selectedTextColor = KejudPink,
                                indicatorColor = KejudSurface
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize().padding(padding)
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
                OtpVerifyRoute(onVerified = {
                    navController.navigate(Routes.PROFILE_SETUP) {
                        popUpTo(Routes.MAIN) { inclusive = true }
                        launchSingleTop = true
                    }
                })
            }
            composable(Routes.PROFILE_SETUP) { ProfileSetupRoute(onDone = { navController.enterDashboard() }) }
            composable(Routes.CAREGIVER) {
                ConnectPatientRoute(onDone = { navController.enterDashboard() }, onBack = { navController.popBackStack() })
            }

            // ---- 4 tab ----
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    onStartTimer = { navController.navigate(Routes.TIMER) },
                    onOpenRisk = { navController.navigate(Routes.RISK_DETAIL) },
                    onOpenHospitals = { navController.navigate(Routes.hospitals()) },
                    onOpenFirstAid = { navController.navigate(Routes.FIRST_AID) },
                    onOpenSummary = { navController.navigate(Routes.SUMMARY) }
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(
                    onOpenDetail = { navController.navigate(Routes.detail(it)) },
                    onAddManual = { navController.navigate(Routes.logForm()) }
                )
            }
            composable(Routes.MEDICATION) { MedicationScreen(onOpenSettings = { navController.navigate(Routes.SETTINGS) }) }
            composable(Routes.SETTINGS) { ReminderSettingsScreen(onLogout = { navController.exitToStart() }) }

            // ---- layar lain ----
            composable(Routes.TIMER) {
                SeizureTimerRoute(
                    onStopped = { seconds, start ->
                        navController.navigate(Routes.logForm(seconds, start)) { popUpTo(Routes.TIMER) { inclusive = true } }
                    },
                    onBack = { navController.popBackStack() },
                    onOpenGuide = { navController.navigate(Routes.FIRST_AID) }
                )
            }
            composable(
                route = Routes.LOG_FORM_PATTERN,
                arguments = listOf(
                    navArgument(SeizureLogViewModel.ARG_DURATION) { type = NavType.IntType; defaultValue = 0 },
                    navArgument(SeizureLogViewModel.ARG_START) { type = NavType.LongType; defaultValue = 0L },
                    navArgument(SeizureLogViewModel.ARG_EDIT) { type = NavType.LongType; defaultValue = -1L }
                )
            ) {
                SeizureLogFormRoute(
                    onSaved = { navController.enterDashboard() },
                    onClose = { navController.enterDashboard() },
                    attachmentStore = attachmentStore
                )
            }
            composable(
                route = Routes.DETAIL_PATTERN,
                arguments = listOf(navArgument(SeizureDetailViewModel.ARG_ID) { type = NavType.LongType })
            ) {
                SeizureDetailRoute(
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.logForm(editId = it)) },
                    attachmentStore = attachmentStore
                )
            }
            composable(Routes.RISK_DETAIL) {
                RiskAnalysisDetailScreen(
                    onFindHospital = { navController.navigate(Routes.hospitals()) },
                    onBack = { navController.popBackStack() },
                    onOpenSummary = { navController.navigate(Routes.SUMMARY) }
                )
            }
            composable(
                route = Routes.HOSPITALS_PATTERN,
                arguments = listOf(navArgument(HospitalViewModel.ARG_IGD) { type = NavType.BoolType; defaultValue = false })
            ) { HospitalRecommendationScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.FIRST_AID) {
                FirstAidScreen(
                    onBack = { navController.popBackStack() },
                    onFindEmergency = { navController.navigate(Routes.hospitals(emergencyOnly = true)) }
                )
            }
            composable(Routes.SUMMARY) {
                ClinicalSummaryScreen(onBack = { navController.popBackStack() }, onShare = { navController.navigate(Routes.SHARE) })
            }
            composable(Routes.SHARE) { ShareWithDoctorScreen(onBack = { navController.popBackStack() }) }

            // Sisi dokter butuh server; belum dibuat.
            composable(Routes.LOGIN_DOKTER) {
                PlaceholderScreen("Masuk Dokter", "Sisi dokter (login, verifikasi STR/SIP, dasbor pasien) belum dibuat karena butuh server.")
            }
        }
    }
}

/** Keluar akun: kembali ke halaman awal dan buang seluruh back stack. */
private fun NavHostController.exitToStart() {
    navigate(Routes.MAIN) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/** Masuk Beranda dan buang seluruh alur sebelumnya dari back stack. */
private fun NavHostController.enterDashboard() {
    navigate(Routes.DASHBOARD) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
