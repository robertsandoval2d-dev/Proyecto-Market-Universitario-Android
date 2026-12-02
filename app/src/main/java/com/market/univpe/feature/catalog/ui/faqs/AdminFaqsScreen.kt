package com.market.univpe.feature.catalog.ui.faqs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.market.univpe.core.theme.MarketUniversitarioTheme
import com.market.univpe.feature.catalog.domain.models.Faq
import com.market.univpe.feature.catalog.ui.components.ActiveSwitchRow
import com.market.univpe.feature.catalog.ui.components.CatalogDetailScaffold
import com.market.univpe.feature.catalog.ui.components.CatalogEmptyState
import com.market.univpe.feature.catalog.ui.components.CatalogFormDialog
import com.market.univpe.feature.catalog.ui.components.CatalogItemCard
import com.market.univpe.feature.catalog.ui.components.CatalogListHeader
import com.market.univpe.feature.catalog.ui.components.CatalogStatusFilter

/**
 * BOCETO: pantalla de Preguntas frecuentes (admin).
 */
@Composable
fun AdminFaqsScreen(
    faqs: List<Faq>,
    searchQuery: String,
    selectedFilter: CatalogStatusFilter,
    totalCount: Int,
    activeCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (CatalogStatusFilter) -> Unit,
    onAddClick: () -> Unit,
    onFaqClick: (Faq) -> Unit,
    onToggleActive: (Faq, Boolean) -> Unit,
    onNavigateBack: () -> Unit
) {
    CatalogDetailScaffold(
        title = "Preguntas frecuentes",
        fabText = "Nueva pregunta",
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
                searchPlaceholder = "Buscar pregunta o respuesta",
                selectedFilter = selectedFilter,
                onFilterChange = onFilterChange,
                totalCount = totalCount,
                activeCount = activeCount,
                modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
            )

            when {
                totalCount == 0 -> CatalogEmptyState(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    message = "Aún no hay preguntas frecuentes.\nCrea la primera con el botón \"Nueva pregunta\"."
                )

                faqs.isEmpty() -> CatalogEmptyState(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    message = "No hay preguntas que coincidan con la búsqueda."
                )

                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(faqs, key = { it.id }) { faq ->
                        CatalogItemCard(
                            title = faq.question,
                            subtitle = faq.answer,
                            tag = faq.category.ifBlank { null },
                            isActive = faq.isActive,
                            onClick = { onFaqClick(faq) },
                            onToggleActive = { onToggleActive(faq, it) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * BOCETO: diálogo crear / editar pregunta frecuente.
 * La categoría es texto libre, con chips de sugerencia de las categorías ya usadas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FaqFormDialog(
    isEditing: Boolean,
    question: String,
    answer: String,
    category: String,
    existingCategories: List<String>,
    isActive: Boolean,
    questionError: String?,
    answerError: String?,
    onQuestionChange: (String) -> Unit,
    onAnswerChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    isSaving: Boolean = false
) {
    CatalogFormDialog(
        title = if (isEditing) "Editar pregunta" else "Nueva pregunta",
        onDismiss = onDismiss,
        onConfirm = onConfirm,
        confirmEnabled = question.isNotBlank() && answer.isNotBlank(),
        isSaving = isSaving
    ) {
        OutlinedTextField(
            value = question,
            onValueChange = { if (it.length <= Faq.QUESTION_MAX_LENGTH) onQuestionChange(it) },
            label = { Text("Pregunta") },
            placeholder = { Text("¿Cómo creo mi negocio?") },
            isError = questionError != null,
            supportingText = { questionError?.let { Text(it) } },
            maxLines = 3,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = answer,
            onValueChange = { if (it.length <= Faq.ANSWER_MAX_LENGTH) onAnswerChange(it) },
            label = { Text("Respuesta") },
            isError = answerError != null,
            supportingText = {
                Text(answerError ?: "${answer.length}/${Faq.ANSWER_MAX_LENGTH}")
            },
            minLines = 3,
            maxLines = 6,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = category,
            onValueChange = onCategoryChange,
            label = { Text("Categoría (opcional)") },
            placeholder = { Text("Pedidos") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (existingCategories.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                existingCategories.forEach { existing ->
                    SuggestionChip(
                        onClick = { onCategoryChange(existing) },
                        label = { Text(existing, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        ActiveSwitchRow(
            isActive = isActive,
            onActiveChange = onActiveChange,
            helperText = "Si está inactiva no se muestra a los usuarios."
        )
    }
}

// ---------------------------------------------------------------------------------------------
// PREVIEWS (boceto con datos de ejemplo)
// ---------------------------------------------------------------------------------------------

internal val sampleFaqs = listOf(
    Faq(
        id = "1",
        question = "¿Cómo creo mi negocio en la app?",
        answer = "Ve a la pestaña Negocio y completa los datos de tu emprendimiento. " +
            "Una vez activado podrás publicar productos y servicios.",
        category = "Negocios"
    ),
    Faq(
        id = "2",
        question = "¿Cómo se realiza el pago de un pedido?",
        answer = "El pago se coordina directamente con el vendedor por el chat del pedido. " +
            "Te recomendamos acordar un punto de entrega dentro del campus.",
        category = "Pedidos"
    ),
    Faq(
        id = "3",
        question = "¿Qué hago si tengo un problema con un pedido?",
        answer = "Desde el detalle del pedido puedes reportarlo. Un administrador revisará tu caso " +
            "y podrá contactarte por el chat.",
        category = "Pedidos"
    ),
    Faq(
        id = "4",
        question = "¿Por qué mi cuenta fue suspendida?",
        answer = "Las cuentas se suspenden cuando se incumplen los términos de uso. " +
            "Revisa el motivo en el aviso que aparece al iniciar sesión.",
        category = "Cuenta"
    ),
    Faq(
        id = "5",
        question = "¿Puedo vender si no soy de San Marcos?",
        answer = "Por ahora la app es exclusiva para estudiantes con correo institucional.",
        category = "Cuenta",
        isActive = false
    )
)

@Preview(showBackground = true, name = "FAQ Admin - Lista", heightDp = 760)
@Composable
private fun AdminFaqsScreenPreview() {
    MarketUniversitarioTheme {
        AdminFaqsScreen(
            faqs = sampleFaqs,
            searchQuery = "",
            selectedFilter = CatalogStatusFilter.ALL,
            totalCount = sampleFaqs.size,
            activeCount = sampleFaqs.count { it.isActive },
            onSearchQueryChange = {},
            onFilterChange = {},
            onAddClick = {},
            onFaqClick = {},
            onToggleActive = { _, _ -> },
            onNavigateBack = {}
        )
    }
}

@Preview(showBackground = true, name = "FAQ Admin - Diálogo")
@Composable
private fun FaqFormDialogPreview() {
    MarketUniversitarioTheme {
        FaqFormDialog(
            isEditing = false,
            question = "¿Cómo se realiza el pago de un pedido?",
            answer = "El pago se coordina directamente con el vendedor por el chat del pedido.",
            category = "Pedidos",
            existingCategories = listOf("Cuenta", "Negocios", "Pedidos"),
            isActive = true,
            questionError = null,
            answerError = null,
            onQuestionChange = {},
            onAnswerChange = {},
            onCategoryChange = {},
            onActiveChange = {},
            onDismiss = {},
            onConfirm = {}
        )
    }
}
