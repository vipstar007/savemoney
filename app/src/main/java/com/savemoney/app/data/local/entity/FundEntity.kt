package com.savemoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "funds")
data class FundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,               // emoji icon
    val color: String,              // hex color
    val targetAmount: Double = 0.0,
    val currentAmount: Double = 0.0,
    val fundType: String = "BASIC", // "BASIC" | "SAVING" | "DAILY"
    val monthlyAllocation: Double = 0.0,
    val allocationPercent: Float = 0f,
    val parentId: Long? = null,
    val notifyDailyBalance: Boolean = false,
    val notifyThreshold: Double = 0.0,
    val deadline: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * Vai trò logic của quỹ – dùng để nhận diện quỹ thay cho hard-code tên.
     * Giá trị: "NEEDS" | "WANTS" | "SAVINGS" | "EMERGENCY" | "INVEST" | ""
     * Quỹ gốc "Nhu cầu thiết yếu" có fundRole = "NEEDS".
     */
    val fundRole: String = "",
    /**
     * true nếu đây là quỹ do hệ thống tạo (seed lúc onboarding).
     * Quỹ system có thể đổi tên/icon nhưng không được xóa.
     */
    val isSystemFund: Boolean = false
)
