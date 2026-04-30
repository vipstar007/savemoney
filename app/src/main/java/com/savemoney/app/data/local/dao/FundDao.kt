package com.savemoney.app.data.local.dao

import androidx.room.*
import com.savemoney.app.data.local.entity.FundEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FundDao {
    @Query("SELECT * FROM funds ORDER BY name ASC")
    fun getAllFunds(): Flow<List<FundEntity>>

    @Query("SELECT * FROM funds WHERE parentId IS NULL ORDER BY createdAt ASC")
    fun getRootFunds(): Flow<List<FundEntity>>

    @Query("SELECT * FROM funds WHERE parentId = :parentId ORDER BY createdAt ASC")
    fun getChildFunds(parentId: Long): Flow<List<FundEntity>>

    @Query("SELECT * FROM funds WHERE fundRole = :role LIMIT 1")
    suspend fun getFundByRole(role: String): FundEntity?

    @Query("SELECT * FROM funds WHERE fundType = :type ORDER BY name ASC")
    fun getFundsByType(type: String): Flow<List<FundEntity>>

    @Query("SELECT * FROM funds WHERE id = :id")
    suspend fun getFundById(id: Long): FundEntity?

    @Query("SELECT * FROM funds WHERE notifyDailyBalance = 1")
    suspend fun getFundsWithNotification(): List<FundEntity>

    @Query("UPDATE funds SET currentAmount = currentAmount + :amount WHERE id = :fundId")
    suspend fun addToFund(fundId: Long, amount: Double)

    @Query("UPDATE funds SET currentAmount = currentAmount - :amount WHERE id = :fundId")
    suspend fun deductFromFund(fundId: Long, amount: Double)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(fund: FundEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(funds: List<FundEntity>)

    @Update
    suspend fun update(fund: FundEntity)

    @Delete
    suspend fun delete(fund: FundEntity)

    @Query("SELECT SUM(currentAmount) FROM funds")
    fun getTotalFundBalance(): Flow<Double?>
}
