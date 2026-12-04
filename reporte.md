# Reporte Técnico: Auditoría y Refactorización de Puntos de Encuentro y Facultades (UNMSM)

---

## 1. PUNTOS DE ENCUENTRO Y GEOFENCING (`feature/orders/domain/`)

### Estructura Actual de Coordenadas y Puntos
Actualmente, las coordenadas se representan mediante la Data Class `LatLngPoint`:
```kotlin
data class LatLngPoint(
    val latitude: Double,
    val longitude: Double
)
```
Y los campos que definen cada punto en `UnmsmCampusPoints.kt` son: `id`, `name`, `shortName`, `category` (Enum: `FACULTY`, `LIBRARY`, `DINING`, `GATE`, `COMMON_AREA`), `location: LatLngPoint` y `facultyKeywords: List<String>`.

### Código Íntegro de los Archivos de Dominio

#### UnmsmCampusPoints.kt
```kotlin
package com.market.univpe.feature.orders.domain.meetup

data class LatLngPoint(
    val latitude: Double,
    val longitude: Double
)

enum class CampusPointCategory(val label: String) {
    FACULTY("Facultad"),
    LIBRARY("Biblioteca"),
    DINING("Comedor"),
    GATE("Puerta de acceso"),
    COMMON_AREA("Zona común")
}

data class CampusPoint(
    val id: String,
    val name: String,
    val shortName: String,
    val category: CampusPointCategory,
    val location: LatLngPoint,
    val facultyKeywords: List<String> = emptyList()
)

object UnmsmCampusPoints {

    // Centro geométrico de Ciudad Universitaria
    val CAMPUS_CENTER = LatLngPoint(-12.05660, -77.08400)

    // Límites de cámara para evitar que el usuario se pierda fuera de la universidad
    val CAMERA_BOUNDS_SW = LatLngPoint(-12.06220, -77.08920)
    val CAMERA_BOUNDS_NE = LatLngPoint(-12.05080, -77.07880)

    // Polígono perimetral exacto de Ciudad Universitaria (excluye UV3 y San Joaquín)
    val CAMPUS_POLYGON: List<LatLngPoint> = listOf(
        // Borde Norte (Av. Óscar R. Benavides)
        LatLngPoint(-12.05196, -77.08792),
        LatLngPoint(-12.05142, -77.08538),

        // Borde Noreste y Este (curva Av. Amézaga hasta Av. Universitaria)
        LatLngPoint(-12.05265, -77.08510),
        LatLngPoint(-12.05365, -77.08460),
        LatLngPoint(-12.05455, -77.08375),
        LatLngPoint(-12.05540, -77.08265),
        LatLngPoint(-12.05625, -77.08145),
        LatLngPoint(-12.05705, -77.08035),
        LatLngPoint(-12.05785, -77.07975),
        LatLngPoint(-12.05895, -77.07955),

        // Borde Sur (Av. Venezuela)
        LatLngPoint(-12.06010, -77.07935),
        LatLngPoint(-12.06042, -77.08195),
        LatLngPoint(-12.06088, -77.08460),
        LatLngPoint(-12.06138, -77.08700),

        // Borde Oeste (Huaca San Marcos, Auditorio Ella Dunbar Temple y Calle Callao)
        LatLngPoint(-12.05980, -77.08832),
        LatLngPoint(-12.05740, -77.08820),
        LatLngPoint(-12.05480, -77.08805)
    )

    // Puntos verificados dentro de Ciudad Universitaria
    val RECOMMENDED_POINTS: List<CampusPoint> = listOf(
        // --- Zonas Comunes ---
        CampusPoint(
            id = "bib_central",
            name = "Biblioteca Central Pedro Zulen",
            shortName = "Biblioteca Central",
            category = CampusPointCategory.LIBRARY,
            location = LatLngPoint(-12.05595, -77.08587)
        ),
        CampusPoint(
            id = "comedor_univ",
            name = "Comedor Universitario",
            shortName = "Comedor",
            category = CampusPointCategory.DINING,
            location = LatLngPoint(-12.05947, -77.08300)
        ),

        // --- Puertas de Acceso ---
        CampusPoint(
            id = "puerta_1",
            name = "Puerta 1 (Av. Venezuela)",
            shortName = "Puerta 1",
            category = CampusPointCategory.GATE,
            location = LatLngPoint(-12.06093, -77.08557)
        ),
        CampusPoint(
            id = "puerta_2",
            name = "Puerta 2 (Av. Universitaria)",
            shortName = "Puerta 2",
            category = CampusPointCategory.GATE,
            location = LatLngPoint(-12.05912, -77.07979)
        ),
        CampusPoint(
            id = "puerta_3",
            name = "Puerta 3 (Av. Universitaria / Av. Amézaga)",
            shortName = "Puerta 3",
            category = CampusPointCategory.GATE,
            location = LatLngPoint(-12.05720, -77.08027)
        ),
        CampusPoint(
            id = "puerta_7",
            name = "Puerta 7 (Av. Germán Amézaga)",
            shortName = "Puerta 7",
            category = CampusPointCategory.GATE,
            location = LatLngPoint(-12.05390, -77.08461)
        ),
        CampusPoint(
            id = "puerta_8",
            name = "Puerta 8 (Av. Óscar R. Benavides)",
            shortName = "Puerta 8",
            category = CampusPointCategory.GATE,
            location = LatLngPoint(-12.05208, -77.08762)
        ),

        // --- Facultades ---
        CampusPoint(
            id = "fac_fisi",
            name = "Facultad de Ingeniería de Sistemas e Informática (FISI)",
            shortName = "FISI",
            category = CampusPointCategory.FACULTY,
            location = LatLngPoint(-12.05366, -77.08572),
            facultyKeywords = listOf("sistemas", "software", "fisi", "informática")
        ),
        CampusPoint(
            id = "fac_fiee",
            name = "Facultad de Ingeniería Eléctrica y Electrónica (FIEE)",
            shortName = "Eléctrica y Electrónica (FIEE)",
            category = CampusPointCategory.FACULTY,
            location = LatLngPoint(-12.05635, -77.08119),
            facultyKeywords = listOf("eléctrica", "electrónica", "telecomunicaciones", "biomédica", "fiee")
        ),
        CampusPoint(
            id = "fac_figmmg",
            name = "Facultad de Ingeniería Geológica (FIGMMG)",
            shortName = "Geológica (FIGMMG)",
            category = CampusPointCategory.FACULTY,
            location = LatLngPoint(-12.06088, -77.08473),
            facultyKeywords = listOf("geológica", "geología", "minera", "minas", "metalúrgica", "geográfica", "figmmg")
        ),
        CampusPoint(
            id = "fac_fo",
            name = "Facultad de Odontología (FO)",
            shortName = "Odontología",
            category = CampusPointCategory.FACULTY,
            location = LatLngPoint(-12.05407, -77.08604),
            facultyKeywords = listOf("odontología")
        ),
        CampusPoint(
            id = "fac_fpsi",
            name = "Facultad de Psicología (FPSI)",
            shortName = "Psicología",
            category = CampusPointCategory.FACULTY,
            location = LatLngPoint(-12.05378, -77.08722),
            facultyKeywords = listOf("psicología")
        )
    )
}
```

