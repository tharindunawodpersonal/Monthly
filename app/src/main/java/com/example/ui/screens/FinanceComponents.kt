package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Bill
import com.example.ui.theme.CategoryBillContainerDark
import com.example.ui.theme.CategoryBillContainerLight
import com.example.ui.theme.CategoryBillDark
import com.example.ui.theme.CategoryBillLight
import com.example.ui.theme.CategoryLoanContainerDark
import com.example.ui.theme.CategoryLoanContainerLight
import com.example.ui.theme.CategoryLoanDark
import com.example.ui.theme.CategoryLoanLight
import com.example.ui.theme.CategorySavingsContainerDark
import com.example.ui.theme.CategorySavingsContainerLight
import com.example.ui.theme.CategorySavingsDark
import com.example.ui.theme.CategorySavingsLight
import com.example.ui.theme.CategorySubContainerDark
import com.example.ui.theme.CategorySubContainerLight
import com.example.ui.theme.CategorySubDark
import com.example.ui.theme.CategorySubLight
import com.example.ui.theme.EarthyDarkSuccess
import com.example.ui.theme.EarthyDarkSuccessContainer
import com.example.ui.theme.EarthyOnSuccessContainer
import com.example.ui.theme.EarthyDarkOnSuccessContainer
import com.example.ui.theme.EarthySuccess
import com.example.ui.theme.EarthySuccessContainer
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

data class CategoryVisual(
    val label: String,
    val chipLabel: String,
    val icon: ImageVector,
    val accent: Color,
    val container: Color
)

@Composable
fun billCategoryVisual(bill: Bill, isDark: Boolean = isSystemInDarkTheme()): CategoryVisual {
    return when {
        bill.isSavings -> CategoryVisual(
            label = "Savings",
            chipLabel = "SAVINGS",
            icon = Icons.Rounded.Savings,
            accent = if (isDark) CategorySavingsDark else CategorySavingsLight,
            container = if (isDark) CategorySavingsContainerDark else CategorySavingsContainerLight
        )
        bill.isLoan -> CategoryVisual(
            label = "Installment",
            chipLabel = "INSTALLMENT",
            icon = Icons.Rounded.CreditCard,
            accent = if (isDark) CategoryLoanDark else CategoryLoanLight,
            container = if (isDark) CategoryLoanContainerDark else CategoryLoanContainerLight
        )
        bill.isSubscription -> CategoryVisual(
            label = "Subscription",
            chipLabel = "SUBSCRIPTION",
            icon = Icons.Rounded.Autorenew,
            accent = if (isDark) CategorySubDark else CategorySubLight,
            container = if (isDark) CategorySubContainerDark else CategorySubContainerLight
        )
        else -> CategoryVisual(
            label = "Bill",
            chipLabel = "BILL",
            icon = Icons.Rounded.ReceiptLong,
            accent = if (isDark) CategoryBillDark else CategoryBillLight,
            container = if (isDark) CategoryBillContainerDark else CategoryBillContainerLight
        )
    }
}

