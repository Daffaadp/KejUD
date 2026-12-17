package com.kejud.app.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kejud.app.data.repository.HospitalRepository
import com.kejud.app.domain.model.Hospital
import com.kejud.app.domain.model.HospitalRankedItem
import com.kejud.app.domain.spkk.DecisionAlgorithm
import com.kejud.app.domain.spkk.TopsisHospitalRanker
import com.kejud.app.domain.spkk.TopsisInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HospitalFilters(
    val neurology: Boolean = true,
    val bpjs: Boolean = false,
    val emergency24h: Boolean = false
) {
    /** Filter keras: dijalankan SEBELUM TOPSIS. */
    fun apply(list: List<Hospital>): List<Hospital> = list.filter {
        (!neurology || it.hasNeurologyClinic) && (!bpjs || it.acceptsBpjs) && (!emergency24h || it.is24Hours)
    }
}

@Immutable
data class HospitalUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val ranking: List<HospitalRankedItem> = emptyList(),
    val filters: HospitalFilters = HospitalFilters(),
    val hasLocation: Boolean = false,
    /** true bila refresh API gagal dan yang tampil adalah cache lokal. */
    val isOfflineMode: Boolean = false,
    val errorMessage: String? = null
)

class HospitalViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: HospitalRepository,
    private val ranker: DecisionAlgorithm<TopsisInput, List<HospitalRankedItem>> = TopsisHospitalRanker()
) : ViewModel() {

    private data class Location(val lat: Double, val lon: Double)

    private val location = MutableStateFlow<Location?>(null)
    // Dibuka dari tombol "Cari IGD terdekat": filter IGD 24 jam aktif.
    private val filters = MutableStateFlow(
        if (savedStateHandle.get<Boolean>(ARG_IGD) == true) HospitalFilters(neurology = false, emergency24h = true)
        else HospitalFilters()
    )
    private val status = MutableStateFlow(HospitalUiState())
    private val _uiState = MutableStateFlow(HospitalUiState())
    val uiState: StateFlow<HospitalUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.observeHospitals(), location, filters, status) { hospitals, loc, f, st ->
                val ranking = ranker.evaluate(TopsisInput(f.apply(hospitals), loc?.lat, loc?.lon))
                st.copy(isLoading = false, ranking = ranking, filters = f, hasLocation = loc != null)
            }
                .flowOn(Dispatchers.Default)
                .catch { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
                .collect { _uiState.value = it }
        }
        refresh()
    }

    /** Dipanggil UI setelah lokasi terakhir diketahui. */
    fun onLocationUpdated(latitude: Double, longitude: Double) {
        location.value = Location(latitude, longitude)
    }

    fun toggleNeurology() = filters.update { it.copy(neurology = !it.neurology) }
    fun toggleBpjs() = filters.update { it.copy(bpjs = !it.bpjs) }
    fun toggleEmergency() = filters.update { it.copy(emergency24h = !it.emergency24h) }

    fun refresh() {
        viewModelScope.launch {
            status.update { it.copy(isRefreshing = true) }
            repository.refresh()
                .onSuccess { status.update { it.copy(isRefreshing = false, isOfflineMode = false, errorMessage = null) } }
                .onFailure {
                    status.update {
                        it.copy(isRefreshing = false, isOfflineMode = true, errorMessage = "Luring: menampilkan data tersimpan.")
                    }
                }
        }
    }

    companion object { const val ARG_IGD = "igd" }
}
