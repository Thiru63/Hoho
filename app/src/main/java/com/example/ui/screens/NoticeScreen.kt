package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DueStatus
import com.example.data.NoticePeriodRequest
import com.example.data.NoticeReason
import com.example.data.NoticeStatus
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
import com.example.ui.theme.HoHoPink
import com.example.ui.theme.HoHoRed

@Composable
fun NoticeScreen(
    profile: TenantProfile?,
    dues: List<TenantDue>,
    noticesState: UiState<List<NoticePeriodRequest>>,
    isBusy: Boolean,
    onSubmitNotice: (String, Long, NoticeReason, String, String, Long, Long, () -> Unit) -> Unit,
    onUpdateChecklist: (String, Boolean, Boolean, Boolean, Boolean, String) -> Unit,
    onWithdrawOrComplete: (String, NoticeStatus, () -> Unit) -> Unit
) {
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()
    val activeNotice = notices.firstOrNull {
        NoticeStatus.fromRaw(it.status) == NoticeStatus.SUBMITTED
    }
    val pastNotices = notices.filter {
        NoticeStatus.fromRaw(it.status) != NoticeStatus.SUBMITTED
    }

    val policyDays = (profile?.noticePeriodDays ?: 30L).toInt().coerceIn(0, 180)
    val deposit = profile?.securityDeposit ?: 0L
    val currentPendingDues = dues
        .filter { DueStatus.fromRaw(it.status) != DueStatus.PAID }
        .sumOf { it.totalPayable }

    var confirmAction by remember { mutableStateOf<Pair<NoticePeriodRequest, NoticeStatus>?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Notice Period & Move-Out",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Submit vacating notice, estimate deposit refund & complete checkout",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Policy Info Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = HoHoBlueContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, HoHoBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = HoHoBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Your Notice Policy: $policyDays Days",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF002B5C)
                            )
                            Text(
                                text = "Serving full notice ensures smooth security deposit refund (${TenantFormatters.formatInr(deposit)} on file).",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF0A3D7A)
                            )
                        }
                    }
                }
            }

            when (noticesState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp)
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item { ErrorBannerCard(message = noticesState.message) }
                }

                is UiState.Success -> {
                    if (activeNotice != null) {
                        item {
                            ActiveNoticeTrackerCard(
                                notice = activeNotice,
                                currentPendingDues = currentPendingDues,
                                isBusy = isBusy,
                                onToggleChecklist = { keys, duesDone, meter, inspection, refundUpi ->
                                    onUpdateChecklist(
                                        activeNotice.id,
                                        keys,
                                        duesDone,
                                        meter,
                                        inspection,
                                        refundUpi
                                    )
                                },
                                onWithdrawClick = {
                                    confirmAction = activeNotice to NoticeStatus.WITHDRAWN
                                },
                                onCompleteClick = {
                                    confirmAction = activeNotice to NoticeStatus.COMPLETED
                                }
                            )
                        }
                    } else {
                        item {
                            SubmitNoticeFormCard(
                                policyDays = policyDays,
                                securityDeposit = deposit,
                                pendingDues = currentPendingDues,
                                isBusy = isBusy,
                                onSubmit = onSubmitNotice
                            )
                        }
                    }

                    if (pastNotices.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Past Notice Requests")
                        }
                        items(pastNotices, key = { it.id }) { past ->
                            PastNoticeRow(notice = past)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    confirmAction?.let { (notice, targetStatus) ->
        val isWithdraw = targetStatus == NoticeStatus.WITHDRAWN
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = {
                Text(if (isWithdraw) "Withdraw Notice Request?" else "Mark Move-Out Complete?")
            },
            text = {
                Text(
                    if (isWithdraw) {
                        "Decided to extend your stay at HoHo PG? Withdrawing ${notice.requestNumber} will cancel your scheduled move-out."
                    } else {
                        "Confirm that you have handed over your keys and completed checkout for ${notice.requestNumber}."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onWithdrawOrComplete(notice.id, targetStatus) {
                            confirmAction = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isWithdraw) HoHoRed else HoHoGreen
                    )
                ) {
                    Text(if (isWithdraw) "Withdraw Notice" else "Confirm Checkout")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ActiveNoticeTrackerCard(
    notice: NoticePeriodRequest,
    currentPendingDues: Long,
    isBusy: Boolean,
    onToggleChecklist: (Boolean, Boolean, Boolean, Boolean, String) -> Unit,
    onWithdrawClick: () -> Unit,
    onCompleteClick: () -> Unit
) {
    val daysRemaining = TenantFormatters.daysBetweenIso(
        TenantFormatters.todayIsoDate(),
        notice.moveOutDate
    ).coerceAtLeast(0)
    val totalDays = notice.noticeDays.toInt().coerceAtLeast(1)
    val timeProgress = (1f - (daysRemaining.toFloat() / totalDays.toFloat())).coerceIn(0f, 1f)
    val estimatedNetRefund = (notice.estimatedDeposit - currentPendingDues).coerceAtLeast(0L)

    var refundUpi by remember(notice.id, notice.refundUpiOrBank) {
        mutableStateOf(notice.refundUpiOrBank)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Countdown Hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(HoHoPink, HoHoOrange)))
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = notice.requestNumber,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Submitted ${TenantFormatters.formatPrettyDate(notice.requestedDate)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "$daysRemaining Days",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                        Text(
                            text = "remaining until ${TenantFormatters.formatPrettyDate(notice.moveOutDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                LinearProgressIndicator(
                    progress = { timeProgress },
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.28f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                )
            }
        }

        // Deposit Refund Breakdown
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Estimated Deposit Settlement", style = MaterialTheme.typography.titleMedium)
                RefundLine("Security Deposit on File", TenantFormatters.formatInr(notice.estimatedDeposit), MaterialTheme.colorScheme.onSurface)
                RefundLine("Current Pending Dues", "- ${TenantFormatters.formatInr(currentPendingDues)}", if (currentPendingDues > 0) HoHoRed else HoHoGreen)
                HorizontalDivider()
                RefundLine("Estimated Net Refund", TenantFormatters.formatInr(estimatedNetRefund), HoHoGreen, bold = true)
                Text(
                    text = "Reason: ${NoticeReason.fromRaw(notice.reasonCategory).label}" +
                        if (notice.reasonDetails.isNotBlank()) " — ${notice.reasonDetails}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = refundUpi,
                    onValueChange = { refundUpi = it.take(120) },
                    label = { Text("Refund UPI ID / Bank Account") },
                    singleLine = true,
                    trailingIcon = {
                        if (refundUpi != notice.refundUpiOrBank) {
                            TextButton(
                                onClick = {
                                    onToggleChecklist(
                                        notice.checklistKeysDone,
                                        notice.checklistDuesDone,
                                        notice.checklistMeterDone,
                                        notice.checklistInspectionDone,
                                        refundUpi
                                    )
                                }
                            ) {
                                Text("Save")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Move-Out Clearance Checklist
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Move-Out Clearance Checklist", style = MaterialTheme.typography.titleMedium)
                    StatusPill(
                        text = "${notice.completedChecklistCount}/4 Done",
                        containerColor = HoHoGreenContainer,
                        contentColor = HoHoOnGreenContainer
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                ChecklistRow(
                    label = "All pending rent & electricity dues cleared",
                    checked = notice.checklistDuesDone,
                    onCheckedChange = { checked ->
                        onToggleChecklist(
                            notice.checklistKeysDone,
                            checked,
                            notice.checklistMeterDone,
                            notice.checklistInspectionDone,
                            refundUpi
                        )
                    }
                )
                ChecklistRow(
                    label = "Final electricity meter reading noted",
                    checked = notice.checklistMeterDone,
                    onCheckedChange = { checked ->
                        onToggleChecklist(
                            notice.checklistKeysDone,
                            notice.checklistDuesDone,
                            checked,
                            notice.checklistInspectionDone,
                            refundUpi
                        )
                    }
                )
                ChecklistRow(
                    label = "Room, wardrobe & furniture inspection done",
                    checked = notice.checklistInspectionDone,
                    onCheckedChange = { checked ->
                        onToggleChecklist(
                            notice.checklistKeysDone,
                            notice.checklistDuesDone,
                            notice.checklistMeterDone,
                            checked,
                            refundUpi
                        )
                    }
                )
                ChecklistRow(
                    label = "Room & main gate keys handed over",
                    checked = notice.checklistKeysDone,
                    onCheckedChange = { checked ->
                        onToggleChecklist(
                            checked,
                            notice.checklistDuesDone,
                            notice.checklistMeterDone,
                            notice.checklistInspectionDone,
                            refundUpi
                        )
                    }
                )
            }
        }

        // Actions
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onWithdrawClick,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("withdraw_notice_button")
            ) {
                Text("Withdraw Notice")
            }
            Button(
                onClick = onCompleteClick,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HoHoGreen, contentColor = Color.White),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("complete_notice_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Checked Out")
            }
        }
    }
}

@Composable
private fun SubmitNoticeFormCard(
    policyDays: Int,
    securityDeposit: Long,
    pendingDues: Long,
    isBusy: Boolean,
    onSubmit: (String, Long, NoticeReason, String, String, Long, Long, () -> Unit) -> Unit
) {
    val defaultMoveOut = remember(policyDays) {
        TenantFormatters.addDaysToTodayIso(policyDays.coerceAtLeast(15))
    }
    var moveOutDate by remember(defaultMoveOut) { mutableStateOf(defaultMoveOut) }
    var selectedReason by remember { mutableStateOf(NoticeReason.JOB_RELOCATION) }
    var reasonDetails by remember { mutableStateOf("") }
    var refundUpi by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val actualNoticeDays = TenantFormatters.daysBetweenIso(
        TenantFormatters.todayIsoDate(),
        moveOutDate
    )
    val isEarlyExit = actualNoticeDays in 0 until policyDays
    val estimatedRefund = (securityDeposit - pendingDues).coerceAtLeast(0L)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Submit Move-Out Notice",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "Quick Move-Out Presets",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "Standard (+${policyDays}d)" to policyDays,
                    "+45 Days" to 45,
                    "+60 Days" to 60
                ).distinctBy { it.second }.forEach { (label, days) ->
                    val target = TenantFormatters.addDaysToTodayIso(days)
                    FilterChip(
                        selected = moveOutDate == target,
                        onClick = { moveOutDate = target },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = moveOutDate,
                onValueChange = { moveOutDate = it.take(15) },
                label = { Text("Planned Move-Out Date (YYYY-MM-DD)") },
                supportingText = {
                    Text(
                        if (actualNoticeDays > 0) {
                            "${TenantFormatters.formatPrettyDate(moveOutDate)} ($actualNoticeDays days notice)"
                        } else {
                            "Choose a future date in YYYY-MM-DD format"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (isEarlyExit) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HoHoAmberContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = HoHoAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Early exit: $actualNoticeDays days is shorter than your $policyDays-day policy. Check with PG management about deposit deduction.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF5D3300)
                        )
                    }
                }
            }

            Text(
                text = "Reason for Vacating",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                NoticeReason.entries.forEach { reason ->
                    FilterChip(
                        selected = selectedReason == reason,
                        onClick = { selectedReason = reason },
                        label = { Text(reason.label) }
                    )
                }
            }

            OutlinedTextField(
                value = refundUpi,
                onValueChange = { refundUpi = it.take(120) },
                label = { Text("UPI ID / Bank Account for Deposit Refund") },
                placeholder = { Text("e.g. yourname@okhdfcbank") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = reasonDetails,
                onValueChange = { reasonDetails = it.take(500) },
                label = { Text("Additional Remarks (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RefundLine("Deposit on File", TenantFormatters.formatInr(securityDeposit), MaterialTheme.colorScheme.onSurface)
                    RefundLine("Pending Dues", "- ${TenantFormatters.formatInr(pendingDues)}", if (pendingDues > 0) HoHoRed else HoHoGreen)
                    RefundLine("Est. Refundable Amount", TenantFormatters.formatInr(estimatedRefund), HoHoGreen, bold = true)
                }
            }

            validationError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val days = TenantFormatters.daysBetweenIso(TenantFormatters.todayIsoDate(), moveOutDate)
                    when {
                        !Regex("""\d{4}-\d{2}-\d{2}""").matches(moveOutDate.trim()) -> {
                            validationError = "Please enter date as YYYY-MM-DD."
                        }
                        days < 1 -> {
                            validationError = "Move-out date must be in the future."
                        }
                        days > 180 -> {
                            validationError = "Move-out date must be within 180 days."
                        }
                        else -> {
                            validationError = null
                            onSubmit(
                                moveOutDate.trim(),
                                days.toLong(),
                                selectedReason,
                                reasonDetails,
                                refundUpi,
                                securityDeposit,
                                pendingDues
                            ) {}
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_notice_button")
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isBusy) "Submitting..." else "Submit Notice Request")
            }
        }
    }
}

@Composable
private fun ChecklistRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RefundLine(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun PastNoticeRow(notice: NoticePeriodRequest) {
    val status = NoticeStatus.fromRaw(notice.status)
    val (bg, fg) = if (status == NoticeStatus.COMPLETED) {
        HoHoGreenContainer to HoHoOnGreenContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${notice.requestNumber} • Move-out ${TenantFormatters.formatPrettyDate(notice.moveOutDate)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${NoticeReason.fromRaw(notice.reasonCategory).label} • ${notice.noticeDays} days",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(text = status.label, containerColor = bg, contentColor = fg)
        }
    }
}