#### CampusGeofenceValidator.kt
```kotlin
package com.market.univpe.feature.orders.domain.meetup

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object CampusGeofenceValidator {

    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val NEARBY_POINT_THRESHOLD_METERS = 40.0

    /**
     * Algoritmo Ray-Casting para determinar si una coordenada está dentro del polígono de Ciudad Universitaria.
     */
    fun isInsideCampus(
        point: LatLngPoint,
        polygon: List<LatLngPoint> = UnmsmCampusPoints.CAMPUS_POLYGON
    ): Boolean {
        if (polygon.size < 3) return false
        var intersections = 0
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]

            val crossesLatitude = (a.latitude > point.latitude) != (b.latitude > point.latitude)
            if (crossesLatitude) {
                val intersectLng = (b.longitude - a.longitude) *
                        (point.latitude - a.latitude) / (b.latitude - a.latitude) + a.longitude
                if (point.longitude < intersectLng) {
                    intersections++
                }
            }
        }
        return (intersections % 2) == 1
    }

    /**
     * Distancia en metros entre dos coordenadas usando la fórmula de Haversine.
     */
    fun distanceMeters(a: LatLngPoint, b: LatLngPoint): Double {
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLng = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)

        val h = sin(dLat / 2).pow(2) +
                cos(lat1) * cos(lat2) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(h), sqrt(1 - h))
        return EARTH_RADIUS_METERS * c
    }

    /**
     * Devuelve el punto recomendado más cercano si está a menos de 40 metros.
     */
    fun findNearestRecommendedPoint(
        point: LatLngPoint,
        maxDistanceMeters: Double = NEARBY_POINT_THRESHOLD_METERS
    ): CampusPoint? {
        return UnmsmCampusPoints.RECOMMENDED_POINTS
            .map { candidate -> candidate to distanceMeters(point, candidate.location) }
            .filter { (_, distance) -> distance <= maxDistanceMeters }
            .minByOrNull { (_, distance) -> distance }
            ?.first
    }

    /**
     * Busca la facultad recomendada correspondiente al campo User.faculty para destacarla en la UI.
     */
    fun matchUserFaculty(userFaculty: String?): CampusPoint? {
        if (userFaculty.isNullOrBlank()) return null
        val normalized = userFaculty.lowercase().trim()
        return UnmsmCampusPoints.RECOMMENDED_POINTS.firstOrNull { point ->
            point.category == CampusPointCategory.FACULTY &&
                    point.facultyKeywords.any { keyword -> normalized.contains(keyword) }
        }
    }
}
```

#### CampusGeofence.kt
```kotlin
package com.market.univpe.feature.orders.domain.utils

object CampusGeofence {
    // Perímetro real de Ciudad Universitaria - UNMSM (excluye UV3 y San Joaquín)
    val UNMSM_CAMPUS_VERTICES: List<Pair<Double, Double>> = listOf(
        // Borde Norte (Av. Óscar R. Benavides)
        -12.05196 to -77.08792, // Esquina Noroeste (Av. Óscar R. Benavides / Calle Callao)
        -12.05142 to -77.08538, // Esquina Noreste (Av. Óscar R. Benavides / Av. Amézaga)

        // Borde Noreste y Este (curva exterior de Av. Amézaga hasta Av. Universitaria)
        -12.05265 to -77.08510, // Tramo norte Av. Amézaga (oeste de UV3)
        -12.05365 to -77.08455, // Curva norte Av. Amézaga (altura Puerta 7)
        -12.05450 to -77.08365, // Curva media-alta Av. Amézaga (sur de UV3)
        -12.05515 to -77.08265, // Curva media Av. Amézaga
        -12.05565 to -77.08180, // Curva media-baja Av. Amézaga (oeste de San Joaquín)
        -12.05612 to -77.08100, // Curva exterior Av. Amézaga (borde FIEE)
        -12.05665 to -77.08035, // Curva este Av. Amézaga (acercamiento a Puerta 3)
        -12.05725 to -77.07995, // Intersección Av. Amézaga / Av. Universitaria (Puerta 3)
        -12.05815 to -77.07972, // Tramo norte Av. Universitaria
        -12.05912 to -77.07952, // Tramo medio Av. Universitaria (altura Puerta 2)

        // Borde Sur (Av. Venezuela)
        -12.06010 to -77.07935, // Esquina Sureste (Av. Universitaria / Av. Venezuela)
        -12.06048 to -77.08195, // Tramo este Av. Venezuela
        -12.06098 to -77.08460, // Límite Sur Av. Venezuela (altura Geológica / Puerta 1)
        -12.06138 to -77.08700, // Esquina Suroeste (Av. Venezuela / extremo sur Huaca San Marcos)

        // Borde Oeste (Huaca San Marcos, Auditorio Ella Dunbar Temple y Calle Callao)
        -12.05980 to -77.08832, // Límite Suroeste (borde oeste de Huaca San Marcos)
        -12.05740 to -77.08820, // Límite Oeste (altura Auditorio Ella Dunbar Temple)
        -12.05480 to -77.08805  // Límite Oeste (tramo Calle Callao)
    )

    fun isInsideUnmsmCampus(latitude: Double, longitude: Double): Boolean {
        if (latitude == 0.0 && longitude == 0.0) return false

        var inside = false
        var j = UNMSM_CAMPUS_VERTICES.lastIndex
        for (i in UNMSM_CAMPUS_VERTICES.indices) {
            val (latI, lonI) = UNMSM_CAMPUS_VERTICES[i]
            val (latJ, lonJ) = UNMSM_CAMPUS_VERTICES[j]

            val intersects = ((lonI > longitude) != (lonJ > longitude)) &&
                    (latitude < (latJ - latI) * (longitude - lonI) / (lonJ - lonI) + latI)

            if (intersects) inside = !inside
            j = i
        }
        return inside
    }
}
```

#### MeetingPoint.kt
```kotlin
package com.market.univpe.feature.orders.domain.models

data class MeetingPoint(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val referenceName: String = "",
    val addressDetail: String = "",
    val isWithinCampus: Boolean = true
) {
    fun isValid(): Boolean =
        latitude != 0.0 && longitude != 0.0 && referenceName.isNotBlank() && isWithinCampus

    companion object {
        // Puntos de referencia frecuentes en Ciudad Universitaria - UNMSM
        val CAMPUS_PRESETS = listOf(
            MeetingPoint(-12.05605, -77.08442, "Comedor Universitario", "Explanada principal"),
            MeetingPoint(-12.05348, -77.08585, "FISI - Pabellón Nuevo", "Ingreso principal"),
            MeetingPoint(-12.05692, -77.08256, "Biblioteca Central", "Plaza Fray Tomás de San Martín"),
            MeetingPoint(-12.05955, -77.08018, "Puerta 3 - Av. Universitaria", "Cerca a caseta de vigilancia"),
            MeetingPoint(-12.06020, -77.08220, "Puerta 1 - Av. Venezuela", "Ingreso peatonal")
        )
    }
}
```

#### Order.kt
```kotlin
package com.market.univpe.feature.orders.domain.models

data class Order(
    val id: String = "",

    // Cliente / Comprador
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerPhone: String = "",

    // Vendedor
    val sellerId: String = "",
    val businessId: String = "",
    val businessName: String = "",

    // Producto
    val productId: String = "",
    val productName: String = "",
    val productImage: String = "",
    val productPrice: Double = 0.0,

    // Solicitud
    val quantity: Int = 1,
    val totalPrice: Double = 0.0,
    val note: String = "",

    // Encuentro Seguro y Validación por PIN
    val meetingPoint: MeetingPoint? = null,
    val deliveryPin: String = "",
    val isPinVerified: Boolean = false,
    val pinVerifiedAt: Long? = null,

    val status: OrderStatus = OrderStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSale: Boolean = false
)
```

