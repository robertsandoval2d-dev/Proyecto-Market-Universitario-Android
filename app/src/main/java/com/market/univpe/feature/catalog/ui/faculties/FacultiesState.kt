package com.market.univpe.feature.catalog.ui.faculties

import com.market.univpe.feature.catalog.domain.models.Faculty
import com.market.univpe.feature.catalog.ui.components.CatalogStatusFilter

data class FacultyForm(
    val id: String = "",
    val name: String = "",
    val shortName: String = "",
    val isActive: Boolean = true,
    val nameError: String? = null,
    val shortNameError: String? = null,
    val isSaving: Boolean = false
) {
    val isEditing: Boolean get() = id.isNotBlank()
}

data class FacultiesState(
    val allFaculties: List<Faculty> = emptyList(),
    val filteredFaculties: List<Faculty> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: CatalogStatusFilter = CatalogStatusFilter.ALL,
    val form: FacultyForm? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val totalCount: Int get() = allFaculties.size
    val activeCount: Int get() = allFaculties.count { it.isActive }
}

sealed interface FacultiesEvent {
    data class SearchQueryChanged(val query: String) : FacultiesEvent
    data class FilterChanged(val filter: CatalogStatusFilter) : FacultiesEvent
    data class ToggleActive(val faculty: Faculty, val isActive: Boolean) : FacultiesEvent

    // Formulario
    data object OpenCreateForm : FacultiesEvent
    data class OpenEditForm(val faculty: Faculty) : FacultiesEvent
    data class FormNameChanged(val name: String) : FacultiesEvent
    data class FormShortNameChanged(val shortName: String) : FacultiesEvent
    data class FormActiveChanged(val isActive: Boolean) : FacultiesEvent
    data object SaveForm : FacultiesEvent
    data object DismissForm : FacultiesEvent

    data object ClearMessages : FacultiesEvent
}
