package ir.sajadrj.ZamanNegar.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sajadrj.ZamanNegar.data.repository.LandmarkRepository
import ir.sajadrj.ZamanNegar.domain.model.Landmark
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MapUiState(
    val landmarks: List<Landmark> = emptyList(),
    val selectedLandmark: Landmark? = null,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val selectedCategory: String? = null
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val repository: LandmarkRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    val savedLandmarks: StateFlow<List<Landmark>> = repository.getSavedLandmarksFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // نقطه شروع پیش‌فرض: میدان شهرداری رشت
        exploreCoordinates(37.2808, 49.5832)
        // همگام‌سازی ابری در شروع
        viewModelScope.launch {
            repository.syncFromCloud()
        }
    }

    private fun showStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
        viewModelScope.launch {
            delay(3000)
            _uiState.update { state ->
                if (state.statusMessage == message) {
                    state.copy(statusMessage = null)
                } else {
                    state
                }
            }
        }
    }

    fun exploreCoordinates(lat: Double, lng: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null) }
            repository.fetchLandmarksAround(lat, lng)
                .onSuccess { list ->
                    // تشخیص خودکار دسته‌بندی بر اساس عنوان مکان
                    val categorizedList = list.map { landmark ->
                        val cat = when {
                            landmark.title.contains("مسجد") || landmark.title.contains("امامزاده") -> "مسجد و مذهبی"
                            landmark.title.contains("پل") -> "پل تاریخی"
                            landmark.title.contains("عمارت") || landmark.title.contains("خانه") || landmark.title.contains("کاخ") -> "عمارت و خانه"
                            landmark.title.contains("بازار") || landmark.title.contains("کاروانسرا") -> "بازار و کاروانسرا"
                            landmark.title.contains("تپه") || landmark.title.contains("قلعه") || landmark.title.contains("ارگ") -> "قلعه و تپه"
                            else -> "عمومی"
                        }
                        landmark.copy(category = cat)
                    }
                    _uiState.update {
                        it.copy(
                            landmarks = categorizedList,
                            isLoading = false
                        )
                    }
                    if (categorizedList.isEmpty()) {
                        showStatusMessage("مورد تاریخی در این محدوده یافت نشد")
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false) }
                    showStatusMessage("خطا در دریافت اطلاعات: ${error.localizedMessage}")
                }
        }
    }

    fun selectLandmark(landmark: Landmark?) {
        _uiState.update { it.copy(selectedLandmark = landmark) }
    }

    fun setCategoryFilter(category: String?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun bookmarkSelectedLandmark(isVisited: Boolean = false, userNotes: String? = null) {
        val current = _uiState.value.selectedLandmark ?: return
        viewModelScope.launch {
            repository.saveLandmark(current, isVisited, userNotes)
                .onSuccess {
                    val updated = current.copy(isSaved = true, isVisited = isVisited || current.isVisited, userNotes = userNotes ?: current.userNotes)
                    _uiState.update { state ->
                        state.copy(
                            selectedLandmark = updated,
                            landmarks = state.landmarks.map {
                                if (it.wikiPageId == updated.wikiPageId) updated else it
                            }
                        )
                    }
                    showStatusMessage(if (isVisited) "مهر بازدید در پاسپورت ثبت شد!" else "مکان ذخیره شد!")
                }
                .onFailure {
                    showStatusMessage("خطا در ذخیره")
                }
        }
    }

    fun removeSavedLandmark(landmark: Landmark) {
        viewModelScope.launch {
            repository.deleteLandmark(landmark)
                .onSuccess {
                    val updated = landmark.copy(isSaved = false, isVisited = false, userNotes = null)
                    _uiState.update { state ->
                        state.copy(
                            selectedLandmark = if (state.selectedLandmark?.wikiPageId == updated.wikiPageId) updated else state.selectedLandmark,
                            landmarks = state.landmarks.map {
                                if (it.wikiPageId == updated.wikiPageId) updated else it
                            }
                        )
                    }
                    showStatusMessage("مکان از پاسپورت حذف شد")
                }
        }
    }

    fun getExplorerRank(visited: Int, discovered: Int): String {
        return repository.calculateRank(visited, discovered)
    }
}
