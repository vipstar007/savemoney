package com.savemoney.app.data.local.dao

import androidx.room.*
import com.savemoney.app.data.local.entity.SalaryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SalaryDao {
    @Query("SELECT * FROM salary_config WHERE isActive = 1 LIMIT 1")
    fun getActiveSalary(): Flow<SalaryEntity?>

    @Query("SELECT * FROM salary_config WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveSalarySuspend(): SalaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(salary: SalaryEntity): Long

    @Update
    suspend fun update(salary: SalaryEntity)

    @Query("UPDATE salary_config SET lastAllocatedMonth = :month WHERE id = :id")
    suspend fun updateLastAllocatedMonth(id: Long, month: String)
}
