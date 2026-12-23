package com.solook.mizan.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solook.mizan.domain.catalog.SeedHabitCatalog
import com.solook.mizan.domain.engine.toPersianDigits
import com.solook.mizan.domain.model.HabitFrequency
import com.solook.mizan.domain.model.SpiritualAxis
import com.solook.mizan.ui.components.MizanCard
import com.solook.mizan.ui.theme.MizanThemeExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extras = MizanThemeExtras.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header
        item(key = "library_header") {
            Column {
                Text(
                    text = "کتابخانه عبادات و چله‌ها",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "هر عبادت را روشن کنید تا سقف ظرف ۶ محور باز شود؛ امتیاز قبلی شما هرگز کم نمی‌شود",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Live Total Active Capacity Summary Card
        item(key = "active_capacity_summary") {
            MizanCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = if (extras.isDark) 0.42f else 0.55f
                ),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            ) {
                Text(
                    text = "سقف ظرف فعال فعلی شما (بدون احتساب بوسترها)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpiritualAxis.entries.forEach { axis ->
                        val color = extras.colorForAxis(axis)
                        val capVal = state.totalActiveCapacity[axis].toInt().toString().toPersianDigits()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${axis.displayShortTitle(state.isDiscreetMode)}: $capVal",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Frequency Filter Chips
        item(key = "library_filters") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.selectedFilter == null,
                    onClick = { viewModel.onEvent(LibraryUiEvent.SelectFilter(null)) },
                    label = { Text("همه (۱۷)") }
                )
                HabitFrequency.entries.forEach { freq ->
                    FilterChip(
                        selected = state.selectedFilter == freq,
                        onClick = { viewModel.onEvent(LibraryUiEvent.SelectFilter(freq)) },
                        label = { Text(freq.titleFa) }
                    )
                }
            }
        }

        // 4. Habit Catalog Items
        items(state.items, key = { "lib_${it.definition.id}" }) { item ->
            LibraryHabitCard(
                item = item,
                isDiscreetMode = state.isDiscreetMode,
                onToggleEnabled = { enabled ->
                    viewModel.onEvent(LibraryUiEvent.ToggleHabitEnabled(item.definition.id, enabled))
                },
                onToggleChehelleh = { active ->
                    viewModel.onEvent(LibraryUiEvent.ToggleChehellehGoal(item.definition.id, active))
                }
            )
        }

        item(key = "library_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryHabitCard(
    item: LibraryHabitItemUi,
    isDiscreetMode: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleChehelleh: (Boolean) -> Unit
) {
    val extras = MizanThemeExtras.colors
    val def = item.definition
    val isCorePrayers = def.id == SeedHabitCatalog.DAILY_PRAYERS_ID

    MizanCard(
        borderColor = if (item.isEnabled) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            extras.cardBorder
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = def.displayTitle(isDiscreetMode),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = def.frequency.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    if (isCorePrayers) {
                        Text(
                            text = "ستون اصلی سیستم",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (item.currentStreak > 0 && def.frequency != HabitFrequency.BOOSTER) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = extras.goldAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            val unit = if (def.frequency == HabitFrequency.WEEKLY) "هفته" else "روز"
                            Text(
                                text = "${item.currentStreak.toString().toPersianDigits()} $unit",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.goldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = item.isEnabled,
                onCheckedChange = onToggleEnabled
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = def.descriptionFa,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 6-Axis Vessel Expansion Preview Chips
        val prefix = if (def.frequency == HabitFrequency.BOOSTER) "شارژ موقت سقف:" else "افزایش سقف ظرف:"
        Text(
            text = prefix,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SpiritualAxis.entries.forEach { axis ->
                val cap = def.capacity[axis].toInt()
                if (cap > 0) {
                    val color = extras.colorForAxis(axis)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = color.copy(alpha = 0.11f)
                    ) {
                        Text(
                            text = "${axis.displayShortTitle(isDiscreetMode)} +${cap.toString().toPersianDigits()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = color,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Chehelleh Goal Toggle for enabled Daily habits
        if (item.isEnabled && def.frequency == HabitFrequency.DAILY) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilterChip(
                    selected = item.isChehellehGoalActive,
                    onClick = { onToggleChehelleh(!item.isChehellehGoalActive) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (item.isChehellehGoalActive) {
                                "هدف چله ۴۰ روزه فعال است"
                            } else {
                                "ثبت به‌عنوان هدف چله ۴۰ روزه"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = extras.goldAccent.copy(alpha = 0.18f),
                        selectedLabelColor = extras.goldAccent,
                        selectedLeadingIconColor = extras.goldAccent
                    )
                )
            }
        }
    }
}
