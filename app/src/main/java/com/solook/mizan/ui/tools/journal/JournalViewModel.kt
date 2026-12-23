package com.solook.mizan.ui.tools.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solook.mizan.data.local.db.JournalEntryEntity
import com.solook.mizan.data.local.prefs.UserPreferencesDataStore
import com.solook.mizan.data.repository.MizanRepository
import com.solook.mizan.data.security.JournalLockManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class JournalCategory(val key: String, val titleFa: String) {
    REFLECTION("REFLECTION", "تلنگر و مراقبه"),
    DREAM("DREAM", "خواب و رؤیا"),
    EXPERIENCE("EXPERIENCE", "تجربه باطنی"),
    GRATITUDE("GRATITUDE", "شکر و اجابت دعا");

    companion object {
        fun fromKey(key: String): JournalCategory =
            entries.firstOrNull { it.key == key } ?: REFLECTION
    }
}

data class JournalUiState(
    val isLocked: Boolean = false,
    val isLockConfigured: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val isBiometricAvailable: Boolean = false,
    val pinError: String? = null,
    val entries: List<JournalEntryEntity> = emptyList(),
    val searchQuery: String = "",
    val editingEntry: JournalEntryEntity? = null,
    val isEditorOpen: Boolean = false
)

sealed interface JournalUiEvent {
    data class SetBiometricAvailability(val available: Boolean) : JournalUiEvent
    data object UnlockWithBiometricSuccess : JournalUiEvent
    data class SubmitPin(val pin: String) : JournalUiEvent
    data object ClearPinError : JournalUiEvent
    data object LockNow : JournalUiEvent
    data class UpdateSearch(val query: String) : JournalUiEvent
    data class OpenEditor(val entry: JournalEntryEntity?) : JournalUiEvent
    data object CloseEditor : JournalUiEvent
    data class CreateOrUpdateEntry(
        val id: Long,
        val title: String,
        val content: String,
        val category: String
    ) : JournalUiEvent

    data class DeleteEntry(val id: Long) : JournalUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModel(
    private val repository: MizanRepository,
    private val prefs: UserPreferencesDataStore,
    private val lockManager: JournalLockManager
) : ViewModel() {

    private val isUnlockedSessionFlow = MutableStateFlow(false)
    private val isBiometricAvailableFlow = MutableStateFlow(false)
    private val pinErrorFlow = MutableStateFlow<String?>(null)
    private val searchQueryFlow = MutableStateFlow("")
    private val editingEntryFlow = MutableStateFlow<JournalEntryEntity?>(null)
    private val isEditorOpenFlow = MutableStateFlow(false)

    private val entriesFlow = searchQueryFlow.flatMapLatest { query ->
        repository.observeJournalEntries(query)
    }

    private val lockUiFlow = combine(
        prefs.settingsFlow,
        isUnlockedSessionFlow,
        isBiometricAvailableFlow,
        pinErrorFlow
    ) { settings, unlockedSession, bioAvailable, pinError ->
        val lockConfigured = settings.isJournalLockEnabled && settings.pinHashHex.isNotBlank()
        val locked = lockConfigured && !unlockedSession
        LockSlice(
            isLocked = locked,
            isLockConfigured = lockConfigured,
            isBiometricEnabled = settings.isBiometricEnabled && lockConfigured,
            isBiometricAvailable = bioAvailable,
            pinError = pinError
        )
    }

    private val editorUiFlow = combine(
        entriesFlow,
        searchQueryFlow,
        editingEntryFlow,
        isEditorOpenFlow
    ) { entries, query, editing, editorOpen ->
        EditorSlice(
            entries = entries,
            searchQuery = query,
            editingEntry = editing,
            isEditorOpen = editorOpen
        )
    }

    val uiState: StateFlow<JournalUiState> = combine(
        lockUiFlow,
        editorUiFlow
    ) { lock, editor ->
        JournalUiState(
            isLocked = lock.isLocked,
            isLockConfigured = lock.isLockConfigured,
            isBiometricEnabled = lock.isBiometricEnabled,
            isBiometricAvailable = lock.isBiometricAvailable,
            pinError = lock.pinError,
            entries = if (lock.isLocked) emptyList() else editor.entries,
            searchQuery = editor.searchQuery,
            editingEntry = editor.editingEntry,
            isEditorOpen = !lock.isLocked && editor.isEditorOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = JournalUiState()
    )

    fun onEvent(event: JournalUiEvent) {
        when (event) {
            is JournalUiEvent.SetBiometricAvailability -> {
                isBiometricAvailableFlow.value = event.available
            }

            JournalUiEvent.UnlockWithBiometricSuccess -> {
                pinErrorFlow.value = null
                isUnlockedSessionFlow.value = true
            }

            is JournalUiEvent.SubmitPin -> {
                viewModelScope.launch {
                    val settings = prefs.getCurrentSettings()
                    val valid = lockManager.verifyPin(
                        pin = event.pin,
                        storedHashHex = settings.pinHashHex,
                        storedSaltHex = settings.pinSaltHex
                    )
                    if (valid) {
                        pinErrorFlow.value = null
                        isUnlockedSessionFlow.value = true
                    } else {
                        pinErrorFlow.value = "رمز عددی واردشده نادرست است."
                    }
                }
            }

            JournalUiEvent.ClearPinError -> {
                pinErrorFlow.value = null
            }

            JournalUiEvent.LockNow -> {
                isEditorOpenFlow.value = false
                editingEntryFlow.value = null
                isUnlockedSessionFlow.value = false
            }

            is JournalUiEvent.UpdateSearch -> {
                searchQueryFlow.value = event.query
            }

            is JournalUiEvent.OpenEditor -> {
                editingEntryFlow.value = event.entry
                isEditorOpenFlow.value = true
            }

            JournalUiEvent.CloseEditor -> {
                isEditorOpenFlow.value = false
                editingEntryFlow.value = null
            }

            is JournalUiEvent.CreateOrUpdateEntry -> {
                val trimmedTitle = event.title.trim()
                val trimmedContent = event.content.trim()
                if (trimmedTitle.isEmpty() && trimmedContent.isEmpty()) return

                viewModelScope.launch {
                    val now = System.currentTimeMillis()
                    val existing = editingEntryFlow.value?.takeIf { it.id == event.id && event.id != 0L }
                    val logicalDateIso = existing?.logicalDate
                        ?: repository.resolveCurrentLogicalDateNow().toString()

                    val entity = JournalEntryEntity(
                        id = existing?.id ?: 0L,
                        logicalDate = logicalDateIso,
                        title = trimmedTitle.ifBlank { JournalCategory.fromKey(event.category).titleFa },
                        content = trimmedContent,
                        category = event.category,
                        createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                        updatedAtEpochMs = now
                    )
                    repository.upsertJournalEntry(entity)
                    isEditorOpenFlow.value = false
                    editingEntryFlow.value = null
                }
            }

            is JournalUiEvent.DeleteEntry -> {
                viewModelScope.launch {
                    repository.deleteJournalEntry(event.id)
                    if (editingEntryFlow.value?.id == event.id) {
                        isEditorOpenFlow.value = false
                        editingEntryFlow.value = null
                    }
                }
            }
        }
    }

    private data class LockSlice(
        val isLocked: Boolean,
        val isLockConfigured: Boolean,
        val isBiometricEnabled: Boolean,
        val isBiometricAvailable: Boolean,
        val pinError: String?
    )

    private data class EditorSlice(
        val entries: List<JournalEntryEntity>,
        val searchQuery: String,
        val editingEntry: JournalEntryEntity?,
        val isEditorOpen: Boolean
    )
}
