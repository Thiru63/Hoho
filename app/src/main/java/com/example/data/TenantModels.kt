package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

@Keep
@IgnoreExtraProperties
data class TenantProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val propertyName: String = "",
    val roomNumber: String = "",
    val bedLabel: String = "",
    val sharingType: String = SharingType.DOUBLE.name,
    val monthlyRent: Long = 0L,
    val securityDeposit: Long = 0L,
    val rentDueDay: Long = 5L,
    val noticePeriodDays: Long = 30L,
    val moveInDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TenantDue(
    @DocumentId val id: String = "",
    val userId: String = "",
    val billingMonth: String = "",
    val category: String = DueCategory.RENT.name,
    val amount: Long = 0L,
    val lateFee: Long = 0L,
    val dueDate: String = "",
    val status: String = DueStatus.PENDING.name,
    val paymentMethod: String = PaymentMethod.NONE.name,
    val transactionRef: String = "",
    val receiptNumber: String = "",
    val notes: String = "",
    @ServerTimestamp val paidAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalPayable: Long get() = amount + lateFee
}

@Keep
@IgnoreExtraProperties
data class TenantComplaint(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ticketNumber: String = "",
    val category: String = ComplaintCategory.PLUMBING.name,
    val priority: String = ComplaintPriority.MEDIUM.name,
    val title: String = "",
    val description: String = "",
    val roomLocation: String = "",
    val preferredSlot: String = "Anytime",
    val status: String = ComplaintStatus.OPEN.name,
    val tenantFollowUp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoticePeriodRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val requestNumber: String = "",
    val requestedDate: String = "",
    val moveOutDate: String = "",
    val noticeDays: Long = 30L,
    val reasonCategory: String = NoticeReason.JOB_RELOCATION.name,
    val reasonDetails: String = "",
    val refundUpiOrBank: String = "",
    val estimatedDeposit: Long = 0L,
    val pendingDuesAtRequest: Long = 0L,
    val status: String = NoticeStatus.SUBMITTED.name,
    val checklistKeysDone: Boolean = false,
    val checklistDuesDone: Boolean = false,
    val checklistMeterDone: Boolean = false,
    val checklistInspectionDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val completedChecklistCount: Int
        get() = listOf(
            checklistKeysDone,
            checklistDuesDone,
            checklistMeterDone,
            checklistInspectionDone
        ).count { it }
}

enum class SharingType(val label: String) {
    SINGLE("Single Room"),
    DOUBLE("2-Sharing"),
    TRIPLE("3-Sharing"),
    FOUR_SHARING("4-Sharing");

    companion object {
        fun fromRaw(raw: String): SharingType =
            entries.firstOrNull { it.name == raw } ?: DOUBLE
    }
}

enum class DueCategory(val label: String) {
    RENT("Monthly Rent"),
    ELECTRICITY("Electricity"),
    WATER("Water Bill"),
    MAINTENANCE("Maintenance"),
    MESS("Food / Mess"),
    SECURITY_DEPOSIT("Security Deposit"),
    OTHER("Other Charge");

    companion object {
        fun fromRaw(raw: String): DueCategory =
            entries.firstOrNull { it.name == raw } ?: RENT
    }
}

enum class DueStatus(val label: String) {
    PENDING("Pending"),
    OVERDUE("Overdue"),
    PAID("Paid");

