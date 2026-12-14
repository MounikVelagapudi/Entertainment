package com.example.usercredentials

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.entertainment.core.domain.Result
import com.example.usercredentials.domain.UserCredentialsUseCase
import com.example.usercredentials.domain.RegisterUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserCredentialsViewModel @Inject constructor(
    private val userCredentialsUseCase: UserCredentialsUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(RegisterUiModel())
    val state: StateFlow<RegisterUiModel> = _state.asStateFlow()

    fun onRegisterUser(update: RegisterUiModel.() -> RegisterUiModel) {
        _state.update { it.update() }
    }

    fun onEvent(event: RegisterStateEvents) {
        when (event) {
            RegisterStateEvents.OnTapOFSubmit -> submitUserDetails()
        }
    }

    private fun submitUserDetails() {
        if (_state.value.submitStatus == SubmitStatus.Loading) return
        val details = _state.value.toDomain()

        _state.update { it.copy(submitStatus = SubmitStatus.Loading) }

        viewModelScope.launch {
            val status = when (userCredentialsUseCase(details)) {
                is Result.Success -> SubmitStatus.Success
                is Result.Error, is Result.Failure -> SubmitStatus.Error
            }
            _state.update { it.copy(submitStatus = status) }
        }
    }
}

data class RegisterUiModel(
    val name: String = "",
    val age: Int = 0,
    val salary: Int = 0,
    val gender: String = "",
    val career: String = "",
    val submitStatus: SubmitStatus = SubmitStatus.Idle
)

sealed interface SubmitStatus {
    data object Idle : SubmitStatus
    data object Loading : SubmitStatus
    data object Success : SubmitStatus
    data object Error : SubmitStatus
}

sealed interface RegisterStateEvents {
    data object OnTapOFSubmit : RegisterStateEvents
}

private fun RegisterUiModel.toDomain() = RegisterUser(
    name = name,
    age = age,
    salary = salary,
    gender = gender,
    career = career
)
