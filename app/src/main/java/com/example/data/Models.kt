package com.example.data

enum class UserRole(
    val displayName: String,
    val shortLabel: String,
    val summary: String,
    val defaultDivision: Division,
) {
    STUDENT(
        displayName = "Student",
        shortLabel = "Student",
        summary = "Requests home tutoring and skill workshops, manages own bookings, and writes study reflections.",
        defaultDivision = Division.HOME_TUTORING,
    ),
    TEACHER(
        displayName = "Teacher",
        shortLabel = "Teacher",
        summary = "Publishes Home Tutoring lessons, accepts or declines student requests, and assigns homework notes.",
        defaultDivision = Division.HOME_TUTORING,
    ),
    SKILL_SHARER(
        displayName = "Skill-Sharer",
        shortLabel = "Skill-Sharer",
        summary = "Hosts Skill Share workshops, responds to learners, shares practice notes, and joins peer skill sessions.",
        defaultDivision = Division.SKILL_SHARE,
    ),
}

enum class Division(
    val displayName: String,
    val shortName: String,
    val subtitle: String,
    val categories: List<String>,
) {
    HOME_TUTORING(
        displayName = "Home Tutoring",
        shortName = "Tutoring",
        subtitle = "Academic mentoring between students and teachers",
        categories = listOf("Mathematics", "Physics", "English", "Biology", "History", "Computer Science"),
    ),
    SKILL_SHARE(
        displayName = "Skill Share",
        shortName = "Skills",
        subtitle = "Practical crafts, music, and peer workshops",
        categories = listOf("Music", "Photography", "Sketching", "Cooking", "Coding", "Crafts"),
    ),
}

