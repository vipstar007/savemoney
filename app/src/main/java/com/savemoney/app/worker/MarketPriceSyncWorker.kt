package com.savemoney.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.savemoney.app.data.repository.MarketPriceRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class MarketPriceSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val marketPriceRepository: MarketPriceRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return marketPriceRepository.refreshPrices().fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() }
        )
    }
}
