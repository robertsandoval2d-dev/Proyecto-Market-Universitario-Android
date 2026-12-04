package com.market.univpe.feature.catalog.ui.faculties

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polygon
import com.google.maps.android.compose.rememberCameraPositionState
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
import com.market.univpe.feature.orders.domain.meetup.UnmsmCampusPoints
import com.market.univpe.feature.orders.domain.utils.CampusGeofence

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
            latitude = form.latitude,
            longitude = form.longitude,
            nameError = form.nameError,
            shortNameError = form.shortNameError,
            locationError = form.locationError,
            onNameChange = { viewModel.onEvent(FacultiesEvent.FormNameChanged(it)) },
            onShortNameChange = { viewModel.onEvent(FacultiesEvent.FormShortNameChanged(it)) },
            onActiveChange = { viewModel.onEvent(FacultiesEvent.FormActiveChanged(it)) },
            onLocationChange = { lat, lng -> viewModel.onEvent(FacultiesEvent.FormLocationChanged(lat, lng)) },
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
                            subtitle = if (faculty.latitude != null && faculty.longitude != null) {
                                "📍 Ubicación asignada (%.4f, %.4f)".format(faculty.latitude, faculty.longitude)
                            } else {
                                "Sin ubicación asignada en mapa"
                            },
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
    latitude: Double?,
    longitude: Double?,
    nameError: String?,
    shortNameError: String?,
    locationError: String?,
    onNameChange: (String) -> Unit,
    onShortNameChange: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onLocationChange: (latitude: Double?, longitude: Double?) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    isSaving: Boolean = false
) {
    var showMapPicker by remember { mutableStateOf(false) }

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

        // Sección opcional: Ubicación en el campus (opcional)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Ubicación en el campus (opcional)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (latitude == null || longitude == null) {
                    Text(
                        text = "Sin ubicación definida — no aparecerá en el mapa de pedidos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showMapPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Asignar ubicación en mapa")
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ubicación asignada (%.5f, %.5f)".format(latitude, longitude),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showMapPicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditLocationAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cambiar")
                        }

                        TextButton(
                            onClick = { onLocationChange(null, null) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Quitar",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (locationError != null) {
                    Text(
                        text = locationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    if (showMapPicker) {
        FacultyLocationPickerDialog(
            initialLatitude = latitude,
            initialLongitude = longitude,
            facultyName = shortName.ifBlank { name.ifBlank { "Facultad" } },
            onDismiss = { showMapPicker = false },
            onConfirmLocation = { lat, lng ->
                onLocationChange(lat, lng)
                showMapPicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FacultyLocationPickerDialog(
    initialLatitude: Double?,
    initialLongitude: Double?,
    facultyName: String,
    onDismiss: () -> Unit,
    onConfirmLocation: (Double, Double) -> Unit
) {
    val campusPolygonPoints = remember {
        CampusGeofence.UNMSM_CAMPUS_VERTICES.map { (lat, lon) -> LatLng(lat, lon) }
    }

    val defaultCenter = remember {
        LatLng(UnmsmCampusPoints.CAMPUS_CENTER.latitude, UnmsmCampusPoints.CAMPUS_CENTER.longitude)
    }

    var selectedLatLng by remember {
        mutableStateOf(
            if (initialLatitude != null && initialLongitude != null) {
                LatLng(initialLatitude, initialLongitude)
            } else {
                defaultCenter
            }
        )
    }

    val isInsideCampus = remember(selectedLatLng) {
        CampusGeofence.isInsideUnmsmCampus(selectedLatLng.latitude, selectedLatLng.longitude)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(selectedLatLng, 16.5f)
    }

    LaunchedEffect(selectedLatLng) {
        cameraPositionState.animate(
            CameraUpdateFactory.newLatLng(selectedLatLng),
            durationMs = 350
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Ubicación de $facultyName",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar")
                        }
                    }
                )
            }
        ) { innerPadding ->
            val safeBottomPadding = maxOf(innerPadding.calculateBottomPadding(), 44.dp) + 36.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                ) {
                    GoogleMap(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(18.dp)),
                        cameraPositionState = cameraPositionState,
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = true,
                            compassEnabled = true
                        ),
                        onMapClick = { tappedLatLng ->
                            selectedLatLng = tappedLatLng
                        }
                    ) {
                        Polygon(
                            points = campusPolygonPoints,
                            fillColor = Color(0x261E88E5),
                            strokeColor = Color(0xFF1565C0),
                            strokeWidth = 5f
                        )

                        val markerState = remember(selectedLatLng) {
                            MarkerState(position = selectedLatLng)
                        }
                        Marker(
                            state = markerState,
                            title = facultyName,
                            snippet = if (isInsideCampus) "Dentro de Ciudad Universitaria" else "Fuera del perímetro"
                        )
                    }

                    // Banner flotante de estado de geovalla
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(12.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = if (isInsideCampus) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isInsideCampus) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (isInsideCampus) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isInsideCampus) {
                                    "Ubicación dentro de Ciudad Universitaria"
                                } else {
                                    "Toca dentro del área azul de la UNMSM"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isInsideCampus) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                }
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 6.dp,
                    shadowElevation = 12.dp,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = safeBottomPadding)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Coordenadas: %.5f, %.5f".format(selectedLatLng.latitude, selectedLatLng.longitude),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                onConfirmLocation(selectedLatLng.latitude, selectedLatLng.longitude)
                            },
                            enabled = isInsideCampus,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Confirmar ubicación de facultad")
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// PREVIEWS
// ---------------------------------------------------------------------------------------------

private val sampleFaculties = listOf(
    Faculty(id = "1", name = "Ingeniería de Sistemas e Informática", shortName = "FISI", latitude = -12.05366, longitude = -77.08572),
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

@Preview(showBackground = true, name = "Facultades - Diálogo nueva")
@Composable
private fun FacultyFormDialogNewPreview() {
    MarketUniversitarioTheme {
        FacultyFormDialog(
            isEditing = false,
            name = "Odontología",
            shortName = "Odonto",
            isActive = true,
            latitude = -12.05407,
            longitude = -77.08604,
            nameError = null,
            shortNameError = null,
            locationError = null,
            onNameChange = {},
            onShortNameChange = {},
            onActiveChange = {},
            onLocationChange = { _, _ -> },
            onDismiss = {},
            onConfirm = {}
        )
    }
}
