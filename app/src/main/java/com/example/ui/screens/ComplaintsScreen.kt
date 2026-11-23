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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ComplaintCategory
import com.example.data.ComplaintPriority
import com.example.data.ComplaintStatus
import com.example.data.TenantComplaint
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
import com.example.ui.theme.HoHoPink
import com.example.ui.theme.HoHoPinkContainer
import com.example.ui.theme.HoHoRed
import com.example.ui.theme.HoHoRedContainer

private enum class ComplaintFilter(val label: String) {
    ALL("All"),
    ACTIVE("Open"),
    CLOSED("Resolved / Closed")
}

private val VISIT_SLOTS = listOf(
    "Morning 9AM-12PM",
    "Afternoon 12PM-4PM",
    "Evening 4PM-8PM",
    "Anytime"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplaintsScreen(
    profile: TenantProfile?,
    complaintsState: UiState<List<TenantComplaint>>,
    isBusy: Boolean,
    openRaiseSheetInitially: Boolean,
    onRaiseSheetConsumed: () -> Unit,
    onRaiseComplaint: (ComplaintCategory, ComplaintPriority, String, String, String, String, () -> Unit) -> Unit,
    onUpdateFollowUp: (String, ComplaintPriority, String, String, () -> Unit) -> Unit,
    onResolveOrWithdraw: (String, ComplaintStatus, String?, () -> Unit) -> Unit
) {
    var filter by remember { mutableStateOf(ComplaintFilter.ALL) }
    var showRaiseSheet by remember { mutableStateOf(openRaiseSheetInitially) }
    var selectedComplaint by remember { mutableStateOf<TenantComplaint?>(null) }

    if (openRaiseSheetInitially) {
        showRaiseSheet = true
        onRaiseSheetConsumed()
    }

    val allComplaints = (complaintsState as? UiState.Success)?.data.orEmpty()
    val openCount = allComplaints.count {
        val s = ComplaintStatus.fromRaw(it.status)
        s == ComplaintStatus.OPEN || s == ComplaintStatus.IN_PROGRESS
    }
    val resolvedCount = allComplaints.count {
        ComplaintStatus.fromRaw(it.status) == ComplaintStatus.RESOLVED
    }

    val filtered = remember(allComplaints, filter) {
        when (filter) {
            ComplaintFilter.ALL -> allComplaints
            ComplaintFilter.ACTIVE -> allComplaints.filter {
                val s = ComplaintStatus.fromRaw(it.status)
                s == ComplaintStatus.OPEN || s == ComplaintStatus.IN_PROGRESS
            }
            ComplaintFilter.CLOSED -> allComplaints.filter {
                val s = ComplaintStatus.fromRaw(it.status)
                s == ComplaintStatus.RESOLVED || s == ComplaintStatus.WITHDRAWN
            }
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
                            text = "Maintenance & Complaints",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Raise room, Wi-Fi, plumbing, or hostel complaints & track resolution",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Stats strip
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ComplaintStatBox("Open", openCount.toString(), HoHoOrange, Modifier.weight(1f))
                        ComplaintStatBox("Resolved", resolvedCount.toString(), HoHoGreen, Modifier.weight(1f))
                        ComplaintStatBox("Total", allComplaints.size.toString(), HoHoBlue, Modifier.weight(1f))
                    }
                }

                // Filter chips
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        ComplaintFilter.entries.forEach { itemFilter ->
                            FilterChip(
                                selected = filter == itemFilter,
                                onClick = { filter = itemFilter },
                                label = { Text(itemFilter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                when (complaintsState) {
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
                        item { ErrorBannerCard(message = complaintsState.message) }
                    }

                    is UiState.Success -> {
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Build,
                                    title = "No Complaints Here",
                                    description = "Facing a leaky tap, slow Wi-Fi, or AC issue? Raise a ticket and choose your preferred visit slot.",
                                    actionLabel = "Raise Complaint",
                                    onActionClick = { showRaiseSheet = true }
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { complaint ->
                                ComplaintCard(
                                    complaint = complaint,
                                    onClick = { selectedComplaint = complaint }
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showRaiseSheet = true },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(id = R.string.cd_raise_complaint)
                )
            },
            text = { Text("Raise Ticket") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("raise_complaint_fab")
        )
    }

    if (showRaiseSheet) {
        RaiseComplaintBottomSheet(
            profile = profile,
            isBusy = isBusy,
            onDismiss = { showRaiseSheet = false },
            onSubmit = { category, priority, title, desc, location, slot ->
                onRaiseComplaint(category, priority, title, desc, location, slot) {
                    showRaiseSheet = false
                }
            }
        )
    }

    selectedComplaint?.let { current ->
        ComplaintDetailBottomSheet(
            complaint = current,
            isBusy = isBusy,
            onDismiss = { selectedComplaint = null },
            onSaveFollowUp = { priority, slot, note ->
                onUpdateFollowUp(current.id, priority, slot, note) {
                    selectedComplaint = null
                }
            },
            onResolveOrWithdraw = { status, note ->
                onResolveOrWithdraw(current.id, status, note) {
                    selectedComplaint = null
                }
            }
        )
    }
}

@Composable
private fun ComplaintStatBox(
    label: String,
    count: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(
                text = count,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ComplaintCard(
    complaint: TenantComplaint,
    onClick: () -> Unit
) {
    val category = ComplaintCategory.fromRaw(complaint.category)
    val priority = ComplaintPriority.fromRaw(complaint.priority)
    val status = ComplaintStatus.fromRaw(complaint.status)

    val (icon, tint, bg) = complaintCategoryVisuals(category)
    val (statusBg, statusFg) = when (status) {
        ComplaintStatus.OPEN -> HoHoAmberContainer to Color(0xFF704200)
        ComplaintStatus.IN_PROGRESS -> HoHoBlueContainer to HoHoBlue
        ComplaintStatus.RESOLVED -> HoHoGreenContainer to HoHoOnGreenContainer
        ComplaintStatus.WITHDRAWN -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val priorityColor = when (priority) {
        ComplaintPriority.URGENT -> HoHoRed
        ComplaintPriority.HIGH -> HoHoOrange
        ComplaintPriority.MEDIUM -> HoHoBlue
        ComplaintPriority.LOW -> HoHoGreen
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("complaint_card_${complaint.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = category.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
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
                        text = "${complaint.ticketNumber} • ${category.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = status.label, containerColor = statusBg, contentColor = statusFg)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = complaint.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${complaint.roomLocation} • ${complaint.preferredSlot}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = priority.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = priorityColor
                )
            }
        }
    }
}

private fun complaintCategoryVisuals(category: ComplaintCategory): Triple<ImageVector, Color, Color> =
    when (category) {
        ComplaintCategory.PLUMBING -> Triple(Icons.Rounded.Plumbing, HoHoBlue, HoHoBlueContainer)
        ComplaintCategory.ELECTRICAL -> Triple(Icons.Rounded.Bolt, HoHoAmber, HoHoAmberContainer)
        ComplaintCategory.WIFI -> Triple(Icons.Rounded.Wifi, HoHoPink, HoHoPinkContainer)
        ComplaintCategory.CLEANING -> Triple(Icons.Rounded.CleaningServices, HoHoGreen, HoHoGreenContainer)
        ComplaintCategory.FOOD -> Triple(Icons.Rounded.Restaurant, HoHoOrange, HoHoOrangeContainer)
        ComplaintCategory.SECURITY -> Triple(Icons.Rounded.Security, HoHoRed, HoHoRedContainer)
        ComplaintCategory.AC_APPLIANCE -> Triple(Icons.Rounded.AcUnit, HoHoBlue, HoHoBlueContainer)
        ComplaintCategory.OTHER -> Triple(Icons.Rounded.Build, HoHoOrange, HoHoOrangeContainer)
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RaiseComplaintBottomSheet(
    profile: TenantProfile?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ComplaintCategory, ComplaintPriority, String, String, String, String) -> Unit
) {
    val defaultRoom = remember(profile) {
        if (profile != null && profile.roomNumber.isNotBlank()) {
            buildString {
                append("Room ")
                append(profile.roomNumber)
                if (profile.bedLabel.isNotBlank()) {
                    append(" • ")
                    append(profile.bedLabel)
                }
            }
        } else {
            ""
        }
    }

    var category by remember { mutableStateOf(ComplaintCategory.PLUMBING) }
    var priority by remember { mutableStateOf(ComplaintPriority.MEDIUM) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var roomLocation by remember { mutableStateOf(defaultRoom) }
    var preferredSlot by remember { mutableStateOf(VISIT_SLOTS.first()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
            Text("Raise a Complaint", style = MaterialTheme.typography.titleLarge)

            Text(
                "Issue Category",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                ComplaintCategory.entries.forEach { cat ->
                    val (icon, _, _) = complaintCategoryVisuals(cat)
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(cat.label) }
                    )
                }
            }

            Text(
                "Priority Level",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ComplaintPriority.entries.forEach { prio ->
                    FilterChip(
                        selected = priority == prio,
                        onClick = { priority = prio },
                        label = { Text(prio.label) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text("Issue Subject") },
                placeholder = { Text("e.g. Bathroom tap leaking") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(1000) },
                label = { Text("Describe the problem") },
                placeholder = { Text("Add helpful details so maintenance can fix it faster") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = roomLocation,
                onValueChange = { roomLocation = it.take(60) },
                label = { Text("Room / Area Location") },
                placeholder = { Text("e.g. Room 204 • Attached Bathroom") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "Preferred Technician Visit Slot",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                VISIT_SLOTS.forEach { slot ->
                    FilterChip(
                        selected = preferredSlot == slot,
                        onClick = { preferredSlot = slot },
                        label = { Text(slot) }
                    )
                }
            }

            errorMsg?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    when {
                        title.trim().length < 3 -> errorMsg = "Subject must be at least 3 characters."
                        description.trim().length < 5 -> errorMsg = "Description must be at least 5 characters."
                        roomLocation.trim().isEmpty() -> errorMsg = "Please specify your room or area."
                        else -> {
                            errorMsg = null
                            onSubmit(category, priority, title, description, roomLocation, preferredSlot)
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_complaint_button")
            ) {
                Text(if (isBusy) "Submitting..." else "Submit Complaint Ticket")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComplaintDetailBottomSheet(
    complaint: TenantComplaint,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveFollowUp: (ComplaintPriority, String, String) -> Unit,
    onResolveOrWithdraw: (ComplaintStatus, String?) -> Unit
) {
    val status = ComplaintStatus.fromRaw(complaint.status)
    val isEditable = status == ComplaintStatus.OPEN || status == ComplaintStatus.IN_PROGRESS

    var priority by remember(complaint.id) { mutableStateOf(ComplaintPriority.fromRaw(complaint.priority)) }
    var preferredSlot by remember(complaint.id) { mutableStateOf(complaint.preferredSlot) }
    var followUp by remember(complaint.id) { mutableStateOf(complaint.tenantFollowUp) }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = complaint.ticketNumber,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(
                    text = status.label,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Text(text = complaint.title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = complaint.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Location: ${complaint.roomLocation} • Raised ${TenantFormatters.formatTimestamp(complaint.createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            if (isEditable) {
                Text("Update Priority / Visit Slot", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ComplaintPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) }
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    VISIT_SLOTS.forEach { slot ->
                        FilterChip(
                            selected = preferredSlot == slot,
                            onClick = { preferredSlot = slot },
                            label = { Text(slot) }
                        )
                    }
                }

                OutlinedTextField(
                    value = followUp,
                    onValueChange = { followUp = it.take(500) },
                    label = { Text("Tenant Follow-Up / Closing Note") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onSaveFollowUp(priority, preferredSlot, followUp) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Save Follow-Up")
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onResolveOrWithdraw(ComplaintStatus.RESOLVED, followUp) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HoHoGreen, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mark_complaint_resolved_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mark Resolved")
                    }
                    OutlinedButton(
                        onClick = { onResolveOrWithdraw(ComplaintStatus.WITHDRAWN, followUp) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Withdraw")
                    }
                }
            } else {
                if (complaint.tenantFollowUp.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Closing Note", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(complaint.tenantFollowUp, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text(
                    text = "This ticket is closed (${status.label}) and archived in your tenant history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
