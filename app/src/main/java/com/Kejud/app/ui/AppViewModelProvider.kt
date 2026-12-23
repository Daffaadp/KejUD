package com.kejud.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kejud.app.KejudApplication
import com.kejud.app.ui.auth.LoginViewModel
import com.kejud.app.data.repository.FakeShareRepository
import com.kejud.app.ui.auth.OtpViewModel
import com.kejud.app.ui.caregiver.ConnectPatientViewModel
import com.kejud.app.ui.firstaid.FirstAidViewModel
import com.kejud.app.ui.history.HistoryViewModel
import com.kejud.app.ui.medication.MedicationViewModel
import com.kejud.app.ui.seizure.SeizureDetailViewModel
import com.kejud.app.ui.settings.ReminderSettingsViewModel
import com.kejud.app.ui.share.ShareViewModel
import com.kejud.app.ui.summary.ClinicalSummaryViewModel
import com.kejud.app.ui.profile.ProfileSetupViewModel
import com.kejud.app.ui.seizure.SeizureLogViewModel
import com.kejud.app.ui.timer.SeizureTimerViewModel
import com.kejud.app.ui.screens.DashboardViewModel
import com.kejud.app.ui.screens.HospitalViewModel
import com.kejud.app.ui.more.MoreViewModel
import com.kejud.app.ui.trigger.TriggerJournalViewModel

private fun CreationExtras.app(): KejudApplication =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KejudApplication

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { LoginViewModel(app().container.authRepository) }
        initializer {
            val handle: SavedStateHandle = createSavedStateHandle()
            OtpViewModel(handle, app().container.authRepository, app().container.userPreferences)
        }
        initializer {
            DashboardViewModel(
                app().container.seizureRepository,
                app().container.medicationRepository,
                app().container.userPreferences,
                app().container.medicationScheduleRepository
            )
        }
        initializer { HospitalViewModel(createSavedStateHandle(), app().container.hospitalRepository) }
        initializer { HistoryViewModel(app().container.seizureRepository) }
        initializer { SeizureDetailViewModel(createSavedStateHandle(), app().container.seizureRepository) }
        initializer {
            MedicationViewModel(
                app().container.medicationRepository, app().container.medicationScheduleRepository,
                app().container.userPreferences, app().container.reminderScheduler
            )
        }
        initializer {
            ReminderSettingsViewModel(
                app().container.medicationScheduleRepository, app().container.userPreferences,
                app().container.reminderScheduler
            )
        }
        initializer { FirstAidViewModel(app().container.firstAidRepository) }
        initializer {
            ClinicalSummaryViewModel(
                app().container.seizureRepository, app().container.medicationRepository,
                app().container.medicationScheduleRepository, app().container.userPreferences
            )
        }
        initializer { ShareViewModel(FakeShareRepository()) }
        initializer { ConnectPatientViewModel(app().container.userPreferences) }
        initializer { ProfileSetupViewModel(app().container.userPreferences) }
        initializer { SeizureTimerViewModel(createSavedStateHandle()) }
        initializer { SeizureLogViewModel(createSavedStateHandle(), app().container.seizureRepository) }
        initializer { TriggerJournalViewModel(app().container.userPreferences) }
        initializer { MoreViewModel(app().container.userPreferences) }
    }
}
