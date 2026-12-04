package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CategoryEntity
import com.example.data.ExpenseEntity
import com.example.data.ExpenseRepository
import com.example.data.ExpenseSplitEntity
import com.example.data.FriendEntity
import com.example.data.FriendSettlementEntity
import com.example.data.UserProfileEntity
import com.example.util.ExportManager
import com.example.util.ProfileMediaManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class HistoryViewMode {
    DAILY,
    MONTHLY
}

enum class TransactionType {
    EXPENSE,
    EXPENSE_SPLIT,
    FRIEND_PAID_FOR_ME,
    PAID_FOR_FRIEND,
    SETTLEMENT
}

data class TransactionItem(
    val id: Long,
    val type: TransactionType,
    val timestamp: Long,
    val amount: Double,
    val title: String,
    val subtitle: String,
    val categoryName: String,
    val categoryColorHex: String,
    val badgeText: String?,
    val badgeBgColorHex: String,
    val badgeTextColorHex: String,
    val expense: ExpenseEntity? = null,
    val split: ExpenseSplitEntity? = null,
    val settlement: FriendSettlementEntity? = null,
    val userNetShare: Double? = null,
    val friendsShareTotal: Double? = null,
    val formattedTime: String = ""
)

data class GroupedTransactions(
    val title: String,
    val subtitle: String,
    val totalAmount: Double,
    val transactions: List<TransactionItem>
)

data class GroupedExpenses(
    val title: String,
    val subtitle: String,
    val totalAmount: Double,
    val expenses: List<ExpenseEntity>
)

data class FriendBalance(
    val friend: FriendEntity,
    val netBalance: Double // > 0: friend owes user, < 0: user owes friend
)

data class CategorySpending(
    val categoryName: String,
    val colorHex: String,
    val totalAmount: Double,
    val percentage: Float
)

data class CategoryComparison(
    val categoryName: String,
    val colorHex: String,
    val currentMonthAmount: Double,
    val previousMonthAmount: Double,
    val differencePercent: Double
)

