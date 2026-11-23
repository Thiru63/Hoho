package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContactEmergency
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EmergencyRelation
import com.example.data.FoodPreference
import com.example.data.IdProofType
import com.example.data.OnboardingApplication
import com.example.data.OnboardingStatus
import com.example.data.SharingType
import com.example.data.TenantFormatters
import com.example.data.TenantProfile
import com.example.ui.UiState
import com.example.ui.theme.HoHoBlue
import com.example.ui.theme.HoHoGreen
import com.example.ui.theme.HoHoGreenContainer
import com.example.ui.theme.HoHoOnGreenContainer
import com.example.ui.theme.HoHoOrange
import com.example.ui.theme.HoHoOrangeLight
import com.example.ui.theme.HoHoRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    userEmail: String,
    userDisplayName: String,
    profile: TenantProfile?,
    onboardingState: UiState<List<OnboardingApplication>>,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSubmitApplication: (
        fullName: String,
        email: String,
        phone: String,
        dateOfBirth: String,
        occupationOrCollege: String,
        idProofType: IdProofType,
        idProofNumber: String,
        emergencyContactName: String,
        emergencyRelation: EmergencyRelation,
        emergencyContactPhone: String,
        permanentAddress: String,
        propertyName: String,
        sharingType: SharingType,
        preferredRoom: String,
        moveInDate: String,
        foodPreference: FoodPreference,
        monthlyRent: Long,
        securityDeposit: Long,
        agreedToHouseRules: Boolean,
        syncToProfile: Boolean,
        onSuccess: (String) -> Unit
    ) -> Unit,
    onUpdateApplication: (
        applicationId: String,
        fullName: String,
        email: String,
        phone: String,
        dateOfBirth: String,
        occupationOrCollege: String,
        idProofType: IdProofType,
        idProofNumber: String,
        emergencyContactName: String,
        emergencyRelation: EmergencyRelation,
        emergencyContactPhone: String,
        permanentAddress: String,
        propertyName: String,
        sharingType: SharingType,
        preferredRoom: String,
        moveInDate: String,
        foodPreference: FoodPreference,
        monthlyRent: Long,
        securityDeposit: Long,
        onSuccess: () -> Unit
    ) -> Unit,
    onWithdrawApplication: (String, () -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)

    val applications = (onboardingState as? UiState.Success)?.data.orEmpty()
    val activeApplication = applications.firstOrNull {
        OnboardingStatus.fromRaw(it.status) == OnboardingStatus.SUBMITTED
    }
    val pastApplications = applications.filter {
        OnboardingStatus.fromRaw(it.status) != OnboardingStatus.SUBMITTED
    }

    var isEditingExisting by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.onboarding_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isEditingExisting) isEditingExisting = false else onBack()
                        },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_onboarding_back)
                        )
                    }
                },
                actions = {
                    HoHoLogoBadge(
                        logoHeight = 22.dp,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (onboardingState) {
                is UiState.Loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(modifier = Modifier.padding(20.dp)) {
                        ErrorBannerCard(message = onboardingState.message)
                    }
                }

                is UiState.Success -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (activeApplication != null && !isEditingExisting) {
                            SubmittedApplicationSummary(
                                application = activeApplication,
                                isBusy = isBusy,
                                onEditClick = { isEditingExisting = true },
                                onWithdrawClick = { showWithdrawDialog = true },
                                onBackToDashboard = onBack
                            )
                        } else {
                            OnboardingFormWizard(
                                existingApplication = if (isEditingExisting) activeApplication else null,
                                userEmail = userEmail,
                                userDisplayName = userDisplayName,
                                profile = profile,
                                isBusy = isBusy,
                                onCancelEdit = if (isEditingExisting) {
                                    { isEditingExisting = false }
                                } else null,
                                onSubmitNew = { form ->
                                    onSubmitApplication(
                                        form.fullName,
                                        form.email,
                                        form.phone,
                                        form.dateOfBirth,
                                        form.occupationOrCollege,
                                        form.idProofType,
                                        form.idProofNumber,
                                        form.emergencyContactName,
                                        form.emergencyRelation,
                                        form.emergencyContactPhone,
                                        form.permanentAddress,
                                        form.propertyName,
                                        form.sharingType,
                                        form.preferredRoom,
                                        form.moveInDate,
                                        form.foodPreference,
                                        form.monthlyRent,
                                        form.securityDeposit,
                                        form.agreedToHouseRules,
                                        form.syncToProfile
                                    ) {
                                        isEditingExisting = false
                                    }
                                },
                                onSaveEdit = { appId, form ->
                                    onUpdateApplication(
                                        appId,
                                        form.fullName,
                                        form.email,
                                        form.phone,
                                        form.dateOfBirth,
                                        form.occupationOrCollege,
                                        form.idProofType,
                                        form.idProofNumber,
                                        form.emergencyContactName,
                                        form.emergencyRelation,
                                        form.emergencyContactPhone,
                                        form.permanentAddress,
                                        form.propertyName,
                                        form.sharingType,
                                        form.preferredRoom,
                                        form.moveInDate,
                                        form.foodPreference,
                                        form.monthlyRent,
                                        form.securityDeposit
                                    ) {
                                        isEditingExisting = false
                                    }
                                }
                            )
                        }

                        if (pastApplications.isNotEmpty() && !isEditingExisting) {
                            SectionHeader(title = "Previous Applications")
                            pastApplications.forEach { past ->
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
                                                text = "${past.applicationNumber} • ${past.propertyName}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "${SharingType.fromRaw(past.sharingType).label} • Move-in ${TenantFormatters.formatPrettyDate(past.moveInDate)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusPill(
                                            text = OnboardingStatus.fromRaw(past.status).label,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }

    if (showWithdrawDialog && activeApplication != null) {
        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            title = { Text("Withdraw Onboarding Application?") },
            text = {
                Text("Withdraw application ${activeApplication.applicationNumber}? You can submit a fresh onboarding form anytime afterward.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onWithdrawApplication(activeApplication.id) {
                            showWithdrawDialog = false
                            isEditingExisting = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HoHoRed)
                ) {
                    Text("Withdraw")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWithdrawDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private data class OnboardingFormInput(
    val fullName: String,
    val email: String,
    val phone: String,
    val dateOfBirth: String,
    val occupationOrCollege: String,
    val idProofType: IdProofType,
    val idProofNumber: String,
    val emergencyContactName: String,
    val emergencyRelation: EmergencyRelation,
    val emergencyContactPhone: String,
    val permanentAddress: String,
    val propertyName: String,
    val sharingType: SharingType,
    val preferredRoom: String,
    val moveInDate: String,
    val foodPreference: FoodPreference,
    val monthlyRent: Long,
    val securityDeposit: Long,
    val agreedToHouseRules: Boolean,
    val syncToProfile: Boolean
)

@Composable
private fun OnboardingFormWizard(
    existingApplication: OnboardingApplication?,
    userEmail: String,
    userDisplayName: String,
    profile: TenantProfile?,
    isBusy: Boolean,
    onCancelEdit: (() -> Unit)?,
    onSubmitNew: (OnboardingFormInput) -> Unit,
    onSaveEdit: (String, OnboardingFormInput) -> Unit
) {
    var currentStep by remember { mutableIntStateOf(0) }

    // Step 1: Personal & KYC
    var fullName by remember(existingApplication) {
        mutableStateOf(
            existingApplication?.fullName
                ?: profile?.fullName?.ifBlank { userDisplayName }
                ?: userDisplayName
        )
    }
    var phone by remember(existingApplication) {
        mutableStateOf(existingApplication?.phone ?: profile?.phone.orEmpty())
    }
    var dateOfBirth by remember(existingApplication) {
        mutableStateOf(existingApplication?.dateOfBirth.orEmpty())
    }
    var occupation by remember(existingApplication) {
        mutableStateOf(existingApplication?.occupationOrCollege.orEmpty())
    }
    var idProofType by remember(existingApplication) {
        mutableStateOf(
            IdProofType.fromRaw(existingApplication?.idProofType ?: IdProofType.AADHAAR.name)
        )
    }
    var idProofNumber by remember(existingApplication) {
        mutableStateOf(existingApplication?.idProofNumber.orEmpty())
    }

    // Step 2: Emergency Contact & Address
    var emergencyName by remember(existingApplication) {
        mutableStateOf(existingApplication?.emergencyContactName.orEmpty())
    }
    var emergencyRelation by remember(existingApplication) {
        mutableStateOf(
            EmergencyRelation.fromRaw(existingApplication?.emergencyRelation ?: EmergencyRelation.PARENT.name)
        )
    }
    var emergencyPhone by remember(existingApplication) {
        mutableStateOf(existingApplication?.emergencyContactPhone.orEmpty())
    }
    var permanentAddress by remember(existingApplication) {
        mutableStateOf(existingApplication?.permanentAddress.orEmpty())
    }

    // Step 3: Room Preference & Stay Agreement
    var propertyName by remember(existingApplication) {
        mutableStateOf(
            existingApplication?.propertyName
                ?: profile?.propertyName?.ifBlank { "HoHo PG Home Hostel" }
                ?: "HoHo PG Home Hostel"
        )
    }
    var sharingType by remember(existingApplication) {
        mutableStateOf(
            SharingType.fromRaw(
                existingApplication?.sharingType ?: profile?.sharingType ?: SharingType.DOUBLE.name
            )
        )
    }
    var preferredRoom by remember(existingApplication) {
        mutableStateOf(
            existingApplication?.preferredRoom
                ?: profile?.roomNumber.orEmpty()
        )
    }
    var moveInDate by remember(existingApplication) {
        mutableStateOf(
            existingApplication?.moveInDate?.ifBlank { TenantFormatters.todayIsoDate() }
                ?: profile?.moveInDate?.ifBlank { TenantFormatters.todayIsoDate() }
                ?: TenantFormatters.todayIsoDate()
        )
    }
    var foodPreference by remember(existingApplication) {
        mutableStateOf(
            FoodPreference.fromRaw(existingApplication?.foodPreference ?: FoodPreference.VEG.name)
        )
    }
    var monthlyRentText by remember(existingApplication) {
        val initialRent = existingApplication?.monthlyRent ?: profile?.monthlyRent ?: 0L
        mutableStateOf(if (initialRent > 0L) initialRent.toString() else "")
    }
    var depositText by remember(existingApplication) {
        val initialDep = existingApplication?.securityDeposit ?: profile?.securityDeposit ?: 0L
        mutableStateOf(if (initialDep > 0L) initialDep.toString() else "")
    }
    var agreedToHouseRules by remember(existingApplication) {
        mutableStateOf(existingApplication?.agreedToHouseRules ?: false)
    }
    var syncToProfile by remember { mutableStateOf(true) }

    var validationError by remember { mutableStateOf<String?>(null) }

    val stepTitles = listOf("Personal & KYC", "Emergency & Address", "Room & Consent")

    // Step Header & Progress Bar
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
                Text(
                    text = "Step ${currentStep + 1} of 3 • ${stepTitles[currentStep]}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(
                    text = if (existingApplication != null) "EDITING" else "NEW RESIDENT",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (currentStep + 1) / 3f },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
            )
        }
    }

    // Step Content Card
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        AnimatedContent(
            targetState = currentStep,
            label = "onboarding_step_content"
        ) { step ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    0 -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = HoHoOrange,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Personal & KYC Details", style = MaterialTheme.typography.titleMedium)
                        }

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it.take(100) },
                            label = { Text("Full Legal Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.take(20) },
                            label = { Text("Mobile Number *") },
                            placeholder = { Text("e.g. +91 9876543210") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = dateOfBirth,
                            onValueChange = { dateOfBirth = it.take(30) },
                            label = { Text("Date of Birth (YYYY-MM-DD, optional)") },
                            placeholder = { Text("e.g. 2001-08-15") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = occupation,
                            onValueChange = { occupation = it.take(120) },
                            label = { Text("Occupation / Company or College *") },
                            placeholder = { Text("e.g. B.Tech Student or Software Engineer") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Government / Institutional ID Proof",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            IdProofType.entries.forEach { idType ->
                                FilterChip(
                                    selected = idProofType == idType,
                                    onClick = { idProofType = idType },
                                    label = { Text(idType.label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = idProofNumber,
                            onValueChange = { idProofNumber = it.take(40) },
                            label = { Text("${idProofType.label} Number (or last 4 digits) *") },
                            placeholder = { Text("e.g. XXXX-XXXX-4321") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    1 -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ContactEmergency,
                                contentDescription = null,
                                tint = HoHoBlue,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Emergency Contact & Address", style = MaterialTheme.typography.titleMedium)
                        }

                        OutlinedTextField(
                            value = emergencyName,
                            onValueChange = { emergencyName = it.take(100) },
                            label = { Text("Guardian / Emergency Contact Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Relationship",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            EmergencyRelation.entries.forEach { rel ->
                                FilterChip(
                                    selected = emergencyRelation == rel,
                                    onClick = { emergencyRelation = rel },
                                    label = { Text(rel.label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = emergencyPhone,
                            onValueChange = { emergencyPhone = it.take(20) },
                            label = { Text("Emergency Contact Phone *") },
                            placeholder = { Text("e.g. +91 9811122233") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = permanentAddress,
                            onValueChange = { permanentAddress = it.take(250) },
                            label = { Text("Permanent Home Address *") },
                            placeholder = { Text("House No., Street, City, State & PIN") },
                            minLines = 3,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bed,
                                contentDescription = null,
                                tint = HoHoGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Room Preference & House Rules", style = MaterialTheme.typography.titleMedium)
                        }

                        OutlinedTextField(
                            value = propertyName,
                            onValueChange = { propertyName = it.take(100) },
                            label = { Text("HoHo PG / Hostel Branch *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Room Sharing Preference",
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
                                value = preferredRoom,
                                onValueChange = { preferredRoom = it.take(40) },
                                label = { Text("Room / Bed (opt)") },
                                placeholder = { Text("e.g. 204") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = moveInDate,
                                onValueChange = { moveInDate = it.take(30) },
                                label = { Text("Move-In Date *") },
                                placeholder = { Text("YYYY-MM-DD") },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                        }

                        Text(
                            text = "Mess / Food Preference",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            FoodPreference.entries.forEach { food ->
                                FilterChip(
                                    selected = foodPreference == food,
                                    onClick = { foodPreference = food },
                                    label = { Text(food.label) }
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

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // House Rules Consent
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { agreedToHouseRules = !agreedToHouseRules }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Checkbox(
                                    checked = agreedToHouseRules,
                                    onCheckedChange = { agreedToHouseRules = it },
                                    modifier = Modifier.testTag("house_rules_checkbox")
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "I confirm my details are accurate and agree to HoHo PG Home Hostel rules, visitor timings, and notice period policy.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (existingApplication == null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { syncToProfile = !syncToProfile }
                                    .padding(vertical = 2.dp)
                            ) {
                                Checkbox(
                                    checked = syncToProfile,
                                    onCheckedChange = { syncToProfile = it }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sync room, rent & deposit to my dashboard profile",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                validationError?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    // Navigation / Submit Buttons
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (currentStep > 0) {
            OutlinedButton(
                onClick = {
                    validationError = null
                    currentStep -= 1
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Previous")
            }
        } else if (onCancelEdit != null) {
            OutlinedButton(
                onClick = onCancelEdit,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text("Cancel")
            }
        }

        Button(
            onClick = {
                when (currentStep) {
                    0 -> {
                        when {
                            fullName.trim().length < 2 -> validationError = "Please enter your full name."
                            phone.trim().length < 7 -> validationError = "Please enter a valid mobile number."
                            occupation.trim().length < 2 -> validationError = "Please enter your company or college."
                            idProofNumber.trim().length < 4 -> validationError = "Please enter your ID proof number (min 4 chars)."
                            else -> {
                                validationError = null
                                currentStep = 1
                            }
                        }
                    }

                    1 -> {
                        when {
                            emergencyName.trim().length < 2 -> validationError = "Please enter an emergency contact name."
                            emergencyPhone.trim().length < 7 -> validationError = "Please enter a valid emergency contact phone."
                            permanentAddress.trim().length < 5 -> validationError = "Please enter your permanent home address."
                            else -> {
                                validationError = null
                                currentStep = 2
                            }
                        }
                    }

                    else -> {
                        val rent = monthlyRentText.toLongOrNull() ?: 0L
                        val deposit = depositText.toLongOrNull() ?: 0L
                        when {
                            propertyName.trim().isEmpty() -> validationError = "Please enter the HoHo PG branch name."
                            moveInDate.trim().isEmpty() -> validationError = "Please enter your planned move-in date."
                            !agreedToHouseRules -> validationError = "Please agree to HoHo PG house rules to submit."
                            else -> {
                                validationError = null
                                val form = OnboardingFormInput(
                                    fullName = fullName,
                                    email = userEmail,
                                    phone = phone,
                                    dateOfBirth = dateOfBirth,
                                    occupationOrCollege = occupation,
                                    idProofType = idProofType,
                                    idProofNumber = idProofNumber,
                                    emergencyContactName = emergencyName,
                                    emergencyRelation = emergencyRelation,
                                    emergencyContactPhone = emergencyPhone,
                                    permanentAddress = permanentAddress,
                                    propertyName = propertyName,
                                    sharingType = sharingType,
                                    preferredRoom = preferredRoom,
                                    moveInDate = moveInDate,
                                    foodPreference = foodPreference,
                                    monthlyRent = rent,
                                    securityDeposit = deposit,
                                    agreedToHouseRules = agreedToHouseRules,
                                    syncToProfile = syncToProfile
                                )
                                if (existingApplication != null) {
                                    onSaveEdit(existingApplication.id, form)
                                } else {
                                    onSubmitNew(form)
                                }
                            }
                        }
                    }
                }
            },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (currentStep == 2) HoHoGreen else MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ),
            modifier = Modifier
                .weight(1.4f)
                .height(52.dp)
                .testTag(if (currentStep == 2) "submit_onboarding_button" else "onboarding_next_button")
        ) {
            if (currentStep < 2) {
                Text("Continue")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            } else {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    when {
                        isBusy -> "Submitting..."
                        existingApplication != null -> "Save Changes"
                        else -> "Submit Application"
                    }
                )
            }
        }
    }
}

@Composable
private fun SubmittedApplicationSummary(
    application: OnboardingApplication,
    isBusy: Boolean,
    onEditClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onBackToDashboard: () -> Unit
) {
    val context = LocalContext.current

    // Celebratory Status Banner
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(HoHoGreen, Color(0xFF39B531))))
            .padding(20.dp)
            .testTag("onboarding_submitted_card")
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
                        text = application.applicationNumber,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                StatusPill(
                    text = "SUBMITTED",
                    containerColor = Color.White,
                    contentColor = HoHoGreen
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AssignmentTurnedIn,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Onboarding Form Submitted",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Submitted on ${TenantFormatters.formatTimestamp(application.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }

    // Application Details Card
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Resident & KYC Details", style = MaterialTheme.typography.titleSmall, color = HoHoOrange)
            SummaryFieldRow("Applicant", application.fullName)
            SummaryFieldRow("Mobile", application.phone)
            if (application.dateOfBirth.isNotBlank()) {
                SummaryFieldRow("Date of Birth", TenantFormatters.formatPrettyDate(application.dateOfBirth))
            }
            SummaryFieldRow("Occupation / College", application.occupationOrCollege)
            SummaryFieldRow(
                IdProofType.fromRaw(application.idProofType).label,
                application.idProofNumber
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("Emergency Contact & Address", style = MaterialTheme.typography.titleSmall, color = HoHoBlue)
            SummaryFieldRow(
                "Guardian (${EmergencyRelation.fromRaw(application.emergencyRelation).label})",
                application.emergencyContactName
            )
            SummaryFieldRow("Guardian Phone", application.emergencyContactPhone)
            SummaryFieldRow("Permanent Address", application.permanentAddress)

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("Room & Stay Details", style = MaterialTheme.typography.titleSmall, color = HoHoGreen)
            SummaryFieldRow("PG / Hostel", application.propertyName)
            SummaryFieldRow(
                "Room Preference",
                buildString {
                    append(SharingType.fromRaw(application.sharingType).label)
                    if (application.preferredRoom.isNotBlank()) {
                        append(" • ")
                        append(application.preferredRoom)
                    }
                }
            )
            SummaryFieldRow("Move-In Date", TenantFormatters.formatPrettyDate(application.moveInDate))
            SummaryFieldRow("Food Preference", FoodPreference.fromRaw(application.foodPreference).label)
            if (application.monthlyRent > 0L) {
                SummaryFieldRow("Monthly Rent", TenantFormatters.formatInr(application.monthlyRent))
            }
            if (application.securityDeposit > 0L) {
                SummaryFieldRow("Security Deposit", TenantFormatters.formatInr(application.securityDeposit))
            }
        }
    }

    // Actions: Share, Edit, Withdraw
    Button(
        onClick = {
            val summaryText = buildString {
                appendLine("HoHo PG Home Hostel — Tenant Onboarding Application")
                appendLine("Application No: ${application.applicationNumber}")
                appendLine("Name: ${application.fullName}")
                appendLine("Phone: ${application.phone}")
                appendLine("Occupation/College: ${application.occupationOrCollege}")
                appendLine("ID Proof: ${IdProofType.fromRaw(application.idProofType).label} (${application.idProofNumber})")
                appendLine("Emergency Contact: ${application.emergencyContactName} (${EmergencyRelation.fromRaw(application.emergencyRelation).label}) - ${application.emergencyContactPhone}")
                appendLine("Permanent Address: ${application.permanentAddress}")
                appendLine("Property: ${application.propertyName}")
                appendLine("Sharing: ${SharingType.fromRaw(application.sharingType).label}")
                if (application.preferredRoom.isNotBlank()) appendLine("Room: ${application.preferredRoom}")
                appendLine("Move-In Date: ${TenantFormatters.formatPrettyDate(application.moveInDate)}")
                appendLine("Food Preference: ${FoodPreference.fromRaw(application.foodPreference).label}")
                if (application.monthlyRent > 0L) appendLine("Monthly Rent: ${TenantFormatters.formatInr(application.monthlyRent)}")
                if (application.securityDeposit > 0L) appendLine("Security Deposit: ${TenantFormatters.formatInr(application.securityDeposit)}")
            }
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "HoHo PG Onboarding ${application.applicationNumber}")
                putExtra(Intent.EXTRA_TEXT, summaryText)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Onboarding Application"))
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("share_onboarding_button")
    ) {
        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Share Application Summary")
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedButton(
            onClick = onEditClick,
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("edit_onboarding_button")
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Edit Form")
        }
        OutlinedButton(
            onClick = onWithdrawClick,
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("withdraw_onboarding_button")
        ) {
            Text("Withdraw")
        }
    }

    TextButton(
        onClick = onBackToDashboard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Return to Dashboard")
    }
}

@Composable
private fun SummaryFieldRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.55f)
        )
    }
}
