package com.example.data.firebase

import androidx.annotation.Keep
import com.example.data.DailyProgressItem
import com.example.data.Division
import com.example.data.DocumentVerificationItem
import com.example.data.JobReferralItem
import com.example.data.ListingItem
import com.example.data.NoteType
import com.example.data.ReferralRequestItem
import com.example.data.ReferralStatus
import com.example.data.SessionNoteItem
import com.example.data.SessionRequestItem
import com.example.data.SessionStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VerificationDocType
import com.example.data.VerificationStatus
import com.example.data.WalletTransactionItem
import com.example.data.WalletTxType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val handle: String = "",
    val role: String = UserRole.STUDENT.name,
    val primaryDivision: String = Division.HOME_TUTORING.name,
    val specialty: String = "",
    val bio: String = "",
    val avatarColorIndex: Long = 0L,
    val city: String = "",
    val phone: String = "",
    val headline: String = "",
    val experienceYears: Long = 0L,
    val portfolioUrl: String = "",
    val workingProfessional: Boolean = false,
    val companyName: String = "",
    val jobTitle: String = "",
    val workDomain: String = "",
    val xpPoints: Long = 0L,
    val streakCount: Long = 0L,
    val longestStreak: Long = 0L,
    val lastGoalDate: String = "",
    val perkBalance: Long = 0L,
    val lifetimePerkEarned: Long = 0L,
    val unlockedBadges: List<String> = emptyList(),
    val redeemedPerks: List<String> = emptyList(),
    val verificationStatus: String = VerificationStatus.NONE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): UserProfile {
        val safeRole = enumValues<UserRole>().firstOrNull { it.name == role } ?: UserRole.STUDENT
        val safeDivision = enumValues<Division>().firstOrNull { it.name == primaryDivision }
            ?: safeRole.defaultDivision
        val safeVerification = enumValues<VerificationStatus>().firstOrNull { it.name == verificationStatus }
            ?: VerificationStatus.NONE
        return UserProfile(
            id = id.ifBlank { userId },
            fullName = fullName.ifBlank { "SkillShare Member" },
            handle = handle.ifBlank { "member" },
            role = safeRole,
            primaryDivision = safeDivision,
            specialty = specialty,
            bio = bio,
            avatarColorIndex = avatarColorIndex.toInt().coerceIn(0, 4),
            hasPin = false,
            createdAt = (createdAt ?: updatedAt)?.toDate()?.time ?: 0L,
            city = city,
            phone = phone,
            headline = headline,
            experienceYears = experienceYears.toInt().coerceIn(0, 60),
            portfolioUrl = portfolioUrl,
            workingProfessional = workingProfessional,
            companyName = companyName,
            jobTitle = jobTitle,
            workDomain = workDomain,
            xpPoints = xpPoints.toInt().coerceAtLeast(0),
            streakCount = streakCount.toInt().coerceAtLeast(0),
            longestStreak = longestStreak.toInt().coerceAtLeast(0),
            lastGoalDate = lastGoalDate,
            perkBalance = perkBalance.toInt().coerceAtLeast(0),
            lifetimePerkEarned = lifetimePerkEarned.toInt().coerceAtLeast(0),
            unlockedBadges = unlockedBadges,
            redeemedPerks = redeemedPerks,
            verificationStatus = safeVerification,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreVerification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val documentType: String = VerificationDocType.GOVERNMENT_ID.name,
    val issuer: String = "",
    val maskedNumber: String = "",
    val expiryDate: String = "",
    val fileName: String = "",
    val localPreviewUri: String = "",
    val checklistReadable: Boolean = false,
    val checklistNameMatches: Boolean = false,
    val checklistValidDate: Boolean = false,
    val checklistCompleted: Boolean = false,
    val status: String = VerificationStatus.PENDING_REVIEW.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): DocumentVerificationItem {
        val safeDocType = enumValues<VerificationDocType>().firstOrNull { it.name == documentType }
            ?: VerificationDocType.GOVERNMENT_ID
        val safeStatus = enumValues<VerificationStatus>().firstOrNull { it.name == status }
            ?: VerificationStatus.PENDING_REVIEW
        return DocumentVerificationItem(
            id = id,
            userId = userId,
            documentType = safeDocType,
            issuer = issuer,
            maskedNumber = maskedNumber,
            expiryDate = expiryDate,
            fileName = fileName,
            localPreviewUri = localPreviewUri,
            checklistReadable = checklistReadable,
            checklistNameMatches = checklistNameMatches,
            checklistValidDate = checklistValidDate,
            checklistCompleted = checklistCompleted,
            status = safeStatus,
            updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreDailyProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val completedGoalIds: List<String> = emptyList(),
    val xpEarnedToday: Long = 0L,
    val creditsEarnedToday: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): DailyProgressItem = DailyProgressItem(
        dateKey = dateKey.ifBlank { id },
        completedGoalIds = completedGoalIds,
        xpEarnedToday = xpEarnedToday.toInt().coerceAtLeast(0),
        creditsEarnedToday = creditsEarnedToday.toInt().coerceAtLeast(0),
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreWalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = WalletTxType.EARN_GOAL.name,
    val title: String = "",
    val amount: Long = 0L,
    val balanceAfter: Long = 0L,
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toDomain(): WalletTransactionItem {
        val safeType = enumValues<WalletTxType>().firstOrNull { it.name == type }
            ?: WalletTxType.EARN_GOAL
        return WalletTransactionItem(
            id = id,
            type = safeType,
            title = title,
            amount = amount.toInt(),
            balanceAfter = balanceAfter.toInt().coerceAtLeast(0),
            referenceId = referenceId,
            createdAt = createdAt?.toDate()?.time ?: 0L,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreJobReferral(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerAvatarColorIndex: Long = 0L,
    val companyName: String = "",
    val jobTitle: String = "",
    val category: String = "",
    val location: String = "",
    val workMode: String = "Remote",
    val experienceLevel: String = "Mid-level",
    val perkBonusLabel: String = "",
    val perkCreditsReward: Long = 100L,
    val description: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): JobReferralItem = JobReferralItem(
        id = id,
        ownerId = ownerId,
        ownerName = ownerName,
        ownerAvatarColorIndex = ownerAvatarColorIndex.toInt().coerceIn(0, 4),
        companyName = companyName,
        jobTitle = jobTitle,
        category = category,
        location = location,
        workMode = workMode,
        experienceLevel = experienceLevel,
        perkBonusLabel = perkBonusLabel,
        perkCreditsReward = perkCreditsReward.toInt().coerceIn(10, 500),
        description = description,
        isActive = active,
        createdAt = (createdAt ?: updatedAt)?.toDate()?.time ?: 0L,
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreReferralRequest(
    @DocumentId val id: String = "",
    val referralId: String = "",
    val companyName: String = "",
    val jobTitle: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val memberUids: List<String> = emptyList(),
    val introNote: String = "",
    val portfolioUrl: String = "",
    val status: String = ReferralStatus.PENDING.name,
    val rewardAwarded: Boolean = false,
    val perkCreditsReward: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): ReferralRequestItem {
        val safeStatus = enumValues<ReferralStatus>().firstOrNull { it.name == status }
            ?: ReferralStatus.PENDING
        return ReferralRequestItem(
            id = id,
            referralId = referralId,
            companyName = companyName,
            jobTitle = jobTitle,
            ownerId = ownerId,
            ownerName = ownerName,
            requesterId = requesterId,
            requesterName = requesterName,
            introNote = introNote,
            portfolioUrl = portfolioUrl,
            status = safeStatus,
            rewardAwarded = rewardAwarded,
            perkCreditsReward = perkCreditsReward.toInt().coerceIn(10, 500),
            updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerRole: String = UserRole.TEACHER.name,
    val ownerAvatarColorIndex: Long = 0L,
    val division: String = Division.HOME_TUTORING.name,
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val level: String = "All Levels",
    val format: String = "Flexible",
    val durationLabel: String = "60 min",
    val feeLabel: String = "",
    val amount: Long = 0L,
    val location: String = "Flexible",
    val mode: String = "HYBRID",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): ListingItem {
        val safeRole = enumValues<UserRole>().firstOrNull { it.name == ownerRole } ?: UserRole.TEACHER
        val safeDivision = enumValues<Division>().firstOrNull { it.name == division }
            ?: safeRole.defaultDivision
        val safeMode = enumValues<com.example.data.SessionMode>().firstOrNull { it.name == mode }
            ?: com.example.data.SessionMode.HYBRID
        return ListingItem(
            id = id,
            ownerId = ownerId,
            ownerName = ownerName,
            ownerRole = safeRole,
            ownerAvatarColorIndex = ownerAvatarColorIndex.toInt().coerceIn(0, 4),
            division = safeDivision,
            title = title,
            category = category,
            description = description,
            level = level,
            format = format,
            durationLabel = durationLabel,
            feeLabel = feeLabel,
            isActive = active,
            createdAt = (createdAt ?: updatedAt)?.toDate()?.time ?: 0L,
            amount = amount.toInt().coerceAtLeast(0),
            location = location.ifBlank { "Flexible" },
            mode = safeMode,
            isShowcase = false,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreSession(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingCategory: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostAvatarColorIndex: Long = 0L,
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterAvatarColorIndex: Long = 0L,
    val memberUids: List<String> = emptyList(),
    val division: String = Division.HOME_TUTORING.name,
    val preferredSlot: String = "",
    val message: String = "",
    val status: String = SessionStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(notes: List<SessionNoteItem> = emptyList()): SessionRequestItem {
        val safeDivision = enumValues<Division>().firstOrNull { it.name == division }
            ?: Division.HOME_TUTORING
        val safeStatus = enumValues<SessionStatus>().firstOrNull { it.name == status }
            ?: SessionStatus.PENDING
        return SessionRequestItem(
            id = id,
            listingId = listingId,
            listingTitle = listingTitle,
            listingCategory = listingCategory,
            hostId = hostId,
            hostName = hostName,
            hostAvatarColorIndex = hostAvatarColorIndex.toInt().coerceIn(0, 4),
            requesterId = requesterId,
            requesterName = requesterName,
            requesterAvatarColorIndex = requesterAvatarColorIndex.toInt().coerceIn(0, 4),
            division = safeDivision,
            preferredSlot = preferredSlot,
            message = message,
            status = safeStatus,
            updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
            notes = notes,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreSessionNote(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = UserRole.STUDENT.name,
    val memberUids: List<String> = emptyList(),
    val noteType: String = NoteType.STUDENT_REFLECTION.name,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toDomain(): SessionNoteItem {
        val safeRole = enumValues<UserRole>().firstOrNull { it.name == authorRole } ?: UserRole.STUDENT
        val safeType = enumValues<NoteType>().firstOrNull { it.name == noteType }
            ?: NoteType.STUDENT_REFLECTION
        return SessionNoteItem(
            id = id,
            requestId = sessionId,
            authorId = authorId,
            authorName = authorName,
            authorRole = safeRole,
            noteType = safeType,
            content = content,
            createdAt = createdAt?.toDate()?.time ?: 0L,
        )
    }
}
