package com.solook.mizan.ui.tools.tasbih

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solook.mizan.data.local.prefs.UserPreferencesDataStore
import com.solook.mizan.data.repository.MizanRepository
import com.solook.mizan.domain.catalog.SeedHabitCatalog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class TasbihHapticType {
    NORMAL_TAP,
    PHASE_CHANGE,
    CYCLE_COMPLETE
}

data class TasbihUiState(
    val isZahraMode: Boolean = true,
    val phase: Int = 0, // 0=الله‌اکبر (34), 1=الحمدلله (33), 2=سبحان‌الله (33)
    val count: Int = 0,
    val freeTarget: Int = 100,
    val todayZahraCompletedSets: Int = 0,
    val justCompletedMessage: String? = null
) {
    val currentDhikrTitleFa: String
        get() = if (isZahraMode) {
            when (phase) {
                0 -> "اَللّٰهُ اَکْبَر"
                1 -> "اَلْحَمْدُ لِلّٰه"
                else -> "سُبْحٰانَ اللّٰه"
            }
        } else {
            "ذکر آزاد / استغفار و صلوات"
        }

    val currentPhaseTarget: Int
        get() = if (isZahraMode) {
            if (phase == 0) 34 else 33
        } else {
            freeTarget
        }

    val totalZahraProgressCount: Int
        get() = when (phase) {
            0 -> count
            1 -> 34 + count
            else -> 67 + count
        }

    val progressFraction: Float
        get() {
            val target = currentPhaseTarget.coerceAtLeast(1)
            return (count.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        }
}

sealed interface TasbihUiEvent {
    data object TapCounter : TasbihUiEvent
    data object ResetCounter : TasbihUiEvent
    data class SetZahraMode(val enabled: Boolean) : TasbihUiEvent
    data class SetFreeTarget(val target: Int) : TasbihUiEvent
    data object ClearCompletedMessage : TasbihUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class TasbihViewModel(
    private val repository: MizanRepository,
    private val prefs: UserPreferencesDataStore
) : ViewModel() {

    private val currentLogicalDateFlow = MutableStateFlow(LocalDate.now())
    private val completedMessageFlow = MutableStateFlow<String?>(null)

    private val _hapticEvents = MutableSharedFlow<TasbihHapticType>(extraBufferCapacity = 4)
    val hapticEvents: SharedFlow<TasbihHapticType> = _hapticEvents.asSharedFlow()

    private val todayTasbihatSetsFlow = currentLogicalDateFlow.flatMapLatest { date ->
        repository.observeDayBundle(date)
    }

    val uiState: StateFlow<TasbihUiState> = combine(
        prefs.settingsFlow,
        todayTasbihatSetsFlow,
        completedMessageFlow
    ) { settings, bundle, message ->
        val tasbihatCount = bundle.habitLogs
            .firstOrNull { it.habitId == SeedHabitCatalog.TASBIHAT_ZAHRA_ID }
            ?.completedCount ?: 0

        TasbihUiState(
            isZahraMode = settings.tasbihIsZahraMode,
            phase = settings.tasbihPhase,
            count = settings.tasbihCount,
            freeTarget = settings.tasbihFreeTarget,
            todayZahraCompletedSets = tasbihatCount,
            justCompletedMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TasbihUiState()
    )

    init {
        viewModelScope.launch {
            currentLogicalDateFlow.value = repository.resolveCurrentLogicalDateNow()
        }
    }

    fun onEvent(event: TasbihUiEvent) {
        when (event) {
            TasbihUiEvent.TapCounter -> handleTap()
            TasbihUiEvent.ResetCounter -> {
                viewModelScope.launch {
                    val s = uiState.value
                    prefs.saveTasbihState(
                        isZahraMode = s.isZahraMode,
                        phase = 0,
                        count = 0,
                        freeTarget = s.freeTarget
                    )
                    completedMessageFlow.value = null
                }
            }

            is TasbihUiEvent.SetZahraMode -> {
                viewModelScope.launch {
                    val s = uiState.value
                    prefs.saveTasbihState(
                        isZahraMode = event.enabled,
                        phase = 0,
                        count = 0,
                        freeTarget = s.freeTarget
                    )
                    completedMessageFlow.value = null
                }
            }

            is TasbihUiEvent.SetFreeTarget -> {
                viewModelScope.launch {
                    val s = uiState.value
                    prefs.saveTasbihState(
                        isZahraMode = false,
                        phase = 0,
                        count = 0,
                        freeTarget = event.target.coerceIn(10, 1000)
                    )
                    completedMessageFlow.value = null
                }
            }

            TasbihUiEvent.ClearCompletedMessage -> {
                completedMessageFlow.value = null
            }
        }
    }

    private fun handleTap() {
        viewModelScope.launch {
            val s = uiState.value
            val today = repository.resolveCurrentLogicalDateNow()
            currentLogicalDateFlow.value = today

            if (s.isZahraMode) {
                val target = if (s.phase == 0) 34 else 33
                val nextCount = s.count + 1
                if (nextCount < target) {
                    _hapticEvents.tryEmit(TasbihHapticType.NORMAL_TAP)
                    prefs.saveTasbihState(
                        isZahraMode = true,
                        phase = s.phase,
                        count = nextCount,
                        freeTarget = s.freeTarget
                    )
                } else if (s.phase < 2) {
                    // Phase transitions: 34 -> phase 1 (Alhamdulillah), 33 -> phase 2 (SubhanAllah)
                    _hapticEvents.tryEmit(TasbihHapticType.PHASE_CHANGE)
                    prefs.saveTasbihState(
                        isZahraMode = true,
                        phase = s.phase + 1,
                        count = 0,
                        freeTarget = s.freeTarget
                    )
                } else {
                    // Full 100-count Tasbihat Hazrat Zahra completed
                    _hapticEvents.tryEmit(TasbihHapticType.CYCLE_COMPLETE)
                    prefs.saveTasbihState(
                        isZahraMode = true,
                        phase = 0,
                        count = 0,
                        freeTarget = s.freeTarget
                    )
                    repository.incrementTasbihatFromCounter(today)
                    completedMessageFlow.value = "تسبیحات حضرت زهرا(س) کامل شد و به‌صورت خودکار در داشبورد امروز ثبت گردید."
                }
            } else {
                val nextCount = s.count + 1
                if (nextCount < s.freeTarget) {
                    _hapticEvents.tryEmit(TasbihHapticType.NORMAL_TAP)
                    prefs.saveTasbihState(
                        isZahraMode = false,
                        phase = 0,
                        count = nextCount,
                        freeTarget = s.freeTarget
                    )
                } else {
                    _hapticEvents.tryEmit(TasbihHapticType.CYCLE_COMPLETE)
                    prefs.saveTasbihState(
                        isZahraMode = false,
                        phase = 0,
                        count = 0,
                        freeTarget = s.freeTarget
                    )
                    if (s.freeTarget >= 100) {
                        repository.markIstighfarFromCounter(today)
                        completedMessageFlow.value = "دوره ذکر آزاد تکمیل شد و «استغفار و صلوات ۱۰۰تایی» امروز به‌صورت خودکار تیک خورد."
                    } else {
                        completedMessageFlow.value = "دوره ذکر با موفقیت تکمیل شد."
                    }
                }
            }
        }
    }
}
