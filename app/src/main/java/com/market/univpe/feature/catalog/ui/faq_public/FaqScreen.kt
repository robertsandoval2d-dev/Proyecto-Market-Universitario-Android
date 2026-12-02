package com.market.univpe.feature.catalog.ui.faq_public

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.market.univpe.core.theme.MarketUniversitarioTheme
import com.market.univpe.feature.catalog.domain.models.Faq
import com.market.univpe.feature.catalog.ui.components.CatalogEmptyState
import com.market.univpe.feature.catalog.ui.faqs.sampleFaqs

/**
 * BOCETO: pantalla pública de Preguntas frecuentes (usuario).
 * Se abre desde Perfil → Ajustes y Soporte → "Preguntas frecuentes".
 * Solo muestra las FAQ activas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaqScreen(
    faqs: List<Faq>,
    categories: List<String>,
    selectedCategory: String?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onNavigateBack: () -> Unit,
    initiallyExpandedId: String? = null
) {
    var expandedId by remember { mutableStateOf(initiallyExpandedId) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Preguntas frecuentes",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("¿En qué podemos ayudarte?") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (categories.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { onCategorySelected(null) },
                                label = { Text("Todas") }
                            )
                        }
                        items(categories) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { onCategorySelected(category) },
                                label = { Text(category) }
                            )
                        }
                    }
                }
            }

            if (faqs.isEmpty()) {
                item {
                    CatalogEmptyState(
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        message = "No encontramos preguntas para tu búsqueda.",
                        modifier = Modifier.height(280.dp)
                    )
                }
            } else {
                items(faqs, key = { it.id }) { faq ->
                    FaqAccordionItem(
                        faq = faq,
                        expanded = expandedId == faq.id,
                        onClick = { expandedId = if (expandedId == faq.id) null else faq.id }
                    )
                }
            }
        }
    }
}

@Composable
private fun FaqAccordionItem(faq: Faq, expanded: Boolean, onClick: () -> Unit) {
    val rotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "faqArrow")

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (expanded) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = faq.question,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Contraer" else "Expandir",
                    modifier = Modifier.rotate(rotation)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Text(
                    text = faq.answer,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// PREVIEW (boceto con datos de ejemplo)
// ---------------------------------------------------------------------------------------------

@Preview(showBackground = true, name = "FAQ Usuario", heightDp = 760)
@Composable
private fun FaqScreenPreview() {
    val activeFaqs = sampleFaqs.filter { it.isActive }
    MarketUniversitarioTheme {
        FaqScreen(
            faqs = activeFaqs,
            categories = activeFaqs.map { it.category }.filter { it.isNotBlank() }.distinct().sorted(),
            selectedCategory = null,
            searchQuery = "",
            onSearchQueryChange = {},
            onCategorySelected = {},
            onNavigateBack = {},
            initiallyExpandedId = "2"
        )
    }
}