#### OrderSecurityValidator.kt
```kotlin
package com.market.univpe.feature.orders.domain.utils

import com.market.univpe.feature.orders.domain.models.MeetingPoint
import java.security.MessageDigest
import java.security.SecureRandom

object OrderSecurityValidator {

    private val secureRandom = SecureRandom()
    private val PIN_REGEX = Regex("^[0-9]{4}$")

    // Vértices aproximados del perímetro de Ciudad Universitaria - UNMSM
    private val UNMSM_CAMPUS_POLYGON = listOf(
        -12.0508 to -77.0885, // Noroeste (Av. Venezuela / Av. Universitaria)
        -12.0512 to -77.0792, // Noreste (Puerta 1 / Av. Venezuela)
        -12.0618 to -77.0788, // Sureste (Puerta 3 / Av. Universitaria)
        -12.0622 to -77.0878  // Suroeste (Av. Óscar R. Benavides / Calle Germán Amézaga)
    )

    /**
     * Genera un PIN aleatorio de 4 dígitos (ej. "0482", "7391").
     */
    fun generateFourDigitPin(): String {
        val number = secureRandom.nextInt(10_000)
        return number.toString().padStart(4, '0')
    }

    fun isValidPinFormat(pin: String): Boolean = PIN_REGEX.matches(pin)

    /**
     * Comparación en tiempo constante para evitar ataques de temporización.
     */
    fun verifyPinMatch(expectedPin: String, enteredPin: String): Boolean {
        if (!isValidPinFormat(expectedPin) || !isValidPinFormat(enteredPin)) return false
        return MessageDigest.isEqual(
            expectedPin.toByteArray(Charsets.UTF_8),
            enteredPin.toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Algoritmo Ray-Casting para verificar si las coordenadas están dentro del campus UNMSM.
     */
    fun isWithinUnmsmCampus(latitude: Double, longitude: Double): Boolean {
        var inside = false
        var j = UNMSM_CAMPUS_POLYGON.lastIndex
        for (i in UNMSM_CAMPUS_POLYGON.indices) {
            val (latI, lonI) = UNMSM_CAMPUS_POLYGON[i]
            val (latJ, lonJ) = UNMSM_CAMPUS_POLYGON[j]

            val intersect = ((lonI > longitude) != (lonJ > longitude)) &&
                    (latitude < (latJ - latI) * (longitude - lonI) / (lonJ - lonI + 1e-12) + latI)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    fun validateMeetingPoint(meetingPoint: MeetingPoint): Result<MeetingPoint> {
        if (meetingPoint.referenceName.isBlank()) {
            return Result.failure(IllegalArgumentException("Debes indicar una referencia dentro del campus."))
        }
        val insideCampus = isWithinUnmsmCampus(meetingPoint.latitude, meetingPoint.longitude)
        if (!insideCampus) {
            return Result.failure(
                IllegalArgumentException("El punto de encuentro debe ubicarse dentro de Ciudad Universitaria (UNMSM).")
            )
        }
        return Result.success(meetingPoint.copy(isWithinCampus = true))
    }
}
```

---

## 2. UI Y VIEWMODEL DE "PEDIR UNA ORDEN" (`feature/orders/ui/`)

El flujo donde el comprador crea/confirma su orden y selecciona el punto de encuentro está centralizado en el diálogo `OrderRequestDialog.kt`, su `OrderRequestViewModel.kt`, el selector de mapa `CampusMeetingPointPickerDialog.kt` y los componentes visuales en `OrderSafeMeetingComponents.kt`.

### Código Íntegro de UI y ViewModel

#### OrderRequestDialog.kt
```kotlin
package com.market.univpe.feature.orders.ui.order_request

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.market.univpe.feature.orders.domain.models.MeetingPoint
import com.market.univpe.feature.orders.domain.models.ProductRequest
import com.market.univpe.feature.orders.ui.components.CampusMeetingPointPickerDialog

@Composable
fun OrderRequestDialogRoute(
    viewModel: OrderRequestViewModel = hiltViewModel(),
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    OrderRequestDialog(
        state = state,
        onEvent = viewModel::onEvent,
        onDismiss = onDismiss
    )
}

@Composable
fun OrderRequestDialog(
    state: OrderRequestState,
    onEvent: (OrderRequestEvent) -> Unit,
    onDismiss: () -> Unit
) {
    when (val status = state.status) {
        is OrderRequestStatus.Loading -> {
            AlertDialog(
                onDismissRequest = if (state.productRequest == null) onDismiss else ({ }),
                confirmButton = { },
                text = {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Procesando solicitud...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            )
        }

        is OrderRequestStatus.Error -> {
            OrderRequestErrorDialog(
                message = status.message,
                onDismiss = {
                    onEvent(OrderRequestEvent.Dismiss)
                    onDismiss()
                }
            )
        }

        is OrderRequestStatus.Success -> {
            OrderRequestSuccessDialog(
                onDismiss = {
                    onEvent(OrderRequestEvent.Dismiss)
                    onDismiss()
                }
            )
        }

        else -> {
            val product = state.productRequest
            if (product != null) {
                OrderRequestAlertDialog(
                    product = product,
                    quantity = state.quantity,
                    note = state.note,
                    onDismiss = {
                        onEvent(OrderRequestEvent.Dismiss)
                        onDismiss()
                    },
                    onQuantityChanged = { quantity ->
                        onEvent(OrderRequestEvent.QuantityChanged(quantity))
                    },
                    onNoteChanged = { note ->
                        onEvent(OrderRequestEvent.NoteChanged(note))
                    },
                    onConfirmOrder = { selectedMeetingPoint ->
                        val finalRequest = product.copy(
                            quantity = state.quantity,
                            note = state.note,
                            meetingPoint = selectedMeetingPoint
                        )
                        onEvent(OrderRequestEvent.RequestOrder(finalRequest))
                    }
                )
            }
        }
    }
}

@Composable
fun OrderRequestAlertDialog(
    product: ProductRequest,
    quantity: Int,
    note: String,
    onDismiss: () -> Unit,
    onQuantityChanged: (Int) -> Unit,
    onNoteChanged: (String) -> Unit,
    onConfirmOrder: (MeetingPoint?) -> Unit
) {
    val totalPrice = product.price * quantity
    var selectedMeetingPoint by remember { mutableStateOf(product.meetingPoint) }
    var showMapPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ShoppingBag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Solicitar Pedido",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (product.imageUrl.isNotBlank()) {
                                SubcomposeAsyncImage(
                                    model = product.imageUrl,
                                    contentDescription = product.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = product.businessName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Cantidad:", fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (quantity > 1) onQuantityChanged(quantity - 1) },
                            enabled = quantity > 1,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            )
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Disminuir")
                        }
                        Text(
                            text = "$quantity",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        IconButton(
                            onClick = { onQuantityChanged(quantity + 1) },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Aumentar")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Total estimado:", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        text = "S/ %.2f".format(totalPrice),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 19.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Selector de punto de encuentro seguro en UNMSM
                OutlinedButton(
                    onClick = { showMapPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = selectedMeetingPoint?.referenceName ?: "Elegir punto en UNMSM",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = onNoteChanged,
                    label = { Text("Nota para el emprendedor (opcional)") },
                    placeholder = { Text("Ej: Nos vemos a las 3:00 pm") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmOrder(selectedMeetingPoint) },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Enviar Solicitud")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )

    if (showMapPicker) {
        CampusMeetingPointPickerDialog(
            initialMeetingPoint = selectedMeetingPoint,
            onDismiss = { showMapPicker = false },
            onConfirm = { pickedPoint ->
                selectedMeetingPoint = pickedPoint
                showMapPicker = false
            }
        )
    }
}

@Composable
fun OrderRequestSuccessDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Aceptar")
            }
        },
        icon = {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("¡Solicitud enviada!") },
        text = {
            Text(
                "Tu solicitud fue enviada correctamente con su PIN de seguridad. " +
                        "El vendedor podrá revisarla y responderte."
            )
        }
    )
}

@Composable
fun OrderRequestErrorDialog(message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Aceptar")
            }
        },
        title = { Text("No se pudo enviar la solicitud") },
        text = { Text(message) }
    )
}
```

