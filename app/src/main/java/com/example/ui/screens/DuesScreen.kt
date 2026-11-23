package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.DueCategory
import com.example.data.DueStatus
import com.example.data.PaymentMethod
import com.example.data.TenantDue
import com.example.data.TenantFormatters
import com.example.data.TenantProfile
import com.example.ui.UiState
import com.example.ui.theme.HoHoAmber
import com.example.ui.theme.HoHoAmberContainer
import com.example.ui.theme.HoHoBlue
import com.example.ui.theme.HoHoBlueContainer
import com.example.ui.theme.HoHoGreen
import com.example.ui.theme.HoHoGreenContainer
import com.example.ui.theme.HoHoOnGreenContainer
import com.example.ui.theme.HoHoOrange
import com.example.ui.theme.HoHoOrangeContainer
import com.example.ui.theme.HoHoRed
import com.example.ui.theme.HoHoRedContainer

private enum class DueFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    PAID("Paid")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuesScreen(
    profile: TenantProfile?,
    duesState: UiState<List<TenantDue>>,
    isBusy: Boolean,
    openAddSheetInitially: Boolean,
    onAddSheetConsumed: () -> Unit,
    onAddDue: (String, DueCategory, Long, Long, String, String, () -> Unit) -> Unit,
    onPayDue: (String, PaymentMethod, String, String, (String) -> Unit) -> Unit,
    onDeleteUnpaidDue: (String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(DueFilter.ALL) }
    var showAddSheet by remember { mutableStateOf(openAddSheetInitially) }
    var dueToPay by remember { mutableStateOf<TenantDue?>(null) }
    var receiptDue by remember { mutableStateOf<TenantDue?>(null) }
    var dueToDelete by remember { mutableStateOf<TenantDue?>(null) }

    if (openAddSheetInitially) {
        showAddSheet = true
        onAddSheetConsumed()
    }

    val allDues = (duesState as? UiState.Success)?.data.orEmpty()
    val pendingTotal = allDues
        .filter { DueStatus.fromRaw(it.status) != DueStatus.PAID }
        .sumOf { it.totalPayable }
    val paidTotal = allDues
        .filter { DueStatus.fromRaw(it.status) == DueStatus.PAID }
        .sumOf { it.totalPayable }

    val filteredDues = remember(allDues, selectedFilter) {
        when (selectedFilter) {
            DueFilter.ALL -> allDues
            DueFilter.PENDING -> allDues.filter { DueStatus.fromRaw(it.status) != DueStatus.PAID }
            DueFilter.PAID -> allDues.filter { DueStatus.fromRaw(it.status) == DueStatus.PAID }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "Rent & Utility Dues",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Track monthly PG bills, pay via UPI or Bank & keep receipts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Dual Summary Metrics
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SummaryMetricCard(
                            label = "Pending Due",
                            value = TenantFormatters.formatInr(pendingTotal),
                            accentColor = if (pendingTotal > 0L) HoHoOrange else HoHoGreen,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMetricCard(
                            label = "Total Paid",
                            value = TenantFormatters.formatInr(paidTotal),
                            accentColor = HoHoGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Filter Chips
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DueFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                when (duesState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp)
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item { ErrorBannerCard(message = duesState.message) }
                    }

                    is UiState.Success -> {
                        if (filteredDues.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    title = when (selectedFilter) {
                                        DueFilter.PENDING -> "No Pending Dues"
                                        DueFilter.PAID -> "No Paid Receipts Yet"
                                        DueFilter.ALL -> "No Bills Added Yet"
                                    },
                                    description = if (selectedFilter == DueFilter.PENDING) {
                                        "You have zero pending rent or utility bills right now."
                                    } else {
                                        "Add your monthly rent, electricity, or mess due to pay and store verified receipts."
                                    },
                                    actionLabel = if (selectedFilter != DueFilter.PAID) "Add Monthly Due" else null,
                                    onActionClick = if (selectedFilter != DueFilter.PAID) {
                                        { showAddSheet = true }
                                    } else null
                                )
                            }
                        } else {
                            items(filteredDues, key = { it.id }) { due ->
                                DueCard(
                                    due = due,
                                    onPayClick = { dueToPay = due },
                                    onReceiptClick = { receiptDue = due },
                                    onDeleteClick = { dueToDelete = due }
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddSheet = true },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(id = R.string.cd_add_due)
                )
            },
            text = { Text("Add Due") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_due_fab")
        )
    }

    if (showAddSheet) {
        AddDueBottomSheet(
            profile = profile,
            isBusy = isBusy,
            onDismiss = { showAddSheet = false },
            onSubmit = { month, category, amount, lateFee, dueDate, notes ->
                onAddDue(month, category, amount, lateFee, dueDate, notes) {
                    showAddSheet = false
                }
            }
        )
    }

    dueToPay?.let { targetDue ->
        PayDueBottomSheet(
            due = targetDue,
            isBusy = isBusy,
            onDismiss = { dueToPay = null },
            onConfirmPayment = { method, ref, notes ->
                onPayDue(targetDue.id, method, ref, notes) {
                    dueToPay = null
                }
            }
        )
    }

    receiptDue?.let { paidDue ->
        PaymentReceiptDialog(
            due = paidDue,
            profile = profile,
            onDismiss = { receiptDue = null }
        )
    }

    dueToDelete?.let { pendingDue ->
        AlertDialog(
            onDismissRequest = { dueToDelete = null },
            title = { Text("Remove Pending Bill?") },
            text = {
                Text("Remove ${DueCategory.fromRaw(pendingDue.category).label} (${pendingDue.billingMonth}) for ${TenantFormatters.formatInr(pendingDue.totalPayable)}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUnpaidDue(pendingDue.id)
                        dueToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HoHoRed)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { dueToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DueCard(
    due: TenantDue,
    onPayClick: () -> Unit,
    onReceiptClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val category = DueCategory.fromRaw(due.category)
    val status = DueStatus.fromRaw(due.status)
    val isPaid = status == DueStatus.PAID

    val (pillBg, pillFg) = when (status) {
        DueStatus.PAID -> HoHoGreenContainer to HoHoOnGreenContainer
        DueStatus.OVERDUE -> HoHoRedContainer to HoHoRed
        DueStatus.PENDING -> HoHoAmberContainer to Color(0xFF704200)
    }

    val (catIcon, catTint, catBg) = dueCategoryVisuals(category)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("due_card_${due.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(catBg)
                ) {
                    Icon(
                        imageVector = catIcon,
                        contentDescription = category.label,
                        tint = catTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${due.billingMonth} • Due ${TenantFormatters.formatPrettyDate(due.dueDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = status.label, containerColor = pillBg, contentColor = pillFg)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = TenantFormatters.formatInr(due.totalPayable),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (due.lateFee > 0L) {
                        Text(
                            text = "Includes ${TenantFormatters.formatInr(due.lateFee)} late fee",
                            style = MaterialTheme.typography.labelSmall,
                            color = HoHoRed
                        )
                    } else if (isPaid && due.receiptNumber.isNotBlank()) {
                        Text(
                            text = "${PaymentMethod.fromRaw(due.paymentMethod).label} • ${due.receiptNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HoHoGreen
                        )
                    }
                }

                if (isPaid) {
                    OutlinedButton(
                        onClick = onReceiptClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("view_receipt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Receipt")
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete unpaid due",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Button(
                            onClick = onPayClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("pay_due_button")
                        ) {
                            Text("Pay Now")
                        }
                    }
                }
            }

            if (due.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = due.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun dueCategoryVisuals(category: DueCategory): Triple<ImageVector, Color, Color> = when (category) {
    DueCategory.RENT -> Triple(Icons.Rounded.HomeWork, HoHoOrange, HoHoOrangeContainer)
    DueCategory.ELECTRICITY -> Triple(Icons.Rounded.Bolt, HoHoAmber, HoHoAmberContainer)
    DueCategory.WATER -> Triple(Icons.Rounded.WaterDrop, HoHoBlue, HoHoBlueContainer)
    DueCategory.MESS -> Triple(Icons.Rounded.Restaurant, HoHoGreen, HoHoGreenContainer)
    DueCategory.SECURITY_DEPOSIT -> Triple(Icons.Rounded.AccountBalance, HoHoBlue, HoHoBlueContainer)
    else -> Triple(Icons.Rounded.AccountBalanceWallet, HoHoOrange, HoHoOrangeContainer)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDueBottomSheet(
    profile: TenantProfile?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, DueCategory, Long, Long, String, String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(DueCategory.RENT) }
    var billingMonth by remember { mutableStateOf(TenantFormatters.currentBillingMonth()) }
    var amountText by remember {
        mutableStateOf(
            if (profile != null && profile.monthlyRent > 0L) profile.monthlyRent.toString() else ""
        )
    }
    var lateFeeText by remember { mutableStateOf("0") }
    var dueDate by remember {
        mutableStateOf(
            TenantFormatters.defaultDueDateForDay((profile?.rentDueDay ?: 5L).toInt())
        )
    }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add Rent or Utility Due",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "Bill Category",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                DueCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = cat
                            if (cat == DueCategory.RENT && profile != null && profile.monthlyRent > 0L && amountText.isBlank()) {
                                amountText = profile.monthlyRent.toString()
                            }
                        },
                        label = { Text(cat.label) }
                    )
                }
            }

            OutlinedTextField(
                value = billingMonth,
                onValueChange = { billingMonth = it.take(40) },
                label = { Text("Billing Month (e.g. November 2026)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = lateFeeText,
                    onValueChange = { lateFeeText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Late Fee (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it.take(15) },
                label = { Text("Due Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Notes (optional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            validationError?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val amount = amountText.toLongOrNull() ?: 0L
                    val lateFee = lateFeeText.toLongOrNull() ?: 0L
                    when {
                        billingMonth.isBlank() -> validationError = "Please enter the billing month."
                        amount !in 1L..500000L -> validationError = "Enter an amount between ₹1 and ₹5,00,000."
                        lateFee !in 0L..50000L -> validationError = "Late fee must be ₹0 – ₹50,000."
                        dueDate.isBlank() -> validationError = "Please enter a due date."
                        else -> {
                            validationError = null
                            onSubmit(billingMonth, selectedCategory, amount, lateFee, dueDate, notes)
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_due_button")
            ) {
                Text(if (isBusy) "Saving..." else "Save Due")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PayDueBottomSheet(
    due: TenantDue,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmPayment: (PaymentMethod, String, String) -> Unit
) {
    val context = LocalContext.current
    var selectedMethod by remember { mutableStateOf(PaymentMethod.UPI) }
    var hostelUpiId by remember { mutableStateOf("") }
    var transactionRef by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var upiLaunchError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Pay ${DueCategory.fromRaw(due.category).label}",
                style = MaterialTheme.typography.titleLarge
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = due.billingMonth,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Total Payable",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        text = TenantFormatters.formatInr(due.totalPayable),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "Payment Method",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                PaymentMethod.payableMethods.forEach { method ->
                    FilterChip(
                        selected = selectedMethod == method,
                        onClick = { selectedMethod = method },
                        label = { Text(method.label) }
                    )
                }
            }

            if (selectedMethod == PaymentMethod.UPI) {
                OutlinedTextField(
                    value = hostelUpiId,
                    onValueChange = { hostelUpiId = it.trim().take(80) },
                    label = { Text("Hostel UPI ID (optional, to launch UPI app)") },
                    placeholder = { Text("e.g. hohopg@okicici") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (hostelUpiId.contains("@")) {
                    OutlinedButton(
                        onClick = {
                            upiLaunchError = null
                            val uri = Uri.Builder()
                                .scheme("upi")
                                .authority("pay")
                                .appendQueryParameter("pa", hostelUpiId)
                                .appendQueryParameter("pn", "HoHo PG Home Hostel")
                                .appendQueryParameter("am", due.totalPayable.toString())
                                .appendQueryParameter("cu", "INR")
                                .appendQueryParameter("tn", "${DueCategory.fromRaw(due.category).label} ${due.billingMonth}")
                                .build()
                            val intent = Intent(Intent.ACTION_VIEW, uri)
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                upiLaunchError = "No UPI app installed on this device. You can still record your UTR below."
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open UPI App to Pay ${TenantFormatters.formatInr(due.totalPayable)}")
                    }
                }
                upiLaunchError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            OutlinedTextField(
                value = transactionRef,
                onValueChange = { transactionRef = it.take(80) },
                label = { Text("UTR / Transaction Reference (optional)") },
                placeholder = { Text("e.g. UTR4321987654") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(300) },
                label = { Text("Payment Note (optional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onConfirmPayment(selectedMethod, transactionRef, note)
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HoHoGreen, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_payment_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isBusy) "Recording Payment..." else "Mark as Paid & Generate Receipt")
            }
        }
    }
}

@Composable
private fun PaymentReceiptDialog(
    due: TenantDue,
    profile: TenantProfile?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatusPill(
                        text = "PAID RECEIPT",
                        containerColor = HoHoGreenContainer,
                        contentColor = HoHoOnGreenContainer
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(id = R.string.cd_close_dialog)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hoho_logo),
                        contentDescription = stringResource(id = R.string.cd_hoho_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .height(42.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = TenantFormatters.formatInr(due.totalPayable),
                    style = MaterialTheme.typography.displaySmall,
                    color = HoHoGreen
                )
                Text(
                    text = "${DueCategory.fromRaw(due.category).label} • ${due.billingMonth}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                ReceiptRow("Receipt No", due.receiptNumber.ifBlank { "Recorded" })
                ReceiptRow("Tenant", profile?.fullName?.ifBlank { "Resident" } ?: "Resident")
                if (profile != null && profile.roomNumber.isNotBlank()) {
                    ReceiptRow("Room", "${profile.propertyName} • Rm ${profile.roomNumber}")
                }
                ReceiptRow("Payment Mode", PaymentMethod.fromRaw(due.paymentMethod).label)
                if (due.transactionRef.isNotBlank()) {
                    ReceiptRow("UTR / Ref", due.transactionRef)
                }
                ReceiptRow("Paid On", TenantFormatters.formatTimestamp(due.paidAt ?: due.updatedAt))

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val shareBody = buildString {
                            appendLine("HoHo PG Home Hostel — Payment Receipt")
                            appendLine("Receipt No: ${due.receiptNumber}")
                            appendLine("Tenant: ${profile?.fullName ?: "Resident"}")
                            if (!profile?.roomNumber.isNullOrBlank()) {
                                appendLine("Room: ${profile?.propertyName} - Rm ${profile?.roomNumber}")
                            }
                            appendLine("Bill: ${DueCategory.fromRaw(due.category).label} (${due.billingMonth})")
                            appendLine("Amount Paid: ${TenantFormatters.formatInr(due.totalPayable)}")
                            appendLine("Method: ${PaymentMethod.fromRaw(due.paymentMethod).label}")
                            if (due.transactionRef.isNotBlank()) {
                                appendLine("Transaction Ref: ${due.transactionRef}")
                            }
                            appendLine("Date: ${TenantFormatters.formatTimestamp(due.paidAt ?: due.updatedAt)}")
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "HoHo PG Receipt ${due.receiptNumber}")
                            putExtra(Intent.EXTRA_TEXT, shareBody)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Receipt"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_receipt_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(id = R.string.cd_share_receipt),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Receipt")
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