enum class SessionStatus(val displayName: String) {
    PENDING("Pending"),
    ACCEPTED("Upcoming"),
    DECLINED("Declined"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
}

enum class NoteType(val displayName: String) {
    HOMEWORK("Homework"),
    MENTOR_FEEDBACK("Feedback"),
    STUDENT_REFLECTION("Reflection"),
}

enum class PermissionAction {
    BROWSE_TUTORING,
    BROWSE_SKILL_SHARE,
    CREATE_TUTORING_LISTING,
    CREATE_SKILL_LISTING,
    REQUEST_TUTORING,
    REQUEST_SKILL_SESSION,
    RESPOND_INCOMING_REQUESTS,
    ADD_HOST_NOTES,
    ADD_LEARNER_REFLECTION,
    VIEW_OTHER_USERS_BOOKINGS,
}

enum class VerificationDocType(val displayName: String, val helperHint: String) {
    GOVERNMENT_ID("Government ID", "National ID, driver's license, or passport (last 4 digits)"),
    ACADEMIC_DEGREE("Academic Degree", "University diploma, transcript, or student ID"),
    TEACHING_CERTIFICATE("Teaching Certificate", "Board license, tutoring credential, or workshop cert"),
    EMPLOYMENT_BADGE("Employment Badge", "Company ID card or work verification letter"),
}

enum class VerificationStatus(val displayName: String) {
    NONE("Not Verified"),
    PENDING_REVIEW("Pending Review"),
    CHECKLIST_COMPLETE("Checklist Complete"),
}

enum class WalletTxType(val displayName: String, val isCredit: Boolean) {
    EARN_GOAL("Daily Goal", true),
    EARN_STREAK("Streak Bonus", true),
    EARN_REFERRAL("Referral Perk", true),
    REDEEM_PERK("Perk Redeemed", false),
}

enum class ReferralStatus(val displayName: String) {
    PENDING("Pending"),
    REFERRED("Referred"),
    INTERVIEWING("Interviewing"),
    HIRED("Hired"),
    DECLINED("Declined"),
    CANCELLED("Cancelled"),
}

enum class SessionMode(val displayName: String) {
    ONLINE("Online"),
    OFFLINE("Offline"),
    HYBRID("Hybrid"),
}

enum class PerkCategory(val displayName: String) {
    DISCOUNTS("Discounts"),
    VOUCHERS("Vouchers"),
    BOOSTS("Boosts"),
}

data class CelebrationEvent(
    val title: String,
    val subtitle: String,
    val xpGain: Int = 0,
    val creditGain: Int = 0,
    val voucherCode: String? = null,
)

data class ShowcaseMember(
    val id: String,
    val fullName: String,
    val roleLabel: String,
    val city: String,
    val mode: SessionMode,
    val specialty: String,
    val avatarColorIndex: Int,
    val verified: Boolean = true,
)

data class CapabilityDescriptor(
    val title: String,
    val description: String,
    val granted: Boolean,
    val scopeNote: String,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class UserProfile(
    val id: String,
    val fullName: String,
    val handle: String,
    val role: UserRole,
    val primaryDivision: Division,
    val specialty: String,
    val bio: String,
    val avatarColorIndex: Int,
    val hasPin: Boolean = false,
    val createdAt: Long = 0L,
    // Extended editable account details
    val city: String = "",
    val phone: String = "",
    val headline: String = "",
    val experienceYears: Int = 0,
    val portfolioUrl: String = "",
    // Opt-in Working Professional toggle for job referrals
    val workingProfessional: Boolean = false,
    val companyName: String = "",
    val jobTitle: String = "",
    val workDomain: String = "",
    // Daily engagement, XP, badges, and Perk Wallet
    val xpPoints: Int = 0,
    val streakCount: Int = 0,
    val longestStreak: Int = 0,
    val lastGoalDate: String = "",
    val perkBalance: Int = 0,
    val lifetimePerkEarned: Int = 0,
    val unlockedBadges: List<String> = emptyList(),
    val redeemedPerks: List<String> = emptyList(),
    val verificationStatus: VerificationStatus = VerificationStatus.NONE,
) {
    val initials: String
        get() = fullName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "U" }

    val level: Int get() = (xpPoints / 200) + 1
    val xpIntoCurrentLevel: Int get() = xpPoints % 200
    val levelProgressFraction: Float get() = (xpIntoCurrentLevel / 200f).coerceIn(0f, 1f)
}

data class DocumentVerificationItem(
    val id: String,
    val userId: String,
    val documentType: VerificationDocType,
    val issuer: String,
    val maskedNumber: String,
    val expiryDate: String = "",
    val fileName: String = "",
    val localPreviewUri: String = "",
    val checklistReadable: Boolean,
    val checklistNameMatches: Boolean,
    val checklistValidDate: Boolean,
    val checklistCompleted: Boolean,
    val status: VerificationStatus,
    val updatedAt: Long,
)

data class DailyGoalDefinition(
    val id: String,
    val title: String,
    val subtitle: String,
    val xpReward: Int,
    val creditReward: Int,
)

data class DailyProgressItem(
    val dateKey: String,
    val completedGoalIds: List<String> = emptyList(),
    val xpEarnedToday: Int = 0,
    val creditsEarnedToday: Int = 0,
)

data class WalletTransactionItem(
    val id: String,
    val type: WalletTxType,
    val title: String,
    val amount: Int,
    val balanceAfter: Int,
    val referenceId: String = "",
    val createdAt: Long,
)

data class BadgeDefinition(
    val id: String,
    val title: String,
    val requirement: String,
)

data class PerkCatalogItem(
    val id: String,
    val title: String,
    val description: String,
    val costCredits: Int,
    val tag: String,
    val category: PerkCategory = PerkCategory.BOOSTS,
    val valueLabel: String = "",
    val isSimulatedPayout: Boolean = false,
)

data class SpotlightOffer(
    val id: String,
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val targetDivision: Division? = null,
    val opensReferrals: Boolean = false,
)

data class JobReferralItem(
    val id: String,
    val ownerId: String,
    val ownerName: String,
    val ownerAvatarColorIndex: Int,
    val companyName: String,
    val jobTitle: String,
    val category: String,
    val location: String,
    val workMode: String,
    val experienceLevel: String,
    val perkBonusLabel: String,
    val perkCreditsReward: Int,
    val description: String,
    val isActive: Boolean,
    val createdAt: Long,
    val isShowcase: Boolean = false,
)

data class ReferralRequestItem(
    val id: String,
    val referralId: String,
    val companyName: String,
    val jobTitle: String,
    val ownerId: String,
    val ownerName: String,
    val requesterId: String,
    val requesterName: String,
    val introNote: String,
    val portfolioUrl: String = "",
    val status: ReferralStatus,
    val rewardAwarded: Boolean,
    val perkCreditsReward: Int,
    val updatedAt: Long,
)

data class ListingItem(
    val id: String,
    val ownerId: String,
    val ownerName: String,
    val ownerRole: UserRole,
    val ownerAvatarColorIndex: Int,
    val division: Division,
    val title: String,
    val category: String,
    val description: String,
    val level: String,
    val format: String,
    val durationLabel: String,
    val feeLabel: String,
    val isActive: Boolean,
    val createdAt: Long,
    val amount: Int = 0,
    val location: String = "Flexible",
    val mode: SessionMode = SessionMode.HYBRID,
    val isShowcase: Boolean = false,
)

data class SessionNoteItem(
    val id: String,
    val requestId: String,
    val authorId: String,
    val authorName: String,
    val authorRole: UserRole,
    val noteType: NoteType,
    val content: String,
    val createdAt: Long,
)

data class SessionRequestItem(
    val id: String,
    val listingId: String,
    val listingTitle: String,
    val listingCategory: String,
    val hostId: String,
    val hostName: String,
    val hostAvatarColorIndex: Int,
    val requesterId: String,
    val requesterName: String,
    val requesterAvatarColorIndex: Int,
    val division: Division,
    val preferredSlot: String,
    val message: String,
    val status: SessionStatus,
    val updatedAt: Long,
    val notes: List<SessionNoteItem> = emptyList(),
)

data class DashboardMetrics(
    val firstLabel: String,
    val firstValue: Int,
    val secondLabel: String,
    val secondValue: Int,
    val thirdLabel: String,
    val thirdValue: Int,
)