#### OrderRequestViewModel.kt
```kotlin
package com.market.univpe.feature.orders.ui.order_request

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.business.domain.usecases.GetPublicProductUseCase
import com.market.univpe.feature.orders.domain.models.ProductRequest
import com.market.univpe.feature.orders.domain.usecases.CreateOrderRequestUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.text.isNullOrBlank

@HiltViewModel
class OrderRequestViewModel @Inject constructor(
    private val createOrderRequestUseCase: CreateOrderRequestUseCase,
    private val getPublicProductUseCase: GetPublicProductUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _state = MutableStateFlow(OrderRequestState())
    val state: StateFlow<OrderRequestState> = _state.asStateFlow()

    init {
        val productId = savedStateHandle.get<String>("productId")
        if (productId.isNullOrBlank()) {
            _state.update { it.copy(status = OrderRequestStatus.Error("Producto no válido")) }
        } else {
            loadOrderRequest(productId)
        }
    }

    fun onEvent(event: OrderRequestEvent) {
        when (event) {
            is OrderRequestEvent.RequestOrder -> sendRequest(event.productRequest)
            is OrderRequestEvent.QuantityChanged -> _state.update { it.copy(quantity = event.quantity) }
            is OrderRequestEvent.NoteChanged -> _state.update { it.copy(note = event.note) }
            is OrderRequestEvent.Dismiss -> _state.update {
                it.copy(
                    quantity = 1,
                    note = "",
                    status = OrderRequestStatus.Idle
                )
            }
        }
    }

    private fun loadOrderRequest(productId: String) {
        viewModelScope.launch {
            _state.update {
                it.copy( status = OrderRequestStatus.Loading )
            }
            getPublicProductUseCase(productId)
                .onSuccess { product ->
                    if (product == null) {
                        _state.update {
                            it.copy(
                                status = OrderRequestStatus.Error("No se encontró el producto")
                            )
                        }
                        return@onSuccess
                    }
                    _state.update {
                        it.copy(
                            quantity = 1,
                            note = "",
                            productRequest = ProductRequest(
                                id = product.id,
                                businessId = product.businessId,
                                businessName = product.businessName,
                                name = product.name,
                                imageUrl = product.images.firstOrNull() ?: "",
                                price = product.price
                            ),
                            status = OrderRequestStatus.Idle
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            status = OrderRequestStatus.Error(error.message ?: "Error al cargar datos del producto")
                        )
                    }
                }
        }
    }

    private fun sendRequest(request: ProductRequest) {
        if (_state.value.status is OrderRequestStatus.Loading) return
        viewModelScope.launch {
            _state.update { it.copy(status = OrderRequestStatus.Loading) }
            createOrderRequestUseCase(request)
                .onSuccess {
                    _state.update {
                        it.copy(
                            quantity = 1,
                            note = "",
                            productRequest = null,
                            status = OrderRequestStatus.Success
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            status = OrderRequestStatus.Error(error.message ?: "Error al enviar la solicitud")
                        )
                    }
                }
        }
    }
}
```

#### CampusMeetingPointPickerDialog.kt
```kotlin
package com.market.univpe.feature.orders.ui.components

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polygon
import com.google.maps.android.compose.rememberCameraPositionState
import com.market.univpe.feature.orders.domain.meetup.UnmsmCampusPoints
import com.market.univpe.feature.orders.domain.models.MeetingPoint
import com.market.univpe.feature.orders.domain.utils.CampusGeofence

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CampusMeetingPointPickerDialog(
    initialMeetingPoint: MeetingPoint? = null,
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (MeetingPoint) -> Unit
) {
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
                // 1. Sugerencias rápidas del campus (estáticas)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = recommendedPoints,
                        key = { it.id }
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
```

#### OrderSafeMeetingComponents.kt
```kotlin
package com.market.univpe.feature.orders.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.market.univpe.feature.orders.domain.models.MeetingPoint
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus

@Composable
fun SafeMeetingPointCard(
    order: Order,
    isBuyer: Boolean,
    onEditMeetingPointClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val meetingPoint = order.meetingPoint
    val canEdit = if (isBuyer) {
        order.status in setOf(
            OrderStatus.PENDING,
            OrderStatus.PREPARING,
            OrderStatus.READY_FOR_PICKUP
        )
    } else {
        order.status in setOf(
            OrderStatus.PREPARING,
            OrderStatus.READY_FOR_PICKUP
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Punto de encuentro UNMSM",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (meetingPoint != null) {
                Text(
                    text = meetingPoint.referenceName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (meetingPoint.addressDetail.isNotBlank()) {
                    Text(
                        text = meetingPoint.addressDetail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            openCampusDirections(context, meetingPoint)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cómo llegar")
                    }

                    if (canEdit) {
                        OutlinedButton(
                            onClick = onEditMeetingPointClick,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditLocationAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBuyer) "Cambiar" else "Proponer otro")
                        }
                    }
                }
            } else {
                Text(
                    text = if (isBuyer) {
                        "Aún no has definido un punto de entrega dentro de Ciudad Universitaria."
                    } else {
                        "El comprador aún no ha fijado un punto de encuentro en el campus."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (canEdit) {
                    Button(
                        onClick = onEditMeetingPointClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isBuyer) "Seleccionar punto en mapa" else "Proponer punto de encuentro")
                    }
                }
            }
        }
    }
}

@Composable
fun BuyerDeliveryPinCard(
    deliveryPin: String,
    isPinVerified: Boolean,
    modifier: Modifier = Modifier
) {
    if (deliveryPin.isBlank()) return
    val clipboardManager = LocalClipboardManager.current

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPinVerified) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isPinVerified) Icons.Default.Verified else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isPinVerified) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPinVerified) {
                            "Entrega verificada con PIN"
                        } else {
                            "PIN de entrega segura"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!isPinVerified) {
                    IconButton(
                        onClick = { clipboardManager.setText(AnnotatedString(deliveryPin)) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copiar PIN",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Cajas individuales de los 4 dígitos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
            ) {
                deliveryPin.take(4).forEach { digit ->
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = digit.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Text(
                text = if (isPinVerified) {
                    "Confirmaste la recepción del producto presencialmente."
                } else {
                    "Dicta este código al vendedor únicamente cuando tengas el producto en tus manos."
                },
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun VerifyDeliveryPinDialog(
    isVerifying: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isVerifying) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Confirmar entrega con PIN",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Solicita al comprador su código de 4 dígitos para finalizar la entrega.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                BasicTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }.take(4)
                        pinInput = digitsOnly
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    decorationBox = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(4) { index ->
                                val char = pinInput.getOrNull(index)?.toString() ?: ""
                                val isFocused = pinInput.length == index
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .border(
                                            width = if (isFocused) 2.dp else 1.dp,
                                            color = if (errorMessage != null) {
                                                MaterialTheme.colorScheme.error
                                            } else if (isFocused) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = char,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmPin(pinInput) },
                enabled = !isVerifying && pinInput.length == 4
            ) {
                Text(if (isVerifying) "Verificando..." else "Validar y completar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isVerifying
            ) {
                Text("Cancelar")
            }
        }
    )
}

private fun openCampusDirections(context: android.content.Context, meetingPoint: MeetingPoint) {
    val label = Uri.encode(meetingPoint.referenceName)
    val gmmUri = Uri.parse(
        "google.navigation:q=${meetingPoint.latitude},${meetingPoint.longitude}&mode=w"
    )
    val mapIntent = Intent(Intent.ACTION_VIEW, gmmUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    if (mapIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(mapIntent)
    } else {
        val fallbackUri = Uri.parse(
            "geo:${meetingPoint.latitude},${meetingPoint.longitude}?q=${meetingPoint.latitude},${meetingPoint.longitude}($label)"
        )
        context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUri))
    }
}
```

