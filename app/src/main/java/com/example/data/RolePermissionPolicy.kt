package com.example.data

/**
 * Single source of truth for Role-Based Access Control (RBAC) and row-level ownership.
 * Evaluated by BOTH the Compose UI (to adapt dashboards/controls) and the Repository
 * (to reject unauthorized Room database mutations).
 */
object RolePermissionPolicy {

    fun canCreateListing(role: UserRole, division: Division): Boolean = when (role) {
        UserRole.STUDENT -> false
        UserRole.TEACHER -> division == Division.HOME_TUTORING
        UserRole.SKILL_SHARER -> division == Division.SKILL_SHARE
    }

    fun creatableDivisionFor(role: UserRole): Division? = when (role) {
        UserRole.STUDENT -> null
        UserRole.TEACHER -> Division.HOME_TUTORING
        UserRole.SKILL_SHARER -> Division.SKILL_SHARE
    }

    fun canEditListing(user: UserProfile, listing: ListingItem): Boolean =
        listing.ownerId == user.id && canCreateListing(user.role, listing.division)

    fun canDeleteListing(user: UserProfile, listing: ListingItem): Boolean =
        listing.ownerId == user.id && canCreateListing(user.role, listing.division)

    fun canRequestSession(user: UserProfile, listing: ListingItem): Boolean {
        if (!listing.isActive) return false
        if (listing.ownerId == user.id) return false
        return when (user.role) {
            UserRole.STUDENT -> true // Students can request both Home Tutoring and Skill Share
            UserRole.TEACHER -> false // Teachers host academic lessons; view-only on listings
            UserRole.SKILL_SHARER -> listing.division == Division.SKILL_SHARE // Peer skill learning
        }
    }

    fun requestDenialReason(user: UserProfile, listing: ListingItem): String = when {
        listing.ownerId == user.id -> "This is your own listing. Use Edit to manage availability."
        !listing.isActive -> "This listing is currently paused by its host."
        user.role == UserRole.TEACHER ->
            "Teacher accounts are view-only for booking. Switch to a Student account to request sessions."
        user.role == UserRole.SKILL_SHARER && listing.division == Division.HOME_TUTORING ->
            "Skill-Sharers can book peer Skill Share workshops, not academic Home Tutoring."
        else -> "Your current role cannot request this session."
    }

    fun canAcceptOrDecline(user: UserProfile, request: SessionRequestItem): Boolean =
        request.hostId == user.id &&
            request.status == SessionStatus.PENDING &&
            (user.role == UserRole.TEACHER || user.role == UserRole.SKILL_SHARER)

    fun canMarkComplete(user: UserProfile, request: SessionRequestItem): Boolean =
        request.hostId == user.id &&
            request.status == SessionStatus.ACCEPTED &&
            (user.role == UserRole.TEACHER || user.role == UserRole.SKILL_SHARER)

    fun canCancelRequest(user: UserProfile, request: SessionRequestItem): Boolean =
        request.requesterId == user.id && request.status == SessionStatus.PENDING

    fun allowedNoteTypes(user: UserProfile, request: SessionRequestItem): List<NoteType> {
        if (request.status == SessionStatus.DECLINED || request.status == SessionStatus.CANCELLED) {
            return emptyList()
        }
        return when {
            request.hostId == user.id && user.role == UserRole.TEACHER ->
                listOf(NoteType.HOMEWORK, NoteType.MENTOR_FEEDBACK)
            request.hostId == user.id && user.role == UserRole.SKILL_SHARER ->
                listOf(NoteType.MENTOR_FEEDBACK)
            request.requesterId == user.id ->
                listOf(NoteType.STUDENT_REFLECTION)
            else -> emptyList()
        }
    }

    fun canAddNote(user: UserProfile, request: SessionRequestItem, noteType: NoteType): Boolean =
        noteType in allowedNoteTypes(user, request)

    fun canViewSession(user: UserProfile, request: SessionRequestItem): Boolean =
        request.hostId == user.id || request.requesterId == user.id

    fun hasAction(role: UserRole, action: PermissionAction): Boolean = when (role) {
        UserRole.STUDENT -> action in setOf(
            PermissionAction.BROWSE_TUTORING,
            PermissionAction.BROWSE_SKILL_SHARE,
            PermissionAction.REQUEST_TUTORING,
            PermissionAction.REQUEST_SKILL_SESSION,
            PermissionAction.ADD_LEARNER_REFLECTION,
        )
        UserRole.TEACHER -> action in setOf(
            PermissionAction.BROWSE_TUTORING,
            PermissionAction.BROWSE_SKILL_SHARE,
            PermissionAction.CREATE_TUTORING_LISTING,
            PermissionAction.RESPOND_INCOMING_REQUESTS,
            PermissionAction.ADD_HOST_NOTES,
        )
        UserRole.SKILL_SHARER -> action in setOf(
            PermissionAction.BROWSE_TUTORING,
            PermissionAction.BROWSE_SKILL_SHARE,
            PermissionAction.CREATE_SKILL_LISTING,
            PermissionAction.REQUEST_SKILL_SESSION,
            PermissionAction.RESPOND_INCOMING_REQUESTS,
            PermissionAction.ADD_HOST_NOTES,
            PermissionAction.ADD_LEARNER_REFLECTION,
        )
    }

