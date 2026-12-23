package com.solook.mizan.ui.analytics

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solook.mizan.domain.engine.toPersianDigits
import com.solook.mizan.domain.model.SpiritualAxis
import com.solook.mizan.ui.components.MizanCard
import com.solook.mizan.ui.components.MizanSectionHeader
import com.solook.mizan.ui.theme.MizanThemeExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extras = MizanThemeExtras.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header & Average Foundation Badge
        item(key = "analytics_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تحلیل و روند سلوک",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "بررسی ۱۰۰٪ آفلاین روند شش‌محوره و همبستگی با حال واقعی",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.averageFoundationPercent > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${state.averageFoundationPercent.toString().toPersianDigits()}٪",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "میانگین هسته نماز",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // 2. Range Selector (7 / 30 / 90 days) + Mood Overlay toggle
        item(key = "range_controls") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnalyticsRange.entries.forEach { range ->
                        FilterChip(
                            selected = state.selectedRange == range,
                            onClick = { viewModel.onEvent(AnalyticsUiEvent.SelectRange(range)) },
                            label = {
                                Text(
                                    text = range.labelFa,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }

                FilterChip(
                    selected = state.showMoodOverlay,
                    onClick = { viewModel.onEvent(AnalyticsUiEvent.ToggleMoodOverlay) },
                    label = {
                        Text(
                            text = "حال واقعی",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = extras.goldAccent.copy(alpha = 0.20f),
                        selectedLabelColor = extras.goldAccent
                    )
                )
            }
        }

        // 3. Multi-Axis Canvas Chart Card + Axis filter chips
        item(key = "trend_chart_card") {
            MizanCard {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SpiritualAxis.entries.forEach { axis ->
                        val selected = axis in state.selectedAxes
                        val axisColor = extras.colorForAxis(axis)
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onEvent(AnalyticsUiEvent.ToggleAxisVisibility(axis)) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(axisColor)
                                )
                            },
                            label = {
                                Text(
                                    text = axis.displayShortTitle(state.isDiscreetMode),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = axisColor.copy(alpha = 0.16f),
                                selectedLabelColor = axisColor
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                MultiAxisTrendChart(
                    points = state.points,
                    selectedAxes = state.selectedAxes,
                    showMoodOverlay = state.showMoodOverlay
                )

                Spacer(modifier = Modifier.height(8.dp))

                val hint = buildString {
                    if (state.selectedAxes.size == 1) {
                        append("خط نقطه‌چین رنگی = سقف ظرف فعال محور انتخاب‌شده")
                    } else {
                        append("برای دیدن خط سقف ظرف، یک محور را به‌تنهایی انتخاب کنید")
                    }
                    if (state.showMoodOverlay) {
                        append("  •  نقاط طلایی = حس واقعی (۱ تا ۱۰)")
                    }
                }
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 4. Chehelleh Trackers Section
        item(key = "chehelleh_header") {
            MizanSectionHeader(
                title = "ردیاب چله‌ها و استمرارها",
                subtitle = "در روز ۴۰ به بعد ضریب اثر مستحبات به ۳.۱ برابر روز اول می‌رسد"
            )
        }

        if (state.chehellehTrackers.isEmpty()) {
            item(key = "chehelleh_empty") {
                MizanCard {
                    Text(
                        text = "هنوز چله فعالی ثبت نشده است. از تب «کتابخانه» می‌توانید روی هر عبادت روزانه هدف چله ۴۰ روزه فعال کنید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.chehellehTrackers, key = { "chehelleh_${it.habitId}" }) { tracker ->
                MizanCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ChehellehProgressRing(
                            currentDay = tracker.currentDay,
                            targetDays = tracker.targetDays,
                            progressFraction = tracker.progressFraction
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tracker.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val statusText = if (tracker.currentDay >= tracker.targetDays) {
                                "چله تثبیت شده! ضریب حداکثری فعال است."
                            } else {
                                val rem = (tracker.targetDays - tracker.currentDay).toString().toPersianDigits()
                                "$rem روز تا تکمیل چله ۴۰ روزه باقی مانده است."
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 5. Offline Analytical Insights Section
        item(key = "insights_header") {
            MizanSectionHeader(
                title = "تحلیل‌های خودکار آفلاین",
                subtitle = "استخراج‌شده از تاریخچه واقعی امتیازها، نماز و حس درونی شما"
            )
        }

        items(state.insights, key = { "insight_${it.id}" }) { insight ->
            val (accent, bg, icon) = when (insight.severity) {
                "POSITIVE" -> Triple(
                    extras.positiveDelta,
                    extras.positiveDelta.copy(alpha = 0.09f),
                    Icons.Rounded.CheckCircle
                )
                "WARNING" -> Triple(
                    extras.warningText,
                    extras.warningBg,
                    Icons.Rounded.WarningAmber
                )
                else -> Triple(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.surface,
                    Icons.Rounded.Info
                )
            }

            MizanCard(
                containerColor = bg,
                borderColor = accent.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = insight.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = insight.bodyFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item(key = "analytics_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
