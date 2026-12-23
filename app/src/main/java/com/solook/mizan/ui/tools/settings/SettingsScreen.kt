package com.solook.mizan.ui.tools.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solook.mizan.data.local.prefs.AppThemeMode
import com.solook.mizan.data.security.JournalLockManager
import com.solook.mizan.domain.engine.toPersianDigits
import com.solook.mizan.ui.components.MizanCard
import com.solook.mizan.ui.components.MizanSectionHeader
import com.solook.mizan.ui.theme.MizanThemeExtras

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val extras = MizanThemeExtras.colors

    var showCustomCoordsDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(SettingsUiEvent.ExportBackup(uri))
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(SettingsUiEvent.ImportBackup(uri))
        }
    }

    LaunchedEffect(context) {
        val bioAvailable = JournalLockManager().isBiometricAvailable(context)
        viewModel.onEvent(SettingsUiEvent.SetBiometricAvailability(bioAvailable))
    }

    LaunchedEffect(state.backupStatusMessage) {
        val msg = state.backupStatusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.onEvent(SettingsUiEvent.ClearStatusMessage)
        }
    }

    val settings = state.settings

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "تنظیمات و پشتیبان‌گیری",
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Appearance & Discreet Mode
            item(key = "section_appearance") {
                MizanSectionHeader(title = "ظاهر و حریم خصوصی نمایش")
            }

            item(key = "appearance_card") {
                MizanCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تم اپلیکیشن (روشن / تاریک)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.onEvent(SettingsUiEvent.SetThemeMode(mode)) },
                                label = { Text(mode.titleFa, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = extras.cardBorder
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "حالت نمایش محتاطانه (Discreet Mode)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "عناوین حساس (مانند جن و لغزش‌ها) را با عبارات عمومی جایگزین می‌کند",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.isDiscreetMode,
                            onCheckedChange = { viewModel.onEvent(SettingsUiEvent.ToggleDiscreetMode) }
                        )
                    }
                }
            }

            // 2. Offline Prayer City & Custom Coordinates
            item(key = "section_location") {
                MizanSectionHeader(
                    title = "شهر اوقات شرعی (روش دانشگاه تهران)",
                    subtitle = "محاسبه ۱۰۰٪ آفلاین بدون نیاز به GPS یا اینترنت"
                )
            }

            item(key = "location_card") {
                MizanCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val activeCityText = if (settings.useCustomCoordinates) {
                                "${settings.customCityName} (مختصات دستی)"
                            } else {
                                state.cities.firstOrNull { it.id == settings.selectedCityId }?.nameFa ?: "تهران"
                            }
                            Text(
                                text = "موقعیت فعال: $activeCityText",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = { showCustomCoordsDialog = true }) {
                            Text("مختصات دستی")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.cities.forEach { city ->
                            val selected = !settings.useCustomCoordinates && settings.selectedCityId == city.id
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onEvent(SettingsUiEvent.SelectCity(city.id)) },
                                label = { Text(city.nameFa, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // 3. Logical Day Boundary & Hijri Offset
            item(key = "section_calendar") {
                MizanSectionHeader(
                    title = "مرز روز شرعی و تقویم قمری",
                    subtitle = "برای حفظ استریک نماز عشا و نماز شب در نیمه‌شب"
                )
            }

            item(key = "calendar_card") {
                MizanCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "زمان تغییر روز منطقی",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !settings.useFajrAsDayBoundary && settings.dayBoundaryHour == 4,
                            onClick = { viewModel.onEvent(SettingsUiEvent.SetDayBoundary(false, 4, 0)) },
                            label = { Text("ساعت ۰۴:۰۰ بامداد (پیش‌فرض)") }
                        )
                        FilterChip(
                            selected = !settings.useFajrAsDayBoundary && settings.dayBoundaryHour == 3,
                            onClick = { viewModel.onEvent(SettingsUiEvent.SetDayBoundary(false, 3, 0)) },
                            label = { Text("ساعت ۰۳:۰۰ بامداد") }
                        )
                        FilterChip(
                            selected = settings.useFajrAsDayBoundary,
                            onClick = { viewModel.onEvent(SettingsUiEvent.SetDayBoundary(true, 4, 0)) },
                            label = { Text("دقیقاً اذان صبح شهر") }
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = extras.cardBorder
                    )

                    Text(
                        text = "اصلاح هلال ماه قمری (آفست روز):",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(-1 to "۱- روز", 0 to "بدون تغییر (۰)", 1 to "۱+ روز").forEach { (offset, label) ->
                            FilterChip(
                                selected = settings.hijriOffsetDays == offset,
                                onClick = { viewModel.onEvent(SettingsUiEvent.SetHijriOffset(offset)) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // 4. Journal Security (PIN + Biometric)
            item(key = "section_security") {
                MizanSectionHeader(title = "امنیت دفترچه خصوصی")
            }

            item(key = "security_card") {
                MizanCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (settings.isJournalLockEnabled) "قفل دفترچه فعال است" else "قفل دفترچه غیرفعال است",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (settings.isBiometricEnabled) {
                                        "محافظت‌شده با رمز عددی (SHA-256) و اثر انگشت"
                                    } else if (settings.isJournalLockEnabled) {
                                        "محافظت‌شده با رمز عددی (SHA-256 نمک‌دار)"
                                    } else {
                                        "توصیه می‌شود برای یادداشت‌ها و خواب‌ها رمز بگذارید"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showPinSetupDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (settings.isJournalLockEnabled) "تغییر رمز / اثر انگشت" else "تنظیم رمز دفترچه")
                        }
                        if (settings.isJournalLockEnabled) {
                            OutlinedButton(
                                onClick = { viewModel.onEvent(SettingsUiEvent.DisableJournalLock) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("حذف قفل")
                            }
                        }
                    }
                }
            }

            // 5. Offline JSON Backup & Restore (SAF)
            item(key = "section_backup") {
                MizanSectionHeader(
                    title = "پشتیبان‌گیری و بازیابی آفلاین (JSON)",
                    subtitle = "ذخیره کل دیتابیس، تاریخچه چله‌ها و یادداشت‌ها بدون نیاز به سرور"
                )
            }

            item(key = "backup_card") {
                MizanCard {
                    if (state.isBackupBusy) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("در حال پردازش فایل بکاپ...", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    exportLauncher.launch(viewModel.defaultBackupFileName())
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Backup,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("خروجی JSON")
                            }

                            OutlinedButton(
                                onClick = {
                                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("بازیابی بکاپ")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "نکته امنیتی: رمز عبور (PIN) دفترچه در فایل بکاپ ذخیره نمی‌شود تا امنیت هر دستگاه مستقل باقی بماند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "settings_bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showCustomCoordsDialog) {
        CustomCoordinatesDialog(
            initialName = settings.customCityName,
            initialLat = settings.customLatitude,
            initialLng = settings.customLongitude,
            initialTz = settings.customTzOffsetHours,
            onDismiss = { showCustomCoordsDialog = false },
            onSave = { name, lat, lng, tz ->
                viewModel.onEvent(SettingsUiEvent.SaveCustomCoordinates(name, lat, lng, tz))
                showCustomCoordsDialog = false
            }
        )
    }

    if (showPinSetupDialog) {
        ConfigurePinDialog(
            isBiometricAvailable = state.isBiometricAvailable,
            initialBiometric = settings.isBiometricEnabled,
            onDismiss = { showPinSetupDialog = false },
            onConfirm = { pin, enableBio ->
                viewModel.onEvent(SettingsUiEvent.ConfigureJournalPin(pin, enableBio))
                showPinSetupDialog = false
            }
        )
    }
}

@Composable
private fun CustomCoordinatesDialog(
    initialName: String,
    initialLat: Double,
    initialLng: Double,
    initialTz: Double,
    onDismiss: () -> Unit,
    onSave: (name: String, lat: Double, lng: Double, tz: Double) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var latText by remember { mutableStateOf(initialLat.toString()) }
    var lngText by remember { mutableStateOf(initialLng.toString()) }
    var tzText by remember { mutableStateOf(initialTz.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مختصات جغرافیایی دستی", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام شهر یا منطقه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it; errorText = null },
                    label = { Text("عرض جغرافیایی (Latitude)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lngText,
                    onValueChange = { lngText = it; errorText = null },
                    label = { Text("طول جغرافیایی (Longitude)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tzText,
                    onValueChange = { tzText = it; errorText = null },
                    label = { Text("اختلاف ساعت با UTC (ایران: 3.5)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.trim().toDoubleOrNull()
                    val lng = lngText.trim().toDoubleOrNull()
                    val tz = tzText.trim().toDoubleOrNull()
                    if (lat == null || lng == null || tz == null) {
                        errorText = "لطفاً اعداد معتبر انگلیسی وارد کنید (مثلاً 35.6892)."
                    } else {
                        onSave(name, lat, lng, tz)
                    }
                }
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
private fun ConfigurePinDialog(
    isBiometricAvailable: Boolean,
    initialBiometric: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (pin: String, enableBiometric: Boolean) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var enableBiometric by remember { mutableStateOf(initialBiometric && isBiometricAvailable) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تنظیم قفل دفترچه خصوصی", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 6 && it.all(Char::isDigit)) {
                            pin = it
                            errorText = null
                        }
                    },
                    label = { Text("رمز عددی جدید (۴ تا ۶ رقم)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        if (it.length <= 6 && it.all(Char::isDigit)) {
                            confirmPin = it
                            errorText = null
                        }
                    },
                    label = { Text("تکرار رمز عددی") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isBiometricAvailable) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ورود سریع با اثر انگشت",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Switch(
                            checked = enableBiometric,
                            onCheckedChange = { enableBiometric = it }
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length !in 4..6 -> errorText = "رمز عددی باید بین ۴ تا ۶ رقم باشد."
                        pin != confirmPin -> errorText = "رمز و تکرار آن یکسان نیستند."
                        else -> onConfirm(pin, enableBiometric)
                    }
                }
            ) {
                Text("ذخیره قفل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
