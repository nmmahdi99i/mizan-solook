package com.solook.mizan.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.solook.mizan.domain.engine.formatOneDecimalFa
import com.solook.mizan.domain.engine.toPersianDigits
import com.solook.mizan.domain.model.AxisRank
import com.solook.mizan.domain.model.GoldenDayTier
import com.solook.mizan.domain.model.SpiritualAxis
import com.solook.mizan.ui.theme.MizanThemeExtras
import kotlin.math.abs

/**
 * Clean bordered surface card adhering to Light Warm-Ivory & Dark OLED tokens.
 */
@Composable
fun MizanCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MizanThemeExtras.colors.cardBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            content = content
        )
    }
}

/**
 * Section header with optional subtitle and trailing action composable.
 */
@Composable
fun MizanSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Live Virtuous Prayer Window (وقت فضیلت) countdown & Golden Day banner for the Today dashboard.
 */
@Composable
fun VirtuousPrayerBanner(
    cityNameFa: String,
    activeVirtuousTitleFa: String?,
    countdownTextFa: String,
    nextAdhanLabelFa: String,
    goldenDayTier: GoldenDayTier,
    modifier: Modifier = Modifier
) {
    val extras = MizanThemeExtras.colors
    val isInVirtuousWindow = !activeVirtuousTitleFa.isNullOrBlank()
    val containerColor = if (isInVirtuousWindow) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (extras.isDark) 0.55f else 0.72f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (isInVirtuousWindow) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        extras.cardBorder
    }

    MizanCard(
        modifier = modifier,
        containerColor = containerColor,
        borderColor = borderColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isInVirtuousWindow) "در وقت فضیلت $activeVirtuousTitleFa" else "اوقات شرعی آفلاین",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = cityNameFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = countdownTextFa,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = nextAdhanLabelFa,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (goldenDayTier != GoldenDayTier.NONE) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extras.goldAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = extras.goldAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val multFa = goldenDayTier.multiplier.formatOneDecimalFa()
                        Text(
                            text = "${goldenDayTier.titleFa} ($multFa×)",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.goldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Animated 3-segment "Vessel & Contents" (ظرف و مظروف) card for each of the 6 axes (SPEC.md Section 6.2).
 * Shows:
 * 1) Axis title + absolute Rank badge (never demoted when capacity expands)
 * 2) Large absolute score + live delta (+ / -) + fill percent of current active vessel
 * 3) Smooth animated bar distinguishing: stabilized baseline, today's gain, expanded capacity,
 *    and golden Spiritual Residue glow when P_new > C_active.
 * 4) Shield-before-Sword warning pill on Axis 6 when JINN_DEFENSE < 50%.
 */
