package com.solook.mizan.ui.tools.journal

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solook.mizan.data.local.db.JournalEntryEntity
import com.solook.mizan.data.security.JournalLockManager
import com.solook.mizan.domain.engine.HijriCalendarEngine
import com.solook.mizan.domain.engine.toPersianDigits
import com.solook.mizan.ui.components.MizanCard
import com.solook.mizan.ui.theme.MizanThemeExtras
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    viewModel: JournalViewModel,
    lockManager: JournalLockManager,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    var bioAutoPrompted by remember { mutableStateOf(false) }
    var entryPendingDelete by remember { mutableStateOf<JournalEntryEntity?>(null) }

    LaunchedEffect(context) {
        viewModel.onEvent(
            JournalUiEvent.SetBiometricAvailability(lockManager.isBiometricAvailable(context))
        )
    }

    // Automatically invoke BiometricPrompt once when entering a locked journal if enabled
    LaunchedEffect(state.isLocked, state.isBiometricEnabled, state.isBiometricAvailable) {
        if (state.isLocked && state.isBiometricEnabled && state.isBiometricAvailable && !bioAutoPrompted && activity != null) {
            bioAutoPrompted = true
            lockManager.showBiometricPrompt(
                activity = activity,
                onSuccess = { viewModel.onEvent(JournalUiEvent.UnlockWithBiometricSuccess) },
                onFallbackToPin = { /* User stays on built-in PIN gate */ },
                onError = { /* User stays on built-in PIN gate */ }
            )
        } else if (!state.isLocked) {
            bioAutoPrompted = false
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "دفترچه خصوصی",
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
                    if (state.isLockConfigured && !state.isLocked) {
                        IconButton(onClick = { viewModel.onEvent(JournalUiEvent.LockNow) }) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "قفل فوری"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (!state.isLocked) {
                FloatingActionButton(
                    onClick = { viewModel.onEvent(JournalUiEvent.OpenEditor(null)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "یادداشت جدید"
                    )
                }
            }
        }
    ) { innerPadding ->
        if (state.isLocked) {
            JournalPinLockGate(
                isBiometricAvailable = state.isBiometricEnabled && state.isBiometricAvailable && activity != null,
                pinError = state.pinError,
                onSubmitPin = { pin -> viewModel.onEvent(JournalUiEvent.SubmitPin(pin)) },
                onClearError = { viewModel.onEvent(JournalUiEvent.ClearPinError) },
                onTriggerBiometric = {
                    if (activity != null) {
                        lockManager.showBiometricPrompt(
                            activity = activity,
                            onSuccess = { viewModel.onEvent(JournalUiEvent.UnlockWithBiometricSuccess) },
                            onFallbackToPin = {},
                            onError = {}
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            JournalEntriesContent(
                state = state,
                onSearchChange = { viewModel.onEvent(JournalUiEvent.UpdateSearch(it)) },
                onOpenEntry = { viewModel.onEvent(JournalUiEvent.OpenEditor(it)) },
                onRequestDelete = { entryPendingDelete = it },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    }

    if (state.isEditorOpen) {
        JournalEditorDialog(
            initialEntry = state.editingEntry,
            onDismiss = { viewModel.onEvent(JournalUiEvent.CloseEditor) },
            onSave = { id, title, content, category ->
                viewModel.onEvent(JournalUiEvent.CreateOrUpdateEntry(id, title, content, category))
            }
        )
    }

    val pendingDelete = entryPendingDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { entryPendingDelete = null },
            title = { Text("حذف یادداشت", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "آیا از حذف «${pendingDelete.title}» مطمئن هستید؟ این عمل قابل بازگشت نیست.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.onEvent(JournalUiEvent.DeleteEntry(pendingDelete.id))
                        entryPendingDelete = null
                    }
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { entryPendingDelete = null }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun JournalPinLockGate(
    isBiometricAvailable: Boolean,
    pinError: String?,
    onSubmitPin: (String) -> Unit,
    onClearError: () -> Unit,
    onTriggerBiometric: () -> Unit,
    modifier: Modifier = Modifier
) {
    var enteredPin by remember { mutableStateOf("") }

    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "دفترچه قفل است",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "رمز عددی شخصی خود را وارد کنید",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        // PIN dots indicator (supports 4 to 6 digits)
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val dotsCount = maxOf(4, enteredPin.length)
            repeat(dotsCount) { idx ->
                val filled = idx < enteredPin.length
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(
                            if (filled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }

        if (!pinError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = pinError,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Built-in numeric keypad
        val keypadRows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            keypadRows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.forEach { digit ->
                        PinKeyButton(
                            label = digit.toPersianDigits(),
                            onClick = {
                                if (enteredPin.length < 6) {
                                    onClearError()
                                    enteredPin += digit
                                }
                            }
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isBiometricAvailable) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTriggerBiometric)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = "ورود با اثر انگشت",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(64.dp))
                }

                PinKeyButton(
                    label = "۰",
                    onClick = {
                        if (enteredPin.length < 6) {
                            onClearError()
                            enteredPin += "0"
                        }
                    }
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (enteredPin.isNotEmpty()) {
                                onClearError()
                                enteredPin = enteredPin.dropLast(1)
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "پاک کردن",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = {
                if (enteredPin.length >= 4) {
                    onSubmitPin(enteredPin)
                    enteredPin = ""
                }
            },
            enabled = enteredPin.length >= 4,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(0.7f)
        ) {
            Text("ورود به دفترچه", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MizanThemeExtras.colors.cardBorder),
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun JournalEntriesContent(
    state: JournalUiState,
    onSearchChange: (String) -> Unit,
    onOpenEntry: (JournalEntryEntity) -> Unit,
    onRequestDelete: (JournalEntryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!state.isLockConfigured) {
            item(key = "lock_hint") {
                MizanCard(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "قفل دفترچه هنوز تنظیم نشده است. از بخش «تنظیمات ← امنیت دفترچه» می‌توانید رمز عددی و اثر انگشت فعال کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "journal_search") {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("جستجو در عنوان و متن یادداشت‌ها...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(imageVector = Icons.Rounded.Close, contentDescription = "پاک کردن")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.entries.isEmpty()) {
            item(key = "journal_empty") {
                MizanCard {
                    Text(
                        text = if (state.searchQuery.isBlank()) {
                            "هنوز یادداشتی ثبت نشده است. با دکمه «+» لحظه‌های عمیق نماز، خواب‌های معنی‌دار، تلنگرها و دعاهای اجابت‌شده خود را ثبت کنید."
                        } else {
                            "یادداشتی مطابق جستجوی شما یافت نشد."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.entries, key = { "journal_${it.id}" }) { entry ->
                val cat = JournalCategory.fromKey(entry.category)
                val dateFa = runCatching {
                    HijriCalendarEngine.gregorianToJalali(LocalDate.parse(entry.logicalDate)).formatFa()
                }.getOrDefault(entry.logicalDate.toPersianDigits())

                MizanCard(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenEntry(entry) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = cat.titleFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = dateFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(
                                onClick = { onRequestDelete(entry) },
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

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (entry.content.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = entry.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item(key = "journal_bottom_spacer") {
            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalEditorDialog(
    initialEntry: JournalEntryEntity?,
    onDismiss: () -> Unit,
    onSave: (id: Long, title: String, content: String, category: String) -> Unit
) {
    var title by remember(initialEntry) { mutableStateOf(initialEntry?.title.orEmpty()) }
    var content by remember(initialEntry) { mutableStateOf(initialEntry?.content.orEmpty()) }
    var category by remember(initialEntry) {
        mutableStateOf(initialEntry?.category ?: JournalCategory.REFLECTION.key)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialEntry == null) "یادداشت جدید" else "ویرایش یادداشت",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    JournalCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat.key,
                            onClick = { category = cat.key },
                            label = { Text(cat.titleFa, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("شرح تجربه، خواب یا تلنگر") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(initialEntry?.id ?: 0L, title, content, category)
                },
                enabled = title.isNotBlank() || content.isNotBlank()
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}