    companion object {
        fun fromRaw(raw: String): DueStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod(val label: String) {
    NONE("Not Paid"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    CARD("Card"),
    CASH("Cash");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: NONE

        val payableMethods: List<PaymentMethod> = listOf(UPI, BANK_TRANSFER, CARD, CASH)
    }
}

enum class ComplaintCategory(val label: String) {
    PLUMBING("Plumbing"),
    ELECTRICAL("Electrical"),
    WIFI("Wi-Fi / Net"),
    CLEANING("Housekeeping"),
    FOOD("Food / Mess"),
    SECURITY("Security"),
    AC_APPLIANCE("AC / Appliance"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): ComplaintCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ComplaintPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    URGENT("Urgent");

    companion object {
        fun fromRaw(raw: String): ComplaintPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class ComplaintStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    WITHDRAWN("Withdrawn");

    companion object {
        fun fromRaw(raw: String): ComplaintStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class NoticeReason(val label: String) {
    JOB_RELOCATION("Job Relocation"),
    COURSE_COMPLETED("Course Completed"),
    MOVING_WITH_FRIENDS("Moving with Friends"),
    PERSONAL("Personal Reasons"),
    ROOM_ISSUES("Room / Facility Issues"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): NoticeReason =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class NoticeStatus(val label: String) {
    SUBMITTED("Active Notice"),
    WITHDRAWN("Withdrawn"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): NoticeStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

@Keep
@IgnoreExtraProperties
data class OnboardingApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val applicationNumber: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val dateOfBirth: String = "",
    val occupationOrCollege: String = "",
    val idProofType: String = IdProofType.AADHAAR.name,
    val idProofNumber: String = "",
    val emergencyContactName: String = "",
    val emergencyRelation: String = EmergencyRelation.PARENT.name,
    val emergencyContactPhone: String = "",
    val permanentAddress: String = "",
    val propertyName: String = "HoHo PG Home Hostel",
    val sharingType: String = SharingType.DOUBLE.name,
    val preferredRoom: String = "",
    val moveInDate: String = "",
    val foodPreference: String = FoodPreference.VEG.name,
    val monthlyRent: Long = 0L,
    val securityDeposit: Long = 0L,
    val agreedToHouseRules: Boolean = false,
    val status: String = OnboardingStatus.SUBMITTED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class IdProofType(val label: String) {
    AADHAAR("Aadhaar Card"),
    PAN("PAN Card"),
    PASSPORT("Passport"),
    DRIVING_LICENSE("Driving License"),
    COLLEGE_ID("College / Work ID");

    companion object {
        fun fromRaw(raw: String): IdProofType =
            entries.firstOrNull { it.name == raw } ?: AADHAAR
    }
}

enum class EmergencyRelation(val label: String) {
    PARENT("Parent"),
    SIBLING("Sibling"),
    SPOUSE("Spouse"),
    GUARDIAN("Guardian"),
    FRIEND("Friend");

    companion object {
        fun fromRaw(raw: String): EmergencyRelation =
            entries.firstOrNull { it.name == raw } ?: PARENT
    }
}

enum class FoodPreference(val label: String) {
    VEG("Veg"),
    NON_VEG("Non-Veg"),
    EGGITARIAN("Eggitarian"),
    NO_MEALS("No Meals");

    companion object {
        fun fromRaw(raw: String): FoodPreference =
            entries.firstOrNull { it.name == raw } ?: VEG
    }
}

enum class OnboardingStatus(val label: String) {
    SUBMITTED("Submitted"),
    WITHDRAWN("Withdrawn");

    companion object {
        fun fromRaw(raw: String): OnboardingStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

object TenantFormatters {
    private val inrFormat = NumberFormat.getIntegerInstance(Locale("en", "IN"))

    fun formatInr(amount: Long): String {
        val sign = if (amount < 0) "-" else ""
        return "${sign}\u20B9${inrFormat.format(abs(amount))}"
    }

    fun todayIsoDate(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date())
    }

    fun currentBillingMonth(): String {
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.US)
        return fmt.format(Date())
    }

    fun defaultDueDateForDay(dayOfMonth: Int): String {
        val cal = Calendar.getInstance()
        val safeDay = dayOfMonth.coerceIn(1, 28)
        cal.set(Calendar.DAY_OF_MONTH, safeDay)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(cal.time)
    }

    fun addDaysToTodayIso(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(cal.time)
    }

    fun daysBetweenIso(startIso: String, endIso: String): Int {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val start = fmt.parse(startIso) ?: return 0
            val end = fmt.parse(endIso) ?: return 0
            val diffMillis = end.time - start.time
            (diffMillis / (1000L * 60L * 60L * 24L)).toInt()
        } catch (_: Exception) {
            0
        }
    }

    fun formatPrettyDate(isoDate: String): String {
        if (isoDate.isBlank()) return "Not set"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val date = parser.parse(isoDate) ?: return isoDate
            SimpleDateFormat("dd MMM yyyy", Locale.US).format(date)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatTimestamp(ts: Timestamp?): String {
        val date = (ts ?: Timestamp.now()).toDate()
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(date)
    }

    fun generateReceiptNumber(): String {
        val ym = SimpleDateFormat("yyyyMM", Locale.US).format(Date())
        val code = Random.nextInt(1000, 9999)
        return "HOHO-$ym-$code"
    }

    fun generateTicketNumber(): String {
        val ym = SimpleDateFormat("yyyyMM", Locale.US).format(Date())
        val code = Random.nextInt(1000, 9999)
        return "CMP-$ym-$code"
    }

    fun generateNoticeNumber(): String {
        val ym = SimpleDateFormat("yyyyMM", Locale.US).format(Date())
        val code = Random.nextInt(100, 999)
        return "NTC-$ym-$code"
    }

    fun generateApplicationNumber(): String {
        val ym = SimpleDateFormat("yyyyMM", Locale.US).format(Date())
        val code = Random.nextInt(1000, 9999)
        return "APP-$ym-$code"
    }
}
