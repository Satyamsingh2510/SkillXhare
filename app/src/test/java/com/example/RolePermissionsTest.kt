package com.example

import com.example.data.Division
import com.example.data.ListingItem
import com.example.data.NoteType
import com.example.data.RolePermissionPolicy
import com.example.data.SessionRequestItem
import com.example.data.SessionStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.firebase.FirestoreListing
import com.example.data.firebase.FirestoreUserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RolePermissionsTest {

    private val aaravStudent = UserProfile(
        id = "uid_aarav", fullName = "Aarav Mehta", handle = "aarav.m",
        role = UserRole.STUDENT, primaryDivision = Division.HOME_TUTORING,
        specialty = "Physics & Guitar", bio = "", avatarColorIndex = 0,
    )
    private val priyaTeacher = UserProfile(
        id = "uid_priya", fullName = "Dr. Priya Nair", handle = "priya.nair",
        role = UserRole.TEACHER, primaryDivision = Division.HOME_TUTORING,
        specialty = "Physics", bio = "", avatarColorIndex = 1,
    )
    private val rohanTeacher = UserProfile(
        id = "uid_rohan", fullName = "Rohan Verma", handle = "rohan.v",
        role = UserRole.TEACHER, primaryDivision = Division.HOME_TUTORING,
        specialty = "English", bio = "", avatarColorIndex = 2,
    )
    private val kabirSharer = UserProfile(
        id = "uid_kabir", fullName = "Kabir Rao", handle = "kabir.r",
        role = UserRole.SKILL_SHARER, primaryDivision = Division.SKILL_SHARE,
        specialty = "Guitar", bio = "", avatarColorIndex = 3,
    )
    private val nehaPeerSharer = UserProfile(
        id = "uid_neha", fullName = "Neha Joshi", handle = "neha.j",
        role = UserRole.SKILL_SHARER, primaryDivision = Division.SKILL_SHARE,
        specialty = "Pottery", bio = "", avatarColorIndex = 4,
    )

    private val physicsListing = ListingItem(
        id = "l_phys", ownerId = priyaTeacher.id, ownerName = priyaTeacher.fullName,
        ownerRole = UserRole.TEACHER, ownerAvatarColorIndex = 1, division = Division.HOME_TUTORING,
        title = "Mechanics Lab", category = "Physics", description = "Forces and motion.",
        level = "Intermediate", format = "Home Visit", durationLabel = "60 min",
        feeLabel = "$18 / hr", isActive = true, createdAt = 0L,
    )
    private val guitarListing = ListingItem(
        id = "l_guitar", ownerId = kabirSharer.id, ownerName = kabirSharer.fullName,
        ownerRole = UserRole.SKILL_SHARER, ownerAvatarColorIndex = 3, division = Division.SKILL_SHARE,
        title = "First 5 Chords", category = "Music", description = "Acoustic guitar jam.",
        level = "Beginner", format = "Local Studio", durationLabel = "90 min",
        feeLabel = "Skill Swap", isActive = true, createdAt = 0L,
    )

    @Test
    fun divisionCreationLocksEnforcedPerRole() {
        assertFalse(RolePermissionPolicy.canCreateListing(UserRole.STUDENT, Division.HOME_TUTORING))
        assertFalse(RolePermissionPolicy.canCreateListing(UserRole.STUDENT, Division.SKILL_SHARE))
        assertTrue(RolePermissionPolicy.canCreateListing(UserRole.TEACHER, Division.HOME_TUTORING))
        assertFalse(RolePermissionPolicy.canCreateListing(UserRole.TEACHER, Division.SKILL_SHARE))
        assertFalse(RolePermissionPolicy.canCreateListing(UserRole.SKILL_SHARER, Division.HOME_TUTORING))
        assertTrue(RolePermissionPolicy.canCreateListing(UserRole.SKILL_SHARER, Division.SKILL_SHARE))
    }

    @Test
    fun ownershipAndBookingRulesEnforced() {
        assertTrue(RolePermissionPolicy.canEditListing(priyaTeacher, physicsListing))
        assertFalse(RolePermissionPolicy.canEditListing(rohanTeacher, physicsListing))

        // Student can book both divisions
        assertTrue(RolePermissionPolicy.canRequestSession(aaravStudent, physicsListing))
        assertTrue(RolePermissionPolicy.canRequestSession(aaravStudent, guitarListing))

        // Teacher cannot book either division
        assertFalse(RolePermissionPolicy.canRequestSession(rohanTeacher, physicsListing))
        assertFalse(RolePermissionPolicy.canRequestSession(priyaTeacher, guitarListing))

        // Skill-Sharer can peer-book Skill Share, NOT own listing or Home Tutoring
        assertFalse(RolePermissionPolicy.canRequestSession(kabirSharer, guitarListing))
        assertFalse(RolePermissionPolicy.canRequestSession(kabirSharer, physicsListing))
        assertTrue(RolePermissionPolicy.canRequestSession(nehaPeerSharer, guitarListing))
    }

    @Test
    fun sessionTransitionsAndNoteTypesMatchRoleMatrix() {
        val pendingTutoring = SessionRequestItem(
            id = "s1", listingId = physicsListing.id, listingTitle = physicsListing.title,
            listingCategory = "Physics", hostId = priyaTeacher.id, hostName = priyaTeacher.fullName,
            hostAvatarColorIndex = 1, requesterId = aaravStudent.id, requesterName = aaravStudent.fullName,
            requesterAvatarColorIndex = 0, division = Division.HOME_TUTORING,
            preferredSlot = "Sat, 10:00 AM", message = "Help with vectors",
            status = SessionStatus.PENDING, updatedAt = 0L,
        )

        assertTrue(RolePermissionPolicy.canAcceptOrDecline(priyaTeacher, pendingTutoring))
        assertFalse(RolePermissionPolicy.canAcceptOrDecline(rohanTeacher, pendingTutoring))
        assertFalse(RolePermissionPolicy.canAcceptOrDecline(aaravStudent, pendingTutoring))
        assertTrue(RolePermissionPolicy.canCancelRequest(aaravStudent, pendingTutoring))

        assertEquals(
            listOf(NoteType.HOMEWORK, NoteType.MENTOR_FEEDBACK),
            RolePermissionPolicy.allowedNoteTypes(priyaTeacher, pendingTutoring),
        )
        assertEquals(
            listOf(NoteType.STUDENT_REFLECTION),
            RolePermissionPolicy.allowedNoteTypes(aaravStudent, pendingTutoring),
        )
    }

    @Test
    fun firestoreDtoFallbacksHandleUnknownEnumsSafely() {
        val profile = FirestoreUserProfile(id = "u1", userId = "u1", role = "UNKNOWN_ROLE", primaryDivision = "BAD").toDomain()
        assertEquals(UserRole.STUDENT, profile.role)
        assertEquals(Division.HOME_TUTORING, profile.primaryDivision)

        val listing = FirestoreListing(id = "l1", ownerRole = "SKILL_SHARER", division = "SKILL_SHARE", active = false).toDomain()
        assertFalse(listing.isActive)
        assertEquals(Division.SKILL_SHARE, listing.division)

        val ver = com.example.data.firebase.FirestoreVerification(
            id = "v1", userId = "u1", documentType = "UNKNOWN_DOC", status = "BAD_STATUS"
        ).toDomain()
        assertEquals(com.example.data.VerificationDocType.GOVERNMENT_ID, ver.documentType)
        assertEquals(com.example.data.VerificationStatus.PENDING_REVIEW, ver.status)

        val tx = com.example.data.firebase.FirestoreWalletTransaction(
            id = "t1", userId = "u1", type = "UNKNOWN_TX", amount = 25L, balanceAfter = 50L
        ).toDomain()
        assertEquals(com.example.data.WalletTxType.EARN_GOAL, tx.type)
        assertEquals(50, tx.balanceAfter)

        val req = com.example.data.firebase.FirestoreReferralRequest(
            id = "r1", status = "UNKNOWN_REF_STATUS", perkCreditsReward = 9999L
        ).toDomain()
        assertEquals(com.example.data.ReferralStatus.PENDING, req.status)
        assertEquals(500, req.perkCreditsReward)
    }

    @Test
    fun growthCatalogComputesBadgesLevelsAndProGoals() {
        val proUser = aaravStudent.copy(
            workingProfessional = true,
            xpPoints = 450,
            streakCount = 3,
            lifetimePerkEarned = 120,
            verificationStatus = com.example.data.VerificationStatus.CHECKLIST_COMPLETE,
        )
        assertEquals(3, proUser.level)
        assertEquals(50, proUser.xpIntoCurrentLevel)

        val goals = com.example.data.GrowthCatalog.dailyGoalsFor(proUser)
        assertEquals(4, goals.size)
        assertTrue(goals.any { it.id == "pro_referral_check" })

        val badges = com.example.data.GrowthCatalog.computeUnlockedBadges(
            existing = emptyList(),
            streakCount = proUser.streakCount,
            verificationStatus = proUser.verificationStatus,
            workingProfessional = proUser.workingProfessional,
            lifetimePerkEarned = proUser.lifetimePerkEarned,
            completedAnyGoal = true,
        )
        assertTrue(badges.containsAll(listOf("first_step", "streak_3", "verified_docs", "working_pro", "first_perk")))
        assertFalse(badges.contains("streak_7"))
    }

    @Test
    fun showcaseCatalogAndVoucherCodesAreValid() {
        assertEquals(6, com.example.data.ShowcaseCatalog.Members.size)
        assertTrue(com.example.data.ShowcaseCatalog.Listings.all { it.isShowcase && it.location.isNotBlank() })
        assertTrue(com.example.data.ShowcaseCatalog.Listings.any { it.mode == com.example.data.SessionMode.ONLINE })
        assertTrue(com.example.data.ShowcaseCatalog.Listings.any { it.mode == com.example.data.SessionMode.OFFLINE })
        assertTrue(com.example.data.ShowcaseCatalog.Listings.any { it.mode == com.example.data.SessionMode.HYBRID })
        assertTrue(com.example.data.ShowcaseCatalog.Referrals.all { it.isShowcase })

        val codeA = com.example.data.GrowthCatalog.voucherCodeFor("discount_50", "uid_123")
        val codeB = com.example.data.GrowthCatalog.voucherCodeFor("discount_50", "uid_123")
        assertEquals(codeA, codeB)
        assertTrue(codeA.startsWith("SS-"))

        val mapped = FirestoreListing(
            id = "l_mode",
            ownerRole = "TEACHER",
            division = "HOME_TUTORING",
            amount = 550L,
            location = "Bengaluru",
            mode = "INVALID_MODE",
        ).toDomain()
        assertEquals(550, mapped.amount)
        assertEquals("Bengaluru", mapped.location)
        assertEquals(com.example.data.SessionMode.HYBRID, mapped.mode)
    }
}

