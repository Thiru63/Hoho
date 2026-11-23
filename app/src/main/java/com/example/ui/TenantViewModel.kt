package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ComplaintCategory
import com.example.data.ComplaintPriority
import com.example.data.ComplaintStatus
import com.example.data.DueCategory
import com.example.data.EmergencyRelation
import com.example.data.FoodPreference
import com.example.data.IdProofType
import com.example.data.NoticePeriodRequest
import com.example.data.NoticeReason
import com.example.data.NoticeStatus
import com.example.data.OnboardingApplication
import com.example.data.PaymentMethod
import com.example.data.SharingType
import com.example.data.TenantComplaint
import com.example.data.TenantDue
import com.example.data.TenantProfile
import com.example.data.TenantRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class TenantViewModel(
    private val repository: TenantRepository,
    private val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<TenantProfile?>> =
        repository.observeProfile(currentUserId)
            .toUiState("Failed to load tenant profile")

    val duesState: StateFlow<UiState<List<TenantDue>>> =
        repository.observeDues(currentUserId)
            .toUiState("Failed to load dues")

    val complaintsState: StateFlow<UiState<List<TenantComplaint>>> =
        repository.observeComplaints(currentUserId)
            .toUiState("Failed to load complaints")

    val noticesState: StateFlow<UiState<List<NoticePeriodRequest>>> =
        repository.observeNoticeRequests(currentUserId)
            .toUiState("Failed to load notice requests")

    val onboardingState: StateFlow<UiState<List<OnboardingApplication>>> =
        repository.observeOnboardingApplications(currentUserId)
            .toUiState("Failed to load onboarding applications")

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun saveProfile(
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
        isUpdate: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveProfile(
                userId = currentUserId,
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
                isUpdate = isUpdate
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Tenant room profile saved")
                    onSuccess()
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not save profile")
                }
            )
        }
    }

    fun addDue(
        billingMonth: String,
        category: DueCategory,
        amount: Long,
        lateFee: Long,
        dueDate: String,
        notes: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addDue(
                userId = currentUserId,
                billingMonth = billingMonth,
                category = category,
                amount = amount,
                lateFee = lateFee,
                dueDate = dueDate,
                notes = notes
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("${category.label} added for $billingMonth")
                    onSuccess()
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not add due")
                }
            )
        }
    }

    fun payDue(
        dueId: String,
        paymentMethod: PaymentMethod,
        transactionRef: String,
        notes: String,
        onSuccess: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.payDue(
                userId = currentUserId,
                dueId = dueId,
                paymentMethod = paymentMethod,
                transactionRef = transactionRef,
                notes = notes
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { receiptNo ->
                    _messages.tryEmit("Payment recorded • Receipt $receiptNo")
                    onSuccess(receiptNo)
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not record payment")
                }
            )
        }
    }

    fun deleteUnpaidDue(dueId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteUnpaidDue(currentUserId, dueId)
            _isBusy.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Pending due removed") },
                onFailure = { e -> _messages.tryEmit(e.message ?: "Could not remove due") }
            )
        }
    }

    fun raiseComplaint(
        category: ComplaintCategory,
        priority: ComplaintPriority,
        title: String,
        description: String,
        roomLocation: String,
        preferredSlot: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.raiseComplaint(
                userId = currentUserId,
                category = category,
                priority = priority,
                title = title,
                description = description,
                roomLocation = roomLocation,
                preferredSlot = preferredSlot
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { ticket ->
                    _messages.tryEmit("Complaint raised • Ticket $ticket")
                    onSuccess()
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not raise complaint")
                }
            )
        }
    }

    fun updateComplaintFollowUp(
        complaintId: String,
        priority: ComplaintPriority,
        preferredSlot: String,
        followUpNote: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateComplaintFollowUp(
                userId = currentUserId,
                complaintId = complaintId,
                priority = priority,
                preferredSlot = preferredSlot,
                followUpNote = followUpNote
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Complaint updated")
                    onSuccess()
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not update complaint")
                }
            )
        }
    }

    fun resolveOrWithdrawComplaint(
        complaintId: String,
        targetStatus: ComplaintStatus,
        closingNote: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.resolveOrWithdrawComplaint(
                userId = currentUserId,
                complaintId = complaintId,
                targetStatus = targetStatus,
                closingNote = closingNote
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    val label = if (targetStatus == ComplaintStatus.RESOLVED) {
                        "Complaint marked resolved"
                    } else {
                        "Complaint withdrawn"
                    }
                    _messages.tryEmit(label)
                    onSuccess()
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not update complaint status")
                }
            )
        }
    }

    fun submitNoticeRequest(
        moveOutDate: String,
        noticeDays: Long,
        reason: NoticeReason,
        reasonDetails: String,
        refundUpiOrBank: String,
        estimatedDeposit: Long,
        pendingDuesAtRequest: Long,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitNoticeRequest(
                userId = currentUserId,
                moveOutDate = moveOutDate,
                noticeDays = noticeDays,
                reason = reason,
                reasonDetails = reasonDetails,
                refundUpiOrBank = refundUpiOrBank,
                estimatedDeposit = estimatedDeposit,
                pendingDuesAtRequest = pendingDuesAtRequest
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { requestNo ->
                    _messages.tryEmit("Notice request submitted • $requestNo")
                    onSuccess()
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not submit notice request")
                }
            )
        }
    }

    fun updateNoticeChecklist(
        noticeId: String,
        keysDone: Boolean,
        duesDone: Boolean,
        meterDone: Boolean,
        inspectionDone: Boolean,
        refundUpiOrBank: String
    ) {
        viewModelScope.launch {
            val result = repository.updateNoticeChecklist(
                userId = currentUserId,
                noticeId = noticeId,
                keysDone = keysDone,
                duesDone = duesDone,
                meterDone = meterDone,
                inspectionDone = inspectionDone,
                refundUpiOrBank = refundUpiOrBank
            )
            result.onFailure { e ->
                _messages.tryEmit(e.message ?: "Could not update checklist")
            }
        }
    }

    fun withdrawOrCompleteNotice(
        noticeId: String,
        targetStatus: NoticeStatus,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.withdrawOrCompleteNotice(
                userId = currentUserId,
                noticeId = noticeId,
                targetStatus = targetStatus
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    val msg = if (targetStatus == NoticeStatus.WITHDRAWN) {
                        "Notice period request withdrawn"
                    } else {
                        "Move-out marked completed"
                    }
                    _messages.tryEmit(msg)
                    onSuccess()
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not update notice status")
                }
            )
        }
    }

    fun submitOnboardingApplication(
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
        onSuccess: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitOnboardingApplication(
                userId = currentUserId,
                fullName = fullName,
                email = email,
                phone = phone,
                dateOfBirth = dateOfBirth,
                occupationOrCollege = occupationOrCollege,
                idProofType = idProofType,
                idProofNumber = idProofNumber,
                emergencyContactName = emergencyContactName,
                emergencyRelation = emergencyRelation,
                emergencyContactPhone = emergencyContactPhone,
                permanentAddress = permanentAddress,
                propertyName = propertyName,
                sharingType = sharingType,
                preferredRoom = preferredRoom,
                moveInDate = moveInDate,
                foodPreference = foodPreference,
                monthlyRent = monthlyRent,
                securityDeposit = securityDeposit,
                agreedToHouseRules = agreedToHouseRules
            )
            if (result.isSuccess && syncToProfile) {
                val existingProfile = (profileState.value as? UiState.Success)?.data
                repository.saveProfile(
                    userId = currentUserId,
                    fullName = fullName,
                    email = email,
                    phone = phone,
                    propertyName = propertyName,
                    roomNumber = preferredRoom.trim().ifBlank { existingProfile?.roomNumber?.ifBlank { "Pending" } ?: "Pending" },
                    bedLabel = existingProfile?.bedLabel ?: "",
                    sharingType = sharingType,
                    monthlyRent = monthlyRent,
                    securityDeposit = securityDeposit,
                    rentDueDay = existingProfile?.rentDueDay ?: 5L,
                    noticePeriodDays = existingProfile?.noticePeriodDays ?: 30L,
                    moveInDate = moveInDate,
                    isUpdate = existingProfile != null
                )
            }
            _isBusy.value = false
            result.fold(
                onSuccess = { appNumber ->
                    _messages.tryEmit("Onboarding submitted • $appNumber")
                    onSuccess(appNumber)
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not submit onboarding application")
                }
            )
        }
    }

    fun updateOnboardingApplication(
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
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateOnboardingApplication(
                userId = currentUserId,
                applicationId = applicationId,
                fullName = fullName,
                email = email,
                phone = phone,
                dateOfBirth = dateOfBirth,
                occupationOrCollege = occupationOrCollege,
                idProofType = idProofType,
                idProofNumber = idProofNumber,
                emergencyContactName = emergencyContactName,
                emergencyRelation = emergencyRelation,
                emergencyContactPhone = emergencyContactPhone,
                permanentAddress = permanentAddress,
                propertyName = propertyName,
                sharingType = sharingType,
                preferredRoom = preferredRoom,
                moveInDate = moveInDate,
                foodPreference = foodPreference,
                monthlyRent = monthlyRent,
                securityDeposit = securityDeposit
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Onboarding application updated")
                    onSuccess()
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not update onboarding application")
                }
            )
        }
    }

    fun withdrawOnboardingApplication(
        applicationId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.withdrawOnboardingApplication(
                userId = currentUserId,
                applicationId = applicationId
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Onboarding application withdrawn")
                    onSuccess()
                },
                onFailure = { e ->
                    _messages.tryEmit(e.message ?: "Could not withdraw application")
                }
            )
        }
    }

    private companion object {
        const val TAG = "TenantVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
