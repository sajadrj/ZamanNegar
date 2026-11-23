package ir.sajadrj.ZamanNegar.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sajadrj.ZamanNegar.data.repository.LandmarkRepository
import ir.sajadrj.ZamanNegar.domain.model.Landmark
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MapUiState(
    val landmarks: List<Landmark> = emptyList(),
    val selectedLandmark: Landmark? = null,
    val isLoading: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val repository: LandmarkRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    init {
        // نقطه شروع پیش‌فرض: میدان شهرداری رشت
        exploreCoordinates(37.2808, 49.5832)
    }

    fun exploreCoordinates(lat: Double, lng: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null) }
            repository.fetchLandmarksAround(lat, lng)
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            landmarks = list,
                            isLoading = false,
                            statusMessage = if (list.isEmpty()) "مورد تاریخی در این محدوده یافت نشد" else null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "خطا در دریافت اطلاعات: ${error.localizedMessage}"
                        )
                    }
                }
        }
    }

    fun selectLandmark(landmark: Landmark?) {
        _uiState.update { it.copy(selectedLandmark = landmark) }
    }

    fun bookmarkSelectedLandmark(isVisited: Boolean = false) {
        val current = _uiState.value.selectedLandmark ?: return
        viewModelScope.launch {
            repository.saveLandmarkToCloud(current, isVisited)
                .onSuccess {
                    val updated = current.copy(isSaved = true, isVisited = isVisited)
                    _uiState.update { state ->
                        state.copy(
                            selectedLandmark = updated,
                            landmarks = state.landmarks.map {
                                if (it.wikiPageId == updated.wikiPageId) updated else it
                            },
                            statusMessage = if (isVisited) "مهر بازدید در پاسپورت ثبت شد!" else "در Supabase ذخیره شد!"
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(statusMessage = "خطا در ذخیره ابری") }
                }
        }
    }
}