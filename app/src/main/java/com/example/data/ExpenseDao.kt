package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    // === Expenses ===
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: Long): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Transaction
    suspend fun insertExpenseWithSplits(
        expense: ExpenseEntity,
        splits: List<ExpenseSplitEntity>
    ): Long {
        val expenseId = insertExpense(expense)
        if (expense.isSplit && splits.isNotEmpty()) {
            val splitsWithId = splits.map {
                it.copy(
                    expenseId = expenseId,
                    categoryName = expense.categoryName,
                    categoryColorHex = expense.categoryColorHex
                )
            }
            insertSplits(splitsWithId)
        }
        return expenseId
    }

    @Transaction
    suspend fun updateExpenseWithSplits(
        expense: ExpenseEntity,
        splits: List<ExpenseSplitEntity>
    ) {
        updateExpense(expense)
        deleteSplitsByExpenseId(expense.id)
        if (expense.isSplit && splits.isNotEmpty()) {
            val splitsWithId = splits.map {
                it.copy(
                    expenseId = expense.id,
                    categoryName = expense.categoryName,
                    categoryColorHex = expense.categoryColorHex
                )
            }
            insertSplits(splitsWithId)
        }
    }

    @Transaction
    suspend fun deleteExpenseWithSplits(expenseId: Long) {
        deleteSplitsByExpenseId(expenseId)
        deleteExpenseById(expenseId)
    }

    // === Categories ===
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("UPDATE expenses SET categoryName = :newName, categoryColorHex = :newColorHex WHERE categoryName = :oldName")
    suspend fun updateExpenseCategory(oldName: String, newName: String, newColorHex: String)

    @Query("UPDATE expense_splits SET categoryName = :newName, categoryColorHex = :newColorHex WHERE categoryName = :oldName")
    suspend fun updateSplitCategory(oldName: String, newName: String, newColorHex: String)

    @Transaction
    suspend fun updateCategoryAndCascade(category: CategoryEntity) {
        val existing = getCategoryById(category.id)
        updateCategory(category)
        if (existing != null && (existing.name != category.name || existing.colorHex != category.colorHex)) {
            updateExpenseCategory(existing.name, category.name, category.colorHex)
            updateSplitCategory(existing.name, category.name, category.colorHex)
        }
    }

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int

    // === Friends ===
    @Query("SELECT * FROM friends ORDER BY name ASC")
    fun getAllFriends(): Flow<List<FriendEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFriend(friend: FriendEntity): Long

    @Update
    suspend fun updateFriend(friend: FriendEntity)

    @Query("UPDATE expense_splits SET friendName = :newName WHERE friendId = :friendId")
    suspend fun updateSplitFriendName(friendId: Long, newName: String)

    @Query("UPDATE friend_settlements SET friendName = :newName WHERE friendId = :friendId")
    suspend fun updateSettlementFriendName(friendId: Long, newName: String)

    @Transaction
    suspend fun updateFriendAndCascade(friend: FriendEntity) {
        updateFriend(friend)
        updateSplitFriendName(friend.id, friend.name)
        updateSettlementFriendName(friend.id, friend.name)
    }

    @Query("DELETE FROM friends WHERE id = :id")
    suspend fun deleteFriendById(id: Long)

    @Transaction
    suspend fun deleteFriendAndLedger(friendId: Long) {
        deleteSplitsByFriendId(friendId)
        deleteSettlementsByFriendId(friendId)
        deleteFriendById(friendId)
    }

    // === Splits ===
    @Query("SELECT * FROM expense_splits ORDER BY timestamp DESC")
    fun getAllSplits(): Flow<List<ExpenseSplitEntity>>

    @Query("SELECT * FROM expense_splits WHERE expenseId = :expenseId")
    suspend fun getSplitsForExpense(expenseId: Long): List<ExpenseSplitEntity>

    @Query("SELECT * FROM expense_splits WHERE friendId = :friendId ORDER BY timestamp DESC")
    fun getSplitsForFriend(friendId: Long): Flow<List<ExpenseSplitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplits(splits: List<ExpenseSplitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplit(split: ExpenseSplitEntity): Long

    @Query("DELETE FROM expense_splits WHERE id = :id")
    suspend fun deleteSplitById(id: Long)

    @Query("DELETE FROM expense_splits WHERE expenseId = :expenseId")
    suspend fun deleteSplitsByExpenseId(expenseId: Long)

    @Query("DELETE FROM expense_splits WHERE friendId = :friendId")
    suspend fun deleteSplitsByFriendId(friendId: Long)

    // === Settlements ===
    @Query("SELECT * FROM friend_settlements ORDER BY timestamp DESC")
    fun getAllSettlements(): Flow<List<FriendSettlementEntity>>

    @Query("SELECT * FROM friend_settlements WHERE friendId = :friendId ORDER BY timestamp DESC")
    fun getSettlementsForFriend(friendId: Long): Flow<List<FriendSettlementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettlement(settlement: FriendSettlementEntity): Long

    @Query("DELETE FROM friend_settlements WHERE id = :id")
    suspend fun deleteSettlementById(id: Long)

    @Query("DELETE FROM friend_settlements WHERE friendId = :friendId")
    suspend fun deleteSettlementsByFriendId(friendId: Long)

    // === Budget ===
    @Query("SELECT * FROM monthly_budget WHERE monthYear = :monthYear LIMIT 1")
    fun getBudgetForMonth(monthYear: String): Flow<BudgetEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setBudget(budget: BudgetEntity)

    // === User Profile ===
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)
}
