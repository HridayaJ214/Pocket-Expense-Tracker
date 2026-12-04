package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CategoryEntity
import com.example.data.ExpenseEntity
import com.example.data.ExpenseSplitEntity
import com.example.data.FriendEntity
import com.example.ui.theme.parseHexColor
import java.util.Locale
import kotlin.math.abs

enum class SplitType {
    EQUAL,
    CUSTOM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseFormSheet(
    expenseToEdit: ExpenseEntity? = null,
    initialSplits: List<ExpenseSplitEntity> = emptyList(),
    categories: List<CategoryEntity>,
    friends: List<FriendEntity>,
    onDismiss: () -> Unit,
    onSaveExpense: (
        amount: Double,
        categoryName: String,
        categoryColorHex: String,
        notes: String,
        isSplit: Boolean,
        splits: List<ExpenseSplitEntity>
    ) -> Unit,
    onDeleteExpense: ((Long) -> Unit)? = null,
    onOpenAddCategory: () -> Unit,
    onOpenAddFriend: () -> Unit
) {
    val isEditMode = expenseToEdit != null
    val formKey = expenseToEdit?.id ?: -1L

    var amountText by remember(formKey) {
        mutableStateOf(if (isEditMode) String.format(Locale.US, "%.2f", expenseToEdit!!.amount) else "")
    }
    var selectedCategory by remember(formKey) {
        mutableStateOf(
            if (isEditMode) {
                categories.find { it.name == expenseToEdit!!.categoryName } ?: categories.firstOrNull()
            } else {
                categories.firstOrNull()
            }
        )
    }
    var knownCategoryIds by remember(formKey) { mutableStateOf(categories.map { it.id }.toSet()) }
    LaunchedEffect(categories) {
        val newlyAdded = categories.firstOrNull { it.id !in knownCategoryIds }
        if (newlyAdded != null) {
            selectedCategory = newlyAdded
        } else if (selectedCategory == null || categories.none { it.id == selectedCategory?.id }) {
            selectedCategory = if (isEditMode) {
                categories.find { it.name == expenseToEdit!!.categoryName } ?: categories.firstOrNull()
            } else {
                categories.firstOrNull()
            }
        }
        knownCategoryIds = categories.map { it.id }.toSet()
    }

    var notesText by remember(formKey) { mutableStateOf(expenseToEdit?.notes ?: "") }
    var isSplitEnabled by remember(formKey) { mutableStateOf(expenseToEdit?.isSplit ?: false) }

    // Who paid? true: user paid; false: friend paid
    var userPaid by remember(formKey) {
        val initialUserPaid = if (initialSplits.isNotEmpty()) initialSplits.first().isUserOwed else true
        mutableStateOf(initialUserPaid)
    }

    // Split Mode: EQUAL or CUSTOM
    var splitType by remember(formKey) {
        val isUnequal = when {
            initialSplits.size > 1 -> {
                val firstShare = initialSplits.first().shareAmount
                initialSplits.any { abs(it.shareAmount - firstShare) > 0.05 }
            }
            initialSplits.size == 1 && isEditMode -> {
                val expectedEqual = expenseToEdit!!.amount / 2.0
                abs(initialSplits.first().shareAmount - expectedEqual) > 0.05
            }
            else -> false
        }
        mutableStateOf(if (isUnequal) SplitType.CUSTOM else SplitType.EQUAL)
    }

    // Selected friend IDs for split
    val initialFriendIds = remember(formKey, initialSplits) {
        initialSplits.map { it.friendId }.toSet()
    }
    var selectedFriendIds by remember(formKey) { mutableStateOf(initialFriendIds) }

    var payerFriendId by remember(formKey) {
        mutableStateOf(
            initialSplits.firstOrNull { !it.isUserOwed }?.friendId
                ?: initialFriendIds.firstOrNull()
        )
    }

    var knownFriendIds by remember(formKey) { mutableStateOf(friends.map { it.id }.toSet()) }
    LaunchedEffect(friends) {
        val newlyAdded = friends.firstOrNull { it.id !in knownFriendIds }
        if (newlyAdded != null && isSplitEnabled) {
            selectedFriendIds = selectedFriendIds + newlyAdded.id
            if (payerFriendId == null) payerFriendId = newlyAdded.id
        }
        knownFriendIds = friends.map { it.id }.toSet()
    }

    LaunchedEffect(selectedFriendIds) {
        if (payerFriendId == null || payerFriendId !in selectedFriendIds) {
            payerFriendId = selectedFriendIds.firstOrNull()
        }
    }

    // Custom share amounts map: friendId -> friend's share amount string
    val customShares = remember(formKey) {
        val map = mutableStateMapOf<Long, String>()
        if (isEditMode && initialSplits.size == 1 && !initialSplits.first().isUserOwed) {
            val s = initialSplits.first()
            val friendPortion = maxOf(0.0, expenseToEdit!!.amount - s.shareAmount)
            map[s.friendId] = String.format(Locale.US, "%.2f", friendPortion)
        } else {
            initialSplits.forEach { split ->
                map[split.friendId] = String.format(Locale.US, "%.2f", split.shareAmount)
            }
        }
        map
    }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scrollState = rememberScrollState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
                .verticalScroll(scrollState)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditMode) "Edit Transaction" else "Add New Expense",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                if (isEditMode && onDeleteExpense != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_expense_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Expense",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Amount Field with prominent INR symbol
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorMessage = null
                },
                label = { Text("Amount") },
                leadingIcon = {
                    Text(
                        text = "₹",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Category Selection Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TextButton(onClick = onOpenAddCategory) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Category")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (categories.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "No categories yet. Create one!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(onClick = onOpenAddCategory) {
                            Text("Create")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategory?.id == cat.id
                        val catColor = parseHexColor(cat.colorHex, Color(0xFFA7F3D0))

                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(catColor)
                                )
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Notes field
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("e.g. Dinner with friends, Grocery list") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_notes_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Split with Friends Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Split with Friends",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Switch(
                            checked = isSplitEnabled,
                            onCheckedChange = { isSplitEnabled = it },
                            modifier = Modifier.testTag("split_switch")
                        )
                    }

