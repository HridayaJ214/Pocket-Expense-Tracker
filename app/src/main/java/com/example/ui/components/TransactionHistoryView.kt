package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryEntity
import com.example.data.ExpenseEntity
import com.example.ui.GroupedTransactions
import com.example.ui.HistoryViewMode
import com.example.ui.TransactionItem
import com.example.ui.TransactionType
import com.example.ui.theme.CremeBorder
import com.example.ui.theme.CremeCanvas
import com.example.ui.theme.CremeSurface
import com.example.ui.theme.RoyalCaramel
import com.example.ui.theme.RoyalCaramelLight
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldDark
import com.example.ui.theme.RoyalGoldLight
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.TextRoyalCharcoal
import com.example.ui.theme.TextRoyalMuted
import com.example.ui.theme.parseHexColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface HistoryFlatRow {
    val stableKey: String

    data class GroupHeader(
        val group: GroupedTransactions,
        override val stableKey: String
    ) : HistoryFlatRow

    data class ItemRow(
        val item: TransactionItem,
        override val stableKey: String
    ) : HistoryFlatRow

    data class GroupSpacer(
        override val stableKey: String
    ) : HistoryFlatRow
}

@Composable
fun TransactionHistoryView(
    groupedExpenses: List<GroupedTransactions>,
    totalTransactionsCount: Int,
    historyViewMode: HistoryViewMode,
    onHistoryViewModeChange: (HistoryViewMode) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    categories: List<CategoryEntity>,
    selectedCategoryFilter: String?,
    onCategoryFilterChange: (String?) -> Unit,
    onExpenseClick: (ExpenseEntity) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onDeleteSplit: (Long) -> Unit = {},
    onDeleteSettlement: (Long) -> Unit = {},
    onExportExcel: () -> Unit,
    onExportCsv: () -> Unit = {},
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExportDialog by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<TransactionItem?>(null) }
    var detailItemToShow by remember { mutableStateOf<TransactionItem?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Controls Row: Daily/Monthly segmented selector & Export button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Daily / Monthly Segmented Button
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.weight(1f)
            ) {
                SegmentedButton(
                    selected = historyViewMode == HistoryViewMode.DAILY,
                    onClick = { onHistoryViewModeChange(HistoryViewMode.DAILY) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                ) {
                    Text("Daily", style = MaterialTheme.typography.labelMedium)
                }

                SegmentedButton(
                    selected = historyViewMode == HistoryViewMode.MONTHLY,
                    onClick = { onHistoryViewModeChange(HistoryViewMode.MONTHLY) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                ) {
                    Text("Monthly", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Export Button
            FilledTonalButton(
                onClick = { showExportDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("export_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Export")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search transactions, notes, amounts...") },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input")
        )

        // Category Filter Chips
        if (categories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategoryFilter == null,
                    onClick = { onCategoryFilterChange(null) },
                    label = { Text("All") },
                    shape = RoundedCornerShape(10.dp)
                )

                categories.forEach { cat ->
                    val isSelected = selectedCategoryFilter == cat.name
                    val catColor = parseHexColor(cat.colorHex, Color(0xFFA7F3D0))

                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onCategoryFilterChange(if (isSelected) null else cat.name)
                        },
                        label = { Text(cat.name) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(catColor)
                            )
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Feed of grouped transactions
        if (groupedExpenses.isEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (searchQuery.isNotEmpty() || selectedCategoryFilter != null)
                            "No matching transactions" else "No transactions yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (searchQuery.isNotEmpty() || selectedCategoryFilter != null)
                            "Try clearing your search or category filter." else "Tap the + button below to log an expense.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val flatRows = remember(groupedExpenses) {
                buildList {
                    groupedExpenses.forEachIndexed { index, group ->
                        add(HistoryFlatRow.GroupHeader(group, "hdr_${group.title}"))
                        group.transactions.forEach { tx ->
                            add(
                                HistoryFlatRow.ItemRow(
                                    item = tx,
                                    stableKey = "tx_${tx.type.name}_${tx.id}_${group.title}"
                                )
                            )
                        }
                        if (index < groupedExpenses.lastIndex) {
                            add(HistoryFlatRow.GroupSpacer("spc_${group.title}"))
                        }
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = flatRows,
                    key = { it.stableKey },
                    contentType = { row ->
                        when (row) {
                            is HistoryFlatRow.GroupHeader -> 0
                            is HistoryFlatRow.ItemRow -> 1
                            is HistoryFlatRow.GroupSpacer -> 2
                        }
                    }
                ) { row ->
                    when (row) {
                        is HistoryFlatRow.GroupHeader -> {
                            GroupHeaderBar(group = row.group)
                        }
                        is HistoryFlatRow.ItemRow -> {
                            val item = row.item
                            TransactionItemRow(
                                item = item,
                                onClick = {
                                    if (item.expense != null) {
                                        onExpenseClick(item.expense)
                                    } else {
                                        detailItemToShow = item
                                    }
                                },
                                onDeleteClick = { itemToDelete = item }
                            )
                        }
                        is HistoryFlatRow.GroupSpacer -> {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }

    // Export Dialog (Styled with Royal Palette)
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = CremeCanvas,
            shape = RoundedCornerShape(22.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(RoyalGoldLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            tint = RoyalGoldDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Executive Export Center",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextRoyalCharcoal
                        )
                        Text(
                            text = "Royal Theme • Financial Statements",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalCaramel
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Choose your preferred color-themed format for $totalTransactionsCount ledger records:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextRoyalMuted
                    )

                    // 1. Royal Excel Workbook (.xls)
                    Card(
                        onClick = {
                            showExportDialog = false
                            onExportExcel()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CremeSurface),
                        border = BorderStroke(1.dp, CremeBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RoyalGoldLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TableChart,
                                    contentDescription = null,
                                    tint = RoyalGoldDark,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Excel Workbook (.xls)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextRoyalCharcoal
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = RoyalGoldLight
                                    ) {
                                        Text(
                                            text = "THEMED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalGoldDark,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Royal Navy & Gold styled spreadsheet with KPI cards & currency formats",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextRoyalMuted
                                )
                            }
                        }
                    }

                    // 2. Executive PDF Statement (.pdf)
                    Card(
                        onClick = {
                            showExportDialog = false
                            onExportPdf()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CremeSurface),
                        border = BorderStroke(1.dp, CremeBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFEDEFF7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = RoyalNavy,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Executive PDF Statement",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextRoyalCharcoal
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFEDEFF7)
                                    ) {
                                        Text(
                                            text = "PRINT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalNavy,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Luxury multi-page statement with royal crest, KPIs & full split details",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextRoyalMuted
                                )
                            }
                        }
                    }

                    // 3. Universal Excel CSV Ledger (.csv)
                    Card(
                        onClick = {
                            showExportDialog = false
                            onExportCsv()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CremeSurface),
                        border = BorderStroke(1.dp, CremeBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RoyalCaramelLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TableChart,
                                    contentDescription = null,
                                    tint = RoyalCaramel,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Universal CSV Ledger (.csv)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextRoyalCharcoal
                                )
                                Text(
                                    text = "Structured statement for Google Sheets, LibreOffice & automated pipelines",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextRoyalMuted
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text(
                        text = "Close",
                        fontWeight = FontWeight.Bold,
                        color = RoyalNavy
                    )
                }
            }
        )
    }

    // Detail Dialog for Non-Expense Transactions (Settlements, Friend-Paid records)
    if (detailItemToShow != null) {
        val item = detailItemToShow!!
        val fullDateFormat = remember { SimpleDateFormat("EEEE, dd MMMM yyyy 'at' hh:mm a", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { detailItemToShow = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (item.type) {
                        TransactionType.SETTLEMENT -> {
                            Icon(
                                imageVector = Icons.Default.Handshake,
                                contentDescription = null,
                                tint = Color(0xFF047857),
                                modifier = Modifier.size(24.dp)
                            )
                            Text("Settlement Details")
                        }
                        TransactionType.FRIEND_PAID_FOR_ME -> {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = Color(0xFF9F1239),
                                modifier = Modifier.size(24.dp)
                            )
                            Text("${item.split?.friendName ?: "Friend"} Paid For You")
                        }
                        TransactionType.PAID_FOR_FRIEND -> {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = Color(0xFF92400E),
                                modifier = Modifier.size(24.dp)
                            )
                            Text("Paid for ${item.split?.friendName ?: "Friend"}")
                        }
                        else -> {
                            Text("Transaction Details")
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Amount banner
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when (item.type) {
                            TransactionType.SETTLEMENT -> Color(0xFFD1FAE5)
                            TransactionType.FRIEND_PAID_FOR_ME -> Color(0xFFFCE7F3)
                            else -> Color(0xFFFEF3C7)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "₹" + String.format(Locale.US, "%,.2f", item.amount),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = when (item.type) {
                                    TransactionType.SETTLEMENT -> Color(0xFF047857)
                                    TransactionType.FRIEND_PAID_FOR_ME -> Color(0xFF9F1239)
                                    else -> Color(0xFF92400E)
                                }
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Description / Notes
                    if (item.subtitle.isNotBlank()) {
                        Column {
                            Text(
                                text = "Description / Notes:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Category
                    if (item.categoryName.isNotBlank() && item.categoryName != "Settlement") {
                        Column {
                            Text(
                                text = "Category:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = item.categoryName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Date & Time
                    Column {
                        Text(
                            text = "Recorded On:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = fullDateFormat.format(Date(item.timestamp)),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailItemToShow = null }) {
                    Text("Close")
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        val toDelete = detailItemToShow
                        detailItemToShow = null
                        itemToDelete = toDelete
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete Record")
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (itemToDelete != null) {
        val item = itemToDelete!!
        val title = when (item.type) {
            TransactionType.SETTLEMENT -> "Delete Settlement"
            TransactionType.FRIEND_PAID_FOR_ME -> "Delete Record"
            TransactionType.PAID_FOR_FRIEND -> "Delete Record"
            TransactionType.EXPENSE, TransactionType.EXPENSE_SPLIT -> "Delete Expense"
        }
        val message = when (item.type) {
            TransactionType.SETTLEMENT ->
                "Are you sure you want to delete this settlement of ₹${String.format(Locale.US, "%,.2f", item.amount)} with ${item.settlement?.friendName ?: "friend"}?"
            TransactionType.FRIEND_PAID_FOR_ME ->
                "Are you sure you want to delete this record of ₹${String.format(Locale.US, "%,.2f", item.amount)} paid by ${item.split?.friendName ?: "friend"} for ${item.categoryName}?"
            TransactionType.PAID_FOR_FRIEND ->
                "Are you sure you want to delete this record of ₹${String.format(Locale.US, "%,.2f", item.amount)} paid for ${item.split?.friendName ?: "friend"}?"
            TransactionType.EXPENSE, TransactionType.EXPENSE_SPLIT ->
                "Delete this ₹${String.format(Locale.US, "%,.2f", item.amount)} expense in ${item.categoryName}?"
        }

        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            item.expense != null -> onDeleteExpense(item.expense.id)
                            item.split != null -> onDeleteSplit(item.split.id)
                            item.settlement != null -> onDeleteSettlement(item.settlement.id)
                        }
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun GroupHeaderBar(group: GroupedTransactions) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = group.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF1F5F9)
            ) {
                Text(
                    text = "₹" + String.format(Locale.US, "%,.2f", group.totalAmount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun TransactionItemRow(
    item: TransactionItem,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isSettlement = item.type == TransactionType.SETTLEMENT
    val isPositiveSettlement = isSettlement && item.settlement?.isPaymentToUser == true

    val catColor = parseHexColor(item.categoryColorHex, Color(0xFFA7F3D0))

    // Light green background and soft green border for settlements; clean soft slate for others
    val cardBackground = if (isSettlement) Color(0xFFF0FDF4) else Color(0xFFF8FAFC)
    val cardBorder = if (isSettlement) BorderStroke(1.dp, Color(0xFFBBF7D0)) else BorderStroke(1.dp, Color(0xFFE2E8F0))

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBackground,
        border = cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .testTag("transaction_item_${item.id}_${item.type.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left content: Leading Icon + 2-line Title & Time/Note
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Uniform 40.dp Circular Leading Icon
                if (isSettlement) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDCFCE7)), // Soft mint
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Handshake,
                            contentDescription = "Settlement",
                            tint = Color(0xFF15803D),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (item.type == TransactionType.EXPENSE_SPLIT) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEDE9FE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = "Split",
                            tint = Color(0xFF6D28D9),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (item.type == TransactionType.FRIEND_PAID_FOR_ME || item.type == TransactionType.PAID_FOR_FRIEND) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (item.type == TransactionType.FRIEND_PAID_FOR_ME) Color(0xFFFCE7F3) else Color(0xFFFEF3C7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.split?.friendName?.firstOrNull()?.uppercase() ?: "F",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (item.type == TransactionType.FRIEND_PAID_FOR_ME) Color(0xFF9F1239) else Color(0xFF92400E)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(catColor.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.categoryName.firstOrNull()?.uppercase() ?: "•",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.DarkGray
                        )
                    }
                }

                // Text details: Exactly 2 balanced, non-wrapping lines for uniform card sizing
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    // Line 1: Title
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSettlement) Color(0xFF14532D) else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Line 2: Formatted Time (+ optional short custom note, avoiding automated descriptions)
                    val timeText = item.formattedTime.ifEmpty {
                        remember(item.timestamp) {
                            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(item.timestamp))
                        }
                    }
                    val cleanSubtitle = item.subtitle.trim()
                    val secondaryText = if (cleanSubtitle.isNotBlank()) {
                        "$timeText • $cleanSubtitle"
                    } else {
                        timeText
                    }

                    Text(
                        text = secondaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSettlement) Color(0xFF166534) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right content: Amount & Delete action
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val amountColor = when {
                    isPositiveSettlement -> Color(0xFF15803D)
                    isSettlement -> Color(0xFF166534)
                    else -> MaterialTheme.colorScheme.onSurface
                }
                val amountPrefix = if (isPositiveSettlement) "+₹" else "₹"

                Text(
                    text = amountPrefix + String.format(Locale.US, "%,.2f", item.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = amountColor
                )

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
