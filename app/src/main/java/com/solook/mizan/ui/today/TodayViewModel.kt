package com.solook.mizan.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solook.mizan.data.local.prefs.UserPreferencesDataStore
import com.solook.mizan.data.repository.DayEvaluationBundle
import com.solook.mizan.data.repository.MizanRepository
import com.solook.mizan.domain.catalog.SeedHabitCatalog
import com.solook.mizan.domain.engine.HijriCalendarEngine
import com.solook.mizan.domain.engine.PrayerTimesEngine
import com.solook.mizan.domain.model.AxisLayer
import com.solook.mizan.domain.model.AxisRankCatalog
import com.solook.mizan.domain.model.HabitFrequency
import com.solook.mizan.domain.model.KhushuLevel
import com.solook.mizan.domain.model.PrayerSlot
import com.solook.mizan.domain.model.PrayerTiming
import com.solook.mizan.domain.model.SpiritualAxis
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val repository: MizanRepository,
    private val prefs: UserPreferencesDataStore
) : ViewModel() {

    private val currentLogicalDateFlow = MutableStateFlow(LocalDate.now())
    private val isEditingYesterdayFlow = MutableStateFlow(false)

    private val clockTickerFlow = flow {
        while (true) {
            emit(LocalTime.now())
            delay(1000L)
        }
    }

    private val selectedDateFlow = combine(
        currentLogicalDateFlow,
        isEditingYesterdayFlow
    ) { today, editingYesterday ->
        if (editingYesterday) today.minusDays(1) else today
    }

    val uiState: StateFlow<TodayUiState> = selectedDateFlow
        .flatMapLatest { targetDate ->
            repository.observeDayBundle(targetDate)
        }
        .combine(clockTickerFlow) { bundle, nowTime ->
            mapBundleToUiState(
                bundle = bundle,
                isEditingYesterday = isEditingYesterdayFlow.value,
                nowTime = nowTime
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = TodayUiState(isLoading = true)
        )

    init {
        viewModelScope.launch {
            val logicalDate = repository.ensureInitializedAndCatchUp()
            currentLogicalDateFlow.value = logicalDate
        }
    }

    fun onEvent(event: TodayUiEvent) {
        when (event) {
            TodayUiEvent.ToggleYesterdayMode -> {
                isEditingYesterdayFlow.value = !isEditingYesterdayFlow.value
            }

            TodayUiEvent.ToggleLowEnergyMode -> {
                viewModelScope.launch {
                    val current = uiState.value.isLowEnergyMode
                    prefs.setLowEnergyMode(!current)
                    val today = currentLogicalDateFlow.value
                    repository.recalculateDateAndRippleForward(today, today)
                }
            }

            is TodayUiEvent.UpdatePrayer -> {
                viewModelScope.launch {
                    repository.upsertPrayerLog(
                        date = activeTargetDate(),
                        slot = event.slot,
                        timing = event.timing,
                        isJamaat = event.isJamaat,
                        khushu = event.khushu
                    )
                }
            }

            is TodayUiEvent.ToggleHabit -> {
                viewModelScope.launch {
                    val currentItem = uiState.value.activeHabits.firstOrNull { it.habitId == event.habitId }
                        ?: return@launch
                    val nextCount = if (currentItem.targetCount <= 1) {
                        if (currentItem.completedCount >= 1) 0 else 1
                    } else {
                        if (currentItem.completedCount >= currentItem.targetCount) 0
                        else currentItem.completedCount + 1
                    }
                    repository.toggleOrUpdateHabitLog(
                        date = activeTargetDate(),
                        habitId = event.habitId,
                        count = nextCount,
                        variant = currentItem.variant
                    )
                }
            }

            is TodayUiEvent.UpdateHabitCount -> {
                viewModelScope.launch {
                    val currentItem = uiState.value.activeHabits.firstOrNull { it.habitId == event.habitId }
                    val def = SeedHabitCatalog.getOrNull(event.habitId)
                    val maxCount = def?.targetCount ?: 1
                    val clamped = event.count.coerceIn(0, maxCount)
                    repository.toggleOrUpdateHabitLog(
                        date = activeTargetDate(),
                        habitId = event.habitId,
                        count = clamped,
                        variant = currentItem?.variant ?: def?.defaultVariant ?: com.solook.mizan.domain.model.HabitVariant.DEFAULT
                    )
                }
            }

            is TodayUiEvent.UpdateHabitVariant -> {
                viewModelScope.launch {
                    val currentItem = uiState.value.activeHabits.firstOrNull { it.habitId == event.habitId }
                    val nextCount = (currentItem?.completedCount ?: 0).coerceAtLeast(1)
                    repository.toggleOrUpdateHabitLog(
                        date = activeTargetDate(),
                        habitId = event.habitId,
                        count = nextCount,
                        variant = event.variant
                    )
                }
            }

            is TodayUiEvent.LogLeak -> {
                viewModelScope.launch {
                    repository.addLeakLog(
                        date = activeTargetDate(),
                        leakType = event.leakType,
                        note = event.note
                    )
                }
            }

            is TodayUiEvent.DeleteLeak -> {
                viewModelScope.launch {
                    repository.deleteLeakLog(
                        leakId = event.leakId,
                        date = activeTargetDate()
                    )
                }
            }

            is TodayUiEvent.SaveSubjectiveMood -> {
                viewModelScope.launch {
                    repository.saveSubjectiveMood(
                        date = activeTargetDate(),
                        peace = event.peace,
                        connection = event.connection
                    )
                }
            }
        }
    }

    private fun activeTargetDate(): LocalDate {
        val today = currentLogicalDateFlow.value
        return if (isEditingYesterdayFlow.value) today.minusDays(1) else today
    }

    private fun mapBundleToUiState(
        bundle: DayEvaluationBundle,
        isEditingYesterday: Boolean,
        nowTime: LocalTime
    ): TodayUiState {
        val settings = bundle.settings
        val eval = bundle.evaluation
        val isDiscreet = settings.isDiscreetMode

        val jalaliFa = HijriCalendarEngine.formatJalaliHeaderFa(bundle.date)
        val hijriFa = HijriCalendarEngine.gregorianToHijri(
            date = bundle.date,
            offsetDays = settings.hijriOffsetDays
        ).formatFa()

        val countdown = if (!isEditingYesterday) {
            PrayerTimesEngine.resolveCountdownStatus(bundle.prayerSchedule, nowTime)
        } else {
            null
        }

        val axisCards = SpiritualAxis.entries.map { axis ->
            val rawScore = eval.newScores[axis]
            val decayed = eval.decayedScores[axis]
            val cap = eval.activeCapacity[axis]
            val displayed = if (axis == SpiritualAxis.JINN_OFFENSE) {
                eval.displayedOffenseScore
            } else {
                rawScore
            }
            val fillPct = if (cap > 0.0) {
                ((rawScore / cap) * 100.0).roundToInt().coerceIn(0, 100)
            } else {
                if (rawScore > 0.0) 100 else 0
            }
            val residue = max(0.0, rawScore - cap)
            val prevRaw = bundle.previousSnapshot?.toScoreVector()?.get(axis) ?: 0.0
            val delta = rawScore - prevRaw

            AxisCardUi(
                axis = axis,
                titleFa = axis.displayTitle(isDiscreet),
                rawScore = rawScore,
                displayedScore = displayed,
                yesterdayDecayed = decayed,
                todayDelta = delta,
                activeCapacity = cap,
                fillPercent = fillPct,
                spiritualResidue = residue,
                rank = AxisRankCatalog.rankFor(axis, rawScore),
                isDefenseVulnerable = axis == SpiritualAxis.JINN_OFFENSE && eval.isDefenseVulnerable
            )
        }

        val prayerLogBySlot = bundle.prayerLogs.associateBy { it.slot }
        val prayerSlotsUi = PrayerSlot.entries.map { slot ->
            val log = prayerLogBySlot[slot]
            val adhan = bundle.prayerSchedule.adhanTimeFor(slot)
            val virtEnd = bundle.prayerSchedule.virtuousWindows[slot]?.second ?: adhan
            PrayerSlotUi(
                slot = slot,
                titleFa = slot.titleFa,
                adhanTimeFa = PrayerTimesEngine.formatLocalTimeFa(adhan),
                virtuousEndFa = PrayerTimesEngine.formatLocalTimeFa(virtEnd),
                timing = log?.timing ?: PrayerTiming.UNLOGGED,
                isJamaat = log?.isJamaat ?: false,
                khushu = log?.khushu ?: KhushuLevel.NORMAL
            )
        }

        val logByHabitId = bundle.habitLogs.associateBy { it.habitId }
        val activeHabitsUi = bundle.habitConfigs
            .filter { it.isEnabled && it.habitId != SeedHabitCatalog.DAILY_PRAYERS_ID }
            .sortedBy { it.sortOrder }
            .mapNotNull { cfg ->
                val def = SeedHabitCatalog.getOrNull(cfg.habitId) ?: return@mapNotNull null
                val log = logByHabitId[cfg.habitId]
                val dimmed = settings.isLowEnergyMode &&
                    def.frequency != HabitFrequency.BOOSTER &&
                    def.id != SeedHabitCatalog.ISTIGHFAR_SALAWAT_ID
                HabitChecklistItemUi(
                    habitId = def.id,
                    titleFa = def.displayTitle(isDiscreet),
                    frequency = def.frequency,
                    completedCount = log?.completedCount ?: 0,
                    targetCount = def.targetCount,
                    variant = log?.variant ?: def.defaultVariant,
                    currentStreak = bundle.effectiveStreaks[def.id] ?: 0,
                    isChehellehActive = cfg.isChehellehGoalActive,
                    isDimmedInLowEnergy = dimmed
                )
            }

        return TodayUiState(
            selectedDate = bundle.date,
            isEditingYesterday = isEditingYesterday,
            jalaliDateFa = jalaliFa,
            hijriDateFa = hijriFa,
            cityNameFa = bundle.city.nameFa,
            goldenDayTier = bundle.goldenDayTier,
            isLowEnergyMode = settings.isLowEnergyMode,
            isDiscreetMode = isDiscreet,
            foundationMultiplier = eval.foundationMultiplier,
            isBrakeActive = bundle.isBrakeActive,
            activeCombos = eval.triggeredCombos,
            activeVirtuousPrayerTitle = countdown?.activeVirtuousTitleFa,
            virtuousCountdownText = countdown?.countdownTextFa
                ?: "در حال ویرایش ثبت‌های دیروز ($jalaliFa)",
            nextAdhanLabel = countdown?.nextAdhanLabelFa
                ?: "تغییرات دیروز به‌صورت خودکار روی امتیاز امروز اعمال می‌شوند",
            ascentAxes = axisCards.filter { it.axis.layer == AxisLayer.ASCENT },
            fortressAxes = axisCards.filter { it.axis.layer == AxisLayer.FORTRESS },
            prayerSlots = prayerSlotsUi,
            activeHabits = activeHabitsUi,
            todayLeaks = bundle.leakLogs,
            subjectivePeace = bundle.subjectiveMood?.peaceFeeling,
            subjectiveConnection = bundle.subjectiveMood?.connectionFeeling,
            isLoading = false
        )
    }
}
