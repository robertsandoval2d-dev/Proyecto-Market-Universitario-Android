package com.market.univpe.feature.catalog.ui.catalog_hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.market.univpe.core.theme.MarketUniversitarioTheme
import com.market.univpe.feature.catalog.ui.components.TonalIcon

data class CatalogSummary(
    val key: CatalogKey,
    val activeCount: Int = 0,
    val inactiveCount: Int = 0,
    val isAvailable: Boolean = true
)

enum class CatalogKey(
    val title: String,
    val description: String,
    val icon: ImageVector
) {
    FACULTIES(
        title = "Facultades",
        description = "Gestionar facultades en la app",
        icon = Icons.Default.School
    ),
    REPORT_REASONS(
        title = "Motivos de reporte",
        description = "Opciones para reportar un pedido",
        icon = Icons.Default.Flag
    ),
    FAQS(
        title = "Preguntas frecuentes",
        description = "Visibles en Perfil → Ajustes y Soporte",
        icon = Icons.AutoMirrored.Filled.HelpOutline
    )
}

@Composable
fun CatalogHubRoute(
    onCatalogClick: (CatalogKey) -> Unit,
    viewModel: CatalogHubViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CatalogHubScreen(summaries = state.summaries, onCatalogClick = onCatalogClick)
}

/**
 * Contenido de la pestaña "Catálogos" del panel admin.
 * No tiene TopAppBar propia: la pone AdminMainScreen.
 */
@Composable
fun CatalogHubScreen(
    summaries: List<CatalogSummary>,
    onCatalogClick: (CatalogKey) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Administra las opciones que ven los usuarios en la app :)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        items(summaries, key = { it.key.name }) { summary ->
            CatalogHubCard(summary = summary, onClick = { onCatalogClick(summary.key) })
        }
    }
}

@Composable
private fun CatalogHubCard(summary: CatalogSummary, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        enabled = summary.isAvailable,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (summary.isAvailable) 1f else 0.55f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TonalIcon(icon = summary.key.icon)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.key.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = summary.key.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (!summary.isAvailable) {
                        "Próximamente"
                    } else {
                        buildString {
                            append("${summary.activeCount} activos")
                            if (summary.inactiveCount > 0) append(" · ${summary.inactiveCount} inactivos")
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true, name = "Catálogos - Hub", heightDp = 640)
@Composable
private fun CatalogHubScreenPreview() {
    MarketUniversitarioTheme {
        CatalogHubScreen(
            summaries = listOf(
                CatalogSummary(CatalogKey.FACULTIES, activeCount = 6, inactiveCount = 1),
                CatalogSummary(CatalogKey.REPORT_REASONS, isAvailable = false),
                CatalogSummary(CatalogKey.FAQS, isAvailable = false)
            ),
            onCatalogClick = {}
        )
    }
}