                    if (isSplitEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))

                        // Category indicator for split
                        selectedCategory?.let { cat ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = parseHexColor(cat.colorHex, Color(0xFFEDE9FE)).copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Category,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Split categorized under: ${cat.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        if (friends.isEmpty()) {
                            Text(
                                text = "You have not added any friends yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FilledTonalButton(onClick = onOpenAddFriend) {
                                Icon(Icons.Default.PersonAdd, contentDescription = "Add Friend", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Friend")
                            }
                        } else {
                            // Split Mode Selector: Equal vs Custom
                            Text(
                                text = "Split Method:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = splitType == SplitType.EQUAL,
                                    onClick = { splitType = SplitType.EQUAL },
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                                ) {
                                    Text("Equal Split")
                                }

                                SegmentedButton(
                                    selected = splitType == SplitType.CUSTOM,
                                    onClick = { splitType = SplitType.CUSTOM },
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                                ) {
                                    Text("Custom Amount")
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Who Paid?
                            Text(
                                text = "Who paid?",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = userPaid,
                                    onClick = { userPaid = true },
                                    label = { Text("Paid by You") }
                                )

                                FilterChip(
                                    selected = !userPaid,
                                    onClick = { userPaid = false },
                                    label = { Text("Paid by Friend") }
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Select friends to share with:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
                            val totalPeople = 1 + selectedFriendIds.size

                            friends.forEach { friend ->
                                val isChecked = selectedFriendIds.contains(friend.id)

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (isChecked) {
                                                    selectedFriendIds = selectedFriendIds - friend.id
                                                    customShares.remove(friend.id)
                                                } else {
                                                    val newSet = selectedFriendIds + friend.id
                                                    selectedFriendIds = newSet
                                                    val initialShare = if (parsedAmount > 0) {
                                                        parsedAmount / (1 + newSet.size)
                                                    } else 0.0
                                                    customShares[friend.id] = String.format(Locale.US, "%.2f", initialShare)
                                                }
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { checked ->
                                                    if (checked) {
                                                        val newSet = selectedFriendIds + friend.id
                                                        selectedFriendIds = newSet
                                                        val initialShare = if (parsedAmount > 0) {
                                                            parsedAmount / (1 + newSet.size)
                                                        } else 0.0
                                                        customShares[friend.id] = String.format(Locale.US, "%.2f", initialShare)
                                                    } else {
                                                        selectedFriendIds = selectedFriendIds - friend.id
                                                        customShares.remove(friend.id)
                                                    }
                                                }
                                            )
                                            Text(
                                                text = friend.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        }

                                        // In EQUAL mode, show computed equal share next to name
                                        if (isChecked && splitType == SplitType.EQUAL && parsedAmount > 0) {
                                            val equalShare = parsedAmount / totalPeople
                                            Text(
                                                text = "₹${String.format(Locale.US, "%,.2f", equalShare)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    // In CUSTOM mode, if friend is checked, show an editable amount input field!
                                    if (isChecked && splitType == SplitType.CUSTOM) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 40.dp, end = 8.dp, top = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = customShares[friend.id] ?: "",
                                                onValueChange = { newShare ->
                                                    customShares[friend.id] = newShare
                                                },
                                                label = { Text("${friend.name}'s Share") },
                                                leadingIcon = {
                                                    Text(
                                                        text = "₹",
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            TextButton(onClick = onOpenAddFriend) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Another Friend", style = MaterialTheme.typography.bodySmall)
                            }

                            // When Paid by Friend and multiple friends selected, allow picking which friend paid
                            if (!userPaid && selectedFriendIds.size > 1) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Which friend paid the bill?",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    friends.filter { it.id in selectedFriendIds }.forEach { friend ->
                                        FilterChip(
                                            selected = payerFriendId == friend.id,
                                            onClick = { payerFriendId = friend.id },
                                            label = { Text(friend.name) }
                                        )
                                    }
                                }
                            }

                            // Dynamic summary calculation box
                            if (parsedAmount > 0 && selectedFriendIds.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))

                                val friendsTotal = if (splitType == SplitType.EQUAL) {
                                    val equalShare = parsedAmount / totalPeople
                                    equalShare * selectedFriendIds.size
                                } else {
                                    selectedFriendIds.sumOf { id ->
                                        customShares[id]?.toDoubleOrNull() ?: 0.0
                                    }
                                }

                                val userShare = maxOf(0.0, parsedAmount - friendsTotal)
                                val exceedsTotal = friendsTotal > parsedAmount + 0.01

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFEDE9FE),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = if (splitType == SplitType.EQUAL) "Equal Split Summary" else "Custom Split Summary",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF5B21B6)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Total: ₹${String.format(Locale.US, "%,.2f", parsedAmount)} • Friends: ₹${String.format(Locale.US, "%,.2f", friendsTotal)} • Your Net Share: ₹${String.format(Locale.US, "%,.2f", userShare)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF4C1D95)
                                        )

                                        Spacer(modifier = Modifier.height(2.dp))

                                        val payerName = friends.find { it.id == payerFriendId }?.name ?: "friend"
                                        val statusText = if (userPaid) {
                                            "Friends owe you ₹${String.format(Locale.US, "%,.2f", friendsTotal)}"
                                        } else {
                                            "You owe $payerName your share: ₹${String.format(Locale.US, "%,.2f", userShare)}"
                                        }
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (userPaid) Color(0xFF047857) else Color(0xFF991B1B)
                                        )

                                        if (exceedsTotal) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Warning: Friends' shares exceed total amount!",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFDC2626)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Submit Button
            Button(
                onClick = {
                    val parsed = amountText.toDoubleOrNull()
                    if (parsed == null || parsed <= 0) {
                        errorMessage = "Please enter a valid amount"
                        return@Button
                    }
                    val category = selectedCategory
                    if (category == null) {
                        errorMessage = "Please create or select a category"
                        return@Button
                    }

                    // Build splits
                    val splitTimestamp = expenseToEdit?.timestamp ?: System.currentTimeMillis()
                    val splitsList = mutableListOf<ExpenseSplitEntity>()
                    if (isSplitEnabled && selectedFriendIds.isNotEmpty()) {
                        if (splitType == SplitType.EQUAL) {
                            val totalPeople = 1 + selectedFriendIds.size
                            val equalShare = parsed / totalPeople

                            if (userPaid) {
                                selectedFriendIds.forEach { friendId ->
                                    val friendName = friends.find { it.id == friendId }?.name ?: "Friend"
                                    splitsList.add(
                                        ExpenseSplitEntity(
                                            expenseId = expenseToEdit?.id ?: 0L,
                                            friendId = friendId,
                                            friendName = friendName,
                                            shareAmount = equalShare,
                                            isUserOwed = true,
                                            notes = notesText.trim(),
                                            categoryName = category.name,
                                            categoryColorHex = category.colorHex,
                                            timestamp = splitTimestamp
                                        )
                                    )
                                }
                            } else {
                                val resolvedPayerId = payerFriendId?.takeIf { it in selectedFriendIds }
                                    ?: selectedFriendIds.first()
                                val payerName = friends.find { it.id == resolvedPayerId }?.name ?: "Friend"
                                splitsList.add(
                                    ExpenseSplitEntity(
                                        expenseId = expenseToEdit?.id ?: 0L,
                                        friendId = resolvedPayerId,
                                        friendName = payerName,
                                        shareAmount = equalShare,
                                        isUserOwed = false,
                                        notes = notesText.trim(),
                                        categoryName = category.name,
                                        categoryColorHex = category.colorHex,
                                        timestamp = splitTimestamp
                                    )
                                )
                            }
                        } else {
                            // Custom Split: take custom shares entered for friends
                            var sumCustom = 0.0
                            val customPerFriend = mutableListOf<Pair<Long, Double>>()
                            for (friendId in selectedFriendIds) {
                                val customAmount = customShares[friendId]?.toDoubleOrNull() ?: 0.0
                                if (customAmount <= 0) {
                                    errorMessage = "Please enter a valid custom amount for each selected friend"
                                    return@Button
                                }
                                sumCustom += customAmount
                                customPerFriend.add(friendId to customAmount)
                            }
                            if (sumCustom > parsed + 0.01) {
                                errorMessage = "Sum of friends' custom shares (₹${String.format(Locale.US, "%,.2f", sumCustom)}) cannot exceed expense total (₹${String.format(Locale.US, "%,.2f", parsed)})"
                                return@Button
                            }

                            if (userPaid) {
                                for ((friendId, customAmount) in customPerFriend) {
                                    val friendName = friends.find { it.id == friendId }?.name ?: "Friend"
                                    splitsList.add(
                                        ExpenseSplitEntity(
                                            expenseId = expenseToEdit?.id ?: 0L,
                                            friendId = friendId,
                                            friendName = friendName,
                                            shareAmount = customAmount,
                                            isUserOwed = true,
                                            notes = notesText.trim(),
                                            categoryName = category.name,
                                            categoryColorHex = category.colorHex,
                                            timestamp = splitTimestamp
                                        )
                                    )
                                }
                            } else {
                                val userShare = maxOf(0.0, parsed - sumCustom)
                                if (userShare <= 0.01) {
                                    errorMessage = "Your net share is ₹0.00, so you do not owe the friend anything"
                                    return@Button
                                }
                                val resolvedPayerId = payerFriendId?.takeIf { it in selectedFriendIds }
                                    ?: selectedFriendIds.first()
                                val payerName = friends.find { it.id == resolvedPayerId }?.name ?: "Friend"
                                splitsList.add(
                                    ExpenseSplitEntity(
                                        expenseId = expenseToEdit?.id ?: 0L,
                                        friendId = resolvedPayerId,
                                        friendName = payerName,
                                        shareAmount = userShare,
                                        isUserOwed = false,
                                        notes = notesText.trim(),
                                        categoryName = category.name,
                                        categoryColorHex = category.colorHex,
                                        timestamp = splitTimestamp
                                    )
                                )
                            }
                        }
                    }

                    onSaveExpense(
                        parsed,
                        category.name,
                        category.colorHex,
                        notesText.trim(),
                        isSplitEnabled && splitsList.isNotEmpty(),
                        splitsList
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_expense_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (isEditMode) "Save Changes" else "Add Expense",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showDeleteConfirm && expenseToEdit != null && onDeleteExpense != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Transaction") },
            text = { Text("Are you sure you want to delete this ₹${String.format(Locale.US, "%,.2f", expenseToEdit.amount)} transaction? This will also remove any associated splits.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(expenseToEdit.id)
                        showDeleteConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
