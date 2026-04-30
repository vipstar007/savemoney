package com.savemoney.app.di

import android.content.Context
import androidx.room.Room
import com.savemoney.app.data.local.AppDatabase
import com.savemoney.app.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .addMigrations(AppDatabase.MIGRATION_2_3)
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()
    @Provides fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()
    @Provides fun provideFundDao(db: AppDatabase): FundDao = db.fundDao()
    @Provides fun provideSalaryDao(db: AppDatabase): SalaryDao = db.salaryDao()
    @Provides fun provideMarketPriceDao(db: AppDatabase): MarketPriceDao = db.marketPriceDao()
    @Provides fun provideCommunityPostDao(db: AppDatabase): CommunityPostDao = db.communityPostDao()
}
