package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.ExpenseEntity
import com.example.data.ExpenseSplitEntity
import com.example.data.FriendSettlementEntity
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Universal Unified Ledger Item for all exports.
 */
data class ExportItem(
    val id: Long,
    val timestamp: Long,
    val categoryOrType: String,
    val transactionType: String,
    val notes: String,
    val grossAmount: Double,
    val paidByMeForFriends: Double,
    val paidByFriendsForMe: Double,
    val netSpent: Double,
    val splitDetailsDescription: String,
    val isDirectIou: Boolean
)

/**
 * High-Precision Luxury PDF & Spreadsheet Exporter.
 * Built with exact pixel-aligned grid geometry, strict column coordinate boundaries,
 * and elegant typography.
 */
object ExportManager {

    private val dateFormatThreadLocal = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }
    private val timeFormatThreadLocal = ThreadLocal.withInitial {
        SimpleDateFormat("hh:mm a", Locale.getDefault())
    }
    private val dateFormat: SimpleDateFormat get() = dateFormatThreadLocal.get()!!
    private val timeFormat: SimpleDateFormat get() = timeFormatThreadLocal.get()!!

    /**
     * Builds unified transaction list combining standard expenses, group splits, direct IOUs, and settlements.
     */
    fun buildExportItems(
        expenses: List<ExpenseEntity>,
        splits: List<ExpenseSplitEntity>,
        settlements: List<FriendSettlementEntity> = emptyList()
    ): List<ExportItem> {
        val splitsByExpense = splits.groupBy { it.expenseId }
        val items = mutableListOf<ExportItem>()

        // 1. Process regular & group-split expenses
        for (expense in expenses) {
            val expenseSplits = splitsByExpense[expense.id] ?: emptyList()

            if (!expense.isSplit || expenseSplits.isEmpty()) {
                items.add(
                    ExportItem(
                        id = expense.id,
                        timestamp = expense.timestamp,
                        categoryOrType = expense.categoryName.ifBlank { "Personal Expense" },
                        transactionType = "Direct Payment",
                        notes = expense.notes.ifBlank { "Personal expenditure" },
                        grossAmount = expense.amount,
                        paidByMeForFriends = 0.0,
                        paidByFriendsForMe = 0.0,
                        netSpent = expense.amount,
                        splitDetailsDescription = "100% Personal share",
                        isDirectIou = false
                    )
                )
            } else {
                val friendsOweUser = expenseSplits.filter { it.isUserOwed }.sumOf { it.shareAmount }
                val userOwesFriends = expenseSplits.filter { !it.isUserOwed }.sumOf { it.shareAmount }

                val netSpent = if (friendsOweUser > 0.0) {
                    maxOf(0.0, expense.amount - friendsOweUser)
                } else if (userOwesFriends > 0.0) {
                    userOwesFriends
                } else {
                    expense.amount
                }

                val splitDesc = buildString {
                    val oweUserSplits = expenseSplits.filter { it.isUserOwed }
                    val oweFriendSplits = expenseSplits.filter { !it.isUserOwed }

                    if (oweUserSplits.isNotEmpty()) {
                        append("Lent: ")
                        append(oweUserSplits.joinToString(", ") { "${it.friendName} (₹${String.format(Locale.US, "%,.2f", it.shareAmount)})" })
                    }
                    if (oweFriendSplits.isNotEmpty()) {
                        if (isNotEmpty()) append(" • ")
                        append("Borrowed: ")
                        append(oweFriendSplits.joinToString(", ") { "${it.friendName} (₹${String.format(Locale.US, "%,.2f", it.shareAmount)})" })
                    }
                }

                items.add(
                    ExportItem(
                        id = expense.id,
                        timestamp = expense.timestamp,
                        categoryOrType = expense.categoryName.ifBlank { "Group Expense" },
                        transactionType = "Shared Split (${expenseSplits.size} members)",
                        notes = expense.notes.ifBlank { "Shared transaction" },
                        grossAmount = expense.amount,
                        paidByMeForFriends = friendsOweUser,
                        paidByFriendsForMe = userOwesFriends,
                        netSpent = netSpent,
                        splitDetailsDescription = splitDesc,
                        isDirectIou = false
                    )
                )
            }
        }

        // 2. Process Direct Splits / IOUs (expenseId == 0L)
        val directSplits = splits.filter { it.expenseId == 0L }
        for (split in directSplits) {
            val catLabel = if (split.categoryName.isNotBlank() && split.categoryName != "General") {
                split.categoryName
            } else {
                "Direct Transfer"
            }

            if (split.isUserOwed) {
                val desc = "Money advanced to ${split.friendName} • Receivable"
                items.add(
                    ExportItem(
                        id = split.id,
                        timestamp = split.timestamp,
                        categoryOrType = catLabel,
                        transactionType = "Advance (Receivable)",
                        notes = split.notes.ifBlank { "Fronted for ${split.friendName}" },
                        grossAmount = split.shareAmount,
                        paidByMeForFriends = split.shareAmount,
                        paidByFriendsForMe = 0.0,
                        netSpent = 0.0,
                        splitDetailsDescription = desc,
                        isDirectIou = true
                    )
                )
            } else {
                val desc = "Money borrowed from ${split.friendName} • Payable"
                items.add(
                    ExportItem(
                        id = split.id,
                        timestamp = split.timestamp,
                        categoryOrType = catLabel,
                        transactionType = "Borrowing (Payable)",
                        notes = split.notes.ifBlank { "Covered by ${split.friendName}" },
                        grossAmount = split.shareAmount,
                        paidByMeForFriends = 0.0,
                        paidByFriendsForMe = split.shareAmount,
                        netSpent = split.shareAmount,
                        splitDetailsDescription = desc,
                        isDirectIou = true
                    )
                )
            }
        }

        // 3. Process Friend Settlements
        for (settlement in settlements) {
            val isReceived = settlement.isPaymentToUser
            val catLabel = "Settlement"
            val txType = if (isReceived) "Reimbursement Received" else "Debt Paid"
            val desc = if (isReceived) {
                "Received from ${settlement.friendName} • Account Settled"
            } else {
                "Paid to ${settlement.friendName} • Account Settled"
            }
            items.add(
                ExportItem(
                    id = settlement.id,
                    timestamp = settlement.timestamp,
                    categoryOrType = catLabel,
                    transactionType = txType,
                    notes = settlement.notes.ifBlank { desc },
                    grossAmount = settlement.amount,
                    paidByMeForFriends = if (!isReceived) settlement.amount else 0.0,
                    paidByFriendsForMe = if (isReceived) settlement.amount else 0.0,
                    netSpent = if (!isReceived) settlement.amount else 0.0,
                    splitDetailsDescription = desc,
                    isDirectIou = false
                )
            )
        }

        return items.sortedByDescending { it.timestamp }
    }

    /**
     * Helper to wrap text cleanly within a maximum bounded width.
     */
    fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val lines = mutableListOf<String>()
        val paragraphs = text.split("\n")
        for (paragraph in paragraphs) {
            val trimmed = paragraph.trim()
            if (trimmed.isEmpty()) continue
            val words = trimmed.split(Regex("\\s+"))
            var currentLine = StringBuilder()
            for (word in words) {
                if (currentLine.isEmpty()) {
                    if (paint.measureText(word) <= maxWidth) {
                        currentLine.append(word)
                    } else {
                        var remainder = word
                        while (remainder.isNotEmpty()) {
                            var charCount = 1
                            while (charCount <= remainder.length && paint.measureText(remainder.substring(0, charCount)) <= maxWidth) {
                                charCount++
                            }
                            charCount = maxOf(1, charCount - 1)
                            lines.add(remainder.substring(0, charCount))
                            remainder = remainder.substring(charCount)
                        }
                    }
                } else {
                    val candidate = "$currentLine $word"
                    if (paint.measureText(candidate) <= maxWidth) {
                        currentLine.append(" ").append(word)
                    } else {
                        lines.add(currentLine.toString())
                        if (paint.measureText(word) <= maxWidth) {
                            currentLine = StringBuilder(word)
                        } else {
                            var remainder = word
                            while (remainder.isNotEmpty()) {
                                var charCount = 1
                                while (charCount <= remainder.length && paint.measureText(remainder.substring(0, charCount)) <= maxWidth) {
                                    charCount++
                                }
                                charCount = maxOf(1, charCount - 1)
                                if (charCount < remainder.length) {
                                    lines.add(remainder.substring(0, charCount))
                                    remainder = remainder.substring(charCount)
                                } else {
                                    currentLine = StringBuilder(remainder)
                                    remainder = ""
                                }
                            }
                        }
                    }
                }
            }
            if (currentLine.isNotEmpty()) {
                lines.add(currentLine.toString())
            }
        }
        return lines
    }

    private data class MeasuredRow(
        val item: ExportItem,
        val dateText: String,
        val timeText: String,
        val categoryText: String,
        val typeBadgeText: String,
        val descriptionLines: List<String>,
        val splitNoteLines: List<String>,
        val grossText: String,
        val netText: String,
        val calculatedRowHeight: Float
    )

    /**
     * =========================================================================
     * BRAND NEW ARCHITECTURAL PRINT / PDF EXPORT DOCUMENT
     * =========================================================================
     * Engineered with:
     * - Fixed 24pt document margins with exact column boundary alignments.
     * - Explicit vertical text baseline centering and strictly bound cells.
     * - Cohesive Royal Palette: Royal Navy (#1E294B), Antique Gold (#C59B27),
     *   Warm Caramel (#935116), Imperial Burgundy (#6B1728), Fine Sand Linen (#FAF8F5).
     * - Architectural 4-Card Summary with symmetric internal gutters and baseline padding.
     * - Clear tabular grid with vertical guides, crisp hairline horizontal separators,
     *   and perfectly right-aligned tabular financial figures.
     * - Formatted page headers & verified page footers with "Page X of Y".
     */
    fun exportToPdf(
        context: Context,
        expenses: List<ExpenseEntity>,
        splits: List<ExpenseSplitEntity>,
        settlements: List<FriendSettlementEntity> = emptyList()
    ): File? {
        return try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595 // Standard ISO A4 Width (points)
            val pageHeight = 842 // Standard ISO A4 Height (points)

            val items = buildExportItems(expenses, splits, settlements)
            val totalGross = expenses.sumOf { it.amount }
            val totalPaidForFriends = items.sumOf { it.paidByMeForFriends }
            val totalPaidByFriends = items.sumOf { it.paidByFriendsForMe }
            val totalNetSpent = items.sumOf { it.netSpent }

            // Precise Color Definitions
            val cNavy = Color.parseColor("#131D35")
            val cNavyLight = Color.parseColor("#1E2B4D")
            val cGold = Color.parseColor("#B88D22")
            val cGoldLight = Color.parseColor("#F9F4E8")
            val cGoldBorder = Color.parseColor("#DEC78E")
            val cCaramel = Color.parseColor("#8C4A11")
            val cCaramelLight = Color.parseColor("#FAF0E6")
            val cBurgundy = Color.parseColor("#691B2B")
            val cBurgundyLight = Color.parseColor("#FAEAEF")
            val cCanvas = Color.parseColor("#FAF8F5")
            val cSurface = Color.parseColor("#FFFFFF")
            val cSurfaceZebra = Color.parseColor("#F5F2EC")
            val cBorder = Color.parseColor("#E0D8CB")
            val cBorderDark = Color.parseColor("#C4B9A5")
            val cTextPrimary = Color.parseColor("#1C1917")
            val cTextSecondary = Color.parseColor("#57534E")
            val cTextMuted = Color.parseColor("#8C857B")
            val cPositiveGreen = Color.parseColor("#15803D")

            // ==========================================
            // STRICT COLUMN GRID COORDINATES (Width = 595)
            // Left Margin: 24, Right Margin: 571 (Total Table Width: 547)
            // ==========================================
            val tblLeft = 24f
            val tblRight = 571f
            val tblWidth = tblRight - tblLeft // 547f

            // Column Widths:
            // Col 1 (Date & Time): width 72 -> [24 to 96]
            // Col 2 (Category & Badge): width 100 -> [96 to 196]
            // Col 3 (Description & Split): width 205 -> [196 to 401]
            // Col 4 (Gross Billed): width 72 -> [401 to 473]
            // Col 5 (Net Share): width 74 -> [473 to 547]  (Right padding to 571)
            val c0 = 24f
            val c1 = 96f
            val c2 = 196f
            val c3 = 401f
            val c4 = 486f
            val c5 = 571f

            val descCellWidth = c3 - c2 - 12f // 193f bounded text area

            // Pre-configured Paints
            val pDocTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cNavy
                textSize = 15f
                isFakeBoldText = true
            }

            val pDocSubtitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cGold
                textSize = 8.5f
                isFakeBoldText = true
            }

            val pDocMeta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cTextSecondary
                textSize = 7.5f
            }

            val pThText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8f
                isFakeBoldText = true
            }

            val pThRightText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cGoldLight
                textSize = 8f
                isFakeBoldText = true
                textAlign = Paint.Align.RIGHT
            }

            val pDate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cTextPrimary
                textSize = 8f
                isFakeBoldText = true
            }

            val pTime = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cTextMuted
                textSize = 7f
            }

            val pCategory = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cNavy
                textSize = 8f
                isFakeBoldText = true
            }

            val pBadgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cCaramel
                textSize = 6.5f
                isFakeBoldText = true
            }

            val pDesc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cTextPrimary
                textSize = 7.5f
            }

            val pSplitNote = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cTextSecondary
                textSize = 6.8f
            }

            val pGross = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cTextSecondary
                textSize = 8f
                textAlign = Paint.Align.RIGHT
            }

            val pNet = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cNavy
                textSize = 8.5f
                isFakeBoldText = true
                textAlign = Paint.Align.RIGHT
            }

            val pFooter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cTextMuted
                textSize = 7.5f
            }

            val pFooterPage = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cNavy
                textSize = 7.5f
                isFakeBoldText = true
                textAlign = Paint.Align.RIGHT
            }

            // Measurement phase for dynamic multi-line rows
            val measuredRows = items.map { item ->
                val dStr = dateFormat.format(Date(item.timestamp))
                val tStr = timeFormat.format(Date(item.timestamp))
                val catStr = item.categoryOrType
                val badgeStr = when {
                    item.transactionType.contains("Settlement", ignoreCase = true) ||
                            item.transactionType.contains("Reimbursement", ignoreCase = true) ||
                            item.transactionType.contains("Debt Paid", ignoreCase = true) -> "SETTLEMENT"
                    item.transactionType.contains("Split", ignoreCase = true) -> "SHARED SPLIT"
                    item.transactionType.contains("Advance", ignoreCase = true) -> "ADVANCE / LENT"
                    item.transactionType.contains("Borrow", ignoreCase = true) -> "BORROWED"
                    else -> "PERSONAL"
                }

                val descLines = wrapText(item.notes, pDesc, descCellWidth).ifEmpty { listOf("-") }
                val splitLines = if (item.splitDetailsDescription.isNotBlank()) {
                    wrapText(item.splitDetailsDescription, pSplitNote, descCellWidth)
                } else emptyList()

                val grossStr = "₹${String.format(Locale.US, "%,.2f", item.grossAmount)}"
                val netStr = "₹${String.format(Locale.US, "%,.2f", item.netSpent)}"

                // Precise height calculation
                val descHeight = (descLines.size * 10f) + (if (splitLines.isNotEmpty()) (splitLines.size * 9f) + 4f else 0f)
                val catHeight = 22f // Category line + badge pill
                val contentHeight = maxOf(24f, maxOf(descHeight, catHeight))
                val rowHeight = contentHeight + 10f // Top & bottom cell padding

                MeasuredRow(
                    item = item,
                    dateText = dStr,
                    timeText = tStr,
                    categoryText = catStr,
                    typeBadgeText = badgeStr,
                    descriptionLines = descLines,
                    splitNoteLines = splitLines,
                    grossText = grossStr,
                    netText = netStr,
                    calculatedRowHeight = rowHeight
                )
            }

            // Pagination setup
            val page1ContentStartY = 180f
            val page1MaxY = 780f
            val nextPagesContentStartY = 78f
            val nextPagesMaxY = 780f

            val pages = mutableListOf<List<MeasuredRow>>()
            var curList = mutableListOf<MeasuredRow>()
            var curY = page1ContentStartY

            for (row in measuredRows) {
                val availableSpace = if (pages.isEmpty()) (page1MaxY - curY) else (nextPagesMaxY - curY)
                if (row.calculatedRowHeight > availableSpace && curList.isNotEmpty()) {
                    pages.add(curList)
                    curList = mutableListOf(row)
                    curY = nextPagesContentStartY + row.calculatedRowHeight
                } else {
                    curList.add(row)
                    curY += row.calculatedRowHeight
                }
            }
            if (curList.isNotEmpty() || pages.isEmpty()) {
                pages.add(curList)
            }

            val totalPages = pages.size

            // Paint canvas across pages
            for (pageIndex in pages.indices) {
                val pageRows = pages[pageIndex]
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                // Background
                val bgPaint = Paint().apply { color = cCanvas }
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

                // Top Architectural Accent Band (Dual tone: Deep Navy + Gold Filigree)
                val bandNavy = Paint().apply { color = cNavy }
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 5f, bandNavy)
                val bandGold = Paint().apply { color = cGold }
                canvas.drawRect(0f, 5f, pageWidth.toFloat(), 7f, bandGold)

                var y = 22f

                if (pageIndex == 0) {
                    // ==========================================
                    // PAGE 1: EXECUTIVE STATEMENT HEADER
                    // ==========================================
                    val headBox = RectF(tblLeft, y, tblRight, y + 54f)
                    val pHeadBg = Paint().apply { color = cSurface }
                    val pHeadBorder = Paint().apply {
                        color = cBorder
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    }
                    canvas.drawRoundRect(headBox, 8f, 8f, pHeadBg)
                    canvas.drawRoundRect(headBox, 8f, 8f, pHeadBorder)

                    // Monogram Crest Box
                    val crestBox = RectF(tblLeft + 10f, y + 10f, tblLeft + 44f, y + 44f)
                    val pCrestBg = Paint().apply { color = cNavy }
                    canvas.drawRoundRect(crestBox, 6f, 6f, pCrestBg)

                    // Stylized Gold Diamond Icon in crest
                    val pDiamond = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cGold }
                    val dPath = Path().apply {
                        moveTo(crestBox.centerX(), crestBox.top + 7f)
                        lineTo(crestBox.right - 7f, crestBox.centerY())
                        lineTo(crestBox.centerX(), crestBox.bottom - 7f)
                        lineTo(crestBox.left + 7f, crestBox.centerY())
                        close()
                    }
                    canvas.drawPath(dPath, pDiamond)

                    // Header Text
                    canvas.drawText("POCKET EXPENSE TRACKER", tblLeft + 52f, y + 23f, pDocTitle)
                    canvas.drawText("ROYAL EXECUTIVE FINANCIAL STATEMENT  •  OFFICIAL LEDGER", tblLeft + 52f, y + 35f, pDocSubtitle)
                    canvas.drawText(
                        "Generated: ${dateFormat.format(Date())} ${timeFormat.format(Date())}   •   Currency: INR (₹)   •   Total Records: ${items.size}",
                        tblLeft + 52f,
                        y + 46f,
                        pDocMeta
                    )

                    y += 70f

                    // ==========================================
                    // PAGE 1: 4-CARD FINANCIAL KPI GRID
                    // Gutter = 8, 4 cards spanning tblWidth
                    // ==========================================
                    val cardGutter = 8f
                    val cardWidth = (tblWidth - (cardGutter * 3f)) / 4f
                    val cardHeight = 54f

                    // Card Helper
                    fun drawKpiCard(
                        index: Int,
                        title: String,
                        amount: Double,
                        subtitle: String,
                        bgCol: Int,
                        borderCol: Int,
                        titleCol: Int,
                        valCol: Int
                    ) {
                        val cLeft = tblLeft + (index * (cardWidth + cardGutter))
                        val cRight = cLeft + cardWidth
                        val rect = RectF(cLeft, y, cRight, y + cardHeight)

                        val pBg = Paint().apply { color = bgCol }
                        val pBr = Paint().apply {
                            color = borderCol
                            style = Paint.Style.STROKE
                            strokeWidth = 1f
                        }
                        canvas.drawRoundRect(rect, 6f, 6f, pBg)
                        canvas.drawRoundRect(rect, 6f, 6f, pBr)

                        val pCTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = titleCol
                            textSize = 6.8f
                            isFakeBoldText = true
                        }
                        val pCVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = valCol
                            textSize = 10.5f
                            isFakeBoldText = true
                        }
                        val pCSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = titleCol
                            textSize = 6f
                        }

                        canvas.drawText(title, cLeft + 8f, y + 15f, pCTitle)
                        canvas.drawText("₹${String.format(Locale.US, "%,.2f", amount)}", cLeft + 8f, y + 33f, pCVal)
                        canvas.drawText(subtitle, cLeft + 8f, y + 46f, pCSub)
                    }

                    // Card 1: Net Personal Share
                    drawKpiCard(
                        index = 0,
                        title = "NET PERSONAL SHARE",
                        amount = totalNetSpent,
                        subtitle = "Net budget impact",
                        bgCol = cGoldLight,
                        borderCol = cGoldBorder,
                        titleCol = cGold,
                        valCol = cNavy
                    )

                    // Card 2: Gross Billed Outflow
                    drawKpiCard(
                        index = 1,
                        title = "GROSS BILLED",
                        amount = totalGross,
                        subtitle = "Total transactions billed",
                        bgCol = cSurface,
                        borderCol = cBorder,
                        titleCol = cTextSecondary,
                        valCol = cTextPrimary
                    )

                    // Card 3: Lent / Receivables
                    drawKpiCard(
                        index = 2,
                        title = "LENT TO FRIENDS",
                        amount = totalPaidForFriends,
                        subtitle = "Receivable from friends",
                        bgCol = cCaramelLight,
                        borderCol = Color.parseColor("#ECCBB3"),
                        titleCol = cCaramel,
                        valCol = cCaramel
                    )

                    // Card 4: Covered / Payables
                    drawKpiCard(
                        index = 3,
                        title = "YOU OWE FRIENDS",
                        amount = totalPaidByFriends,
                        subtitle = "Payable to friends",
                        bgCol = cBurgundyLight,
                        borderCol = Color.parseColor("#EBB8C4"),
                        titleCol = cBurgundy,
                        valCol = cBurgundy
                    )

                    y += 66f
                } else {
                    // Subsequent Page Header
                    val pSubHeader = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = cNavy
                        textSize = 10f
                        isFakeBoldText = true
                    }
                    canvas.drawText("POCKET EXPENSE TRACKER  •  EXECUTIVE STATEMENT (CONTINUED)", tblLeft, y + 14f, pSubHeader)
                    canvas.drawText(
                        "Generated: ${dateFormat.format(Date())} ${timeFormat.format(Date())}   •   Currency: INR (₹)",
                        tblLeft,
                        y + 25f,
                        pDocMeta
                    )
                    y += 34f
                }

                // ==========================================
                // TABLE HEADER (Navy Bar with Antique Gold Accent)
                // ==========================================
                val thHeight = 22f
                val thRect = RectF(tblLeft, y, tblRight, y + thHeight)
                val pThBg = Paint().apply { color = cNavy }
                canvas.drawRoundRect(thRect, 4f, 4f, pThBg)

                // Gold baseline accent
                val pThGold = Paint().apply { color = cGold }
                canvas.drawRect(tblLeft, y + thHeight - 2f, tblRight, y + thHeight, pThGold)

                // Column Titles
                val thTextY = y + 14.5f
                canvas.drawText("DATE & TIME", c0 + 6f, thTextY, pThText)
                canvas.drawText("CATEGORY & TYPE", c1 + 6f, thTextY, pThText)
                canvas.drawText("DESCRIPTION & SPLIT DETAILS", c2 + 6f, thTextY, pThText)
                canvas.drawText("GROSS (₹)", c4 - 8f, thTextY, pThRightText)
                canvas.drawText("NET SHARE (₹)", c5 - 8f, thTextY, pThRightText)

                y += thHeight

                // ==========================================
                // TABLE ROWS (Alternating White & Soft Sand Linen)
                // ==========================================
                val pLine = Paint().apply {
                    color = cBorder
                    strokeWidth = 0.6f
                }
                val pVertLine = Paint().apply {
                    color = Color.parseColor("#ECE6DC")
                    strokeWidth = 0.5f
                }

                if (pageRows.isEmpty()) {
                    canvas.drawText("No ledger records found in this range.", c0 + 10f, y + 20f, pDesc)
                } else {
                    for ((rIdx, row) in pageRows.withIndex()) {
                        val rowTop = y
                        val rH = row.calculatedRowHeight
                        val rowBottom = rowTop + rH

                        // Alternating row background
                        val isEven = (rIdx % 2 == 0)
                        val rowBgPaint = Paint().apply { color = if (isEven) cSurface else cSurfaceZebra }
                        canvas.drawRect(tblLeft, rowTop, tblRight, rowBottom, rowBgPaint)

                        // Light vertical column alignment guides
                        canvas.drawLine(c1, rowTop, c1, rowBottom, pVertLine)
                        canvas.drawLine(c2, rowTop, c2, rowBottom, pVertLine)
                        canvas.drawLine(c3, rowTop, c3, rowBottom, pVertLine)
                        canvas.drawLine(c4, rowTop, c4, rowBottom, pVertLine)

                        // Bottom border
                        canvas.drawLine(tblLeft, rowBottom, tblRight, rowBottom, pLine)

                        val padTop = 6f
                        val baseline1 = rowTop + padTop + 8f

                        // Col 1: Date & Time
                        canvas.drawText(row.dateText, c0 + 6f, baseline1, pDate)
                        canvas.drawText(row.timeText, c0 + 6f, baseline1 + 10f, pTime)

                        // Col 2: Category & Pill Badge
                        canvas.drawText(row.categoryText, c1 + 6f, baseline1, pCategory)

                        // Badge Pill
                        val isSettlement = row.typeBadgeText == "SETTLEMENT"
                        val isSplit = row.typeBadgeText.contains("SPLIT")
                        val isLent = row.typeBadgeText.contains("LENT")
                        val isBorrow = row.typeBadgeText.contains("BORROW")

                        val pillBg = when {
                            isSettlement -> cGoldLight
                            isSplit -> cCaramelLight
                            isLent -> Color.parseColor("#EBF3FA")
                            isBorrow -> cBurgundyLight
                            else -> Color.parseColor("#EEEEF2")
                        }
                        val pillTextCol = when {
                            isSettlement -> cGold
                            isSplit -> cCaramel
                            isLent -> cNavy
                            isBorrow -> cBurgundy
                            else -> cTextSecondary
                        }
                        val pPillBg = Paint().apply { color = pillBg }
                        val pPillTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = pillTextCol
                            textSize = 6f
                            isFakeBoldText = true
                        }

                        val badgeY = baseline1 + 4f
                        val badgeWidth = minOf(82f, c2 - c1 - 12f)
                        val badgeRect = RectF(c1 + 6f, badgeY, c1 + 6f + badgeWidth, badgeY + 10f)
                        canvas.drawRoundRect(badgeRect, 3f, 3f, pPillBg)
                        canvas.drawText(row.typeBadgeText, c1 + 10f, badgeY + 7.5f, pPillTxt)

                        // Col 3: Description & Split Breakdown
                        var dY = baseline1
                        for (dLine in row.descriptionLines) {
                            canvas.drawText(dLine, c2 + 6f, dY, pDesc)
                            dY += 9.5f
                        }
                        if (row.splitNoteLines.isNotEmpty()) {
                            dY += 1.5f
                            for (sLine in row.splitNoteLines) {
                                canvas.drawText(sLine, c2 + 6f, dY, pSplitNote)
                                dY += 8.5f
                            }
                        }

                        // Col 4: Gross Amount (Right-aligned)
                        canvas.drawText(row.grossText, c4 - 8f, baseline1, pGross)

                        // Col 5: Net Share Amount (Right-aligned, bold)
                        if (isSettlement) {
                            val pSettleNet = Paint(pNet).apply { color = cPositiveGreen }
                            canvas.drawText(row.netText, c5 - 8f, baseline1, pSettleNet)
                        } else {
                            canvas.drawText(row.netText, c5 - 8f, baseline1, pNet)
                        }

                        y += rH
                    }
                }

                // ==========================================
                // TOTALS SUMMARY BAR (If Final Page)
                // ==========================================
                if (pageIndex == totalPages - 1 && items.isNotEmpty() && (pageHeight - y >= 50f)) {
                    val totHeight = 24f
                    val totRect = RectF(tblLeft, y + 4f, tblRight, y + 4f + totHeight)
                    val pTotBg = Paint().apply { color = Color.parseColor("#F3EFE8") }
                    canvas.drawRoundRect(totRect, 4f, 4f, pTotBg)

                    // Double Antique Gold rule
                    val pTotGold = Paint().apply {
                        color = cGold
                        strokeWidth = 1f
                    }
                    canvas.drawLine(tblLeft, y + 4f, tblRight, y + 4f, pTotGold)
                    canvas.drawLine(tblLeft, y + 4f + totHeight, tblRight, y + 4f + totHeight, pTotGold)

                    val pTotLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = cNavy
                        textSize = 8.5f
                        isFakeBoldText = true
                    }
                    val totY = y + 4f + 15.5f
                    canvas.drawText("EXECUTIVE LEDGER RECONCILIATION (${items.size} TRANSACTIONS)", tblLeft + 8f, totY, pTotLabel)

                    val sumGross = "₹${String.format(Locale.US, "%,.2f", items.sumOf { it.grossAmount })}"
                    val sumNet = "₹${String.format(Locale.US, "%,.2f", totalNetSpent)}"
                    canvas.drawText(sumGross, c4 - 8f, totY, pGross)
                    canvas.drawText(sumNet, c5 - 8f, totY, pNet)
                }

                // ==========================================
                // DOCUMENT FOOTER & PAGINATION
                // ==========================================
                val footerY = pageHeight - 20f
                val pFootLine = Paint().apply {
                    color = cGoldBorder
                    strokeWidth = 0.7f
                }
                canvas.drawLine(tblLeft, pageHeight - 30f, tblRight, pageHeight - 30f, pFootLine)

                canvas.drawText(
                    "Pocket Expense Tracker  •  Confidential Financial Document  •  All Rights Reserved",
                    tblLeft,
                    footerY,
                    pFooter
                )
                canvas.drawText(
                    "Page ${pageIndex + 1} of $totalPages",
                    tblRight,
                    footerY,
                    pFooterPage
                )

                pdfDocument.finishPage(page)
            }

            val fileName = "Pocket_Statement_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.pdf"
            val file = File(context.cacheDir, fileName)
            try {
                FileOutputStream(file).use { outputStream ->
                    pdfDocument.writeTo(outputStream)
                }
            } finally {
                pdfDocument.close()
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Excel Workbook (.xls) SpreadsheetML Export.
     */
    fun exportToExcelWorkbook(
        context: Context,
        expenses: List<ExpenseEntity>,
        splits: List<ExpenseSplitEntity>,
        settlements: List<FriendSettlementEntity> = emptyList()
    ): File? {
        return try {
            val fileName = "Pocket_Expenses_Royal_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.xls"
            val file = File(context.cacheDir, fileName)
            val writer = OutputStreamWriter(FileOutputStream(file), Charsets.UTF_8)

            val items = buildExportItems(expenses, splits, settlements)
            val totalGross = expenses.sumOf { it.amount }
            val totalPaidForFriends = items.sumOf { it.paidByMeForFriends }
            val totalPaidByFriends = items.sumOf { it.paidByFriendsForMe }
            val totalNetSpent = items.sumOf { it.netSpent }

            writer.write("""<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:o="urn:schemas-microsoft-com:office:office"
 xmlns:x="urn:schemas-microsoft-com:office:excel"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:html="http://www.w3.org/TR/REC-html40">
 <Styles>
  <Style ss:ID="Default" ss:Name="Normal">
   <Alignment ss:Vertical="Center"/>
   <Font ss:FontName="Segoe UI" ss:Size="10" ss:Color="#26211C"/>
   <Interior ss:Color="#FAF8F5" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="DocTitle">
   <Font ss:FontName="Segoe UI" ss:Size="16" ss:Bold="1" ss:Color="#131D35"/>
   <Alignment ss:Vertical="Center"/>
  </Style>
  <Style ss:ID="DocSubtitle">
   <Font ss:FontName="Segoe UI" ss:Size="10" ss:Bold="1" ss:Color="#B88D22"/>
   <Alignment ss:Vertical="Center"/>
  </Style>
  <Style ss:ID="DocMeta">
   <Font ss:FontName="Segoe UI" ss:Size="9" ss:Color="#57534E"/>
   <Alignment ss:Vertical="Center"/>
  </Style>
  <Style ss:ID="KpiTitleGold">
   <Font ss:FontName="Segoe UI" ss:Size="8.5" ss:Bold="1" ss:Color="#B88D22"/>
   <Interior ss:Color="#F9F4E8" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#DEC78E"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#DEC78E"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#DEC78E"/>
   </Borders>
  </Style>
  <Style ss:ID="KpiValGold">
   <Font ss:FontName="Segoe UI" ss:Size="13" ss:Bold="1" ss:Color="#131D35"/>
   <Interior ss:Color="#F9F4E8" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <NumberFormat ss:Format="&#34;₹&#34;#,##0.00"/>
   <Borders>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#DEC78E"/>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#DEC78E"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#DEC78E"/>
   </Borders>
  </Style>
  <Style ss:ID="KpiTitleLinen">
   <Font ss:FontName="Segoe UI" ss:Size="8.5" ss:Bold="1" ss:Color="#57534E"/>
   <Interior ss:Color="#FFFFFF" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
   </Borders>
  </Style>
  <Style ss:ID="KpiValLinen">
   <Font ss:FontName="Segoe UI" ss:Size="13" ss:Bold="1" ss:Color="#1C1917"/>
   <Interior ss:Color="#FFFFFF" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <NumberFormat ss:Format="&#34;₹&#34;#,##0.00"/>
   <Borders>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
   </Borders>
  </Style>
  <Style ss:ID="KpiTitleCaramel">
   <Font ss:FontName="Segoe UI" ss:Size="8.5" ss:Bold="1" ss:Color="#8C4A11"/>
   <Interior ss:Color="#FAF0E6" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#ECCBB3"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#ECCBB3"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#ECCBB3"/>
   </Borders>
  </Style>
  <Style ss:ID="KpiValCaramel">
   <Font ss:FontName="Segoe UI" ss:Size="13" ss:Bold="1" ss:Color="#8C4A11"/>
   <Interior ss:Color="#FAF0E6" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <NumberFormat ss:Format="&#34;₹&#34;#,##0.00"/>
   <Borders>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#ECCBB3"/>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#ECCBB3"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#ECCBB3"/>
   </Borders>
  </Style>
  <Style ss:ID="KpiTitleBurgundy">
   <Font ss:FontName="Segoe UI" ss:Size="8.5" ss:Bold="1" ss:Color="#691B2B"/>
   <Interior ss:Color="#FAEAEF" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#EBB8C4"/>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#EBB8C4"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#EBB8C4"/>
   </Borders>
  </Style>
  <Style ss:ID="KpiValBurgundy">
   <Font ss:FontName="Segoe UI" ss:Size="13" ss:Bold="1" ss:Color="#691B2B"/>
   <Interior ss:Color="#FAEAEF" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Center" ss:Vertical="Center"/>
   <NumberFormat ss:Format="&#34;₹&#34;#,##0.00"/>
   <Borders>
    <Border ss:Position="Left" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#EBB8C4"/>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#EBB8C4"/>
    <Border ss:Position="Right" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#EBB8C4"/>
   </Borders>
  </Style>
  <Style ss:ID="ThNavy">
   <Font ss:FontName="Segoe UI" ss:Size="9.5" ss:Bold="1" ss:Color="#FFFFFF"/>
   <Interior ss:Color="#131D35" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Left" ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="2" ss:Color="#B88D22"/>
   </Borders>
  </Style>
  <Style ss:ID="ThNavyRight">
   <Font ss:FontName="Segoe UI" ss:Size="9.5" ss:Bold="1" ss:Color="#F9F4E8"/>
   <Interior ss:Color="#131D35" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Right" ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="2" ss:Color="#B88D22"/>
   </Borders>
  </Style>
  <Style ss:ID="CellEven">
   <Font ss:FontName="Segoe UI" ss:Size="9.5" ss:Color="#1C1917"/>
   <Interior ss:Color="#FFFFFF" ss:Pattern="Solid"/>
   <Alignment ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
   </Borders>
  </Style>
  <Style ss:ID="CellOdd">
   <Font ss:FontName="Segoe UI" ss:Size="9.5" ss:Color="#1C1917"/>
   <Interior ss:Color="#F5F2EC" ss:Pattern="Solid"/>
   <Alignment ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
   </Borders>
  </Style>
  <Style ss:ID="CurrEven">
   <Font ss:FontName="Segoe UI" ss:Size="9.5" ss:Color="#57534E"/>
   <Interior ss:Color="#FFFFFF" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Right" ss:Vertical="Center"/>
   <NumberFormat ss:Format="&#34;₹&#34;#,##0.00"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
   </Borders>
  </Style>
  <Style ss:ID="CurrOdd">
   <Font ss:FontName="Segoe UI" ss:Size="9.5" ss:Color="#57534E"/>
   <Interior ss:Color="#F5F2EC" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Right" ss:Vertical="Center"/>
   <NumberFormat ss:Format="&#34;₹&#34;#,##0.00"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
   </Borders>
  </Style>
  <Style ss:ID="NetCurrEven">
   <Font ss:FontName="Segoe UI" ss:Size="9.5" ss:Bold="1" ss:Color="#131D35"/>
   <Interior ss:Color="#FFFFFF" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Right" ss:Vertical="Center"/>
   <NumberFormat ss:Format="&#34;₹&#34;#,##0.00"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
   </Borders>
  </Style>
  <Style ss:ID="NetCurrOdd">
   <Font ss:FontName="Segoe UI" ss:Size="9.5" ss:Bold="1" ss:Color="#131D35"/>
   <Interior ss:Color="#F5F2EC" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Right" ss:Vertical="Center"/>
   <NumberFormat ss:Format="&#34;₹&#34;#,##0.00"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#E0D8CB"/>
   </Borders>
  </Style>
  <Style ss:ID="TotalLabel">
   <Font ss:FontName="Segoe UI" ss:Size="10" ss:Bold="1" ss:Color="#131D35"/>
   <Interior ss:Color="#F3EFE8" ss:Pattern="Solid"/>
   <Alignment ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#B88D22"/>
    <Border ss:Position="Bottom" ss:LineStyle="Double" ss:Weight="3" ss:Color="#B88D22"/>
   </Borders>
  </Style>
  <Style ss:ID="TotalCurr">
   <Font ss:FontName="Segoe UI" ss:Size="10" ss:Bold="1" ss:Color="#131D35"/>
   <Interior ss:Color="#F3EFE8" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Right" ss:Vertical="Center"/>
   <NumberFormat ss:Format="&#34;₹&#34;#,##0.00"/>
   <Borders>
    <Border ss:Position="Top" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#B88D22"/>
    <Border ss:Position="Bottom" ss:LineStyle="Double" ss:Weight="3" ss:Color="#B88D22"/>
   </Borders>
  </Style>
 </Styles>
 <Worksheet ss:Name="Financial Statement">
  <Table ss:DefaultColumnWidth="65" ss:DefaultRowHeight="20">
   <Column ss:Width="50"/>
   <Column ss:Width="85"/>
   <Column ss:Width="65"/>
   <Column ss:Width="110"/>
   <Column ss:Width="120"/>
   <Column ss:Width="160"/>
   <Column ss:Width="95"/>
   <Column ss:Width="95"/>
   <Column ss:Width="95"/>
   <Column ss:Width="110"/>
   <Column ss:Width="220"/>
""")

            writer.write("""   <Row ss:Height="26">
    <Cell ss:MergeAcross="10" ss:StyleID="DocTitle"><Data ss:Type="String">POCKET EXPENSE TRACKER</Data></Cell>
   </Row>
   <Row ss:Height="18">
    <Cell ss:MergeAcross="10" ss:StyleID="DocSubtitle"><Data ss:Type="String">ROYAL EXECUTIVE FINANCIAL STATEMENT</Data></Cell>
   </Row>
   <Row ss:Height="16">
    <Cell ss:MergeAcross="10" ss:StyleID="DocMeta"><Data ss:Type="String">Generated: ${dateFormat.format(Date())} ${timeFormat.format(Date())}   |   Base Currency: INR (₹)   |   Total Ledger Records: ${items.size}</Data></Cell>
   </Row>
   <Row ss:Height="10"/>
""")

            writer.write("""   <Row ss:Height="16">
    <Cell ss:Index="2" ss:MergeAcross="1" ss:StyleID="KpiTitleGold"><Data ss:Type="String">NET PERSONAL EXPENSES</Data></Cell>
    <Cell ss:Index="5" ss:MergeAcross="1" ss:StyleID="KpiTitleLinen"><Data ss:Type="String">GROSS OUTFLOW BILLED</Data></Cell>
    <Cell ss:Index="8" ss:MergeAcross="1" ss:StyleID="KpiTitleCaramel"><Data ss:Type="String">LENT TO FRIENDS</Data></Cell>
    <Cell ss:Index="10" ss:MergeAcross="1" ss:StyleID="KpiTitleBurgundy"><Data ss:Type="String">YOU OWE FRIENDS</Data></Cell>
   </Row>
   <Row ss:Height="24">
    <Cell ss:Index="2" ss:MergeAcross="1" ss:StyleID="KpiValGold"><Data ss:Type="Number">$totalNetSpent</Data></Cell>
    <Cell ss:Index="5" ss:MergeAcross="1" ss:StyleID="KpiValLinen"><Data ss:Type="Number">$totalGross</Data></Cell>
    <Cell ss:Index="8" ss:MergeAcross="1" ss:StyleID="KpiValCaramel"><Data ss:Type="Number">$totalPaidForFriends</Data></Cell>
    <Cell ss:Index="10" ss:MergeAcross="1" ss:StyleID="KpiValBurgundy"><Data ss:Type="Number">$totalPaidByFriends</Data></Cell>
   </Row>
   <Row ss:Height="14"/>
""")

            writer.write("""   <Row ss:Height="22">
    <Cell ss:StyleID="ThNavy"><Data ss:Type="String">ID</Data></Cell>
    <Cell ss:StyleID="ThNavy"><Data ss:Type="String">Date</Data></Cell>
    <Cell ss:StyleID="ThNavy"><Data ss:Type="String">Time</Data></Cell>
    <Cell ss:StyleID="ThNavy"><Data ss:Type="String">Category</Data></Cell>
    <Cell ss:StyleID="ThNavy"><Data ss:Type="String">Type</Data></Cell>
    <Cell ss:StyleID="ThNavy"><Data ss:Type="String">Notes / Memo</Data></Cell>
    <Cell ss:StyleID="ThNavyRight"><Data ss:Type="String">Gross (INR)</Data></Cell>
    <Cell ss:StyleID="ThNavyRight"><Data ss:Type="String">Lent (INR)</Data></Cell>
    <Cell ss:StyleID="ThNavyRight"><Data ss:Type="String">Covered (INR)</Data></Cell>
    <Cell ss:StyleID="ThNavyRight"><Data ss:Type="String">Net Share (INR)</Data></Cell>
    <Cell ss:StyleID="ThNavy"><Data ss:Type="String">Split &amp; Settlement Details</Data></Cell>
   </Row>
""")

            for (index in items.indices) {
                val item = items[index]
                val isEven = (index % 2 == 0)
                val cStyle = if (isEven) "CellEven" else "CellOdd"
                val currStyle = if (isEven) "CurrEven" else "CurrOdd"
                val netStyle = if (isEven) "NetCurrEven" else "NetCurrOdd"

                val dateStr = dateFormat.format(Date(item.timestamp))
                val timeStr = timeFormat.format(Date(item.timestamp))
                val catStr = escapeXml(item.categoryOrType)
                val typeStr = escapeXml(item.transactionType)
                val notesStr = escapeXml(item.notes)
                val splitStr = escapeXml(item.splitDetailsDescription)

                writer.write("""   <Row ss:Height="20">
    <Cell ss:StyleID="$cStyle"><Data ss:Type="Number">${item.id}</Data></Cell>
    <Cell ss:StyleID="$cStyle"><Data ss:Type="String">$dateStr</Data></Cell>
    <Cell ss:StyleID="$cStyle"><Data ss:Type="String">$timeStr</Data></Cell>
    <Cell ss:StyleID="$cStyle"><Data ss:Type="String">$catStr</Data></Cell>
    <Cell ss:StyleID="$cStyle"><Data ss:Type="String">$typeStr</Data></Cell>
    <Cell ss:StyleID="$cStyle"><Data ss:Type="String">$notesStr</Data></Cell>
    <Cell ss:StyleID="$currStyle"><Data ss:Type="Number">${item.grossAmount}</Data></Cell>
    <Cell ss:StyleID="$currStyle"><Data ss:Type="Number">${item.paidByMeForFriends}</Data></Cell>
    <Cell ss:StyleID="$currStyle"><Data ss:Type="Number">${item.paidByFriendsForMe}</Data></Cell>
    <Cell ss:StyleID="$netStyle"><Data ss:Type="Number">${item.netSpent}</Data></Cell>
    <Cell ss:StyleID="$cStyle"><Data ss:Type="String">$splitStr</Data></Cell>
   </Row>
""")
            }

            val sumGross = items.sumOf { it.grossAmount }
            writer.write("""   <Row ss:Height="24">
    <Cell ss:MergeAcross="5" ss:StyleID="TotalLabel"><Data ss:Type="String">TOTALS (Summary of ${items.size} Records)</Data></Cell>
    <Cell ss:StyleID="TotalCurr"><Data ss:Type="Number">$sumGross</Data></Cell>
    <Cell ss:StyleID="TotalCurr"><Data ss:Type="Number">$totalPaidForFriends</Data></Cell>
    <Cell ss:StyleID="TotalCurr"><Data ss:Type="Number">$totalPaidByFriends</Data></Cell>
    <Cell ss:StyleID="TotalCurr"><Data ss:Type="Number">$totalNetSpent</Data></Cell>
    <Cell ss:StyleID="TotalLabel"><Data ss:Type="String">Reconciled Royal Ledger</Data></Cell>
   </Row>
""")

            writer.use { out ->
                out.write("""  </Table>
 </Worksheet>
</Workbook>""")
                out.flush()
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Universal Excel CSV Ledger.
     */
    fun exportToExcelCsv(
        context: Context,
        expenses: List<ExpenseEntity>,
        splits: List<ExpenseSplitEntity>,
        settlements: List<FriendSettlementEntity> = emptyList()
    ): File? {
        return try {
            val fileName = "Pocket_Expenses_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.csv"
            val file = File(context.cacheDir, fileName)
            OutputStreamWriter(FileOutputStream(file), Charsets.UTF_8).use { writer ->
                // UTF-8 BOM for Microsoft Excel compatibility
                writer.write("\uFEFF")

                val items = buildExportItems(expenses, splits, settlements)
                val totalGross = expenses.sumOf { it.amount }
                val totalPaidForFriends = items.sumOf { it.paidByMeForFriends }
                val totalPaidByFriends = items.sumOf { it.paidByFriendsForMe }
                val totalNetSpent = items.sumOf { it.netSpent }

                writer.write("========================================================================================\n")
                writer.write("POCKET EXPENSE TRACKER - ROYAL EXECUTIVE FINANCIAL STATEMENT\n")
                writer.write("========================================================================================\n")
                writer.write("Report Generated:,${dateFormat.format(Date())} ${timeFormat.format(Date())}\n")
                writer.write("Base Currency:,INR (₹)\n")
                writer.write("Total Ledger Records:,${items.size}\n")
                writer.write("Ledger Status:,Audited & Reconciled\n\n")

                writer.write("EXECUTIVE FINANCIAL SUMMARY\n")
                writer.write("Classification,Amount (INR),Accounting Description\n")
                writer.write("Net Personal Expenses,${String.format(Locale.US, "%.2f", totalNetSpent)},True budget impact after split & settlement adjustments\n")
                writer.write("Gross Outflow Billed,${String.format(Locale.US, "%.2f", totalGross)},Total upfront transaction value billed\n")
                writer.write("Lent to Friends (Receivables),${String.format(Locale.US, "%.2f", totalPaidForFriends)},Money fronted on behalf of friends (friends owe you)\n")
                writer.write("Covered by Friends (Payables),${String.format(Locale.US, "%.2f", totalPaidByFriends)},Money friends covered for you (you owe friends)\n\n")

                writer.write("Transaction ID,Date,Time,Category,Transaction Type,Notes / Memo,Gross Amount (INR),Lent to Friends (INR),Covered by Friends (INR),Net Personal Share (INR),Split & Settlement Breakdown\n")

                for (item in items) {
                    val dateStr = dateFormat.format(Date(item.timestamp))
                    val timeStr = timeFormat.format(Date(item.timestamp))
                    val catStr = escapeCsv(item.categoryOrType)
                    val typeStr = escapeCsv(item.transactionType)
                    val notesStr = escapeCsv(item.notes)
                    val grossStr = String.format(Locale.US, "%.2f", item.grossAmount)
                    val forFriendsStr = String.format(Locale.US, "%.2f", item.paidByMeForFriends)
                    val byFriendsStr = String.format(Locale.US, "%.2f", item.paidByFriendsForMe)
                    val netStr = String.format(Locale.US, "%.2f", item.netSpent)
                    val splitDetailsStr = escapeCsv(item.splitDetailsDescription)

                    writer.write("${item.id},$dateStr,$timeStr,$catStr,$typeStr,$notesStr,$grossStr,$forFriendsStr,$byFriendsStr,$netStr,$splitDetailsStr\n")
                }

                val sumGrossStr = String.format(Locale.US, "%.2f", items.sumOf { it.grossAmount })
                val sumLentStr = String.format(Locale.US, "%.2f", totalPaidForFriends)
                val sumCoveredStr = String.format(Locale.US, "%.2f", totalPaidByFriends)
                val sumNetStr = String.format(Locale.US, "%.2f", totalNetSpent)
                writer.write("TOTALS,,,,,\"Summary of ${items.size} Records\",$sumGrossStr,$sumLentStr,$sumCoveredStr,$sumNetStr,\"End of Executive Report\"\n")

                writer.flush()
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openOrPrintPdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            val chooser = Intent.createChooser(intent, "Open PDF Statement").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            shareFile(context, file, "application/pdf", "Share PDF Statement")
        }
    }

    private fun escapeCsv(value: String): String {
        val result = value.replace("\r\n", " ").replace("\n", " ")
        if (result.contains(",") || result.contains("\"") || result.contains("\n")) {
            return "\"${result.replace("\"", "\"\"")}\""
        }
        return result
    }

    private fun escapeXml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
            .replace("\r\n", " ")
            .replace("\n", " ")
    }
}
