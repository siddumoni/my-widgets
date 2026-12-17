package com.aura.widgets

import android.app.Application
import androidx.room.Room
import com.aura.widgets.data.AuraDb
import com.aura.widgets.data.DesignRepository
import com.aura.widgets.data.SecretStore
import com.aura.widgets.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Hand-rolled dependency container: no annotation processing beyond Room, keeps cold start fast. */
class AppContainer(app: Application) {
    val db: AuraDb = Room.databaseBuilder(app, AuraDb::class.java, "aura.db").build()
    val repo = DesignRepository(db)
    val settings = SettingsStore(app)
    val secrets = SecretStore(app)
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

class AuraApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch { container.repo.seedTemplates() }
    }
}
