package com.solook.mizan.ui.tools.tasbih

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solook.mizan.domain.engine.toPersianDigits
import com.solook.mizan.ui.theme.MizanThemeExtras
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbihScreen(
    viewModel: TasbihViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val extras = MizanThemeExtras.colors
    val arabicFont = MizanThemeExtras.fonts.arabicDuaFont

    // Perform exact VibrationEffect patterns per SPEC.md Section 6.4
    LaunchedEffect(Unit) {
        viewModel.hapticEvents.collectLatest { hapticType ->
            triggerTasbihVibration(context, hapticType)
        }
    }

    LaunchedEffect(state.justCompletedMessage) {
        val msg = state.justCompletedMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.onEvent(TasbihUiEvent.ClearCompletedMessage)
        }
    }

    val animatedSweep by animateFloatAsState(
        targetValue = state.progressFraction * 360f,
        animationSpec = tween(durationMillis = 220),
        label = "tasbih_ring_sweep"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "تسبیح‌شمار هوشمند",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.onEvent(TasbihUiEvent.ResetCounter) }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "صفر کردن"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mode Switch Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = state.isZahraMode,
                    onClick = { viewModel.onEvent(TasbihUiEvent.SetZahraMode(true)) },
                    label = { Text("تسبیحات حضرت زهرا(س)") }
                )
                FilterChip(
                    selected = !state.isZahraMode,
                    onClick = { viewModel.onEvent(TasbihUiEvent.SetZahraMode(false)) },
                    label = { Text("ذکر آزاد") }
                )
            }

            if (!state.isZahraMode) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(33, 100, 300).forEach { target ->
                        FilterChip(
                            selected = state.freeTarget == target,
                            onClick = { viewModel.onEvent(TasbihUiEvent.SetFreeTarget(target)) },
                            label = { Text("هدف ${target.toString().toPersianDigits()}") }
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    val setsStr = state.todayZahraCompletedSets.toString().toPersianDigits()
                    Text(
                        text = "نوبت‌های ثبت‌شده امروز: $setsStr از ۵",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            // Full-area blind-friendly tap zone
            val interactionSource = remember { MutableInteractionSource() }
            val primaryColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            val goldColor = extras.goldAccent

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { viewModel.onEvent(TasbihUiEvent.TapCounter) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = state.currentDhikrTitleFa,
                        fontFamily = if (state.isZahraMode) arabicFont else MaterialTheme.typography.headlineMedium.fontFamily,
                        fontSize = if (state.isZahraMode) 30.sp else 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    if (state.isZahraMode) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val phaseLabel = when (state.phase) {
                            0 -> "مرحله ۱ از ۳  •  کل: ${state.totalZahraProgressCount.toString().toPersianDigits()} از ۱۰۰"
                            1 -> "مرحله ۲ از ۳  •  کل: ${state.totalZahraProgressCount.toString().toPersianDigits()} از ۱۰۰"
                            else -> "مرحله ۳ از ۳  •  کل: ${state.totalZahraProgressCount.toString().toPersianDigits()} از ۱۰۰"
                        }
                        Text(
                            text = phaseLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    Box(
                        modifier = Modifier.size(230.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(220.dp)) {
                            val strokePx = 14.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)

                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )

                            drawArc(
                                color = if (state.isZahraMode && state.phase == 2) goldColor else primaryColor,
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.count.toString().toPersianDigits(),
                                fontSize = 58.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "از ${state.currentPhaseTarget.toString().toPersianDigits()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "برای شمارش، هر نقطه از صفحه را لمس کنید",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun triggerTasbihVibration(context: Context, type: TasbihHapticType) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    } ?: return

    if (!vibrator.hasVibrator()) return

    val effect = when (type) {
        TasbihHapticType.NORMAL_TAP ->
            VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)

        TasbihHapticType.PHASE_CHANGE ->
            VibrationEffect.createWaveform(longArrayOf(0L, 60L, 50L, 60L), -1)

        TasbihHapticType.CYCLE_COMPLETE ->
            VibrationEffect.createWaveform(longArrayOf(0L, 80L, 60L, 80L, 60L, 140L), -1)
    }

    runCatching { vibrator.vibrate(effect) }
}
