package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.CelebrationEvent
import com.example.data.Division
import com.example.data.JobReferralItem
import com.example.data.ListingItem
import com.example.data.RolePermissionPolicy
import com.example.data.SessionStatus
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.firebase.FirestoreGrowthRepository
import com.example.data.firebase.FirestoreSkillShareRepository
import com.example.data.firebase.signOutGoogle
import com.example.ui.components.CelebrationOverlay
import com.example.ui.screens.AuthGateScreen
import kotlinx.coroutines.launch
import com.example.ui.screens.CreateEditListingSheet
import com.example.ui.screens.CreateReferralSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DocumentVerificationSheet
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ListingDetailSheet
import com.example.ui.screens.PerkWalletSheet
import com.example.ui.screens.PermissionsBreakdownSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferralsScreen
import com.example.ui.screens.RequestReferralSheet
import com.example.ui.screens.RequestSessionSheet
import com.example.ui.screens.RoleOnboardingScreen
import com.example.ui.screens.SessionNotesSheet
import com.example.ui.screens.SessionsScreen
import com.example.ui.theme.SkillShareThemeTokens
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavDestination(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val Destinations = listOf(
    NavDestination(AppTab.DASHBOARD, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavDestination(AppTab.EXPLORE, Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavDestination(AppTab.REFERRALS, Icons.Rounded.Work, Icons.Outlined.WorkOutline),
    NavDestination(AppTab.SESSIONS, Icons.AutoMirrored.Rounded.EventNote, Icons.AutoMirrored.Outlined.EventNote),
    NavDestination(AppTab.PROFILE, Icons.Rounded.Person, Icons.Outlined.Person),
)

@Composable
fun SkillShareAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthGateScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        key(user.uid) {
            AuthenticatedSkillShareShell(firebaseUser = user)
        }
    }
}

@Composable
private fun AuthenticatedSkillShareShell(firebaseUser: FirebaseUser) {
    val uid = firebaseUser.uid
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CloudSkillShareViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CloudSkillShareViewModel(
                    repository = FirestoreSkillShareRepository(db),
                    growthRepository = FirestoreGrowthRepository(db),
                    currentUserId = uid,
                )
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val growthState by viewModel.growthState.collectAsStateWithLifecycle()
    val selectedNoteSession by viewModel.selectedSessionForNotes.collectAsStateWithLifecycle()
    val activeNotesState by viewModel.activeSessionNotes.collectAsStateWithLifecycle()
    val formError by viewModel.formError.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeCelebration by remember { mutableStateOf<CelebrationEvent?>(null) }

    val handleSignOut: () -> Unit = {
        signOutGoogle(credentialManager, scope)
    }

    LaunchedEffect(Unit) {
        viewModel.feedbackMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.celebrationEvents.collect { event ->
            activeCelebration = event
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator()
            }
            return
        }
        is UiState.Error -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
            ) {
                Text(text = pState.message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Button(onClick = handleSignOut) { Text("Sign Out") }
            }
            return
        }
        is UiState.Success -> {
            if (pState.data == null) {
                val suggestedName = firebaseUser.displayName.orEmpty()
                val suggestedHandle = firebaseUser.email
                    ?.substringBefore("@")
                    ?.lowercase()
                    ?.replace(Regex("[^a-z0-9._-]"), "")
                    ?.take(24)
                    .orEmpty()
                RoleOnboardingScreen(
                    suggestedName = suggestedName,
                    suggestedHandle = suggestedHandle,
                    isBusy = isBusy,
                    formError = formError,
                    onSubmit = viewModel::createProfile,
                    onSignOut = handleSignOut,
                )
                return
            }
        }
    }

    val content = when (val dState = dashboardState) {
        is UiState.Loading -> {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator()
            }
            return
        }
        is UiState.Error -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
            ) {
                Text(text = dState.message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Button(onClick = handleSignOut) { Text("Sign Out") }
            }
            return
        }
        is UiState.Success -> dState.data
    }

    val activeUser = content.user

    BackHandler(enabled = content.currentTab != AppTab.DASHBOARD) {
        viewModel.selectTab(AppTab.DASHBOARD)
    }

    var showPermissionsSheet by remember { mutableStateOf(false) }
    var showWalletSheet by remember { mutableStateOf(false) }
    var showVerificationSheet by remember { mutableStateOf(false) }
    var showCreateReferralSheet by remember { mutableStateOf(false) }
    var requestingReferral by remember { mutableStateOf<JobReferralItem?>(null) }
    var detailListing by remember { mutableStateOf<ListingItem?>(null) }
    var requestingListing by remember { mutableStateOf<ListingItem?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingListing by remember { mutableStateOf<ListingItem?>(null) }

    val ext = SkillShareThemeTokens.extended
    val fabVisible = when (content.currentTab) {
        AppTab.DASHBOARD, AppTab.EXPLORE -> true
        AppTab.REFERRALS -> activeUser.workingProfessional
        else -> false
    }
    val fabContainerColor = when {
        content.currentTab == AppTab.REFERRALS -> ext.tutoringAccent
        activeUser.role == UserRole.SKILL_SHARER -> ext.skillShareAccent
        else -> ext.tutoringAccent
    }
    val fabLabel = when {
        content.currentTab == AppTab.REFERRALS -> "Post Referral"
        activeUser.role == UserRole.STUDENT -> "Find Session"
        activeUser.role == UserRole.TEACHER -> "New Lesson"
        else -> "New Workshop"
    }
    val fabIcon = when {
        content.currentTab == AppTab.REFERRALS -> Icons.Rounded.Add
        activeUser.role == UserRole.STUDENT -> Icons.Rounded.Search
        else -> Icons.Rounded.Add
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        Destinations.forEach { dest ->
                            val selected = content.currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.tab.label,
                                    )
                                },
                                label = { Text(dest.tab.label, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (fabVisible) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            viewModel.clearFormError()
                            if (content.currentTab == AppTab.REFERRALS) {
                                showCreateReferralSheet = true
                            } else if (activeUser.role == UserRole.STUDENT) {
                                viewModel.selectTab(AppTab.EXPLORE)
                            } else {
                                editingListing = null
                                showCreateSheet = true
                            }
                        },
                        containerColor = fabContainerColor,
                        contentColor = Color.White,
                        icon = { Icon(fabIcon, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        text = { Text(fabLabel) },
                        modifier = Modifier.testTag("role_primary_fab"),
                    )
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        Destinations.forEach { dest ->
                            val selected = content.currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.tab.label,
                                    )
                                },
                                label = { Text(dest.tab.label) },
                                modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                val contentPadding = if (useRail) {
                    PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding(),
                    )
                } else {
                    innerPadding
                }

                when (content.currentTab) {
                    AppTab.DASHBOARD -> DashboardScreen(
                        activeUser = activeUser,
                        todayProgress = growthState.todayProgress,
                        metrics = content.metrics,
                        myListings = content.myOwnedListings,
                        scopedSessions = content.scopedSessions,
                        onCompleteGoal = { goal -> viewModel.completeDailyGoal(activeUser, goal) },
                        onOpenWallet = { showWalletSheet = true },
                        onOpenReferrals = { viewModel.selectTab(AppTab.REFERRALS) },
                        onOpenPermissions = { showPermissionsSheet = true },
                        onSwitchUser = handleSignOut,
                        onOpenDivision = { div ->
                            viewModel.selectDivision(div)
                            viewModel.selectTab(AppTab.EXPLORE)
                        },
                        onOpenSessions = { viewModel.selectTab(AppTab.SESSIONS) },
                        onEditListing = { item ->
                            viewModel.clearFormError()
                            editingListing = item
                            showCreateSheet = true
                        },
                        onAcceptRequest = { session ->
                            viewModel.transitionSession(activeUser, session, SessionStatus.ACCEPTED)
                        },
                        onDeclineRequest = { session ->
                            viewModel.transitionSession(activeUser, session, SessionStatus.DECLINED)
                        },
                        contentPadding = contentPadding,
                    )

                    AppTab.EXPLORE -> ExploreScreen(
                        activeUser = activeUser,
                        selectedDivision = content.selectedDivision,
                        searchQuery = content.searchQuery,
                        selectedCategory = content.selectedCategory,
                        selectedMode = content.selectedMode,
                        listings = content.filteredListings,
                        onSelectDivision = viewModel::selectDivision,
                        onSearchChange = viewModel::updateSearchQuery,
                        onSelectCategory = viewModel::selectCategory,
                        onSelectMode = viewModel::selectMode,
                        onOpenListingSheet = { item -> detailListing = item },
                        onRequestSession = { item ->
                            if (item.isShowcase) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Sample preview: ${item.title} (${item.mode.displayName} • ${item.feeLabel}). Sign in as a host to publish live sessions!"
                                    )
                                }
                            } else {
                                viewModel.clearFormError()
                                requestingListing = item
                            }
                        },
                        onEditListing = { item ->
                            viewModel.clearFormError()
                            editingListing = item
                            showCreateSheet = true
                        },
                        contentPadding = contentPadding,
                    )

                    AppTab.REFERRALS -> ReferralsScreen(
                        activeUser = activeUser,
                        referrals = growthState.referrals,
                        referralRequests = growthState.referralRequests,
                        onOpenWallet = { showWalletSheet = true },
                        onOpenProfileToEnablePro = { viewModel.selectTab(AppTab.PROFILE) },
                        onRequestReferral = { ref ->
                            if (ref.isShowcase) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Sample preview: ${ref.jobTitle} at ${ref.companyName}. Enable Working Professional to post real referrals!"
                                    )
                                }
                            } else {
                                viewModel.clearFormError()
                                requestingReferral = ref
                            }
                        },
                        onDeleteReferral = { ref -> viewModel.deleteReferral(activeUser, ref) },
                        onTransitionRequest = { req, status ->
                            viewModel.transitionReferralRequest(activeUser, req, status)
                        },
                        contentPadding = contentPadding,
                    )

                    AppTab.SESSIONS -> SessionsScreen(
                        activeUser = activeUser,
                        selectedFilter = content.sessionFilter,
                        allScopedSessions = content.scopedSessions,
                        filteredSessions = content.filteredSessions,
                        onSelectFilter = viewModel::selectSessionFilter,
                        onAccept = { viewModel.transitionSession(activeUser, it, SessionStatus.ACCEPTED) },
                        onDecline = { viewModel.transitionSession(activeUser, it, SessionStatus.DECLINED) },
                        onComplete = { viewModel.transitionSession(activeUser, it, SessionStatus.COMPLETED) },
                        onCancel = { viewModel.transitionSession(activeUser, it, SessionStatus.CANCELLED) },
                        onOpenNotes = { viewModel.openNotesForSession(it) },
                        contentPadding = contentPadding,
                    )

                    AppTab.PROFILE -> ProfileScreen(
                        activeUser = activeUser,
                        userEmail = firebaseUser.email,
                        verificationCount = growthState.verifications.size,
                        formError = formError,
                        isBusy = isBusy,
                        onUpdateProfile = viewModel::updateProfileDetails,
                        onUpdateWorkingProfessional = { enabled, company, job, domain ->
                            viewModel.updateWorkingProfessional(activeUser, enabled, company, job, domain)
                        },
                        onOpenVerification = {
                            viewModel.clearFormError()
                            showVerificationSheet = true
                        },
                        onOpenWallet = { showWalletSheet = true },
                        onClearFormError = viewModel::clearFormError,
                        onSignOut = handleSignOut,
                        contentPadding = contentPadding,
                    )
                }
            }
        }
    }

    if (showPermissionsSheet) {
        PermissionsBreakdownSheet(
            user = activeUser,
            onDismiss = { showPermissionsSheet = false },
        )
    }

    if (showWalletSheet) {
        PerkWalletSheet(
            user = activeUser,
            ledger = growthState.walletLedger,
            isBusy = isBusy,
            onRedeemPerk = { perk -> viewModel.redeemPerk(activeUser, perk) },
            onDismiss = { showWalletSheet = false },
        )
    }

    if (showVerificationSheet) {
        DocumentVerificationSheet(
            verifications = growthState.verifications,
            formError = formError,
            isBusy = isBusy,
            onSubmit = { docType, issuer, masked, expiry, fileName, uri, r, n, v ->
                viewModel.submitVerification(
                    activeUser, docType, issuer, masked, expiry, fileName, uri, r, n, v
                ) {}
            },
            onDelete = viewModel::deleteVerification,
            onDismiss = {
                viewModel.clearFormError()
                showVerificationSheet = false
            },
        )
    }

    if (showCreateReferralSheet) {
        CreateReferralSheet(
            user = activeUser,
            formError = formError,
            isBusy = isBusy,
            onDismiss = {
                viewModel.clearFormError()
                showCreateReferralSheet = false
            },
            onSubmit = { company, title, category, location, workMode, exp, perkLabel, credits, desc ->
                viewModel.createReferral(
                    activeUser, company, title, category, location, workMode, exp, perkLabel, credits, desc
                ) {
                    showCreateReferralSheet = false
                }
            },
        )
    }

    requestingReferral?.let { ref ->
        RequestReferralSheet(
            referral = ref,
            defaultPortfolioUrl = activeUser.portfolioUrl,
            formError = formError,
            isBusy = isBusy,
            onDismiss = {
                viewModel.clearFormError()
                requestingReferral = null
            },
            onSubmit = { note, portfolio ->
                viewModel.requestReferral(activeUser, ref, note, portfolio) {
                    requestingReferral = null
                }
            },
        )
    }

    detailListing?.let { item ->
        ListingDetailSheet(
            activeUser = activeUser,
            listing = item,
            onDismiss = { detailListing = null },
            onRequestSession = {
                detailListing = null
                if (item.isShowcase) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            "Sample preview: ${item.title} (${item.mode.displayName} • ${item.feeLabel})."
                        )
                    }
                } else {
                    viewModel.clearFormError()
                    requestingListing = item
                }
            },
            onEditListing = {
                detailListing = null
                viewModel.clearFormError()
                editingListing = item
                showCreateSheet = true
            },
        )
    }

    requestingListing?.let { item ->
        RequestSessionSheet(
            listing = item,
            formError = formError,
            onDismiss = {
                viewModel.clearFormError()
                requestingListing = null
            },
            onSubmit = { slot, message ->
                viewModel.requestSession(activeUser, item, slot, message) {
                    requestingListing = null
                }
            },
        )
    }

    if (showCreateSheet) {
        val allowedDivision = editingListing?.division
            ?: RolePermissionPolicy.creatableDivisionFor(activeUser.role)
            ?: Division.HOME_TUTORING
        CreateEditListingSheet(
            division = allowedDivision,
            existing = editingListing,
            formError = formError,
            onDismiss = {
                viewModel.clearFormError()
                showCreateSheet = false
                editingListing = null
            },
            onSave = { title, category, description, level, format, duration, fee, amount, location, mode, active ->
                val target = editingListing
                if (target == null) {
                    viewModel.createListing(
                        actor = activeUser,
                        division = allowedDivision,
                        title = title,
                        category = category,
                        description = description,
                        level = level,
                        format = format,
                        durationLabel = duration,
                        feeLabel = fee,
                        amount = amount,
                        location = location,
                        mode = mode,
                    ) {
                        showCreateSheet = false
                    }
                } else {
                    viewModel.updateListing(
                        actor = activeUser,
                        existing = target,
                        title = title,
                        category = category,
                        description = description,
                        level = level,
                        format = format,
                        durationLabel = duration,
                        feeLabel = fee,
                        active = active,
                        amount = amount,
                        location = location,
                        mode = mode,
                    ) {
                        showCreateSheet = false
                        editingListing = null
                    }
                }
            },
            onDelete = editingListing?.let { target ->
                {
                    viewModel.deleteListing(activeUser, target) {
                        showCreateSheet = false
                        editingListing = null
                    }
                }
            },
        )
    }

    selectedNoteSession?.let { session ->
        SessionNotesSheet(
            activeUser = activeUser,
            session = session,
            notesState = activeNotesState,
            formError = formError,
            isBusy = isBusy,
            onDismiss = { viewModel.openNotesForSession(null) },
            onSave = { type, text ->
                viewModel.addNote(activeUser, session, type, text) {}
            },
        )
    }

    CelebrationOverlay(
        event = activeCelebration,
        onDismiss = { activeCelebration = null },
    )
}
