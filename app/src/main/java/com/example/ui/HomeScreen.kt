package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.CategoryEntity
import com.example.data.ExpenseEntity
import com.example.data.ExpenseSplitEntity
import com.example.data.FriendEntity
import com.example.ui.components.AddCategoryDialog
import com.example.ui.components.AddFriendDialog
import com.example.ui.components.AnalysisScreen
import com.example.ui.components.BudgetOverviewCard
import com.example.ui.components.CategoryManagementDialog
import com.example.ui.components.CategoryTabView
import com.example.ui.components.EditBudgetDialog
import com.example.ui.components.EditCategoryDialog
import com.example.ui.components.EditFriendDialog
import com.example.ui.components.ExpenseFormSheet
import com.example.ui.components.FriendDetailSheet
import com.example.ui.components.FriendsSplitView
import com.example.ui.components.ProfileScreen
import com.example.ui.components.RecordDirectSplitSheet
import com.example.ui.components.SettleUpDialog
import com.example.ui.components.TransactionHistoryView
import com.example.ui.theme.CremeBorder
import com.example.ui.theme.CremeSurface
import com.example.ui.theme.PastelMint
import com.example.ui.theme.RoyalCaramel
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.brushTextured
import com.example.ui.theme.furVelvetTexture
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.wallTexturedCreme
import androidx.compose.foundation.border
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: ExpenseViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Home, 1: Transactions, 2: Split & Friends, 3: Analysis

    // Dialog / Sheet states
    var showAddExpenseSheet by remember { mutableStateOf(false) }
    var showDirectSplitSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var editingExpenseSplits by remember { mutableStateOf<List<ExpenseSplitEntity>>(emptyList()) }

    var showEditBudgetDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showAddFriendDialog by remember { mutableStateOf(false) }
    var editingFriend by remember { mutableStateOf<FriendEntity?>(null) }
    var selectedFriendForDetail by remember { mutableStateOf<FriendEntity?>(null) }
    var settleUpFriendTarget by remember { mutableStateOf<Pair<FriendEntity, Double>?>(null) }

    // Observe export/profile toast message and local user profile
    val exportMessage by viewModel.exportMessage.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    LaunchedEffect(exportMessage) {
        exportMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearExportMessage()
        }
    }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    if (selectedTab == 5) {
                        IconButton(
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.testTag("profile_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Home",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        val hasPhoto = remember(userProfile.profilePhotoPath) {
                            userProfile.profilePhotoPath.isNotBlank() &&
                                File(userProfile.profilePhotoPath).exists()
                        }
                        IconButton(
                            onClick = { selectedTab = 5 },
                            modifier = Modifier.testTag("profile_top_left_button")
                        ) {
                            if (hasPhoto) {
                                val photoRequest = remember(userProfile.profilePhotoPath, context) {
                                    ImageRequest.Builder(context)
                                        .data(File(userProfile.profilePhotoPath))
                                        .size(96)
                                        .crossfade(120)
                                        .build()
                                }
                                AsyncImage(
                                    model = photoRequest,
                                    contentDescription = "My Profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, RoyalGold, CircleShape)
                                )
                            } else if (userProfile.fullName.isNotBlank()) {
                                val initial = userProfile.fullName.trim().first().uppercaseChar().toString()
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(RoyalNavy)
                                        .border(1.5.dp, RoyalGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initial,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = "My Profile",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedTab == 0) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_pocket_logo),
                                contentDescription = "Pocket Expense Logo",
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else if (selectedTab != 5) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (selectedTab) {
                                        1 -> Icons.AutoMirrored.Filled.ReceiptLong
                                        2 -> Icons.Default.Group
                                        3 -> Icons.Default.Category
                                        4 -> Icons.Default.PieChart
                                        else -> Icons.Default.AccountCircle
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = when (selectedTab) {
                                0 -> "Pocket Tracker"
                                1 -> "Transactions"
                                2 -> "Split & Friends"
                                3 -> "Categories"
                                4 -> "Spending Analysis"
                                else -> "My Profile"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            // "Log Expense" and "Record Split" buttons are placed directly inside the scrollable content
            // so they scroll naturally with the view rather than remaining fixed at the bottom.
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Wallet, contentDescription = "Home") },
                    label = { Text("Home") },
                    modifier = Modifier.testTag("tab_home")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Transactions") },
                    label = { Text("Expenses") },
                    modifier = Modifier.testTag("tab_transactions")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Group, contentDescription = "Friends Split") },
                    label = { Text("Split") },
                    modifier = Modifier.testTag("tab_split_friends")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Category, contentDescription = "Categories") },
                    label = { Text("Categories") },
                    modifier = Modifier.testTag("tab_categories")
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.PieChart, contentDescription = "Analysis") },
                    label = { Text("Analysis") },
                    modifier = Modifier.testTag("tab_analysis")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (selectedTab) {
                0 -> {
                    // Tab 0: Home Overview
                    HomeTab(
                        viewModel = viewModel,
                        onEditBudget = { showEditBudgetDialog = true },
                        onLogExpenseClick = { showAddExpenseSheet = true },
                        onRecordSplitClick = { showDirectSplitSheet = true },
                        onNavigateToTransactions = { selectedTab = 1 },
                        onNavigateToSplit = { selectedTab = 2 },
                        onNavigateToAnalysis = { selectedTab = 4 }
                    )
                }
                1 -> {
                    // Tab 1: Transactions Tab (Dedicated home for all recent transactions, search, filters & exports)
                    TransactionsTab(
                        viewModel = viewModel,
                        onExpenseClick = { expense ->
                            scope.launch {
                                val splits = viewModel.getSplitsForExpense(expense.id)
                                editingExpenseSplits = splits
                                editingExpense = expense
                            }
                        }
                    )
                }
                2 -> {
                    // Tab 2: Friends Split
                    FriendsTab(
                        viewModel = viewModel,
                        onAddFriendClick = { showAddFriendDialog = true },
                        onFriendClick = { friend -> selectedFriendForDetail = friend },
                        onQuickSettleClick = { friend, balance ->
                            settleUpFriendTarget = Pair(friend, balance)
                        }
                    )
                }
                3 -> {
                    // Tab 3: Dedicated Categories Tab (View, add, edit details, and delete categories)
                    val categoriesList by viewModel.categories.collectAsStateWithLifecycle()
                    CategoryTabView(
                        categories = categoriesList,
                        onAddCategoryClick = { showAddCategoryDialog = true },
                        onEditCategoryClick = { category -> editingCategory = category },
                        onDeleteCategory = { categoryId -> viewModel.deleteCategory(categoryId) }
                    )
                }
                4 -> {
                    // Tab 4: Spending Analysis Tab
                    AnalysisTab(
                        viewModel = viewModel,
                        onOpenManageCategories = { selectedTab = 3 }
                    )
                }
                5 -> {
                    // Tab 5: Local User Profile Tab
                    ProfileScreen(
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    // --- Dialogs & Sheets ---

    // 1. Add / Edit Expense Sheet
    if (showAddExpenseSheet || editingExpense != null) {
        val categories by viewModel.categories.collectAsStateWithLifecycle()
        val friends by viewModel.friends.collectAsStateWithLifecycle()
        ExpenseFormSheet(
            expenseToEdit = editingExpense,
            initialSplits = editingExpenseSplits,
            categories = categories,
            friends = friends,
            onDismiss = {
                showAddExpenseSheet = false
                editingExpense = null
                editingExpenseSplits = emptyList()
            },
            onSaveExpense = { amount, categoryName, categoryColorHex, notes, isSplit, splitList ->
                if (editingExpense != null) {
                    viewModel.updateExpense(
                        id = editingExpense!!.id,
                        amount = amount,
                        categoryName = categoryName,
                        categoryColorHex = categoryColorHex,
                        notes = notes,
                        timestamp = editingExpense!!.timestamp,
                        isSplit = isSplit,
                        splits = splitList
                    )
                } else {
                    viewModel.addExpense(
                        amount = amount,
                        categoryName = categoryName,
                        categoryColorHex = categoryColorHex,
                        notes = notes,
                        isSplit = isSplit,
                        splits = splitList
                    )
                }
                showAddExpenseSheet = false
                editingExpense = null
                editingExpenseSplits = emptyList()
            },
            onDeleteExpense = { id ->
                viewModel.deleteExpense(id)
                showAddExpenseSheet = false
                editingExpense = null
                editingExpenseSplits = emptyList()
            },
            onOpenAddCategory = { showAddCategoryDialog = true },
            onOpenAddFriend = { showAddFriendDialog = true }
        )
    }

    // 2. Direct Split / IOU Sheet (from Split Tab FAB)
    if (showDirectSplitSheet) {
        val categories by viewModel.categories.collectAsStateWithLifecycle()
        val friends by viewModel.friends.collectAsStateWithLifecycle()
        RecordDirectSplitSheet(
            friends = friends,
            categories = categories,
            onDismiss = { showDirectSplitSheet = false },
            onSaveDirectSplit = { friendId, friendName, amount, isUserOwed, notes, categoryName, categoryColorHex ->
                viewModel.recordDirectSplit(friendId, friendName, amount, isUserOwed, notes, categoryName, categoryColorHex)
                showDirectSplitSheet = false
            },
            onOpenAddFriend = { showAddFriendDialog = true },
            onOpenAddCategory = { showAddCategoryDialog = true }
        )
    }

    // 3. Edit Monthly Budget Dialog
    if (showEditBudgetDialog) {
        val currentBudget by viewModel.currentBudget.collectAsStateWithLifecycle()
        EditBudgetDialog(
            currentBudget = currentBudget,
            onDismiss = { showEditBudgetDialog = false },
            onSaveBudget = { newBudget ->
                viewModel.updateBudget(newBudget)
            }
        )
    }

    // 4. Add Custom Category Dialog
    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onSaveCategory = { name, colorHex ->
                viewModel.addCategory(name, colorHex)
            }
        )
    }

    // 5. Manage Categories Dialog
    if (showManageCategoriesDialog) {
        val categories by viewModel.categories.collectAsStateWithLifecycle()
        CategoryManagementDialog(
            categories = categories,
            onDismiss = { showManageCategoriesDialog = false },
            onAddCategoryClick = { showAddCategoryDialog = true },
            onDeleteCategory = { viewModel.deleteCategory(it) }
        )
    }

    // 6. Add Friend Dialog
    if (showAddFriendDialog) {
        AddFriendDialog(
            onDismiss = { showAddFriendDialog = false },
            onSaveFriend = { name, colorHex ->
                viewModel.addFriend(name, colorHex)
            }
        )
    }

    // 7. Friend Detail Sheet
    selectedFriendForDetail?.let { friend ->
        val allSplits by viewModel.splits.collectAsStateWithLifecycle()
        val allSettlements by viewModel.settlements.collectAsStateWithLifecycle()
        val friendBalances by viewModel.friendBalances.collectAsStateWithLifecycle()

        val friendSplits = allSplits.filter { it.friendId == friend.id }
        val friendSettlements = allSettlements.filter { it.friendId == friend.id }
        val balance = friendBalances.find { it.friend.id == friend.id }?.netBalance ?: 0.0

        FriendDetailSheet(
            friend = friend,
            netBalance = balance,
            splits = friendSplits,
            settlements = friendSettlements,
            onDismiss = { selectedFriendForDetail = null },
            onEditFriend = {
                val currentFriend = friend
                selectedFriendForDetail = null
                editingFriend = currentFriend
            },
            onSettleClick = {
                val currentFriend = friend
                selectedFriendForDetail = null
                settleUpFriendTarget = Pair(currentFriend, balance)
            },
            onDeleteFriend = {
                viewModel.deleteFriend(friend.id)
                selectedFriendForDetail = null
            }
        )
    }

    // 8. Edit Friend Dialog
    editingFriend?.let { friend ->
        EditFriendDialog(
            friend = friend,
            onDismiss = { editingFriend = null },
            onSaveFriend = { name, colorHex ->
                viewModel.updateFriend(friend.id, name, colorHex)
                editingFriend = null
            }
        )
    }

    // 9. Edit Category Dialog
    editingCategory?.let { category ->
        EditCategoryDialog(
            category = category,
            onDismiss = { editingCategory = null },
            onSaveCategory = { name, colorHex ->
                viewModel.updateCategory(category.id, name, colorHex)
                editingCategory = null
            }
        )
    }

    // 8. Settle Up Dialog
    settleUpFriendTarget?.let { (friend, balance) ->
        val allSplits by viewModel.splits.collectAsStateWithLifecycle()
        SettleUpDialog(
            friend = friend,
            currentBalance = balance,
            splits = allSplits,
            onDismiss = { settleUpFriendTarget = null },
            onConfirmSettlement = { amount, isPaymentToUser, notes ->
                viewModel.recordSettlement(
                    friendId = friend.id,
                    friendName = friend.name,
                    amount = amount,
                    isPaymentToUser = isPaymentToUser,
                    notes = notes
                )
                settleUpFriendTarget = null
            }
        )
    }
}