---

## 3. CAPA DE DATOS DE ÓRDENES (`feature/orders/data/`)

### Mapeo a Room y Firestore
En la capa de datos de órdenes:
- **`MeetingPointEntity`**: Se guarda embebido en Firestore dentro de cada documento `orders/{orderId}`.
- **`MeetingPointRoomEmbedded`**: Se mapea mediante `@Embedded(prefix = "meeting_")` en `OrderRoomEntity` dentro de SQLite (Room), conteniendo los campos `meeting_latitude`, `meeting_longitude`, `meeting_referenceName`, `meeting_addressDetail`, `meeting_isWithinCampus`.

### Código Íntegro de Repositorio y Mappers

#### OrderRepositoryImpl.kt
```kotlin
package com.market.univpe.feature.orders.data.repositories

import android.content.Context
import android.net.Uri
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.market.univpe.feature.orders.data.datasources.MessageLocalDataSource
import com.market.univpe.feature.orders.data.datasources.MessageRemoteDataSource
import com.market.univpe.feature.orders.data.datasources.OrderLocalDataSource
import com.market.univpe.feature.orders.data.datasources.OrderRemoteDataSource
import com.market.univpe.feature.orders.data.models.toDomain
import com.market.univpe.feature.orders.data.models.toEntity
import com.market.univpe.feature.orders.data.models.toRoomEntity
import com.market.univpe.feature.orders.data.workers.SyncOrderWorker
import com.market.univpe.feature.orders.data.workers.SyncMessageWorker
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus
import com.market.univpe.feature.orders.domain.models.Message
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.market.univpe.feature.orders.domain.models.MeetingPoint

class OrderRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val remoteDataSource: OrderRemoteDataSource,
    private val messageRemoteDataSource: MessageRemoteDataSource,
    private val localDataSource: OrderLocalDataSource,
    private val messageLocalDataSource: MessageLocalDataSource
) : OrderRepository {

    override suspend fun getOrders(): Result<List<Order>> {
        TODO("Not yet implemented")
    }

    override suspend fun createOrder(order: Order): Result<Order> {
        return try {
            val entity = order.toEntity()
            val generatedId = remoteDataSource.createOrder(entity)
            val createdOrder = order.copy(id = generatedId, isSale = false)
            // Guardar localmente solo después de recibir el visto bueno de la nube
            localDataSource.insertOrder(createdOrder.toRoomEntity(isSynced = true))
            Result.success(createdOrder)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getOrdersByBuyer(buyerId: String): Flow<List<Order>> {
        // Sincronizar remotamente a SQLite en segundo plano si hay conexión (respetando isSynced)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                remoteDataSource.getOrdersByBuyerFlow(buyerId).collect { entities ->
                    for (entity in entities) {
                        val localEntity = localDataSource.getOrderById(entity.id)
                        if (localEntity == null || localEntity.isSynced) {
                            val roomEntity = entity.toDomain().copy(isSale = false).toRoomEntity(isSynced = true)
                            localDataSource.insertOrder(roomEntity)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        // Consultar siempre desde la base de datos local SQLite (Offline-first)
        return localDataSource.getOrdersByBuyer(buyerId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getOrdersBySeller(sellerId: String): Flow<List<Order>> {
        // Sincronizar remotamente a SQLite en segundo plano si hay conexión (respetando isSynced)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                remoteDataSource.getOrdersBySellerFlow(sellerId).collect { entities ->
                    for (entity in entities) {
                        val localEntity = localDataSource.getOrderById(entity.id)
                        if (localEntity == null || localEntity.isSynced) {
                            val roomEntity = entity.toDomain().copy(isSale = true).toRoomEntity(isSynced = true)
                            localDataSource.insertOrder(roomEntity)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        // Consultar siempre desde la base de datos local SQLite (Offline-first)
        return localDataSource.getOrdersBySeller(sellerId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
        return try {
            val localOrder = localDataSource.getOrderById(orderId)
                ?: return Result.failure(Exception("Pedido no encontrado localmente"))

            // 1. Actualizar localmente primero (Offline-First / Optimistic Update) con isSynced = false
            val updatedOrder = localOrder.copy(
                status = newStatus.name,
                updatedAt = System.currentTimeMillis(),
                isSynced = false
            )
            localDataSource.insertOrder(updatedOrder)

            // 2. Programar WorkManager para sincronizar en segundo plano cuando haya conexión
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<SyncOrderWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "sync_orders_work",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                workRequest
            )

            // 3. Retornar éxito inmediatamente a la UI
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getOrder(orderId: String): Flow<Order?> {
        return remoteDataSource.getOrderFlow(orderId).map { entity ->
            entity?.toDomain()
        }
    }

    override suspend fun getOrderById(orderId: String): Order? {
        return localDataSource.getOrderById(orderId)?.toDomain()
    }

    override suspend fun getOrderRemote(orderId: String): Result<Order?> {
        return try {
            val remoteEntity = remoteDataSource.getOrderById(orderId)
            Result.success(remoteEntity?.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getMessagesForOrder(orderId: String): Flow<List<Message>> {
        // Sincronizar mensajes en segundo plano si hay conexión (respetando isSynced)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                messageRemoteDataSource.getMessages(orderId).collect { entities ->
                    for (entity in entities) {
                        val localEntity = messageLocalDataSource.getMessageById(entity.id)
                        if (localEntity == null || localEntity.isSynced) {
                            val roomEntity = entity.toDomain().toRoomEntity(isSynced = true)
                            messageLocalDataSource.insertMessage(roomEntity)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        // Leer siempre desde SQLite local (Offline-first)
        return messageLocalDataSource.getMessagesForOrder(orderId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getAdminMessagesForOrder(orderId: String): Flow<List<Message>> {
        return messageRemoteDataSource.getMessages(orderId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun sendTextMessage(message: Message): Result<Unit> {
        return try {
            // Guardar localmente con isSynced = false
            val roomEntity = message.toRoomEntity(isSynced = false)
            messageLocalDataSource.insertMessage(roomEntity)

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<SyncMessageWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "sync_messages_work",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                workRequest
            )

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendVoiceMessage(message: Message, localAudioUri: Uri): Result<Unit> {
        return try {
            // Guardar localmente con la URI local del archivo de audio y isSynced = false
            val roomEntity = message.copy(audioUrl = localAudioUri.toString()).toRoomEntity(isSynced = false)
            messageLocalDataSource.insertMessage(roomEntity)

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<SyncMessageWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "sync_messages_work",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                workRequest
            )

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateMeetingPoint(
        orderId: String,
        meetingPoint: MeetingPoint
    ): Result<Unit> {
        return try {
            localDataSource.getOrderById(orderId)
                ?: return Result.failure(Exception("Pedido no encontrado localmente"))

            localDataSource.updateMeetingPoint(
                orderId = orderId,
                latitude = meetingPoint.latitude,
                longitude = meetingPoint.longitude,
                referenceName = meetingPoint.referenceName,
                addressDetail = meetingPoint.addressDetail,
                isWithinCampus = meetingPoint.isWithinCampus
            )

            enqueueOrderSyncWorker()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun confirmDeliveryWithPin(orderId: String): Result<Unit> {
        return try {
            localDataSource.getOrderById(orderId)
                ?: return Result.failure(Exception("Pedido no encontrado localmente"))

            localDataSource.confirmDeliveryWithPin(orderId)

            enqueueOrderSyncWorker()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun enqueueOrderSyncWorker() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<SyncOrderWorker>()
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "sync_orders_work",
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            workRequest
        )
    }
}
```

