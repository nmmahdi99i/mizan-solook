package com.solook.mizan.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solook.mizan.data.local.db.MizanConverters
import com.solook.mizan.data.repository.MizanRepository
import com.solook.mizan.domain.catalog.SeedHabitCatalog
import com.solook.mizan.domain.engine.HijriCalendarEngine
import com.solook.mizan.domain.engine.InsightDayRecord
import com.solook.mizan.domain.engine.InsightHabitStreak
import com.solook.mizan.domain.engine.OfflineInsightsEngine
import com.solook.mizan.domain.model.HabitFrequency
import com.solook.mizan.domain.model.SpiritualAxis
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(
    private val repository: MizanRepository
) : ViewModel() {

    private val selectedRangeFlow = MutableStateFlow(AnalyticsRange.DAYS_30)
    private val selectedAxesFlow = MutableStateFlow(
        setOf(
            SpiritualAxis.PEACE,
            SpiritualAxis.CONNECTION,
            SpiritualAxis.JINN_DEFENSE
        )
    )
    private val showMoodOverlayFlow = MutableStateFlow(true)
    private val anchorDateFlow = MutableStateFlow(LocalDate.now())

    private val rangeDataFlow = combine(
        anchorDateFlow,
        selectedRangeFlow
    ) { anchor, range ->
        val fromDate = anchor.minusDays((range.days - 1).toLong())
        fromDate to anchor
    }.flatMapLatest { (fromDate, toDate) ->
        combine(
            repository.observeSnapshotsRange(fromDate, toDate),
            repository.observeMoodsRange(fromDate, toDate),
            repository.observeHabitConfigs(),
            repository.settingsFlow
        ) { snapshots, moods, configs, settings ->
            RangeBundle(
                snapshots = snapshots,
                moods = moods,
                configs = configs,
                isDiscreet = settings.isDiscreetMode
            )
        }
    }

    val uiState: StateFlow<AnalyticsUiState> = combine(
        rangeDataFlow,
        selectedRangeFlow,
        selectedAxesFlow,
        showMoodOverlayFlow
    ) { bundle, range, selectedAxes, showMoodOverlay ->
        val moodsByDate = bundle.moods.associateBy { it.logicalDate }

        val chartPoints = bundle.snapshots.mapNotNull { snap ->
            val date = runCatching { LocalDate.parse(snap.logicalDate) }.getOrNull()
                ?: return@mapNotNull null
            val mood = moodsByDate[snap.logicalDate]
            ChartDayPoint(
                date = date,
                labelFa = HijriCalendarEngine.gregorianToJalali(date).formatShortFa(),
                scores = snap.toScoreVector(),
                capacities = snap.toCapacityVector(),
                subjectivePeace = mood?.peaceFeeling,
                subjectiveConnection = mood?.connectionFeeling
            )
        }

        val latestStreaks = bundle.snapshots
            .lastOrNull()
            ?.let { MizanConverters.decodeIntMap(it.streaksJson) }
            .orEmpty()

        val chehellehTrackers = bundle.configs
            .filter { cfg ->
                val def = SeedHabitCatalog.getOrNull(cfg.habitId)
                def != null &&
                    def.frequency == HabitFrequency.DAILY &&
                    (cfg.isChehellehGoalActive || (cfg.isEnabled && (latestStreaks[cfg.habitId] ?: 0) >= 3))
            }
            .sortedWith(
                compareByDescending<com.solook.mizan.data.local.db.HabitConfigEntity> { it.isChehellehGoalActive }
                    .thenByDescending { latestStreaks[it.habitId] ?: 0 }
            )
            .mapNotNull { cfg ->
                val def = SeedHabitCatalog.getOrNull(cfg.habitId) ?: return@mapNotNull null
                val streak = latestStreaks[cfg.habitId] ?: 0
                ChehellehTrackerUi(
                    habitId = def.id,
                    titleFa = def.displayTitle(bundle.isDiscreet),
                    currentDay = streak,
                    targetDays = 40,
                    progressFraction = (streak / 40f).coerceIn(0f, 1f)
                )
            }

        val insightRecords = bundle.snapshots.mapNotNull { snap ->
            val date = runCatching { LocalDate.parse(snap.logicalDate) }.getOrNull()
                ?: return@mapNotNull null
            val mood = moodsByDate[snap.logicalDate]
            InsightDayRecord(
                date = date,
                scores = snap.toScoreVector(),
                capacities = snap.toCapacityVector(),
                foundationMultiplier = snap.foundationMultiplier,
                isLowEnergyDay = snap.isLowEnergyDay,
                subjectivePeace = mood?.peaceFeeling,
                subjectiveConnection = mood?.connectionFeeling
            )
        }

        val habitStreaksForInsights = bundle.configs
            .filter { it.isEnabled }
            .map { cfg ->
                InsightHabitStreak(
                    habitId = cfg.habitId,
                    currentStreak = latestStreaks[cfg.habitId] ?: 0,
                    isChehellehGoalActive = cfg.isChehellehGoalActive
                )
            }

        val insights = OfflineInsightsEngine.generateInsights(
            records = insightRecords,
            habitStreaks = habitStreaksForInsights,
            isDiscreetMode = bundle.isDiscreet
        ).map {
            OfflineInsightUi(
                id = it.id,
                titleFa = it.titleFa,
                bodyFa = it.bodyFa,
                severity = it.severity
            )
        }

        val avgFoundationPct = if (bundle.snapshots.isNotEmpty()) {
            (bundle.snapshots.map { it.foundationMultiplier }.average() * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            0
        }

        AnalyticsUiState(
            selectedRange = range,
            selectedAxes = selectedAxes,
            showMoodOverlay = showMoodOverlay,
            isDiscreetMode = bundle.isDiscreet,
            points = chartPoints,
            chehellehTrackers = chehellehTrackers,
            insights = insights,
            averageFoundationPercent = avgFoundationPct
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AnalyticsUiState()
    )

    init {
        viewModelScope.launch {
            anchorDateFlow.value = repository.resolveCurrentLogicalDateNow()
        }
    }

    fun onEvent(event: AnalyticsUiEvent) {
        when (event) {
            is AnalyticsUiEvent.SelectRange -> {
                selectedRangeFlow.value = event.range
            }

            is AnalyticsUiEvent.ToggleAxisVisibility -> {
                val current = selectedAxesFlow.value
                selectedAxesFlow.value = if (event.axis in current) {
                    if (current.size > 1) current - event.axis else current
                } else {
                    current + event.axis
                }
            }

            AnalyticsUiEvent.ToggleMoodOverlay -> {
                showMoodOverlayFlow.value = !showMoodOverlayFlow.value
            }
        }
    }

    private data class RangeBundle(
        val snapshots: List<com.solook.mizan.data.local.db.DailySnapshotEntity>,
        val moods: List<com.solook.mizan.data.local.db.SubjectiveMoodEntity>,
        val configs: List<com.solook.mizan.data.local.db.HabitConfigEntity>,
        val isDiscreet: Boolean
    )
}