data class MonthComparisonSummary(
    val currentMonthName: String,
    val previousMonthName: String,
    val currentMonthTotal: Double,
    val previousMonthTotal: Double,
    val differencePercent: Double
)

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ExpenseRepository

    private val currentMonthYear: String
        get() = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ExpenseRepository(database.expenseDao())
    }

    // Database flows
    val expenses: StateFlow<List<ExpenseEntity>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friends: StateFlow<List<FriendEntity>> = repository.allFriends
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val splits: StateFlow<List<ExpenseSplitEntity>> = repository.allSplits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settlements: StateFlow<List<FriendSettlementEntity>> = repository.allSettlements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentBudget: StateFlow<Double> = repository.getBudgetForMonth(currentMonthYear)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 10000.0)

    val userProfile: StateFlow<UserProfileEntity> = repository.userProfile
        .map { it ?: UserProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileEntity())

    // UI state
    private val _historyViewMode = MutableStateFlow(HistoryViewMode.DAILY)
    val historyViewMode: StateFlow<HistoryViewMode> = _historyViewMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    // Unified Transaction Stream (Expenses, Friend Paid For Me, Paid For Friend, Settlements)
    val allTransactions: StateFlow<List<TransactionItem>> = combine(
        expenses,
        splits,
        settlements
    ) { expList, splitList, settlementList ->
        val items = ArrayList<TransactionItem>(expList.size + splitList.size + settlementList.size)
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())

        // 1. Regular & Split Expenses
        val splitsByExpense = splitList.groupBy { it.expenseId }
        for (exp in expList) {
            val expSplits = splitsByExpense[exp.id] ?: emptyList()
            val timeStr = timeFmt.format(Date(exp.timestamp))
            if (!exp.isSplit || expSplits.isEmpty()) {
                items.add(
                    TransactionItem(
                        id = exp.id,
                        type = TransactionType.EXPENSE,
                        timestamp = exp.timestamp,
                        amount = exp.amount,
                        title = exp.categoryName,
                        subtitle = exp.notes.trim(),
                        categoryName = exp.categoryName,
                        categoryColorHex = exp.categoryColorHex,
                        badgeText = null,
                        badgeBgColorHex = "#F1F5F9",
                        badgeTextColorHex = "#475569",
                        expense = exp,
                        userNetShare = exp.amount,
                        friendsShareTotal = 0.0,
                        formattedTime = timeStr
                    )
                )
            } else {
                val friendsOweUser = expSplits.filter { it.isUserOwed }.sumOf { it.shareAmount }
                val userOwesFriends = expSplits.filter { !it.isUserOwed }.sumOf { it.shareAmount }
                val netPortion = if (friendsOweUser > 0.0) maxOf(0.0, exp.amount - friendsOweUser)
                else if (userOwesFriends > 0.0) userOwesFriends
                else exp.amount

                items.add(
                    TransactionItem(
                        id = exp.id,
                        type = TransactionType.EXPENSE_SPLIT,
                        timestamp = exp.timestamp,
                        amount = exp.amount,
                        title = "${exp.categoryName} • Split",
                        subtitle = exp.notes.trim(),
                        categoryName = exp.categoryName,
                        categoryColorHex = exp.categoryColorHex,
                        badgeText = null,
                        badgeBgColorHex = "#EDE9FE",
                        badgeTextColorHex = "#6D28D9",
                        expense = exp,
                        userNetShare = netPortion,
                        friendsShareTotal = if (friendsOweUser > 0) friendsOweUser else userOwesFriends,
                        formattedTime = timeStr
                    )
                )
            }
        }

        // 2. Direct splits (expenseId == 0L)
        for (split in splitList) {
            if (split.expenseId != 0L) continue
            val cleanNotes = split.notes.trim().let {
                if (it.contains("covered", ignoreCase = true) ||
                    it.contains("paid", ignoreCase = true) ||
                    it.contains("reimbursement", ignoreCase = true) ||
                    it.contains("owe", ignoreCase = true)) "" else it
            }
            val timeStr = timeFmt.format(Date(split.timestamp))

            if (!split.isUserOwed) {
                items.add(
                    TransactionItem(
                        id = split.id,
                        type = TransactionType.FRIEND_PAID_FOR_ME,
                        timestamp = split.timestamp,
                        amount = split.shareAmount,
                        title = "${split.categoryName} • ${split.friendName}",
                        subtitle = cleanNotes,
                        categoryName = split.categoryName,
                        categoryColorHex = split.categoryColorHex,
                        badgeText = null,
                        badgeBgColorHex = "#FCE7F3",
                        badgeTextColorHex = "#9F1239",
                        split = split,
                        userNetShare = split.shareAmount,
                        friendsShareTotal = 0.0,
                        formattedTime = timeStr
                    )
                )
            } else {
                items.add(
                    TransactionItem(
                        id = split.id,
                        type = TransactionType.PAID_FOR_FRIEND,
                        timestamp = split.timestamp,
                        amount = split.shareAmount,
                        title = "${split.categoryName} • ${split.friendName}",
                        subtitle = cleanNotes,
                        categoryName = split.categoryName,
                        categoryColorHex = split.categoryColorHex,
                        badgeText = null,
                        badgeBgColorHex = "#FEF3C7",
                        badgeTextColorHex = "#92400E",
                        split = split,
                        userNetShare = 0.0,
                        friendsShareTotal = split.shareAmount,
                        formattedTime = timeStr
                    )
                )
            }
        }

        // 3. Friend Settlements
        for (settlement in settlementList) {
            val isReceived = settlement.isPaymentToUser
            val cleanNotes = settlement.notes.trim().let {
                if (it.contains("settlement", ignoreCase = true) ||
                    it.contains("balance", ignoreCase = true) ||
                    it.contains("received", ignoreCase = true) ||
                    it.contains("paid", ignoreCase = true) ||
                    it.contains("cleared", ignoreCase = true)) "" else it
            }

            items.add(
                TransactionItem(
                    id = settlement.id,
                    type = TransactionType.SETTLEMENT,
                    timestamp = settlement.timestamp,
                    amount = settlement.amount,
                    title = "Settlement • ${settlement.friendName}",
                    subtitle = cleanNotes,
                    categoryName = "Settlement",
                    categoryColorHex = "#10B981",
                    badgeText = null,
                    badgeBgColorHex = if (isReceived) "#D1FAE5" else "#F1F5F9",
                    badgeTextColorHex = if (isReceived) "#047857" else "#334155",
                    settlement = settlement,
                    userNetShare = if (isReceived) -settlement.amount else settlement.amount,
                    friendsShareTotal = 0.0,
                    formattedTime = timeFmt.format(Date(settlement.timestamp))
                )
            )
        }

        items.sortByDescending { it.timestamp }
        items
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered unified transactions
    val filteredTransactions: StateFlow<List<TransactionItem>> = combine(
        allTransactions,
        _searchQuery,
        _selectedCategoryFilter
    ) { items, query, catFilter ->
        if (query.isBlank() && catFilter == null) {
            items
        } else {
            items.filter { item ->
                val matchesQuery = query.isBlank() ||
                        item.title.contains(query, ignoreCase = true) ||
                        item.subtitle.contains(query, ignoreCase = true) ||
                        item.categoryName.contains(query, ignoreCase = true) ||
                        item.amount.toString().contains(query) ||
                        (item.split?.friendName?.contains(query, ignoreCase = true) == true) ||
                        (item.settlement?.friendName?.contains(query, ignoreCase = true) == true)
                val matchesCat = catFilter == null || item.categoryName == catFilter
                matchesQuery && matchesCat
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Grouped unified transactions by Daily or Monthly
    val groupedTransactions: StateFlow<List<GroupedTransactions>> = combine(
        filteredTransactions,
        _historyViewMode
    ) { txList, mode ->
        if (txList.isEmpty()) {
            emptyList()
        } else when (mode) {
            HistoryViewMode.DAILY -> groupTransactionsDaily(txList)
            HistoryViewMode.MONTHLY -> groupTransactionsMonthly(txList)
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered expenses (lightweight filtering)
    val filteredExpenses: StateFlow<List<ExpenseEntity>> = combine(
        expenses,
        _searchQuery,
        _selectedCategoryFilter
    ) { allExp, query, catFilter ->
        if (query.isBlank() && catFilter == null) {
            allExp
        } else {
            allExp.filter { exp ->
                val matchesQuery = query.isBlank() ||
                        exp.notes.contains(query, ignoreCase = true) ||
                        exp.categoryName.contains(query, ignoreCase = true) ||
                        exp.amount.toString().contains(query)
                val matchesCat = catFilter == null || exp.categoryName == catFilter
                matchesQuery && matchesCat
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Grouped by Daily or Monthly
    val groupedExpenses: StateFlow<List<GroupedExpenses>> = combine(
        filteredExpenses,
        _historyViewMode
    ) { expList, mode ->
        if (expList.isEmpty()) {
            emptyList()
        } else when (mode) {
            HistoryViewMode.DAILY -> groupDaily(expList)
            HistoryViewMode.MONTHLY -> groupMonthly(expList)
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Individual Friend Net Balances
    val friendBalances: StateFlow<List<FriendBalance>> = combine(
        friends,
        splits,
        settlements
    ) { friendList, splitList, settlementList ->
        val splitsByFriend = splitList.groupBy { it.friendId }
        val settlementsByFriend = settlementList.groupBy { it.friendId }

        friendList.map { friend ->
            val friendSplits = splitsByFriend[friend.id] ?: emptyList()
            val friendSettlements = settlementsByFriend[friend.id] ?: emptyList()

            var balance = 0.0

            for (split in friendSplits) {
                if (split.isUserOwed) {
                    balance += split.shareAmount
                } else {
                    balance -= split.shareAmount
                }
            }

            for (settlement in friendSettlements) {
                if (settlement.isPaymentToUser) {
                    balance -= settlement.amount
                } else {
                    balance += settlement.amount
                }
            }

            FriendBalance(friend = friend, netBalance = balance)
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Net Personal Spending (Adjusted for Splits)
    val currentMonthNetSpending: StateFlow<Double> = combine(
        expenses,
        splits
    ) { expList, splitList ->
        val (monthStart, monthEnd) = monthBoundsMillis(0)
        val splitsByExpense = splitList.groupBy { it.expenseId }

        var netSpending = 0.0
        for (exp in expList) {
            if (exp.timestamp < monthStart || exp.timestamp >= monthEnd) continue
            if (!exp.isSplit) {
                netSpending += exp.amount
            } else {
                val expSplits = splitsByExpense[exp.id] ?: emptyList()
                val friendsOweUser = expSplits.filter { it.isUserOwed }.sumOf { it.shareAmount }
                val userOwesFriends = expSplits.filter { !it.isUserOwed }.sumOf { it.shareAmount }

                netSpending += if (friendsOweUser > 0.0) {
                    maxOf(0.0, exp.amount - friendsOweUser)
                } else if (userOwesFriends > 0.0) {
                    userOwesFriends
                } else {
                    exp.amount
                }
            }
        }

        // Direct splits in this month where friend paid for user
        for (direct in splitList) {
            if (direct.expenseId == 0L && !direct.isUserOwed &&
                direct.timestamp >= monthStart && direct.timestamp < monthEnd
            ) {
                netSpending += direct.shareAmount
            }
        }

        netSpending
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Gross outflow paid directly out of user's pocket this month
    val currentMonthGrossSpending: StateFlow<Double> = combine(
        expenses,
        splits
    ) { expList, splitList ->
        val (monthStart, monthEnd) = monthBoundsMillis(0)
        val splitsByExpense = splitList.groupBy { it.expenseId }
        var grossOutflow = 0.0
        for (exp in expList) {
            if (exp.timestamp < monthStart || exp.timestamp >= monthEnd) continue
            if (!exp.isSplit) {
                grossOutflow += exp.amount
            } else {
                val expSplits = splitsByExpense[exp.id] ?: emptyList()
                val paidByFriend = expSplits.isNotEmpty() && expSplits.all { !it.isUserOwed }
                if (!paidByFriend) {
                    grossOutflow += exp.amount
                }
            }
        }
        grossOutflow
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Current month split receivables: lent to friends (friends owe user)
    val currentMonthLentToFriends: StateFlow<Double> = combine(
        expenses,
        splits
    ) { expList, splitList ->
        val (monthStart, monthEnd) = monthBoundsMillis(0)
        val splitsByExpense = splitList.groupBy { it.expenseId }

        var lent = 0.0
        for (exp in expList) {
            if (exp.timestamp < monthStart || exp.timestamp >= monthEnd || !exp.isSplit) continue
            val expSplits = splitsByExpense[exp.id] ?: emptyList()
            lent += expSplits.filter { it.isUserOwed }.sumOf { it.shareAmount }
        }

        for (direct in splitList) {
            if (direct.expenseId == 0L && direct.isUserOwed &&
                direct.timestamp >= monthStart && direct.timestamp < monthEnd
            ) {
                lent += direct.shareAmount
            }
        }
        lent
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Current month split payables: covered by friends (user owes friends)
    val currentMonthCoveredByFriends: StateFlow<Double> = combine(
        expenses,
        splits
    ) { expList, splitList ->
        val (monthStart, monthEnd) = monthBoundsMillis(0)
        val splitsByExpense = splitList.groupBy { it.expenseId }

        var covered = 0.0
        for (exp in expList) {
            if (exp.timestamp < monthStart || exp.timestamp >= monthEnd || !exp.isSplit) continue
            val expSplits = splitsByExpense[exp.id] ?: emptyList()
            covered += expSplits.filter { !it.isUserOwed }.sumOf { it.shareAmount }
        }

        for (direct in splitList) {
            if (direct.expenseId == 0L && !direct.isUserOwed &&
                direct.timestamp >= monthStart && direct.timestamp < monthEnd
            ) {
                covered += direct.shareAmount
            }
        }
        covered
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // --- Analysis Flows: Category-wise Pie Chart & Month-over-Month Comparison ---

    val currentMonthCategorySpending: StateFlow<List<CategorySpending>> = combine(
        expenses,
        splits
    ) { expList, splitList ->
        calculateCategorySpending(expList, splitList, monthOffset = 0)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val previousMonthCategorySpending: StateFlow<List<CategorySpending>> = combine(
        expenses,
        splits
    ) { expList, splitList ->
        calculateCategorySpending(expList, splitList, monthOffset = -1)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthComparisonSummary: StateFlow<MonthComparisonSummary> = combine(
        currentMonthCategorySpending,
        previousMonthCategorySpending
    ) { currentList, prevList ->
        val currentTotal = currentList.sumOf { it.totalAmount }
        val prevTotal = prevList.sumOf { it.totalAmount }

        val calCurrent = Calendar.getInstance()
        val calPrev = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }

        val monthNameFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        val currentMonthName = monthNameFormat.format(calCurrent.time)
        val prevMonthName = monthNameFormat.format(calPrev.time)

        val diffPercent = if (prevTotal > 0) {
            ((currentTotal - prevTotal) / prevTotal) * 100.0
        } else 0.0

        MonthComparisonSummary(
            currentMonthName = currentMonthName,
            previousMonthName = prevMonthName,
            currentMonthTotal = currentTotal,
            previousMonthTotal = prevTotal,
            differencePercent = diffPercent
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            MonthComparisonSummary("This Month", "Last Month", 0.0, 0.0, 0.0)
        )

    val categoryComparisonList: StateFlow<List<CategoryComparison>> = combine(
        currentMonthCategorySpending,
        previousMonthCategorySpending,
        categories
    ) { currCatList, prevCatList, allCategories ->
        val currMap = currCatList.associateBy { it.categoryName }
        val prevMap = prevCatList.associateBy { it.categoryName }

        val allNames = (currMap.keys + prevMap.keys).distinct()
        allNames.map { name ->
            val curr = currMap[name]
            val prev = prevMap[name]
            val currAmt = curr?.totalAmount ?: 0.0
            val prevAmt = prev?.totalAmount ?: 0.0
            val colorHex = curr?.colorHex ?: prev?.colorHex ?: allCategories.find { it.name == name }?.colorHex ?: "#A7F3D0"

            val diffPercent = when {
                prevAmt > 0 -> ((currAmt - prevAmt) / prevAmt) * 100.0
                currAmt > 0 -> 100.0
                else -> 0.0
            }

            CategoryComparison(
                categoryName = name,
                colorHex = colorHex,
                currentMonthAmount = currAmt,
                previousMonthAmount = prevAmt,
                differencePercent = diffPercent
            )
        }.sortedByDescending { maxOf(it.currentMonthAmount, it.previousMonthAmount) }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun monthBoundsMillis(monthOffset: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MONTH, monthOffset)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val end = cal.timeInMillis
        return start to end
    }

    // Helper to calculate category breakdown for a month
    private fun calculateCategorySpending(
        expList: List<ExpenseEntity>,
        splitList: List<ExpenseSplitEntity>,
        monthOffset: Int
    ): List<CategorySpending> {
        val (monthStart, monthEnd) = monthBoundsMillis(monthOffset)
        val splitsByExpense = splitList.groupBy { it.expenseId }
        val categoryAmounts = mutableMapOf<String, Pair<String, Double>>()

        for (exp in expList) {
            if (exp.timestamp < monthStart || exp.timestamp >= monthEnd) continue
            val catName = exp.categoryName.ifBlank { "General" }
            val catColor = exp.categoryColorHex
            val currentPair = categoryAmounts[catName] ?: Pair(catColor, 0.0)

            val netPortion = if (!exp.isSplit) {
                exp.amount
            } else {
                val expSplits = splitsByExpense[exp.id] ?: emptyList()
                val friendsOweUser = expSplits.filter { it.isUserOwed }.sumOf { it.shareAmount }
                val userOwesFriends = expSplits.filter { !it.isUserOwed }.sumOf { it.shareAmount }
                if (friendsOweUser > 0.0) {
                    maxOf(0.0, exp.amount - friendsOweUser)
                } else if (userOwesFriends > 0.0) {
                    userOwesFriends
                } else {
                    exp.amount
                }
            }

            categoryAmounts[catName] = Pair(currentPair.first, currentPair.second + netPortion)
        }

        // Also include direct splits for the month where friend paid for user
        for (direct in splitList) {
            if (direct.expenseId == 0L && !direct.isUserOwed &&
                direct.timestamp >= monthStart && direct.timestamp < monthEnd
            ) {
                val catName = direct.categoryName.ifBlank { "General" }
                val catColor = direct.categoryColorHex.ifBlank { "#8B5CF6" }
                val currentPair = categoryAmounts[catName] ?: Pair(catColor, 0.0)
                categoryAmounts[catName] = Pair(currentPair.first, currentPair.second + direct.shareAmount)
            }
        }

        val total = categoryAmounts.values.sumOf { it.second }

        return categoryAmounts.map { (name, pair) ->
            val amt = pair.second
            val pct = if (total > 0) ((amt / total) * 100).toFloat() else 0f
            CategorySpending(
                categoryName = name,
                colorHex = pair.first,
                totalAmount = amt,
                percentage = pct
            )
        }.sortedByDescending { it.totalAmount }
    }

    // Functions
    fun setHistoryMode(mode: HistoryViewMode) {
        _historyViewMode.value = mode
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String?) {
        _selectedCategoryFilter.value = category
    }

    fun clearExportMessage() {
        _exportMessage.value = null
    }

    fun addExpense(
        amount: Double,
        categoryName: String,
        categoryColorHex: String,
        notes: String,
        timestamp: Long = System.currentTimeMillis(),
        isSplit: Boolean = false,
        splits: List<ExpenseSplitEntity> = emptyList()
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertExpense(
                amount = amount,
                categoryName = categoryName,
                categoryColorHex = categoryColorHex,
                notes = notes,
                timestamp = timestamp,
                isSplit = isSplit,
                splits = splits
            )
        }
    }

    fun updateExpense(
        id: Long,
        amount: Double,
        categoryName: String,
        categoryColorHex: String,
        notes: String,
        timestamp: Long,
        isSplit: Boolean,
        splits: List<ExpenseSplitEntity> = emptyList()
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateExpense(
                id = id,
                amount = amount,
                categoryName = categoryName,
                categoryColorHex = categoryColorHex,
                notes = notes,
                timestamp = timestamp,
                isSplit = isSplit,
                splits = splits
            )
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteExpense(id)
        }
    }

    suspend fun getSplitsForExpense(expenseId: Long): List<ExpenseSplitEntity> {
        return repository.getSplitsForExpense(expenseId)
    }

    fun addCategory(name: String, colorHex: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertCategory(name, colorHex)
        }
    }

    fun updateCategory(id: Long, name: String, colorHex: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateCategory(id, name, colorHex)
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCategory(id)
        }
    }

    fun addFriend(name: String, colorHex: String = "#C4B5FD") {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertFriend(name, colorHex)
        }
    }

    fun updateFriend(id: Long, name: String, colorHex: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateFriend(id, name, colorHex)
        }
    }

    fun deleteFriend(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteFriend(id)
        }
    }

    fun recordDirectSplit(
        friendId: Long,
        friendName: String,
        amount: Double,
        isUserOwed: Boolean,
        notes: String = "",
        categoryName: String = "General",
        categoryColorHex: String = "#8B5CF6"
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.recordDirectSplit(
                friendId = friendId,
                friendName = friendName,
                amount = amount,
                isUserOwed = isUserOwed,
                notes = notes,
                categoryName = categoryName,
                categoryColorHex = categoryColorHex
            )
        }
    }

    fun deleteSplit(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSplit(id)
        }
    }

    fun deleteSettlement(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSettlement(id)
        }
    }

    fun recordSettlement(
        friendId: Long,
        friendName: String,
        amount: Double,
        isPaymentToUser: Boolean,
        notes: String = "Settled balance"
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.recordSettlement(
                friendId = friendId,
                friendName = friendName,
                amount = amount,
                isPaymentToUser = isPaymentToUser,
                notes = notes
            )
        }
    }

    fun updateBudget(amount: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setBudget(currentMonthYear, amount)
        }
    }

    fun saveUserProfile(profile: UserProfileEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = userProfile.value
            repository.saveUserProfile(
                profile.copy(
                    id = 1,
                    profilePhotoPath = profile.profilePhotoPath.ifBlank { current.profilePhotoPath },
                    paymentQrPath = profile.paymentQrPath.ifBlank { current.paymentQrPath }
                )
            )
            _exportMessage.value = "Profile saved"
        }
    }

    fun updateProfilePhoto(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val current = userProfile.value
            val savedPath = ProfileMediaManager.savePickedImage(
                context = app,
                sourceUri = uri,
                prefix = "avatar",
                previousPath = current.profilePhotoPath
            )
            if (savedPath != null) {
                repository.saveUserProfile(current.copy(profilePhotoPath = savedPath))
                _exportMessage.value = "Profile photo updated"
            } else {
                _exportMessage.value = "Could not load selected photo"
            }
        }
    }

    fun removeProfilePhoto() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val current = userProfile.value
            ProfileMediaManager.deleteManagedFile(app, current.profilePhotoPath)
            repository.saveUserProfile(current.copy(profilePhotoPath = ""))
            _exportMessage.value = "Profile photo removed"
        }
    }

    fun updatePaymentQr(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val current = userProfile.value
            val savedPath = ProfileMediaManager.savePickedImage(
                context = app,
                sourceUri = uri,
                prefix = "payment_qr",
                previousPath = current.paymentQrPath
            )
            if (savedPath != null) {
                repository.saveUserProfile(current.copy(paymentQrPath = savedPath))
                _exportMessage.value = "Payment QR code uploaded"
            } else {
                _exportMessage.value = "Could not load selected QR image"
            }
        }
    }

    fun removePaymentQr() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val current = userProfile.value
            ProfileMediaManager.deleteManagedFile(app, current.paymentQrPath)
            repository.saveUserProfile(current.copy(paymentQrPath = ""))
            _exportMessage.value = "Payment QR code removed"
        }
    }

    fun exportExcel(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = ExportManager.exportToExcelWorkbook(context, expenses.value, splits.value, settlements.value)
            withContext(Dispatchers.Main) {
                if (file != null) {
                    ExportManager.shareFile(context, file, "application/vnd.ms-excel", "Export Royal Excel Workbook (.xls)")
                } else {
                    _exportMessage.value = "Failed to create Excel file"
                }
            }
        }
    }

    fun exportCsv(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = ExportManager.exportToExcelCsv(context, expenses.value, splits.value, settlements.value)
            withContext(Dispatchers.Main) {
                if (file != null) {
                    ExportManager.shareFile(context, file, "text/csv", "Export Expenses (CSV)")
                } else {
                    _exportMessage.value = "Failed to create CSV file"
                }
            }
        }
    }

    fun exportPdf(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = ExportManager.exportToPdf(context, expenses.value, splits.value, settlements.value)
            withContext(Dispatchers.Main) {
                if (file != null) {
                    ExportManager.openOrPrintPdf(context, file)
                } else {
                    _exportMessage.value = "Failed to create PDF file"
                }
            }
        }
    }

    private fun groupTransactionsDaily(list: List<TransactionItem>): List<GroupedTransactions> {
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val displayDateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
        val todayStr = dayFormat.format(Date())
        val yesterdayStr = dayFormat.format(Date(System.currentTimeMillis() - 86400000L))

        return list.groupBy { dayFormat.format(Date(it.timestamp)) }
            .map { (dateKey, items) ->
                val title = when (dateKey) {
                    todayStr -> "Today"
                    yesterdayStr -> "Yesterday"
                    else -> displayDateFormat.format(Date(items.first().timestamp))
                }
                val subtitle = "${items.size} transaction${if (items.size > 1) "s" else ""}"
                val total = items.sumOf { it.amount }
                GroupedTransactions(title, subtitle, total, items)
            }
    }

    private fun groupTransactionsMonthly(list: List<TransactionItem>): List<GroupedTransactions> {
        val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val displayMonthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

        return list.groupBy { monthKeyFormat.format(Date(it.timestamp)) }
            .map { (_, items) ->
                val title = displayMonthFormat.format(Date(items.first().timestamp))
                val subtitle = "${items.size} transaction${if (items.size > 1) "s" else ""}"
                val total = items.sumOf { it.amount }
                GroupedTransactions(title, subtitle, total, items)
            }
    }

    private fun groupDaily(list: List<ExpenseEntity>): List<GroupedExpenses> {
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val displayDateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
        val todayStr = dayFormat.format(Date())
        val yesterdayStr = dayFormat.format(Date(System.currentTimeMillis() - 86400000L))

        return list.groupBy { dayFormat.format(Date(it.timestamp)) }
            .map { (dateKey, items) ->
                val title = when (dateKey) {
                    todayStr -> "Today"
                    yesterdayStr -> "Yesterday"
                    else -> displayDateFormat.format(Date(items.first().timestamp))
                }
                val subtitle = "${items.size} transaction${if (items.size > 1) "s" else ""}"
                val total = items.sumOf { it.amount }
                GroupedExpenses(title, subtitle, total, items)
            }
    }

    private fun groupMonthly(list: List<ExpenseEntity>): List<GroupedExpenses> {
        val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val displayMonthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

        return list.groupBy { monthKeyFormat.format(Date(it.timestamp)) }
            .map { (_, items) ->
                val title = displayMonthFormat.format(Date(items.first().timestamp))
                val subtitle = "${items.size} transaction${if (items.size > 1) "s" else ""}"
                val total = items.sumOf { it.amount }
                GroupedExpenses(title, subtitle, total, items)
            }
    }
}
