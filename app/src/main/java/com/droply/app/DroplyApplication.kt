package com.droply.app

import android.app.Application
import com.droply.app.data.local.db.DroplyDatabase
import com.droply.app.data.local.files.LocalVaultFileManager
import com.droply.app.data.local.prefs.UserPreferencesRepository
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.usecase.BackupExportUseCase
import com.droply.app.domain.usecase.BackupImportUseCase
import com.droply.app.domain.usecase.IngestShareUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DroplyApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedAutoArchive: Boolean = true

    @Volatile
    private var cachedWifiOnly: Boolean = false

    val database: DroplyDatabase by lazy {
        DroplyDatabase.getInstance(this)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(this)
    }

    val fileManager: LocalVaultFileManager by lazy {
        LocalVaultFileManager(this)
    }

    val dropRepository: DropRepository by lazy {
        DropRepository(
            database = database,
            fileManager = fileManager,
            appContext = this,
            autoArchiveProvider = { cachedAutoArchive },
            wifiOnlyProvider = { cachedWifiOnly }
        )
    }

    val ingestShareUseCase: IngestShareUseCase by lazy {
        IngestShareUseCase(repository = dropRepository)
    }

    val backupExportUseCase: BackupExportUseCase by lazy {
        BackupExportUseCase(context = this, database = database)
    }

    val backupImportUseCase: BackupImportUseCase by lazy {
        BackupImportUseCase(context = this, database = database)
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            DroplyDatabase.seedDefaults(database)
            preferencesRepository.preferences.collect { prefs ->
                cachedAutoArchive = prefs.autoArchiveLinks
                cachedWifiOnly = prefs.autoArchiveWifiOnly
            }
        }
    }
}
