package com.solook.mizan.ui.tools.dua

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solook.mizan.domain.engine.toPersianDigits
import com.solook.mizan.ui.components.MizanCard
import com.solook.mizan.ui.theme.MizanThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuaListScreen(
    viewModel: DuaViewModel,
    onOpenDua: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ادعیه و اذکار منتخب آفلاین",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(state.duas, key = { _, item -> item.id }) { _, dua ->
                MizanCard(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenDua(dua.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dua.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = dua.subtitleFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuaReaderScreen(
    duaId: String,
    viewModel: DuaViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val view = LocalView.current
    val arabicFont = MizanThemeExtras.fonts.arabicDuaFont

    // Keep screen awake while reading Duas at night
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(duaId) {
        viewModel.onEvent(DuaUiEvent.SelectDua(duaId))
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.onEvent(DuaUiEvent.ClearStatusMessage)
        }
    }

    val nightMode = state.nightContrast
    val bgColor = if (nightMode) Color(0xFF000000) else MaterialTheme.colorScheme.background
    val cardColor = if (nightMode) Color(0xFF0B0F17) else MaterialTheme.colorScheme.surface
    val arabicTextColor = if (nightMode) Color(0xFFF3EBD8) else MaterialTheme.colorScheme.onBackground
    val persianTextColor = if (nightMode) Color(0xFFA6B2C2) else MaterialTheme.colorScheme.onSurfaceVariant

    val dua = state.selectedDua

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = bgColor,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = dua?.titleFa ?: "قرائت دعا",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = arabicTextColor
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = arabicTextColor
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.onEvent(DuaUiEvent.ChangeFontSize(state.fontSizeSp - 2)) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextDecrease,
                            contentDescription = "کوچک کردن فونت",
                            tint = arabicTextColor
                        )
                    }
                    IconButton(
                        onClick = { viewModel.onEvent(DuaUiEvent.ChangeFontSize(state.fontSizeSp + 2)) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextIncrease,
                            contentDescription = "بزرگ کردن فونت",
                            tint = arabicTextColor
                        )
                    }
                    IconButton(onClick = { viewModel.onEvent(DuaUiEvent.ToggleTranslation) }) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = "نمایش ترجمه",
                            tint = if (state.showPersianTranslation) MaterialTheme.colorScheme.primary else persianTextColor
                        )
                    }
                    IconButton(onClick = { viewModel.onEvent(DuaUiEvent.ToggleNightContrast) }) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = "حالت مطالعه شب",
                            tint = if (nightMode) MizanThemeExtras.colors.goldAccent else arabicTextColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgColor)
            )
        }
    ) { innerPadding ->
        if (dua == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "متن دعا یافت نشد",
                    color = persianTextColor,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "dua_subtitle") {
                Text(
                    text = dua.subtitleFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = persianTextColor
                )
            }

            itemsIndexed(dua.verses, key = { idx, _ -> "verse_$idx" }) { idx, verse ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "فراز ${(idx + 1).toString().toPersianDigits()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = verse.arabic,
                            fontFamily = arabicFont,
                            fontSize = state.fontSizeSp.sp,
                            lineHeight = (state.fontSizeSp * 1.75f).sp,
                            color = arabicTextColor,
                            fontWeight = FontWeight.Medium
                        )
                        if (state.showPersianTranslation && verse.persian.isNotBlank()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = persianTextColor.copy(alpha = 0.2f)
                            )
                            Text(
                                text = verse.persian,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 24.sp,
                                color = persianTextColor
                            )
                        }
                    }
                }
            }

            val linkedHabit = dua.linkedHabitId
            if (!linkedHabit.isNullOrBlank()) {
                item(key = "dua_complete_btn") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { viewModel.onEvent(DuaUiEvent.MarkLinkedHabitDone(linkedHabit)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ثبت انجام این عمل در داشبورد امروز",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
