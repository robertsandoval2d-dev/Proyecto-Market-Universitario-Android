package com.market.univpe.feature.orders.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polygon
import com.google.maps.android.compose.rememberCameraPositionState
import com.market.univpe.feature.catalog.domain.models.Faculty
import com.market.univpe.feature.orders.domain.meetup.UnmsmCampusPoints
import com.market.univpe.feature.orders.domain.models.MeetingPoint
import com.market.univpe.feature.orders.domain.utils.CampusGeofence

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusMeetingPointPickerDialog(
    initialMeetingPoint: MeetingPoint? = null,
    locatedFaculties: List<Faculty> = emptyList(),
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (MeetingPoint) -> Unit
) {
    val context = LocalContext.current

    val campusPolygonPoints = remember {
        CampusGeofence.UNMSM_CAMPUS_VERTICES.map { (lat, lon) -> LatLng(lat, lon) }
    }
    val recommendedPoints = UnmsmCampusPoints.RECOMMENDED_POINTS
    val defaultPoint = remember { recommendedPoints.first() }

    var selectedLatLng by remember {
        mutableStateOf(
            initialMeetingPoint?.takeIf { it.latitude != 0.0 && it.longitude != 0.0 }
                ?.let { LatLng(it.latitude, it.longitude) }
                ?: LatLng(defaultPoint.location.latitude, defaultPoint.location.longitude)
        )
    }
    var referenceName by remember {
        mutableStateOf(
            initialMeetingPoint?.referenceName?.takeIf { it.isNotBlank() }
                ?: defaultPoint.shortName
        )
    }
    var addressDetail by remember {
        mutableStateOf(initialMeetingPoint?.addressDetail.orEmpty())
    }

    var isFormExpanded by remember { mutableStateOf(true) }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isLoadingLocation by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isGranted = permissions.values.any { it }
        hasLocationPermission = isGranted
        if (isGranted) {
            obtainCurrentGpsLocation(
                context = context,
                onLocationFetched = { userLatLng ->
                    selectedLatLng = userLatLng
                    if (referenceName.isBlank() || referenceName == defaultPoint.shortName) {
                        referenceName = "Mi ubicación GPS"
                    }
                },
                onLoadingStateChange = { isLoadingLocation = it }
            )
        } else {
            Toast.makeText(
                context,
                "Se requieren permisos de ubicación para obtener tu posición GPS.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val onObtainLocationClick: () -> Unit = {
        if (hasLocationPermission) {
            obtainCurrentGpsLocation(
                context = context,
                onLocationFetched = { userLatLng ->
                    selectedLatLng = userLatLng
                    if (referenceName.isBlank() || referenceName == defaultPoint.shortName) {
                        referenceName = "Mi ubicación GPS"
                    }
                },
                onLoadingStateChange = { isLoadingLocation = it }
            )
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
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
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Punto de encuentro en UNMSM",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, enabled = !isSaving) {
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
                // 1. Sugerencias rápidas del campus (GPS actual + puntos base + facultades dinámicas)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Opción rápida para obtener la ubicación GPS del teléfono
                    item(key = "gps_current_location") {
                        FilterChip(
                            selected = referenceName == "Mi ubicación GPS",
                            onClick = onObtainLocationClick,
                            label = {
                                Text(
                                    text = if (isLoadingLocation) "Obteniendo GPS..." else "Mi ubicación GPS"
                                )
                            },
                            leadingIcon = {
                                if (isLoadingLocation) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = "Mi ubicación GPS",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        )
                    }

                    // Puntos fijos del campus (Biblioteca, Comedor, Puertas)
                    items(
                        items = recommendedPoints,
                        key = { "base_${it.id}" }
                    ) { point ->
                        val isSelected = referenceName.equals(point.shortName, ignoreCase = true) ||
                                referenceName.equals(point.name, ignoreCase = true)

                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedLatLng = LatLng(
                                    point.location.latitude,
                                    point.location.longitude
                                )
                                referenceName = point.shortName
                                addressDetail = ""
                            },
                            label = { Text(point.shortName) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }

                    // Facultades dinámicas activas registradas con ubicación
                    items(
                        items = locatedFaculties,
                        key = { "fac_${it.id}" }
                    ) { faculty ->
                        val isSelected = referenceName.equals(faculty.shortName, ignoreCase = true) ||
                                referenceName.equals(faculty.name, ignoreCase = true)

                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (faculty.latitude != null && faculty.longitude != null) {
                                    selectedLatLng = LatLng(faculty.latitude, faculty.longitude)
                                    referenceName = faculty.shortName
                                    addressDetail = ""
                                }
                            },
                            label = { Text(faculty.shortName) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                // 2. Mapa interactivo UNMSM (estático, ocupa todo el espacio restante)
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
                        properties = remember(hasLocationPermission) {
                            MapProperties(
                                isMyLocationEnabled = hasLocationPermission
                            )
                        },
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = true,
                            compassEnabled = true,
                            myLocationButtonEnabled = false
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
                            title = referenceName.ifBlank { "Punto seleccionado" },
                            snippet = if (isInsideCampus) {
                                "Dentro de Ciudad Universitaria"
                            } else {
                                "Fuera del perímetro permitido"
                            }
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
                                imageVector = if (isInsideCampus) {
                                    Icons.Default.CheckCircle
                                } else {
                                    Icons.Default.Warning
                                },
                                contentDescription = null,
                                tint = if (isInsideCampus) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isInsideCampus) {
                                    "Zona segura dentro de Ciudad Universitaria"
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

                    // Botón flotante para ubicar la posición GPS actual del celular
                    SmallFloatingActionButton(
                        onClick = onObtainLocationClick,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
                    ) {
                        if (isLoadingLocation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Mi ubicación GPS"
                            )
                        }
                    }
                }

                // 3. Cuadro inferior independiente y deslizable (2 campos + botón)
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
                    ) {
                        // Barra superior arrastrable / tocable para expandir o contraer el cuadro
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isFormExpanded = !isFormExpanded }
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { dragAccumulated = 0f },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragAccumulated += dragAmount
                                        },
                                        onDragEnd = {
                                            if (dragAccumulated > 35f) {
                                                isFormExpanded = false
                                            } else if (dragAccumulated < -35f) {
                                                isFormExpanded = true
                                            }
                                            dragAccumulated = 0f
                                        }
                                    )
                                }
                                .padding(top = 10.dp, bottom = 6.dp, start = 20.dp, end = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isFormExpanded) {
                                        "Detalles del punto de encuentro"
                                    } else {
                                        referenceName.ifBlank { "Detalles del punto de encuentro" }
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = if (isFormExpanded) {
                                        Icons.Default.KeyboardArrowDown
                                    } else {
                                        Icons.Default.KeyboardArrowUp
                                    },
                                    contentDescription = if (isFormExpanded) {
                                        "Contraer formulario"
                                    } else {
                                        "Expandir formulario"
                                    },
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Contenedor deslizable interno con los 2 campos y el botón juntos
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedVisibility(
                                visible = isFormExpanded,
                                enter = expandVertically(),
                                exit = shrinkVertically()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = referenceName,
                                        onValueChange = { referenceName = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Lugar de referencia *") },
                                        placeholder = { Text("Ej. FISI, Comedor, Puerta 3") },
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = addressDetail,
                                        onValueChange = { addressDetail = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Detalle adicional (opcional)") },
                                        placeholder = { Text("Ej. Frente a las bancas, primer piso") },
                                        singleLine = true
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onConfirm(
                                        MeetingPoint(
                                            latitude = selectedLatLng.latitude,
                                            longitude = selectedLatLng.longitude,
                                            referenceName = referenceName.trim(),
                                            addressDetail = addressDetail.trim(),
                                            isWithinCampus = true
                                        )
                                    )
                                },
                                enabled = !isSaving && isInsideCampus && referenceName.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = if (isSaving) {
                                        "Guardando ubicación..."
                                    } else {
                                        "Confirmar punto de encuentro"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun obtainCurrentGpsLocation(
    context: Context,
    onLocationFetched: (LatLng) -> Unit,
    onLoadingStateChange: (Boolean) -> Unit
) {
    onLoadingStateChange(true)
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    val cancellationTokenSource = CancellationTokenSource()

    fusedLocationClient.getCurrentLocation(
        Priority.PRIORITY_HIGH_ACCURACY,
        cancellationTokenSource.token
    ).addOnSuccessListener { location ->
        if (location != null) {
            onLocationFetched(LatLng(location.latitude, location.longitude))
            onLoadingStateChange(false)
        } else {
            fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc ->
                if (lastLoc != null) {
                    onLocationFetched(LatLng(lastLoc.latitude, lastLoc.longitude))
                } else {
                    Toast.makeText(
                        context,
                        "No se pudo obtener la señal GPS. Asegúrate de activar la ubicación en tu dispositivo.",
                        Toast.LENGTH_LONG
                    ).show()
                }
                onLoadingStateChange(false)
            }.addOnFailureListener {
                Toast.makeText(
                    context,
                    "Error al acceder a la ubicación GPS.",
                    Toast.LENGTH_SHORT
                ).show()
                onLoadingStateChange(false)
            }
        }
    }.addOnFailureListener {
        Toast.makeText(
            context,
            "Error al obtener la ubicación GPS.",
            Toast.LENGTH_SHORT
        ).show()
        onLoadingStateChange(false)
    }
}