#### MeetingPointEntity.kt
```kotlin
package com.market.univpe.feature.orders.data.models

import com.google.firebase.firestore.PropertyName
import com.market.univpe.feature.orders.domain.models.MeetingPoint

data class MeetingPointEntity(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val referenceName: String = "",
    val addressDetail: String = "",
    @get:PropertyName("isWithinCampus") @set:PropertyName("isWithinCampus") @field:PropertyName("isWithinCampus")
    var isWithinCampus: Boolean = true
)

fun MeetingPoint.toEntity() = MeetingPointEntity(
    latitude = this.latitude,
    longitude = this.longitude,
    referenceName = this.referenceName,
    addressDetail = this.addressDetail,
    isWithinCampus = this.isWithinCampus
)

fun MeetingPointEntity.toDomain() = MeetingPoint(
    latitude = this.latitude,
    longitude = this.longitude,
    referenceName = this.referenceName,
    addressDetail = this.addressDetail,
    isWithinCampus = this.isWithinCampus
)
```

#### OrderEntity.kt
```kotlin
package com.market.univpe.feature.orders.data.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus

data class OrderEntity(
    @DocumentId val id: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerPhone: String = "",

    val sellerId: String = "",
    val businessId: String = "",
    val businessName: String = "",

    val productId: String = "",
    val productName: String = "",
    val productImage: String = "",
    val productPrice: Double = 0.0,

    val quantity: Int = 1,
    val totalPrice: Double = 0.0,
    val note: String = "",

    val meetingPoint: MeetingPointEntity? = null,
    val deliveryPin: String = "",
    @get:PropertyName("isPinVerified") @set:PropertyName("isPinVerified")
    var isPinVerified: Boolean = false,
    val pinVerifiedAt: Long? = null,

    val status: String = OrderStatus.PENDING.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

fun Order.toEntity() = OrderEntity(
    id = this.id,
    buyerId = this.buyerId,
    buyerName = this.buyerName,
    buyerPhone = this.buyerPhone,
    sellerId = this.sellerId,
    businessId = this.businessId,
    businessName = this.businessName,
    productId = this.productId,
    productName = this.productName,
    productImage = this.productImage,
    productPrice = this.productPrice,
    quantity = this.quantity,
    totalPrice = this.totalPrice,
    note = this.note,
    meetingPoint = this.meetingPoint?.toEntity(),
    deliveryPin = this.deliveryPin,
    isPinVerified = this.isPinVerified,
    pinVerifiedAt = this.pinVerifiedAt,
    status = this.status.name,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)

fun OrderEntity.toDomain() = Order(
    id = this.id,
    buyerId = this.buyerId,
    buyerName = this.buyerName,
    buyerPhone = this.buyerPhone,
    sellerId = this.sellerId,
    businessId = this.businessId,
    businessName = this.businessName,
    productId = this.productId,
    productName = this.productName,
    productImage = this.productImage,
    productPrice = this.productPrice,
    quantity = this.quantity,
    totalPrice = this.totalPrice,
    note = this.note,
    meetingPoint = this.meetingPoint?.toDomain(),
    deliveryPin = this.deliveryPin,
    isPinVerified = this.isPinVerified,
    pinVerifiedAt = this.pinVerifiedAt,
    status = try { OrderStatus.valueOf(this.status) } catch (_: Exception) { OrderStatus.PENDING },
    createdAt = this.createdAt,
    updatedAt = this.updatedAt
)
```

#### OrderRoomEntity.kt
```kotlin
package com.market.univpe.feature.orders.data.models

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.market.univpe.feature.orders.domain.models.MeetingPoint
import com.market.univpe.feature.orders.domain.models.Order
import com.market.univpe.feature.orders.domain.models.OrderStatus

data class MeetingPointRoomEmbedded(
    val latitude: Double,
    val longitude: Double,
    val referenceName: String,
    val addressDetail: String,
    val isWithinCampus: Boolean
)

fun MeetingPoint.toRoomEmbedded() = MeetingPointRoomEmbedded(
    latitude = this.latitude,
    longitude = this.longitude,
    referenceName = this.referenceName,
    addressDetail = this.addressDetail,
    isWithinCampus = this.isWithinCampus
)

fun MeetingPointRoomEmbedded.toDomain() = MeetingPoint(
    latitude = this.latitude,
    longitude = this.longitude,
    referenceName = this.referenceName,
    addressDetail = this.addressDetail,
    isWithinCampus = this.isWithinCampus
)

@Entity(tableName = "orders")
data class OrderRoomEntity(
    @PrimaryKey val id: String,
    val buyerId: String,
    val buyerName: String,
    val buyerPhone: String,
    val sellerId: String,
    val businessId: String,
    val businessName: String,
    val productId: String,
    val productName: String,
    val productImage: String,
    val productPrice: Double,
    val quantity: Int,
    val totalPrice: Double,
    val note: String,
    @Embedded(prefix = "meeting_")
    val meetingPoint: MeetingPointRoomEmbedded? = null,
    val deliveryPin: String = "",
    val isPinVerified: Boolean = false,
    val pinVerifiedAt: Long? = null,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isSale: Boolean,
    val isSynced: Boolean = true
)

fun Order.toRoomEntity(isSynced: Boolean = true) = OrderRoomEntity(
    id = this.id,
    buyerId = this.buyerId,
    buyerName = this.buyerName,
    buyerPhone = this.buyerPhone,
    sellerId = this.sellerId,
    businessId = this.businessId,
    businessName = this.businessName,
    productId = this.productId,
    productName = this.productName,
    productImage = this.productImage,
    productPrice = this.productPrice,
    quantity = this.quantity,
    totalPrice = this.totalPrice,
    note = this.note,
    meetingPoint = this.meetingPoint?.toRoomEmbedded(),
    deliveryPin = this.deliveryPin,
    isPinVerified = this.isPinVerified,
    pinVerifiedAt = this.pinVerifiedAt,
    status = this.status.name,
    createdAt = this.createdAt,
    updatedAt = this.updatedAt,
    isSale = this.isSale,
    isSynced = isSynced
)

fun OrderRoomEntity.toDomain() = Order(
    id = this.id,
    buyerId = this.buyerId,
    buyerName = this.buyerName,
    buyerPhone = this.buyerPhone,
    sellerId = this.sellerId,
    businessId = this.businessId,
    businessName = this.businessName,
    productId = this.productId,
    productName = this.productName,
    productImage = this.productImage,
    productPrice = this.productPrice,
    quantity = this.quantity,
    totalPrice = this.totalPrice,
    note = this.note,
    meetingPoint = this.meetingPoint?.toDomain(),
    deliveryPin = this.deliveryPin,
    isPinVerified = this.isPinVerified,
    pinVerifiedAt = this.pinVerifiedAt,
    status = try { OrderStatus.valueOf(this.status) } catch (_: Exception) { OrderStatus.PENDING },
    createdAt = this.createdAt,
    updatedAt = this.updatedAt,
    isSale = this.isSale
)
```

