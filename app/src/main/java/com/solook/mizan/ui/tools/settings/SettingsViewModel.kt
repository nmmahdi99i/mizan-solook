package com.solook.mizan.ui.tools.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solook.mizan.data.backup.BackupManager
import com.solook.mizan.data.local.assets.IranCityDto
import com.solook.mizan.data.local.assets.OfflineAssetsLoader
import com.solook.mizan.data.local.prefs.AppThemeMode
import com.solook.mizan.data.local.prefs.UserPreferencesDataStore
import com.solook.mizan.data.local.prefs.UserSettings
import com.solook.mizan.data.repository.MizanRepository
import com.solook.mizan.data.security.JournalLockManager
import com.solook.mizan.domain.engine.toPersianDigits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val cities: List<IranCityDto> = emptyList(),
    val backupStatusMessage: String? = null,
    val isBackupBusy: Boolean = false,
    val isBiometricAvailable: Boolean = false
)

sealed interface SettingsUiEvent {
    data class SetBiometricAvailability(val available: Boolean) : SettingsUiEvent
    data class SetThemeMode(val mode: AppThemeMode) : SettingsUiEvent
    data object ToggleDiscreetMode : SettingsUiEvent
    data object ToggleLowEnergyMode : SettingsUiEvent
    data class SelectCity(val cityId: String) : SettingsUiEvent
    data class SaveCustomCoordinates(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val tzOffsetHours: Double
    ) : SettingsUiEvent

    data class SetDayBoundary(val useFajr: Boolean, val hour: Int, val minute: Int) : SettingsUiEvent
    data class SetHijriOffset(val offsetDays: Int) : SettingsUiEvent
    data class ConfigureJournalPin(val pin: String, val enableBiometric: Boolean) : SettingsUiEvent
    data object DisableJournalLock : SettingsUiEvent
    data class ExportBackup(val uri: Uri) : SettingsUiEvent
    data class ImportBackup(val uri: Uri) : SettingsUiEvent
    data object ClearStatusMessage : SettingsUiEvent
}

