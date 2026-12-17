package com.kejud.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kejud.app.KejudApplication
import com.kejud.app.ui.auth.LoginViewModel
import com.kejud.app.ui.auth.OtpViewModel
import com.kejud.app.ui.profile.ProfileSetupViewModel
import com.kejud.app.ui.seizure.SeizureLogViewModel
import com.kejud.app.ui.timer.SeizureTimerViewModel
import com.kejud.app.ui.screens.DashboardViewModel
import com.kejud.app.ui.screens.HospitalViewModel

private fun CreationExtras.app(): KejudApplication =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KejudApplication

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { LoginViewModel(app().container.authRepository) }
        initializer {
            val handle: SavedStateHandle = createSavedStateHandle()
            OtpViewModel(handle, app().container.authRepository)
        }
        initializer {
            DashboardViewModel(
                app().container.seizureRepository,
                app().container.medicationRepository,
                app().container.userPreferences
            )
        }
        initializer { HospitalViewModel(app().container.hospitalRepository) }
        initializer { ProfileSetupViewModel(app().container.userPreferences) }
        initializer { SeizureTimerViewModel(createSavedStateHandle()) }
        initializer { SeizureLogViewModel(createSavedStateHandle(), app().container.seizureRepository) }
    }
}
