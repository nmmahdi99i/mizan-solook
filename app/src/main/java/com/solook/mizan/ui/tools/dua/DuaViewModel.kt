package com.solook.mizan.ui.tools.dua

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solook.mizan.data.local.assets.DuaItemDto
import com.solook.mizan.data.local.assets.OfflineAssetsLoader
import com.solook.mizan.data.local.prefs.UserPreferencesDataStore
import com.solook.mizan.data.repository.MizanRepository
import com.solook.mizan.domain.catalog.SeedHabitCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DuaUiState(
    val duas: List<DuaItemDto> = emptyList(),
    val selectedDua: DuaItemDto? = null,
    val fontSizeSp: Int = 22,
    val nightContrast: Boolean = false,
    val showPersianTranslation: Boolean = true,
    val statusMessage: String? = null
)

sealed interface DuaUiEvent {
    data class SelectDua(val duaId: String) : DuaUiEvent
    data class ChangeFontSize(val sizeSp: Int) : DuaUiEvent
    data object ToggleNightContrast : DuaUiEvent
    data object ToggleTranslation : DuaUiEvent
    data class MarkLinkedHabitDone(val habitId: String) : DuaUiEvent
    data object ClearStatusMessage : DuaUiEvent
}

class DuaViewModel(
    private val assetsLoader: OfflineAssetsLoader,
    private val repository: MizanRepository,
    private val prefs: UserPreferencesDataStore
) : ViewModel() {

    private val allDuas: List<DuaItemDto> = assetsLoader.loadDuas()
    private val selectedDuaIdFlow = MutableStateFlow<String?>(null)
    private val showTranslationFlow = MutableStateFlow(true)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DuaUiState> = combine(
        prefs.settingsFlow,
        selectedDuaIdFlow,
        showTranslationFlow,
        statusMessageFlow
    ) { settings, selectedId, showTranslation, status ->
        val selected = selectedId?.let { id -> allDuas.firstOrNull { it.id == id } }
        DuaUiState(
            duas = allDuas,
            selectedDua = selected,
            fontSizeSp = settings.duaFontSizeSp,
            nightContrast = settings.duaNightContrast,
            showPersianTranslation = showTranslation,
            statusMessage = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DuaUiState(duas = allDuas)
    )

    fun onEvent(event: DuaUiEvent) {
        when (event) {
            is DuaUiEvent.SelectDua -> {
                selectedDuaIdFlow.value = event.duaId
            }

            is DuaUiEvent.ChangeFontSize -> {
                viewModelScope.launch {
                    prefs.setDuaFontSize(event.sizeSp)
                }
            }

            DuaUiEvent.ToggleNightContrast -> {
                viewModelScope.launch {
                    prefs.setDuaNightContrast(!uiState.value.nightContrast)
                }
            }

            DuaUiEvent.ToggleTranslation -> {
                showTranslationFlow.value = !showTranslationFlow.value
            }

            is DuaUiEvent.MarkLinkedHabitDone -> {
                viewModelScope.launch {
                    val today = repository.resolveCurrentLogicalDateNow()
                    val def = SeedHabitCatalog.getOrNull(event.habitId)
                    if (event.habitId == SeedHabitCatalog.TASBIHAT_ZAHRA_ID) {
                        repository.incrementTasbihatFromCounter(today)
                    } else {
                        repository.toggleOrUpdateHabitLog(
                            date = today,
                            habitId = event.habitId,
                            count = def?.targetCount ?: 1,
                            variant = def?.defaultVariant ?: com.solook.mizan.domain.model.HabitVariant.DEFAULT
                        )
                    }
                    statusMessageFlow.value = "این عمل با موفقیت در داشبورد امروز ثبت شد."
                }
            }

            DuaUiEvent.ClearStatusMessage -> {
                statusMessageFlow.value = null
            }
        }
    }
}
