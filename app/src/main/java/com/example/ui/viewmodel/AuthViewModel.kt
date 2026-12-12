package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.local.UserEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AuthStep {
    WELCOME,
    SIGN_UP,
    VERIFY_EMAIL,
    ACCOUNT_CREATED,
    LOGIN,
    MFA_CHALLENGE,
    FORGOT_PASSWORD,
    RESET_PASSWORD,
}

data class AuthUiState(
    val step: AuthStep = AuthStep.WELCOME,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val pendingEmail: String = "",
    val devVerificationCodeHint: String = "",
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val prefs: PreferencesManager,
) : ViewModel() {

    val currentUser: StateFlow<UserEntity?> = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val onboardingDone: StateFlow<Boolean> = prefs.onboardingDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val sessionUid: StateFlow<String?> = prefs.sessionUid
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun completeOnboarding() {
        viewModelScope.launch {
            prefs.setOnboardingDone(true)
        }
    }

    fun navigateTo(step: AuthStep, clearMessages: Boolean = true) {
        _uiState.value = _uiState.value.copy(
            step = step,
            errorMessage = if (clearMessages) null else _uiState.value.errorMessage,
            infoMessage = if (clearMessages) null else _uiState.value.infoMessage,
        )
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, infoMessage = null)
    }

    fun signUp(fullName: String, email: String, password: String, confirmPassword: String, acceptedTerms: Boolean) {
        if (!acceptedTerms) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please accept the Terms of Service and Privacy Policy.")
            return
        }
        if (password != confirmPassword) {
            _uiState.value = _uiState.value.copy(errorMessage = "Passwords do not match.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val res = authRepository.signUp(fullName, email, password)) {
                is AuthResult.VerificationRequired -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        step = AuthStep.VERIFY_EMAIL,
                        pendingEmail = res.user.email,
                        devVerificationCodeHint = res.code,
                        infoMessage = "Verification code issued for ${res.user.email}.",
                    )
                }
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        step = AuthStep.ACCOUNT_CREATED,
                        pendingEmail = res.user.email,
                    )
                }
                is AuthResult.MfaRequired -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        step = AuthStep.MFA_CHALLENGE,
                        pendingEmail = res.user.email,
                        devVerificationCodeHint = res.code,
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    fun verifyEmail(code: String) {
        val email = _uiState.value.pendingEmail
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val res = authRepository.verifyEmail(email, code)) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        step = AuthStep.ACCOUNT_CREATED,
                        devVerificationCodeHint = "",
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = res.message)
                }
                else -> _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun resendCode() {
        val email = _uiState.value.pendingEmail
        viewModelScope.launch {
            authRepository.resendVerificationCode(email).onSuccess { newCode ->
                _uiState.value = _uiState.value.copy(
                    devVerificationCodeHint = newCode,
                    infoMessage = "A fresh verification code has been issued.",
                    errorMessage = null,
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(errorMessage = err.message)
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val res = authRepository.login(email, password)) {
                is AuthResult.Success -> {
                    _uiState.value = AuthUiState(step = AuthStep.WELCOME)
                }
                is AuthResult.VerificationRequired -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        step = AuthStep.VERIFY_EMAIL,
                        pendingEmail = res.user.email,
                        devVerificationCodeHint = res.code,
                        infoMessage = "Please verify your email before signing in.",
                    )
                }
                is AuthResult.MfaRequired -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        step = AuthStep.MFA_CHALLENGE,
                        pendingEmail = res.user.email,
                        devVerificationCodeHint = res.code,
                        infoMessage = "Two-factor verification required to complete sign-in.",
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    fun verifyMfa(code: String) {
        val email = _uiState.value.pendingEmail
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val res = authRepository.verifyMfaLogin(email, code)) {
                is AuthResult.Success -> {
                    _uiState.value = AuthUiState(step = AuthStep.WELCOME)
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = res.message)
                }
                else -> _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun requestPasswordReset(email: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            authRepository.requestPasswordReset(email).onSuccess { code ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    step = AuthStep.RESET_PASSWORD,
                    pendingEmail = email.trim().lowercase(),
                    devVerificationCodeHint = code,
                    infoMessage = "Password reset code generated.",
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = err.message)
            }
        }
    }

    fun resetPassword(code: String, newPassword: String, confirmPassword: String) {
        if (newPassword != confirmPassword) {
            _uiState.value = _uiState.value.copy(errorMessage = "Passwords do not match.")
            return
        }
        val email = _uiState.value.pendingEmail
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            authRepository.resetPassword(email, code, newPassword).onSuccess {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    step = AuthStep.LOGIN,
                    devVerificationCodeHint = "",
                    infoMessage = "Password updated successfully. You can now sign in.",
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = err.message)
            }
        }
    }
}
