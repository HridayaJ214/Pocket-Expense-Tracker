package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryEntity
import com.example.data.ExpenseEntity
import com.example.data.ExpenseSplitEntity
import com.example.ui.CategoryComparison
import com.example.ui.CategorySpending
import com.example.ui.MonthComparisonSummary
import com.example.ui.theme.CremeBorder
import com.example.ui.theme.CremeSurface
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.wallTexturedCreme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private data class CategoryEntryItem(
    val key: String,
    val title: String,
    val timestamp: Long,
    val netAmount: Double
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalysisScreen(
    categorySpendings: List<CategorySpending>,
    monthComparison: MonthComparisonSummary,
    categoryComparisons: List<CategoryComparison>,
    categories: List<CategoryEntity>,
    allExpenses: List<ExpenseEntity> = emptyList(),
    allSplits: List<ExpenseSplitEntity> = emptyList(),
    onOpenManageCategories: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Multi-category and single-category selection filter state
    var selectedCategories by remember { mutableStateOf(setOf<String>()) }

    // Aggregate unique category names for selection chips
    val allCategoryNames = remember(categories, categoryComparisons) {
        val names = linkedSetOf<String>()
        categories.forEach { names.add(it.name) }
        categoryComparisons.forEach { names.add(it.categoryName) }
        names.toList()
    }

    // Determine current mode
    val isAllSelected = selectedCategories.isEmpty()
    val isSingleCategory = selectedCategories.size == 1
    val isSomeCategories = selectedCategories.size > 1

    // Calculations based on filter selection
    val totalThisMonthAll = monthComparison.currentMonthTotal
    val totalLastMonthAll = monthComparison.previousMonthTotal

    // Category entries in current month (memoized when a single category is selected)
    val catEntriesThisMonth = remember(allExpenses, allSplits, selectedCategories) {
        if (selectedCategories.size != 1) {
            emptyList()
        } else {
            val catName = selectedCategories.first()
            val cal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            val endMs = cal.timeInMillis

            val splitsByExpenseId = allSplits.filter { it.expenseId > 0L }.groupBy { it.expenseId }
            val entries = mutableListOf<CategoryEntryItem>()

            allExpenses.forEach { exp ->
                if (exp.timestamp in startMs until endMs &&
                    exp.categoryName.equals(catName, ignoreCase = true)
                ) {
                    val expSplits = splitsByExpenseId[exp.id].orEmpty()
                    val personalAmt = if (expSplits.isEmpty()) {
                        exp.amount
                    } else if (expSplits.all { !it.isUserOwed }) {
                        expSplits.sumOf { it.shareAmount }
                    } else {
                        (exp.amount - expSplits.filter { it.isUserOwed }.sumOf { it.shareAmount }).coerceAtLeast(0.0)
                    }
                    if (personalAmt > 0.009) {
                        entries.add(
                            CategoryEntryItem(
                                key = "exp_${exp.id}",
                                title = exp.notes.ifBlank { "Expense" },
                                timestamp = exp.timestamp,
                                netAmount = personalAmt
                            )
                        )
                    }
                }
            }

            allSplits.forEach { split ->
                if (split.expenseId == 0L && !split.isUserOwed &&
                    split.timestamp in startMs until endMs &&
                    split.categoryName.equals(catName, ignoreCase = true)
                ) {
                    entries.add(
                        CategoryEntryItem(
                            key = "split_${split.id}",
                            title = split.notes.ifBlank { "${split.friendName} paid for you" },
                            timestamp = split.timestamp,
                            netAmount = split.shareAmount
                        )
                    )
                }
            }

            entries.sortedByDescending { it.timestamp }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))

            // TOP ACTION ROW & CATEGORY FILTER BAR
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CremeSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CremeBorder.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null,
                                tint = Color(0xFF6366F1),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "ANALYZE BY CATEGORY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenManageCategories,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Categories", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Horizontal Scrolling Filter Chips for Single & Multiple Categories
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // "All Categories" chip
                        FilterChip(
                            selected = isAllSelected,
                            onClick = { selectedCategories = emptySet() },
                            label = {
                                Text(
                                    "All Categories",
                                    fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = if (isAllSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFEDE9FE),
                                selectedLabelColor = Color(0xFF6D28D9)
                            )
                        )

                        // Individual Category chips
                        allCategoryNames.forEach { catName ->
                            val isSelected = selectedCategories.contains(catName)
                            val catEntity = categories.find { it.name.equals(catName, ignoreCase = true) }
                            val catComp = categoryComparisons.find { it.categoryName.equals(catName, ignoreCase = true) }
                            val colorHex = catEntity?.colorHex ?: catComp?.colorHex ?: "#10B981"
                            val catColor = parseHexColor(colorHex, Color(0xFF10B981))

                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategories = if (isSelected) {
                                        selectedCategories - catName
                                    } else {
                                        selectedCategories + catName
                                    }
                                },
                                label = {
                                    Text(
                                        catName,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(catColor)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = catColor.copy(alpha = 0.2f),
                                    selectedLabelColor = Color(0xFF0F172A)
                                )
                            )
                        }
                    }

                    // Status banner below chips
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    isAllSelected -> "Showing overview across all categories. Select any category to inspect individually or multiple categories to compare."
                                    isSingleCategory -> "Single Category Deep Dive: ${selectedCategories.first()}"
                                    else -> "Subset Analysis: ${selectedCategories.size} categories selected"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF475569),
                                modifier = Modifier.weight(1f)
                            )

                            if (!isAllSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFEDE9FE),
                                    modifier = Modifier.clickable { selectedCategories = emptySet() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Reset filter",
                                            tint = Color(0xFF6D28D9),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "View All",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF6D28D9)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- RENDER DEDICATED VIEW ACCORDING TO SELECTION MODE ---

        if (isAllSelected) {
            // ==========================================
            // MODE 1: ALL CATEGORIES (STANDARD OVERVIEW)
            // ==========================================

            item {
                // Month-over-Month Overview Card
                MonthComparisonOverviewCard(
                    totalThisMonth = totalThisMonthAll,
                    totalLastMonth = totalLastMonthAll,
                    diffPercent = monthComparison.differencePercent
                )
            }

            item {
                // Category Breakdown Pie Chart Card
                CategoryBreakdownPieCard(
                    categorySpendings = categorySpendings,
                    totalThisMonth = totalThisMonthAll
                )
            }

            item {
                // Month-over-Month Comparison Dual Bars
                MonthOverMonthBarsCard(
                    comparisons = categoryComparisons,
                    title = "Category Comparison (This Month vs Last Month)"
                )
            }
        } else if (isSingleCategory) {
            // ==========================================
            // MODE 2: SINGLE CATEGORY DEEP DIVE
            // ==========================================
            val catName = selectedCategories.first()
            val catEntity = categories.find { it.name.equals(catName, ignoreCase = true) }
            val comp = categoryComparisons.find { it.categoryName.equals(catName, ignoreCase = true) }
            val spend = categorySpendings.find { it.categoryName.equals(catName, ignoreCase = true) }

            val thisMonthAmt = comp?.currentMonthAmount ?: spend?.totalAmount ?: 0.0
            val lastMonthAmt = comp?.previousMonthAmount ?: 0.0
            val diffAmt = thisMonthAmt - lastMonthAmt
            val diffPercent = if (lastMonthAmt > 0) (diffAmt / lastMonthAmt) * 100.0 else if (thisMonthAmt > 0) 100.0 else 0.0

            val shareOfTotal = if (totalThisMonthAll > 0) (thisMonthAmt / totalThisMonthAll) * 100.0 else 0.0

            val catColorHex = catEntity?.colorHex ?: comp?.colorHex ?: "#6366F1"
            val catColor = parseHexColor(catColorHex, Color(0xFF6366F1))

            val txnCount = catEntriesThisMonth.size
            val avgPerTxn = if (txnCount > 0) thisMonthAmt / txnCount else 0.0
            val largestTxn = catEntriesThisMonth.maxOfOrNull { it.netAmount } ?: 0.0

            item {
                // Single Category Spotlight Card
                SingleCategorySpotlightCard(
                    categoryName = catName,
                    categoryColor = catColor,
                    thisMonthAmount = thisMonthAmt,
                    lastMonthAmount = lastMonthAmt,
                    diffAmount = diffAmt,
                    diffPercent = diffPercent,
                    shareOfTotal = shareOfTotal,
                    txnCount = txnCount,
                    avgPerTxn = avgPerTxn,
                    largestTxn = largestTxn
                )
            }

            item {
                // Share of Total Monthly Spending Gauge
                SingleCategoryShareGaugeCard(
                    categoryName = catName,
                    categoryColor = catColor,
                    categoryAmount = thisMonthAmt,
                    totalMonthlyAmount = totalThisMonthAll,
                    sharePercent = shareOfTotal
                )
            }

            item {
                // Comparison Bar for this single category
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Historical Performance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$catName spending compared to previous month",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        val maxVal = maxOf(thisMonthAmt, lastMonthAmt, 1.0)
                        CategoryComparisonBarItem(
                            comparison = CategoryComparison(
                                categoryName = catName,
                                currentMonthAmount = thisMonthAmt,
                                previousMonthAmount = lastMonthAmt,
                                differencePercent = diffPercent,
                                colorHex = catColorHex
                            ),
                            maxScale = maxVal
                        )
                    }
                }
            }

            if (catEntriesThisMonth.isNotEmpty()) {
                item {
                    // Itemized Transactions in this single category
                    ItemizedCategoryTransactionsCard(
                        categoryName = catName,
                        categoryColor = catColor,
                        entries = catEntriesThisMonth
                    )
                }
            }
        } else {
            // ==========================================
            // MODE 3: SUBSET / "SOME CATEGORIES" ANALYSIS
            // ==========================================
            val subsetComparisons = categoryComparisons.filter { selectedCategories.contains(it.categoryName) }
            val subsetSpendings = categorySpendings.filter { selectedCategories.contains(it.categoryName) }

            val subsetThisMonth = subsetComparisons.sumOf { it.currentMonthAmount }
            val subsetLastMonth = subsetComparisons.sumOf { it.previousMonthAmount }
            val subsetDiff = subsetThisMonth - subsetLastMonth
            val subsetDiffPercent = if (subsetLastMonth > 0) (subsetDiff / subsetLastMonth) * 100.0 else if (subsetThisMonth > 0) 100.0 else 0.0
            val subsetShareOfTotal = if (totalThisMonthAll > 0) (subsetThisMonth / totalThisMonthAll) * 100.0 else 0.0

            item {
                // Subset Combined Overview Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "COMBINED SUBSET ANALYSIS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFEDE9FE)
                            ) {
                                Text(
                                    text = "${selectedCategories.size} Categories",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6D28D9),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF0FDF4),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Subset This Month",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF166534)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "₹${String.format(Locale.US, "%,.2f", subsetThisMonth)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF14532D)
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", subsetShareOfTotal)}% of total spend",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = Color(0xFF166534)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF1F5F9),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Subset Last Month",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF475569)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "₹${String.format(Locale.US, "%,.2f", subsetLastMonth)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF334155)
                                    )
                                    val isDown = subsetDiff <= 0
                                    Text(
                                        text = if (isDown) "-${String.format(Locale.US, "%.1f", abs(subsetDiffPercent))}%"
                                        else "+${String.format(Locale.US, "%.1f", subsetDiffPercent)}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDown) Color(0xFF047857) else Color(0xFFBE123C)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                // Subset Proportions Donut Chart
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PieChart,
                                contentDescription = null,
                                tint = Color(0xFF6366F1),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Proportions in Selected Categories",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (subsetSpendings.isEmpty() || subsetThisMonth <= 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No expenses recorded in selected categories this month.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            // Re-normalize percentages within the subset
                            val normalizedSubsetSpendings = subsetSpendings.map { s ->
                                val pct = if (subsetThisMonth > 0) (s.totalAmount / subsetThisMonth) * 100.0 else 0.0
                                s.copy(percentage = pct.toFloat())
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PieChartCanvas(
                                    categorySpendings = normalizedSubsetSpendings,
                                    modifier = Modifier.size(200.dp)
                                )

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Subset Total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "₹${String.format(Locale.US, "%,.0f", subsetThisMonth)}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                normalizedSubsetSpendings.forEach { item ->
                                    val color = parseHexColor(item.colorHex, Color(0xFFA7F3D0))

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
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(color)
                                            )
                                            Text(
                                                text = item.categoryName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "₹${String.format(Locale.US, "%,.2f", item.totalAmount)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = color.copy(alpha = 0.25f)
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

            item {
                // Subset Comparison Bars
                MonthOverMonthBarsCard(
                    comparisons = subsetComparisons,
                    title = "Selected Categories: This vs Last Month"
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}

// -------------------------------------------------------------
// COMPONENT: MONTH-OVER-MONTH OVERVIEW CARD
// -------------------------------------------------------------

@Composable
private fun MonthComparisonOverviewCard(
    totalThisMonth: Double,
    totalLastMonth: Double,
    diffPercent: Double
) {
    val isLowerSpending = diffPercent <= 0

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CremeSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CremeBorder.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wallTexturedCreme()
                .padding(18.dp)
        ) {
            Text(
                text = "MONTHLY COMPARISON",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // This Month Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF0FDF4),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "This Month",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF166534)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "₹${String.format(Locale.US, "%,.2f", totalThisMonth)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF14532D)
                        )
                    }
                }

                // Last Month Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Last Month",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "₹${String.format(Locale.US, "%,.2f", totalLastMonth)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF334155)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Comparison Trend Badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isLowerSpending) Color(0xFFD1FAE5) else Color(0xFFFCE7F3),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isLowerSpending) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = if (isLowerSpending) Color(0xFF047857) else Color(0xFFBE123C),
                        modifier = Modifier.size(16.dp)
                    )
                    val diffAmount = abs(totalThisMonth - totalLastMonth)
                    val statusText = if (totalLastMonth <= 0 && totalThisMonth <= 0) {
                        "No spending recorded in both months"
                    } else if (totalLastMonth <= 0) {
                        "First month of spending tracking"
                    } else if (isLowerSpending) {
                        "₹${String.format(Locale.US, "%,.2f", diffAmount)} less than last month (-${String.format(Locale.US, "%.1f", abs(diffPercent))}%)"
                    } else {
                        "₹${String.format(Locale.US, "%,.2f", diffAmount)} more than last month (+${String.format(Locale.US, "%.1f", diffPercent)}%)"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isLowerSpending) Color(0xFF047857) else Color(0xFFBE123C)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// COMPONENT: CATEGORY BREAKDOWN PIE CARD
// -------------------------------------------------------------

@Composable
private fun CategoryBreakdownPieCard(
    categorySpendings: List<CategorySpending>,
    totalThisMonth: Double
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CremeSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CremeBorder.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .testTag("pie_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wallTexturedCreme()
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PieChart,
                    contentDescription = null,
                    tint = Color(0xFF6366F1),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Category Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (categorySpendings.isEmpty() || totalThisMonth <= 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No expenses recorded this month yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PieChartCanvas(
                        categorySpendings = categorySpendings,
                        modifier = Modifier.size(200.dp)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Total Spent",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "₹${String.format(Locale.US, "%,.0f", totalThisMonth)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categorySpendings.forEach { item ->
                        val color = parseHexColor(item.colorHex, Color(0xFFA7F3D0))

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
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Text(
                                    text = item.categoryName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "₹${String.format(Locale.US, "%,.2f", item.totalAmount)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = color.copy(alpha = 0.25f)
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

// -------------------------------------------------------------
// COMPONENT: MONTH OVER MONTH BARS CARD
// -------------------------------------------------------------

@Composable
private fun MonthOverMonthBarsCard(
    comparisons: List<CategoryComparison>,
    title: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("comparison_graphs_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Comparing current month vs previous month",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (comparisons.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No category data available to compare yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val maxVal = comparisons.maxOfOrNull {
                    maxOf(it.currentMonthAmount, it.previousMonthAmount)
                } ?: 1.0
                val safeMax = if (maxVal <= 0.0) 1.0 else maxVal

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    comparisons.forEach { comp ->
                        CategoryComparisonBarItem(
                            comparison = comp,
                            maxScale = safeMax
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// COMPONENT: SINGLE CATEGORY SPOTLIGHT CARD
// -------------------------------------------------------------

@Composable
private fun SingleCategorySpotlightCard(
    categoryName: String,
    categoryColor: Color,
    thisMonthAmount: Double,
    lastMonthAmount: Double,
    diffAmount: Double,
    diffPercent: Double,
    shareOfTotal: Double,
    txnCount: Int,
    avgPerTxn: Double,
    largestTxn: Double
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(categoryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                    Column {
                        Text(
                            text = categoryName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Single Category Analysis",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = categoryColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", shareOfTotal)}% of spend",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main numbers: This Month vs Last Month
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF0FDF4),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "This Month",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF166534)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "₹${String.format(Locale.US, "%,.2f", thisMonthAmount)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF14532D)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Last Month",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "₹${String.format(Locale.US, "%,.2f", lastMonthAmount)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF334155)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Trend badge
            val isDecrease = diffAmount <= 0
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isDecrease) Color(0xFFD1FAE5) else Color(0xFFFCE7F3),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isDecrease) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = if (isDecrease) Color(0xFF047857) else Color(0xFFBE123C),
                        modifier = Modifier.size(14.dp)
                    )
                    val statusStr = if (lastMonthAmount <= 0) {
                        "First time logging expenses in $categoryName"
                    } else if (isDecrease) {
                        "₹${String.format(Locale.US, "%,.2f", abs(diffAmount))} lower than last month (-${String.format(Locale.US, "%.1f", abs(diffPercent))}%)"
                    } else {
                        "₹${String.format(Locale.US, "%,.2f", diffAmount)} higher than last month (+${String.format(Locale.US, "%.1f", diffPercent)}%)"
                    }
                    Text(
                        text = statusStr,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDecrease) Color(0xFF047857) else Color(0xFFBE123C)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Key Stats
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text("Transactions", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = Color(0xFF64748B))
                    Text("$txnCount entries", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Average / Txn", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = Color(0xFF64748B))
                    Text("₹${String.format(Locale.US, "%,.0f", avgPerTxn)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Largest Bill", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = Color(0xFF64748B))
                    Text("₹${String.format(Locale.US, "%,.0f", largestTxn)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                }
            }
        }
    }
}

// -------------------------------------------------------------
// COMPONENT: SINGLE CATEGORY SHARE GAUGE CARD
// -------------------------------------------------------------

@Composable
private fun SingleCategoryShareGaugeCard(
    categoryName: String,
    categoryColor: Color,
    categoryAmount: Double,
    totalMonthlyAmount: Double,
    sharePercent: Double
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Budget Impact Gauge",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Portion of total monthly spending consumed by $categoryName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            val otherAmount = maxOf(0.0, totalMonthlyAmount - categoryAmount)
            val donutItems = listOf(
                CategorySpending(
                    categoryName = categoryName,
                    totalAmount = categoryAmount,
                    percentage = sharePercent.toFloat(),
                    colorHex = String.format("#%06X", 0xFFFFFF and categoryColor.toArgb())
                ),
                CategorySpending(
                    categoryName = "Other Categories",
                    totalAmount = otherAmount,
                    percentage = maxOf(0.0, 100.0 - sharePercent).toFloat(),
                    colorHex = "#E2E8F0"
                )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                PieChartCanvas(
                    categorySpendings = donutItems,
                    modifier = Modifier.size(180.dp)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", sharePercent)}%",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "of total spend",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(categoryColor))
                    Text(
                        text = "$categoryName: ₹${String.format(Locale.US, "%,.2f", categoryAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFCBD5E1)))
                    Text(
                        text = "All Others: ₹${String.format(Locale.US, "%,.2f", otherAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// COMPONENT: ITEMIZED CATEGORY TRANSACTIONS CARD
// -------------------------------------------------------------

@Composable
private fun ItemizedCategoryTransactionsCard(
    categoryName: String,
    categoryColor: Color,
    entries: List<CategoryEntryItem>
) {
    val dFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = categoryColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "$categoryName Transactions This Month",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF8FAFC))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = dFormat.format(Date(entry.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }

                        Text(
                            text = "₹${String.format(Locale.US, "%,.2f", entry.netAmount)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// COMPONENT: PIE CHART CANVAS
// -------------------------------------------------------------

private data class PreparedSlice(
    val color: Color,
    val baseSweep: Float
)

@Composable
fun PieChartCanvas(
    categorySpendings: List<CategorySpending>,
    modifier: Modifier = Modifier
) {
    val preparedSlices = remember(categorySpendings) {
        val total = categorySpendings.sumOf { it.totalAmount }
        if (total <= 0.0) {
            emptyList()
        } else {
            categorySpendings.map { item ->
                PreparedSlice(
                    color = parseHexColor(item.colorHex, Color(0xFFA7F3D0)),
                    baseSweep = 360f * (item.totalAmount / total).toFloat()
                )
            }
        }
    }
    val animationSignature = remember(categorySpendings) {
        categorySpendings.map { "${it.categoryName}:${it.totalAmount}" }
    }
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(animationSignature) {
        animatedProgress.snapTo(0f)
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480)
        )
    }

    Canvas(modifier = modifier) {
        if (preparedSlices.isEmpty()) return@Canvas

        val strokeWidth = 36.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val chartSize = Size(diameter, diameter)
        val strokeStyle = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        val progress = animatedProgress.value

        var startAngle = -90f

        preparedSlices.forEach { slice ->
            val sweep = slice.baseSweep * progress
            drawArc(
                color = slice.color,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = chartSize,
                style = strokeStyle
            )
            startAngle += sweep
        }
    }
}

// -------------------------------------------------------------
// COMPONENT: CATEGORY COMPARISON BAR ITEM
// -------------------------------------------------------------

@Composable
fun CategoryComparisonBarItem(
    comparison: CategoryComparison,
    maxScale: Double
) {
    val color = parseHexColor(comparison.colorHex, Color(0xFF6366F1))

    val thisMonthRatio = (comparison.currentMonthAmount / maxScale).toFloat().coerceIn(0.02f, 1f)
    val lastMonthRatio = (comparison.previousMonthAmount / maxScale).toFloat().coerceIn(0.02f, 1f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = comparison.categoryName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            val diffText = when {
                comparison.previousMonthAmount <= 0 -> "New"
                comparison.currentMonthAmount > comparison.previousMonthAmount -> {
                    "+₹${String.format(Locale.US, "%,.0f", comparison.currentMonthAmount - comparison.previousMonthAmount)}"
                }
                comparison.currentMonthAmount < comparison.previousMonthAmount -> {
                    "-₹${String.format(Locale.US, "%,.0f", comparison.previousMonthAmount - comparison.currentMonthAmount)}"
                }
                else -> "Equal"
            }

            val isIncrease = comparison.currentMonthAmount > comparison.previousMonthAmount
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = when {
                    comparison.previousMonthAmount <= 0 -> Color(0xFFEDE9FE)
                    isIncrease -> Color(0xFFFCE7F3)
                    else -> Color(0xFFD1FAE5)
                }
            ) {
                Text(
                    text = diffText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        comparison.previousMonthAmount <= 0 -> Color(0xFF6D28D9)
                        isIncrease -> Color(0xFF991B1B)
                        else -> Color(0xFF047857)
                    },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Bar 1: This Month
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "This",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(28.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(thisMonthRatio)
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(color)
                )
            }

            Text(
                text = "₹${String.format(Locale.US, "%,.0f", comparison.currentMonthAmount)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B),
                modifier = Modifier.width(60.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Bar 2: Last Month
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Last",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.width(28.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(lastMonthRatio)
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF94A3B8))
                )
            }

            Text(
                text = "₹${String.format(Locale.US, "%,.0f", comparison.previousMonthAmount)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF64748B),
                modifier = Modifier.width(60.dp)
            )
        }
    }
}
