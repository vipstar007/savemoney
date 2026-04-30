package com.savemoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,       // emoji icon e.g. "🍔"
    val color: String,      // hex color e.g. "#FF5722"
    val type: String,       // "INCOME" | "EXPENSE" | "BOTH"
    val isDefault: Boolean = false
)