    fun describeCapabilities(role: UserRole): List<CapabilityDescriptor> = when (role) {
        UserRole.STUDENT -> listOf(
            CapabilityDescriptor(
                title = "Browse Both Divisions",
                description = "Discover teachers in Home Tutoring and mentors in Skill Share.",
                granted = true,
                scopeNote = "Read access",
            ),
            CapabilityDescriptor(
                title = "Request & Cancel Sessions",
                description = "Send booking requests and cancel your own pending slots.",
                granted = true,
                scopeNote = "Own requests",
            ),
            CapabilityDescriptor(
                title = "Study Reflections",
                description = "Add personal reflections on your upcoming or completed sessions.",
                granted = true,
                scopeNote = "Own sessions",
            ),
            CapabilityDescriptor(
                title = "Publish Tutor / Skill Listings",
                description = "Only Teachers and Skill-Sharers can create or edit listings.",
                granted = false,
                scopeNote = "Restricted",
            ),
            CapabilityDescriptor(
                title = "Approve Bookings & Homework Notes",
                description = "Host approval and homework tools belong to Teachers & Skill-Sharers.",
                granted = false,
                scopeNote = "Restricted",
            ),
            CapabilityDescriptor(
                title = "View Other Users' Bookings",
                description = "Sessions are strictly scoped so classmates cannot view private requests.",
                granted = false,
                scopeNote = "Scoped out",
            ),
        )
        UserRole.TEACHER -> listOf(
            CapabilityDescriptor(
                title = "Publish Home Tutoring Listings",
                description = "Create, edit, pause, or delete your own academic tutoring offerings.",
                granted = true,
                scopeNote = "Tutoring only",
            ),
            CapabilityDescriptor(
                title = "Manage Incoming Requests",
                description = "Accept, decline, or complete bookings requested from your students.",
                granted = true,
                scopeNote = "Own listings",
            ),
            CapabilityDescriptor(
                title = "Assign Homework & Feedback",
                description = "Post homework tasks and progress feedback inside your hosted sessions.",
                granted = true,
                scopeNote = "Hosted sessions",
            ),
            CapabilityDescriptor(
                title = "Browse Skill Share Directory",
                description = "Explore peer workshops across the community in read-only mode.",
                granted = true,
                scopeNote = "View only",
            ),
            CapabilityDescriptor(
                title = "Publish in Skill Share Division",
                description = "Academic Teacher accounts cannot publish Skill Share workshops.",
                granted = false,
                scopeNote = "Restricted",
            ),
            CapabilityDescriptor(
                title = "Book Student Requests or Edit Peers",
                description = "Cannot book lessons as a student or alter another teacher's listings.",
                granted = false,
                scopeNote = "Restricted",
            ),
        )
        UserRole.SKILL_SHARER -> listOf(
            CapabilityDescriptor(
                title = "Publish Skill Share Workshops",
                description = "Create, edit, pause, or delete your own practical skill listings.",
                granted = true,
                scopeNote = "Skill Share only",
            ),
            CapabilityDescriptor(
                title = "Manage Workshop Requests",
                description = "Accept, decline, or complete incoming requests and post feedback notes.",
                granted = true,
                scopeNote = "Own workshops",
            ),
            CapabilityDescriptor(
                title = "Peer Skill Learning",
                description = "Request to join other Skill-Sharers' workshops and write reflections.",
                granted = true,
                scopeNote = "Peer listings",
            ),
            CapabilityDescriptor(
                title = "Browse Home Tutoring",
                description = "Read academic tutor listings without editing or booking them.",
                granted = true,
                scopeNote = "View only",
            ),
            CapabilityDescriptor(
                title = "Publish Academic Tutoring",
                description = "Academic Home Tutoring listings are reserved for Teacher accounts.",
                granted = false,
                scopeNote = "Restricted",
            ),
            CapabilityDescriptor(
                title = "Edit Other Hosts' Listings",
                description = "Ownership checks block edits or approvals on anyone else's workshop.",
                granted = false,
                scopeNote = "Restricted",
            ),
        )
    }

    fun computeMetrics(user: UserProfile, ownedListings: List<ListingItem>, scopedSessions: List<SessionRequestItem>): DashboardMetrics {
        return when (user.role) {
            UserRole.STUDENT -> DashboardMetrics(
                firstLabel = "Upcoming",
                firstValue = scopedSessions.count { it.status == SessionStatus.ACCEPTED },
                secondLabel = "Pending",
                secondValue = scopedSessions.count { it.status == SessionStatus.PENDING },
                thirdLabel = "Completed",
                thirdValue = scopedSessions.count { it.status == SessionStatus.COMPLETED },
            )
            UserRole.TEACHER -> DashboardMetrics(
                firstLabel = "Incoming",
                firstValue = scopedSessions.count { it.hostId == user.id && it.status == SessionStatus.PENDING },
                secondLabel = "My Lessons",
                secondValue = ownedListings.count { it.isActive },
                thirdLabel = "Students",
                thirdValue = scopedSessions.filter { it.hostId == user.id }.map { it.requesterId }.distinct().size,
            )
            UserRole.SKILL_SHARER -> DashboardMetrics(
                firstLabel = "Requests",
                firstValue = scopedSessions.count { it.hostId == user.id && it.status == SessionStatus.PENDING },
                secondLabel = "Workshops",
                secondValue = ownedListings.count { it.isActive },
                thirdLabel = "Peer Joins",
                thirdValue = scopedSessions.count { it.requesterId == user.id && it.status != SessionStatus.CANCELLED },
            )
        }
    }
}
