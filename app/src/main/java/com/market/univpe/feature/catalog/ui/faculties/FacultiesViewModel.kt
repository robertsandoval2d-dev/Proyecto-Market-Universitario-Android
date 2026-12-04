package com.market.univpe.feature.catalog.ui.faculties

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.catalog.domain.models.Faculty
import com.market.univpe.feature.catalog.domain.usecases.FacultyValidationException
import com.market.univpe.feature.catalog.domain.usecases.ObserveFacultiesUseCase
import com.market.univpe.feature.catalog.domain.usecases.SaveFacultyUseCase
import com.market.univpe.feature.catalog.domain.usecases.SetFacultyActiveUseCase
import com.market.univpe.feature.catalog.ui.components.CatalogStatusFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer
import javax.inject.Inject

@HiltViewModel
class FacultiesViewModel @Inject constructor(
    private val observeFacultiesUseCase: ObserveFacultiesUseCase,
    private val saveFacultyUseCase: SaveFacultyUseCase,
    private val setFacultyActiveUseCase: SetFacultyActiveUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(FacultiesState())
    val state = _state.asStateFlow()

    init {
        observeFaculties()
    }

    fun onEvent(event: FacultiesEvent) {
        when (event) {
            is FacultiesEvent.SearchQueryChanged -> _state.update {
                it.copy(searchQuery = event.query).withFilteredList()
            }

            is FacultiesEvent.FilterChanged -> _state.update {
                it.copy(selectedFilter = event.filter).withFilteredList()
            }

            is FacultiesEvent.ToggleActive -> toggleActive(event.faculty, event.isActive)

            is FacultiesEvent.OpenCreateForm -> _state.update { it.copy(form = FacultyForm()) }
            is FacultiesEvent.OpenEditForm -> _state.update {
                it.copy(
                    form = FacultyForm(
                        id = event.faculty.id,
                        name = event.faculty.name,
                        shortName = event.faculty.shortName,
                        isActive = event.faculty.isActive,
                        latitude = event.faculty.latitude,
                        longitude = event.faculty.longitude
                    )
                )
            }

            is FacultiesEvent.FormNameChanged -> updateForm { it.copy(name = event.name, nameError = null) }
            is FacultiesEvent.FormShortNameChanged -> updateForm {
                it.copy(shortName = event.shortName, shortNameError = null)
            }
            is FacultiesEvent.FormActiveChanged -> updateForm { it.copy(isActive = event.isActive) }
            is FacultiesEvent.FormLocationChanged -> updateForm {
                it.copy(
                    latitude = event.latitude,
                    longitude = event.longitude,
                    locationError = null
                )
            }
            is FacultiesEvent.SaveForm -> saveForm()
            is FacultiesEvent.DismissForm -> _state.update {
                if (it.form?.isSaving == true) it else it.copy(form = null)
            }

            is FacultiesEvent.ClearMessages -> _state.update { it.copy(errorMessage = null, successMessage = null) }
        }
    }

    private fun observeFaculties() {
        viewModelScope.launch {
            observeFacultiesUseCase(onlyActive = false)
                .catch { error ->
                    _state.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "No se pudieron cargar las facultades")
                    }
                }
                .collect { faculties ->
                    _state.update {
                        it.copy(allFaculties = faculties, isLoading = false).withFilteredList()
                    }
                }
        }
    }

    private fun toggleActive(faculty: Faculty, isActive: Boolean) {
        viewModelScope.launch {
            setFacultyActiveUseCase(faculty.id, isActive)
                .onSuccess {
                    _state.update {
                        it.copy(
                            successMessage = if (isActive) {
                                "${faculty.shortName} activada"
                            } else {
                                "${faculty.shortName} desactivada. Ya no aparecerá al completar el perfil."
                            }
                        )
                    }
                }
                .onFailure { error ->
                    _state.update { it.copy(errorMessage = error.message ?: "No se pudo actualizar la facultad") }
                }
        }
    }

    private fun saveForm() {
        val form = _state.value.form ?: return
        if (form.isSaving) return
        updateForm { it.copy(isSaving = true) }

        viewModelScope.launch {
            val faculty = Faculty(
                id = form.id,
                name = form.name,
                shortName = form.shortName,
                isActive = form.isActive,
                latitude = form.latitude,
                longitude = form.longitude
            )
            saveFacultyUseCase(faculty, _state.value.allFaculties)
                .onSuccess {
                    _state.update {
                        it.copy(
                            form = null,
                            successMessage = if (form.isEditing) "Facultad actualizada" else "Facultad creada"
                        )
                    }
                }
                .onFailure { error ->
                    when (error) {
                        is FacultyValidationException -> updateForm {
                            when (error.field) {
                                FacultyValidationException.Field.NAME ->
                                    it.copy(isSaving = false, nameError = error.message)
                                FacultyValidationException.Field.SHORT_NAME ->
                                    it.copy(isSaving = false, shortNameError = error.message)
                                FacultyValidationException.Field.LOCATION ->
                                    it.copy(isSaving = false, locationError = error.message)
                            }
                        }
                        else -> _state.update {
                            it.copy(
                                form = it.form?.copy(isSaving = false),
                                errorMessage = error.message ?: "No se pudo guardar la facultad"
                            )
                        }
                    }
                }
        }
    }

    private fun updateForm(transform: (FacultyForm) -> FacultyForm) {
        _state.update { state -> state.form?.let { state.copy(form = transform(it)) } ?: state }
    }

    private fun FacultiesState.withFilteredList(): FacultiesState {
        val query = searchQuery.normalized()
        val filtered = allFaculties.filter { faculty ->
            val matchesFilter = when (selectedFilter) {
                CatalogStatusFilter.ALL -> true
                CatalogStatusFilter.ACTIVE -> faculty.isActive
                CatalogStatusFilter.INACTIVE -> !faculty.isActive
            }
            val matchesQuery = query.isBlank() ||
                faculty.name.normalized().contains(query) ||
                faculty.shortName.normalized().contains(query)
            matchesFilter && matchesQuery
        }
        return copy(filteredFaculties = filtered)
    }

    /** Minúsculas y sin tildes, para que "medicina" encuentre "Medicína" y viceversa. */
    private fun String.normalized(): String =
        Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
}
