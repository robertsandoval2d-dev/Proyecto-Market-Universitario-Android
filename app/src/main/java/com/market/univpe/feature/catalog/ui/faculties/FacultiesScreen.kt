package com.market.univpe.feature.catalog.ui.faculties

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.market.univpe.core.theme.MarketUniversitarioTheme
import com.market.univpe.feature.catalog.domain.models.Faculty
import com.market.univpe.feature.catalog.ui.components.ActiveSwitchRow
import com.market.univpe.feature.catalog.ui.components.CatalogDetailScaffold
import com.market.univpe.feature.catalog.ui.components.CatalogEmptyState
import com.market.univpe.feature.catalog.ui.components.CatalogFormDialog
import com.market.univpe.feature.catalog.ui.components.CatalogItemCard
import com.market.univpe.feature.catalog.ui.components.CatalogListHeader
import com.market.univpe.feature.catalog.ui.components.CatalogStatusFilter
import com.market.univpe.feature.catalog.ui.components.ShortNameBadge

@Composable
fun FacultiesRoute(
    onNavigateBack: () -> Unit,
    viewModel: FacultiesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val message = state.errorMessage ?: state.successMessage
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.onEvent(FacultiesEvent.ClearMessages)
        }
    }

    FacultiesScreen(
        faculties = state.filteredFaculties,
        searchQuery = state.searchQuery,
        selectedFilter = state.selectedFilter,
        totalCount = state.totalCount,
        activeCount = state.activeCount,
        isLoading = state.isLoading,
        snackbarHostState = snackbarHostState,
        onSearchQueryChange = { viewModel.onEvent(FacultiesEvent.SearchQueryChanged(it)) },
        onFilterChange = { viewModel.onEvent(FacultiesEvent.FilterChanged(it)) },
        onAddClick = { viewModel.onEvent(FacultiesEvent.OpenCreateForm) },
        onFacultyClick = { viewModel.onEvent(FacultiesEvent.OpenEditForm(it)) },
        onToggleActive = { faculty, active -> viewModel.onEvent(FacultiesEvent.ToggleActive(faculty, active)) },
        onNavigateBack = onNavigateBack
    )

    state.form?.let { form ->
        FacultyFormDialog(
            isEditing = form.isEditing,
            name = form.name,
            shortName = form.shortName,
            isActive = form.isActive,
            nameError = form.nameError,
            shortNameError = form.shortNameError,
            onNameChange = { viewModel.onEvent(FacultiesEvent.FormNameChanged(it)) },
            onShortNameChange = { viewModel.onEvent(FacultiesEvent.FormShortNameChanged(it)) },
            onActiveChange = { viewModel.onEvent(FacultiesEvent.FormActiveChanged(it)) },
            onDismiss = { viewModel.onEvent(FacultiesEvent.DismissForm) },
            onConfirm = { viewModel.onEvent(FacultiesEvent.SaveForm) },
            isSaving = form.isSaving
        )
    }
}

/**
 * Pantalla de Facultades (admin). Stateless.
 */