@Composable
fun MonthlyOverviewHero(
    salary: Double,
    bills: List<Bill>,
    viewportHeight: Dp,
    onScrollToManage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val totalExpenses = bills.filter { !it.isSavings }.sumOf { it.amount }
    val totalSavings = bills.filter { it.isSavings }.sumOf { it.amount }
    val totalAllocated = totalExpenses + totalSavings
    val remaining = salary - totalAllocated

    val isNegative = remaining < 0.0
    val hasIncome = salary > 0.0

    val statusText = when {
        !hasIncome -> "Set income"
        isNegative -> "Over budget"
        else -> "${((remaining / salary) * 100.0).coerceIn(0.0, 100.0).roundToInt()}% left"
    }

    val remainingContainerColor = when {
        !hasIncome -> MaterialTheme.colorScheme.surfaceContainerHigh
        isNegative -> MaterialTheme.colorScheme.errorContainer
        else -> if (isDark) EarthyDarkSuccessContainer else EarthySuccessContainer
    }
    val remainingContentColor = when {
        !hasIncome -> MaterialTheme.colorScheme.onSurface
        isNegative -> MaterialTheme.colorScheme.onErrorContainer
        else -> if (isDark) EarthyDarkOnSuccessContainer else EarthyOnSuccessContainer
    }
    val statusBadgeColor = when {
        !hasIncome -> MaterialTheme.colorScheme.surfaceContainerHighest
        isNegative -> MaterialTheme.colorScheme.errorContainer
        else -> if (isDark) EarthyDarkSuccessContainer else EarthySuccessContainer
    }
    val statusBadgeTextColor = when {
        !hasIncome -> MaterialTheme.colorScheme.onSurfaceVariant
        isNegative -> MaterialTheme.colorScheme.onErrorContainer
        else -> if (isDark) EarthyDarkOnSuccessContainer else EarthyOnSuccessContainer
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(viewportHeight)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Primary full-viewport Expressive M3 Overview Card
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MONTHLY OVERVIEW",
                        style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 1.2.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = CircleShape,
                        color = statusBadgeColor
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusBadgeTextColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Centered Expressive Doughnut Visualization
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = 240.dp, max = 360.dp)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FinanceDoughnutChart(
                        salary = salary,
                        bills = bills,
                        remaining = remaining,
                        modifier = Modifier.size(268.dp)
                    )
                }

                // Metric Summary Stack
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Remaining Balance Hero Pill
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = remainingContainerColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Remaining Balance",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = remainingContentColor.copy(alpha = 0.85f)
                                )
                                if (hasIncome) {
                                    Text(
                                        text = "of LKR %,.0f income".format(salary),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = remainingContentColor.copy(alpha = 0.7f)
                                    )
                                }
                            }
                            Text(
                                text = "LKR %,.0f".format(remaining),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = remainingContentColor,
                                modifier = Modifier.testTag("balance_remaining_display")
                            )
                        }
                    }

                    // Side-by-side Expenses & Savings tonal cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.TrendingDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "Expenses",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "LKR %,.0f".format(totalExpenses),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("expenses_total_display")
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isDark) EarthyDarkSuccessContainer else EarthySuccessContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Savings,
                                            contentDescription = null,
                                            tint = if (isDark) EarthyDarkSuccess else EarthySuccess,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "Savings",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "LKR %,.0f".format(totalSavings),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) EarthyDarkSuccess else EarthySuccess,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("savings_total_display")
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tappable Scroll Cue pill anchored at bottom of the hero viewport (left-clear of FAB)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                onClick = onScrollToManage,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("scroll_to_manage_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Manage",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Scroll down to manage income and bills",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FinanceDoughnutChart(
    salary: Double,
    bills: List<Bill>,
    remaining: Double,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val positiveRemaining = remaining.coerceAtLeast(0.0)

    val items = remember(bills, salary, positiveRemaining) {
        buildList {
            bills.forEach { if (it.amount > 0.0) add(it.amount) }
            if (salary > 0.0 && positiveRemaining > 0.0) {
                add(positiveRemaining)
            }
        }
    }

    val chartEntries = remember(bills, salary, positiveRemaining) {
        buildList {
            bills.forEach { if (it.amount > 0.0) add(it) }
            if (salary > 0.0 && positiveRemaining > 0.0) add(null) // Spare income marker
        }
    }

    val colors = remember(chartEntries, isDark, trackColor) {
        val billShades = if (isDark) {
            listOf(Color(0xFF8ABCF0), Color(0xFF6DA6E4), Color(0xFFA7CCF4), Color(0xFF5690D1))
        } else {
            listOf(Color(0xFF2B6CB0), Color(0xFF3E80C4), Color(0xFF1F548C), Color(0xFF5C96D1))
        }
        val savingsShades = if (isDark) {
            listOf(Color(0xFF94CF9B), Color(0xFF72BA7A), Color(0xFFB3DEB8), Color(0xFF58A361))
        } else {
            listOf(Color(0xFF386641), Color(0xFF4D8056), Color(0xFF2A4F31), Color(0xFF6A994E))
        }
        val loanShades = if (isDark) {
            listOf(Color(0xFFF29999), Color(0xFFE57373), Color(0xFFF7BDBD), Color(0xFFD65A5A))
        } else {
            listOf(Color(0xFFB83232), Color(0xFFCE4A4A), Color(0xFF912424), Color(0xFFD96464))
        }
        val subShades = if (isDark) {
            listOf(Color(0xFFF5B67C), Color(0xFFE89F59), Color(0xFFFAD0A8), Color(0xFFD68840))
        } else {
            listOf(Color(0xFFBC6C25), Color(0xFFD48238), Color(0xFF9A5418), Color(0xFFDDA15E))
        }

        var bIdx = 0
        var sIdx = 0
        var lIdx = 0
        var subIdx = 0

        chartEntries.map { bill ->
            when {
                bill == null -> trackColor
                bill.isSavings -> savingsShades[sIdx++ % savingsShades.size]
                bill.isLoan -> loanShades[lIdx++ % loanShades.size]
                bill.isSubscription -> subShades[subIdx++ % subShades.size]
                else -> billShades[bIdx++ % billShades.size]
            }
        }
    }

    var activeIndex by remember { mutableStateOf<Int?>(null) }
    val totalSum = items.sum()

    Box(
        modifier = modifier
            .pointerInput(items, totalSum) {
                if (totalSum <= 0.0) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull()
                        if (pointer != null && pointer.pressed) {
                            val dx = pointer.position.x - size.width / 2f
                            val dy = pointer.position.y - size.height / 2f
                            val dist = hypot(dx.toDouble(), dy.toDouble())
                            val maxRadius = minOf(size.width, size.height) / 2f
                            if (dist <= maxRadius && dist >= maxRadius * 0.42f) {
                                var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0
                                while (deg < 0) deg += 360.0
                                while (deg >= 360.0) deg -= 360.0

                                var acc = 0.0
                                var picked: Int? = null
                                for (i in items.indices) {
                                    val sweep = (items[i] / totalSum) * 360.0
                                    if (deg >= acc && deg < acc + sweep) {
                                        picked = i
                                        break
                                    }
                                    acc += sweep
                                }
                                activeIndex = picked
                                pointer.consume()
                            } else {
                                activeIndex = null
                            }
                        } else {
                            activeIndex = null
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = size.minDimension * 0.135f
            val inset = strokeWidth * 0.72f
            val diameter = size.minDimension - inset * 2
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            if (totalSum <= 0.0) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )
            } else {
                val gapDegrees = if (items.size > 1) 2.5f else 0f
                var startAngle = -90f
                items.forEachIndexed { idx, value ->
                    val rawSweep = ((value / totalSum) * 360f).toFloat()
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(1.2f)
                    val isSelected = idx == activeIndex
                    val stroke = if (isSelected) strokeWidth * 1.24f else strokeWidth
                    drawArc(
                        color = colors[idx],
                        startAngle = startAngle + gapDegrees / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    startAngle += rawSweep
                }
            }
        }

        // Center Display Overlay
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .size(164.dp)
                .padding(8.dp)
        ) {
            val selected = activeIndex
            if (selected != null && selected in chartEntries.indices) {
                val entry = chartEntries[selected]
                val amount = items[selected]
                val pct = if (totalSum > 0) ((amount / totalSum) * 100.0).roundToInt() else 0
                val title = entry?.name ?: "Unallocated"
                val accentColor = colors[selected]

                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry == null) MaterialTheme.colorScheme.onSurfaceVariant else accentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "LKR %,.0f".format(amount),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$pct% of budget",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else if (totalSum <= 0.0) {
                Text(
                    text = "READY TO\nPLAN",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Scroll down to add",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "ALLOCATED",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                val allocated = bills.sumOf { it.amount }
                Text(
                    text = "LKR %,.0f".format(allocated),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Hold ring to explore",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun IncomeControlCard(
    salaryInput: String,
    onSalaryChange: (String) -> Unit,
    onSalaryDone: () -> Unit,
    focusManager: FocusManager
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Monthly Income",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Auto-saved to your Google Account",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = salaryInput,
                onValueChange = { input ->
                    if (input.all { it.isDigit() } && input.length <= 9) onSalaryChange(input)
                },
                placeholder = {
                    Text(
                        "e.g. 150000",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    )
                },
                prefix = {
                    Text(
                        "LKR ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onSalaryDone()
                        focusManager.clearFocus()
                    }
                ),
                singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salary_input")
            )
        }
    }
}

