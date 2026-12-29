package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CelebrationEvent
import com.example.data.DailyGoalDefinition
import com.example.data.DailyProgressItem
import com.example.data.DashboardMetrics
import com.example.data.Division
import com.example.data.DocumentVerificationItem
import com.example.data.GrowthCatalog
import com.example.data.JobReferralItem
import com.example.data.ListingItem
import com.example.data.NoteType
import com.example.data.PerkCatalogItem
import com.example.data.ReferralRequestItem
import com.example.data.ReferralStatus
import com.example.data.RolePermissionPolicy
import com.example.data.SessionMode
import com.example.data.SessionNoteItem
import com.example.data.SessionRequestItem
import com.example.data.SessionStatus
import com.example.data.ShowcaseCatalog
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VerificationDocType
import com.example.data.WalletTransactionItem
import com.example.data.firebase.FirestoreGrowthRepository
import com.example.data.firebase.FirestoreSkillShareRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    DASHBOARD("Home"),
    EXPLORE("Explore"),
    REFERRALS("Referrals"),
    SESSIONS("Sessions"),
    PROFILE("Profile"),
}

enum class SessionFilter(val label: String) {
    PENDING("Pending"),
    UPCOMING("Upcoming"),
    COMPLETED("History"),
}

data class CloudDashboardContent(
    val user: UserProfile,
    val currentTab: AppTab,
    val selectedDivision: Division,
    val searchQuery: String,
    val selectedCategory: String?,
    val selectedMode: SessionMode?,
    val filteredListings: List<ListingItem>,
    val myOwnedListings: List<ListingItem>,
    val scopedSessions: List<SessionRequestItem>,
    val sessionFilter: SessionFilter,
    val filteredSessions: List<SessionRequestItem>,
    val metrics: DashboardMetrics,
)

