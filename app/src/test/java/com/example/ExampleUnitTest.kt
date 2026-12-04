package com.example

import com.example.data.ExpenseEntity
import com.example.data.ExpenseSplitEntity
import com.example.data.FriendEntity
import com.example.data.FriendSettlementEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun friend_split_balance_calculation() {
        val friend1 = FriendEntity(id = 1L, name = "Rahul")

        // User paid ₹600 for dinner split with Rahul (user paid, so Rahul owes ₹300)
        val split1 = ExpenseSplitEntity(
            id = 1L,
            expenseId = 101L,
            friendId = 1L,
            friendName = "Rahul",
            shareAmount = 300.0,
            isUserOwed = true
        )

        // Rahul paid ₹200 for coffee split with user (Rahul paid, so user owes ₹100)
        val split2 = ExpenseSplitEntity(
            id = 2L,
            expenseId = 102L,
            friendId = 1L,
            friendName = "Rahul",
            shareAmount = 100.0,
            isUserOwed = false
        )

        val splits = listOf(split1, split2)
        var balance = 0.0
        for (s in splits) {
            if (s.isUserOwed) balance += s.shareAmount else balance -= s.shareAmount
        }

        // Net: Rahul owes ₹300 - ₹100 = ₹200
        assertEquals(200.0, balance, 0.001)

        // Rahul settles ₹200 (pays user)
        val settlement = FriendSettlementEntity(
            id = 1L,
            friendId = 1L,
            friendName = "Rahul",
            amount = 200.0,
            isPaymentToUser = true
        )
        if (settlement.isPaymentToUser) balance -= settlement.amount else balance += settlement.amount

        // Net after settlement: 0.0
        assertEquals(0.0, balance, 0.001)
    }

    @Test
    fun expense_calculation_in_inr() {
        val exp1 = ExpenseEntity(id = 1L, amount = 250.0, categoryName = "Chai & Snacks", categoryColorHex = "#A7F3D0")
        val exp2 = ExpenseEntity(id = 2L, amount = 1450.50, categoryName = "Books", categoryColorHex = "#C4B5FD")

        val total = listOf(exp1, exp2).sumOf { it.amount }
        assertEquals(1700.50, total, 0.001)
    }

    @Test
    fun gross_lent_covered_net_spending_reconciliation() {
        // Case 1: Personal non-split expense ₹500
        val e1 = ExpenseEntity(id = 1L, amount = 500.0, categoryName = "Food", categoryColorHex = "#A7F3D0", isSplit = false)
        // Case 2: Dinner ₹900 paid by user, split equally with 2 friends (₹300 each owed to user)
        val e2 = ExpenseEntity(id = 2L, amount = 900.0, categoryName = "Dining", categoryColorHex = "#FDE68A", isSplit = true)
        val s2a = ExpenseSplitEntity(id = 1L, expenseId = 2L, friendId = 1L, friendName = "A", shareAmount = 300.0, isUserOwed = true)
        val s2b = ExpenseSplitEntity(id = 2L, expenseId = 2L, friendId = 2L, friendName = "B", shareAmount = 300.0, isUserOwed = true)
        // Case 3: Cab ₹600 paid by Friend A, user's share is ₹200 (stored as single !isUserOwed split)
        val e3 = ExpenseEntity(id = 3L, amount = 600.0, categoryName = "Travel", categoryColorHex = "#BFDBFE", isSplit = true)
        val s3 = ExpenseSplitEntity(id = 3L, expenseId = 3L, friendId = 1L, friendName = "A", shareAmount = 200.0, isUserOwed = false)
        // Case 4: Direct IOU where Friend B covered ₹150 coffee for user
        val s4 = ExpenseSplitEntity(id = 4L, expenseId = 0L, friendId = 2L, friendName = "B", shareAmount = 150.0, isUserOwed = false)

        val expenses = listOf(e1, e2, e3)
        val splits = listOf(s2a, s2b, s3, s4)
        val splitsByExp = splits.filter { it.expenseId > 0L }.groupBy { it.expenseId }

        val grossOutflow = expenses.sumOf { exp ->
            val expSplits = splitsByExp[exp.id].orEmpty()
            if (expSplits.isNotEmpty() && expSplits.all { !it.isUserOwed }) 0.0 else exp.amount
        }
        val lentToFriends = splits.filter { it.isUserOwed }.sumOf { it.shareAmount }
        val coveredByFriends = splits.filter { !it.isUserOwed }.sumOf { it.shareAmount }
        val netSpending = grossOutflow - lentToFriends + coveredByFriends

        // Pocket outflow = 500 + 900 = 1400; Lent = 600; Covered = 200 + 150 = 350 -> Net = 1150
        assertEquals(1400.0, grossOutflow, 0.001)
        assertEquals(600.0, lentToFriends, 0.001)
        assertEquals(350.0, coveredByFriends, 0.001)
        assertEquals(1150.0, netSpending, 0.001)
    }
}