@Composable
fun BillListItem(
    bill: Bill,
    index: Int,
    isDragging: Boolean,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val category = billCategoryVisual(bill)

    val isSwiping = remember { mutableStateOf(false) }
    val swipeOffsetRaw = remember { mutableStateOf(0f) }
    val animatedSwipeOffset = remember { Animatable(0f) }
    val swipeThresholdPx = remember(density) { with(density) { 140.dp.toPx() } }

    val dragElevation by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 0.dp,
        label = "drag_elevation"
    )
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.02f else 1f,
        label = "drag_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
            }
    ) {
        // Delete background revealed on swipe right
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val offsetVal = if (isSwiping.value) swipeOffsetRaw.value else animatedSwipeOffset.value
                    alpha = if (offsetVal <= 0f) 0f else (offsetVal / swipeThresholdPx).coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.errorContainer)
                .padding(start = 20.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Delete",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isDragging) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            tonalElevation = if (isDragging) 4.dp else 1.dp,
            shadowElevation = dragElevation,
            modifier = Modifier
                .offset {
                    val offsetVal = if (isSwiping.value) swipeOffsetRaw.value else animatedSwipeOffset.value
                    IntOffset(offsetVal.roundToInt(), 0)
                }
                .fillMaxWidth()
                .clickable { onClick() }
                .pointerInput(key1 = bill.id) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isSwiping.value = true
                            swipeOffsetRaw.value = 0f
                        },
                        onDragEnd = {
                            isSwiping.value = false
                            coroutineScope.launch {
                                animatedSwipeOffset.snapTo(swipeOffsetRaw.value)
                                if (swipeOffsetRaw.value > swipeThresholdPx) {
                                    animatedSwipeOffset.animateTo(
                                        targetValue = 1200f,
                                        animationSpec = tween(durationMillis = 200)
                                    )
                                    onDelete()
                                } else {
                                    animatedSwipeOffset.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring()
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            isSwiping.value = false
                            coroutineScope.launch {
                                animatedSwipeOffset.snapTo(swipeOffsetRaw.value)
                                animatedSwipeOffset.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring()
                                )
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            swipeOffsetRaw.value = (swipeOffsetRaw.value + dragAmount).coerceAtLeast(0f)
                        }
                    )
                }
                .testTag("bill_item_card_$index")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Category squircle badge
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(category.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = category.label,
                        tint = category.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Title & category label
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = bill.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = category.container
                    ) {
                        Text(
                            text = category.chipLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = category.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Amount & drag handle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "LKR %,.0f".format(bill.amount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End
                    )
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Hold to reorder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    modifier: Modifier = Modifier,
    onAddClick: (() -> Unit)? = null
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 36.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "No allocations yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Add bills, savings plans, installments, or subscriptions to see your monthly breakdown.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onAddClick != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAddClick,
                    shape = CircleShape
                ) {
                    Text(
                        text = "Add first allocation",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun GoogleAvatarCircle(
    photoUrl: String?,
    displayName: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .border(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "Google account photo",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "G"
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}
