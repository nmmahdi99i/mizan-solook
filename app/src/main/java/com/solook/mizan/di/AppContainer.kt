package com.solook.mizan.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.solook.mizan.data.backup.BackupManager
import com.solook.mizan.data.local.assets.OfflineAssetsLoader
import com.solook.mizan.data.local.db.MizanDatabase
import com.solook.mizan.data.local.prefs.UserPreferencesDataStore
import com.solook.mizan.data.repository.MizanRepository
import com.solook.mizan.data.security.JournalLockManager
import com.solook.mizan.ui.analytics.AnalyticsViewModel
import com.solook.mizan.ui.library.LibraryViewModel
import com.solook.mizan.ui.today.TodayViewModel
import com.solook.mizan.ui.tools.dua.DuaViewModel
import com.solook.mizan.ui.tools.journal.JournalViewModel
import com.solook.mizan.ui.tools.settings.SettingsViewModel
import com.solook.mizan.ui.tools.tasbih.TasbihViewModel

/**
 * Manual Dependency Injection container locking all singletons and ViewModel factories
 * without Hilt/Dagger overhead (SPEC.md Section 3.6).
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: MizanDatabase = MizanDatabase.create(appContext)
    val userPreferences: UserPreferencesDataStore = UserPreferencesDataStore(appContext)
    val assetsLoader: OfflineAssetsLoader = OfflineAssetsLoader(appContext)
    val backupManager: BackupManager = BackupManager(appContext, database, userPreferences)
    val lockManager: JournalLockManager = JournalLockManager()
    val repository: MizanRepository = MizanRepository(database, userPreferences, assetsLoader)

    val viewModelFactory: ViewModelProvider.Factory = MizanViewModelFactory(this)
}

class MizanViewModelFactory(
    private val container: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(TodayViewModel::class.java) ->
                TodayViewModel(
                    repository = container.repository,
                    prefs = container.userPreferences
                ) as T

            modelClass.isAssignableFrom(AnalyticsViewModel::class.java) ->
                AnalyticsViewModel(
                    repository = container.repository
                ) as T

            modelClass.isAssignableFrom(LibraryViewModel::class.java) ->
                LibraryViewModel(
                    repository = container.repository
                ) as T

            modelClass.isAssignableFrom(TasbihViewModel::class.java) ->
                TasbihViewModel(
                    repository = container.repository,
                    prefs = container.userPreferences
                ) as T

            modelClass.isAssignableFrom(DuaViewModel::class.java) ->
                DuaViewModel(
                    assetsLoader = container.assetsLoader,
                    repository = container.repository,
                    prefs = container.userPreferences
                ) as T

            modelClass.isAssignableFrom(JournalViewModel::class.java) ->
                JournalViewModel(
                    repository = container.repository,
                    prefs = container.userPreferences,
                    lockManager = container.lockManager
                ) as T

            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(
                    repository = container.repository,
                    prefs = container.userPreferences,
                    assetsLoader = container.assetsLoader,
                    backupManager = container.backupManager,
                    lockManager = container.lockManager
                ) as T

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
