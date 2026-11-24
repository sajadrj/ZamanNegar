package ir.sajadrj.ZamanNegar.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.sajadrj.ZamanNegar.data.repository.LandmarkRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val userEmail: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: LandmarkRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        refreshUserStatus()
    }

    fun refreshUserStatus() {
        _uiState.update {
            it.copy(userEmail = repository.getCurrentUserEmail())
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _uiState.update { it.copy(errorMessage = "ایمیل معتبر و رمز عبور حداقل ۶ رقمی وارد کنید") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            repository.signInWithEmail(email.trim(), password)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            userEmail = repository.getCurrentUserEmail(),
                            successMessage = "ورود موفقیت‌آمیز بود! اطلاعات ابری همگام‌سازی شد."
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = "خطا در ورود: ${e.localizedMessage}")
                    }
                }
        }
    }

    fun register(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _uiState.update { it.copy(errorMessage = "ایمیل معتبر و رمز عبور حداقل ۶ رقمی وارد کنید") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            repository.signUpWithEmail(email.trim(), password)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            userEmail = repository.getCurrentUserEmail(),
                            successMessage = "ثبت‌نام انجام شد و به حساب ابری متصل شدید!"
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = "خطا در ثبت‌نام: ${e.localizedMessage}")
                    }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.signOut()
            _uiState.update {
                it.copy(userEmail = null, successMessage = "از حساب کاربری خارج شدید.", errorMessage = null)
            }
        }
    }
}