package com.market.univpe.feature.catalog.ui.report_reasons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.market.univpe.core.theme.MarketUniversitarioTheme
import com.market.univpe.feature.catalog.domain.models.ReportReason
import com.market.univpe.feature.catalog.ui.components.ActiveSwitchRow
import com.market.univpe.feature.catalog.ui.components.CatalogDetailScaffold
import com.market.univpe.feature.catalog.ui.components.CatalogEmptyState
import com.market.univpe.feature.catalog.ui.components.CatalogFormDialog
import com.market.univpe.feature.catalog.ui.components.CatalogItemCard
import com.market.univpe.feature.catalog.ui.components.CatalogListHeader
import com.market.univpe.feature.catalog.ui.components.CatalogStatusFilter
import com.market.univpe.feature.catalog.ui.components.TonalIcon


@Composable
fun ReportReasonsScreen(
    reasons: List<ReportReason>,
    searchQuery: String,
    selectedFilter: CatalogStatusFilter,
    totalCount: Int,
    activeCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (CatalogStatusFilter) -> Unit,
    onAddClick: () -> Unit,
    onReasonClick: (ReportReason) -> Unit,
    onToggleActive: (ReportReason, Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    onLoadDefaultsClick: () -> Unit = {}
) {
    CatalogDetailScaffold(
        title = "Motivos de reporte",
        fabText = "Nuevo motivo",
        onNavigateBack = onNavigateBack,
        onAddClick = onAddClick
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
                searchPlaceholder = "Buscar motivo",
                selectedFilter = selectedFilter,
                onFilterChange = onFilterChange,
                totalCount = totalCount,
                activeCount = activeCount,
                modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
            )

            when {
                totalCount == 0 -> CatalogEmptyState(
                    icon = Icons.Default.Flag,
                    message = "Aún no hay motivos de reporte registrados.",
                    actionText = "Cargar motivos por defecto",
                    onActionClick = onLoadDefaultsClick
                )

                reasons.isEmpty() -> CatalogEmptyState(
                    icon = Icons.Default.Flag,
                    message = "No hay motivos que coincidan con la búsqueda."
                )

                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(reasons, key = { it.id }) { reason ->
                        CatalogItemCard(
                            title = reason.name,
                            subtitle = reason.description,
                            isActive = reason.isActive,
                            onClick = { onReasonClick(reason) },
                            onToggleActive = { onToggleActive(reason, it) },
                            leading = { TonalIcon(icon = Icons.Default.Flag) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * BOCETO: diálogo crear / editar motivo de reporte.
 */
@Composable
fun ReportReasonFormDialog(
    isEditing: Boolean,
    name: String,
    description: String,
    isActive: Boolean,
    nameError: String?,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    isSaving: Boolean = false
) {
    CatalogFormDialog(
        title = if (isEditing) "Editar motivo" else "Nuevo motivo",
        onDismiss = onDismiss,
        onConfirm = onConfirm,
        confirmEnabled = name.isNotBlank(),
        isSaving = isSaving
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= ReportReason.NAME_MAX_LENGTH) onNameChange(it) },
            label = { Text("Motivo") },
            placeholder = { Text("Producto defectuoso o dañado") },
            isError = nameError != null,
            supportingText = { nameError?.let { Text(it) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = description,
            onValueChange = { if (it.length <= ReportReason.DESCRIPTION_MAX_LENGTH) onDescriptionChange(it) },
            label = { Text("Descripción (opcional)") },
            placeholder = { Text("Ayuda al estudiante a elegir el motivo correcto") },
            supportingText = { Text("${description.length}/${ReportReason.DESCRIPTION_MAX_LENGTH}") },
            minLines = 2,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )

        ActiveSwitchRow(
            isActive = isActive,
            onActiveChange = onActiveChange,
            helperText = "Si está inactivo no aparece al reportar, " +
                "pero los reportes existentes lo conservan."
        )
    }
}

// ---------------------------------------------------------------------------------------------
// PREVIEWS (boceto con datos de ejemplo)
// ---------------------------------------------------------------------------------------------

private val sampleReasons = listOf(
    ReportReason("1", "Producto defectuoso o dañado", "El producto llegó roto o no funciona"),
    ReportReason("2", "No corresponde a la descripción", "Fotos o detalles distintos a lo recibido"),
    ReportReason("3", "Estafa o fraude", "Pagué y no recibí nada / cobro indebido"),
    ReportReason("4", "Vendedor no contesta / No se presentó", ""),
    ReportReason("5", "Artículo prohibido o inapropiado", ""),
    ReportReason("6", "Comportamiento ofensivo o ilícito", "", isActive = false),
    ReportReason("7", "Otro motivo", "")
)

@Preview(showBackground = true, name = "Motivos - Lista", heightDp = 760)
@Composable
private fun ReportReasonsScreenPreview() {
    MarketUniversitarioTheme {
        ReportReasonsScreen(
            reasons = sampleReasons,
            searchQuery = "",
            selectedFilter = CatalogStatusFilter.ALL,
            totalCount = sampleReasons.size,
            activeCount = sampleReasons.count { it.isActive },
            onSearchQueryChange = {},
            onFilterChange = {},
            onAddClick = {},
            onReasonClick = {},
            onToggleActive = { _, _ -> },
            onNavigateBack = {}
        )
    }
}

@Preview(showBackground = true, name = "Motivos - Diálogo")
@Composable
private fun ReportReasonFormDialogPreview() {
    MarketUniversitarioTheme {
        ReportReasonFormDialog(
            isEditing = false,
            name = "Producto defectuoso o dañado",
            description = "El producto llegó roto o no funciona",
            isActive = true,
            nameError = null,
            onNameChange = {},
            onDescriptionChange = {},
            onActiveChange = {},
            onDismiss = {},
            onConfirm = {}
        )
    }
}
