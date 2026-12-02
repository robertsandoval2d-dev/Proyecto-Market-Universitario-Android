package com.market.univpe.feature.user.ui.profile_completion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.auth.domain.usecases.GetCurrentUserIdUseCase
import com.market.univpe.feature.auth.domain.usecases.LogoutUseCase
import com.market.univpe.feature.catalog.domain.usecases.ObserveFacultiesUseCase
import com.market.univpe.feature.user.domain.usecases.CompleteUserProfileUseCase
import com.market.univpe.feature.user.domain.usecases.GetUserProfileInfoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import androidx.lifecycle.SavedStateHandle
import com.market.univpe.feature.user.domain.usecases.CheckUserIsAdminUseCase
import com.market.univpe.feature.user.domain.usecases.UploadProfileImageUseCase
import javax.inject.Inject

@HiltViewModel
class ProfileCompletionViewModel @Inject constructor(
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val getUserProfileInfoUseCase: GetUserProfileInfoUseCase,
    private val uploadProfileImageUseCase: UploadProfileImageUseCase,
    private val completeUserProfileUseCase: CompleteUserProfileUseCase,
    private val savedStateHandle: SavedStateHandle,
    private val checkUserIsAdminUseCase: CheckUserIsAdminUseCase,
    private val observeFacultiesUseCase: ObserveFacultiesUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(
        ProfileCompletionState(
            name = savedStateHandle.get<String>("name") ?: "",
            phone = savedStateHandle.get<String>("phone") ?: "",
            facultyId = savedStateHandle.get<String>("facultyId") ?: "",
            gender = savedStateHandle.get<String>("gender") ?: "",
            birthday = savedStateHandle.get<Long>("birthday"),
            photoUri = savedStateHandle.get<String>("photoUri"),
            selectedPreferences = savedStateHandle.get<List<String>>("selectedPreferences") ?: emptyList(),
            primaryIntent = savedStateHandle.get<String>("primaryIntent") ?: ""
        )
    )
    val state = _state.asStateFlow()

    init {
        loadInitialData()
        observeFaculties()
    }

    private fun observeFaculties() {
        viewModelScope.launch {
            observeFacultiesUseCase(onlyActive = true)
                .catch { emit(emptyList()) }
                .collect { faculties -> _state.update { it.copy(faculties = faculties) } }
        }
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            // Cargar usuario usando el UseCase que no requiere ID (ya lo obtiene internamente)
            getUserProfileInfoUseCase().onSuccess { user ->
                if (user != null) {
                    _state.update {
                        it.copy(
                            email = user.email,
                            name = user.name,
                            photoUri = user.photoUrl
                        )
                    }
                }
            }
        }
    }

    fun onEvent(event: ProfileCompletionEvent) {
        when (event) {
            is ProfileCompletionEvent.PhotoSelected -> {
                savedStateHandle["photoUri"] = event.uri
                _state.update { it.copy(photoUri = event.uri) }
            }
            is ProfileCompletionEvent.NameChanged -> {
                savedStateHandle["name"] = event.name
                _state.update { it.copy(name = event.name, nameError = null) }
            }
            is ProfileCompletionEvent.PhoneChanged -> {
                savedStateHandle["phone"] = event.phone
                _state.update { it.copy(phone = event.phone, phoneError = null) }
            }
            is ProfileCompletionEvent.FacultySelected -> {
                savedStateHandle["facultyId"] = event.facultyId
                _state.update { it.copy(facultyId = event.facultyId, facultyError = null) }
            }
            is ProfileCompletionEvent.GenderSelected -> {
                savedStateHandle["gender"] = event.gender
                _state.update { it.copy(gender = event.gender) }
            }
            is ProfileCompletionEvent.BirthdaySelected -> {
                savedStateHandle["birthday"] = event.dateMillis
                _state.update { it.copy(birthday = event.dateMillis) }
            }

            is ProfileCompletionEvent.PreferenceToggled -> togglePreference(event.preference)
            is ProfileCompletionEvent.IntentSelected -> {
                savedStateHandle["primaryIntent"] = event.intent
                _state.update { it.copy(primaryIntent = event.intent) }
            }

            is ProfileCompletionEvent.SubmitProfile -> submitProfile()
            is ProfileCompletionEvent.DismissDialog -> _state.update { it.copy(status = ProfileCompletionStatus.Idle) }
            is ProfileCompletionEvent.Logout -> logout()
        }
    }

    private fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _state.update { it.copy(status = ProfileCompletionStatus.LoggedOut) }
        }
    }

    fun validateStep1(): Boolean {
        val currentState = _state.value
        val nameError = if (currentState.name.isBlank()) "Campo obligatorio" else null
        val phoneError = if (currentState.phone.isBlank()) "Campo obligatorio" else null
        val facultyError = if (currentState.facultyId.isBlank()) "Campo obligatorio" else null
        
        _state.update { it.copy(
            nameError = nameError,
            phoneError = phoneError,
            facultyError = facultyError
        )}
        
        return nameError == null && phoneError == null && facultyError == null
    }

    private fun togglePreference(preference: String) {
        val currentPreferences = _state.value.selectedPreferences.toMutableList()

        if (currentPreferences.contains(preference)) {
            currentPreferences.remove(preference)
        } else {
            if (currentPreferences.size < 3) { // Límite 3 opciones
                currentPreferences.add(preference)
            } else {
                _state.update { it.copy(status = ProfileCompletionStatus.Error("Solo puedes seleccionar hasta 3 preferencias")) }
                return
            }
        }
        savedStateHandle["selectedPreferences"] = currentPreferences
        _state.update { it.copy(selectedPreferences = currentPreferences) }
    }

    private fun submitProfile() {
        val currentState = _state.value
        val uid = getCurrentUserIdUseCase()

        if (uid == null) {
            _state.update { it.copy(status = ProfileCompletionStatus.Error("Sesión no encontrada")) }
            return
        }

        // Validación final
        if (currentState.name.isBlank() || currentState.facultyId.isBlank() || currentState.phone.length != 9) {
            _state.update { it.copy(status = ProfileCompletionStatus.Error("Por favor, completa los campos obligatorios correctamente")) }
            return
        }

        _state.update { it.copy(status = ProfileCompletionStatus.Loading) }

        viewModelScope.launch {
            try {
                withTimeout(15_000L) {
                    var uploadedPhotoUrl: String? = null

                    // Subir a Storage
                    if (!currentState.photoUri.isNullOrBlank() && !currentState.photoUri.startsWith("http")) {
                        val uploadResult = uploadProfileImageUseCase(uid, currentState.photoUri)

                        // Si falla, actualizamos el estado y salimos del withTimeout de forma segura
                        uploadedPhotoUrl = uploadResult.getOrElse { error ->
                            _state.update { it.copy(status = ProfileCompletionStatus.Error("Error al subir imagen: ${error.message}")) }
                            return@withTimeout
                        }
                    } else {
                        uploadedPhotoUrl = currentState.photoUri
                    }

                    completeUserProfileUseCase(
                        userId = uid,
                        name = currentState.name,
                        phone = currentState.phone,
                        facultyId = currentState.facultyId,
                        gender = currentState.gender,
                        birthday = currentState.birthday,
                        preferences = currentState.selectedPreferences,
                        primaryIntent = currentState.primaryIntent,
                        photoUrl = uploadedPhotoUrl
                    ).onSuccess {
                        val isAdmin = checkUserIsAdminUseCase().getOrDefault(false)
                        _state.update { it.copy(status = ProfileCompletionStatus.Success(isAdmin)) }
                    }.onFailure { error ->
                        _state.update { it.copy(status = ProfileCompletionStatus.Error(error.message ?: "Error al guardar el perfil")) }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _state.update { it.copy(status = ProfileCompletionStatus.Error("Tiempo de espera agotado. Revisa tu conexión.")) }
            }
        }
    }
}
