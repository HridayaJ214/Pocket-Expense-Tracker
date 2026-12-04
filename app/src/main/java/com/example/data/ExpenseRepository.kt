package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExpenseRepository(private val dao: ExpenseDao) {

    val allExpenses: Flow<List<ExpenseEntity>> = dao.getAllExpenses()
    val allCategories: Flow<List<CategoryEntity>> = dao.getAllCategories()
    val allFriends: Flow<List<FriendEntity>> = dao.getAllFriends()
    val allSplits: Flow<List<ExpenseSplitEntity>> = dao.getAllSplits()
    val allSettlements: Flow<List<FriendSettlementEntity>> = dao.getAllSettlements()
    val userProfile: Flow<UserProfileEntity?> = dao.getUserProfile()

    fun getBudgetForMonth(monthYear: String): Flow<Double> {
        return dao.getBudgetForMonth(monthYear).map { it?.budgetAmount ?: 10000.0 }
    }

    suspend fun insertExpense(
        amount: Double,
        categoryName: String,
        categoryColorHex: String,
        notes: String = "",
        timestamp: Long = System.currentTimeMillis(),
        isSplit: Boolean = false,
        splits: List<ExpenseSplitEntity> = emptyList()
    ): Long {
        return dao.insertExpenseWithSplits(
            expense = ExpenseEntity(
                amount = amount,
                categoryName = categoryName,
                categoryColorHex = categoryColorHex,
                notes = notes,
                timestamp = timestamp,
                isSplit = isSplit
            ),
            splits = splits
        )
    }

    suspend fun updateExpense(
        id: Long,
        amount: Double,
        categoryName: String,
        categoryColorHex: String,
        notes: String,
        timestamp: Long,
        isSplit: Boolean,
        splits: List<ExpenseSplitEntity> = emptyList()
    ) {
        dao.updateExpenseWithSplits(
            expense = ExpenseEntity(
                id = id,
                amount = amount,
                categoryName = categoryName,
                categoryColorHex = categoryColorHex,
                notes = notes,
                timestamp = timestamp,
                isSplit = isSplit
            ),
            splits = splits
        )
    }

    suspend fun deleteExpense(id: Long) {
        dao.deleteExpenseWithSplits(id)
    }

    suspend fun getSplitsForExpense(expenseId: Long): List<ExpenseSplitEntity> {
        return dao.getSplitsForExpense(expenseId)
    }

    // Category operations
    suspend fun insertCategory(name: String, colorHex: String, iconName: String = "Category"): Long {
        return dao.insertCategory(
            CategoryEntity(
                name = name.trim(),
                colorHex = colorHex,
                iconName = iconName
            )
        )
    }

    suspend fun updateCategory(id: Long, name: String, colorHex: String, iconName: String = "Category") {
        dao.updateCategoryAndCascade(
            CategoryEntity(
                id = id,
                name = name.trim(),
                colorHex = colorHex,
                iconName = iconName
            )
        )
    }

    suspend fun deleteCategory(id: Long) {
        dao.deleteCategoryById(id)
    }

    // Friend operations
    suspend fun insertFriend(name: String, colorHex: String = "#C4B5FD"): Long {
        return dao.insertFriend(
            FriendEntity(
                name = name.trim(),
                colorHex = colorHex
            )
        )
    }

    suspend fun updateFriend(id: Long, name: String, colorHex: String) {
        dao.updateFriendAndCascade(
            FriendEntity(
                id = id,
                name = name.trim(),
                colorHex = colorHex
            )
        )
    }

    suspend fun deleteFriend(id: Long) {
        dao.deleteFriendAndLedger(id)
    }

    // Settlement operations
    suspend fun recordSettlement(
        friendId: Long,
        friendName: String,
        amount: Double,
        isPaymentToUser: Boolean,
        notes: String = "Settlement"
    ): Long {
        return dao.insertSettlement(
            FriendSettlementEntity(
                friendId = friendId,
                friendName = friendName,
                amount = amount,
                isPaymentToUser = isPaymentToUser,
                notes = notes,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    // Direct split / IOU operations
    suspend fun recordDirectSplit(
        friendId: Long,
        friendName: String,
        amount: Double,
        isUserOwed: Boolean,
        notes: String = "",
        categoryName: String = "General",
        categoryColorHex: String = "#8B5CF6"
    ): Long {
        return dao.insertSplit(
            ExpenseSplitEntity(
                expenseId = 0L,
                friendId = friendId,
                friendName = friendName,
                shareAmount = amount,
                isUserOwed = isUserOwed,
                notes = notes,
                timestamp = System.currentTimeMillis(),
                categoryName = categoryName,
                categoryColorHex = categoryColorHex
            )
        )
    }

    suspend fun deleteSplit(id: Long) {
        dao.deleteSplitById(id)
    }

    suspend fun deleteSettlement(id: Long) {
        dao.deleteSettlementById(id)
    }

    // Budget
    suspend fun setBudget(monthYear: String, amount: Double) {
        dao.setBudget(BudgetEntity(monthYear = monthYear, budgetAmount = amount))
    }

    // User Profile
    suspend fun saveUserProfile(profile: UserProfileEntity) {
        dao.upsertUserProfile(profile.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }
}