class SettingsViewModel(
    private val repository: MizanRepository,
    private val prefs: UserPreferencesDataStore,
    private val assetsLoader: OfflineAssetsLoader,
    private val backupManager: BackupManager,
    private val lockManager: JournalLockManager
) : ViewModel() {

    private val citiesList: List<IranCityDto> = assetsLoader.loadCities()
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val isBackupBusyFlow = MutableStateFlow(false)
    private val isBiometricAvailableFlow = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        prefs.settingsFlow,
        statusMessageFlow,
        isBackupBusyFlow,
        isBiometricAvailableFlow
    ) { settings, statusMsg, busy, bioAvailable ->
        SettingsUiState(
            settings = settings,
            cities = citiesList,
            backupStatusMessage = statusMsg,
            isBackupBusy = busy,
            isBiometricAvailable = bioAvailable
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SettingsUiState(cities = citiesList)
    )

    fun defaultBackupFileName(): String = backupManager.defaultBackupFileName()

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            is SettingsUiEvent.SetBiometricAvailability -> {
                isBiometricAvailableFlow.value = event.available
            }

            is SettingsUiEvent.SetThemeMode -> {
                viewModelScope.launch { prefs.setThemeMode(event.mode) }
            }

            SettingsUiEvent.ToggleDiscreetMode -> {
                viewModelScope.launch {
                    prefs.setDiscreetMode(!uiState.value.settings.isDiscreetMode)
                }
            }

            SettingsUiEvent.ToggleLowEnergyMode -> {
                viewModelScope.launch {
                    prefs.setLowEnergyMode(!uiState.value.settings.isLowEnergyMode)
                    val today = repository.resolveCurrentLogicalDateNow()
                    repository.recalculateDateAndRippleForward(today, today)
                }
            }

            is SettingsUiEvent.SelectCity -> {
                viewModelScope.launch {
                    prefs.selectCity(event.cityId)
                    repository.ensureInitializedAndCatchUp()
                }
            }

            is SettingsUiEvent.SaveCustomCoordinates -> {
                viewModelScope.launch {
                    prefs.saveCustomCoordinates(
                        name = event.name,
                        latitude = event.latitude,
                        longitude = event.longitude,
                        tzOffsetHours = event.tzOffsetHours
                    )
                    repository.ensureInitializedAndCatchUp()
                    statusMessageFlow.value = "مختصات جغرافیایی دستی ذخیره شد."
                }
            }

            is SettingsUiEvent.SetDayBoundary -> {
                viewModelScope.launch {
                    prefs.setDayBoundary(event.useFajr, event.hour, event.minute)
                    repository.ensureInitializedAndCatchUp()
                }
            }

            is SettingsUiEvent.SetHijriOffset -> {
                viewModelScope.launch {
                    prefs.setHijriOffset(event.offsetDays)
                    val today = repository.resolveCurrentLogicalDateNow()
                    repository.recalculateDateAndRippleForward(today, today)
                }
            }

            is SettingsUiEvent.ConfigureJournalPin -> {
                val cleanPin = event.pin.trim()
                if (cleanPin.length !in 4..6 || !cleanPin.all { it.isDigit() }) {
                    statusMessageFlow.value = "رمز عددی باید بین ۴ تا ۶ رقم باشد."
                    return
                }
                viewModelScope.launch {
                    val hashed = lockManager.hashPin(cleanPin)
                    prefs.saveJournalLock(
                        pinHashHex = hashed.hashHex,
                        pinSaltHex = hashed.saltHex,
                        enableBiometric = event.enableBiometric && uiState.value.isBiometricAvailable
                    )
                    statusMessageFlow.value = "قفل دفترچه خصوصی با موفقیت فعال شد."
                }
            }

            SettingsUiEvent.DisableJournalLock -> {
                viewModelScope.launch {
                    prefs.disableJournalLock()
                    statusMessageFlow.value = "قفل دفترچه خصوصی غیرفعال شد."
                }
            }

            is SettingsUiEvent.ExportBackup -> {
                viewModelScope.launch {
                    isBackupBusyFlow.value = true
                    val result = backupManager.exportToUri(event.uri)
                    isBackupBusyFlow.value = false
                    statusMessageFlow.value = result.fold(
                        onSuccess = { summary ->
                            val snaps = summary.snapshotsCount.toString().toPersianDigits()
                            val notes = summary.journalEntriesCount.toString().toPersianDigits()
                            "پشتیبان‌گیری JSON انجام شد ($snaps روز تاریخچه و $notes یادداشت)."
                        },
                        onFailure = { err ->
                            "خطا در پشتیبان‌گیری: ${err.message ?: "نامشخص"}"
                        }
                    )
                }
            }

            is SettingsUiEvent.ImportBackup -> {
                viewModelScope.launch {
                    isBackupBusyFlow.value = true
                    val result = backupManager.restoreFromUri(event.uri)
                    if (result.isSuccess) {
                        repository.ensureInitializedAndCatchUp()
                    }
                    isBackupBusyFlow.value = false
                    statusMessageFlow.value = result.fold(
                        onSuccess = { summary ->
                            val snaps = summary.snapshotsCount.toString().toPersianDigits()
                            val notes = summary.journalEntriesCount.toString().toPersianDigits()
                            "بازیابی کامل انجام شد ($snaps اسنپ‌شات و $notes یادداشت). لطفاً در صورت نیاز قفل دفترچه را مجدد تنظیم کنید."
                        },
                        onFailure = { err ->
                            "خطا در بازیابی بکاپ: ${err.message ?: "فرمت فایل نامعتبر است"}"
                        }
                    )
                }
            }

            SettingsUiEvent.ClearStatusMessage -> {
                statusMessageFlow.value = null
            }
        }
    }
}
