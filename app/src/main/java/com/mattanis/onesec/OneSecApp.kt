package com.mattanis.onesec

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.mattanis.onesec.core.data.AnalyticsRepository
import com.mattanis.onesec.core.data.AndroidInstalledAppsProvider
import com.mattanis.onesec.core.data.DataStoreOneSecRepository
import com.mattanis.onesec.core.data.InstalledAppsProvider
import com.mattanis.onesec.core.data.LimitRepository
import com.mattanis.onesec.core.data.OneSecRepository
import com.mattanis.onesec.core.data.RoomAnalyticsRepository
import com.mattanis.onesec.core.data.RoomLimitRepository
import com.mattanis.onesec.core.data.db.OneSecDatabase
import com.mattanis.onesec.service.ForegroundUsageTracker
import com.mattanis.onesec.service.InterceptionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val Context.oneSecDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "onesec_preferences",
)

class OneSecApp : Application() {
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: OneSecDatabase by lazy {
        OneSecDatabase.build(applicationContext)
    }

    val repository: OneSecRepository by lazy {
        DataStoreOneSecRepository(applicationContext.oneSecDataStore)
    }

    val analyticsRepository: AnalyticsRepository by lazy {
        RoomAnalyticsRepository(database.interceptionEventDao())
    }

    val limitRepository: LimitRepository by lazy {
        RoomLimitRepository(
            groupDao = database.limitGroupDao(),
            sessionDao = database.appUsageSessionDao(),
            blockDao = database.blockEventDao(),
            unlockDao = database.phoneUnlockDao(),
        )
    }

    val installedAppsProvider: InstalledAppsProvider by lazy {
        AndroidInstalledAppsProvider(applicationContext)
    }

    val interceptionEngine: InterceptionEngine by lazy {
        InterceptionEngine(selfPackageName = packageName)
    }

    val usageTracker: ForegroundUsageTracker by lazy {
        ForegroundUsageTracker()
    }

    companion object {
        fun from(context: Context): OneSecApp =
            context.applicationContext as OneSecApp
    }
}
