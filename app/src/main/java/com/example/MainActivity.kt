package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutTenant
import com.example.data.ComplaintStatus
import com.example.data.DueStatus
import com.example.data.OnboardingStatus
import com.example.data.TenantRepository
import com.example.ui.TenantViewModel
import com.example.ui.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ComplaintsScreen
import com.example.ui.screens.DuesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NoticeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileBottomSheet
import com.example.ui.theme.HoHoTenantTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HoHoTenantTheme {
                AppContent()
            }
        }
    }
}

private enum class TenantTab(
    val routeId: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    DUES("dues", R.string.nav_dues, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    COMPLAINTS("complaints", R.string.nav_complaints, Icons.Rounded.Build, Icons.Outlined.Build),
    NOTICE("notice", R.string.nav_notice, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth)
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            HoHoTenantApp(
                currentUserId = uid,
                userEmail = user.email.orEmpty(),
                userDisplayName = user.displayName.orEmpty(),
                onSignedOut = {
                    currentUser = null
                }
            )
        }
    }
}

@Composable
private fun HoHoTenantApp(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TenantViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TenantViewModel(TenantRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val duesState by viewModel.duesState.collectAsStateWithLifecycle()
    val complaintsState by viewModel.complaintsState.collectAsStateWithLifecycle()
    val noticesState by viewModel.noticesState.collectAsStateWithLifecycle()
    val onboardingState by viewModel.onboardingState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(TenantTab.HOME) }
    var showOnboardingScreen by rememberSaveable { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var openAddDueOnDuesTab by remember { mutableStateOf(false) }
    var openRaiseComplaintOnTab by remember { mutableStateOf(false) }

    // Return to Home on system back when on a secondary tab
    BackHandler(enabled = !showOnboardingScreen && currentTab != TenantTab.HOME) {
        currentTab = TenantTab.HOME
    }

    val profile = (profileState as? UiState.Success)?.data
    val dues = (duesState as? UiState.Success)?.data.orEmpty()
    val complaints = (complaintsState as? UiState.Success)?.data.orEmpty()
    val onboardingApps = (onboardingState as? UiState.Success)?.data.orEmpty()
    val hasSubmittedOnboarding = onboardingApps.any {
        OnboardingStatus.fromRaw(it.status) == OnboardingStatus.SUBMITTED
    }

    val pendingDuesCount = dues.count { DueStatus.fromRaw(it.status) != DueStatus.PAID }
    val openComplaintsCount = complaints.count {
        val st = ComplaintStatus.fromRaw(it.status)
        st == ComplaintStatus.OPEN || st == ComplaintStatus.IN_PROGRESS
    }

    if (showOnboardingScreen) {
        OnboardingScreen(
            userEmail = userEmail,
            userDisplayName = userDisplayName,
            profile = profile,
            onboardingState = onboardingState,
            isBusy = isBusy,
            snackbarHostState = snackbarHostState,
            onBack = { showOnboardingScreen = false },
            onSubmitApplication = viewModel::submitOnboardingApplication,
            onUpdateApplication = viewModel::updateOnboardingApplication,
            onWithdrawApplication = viewModel::withdrawOnboardingApplication
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        TenantTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val badgeCount = when (tab) {
                                TenantTab.DUES -> pendingDuesCount
                                TenantTab.COMPLAINTS -> openComplaintsCount
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        label = stringResource(id = tab.labelRes),
                                        badgeCount = badgeCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.routeId}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        TenantTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val badgeCount = when (tab) {
                                TenantTab.DUES -> pendingDuesCount
                                TenantTab.COMPLAINTS -> openComplaintsCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        label = stringResource(id = tab.labelRes),
                                        badgeCount = badgeCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .testTag("nav_rail_${tab.routeId}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        TenantTab.HOME -> HomeScreen(
                            userDisplayName = userDisplayName,
                            profileState = profileState,
                            duesState = duesState,
                            complaintsState = complaintsState,
                            noticesState = noticesState,
                            onboardingState = onboardingState,
                            onOpenProfile = { showProfileSheet = true },
                            onOpenOnboarding = { showOnboardingScreen = true },
                            onNavigateDues = { currentTab = TenantTab.DUES },
                            onNavigateComplaints = { currentTab = TenantTab.COMPLAINTS },
                            onNavigateNotice = { currentTab = TenantTab.NOTICE },
                            onQuickAddDue = {
                                openAddDueOnDuesTab = true
                                currentTab = TenantTab.DUES
                            },
                            onQuickRaiseComplaint = {
                                openRaiseComplaintOnTab = true
                                currentTab = TenantTab.COMPLAINTS
                            }
                        )

                        TenantTab.DUES -> DuesScreen(
                            profile = profile,
                            duesState = duesState,
                            isBusy = isBusy,
                            openAddSheetInitially = openAddDueOnDuesTab,
                            onAddSheetConsumed = { openAddDueOnDuesTab = false },
                            onAddDue = viewModel::addDue,
                            onPayDue = viewModel::payDue,
                            onDeleteUnpaidDue = viewModel::deleteUnpaidDue
                        )

                        TenantTab.COMPLAINTS -> ComplaintsScreen(
                            profile = profile,
                            complaintsState = complaintsState,
                            isBusy = isBusy,
                            openRaiseSheetInitially = openRaiseComplaintOnTab,
                            onRaiseSheetConsumed = { openRaiseComplaintOnTab = false },
                            onRaiseComplaint = viewModel::raiseComplaint,
                            onUpdateFollowUp = viewModel::updateComplaintFollowUp,
                            onResolveOrWithdraw = viewModel::resolveOrWithdrawComplaint
                        )

                        TenantTab.NOTICE -> NoticeScreen(
                            profile = profile,
                            dues = dues,
                            noticesState = noticesState,
                            isBusy = isBusy,
                            onSubmitNotice = viewModel::submitNoticeRequest,
                            onUpdateChecklist = viewModel::updateNoticeChecklist,
                            onWithdrawOrComplete = viewModel::withdrawOrCompleteNotice
                        )
                    }
                }
            }
        }
    }

    if (showProfileSheet) {
        ProfileBottomSheet(
            userEmail = userEmail,
            userDisplayName = userDisplayName,
            profile = profile,
            hasSubmittedOnboarding = hasSubmittedOnboarding,
            isBusy = isBusy,
            onDismiss = { showProfileSheet = false },
            onOpenOnboarding = {
                showProfileSheet = false
                showOnboardingScreen = true
            },
            onSaveProfile = { fullName, email, phone, propertyName, roomNumber, bedLabel,
                              sharingType, monthlyRent, securityDeposit, rentDueDay,
                              noticePeriodDays, moveInDate, isUpdate ->
                viewModel.saveProfile(
                    fullName = fullName,
                    email = email,
                    phone = phone,
                    propertyName = propertyName,
                    roomNumber = roomNumber,
                    bedLabel = bedLabel,
                    sharingType = sharingType,
                    monthlyRent = monthlyRent,
                    securityDeposit = securityDeposit,
                    rentDueDay = rentDueDay,
                    noticePeriodDays = noticePeriodDays,
                    moveInDate = moveInDate,
                    isUpdate = isUpdate,
                    onSuccess = { showProfileSheet = false }
                )
            },
            onSignOut = {
                showProfileSheet = false
                signOutTenant(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = onSignedOut
                )
            }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    icon: ImageVector,
    label: String,
    badgeCount: Int
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(if (badgeCount > 9) "9+" else badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