@Composable
fun AxisVesselCard(
    axis: SpiritualAxis,
    titleFa: String,
    rawScore: Double,
    displayedScore: Double,
    yesterdayDecayed: Double,
    todayDelta: Double,
    activeCapacity: Double,
    fillPercent: Int,
    spiritualResidue: Double,
    rank: AxisRank,
    isDefenseVulnerable: Boolean,
    isDiscreetMode: Boolean,
    modifier: Modifier = Modifier,
    onVulnerableClick: (() -> Unit)? = null
) {
    val extras = MizanThemeExtras.colors
    val axisColor = extras.colorForAxis(axis)
    val hasResidue = spiritualResidue > 0.05

    val safeCap = activeCapacity.coerceAtLeast(1.0)
    val baselineTarget = if (activeCapacity > 0.0) {
        (minOf(yesterdayDecayed, rawScore, activeCapacity) / safeCap).toFloat().coerceIn(0f, 1f)
    } else if (rawScore > 0.0) {
        1f
    } else {
        0f
    }
    val totalTarget = if (activeCapacity > 0.0) {
        (minOf(rawScore, activeCapacity) / safeCap).toFloat().coerceIn(0f, 1f)
    } else if (rawScore > 0.0) {
        1f
    } else {
        0f
    }

    val animatedBaseline by animateFloatAsState(
        targetValue = baselineTarget,
        animationSpec = tween(durationMillis = 450),
        label = "vessel_baseline_${axis.name}"
    )
    val animatedTotal by animateFloatAsState(
        targetValue = totalTarget,
        animationSpec = tween(durationMillis = 450),
        label = "vessel_total_${axis.name}"
    )

    val cardBorderColor = when {
        hasResidue -> extras.residueGlow.copy(alpha = 0.65f)
        isDefenseVulnerable && axis == SpiritualAxis.JINN_OFFENSE -> extras.warningText.copy(alpha = 0.45f)
        else -> extras.cardBorder
    }

    MizanCard(
        modifier = modifier,
        borderColor = cardBorderColor
    ) {
        // Top row: Axis name & Rank badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(axisColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = titleFa,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = axisColor.copy(alpha = 0.13f)
            ) {
                val rankLevelFa = rank.level.toString().toPersianDigits()
                Text(
                    text = "رتبه $rankLevelFa • ${rank.displayTitle(isDiscreetMode)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = axisColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Middle row: Absolute score, today's live delta, and vessel fill ratio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = displayedScore.formatOneDecimalFa(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                val deltaText = when {
                    todayDelta >= 0.05 -> "+${todayDelta.formatOneDecimalFa()}"
                    todayDelta <= -0.05 -> "-${abs(todayDelta).formatOneDecimalFa()}"
                    else -> "۰.۰"
                }
                val deltaColor = when {
                    todayDelta >= 0.05 -> extras.positiveDelta
                    todayDelta <= -0.05 -> extras.negativeDelta
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelMedium,
                    color = deltaColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            val capStr = activeCapacity.toInt().toString().toPersianDigits()
            val pctStr = fillPercent.toString().toPersianDigits()
            Text(
                text = "$pctStr٪ از ظرف $capStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 3-Segment Vessel Bar (RTL visual fill from right to left)
        val trackColor = extras.expandedCapFill
        val todayGainHighlight = axisColor.copy(alpha = 0.55f)
        val residueColor = extras.residueGlow

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
        ) {
            val w = size.width
            val h = size.height
            val radius = CornerRadius(h / 2f, h / 2f)

            // Segment 3: Available / newly expanded vessel capacity background
            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = radius
            )

            // Segment 2: Total fill including today's live gain (drawn right-to-left for RTL)
            val totalWidth = w * animatedTotal
            if (totalWidth > 0f) {
                drawRoundRect(
                    color = if (hasResidue) residueColor else todayGainHighlight,
                    topLeft = Offset(w - totalWidth, 0f),
                    size = Size(totalWidth, h),
                    cornerRadius = radius
                )
            }

            // Segment 1: Stabilized baseline from yesterday
            val baseWidth = w * animatedBaseline
            if (baseWidth > 0f) {
                drawRoundRect(
                    color = axisColor,
                    topLeft = Offset(w - baseWidth, 0f),
                    size = Size(baseWidth, h),
                    cornerRadius = radius
                )
            }
        }

        // Optional badges: Spiritual Residue or Defense Vulnerability (Shield-before-Sword)
        if (hasResidue || (isDefenseVulnerable && axis == SpiritualAxis.JINN_OFFENSE)) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasResidue) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = extras.residueGlow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, extras.residueGlow.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "رسوب معنوی: +${spiritualResidue.formatOneDecimalFa()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.residueGlow,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (isDefenseVulnerable && axis == SpiritualAxis.JINN_OFFENSE) {
                    val warningLabel = if (isDiscreetMode) {
                        "پایه ایمنی زیر ۵۰٪ • ضریب مؤثر ۰.۷×"
                    } else {
                        "سپر قبل از شمشیر: دفاع زیر ۵۰٪ • ضریب ۰.۷× (خام: ${rawScore.formatOneDecimalFa()})"
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(extras.warningBg)
                            .border(1.dp, extras.warningText.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .then(
                                if (onVulnerableClick != null) {
                                    Modifier.clickable(onClick = onVulnerableClick)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = extras.warningText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = warningLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.warningText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable amber warning banner for the 48-hour brake or informational notices.
 */
@Composable
fun MizanWarningBanner(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    val extras = MizanThemeExtras.colors
    MizanCard(
        modifier = modifier,
        containerColor = extras.warningBg,
        borderColor = extras.warningText.copy(alpha = 0.35f)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = extras.warningText,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = extras.warningText,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.warningText.copy(alpha = 0.9f)
                )
            }
        }
    }
}
