package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.SharingType
import com.example.data.TenantFormatters
import com.example.data.TenantProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileBottomSheet(
    userEmail: String,
    userDisplayName: String,
    profile: TenantProfile?,
    hasSubmittedOnboarding: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onSaveProfile: (
        fullName: String,
        email: String,
        phone: String,
        propertyName: String,
        roomNumber: String,
        bedLabel: String,
        sharingType: SharingType,
        monthlyRent: Long,
        securityDeposit: Long,
        rentDueDay: Long,
        noticePeriodDays: Long,
        moveInDate: String,
        isUpdate: Boolean
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember(profile) {
        mutableStateOf(profile?.fullName?.ifBlank { userDisplayName } ?: userDisplayName)
    }
    var phone by remember(profile) { mutableStateOf(profile?.phone ?: "") }
    var propertyName by remember(profile) {
        mutableStateOf(profile?.propertyName?.ifBlank { "HoHo PG Home Hostel" } ?: "HoHo PG Home Hostel")
    }
    var roomNumber by remember(profile) { mutableStateOf(profile?.roomNumber ?: "") }
    var bedLabel by remember(profile) { mutableStateOf(profile?.bedLabel ?: "") }
    var sharingType by remember(profile) {
        mutableStateOf(SharingType.fromRaw(profile?.sharingType ?: SharingType.DOUBLE.name))
    }
    var monthlyRentText by remember(profile) {
        mutableStateOf(if ((profile?.monthlyRent ?: 0L) > 0L) profile!!.monthlyRent.toString() else "")
    }
    var depositText by remember(profile) {
        mutableStateOf(if ((profile?.securityDeposit ?: 0L) > 0L) profile!!.securityDeposit.toString() else "")
    }
    var rentDueDayText by remember(profile) {
        mutableStateOf((profile?.rentDueDay ?: 5L).toString())
    }
    var noticeDaysText by remember(profile) {
        mutableStateOf((profile?.noticePeriodDays ?: 30L).toString())
    }
    var moveInDate by remember(profile) {
        mutableStateOf(profile?.moveInDate?.ifBlank { TenantFormatters.todayIsoDate() } ?: TenantFormatters.todayIsoDate())
    }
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
            Text(
                text = if (profile == null) "Tenant Room Check-In" else "My Room & Tenancy Profile",
                style = MaterialTheme.typography.titleLarge
            )
            if (userEmail.isNotBlank()) {
                Text(
                    text = "Signed in as $userEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it.take(100) },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(20) },
                label = { Text("Mobile Number (optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = propertyName,
                onValueChange = { propertyName = it.take(100) },
                label = { Text("PG / Hostel Name & Block") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = roomNumber,
                    onValueChange = { roomNumber = it.take(30) },
                    label = { Text("Room No.") },
                    placeholder = { Text("e.g. 204") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bedLabel,
                    onValueChange = { bedLabel = it.take(30) },
                    label = { Text("Bed Label") },
                    placeholder = { Text("e.g. Bed B") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Room Sharing Type",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                SharingType.entries.forEach { type ->
                    FilterChip(
                        selected = sharingType == type,
                        onClick = { sharingType = type },
                        label = { Text(type.label) }
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = monthlyRentText,
                    onValueChange = { monthlyRentText = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("Monthly Rent (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = depositText,
                    onValueChange = { depositText = it.filter { c -> c.isDigit() }.take(7) },
                    label = { Text("Deposit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = rentDueDayText,
                    onValueChange = { rentDueDayText = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Due Day (1–28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = noticeDaysText,
                    onValueChange = { noticeDaysText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Notice Days") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = moveInDate,
                onValueChange = { moveInDate = it.take(30) },
                label = { Text("Move-In Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            errorMsg?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val rent = monthlyRentText.toLongOrNull() ?: 0L
                    val dep = depositText.toLongOrNull() ?: 0L
                    val dueDay = rentDueDayText.toLongOrNull() ?: 5L
                    val nDays = noticeDaysText.toLongOrNull() ?: 30L
                    when {
                        fullName.isBlank() -> errorMsg = "Please enter your name."
                        propertyName.isBlank() -> errorMsg = "Please enter your PG / Hostel name."
                        roomNumber.isBlank() -> errorMsg = "Please enter your room number."
                        dueDay !in 1L..28L -> errorMsg = "Rent due day must be between 1 and 28."
                        nDays !in 0L..180L -> errorMsg = "Notice period must be 0–180 days."
                        else -> {
                            errorMsg = null
                            onSaveProfile(
                                fullName,
                                userEmail,
                                phone,
                                propertyName,
                                roomNumber,
                                bedLabel,
                                sharingType,
                                rent,
                                dep,
                                dueDay,
                                nDays,
                                moveInDate,
                                profile != null
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_profile_button")
            ) {
                Text(if (isBusy) "Saving..." else "Save Room Profile")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            FilledTonalButton(
                onClick = onOpenOnboarding,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("profile_onboarding_button")
            ) {
                Icon(
                    imageVector = if (hasSubmittedOnboarding) Icons.Rounded.AssignmentTurnedIn else Icons.Rounded.Assignment,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (hasSubmittedOnboarding) "View Onboarding Application" else "Fill Onboarding Form"
                )
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}
