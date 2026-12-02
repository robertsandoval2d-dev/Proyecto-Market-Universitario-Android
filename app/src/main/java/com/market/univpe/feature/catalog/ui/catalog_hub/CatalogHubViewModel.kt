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
