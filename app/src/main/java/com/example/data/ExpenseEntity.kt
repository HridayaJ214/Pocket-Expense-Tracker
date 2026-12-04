package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val categoryName: String,
    val categoryColorHex: String,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isSplit: Boolean = false
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val colorHex: String,
    val iconName: String = "Category",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "friends")
data class FriendEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val colorHex: String = "#C4B5FD",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expense_splits")
data class ExpenseSplitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val expenseId: Long = 0, // 0 for direct split / IOU not tied to main expense
    val friendId: Long,
    val friendName: String,
    val shareAmount: Double,
    val isUserOwed: Boolean = true, // true: friend owes user; false: user owes friend
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val categoryName: String = "General",
    val categoryColorHex: String = "#8B5CF6"
)

@Entity(tableName = "friend_settlements")
data class FriendSettlementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val friendId: Long,
    val friendName: String,
    val amount: Double,
    val isPaymentToUser: Boolean = true, // true: friend paid user; false: user paid friend
    val notes: String = "Settlement",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "monthly_budget")
data class BudgetEntity(
    @PrimaryKey
    val monthYear: String, // format: "YYYY-MM"
    val budgetAmount: Double
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val fullName: String = "",
    val profilePhotoPath: String = "",
    val contactNumber: String = "",
    val email: String = "",
    val age: String = "",
    val gender: String = "",
    val occupation: String = "",
    val upiId: String = "",
    val paymentNote: String = "",
    val paymentQrPath: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

