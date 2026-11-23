package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ComplaintCategory
import com.example.data.ComplaintStatus
import com.example.data.DueCategory
import com.example.data.DueStatus
import com.example.data.NoticePeriodRequest
import com.example.data.NoticeStatus
import com.example.data.OnboardingApplication
import com.example.data.OnboardingStatus
import com.example.data.TenantComplaint
import com.example.data.TenantDue
import com.example.data.TenantFormatters
import com.example.data.TenantProfile
import com.example.ui.UiState
import com.example.ui.theme.HoHoAmber
import com.example.ui.theme.HoHoAmberContainer
import com.example.ui.theme.HoHoBlue
import com.example.ui.theme.HoHoGreen
import com.example.ui.theme.HoHoGreenContainer
import com.example.ui.theme.HoHoOnGreenContainer
import com.example.ui.theme.HoHoOrange
import com.example.ui.theme.HoHoOrangeLight
import com.example.ui.theme.HoHoPink

@Composable
fun HomeScreen(
    userDisplayName: String,
    profileState: UiState<TenantProfile?>,
    duesState: UiState<List<TenantDue>>,
    complaintsState: UiState<List<TenantComplaint>>,
    noticesState: UiState<List<NoticePeriodRequest>>,
    onboardingState: UiState<List<OnboardingApplication>>,
    onOpenProfile: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onNavigateDues: () -> Unit,
    onNavigateComplaints: () -> Unit,
    onNavigateNotice: () -> Unit,
    onQuickAddDue: () -> Unit,
    onQuickRaiseComplaint: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val dues = (duesState as? UiState.Success)?.data.orEmpty()
    val complaints = (complaintsState as? UiState.Success)?.data.orEmpty()
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()
    val onboardingApps = (onboardingState as? UiState.Success)?.data.orEmpty()

    val unpaidDues = dues.filter { DueStatus.fromRaw(it.status) != DueStatus.PAID }
    val totalPending = unpaidDues.sumOf { it.totalPayable }
    val totalPaid = dues
        .filter { DueStatus.fromRaw(it.status) == DueStatus.PAID }
        .sumOf { it.totalPayable }
    val nextDue = unpaidDues.minByOrNull { it.dueDate }

    val openComplaints = complaints.filter {
        val st = ComplaintStatus.fromRaw(it.status)
        st == ComplaintStatus.OPEN || st == ComplaintStatus.IN_PROGRESS
    }
    val activeNotice = notices.firstOrNull {
        NoticeStatus.fromRaw(it.status) == NoticeStatus.SUBMITTED
    }
    val activeOnboarding = onboardingApps.firstOrNull {
        OnboardingStatus.fromRaw(it.status) == OnboardingStatus.SUBMITTED
    }

    val firstName = (profile?.fullName?.takeIf { it.isNotBlank() } ?: userDisplayName)
        .substringBefore(" ")
        .ifBlank { "Resident" }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Brand Bar
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HoHoLogoBadge(logoHeight = 30.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (profile != null && profile.roomNumber.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onOpenProfile() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bed,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = buildString {
                                            append("Rm ")
                                            append(profile.roomNumber)
                                            if (profile.bedLabel.isNotBlank()) {
                                                append(" • ")
                                                append(profile.bedLabel)
                                            }
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            IconButton(
                                onClick = onOpenProfile,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = stringResource(id = R.string.cd_profile_menu),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Greeting
            item {
                Column {
                    Text(
                        text = "Hi $firstName",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (profile != null) {
                            "${profile.propertyName} • Due day ${profile.rentDueDay}th of month"
                        } else {
                            stringResource(id = R.string.brand_tagline)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // First-Time Room Setup Banner if profile not saved yet
            if (profileState is UiState.Success && profile == null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = HoHoAmberContainer,
                        border = BorderStroke(1.dp, HoHoAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(HoHoAmber.copy(alpha = 0.18f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DoorFront,
                                    contentDescription = null,
                                    tint = Color(0xFF5D3300),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Complete Room Check-In",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFF422400)
                                )
                                Text(
                                    text = "Add your room number, monthly rent & deposit for instant tracking.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF6B3E00)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onOpenProfile,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HoHoOrange,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("setup_room_button")
                            ) {
                                Text("Set Up", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Stream Errors if any
            val errorMsg = (duesState as? UiState.Error)?.message
                ?: (complaintsState as? UiState.Error)?.message
                ?: (noticesState as? UiState.Error)?.message
                ?: (onboardingState as? UiState.Error)?.message
            if (errorMsg != null) {
                item { ErrorBannerCard(message = errorMsg) }
            }

            // Rent Summary Card with 'Pay Rent' primary button
            item {
                RentSummaryCard(
                    monthlyRent = profile?.monthlyRent ?: 0L,
                    securityDeposit = profile?.securityDeposit ?: 0L,
                    rentDueDay = (profile?.rentDueDay ?: 5L).toInt(),
                    totalPending = totalPending,
                    totalPaid = totalPaid,
                    unpaidCount = unpaidDues.size,
                    nextDueDate = nextDue?.dueDate,
                    onPayRent = {
                        if (unpaidDues.isNotEmpty()) onNavigateDues() else onQuickAddDue()
                    }
                )
            }

            // Primary Dashboard Actions: 'Submit Notice' & 'New Complaint'
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DashboardActionButton(
                        icon = Icons.Rounded.CalendarMonth,
                        accent = HoHoPink,
                        label = stringResource(id = R.string.action_submit_notice),
                        statusText = if (activeNotice != null) {
                            val daysLeft = TenantFormatters.daysBetweenIso(
                                TenantFormatters.todayIsoDate(),
                                activeNotice.moveOutDate
                            ).coerceAtLeast(0)
                            "Active • ${daysLeft}d left"
                        } else {
                            "Vacate & deposit"
                        },
                        onClick = onNavigateNotice,
                        testTag = "submit_notice_button",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardActionButton(
                        icon = Icons.Rounded.Build,
                        accent = HoHoBlue,
                        label = stringResource(id = R.string.action_new_complaint),
                        statusText = if (openComplaints.isEmpty()) {
                            "Room & facility help"
                        } else {
                            "${openComplaints.size} open ticket${if (openComplaints.size > 1) "s" else ""}"
                        },
                        onClick = onQuickRaiseComplaint,
                        testTag = "new_complaint_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Tenant Onboarding Form / Application Card
            item {
                OnboardingDashboardCard(
                    activeApplication = activeOnboarding,
                    onClick = onOpenOnboarding
                )
            }

            // Active Notice Period Countdown Card (if active)
            if (activeNotice != null) {
                item {
                    ActiveNoticeSummaryCard(
                        notice = activeNotice,
                        onClick = onNavigateNotice
                    )
                }
            }

            // Active Complaints Preview
            item {
                SectionHeader(
                    title = "Maintenance Tickets",
                    actionLabel = "View all",
                    onActionClick = onNavigateComplaints
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (openComplaints.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = HoHoGreen,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No open complaints",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Everything in your room looking good? Tap New Complaint anytime to report an issue.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        openComplaints.take(2).forEach { complaint ->
                            CompactComplaintRow(
                                complaint = complaint,
                                onClick = onNavigateComplaints
                            )
                        }
                    }
                }
            }

            // Recent Paid Receipts Preview
            val recentPaid = dues.filter { DueStatus.fromRaw(it.status) == DueStatus.PAID }.take(2)
            if (recentPaid.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recent Payment Receipts",
                        actionLabel = "All dues",
                        onActionClick = onNavigateDues
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recentPaid.forEach { due ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onNavigateDues() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(HoHoGreenContainer)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ReceiptLong,
                                            contentDescription = null,
                                            tint = HoHoGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${DueCategory.fromRaw(due.category).label} • ${due.billingMonth}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = due.receiptNumber.ifBlank { "Paid" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = TenantFormatters.formatInr(due.totalPayable),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = HoHoGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun RentSummaryCard(
    monthlyRent: Long,
    securityDeposit: Long,
    rentDueDay: Int,
    totalPending: Long,
    totalPaid: Long,
    unpaidCount: Int,
    nextDueDate: String?,
    onPayRent: () -> Unit
) {
    val hasPending = totalPending > 0L
    val gradient = if (hasPending) {
        Brush.linearGradient(listOf(HoHoOrange, HoHoOrangeLight))
    } else {
        Brush.linearGradient(listOf(HoHoGreen, Color(0xFF39B531)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp)
            .testTag("rent_summary_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(id = R.string.dashboard_rent_summary),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = if (hasPending) {
                            "$unpaidCount PENDING"
                        } else {
                            "ALL PAID"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = if (hasPending) "Amount Due" else "Current Balance Due",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Text(
                        text = TenantFormatters.formatInr(totalPending),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                }

                Text(
                    text = if (hasPending && !nextDueDate.isNullOrBlank()) {
                        "Due ${TenantFormatters.formatPrettyDate(nextDueDate)}"
                    } else {
                        "Due ${rentDueDay}th / mo"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-column Rent Summary Breakdown Strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    RentSummaryStat(
                        label = "Monthly Rent",
                        value = if (monthlyRent > 0L) TenantFormatters.formatInr(monthlyRent) else "Not set",
                        modifier = Modifier.weight(1f)
                    )
                    RentSummaryStat(
                        label = "Paid Total",
                        value = TenantFormatters.formatInr(totalPaid),
                        modifier = Modifier.weight(1f)
                    )
                    RentSummaryStat(
                        label = "Deposit",
                        value = if (securityDeposit > 0L) TenantFormatters.formatInr(securityDeposit) else "Not set",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onPayRent,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = if (hasPending) HoHoOrange else HoHoGreen
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pay_rent_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.action_pay_rent),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun RentSummaryStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DashboardActionButton(
    icon: ImageVector,
    accent: Color,
    label: String,
    statusText: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActiveNoticeSummaryCard(
    notice: NoticePeriodRequest,
    onClick: () -> Unit
) {
    val daysRemaining = TenantFormatters.daysBetweenIso(
        TenantFormatters.todayIsoDate(),
        notice.moveOutDate
    ).coerceAtLeast(0)
    val progress = notice.completedChecklistCount / 4f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, HoHoPink.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("active_notice_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = HoHoPink,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Notice Period Active",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                StatusPill(
                    text = "$daysRemaining days left",
                    containerColor = HoHoPink.copy(alpha = 0.14f),
                    contentColor = HoHoPink
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Planned move-out: ${TenantFormatters.formatPrettyDate(notice.moveOutDate)} • ${notice.requestNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = HoHoPink,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Clearance checklist: ${notice.completedChecklistCount}/4 steps completed",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CompactComplaintRow(
    complaint: TenantComplaint,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HoHoAmberContainer)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = HoHoAmber,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = complaint.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${ComplaintCategory.fromRaw(complaint.category).label} • ${complaint.ticketNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                text = ComplaintStatus.fromRaw(complaint.status).label,
                containerColor = HoHoAmberContainer,
                contentColor = Color(0xFF704200)
            )
        }
    }
}

@Composable
private fun OnboardingDashboardCard(
    activeApplication: OnboardingApplication?,
    onClick: () -> Unit
) {
    if (activeApplication == null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, HoHoOrange.copy(alpha = 0.3f)),
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_onboarding_form_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(HoHoOrange.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Assignment,
                        contentDescription = stringResource(id = R.string.action_fill_onboarding),
                        tint = HoHoOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.onboarding_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Submit KYC, emergency contact, room preference & house rules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HoHoOrange
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Apply",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    } else {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, HoHoGreen.copy(alpha = 0.35f)),
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("view_onboarding_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(HoHoGreenContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AssignmentTurnedIn,
                        contentDescription = stringResource(id = R.string.action_view_onboarding),
                        tint = HoHoGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Onboarding Submitted",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            text = "SUBMITTED",
                            containerColor = HoHoGreenContainer,
                            contentColor = HoHoOnGreenContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${activeApplication.applicationNumber} • Move-in ${TenantFormatters.formatPrettyDate(activeApplication.moveInDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = stringResource(id = R.string.action_view_onboarding),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

