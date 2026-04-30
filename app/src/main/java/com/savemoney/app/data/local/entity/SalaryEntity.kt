package com.savemoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "salary_config")
data class SalaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val dayOfMonth: Int,    // 1-31
    val currency: String = "VND",
    val isActive: Boolean = true,
    val lastAllocatedMonth: String = "" // "2024-03"
)
