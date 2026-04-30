package com.savemoney.app

import android.app.Application
import androidx.work.*
import com.google.android.gms.ads.MobileAds
import com.savemoney.app.worker.DailyBalanceWorker
import com.savemoney.app.worker.MarketPriceSyncWorker
import dagger.hilt.android.HiltAndroidApp
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import androidx.hilt.work.HiltWorkerFactory

@HiltAndroidApp
class SaveMoneyApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        MobileAds.initialize(this)
        scheduleWorkers()
    }

    private fun scheduleWorkers() {
        val workManager = WorkManager.getInstance(this)

        // Daily balance check every 24 hours
        val dailyBalanceRequest = PeriodicWorkRequestBuilder<DailyBalanceWorker>(
            24, TimeUnit.HOURS
        ).setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .build()
        ).build()

        workManager.enqueueUniquePeriodicWork(
            "daily_balance_check",
            ExistingPeriodicWorkPolicy.KEEP,
            dailyBalanceRequest
        )

        // Market price sync twice a day
        val marketSyncRequest = PeriodicWorkRequestBuilder<MarketPriceSyncWorker>(
            12, TimeUnit.HOURS
        ).setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
        ).build()

        workManager.enqueueUniquePeriodicWork(
            "market_price_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            marketSyncRequest
        )
    }
}
