package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.Bill
import com.example.data.repository.FinanceRepository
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

@Composable
fun AddAllocationDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Boolean, Boolean, Boolean) -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Bill") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "New Allocation",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            AllocationFormFields(
                name = nameInput,
                onNameChange = { if (it.length <= FinanceRepository.MAX_NAME_LENGTH) nameInput = it },
                amount = amountInput,
                onAmountChange = { input ->
                    if (input.all { it.isDigit() || it == '.' }) amountInput = input
                },
                selectedType = selectedType,
                onTypeSelect = { selectedType = it },
                nameTestTag = "bill_name_input",
                amountTestTag = "bill_amount_input",
                typeTagPrefix = "type"
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val amountVal = amountInput.toDoubleOrNull()
                    val trimmed = nameInput.trim()
                    if (trimmed.length in 1..FinanceRepository.MAX_NAME_LENGTH &&
                        amountVal != null && amountVal > 0.0 && amountVal <= FinanceRepository.MAX_AMOUNT
                    ) {
                        onConfirm(
                            trimmed,
                            amountVal,
                            selectedType == "Savings",
                            selectedType == "Loan",
                            selectedType == "Subscription"
                        )
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("add_bill_button")
            ) {
                Text("Add", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("add_allocation_cancel")
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
fun EditBillDialog(
    bill: Bill,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Boolean, Boolean, Boolean) -> Unit
) {
    var editName by remember { mutableStateOf(bill.name) }
    var editAmount by remember {
        mutableStateOf(
            if (bill.amount % 1.0 == 0.0) bill.amount.toLong().toString() else bill.amount.toString()
        )
    }
    var selectedType by remember {
        mutableStateOf(
            when {
                bill.isSavings -> "Savings"
                bill.isLoan -> "Loan"
                bill.isSubscription -> "Subscription"
                else -> "Bill"
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Edit Allocation",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            AllocationFormFields(
                name = editName,
                onNameChange = { if (it.length <= FinanceRepository.MAX_NAME_LENGTH) editName = it },
                amount = editAmount,
                onAmountChange = { input ->
                    if (input.all { it.isDigit() || it == '.' }) editAmount = input
                },
                selectedType = selectedType,
                onTypeSelect = { selectedType = it },
                nameTestTag = "edit_bill_name",
                amountTestTag = "edit_bill_amount",
                typeTagPrefix = "edit_type"
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val amountVal = editAmount.toDoubleOrNull()
                    val trimmed = editName.trim()
                    if (trimmed.length in 1..FinanceRepository.MAX_NAME_LENGTH &&
                        amountVal != null && amountVal in 0.0..FinanceRepository.MAX_AMOUNT
                    ) {
                        onConfirm(
                            trimmed,
                            amountVal,
                            selectedType == "Savings",
                            selectedType == "Loan",
                            selectedType == "Subscription"
                        )
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("edit_bill_save")
            ) {
                Text("Save", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("edit_bill_cancel")
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun AllocationFormFields(
    name: String,
    onNameChange: (String) -> Unit,
    amount: String,
    onAmountChange: (String) -> Unit,
    selectedType: String,
    onTypeSelect: (String) -> Unit,
    nameTestTag: String,
    amountTestTag: String,
    typeTagPrefix: String
) {
    val isDark = isSystemInDarkTheme()

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Title") },
            placeholder = { Text("e.g. Rent, Emergency Fund") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(nameTestTag)
        )

        OutlinedTextField(
            value = amount,
            onValueChange = onAmountChange,
            label = { Text("Amount") },
            prefix = {
                Text(
                    "LKR ",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            placeholder = { Text("e.g. 12000") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(amountTestTag)
        )

        Text(
            text = "CATEGORY",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryOptionChip(
                    label = "Bill",
                    icon = Icons.Rounded.ReceiptLong,
                    selected = selectedType == "Bill",
                    accentColor = if (isDark) CategoryBillDark else CategoryBillLight,
                    containerColor = if (isDark) CategoryBillContainerDark else CategoryBillContainerLight,
                    onClick = { onTypeSelect("Bill") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${typeTagPrefix}_bill_option")
                )
                CategoryOptionChip(
                    label = "Savings",
                    icon = Icons.Rounded.Savings,
                    selected = selectedType == "Savings",
                    accentColor = if (isDark) CategorySavingsDark else CategorySavingsLight,
                    containerColor = if (isDark) CategorySavingsContainerDark else CategorySavingsContainerLight,
                    onClick = { onTypeSelect("Savings") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${typeTagPrefix}_savings_option")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryOptionChip(
                    label = "Installment",
                    icon = Icons.Rounded.CreditCard,
                    selected = selectedType == "Loan",
                    accentColor = if (isDark) CategoryLoanDark else CategoryLoanLight,
                    containerColor = if (isDark) CategoryLoanContainerDark else CategoryLoanContainerLight,
                    onClick = { onTypeSelect("Loan") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${typeTagPrefix}_loan_option")
                )
                CategoryOptionChip(
                    label = "Subscription",
                    icon = Icons.Rounded.Autorenew,
                    selected = selectedType == "Subscription",
                    accentColor = if (isDark) CategorySubDark else CategorySubLight,
                    containerColor = if (isDark) CategorySubContainerDark else CategorySubContainerLight,
                    onClick = { onTypeSelect("Subscription") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${typeTagPrefix}_subscription_option")
                )
            }
        }
    }
}

@Composable
private fun CategoryOptionChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) containerColor else MaterialTheme.colorScheme.surfaceContainer,
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GoogleAccountDialog(
    displayName: String,
    email: String,
    photoUrl: String?,
    isSyncing: Boolean,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.account_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(20.dp))

                GoogleAvatarCircle(
                    photoUrl = photoUrl,
                    displayName = displayName,
                    modifier = Modifier.size(88.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (email.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isSyncing) "Syncing changes…" else stringResource(R.string.connected_with_google),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                FilledTonalButton(
                    onClick = onSignOut,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("dialog_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.sign_out),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("dialog_profile_close_button")
                ) {
                    Text(
                        text = stringResource(R.string.close),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
