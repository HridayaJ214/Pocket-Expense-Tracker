package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryEntity
import com.example.data.ExpenseSplitEntity
import com.example.data.FriendEntity
import com.example.data.FriendSettlementEntity
import com.example.ui.FriendBalance
import com.example.ui.theme.CremeBorder
import com.example.ui.theme.CremeSurface
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelMintLight
import com.example.ui.theme.PastelRose
import com.example.ui.theme.PastelRoseLight
import com.example.ui.theme.PastelSwatches
import com.example.ui.theme.brushTextured
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.wallTexturedCreme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun AddFriendDialog(
    onDismiss: () -> Unit,
    onSaveFriend: (name: String, colorHex: String) -> Unit
) {
    var friendName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(PastelSwatches[1]) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Friend",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Add a friend to split expenses and track individual balances.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = friendName,
                    onValueChange = {
                        friendName = it
                        errorMessage = null
                    },
                    label = { Text("Friend's Name") },
                    placeholder = { Text("e.g. Rahul, Priya, Alex") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("friend_name_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Choose Avatar Pastel Color:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PastelSwatches.forEach { hex ->
                        val color = parseHexColor(hex, Color(0xFFC4B5FD))
                        val isSelected = selectedColor == hex

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Color(0xFF1E293B),
                                    modifier = Modifier.size(18.dp)
                                )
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (friendName.isBlank()) {
                        errorMessage = "Please enter a name"
                        return@Button
                    }
                    onSaveFriend(friendName.trim(), selectedColor)
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_add_friend_button")
            ) {
                Text("Add Friend")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditFriendDialog(
    friend: FriendEntity,
    onDismiss: () -> Unit,
    onSaveFriend: (name: String, colorHex: String) -> Unit
) {
    var friendName by remember { mutableStateOf(friend.name) }
    var selectedColor by remember { mutableStateOf(friend.colorHex) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Friend Details",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Update name and avatar color for this friend.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = friendName,
                    onValueChange = {
                        friendName = it
                        errorMessage = null
                    },
                    label = { Text("Friend's Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_friend_name_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Avatar Color Theme:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PastelSwatches.forEach { hex ->
                        val color = parseHexColor(hex, Color(0xFF935116))
                        val isSelected = selectedColor.equals(hex, ignoreCase = true)

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (friendName.isBlank()) {
                        errorMessage = "Please enter a name"
                        return@Button
                    }
                    onSaveFriend(friendName.trim(), selectedColor)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_edit_friend_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Record a direct custom amount to pay or receive with a friend
 * WITHOUT needing to log a category expense.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordDirectSplitSheet(
    friends: List<FriendEntity>,
    categories: List<CategoryEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSaveDirectSplit: (friendId: Long, friendName: String, amount: Double, isUserOwed: Boolean, notes: String, categoryName: String, categoryColorHex: String) -> Unit,
    onOpenAddFriend: () -> Unit,
    onOpenAddCategory: () -> Unit = {}
) {
    var selectedFriend by remember { mutableStateOf(friends.firstOrNull()) }
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull()) }

    var knownFriendIds by remember { mutableStateOf(friends.map { it.id }.toSet()) }
    LaunchedEffect(friends) {
        val newlyAdded = friends.firstOrNull { it.id !in knownFriendIds }
        if (newlyAdded != null) {
            selectedFriend = newlyAdded
        } else if (selectedFriend == null || friends.none { it.id == selectedFriend?.id }) {
            selectedFriend = friends.firstOrNull()
        }
        knownFriendIds = friends.map { it.id }.toSet()
    }

    var knownCategoryIds by remember { mutableStateOf(categories.map { it.id }.toSet()) }
    LaunchedEffect(categories) {
        val newlyAdded = categories.firstOrNull { it.id !in knownCategoryIds }
        if (newlyAdded != null) {
            selectedCategory = newlyAdded
        } else if (selectedCategory == null || categories.none { it.id == selectedCategory?.id }) {
            selectedCategory = categories.firstOrNull()
        }
        knownCategoryIds = categories.map { it.id }.toSet()
    }

    // isUserOwed = true: "I paid on friend's behalf (Friend owes me)"
    // isUserOwed = false: "Friend paid on my behalf (I owe friend)"
    var isUserOwed by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Record Split / IOU",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Record money paid or owed with category tracking. Shows in Recent Transactions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (friends.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No friends added yet. Please add a friend first.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(onClick = onOpenAddFriend) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Friend")
                        }
                    }
                }
            } else {
                // Friend Selector Chips
                Text(
                    text = "Select Friend:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    friends.forEach { friend ->
                        val isSelected = selectedFriend?.id == friend.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFriend = friend },
                            label = { Text(friend.name) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    TextButton(onClick = onOpenAddFriend) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add More", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Type of Record: Who paid on whose behalf?
                Text(
                    text = "Transaction Type:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isUserOwed,
                        onClick = { isUserOwed = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Friend paid for me", style = MaterialTheme.typography.labelSmall)
                    }

                    SegmentedButton(
                        selected = isUserOwed,
                        onClick = { isUserOwed = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("I paid for friend", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Explanatory note
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (!isUserOwed) Color(0xFFFCE7F3) else Color(0xFFD1FAE5),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (!isUserOwed) {
                            "${selectedFriend?.name ?: "Friend"} paid on your behalf. This will appear in Recent Transactions stating '${selectedFriend?.name ?: "Friend"} paid for me'."
                        } else {
                            "You paid on ${selectedFriend?.name ?: "friend"}'s behalf. ${selectedFriend?.name ?: "Friend"} will owe you this amount."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (!isUserOwed) Color(0xFF991B1B) else Color(0xFF047857),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Category Selection
                Text(
                    text = "Select Category:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        val isSelected = selectedCategory?.id == category.id
                        val catColor = parseHexColor(category.colorHex, Color(0xFF8B5CF6))
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = category },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(catColor)
                                )
                            },
                            label = { Text(category.name) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    TextButton(onClick = onOpenAddCategory) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Category", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Amount Field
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
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Notes / Description
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Description (e.g. Cab fare, Movie tickets, Dinner)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val parsed = amountText.toDoubleOrNull()
                        if (parsed == null || parsed <= 0) {
                            errorMessage = "Please enter a valid amount"
                            return@Button
                        }
                        val friend = selectedFriend
                        if (friend == null) {
                            errorMessage = "Please select a friend"
                            return@Button
                        }

                        val cat = selectedCategory
                        val catName = cat?.name ?: "General"
                        val catColor = cat?.colorHex ?: "#8B5CF6"

                        onSaveDirectSplit(
                            friend.id,
                            friend.name,
                            parsed,
                            isUserOwed,
                            notesText.trim(),
                            catName,
                            catColor
                        )
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Record Balance",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SettleUpDialog(
    friend: FriendEntity,
    currentBalance: Double,
    splits: List<ExpenseSplitEntity> = emptyList(),
    onDismiss: () -> Unit,
    onConfirmSettlement: (amount: Double, isPaymentToUser: Boolean, notes: String) -> Unit
) {
    val defaultAmount = abs(currentBalance)
    var amountText by remember { mutableStateOf(if (defaultAmount > 0) String.format(Locale.US, "%.2f", defaultAmount) else "") }
    var isPaymentToUser by remember { mutableStateOf(currentBalance >= 0) }

    val friendSplits = remember(splits, friend.id) {
        splits.filter { it.friendId == friend.id }.sortedByDescending { it.timestamp }
    }
    val latestSplit = friendSplits.firstOrNull()

    var notesText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Settle Up with ${friend.name}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (currentBalance > 0.01) {
                        "${friend.name} owes you ₹${String.format(Locale.US, "%,.2f", currentBalance)}"
                    } else if (currentBalance < -0.01) {
                        "You owe ${friend.name} ₹${String.format(Locale.US, "%,.2f", abs(currentBalance))}"
                    } else {
                        "You and ${friend.name} are already settled up!"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { isPaymentToUser = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${friend.name} paid me",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isPaymentToUser) FontWeight.Bold else FontWeight.Normal
                        )
                    }

                    FilledTonalButton(
                        onClick = { isPaymentToUser = false },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "I paid ${friend.name}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (!isPaymentToUser) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMessage = null
                    },
                    label = { Text("Settlement Amount (₹)") },
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Note / Memo (Optional)") },
                    placeholder = { Text("e.g. Cash, UPI, Settle up") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0) {
                        errorMessage = "Enter a valid amount greater than 0"
                        return@Button
                    }
                    onConfirmSettlement(
                        amount,
                        isPaymentToUser,
                        notesText.trim()
                    )
                    onDismiss()
                }
            ) {
                Text("Record Settlement")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Friends & Split View:
 * Notice: As requested, the overall banner is removed.
 * Individual net balances are displayed clearly and prominently under each friend's name!
 */
@Composable
fun FriendsSplitView(
    friendBalances: List<FriendBalance>,
    onAddFriendClick: () -> Unit,
    onFriendClick: (FriendEntity) -> Unit,
    onQuickSettleClick: (FriendEntity, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Clean Header with "+ Add Friend" action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Friend Balances",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Individual net balance shown under each friend",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilledTonalIconButton(
                onClick = onAddFriendClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .size(42.dp)
                    .testTag("add_friend_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = "Add Friend",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (friendBalances.isEmpty()) {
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
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No Friends Added Yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Add friends to split bills or record custom balances.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onAddFriendClick) {
                        Text("Add Your First Friend")
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(friendBalances, key = { it.friend.id }) { item ->
                    FriendBalanceCard(
                        item = item,
                        onClick = { onFriendClick(item.friend) },
                        onSettleClick = { onQuickSettleClick(item.friend, item.netBalance) }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}

/**
 * Individual Friend Card:
 * Features friend avatar, name, and ALWAYS prominent individual net balance under the name!
 */
@Composable
fun FriendBalanceCard(
    item: FriendBalance,
    onClick: () -> Unit,
    onSettleClick: () -> Unit
) {
    val friend = item.friend
    val balance = item.netBalance
    val avatarColor = parseHexColor(friend.colorHex, Color(0xFFC4B5FD))

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CremeSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CremeBorder.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("friend_card_${friend.id}")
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
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Avatar
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = friend.name.firstOrNull()?.uppercase() ?: "F",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                }

                Column {
                    // Friend Name
                    Text(
                        text = friend.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // ALWAYS PROMINENT NET BALANCE DIRECTLY UNDER NAME
                    if (balance > 0.01) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFD1FAE5) // Soft Pastel Mint
                        ) {
                            Text(
                                text = "Owes you ₹${String.format(Locale.US, "%,.2f", balance)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF065F46),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else if (balance < -0.01) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFCE7F3) // Soft Pastel Rose
                        ) {
                            Text(
                                text = "You owe ₹${String.format(Locale.US, "%,.2f", abs(balance))}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF9F1239),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF1F5F9)
                        ) {
                            Text(
                                text = "All settled up",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Quick Settle Button
            FilledTonalButton(
                onClick = onSettleClick,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "Settle",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendDetailSheet(
    friend: FriendEntity,
    netBalance: Double,
    splits: List<ExpenseSplitEntity>,
    settlements: List<FriendSettlementEntity>,
    onDismiss: () -> Unit,
    onSettleClick: () -> Unit,
    onEditFriend: () -> Unit,
    onDeleteFriend: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            // Top: Friend Name & Actions (Edit & Delete)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(friend.colorHex, Color(0xFFC4B5FD))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = friend.name.firstOrNull()?.uppercase() ?: "F",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    }

                    Column {
                        Text(
                            text = friend.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (netBalance > 0.01) "Owes you ₹${String.format(Locale.US, "%,.2f", netBalance)}"
                            else if (netBalance < -0.01) "You owe ₹${String.format(Locale.US, "%,.2f", abs(netBalance))}"
                            else "All settled up",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (netBalance > 0.01) Color(0xFF047857) else if (netBalance < -0.01) Color(0xFF991B1B) else Color(0xFF64748B)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditFriend,
                        modifier = Modifier.testTag("edit_friend_details_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Friend",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_friend_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Friend",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action: Settle Up
            Button(
                onClick = onSettleClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Record Settlement", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "History with ${friend.name}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            val allActivities = remember(splits, settlements, friend.name) {
                val list = ArrayList<Triple<String, Long, String>>(splits.size + settlements.size)
                splits.forEach { s ->
                    val desc = if (s.isUserOwed) {
                        "${friend.name} owes you ₹${String.format(Locale.US, "%,.2f", s.shareAmount)} (${s.notes.ifBlank { "Expense split" }})"
                    } else {
                        "You owe ${friend.name} ₹${String.format(Locale.US, "%,.2f", s.shareAmount)} (${s.notes.ifBlank { "Expense split" }})"
                    }
                    list.add(Triple("split_${s.id}", s.timestamp, desc))
                }
                settlements.forEach { st ->
                    val desc = if (st.isPaymentToUser) {
                        "✓ ${friend.name} paid you ₹${String.format(Locale.US, "%,.2f", st.amount)} (${st.notes})"
                    } else {
                        "✓ You paid ${friend.name} ₹${String.format(Locale.US, "%,.2f", st.amount)} (${st.notes})"
                    }
                    list.add(Triple("settle_${st.id}", st.timestamp, desc))
                }
                list.sortedByDescending { it.second }
            }

            if (allActivities.isEmpty()) {
                Text(
                    text = "No recorded splits or settlements yet with ${friend.name}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 280.dp)
                ) {
                    items(allActivities, key = { it.first }) { (_, timestamp, desc) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = dateFormat.format(Date(timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Friend") },
            text = { Text("Delete ${friend.name}? This will also delete all splits and settlements with them.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFriend()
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