@Composable
fun FacultiesScreen(
    faculties: List<Faculty>,
    searchQuery: String,
    selectedFilter: CatalogStatusFilter,
    totalCount: Int,
    activeCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (CatalogStatusFilter) -> Unit,
    onAddClick: () -> Unit,
    onFacultyClick: (Faculty) -> Unit,
    onToggleActive: (Faculty, Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    isLoading: Boolean = false,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    CatalogDetailScaffold(
        title = "Facultades",
        fabText = "Nueva facultad",
        onNavigateBack = onNavigateBack,
        onAddClick = onAddClick,
        snackbarHostState = snackbarHostState
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            CatalogListHeader(
                searchQuery = searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                searchPlaceholder = "Buscar por nombre o sigla",
                selectedFilter = selectedFilter,
                onFilterChange = onFilterChange,
                totalCount = totalCount,
                activeCount = activeCount,
                modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
            )

            when {
                isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }

                totalCount == 0 -> CatalogEmptyState(
                    icon = Icons.Default.School,
                    message = "Aún no hay facultades registradas.\nCrea la primera con el botón \"Nueva facultad\"."
                )

                faculties.isEmpty() -> CatalogEmptyState(
                    icon = Icons.Default.School,
                    message = "No hay facultades que coincidan con la búsqueda."
                )

                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp) // espacio para el FAB
                ) {
                    items(faculties, key = { it.id }) { faculty ->
                        CatalogItemCard(
                            title = faculty.name,
                            isActive = faculty.isActive,
                            onClick = { onFacultyClick(faculty) },
                            onToggleActive = { onToggleActive(faculty, it) },
                            leading = { ShortNameBadge(text = faculty.shortName) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Diálogo crear / editar facultad.
 */
@Composable
fun FacultyFormDialog(
    isEditing: Boolean,
    name: String,
    shortName: String,
    isActive: Boolean,
    nameError: String?,
    shortNameError: String?,
    onNameChange: (String) -> Unit,
    onShortNameChange: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    isSaving: Boolean = false
) {
    CatalogFormDialog(
        title = if (isEditing) "Editar facultad" else "Nueva facultad",
        onDismiss = onDismiss,
        onConfirm = onConfirm,
        confirmEnabled = name.isNotBlank() && shortName.isNotBlank(),
        isSaving = isSaving
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= Faculty.NAME_MAX_LENGTH) onNameChange(it) },
            label = { Text("Nombre completo") },
            placeholder = { Text("Ingeniería de Sistemas e Informática") },
            isError = nameError != null,
            supportingText = { nameError?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = shortName,
            onValueChange = { if (it.length <= Faculty.SHORT_NAME_MAX_LENGTH) onShortNameChange(it) },
            label = { Text("Sigla o nombre corto") },
            placeholder = { Text("FISI") },
            isError = shortNameError != null,
            supportingText = {
                Text(
                    shortNameError
                        ?: ("(ej. FISI / Medicina). " +
                                "${shortName.length}/${Faculty.SHORT_NAME_MAX_LENGTH}")
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Vista previa de cómo se verá
        if (shortName.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Vista previa:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
                ShortNameBadge(text = shortName)
            }
        }

        ActiveSwitchRow(
            isActive = isActive,
            onActiveChange = onActiveChange,
            helperText = "Activar o desactivar facultad"
        )
    }
}

// ---------------------------------------------------------------------------------------------
// PREVIEWS (boceto con datos de ejemplo)
// ---------------------------------------------------------------------------------------------

private val sampleFaculties = listOf(
    Faculty(id = "1", name = "Ingeniería de Sistemas e Informática", shortName = "FISI"),
    Faculty(id = "2", name = "Ingeniería Industrial", shortName = "FII"),
    Faculty(id = "3", name = "Medicina", shortName = "Medicina"),
    Faculty(id = "4", name = "Letras y Ciencias Humanas", shortName = "FLCH"),
    Faculty(id = "5", name = "Ciencias Biológicas", shortName = "FCB"),
    Faculty(id = "6", name = "Ciencias Contables", shortName = "FCC"),
    Faculty(id = "7", name = "Odontología", shortName = "Odonto", isActive = false)
)

@Preview(showBackground = true, name = "Facultades - Lista", heightDp = 760)
@Composable
private fun FacultiesScreenPreview() {
    MarketUniversitarioTheme {
        FacultiesScreen(
            faculties = sampleFaculties,
            searchQuery = "",
            selectedFilter = CatalogStatusFilter.ALL,
            totalCount = sampleFaculties.size,
            activeCount = sampleFaculties.count { it.isActive },
            onSearchQueryChange = {},
            onFilterChange = {},
            onAddClick = {},
            onFacultyClick = {},
            onToggleActive = { _, _ -> },
            onNavigateBack = {}
        )
    }
}

@Preview(showBackground = true, name = "Facultades - Vacío", heightDp = 640)
@Composable
private fun FacultiesEmptyPreview() {
    MarketUniversitarioTheme {
        FacultiesScreen(
            faculties = emptyList(),
            searchQuery = "",
            selectedFilter = CatalogStatusFilter.ALL,
            totalCount = 0,
            activeCount = 0,
            onSearchQueryChange = {},
            onFilterChange = {},
            onAddClick = {},
            onFacultyClick = {},
            onToggleActive = { _, _ -> },
            onNavigateBack = {}
        )
    }
}

@Preview(showBackground = true, name = "Facultades - Diálogo nueva")
@Composable
private fun FacultyFormDialogNewPreview() {
    MarketUniversitarioTheme {
        FacultyFormDialog(
            isEditing = false,
            name = "Odontología",
            shortName = "Odonto",
            isActive = true,
            nameError = null,
            shortNameError = null,
            onNameChange = {},
            onShortNameChange = {},
            onActiveChange = {},
            onDismiss = {},
            onConfirm = {}
        )
    }
}

@Preview(showBackground = true, name = "Facultades - Diálogo con error")
@Composable
private fun FacultyFormDialogErrorPreview() {
    MarketUniversitarioTheme {
        FacultyFormDialog(
            isEditing = true,
            name = "Ingeniería de Sistemas e Informática",
            shortName = "FII",
            isActive = true,
            nameError = null,
            shortNameError = "Ya existe una facultad con la sigla FII",
            onNameChange = {},
            onShortNameChange = {},
            onActiveChange = {},
            onDismiss = {},
            onConfirm = {}
        )
    }
}
