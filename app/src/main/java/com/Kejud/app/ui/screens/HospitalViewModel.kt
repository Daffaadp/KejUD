package com.kejud.app.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kejud.app.data.repository.HospitalRepository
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

@Immutable
data class HospitalUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val ranking: List<HospitalRankedItem> = emptyList(),
    val hasLocation: Boolean = false,
    /** true bila refresh API gagal dan yang tampil adalah cache lokal. */
    val isOfflineMode: Boolean = false,
    val errorMessage: String? = null
)

class HospitalViewModel(
    private val repository: HospitalRepository,
    private val ranker: DecisionAlgorithm<TopsisInput, List<HospitalRankedItem>> = TopsisHospitalRanker()
) : ViewModel() {

    private data class Location(val lat: Double, val lon: Double)

    private val location = MutableStateFlow<Location?>(null)
    private val status = MutableStateFlow(HospitalUiState())
    private val _uiState = MutableStateFlow(HospitalUiState())
    val uiState: StateFlow<HospitalUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.observeHospitals(), location, status) { hospitals, loc, st ->
                val ranking = loc?.let { ranker.evaluate(TopsisInput(hospitals, it.lat, it.lon)) }.orEmpty()
                st.copy(isLoading = false, ranking = ranking, hasLocation = loc != null)
            }
                .flowOn(Dispatchers.Default)
                .catch { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
                .collect { _uiState.value = it }
        }
        refresh()
    }

    /** Dipanggil UI setelah FusedLocationProviderClient memberi koordinat. */
    fun onLocationUpdated(latitude: Double, longitude: Double) {
        location.value = Location(latitude, longitude)
    }

    fun refresh() {
        viewModelScope.launch {
            status.update { it.copy(isRefreshing = true) }
            repository.refresh()
                .onSuccess { status.update { it.copy(isRefreshing = false, isOfflineMode = false, errorMessage = null) } }
                .onFailure {
                    status.update {
                        it.copy(isRefreshing = false, isOfflineMode = true, errorMessage = "Offline: menampilkan data tersimpan.")
                    }
                }
        }
    }
}
