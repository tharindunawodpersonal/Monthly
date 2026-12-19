package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Bill
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    viewModel: FinanceViewModel,
    userDisplayName: String,
    userEmail: String,
    userPhotoUrl: String?,
    modifier: Modifier = Modifier,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val billsState by viewModel.billsState.collectAsStateWithLifecycle()
    val salaryState by viewModel.salaryState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

    val bills = (billsState as? UiState.Success)?.data ?: emptyList()
    val salary = (salaryState as? UiState.Success)?.data ?: 0.0

    var salaryInput by remember { mutableStateOf("") }
    var hasInitializedSalary by remember { mutableStateOf(false) }
    LaunchedEffect(salaryState) {
        if (salaryState is UiState.Success && !hasInitializedSalary) {
            salaryInput = if (salary > 0.0) salary.toLong().toString() else ""
            hasInitializedSalary = true
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    var billToEdit by remember { mutableStateOf<Bill?>(null) }
    var showAddAllocationDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }

    var dragActiveIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val density = LocalDensity.current
    val itemHeightPx = remember(density) { with(density) { 84.dp.toPx() } }

    // Expand FAB smoothly once the user scrolls down into the Manage section
    val isScrolledPastOverview by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 120 }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Monthly",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else if (billsState is UiState.Success) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = "Synced to Google cloud",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .size(14.dp)
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAccountDialog = true },
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("profile_button")
                    ) {
                        GoogleAvatarCircle(
                            photoUrl = userPhotoUrl,
                            displayName = userDisplayName,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (billsState !is UiState.Loading && salaryState !is UiState.Loading) {
                ExtendedFloatingActionButton(
                    onClick = { showAddAllocationDialog = true },
                    expanded = isScrolledPastOverview,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Allocation"
                        )
                    },
                    text = {
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("add_allocation_fab")
                )
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            val viewportHeight = (maxHeight - innerPadding.calculateBottomPadding()).coerceAtLeast(420.dp)

            if (billsState is UiState.Loading || salaryState is UiState.Loading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Syncing with your Google Account…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val cloudError = (billsState as? UiState.Error)?.message
                    ?: (salaryState as? UiState.Error)?.message

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (cloudError != null) {
                        item(key = "cloud_error") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = cloudError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    // FULL-VIEWPORT HERO: Monthly Overview fills the entire screen until user scrolls down
                    item(key = "overview_hero") {
                        MonthlyOverviewHero(
                            salary = salary,
                            bills = bills,
                            viewportHeight = viewportHeight,
                            onScrollToManage = {
                                coroutineScope.launch {
                                    val targetIndex = if (cloudError != null) 2 else 1
                                    listState.animateScrollToItem(targetIndex)
                                }
                            }
                        )
                    }

                    // MANAGE SECTION (revealed as you scroll down)
                    item(key = "manage_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Manage Budget",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "${bills.size} ${if (bills.size == 1) "item" else "items"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            IncomeControlCard(
                                salaryInput = salaryInput,
                                onSalaryChange = {
                                    salaryInput = it
                                    val dVal = it.toDoubleOrNull() ?: 0.0
                                    viewModel.updateSalaryDebounced(dVal)
                                },
                                onSalaryDone = {
                                    val dVal = salaryInput.toDoubleOrNull() ?: 0.0
                                    viewModel.saveSalaryImmediately(dVal)
                                },
                                focusManager = focusManager
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = "Your Allocations",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (bills.isNotEmpty()) {
                                    Text(
                                        text = "Hold to drag · Swipe to delete",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (bills.isEmpty()) {
                        item(key = "empty_state") {
                            EmptyStateCard(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                onAddClick = { showAddAllocationDialog = true }
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = bills,
                            key = { _, bill -> bill.id.ifBlank { "${bill.orderIndex}_${bill.name}" } }
                        ) { index, bill ->
                            val currentItemIndex by rememberUpdatedState(index)
                            val isDragging = dragActiveIndex == index

                            val dragModifier = Modifier.pointerInput(key1 = bill.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragActiveIndex = currentItemIndex
                                        dragOffsetY = 0f
                                    },
                                    onDragEnd = {
                                        dragActiveIndex = null
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        dragActiveIndex = null
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y

                                        val activeIdx = dragActiveIndex
                                        if (activeIdx != null) {
                                            if (dragOffsetY < -itemHeightPx && activeIdx > 0) {
                                                viewModel.reorderBills(bills, activeIdx, activeIdx - 1)
                                                dragActiveIndex = activeIdx - 1
                                                dragOffsetY += itemHeightPx
                                            } else if (dragOffsetY > itemHeightPx && activeIdx < bills.size - 1) {
                                                viewModel.reorderBills(bills, activeIdx, activeIdx + 1)
                                                dragActiveIndex = activeIdx + 1
                                                dragOffsetY -= itemHeightPx
                                            }
                                        }
                                    }
                                )
                            }

                            BillListItem(
                                bill = bill,
                                index = index,
                                isDragging = isDragging,
                                onDelete = { viewModel.deleteBill(bill) },
                                onClick = { billToEdit = bill },
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .offset {
                                        val yOffset = if (dragActiveIndex == currentItemIndex) {
                                            dragOffsetY.roundToInt()
                                        } else {
                                            0
                                        }
                                        IntOffset(0, yOffset)
                                    }
                                    .zIndex(if (isDragging) 10f else 1f)
                                    .then(dragModifier)
                            )
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (showAddAllocationDialog) {
        AddAllocationDialog(
            onDismiss = { showAddAllocationDialog = false },
            onConfirm = { name, amount, isSavings, isLoan, isSubscription ->
                viewModel.addBill(
                    name = name,
                    amount = amount,
                    isSavings = isSavings,
                    isLoan = isLoan,
                    isSubscription = isSubscription,
                    onSuccess = {
                        Toast.makeText(context, "Allocation synced to cloud!", Toast.LENGTH_SHORT).show()
                    }
                )
                showAddAllocationDialog = false
            }
        )
    }

    billToEdit?.let { bill ->
        EditBillDialog(
            bill = bill,
            onDismiss = { billToEdit = null },
            onConfirm = { updatedName, updatedAmount, updatedIsSavings, updatedIsLoan, updatedIsSubscription ->
                viewModel.updateBill(
                    bill.copy(
                        name = updatedName,
                        amount = updatedAmount,
                        isSavings = updatedIsSavings,
                        isLoan = updatedIsLoan,
                        isSubscription = updatedIsSubscription
                    )
                )
                billToEdit = null
            }
        )
    }

    if (showAccountDialog) {
        GoogleAccountDialog(
            displayName = userDisplayName,
            email = userEmail,
            photoUrl = userPhotoUrl,
            isSyncing = isSyncing,
            onSignOut = {
                showAccountDialog = false
                onSignOut()
            },
            onDismiss = {
                showAccountDialog = false
            }
        )
    }
}