/**
 * Tab 0: Home / Overview Tab
 * Recent transactions have been moved to the dedicated Transactions tab.
 * This screen provides a clean, high-level financial dashboard:
 * - Monthly Budget & 3-Pill Split Equation Card
 * - Quick Action Buttons (Log Expense, Record Split)
 * - Transactions Activity Shortcut Card (linking directly to Transactions tab)
 * - Current Month Spending & Top Categories Preview
 * - Friends Net Receivables / Payables Snapshot
 */
@Composable
private fun HomeTab(
    viewModel: ExpenseViewModel,
    onEditBudget: () -> Unit,
    onLogExpenseClick: () -> Unit,
    onRecordSplitClick: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onNavigateToSplit: () -> Unit,
    onNavigateToAnalysis: () -> Unit
) {
    val currentBudget by viewModel.currentBudget.collectAsStateWithLifecycle()
    val netSpending by viewModel.currentMonthNetSpending.collectAsStateWithLifecycle()
    val grossSpending by viewModel.currentMonthGrossSpending.collectAsStateWithLifecycle()
    val lentToFriends by viewModel.currentMonthLentToFriends.collectAsStateWithLifecycle()
    val coveredByFriends by viewModel.currentMonthCoveredByFriends.collectAsStateWithLifecycle()

    val categorySpendings by viewModel.currentMonthCategorySpending.collectAsStateWithLifecycle()
    val friendBalances by viewModel.friendBalances.collectAsStateWithLifecycle()
    val groupedTransactions by viewModel.groupedTransactions.collectAsStateWithLifecycle()
    val totalTransactionsCount = remember(groupedTransactions) {
        groupedTransactions.sumOf { it.transactions.size }
    }

    val (totalReceivable, totalPayable) = remember(friendBalances) {
        var rec = 0.0
        var pay = 0.0
        friendBalances.forEach {
            if (it.netBalance > 0.01) rec += it.netBalance
            else if (it.netBalance < -0.01) pay += -it.netBalance
        }
        rec to pay
    }
    val topCategories = remember(categorySpendings) { categorySpendings.take(4) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 76.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Monthly Budget & Financial Accounting Card
        item(key = "home_budget_card") {
            BudgetOverviewCard(
                budget = currentBudget,
                netSpent = netSpending,
                grossSpent = grossSpending,
                lentToFriends = lentToFriends,
                coveredByFriends = coveredByFriends,
                onEditBudgetClick = onEditBudget
            )
        }

        // 2. Quick Action Launchpad
        item(key = "home_quick_actions") {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CremeSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CremeBorder.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wallTexturedCreme()
                    .padding(16.dp)
            ) {
                Text(
                    text = "QUICK ACTIONS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Button 1: Log Expense (scrolls naturally with the screen)
                    FilledTonalButton(
                        onClick = onLogExpenseClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_scrollable_log_expense_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log Expense", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }

                    // Button 2: Split Expense (renamed from Split / IOU per user request, scrolls naturally)
                    FilledTonalButton(
                        onClick = onRecordSplitClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_scrollable_split_expense_button")
                    ) {
                        Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Split Expense", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        }

        // 3. Transactions Activity Shortcut Card
        item(key = "home_recent_tx_shortcut") {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CremeSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CremeBorder.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .clickable { onNavigateToTransactions() }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .wallTexturedCreme()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEEF2FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = Color(0xFF6366F1),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Recent Transactions",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFEDE9FE)
                            ) {
                                Text(
                                    text = "$totalTransactionsCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6D28D9),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (totalTransactionsCount > 0)
                                "Moved to Transactions tab • Tap to view all & export"
                            else
                                "No transactions recorded yet • Tap to view history",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Go to Transactions",
                    tint = Color(0xFF6366F1),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        }

        // 4. Spending by Category Snapshot
        item(key = "home_top_categories") {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CremeSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CremeBorder.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wallTexturedCreme()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TOP SPENDING CATEGORIES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    TextButton(onClick = onNavigateToAnalysis) {
                        Text(
                            "Full Analysis",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6366F1)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF6366F1),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (categorySpendings.isEmpty()) {
                    Text(
                        text = "No category expenses recorded this month yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        topCategories.forEach { item ->
                            val catColor = parseHexColor(item.colorHex, Color(0xFF10B981))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(catColor)
                                    )
                                    Text(
                                        text = item.categoryName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "₹${String.format(Locale.US, "%,.2f", item.totalAmount)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = catColor.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", item.percentage)}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1E293B),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // 5. Friends Split & IOU Balances Quick Snapshot
        item(key = "home_friends_balances") {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CremeSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CremeBorder.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wallTexturedCreme()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SPLIT & FRIENDS BALANCES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    TextButton(onClick = onNavigateToSplit) {
                        Text(
                            "View All",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF0FDF4),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "You are owed",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF166534),
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "₹${String.format(Locale.US, "%,.2f", totalReceivable)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF15803D)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF1F2),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "You owe",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9F1239),
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "₹${String.format(Locale.US, "%,.2f", totalPayable)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFBE123C)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/**
 * Tab 1: Transactions Tab
 * Dedicated home for all recent transactions, search, daily/monthly filter modes,
 * category filtering, and executive PDF / Excel export.
 */
@Composable
private fun TransactionsTab(
    viewModel: ExpenseViewModel,
    onExpenseClick: (ExpenseEntity) -> Unit
) {
    val context = LocalContext.current

    val historyViewMode by viewModel.historyViewMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val groupedTransactions by viewModel.groupedTransactions.collectAsStateWithLifecycle()
    val totalCount = remember(groupedTransactions) {
        groupedTransactions.sumOf { it.transactions.size }
    }
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    TransactionHistoryView(
        groupedExpenses = groupedTransactions,
        totalTransactionsCount = totalCount,
        historyViewMode = historyViewMode,
        onHistoryViewModeChange = { viewModel.setHistoryMode(it) },
        searchQuery = searchQuery,
        onSearchQueryChange = { viewModel.setSearchQuery(it) },
        categories = categories,
        selectedCategoryFilter = selectedCategoryFilter,
        onCategoryFilterChange = { viewModel.setSelectedCategory(it) },
        onExpenseClick = onExpenseClick,
        onDeleteExpense = { viewModel.deleteExpense(it) },
        onDeleteSplit = { viewModel.deleteSplit(it) },
        onDeleteSettlement = { viewModel.deleteSettlement(it) },
        onExportExcel = { viewModel.exportExcel(context) },
        onExportCsv = { viewModel.exportCsv(context) },
        onExportPdf = { viewModel.exportPdf(context) },
        modifier = Modifier.fillMaxSize()
    )
}

/**
 * Tab 1: Friends Split Tab
 */
@Composable
private fun FriendsTab(
    viewModel: ExpenseViewModel,
    onAddFriendClick: () -> Unit,
    onFriendClick: (FriendEntity) -> Unit,
    onQuickSettleClick: (FriendEntity, Double) -> Unit
) {
    val friendBalances by viewModel.friendBalances.collectAsStateWithLifecycle()

    FriendsSplitView(
        friendBalances = friendBalances,
        onAddFriendClick = onAddFriendClick,
        onFriendClick = onFriendClick,
        onQuickSettleClick = onQuickSettleClick
    )
}

/**
 * Tab 2: Analysis Tab
 * Visualizes category-wise spending in pie charts and month-over-month comparison graphs.
 */
@Composable
private fun AnalysisTab(
    viewModel: ExpenseViewModel,
    onOpenManageCategories: () -> Unit
) {
    val categorySpendings by viewModel.currentMonthCategorySpending.collectAsStateWithLifecycle()
    val monthComparison by viewModel.monthComparisonSummary.collectAsStateWithLifecycle()
    val categoryComparisons by viewModel.categoryComparisonList.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allExpenses by viewModel.expenses.collectAsStateWithLifecycle()
    val allSplits by viewModel.splits.collectAsStateWithLifecycle()

    AnalysisScreen(
        categorySpendings = categorySpendings,
        monthComparison = monthComparison,
        categoryComparisons = categoryComparisons,
        categories = categories,
        allExpenses = allExpenses,
        allSplits = allSplits,
        onOpenManageCategories = onOpenManageCategories
    )
}
