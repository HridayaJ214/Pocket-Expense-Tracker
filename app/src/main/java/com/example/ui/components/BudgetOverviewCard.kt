package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CremeBorder
import com.example.ui.theme.CremeSurface
import com.example.ui.theme.brushTextured
import com.example.ui.theme.wallTexturedCreme
import java.util.Locale

@Composable
fun BudgetOverviewCard(
    budget: Double,
    netSpent: Double,
    grossSpent: Double = netSpent,
    lentToFriends: Double = 0.0,
    coveredByFriends: Double = 0.0,
    onEditBudgetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isSplitBreakdownExpanded by remember { mutableStateOf(false) }

    val ratio = if (budget > 0) (netSpent / budget).toFloat() else 0f
    val progressClamped = ratio.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressClamped,
        animationSpec = tween(durationMillis = 500),
        label = "progress_anim"
    )

    val progressColor = when {
        ratio >= 1.0f -> Color(0xFFEF4444) // Rose / Red
        ratio >= 0.75f -> Color(0xFFF59E0B) // Amber / Yellow
        else -> Color(0xFF10B981) // Mint / Emerald Green
    }

    val animatedColor by animateColorAsState(
        targetValue = progressColor,
        animationSpec = tween(durationMillis = 400),
        label = "color_anim"
    )

    val remaining = (budget - netSpent).coerceAtLeast(0.0)
    val percentInt = if (budget > 0) ((netSpent / budget) * 100).toInt() else 0
    val hasSplits = lentToFriends > 0.01 || coveredByFriends > 0.01 || Math.abs(grossSpent - netSpent) > 0.01

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, CremeBorder.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .testTag("budget_overview_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = CremeSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wallTexturedCreme()
                .brushTextured()
                .padding(20.dp)
        ) {
            // Top Row: Header & Edit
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
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(animatedColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = "Wallet",
                            tint = animatedColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "MONTHLY BUDGET",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "₹" + String.format(Locale.US, "%,.0f", budget),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onEditBudgetClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("edit_budget_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Budget",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Metrics: Net Personal Spending (adjusted for splits)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Net Personal Spending",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (hasSplits) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFEDE9FE)
                            ) {
                                Text(
                                    text = "Splits Adjusted",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF6D28D9),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "₹" + String.format(Locale.US, "%,.2f", netSpent),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Status Pill Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = animatedColor.copy(alpha = 0.12f),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (ratio > 0.85f) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = animatedColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$percentInt% used",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = animatedColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Progress Bar (green -> yellow -> red)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    animatedColor.copy(alpha = 0.85f),
                                    animatedColor
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Remaining info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (netSpent > budget) "Over budget by ₹${String.format(Locale.US, "%,.2f", netSpent - budget)}"
                    else "₹${String.format(Locale.US, "%,.2f", remaining)} left to spend",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (netSpent > budget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = when {
                        percentInt >= 100 -> "Over Budget"
                        percentInt >= 80 -> "Almost there"
                        percentInt >= 50 -> "On Track"
                        else -> "Healthy"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = animatedColor
                )
            }

            // DETAILED SPLIT MECHANISM CARD & NOMENCLATURE
            if (hasSplits) {
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        // Header row with clickable toggle for explanation
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isSplitBreakdownExpanded = !isSplitBreakdownExpanded }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEDE9FE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = null,
                                        tint = Color(0xFF6D28D9),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = "Split Accounting & Impact",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (lentToFriends > 0.01) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFD1FAE5)
                                    ) {
                                        Text(
                                            text = "₹${String.format(Locale.US, "%,.0f", lentToFriends)} Receivable",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF047857),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (coveredByFriends > 0.01) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFFCE7F3)
                                    ) {
                                        Text(
                                            text = "₹${String.format(Locale.US, "%,.0f", coveredByFriends)} Payable",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFBE123C),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = if (isSplitBreakdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Toggle split details",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 3-Column Visual Flow Equation
                        val hasBothSplits = lentToFriends > 0.01 && coveredByFriends > 0.01
                        val netAdjustment = coveredByFriends - lentToFriends
                        val isSubtraction = if (hasBothSplits) netAdjustment < 0.0 else lentToFriends > 0.01
                        val adjAmount = when {
                            hasBothSplits -> kotlin.math.abs(netAdjustment)
                            lentToFriends > 0.01 -> lentToFriends
                            else -> coveredByFriends
                        }
                        val adjTitle = when {
                            hasBothSplits -> "Net Split Adj."
                            lentToFriends > 0.01 -> "Friends Owe You"
                            else -> "You Owe Friends"
                        }
                        val adjSub = when {
                            hasBothSplits && netAdjustment < 0 -> "Lent − Payable"
                            hasBothSplits -> "Payable − Lent"
                            lentToFriends > 0.01 -> "Reimbursements"
                            else -> "Covered for you"
                        }
                        val adjColor = if (isSubtraction) Color(0xFFB45309) else Color(0xFFBE123C)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White, RoundedCornerShape(10.dp))
                                .border(0.5.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Column 1: Gross Billed
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = "Gross Outflow",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = Color(0xFF64748B)
                                )
                                Text(
                                    text = "₹${String.format(Locale.US, "%,.2f", grossSpent)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "Paid by you",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }

                            // Math Operator
                            Text(
                                text = if (isSubtraction) "−" else "+",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = adjColor
                            )

                            // Column 2: Split Adjustment
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = adjTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = adjColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "₹${String.format(Locale.US, "%,.2f", adjAmount)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = adjColor
                                )
                                Text(
                                    text = adjSub,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }

                            // Math Operator
                            Text(
                                text = "=",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF047857)
                            )

                            // Column 3: True Net Spending
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "True Net Cost",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF047857)
                                )
                                Text(
                                    text = "₹${String.format(Locale.US, "%,.2f", netSpent)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF047857)
                                )
                                Text(
                                    text = "Budget deduction",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = Color(0xFF059669)
                                )
                            }
                        }

                        // Collapsible detailed explanation
                        AnimatedVisibility(
                            visible = isSplitBreakdownExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                            ) {
                                HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.5.dp)
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = Color(0xFF6366F1),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .padding(top = 1.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "How your split mechanism works:",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1E293B)
                                        )
                                        Text(
                                            text = buildString {
                                                if (lentToFriends > 0.01) {
                                                    append("• You paid ₹${String.format(Locale.US, "%,.2f", grossSpent)} in upfront bills. ")
                                                    append("Because friends owe ₹${String.format(Locale.US, "%,.2f", lentToFriends)} back to you, only your personal share of ₹${String.format(Locale.US, "%,.2f", netSpent)} counts against your monthly budget.\n")
                                                }
                                                if (coveredByFriends > 0.01) {
                                                    append("• Friends paid ₹${String.format(Locale.US, "%,.2f", coveredByFriends)} on your behalf. ")
                                                    append("This is added to your net spending to ensure your budget reflects your actual standard of living.\n")
                                                }
                                                append("• Personal consumption is kept strictly distinct from temporary group split loans.")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp,
                                            color = Color(0xFF475569)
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
}