#### OrderRemoteDataSource.kt
```kotlin
package com.market.univpe.feature.orders.data.datasources

import com.market.univpe.feature.orders.data.models.OrderEntity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import com.market.univpe.feature.orders.data.models.MeetingPointEntity
import javax.inject.Inject

class OrderRemoteDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
){
    private val ordersCollection = firestore.collection("orders")
    private val productsCollection = firestore.collection("products")

    suspend fun createOrder(orderEntity: OrderEntity): String {
        val orderDocRef = ordersCollection.document()
        val newOrder = orderEntity.copy(id = orderDocRef.id)
        val productDocRef = productsCollection.document(orderEntity.productId)

        firestore.runTransaction { transaction ->
            val productSnapshot = transaction.get(productDocRef)
            if (!productSnapshot.exists()) {
                throw Exception("El producto no existe")
            }

            val currentAvailable = productSnapshot.getLong("stock")
            val currentReserved = productSnapshot.getLong("reservedStock") ?: 0L

            if (currentAvailable != null) {
                // Producto con stock limitado
                if (currentAvailable < orderEntity.quantity) {
                    throw Exception("Stock insuficiente o producto agotado")
                }

                val newAvailable = currentAvailable - orderEntity.quantity
                val newReserved = currentReserved + orderEntity.quantity
                val isAvailable = newAvailable > 0

                transaction.update(productDocRef, "stock", newAvailable)
                transaction.update(productDocRef, "reservedStock", newReserved)
                transaction.update(productDocRef, "isAvailable", isAvailable)
            } else {
                // Stock ilimitado o indefinido -> Servicios
                val newReserved = currentReserved + orderEntity.quantity
                transaction.update(productDocRef, "reservedStock", newReserved)
            }

            transaction.set(orderDocRef, newOrder)
            null
        }.await()

        return orderDocRef.id
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String) {
        val orderDocRef = ordersCollection.document(orderId)

        firestore.runTransaction { transaction ->
            val orderSnapshot = transaction.get(orderDocRef)
            if (!orderSnapshot.exists()) {
                throw Exception("La orden no existe")
            }

            val currentStatus = orderSnapshot.getString("status") ?: ""
            if (currentStatus == newStatus) {
                return@runTransaction null
            }

            val productId = orderSnapshot.getString("productId") ?: ""
            val quantity = (orderSnapshot.getLong("quantity") ?: 1L).toInt()

            transaction.update(
                orderDocRef,
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to System.currentTimeMillis()
                )
            )

            if (productId.isNotBlank()) {
                val productDocRef = productsCollection.document(productId)
                val productSnapshot = transaction.get(productDocRef)

                if (productSnapshot.exists()) {
                    val currentReserved = productSnapshot.getLong("reservedStock") ?: 0L
                    val currentStock = productSnapshot.getLong("stock")

                    when (newStatus) {
                        "COMPLETED" -> {
                            val newReserved = maxOf(0L, currentReserved - quantity)
                            transaction.update(productDocRef, "reservedStock", newReserved)
                        }
                        "REJECTED", "CANCELLED" -> {
                            if (currentStatus != "REJECTED" && currentStatus != "CANCELLED") {
                                val newReserved = maxOf(0L, currentReserved - quantity)
                                transaction.update(productDocRef, "reservedStock", newReserved)

                                if (currentStock != null) {
                                    val newStock = currentStock + quantity
                                    transaction.update(productDocRef, "stock", newStock)
                                    transaction.update(productDocRef, "isAvailable", true)
                                }
                            }
                        }
                    }
                }
            }
            null
        }.await()
    }

    fun getOrdersByBuyerFlow(buyerId: String): Flow<List<OrderEntity>> = callbackFlow {
        val subscription = ordersCollection
            .whereEqualTo("buyerId", buyerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val orders = snapshot.toObjects(OrderEntity::class.java)
                    trySend(orders.sortedByDescending { it.createdAt }).isSuccess
                }
            }
        awaitClose { subscription.remove() }
    }

    fun getOrdersBySellerFlow(sellerId: String): Flow<List<OrderEntity>> = callbackFlow {
        val subscription = ordersCollection
            .whereEqualTo("sellerId", sellerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val orders = snapshot.toObjects(OrderEntity::class.java)
                    trySend(orders.sortedByDescending { it.createdAt }).isSuccess
                }
            }
        awaitClose { subscription.remove() }
    }

    suspend fun getOrderById(orderId: String): OrderEntity? {
        val snapshot = ordersCollection.document(orderId).get().await()
        return snapshot.toObject(OrderEntity::class.java)
    }

    fun getOrderFlow(orderId: String): Flow<OrderEntity?> = callbackFlow {
        val subscription = ordersCollection.document(orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val order = snapshot.toObject(OrderEntity::class.java)
                    trySend(order).isSuccess
                } else {
                    trySend(null).isSuccess
                }
            }
        awaitClose { subscription.remove() }
    }

    suspend fun updateMeetingPoint(
        orderId: String,
        meetingPoint: MeetingPointEntity,
        updatedAt: Long
    ) {
        ordersCollection.document(orderId).update(
            mapOf(
                "meetingPoint" to meetingPoint,
                "updatedAt" to updatedAt
            )
        ).await()
    }

    suspend fun confirmDeliveryWithPin(
        orderId: String,
        pinVerifiedAt: Long
    ) {
        val orderDocRef = ordersCollection.document(orderId)

        firestore.runTransaction { transaction ->
            val orderSnapshot = transaction.get(orderDocRef)
            if (!orderSnapshot.exists()) {
                throw Exception("La orden no existe")
            }

            val currentStatus = orderSnapshot.getString("status") ?: ""
            val isAlreadyVerified = orderSnapshot.getBoolean("isPinVerified") ?: false

            if (currentStatus == "COMPLETED" && isAlreadyVerified) {
                return@runTransaction null
            }

            val productId = orderSnapshot.getString("productId") ?: ""
            val quantity = (orderSnapshot.getLong("quantity") ?: 1L).toInt()

            transaction.update(
                orderDocRef,
                mapOf(
                    "status" to "COMPLETED",
                    "isPinVerified" to true,
                    "pinVerifiedAt" to pinVerifiedAt,
                    "updatedAt" to pinVerifiedAt
                )
            )

            if (productId.isNotBlank() && currentStatus != "COMPLETED") {
                val productDocRef = productsCollection.document(productId)
                val productSnapshot = transaction.get(productDocRef)

                if (productSnapshot.exists()) {
                    val currentReserved = productSnapshot.getLong("reservedStock") ?: 0L
                    val newReserved = maxOf(0L, currentReserved - quantity)
                    transaction.update(productDocRef, "reservedStock", newReserved)
                }
            }
            null
        }.await()
    }
}
```

