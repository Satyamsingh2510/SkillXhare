package com.example.data.firebase

import com.example.data.DailyGoalDefinition
import com.example.data.DailyProgressItem
import com.example.data.DocumentVerificationItem
import com.example.data.GrowthCatalog
import com.example.data.JobReferralItem
import com.example.data.PerkCatalogItem
import com.example.data.ReferralRequestItem
import com.example.data.ReferralStatus
import com.example.data.UserProfile
import com.example.data.VerificationDocType
import com.example.data.VerificationStatus
import com.example.data.WalletTransactionItem
import com.example.data.WalletTxType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Handles Firestore flows and atomic batch mutations for:
 * - Document Verification records (/users/{uid}/verifications)
 * - Daily Goals & Streaks (/users/{uid}/dailyProgress/{yyyy-MM-dd})
 * - Perk Wallet Ledger (/users/{uid}/walletLedger)
 * - Working Professional Job Referrals (/referrals & /referralRequests)
 */
class FirestoreGrowthRepository(
    private val db: FirebaseFirestore,
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Cloud Firestore."
        }
        return uid
    }

    fun observeVerifications(userId: String): Flow<List<DocumentVerificationItem>> =
        db.collection("users").document(userId)
            .collection("verifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestoreVerification::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toDomain() }
                    .sortedByDescending { it.updatedAt }
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "users/$userId/verifications", userId)
                throw error
            }

    fun observeTodayProgress(userId: String, dateKey: String): Flow<DailyProgressItem> =
        db.collection("users").document(userId)
            .collection("dailyProgress")
            .document(dateKey)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) DailyProgressItem(dateKey = dateKey)
                else snap.toObject(
                    FirestoreDailyProgress::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )?.toDomain() ?: DailyProgressItem(dateKey = dateKey)
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.GET, "users/$userId/dailyProgress/$dateKey", userId)
                throw error
            }

    fun observeWalletLedger(userId: String): Flow<List<WalletTransactionItem>> =
        db.collection("users").document(userId)
            .collection("walletLedger")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestoreWalletTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toDomain() }
                    .sortedByDescending { it.createdAt }
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "users/$userId/walletLedger", userId)
                throw error
            }

    fun observeReferrals(currentUserId: String): Flow<List<JobReferralItem>> {
        val activeFlow = db.collection("referrals")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestoreJobReferral::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toDomain() }
            }
        val ownedFlow = db.collection("referrals")
            .whereEqualTo("ownerId", currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestoreJobReferral::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toDomain() }
            }
        return combine(activeFlow, ownedFlow) { active, owned ->
            (owned + active).distinctBy { it.id }
                .sortedByDescending { it.createdAt }
        }.catch { error ->
            logIfFirestoreError(error, OperationType.LIST, "referrals", currentUserId)
            throw error
        }
    }

    fun observeReferralRequests(currentUserId: String): Flow<List<ReferralRequestItem>> =
        db.collection("referralRequests")
            .whereArrayContains("memberUids", currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestoreReferralRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toDomain() }
                    .sortedByDescending { it.updatedAt }
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "referralRequests", currentUserId)
                throw error
            }

    // ---------- Document Verification ----------

    suspend fun submitVerification(
        actor: UserProfile,
        documentType: VerificationDocType,
        issuer: String,
        maskedNumber: String,
        expiryDate: String,
        fileName: String,
        localPreviewUri: String,
        checklistReadable: Boolean,
        checklistNameMatches: Boolean,
        checklistValidDate: Boolean,
    ): Result<VerificationStatus> {
        var docPath = "users/unauthenticated/verifications"
        return try {
            val uid = requireUserId()
            val cleanIssuer = issuer.trim()
            val cleanNumber = maskedNumber.trim()
            require(cleanIssuer.length in 2..80) { "Issuer must be 2 to 80 characters." }
            require(cleanNumber.length in 2..32) { "Document reference must be 2 to 32 characters." }

            val checklistDone = checklistReadable && checklistNameMatches && checklistValidDate
            val status = if (checklistDone) {
                VerificationStatus.CHECKLIST_COMPLETE
            } else {
                VerificationStatus.PENDING_REVIEW
            }

            val userRef = db.collection("users").document(uid)
            val docRef = userRef.collection("verifications").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "documentType" to documentType.name,
                "issuer" to cleanIssuer,
                "maskedNumber" to cleanNumber,
                "checklistReadable" to checklistReadable,
                "checklistNameMatches" to checklistNameMatches,
                "checklistValidDate" to checklistValidDate,
                "checklistCompleted" to checklistDone,
                "status" to status.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            expiryDate.trim().take(24).takeIf { it.isNotEmpty() }?.let { payload["expiryDate"] = it }
            fileName.trim().take(120).takeIf { it.isNotEmpty() }?.let { payload["fileName"] = it }
            localPreviewUri.trim().take(500).takeIf { it.isNotEmpty() }?.let { payload["localPreviewUri"] = it }

            val nextOverall = if (actor.verificationStatus == VerificationStatus.CHECKLIST_COMPLETE || checklistDone) {
                VerificationStatus.CHECKLIST_COMPLETE
            } else {
                VerificationStatus.PENDING_REVIEW
            }
            val nextBadges = GrowthCatalog.computeUnlockedBadges(
                existing = actor.unlockedBadges,
                streakCount = actor.streakCount,
                verificationStatus = nextOverall,
                workingProfessional = actor.workingProfessional,
                lifetimePerkEarned = actor.lifetimePerkEarned,
                completedAnyGoal = actor.lastGoalDate.isNotBlank(),
            )

            val batch = db.batch()
            batch.set(docRef, payload)
            batch.update(
                userRef,
                mapOf(
                    "verificationStatus" to nextOverall.name,
                    "unlockedBadges" to nextBadges,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteVerification(docId: String): Result<Unit> {
        var docPath = "users/unauthenticated/verifications/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("verifications").document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---------- Daily Goals, Streak & Perk Wallet ----------

    suspend fun completeDailyGoal(
        actor: UserProfile,
        goal: DailyGoalDefinition,
        currentProgress: DailyProgressItem,
    ): Result<Boolean> {
        var docPath = "users/unauthenticated/dailyProgress"
        return try {
            val uid = requireUserId()
            val today = GrowthCatalog.todayKey()
            val yesterday = GrowthCatalog.yesterdayKey()

            if (goal.id in currentProgress.completedGoalIds) {
                return Result.success(false)
            }

            val updatedIds = (currentProgress.completedGoalIds + goal.id).distinct().take(12)
            val isFirstGoalToday = currentProgress.completedGoalIds.isEmpty()

            val nextStreak = when {
                !isFirstGoalToday -> actor.streakCount.coerceAtLeast(1)
                actor.lastGoalDate == today -> actor.streakCount.coerceAtLeast(1)
                actor.lastGoalDate == yesterday -> actor.streakCount + 1
                else -> 1
            }
            val nextLongest = maxOf(actor.longestStreak, nextStreak)
            val streakBonusCredits = if (isFirstGoalToday && nextStreak > 0 && nextStreak % 3 == 0) 20 else 0
            val totalCreditsEarned = goal.creditReward + streakBonusCredits
            val nextXp = actor.xpPoints + goal.xpReward
            val nextBalance = actor.perkBalance + totalCreditsEarned
            val nextLifetime = actor.lifetimePerkEarned + totalCreditsEarned
            val nextBadges = GrowthCatalog.computeUnlockedBadges(
                existing = actor.unlockedBadges,
                streakCount = nextStreak,
                verificationStatus = actor.verificationStatus,
                workingProfessional = actor.workingProfessional,
                lifetimePerkEarned = nextLifetime,
                completedAnyGoal = true,
            )

            val userRef = db.collection("users").document(uid)
            val progressRef = userRef.collection("dailyProgress").document(today)
            val txRef = userRef.collection("walletLedger").document()
            docPath = progressRef.path

            val batch = db.batch()
            batch.set(
                progressRef,
                mapOf(
                    "userId" to uid,
                    "dateKey" to today,
                    "completedGoalIds" to updatedIds,
                    "xpEarnedToday" to (currentProgress.xpEarnedToday + goal.xpReward).coerceAtMost(500),
                    "creditsEarnedToday" to (currentProgress.creditsEarnedToday + totalCreditsEarned).coerceAtMost(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
                SetOptions.merge(),
            )
            batch.update(
                userRef,
                mapOf(
                    "xpPoints" to nextXp,
                    "streakCount" to nextStreak,
                    "longestStreak" to nextLongest,
                    "lastGoalDate" to today,
                    "perkBalance" to nextBalance,
                    "lifetimePerkEarned" to nextLifetime,
                    "unlockedBadges" to nextBadges,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to if (streakBonusCredits > 0) WalletTxType.EARN_STREAK.name else WalletTxType.EARN_GOAL.name,
                    "title" to if (streakBonusCredits > 0) {
                        "${goal.title} (+$streakBonusCredits streak bonus)"
                    } else {
                        goal.title
                    }.take(100),
                    "amount" to totalCreditsEarned,
                    "balanceAfter" to nextBalance,
                    "referenceId" to "$today:${goal.id}",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(streakBonusCredits > 0)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun redeemPerk(
        actor: UserProfile,
        perk: PerkCatalogItem,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/walletLedger"
        return try {
            val uid = requireUserId()
            check(actor.perkBalance >= perk.costCredits) {
                "Need ${perk.costCredits} credits to redeem ${perk.title}."
            }
            val nextBalance = actor.perkBalance - perk.costCredits
            val nextRedeemed = (actor.redeemedPerks + perk.id).distinct().take(30)

            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("walletLedger").document()
            docPath = txRef.path

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "perkBalance" to nextBalance,
                    "redeemedPerks" to nextRedeemed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to WalletTxType.REDEEM_PERK.name,
                    "title" to "Redeemed: ${perk.title}".take(100),
                    "amount" to -perk.costCredits,
                    "balanceAfter" to nextBalance,
                    "referenceId" to perk.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ---------- Working Professional Job Referrals ----------

    suspend fun createReferral(
        actor: UserProfile,
        companyName: String,
        jobTitle: String,
        category: String,
        location: String,
        workMode: String,
        experienceLevel: String,
        perkBonusLabel: String,
        perkCreditsReward: Int,
        description: String,
    ): Result<String> {
        var docPath = "referrals"
        return try {
            val uid = requireUserId()
            check(actor.workingProfessional) {
                "Enable the Working Professional toggle in Profile before posting referrals."
            }
            val cleanCompany = companyName.trim()
            val cleanTitle = jobTitle.trim()
            val cleanDesc = description.trim()
            val cleanLocation = location.trim().ifEmpty { "Remote" }.take(60)
            val cleanPerkLabel = perkBonusLabel.trim().ifEmpty { "+$perkCreditsReward Credits" }.take(60)
            val boundedCredits = perkCreditsReward.coerceIn(10, 500)

            require(cleanCompany.length in 2..80) { "Company name must be 2 to 80 characters." }
            require(cleanTitle.length in 3..80) { "Job title must be 3 to 80 characters." }
            require(cleanDesc.length in 10..600) { "Description must be 10 to 600 characters." }

            val docRef = db.collection("referrals").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to actor.fullName.take(60),
                    "ownerAvatarColorIndex" to actor.avatarColorIndex,
                    "companyName" to cleanCompany,
                    "jobTitle" to cleanTitle,
                    "category" to category.trim().ifEmpty { "Engineering" }.take(40),
                    "location" to cleanLocation,
                    "workMode" to workMode.trim().ifEmpty { "Remote" }.take(30),
                    "experienceLevel" to experienceLevel.trim().ifEmpty { "Mid-level" }.take(40),
                    "perkBonusLabel" to cleanPerkLabel,
                    "perkCreditsReward" to boundedCredits,
                    "description" to cleanDesc,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReferral(actor: UserProfile, referral: JobReferralItem): Result<Unit> {
        var docPath = "referrals/${referral.id}"
        return try {
            val uid = requireUserId()
            check(referral.ownerId == uid && referral.ownerId == actor.id) {
                "Only the owner can delete this referral."
            }
            val ref = db.collection("referrals").document(referral.id)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun requestReferral(
        actor: UserProfile,
        referral: JobReferralItem,
        introNote: String,
        portfolioUrl: String,
    ): Result<String> {
        var docPath = "referralRequests"
        return try {
            val uid = requireUserId()
            check(referral.ownerId != uid) { "You cannot request a referral for your own posting." }
            check(referral.isActive) { "This referral opening is currently paused." }
            val cleanNote = introNote.trim()
            require(cleanNote.length in 5..400) { "Intro note must be 5 to 400 characters." }

            val docRef = db.collection("referralRequests").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "referralId" to referral.id,
                "companyName" to referral.companyName.take(80),
                "jobTitle" to referral.jobTitle.take(80),
                "ownerId" to referral.ownerId,
                "ownerName" to referral.ownerName.take(60),
                "requesterId" to uid,
                "requesterName" to actor.fullName.take(60),
                "memberUids" to listOf(referral.ownerId, uid),
                "introNote" to cleanNote,
                "status" to ReferralStatus.PENDING.name,
                "rewardAwarded" to false,
                "perkCreditsReward" to referral.perkCreditsReward.coerceIn(10, 500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            portfolioUrl.trim().take(200).takeIf { it.isNotEmpty() }?.let { payload["portfolioUrl"] = it }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun transitionReferralRequest(
        actor: UserProfile,
        request: ReferralRequestItem,
        targetStatus: ReferralStatus,
    ): Result<Int> {
        var docPath = "referralRequests/${request.id}"
        return try {
            val uid = requireUserId()
            val isOwner = request.ownerId == uid
            val isRequester = request.requesterId == uid
            val allowed = when (targetStatus) {
                ReferralStatus.REFERRED -> isOwner && request.status == ReferralStatus.PENDING
                ReferralStatus.INTERVIEWING -> isOwner && request.status == ReferralStatus.REFERRED
                ReferralStatus.HIRED -> isOwner && (request.status == ReferralStatus.REFERRED || request.status == ReferralStatus.INTERVIEWING)
                ReferralStatus.DECLINED -> isOwner && request.status in setOf(
                    ReferralStatus.PENDING, ReferralStatus.REFERRED, ReferralStatus.INTERVIEWING
                )
                ReferralStatus.CANCELLED -> isRequester && request.status == ReferralStatus.PENDING
                ReferralStatus.PENDING -> false
            }
            check(allowed) { "Status transition not permitted for your account." }

            val shouldAwardPerk = isOwner &&
                !request.rewardAwarded &&
                (targetStatus == ReferralStatus.REFERRED || targetStatus == ReferralStatus.HIRED)
            val creditsToAward = if (shouldAwardPerk) request.perkCreditsReward.coerceIn(10, 500) else 0

            val reqRef = db.collection("referralRequests").document(request.id)
            docPath = reqRef.path
            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to targetStatus.name,
                    "rewardAwarded" to (request.rewardAwarded || shouldAwardPerk),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (shouldAwardPerk) {
                val userRef = db.collection("users").document(uid)
                val txRef = userRef.collection("walletLedger").document()
                val nextBalance = actor.perkBalance + creditsToAward
                val nextLifetime = actor.lifetimePerkEarned + creditsToAward
                val nextBadges = GrowthCatalog.computeUnlockedBadges(
                    existing = actor.unlockedBadges,
                    streakCount = actor.streakCount,
                    verificationStatus = actor.verificationStatus,
                    workingProfessional = actor.workingProfessional,
                    lifetimePerkEarned = nextLifetime,
                    completedAnyGoal = actor.lastGoalDate.isNotBlank(),
                )
                batch.update(
                    userRef,
                    mapOf(
                        "perkBalance" to nextBalance,
                        "lifetimePerkEarned" to nextLifetime,
                        "unlockedBadges" to nextBadges,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to WalletTxType.EARN_REFERRAL.name,
                        "title" to "Referral perk: ${request.companyName}".take(100),
                        "amount" to creditsToAward,
                        "balanceAfter" to nextBalance,
                        "referenceId" to request.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(creditsToAward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun logIfFirestoreError(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