data class GrowthUiState(
    val todayProgress: DailyProgressItem = DailyProgressItem(dateKey = GrowthCatalog.todayKey()),
    val verifications: List<DocumentVerificationItem> = emptyList(),
    val walletLedger: List<WalletTransactionItem> = emptyList(),
    val referrals: List<JobReferralItem> = emptyList(),
    val referralRequests: List<ReferralRequestItem> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class CloudSkillShareViewModel(
    private val repository: FirestoreSkillShareRepository,
    private val growthRepository: FirestoreGrowthRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val currentTab = MutableStateFlow(AppTab.DASHBOARD)
    private val selectedDivision = MutableStateFlow(Division.HOME_TUTORING)
    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<String?>(null)
    private val selectedMode = MutableStateFlow<SessionMode?>(null)
    private val sessionFilter = MutableStateFlow(SessionFilter.PENDING)

    private val _selectedSessionForNotes = MutableStateFlow<SessionRequestItem?>(null)
    val selectedSessionForNotes: StateFlow<SessionRequestItem?> = _selectedSessionForNotes.asStateFlow()

    private val _feedbackMessages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val feedbackMessages: SharedFlow<String> = _feedbackMessages.asSharedFlow()

    private val _celebrationEvents = MutableSharedFlow<CelebrationEvent>(extraBufferCapacity = 4)
    val celebrationEvents: SharedFlow<CelebrationEvent> = _celebrationEvents.asSharedFlow()

    private val _formError = MutableStateFlow<String?>(null)
    val formError: StateFlow<String?> = _formError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var didAutoSelectDivision = false

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { profile ->
                if (profile != null && !didAutoSelectDivision) {
                    didAutoSelectDivision = true
                    if (profile.role == UserRole.SKILL_SHARER) {
                        selectedDivision.value = Division.SKILL_SHARE
                    }
                }
                UiState.Success(profile)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Failed to observe profile", root)
                emit(UiState.Error(root.message ?: "Unable to load profile."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val catalogFlow = selectedDivision.flatMapLatest { division ->
        repository.observeDivisionCatalog(division, currentUserId)
    }
    private val ownedListingsFlow = repository.observeMyOwnedListings(currentUserId)
    private val sessionsFlow = repository.observeSessionsForUser(currentUserId)

    private val filtersFlow = combine(
        currentTab,
        selectedDivision,
        searchQuery,
        selectedCategory,
        selectedMode,
    ) { tab, div, query, cat, mode ->
        FilterState(tab, div, query, cat, mode)
    }

    val dashboardState: StateFlow<UiState<CloudDashboardContent>> = combine(
        profileState,
        catalogFlow,
        ownedListingsFlow,
        sessionsFlow,
        combine(filtersFlow, sessionFilter) { f, sf -> f to sf },
    ) { pState, catalog, owned, sessions, filterPair ->
        val (filters, sFilter) = filterPair
        when (pState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(pState.message)
            is UiState.Success -> {
                val user = pState.data ?: return@combine UiState.Loading
                val showcaseForDiv = ShowcaseCatalog.Listings.filter { it.division == filters.division }
                val mergedCatalog = (catalog + showcaseForDiv).distinctBy { it.id }
                val q = filters.searchQuery.trim().lowercase()
                val visibleListings = mergedCatalog.filter { item ->
                    val matchesCat = filters.category == null ||
                        item.category.equals(filters.category, ignoreCase = true)
                    val matchesMode = filters.mode == null || item.mode == filters.mode
                    val matchesQuery = q.isEmpty() ||
                        item.title.lowercase().contains(q) ||
                        item.category.lowercase().contains(q) ||
                        item.ownerName.lowercase().contains(q) ||
                        item.location.lowercase().contains(q) ||
                        item.description.lowercase().contains(q)
                    val visible = item.isActive || item.ownerId == user.id
                    matchesCat && matchesMode && matchesQuery && visible
                }
                val visibleSessions = sessions.filter { s ->
                    when (sFilter) {
                        SessionFilter.PENDING -> s.status == SessionStatus.PENDING
                        SessionFilter.UPCOMING -> s.status == SessionStatus.ACCEPTED
                        SessionFilter.COMPLETED -> s.status == SessionStatus.COMPLETED ||
                            s.status == SessionStatus.DECLINED ||
                            s.status == SessionStatus.CANCELLED
                    }
                }
                val metrics = RolePermissionPolicy.computeMetrics(user, owned, sessions)
                UiState.Success(
                    CloudDashboardContent(
                        user = user,
                        currentTab = filters.tab,
                        selectedDivision = filters.division,
                        searchQuery = filters.searchQuery,
                        selectedCategory = filters.category,
                        selectedMode = filters.mode,
                        filteredListings = visibleListings,
                        myOwnedListings = owned,
                        scopedSessions = sessions,
                        sessionFilter = sFilter,
                        filteredSessions = visibleSessions,
                        metrics = metrics,
                    )
                )
            }
        }
    }.catch { error ->
        val firestoreError = unwrapFirestoreError(error)
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing dashboard streams", root)
        emit(UiState.Error(root.message ?: "Failed to sync SkillShare data."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
    )

    val growthState: StateFlow<GrowthUiState> = combine(
        growthRepository.observeTodayProgress(currentUserId, GrowthCatalog.todayKey())
            .catch { err ->
                if (unwrapFirestoreError(err) == null && err is CancellationException) throw err
                Log.w(TAG, "Daily progress stream error", err)
                emit(DailyProgressItem(dateKey = GrowthCatalog.todayKey()))
            },
        growthRepository.observeVerifications(currentUserId)
            .catch { err ->
                if (unwrapFirestoreError(err) == null && err is CancellationException) throw err
                Log.w(TAG, "Verifications stream error", err)
                emit(emptyList())
            },
        growthRepository.observeWalletLedger(currentUserId)
            .catch { err ->
                if (unwrapFirestoreError(err) == null && err is CancellationException) throw err
                Log.w(TAG, "Wallet ledger stream error", err)
                emit(emptyList())
            },
        growthRepository.observeReferrals(currentUserId)
            .catch { err ->
                if (unwrapFirestoreError(err) == null && err is CancellationException) throw err
                Log.w(TAG, "Referrals stream error", err)
                emit(emptyList())
            },
        growthRepository.observeReferralRequests(currentUserId)
            .catch { err ->
                if (unwrapFirestoreError(err) == null && err is CancellationException) throw err
                Log.w(TAG, "Referral requests stream error", err)
                emit(emptyList())
            },
    ) { progress, verifications, ledger, referrals, requests ->
        GrowthUiState(
            todayProgress = progress,
            verifications = verifications,
            walletLedger = ledger,
            referrals = (referrals + ShowcaseCatalog.Referrals).distinctBy { it.id },
            referralRequests = requests,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = GrowthUiState(),
    )

    val activeSessionNotes: StateFlow<UiState<List<SessionNoteItem>>> =
        _selectedSessionForNotes.flatMapLatest { session ->
            if (session == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeSessionNotes(session.id, currentUserId)
                    .map<List<SessionNoteItem>, UiState<List<SessionNoteItem>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreError(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Error observing session notes", root)
                        emit(UiState.Error(root.message ?: "Unable to load notes."))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList()),
        )

    fun selectTab(tab: AppTab) { currentTab.value = tab }

    fun selectDivision(division: Division) {
        selectedDivision.value = division
        selectedCategory.value = null
    }

    fun updateSearchQuery(query: String) { searchQuery.value = query }

    fun selectCategory(category: String?) {
        selectedCategory.value = if (selectedCategory.value == category) null else category
    }

    fun selectMode(mode: SessionMode?) {
        selectedMode.value = if (selectedMode.value == mode) null else mode
    }

    fun selectSessionFilter(filter: SessionFilter) { sessionFilter.value = filter }

    fun clearFormError() { _formError.value = null }

    fun openNotesForSession(session: SessionRequestItem?) {
        _formError.value = null
        _selectedSessionForNotes.value = session
    }

    fun createProfile(
        fullName: String,
        handle: String,
        role: UserRole,
        specialty: String,
        bio: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _formError.value = null
            val result = repository.createUserProfile(fullName, handle, role, specialty, bio)
            _isBusy.value = false
            result.onSuccess {
                selectedDivision.value = role.defaultDivision
                sessionFilter.value = if (role == UserRole.STUDENT) SessionFilter.UPCOMING else SessionFilter.PENDING
                _feedbackMessages.tryEmit("Welcome, ${it.fullName}! Your ${role.displayName} workspace is live.")
            }.onFailure { err ->
                _formError.value = err.message ?: "Could not save profile."
            }
        }
    }

    fun updateProfileDetails(
        fullName: String,
        handle: String,
        specialty: String,
        bio: String,
        city: String,
        phone: String,
        headline: String,
        experienceYears: Int,
        portfolioUrl: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProfileDetails(
                fullName, handle, specialty, bio, city, phone, headline, experienceYears, portfolioUrl
            )
            _isBusy.value = false
            result.onSuccess {
                _formError.value = null
                _feedbackMessages.tryEmit("Account details updated.")
                onSuccess()
            }.onFailure { err ->
                _formError.value = err.message ?: "Update failed."
            }
        }
    }

    fun updateWorkingProfessional(
        actor: UserProfile,
        enabled: Boolean,
        companyName: String,
        jobTitle: String,
        workDomain: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateWorkingProfessionalStatus(actor, enabled, companyName, jobTitle, workDomain)
            _isBusy.value = false
            result.onSuccess {
                _formError.value = null
                val msg = if (enabled) "Working Professional unlocked! You can now post job referrals."
                else "Working Professional mode turned off."
                _feedbackMessages.tryEmit(msg)
                onSuccess()
            }.onFailure { err ->
                _formError.value = err.message ?: "Could not save status."
                _feedbackMessages.tryEmit(_formError.value.orEmpty())
            }
        }
    }

    fun completeDailyGoal(actor: UserProfile, goal: DailyGoalDefinition) {
        val currentProgress = growthState.value.todayProgress
        viewModelScope.launch {
            val result = growthRepository.completeDailyGoal(actor, goal, currentProgress)
            result.onSuccess { bonusHit ->
                val credits = goal.creditReward + if (bonusHit) 20 else 0
                _celebrationEvents.tryEmit(
                    CelebrationEvent(
                        title = if (bonusHit) "Streak Bonus Unlocked!" else "Goal Accomplished!",
                        subtitle = goal.title,
                        xpGain = goal.xpReward,
                        creditGain = credits,
                    )
                )
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.message ?: "Could not complete goal.")
            }
        }
    }

    fun redeemPerk(actor: UserProfile, perk: PerkCatalogItem) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = growthRepository.redeemPerk(actor, perk)
            _isBusy.value = false
            result.onSuccess {
                val code = GrowthCatalog.voucherCodeFor(perk.id, actor.id)
                _celebrationEvents.tryEmit(
                    CelebrationEvent(
                        title = "Perk Redeemed!",
                        subtitle = perk.title,
                        voucherCode = code,
                    )
                )
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.message ?: "Redemption failed.")
            }
        }
    }

    fun submitVerification(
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
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = growthRepository.submitVerification(
                actor, documentType, issuer, maskedNumber, expiryDate, fileName,
                localPreviewUri, checklistReadable, checklistNameMatches, checklistValidDate
            )
            _isBusy.value = false
            result.onSuccess { status ->
                _formError.value = null
                _feedbackMessages.tryEmit("Document saved: ${status.displayName}.")
                onSuccess()
            }.onFailure { err ->
                _formError.value = err.message ?: "Could not submit document."
            }
        }
    }

    fun deleteVerification(docId: String) {
        viewModelScope.launch {
            growthRepository.deleteVerification(docId)
                .onSuccess { _feedbackMessages.tryEmit("Document removed.") }
                .onFailure { _feedbackMessages.tryEmit(it.message ?: "Could not remove document.") }
        }
    }

    fun createReferral(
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
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = growthRepository.createReferral(
                actor, companyName, jobTitle, category, location, workMode,
                experienceLevel, perkBonusLabel, perkCreditsReward, description
            )
            _isBusy.value = false
            result.onSuccess {
                _formError.value = null
                _feedbackMessages.tryEmit("Job referral published for $companyName!")
                onSuccess()
            }.onFailure { err ->
                _formError.value = err.message ?: "Could not publish referral."
            }
        }
    }

    fun deleteReferral(actor: UserProfile, referral: JobReferralItem) {
        viewModelScope.launch {
            growthRepository.deleteReferral(actor, referral)
                .onSuccess { _feedbackMessages.tryEmit("Referral removed.") }
                .onFailure { _feedbackMessages.tryEmit(it.message ?: "Could not delete referral.") }
        }
    }

    fun requestReferral(
        actor: UserProfile,
        referral: JobReferralItem,
        introNote: String,
        portfolioUrl: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = growthRepository.requestReferral(actor, referral, introNote, portfolioUrl)
            _isBusy.value = false
            result.onSuccess {
                _formError.value = null
                _feedbackMessages.tryEmit("Referral request sent to ${referral.ownerName}!")
                onSuccess()
            }.onFailure { err ->
                _formError.value = err.message ?: "Could not send request."
            }
        }
    }

    fun transitionReferralRequest(
        actor: UserProfile,
        request: ReferralRequestItem,
        targetStatus: ReferralStatus,
    ) {
        viewModelScope.launch {
            growthRepository.transitionReferralRequest(actor, request, targetStatus)
                .onSuccess { awarded ->
                    if (awarded > 0) {
                        _celebrationEvents.tryEmit(
                            CelebrationEvent(
                                title = "Work Perk Credited!",
                                subtitle = "${request.companyName} • ${targetStatus.displayName}",
                                creditGain = awarded,
                            )
                        )
                    } else {
                        _feedbackMessages.tryEmit("Referral marked ${targetStatus.displayName}.")
                    }
                }
                .onFailure { err ->
                    _feedbackMessages.tryEmit(err.message ?: "Status update denied.")
                }
        }
    }

    fun createListing(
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
        mode: SessionMode = SessionMode.HYBRID,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createListing(
                actor, division, title, category, description, level, format, durationLabel, feeLabel,
                amount, location, mode
            )
            _isBusy.value = false
            result.onSuccess {
                _formError.value = null
                selectedDivision.value = division
                _celebrationEvents.tryEmit(
                    CelebrationEvent(
                        title = "Listing Live!",
                        subtitle = "$title published to ${division.displayName}",
                    )
                )
                onSuccess()
            }.onFailure { err ->
                val msg = err.message ?: "Could not publish listing."
                _formError.value = msg
                _feedbackMessages.tryEmit(msg)
            }
        }
    }

    fun updateListing(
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
        mode: SessionMode = existing.mode,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateListing(
                actor, existing, title, category, description, level, format, durationLabel, feeLabel, active,
                amount, location, mode
            )
            _isBusy.value = false
            result.onSuccess {
                _formError.value = null
                _feedbackMessages.tryEmit("Listing updated.")
                onSuccess()
            }.onFailure { err ->
                _formError.value = err.message ?: "Could not update listing."
            }
        }
    }

    fun deleteListing(actor: UserProfile, existing: ListingItem, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.deleteListing(actor, existing)
                .onSuccess {
                    _feedbackMessages.tryEmit("Listing deleted.")
                    onSuccess()
                }
                .onFailure { err -> _feedbackMessages.tryEmit(err.message ?: "Could not delete listing.") }
        }
    }

    fun requestSession(
        actor: UserProfile,
        listing: ListingItem,
        preferredSlot: String,
        message: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.requestSession(actor, listing, preferredSlot, message)
            _isBusy.value = false
            result.onSuccess {
                _formError.value = null
                sessionFilter.value = SessionFilter.PENDING
                _feedbackMessages.tryEmit("Session request sent!")
                onSuccess()
            }.onFailure { err ->
                val msg = err.message ?: "Could not send request."
                _formError.value = msg
                _feedbackMessages.tryEmit(msg)
            }
        }
    }

    fun transitionSession(actor: UserProfile, session: SessionRequestItem, status: SessionStatus) {
        viewModelScope.launch {
            repository.transitionSessionStatus(actor, session, status)
                .onSuccess {
                    val label = when (status) {
                        SessionStatus.ACCEPTED -> "Session accepted!"
                        SessionStatus.DECLINED -> "Request declined."
                        SessionStatus.COMPLETED -> "Marked complete."
                        SessionStatus.CANCELLED -> "Request cancelled."
                        SessionStatus.PENDING -> "Updated."
                    }
                    _feedbackMessages.tryEmit(label)
                }
                .onFailure { err -> _feedbackMessages.tryEmit(err.message ?: "Action denied.") }
        }
    }

    fun addNote(
        actor: UserProfile,
        session: SessionRequestItem,
        noteType: NoteType,
        content: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addSessionNote(actor, session, noteType, content)
            _isBusy.value = false
            result.onSuccess {
                _formError.value = null
                _feedbackMessages.tryEmit("${noteType.displayName} saved.")
                onSuccess()
            }.onFailure { err ->
                _formError.value = err.message ?: "Could not save note."
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private data class FilterState(
        val tab: AppTab,
        val division: Division,
        val searchQuery: String,
        val category: String?,
        val mode: SessionMode?,
    )

    private companion object {
        const val TAG = "CloudSkillShareVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
