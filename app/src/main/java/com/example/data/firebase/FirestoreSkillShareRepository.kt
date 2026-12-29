package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.Division
import com.example.data.ListingItem
import com.example.data.NoteType
import com.example.data.RolePermissionPolicy
import com.example.data.SessionNoteItem
import com.example.data.SessionRequestItem
import com.example.data.SessionStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore repository backed by the provisioned named database ID
 * (`R.string.firestore_database_id`). Enforces fail-fast auth checks,
 * RolePermissionPolicy pre-flight validation, structured JSON error logging,
 * server timestamps, and aligned list queries matching `firestore.rules`.
 */
class FirestoreSkillShareRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Cloud Firestore."
        }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )?.toDomain()
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.GET, "users/$userId", userId)
                throw error
            }

    fun observeDivisionCatalog(division: Division, currentUserId: String): Flow<List<ListingItem>> {
        // Query 1: Active listings in the selected division (matches `resource.data.active == true`)
        val activeFlow = db.collection("listings")
            .whereEqualTo("division", division.name)
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestoreListing::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toDomain() }
            }

        // Query 2: Caller's own listings including paused ones (matches `resource.data.ownerId == uid`)
        val ownedFlow = db.collection("listings")
            .whereEqualTo("ownerId", currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestoreListing::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toDomain() }
            }

        return combine(activeFlow, ownedFlow) { active, owned ->
            (owned + active).distinctBy { it.id }
                .sortedByDescending { it.createdAt }
        }.catch { error ->
            logIfFirestoreError(error, OperationType.LIST, "listings", currentUserId)
            throw error
        }
    }

    fun observeMyOwnedListings(currentUserId: String): Flow<List<ListingItem>> =
        db.collection("listings")
            .whereEqualTo("ownerId", currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestoreListing::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toDomain() }
                    .sortedByDescending { it.createdAt }
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "listings", currentUserId)
                throw error
            }

    fun observeSessionsForUser(currentUserId: String): Flow<List<SessionRequestItem>> =
        db.collection("sessions")
            .whereArrayContains("memberUids", currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    FirestoreSession::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toDomain() }
                    .sortedByDescending { it.updatedAt }
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "sessions", currentUserId)
                throw error
            }

    fun observeSessionNotes(sessionId: String, currentUserId: String): Flow<List<SessionNoteItem>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId) { "Signed-in user changed." }
        emitAll(
            db.collection("sessions").document(sessionId)
                .collection("notes")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FirestoreSessionNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toDomain() }
                        .sortedBy { it.createdAt }
                }
                .catch { error ->
                    logIfFirestoreError(error, OperationType.LIST, "sessions/$sessionId/notes", uid)
                    throw error
                }
        )
    }

    suspend fun createUserProfile(
        fullName: String,
        handle: String,
        role: UserRole,
        specialty: String,
        bio: String,
    ): Result<UserProfile> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanHandle = handle.trim().lowercase().removePrefix("@")
            val cleanSpecialty = specialty.trim()
            val cleanBio = bio.trim()

            require(cleanName.length in 2..60) { "Full name must be 2 to 60 characters." }
            require(cleanHandle.length in 3..32 && cleanHandle.matches(Regex("^[a-z0-9._\\-]+$"))) {
                "Handle must be 3 to 32 lowercase letters, digits, '.', '_' or '-'."
            }
            require(cleanSpecialty.length <= 80) { "Specialty must be 80 characters or fewer." }
            require(cleanBio.length <= 240) { "Bio must be 240 characters or fewer." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val colorIndex = (uid.hashCode() and 0x7FFFFFFF) % 5
            val payload = mapOf(
                "userId" to uid,
                "fullName" to cleanName,
                "handle" to cleanHandle,
                "role" to role.name,
                "primaryDivision" to role.defaultDivision.name,
                "specialty" to cleanSpecialty,
                "bio" to cleanBio,
                "avatarColorIndex" to colorIndex,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(
                UserProfile(
                    id = uid,
                    fullName = cleanName,
                    handle = cleanHandle,
                    role = role,
                    primaryDivision = role.defaultDivision,
                    specialty = cleanSpecialty,
                    bio = cleanBio,
                    avatarColorIndex = colorIndex,
                    hasPin = false,
                    createdAt = System.currentTimeMillis(),
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(
        fullName: String,
        handle: String,
        specialty: String,
        bio: String,
        city: String = "",
        phone: String = "",
        headline: String = "",
        experienceYears: Int = 0,
        portfolioUrl: String = "",
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanHandle = handle.trim().lowercase().removePrefix("@")
            require(cleanName.length in 2..60) { "Full name must be 2 to 60 characters." }
            require(cleanHandle.length in 3..32 && cleanHandle.matches(Regex("^[a-z0-9._\\-]+$"))) {
                "Invalid handle format."
            }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "fullName" to cleanName,
                    "handle" to cleanHandle,
                    "specialty" to specialty.trim().take(80),
                    "bio" to bio.trim().take(240),
                    "city" to city.trim().take(60),
                    "phone" to phone.trim().take(24),
                    "headline" to headline.trim().take(80),
                    "experienceYears" to experienceYears.coerceIn(0, 60),
                    "portfolioUrl" to portfolioUrl.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateWorkingProfessionalStatus(
        actor: UserProfile,
        enabled: Boolean,
        companyName: String,
        jobTitle: String,
        workDomain: String,
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanCompany = companyName.trim().take(80)
            val cleanJob = jobTitle.trim().take(80)
            val cleanDomain = workDomain.trim().take(80)
            if (enabled) {
                require(cleanCompany.length >= 2) { "Enter your company name (at least 2 characters)." }
                require(cleanJob.length >= 2) { "Enter your current job title." }
            }
            val nextBadges = com.example.data.GrowthCatalog.computeUnlockedBadges(
                existing = actor.unlockedBadges,
                streakCount = actor.streakCount,
                verificationStatus = actor.verificationStatus,
                workingProfessional = enabled,
                lifetimePerkEarned = actor.lifetimePerkEarned,
                completedAnyGoal = actor.lastGoalDate.isNotBlank(),
            )
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "workingProfessional" to enabled,
                    "companyName" to cleanCompany,
                    "jobTitle" to cleanJob,
                    "workDomain" to cleanDomain,
                    "unlockedBadges" to nextBadges,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun createListing(
        actor: UserProfile,
        division: Division,
        title: String,
        category: String,
        description: String,
        level: String,
        format: String,
        durationLabel: String,
        feeLabel: String,
        amount: Int = 0,
        location: String = "Flexible",
        mode: com.example.data.SessionMode = com.example.data.SessionMode.HYBRID,
    ): Result<String> {
        var docPath = "listings"
        return try {
            val uid = requireUserId()
            check(RolePermissionPolicy.canCreateListing(actor.role, division)) {
                "${actor.role.displayName} accounts cannot publish in ${division.displayName}."
            }
            val cleanTitle = title.trim()
            val cleanCategory = category.trim().ifEmpty { division.categories.first() }
            val cleanDesc = description.trim()
            val cleanLevel = level.trim().ifEmpty { "All Levels" }.take(30)
            val cleanFormat = format.trim().ifEmpty { mode.displayName }.take(30)
            val cleanDuration = durationLabel.trim().ifEmpty { "60 min" }.take(30)
            val cleanAmount = amount.coerceIn(0, 100000)
            val cleanLocation = location.trim().ifEmpty { actor.city.ifBlank { "Online" } }.take(80)
            val cleanFee = feeLabel.trim().ifEmpty {
                when {
                    cleanAmount > 0 -> "₹$cleanAmount / session"
                    division == Division.SKILL_SHARE -> "₹0 • Skill Swap"
                    else -> "₹450 / hr"
                }
            }.take(30)

            require(cleanTitle.length in 4..80) { "Title must be 4 to 80 characters." }
            require(cleanDesc.length in 10..500) { "Description must be 10 to 500 characters." }

            val docRef = db.collection("listings").document()
            docPath = docRef.path
            val payload = mapOf(
                "ownerId" to uid,
                "ownerName" to actor.fullName.take(60),
                "ownerRole" to actor.role.name,
                "ownerAvatarColorIndex" to actor.avatarColorIndex,
                "division" to division.name,
                "title" to cleanTitle,
                "category" to cleanCategory.take(40),
                "description" to cleanDesc,
                "level" to cleanLevel,
                "format" to cleanFormat,
                "durationLabel" to cleanDuration,
                "feeLabel" to cleanFee,
                "amount" to cleanAmount,
                "location" to cleanLocation,
                "mode" to mode.name,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListing(
        actor: UserProfile,
        existing: ListingItem,
        title: String,
        category: String,
        description: String,
        level: String,
        format: String,
        durationLabel: String,
        feeLabel: String,
        active: Boolean,
        amount: Int = existing.amount,
        location: String = existing.location,
        mode: com.example.data.SessionMode = existing.mode,
    ): Result<Unit> {
        var docPath = "listings/${existing.id}"
        return try {
            val uid = requireUserId()
            check(existing.ownerId == uid && RolePermissionPolicy.canEditListing(actor, existing)) {
                "Only the owner can edit this listing."
            }
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            require(cleanTitle.length in 4..80) { "Title must be 4 to 80 characters." }
            require(cleanDesc.length in 10..500) { "Description must be 10 to 500 characters." }

            val docRef = db.collection("listings").document(existing.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "ownerName" to actor.fullName.take(60),
                    "ownerAvatarColorIndex" to actor.avatarColorIndex,
                    "title" to cleanTitle,
                    "category" to category.trim().ifEmpty { existing.category }.take(40),
                    "description" to cleanDesc,
                    "level" to level.trim().ifEmpty { existing.level }.take(30),
                    "format" to format.trim().ifEmpty { existing.format }.take(30),
                    "durationLabel" to durationLabel.trim().ifEmpty { existing.durationLabel }.take(30),
                    "feeLabel" to feeLabel.trim().ifEmpty { existing.feeLabel }.take(30),
                    "amount" to amount.coerceIn(0, 100000),
                    "location" to location.trim().ifEmpty { existing.location }.take(80),
                    "mode" to mode.name,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteListing(actor: UserProfile, existing: ListingItem): Result<Unit> {
        var docPath = "listings/${existing.id}"
        return try {
            val uid = requireUserId()
            check(existing.ownerId == uid && RolePermissionPolicy.canDeleteListing(actor, existing)) {
                "You do not have permission to delete this listing."
            }
            val docRef = db.collection("listings").document(existing.id)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun requestSession(
        actor: UserProfile,
        listing: ListingItem,
        preferredSlot: String,
        message: String,
    ): Result<String> {
        var docPath = "sessions"
        return try {
            val uid = requireUserId()
            check(RolePermissionPolicy.canRequestSession(actor, listing)) {
                RolePermissionPolicy.requestDenialReason(actor, listing)
            }
            val cleanSlot = preferredSlot.trim()
            require(cleanSlot.length in 4..60) { "Preferred day & time must be 4 to 60 characters." }

            val docRef = db.collection("sessions").document()
            docPath = docRef.path
            val payload = mapOf(
                "listingId" to listing.id,
                "listingTitle" to listing.title.take(80),
                "listingCategory" to listing.category.take(40),
                "hostId" to listing.ownerId,
                "hostName" to listing.ownerName.take(60),
                "hostAvatarColorIndex" to listing.ownerAvatarColorIndex,
                "requesterId" to uid,
                "requesterName" to actor.fullName.take(60),
                "requesterAvatarColorIndex" to actor.avatarColorIndex,
                "memberUids" to listOf(listing.ownerId, uid),
                "division" to listing.division.name,
                "preferredSlot" to cleanSlot,
                "message" to message.trim().ifEmpty { "Looking forward to learning together!" }.take(300),
                "status" to SessionStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun transitionSessionStatus(
        actor: UserProfile,
        session: SessionRequestItem,
        targetStatus: SessionStatus,
    ): Result<Unit> {
        var docPath = "sessions/${session.id}"
        return try {
            requireUserId()
            val allowed = when (targetStatus) {
                SessionStatus.ACCEPTED, SessionStatus.DECLINED ->
                    RolePermissionPolicy.canAcceptOrDecline(actor, session)
                SessionStatus.COMPLETED ->
                    RolePermissionPolicy.canMarkComplete(actor, session)
                SessionStatus.CANCELLED ->
                    RolePermissionPolicy.canCancelRequest(actor, session)
                SessionStatus.PENDING -> false
            }
            check(allowed) {
                "Permission denied: ${actor.role.displayName} cannot move session to ${targetStatus.displayName}."
            }
            val docRef = db.collection("sessions").document(session.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to targetStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun addSessionNote(
        actor: UserProfile,
        session: SessionRequestItem,
        noteType: NoteType,
        content: String,
    ): Result<String> {
        var docPath = "sessions/${session.id}/notes"
        return try {
            val uid = requireUserId()
            val cleanContent = content.trim()
            require(cleanContent.length in 4..500) { "Note must be 4 to 500 characters." }
            check(RolePermissionPolicy.canAddNote(actor, session, noteType)) {
                "${actor.role.displayName} cannot post a ${noteType.displayName} note here."
            }
            val docRef = db.collection("sessions").document(session.id)
                .collection("notes").document()
            docPath = docRef.path
            val payload = mapOf(
                "sessionId" to session.id,
                "authorId" to uid,
                "authorName" to actor.fullName.take(60),
                "authorRole" to actor.role.name,
                "memberUids" to listOf(session.hostId, session.requesterId),
                "noteType" to noteType.name,
                "content" to cleanContent,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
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
