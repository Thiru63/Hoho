package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TenantRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    // --- REALTIME OBSERVATION STREAMS ---

    fun observeProfile(userId: String): Flow<TenantProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        TenantProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                logStreamErrorIfSignedIn(error, OperationType.GET, path, userId)
                throw error
            }
    }

    fun observeDues(userId: String): Flow<List<TenantDue>> {
        val path = "users/$userId/dues"
        return db.collection("users").document(userId).collection("dues")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    TenantDue::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareBy<TenantDue> { if (DueStatus.fromRaw(it.status) == DueStatus.PAID) 1 else 0 }
                        .thenByDescending { it.dueDate }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
            }
            .catch { error ->
                logStreamErrorIfSignedIn(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeComplaints(userId: String): Flow<List<TenantComplaint>> {
        val path = "users/$userId/complaints"
        return db.collection("users").document(userId).collection("complaints")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    TenantComplaint::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logStreamErrorIfSignedIn(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeNoticeRequests(userId: String): Flow<List<NoticePeriodRequest>> {
        val path = "users/$userId/notice_requests"
        return db.collection("users").document(userId).collection("notice_requests")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    NoticePeriodRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logStreamErrorIfSignedIn(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    private fun logStreamErrorIfSignedIn(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    // --- TENANT PROFILE MUTATIONS ---

    suspend fun saveProfile(
        userId: String,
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
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = fullName.trim()
            val cleanProperty = propertyName.trim()
            val cleanRoom = roomNumber.trim()
            require(cleanName.length in 1..100) { "Full name must be between 1 and 100 characters." }
            require(cleanProperty.length in 1..100) { "PG / Hostel name must be 1–100 characters." }
            require(cleanRoom.length in 1..30) { "Room number must be 1–30 characters." }
            require(monthlyRent in 0L..500000L) { "Monthly rent must be between ₹0 and ₹5,00,000." }
            require(securityDeposit in 0L..1000000L) { "Deposit must be between ₹0 and ₹10,00,000." }
            require(rentDueDay in 1L..28L) { "Rent due day must be between 1 and 28." }
            require(noticePeriodDays in 0L..180L) { "Notice period must be 0–180 days." }

            val docRef = db.collection("users").document(uid)
            val cleanEmail = email.trim().take(120)
            val cleanPhone = phone.trim().take(20)
            val cleanBed = bedLabel.trim().take(30)
            val cleanMoveIn = moveInDate.trim().take(30)

            val docExists = if (isUpdate) true else docRef.get().await().exists()

            if (docExists) {
                val updatePayload = mutableMapOf<String, Any>(
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "propertyName" to cleanProperty,
                    "roomNumber" to cleanRoom,
                    "bedLabel" to cleanBed,
                    "sharingType" to sharingType.name,
                    "monthlyRent" to monthlyRent,
                    "securityDeposit" to securityDeposit,
                    "rentDueDay" to rentDueDay,
                    "noticePeriodDays" to noticePeriodDays,
                    "moveInDate" to cleanMoveIn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "propertyName" to cleanProperty,
                    "roomNumber" to cleanRoom,
                    "bedLabel" to cleanBed,
                    "sharingType" to sharingType.name,
                    "monthlyRent" to monthlyRent,
                    "securityDeposit" to securityDeposit,
                    "rentDueDay" to rentDueDay,
                    "noticePeriodDays" to noticePeriodDays,
                    "moveInDate" to cleanMoveIn,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- DUES MUTATIONS ---

    suspend fun addDue(
        userId: String,
        billingMonth: String,
        category: DueCategory,
        amount: Long,
        lateFee: Long,
        dueDate: String,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/dues"
        return try {
            val uid = requireUserId(userId)
            val cleanMonth = billingMonth.trim()
            val cleanDueDate = dueDate.trim()
            val cleanNotes = notes.trim().take(300)
            require(cleanMonth.length in 1..40) { "Billing month is required (max 40 chars)." }
            require(amount in 1L..500000L) { "Amount must be between ₹1 and ₹5,00,000." }
            require(lateFee in 0L..50000L) { "Late fee must be between ₹0 and ₹50,000." }
            require(cleanDueDate.length in 1..30) { "Due date is required." }

            val today = TenantFormatters.todayIsoDate()
            val initialStatus = if (cleanDueDate < today) DueStatus.OVERDUE else DueStatus.PENDING

            val docRef = db.collection("users").document(uid).collection("dues").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "billingMonth" to cleanMonth,
                "category" to category.name,
                "amount" to amount,
                "lateFee" to lateFee,
                "dueDate" to cleanDueDate,
                "status" to initialStatus.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNotes.isNotEmpty()) {
                payload["notes"] = cleanNotes
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun payDue(
        userId: String,
        dueId: String,
        paymentMethod: PaymentMethod,
        transactionRef: String,
        notes: String
    ): Result<String> {
        val docPath = "users/$userId/dues/$dueId"
        return try {
            val uid = requireUserId(userId)
            require(dueId.isNotBlank()) { "Due ID is required." }
            require(paymentMethod in PaymentMethod.payableMethods) { "Choose a valid payment method." }
            val receiptNumber = TenantFormatters.generateReceiptNumber()
            val cleanRef = transactionRef.trim().take(80)
            val cleanNotes = notes.trim().take(300)

            val docRef = db.collection("users").document(uid).collection("dues").document(dueId)
            val updatePayload = mutableMapOf<String, Any>(
                "status" to DueStatus.PAID.name,
                "paymentMethod" to paymentMethod.name,
                "transactionRef" to cleanRef,
                "receiptNumber" to receiptNumber,
                "paidAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNotes.isNotEmpty()) {
                updatePayload["notes"] = cleanNotes
            }
            docRef.update(updatePayload).await()
            Result.success(receiptNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUnpaidDue(userId: String, dueId: String): Result<Unit> {
        val docPath = "users/$userId/dues/$dueId"
        return try {
            val uid = requireUserId(userId)
            require(dueId.isNotBlank()) { "Due ID is required." }
            db.collection("users").document(uid).collection("dues").document(dueId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- COMPLAINTS MUTATIONS ---

    suspend fun raiseComplaint(
        userId: String,
        category: ComplaintCategory,
        priority: ComplaintPriority,
        title: String,
        description: String,
        roomLocation: String,
        preferredSlot: String
    ): Result<String> {
        var docPath = "users/$userId/complaints"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanLocation = roomLocation.trim()
            val cleanSlot = preferredSlot.trim()
            require(cleanTitle.length in 3..120) { "Subject must be 3–120 characters." }
            require(cleanDesc.length in 5..1000) { "Description must be 5–1000 characters." }
            require(cleanLocation.length in 1..60) { "Room or area location is required." }
            require(cleanSlot.length in 1..40) { "Preferred visit slot is required." }

            val ticketNumber = TenantFormatters.generateTicketNumber()
            val docRef = db.collection("users").document(uid).collection("complaints").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "ticketNumber" to ticketNumber,
                "category" to category.name,
                "priority" to priority.name,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "roomLocation" to cleanLocation,
                "preferredSlot" to cleanSlot,
                "status" to ComplaintStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(ticketNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateComplaintFollowUp(
        userId: String,
        complaintId: String,
        priority: ComplaintPriority,
        preferredSlot: String,
        followUpNote: String
    ): Result<Unit> {
        val docPath = "users/$userId/complaints/$complaintId"
        return try {
            val uid = requireUserId(userId)
            require(complaintId.isNotBlank()) { "Complaint ID is required." }
            val cleanSlot = preferredSlot.trim().take(40)
            require(cleanSlot.isNotEmpty()) { "Preferred visit slot is required." }
            val cleanFollowUp = followUpNote.trim().take(500)

            val docRef = db.collection("users").document(uid)
                .collection("complaints").document(complaintId)
            docRef.update(
                mapOf(
                    "priority" to priority.name,
                    "preferredSlot" to cleanSlot,
                    "tenantFollowUp" to cleanFollowUp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveOrWithdrawComplaint(
        userId: String,
        complaintId: String,
        targetStatus: ComplaintStatus,
        closingNote: String? = null
    ): Result<Unit> {
        val docPath = "users/$userId/complaints/$complaintId"
        return try {
            val uid = requireUserId(userId)
            require(complaintId.isNotBlank()) { "Complaint ID is required." }
            require(targetStatus == ComplaintStatus.RESOLVED || targetStatus == ComplaintStatus.WITHDRAWN) {
                "Invalid target complaint status."
            }
            val docRef = db.collection("users").document(uid)
                .collection("complaints").document(complaintId)
            val payload = mutableMapOf<String, Any>(
                "status" to targetStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!closingNote.isNullOrBlank()) {
                payload["tenantFollowUp"] = closingNote.trim().take(500)
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- NOTICE PERIOD MUTATIONS ---

    suspend fun submitNoticeRequest(
        userId: String,
        moveOutDate: String,
        noticeDays: Long,
        reason: NoticeReason,
        reasonDetails: String,
        refundUpiOrBank: String,
        estimatedDeposit: Long,
        pendingDuesAtRequest: Long
    ): Result<String> {
        var docPath = "users/$userId/notice_requests"
        return try {
            val uid = requireUserId(userId)
            val cleanMoveOut = moveOutDate.trim()
            val cleanDetails = reasonDetails.trim().take(500)
            val cleanRefund = refundUpiOrBank.trim().take(120)
            require(cleanMoveOut.length in 1..30) { "Move-out date is required." }
            require(noticeDays in 0L..180L) { "Notice duration must be 0–180 days." }
            require(estimatedDeposit in 0L..1000000L) { "Deposit value out of range." }
            require(pendingDuesAtRequest in 0L..1000000L) { "Pending dues value out of range." }

            val requestNumber = TenantFormatters.generateNoticeNumber()
            val docRef = db.collection("users").document(uid)
                .collection("notice_requests").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "requestNumber" to requestNumber,
                "requestedDate" to TenantFormatters.todayIsoDate(),
                "moveOutDate" to cleanMoveOut,
                "noticeDays" to noticeDays,
                "reasonCategory" to reason.name,
                "estimatedDeposit" to estimatedDeposit,
                "pendingDuesAtRequest" to pendingDuesAtRequest,
                "status" to NoticeStatus.SUBMITTED.name,
                "checklistKeysDone" to false,
                "checklistDuesDone" to (pendingDuesAtRequest == 0L),
                "checklistMeterDone" to false,
                "checklistInspectionDone" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanDetails.isNotEmpty()) {
                payload["reasonDetails"] = cleanDetails
            }
            if (cleanRefund.isNotEmpty()) {
                payload["refundUpiOrBank"] = cleanRefund
            }
            docRef.set(payload).await()
            Result.success(requestNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNoticeChecklist(
        userId: String,
        noticeId: String,
        keysDone: Boolean,
        duesDone: Boolean,
        meterDone: Boolean,
        inspectionDone: Boolean,
        refundUpiOrBank: String
    ): Result<Unit> {
        val docPath = "users/$userId/notice_requests/$noticeId"
        return try {
            val uid = requireUserId(userId)
            require(noticeId.isNotBlank()) { "Notice ID is required." }
            val docRef = db.collection("users").document(uid)
                .collection("notice_requests").document(noticeId)
            docRef.update(
                mapOf(
                    "checklistKeysDone" to keysDone,
                    "checklistDuesDone" to duesDone,
                    "checklistMeterDone" to meterDone,
                    "checklistInspectionDone" to inspectionDone,
                    "refundUpiOrBank" to refundUpiOrBank.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun withdrawOrCompleteNotice(
        userId: String,
        noticeId: String,
        targetStatus: NoticeStatus
    ): Result<Unit> {
        val docPath = "users/$userId/notice_requests/$noticeId"
        return try {
            val uid = requireUserId(userId)
            require(noticeId.isNotBlank()) { "Notice ID is required." }
            require(targetStatus == NoticeStatus.WITHDRAWN || targetStatus == NoticeStatus.COMPLETED) {
                "Invalid target notice status."
            }
            val docRef = db.collection("users").document(uid)
                .collection("notice_requests").document(noticeId)
            docRef.update(
                mapOf(
                    "status" to targetStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- ONBOARDING APPLICATION OBSERVATION & MUTATIONS ---

    fun observeOnboardingApplications(userId: String): Flow<List<OnboardingApplication>> {
        val path = "users/$userId/onboarding_applications"
        return db.collection("users").document(userId).collection("onboarding_applications")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    OnboardingApplication::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logStreamErrorIfSignedIn(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    suspend fun submitOnboardingApplication(
        userId: String,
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
        agreedToHouseRules: Boolean
    ): Result<String> {
        var docPath = "users/$userId/onboarding_applications"
        return try {
            val uid = requireUserId(userId)
            val cleanName = fullName.trim()
            val cleanEmail = email.trim().take(120)
            val cleanPhone = phone.trim()
            val cleanDob = dateOfBirth.trim().take(30)
            val cleanOccupation = occupationOrCollege.trim()
            val cleanIdNumber = idProofNumber.trim()
            val cleanEmergencyName = emergencyContactName.trim()
            val cleanEmergencyPhone = emergencyContactPhone.trim()
            val cleanAddress = permanentAddress.trim()
            val cleanProperty = propertyName.trim()
            val cleanRoom = preferredRoom.trim().take(40)
            val cleanMoveIn = moveInDate.trim()

            require(cleanName.length in 2..100) { "Full name must be 2–100 characters." }
            require(cleanPhone.length in 7..20) { "Valid mobile number is required." }
            require(cleanOccupation.length in 2..120) { "Occupation or college details required." }
            require(cleanIdNumber.length in 4..40) { "ID number must be 4–40 characters." }
            require(cleanEmergencyName.length in 2..100) { "Emergency contact name is required." }
            require(cleanEmergencyPhone.length in 7..20) { "Valid emergency contact phone is required." }
            require(cleanAddress.length in 5..250) { "Permanent address must be at least 5 characters." }
            require(cleanProperty.length in 1..100) { "PG / Hostel branch name is required." }
            require(cleanMoveIn.length in 1..30) { "Move-in date is required." }
            require(monthlyRent in 0L..500000L) { "Monthly rent must be between ₹0 and ₹5,00,000." }
            require(securityDeposit in 0L..1000000L) { "Security deposit must be between ₹0 and ₹10,00,000." }
            require(agreedToHouseRules) { "Please accept the HoHo PG house rules before submitting." }

            val applicationNumber = TenantFormatters.generateApplicationNumber()
            val docRef = db.collection("users").document(uid)
                .collection("onboarding_applications").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "applicationNumber" to applicationNumber,
                "fullName" to cleanName,
                "phone" to cleanPhone,
                "occupationOrCollege" to cleanOccupation,
                "idProofType" to idProofType.name,
                "idProofNumber" to cleanIdNumber,
                "emergencyContactName" to cleanEmergencyName,
                "emergencyRelation" to emergencyRelation.name,
                "emergencyContactPhone" to cleanEmergencyPhone,
                "permanentAddress" to cleanAddress,
                "propertyName" to cleanProperty,
                "sharingType" to sharingType.name,
                "moveInDate" to cleanMoveIn,
                "foodPreference" to foodPreference.name,
                "monthlyRent" to monthlyRent,
                "securityDeposit" to securityDeposit,
                "agreedToHouseRules" to true,
                "status" to OnboardingStatus.SUBMITTED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanEmail.isNotEmpty()) payload["email"] = cleanEmail
            if (cleanDob.isNotEmpty()) payload["dateOfBirth"] = cleanDob
            if (cleanRoom.isNotEmpty()) payload["preferredRoom"] = cleanRoom

            docRef.set(payload).await()
            Result.success(applicationNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOnboardingApplication(
        userId: String,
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
        securityDeposit: Long
    ): Result<Unit> {
        val docPath = "users/$userId/onboarding_applications/$applicationId"
        return try {
            val uid = requireUserId(userId)
            require(applicationId.isNotBlank()) { "Application ID is required." }
            val cleanName = fullName.trim()
            val cleanPhone = phone.trim()
            val cleanOccupation = occupationOrCollege.trim()
            val cleanIdNumber = idProofNumber.trim()
            val cleanEmergencyName = emergencyContactName.trim()
            val cleanEmergencyPhone = emergencyContactPhone.trim()
            val cleanAddress = permanentAddress.trim()
            val cleanProperty = propertyName.trim()
            val cleanMoveIn = moveInDate.trim()

            require(cleanName.length in 2..100) { "Full name must be 2–100 characters." }
            require(cleanPhone.length in 7..20) { "Valid mobile number is required." }
            require(cleanOccupation.length in 2..120) { "Occupation or college details required." }
            require(cleanIdNumber.length in 4..40) { "ID number must be 4–40 characters." }
            require(cleanEmergencyName.length in 2..100) { "Emergency contact name is required." }
            require(cleanEmergencyPhone.length in 7..20) { "Valid emergency contact phone is required." }
            require(cleanAddress.length in 5..250) { "Permanent address must be at least 5 characters." }
            require(cleanProperty.length in 1..100) { "PG / Hostel branch name is required." }
            require(cleanMoveIn.length in 1..30) { "Move-in date is required." }
            require(monthlyRent in 0L..500000L) { "Monthly rent must be between ₹0 and ₹5,00,000." }
            require(securityDeposit in 0L..1000000L) { "Security deposit must be between ₹0 and ₹10,00,000." }

            val docRef = db.collection("users").document(uid)
                .collection("onboarding_applications").document(applicationId)
            docRef.update(
                mapOf(
                    "fullName" to cleanName,
                    "email" to email.trim().take(120),
                    "phone" to cleanPhone,
                    "dateOfBirth" to dateOfBirth.trim().take(30),
                    "occupationOrCollege" to cleanOccupation,
                    "idProofType" to idProofType.name,
                    "idProofNumber" to cleanIdNumber,
                    "emergencyContactName" to cleanEmergencyName,
                    "emergencyRelation" to emergencyRelation.name,
                    "emergencyContactPhone" to cleanEmergencyPhone,
                    "permanentAddress" to cleanAddress,
                    "propertyName" to cleanProperty,
                    "sharingType" to sharingType.name,
                    "preferredRoom" to preferredRoom.trim().take(40),
                    "moveInDate" to cleanMoveIn,
                    "foodPreference" to foodPreference.name,
                    "monthlyRent" to monthlyRent,
                    "securityDeposit" to securityDeposit,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun withdrawOnboardingApplication(
        userId: String,
        applicationId: String
    ): Result<Unit> {
        val docPath = "users/$userId/onboarding_applications/$applicationId"
        return try {
            val uid = requireUserId(userId)
            require(applicationId.isNotBlank()) { "Application ID is required." }
            val docRef = db.collection("users").document(uid)
                .collection("onboarding_applications").document(applicationId)
            docRef.update(
                mapOf(
                    "status" to OnboardingStatus.WITHDRAWN.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
