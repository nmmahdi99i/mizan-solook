package com.solook.mizan.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import com.solook.mizan.domain.model.HabitFrequency
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solook.mizan.domain.catalog.SeedHabitCatalog
import com.solook.mizan.domain.engine.toPersianDigits
import com.solook.mizan.domain.model.HabitVariant
import com.solook.mizan.domain.model.KhushuLevel
import com.solook.mizan.domain.model.LeakType
import com.solook.mizan.domain.model.PrayerTiming
import com.solook.mizan.ui.components.AxisVesselCard
import com.solook.mizan.ui.components.MizanCard
import com.solook.mizan.ui.components.MizanSectionHeader
import com.solook.mizan.ui.components.MizanWarningBanner
import com.solook.mizan.ui.components.VirtuousPrayerBanner
import com.solook.mizan.ui.theme.MizanThemeExtras
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onNavigateToTasbih: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extras = MizanThemeExtras.colors

    var editingPrayerSlot by remember { mutableStateOf<PrayerSlotUi?>(null) }
    var showLeakDialog by remember { mutableStateOf(false) }
    var showDefenseInfoDialog by remember { mutableStateOf(false) }

    if (state.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header: Jalali & Hijri dates + Quick actions (Yesterday edit, Low Energy, Tasbih)
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isEditingYesterday) "ویرایش دیروز" else "میزان سلوک",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.jalaliDateFa}  •  ${state.hijriDateFa}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onNavigateToTasbih)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = "تسبیح",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تسبیح",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Quick mode toggles row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.isEditingYesterday,
                        onClick = { viewModel.onEvent(TodayUiEvent.ToggleYesterdayMode) },
                        label = {
                            Text(
                                text = if (state.isEditingYesterday) "بازگشت به امروز" else "ویرایش دیروز (۲۴ ساعت)",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )

                    FilterChip(
                        selected = state.isLowEnergyMode,
                        onClick = { viewModel.onEvent(TodayUiEvent.ToggleLowEnergyMode) },
                        label = {
                            Text(
                                text = if (state.isLowEnergyMode) "حالت کسالت فعال" else "حالت کسالت / سفر",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = extras.warningBg,
                            selectedLabelColor = extras.warningText
                        )
                    )
                }
            }
        }

        // 2. Live Virtuous Prayer Window & Golden Day Banner
        item(key = "prayer_banner") {
            VirtuousPrayerBanner(
                cityNameFa = state.cityNameFa,
                activeVirtuousTitleFa = state.activeVirtuousPrayerTitle,
                countdownTextFa = state.virtuousCountdownText,
                nextAdhanLabelFa = state.nextAdhanLabel,
                goldenDayTier = state.goldenDayTier
            )
        }

        // 3. Optional 48-hour Brake warning banner
        if (state.isBrakeActive) {
            item(key = "brake_warning") {
                MizanWarningBanner(
                    title = if (state.isDiscreetMode) {
                        "ترمز رشد موقت فعال است (۰.۶×)"
                    } else {
                        "ترمز ۴۸ ساعته فعال است (کاهش ۴۰٪ رشد)"
                    },
                    body = if (state.isDiscreetMode) {
                        "تا ۴۸ ساعت پس از اختلال ثبت‌شده، شتاب رشد محدود می‌شود. با ثبت «بازیابی و جبران» فوراً آزاد می‌شود."
                    } else {
                        "به‌دلیل ثبت گناه سنگین یا حق‌الناس در ۴۸ ساعت اخیر، رشد اعمال با ضریب ۰.۶× محاسبه می‌شود. با ثبت «توبه و جبران» این قفل فوراً باز می‌شود."
                    }
                )
            }
        }

        // 4. Active Synergy Combos
        if (state.activeCombos.isNotEmpty()) {
            item(key = "combos") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.activeCombos.forEach { combo ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extras.goldAccent.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = extras.goldAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = combo.displayTitle(state.isDiscreetMode),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.goldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Layer 1: Ascent & Growth (صعود و رشد)
        item(key = "ascent_header") {
            MizanSectionHeader(
                title = "لایه اول: صعود و رشد",
                subtitle = "مدل ظرف و مظروف • امتیاز مطلق + درصد پرشدن ظرف فعلی"
            )
        }

        items(state.ascentAxes, key = { "axis_${it.axis.name}" }) { card ->
            AxisVesselCard(
                axis = card.axis,
                titleFa = card.titleFa,
                rawScore = card.rawScore,
                displayedScore = card.displayedScore,
                yesterdayDecayed = card.yesterdayDecayed,
                todayDelta = card.todayDelta,
                activeCapacity = card.activeCapacity,
                fillPercent = card.fillPercent,
                spiritualResidue = card.spiritualResidue,
                rank = card.rank,
                isDefenseVulnerable = card.isDefenseVulnerable,
                isDiscreetMode = state.isDiscreetMode
            )
        }

        // 6. Layer 2: Fortress & Authority (حصن و اقتدار)
        item(key = "fortress_header") {
            MizanSectionHeader(
                title = if (state.isDiscreetMode) "لایه دوم: پایداری و اراده" else "لایه دوم: حصن و اقتدار",
                subtitle = if (state.isDiscreetMode) {
                    "سپر محیطی، ایمنی درونی و اراده نافذ"
                } else {
                    "سپر چشم‌زخم و سحر، مقاومت دفاعی و قدرت حمله"
                }
            )
        }

        items(state.fortressAxes, key = { "axis_${it.axis.name}" }) { card ->
            AxisVesselCard(
                axis = card.axis,
                titleFa = card.titleFa,
                rawScore = card.rawScore,
                displayedScore = card.displayedScore,
                yesterdayDecayed = card.yesterdayDecayed,
                todayDelta = card.todayDelta,
                activeCapacity = card.activeCapacity,
                fillPercent = card.fillPercent,
                spiritualResidue = card.spiritualResidue,
                rank = card.rank,
                isDefenseVulnerable = card.isDefenseVulnerable,
                isDiscreetMode = state.isDiscreetMode,
                onVulnerableClick = if (card.isDefenseVulnerable) {
                    { showDefenseInfoDialog = true }
                } else {
                    null
                }
            )
        }

        // 7. 5 Daily Prayers (اصل عمودالدین)
        item(key = "prayers_section") {
            val foundationPct = (state.foundationMultiplier * 100.0).roundToInt().toString().toPersianDigits()
            MizanSectionHeader(
                title = "نمازهای یومیه (ستون خیمه)",
                subtitle = "برای انتخاب اول وقت، جماعت و حضور قلب روی هر وعده لمس کنید",
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "ضریب هسته: $foundationPct٪",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        }

        item(key = "prayers_card") {
            MizanCard {
                state.prayerSlots.forEachIndexed { idx, slotUi ->
                    PrayerSlotRow(
                        slotUi = slotUi,
                        onClick = { editingPrayerSlot = slotUi }
                    )
                    if (idx < state.prayerSlots.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = extras.cardBorder
                        )
                    }
                }
            }
        }

        // 8. Active Habits Checklist
        item(key = "habits_header") {
            MizanSectionHeader(
                title = "عبادات و عادت‌های فعال امروز",
                subtitle = if (state.isLowEnergyMode) {
                    "حالت کسالت فعال است: استریک مستحبات فریز شده و افت روزانه نصف است"
                } else {
                    "تیک بزنید تا امتیاز ۶ محور همون لحظه محاسبه شود"
                },
                trailing = {
                    TextButton(onClick = onNavigateToLibrary) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("کتابخانه", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        items(state.activeHabits, key = { "habit_${it.habitId}" }) { item ->
            HabitChecklistCard(
                item = item,
                onToggle = { viewModel.onEvent(TodayUiEvent.ToggleHabit(item.habitId)) },
                onChangeCount = { newCount ->
                    viewModel.onEvent(TodayUiEvent.UpdateHabitCount(item.habitId, newCount))
                },
                onSelectVariant = { variant ->
                    viewModel.onEvent(TodayUiEvent.UpdateHabitVariant(item.habitId, variant))
                }
            )
        }

        // 9. Private Leaks & Taubah Section
        item(key = "leaks_section") {
            LeaksAndTaubahCard(
                leaks = state.todayLeaks,
                isDiscreetMode = state.isDiscreetMode,
                onOpenAddDialog = { showLeakDialog = true },
                onDeleteLeak = { id -> viewModel.onEvent(TodayUiEvent.DeleteLeak(id)) }
            )
        }

        // 10. Nightly Subjective Mood Calibration (1..10)
        item(key = "mood_section") {
            SubjectiveMoodCalibrationCard(
                savedPeace = state.subjectivePeace,
                savedConnection = state.subjectiveConnection,
                onSave = { peace, conn ->
                    viewModel.onEvent(TodayUiEvent.SaveSubjectiveMood(peace, conn))
                }
            )
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Prayer Quick-Log Bottom Sheet
    val slotToEdit = editingPrayerSlot
    if (slotToEdit != null) {
        PrayerLogBottomSheet(
            slotUi = slotToEdit,
            onDismiss = { editingPrayerSlot = null },
            onConfirm = { timing, isJamaat, khushu ->
                viewModel.onEvent(
                    TodayUiEvent.UpdatePrayer(
                        slot = slotToEdit.slot,
                        timing = timing,
                        isJamaat = isJamaat,
                        khushu = khushu
                    )
                )
                editingPrayerSlot = null
            }
        )
    }

    // Leak / Taubah Logging Dialog
    if (showLeakDialog) {
        LogLeakDialog(
            isDiscreetMode = state.isDiscreetMode,
            onDismiss = { showLeakDialog = false },
            onConfirm = { type, note ->
                viewModel.onEvent(TodayUiEvent.LogLeak(type, note))
                showLeakDialog = false
            }
        )
    }

    // Shield-Before-Sword Explainer Dialog
    if (showDefenseInfoDialog) {
        AlertDialog(
            onDismissRequest = { showDefenseInfoDialog = false },
            title = {
                Text(
                    text = if (state.isDiscreetMode) "قانون پایه ایمنی" else "قانون «سپر قبل از شمشیر»",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = if (state.isDiscreetMode) {
                        "تا زمانی که درصد پُرشدن «حصن ایمنی درونی» زیر ۵۰٪ باشد، توان مؤثر نمایش‌داده‌شده در محور ششم با ضریب ۰.۷× محاسبه می‌شود. امتیاز خام شما محفوظ است و با عبور ایمنی از ۵۰٪ فوراً کامل آزاد می‌شود."
                    } else {
                        "در منطق نبرد باطنی، تا وقتی دفاع شما در محور پنجم (مقاومت در برابر جن و شیاطین) حداقل ۵۰٪ ظرف فعال خود را پُر نکرده باشد، هجوم باعث آسیب‌پذیری می‌شود؛ بنابراین توان مؤثر حمله با ضریب ۰.۷× نمایش داده می‌شود. امتیاز خام شما ذخیره می‌ماند و به محض تقویت دفاع (دائم‌الوضویی، آیت‌الکرسی، معوذتین و نماز اول وقت) ۱۰۰٪ آزاد خواهد شد."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showDefenseInfoDialog = false }) {
                    Text("متوجه شدم")
                }
            }
        )
    }
}

@Composable
private fun PrayerSlotRow(
    slotUi: PrayerSlotUi,
    onClick: () -> Unit
) {
    val extras = MizanThemeExtras.colors
    val timingColor = when (slotUi.timing) {
        PrayerTiming.AWWAL_WAQT -> extras.positiveDelta
        PrayerTiming.ON_TIME -> MaterialTheme.colorScheme.primary
        PrayerTiming.QADA -> extras.goldAccent
        PrayerTiming.MISSED -> extras.negativeDelta
        PrayerTiming.UNLOGGED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (slotUi.timing == PrayerTiming.UNLOGGED || slotUi.timing == PrayerTiming.MISSED) {
                    Icons.Rounded.RadioButtonUnchecked
                } else {
                    Icons.Rounded.CheckCircle
                },
                contentDescription = null,
                tint = timingColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = slotUi.titleFa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "اذان ${slotUi.adhanTimeFa}  •  فضیلت تا ${slotUi.virtuousEndFa}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (slotUi.isJamaat && (slotUi.timing == PrayerTiming.AWWAL_WAQT || slotUi.timing == PrayerTiming.ON_TIME)) {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = "جماعت",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (slotUi.timing != PrayerTiming.UNLOGGED && slotUi.timing != PrayerTiming.MISSED && slotUi.khushu != KhushuLevel.NORMAL) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (slotUi.khushu == KhushuLevel.DEEP) "عمیق" else "سرسری",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = timingColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = slotUi.timing.titleFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = timingColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitChecklistCard(
    item: HabitChecklistItemUi,
    onToggle: () -> Unit,
    onChangeCount: (Int) -> Unit,
    onSelectVariant: (HabitVariant) -> Unit
) {
    val extras = MizanThemeExtras.colors
    val def = SeedHabitCatalog.getOrNull(item.habitId)
    val variants = def?.supportedVariants.orEmpty()
    val isCompleted = item.completedCount >= 1
    val isFullyCompleted = item.completedCount >= item.targetCount

    MizanCard(
        modifier = Modifier.alpha(if (item.isDimmedInLowEnergy && !isCompleted) 0.62f else 1f),
        borderColor = if (isFullyCompleted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        } else {
            extras.cardBorder
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isFullyCompleted) {
                        extras.positiveDelta
                    } else if (isCompleted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.titleFa,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.frequency != HabitFrequency.DAILY) {
                            Text(
                                text = item.frequency.titleFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.goldAccent
                            )
                        }
                        if (item.currentStreak > 0 && item.frequency != HabitFrequency.BOOSTER) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = extras.goldAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                val unit = if (item.frequency == HabitFrequency.WEEKLY) "هفته" else "روز"
                                Text(
                                    text = "${item.currentStreak.toString().toPersianDigits()} $unit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.goldAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (item.isChehellehActive) {
                            Text(
                                text = "چله فعال",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Counter stepper for multi-count habits (Tasbihat 0..5, Four Qul 0..2)
            if (item.targetCount > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onChangeCount(item.completedCount - 1) },
                        enabled = item.completedCount > 0,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "کم کردن",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "${item.completedCount.toString().toPersianDigits()}/${item.targetCount.toString().toPersianDigits()}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(
                        onClick = { onChangeCount(item.completedCount + 1) },
                        enabled = item.completedCount < item.targetCount,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "افزودن",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Variant quick chips for habits with multiple modes (Namaz Shab, Quran Shihab, Boosters)
        if (variants.size > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                variants.forEach { variant ->
                    val selected = isCompleted && item.variant == variant
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectVariant(variant) },
                        label = {
                            Text(
                                text = variant.titleFa,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LeaksAndTaubahCard(
    leaks: List<com.solook.mizan.data.local.db.LeakLogEntity>,
    isDiscreetMode: Boolean,
    onOpenAddDialog: () -> Unit,
    onDeleteLeak: (Long) -> Unit
) {
    val extras = MizanThemeExtras.colors
    MizanCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = extras.warningText,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (isDiscreetMode) "ثبت نوسان و بازیابی" else "مراقبه: نشتی‌ها و توبه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "کاملاً خصوصی و اختیاری (اثر مستقیم روی تعادل مسیر)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenAddDialog,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("ثبت مورد", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (leaks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            leaks.forEach { leak ->
                val isComp = leak.leakType.isCompensation
                val tint = if (isComp) extras.positiveDelta else extras.negativeDelta
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tint.copy(alpha = 0.09f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = leak.leakType.displayTitle(isDiscreetMode),
                            style = MaterialTheme.typography.labelMedium,
                            color = tint,
                            fontWeight = FontWeight.Bold
                        )
                        if (leak.note.isNotBlank()) {
                            Text(
                                text = leak.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { onDeleteLeak(leak.id) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectiveMoodCalibrationCard(
    savedPeace: Int?,
    savedConnection: Int?,
    onSave: (Int, Int) -> Unit
) {
    var peaceSlider by remember { mutableFloatStateOf((savedPeace ?: 7).toFloat()) }
    var connectionSlider by remember { mutableFloatStateOf((savedConnection ?: 7).toFloat()) }

    LaunchedEffect(savedPeace, savedConnection) {
        if (savedPeace != null) peaceSlider = savedPeace.toFloat()
        if (savedConnection != null) connectionSlider = savedConnection.toFloat()
    }

    MizanCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "کالیبراسیون حال واقعی دل (۱ تا ۱۰)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "برای مقایسه نمودار محاسبه‌شده با حس واقعی خودتان در تب تحلیل",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("حس واقعی آرامش امروز", style = MaterialTheme.typography.labelMedium)
            Text(
                text = "${peaceSlider.roundToInt().toString().toPersianDigits()} از ۱۰",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = peaceSlider,
            onValueChange = { peaceSlider = it },
            valueRange = 1f..10f,
            steps = 8
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("حس واقعی اتصال و حضور قلب", style = MaterialTheme.typography.labelMedium)
            Text(
                text = "${connectionSlider.roundToInt().toString().toPersianDigits()} از ۱۰",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = connectionSlider,
            onValueChange = { connectionSlider = it },
            valueRange = 1f..10f,
            steps = 8
        )

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = { onSave(peaceSlider.roundToInt(), connectionSlider.roundToInt()) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = if (savedPeace != null) "به‌روزرسانی حال امروز" else "ثبت حال واقعی امروز",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PrayerLogBottomSheet(
    slotUi: PrayerSlotUi,
    onDismiss: () -> Unit,
    onConfirm: (PrayerTiming, Boolean, KhushuLevel) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTiming by remember(slotUi) {
        mutableStateOf(
            if (slotUi.timing == PrayerTiming.UNLOGGED) PrayerTiming.AWWAL_WAQT else slotUi.timing
        )
    }
    var isJamaat by remember(slotUi) { mutableStateOf(slotUi.isJamaat) }
    var selectedKhushu by remember(slotUi) { mutableStateOf(slotUi.khushu) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "${slotUi.titleFa}  (اذان ${slotUi.adhanTimeFa})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "زمان و وضعیت اقامه:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    PrayerTiming.AWWAL_WAQT,
                    PrayerTiming.ON_TIME,
                    PrayerTiming.QADA,
                    PrayerTiming.MISSED
                ).forEach { timing ->
                    FilterChip(
                        selected = selectedTiming == timing,
                        onClick = { selectedTiming = timing },
                        label = { Text(timing.titleFa) }
                    )
                }
            }

            if (selectedTiming == PrayerTiming.AWWAL_WAQT || selectedTiming == PrayerTiming.ON_TIME) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Mosque,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("نماز جماعت / مسجد", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "ضریب تقویتی ۱.۳× برای این وعده",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isJamaat,
                        onCheckedChange = { isJamaat = it }
                    )
                }
            }

            if (selectedTiming != PrayerTiming.MISSED) {
                Text(
                    text = "سطح حضور قلب:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KhushuLevel.entries.forEach { level ->
                        FilterChip(
                            selected = selectedKhushu == level,
                            onClick = { selectedKhushu = level },
                            label = { Text(level.titleFa) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (slotUi.timing != PrayerTiming.UNLOGGED) {
                    OutlinedButton(
                        onClick = { onConfirm(PrayerTiming.UNLOGGED, false, KhushuLevel.NORMAL) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("پاک کردن ثبت")
                    }
                }
                Button(
                    onClick = { onConfirm(selectedTiming, isJamaat, selectedKhushu) },
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("ذخیره لحظه‌ای")
                }
            }
        }
    }
}

@Composable
private fun LogLeakDialog(
    isDiscreetMode: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (LeakType, String) -> Unit
) {
    var selectedType by remember { mutableStateOf(LeakType.MINOR_SLIP) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isDiscreetMode) "ثبت نوسان یا بازیابی" else "ثبت نشتی یا توبه و جبران",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LeakType.entries.forEach { type ->
                    val selected = selectedType == type
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedType = type }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (type.isCompensation) MizanThemeExtras.colors.positiveDelta
                                        else MizanThemeExtras.colors.negativeDelta
                                    )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = type.displayTitle(isDiscreetMode),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("یادداشت کوتاه (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedType, note) }) {
                Text("ثبت")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
