package com.solook.mizan.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solook.mizan.data.local.db.MizanConverters
import com.solook.mizan.data.repository.MizanRepository
import com.solook.mizan.domain.catalog.SeedHabitCatalog
import com.solook.mizan.domain.engine.SixAxisMathEngine
import com.solook.mizan.domain.model.AxisVector
import com.solook.mizan.domain.model.HabitDefinition
import com.solook.mizan.domain.model.HabitFrequency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class LibraryHabitItemUi(
    val definition: HabitDefinition,
    val isEnabled: Boolean,
    val isChehellehGoalActive: Boolean,
    val currentStreak: Int
)

data class LibraryUiState(
    val selectedFilter: HabitFrequency? = null,
    val isDiscreetMode: Boolean = false,
    val items: List<LibraryHabitItemUi> = emptyList(),
    val totalActiveCapacity: AxisVector = AxisVector.ZERO
)

sealed interface LibraryUiEvent {
    data class SelectFilter(val filter: HabitFrequency?) : LibraryUiEvent
    data class ToggleHabitEnabled(val habitId: String, val enabled: Boolean) : LibraryUiEvent
    data class ToggleChehellehGoal(val habitId: String, val active: Boolean) : LibraryUiEvent
}

class LibraryViewModel(
    private val repository: MizanRepository
) : ViewModel() {

    private val selectedFilterFlow = MutableStateFlow<HabitFrequency?>(null)

    private val recentSnapshotsFlow = repository.observeSnapshotsRange(
        fromDate = LocalDate.now().minusDays(7),
        toDate = LocalDate.now().plusDays(1)
    )

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.observeHabitConfigs(),
        recentSnapshotsFlow,
        repository.settingsFlow,
        selectedFilterFlow
    ) { configs, snapshots, settings, filter ->
        val configById = configs.associateBy { it.habitId }
        val latestStreaks = snapshots
            .lastOrNull()
            ?.let { MizanConverters.decodeIntMap(it.streaksJson) }
            .orEmpty()

        val enabledSet = configs.filter { it.isEnabled }.map { it.habitId }.toSet()
        val totalCap = SixAxisMathEngine.computeActiveCapacity(
            enabledHabits = enabledSet,
            completedBoosters = emptySet()
        )

        val allItems = SeedHabitCatalog.allHabits
            .filter { filter == null || it.frequency == filter }
            .map { def ->
                val cfg = configById[def.id]
                LibraryHabitItemUi(
                    definition = def,
                    isEnabled = cfg?.isEnabled ?: def.defaultEnabled,
                    isChehellehGoalActive = cfg?.isChehellehGoalActive ?: false,
                    currentStreak = latestStreaks[def.id] ?: 0
                )
            }

        LibraryUiState(
            selectedFilter = filter,
            isDiscreetMode = settings.isDiscreetMode,
            items = allItems,
            totalActiveCapacity = totalCap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = LibraryUiState()
    )

    fun onEvent(event: LibraryUiEvent) {
        when (event) {
            is LibraryUiEvent.SelectFilter -> {
                selectedFilterFlow.value = event.filter
            }

            is LibraryUiEvent.ToggleHabitEnabled -> {
                viewModelScope.launch {
                    repository.setHabitEnabled(event.habitId, event.enabled)
                }
            }

            is LibraryUiEvent.ToggleChehellehGoal -> {
                viewModelScope.launch {
                    val today = repository.resolveCurrentLogicalDateNow()
                    repository.setChehellehGoal(
                        habitId = event.habitId,
                        active = event.active,
                        startDate = if (event.active) today else null
                    )
                }
            }
        }
    }
}