---

## 4. CREACIÓN/ADMINISTRACIÓN DE FACULTADES E INYECCIÓN DE DEPENDENCIAS (`feature/catalog/`, `feature/admin/`, `di/`)

### Gestión de Facultades
`SaveFacultyUseCase` se invoca en `FacultiesViewModel.kt`, la cual administra la lista de facultades en el catálogo dinámico desde `FacultiesScreen.kt` y `CatalogHubViewModel.kt`.

### Evaluación de Dependencias Circulares
- **Verificación**: El proyecto está configurado en un único módulo Gradle principal (`:app`).
- **Inyección de Dependencias Hilt**: Tanto `CatalogModule` como `OrderModule` instalan sus bindings en `SingletonComponent`.
- **Conclusión**: `feature/orders` puede inyectar libremente `ObserveFacultiesUseCase` o `FacultyRepository` en `OrderRequestViewModel` o `CampusMeetingPointPickerDialog` sin riesgo de dependencias circulares a nivel de Gradle ni de Hilt.

### Código Íntegro de los Archivos Clave

#### CatalogHubViewModel.kt
```kotlin
package com.market.univpe.feature.catalog.ui.catalog_hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.market.univpe.feature.catalog.domain.usecases.ObserveFacultiesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class CatalogHubState(
    val summaries: List<CatalogSummary> = defaultSummaries()
)

private fun defaultSummaries(facultiesActive: Int = 0, facultiesInactive: Int = 0) = listOf(
    CatalogSummary(CatalogKey.FACULTIES, activeCount = facultiesActive, inactiveCount = facultiesInactive),
    // TODO: se habilitan al implementar cada catálogo
    CatalogSummary(CatalogKey.REPORT_REASONS, isAvailable = false),
    CatalogSummary(CatalogKey.FAQS, isAvailable = false)
)

@HiltViewModel
class CatalogHubViewModel @Inject constructor(
    observeFacultiesUseCase: ObserveFacultiesUseCase
) : ViewModel() {

    val state: StateFlow<CatalogHubState> = observeFacultiesUseCase()
        .map { faculties ->
            CatalogHubState(
                summaries = defaultSummaries(
                    facultiesActive = faculties.count { it.isActive },
                    facultiesInactive = faculties.count { !it.isActive }
                )
            )
        }
        .catch { emit(CatalogHubState()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CatalogHubState())
}
```

#### FacultiesViewModel.kt
```kotlin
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
                        isActive = event.faculty.isActive
                    )
                )
            }

            is FacultiesEvent.FormNameChanged -> updateForm { it.copy(name = event.name, nameError = null) }
            is FacultiesEvent.FormShortNameChanged -> updateForm {
                it.copy(shortName = event.shortName, shortNameError = null)
            }
            is FacultiesEvent.FormActiveChanged -> updateForm { it.copy(isActive = event.isActive) }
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
                isActive = form.isActive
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
```

#### CatalogModule.kt
```kotlin
package com.market.univpe.feature.catalog.di

import com.market.univpe.feature.catalog.data.repositories.FacultyRepositoryImpl
import com.market.univpe.feature.catalog.domain.repositories.FacultyRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CatalogModule {

    @Binds
    @Singleton
    abstract fun bindFacultyRepository(
        impl: FacultyRepositoryImpl
    ): FacultyRepository
}
```

#### OrderModule.kt
```kotlin
package com.market.univpe.feature.orders.di

import com.market.univpe.feature.orders.data.datasources.AndroidAudioPlayer
import com.market.univpe.feature.orders.data.datasources.AndroidAudioRecorder
import com.market.univpe.feature.orders.data.repositories.OrderRepositoryImpl
import com.market.univpe.feature.orders.domain.repositories.AudioPlayer
import com.market.univpe.feature.orders.domain.repositories.AudioRecorder
import com.market.univpe.feature.orders.domain.repositories.OrderRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class OrderModule {

    @Binds
    @Singleton
    abstract fun bindOrderRepository(
        impl: OrderRepositoryImpl
    ): OrderRepository

    @Binds
    @Singleton
    abstract fun bindAudioRecorder(
        impl: AndroidAudioRecorder
    ): AudioRecorder

    @Binds
    @Singleton
    abstract fun bindAudioPlayer(
        impl: AndroidAudioPlayer
    ): AudioPlayer
}
```

---

## 5. DIAGNÓSTICO DE BRECHAS

### Comparación de Atributos: `Faculty` vs `UnmsmCampusPoints`

| Atributo / Concepto | Presente en `Faculty` / `FacultyEntity` | Presente en `UnmsmCampusPoints` / `CampusPoint` | Brecha / Acción Requerida |
| :--- | :--- | :--- | :--- |
| **Identificador (`id`)** | Sí (`String`) | Sí (`String`) | Alineados. |
| **Nombre Completo (`name`)** | Sí (`String`) | Sí (`String`) | Alineados. |
| **Nombre Corto / Sigla (`shortName`)** | Sí (`String`) | Sí (`String`) | Alineados. |
| **Estado Activo (`isActive`)** | Sí (`Boolean`) | No (Hardcodeado como siempre activo) | Añadir control activo en UI de orden. |
| **Latitud (`latitude`)** | **NO** | Sí (en `location.latitude`) | **FALTA**: Agregar `latitude: Double` a `Faculty` y `FacultyEntity`. |
| **Longitud (`longitude`)** | **NO** | Sí (en `location.longitude`) | **FALTA**: Agregar `longitude: Double` a `Faculty` y `FacultyEntity`. |
| **Categoría del Punto (`category`)** | **NO** | Sí (`CampusPointCategory`) | **FALTA**: Agregar `category: String` o `CampusPointCategory` para distinguir Facultades de Puertas/Bibliotecas/Comedores. |
| **Palabras Clave (`keywords`)** | **NO** | Sí (`facultyKeywords: List<String>`) | **FALTA (Opcional)**: `keywords: List<String>` para el matching automático con el perfil del usuario. |
| **Fechas Auditoría (`createdAt`, `updatedAt`)**| Sí (`Long`) | No | Alineados. |

### Convivencia de Puntos de Encuentro que NO son Facultades
En `UnmsmCampusPoints.kt` existen actualmente puntos esenciales para los estudiantes que **no son facultades**:
1. **Zonas Comunes / Servicios**: Biblioteca Central Pedro Zulen (`LIBRARY`), Comedor Universitario (`DINING`).
2. **Puertas de Acceso**: Puertas 1 (Av. Venezuela), Puerta 2, Puerta 3 (Av. Universitaria), Puerta 7 (Av. Amézaga), Puerta 8 (Av. Benavides) (`GATE`).

**Recomendación de Diseño**:
Al migrar a la colección de Firestore `"faculties"` (o renombrarla/extenderla funcionalmente), se debe incluir el campo `category` (ej. `"FACULTY"`, `"GATE"`, `"LIBRARY"`, `"DINING"`). De esta manera:
- Las pantallas de administración de catálogos y registro de perfil pueden filtrar solo las que tengan `category == "FACULTY"`.
- La pantalla de realizar pedidos y el selector de mapas pueden listar **todas las ubicaciones activas** (facultades, puertas, biblioteca, comedor) o filtrar por pestañas/categorías según el flujo.
