package com.example.ui.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.LiveAudioRoomManager
import com.example.audio.LiveAudioTransport
import com.example.auth.AdminAuthClient
import com.example.auth.BackendHttpException
import com.example.auth.BargRizanVideoApiClient
import com.example.auth.SocialSpaceApiClient
import com.example.auth.FullAdminControlApiClient
import com.example.auth.UnifiedMembershipApiClient
import com.example.data.model.AccessCheckResult
import com.example.data.model.CentralRequestAuditEntry
import com.example.data.model.CentralRequestsPayload
import com.example.data.model.FullAdminOverviewPayload
import com.example.data.model.PageCmsConfig
import com.example.data.model.ActiveAccountMode
import com.example.data.model.ActiveEnsembleItem
import com.example.data.model.ActiveEnsemblesConfig
import com.example.data.model.EventRoleAccessRules
import com.example.data.model.UnifiedMembershipAdminOverview
import com.example.data.model.UnifiedMembershipRecord
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.SocialSpaceIdUtils
import com.example.data.model.SocialSpaceUiState
import com.example.data.model.AudioModerationAction
import com.example.data.model.AudioRoomAccessLevel
import com.example.data.model.AudioRoomConnectionState
import com.example.data.model.AudioRoomItem
import com.example.data.model.AudioRoomStatus
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AngelsColorGroup
import com.example.data.model.AngelsStatus
import com.example.BuildConfig
import com.example.data.model.AppNotification
import com.example.data.model.AppUpdateConfig
import com.example.data.model.AppUpdateEvaluationResult
import com.example.data.model.AppUpdateRequirementStatus
import com.example.data.model.AppUser
import com.example.data.model.evaluateAppUpdate
import com.example.data.model.Artist
import com.example.data.model.BackendAdminAccount
import com.example.data.model.BackendSyncState
import com.example.data.model.BandAgeGroup
import com.example.data.model.BandCatalog
import com.example.data.model.BandSelectionPath
import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.BargRizanComment
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.BargRizanVideoCommentItem
import com.example.data.model.BargRizanVideoSort
import com.example.data.model.BargRizanVideoSorter
import com.example.data.model.BargRizanVideoSourceType
import com.example.data.model.BlockedUser
import com.example.data.model.BtmoAdminWorkspaceBundle
import com.example.data.model.BtmoCenterItem
import com.example.data.model.BtmoDisplayItem
import com.example.data.model.BtmoIndividualMember
import com.example.data.model.BtmoNetworkJsonMapper
import com.example.data.model.BtmoNetworkRequest
import com.example.data.model.BtmoPublicOverview
import com.example.data.model.BtmoServiceType
import com.example.data.model.BtmoShowcaseConfig
import com.example.data.model.BtmoSubscriptionRecord
import com.example.data.model.BtmoTrackType
import com.example.data.model.BtmoUserStatusBundle
import com.example.data.model.SmartTrebleClefConfig
import com.example.data.model.BreadcrumbEntry
import com.example.data.model.Campaign
import com.example.data.model.CategoryNode
import com.example.data.model.ChairMetaConfig
import com.example.data.model.ChairRegistration
import com.example.chat.ChatMediaUploadManager
import com.example.chat.ChatSocketEvent
import com.example.chat.ChatWebSocketClient
import com.example.chat.UploadCancelledException
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.ChatAttachmentItem
import com.example.data.model.ChatBackgroundPresets
import com.example.data.model.ChatConnectionStatus
import com.example.data.model.ChatLinkPreview
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPendingUploadTask
import com.example.data.model.ChatReport
import com.example.data.model.ChatRoom
import com.example.data.model.ChatTypingIndicator
import com.example.data.model.ChatUploadConfig
import com.example.data.model.ChatUploadState
import com.example.data.model.ChatUploadTaskStatus
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubPublicProgram
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.DebateParticipantRecord
import com.example.data.model.DebateTopicConfig
import com.example.data.model.ElevatorFloor
import com.example.data.model.EventApplicationStatus
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.EventParticipationRole
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.EventsRedesignSeedData
import com.example.data.model.ExternalLink
import com.example.data.model.FreeThinkingChair
import com.example.data.model.GenreClub
import com.example.data.model.GroupProductionRequest
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.HouseSubscriptionConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.LiaisonContact
import com.example.data.model.ManagedHallBanner
import com.example.data.model.MediaItem
import com.example.data.model.MokAccessPolicy
import com.example.data.model.MokEventKey
import com.example.data.model.MusicClinicProblemAxis
import com.example.data.model.MusicEvent
import com.example.data.model.NewsComment
import com.example.data.model.NewsPost
import com.example.data.model.NewsSeedData
import com.example.data.model.NotableMember
import com.example.data.model.NotificationAudiencePreview
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.auth.OunBaManApiClient
import com.example.data.model.OunBaManCampaignStatus
import com.example.data.model.OunBaManConfig
import com.example.data.model.OunBaManDashboardSnapshot
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManParticipationRequest
import com.example.data.model.OunBaManVideoItem
import com.example.data.model.OunBaManViewpoint
import org.json.JSONObject
import java.util.UUID
import com.example.data.model.PortalAuthSession
import com.example.data.model.PositionConfig
import com.example.data.model.ProductItem
import com.example.data.model.ProfilePhotoItem
import com.example.data.model.ProfilePhotoUploadState
import com.example.data.model.RegistrationFormConfig
import com.example.util.ProcessedProfileImage
import com.example.util.ProfileImageProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.model.IdentityChangeRequestItem
import com.example.data.model.RecoveryAuditLogItem
import com.example.data.model.TeamForumAccessStatus
import com.example.data.model.TeamForumMemberRecord
import com.example.data.model.TeamForumUserLookupResult
import com.example.data.model.RecoveryVerificationBundle
import com.example.data.model.SectionManagementAction
import com.example.data.model.SectionMembershipAuditLog
import com.example.data.model.SectionMembershipCounts
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SeedData
import com.example.data.model.SmartAccessEngine
import com.example.data.model.SmartAccessSection
import com.example.data.model.SmartMembershipSubmission
import com.example.data.model.SocialLinkItem
import com.example.data.model.SpaceArchiveComment
import com.example.data.model.SpacePieceProposal
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Store
import com.example.data.model.StudentOnboardingData
import com.example.data.model.SuggestionItem
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.SyncConnectionStatus
import com.example.data.model.UserPosition
import com.example.data.model.UserRequest
import com.example.data.model.UserRole
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.data.model.AdminAnalyticsReport
import com.example.data.model.CrmFilterQuery
import com.example.data.model.CrmMemberDetail
import com.example.data.model.CrmMembersPage
import com.example.data.model.DuplicatePhoneScanResult
import com.example.data.model.HierarchicalFilterNode
import com.example.data.model.MEMBERSHIP_VALIDITY_DAYS
import com.example.data.model.MEMBERSHIP_VALIDITY_MS
import com.example.data.model.MembershipDetailDossier
import com.example.data.model.RenewalHistoryEntry
import com.example.data.model.StructureSettingsUpdate
import com.example.data.model.UnifiedMembershipRow
import com.example.data.model.UnifiedMembershipsPage
import com.example.data.model.UnifiedMembershipsQuery
import com.example.data.model.UnifiedStructureDetail
import com.example.data.model.UnifiedStructureItem
import com.example.data.model.UserMergeResult
import com.example.data.model.XlsxExportDataset
import com.example.data.model.distinctByNormalizedId
import com.example.data.repository.AdminCrmProjectionHelper
import com.example.data.repository.BetmoRepository
import com.example.data.repository.MusicClinicDraft
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.UnifiedAdminProjectionHelper
import com.example.util.ChatUploadValidator
import com.example.util.JalaliCalendar
import com.example.util.MembershipXlsxExporter
import com.example.util.ServerClock
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import org.json.JSONArray
import java.io.InputStream

@OptIn(ExperimentalCoroutinesApi::class)
class BetmoViewModel(
    private val repository: BetmoRepository,
    initialSession: PortalAuthSession = PortalAuthSession(),
    private val preferencesRepository: PreferencesRepository? = null,
    private val appContext: Context? = null,
    private val autoSyncIntervalMs: Long = DEFAULT_AUTO_SYNC_INTERVAL_MS
) : ViewModel() {

    companion object {
        const val DEFAULT_AUTO_SYNC_INTERVAL_MS = 30_000L
    }

    // Modular VOD video layer (remote-ready, inert until VideoModuleConfig.USE_REMOTE_VIDEOS = true).
    private val localFallbackVideoDataSource = com.example.video.modular.LocalFallbackVideoDataSource()
    private val remoteVideoDataSource = com.example.video.modular.RemoteVideoDataSource(
        authTokenProvider = { _portalSession.value.token }
    )
    val videoTelemetry = com.example.video.modular.VideoTelemetry()
    val videoRepository = com.example.video.modular.DefaultVideoRepository(
        remoteDataSource = remoteVideoDataSource,
        localFallbackDataSource = localFallbackVideoDataSource
    )
    val videoPlaybackController = com.example.video.modular.VideoPlaybackController(
        repository = videoRepository,
        telemetry = videoTelemetry
    )
    val videoPlaybackState: StateFlow<com.example.video.modular.PlaybackState> =
        videoPlaybackController.playbackState

    fun invalidateVideoCmsMetadataCache() {
        videoRepository.invalidateLocalizedMetadata()
    }

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val _portalSession = MutableStateFlow(initialSession)
    val portalSession: StateFlow<PortalAuthSession> = _portalSession.asStateFlow()

    private val _savedMainAccountSession = MutableStateFlow<PortalAuthSession?>(
        initialSession.takeIf { it.authenticated && !it.isRevoked && it.token.isNotBlank() }
    )
    val savedMainAccountSession: StateFlow<PortalAuthSession?> = _savedMainAccountSession.asStateFlow()

    private val _activeAccountMode = MutableStateFlow(
        if (initialSession.authenticated && !initialSession.isRevoked) ActiveAccountMode.MAIN else ActiveAccountMode.GUEST
    )
    val activeAccountMode: StateFlow<ActiveAccountMode> = _activeAccountMode.asStateFlow()

    private val _isAccountSwitching = MutableStateFlow(false)
    val isAccountSwitching: StateFlow<Boolean> = _isAccountSwitching.asStateFlow()

    private val _accountSwitchError = MutableStateFlow<String?>(null)
    val accountSwitchError: StateFlow<String?> = _accountSwitchError.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _profilePhotoUploadState = MutableStateFlow<ProfilePhotoUploadState>(ProfilePhotoUploadState.Idle)
    val profilePhotoUploadState: StateFlow<ProfilePhotoUploadState> = _profilePhotoUploadState.asStateFlow()
    private var lastFailedPhotoAction: (() -> Unit)? = null

    private val _backendAdmins = MutableStateFlow<List<BackendAdminAccount>>(emptyList())
    val backendAdmins: StateFlow<List<BackendAdminAccount>> = _backendAdmins.asStateFlow()
    private var backendAdminsRefreshJob: Job? = null

    private val _adminMutationInProgress = MutableStateFlow(false)
    val adminMutationInProgress: StateFlow<Boolean> = _adminMutationInProgress.asStateFlow()

    private val _deletingTicketIds = MutableStateFlow<Set<String>>(emptySet())
    val deletingTicketIds: StateFlow<Set<String>> = _deletingTicketIds.asStateFlow()

    private val _deletingNotificationIds = MutableStateFlow<Set<String>>(emptySet())
    val deletingNotificationIds: StateFlow<Set<String>> = _deletingNotificationIds.asStateFlow()

    private val _selectedAdminDetails = MutableStateFlow<AdminAuthClient.AdminDetailsPayload?>(null)
    val selectedAdminDetails: StateFlow<AdminAuthClient.AdminDetailsPayload?> = _selectedAdminDetails.asStateFlow()

    private val _adminDetailsLoading = MutableStateFlow(false)
    val adminDetailsLoading: StateFlow<Boolean> = _adminDetailsLoading.asStateFlow()

    private val _myUnifiedMemberships = MutableStateFlow(UnifiedMembershipUserOverview())
    val myUnifiedMemberships: StateFlow<UnifiedMembershipUserOverview> = _myUnifiedMemberships.asStateFlow()

    private val _adminUnifiedMemberships = MutableStateFlow(UnifiedMembershipAdminOverview())
    val adminUnifiedMemberships: StateFlow<UnifiedMembershipAdminOverview> = _adminUnifiedMemberships.asStateFlow()

    private val _unifiedMembershipLoading = MutableStateFlow(false)
    val unifiedMembershipLoading: StateFlow<Boolean> = _unifiedMembershipLoading.asStateFlow()

    private val _unifiedMembershipSubmitting = MutableStateFlow(false)
    val unifiedMembershipSubmitting: StateFlow<Boolean> = _unifiedMembershipSubmitting.asStateFlow()

    private val _fullAdminOverview = MutableStateFlow(FullAdminOverviewPayload())
    val fullAdminOverview: StateFlow<FullAdminOverviewPayload> = _fullAdminOverview.asStateFlow()

    private val _fullAdminRequests = MutableStateFlow(CentralRequestsPayload())
    val fullAdminRequests: StateFlow<CentralRequestsPayload> = _fullAdminRequests.asStateFlow()

    private val _fullAdminLoading = MutableStateFlow(false)
    val fullAdminLoading: StateFlow<Boolean> = _fullAdminLoading.asStateFlow()

    private val _fullAdminBusy = MutableStateFlow(false)
    val fullAdminBusy: StateFlow<Boolean> = _fullAdminBusy.asStateFlow()

    private val _fullAdminError = MutableStateFlow<String?>(null)
    val fullAdminError: StateFlow<String?> = _fullAdminError.asStateFlow()

    private val syncMutex = Mutex()
    private val sessionRestoreDeferred = CompletableDeferred<Unit>()
    @Volatile
    private var sessionMutationEpoch: Long = 0L
    private val _syncState = MutableStateFlow(BackendSyncState())
    val syncState: StateFlow<BackendSyncState> = _syncState.asStateFlow()
    private var connectivityManagerRef: ConnectivityManager? = null
    private var networkCallbackRef: ConnectivityManager.NetworkCallback? = null
    private var autoSyncJob: Job? = null
    @Volatile
    private var isAppInForeground: Boolean = false
    @Volatile
    private var lastSyncAttemptEpochMs: Long = 0L

    // BTMO Navigation & Onboarding State
    private val _activePosition = MutableStateFlow(initialSession.position)
    val activePosition: StateFlow<UserPosition> = _activePosition.asStateFlow()

    private val _activeOrganizationId = MutableStateFlow(initialSession.organizationId)
    val activeOrganizationId: StateFlow<String> = _activeOrganizationId.asStateFlow()

    private val _selectedHouseId = MutableStateFlow("")
    val selectedHouseId: StateFlow<String> = _selectedHouseId.asStateFlow()

    private val _joinedClubIds = MutableStateFlow<Set<String>>(emptySet())
    val joinedClubIds: StateFlow<Set<String>> = _joinedClubIds.asStateFlow()

    private val _musicClinicDraft = MutableStateFlow(MusicClinicDraft())
    val musicClinicDraft: StateFlow<MusicClinicDraft> = _musicClinicDraft.asStateFlow()

    private val _breadcrumbs = MutableStateFlow<List<BreadcrumbEntry>>(
        listOf(BreadcrumbEntry("access", "دسترسی‌ها"))
    )
    val breadcrumbs: StateFlow<List<BreadcrumbEntry>> = _breadcrumbs.asStateFlow()

    private val _showPublicRedirectDialog = MutableStateFlow(false)
    val showPublicRedirectDialog: StateFlow<Boolean> = _showPublicRedirectDialog.asStateFlow()

    private val _selectedBandPath = MutableStateFlow<BandSelectionPath?>(null)
    val selectedBandPath: StateFlow<BandSelectionPath?> = _selectedBandPath.asStateFlow()

    private val _likedNewsIds = MutableStateFlow<Set<String>>(emptySet())
    val likedNewsIds: StateFlow<Set<String>> = _likedNewsIds.asStateFlow()

    private val _bookmarkedNewsIds = MutableStateFlow<Set<String>>(emptySet())
    val bookmarkedNewsIds: StateFlow<Set<String>> = _bookmarkedNewsIds.asStateFlow()

    private val _likedBargRizanIds = MutableStateFlow<Set<String>>(emptySet())
    val likedBargRizanIds: StateFlow<Set<String>> = _likedBargRizanIds.asStateFlow()

    private val _bargRizanUserReactions = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val bargRizanUserReactions: StateFlow<Map<String, Set<String>>> = _bargRizanUserReactions.asStateFlow()

    private val _chairPollVotes = MutableStateFlow<Map<String, String>>(emptyMap())
    val chairPollVotes: StateFlow<Map<String, String>> = _chairPollVotes.asStateFlow()

    private val _savedSmartMembershipsByUser = MutableStateFlow<Map<String, String>>(emptyMap())

    val smartMembershipProfile: StateFlow<SmartMembershipSubmission?> =
        combine(_portalSession, _savedSmartMembershipsByUser) { session, savedMap ->
            val fromMeta = SmartAccessEngine.fromProfileMeta(session.profileMeta, session.userId)
            if (fromMeta != null) {
                fromMeta
            } else {
                val accountKey = session.userId.trim().ifBlank { "guest" }
                SmartAccessEngine.decodeSubmissionJson(savedMap[accountKey])
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activatedSmartAccess: StateFlow<Set<SmartAccessSection>> =
        smartMembershipProfile
            .map { profile ->
                if (profile == null) emptySet()
                else SmartAccessEngine.evaluate(profile.answers).activatedSections.toSet()
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val currentRole: StateFlow<UserRole> = _portalSession
        .map { it.role }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialSession.role)

    val adminSession: StateFlow<AdminSecuritySession> = _portalSession
        .map { s ->
            AdminSecuritySession(
                backendConfigured = AdminAuthClient.isConfigured(),
                authenticated = s.isAdminSession,
                username = s.username,
                roleLabel = s.roleLabel,
                mustChangePassword = s.mustChangePassword,
                token = s.token,
                tokenVersion = s.tokenVersion,
                permissions = s.permissions,
                isLoading = _authLoading.value,
                errorMessage = _authError.value
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            AdminSecuritySession(backendConfigured = AdminAuthClient.isConfigured())
        )

    private val isEditorFlow: Flow<Boolean> = _portalSession
        .map { it.isAdminSession && !it.mustChangePassword }
        .distinctUntilChanged()

    private fun <T> Flow<T>.safeState(initial: T, label: String): StateFlow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w("BtmoVM", "Fallback state for $label", root)
            emit(initial)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial
        )

    val organizations: StateFlow<List<OrganizationItem>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeOrganizations(editor)
    }.safeState(SeedData.defaultOrganizations, "تشکل‌ها")

    val floors: StateFlow<List<ElevatorFloor>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeFloors(editor)
    }.safeState(SeedData.defaultFloors, "طبقات آسانسور")

    val positionsConfig: StateFlow<List<PositionConfig>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observePositions(editor)
    }.safeState(SeedData.defaultPositions, "جایگاه‌ها")

    val socialLinks: StateFlow<List<SocialLinkItem>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeSocialLinks(editor)
    }.safeState(SeedData.defaultSocialLinks, "شبکه‌های اجتماعی")

    val houses: StateFlow<List<InstrumentHouse>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeHouses(editor)
    }.safeState(SeedData.defaultHouses, "سرای نوازندگان")

    val clubs: StateFlow<List<GenreClub>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeClubs(editor)
    }.safeState(SeedData.defaultClubs, "کلوب‌ها")

    val chatRooms: StateFlow<List<ChatRoom>> = _portalSession.flatMapLatest { session ->
        repository.community.observeChatRooms(session)
    }.safeState(SeedData.defaultChatRooms, "اتاق‌های گفتگو")

    val chatMessages: StateFlow<List<ChatMessage>> = _portalSession.flatMapLatest { session ->
        repository.community.observeChatMessages(session)
    }.safeState(emptyList(), "پیام‌های گفتگو")

    val teamForumAuthorizedUserIds: StateFlow<Set<String>> =
        repository.community.observeTeamForumAuthorizedUserIds()
            .safeState(emptySet(), "اعضای تالار هم‌اندیشی")

    val teamForumAccessStatus: StateFlow<TeamForumAccessStatus?> =
        repository.community.observeTeamForumAccessStatus()
            .safeState(null, "وضعیت دسترسی تالار هم‌اندیشی")

    val teamForumCanManage: StateFlow<Boolean> =
        repository.community.observeTeamForumCanManage()
            .safeState(false, "مجوز مدیریت تالار هم‌اندیشی")

    val teamForumMembers: StateFlow<List<TeamForumMemberRecord>> =
        repository.community.observeTeamForumMembers()
            .safeState(emptyList(), "فهرست اعضای تالار هم‌اندیشی")

    private val _teamForumLookupResults = MutableStateFlow<List<TeamForumUserLookupResult>>(emptyList())
    val teamForumLookupResults: StateFlow<List<TeamForumUserLookupResult>> = _teamForumLookupResults.asStateFlow()

    private val _teamForumLookupLoading = MutableStateFlow(false)
    val teamForumLookupLoading: StateFlow<Boolean> = _teamForumLookupLoading.asStateFlow()

    private val _teamForumLookupError = MutableStateFlow<String?>(null)
    val teamForumLookupError: StateFlow<String?> = _teamForumLookupError.asStateFlow()

    val chatRoomHasMore: StateFlow<Map<String, Boolean>> =
        repository.community.observeChatRoomHasMore()
            .safeState(emptyMap(), "صفحه‌بندی پیام‌ها")

    val notableMembers: StateFlow<List<NotableMember>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeNotableMembers(editor)
    }.safeState(emptyList(), "اعضای شاخص MOK")

    val suggestions: StateFlow<List<SuggestionItem>> = _portalSession.flatMapLatest { session ->
        repository.community.observeSuggestions(session)
    }.safeState(emptyList(), "پورتال پیشنهادات")

    val chatReports: StateFlow<List<ChatReport>> = _portalSession.flatMapLatest { session ->
        repository.community.observeChatReports(session)
    }.safeState(emptyList(), "گزارش‌های تخلف")

    val blockedUsers: StateFlow<List<BlockedUser>> = _portalSession.flatMapLatest { session ->
        repository.community.observeBlockedUsers(session)
    }.safeState(emptyList(), "کاربران مسدود")

    val groupProductions: StateFlow<List<GroupProductionRequest>> = _portalSession.flatMapLatest { session ->
        repository.community.observeGroupProductions(session)
    }.safeState(emptyList(), "تولید آثار گروهی")

    val managedUsers: StateFlow<List<AppUser>> = _portalSession.flatMapLatest { session ->
        val canManage = session.isAdminSession && !session.mustChangePassword && !session.isRevoked &&
            (session.role == UserRole.OWNER || session.role == UserRole.ADMIN || session.hasPermission("USERS"))
        repository.community.observeManagedUsers(canManage)
    }.safeState(emptyList(), "کاربران")

    val eventTimers: StateFlow<List<EventCountdownTimer>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeEventTimers(editor)
    }.safeState(SeedData.defaultEventCountdownTimers, "شمارش معکوس رویدادها")

    val eventCategories: StateFlow<List<EventCategory>> = isEditorFlow.flatMapLatest { editor ->
        repository.observeEventCategories(editor)
    }.safeState(SeedData.defaultEventCategories, "دسته‌بندی رویدادها")

    val homeEventsDisplayConfig: StateFlow<HomeEventsDisplayConfig> =
        repository.community.observeHomeEventsDisplayConfig()
            .safeState(SeedData.defaultHomeEventsDisplayConfig, "تنظیمات نمایش رویدادها در خانه")

    val freeThinkingChairs: StateFlow<List<FreeThinkingChair>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeFreeThinkingChairs(editor)
    }.safeState(SeedData.defaultFreeThinkingChairs, "کرسی‌های آزاداندیشی")

    val chairRegistrations: StateFlow<List<ChairRegistration>> = _portalSession.flatMapLatest { session ->
        repository.community.observeChairRegistrations(session)
    }.safeState(emptyList(), "ثبت‌نام کرسی‌ها")

    val eventBannerConfigs: StateFlow<List<EventBannerConfig>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeEventBannerConfigs(editor)
    }.safeState(EventsRedesignSeedData.defaultBannerConfigs, "بنر شش رویداد")

    val eventCalendarEntries: StateFlow<List<EventCalendarEntry>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeEventCalendarEntries(editor)
    }.safeState(EventsRedesignSeedData.defaultCalendarEntries, "تقویم رویدادها")

    val debateTopicConfig: StateFlow<DebateTopicConfig> =
        repository.community.observeDebateTopicConfig()
            .safeState(EventsRedesignSeedData.defaultDebateTopic, "موضوع کرسی مناظره")

    val debateParticipants: StateFlow<List<DebateParticipantRecord>> = _portalSession.flatMapLatest { session ->
        repository.community.observeDebateParticipants(session)
    }.safeState(emptyList(), "مناظره‌کنندگان و آرا")

    val chairMetaConfigs: StateFlow<List<ChairMetaConfig>> =
        repository.community.observeChairMetaConfigs()
            .safeState(emptyList(), "آرای نظرسنجی کرسی")

    val ounBaManViewpoints: StateFlow<List<OunBaManViewpoint>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeOunBaManViewpoints(editor)
    }.safeState(EventsRedesignSeedData.defaultOunBaManViewpoints, "دیدگاه‌های اون با من")

    val ounBaManNeeds: StateFlow<List<OunBaManNeedItem>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeOunBaManNeeds(editor)
    }.safeState(EventsRedesignSeedData.defaultOunBaManNeeds, "کاستی‌های پویش اون با من")

    private val _ounBaManSnapshot = MutableStateFlow(OunBaManDashboardSnapshot())
    val ounBaManSnapshot: StateFlow<OunBaManDashboardSnapshot> = _ounBaManSnapshot.asStateFlow()

    private val _ounBaManLoading = MutableStateFlow(false)
    val ounBaManLoading: StateFlow<Boolean> = _ounBaManLoading.asStateFlow()

    private val _ounBaManSubmitting = MutableStateFlow(false)
    val ounBaManSubmitting: StateFlow<Boolean> = _ounBaManSubmitting.asStateFlow()

    private val _ounBaManError = MutableStateFlow<String?>(null)
    val ounBaManError: StateFlow<String?> = _ounBaManError.asStateFlow()

    private val _ounBaManCacheLoaded = MutableStateFlow(false)

    val eventRegistrations: StateFlow<List<EventRegistrationApplication>> = _portalSession.flatMapLatest { session ->
        repository.community.observeEventRegistrations(session)
    }.safeState(emptyList(), "درخواست‌های شش رویداد")

    val clubPublicPrograms: StateFlow<List<ClubPublicProgram>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeClubPublicPrograms(editor)
    }.safeState(SeedData.defaultClubPublicPrograms, "برنامه‌های عمومی باشگاه‌ها")

    val clinicProblems: StateFlow<List<MusicClinicProblemAxis>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeMusicClinicProblems(editor)
    }.safeState(SeedData.defaultMusicClinicProblems, "محورهای کلینیک موسیقی")

    val houseSubscriptionConfigs: StateFlow<List<HouseSubscriptionConfig>> =
        repository.community.observeHouseSubscriptionConfigs()
            .safeState(SeedData.defaultHouseSubscriptionConfigs, "تنظیمات خانه‌های ساز")

    val clubSubscriptionConfigs: StateFlow<List<ClubSubscriptionConfig>> =
        repository.community.observeClubSubscriptionConfigs()
            .safeState(SeedData.defaultClubSubscriptionConfigs, "تنظیمات کلوب‌ها")

    val spaceMemberships: StateFlow<List<SpaceSubscriptionMember>> = _portalSession.flatMapLatest { session ->
        repository.community.observeSpaceMemberships(session)
    }.safeState(emptyList(), "عضویت خانه‌ها و کلوب‌ها")

    val clubExecutiveRequests: StateFlow<List<ClubExecutiveRequest>> = _portalSession.flatMapLatest { session ->
        repository.community.observeClubExecutiveRequests(session)
    }.safeState(emptyList(), "درخواست‌های اجرایی کلوب‌ها")

    val managedHallBanners: StateFlow<List<ManagedHallBanner>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeManagedHallBanners(editor)
    }.safeState(SeedData.defaultManagedHallBanners, "زیرساخت تالارها")

    val pieceProposals: StateFlow<List<SpacePieceProposal>> =
        repository.community.observePieceProposals()
            .safeState(emptyList(), "پیشنهاد قطعات")

    val archiveComments: StateFlow<List<SpaceArchiveComment>> =
        repository.community.observeArchiveComments()
            .safeState(emptyList(), "نظرات آرشیو")

    val adminAuditLogs: StateFlow<List<AdminAuditLog>> = _portalSession.flatMapLatest { session ->
        repository.community.observeAuditLogs(session)
    }.safeState(emptyList(), "گزارش ممیزی مدیران")

    val orgMemberships: StateFlow<List<OrganizationMembershipItem>> = _portalSession.flatMapLatest { session ->
        repository.community.observeOrgMemberships(session)
    }.safeState(emptyList(), "عضویت تشکل‌ها")

    val hasVerifiedSpecializedAccess: StateFlow<Boolean> = combine(
        _portalSession,
        orgMemberships
    ) { session, memberships ->
        session.authenticated && (
            session.isAdminSession ||
                session.isAmbassador ||
                session.isAngelsApproved ||
                session.position.isSpecializedTrack ||
                memberships.any {
                    it.status.equals("APPROVED", ignoreCase = true) &&
                        it.trackKey.uppercase() in setOf("SPECIALIZED", "ATLAS", "ANGELS")
                }
            )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = initialSession.authenticated && (
            initialSession.isAdminSession ||
                initialSession.isAmbassador ||
                initialSession.isAngelsApproved ||
                initialSession.position.isSpecializedTrack
            )
    )

    val categories: StateFlow<List<CategoryNode>> = isEditorFlow.flatMapLatest { editor ->
        repository.observeCategories(editor)
            .map { remote ->
                val filtered = remote.filterNot { it.id == "comm_skill_center" }
                    .distinctByNormalizedId { it.id }
                if (filtered.isEmpty()) SeedData.allInitialCategories else filtered.sortedBy { it.sortOrder }
            }
    }.safeState(SeedData.allInitialCategories, "دسته‌بندی‌ها")

    val pages: StateFlow<List<CmsPage>> = isEditorFlow.flatMapLatest { editor ->
        repository.observePages(editor)
            .map { list -> list.distinctByNormalizedId { it.id }.sortedBy { it.sortOrder } }
    }.safeState(emptyList(), "صفحات")

    val mediaItems: StateFlow<List<MediaItem>> = isEditorFlow.flatMapLatest { editor ->
        repository.observeMedia(editor)
            .map { list -> list.distinctByNormalizedId { it.id }.sortedBy { it.sortOrder } }
    }.safeState(SeedData.defaultMediaItems, "رسانه‌ها")

    val externalLinks: StateFlow<List<ExternalLink>> = isEditorFlow.flatMapLatest { editor ->
        repository.observeExternalLinks(editor).map { it.distinctByNormalizedId { item -> item.id } }
    }.safeState(emptyList(), "لینک‌ها")

    val events: StateFlow<List<MusicEvent>> = isEditorFlow.flatMapLatest { editor ->
        repository.observeEvents(editor).map { it.distinctByNormalizedId { item -> item.id } }
    }.safeState(SeedData.defaultEvents, "رویدادها")

    val workshops: StateFlow<List<Workshop>> = isEditorFlow.flatMapLatest { editor ->
        repository.observeWorkshops(editor).map { it.distinctByNormalizedId { item -> item.id } }
    }.safeState(emptyList(), "کارگاه‌ها")

    val artists: StateFlow<List<Artist>> = isEditorFlow.flatMapLatest { editor ->
        repository.observeArtists(editor).map { it.distinctByNormalizedId { item -> item.id } }
    }.safeState(emptyList(), "هنرمندان")

    val venues: StateFlow<List<Venue>> = isEditorFlow.flatMapLatest { editor ->
        repository.observeVenues(editor).map { it.distinctByNormalizedId { item -> item.id } }
    }.safeState(SeedData.defaultVenues, "مکان‌های اجرا")

    val campaigns: StateFlow<List<Campaign>> = isEditorFlow.flatMapLatest { editor ->
        repository.observeCampaigns(editor).map { it.distinctByNormalizedId { item -> item.id } }
    }.safeState(emptyList(), "پویش‌ها")

    val stores: StateFlow<List<Store>> = isEditorFlow.flatMapLatest { editor ->
        repository.observeStores(editor).map { it.distinctByNormalizedId { item -> item.id } }
    }.safeState(emptyList(), "نمایشگاه موسیقی")

    val products: StateFlow<List<ProductItem>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeProducts(editor)
    }.safeState(SeedData.defaultProducts, "محصولات و خدمات")

    val supportTickets: StateFlow<List<SupportTicket>> = _portalSession.flatMapLatest { session ->
        repository.community.observeTickets(session)
    }.safeState(emptyList(), "تیکت‌های پشتیبانی")

    val ticketMessages: StateFlow<List<SupportTicketMessage>> = _portalSession.flatMapLatest { session ->
        repository.community.observeTicketMessages(session)
    }.safeState(emptyList(), "پیام‌های تیکت")

    private val persistedReadNotificationIds: StateFlow<Set<String>> =
        (preferencesRepository?.readNotificationIds ?: kotlinx.coroutines.flow.flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val notificationsEnabled: StateFlow<Boolean> =
        (preferencesRepository?.notificationsEnabled ?: kotlinx.coroutines.flow.flowOf(true))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    fun setNotificationsEnabled(enabled: Boolean) {
        preferencesRepository?.let { prefs ->
            viewModelScope.launch {
                prefs.setNotificationsEnabled(enabled)
            }
        }
    }

    val notifications: StateFlow<List<AppNotification>> = combine(
        _portalSession.flatMapLatest { session ->
            repository.community.observeNotifications(session)
        },
        persistedReadNotificationIds
    ) { list, localReadIds ->
        list.map { n ->
            if (n.id in localReadIds) n.copy(isRead = true) else n
        }
    }.safeState(emptyList(), "اعلان‌ها")

    val unreadNotificationCount: StateFlow<Int> = combine(
        _portalSession,
        notifications,
        persistedReadNotificationIds
    ) { session, list, localReadIds ->
        val actorKey = if (session.isAdminSession && session.username.isNotBlank()) "admin:${session.username}" else session.userId
        val nowMs = System.currentTimeMillis()
        val activeList = list.filter { n ->
            if (n.status.equals("DRAFT", ignoreCase = true)) return@filter false
            if (n.status.equals("SCHEDULED", ignoreCase = true) && n.scheduledAt.isNotBlank()) {
                val schedMs = com.example.util.JalaliCalendar.parseIsoEpochMs(n.scheduledAt)
                if (schedMs == null || schedMs > nowMs) return@filter false
            }
            true
        }
        if (!session.authenticated || session.userId.isBlank()) {
            activeList.count { !it.isRead && it.id !in localReadIds }
        } else {
            activeList.count {
                !it.isRead &&
                    it.id !in localReadIds &&
                    session.userId !in it.readBy &&
                    actorKey !in it.readBy
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    private val _ticketVoiceUploading = MutableStateFlow(false)
    val ticketVoiceUploading: StateFlow<Boolean> = _ticketVoiceUploading.asStateFlow()

    private val _notificationAudiencePreview = MutableStateFlow<NotificationAudiencePreview?>(null)
    val notificationAudiencePreview: StateFlow<NotificationAudiencePreview?> = _notificationAudiencePreview.asStateFlow()

    private val _notificationDeliveryLogs = MutableStateFlow<List<NotificationDeliveryLog>>(emptyList())
    val notificationDeliveryLogs: StateFlow<List<NotificationDeliveryLog>> = _notificationDeliveryLogs.asStateFlow()

    private val _hasMoreNotifications = MutableStateFlow(true)
    val hasMoreNotifications: StateFlow<Boolean> = _hasMoreNotifications.asStateFlow()

    val ounBaManConfig: StateFlow<OunBaManConfig> = repository.community.observeOunBaManConfig()
        .safeState(SeedData.defaultOunBaManConfig, "پویش اون با من")

    val registrationFormConfig: StateFlow<RegistrationFormConfig> = repository.community.observeRegistrationFormConfig()
        .safeState(SeedData.defaultRegistrationFormConfig, "فرم ثبت‌نام")

    val newsPosts: StateFlow<List<NewsPost>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeNewsPosts(editor)
    }.safeState(NewsSeedData.defaultNewsPosts, "اخبار و اطلاعیه‌ها")

    val newsComments: StateFlow<List<NewsComment>> = repository.community.observeNewsComments()
        .safeState(emptyList(), "دیدگاه‌های اخبار")

    val internalBanners: StateFlow<List<InternalBanner>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeInternalBanners(editor)
    }.safeState(SeedData.defaultInternalBanners, "بنرهای اطلاع‌رسانی")

    val bargRizanEntries: StateFlow<List<BargRizanMonthlyEntry>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeBargRizanEntries(editor)
    }.safeState(SeedData.defaultBargRizanEntries, "برگ‌ریزان ماهانه")

    val bargRizanComments: StateFlow<List<BargRizanComment>> = repository.community.observeBargRizanComments()
        .safeState(SeedData.defaultBargRizanComments, "دیدگاه‌های برگ‌ریزان")

    val btmoShowcaseConfig: StateFlow<BtmoShowcaseConfig> =
        repository.community.observeBtmoShowcaseConfig()
            .safeState(SeedData.defaultBtmoShowcaseConfig, "محتوای بخش BTMO")

    val cardThemeConfig: StateFlow<com.example.ui.theme.MokCardThemeConfig> =
        repository.community.observeCardThemeConfig()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = com.example.ui.theme.MokCardThemeConfig()
            )

    val cmsLocale: StateFlow<String> = repository.community.cmsStore.activeLocale

    val cmsSyncState: StateFlow<com.example.ui.cms.MokCmsSyncState> = repository.community.cmsStore.syncState

    val cmsConfig: StateFlow<com.example.ui.cms.MokCmsConfig> =
        repository.community.cmsStore.activeCmsConfig

    private val cmsFetchJobsByLocale = java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.Job>()

    val smartTrebleClefConfig: StateFlow<SmartTrebleClefConfig> =
        repository.community.observeSmartTrebleClefConfig()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = SmartTrebleClefConfig()
            )

    val appUpdateConfig: StateFlow<AppUpdateConfig> =
        repository.community.observeAppUpdateConfig()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = AppUpdateConfig()
            )

    val activeEnsemblesConfig: StateFlow<ActiveEnsemblesConfig> =
        repository.community.observeActiveEnsemblesConfig()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = ActiveEnsemblesConfig.defaultConfig()
            )

    private val _appUpdateServerVerified = MutableStateFlow(false)
    private val _appUpdateChecking = MutableStateFlow(false)
    val appUpdateChecking: StateFlow<Boolean> = _appUpdateChecking.asStateFlow()
    private val _appUpdateCenterState = MutableStateFlow(com.example.data.model.AppUpdateCenterState())
    val appUpdateCenterState: StateFlow<com.example.data.model.AppUpdateCenterState> = _appUpdateCenterState.asStateFlow()
    private val _appUpdateCenterBusy = MutableStateFlow(false)
    val appUpdateCenterBusy: StateFlow<Boolean> = _appUpdateCenterBusy.asStateFlow()
    private val _latestReleaseManifest = MutableStateFlow<com.example.data.model.AppReleaseManifest?>(null)
    val latestReleaseManifest: StateFlow<com.example.data.model.AppReleaseManifest?> = _latestReleaseManifest.asStateFlow()
    private val _releaseRepositoryState = MutableStateFlow(com.example.data.model.ReleaseRepositorySnapshot())
    val releaseRepositoryState: StateFlow<com.example.data.model.ReleaseRepositorySnapshot> = _releaseRepositoryState.asStateFlow()
    private val _releaseDownloadProgress = MutableStateFlow(com.example.data.model.ReleaseDownloadProgressState())
    val releaseDownloadProgress: StateFlow<com.example.data.model.ReleaseDownloadProgressState> = _releaseDownloadProgress.asStateFlow()
    private val _releaseUploadProgress = MutableStateFlow(0f)
    val releaseUploadProgress: StateFlow<Float> = _releaseUploadProgress.asStateFlow()
    private var lastAppUpdateCheckEpochMs: Long = 0L
    private val _dismissedOptionalUpdate = MutableStateFlow(0 to "")

    val appUpdateEvaluation: StateFlow<AppUpdateEvaluationResult> = combine(
        appUpdateConfig,
        _appUpdateServerVerified,
        _syncState,
        _dismissedOptionalUpdate
    ) { cfg, serverVerified, sync, dismissed ->
        val onlineNow = sync.isNetworkAvailable && isDeviceNetworkConnected()
        evaluateAppUpdate(
            config = cfg,
            installedVersionCode = BuildConfig.VERSION_CODE,
            installedVersionName = BuildConfig.VERSION_NAME,
            isServerVerified = serverVerified && onlineNow,
            isNetworkAvailable = onlineNow,
            dismissedOptionalVersionCode = dismissed.first,
            dismissedOptionalVersionName = dismissed.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppUpdateEvaluationResult(
            status = AppUpdateRequirementStatus.UP_TO_DATE,
            installedVersionCode = BuildConfig.VERSION_CODE,
            installedVersionName = BuildConfig.VERSION_NAME
        )
    )

    private val _btmoPublicOverview = MutableStateFlow(BtmoPublicOverview())
    val btmoPublicOverview: StateFlow<BtmoPublicOverview> = _btmoPublicOverview.asStateFlow()

    private val _btmoUserStatus = MutableStateFlow(BtmoUserStatusBundle())
    val btmoUserStatus: StateFlow<BtmoUserStatusBundle> = _btmoUserStatus.asStateFlow()

    private val _btmoAdminWorkspace = MutableStateFlow(BtmoAdminWorkspaceBundle())
    val btmoAdminWorkspace: StateFlow<BtmoAdminWorkspaceBundle> = _btmoAdminWorkspace.asStateFlow()

    private val _btmoLoading = MutableStateFlow(false)
    val btmoLoading: StateFlow<Boolean> = _btmoLoading.asStateFlow()

    private val _btmoSubmitting = MutableStateFlow(false)
    val btmoSubmitting: StateFlow<Boolean> = _btmoSubmitting.asStateFlow()

    private val _btmoMembershipGate = MutableStateFlow(com.example.data.model.BtmoMembershipGateState())
    val btmoMembershipGate: StateFlow<com.example.data.model.BtmoMembershipGateState> = _btmoMembershipGate.asStateFlow()

    private val _myPerformerApplications = MutableStateFlow<List<com.example.data.model.EventPerformerApplicationRecord>>(emptyList())
    val myPerformerApplications: StateFlow<List<com.example.data.model.EventPerformerApplicationRecord>> = _myPerformerApplications.asStateFlow()

    private val _adminPerformerApplications = MutableStateFlow<List<com.example.data.model.EventPerformerApplicationRecord>>(emptyList())
    val adminPerformerApplications: StateFlow<List<com.example.data.model.EventPerformerApplicationRecord>> = _adminPerformerApplications.asStateFlow()

    private val _btmoSyncLogs = MutableStateFlow<List<com.example.data.model.BtmoSyncLogRecord>>(emptyList())
    val btmoSyncLogs: StateFlow<List<com.example.data.model.BtmoSyncLogRecord>> = _btmoSyncLogs.asStateFlow()

    private val _pendingBtmoReturnRoute = MutableStateFlow<String?>(null)
    val pendingBtmoReturnRoute: StateFlow<String?> = _pendingBtmoReturnRoute.asStateFlow()

    private val _pendingBtmoReturnLabel = MutableStateFlow<String?>(null)
    val pendingBtmoReturnLabel: StateFlow<String?> = _pendingBtmoReturnLabel.asStateFlow()

    private val _adminMembersDirectory = MutableStateFlow(com.example.data.model.AdminMembersDirectoryState())
    val adminMembersDirectory: StateFlow<com.example.data.model.AdminMembersDirectoryState> = _adminMembersDirectory.asStateFlow()

    private val _selectedMemberDossier = MutableStateFlow<com.example.data.model.AdminMemberDossier?>(null)
    val selectedMemberDossier: StateFlow<com.example.data.model.AdminMemberDossier?> = _selectedMemberDossier.asStateFlow()

    private val _memberDossierLoading = MutableStateFlow(false)
    val memberDossierLoading: StateFlow<Boolean> = _memberDossierLoading.asStateFlow()

    val bargRizanVideos: StateFlow<List<BargRizanArchiveVideo>> = isEditorFlow.flatMapLatest { editor ->
        repository.community.observeBargRizanArchiveVideos(editor)
    }.safeState(SeedData.defaultBargRizanVideos, "ویدئوهای برگ‌ریزان")

    val contactSettings: StateFlow<ContactSettings> = repository.observeContactSettings()
        .safeState(SeedData.defaultContactSettings, "تنظیمات تماس")

    val requests: StateFlow<List<UserRequest>> = _portalSession.flatMapLatest { session ->
        repository.observeRequests(session)
            .map { list -> list.distinctByNormalizedId { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L } }
    }.safeState(emptyList(), "درخواست‌ها")

    private val _remoteAdminStats = MutableStateFlow<AdminDashboardStats?>(null)
    val adminStats: StateFlow<AdminDashboardStats> = combine(
        _remoteAdminStats,
        managedUsers,
        organizations,
        products,
        events,
        workshops,
        orgMemberships,
        requests,
        chatRooms,
        supportTickets,
        eventTimers,
        freeThinkingChairs
    ) { values ->
        val remote = values[0] as AdminDashboardStats?
        @Suppress("UNCHECKED_CAST")
        val usersList = values[1] as List<AppUser>
        @Suppress("UNCHECKED_CAST")
        val orgsList = values[2] as List<OrganizationItem>
        @Suppress("UNCHECKED_CAST")
        val prodsList = values[3] as List<ProductItem>
        @Suppress("UNCHECKED_CAST")
        val eventsList = values[4] as List<MusicEvent>
        @Suppress("UNCHECKED_CAST")
        val wsList = values[5] as List<Workshop>
        @Suppress("UNCHECKED_CAST")
        val memsList = values[6] as List<OrganizationMembershipItem>
        @Suppress("UNCHECKED_CAST")
        val reqsList = values[7] as List<UserRequest>
        @Suppress("UNCHECKED_CAST")
        val roomsList = values[8] as List<ChatRoom>
        @Suppress("UNCHECKED_CAST")
        val ticketsList = values[9] as List<SupportTicket>
        @Suppress("UNCHECKED_CAST")
        val timersList = values[10] as List<EventCountdownTimer>
        @Suppress("UNCHECKED_CAST")
        val chairsList = values[11] as List<FreeThinkingChair>

        remote?.copy(
            timersCount = timersList.size,
            chairsCount = chairsList.size
        ) ?: AdminDashboardStats(
            usersCount = usersList.size,
            organizationsCount = orgsList.size,
            productsCount = prodsList.size,
            eventsCount = eventsList.size,
            workshopsCount = wsList.size,
            membershipsCount = memsList.size,
            pendingMembershipsCount = memsList.count { it.status == "PENDING" },
            requestsCount = reqsList.size,
            newRequestsCount = reqsList.count { it.status == "NEW" },
            chatRoomsCount = roomsList.size,
            directOrGroupRoomsCount = roomsList.count { it.roomType == "DIRECT" || it.roomType == "GROUP" },
            ticketsCount = ticketsList.size,
            unansweredTicketsCount = ticketsList.count { it.status == "OPEN" || it.status == "IN_PROGRESS" },
            timersCount = timersList.size,
            chairsCount = chairsList.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminDashboardStats())

    private val _chatUploadState = MutableStateFlow<ChatUploadState>(ChatUploadState.Idle)
    val chatUploadState: StateFlow<ChatUploadState> = _chatUploadState.asStateFlow()
    private var chatUploadJob: Job? = null
    private var activeSingleUploadTaskId: String = ""

    private val chatWebSocketClient = ChatWebSocketClient()
    private val chatMediaUploadManager = ChatMediaUploadManager()

    val chatConnectionStatus: StateFlow<ChatConnectionStatus> = chatWebSocketClient.connectionStatus
    private val _activeChatRoomId = MutableStateFlow("")
    private val _chatOnlineCountByRoom = MutableStateFlow<Map<String, Int>>(emptyMap())
    val chatOnlineCountByRoom: StateFlow<Map<String, Int>> = _chatOnlineCountByRoom.asStateFlow()
    private val _typingIndicatorsByRoom = MutableStateFlow<Map<String, List<ChatTypingIndicator>>>(emptyMap())
    val typingIndicatorsByRoom: StateFlow<Map<String, List<ChatTypingIndicator>>> = _typingIndicatorsByRoom.asStateFlow()

    private val _chatAppearancePreferences = MutableStateFlow(ChatAppearancePreferences())
    val chatAppearancePreferences: StateFlow<ChatAppearancePreferences> = _chatAppearancePreferences.asStateFlow()

    private val _pinnedChatRoomIds = MutableStateFlow<Set<String>>(emptySet())
    val pinnedChatRoomIds: StateFlow<Set<String>> = _pinnedChatRoomIds.asStateFlow()

    private val _pinnedChatMessageByRoom = MutableStateFlow<Map<String, String>>(emptyMap())
    val pinnedChatMessageByRoom: StateFlow<Map<String, String>> = _pinnedChatMessageByRoom.asStateFlow()

    private val _socialSpaceState = MutableStateFlow(SocialSpaceUiState())
    val socialSpaceState: StateFlow<SocialSpaceUiState> = _socialSpaceState.asStateFlow()

    private val _stagedCustomChatBackgroundUrl = MutableStateFlow<String?>(null)
    val stagedCustomChatBackgroundUrl: StateFlow<String?> = _stagedCustomChatBackgroundUrl.asStateFlow()

    private val _chatUploadConfig = MutableStateFlow(ChatUploadConfig())
    val chatUploadConfig: StateFlow<ChatUploadConfig> = _chatUploadConfig.asStateFlow()

    private val _pendingChatUploads = MutableStateFlow<List<ChatPendingUploadTask>>(emptyList())
    val pendingChatUploads: StateFlow<List<ChatPendingUploadTask>> = _pendingChatUploads.asStateFlow()

    private val _stagedChatAttachments = MutableStateFlow<List<ChatAttachmentItem>>(emptyList())
    val stagedChatAttachments: StateFlow<List<ChatAttachmentItem>> = _stagedChatAttachments.asStateFlow()

    private val _composerLinkPreview = MutableStateFlow<ChatLinkPreview?>(null)
    val composerLinkPreview: StateFlow<ChatLinkPreview?> = _composerLinkPreview.asStateFlow()
    private var linkPreviewJob: Job? = null
    private val retryUploadPayloads = mutableMapOf<String, Triple<String, String, ByteArray>>()

    data class PublicMemberProfileUiState(
        val loading: Boolean = false,
        val profile: com.example.data.model.PublicMemberProfile? = null,
        val errorMessage: String? = null
    )

    private val _publicMemberProfileState = MutableStateFlow<PublicMemberProfileUiState?>(null)
    val publicMemberProfileState: StateFlow<PublicMemberProfileUiState?> = _publicMemberProfileState.asStateFlow()

    // --- SECTION 2: PASSWORDLESS IDENTITY ACCOUNT RECOVERY STATE ---
    private val _recoveryLoading = MutableStateFlow(false)
    val recoveryLoading: StateFlow<Boolean> = _recoveryLoading.asStateFlow()
    private val _recoveryError = MutableStateFlow<String?>(null)
    val recoveryError: StateFlow<String?> = _recoveryError.asStateFlow()
    private val _recoveryRequiresStepUp = MutableStateFlow(false)
    val recoveryRequiresStepUp: StateFlow<Boolean> = _recoveryRequiresStepUp.asStateFlow()
    private val _recoveryRetryAfterSeconds = MutableStateFlow(0)
    val recoveryRetryAfterSeconds: StateFlow<Int> = _recoveryRetryAfterSeconds.asStateFlow()

    private val _identityChangeLoading = MutableStateFlow(false)
    val identityChangeLoading: StateFlow<Boolean> = _identityChangeLoading.asStateFlow()
    private val _identityChangeMessage = MutableStateFlow<String?>(null)
    val identityChangeMessage: StateFlow<String?> = _identityChangeMessage.asStateFlow()
    private val _identityChangeRequests = MutableStateFlow<List<IdentityChangeRequestItem>>(emptyList())
    val identityChangeRequests: StateFlow<List<IdentityChangeRequestItem>> = _identityChangeRequests.asStateFlow()
    private val _recoveryAuditLogs = MutableStateFlow<List<RecoveryAuditLogItem>>(emptyList())
    val recoveryAuditLogs: StateFlow<List<RecoveryAuditLogItem>> = _recoveryAuditLogs.asStateFlow()

    // --- SECTION 3: INDEPENDENT 4-SECTION MEMBERSHIP APPROVAL SYSTEM & UNIFIED ADMIN CENTER ---
    private val _sectionMemberships = MutableStateFlow<List<SectionMembershipItem>>(emptyList())
    val sectionMemberships: StateFlow<List<SectionMembershipItem>> = _sectionMemberships.asStateFlow()
    private val _sectionMembershipCounts = MutableStateFlow(SectionMembershipCounts())
    val sectionMembershipCounts: StateFlow<SectionMembershipCounts> = _sectionMembershipCounts.asStateFlow()
    private val _sectionMembershipAuditLogs = MutableStateFlow<List<SectionMembershipAuditLog>>(emptyList())
    val sectionMembershipAuditLogs: StateFlow<List<SectionMembershipAuditLog>> = _sectionMembershipAuditLogs.asStateFlow()

    private val _unifiedMembershipsQuery = MutableStateFlow(UnifiedMembershipsQuery())
    val unifiedMembershipsQuery: StateFlow<UnifiedMembershipsQuery> = _unifiedMembershipsQuery.asStateFlow()
    private val _remoteUnifiedStructures = MutableStateFlow<List<UnifiedStructureItem>?>(null)
    private val _remoteHierarchicalTree = MutableStateFlow<List<HierarchicalFilterNode>?>(null)
    private val _remoteUnifiedMembershipsPage = MutableStateFlow<UnifiedMembershipsPage?>(null)
    private val _unifiedAdminLoading = MutableStateFlow(false)
    val unifiedAdminLoading: StateFlow<Boolean> = _unifiedAdminLoading.asStateFlow()
    private val _selectedMembershipDossier = MutableStateFlow<MembershipDetailDossier?>(null)
    val selectedMembershipDossier: StateFlow<MembershipDetailDossier?> = _selectedMembershipDossier.asStateFlow()
    private val _dossierLoading = MutableStateFlow(false)
    val dossierLoading: StateFlow<Boolean> = _dossierLoading.asStateFlow()
    private val _selectedStructureDetail = MutableStateFlow<UnifiedStructureDetail?>(null)
    val selectedStructureDetail: StateFlow<UnifiedStructureDetail?> = _selectedStructureDetail.asStateFlow()
    private val _structureDetailLoading = MutableStateFlow(false)
    val structureDetailLoading: StateFlow<Boolean> = _structureDetailLoading.asStateFlow()
    private val _remoteAnalyticsReport = MutableStateFlow<AdminAnalyticsReport?>(null)

    private val _crmFilterQuery = MutableStateFlow(CrmFilterQuery())
    val crmFilterQuery: StateFlow<CrmFilterQuery> = _crmFilterQuery.asStateFlow()
    private val _crmLoading = MutableStateFlow(false)
    val crmLoading: StateFlow<Boolean> = _crmLoading.asStateFlow()
    private val _remoteCrmMembersPage = MutableStateFlow<CrmMembersPage?>(null)
    private val _selectedCrmMemberDetail = MutableStateFlow<CrmMemberDetail?>(null)
    val selectedCrmMemberDetail: StateFlow<CrmMemberDetail?> = _selectedCrmMemberDetail.asStateFlow()
    private val _crmDetailLoading = MutableStateFlow(false)
    val crmDetailLoading: StateFlow<Boolean> = _crmDetailLoading.asStateFlow()
    private val _remoteDuplicatePhoneScan = MutableStateFlow<DuplicatePhoneScanResult?>(null)

    private fun mergeSpaceIntoSectionMemberships(
        sectionList: List<SectionMembershipItem>,
        spaceList: List<SpaceSubscriptionMember>
    ): List<SectionMembershipItem> {
        if (spaceList.isEmpty()) return sectionList
        val seenKeys = sectionList.map {
            val cid = UnifiedAdminProjectionHelper.canonicalStructureId(it.sectionType, it.sectionId)
            "${it.userId.trim()}|${it.sectionType.wireValue}|$cid"
        }.toSet()
        val extra = spaceList.mapNotNull { sp ->
            val st = SectionType.fromRaw(sp.targetType)
            val cid = UnifiedAdminProjectionHelper.canonicalStructureId(st, sp.targetId)
            val key = "${sp.userId.trim()}|${st.wireValue}|$cid"
            if (key in seenKeys) null
            else SectionMembershipItem(
                id = sp.id,
                userId = sp.userId,
                userName = sp.userName,
                userPhone = sp.phone,
                sectionType = st,
                sectionId = cid,
                sectionTitle = sp.targetTitle,
                status = SectionMembershipStatus.fromRaw(sp.effectiveStatus()),
                requestNote = sp.notes,
                adminNote = sp.adminNote,
                rejectionReason = sp.rejectionReason,
                cancellationReason = sp.cancellationReason,
                createdAt = sp.createdAtText,
                startAt = if (sp.startedAtEpochMs > 0L) UnifiedAdminProjectionHelper.toIsoUtc(sp.startedAtEpochMs) else "",
                startAtMs = sp.startedAtEpochMs,
                endAt = if (sp.expiresAtEpochMs > 0L) UnifiedAdminProjectionHelper.toIsoUtc(sp.expiresAtEpochMs) else "",
                endAtMs = sp.expiresAtEpochMs,
                renewalCount = sp.renewalCount
            )
        }
        return sectionList + extra
    }

    private val mergedUnifiedMembershipsFlow: Flow<List<SectionMembershipItem>> = combine(
        _sectionMemberships,
        spaceMemberships
    ) { sec, space -> mergeSpaceIntoSectionMemberships(sec, space) }

    val unifiedStructures: StateFlow<List<UnifiedStructureItem>> = combine(
        _remoteUnifiedStructures,
        houses,
        clubs,
        venues,
        managedHallBanners,
        organizations,
        houseSubscriptionConfigs,
        clubSubscriptionConfigs,
        mergedUnifiedMembershipsFlow,
        _backendAdmins
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val remote = values[0] as List<UnifiedStructureItem>?
        if (remote != null && remote.isNotEmpty() && AdminAuthClient.isConfigured()) {
            remote
        } else {
            @Suppress("UNCHECKED_CAST")
            UnifiedAdminProjectionHelper.buildDynamicStructureCatalog(
                houses = values[1] as List<InstrumentHouse>,
                clubs = values[2] as List<GenreClub>,
                venues = values[3] as List<Venue>,
                managedHalls = values[4] as List<ManagedHallBanner>,
                organizations = values[5] as List<OrganizationItem>,
                houseConfigs = values[6] as List<HouseSubscriptionConfig>,
                clubConfigs = values[7] as List<ClubSubscriptionConfig>,
                memberships = values[8] as List<SectionMembershipItem>,
                admins = values[9] as List<BackendAdminAccount>
            )
        }
    }.safeState(emptyList(), "ساختارهای یکپارچه MOK")

    val hierarchicalFilterTree: StateFlow<List<HierarchicalFilterNode>> = combine(
        _remoteHierarchicalTree,
        unifiedStructures,
        mergedUnifiedMembershipsFlow
    ) { remoteTree, structs, mems ->
        if (remoteTree != null && remoteTree.isNotEmpty() && AdminAuthClient.isConfigured()) {
            remoteTree
        } else {
            UnifiedAdminProjectionHelper.buildHierarchicalFilterTree(structs, mems)
        }
    }.safeState(emptyList(), "درخت فیلتر سلسله‌مراتبی")

    val unifiedMembershipRows: StateFlow<List<UnifiedMembershipRow>> = combine(
        mergedUnifiedMembershipsFlow,
        managedUsers,
        unifiedStructures,
        _portalSession
    ) { mems, users, structs, session ->
        UnifiedAdminProjectionHelper.toUnifiedRows(mems, users, structs, session)
    }.safeState(emptyList(), "ردیف‌های یکپارچه عضویت")

    val unifiedMembershipsPage: StateFlow<UnifiedMembershipsPage> = combine(
        _remoteUnifiedMembershipsPage,
        _unifiedMembershipsQuery,
        mergedUnifiedMembershipsFlow,
        managedUsers,
        unifiedStructures,
        _portalSession
    ) { values ->
        val remotePage = values[0] as UnifiedMembershipsPage?
        val query = values[1] as UnifiedMembershipsQuery
        if (remotePage != null && AdminAuthClient.isConfigured()) {
            remotePage
        } else {
            @Suppress("UNCHECKED_CAST")
            UnifiedAdminProjectionHelper.queryUnifiedMemberships(
                query = query,
                memberships = values[2] as List<SectionMembershipItem>,
                users = values[3] as List<AppUser>,
                structures = values[4] as List<UnifiedStructureItem>,
                session = values[5] as PortalAuthSession
            )
        }
    }.safeState(UnifiedMembershipsPage(), "صفحه عضویت‌های یکپارچه")

    val unifiedAnalyticsReport: StateFlow<AdminAnalyticsReport> = combine(
        _remoteAnalyticsReport,
        managedUsers,
        unifiedStructures,
        mergedUnifiedMembershipsFlow,
        _sectionMembershipAuditLogs,
        _portalSession,
        _backendAdmins
    ) { values ->
        val remote = values[0] as AdminAnalyticsReport?
        if (remote != null && AdminAuthClient.isConfigured()) {
            remote
        } else {
            @Suppress("UNCHECKED_CAST")
            UnifiedAdminProjectionHelper.buildAnalyticsReport(
                users = values[1] as List<AppUser>,
                structures = values[2] as List<UnifiedStructureItem>,
                memberships = values[3] as List<SectionMembershipItem>,
                auditLogs = values[4] as List<SectionMembershipAuditLog>,
                session = values[5] as PortalAuthSession,
                admins = values[6] as List<BackendAdminAccount>
            )
        }
    }.safeState(AdminAnalyticsReport(), "گزارش آمار و عملکرد MOK")

    val crmMembersPage: StateFlow<CrmMembersPage> = combine(
        _remoteCrmMembersPage,
        _crmFilterQuery,
        managedUsers,
        _sectionMemberships,
        orgMemberships,
        spaceMemberships,
        requests,
        supportTickets,
        organizations,
        houses,
        clubs,
        venues,
        managedHallBanners,
        _backendAdmins
    ) { values ->
        val remote = values[0] as CrmMembersPage?
        if (remote != null && AdminAuthClient.isConfigured()) {
            remote
        } else {
            @Suppress("UNCHECKED_CAST")
            AdminCrmProjectionHelper.buildMembersPageFromLocalState(
                query = values[1] as CrmFilterQuery,
                users = values[2] as List<AppUser>,
                sectionMemberships = values[3] as List<SectionMembershipItem>,
                orgMemberships = values[4] as List<OrganizationMembershipItem>,
                spaceMemberships = values[5] as List<SpaceSubscriptionMember>,
                requests = values[6] as List<UserRequest>,
                tickets = values[7] as List<SupportTicket>,
                organizations = values[8] as List<OrganizationItem>,
                houses = values[9] as List<InstrumentHouse>,
                clubs = values[10] as List<GenreClub>,
                venues = values[11] as List<Venue>,
                managedHalls = values[12] as List<ManagedHallBanner>,
                admins = values[13] as List<BackendAdminAccount>
            )
        }
    }.safeState(CrmMembersPage(), "مدیریت یکپارچه کاربران و اعضا (CRM)")

    val duplicatePhoneScanResult: StateFlow<DuplicatePhoneScanResult> = combine(
        _remoteDuplicatePhoneScan,
        managedUsers,
        _backendAdmins,
        _sectionMemberships,
        orgMemberships,
        spaceMemberships,
        requests,
        supportTickets,
        organizations
    ) { values ->
        val remote = values[0] as DuplicatePhoneScanResult?
        if (remote != null && AdminAuthClient.isConfigured()) {
            remote
        } else {
            @Suppress("UNCHECKED_CAST")
            AdminCrmProjectionHelper.findDuplicatePhoneGroupsFromLocalState(
                users = values[1] as List<AppUser>,
                admins = values[2] as List<BackendAdminAccount>,
                sectionMemberships = values[3] as List<SectionMembershipItem>,
                orgMemberships = values[4] as List<OrganizationMembershipItem>,
                spaceMemberships = values[5] as List<SpaceSubscriptionMember>,
                requests = values[6] as List<UserRequest>,
                tickets = values[7] as List<SupportTicket>,
                organizations = values[8] as List<OrganizationItem>
            )
        }
    }.safeState(DuplicatePhoneScanResult(), "شناسایی شماره‌های تکراری MOK")

    // --- SECTION 4: LIVE AUDIO CONFERENCE ROOMS ---
    private var customAudioTransportFactory: ((Context) -> LiveAudioTransport)? = null
    private val liveAudioRoomManager: LiveAudioRoomManager? by lazy {
        appContext?.let { ctx ->
            val factory = customAudioTransportFactory
            if (factory != null) LiveAudioRoomManager(ctx, factory)
            else LiveAudioRoomManager(ctx)
        }
    }
    private val _audioRooms = MutableStateFlow<List<AudioRoomItem>>(emptyList())
    val audioRooms: StateFlow<List<AudioRoomItem>> = _audioRooms.asStateFlow()
    private val _activeAudioRoom = MutableStateFlow<AudioRoomItem?>(null)
    val activeAudioRoom: StateFlow<AudioRoomItem?> = _activeAudioRoom.asStateFlow()
    private val _audioConnectionState = MutableStateFlow(AudioRoomConnectionState.DISCONNECTED)
    val audioRoomConnectionState: StateFlow<AudioRoomConnectionState> = _audioConnectionState.asStateFlow()
    private val _audioSpeakerphoneOn = MutableStateFlow(true)
    val audioSpeakerphoneOn: StateFlow<Boolean> = _audioSpeakerphoneOn.asStateFlow()
    private val _audioServerWarning = MutableStateFlow<String?>(null)
    val audioServerWarning: StateFlow<String?> = _audioServerWarning.asStateFlow()

    init {
        // 1. Hydrate local offline cache asynchronously off the Main thread so startup never stalls UI rendering
        _syncState.value = BackendSyncState(
            status = if (isDeviceNetworkConnected()) SyncConnectionStatus.SYNCING else SyncConnectionStatus.OFFLINE,
            lastSyncedEpochMs = 0L,
            usingCachedData = false,
            usingDefaultSeedData = true,
            isNetworkAvailable = isDeviceNetworkConnected()
        )
        val offlineHydrationJob = viewModelScope.launch(Dispatchers.IO) {
            val (hasInitialCache, cachedEpochMs) = repository.hydrateFromOfflineCache()
            if (hasInitialCache) {
                val netNow = isDeviceNetworkConnected()
                _syncState.value = _syncState.value.copy(
                    lastSyncedEpochMs = cachedEpochMs,
                    usingCachedData = true,
                    usingDefaultSeedData = false,
                    isNetworkAvailable = netNow
                )
            }
        }

        if (initialSession.authenticated) {
            repository.community.seedUserSnapshotForOfflineManagement(initialSession)
        }
        if (initialSession.isAdminSession && !initialSession.mustChangePassword) {
            if (initialSession.canAccessAdminManagement) {
                refreshBackendAdmins()
            }
            if (initialSession.isAdminOrOwner) {
                refreshRecoveryAdminData()
            }
            refreshAdminStats()
            refreshSectionMemberships()
            refreshSectionMembershipAuditLogs()
            refreshAdminUnifiedMemberships()
        } else if (initialSession.authenticated) {
            refreshSectionMemberships()
            refreshMyUnifiedMemberships()
        }
        if (AdminAuthClient.isConfigured() && initialSession.token.isNotBlank()) {
            refreshAudioRooms()
        }
        liveAudioRoomManager?.let { mgr ->
            viewModelScope.launch { mgr.connectionState.collect { _audioConnectionState.value = it } }
            viewModelScope.launch { mgr.speakerphoneOn.collect { _audioSpeakerphoneOn.value = it } }
            viewModelScope.launch { mgr.serverWarning.collect { _audioServerWarning.value = it } }
        }
        startChatRealtimeCollectors()
        registerNetworkConnectivityObserver()
        viewModelScope.launch {
            combine(mediaItems, bargRizanVideos) { media, archive ->
                media to archive
            }.collect { (media, archive) ->
                localFallbackVideoDataSource.updateCatalog(media, archive)
                videoRepository.invalidateLocalizedMetadata()
            }
        }
        if (preferencesRepository != null) {
            val prefs = preferencesRepository
            viewModelScope.launch {
                try {
                    val savedThemeRaw = prefs.savedCardThemeConfigJson.firstOrNull().orEmpty()
                    val cmsLocaleInitial = com.example.ui.cms.MokCmsKeyNormalizer.DEFAULT_LOCALE
                    val cmsHydrationGen = repository.community.cmsStore.currentGeneration(cmsLocaleInitial)
                    val savedCmsRaw = prefs.observeCmsConfigJson(cmsLocaleInitial).firstOrNull().orEmpty()
                    val savedClefRaw = prefs.savedSmartTrebleClefConfigJson.firstOrNull().orEmpty()
                    val savedAppUpdateRaw = prefs.savedAppUpdateConfigJson.firstOrNull().orEmpty()
                    val savedEnsemblesRaw = prefs.savedActiveEnsemblesConfigJson.firstOrNull().orEmpty()
                    val savedBtmoRaw = prefs.savedBtmoPublicOverviewJson.firstOrNull().orEmpty()
                    withContext(Dispatchers.Default) {
                        com.example.ui.theme.MokCardThemeConfig.fromRawJson(savedThemeRaw)?.let { savedTheme ->
                            repository.community.applyLocalCardThemeConfig(savedTheme)
                        }
                        com.example.ui.cms.MokCmsConfig.fromRawJson(savedCmsRaw)?.let { savedCms ->
                            repository.community.cmsStore.applySeededCacheIfFresh(
                                cached = savedCms,
                                locale = cmsLocaleInitial,
                                expectedGeneration = cmsHydrationGen
                            )
                        }
                        SmartTrebleClefConfig.fromRawJson(savedClefRaw)?.let { savedClef ->
                            repository.community.applyLocalSmartTrebleClefConfig(savedClef)
                        }
                        AppUpdateConfig.fromRawJson(savedAppUpdateRaw)?.let { savedUpdate ->
                            repository.community.applyLocalAppUpdateConfig(savedUpdate)
                        }
                        ActiveEnsemblesConfig.fromRawJson(savedEnsemblesRaw)?.let { savedEnsembles ->
                            repository.community.applyLocalActiveEnsemblesConfig(savedEnsembles)
                        }
                        if (savedBtmoRaw.isNotBlank()) {
                            runCatching { JSONObject(savedBtmoRaw) }.getOrNull()?.let { obj ->
                                _btmoPublicOverview.value = BtmoNetworkJsonMapper.parsePublicOverview(obj)
                            }
                        }
                    }
                    val lastInstalledCode = prefs.lastInstalledVersionCode.firstOrNull() ?: 0
                    if (lastInstalledCode > 0 && lastInstalledCode != BuildConfig.VERSION_CODE) {
                        prefs.clearDismissedOptionalUpdate()
                        _dismissedOptionalUpdate.value = 0 to ""
                        _appUpdateServerVerified.value = false
                    }
                    if (lastInstalledCode != BuildConfig.VERSION_CODE) {
                        prefs.saveLastInstalledVersionCode(BuildConfig.VERSION_CODE)
                    }
                    val dismissedCode = prefs.dismissedOptionalUpdateVersionCode.firstOrNull() ?: 0
                    val dismissedName = prefs.dismissedOptionalUpdateVersionName.firstOrNull().orEmpty()
                    _dismissedOptionalUpdate.value = dismissedCode to dismissedName
                    if (!initialSession.authenticated && !_portalSession.value.authenticated) {
                        val savedRaw = prefs.savedSessionJson.firstOrNull().orEmpty()
                        val decoded = PreferencesRepository.decodePortalSession(savedRaw)
                        val preferredMode = prefs.getActiveAccountMode()
                        if (decoded != null && decoded.authenticated && !decoded.isRevoked && decoded.token.isNotBlank()) {
                            _savedMainAccountSession.value = decoded
                            if (preferredMode == ActiveAccountMode.GUEST) {
                                _activeAccountMode.value = ActiveAccountMode.GUEST
                                _portalSession.value = PortalAuthSession()
                            } else {
                                sessionMutationEpoch++
                                _activeAccountMode.value = ActiveAccountMode.MAIN
                                _portalSession.value = decoded
                                _activePosition.value = decoded.position
                                if (decoded.organizationId.isNotBlank()) {
                                    _activeOrganizationId.value = decoded.organizationId
                                }
                                repository.community.seedUserSnapshotForOfflineManagement(decoded)
                                if (decoded.isAdminSession && !decoded.mustChangePassword) {
                                    if (decoded.canAccessAdminManagement) {
                                        refreshBackendAdmins()
                                    }
                                    refreshAdminStats()
                                }
                            }
                        } else {
                            _savedMainAccountSession.value = null
                            _activeAccountMode.value = ActiveAccountMode.GUEST
                        }
                    }
                } finally {
                    sessionRestoreDeferred.complete(Unit)
                }
                offlineHydrationJob.join()
                performSyncWithBackend(force = true, overrideBaseUrl = null, silent = false)
            }
            viewModelScope.launch {
                prefs.likedNewsIds.collect { ids -> _likedNewsIds.value = ids }
            }
            viewModelScope.launch {
                prefs.bookmarkedNewsIds.collect { ids -> _bookmarkedNewsIds.value = ids }
            }
            viewModelScope.launch {
                prefs.selectedBandPathId.collect { pathId ->
                    if (pathId.isNotBlank()) {
                        BandCatalog.findByPathId(pathId)?.let { _selectedBandPath.value = it }
                    }
                }
            }
            viewModelScope.launch {
                prefs.selectedHouseId.collect { houseId ->
                    if (houseId.isNotBlank()) {
                        _selectedHouseId.value = houseId
                    }
                }
            }
            viewModelScope.launch {
                prefs.joinedClubIds.collect { ids ->
                    if (ids.isNotEmpty() || _joinedClubIds.value.isEmpty()) {
                        _joinedClubIds.value = ids
                    }
                }
            }
            viewModelScope.launch {
                prefs.musicClinicDraft.collect { draft ->
                    _musicClinicDraft.value = draft
                }
            }
            viewModelScope.launch {
                prefs.chairPollVotes.collect { votes ->
                    _chairPollVotes.value = votes
                }
            }
            viewModelScope.launch {
                prefs.smartMembershipByUser.collect { records ->
                    _savedSmartMembershipsByUser.value = records
                }
            }
        } else {
            sessionRestoreDeferred.complete(Unit)
            syncWithBackend(force = true)
        }
    }

    private fun isDeviceNetworkConnected(): Boolean {
        val ctx = appContext ?: return true
        return runCatching {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching true
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    private fun registerNetworkConnectivityObserver() {
        val ctx = appContext ?: return
        runCatching {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _syncState.value = _syncState.value.copy(isNetworkAvailable = true)
                    syncWithBackend(force = false)
                }

                override fun onLost(network: Network) {
                    val stillOnline = isDeviceNetworkConnected()
                    if (!stillOnline) {
                        val hasCache = repository.hasOfflineCache()
                        _syncState.value = _syncState.value.copy(
                            status = SyncConnectionStatus.OFFLINE,
                            isNetworkAvailable = false,
                            usingCachedData = hasCache,
                            usingDefaultSeedData = !hasCache
                        )
                    }
                }
            }
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(req, callback)
            connectivityManagerRef = cm
            networkCallbackRef = callback
        }
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (!inForeground) {
            autoSyncJob?.cancel()
            autoSyncJob = null
            return
        }
        if (autoSyncJob?.isActive == true) return
        val intervalMs = autoSyncIntervalMs.coerceAtLeast(100L)
        autoSyncJob = viewModelScope.launch {
            sessionRestoreDeferred.await()
            while (isActive && isAppInForeground) {
                val now = System.currentTimeMillis()
                val shouldPollNow = _syncState.value.status == SyncConnectionStatus.OFFLINE ||
                    _syncState.value.status == SyncConnectionStatus.ERROR ||
                    lastSyncAttemptEpochMs == 0L ||
                    (now - lastSyncAttemptEpochMs) >= intervalMs
                if (shouldPollNow) {
                    performSyncWithBackend(force = false, overrideBaseUrl = null, silent = true)
                    repository.community.refreshTeamForumAccess(_portalSession.value)
                }
                // Periodic silent server release check every 10 minutes while foregrounded
                val updateCheckIntervalMs = 10L * 60L * 1000L
                if (lastAppUpdateCheckEpochMs == 0L || (now - lastAppUpdateCheckEpochMs) >= updateCheckIntervalMs) {
                    lastAppUpdateCheckEpochMs = now
                    checkAppUpdateFromServer(silent = true)
                }
                delay(intervalMs)
            }
        }
    }

    fun checkAppUpdateFromServer(silent: Boolean = false) {
        viewModelScope.launch {
            if (!isDeviceNetworkConnected()) {
                _appUpdateServerVerified.value = false
                if (!silent) {
                    _toastMessage.tryEmit("اتصال اینترنت برقرار نیست؛ بررسی نسخه روی سرور انجام نشد.")
                }
                return@launch
            }
            if (!AdminAuthClient.isConfigured()) {
                _appUpdateServerVerified.value = true
                return@launch
            }
            _appUpdateChecking.value = true
            lastAppUpdateCheckEpochMs = System.currentTimeMillis()
            try {
                AdminAuthClient.fetchLatestReleaseManifest(
                    installedVersionCode = BuildConfig.VERSION_CODE,
                    installedVersionName = BuildConfig.VERSION_NAME
                ).fold(
                    onSuccess = { (serverCfg, manifest) ->
                        _latestReleaseManifest.value = manifest
                        repository.community.applyLocalAppUpdateConfig(serverCfg)
                        preferencesRepository?.saveAppUpdateConfig(serverCfg)
                        _appUpdateServerVerified.value = true
                        if (!silent) {
                            val eval = evaluateAppUpdate(
                                config = serverCfg,
                                installedVersionCode = BuildConfig.VERSION_CODE,
                                installedVersionName = BuildConfig.VERSION_NAME,
                                isServerVerified = true,
                                isNetworkAvailable = true
                            )
                            val msg = when (eval.status) {
                                AppUpdateRequirementStatus.UP_TO_DATE -> "برنامه شما به‌روز است (نسخه ${BuildConfig.VERSION_NAME})."
                                AppUpdateRequirementStatus.OPTIONAL_AVAILABLE -> "نسخه جدید ${serverCfg.latestVersionName} روی سرور آماده است."
                                AppUpdateRequirementStatus.FORCED_REQUIRED -> "نسخه جدید ${serverCfg.latestVersionName} برای ادامه استفاده الزامی است."
                            }
                            _toastMessage.tryEmit(msg)
                        }
                    },
                    onFailure = { err ->
                        _appUpdateServerVerified.value = false
                        if (!silent) {
                            _toastMessage.tryEmit(err.localizedMessage ?: "بررسی نسخه جدید از سرور انجام نشد.")
                        }
                    }
                )
            } finally {
                _appUpdateChecking.value = false
            }
        }
    }

    fun dismissOptionalAppUpdate() {
        val currentCfg = appUpdateConfig.value
        val code = currentCfg.latestVersionCode
        val name = currentCfg.latestVersionName
        _dismissedOptionalUpdate.value = code to name
        preferencesRepository?.let { prefs ->
            viewModelScope.launch {
                prefs.saveDismissedOptionalUpdate(code, name)
            }
        }
    }

    fun retryBackendSync() {
        syncWithBackend(force = true)
    }

    fun syncWithBackend(force: Boolean = false, overrideBaseUrl: String? = null) {
        viewModelScope.launch {
            performSyncWithBackend(force = force, overrideBaseUrl = overrideBaseUrl, silent = false)
        }
    }

    private suspend fun performSyncWithBackend(
        force: Boolean,
        overrideBaseUrl: String?,
        silent: Boolean
    ) {
        if (!syncMutex.tryLock()) {
            return
        }
        try {
            lastSyncAttemptEpochMs = System.currentTimeMillis()
            val netAvailable = isDeviceNetworkConnected()
            if (!netAvailable) {
                val (hasCache, cachedAt) = withContext(Dispatchers.IO) {
                    repository.hydrateFromOfflineCache()
                }
                _syncState.value = BackendSyncState(
                    status = SyncConnectionStatus.OFFLINE,
                    lastSyncedEpochMs = cachedAt.takeIf { it > 0L } ?: _syncState.value.lastSyncedEpochMs,
                    usingCachedData = hasCache,
                    usingDefaultSeedData = !hasCache,
                    errorMessage = "اتصال اینترنت برقرار نیست.",
                    isNetworkAvailable = false
                )
                return
            }

            if (!silent || _syncState.value.status != SyncConnectionStatus.ONLINE) {
                _syncState.value = _syncState.value.copy(
                    status = SyncConnectionStatus.SYNCING,
                    errorMessage = null,
                    isNetworkAvailable = true
                )
            }

            val sessionEpochAtStart = sessionMutationEpoch
            val currentSession = _portalSession.value
            val result = withContext(Dispatchers.IO) {
                repository.synchronizeWithBackend(currentSession, overrideBaseUrl)
            }

            // Guard against race conditions: if the user logged in/out while sync was in flight,
            // never overwrite or invalidate the newer session with a stale sync response.
            if (sessionMutationEpoch == sessionEpochAtStart) {
                if (result.sessionInvalidated && currentSession.authenticated) {
                    sessionMutationEpoch++
                    _portalSession.value = PortalAuthSession()
                    _savedMainAccountSession.value = null
                    _activeAccountMode.value = ActiveAccountMode.GUEST
                    _backendAdmins.value = emptyList()
                    _remoteAdminStats.value = null
                    _btmoUserStatus.value = BtmoUserStatusBundle()
                    _btmoAdminWorkspace.value = BtmoAdminWorkspaceBundle()
                    preferencesRepository?.clearSessionJson()
                    preferencesRepository?.setActiveAccountMode(ActiveAccountMode.GUEST)
                    _toastMessage.tryEmit("نشست حساب شما توسط سرور لغو شده است. لطفاً مجدداً وارد شوید.")
                } else if (currentSession.authenticated &&
                    _activeAccountMode.value == ActiveAccountMode.MAIN &&
                    result.refreshedSession != null &&
                    result.refreshedSession.authenticated &&
                    !result.refreshedSession.isRevoked &&
                    result.refreshedSession != _portalSession.value
                ) {
                    val fresh = result.refreshedSession
                    _portalSession.value = fresh
                    _savedMainAccountSession.value = fresh
                    _activePosition.value = fresh.position
                    if (fresh.organizationId.isNotBlank()) {
                        _activeOrganizationId.value = fresh.organizationId
                    }
                    preferencesRepository?.saveSessionJson(fresh)
                    if (fresh.canAccessAdminManagement) {
                        refreshBackendAdmins(overrideBaseUrl)
                    } else {
                        _backendAdmins.value = emptyList()
                    }
                    if (fresh.isAdminSession && !fresh.mustChangePassword) {
                        refreshAdminStats(overrideBaseUrl)
                    }
                }
            }
            if (result.synced) {
                val latestTheme = cardThemeConfig.value
                if (latestTheme.hasAnyCustomization || latestTheme.updatedAtEpochMs > 0L) {
                    preferencesRepository?.saveCardThemeConfig(latestTheme)
                }
                val latestCms = cmsConfig.value
                if (latestCms.hasAnyCustomization || latestCms.updatedAtEpochMs > 0L) {
                    preferencesRepository?.saveCmsConfig(latestCms, latestCms.locale)
                }
                refreshGlobalCmsTexts(locale = cmsLocale.value, force = false)
                val latestClef = smartTrebleClefConfig.value
                if (latestClef.updatedAtEpochMs > 0L) {
                    preferencesRepository?.saveSmartTrebleClefConfig(latestClef)
                }
                val latestEnsembles = activeEnsemblesConfig.value
                if (latestEnsembles.updatedAtEpochMs > 0L) {
                    preferencesRepository?.saveActiveEnsemblesConfig(latestEnsembles)
                }
                if (AdminAuthClient.isConfigured()) {
                    AdminAuthClient.fetchAppUpdateStatus(
                        installedVersionCode = BuildConfig.VERSION_CODE,
                        installedVersionName = BuildConfig.VERSION_NAME,
                        overrideBaseUrl = overrideBaseUrl
                    ).onSuccess { serverCfg ->
                        repository.community.applyLocalAppUpdateConfig(serverCfg)
                        preferencesRepository?.saveAppUpdateConfig(serverCfg)
                        _appUpdateServerVerified.value = true
                    }
                    AdminAuthClient.fetchBtmoPublicOverview(overrideBaseUrl).onSuccess { ov ->
                        _btmoPublicOverview.value = ov
                        preferencesRepository?.saveBtmoPublicOverviewJson(
                            BtmoNetworkJsonMapper.encodePublicOverview(ov).toString()
                        )
                    }
                } else {
                    preferencesRepository?.saveAppUpdateConfig(appUpdateConfig.value)
                    _appUpdateServerVerified.value = true
                }
            } else {
                _appUpdateServerVerified.value = false
            }

            val effectiveSession = _portalSession.value
            if (effectiveSession.authenticated && result.synced) {
                if (effectiveSession.token.isNotBlank()) {
                    AdminAuthClient.fetchMyBtmoStatus(effectiveSession.token, overrideBaseUrl).onSuccess { st ->
                        _btmoUserStatus.value = st
                    }
                }
                if (effectiveSession.isAdminSession && !effectiveSession.mustChangePassword && effectiveSession.token.isNotBlank()) {
                    AdminAuthClient.fetchAdminStats(effectiveSession.token, overrideBaseUrl).onSuccess {
                        _remoteAdminStats.value = it
                    }
                    if (effectiveSession.resolvedIsPrimaryOwner) {
                        repository.community.refreshAuditLogs(effectiveSession)
                    }
                }
            }

            if (result.synced) {
                _syncState.value = BackendSyncState(
                    status = SyncConnectionStatus.ONLINE,
                    lastSyncedEpochMs = result.lastSyncedEpochMs,
                    usingCachedData = false,
                    usingDefaultSeedData = false,
                    errorMessage = null,
                    isNetworkAvailable = true
                )
            } else {
                val hasCache = result.fromCacheFallback || repository.hasOfflineCache()
                val latestTs = result.lastSyncedEpochMs.takeIf { it > 0L }
                    ?: _syncState.value.lastSyncedEpochMs
                _syncState.value = BackendSyncState(
                    status = if (isDeviceNetworkConnected()) SyncConnectionStatus.ERROR else SyncConnectionStatus.OFFLINE,
                    lastSyncedEpochMs = latestTs,
                    usingCachedData = hasCache,
                    usingDefaultSeedData = !hasCache,
                    errorMessage = result.errorMessage,
                    isNetworkAvailable = isDeviceNetworkConnected()
                )
            }
        } finally {
            syncMutex.unlock()
        }
    }

    fun refreshServerClock() {
        viewModelScope.launch {
            repository.refreshServerClock()
        }
    }

    fun refreshMemberships() {
        viewModelScope.launch {
            val session = _portalSession.value
            if (!session.authenticated) return@launch
            runCatching { repository.community.refreshOrgMemberships(session) }
            runCatching { repository.community.refreshPortalExpansionData(session) }
            refreshSectionMemberships()
            if (session.isAdminSession && !session.mustChangePassword) {
                refreshAdminUnifiedMemberships()
            } else {
                refreshMyUnifiedMemberships()
            }
            refreshAudioRooms()
            if (session.isAdminSession && !session.mustChangePassword) {
                refreshSectionMembershipAuditLogs()
                if (session.isOwner || session.isAdmin) refreshRecoveryAdminData()
            }
        }
    }

    fun refreshAdminStats(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.mustChangePassword || session.token.isBlank()) return
        viewModelScope.launch {
            AdminAuthClient.fetchAdminStats(session.token, overrideBaseUrl).onSuccess {
                _remoteAdminStats.value = it
            }
        }
    }

    fun pushBreadcrumb(routeKey: String, label: String) {
        val clean = BreadcrumbEntry(routeKey, label)
        val current = _breadcrumbs.value
        val existingIdx = current.indexOfFirst { it.routeKey == routeKey }
        _breadcrumbs.value = when {
            routeKey == "access" || routeKey == "LANDING" -> listOf(clean)
            existingIdx >= 0 -> current.take(existingIdx + 1)
            else -> (current + clean).takeLast(5)
        }
    }

    fun selectPosition(position: UserPosition) {
        // Only updates the browsed guide selection; never self-grants verified specialized privileges.
        _activePosition.value = position
    }

    fun selectOrganization(orgId: String) {
        _activeOrganizationId.value = orgId
        _portalSession.value = _portalSession.value.copy(organizationId = orgId)
    }

    fun selectPrimaryHouse(houseId: String) {
        _selectedHouseId.value = houseId
        _toastMessage.tryEmit("خانه تخصصی ساز شما با موفقیت انتخاب شد.")
        viewModelScope.launch {
            preferencesRepository?.setSelectedHouseId(houseId)
            refreshMemberships()
        }
    }

    fun toggleClubMembership(clubId: String) {
        val current = _joinedClubIds.value
        val joined = clubId !in current
        val updated = if (joined) current + clubId else current - clubId
        _joinedClubIds.value = updated
        viewModelScope.launch {
            preferencesRepository?.setJoinedClubIds(updated)
            refreshMemberships()
        }
    }

    fun updateMusicClinicDraft(draft: MusicClinicDraft) {
        _musicClinicDraft.value = draft
        preferencesRepository?.let { prefs ->
            viewModelScope.launch { prefs.saveMusicClinicDraft(draft) }
        }
    }

    fun clearMusicClinicDraft() {
        _musicClinicDraft.value = MusicClinicDraft()
        preferencesRepository?.let { prefs ->
            viewModelScope.launch { prefs.clearMusicClinicDraft() }
        }
    }

    fun checkSpecializedAccessAndPromptIfPublic(): Boolean {
        if (!hasVerifiedSpecializedAccess.value) {
            _showPublicRedirectDialog.value = true
            return true
        }
        return false
    }

    fun dismissPublicRedirectDialog() {
        _showPublicRedirectDialog.value = false
    }

    fun clearError() {
        _errorMessage.value = null
        _authError.value = null
    }

    fun clearAccountSwitchError() {
        _accountSwitchError.value = null
    }

    private fun clearUserScopedTransientStates() {
        liveAudioRoomManager?.stopSession()
        _activeAudioRoom.value = null
        _sectionMemberships.value = emptyList()
        _sectionMembershipCounts.value = SectionMembershipCounts()
        _myUnifiedMemberships.value = UnifiedMembershipUserOverview()
        _adminUnifiedMemberships.value = UnifiedMembershipAdminOverview()
        _btmoUserStatus.value = BtmoUserStatusBundle()
        _btmoAdminWorkspace.value = BtmoAdminWorkspaceBundle()
        _btmoMembershipGate.value = com.example.data.model.BtmoMembershipGateState()
        _myPerformerApplications.value = emptyList()
        _myServerRequests.value = emptyList()
        _myServerRequestsLoading.value = false
        _myServerRequestsError.value = null
        _adminPerformerApplications.value = emptyList()
        _btmoSyncLogs.value = emptyList()
        _pendingBtmoReturnRoute.value = null
        _pendingBtmoReturnLabel.value = null
        _adminMembersDirectory.value = com.example.data.model.AdminMembersDirectoryState()
        _selectedMemberDossier.value = null
        _memberDossierLoading.value = false
        _sectionMembershipAuditLogs.value = emptyList()
        _identityChangeRequests.value = emptyList()
        _recoveryAuditLogs.value = emptyList()
        _backendAdmins.value = emptyList()
        _remoteAdminStats.value = null
        _ounBaManSnapshot.value = _ounBaManSnapshot.value.copy(
            submittedNeeds = emptyList(),
            totalSubmittedNeedsCount = 0,
            newSubmittedNeedsCount = 0,
            participations = emptyList()
        )
    }

    private fun hydrateAuthenticatedSessionState(sanitized: PortalAuthSession) {
        repository.community.seedUserSnapshotForOfflineManagement(sanitized)
        refreshProfilePhotos()
        refreshSectionMemberships()
        if (sanitized.isAdminSession) refreshAdminUnifiedMemberships() else refreshMyUnifiedMemberships()
        refreshBtmoMembershipGate()
        refreshMyPerformerApplications()
        refreshAudioRooms()
        if (sanitized.isAdminSession && !sanitized.mustChangePassword) {
            if (sanitized.canAccessAdminManagement) {
                refreshBackendAdmins()
            } else {
                _backendAdmins.value = emptyList()
            }
            if (sanitized.isAdminOrOwner) {
                refreshRecoveryAdminData()
            }
            refreshAdminStats()
            refreshSectionMembershipAuditLogs()
        } else {
            _backendAdmins.value = emptyList()
            _remoteAdminStats.value = null
        }
    }

    /**
     * Switches between the preserved authenticated Main Account and the existing Guest Mode
     * without logging out, deleting, or invalidating the Main Account session.
     */
    fun switchAccountMode(
        target: ActiveAccountMode,
        onRequireAuth: (() -> Unit)? = null
    ) {
        if (_isAccountSwitching.value) return
        if (_activeAccountMode.value == target &&
            ((target == ActiveAccountMode.GUEST && !_portalSession.value.authenticated) ||
                (target == ActiveAccountMode.MAIN && _portalSession.value.authenticated))
        ) {
            return
        }

        _accountSwitchError.value = null
        _isAccountSwitching.value = true

        viewModelScope.launch {
            try {
                when (target) {
                    ActiveAccountMode.GUEST -> {
                        val currentMain = _portalSession.value
                        if (currentMain.authenticated && !currentMain.isRevoked && currentMain.token.isNotBlank()) {
                            _savedMainAccountSession.value = currentMain
                            preferencesRepository?.saveSessionJson(currentMain)
                        }
                        sessionMutationEpoch++
                        _activeAccountMode.value = ActiveAccountMode.GUEST
                        _portalSession.value = PortalAuthSession()
                        _activePosition.value = UserPosition.PUBLIC
                        _activeOrganizationId.value = ""
                        clearUserScopedTransientStates()
                        preferencesRepository?.setActiveAccountMode(ActiveAccountMode.GUEST)
                        _toastMessage.tryEmit("حالت مهمان فعال شد. حساب اصلی شما بدون خروج در پس‌زمینه محفوظ است.")
                        syncWithBackend(force = true)
                    }

                    ActiveAccountMode.MAIN -> {
                        var candidate = _savedMainAccountSession.value
                        if (candidate == null || !candidate.authenticated || candidate.isRevoked || candidate.token.isBlank()) {
                            val savedRaw = preferencesRepository?.savedSessionJson?.firstOrNull().orEmpty()
                            candidate = PreferencesRepository.decodePortalSession(savedRaw)
                        }
                        if (candidate == null || !candidate.authenticated || candidate.isRevoked || candidate.token.isBlank()) {
                            _savedMainAccountSession.value = null
                            _activeAccountMode.value = ActiveAccountMode.GUEST
                            preferencesRepository?.setActiveAccountMode(ActiveAccountMode.GUEST)
                            _accountSwitchError.value = "نشست فعالی برای حساب اصلی یافت نشد. لطفاً وارد شوید."
                            onRequireAuth?.invoke()
                            return@launch
                        }
                        sessionMutationEpoch++
                        _savedMainAccountSession.value = candidate
                        _activeAccountMode.value = ActiveAccountMode.MAIN
                        _portalSession.value = candidate
                        _activePosition.value = candidate.position
                        _activeOrganizationId.value = candidate.organizationId
                        preferencesRepository?.setActiveAccountMode(ActiveAccountMode.MAIN)
                        hydrateAuthenticatedSessionState(candidate)
                        _toastMessage.tryEmit("حساب اصلی بدون نیاز به ورود مجدد بازیابی شد.")
                        syncWithBackend(force = true)
                    }
                }
            } catch (err: Exception) {
                _accountSwitchError.value = err.message ?: "خطا در تغییر نوع حساب. لطفاً دوباره تلاش کنید."
            } finally {
                _isAccountSwitching.value = false
            }
        }
    }

    fun updateSession(newSession: PortalAuthSession) {
        val sanitized = if (newSession.isRevoked) PortalAuthSession() else newSession
        sessionMutationEpoch++
        _portalSession.value = sanitized
        _activePosition.value = sanitized.position
        _activeOrganizationId.value = if (sanitized.authenticated) sanitized.organizationId else ""
        _authError.value = null
        _accountSwitchError.value = null
        if (sanitized.authenticated && sanitized.token.isNotBlank()) {
            _savedMainAccountSession.value = sanitized
            _activeAccountMode.value = ActiveAccountMode.MAIN
        } else {
            _savedMainAccountSession.value = null
            _activeAccountMode.value = ActiveAccountMode.GUEST
        }
        viewModelScope.launch {
            if (sanitized.authenticated && sanitized.token.isNotBlank()) {
                preferencesRepository?.saveSessionJson(sanitized)
                preferencesRepository?.setActiveAccountMode(ActiveAccountMode.MAIN)
            } else {
                preferencesRepository?.clearSessionJson()
                preferencesRepository?.setActiveAccountMode(ActiveAccountMode.GUEST)
            }
        }
        if (sanitized.authenticated) {
            hydrateAuthenticatedSessionState(sanitized)
        } else {
            clearUserScopedTransientStates()
        }
        syncWithBackend(force = true)
    }

    fun clearProfilePhotoUploadError() {
        _profilePhotoUploadState.value = ProfilePhotoUploadState.Idle
        lastFailedPhotoAction = null
    }

    fun retryLastProfilePhotoAction() {
        val action = lastFailedPhotoAction
        if (action != null) {
            action()
        } else {
            clearProfilePhotoUploadError()
        }
    }

    fun refreshProfilePhotos() {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        viewModelScope.launch {
            repository.fetchOwnProfilePhotos(session).onSuccess { result ->
                val cur = _portalSession.value
                if (cur.userId == session.userId) {
                    val updated = cur.copy(
                        profilePhotos = result.photos,
                        avatarUrl = result.avatarUrl.ifBlank { cur.avatarUrl }
                    )
                    _portalSession.value = updated
                    if (updated.token.isNotBlank()) {
                        preferencesRepository?.saveSessionJson(updated)
                    }
                }
            }
        }
    }

    fun setSingleProfileAvatarFromUri(uri: Uri) {
        val ctx = appContext
        if (ctx == null) {
            _profilePhotoUploadState.value = ProfilePhotoUploadState.Error("دسترسی به فایل در این حالت فعال نیست.", canRetry = false)
            return
        }
        lastFailedPhotoAction = { setSingleProfileAvatarFromUri(uri) }
        viewModelScope.launch {
            _profilePhotoUploadState.value = ProfilePhotoUploadState.Uploading(
                progress = 0.25f,
                message = "در حال تنظیم جهت و فشرده‌سازی تصویر..."
            )
            val processed = withContext(Dispatchers.IO) {
                ProfileImageProcessor.processFromUri(ctx, uri)
            }.getOrElse { err ->
                _profilePhotoUploadState.value = ProfilePhotoUploadState.Error(
                    message = err.localizedMessage ?: "خطا در پردازش تصویر انتخاب‌شده.",
                    canRetry = true
                )
                return@launch
            }
            setSingleProfileAvatarProcessed(
                fileName = "avatar_${System.currentTimeMillis()}.jpg",
                processed = processed
            )
        }
    }

    fun setSingleProfileAvatarProcessed(
        fileName: String,
        processed: ProcessedProfileImage
    ) {
        lastFailedPhotoAction = { setSingleProfileAvatarProcessed(fileName, processed) }
        viewModelScope.launch {
            _profilePhotoUploadState.value = ProfilePhotoUploadState.Uploading(
                progress = 0.7f,
                message = "در حال ذخیره تصویر پروفایل..."
            )
            val cur = _portalSession.value
            repository.setSingleOwnProfileAvatar(
                session = cur,
                fileName = fileName,
                processed = processed
            ).fold(
                onSuccess = { res ->
                    val merged = _portalSession.value.copy(
                        profilePhotos = res.photos,
                        avatarUrl = res.avatarUrl.ifBlank { _portalSession.value.avatarUrl }
                    )
                    _portalSession.value = merged
                    if (merged.authenticated && merged.token.isNotBlank()) {
                        preferencesRepository?.saveSessionJson(merged)
                    }
                    _profilePhotoUploadState.value = ProfilePhotoUploadState.Idle
                    lastFailedPhotoAction = null
                    _toastMessage.tryEmit("تصویر پروفایل با موفقیت به‌روزرسانی شد.")
                },
                onFailure = { err ->
                    _profilePhotoUploadState.value = ProfilePhotoUploadState.Error(
                        message = err.localizedMessage ?: "ذخیره تصویر پروفایل ناموفق بود.",
                        canRetry = true
                    )
                }
            )
        }
    }

    fun deleteSingleProfileAvatar() {
        viewModelScope.launch {
            _profilePhotoUploadState.value = ProfilePhotoUploadState.Uploading(
                progress = 0.6f,
                message = "در حال حذف تصویر پروفایل..."
            )
            repository.deleteSingleOwnProfileAvatar(_portalSession.value).fold(
                onSuccess = { _ ->
                    val cur = _portalSession.value
                    val cleanedMeta = cur.profileMeta.toMutableMap().apply {
                        remove("avatarUrl")
                        remove("avatar_url")
                    }
                    val merged = cur.copy(
                        profilePhotos = emptyList(),
                        avatarUrl = "",
                        profileMeta = cleanedMeta
                    )
                    _portalSession.value = merged
                    if (merged.authenticated && merged.token.isNotBlank()) {
                        preferencesRepository?.saveSessionJson(merged)
                    }
                    _profilePhotoUploadState.value = ProfilePhotoUploadState.Idle
                    _toastMessage.tryEmit("تصویر پروفایل حذف شد.")
                },
                onFailure = { err ->
                    _profilePhotoUploadState.value = ProfilePhotoUploadState.Error(
                        message = err.localizedMessage ?: "حذف تصویر پروفایل ناموفق بود.",
                        canRetry = false
                    )
                }
            )
        }
    }

    fun addProfilePhotoFromUri(uri: Uri, setAsPrimary: Boolean = true) =
        setSingleProfileAvatarFromUri(uri)

    fun addProfilePhotoProcessed(
        fileName: String,
        processed: ProcessedProfileImage,
        setAsPrimary: Boolean = true
    ) = setSingleProfileAvatarProcessed(fileName, processed)

    fun replaceProfilePhotoFromUri(photoId: String, uri: Uri) =
        setSingleProfileAvatarFromUri(uri)

    fun setPrimaryProfilePhoto(photoId: String) =
        refreshProfilePhotos()

    fun deleteProfilePhoto(photoId: String) =
        deleteSingleProfileAvatar()

    fun updateOwnPublicUsername(
        newPublicUsername: String,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val prev = _portalSession.value
            repository.updateOwnPublicUsername(prev, newPublicUsername).fold(
                onSuccess = { updated ->
                    val merged = updated.copy(
                        token = updated.token.ifBlank { prev.token },
                        profilePhotos = if (updated.profilePhotos.isNotEmpty()) updated.profilePhotos else prev.profilePhotos
                    )
                    _portalSession.value = merged
                    if (merged.authenticated && merged.token.isNotBlank()) {
                        preferencesRepository?.saveSessionJson(merged)
                    }
                    repository.community.seedUserSnapshotForOfflineManagement(merged)
                    _toastMessage.tryEmit("نام کاربری عمومی شما به @${merged.resolvedPublicUsername} تغییر یافت.")
                    onComplete(true, null)
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "امکان تغییر نام کاربری وجود ندارد."
                    _toastMessage.tryEmit(msg)
                    onComplete(false, msg)
                }
            )
        }
    }

    fun openPublicMemberProfile(
        identifier: String,
        fallbackDisplayName: String = "",
        fallbackUsername: String = "",
        fallbackAvatarUrl: String = "",
        fallbackRoleLabel: String = ""
    ) {
        val lookup = identifier.trim().ifBlank { fallbackUsername.trim() }
        val fallbackProfile = com.example.data.model.PublicMemberProfile(
            identifier = lookup,
            publicUsername = fallbackUsername.trim().removePrefix("@"),
            displayName = fallbackDisplayName.ifBlank { "عضو موک" },
            roleLabel = fallbackRoleLabel,
            avatarUrl = fallbackAvatarUrl
        )
        _publicMemberProfileState.value = PublicMemberProfileUiState(
            loading = lookup.isNotBlank(),
            profile = fallbackProfile
        )
        if (lookup.isBlank()) return
        viewModelScope.launch {
            repository.fetchPublicMemberProfile(_portalSession.value, lookup).fold(
                onSuccess = { profile ->
                    _publicMemberProfileState.value = PublicMemberProfileUiState(
                        loading = false,
                        profile = profile
                    )
                },
                onFailure = { err ->
                    _publicMemberProfileState.value = PublicMemberProfileUiState(
                        loading = false,
                        profile = fallbackProfile,
                        errorMessage = err.localizedMessage
                    )
                }
            )
        }
    }

    fun dismissPublicMemberProfile() {
        _publicMemberProfileState.value = null
    }

    fun changeAdminPassword(
        newPassword: String,
        confirmPassword: String,
        overrideBaseUrl: String? = null
    ) {
        val currentToken = _portalSession.value.token
        if (currentToken.isBlank()) return
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            AdminAuthClient.changePassword(
                token = currentToken,
                newPassword = newPassword,
                confirmPassword = confirmPassword,
                overrideBaseUrl = overrideBaseUrl
            ).fold(
                onSuccess = { refreshed ->
                    _authLoading.value = false
                    _portalSession.value = refreshed
                    preferencesRepository?.saveSessionJson(refreshed)
                    if (refreshed.canAccessAdminManagement) refreshBackendAdmins(overrideBaseUrl)
                    _toastMessage.tryEmit("رمز عبور جدید با موفقیت ثبت شد و نشست فعلی مجدداً اعتبارسنجی گردید.")
                },
                onFailure = { err ->
                    _authLoading.value = false
                    _authError.value = err.localizedMessage ?: "تغییر رمز عبور ناموفق بود."
                }
            )
        }
    }

    private fun isAdminNotFoundFailure(err: Throwable): Boolean {
        if ((err as? com.example.auth.BackendHttpException)?.isNotFoundError == true) return true
        val msg = err.message.orEmpty().uppercase()
        return msg.contains("ADMIN_NOT_FOUND") || msg.contains("ACCOUNT_NOT_FOUND")
    }

    private fun removeStaleAdminFromLocalList(
        identifier: String,
        extraIdentifier: String = ""
    ) {
        _backendAdmins.value = _backendAdmins.value.filterNot { account ->
            if (account.resolvedIsPrimaryOwner) return@filterNot false
            account.matchesIdentifier(identifier) ||
                (extraIdentifier.isNotBlank() && account.matchesIdentifier(extraIdentifier))
        }
        val currentDetails = _selectedAdminDetails.value?.admin
        if (currentDetails != null && !currentDetails.resolvedIsPrimaryOwner && (
                currentDetails.matchesIdentifier(identifier) ||
                    (extraIdentifier.isNotBlank() && currentDetails.matchesIdentifier(extraIdentifier))
                )
        ) {
            _selectedAdminDetails.value = null
        }
    }

    fun refreshBackendAdmins(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.canAccessAdminManagement || session.token.isBlank()) {
            backendAdminsRefreshJob?.cancel()
            backendAdminsRefreshJob = null
            _backendAdmins.value = emptyList()
            return
        }
        backendAdminsRefreshJob?.cancel()
        backendAdminsRefreshJob = viewModelScope.launch {
            AdminAuthClient.listAdmins(session.token, overrideBaseUrl).onSuccess { list ->
                _backendAdmins.value = list.distinctBy {
                    it.id.trim().lowercase().ifBlank {
                        "${it.accountSource.trim().lowercase()}:${it.username.trim().lowercase()}"
                    }
                }
            }
        }
    }

    fun clearSelectedAdminDetails() {
        _selectedAdminDetails.value = null
    }

    fun loadAdminDetails(targetUsername: String, overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.canAccessAdminManagement || session.token.isBlank()) {
            _toastMessage.tryEmit("مجوز مشاهده جزئیات این حساب را ندارید.")
            return
        }
        viewModelScope.launch {
            _adminDetailsLoading.value = true
            AdminAuthClient.getAdminDetails(session.token, targetUsername, overrideBaseUrl).fold(
                onSuccess = { payload ->
                    _selectedAdminDetails.value = payload
                },
                onFailure = { err ->
                    if (isAdminNotFoundFailure(err)) {
                        removeStaleAdminFromLocalList(targetUsername)
                        refreshBackendAdmins(overrideBaseUrl)
                        _toastMessage.tryEmit("این حساب مدیر دیگر در سیستم وجود ندارد و فهرست بروزرسانی شد.")
                    } else {
                        _toastMessage.tryEmit(err.localizedMessage ?: "دریافت جزئیات حساب مدیر ناموفق بود.")
                    }
                }
            )
            _adminDetailsLoading.value = false
        }
    }

    fun logoutAllSessions(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) return
        viewModelScope.launch {
            AdminAuthClient.logoutAllSessions(session.token, session, overrideBaseUrl).fold(
                onSuccess = { rotated ->
                    _portalSession.value = rotated
                    preferencesRepository?.saveSessionJson(rotated)
                    _toastMessage.tryEmit("تمامی نشست‌های قبلی در سایر دستگاه‌ها باطل شدند.")
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در لغو نشست‌های قبلی")
                }
            )
        }
    }

    fun createBackendAdmin(
        username: String,
        password: String,
        role: String,
        permissions: List<String>,
        managedOrganizationId: String = "",
        displayTitle: String = "",
        firstName: String = "",
        lastName: String = "",
        phone: String = "",
        membershipCategory: String = "",
        userLevel: String = "",
        membershipStatus: String = "ACTIVE",
        notes: String = "",
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.canAccessAdminManagement || session.token.isBlank()) {
            _toastMessage.tryEmit("مجوز ایجاد حساب مدیریتی ندارید.")
            return
        }
        if (_adminMutationInProgress.value) return
        viewModelScope.launch {
            _adminMutationInProgress.value = true
            try {
                AdminAuthClient.createAdmin(
                    token = session.token,
                    username = username,
                    password = password,
                    role = role,
                    permissions = permissions,
                    managedOrganizationId = managedOrganizationId,
                    displayTitle = displayTitle,
                    firstName = firstName,
                    lastName = lastName,
                    phone = phone,
                    membershipCategory = membershipCategory,
                    userLevel = userLevel,
                    membershipStatus = membershipStatus,
                    notes = notes,
                    overrideBaseUrl = overrideBaseUrl
                ).fold(
                    onSuccess = { created ->
                        refreshBackendAdmins(overrideBaseUrl)
                        refreshAdminAuditLogs()
                        _toastMessage.tryEmit("حساب مدیر '${created.username}' با نقش ${created.role} ایجاد شد.")
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "ایجاد حساب مدیر در سرور ناموفق بود.")
                    }
                )
            } finally {
                _adminMutationInProgress.value = false
            }
        }
    }

    fun updateBackendAdminRole(
        targetUsername: String,
        newRole: String,
        permissions: List<String>? = null,
        managedOrganizationId: String? = null,
        displayTitle: String? = null,
        isRevoked: Boolean? = null,
        firstName: String? = null,
        lastName: String? = null,
        phone: String? = null,
        membershipCategory: String? = null,
        userLevel: String? = null,
        membershipStatus: String? = null,
        notes: String? = null,
        newUsername: String? = null,
        accountStatus: String? = null,
        suspendedReason: String? = null,
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.canAccessAdminManagement || session.token.isBlank()) {
            _toastMessage.tryEmit("مجوز ویرایش مدیران را ندارید.")
            return
        }
        if (_adminMutationInProgress.value) return
        viewModelScope.launch {
            _adminMutationInProgress.value = true
            try {
                AdminAuthClient.updateAdminRole(
                    token = session.token,
                    targetUsername = targetUsername,
                    newRole = newRole,
                    permissions = permissions,
                    managedOrganizationId = managedOrganizationId,
                    displayTitle = displayTitle,
                    isRevoked = isRevoked,
                    firstName = firstName,
                    lastName = lastName,
                    phone = phone,
                    membershipCategory = membershipCategory,
                    userLevel = userLevel,
                    membershipStatus = membershipStatus,
                    notes = notes,
                    newUsername = newUsername,
                    accountStatus = accountStatus,
                    suspendedReason = suspendedReason,
                    overrideBaseUrl = overrideBaseUrl
                ).fold(
                    onSuccess = { updated ->
                        refreshBackendAdmins(overrideBaseUrl)
                        refreshAdminAuditLogs()
                        val statusMsg = when (isRevoked) {
                            true -> "دسترسی '${updated.username}' غیرفعال و لغو شد."
                            false -> "دسترسی '${updated.username}' مجدداً فعال شد."
                            null -> "اطلاعات و سطح دسترسی مدیر '${updated.username}' ذخیره شد."
                        }
                        _toastMessage.tryEmit(statusMsg)
                    },
                    onFailure = { err ->
                        if (isAdminNotFoundFailure(err)) {
                            removeStaleAdminFromLocalList(targetUsername)
                            refreshBackendAdmins(overrideBaseUrl)
                            _toastMessage.tryEmit("این حساب مدیر دیگر در سیستم وجود ندارد و فهرست بروزرسانی شد.")
                        } else {
                            _toastMessage.tryEmit(err.localizedMessage ?: "تغییر سطح دسترسی مجاز نیست.")
                        }
                    }
                )
            } finally {
                _adminMutationInProgress.value = false
            }
        }
    }

    fun resetTargetAdminPassword(
        targetUsername: String,
        newPassword: String,
        confirmPassword: String,
        requirePasswordChange: Boolean = true,
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.canAccessAdminManagement || session.token.isBlank()) {
            _toastMessage.tryEmit("مجوز تغییر رمز مدیران را ندارید.")
            return
        }
        if (_adminMutationInProgress.value) return
        viewModelScope.launch {
            _adminMutationInProgress.value = true
            try {
                AdminAuthClient.resetAdminPassword(
                    token = session.token,
                    targetUsername = targetUsername,
                    newPassword = newPassword,
                    confirmPassword = confirmPassword,
                    requirePasswordChange = requirePasswordChange,
                    overrideBaseUrl = overrideBaseUrl
                ).fold(
                    onSuccess = { obj ->
                        refreshBackendAdmins(overrideBaseUrl)
                        refreshAdminAuditLogs()
                        _toastMessage.tryEmit(
                            obj.optString("message", "رمز عبور مدیر با موفقیت بازنشانی و نشست‌های قبلی او باطل شد.")
                        )
                    },
                    onFailure = { err ->
                        if (isAdminNotFoundFailure(err)) {
                            removeStaleAdminFromLocalList(targetUsername)
                            refreshBackendAdmins(overrideBaseUrl)
                            _toastMessage.tryEmit("این حساب مدیر دیگر در سیستم وجود ندارد و فهرست بروزرسانی شد.")
                        } else {
                            _toastMessage.tryEmit(err.localizedMessage ?: "بازنشانی رمز عبور مدیر ناموفق بود.")
                        }
                    }
                )
            } finally {
                _adminMutationInProgress.value = false
            }
        }
    }

    fun setTargetAdminAccountStatus(
        targetUsername: String,
        action: String,
        reason: String = "",
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.canAccessAdminManagement || session.token.isBlank()) {
            _toastMessage.tryEmit("مجوز تغییر وضعیت مدیران را ندارید.")
            return
        }
        if (_adminMutationInProgress.value) return
        viewModelScope.launch {
            _adminMutationInProgress.value = true
            try {
                AdminAuthClient.setAdminAccountStatus(
                    token = session.token,
                    targetUsername = targetUsername,
                    action = action,
                    reason = reason,
                    overrideBaseUrl = overrideBaseUrl
                ).fold(
                    onSuccess = { updated ->
                        refreshBackendAdmins(overrideBaseUrl)
                        refreshAdminAuditLogs()
                        val msg = when (action.uppercase()) {
                            "SUSPEND" -> "حساب مدیر '${updated.username}' موقتاً تعلیق و نشست‌های او باطل شد."
                            "DEACTIVATE" -> "حساب مدیر '${updated.username}' غیرفعال شد."
                            "REVOKE_ROLE" -> "سمت مدیریتی '${updated.username}' برکنار شد."
                            else -> "حساب مدیر '${updated.username}' مجدداً فعال شد."
                        }
                        _toastMessage.tryEmit(msg)
                    },
                    onFailure = { err ->
                        if (isAdminNotFoundFailure(err)) {
                            removeStaleAdminFromLocalList(targetUsername)
                            refreshBackendAdmins(overrideBaseUrl)
                            _toastMessage.tryEmit("این حساب مدیر دیگر در سیستم وجود ندارد و فهرست بروزرسانی شد.")
                        } else {
                            _toastMessage.tryEmit(err.localizedMessage ?: "تغییر وضعیت حساب مدیر ناموفق بود.")
                        }
                    }
                )
            } finally {
                _adminMutationInProgress.value = false
            }
        }
    }

    fun removeBackendAdmin(
        targetUsername: String,
        preserveUserAccount: Boolean = true,
        mode: String = "REMOVE",
        targetId: String = "",
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.canAccessAdminManagement || session.token.isBlank()) {
            _toastMessage.tryEmit("ابتدا با حساب مدیریت مجاز وارد شوید.")
            return
        }
        if (_adminMutationInProgress.value) return
        val resolvedLookup = targetUsername.trim().ifBlank { targetId.trim() }
        viewModelScope.launch {
            _adminMutationInProgress.value = true
            try {
                AdminAuthClient.removeAdmin(
                    token = session.token,
                    targetUsername = resolvedLookup,
                    preserveUserAccount = preserveUserAccount,
                    mode = mode,
                    targetId = targetId,
                    overrideBaseUrl = overrideBaseUrl
                ).fold(
                    onSuccess = { obj ->
                        backendAdminsRefreshJob?.cancel()
                        backendAdminsRefreshJob = null
                        val removedObj = obj.optJSONObject("removedAccount")
                        val removedId = removedObj?.optString("id").orEmpty()
                        val removedUsername = removedObj?.optString("username").orEmpty()
                        removeStaleAdminFromLocalList(
                            identifier = resolvedLookup,
                            extraIdentifier = targetId.ifBlank { removedId.ifBlank { removedUsername } }
                        )
                        if (removedUsername.isNotBlank() || removedId.isNotBlank()) {
                            removeStaleAdminFromLocalList(
                                identifier = removedId.ifBlank { removedUsername },
                                extraIdentifier = removedUsername
                            )
                        }
                        refreshBackendAdmins(overrideBaseUrl)
                        refreshAdminAuditLogs()
                        _toastMessage.tryEmit(
                            obj.optString("message", "مدیر '$resolvedLookup' با موفقیت برکنار و حذف شد.")
                        )
                    },
                    onFailure = { err ->
                        if (isAdminNotFoundFailure(err)) {
                            removeStaleAdminFromLocalList(resolvedLookup, targetId)
                            refreshBackendAdmins(overrideBaseUrl)
                            _toastMessage.tryEmit("این حساب مدیر دیگر در سیستم وجود ندارد و کارت نامعتبر از فهرست حذف شد.")
                        } else {
                            _toastMessage.tryEmit(err.localizedMessage ?: "حذف مدیر مجاز نیست یا با خطا مواجه شد.")
                        }
                    }
                )
            } finally {
                _adminMutationInProgress.value = false
            }
        }
    }

    fun updateOwnAdminProfile(
        displayTitle: String,
        firstName: String,
        lastName: String,
        phone: String,
        membershipCategory: String,
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) return
        viewModelScope.launch {
            AdminAuthClient.updateOwnAdminProfile(
                token = session.token,
                displayTitle = displayTitle,
                firstName = firstName,
                lastName = lastName,
                phone = phone,
                membershipCategory = membershipCategory,
                overrideBaseUrl = overrideBaseUrl
            ).fold(
                onSuccess = {
                    val updatedSession = session.copy(
                        displayTitle = displayTitle.trim().ifBlank { session.displayTitle },
                        firstName = firstName.trim().ifBlank { session.firstName },
                        lastName = lastName.trim().ifBlank { session.lastName },
                        displayName = listOf(firstName.trim(), lastName.trim())
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { displayTitle.trim().ifBlank { session.displayName } }
                    )
                    _portalSession.value = updatedSession
                    preferencesRepository?.saveSessionJson(updatedSession)
                    refreshBackendAdmins(overrideBaseUrl)
                    refreshAdminAuditLogs()
                    _toastMessage.tryEmit("اطلاعات پروفایل مدیریت شما با موفقیت ذخیره شد.")
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ویرایش پروفایل مدیر ناموفق بود.")
                }
            )
        }
    }

    fun refreshAdminAuditLogs() {
        viewModelScope.launch {
            repository.community.refreshAuditLogs(_portalSession.value)
        }
    }

    private fun runMutation(
        successMessage: String,
        onSuccess: () -> Unit = {},
        onComplete: (Result<Unit>) -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            val res = block()
            res.fold(
                onSuccess = {
                    onSuccess()
                    _toastMessage.tryEmit(successMessage)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "عملیات با خطا مواجه شد.")
                }
            )
            onComplete(res)
        }
    }

    fun checkClubChatAccess(roomType: String): AccessCheckResult =
        MokAccessPolicy.canAccessClubChat(_portalSession.value, roomType)

    fun checkSubscribedChatAccess(room: ChatRoom): AccessCheckResult =
        MokAccessPolicy.canAccessSubscribedSpaceChat(
            session = _portalSession.value,
            room = room,
            spaceMemberships = spaceMemberships.value,
            sectionMemberships = sectionMemberships.value
        )

    fun submitRequest(
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String,
        organizationId: String = "",
        participantRole: String = "",
        instrument: String = "",
        firstName: String = "",
        lastName: String = "",
        confirmProfileOverwrite: Boolean = false,
        onResult: (Result<Unit>) -> Unit = {}
    ) = runMutation(
        successMessage = if (requestType in listOf("ANGELS", "POSITION_SPECIALIZED", "POSITION_ATLAS")) {
            "درخواست شما با موفقیت ثبت شد و در انتظار بررسی و تأیید مدیریت است."
        } else {
            "درخواست شما با موفقیت ثبت شد."
        },
        onSuccess = {
            syncLocalProfileIdentityIfIncomplete(
                firstName = firstName,
                lastName = lastName,
                userName = userName,
                phone = phone,
                confirmOverwrite = confirmProfileOverwrite
            )
            val cur = _portalSession.value
            when (requestType) {
                "ANGELS" -> _portalSession.value = cur.copy(
                    angelsStatus = if (cur.angelsStatus == AngelsStatus.NONE) AngelsStatus.PENDING else cur.angelsStatus,
                    membershipApplied = true
                )
                "POSITION_SPECIALIZED", "POSITION_ATLAS" -> _portalSession.value = cur.copy(
                    membershipApplied = true
                )
                "MUSIC_CLINIC" -> clearMusicClinicDraft()
            }
        },
        onComplete = onResult
    ) {
        repository.submitRequest(
            _portalSession.value, userName, phone, requestType, targetTitle, description,
            organizationId, participantRole, instrument,
            firstName = firstName,
            lastName = lastName,
            confirmProfileOverwrite = confirmProfileOverwrite
        )
    }

    fun submitClubMembershipRequest(
        firstName: String,
        lastName: String,
        phone: String,
        clubTitle: String,
        clubCategory: String,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanFirst = firstName.trim()
            val cleanLast = lastName.trim()
            val cleanPhone = phone.trim()
            val cleanClubTitle = clubTitle.trim()
            val cleanClubCategory = clubCategory.trim()
            val fullName = "$cleanFirst $cleanLast".trim()
            val description = buildString {
                append("درخواست عضویت در ")
                append(cleanClubTitle)
                append(" | نام: ")
                append(cleanFirst)
                append(" | نام خانوادگی: ")
                append(cleanLast)
                append(" | شماره تماس: ")
                append(cleanPhone)
                append(" | دسته‌بندی باشگاه: ")
                append(cleanClubCategory)
                append(" | وضعیت اولیه: در انتظار بررسی")
            }
            val result = repository.submitRequest(
                session = _portalSession.value,
                userName = fullName,
                phone = cleanPhone,
                requestType = "MEMBERSHIP",
                targetTitle = cleanClubTitle,
                description = description,
                participantRole = cleanClubTitle,
                instrument = cleanClubCategory,
                firstName = cleanFirst,
                lastName = cleanLast
            )
            result.fold(
                onSuccess = {
                    if (_portalSession.value.authenticated) {
                        syncLocalProfileIdentityIfIncomplete(
                            firstName = cleanFirst,
                            lastName = cleanLast,
                            phone = cleanPhone
                        )
                    }
                    _toastMessage.tryEmit("درخواست عضویت شما با موفقیت برای تیم مدیریت MOK ارسال شد.")
                    onResult(Result.success(Unit))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.message ?: "ارسال درخواست با مشکل مواجه شد. لطفاً دوباره تلاش کنید.")
                    onResult(Result.failure(err))
                }
            )
        }
    }

    fun uploadRequestAttachment(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        kind: String = "DOCUMENT",
        onResult: (Result<com.example.data.model.RequestAttachment>) -> Unit
    ) {
        viewModelScope.launch {
            val token = if (_portalSession.value.authenticated) _portalSession.value.token else ""
            val res = com.example.auth.AdminAuthClient.uploadRequestAttachment(
                token = token,
                fileName = fileName,
                mimeType = mimeType,
                bytes = bytes,
                kind = kind
            )
            onResult(res)
        }
    }

    fun submitChairResearcherRequest(
        firstName: String,
        lastName: String,
        phone: String,
        specialty: String,
        description: String,
        resumeText: String = "",
        attachments: List<com.example.data.model.RequestAttachment> = emptyList(),
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanFirst = firstName.trim()
            val cleanLast = lastName.trim()
            val cleanPhone = phone.trim()
            val cleanSpecialty = specialty.trim()
            val cleanDesc = description.trim()
            val cleanResume = resumeText.trim()
            val fullName = "$cleanFirst $cleanLast".trim()
            val formattedDescription = buildString {
                append("درخواست همکاری به‌عنوان محقق کرسی آزاداندیشی")
                if (cleanSpecialty.isNotBlank()) {
                    append("\nموضوع / زمینه تخصصی: ")
                    append(cleanSpecialty)
                }
                if (cleanDesc.isNotBlank()) {
                    append("\nتوضیحات و معرفی متقاضی: ")
                    append(cleanDesc)
                }
                if (cleanResume.isNotBlank()) {
                    append("\nرزومه / سوابق علمی و پژوهشی: ")
                    append(cleanResume)
                }
                if (attachments.isNotEmpty()) {
                    append("\nفایل‌های پیوست: ")
                    append(attachments.joinToString("، ") { it.name })
                }
            }
            val result = repository.submitRequest(
                session = _portalSession.value,
                userName = fullName,
                phone = cleanPhone,
                requestType = "CHAIR_RESEARCHER",
                targetTitle = "محقق کرسی آزاداندیشی",
                description = formattedDescription,
                participantRole = "CHAIR_RESEARCHER",
                instrument = cleanSpecialty,
                firstName = cleanFirst,
                lastName = cleanLast,
                specialty = cleanSpecialty,
                resumeText = cleanResume,
                attachments = attachments
            )
            result.fold(
                onSuccess = {
                    if (_portalSession.value.authenticated) {
                        syncLocalProfileIdentityIfIncomplete(
                            firstName = cleanFirst,
                            lastName = cleanLast,
                            phone = cleanPhone
                        )
                    }
                    _toastMessage.tryEmit("درخواست همکاری به‌عنوان محقق کرسی آزاداندیشی با موفقیت ثبت و برای بررسی کارشناسان ارسال شد.")
                    onResult(Result.success(Unit))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.message ?: "ارسال درخواست با مشکل مواجه شد. لطفاً دوباره تلاش کنید.")
                    onResult(Result.failure(err))
                }
            )
        }
    }

    fun submitEventRegistration(
        event: MusicEvent,
        userName: String,
        phone: String,
        isParticipant: Boolean,
        instrumentOrGroup: String,
        details: String
    ) = runMutation(
        successMessage = if (isParticipant) "ثبت‌نام شرکت‌کننده/اجراکننده ثبت شد." else "ثبت‌نام تماشاگر با موفقیت انجام شد."
    ) {
        repository.submitRequest(
            session = _portalSession.value,
            userName = userName,
            phone = phone,
            requestType = if (isParticipant) "EVENT_PARTICIPANT" else "EVENT_SPECTATOR",
            targetTitle = event.title,
            description = details.ifBlank {
                if (isParticipant) "درخواست اجرای صحنه‌ای در ${event.title}" else "رزرو صندلی تماشاگر در ${event.title}"
            },
            participantRole = if (isParticipant) "PARTICIPANT" else "SPECTATOR",
            instrument = instrumentOrGroup
        )
    }

    fun submitWorkshopRegistration(
        workshop: Workshop,
        userName: String,
        phone: String,
        details: String
    ) = runMutation("درخواست ثبت‌نام کارگاه «${workshop.title}» ثبت شد.") {
        repository.submitRequest(
            session = _portalSession.value,
            userName = userName,
            phone = phone,
            requestType = "WORKSHOP",
            targetTitle = workshop.title,
            description = details.ifBlank { "درخواست ثبت‌نام در ${workshop.title}" },
            workshop = workshop
        )
    }

    fun submitCampaignRegistration(
        campaign: Campaign,
        userName: String,
        phone: String,
        details: String,
        instrument: String = "",
        participantRole: String = ""
    ) = runMutation("مشارکت شما در پویش «${campaign.title}» ثبت شد.") {
        repository.submitRequest(
            session = _portalSession.value,
            userName = userName,
            phone = phone,
            requestType = "CAMPAIGN",
            targetTitle = campaign.title,
            description = details.ifBlank { "درخواست مشارکت در پویش ${campaign.title}" },
            participantRole = participantRole,
            instrument = instrument,
            campaign = campaign
        )
    }

    private val _myServerRequests = MutableStateFlow<List<UserRequest>>(emptyList())
    val myServerRequests: StateFlow<List<UserRequest>> = _myServerRequests.asStateFlow()

    private val _myServerRequestsLoading = MutableStateFlow(false)
    val myServerRequestsLoading: StateFlow<Boolean> = _myServerRequestsLoading.asStateFlow()

    private val _myServerRequestsError = MutableStateFlow<String?>(null)
    val myServerRequestsError: StateFlow<String?> = _myServerRequestsError.asStateFlow()

    private val _personalPinState = MutableStateFlow(com.example.ui.components.PersonalPinUiState())
    val personalPinState: StateFlow<com.example.ui.components.PersonalPinUiState> = _personalPinState.asStateFlow()

    fun refreshMyServerRequests(
        status: String = "",
        requestType: String = "",
        showErrorToast: Boolean = false
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank() || !AdminAuthClient.isConfigured()) {
            _myServerRequests.value = emptyList()
            _myServerRequestsError.value = null
            return
        }
        viewModelScope.launch {
            _myServerRequestsLoading.value = true
            _myServerRequestsError.value = null
            AdminAuthClient.listMyRequests(
                token = session.token,
                status = status,
                requestType = requestType
            ).onSuccess { list ->
                _myServerRequests.value = list
                _myServerRequestsError.value = null
            }.onFailure { err ->
                val isNotFound = (err as? com.example.auth.BackendHttpException)?.isNotFoundError == true
                val friendlyMessage = if (isNotFound) {
                    "بخش «درخواست‌های من» روی نسخه فعلی سرور فعال نیست (۴۰۴). پس از به‌روزرسانی سرور دوباره تلاش کنید."
                } else {
                    err.localizedMessage ?: "بارگذاری فهرست درخواست‌های شما ناموفق بود."
                }
                _myServerRequestsError.value = friendlyMessage
                if (showErrorToast || !isNotFound) {
                    _toastMessage.tryEmit(friendlyMessage)
                }
            }
            _myServerRequestsLoading.value = false
        }
    }

    fun updateMyServerRequest(
        requestId: String,
        action: String,
        description: String? = null,
        specialty: String? = null,
        resumeText: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            onResult(false, "برای ویرایش یا لغو درخواست، ابتدا وارد حساب کاربری خود شوید.")
            return
        }
        viewModelScope.launch {
            AdminAuthClient.updateMyRequest(
                token = session.token,
                requestId = requestId,
                action = action,
                description = description,
                specialty = specialty,
                resumeText = resumeText
            ).fold(
                onSuccess = {
                    val msg = if (action.equals("CANCEL", ignoreCase = true)) {
                        "درخواست شما لغو شد."
                    } else {
                        "اطلاعات درخواست با موفقیت به‌روزرسانی شد."
                    }
                    _toastMessage.tryEmit(msg)
                    refreshMyServerRequests()
                    onResult(true, msg)
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "به‌روزرسانی درخواست ناموفق بود."
                    _toastMessage.tryEmit(msg)
                    onResult(false, msg)
                }
            )
        }
    }

    fun trackGuestRequestByCode(
        trackingCode: String,
        phone: String,
        onResult: (Boolean, org.json.JSONObject?, String) -> Unit
    ) {
        viewModelScope.launch {
            AdminAuthClient.trackGuestRequest(trackingCode, phone).fold(
                onSuccess = { json -> onResult(true, json, "وضعیت درخواست با موفقیت دریافت شد.") },
                onFailure = { err -> onResult(false, null, err.localizedMessage ?: "درخواستی با این مشخصات یافت نشد.") }
            )
        }
    }

    fun refreshOwnPinStatus() {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank() || session.isAdminSession) {
            _personalPinState.value = com.example.ui.components.PersonalPinUiState()
            return
        }
        _personalPinState.value = _personalPinState.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            AdminAuthClient.getOwnPinStatus(session.token).fold(
                onSuccess = { obj ->
                    _personalPinState.value = com.example.ui.components.PersonalPinUiState(
                        hasPin = obj.optBoolean("hasPin", false),
                        pinEnabled = obj.optBoolean("pinEnabled", false),
                        pinUpdatedAt = obj.optString("pinUpdatedAt", ""),
                        pinUpdatedBy = obj.optString("pinUpdatedBy", ""),
                        isLocked = obj.optBoolean("isLocked", false),
                        attemptsRemaining = obj.optInt("attemptsRemaining", 5),
                        viewLimitationNote = obj.optString(
                            "viewLimitationNote",
                            _personalPinState.value.viewLimitationNote
                        ),
                        isLoading = false,
                        errorMessage = null
                    )
                },
                onFailure = { err ->
                    _personalPinState.value = _personalPinState.value.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "دریافت وضعیت پین انجام نشد."
                    )
                }
            )
        }
    }

    fun verifyOwnPin(pin: String, onResult: (Boolean, String) -> Unit) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            onResult(false, "برای بررسی پین ابتدا وارد حساب کاربری شوید.")
            return
        }
        viewModelScope.launch {
            AdminAuthClient.verifyOwnPin(session.token, pin).fold(
                onSuccess = { obj ->
                    _personalPinState.value = _personalPinState.value.copy(
                        hasPin = obj.optBoolean("hasPin", true),
                        pinEnabled = obj.optBoolean("pinEnabled", true),
                        isLocked = false,
                        attemptsRemaining = obj.optInt("attemptsRemaining", 5),
                        errorMessage = null
                    )
                    onResult(true, "پین واردشده صحیح است.")
                },
                onFailure = { err ->
                    refreshOwnPinStatus()
                    onResult(false, err.localizedMessage ?: "پین واردشده نادرست است.")
                }
            )
        }
    }

    fun setOrChangeOwnPin(
        newPin: String,
        currentPin: String,
        currentPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            onResult(false, "برای تنظیم پین ابتدا وارد حساب کاربری شوید.")
            return
        }
        viewModelScope.launch {
            AdminAuthClient.setOrChangeOwnPin(session.token, newPin, currentPin, currentPassword).fold(
                onSuccess = { obj ->
                    val msg = obj.optString("message").ifBlank { "پین شخصی با موفقیت ذخیره شد." }
                    _personalPinState.value = _personalPinState.value.copy(
                        hasPin = obj.optBoolean("hasPin", true),
                        pinEnabled = obj.optBoolean("pinEnabled", true),
                        pinUpdatedAt = obj.optString("pinUpdatedAt", ""),
                        pinUpdatedBy = obj.optString("pinUpdatedBy", "USER"),
                        isLocked = false,
                        attemptsRemaining = obj.optInt("attemptsRemaining", 5),
                        errorMessage = null
                    )
                    _toastMessage.tryEmit(msg)
                    onResult(true, msg)
                },
                onFailure = { err ->
                    onResult(false, err.localizedMessage ?: "ذخیره پین انجام نشد.")
                }
            )
        }
    }

    fun disableOwnPin(
        currentPin: String,
        currentPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            onResult(false, "برای غیرفعال‌سازی پین ابتدا وارد حساب کاربری شوید.")
            return
        }
        viewModelScope.launch {
            AdminAuthClient.disableOwnPin(session.token, currentPin, currentPassword).fold(
                onSuccess = { obj ->
                    val msg = obj.optString("message").ifBlank { "پین شخصی غیرفعال شد." }
                    _personalPinState.value = _personalPinState.value.copy(
                        hasPin = false,
                        pinEnabled = false,
                        pinUpdatedAt = obj.optString("pinUpdatedAt", ""),
                        pinUpdatedBy = obj.optString("pinUpdatedBy", "USER"),
                        isLocked = false,
                        attemptsRemaining = 5,
                        errorMessage = null
                    )
                    _toastMessage.tryEmit(msg)
                    onResult(true, msg)
                },
                onFailure = { err ->
                    onResult(false, err.localizedMessage ?: "غیرفعال‌سازی پین انجام نشد.")
                }
            )
        }
    }

    fun adminSetOrResetUserPin(
        targetUserIdOrPhone: String,
        newPin: String,
        onResult: (Boolean, String?, String) -> Unit
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) {
            onResult(false, null, "دسترسی مدیریت برای این عملیات الزامی است.")
            return
        }
        viewModelScope.launch {
            AdminAuthClient.adminSetOrResetUserPin(session.token, targetUserIdOrPhone, newPin).fold(
                onSuccess = { obj ->
                    val assignedOnce = obj.optString("assignedPinOnce").takeIf { it.isNotBlank() }
                    val msg = obj.optString("message").ifBlank { "پین جدید برای کاربر تنظیم شد." }
                    _toastMessage.tryEmit("پین جدید کاربر با موفقیت تنظیم شد.")
                    onResult(true, assignedOnce, msg)
                },
                onFailure = { err ->
                    onResult(false, null, err.localizedMessage ?: "بازنشانی پین کاربر ناموفق بود.")
                }
            )
        }
    }

    fun adminDisableUserPin(
        targetUserIdOrPhone: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) {
            onResult(false, "دسترسی مدیریت برای این عملیات الزامی است.")
            return
        }
        viewModelScope.launch {
            AdminAuthClient.adminDisableUserPin(session.token, targetUserIdOrPhone).fold(
                onSuccess = { obj ->
                    val msg = obj.optString("message").ifBlank { "پین کاربر غیرفعال شد." }
                    _toastMessage.tryEmit(msg)
                    onResult(true, msg)
                },
                onFailure = { err ->
                    onResult(false, err.localizedMessage ?: "غیرفعال‌سازی پین کاربر ناموفق بود.")
                }
            )
        }
    }

    fun submitNoWinnerGuestRegistration(
        firstName: String,
        lastName: String,
        phone: String,
        onResult: (Boolean, String, String) -> Unit
    ) {
        viewModelScope.launch {
            val idemKey = "nw_${System.currentTimeMillis()}_${phone.trim().takeLast(4)}"
            AdminAuthClient.submitNoWinnerGuestRegistration(
                firstName = firstName,
                lastName = lastName,
                phone = phone,
                idempotencyKey = idemKey
            ).fold(
                onSuccess = { req ->
                    val code = req.trackingCode.ifBlank { req.id }
                    val msg = "ثبت‌نام مهمان شما در مسابقه بی‌برنده با موفقیت ثبت شد."
                    _toastMessage.tryEmit(msg)
                    onResult(true, code, msg)
                },
                onFailure = { err ->
                    onResult(false, "", err.localizedMessage ?: "ثبت درخواست انجام نشد. لطفاً دوباره تلاش کنید.")
                }
            )
        }
    }

    fun submitAmbassadorApplicationWithLiaisons(
        fullName: String,
        phone: String,
        orgName: String,
        orgType: String,
        schoolOrOrgName: String,
        liaisons: List<LiaisonContact>,
        notes: String = "",
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.submitAmbassadorApplicationWithLiaisons(
                _portalSession.value, fullName, phone, orgName, orgType, schoolOrOrgName, liaisons, notes
            ).fold(
                onSuccess = {
                    val msg = "فرم سفیر و رابطین با موفقیت ثبت و برای بررسی ارسال شد."
                    _toastMessage.tryEmit(msg)
                    refreshMyServerRequests()
                    onResult?.invoke(true, msg)
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "ارسال فرم سفیر ناموفق بود. لطفاً دوباره تلاش کنید."
                    _toastMessage.tryEmit(msg)
                    onResult?.invoke(false, msg)
                }
            )
        }
    }

    fun updateRequestStatus(
        requestId: String,
        status: String,
        reviewNotes: String = "",
        assignedTo: String = ""
    ) = runMutation("وضعیت درخواست به‌روزرسانی شد.") {
        repository.updateRequestStatus(_portalSession.value, requestId, status, reviewNotes, assignedTo)
    }

    // --- BTMO ORGANIZATIONS, ELEVATOR FLOORS, POSITIONS, SOCIAL LINKS ---
    fun saveOrganization(org: OrganizationItem) =
        runMutation("تشکل موسیقی ذخیره شد.") { repository.community.saveOrganization(_portalSession.value, org) }

    fun deleteOrganization(id: String) =
        runMutation("تشکل موسیقی حذف شد.") { repository.community.deleteOrganization(_portalSession.value, id) }

    fun requestOrgMembership(organizationId: String, trackKey: String = "PUBLIC", subUnit: String = "") {
        viewModelScope.launch {
            repository.community.requestOrgMembership(
                _portalSession.value, organizationId, trackKey, subUnit
            ).fold(
                onSuccess = {
                    refreshMemberships()
                    _toastMessage.tryEmit("عضویت / درخواست عضویت شما در تشکل ثبت شد.")
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ثبت عضویت ناموفق بود.")
                }
            )
        }
    }

    fun updateOrgMembershipStatus(membershipId: String, status: String) =
        runMutation("وضعیت عضویت تشکل به‌روزرسانی شد.") {
            repository.community.updateOrgMembershipStatus(_portalSession.value, membershipId, status)
        }

    fun saveFloor(floor: ElevatorFloor) =
        runMutation("طبقه آسانسور ذخیره شد.") { repository.community.saveFloor(_portalSession.value, floor) }

    fun savePositionConfig(pos: PositionConfig) =
        runMutation("تنظیمات جایگاه ذخیره شد.") { repository.community.savePositionConfig(_portalSession.value, pos) }

    fun saveSocialLink(link: SocialLinkItem) =
        runMutation("لینک شبکه اجتماعی ذخیره شد.") { repository.community.saveSocialLink(_portalSession.value, link) }

    fun deleteSocialLink(id: String) =
        runMutation("لینک حذف شد.") { repository.community.deleteSocialLink(_portalSession.value, id) }

    fun saveHouse(house: InstrumentHouse) =
        runMutation("خانه ساز ذخیره شد.") { repository.community.saveHouse(_portalSession.value, house) }

    fun saveClub(club: GenreClub) =
        runMutation("کلوب موسیقی ذخیره شد.") { repository.community.saveClub(_portalSession.value, club) }

    // --- CHAT & GROUP PRODUCTION ---
    fun acceptChatRules() = runMutation(
        successMessage = "قوانین ۷گانه گفتگو پذیرفته شد.",
        onSuccess = {
            _portalSession.value = _portalSession.value.copy(chatRulesAccepted = true)
        }
    ) { repository.community.acceptChatRules(_portalSession.value) }

    fun createChatRoom(
        title: String,
        roomType: String,
        scopeKey: String,
        memberIds: List<String> = emptyList(),
        description: String = ""
    ) {
        viewModelScope.launch {
            repository.community.createChatRoom(
                session = _portalSession.value,
                title = title,
                roomType = roomType,
                scopeKey = scopeKey,
                memberIds = memberIds,
                description = description,
                sectionMemberships = _sectionMemberships.value
            ).fold(
                onSuccess = { _toastMessage.tryEmit("اتاق گفتگوی «${it.title}» ایجاد شد.") },
                onFailure = { _toastMessage.tryEmit(it.localizedMessage ?: "خطا در ایجاد اتاق گفتگو") }
            )
        }
    }

    fun manageChatRoomMembers(roomId: String, addUserId: String = "", removeUserId: String = "") =
        runMutation("فهرست اعضای اتاق گفتگو به‌روزرسانی شد.") {
            repository.community.manageChatRoomMembers(_portalSession.value, roomId, addUserId, removeUserId)
        }

    fun markChatMessagesRead(roomId: String) {
        viewModelScope.launch {
            repository.community.markChatMessagesRead(_portalSession.value, roomId)
        }
    }

    fun uploadAndPrepareChatAttachment(
        roomId: String,
        fileName: String,
        sizeBytes: Long,
        mimeType: String,
        openStream: () -> InputStream?
    ) {
        chatUploadJob?.cancel()
        if (activeSingleUploadTaskId.isNotBlank()) {
            chatMediaUploadManager.cancelUpload(activeSingleUploadTaskId)
        }
        val cleanName = fileName.trim().ifBlank { "attachment.bin" }
        val normalizedMime = ChatUploadValidator.normalizeMimeType(mimeType, cleanName)
        val maxLimit = maxBytesForMime(normalizedMime)
        if (sizeBytes > 0L) {
            ChatUploadValidator.validateChatUploadFile(cleanName, sizeBytes, normalizedMime, maxLimit).onFailure { err ->
                _chatUploadState.value = ChatUploadState.Error(err.localizedMessage ?: "فایل نامعتبر است.")
                return
            }
        }
        val currentSession = _portalSession.value
        val taskId = "single_${System.currentTimeMillis()}"
        activeSingleUploadTaskId = taskId
        chatUploadJob = viewModelScope.launch {
            _chatUploadState.value = ChatUploadState.Uploading(cleanName, sizeBytes.coerceAtLeast(0L), 0.05f)
            val bytes = withContext(Dispatchers.IO) {
                runCatching { openStream()?.use { it.readBytes() } }.getOrNull()
            }
            if (bytes == null || bytes.isEmpty()) {
                _chatUploadState.value = ChatUploadState.Error("خواندن محتوای فایل انتخاب‌شده ناموفق بود.")
                return@launch
            }
            val actualSize = bytes.size.toLong()
            ChatUploadValidator.validateChatUploadFile(cleanName, actualSize, normalizedMime, maxLimit).onFailure { err ->
                _chatUploadState.value = ChatUploadState.Error(err.localizedMessage ?: "فایل نامعتبر است.")
                return@launch
            }
            _chatUploadState.value = ChatUploadState.Uploading(cleanName, actualSize, 0.08f)
            val result = if (AdminAuthClient.isConfigured() && currentSession.token.isNotBlank()) {
                chatMediaUploadManager.uploadMediaWithProgress(
                    taskId = taskId,
                    token = currentSession.token,
                    folder = "chat/${roomId.trim().ifBlank { "general" }}",
                    fileName = cleanName,
                    mimeType = normalizedMime,
                    bytes = bytes,
                    roomId = roomId.trim(),
                    onProgress = { progress ->
                        _chatUploadState.value = ChatUploadState.Uploading(cleanName, actualSize, progress.coerceIn(0.08f, 0.98f))
                    }
                )
            } else {
                repository.community.uploadPortalChatOrProfileMedia(
                    session = currentSession,
                    folder = "chat/${roomId.trim().ifBlank { "general" }}",
                    fileName = cleanName,
                    bytes = bytes,
                    mimeType = normalizedMime
                )
            }
            result.fold(
                onSuccess = { url ->
                    if (ChatUploadValidator.isEphemeralLocalUrl(url)) {
                        _chatUploadState.value = ChatUploadState.Error("فایل به صورت دائمی روی سرور ثبت نشد. لطفاً دوباره تلاش کنید.")
                    } else {
                        _chatUploadState.value = ChatUploadState.Ready(url, cleanName, actualSize, normalizedMime)
                        _toastMessage.tryEmit("فایل «$cleanName» با موفقیت روی سرور ذخیره شد و آماده ارسال است.")
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException || err is UploadCancelledException) {
                        _chatUploadState.value = ChatUploadState.Idle
                    } else {
                        _chatUploadState.value = ChatUploadState.Error(
                            err.localizedMessage ?: "خطا در بارگذاری فایل پیوست"
                        )
                    }
                }
            )
        }
    }

    fun cancelChatUpload() {
        if (activeSingleUploadTaskId.isNotBlank()) {
            chatMediaUploadManager.cancelUpload(activeSingleUploadTaskId)
            activeSingleUploadTaskId = ""
        }
        chatUploadJob?.cancel()
        chatUploadJob = null
        _chatUploadState.value = ChatUploadState.Idle
    }

    fun clearChatUploadState() {
        _chatUploadState.value = ChatUploadState.Idle
    }

    private fun maxBytesForMime(mimeType: String): Long {
        val cfg = _chatUploadConfig.value
        val lower = mimeType.trim().lowercase()
        return when {
            lower.startsWith("image/") -> cfg.maxImageBytes
            lower.startsWith("audio/") -> cfg.maxAudioBytes
            lower.startsWith("video/") -> cfg.maxVideoBytes
            else -> cfg.maxFileBytes
        }.coerceAtLeast(1024L * 1024L)
    }

    data class PickedChatUploadItem(
        val fileName: String,
        val sizeBytes: Long,
        val mimeType: String,
        val localUriString: String = "",
        val openStream: () -> InputStream?
    )

    fun uploadMultipleChatImages(roomId: String, items: List<PickedChatUploadItem>) {
        if (items.isEmpty()) return
        val session = _portalSession.value
        val limited = items.take(10)
        limited.forEach { item ->
            val cleanName = item.fileName.trim().ifBlank { "image.jpg" }
            val normalizedMime = ChatUploadValidator.normalizeMimeType(item.mimeType, cleanName)
            val maxLimit = maxBytesForMime(normalizedMime)
            val taskId = "batch_${System.currentTimeMillis()}_${(1000..9999).random()}"
            if (item.sizeBytes > 0L) {
                val preCheck = ChatUploadValidator.validateChatUploadFile(cleanName, item.sizeBytes, normalizedMime, maxLimit)
                if (preCheck.isFailure) {
                    val errTask = ChatPendingUploadTask(
                        id = taskId,
                        roomId = roomId,
                        fileName = cleanName,
                        mimeType = normalizedMime,
                        sizeBytes = item.sizeBytes,
                        mediaType = "IMAGE",
                        localUriString = item.localUriString,
                        progress = 0f,
                        status = ChatUploadTaskStatus.FAILED,
                        errorMessage = preCheck.exceptionOrNull()?.localizedMessage ?: "فایل نامعتبر است."
                    )
                    _pendingChatUploads.value = _pendingChatUploads.value + errTask
                    return@forEach
                }
            }
            val initialTask = ChatPendingUploadTask(
                id = taskId,
                roomId = roomId,
                fileName = cleanName,
                mimeType = normalizedMime,
                sizeBytes = item.sizeBytes.coerceAtLeast(0L),
                mediaType = "IMAGE",
                localUriString = item.localUriString,
                progress = 0.05f,
                status = ChatUploadTaskStatus.UPLOADING
            )
            _pendingChatUploads.value = _pendingChatUploads.value + initialTask
            viewModelScope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    runCatching { item.openStream()?.use { it.readBytes() } }.getOrNull()
                }
                if (bytes == null || bytes.isEmpty()) {
                    updatePendingUploadTask(taskId) {
                        it.copy(status = ChatUploadTaskStatus.FAILED, errorMessage = "خواندن فایل تصویر ناموفق بود.")
                    }
                    return@launch
                }
                val actualSize = bytes.size.toLong()
                val postCheck = ChatUploadValidator.validateChatUploadFile(cleanName, actualSize, normalizedMime, maxLimit)
                if (postCheck.isFailure) {
                    updatePendingUploadTask(taskId) {
                        it.copy(
                            sizeBytes = actualSize,
                            status = ChatUploadTaskStatus.FAILED,
                            errorMessage = postCheck.exceptionOrNull()?.localizedMessage ?: "فایل نامعتبر است."
                        )
                    }
                    return@launch
                }
                updatePendingUploadTask(taskId) { it.copy(sizeBytes = actualSize) }
                retryUploadPayloads[taskId] = Triple(cleanName, normalizedMime, bytes)
                executeUploadTask(session, taskId, roomId, cleanName, normalizedMime, bytes, item.localUriString)
            }
        }
    }

    private suspend fun executeUploadTask(
        session: PortalAuthSession,
        taskId: String,
        roomId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        localUriString: String
    ) {
        updatePendingUploadTask(taskId) {
            it.copy(status = ChatUploadTaskStatus.UPLOADING, progress = 0.05f, errorMessage = "")
        }
        val result = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            chatMediaUploadManager.uploadMediaWithProgress(
                taskId = taskId,
                token = session.token,
                folder = "chat/${roomId.trim().ifBlank { "general" }}",
                fileName = fileName,
                mimeType = mimeType,
                bytes = bytes,
                roomId = roomId.trim(),
                onProgress = { progress ->
                    updatePendingUploadTask(taskId) { it.copy(progress = progress) }
                }
            )
        } else {
            repository.community.uploadPortalChatOrProfileMedia(
                session = session,
                folder = "chat/${roomId.trim().ifBlank { "general" }}",
                fileName = fileName,
                bytes = bytes,
                mimeType = mimeType
            )
        }
        result.fold(
            onSuccess = { url ->
                retryUploadPayloads.remove(taskId)
                updatePendingUploadTask(taskId) {
                    it.copy(status = ChatUploadTaskStatus.COMPLETED, progress = 1f, uploadedUrl = url)
                }
                val newItem = ChatAttachmentItem(
                    url = url,
                    name = fileName,
                    mimeType = mimeType,
                    sizeBytes = bytes.size.toLong(),
                    localPreviewUri = localUriString
                )
                _stagedChatAttachments.value = _stagedChatAttachments.value + newItem
                _pendingChatUploads.value = _pendingChatUploads.value.filterNot { it.id == taskId }
            },
            onFailure = { err ->
                if (err is CancellationException || err is UploadCancelledException) {
                    _pendingChatUploads.value = _pendingChatUploads.value.filterNot { it.id == taskId }
                    retryUploadPayloads.remove(taskId)
                } else {
                    updatePendingUploadTask(taskId) {
                        it.copy(
                            status = ChatUploadTaskStatus.FAILED,
                            errorMessage = err.localizedMessage ?: "خطا در بارگذاری تصویر"
                        )
                    }
                }
            }
        )
    }

    private fun updatePendingUploadTask(
        taskId: String,
        transform: (ChatPendingUploadTask) -> ChatPendingUploadTask
    ) {
        _pendingChatUploads.value = _pendingChatUploads.value.map { if (it.id == taskId) transform(it) else it }
    }

    fun cancelPendingChatUpload(taskId: String) {
        chatMediaUploadManager.cancelUpload(taskId)
        retryUploadPayloads.remove(taskId)
        _pendingChatUploads.value = _pendingChatUploads.value.filterNot { it.id == taskId }
    }

    fun retryPendingChatUpload(taskId: String) {
        val task = _pendingChatUploads.value.firstOrNull { it.id == taskId } ?: return
        val payload = retryUploadPayloads[taskId] ?: run {
            _toastMessage.tryEmit("فایل برای تلاش مجدد در دسترس نیست؛ لطفاً دوباره انتخاب کنید.")
            return
        }
        val session = _portalSession.value
        viewModelScope.launch {
            executeUploadTask(
                session = session,
                taskId = taskId,
                roomId = task.roomId,
                fileName = payload.first,
                mimeType = payload.second,
                bytes = payload.third,
                localUriString = task.localUriString
            )
        }
    }

    fun removeStagedChatAttachment(url: String) {
        _stagedChatAttachments.value = _stagedChatAttachments.value.filterNot { it.url == url }
    }

    fun clearStagedChatAttachments() {
        _stagedChatAttachments.value = emptyList()
    }

    val chatModerationState: StateFlow<com.example.data.model.ChatModerationState> =
        repository.community.observeChatModerationState()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.data.model.ChatModerationState())

    val onlinePresenceUsers: StateFlow<List<com.example.data.model.OnlinePresenceUser>> =
        repository.community.observeOnlinePresence()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hallMediaConfigs: StateFlow<Map<String, com.example.data.model.HallMediaConfig>> =
        repository.community.observeHallMediaConfigs()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun sendPresenceHeartbeat(roomId: String = "") {
        viewModelScope.launch {
            repository.community.sendPresenceHeartbeat(_portalSession.value, roomId)
        }
    }

    fun refreshOnlinePresence(roomId: String = "") {
        viewModelScope.launch {
            repository.community.refreshOnlinePresence(_portalSession.value, roomId)
        }
    }

    fun toggleChatMessageReaction(messageId: String, reactionKey: String) {
        viewModelScope.launch {
            repository.community.toggleChatMessageReaction(_portalSession.value, messageId, reactionKey)
        }
    }

    fun adminSetChatRoomActive(roomId: String, active: Boolean) =
        runMutation(if (active) "اتاق گفتگو فعال شد." else "اتاق گفتگو غیرفعال شد.") {
            repository.community.adminSetChatRoomActive(_portalSession.value, roomId, active)
        }

    fun adminDeleteChatMessage(messageId: String) =
        runMutation("پیام حذف شد.") {
            repository.community.deleteChatMessage(_portalSession.value, messageId)
        }

    fun deleteChatMessage(messageId: String) =
        runMutation("پیام حذف شد.") {
            repository.community.deleteChatMessage(_portalSession.value, messageId)
        }

    fun editChatMessage(messageId: String, newText: String) =
        runMutation("پیام ویرایش شد.") {
            repository.community.editChatMessage(_portalSession.value, messageId, newText).map { }
        }

    fun forwardChatMessages(sourceMessages: List<ChatMessage>, targetRoomId: String) =
        runMutation("پیام‌ها به اتاق مقصد هدایت شدند.") {
            repository.community.forwardChatMessages(
                session = _portalSession.value,
                sourceMessages = sourceMessages,
                targetRoomId = targetRoomId,
                sectionMemberships = _sectionMemberships.value
            )
        }

    fun retryFailedChatMessage(failedMessage: ChatMessage) {
        viewModelScope.launch {
            repository.community.postChatMessage(
                session = _portalSession.value,
                roomId = failedMessage.roomId,
                messageType = failedMessage.messageType,
                text = failedMessage.text,
                attachmentUrl = failedMessage.attachmentUrl,
                replyToId = failedMessage.replyToId,
                replyPreview = failedMessage.replyPreview,
                attachmentName = failedMessage.attachmentName,
                attachmentSizeBytes = failedMessage.attachmentSizeBytes,
                attachmentMime = failedMessage.attachmentMime,
                durationSec = failedMessage.durationSec,
                sectionMemberships = _sectionMemberships.value,
                clientMessageId = failedMessage.clientMessageId,
                replyToSenderName = failedMessage.replyToSenderName,
                forwardedFromName = failedMessage.forwardedFromName,
                linkPreview = failedMessage.linkPreview,
                attachments = failedMessage.attachments
            )
        }
    }

    fun startDirectChatWithMember(
        targetUsername: String,
        targetDisplayName: String,
        targetUserId: String = "",
        onRoomReady: (ChatRoom) -> Unit
    ) {
        viewModelScope.launch {
            repository.community.startDirectChat(
                session = _portalSession.value,
                targetUsername = targetUsername,
                targetDisplayName = targetDisplayName,
                targetUserId = targetUserId
            ).fold(
                onSuccess = { room -> onRoomReady(room) },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "امکان شروع گفتگوی خصوصی وجود ندارد.")
                }
            )
        }
    }

    fun adminSetChatUserBan(
        roomId: String,
        userId: String,
        userName: String,
        banned: Boolean,
        muted: Boolean,
        reason: String = ""
    ) = runMutation(
        when {
            banned -> "کاربر در این اتاق مسدود شد."
            muted -> "ارسال پیام کاربر در این اتاق محدود شد."
            else -> "محدودیت کاربر در این اتاق برداشته شد."
        }
    ) {
        repository.community.adminSetChatUserBan(_portalSession.value, roomId, userId, userName, banned, muted, reason)
    }

    fun ensureHallRoom(venue: Venue): ChatRoom = repository.community.ensureHallRoomExists(venue)

    fun saveHallMediaConfig(config: com.example.data.model.HallMediaConfig) =
        runMutation("تنظیمات پخش زنده و ویدئوهای تالار ذخیره شد.") {
            repository.community.saveHallMediaConfig(_portalSession.value, config)
        }

    fun recordHallAudienceReaction(venueId: String, reaction: com.example.data.model.HallAudienceReactionType) {
        viewModelScope.launch {
            repository.community.recordHallAudienceReaction(_portalSession.value, venueId, reaction)
        }
    }

    fun uploadPortalMediaBytes(
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        fallbackLocalRef: String = "",
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            val session = _portalSession.value
            val cleanName = fileName.trim().ifBlank { "media.bin" }
            val normalizedMime = ChatUploadValidator.normalizeMimeType(mimeType, cleanName)
            val inferredRoomId = when {
                folder.startsWith("chat/", ignoreCase = true) ->
                    folder.substringAfter('/').trim().takeIf { !it.equals("general", ignoreCase = true) }.orEmpty()
                folder.startsWith("voice/", ignoreCase = true) ->
                    folder.substringAfter('/').trim().takeIf { !it.equals("general", ignoreCase = true) }.orEmpty()
                folder.equals("chat", ignoreCase = true) || folder.equals("voice", ignoreCase = true) ->
                    _activeChatRoomId.value.trim()
                else -> ""
            }
            val result = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
                chatMediaUploadManager.uploadMediaWithProgress(
                    taskId = "bytes_${System.currentTimeMillis()}_${(100..999).random()}",
                    token = session.token,
                    folder = folder,
                    fileName = cleanName,
                    mimeType = normalizedMime,
                    bytes = bytes,
                    roomId = inferredRoomId,
                    onProgress = {}
                )
            } else {
                repository.community.uploadPortalChatOrProfileMedia(
                    session = session,
                    folder = folder,
                    fileName = cleanName,
                    bytes = bytes,
                    mimeType = normalizedMime
                )
            }
            result.fold(
                onSuccess = { url ->
                    if (ChatUploadValidator.isEphemeralLocalUrl(url)) {
                        _toastMessage.tryEmit("فایل به صورت دائمی روی سرور ثبت نشد. لطفاً دوباره تلاش کنید.")
                    } else {
                        onResult(url)
                    }
                },
                onFailure = { err ->
                    if (fallbackLocalRef.isNotBlank() && !ChatUploadValidator.isEphemeralLocalUrl(fallbackLocalRef)) {
                        onResult(fallbackLocalRef)
                    } else {
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در بارگذاری فایل رسانه روی سرور.")
                    }
                }
            )
        }
    }

    fun postChatMessage(
        roomId: String,
        messageType: String,
        text: String,
        attachmentUrl: String = "",
        replyToId: String = "",
        replyPreview: String = "",
        attachmentName: String = "",
        attachmentSizeBytes: Long = 0L,
        attachmentMime: String = "",
        durationSec: Int = 0,
        replyToSenderName: String = "",
        forwardedFromName: String = "",
        linkPreview: ChatLinkPreview? = null,
        attachments: List<ChatAttachmentItem> = emptyList()
    ) = runMutation("پیام ارسال شد.") {
        repository.community.postChatMessage(
            session = _portalSession.value,
            roomId = roomId,
            messageType = messageType,
            text = text,
            attachmentUrl = attachmentUrl,
            replyToId = replyToId,
            replyPreview = replyPreview,
            attachmentName = attachmentName,
            attachmentSizeBytes = attachmentSizeBytes,
            attachmentMime = attachmentMime,
            durationSec = durationSec,
            sectionMemberships = _sectionMemberships.value,
            replyToSenderName = replyToSenderName,
            forwardedFromName = forwardedFromName,
            linkPreview = linkPreview ?: _composerLinkPreview.value,
            attachments = attachments
        ).onSuccess {
            _composerLinkPreview.value = null
            if (attachments.isNotEmpty()) clearStagedChatAttachments()
        }
    }

    fun connectToChatRoomRealtime(roomId: String) {
        val clean = roomId.trim()
        if (clean.isBlank()) return
        _activeChatRoomId.value = clean
        val session = _portalSession.value
        val baseUrl = AdminAuthClient.baseUrlOrNull()
        if (AdminAuthClient.isConfigured() && !baseUrl.isNullOrBlank() && session.authenticated && !session.isRevoked && session.token.isNotBlank()) {
            chatWebSocketClient.connect(baseUrl, session.token, clean)
        }
        sendPresenceHeartbeat(clean)
    }

    fun disconnectChatRealtime() {
        _activeChatRoomId.value = ""
        chatWebSocketClient.disconnect()
    }

    fun sendChatTyping(roomId: String, isTyping: Boolean) {
        if (roomId.isBlank()) return
        chatWebSocketClient.sendTyping(roomId, isTyping)
    }

    fun onComposerTextChangedForLinkPreview(text: String) {
        val urlRegex = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+", RegexOption.IGNORE_CASE)
        val firstUrl = urlRegex.find(text)?.value.orEmpty()
        if (firstUrl.isBlank()) {
            linkPreviewJob?.cancel()
            _composerLinkPreview.value = null
            return
        }
        if (_composerLinkPreview.value?.url == firstUrl) return
        val token = _portalSession.value.token
        if (!AdminAuthClient.isConfigured() || token.isBlank()) return
        linkPreviewJob?.cancel()
        linkPreviewJob = viewModelScope.launch {
            delay(550L)
            AdminAuthClient.fetchLinkPreview(token, firstUrl).onSuccess { preview ->
                _composerLinkPreview.value = preview
            }
        }
    }

    fun dismissComposerLinkPreview() {
        linkPreviewJob?.cancel()
        _composerLinkPreview.value = null
    }

    fun clearStagedCustomChatBackground() {
        _stagedCustomChatBackgroundUrl.value = null
    }

    fun updateChatAppearancePreferences(newPrefs: ChatAppearancePreferences) {
        _stagedCustomChatBackgroundUrl.value = null
        _chatAppearancePreferences.value = newPrefs
        val session = _portalSession.value
        val accountKey = accountKeyForChatPrefs(session)
        viewModelScope.launch {
            preferencesRepository?.saveChatAppearancePreferences(accountKey, newPrefs)
            if (AdminAuthClient.isConfigured() && session.authenticated && session.token.isNotBlank()) {
                AdminAuthClient.saveChatAppearancePreferences(session.token, newPrefs).onSuccess { synced ->
                    _chatAppearancePreferences.value = synced
                    preferencesRepository?.saveChatAppearancePreferences(accountKey, synced)
                }
            }
        }
    }

    fun uploadCustomChatBackground(
        fileName: String,
        sizeBytes: Long,
        mimeType: String,
        openStream: () -> InputStream?,
        applyImmediately: Boolean = false
    ) {
        ChatUploadValidator.validateChatUploadFile(fileName, sizeBytes, mimeType, _chatUploadConfig.value.maxImageBytes)
            .onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "تصویر انتخاب‌شده معتبر نیست.")
                return
            }
        val session = _portalSession.value
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { openStream()?.use { it.readBytes() } }.getOrNull()
            }
            if (bytes == null || bytes.isEmpty()) {
                _toastMessage.tryEmit("خواندن تصویر پس‌زمینه ناموفق بود.")
                return@launch
            }
            repository.community.uploadPortalChatOrProfileMedia(
                session = session,
                folder = "chat-wallpapers",
                fileName = fileName,
                bytes = bytes,
                mimeType = mimeType
            ).fold(
                onSuccess = { url ->
                    if (applyImmediately) {
                        val next = _chatAppearancePreferences.value.copy(
                            backgroundId = ChatBackgroundPresets.CUSTOM_GALLERY_ID,
                            customBackgroundUrl = url
                        )
                        updateChatAppearancePreferences(next)
                        _toastMessage.tryEmit("پس‌زمینه سفارشی ذخیره شد.")
                    } else {
                        _stagedCustomChatBackgroundUrl.value = url
                        _toastMessage.tryEmit("تصویر برای پیش‌نمایش آماده شد؛ برای ثبت نهایی «اعمال» را بزنید.")
                    }
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در بارگذاری تصویر پس‌زمینه")
                }
            )
        }
    }

    fun togglePinChatRoom(roomId: String) {
        val cleanId = roomId.trim()
        if (cleanId.isBlank()) return
        val current = _pinnedChatRoomIds.value
        val next = if (cleanId in current) current - cleanId else current + cleanId
        _pinnedChatRoomIds.value = next
        val accountKey = accountKeyForChatPrefs(_portalSession.value)
        viewModelScope.launch {
            preferencesRepository?.savePinnedChatRooms(accountKey, next)
        }
        _toastMessage.tryEmit(
            if (cleanId in next) "گفتگو در بالای فهرست سنجاق شد." else "سنجاق گفتگو برداشته شد."
        )
    }

    fun togglePinChatMessage(roomId: String, messageId: String, overrideBaseUrl: String? = null) {
        val cleanRoom = roomId.trim()
        val cleanMsg = messageId.trim()
        if (cleanRoom.isBlank() || cleanMsg.isBlank()) return
        val session = _portalSession.value
        val accountKey = accountKeyForChatPrefs(session)
        if (AdminAuthClient.isConfigured(overrideBaseUrl) && session.token.isNotBlank()) {
            viewModelScope.launch {
                SocialSpaceApiClient.togglePinChatMessage(
                    token = session.token,
                    messageId = cleanMsg,
                    roomId = cleanRoom,
                    overrideBaseUrl = overrideBaseUrl
                ).fold(
                    onSuccess = { (pinnedNow, pinnedIds) ->
                        val next = _pinnedChatMessageByRoom.value.toMutableMap()
                        val head = pinnedIds.firstOrNull().orEmpty()
                        if (head.isNotBlank()) next[cleanRoom] = head else next.remove(cleanRoom)
                        _pinnedChatMessageByRoom.value = next
                        preferencesRepository?.savePinnedChatMessages(accountKey, next)
                        _socialSpaceState.value.overview?.let { ov ->
                            val updatedOv = when (cleanRoom) {
                                ov.publicRoomId -> ov.copy(pinnedPublicMessageIds = pinnedIds)
                                ov.managerRoomId -> ov.copy(pinnedManagerMessageIds = pinnedIds)
                                else -> ov
                            }
                            _socialSpaceState.value = _socialSpaceState.value.copy(overview = updatedOv)
                        }
                        _toastMessage.tryEmit(
                            if (pinnedNow) "پیام در این گفتگو سنجاق شد." else "سنجاق پیام برداشته شد."
                        )
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "شما مجوز سنجاق کردن پیام در این گفتگو را ندارید.")
                    }
                )
            }
            return
        }
        val current = _pinnedChatMessageByRoom.value.toMutableMap()
        val pinnedNow: Boolean
        if (current[cleanRoom] == cleanMsg) {
            current.remove(cleanRoom)
            pinnedNow = false
        } else {
            current[cleanRoom] = cleanMsg
            pinnedNow = true
        }
        _pinnedChatMessageByRoom.value = current
        viewModelScope.launch {
            preferencesRepository?.savePinnedChatMessages(accountKey, current)
        }
        _toastMessage.tryEmit(
            if (pinnedNow) "پیام در این گفتگو سنجاق شد." else "سنجاق پیام برداشته شد."
        )
    }

    private fun sectionTypeForChatRoom(room: ChatRoom): SectionType? {
        return when (room.roomType.trim().uppercase()) {
            "HALL" -> SectionType.HALL
            "CLUB" -> SectionType.CLUB
            "HOUSE" -> SectionType.HOUSE
            "TEAM_FORUM" -> SectionType.ORGANIZATION
            else -> null
        }
    }

    private fun findMatchingActiveAudioRoom(room: ChatRoom): AudioRoomItem? {
        val sectionType = sectionTypeForChatRoom(room) ?: return null
        val scope = room.scopeKey.trim().ifBlank { room.id.trim() }
        return _audioRooms.value.firstOrNull { item ->
            item.status == AudioRoomStatus.ACTIVE &&
                item.sectionType == sectionType &&
                (item.sectionId.equals(scope, ignoreCase = true) ||
                    item.sectionId.equals(room.id, ignoreCase = true) ||
                    item.title.contains(room.title, ignoreCase = true))
        } ?: _audioRooms.value.firstOrNull { item ->
            item.status == AudioRoomStatus.ACTIVE && item.sectionType == sectionType
        }
    }

    fun canSupportRoomAudioCall(room: ChatRoom): Boolean {
        val session = _portalSession.value
        if (!session.authenticated || session.isRevoked) return false
        val sectionType = sectionTypeForChatRoom(room) ?: return false
        if (!AdminAuthClient.isConfigured()) return false
        val activeMatch = findMatchingActiveAudioRoom(room)
        if (activeMatch != null) return true
        return session.canAccessManagementChat || session.isAmbassador || sectionType == SectionType.HALL
    }

    fun startOrJoinRoomAudioCall(
        room: ChatRoom,
        onRoomReady: (AudioRoomItem) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            _toastMessage.tryEmit("برای برقراری تماس صوتی ابتدا وارد حساب کاربری شوید.")
            return
        }
        val activeMatch = findMatchingActiveAudioRoom(room)
        if (activeMatch != null) {
            joinAudioRoom(activeMatch.id) {
                onRoomReady(activeMatch)
            }
            return
        }
        val sectionType = sectionTypeForChatRoom(room)
        if (sectionType == null) {
            _toastMessage.tryEmit("تماس صوتی زنده برای این نوع گفتگو پشتیبانی نمی‌شود.")
            return
        }
        createAudioRoom(
            title = "تماس صوتی ${room.title}",
            description = room.description.ifBlank { "اتاق صوتی زنده ${room.title}" },
            sectionType = sectionType,
            sectionId = room.scopeKey.ifBlank { room.id },
            sectionTitle = room.title,
            onCreated = onRoomReady
        )
    }

    private fun accountKeyForChatPrefs(session: PortalAuthSession): String {
        if (!session.authenticated) return "guest"
        return if (session.isAdminSession && session.username.isNotBlank()) {
            "admin:${session.username.trim().lowercase()}"
        } else {
            "user:${session.userId.trim()}"
        }
    }

    private fun startChatRealtimeCollectors() {
        // Hydrate chat appearance preferences per active account + fetch chat config
        viewModelScope.launch {
            _portalSession
                .map { it to accountKeyForChatPrefs(it) }
                .distinctUntilChanged()
                .collect { (session, accountKey) ->
                    val cachedMap = preferencesRepository?.chatAppearanceByAccount?.firstOrNull().orEmpty()
                    _chatAppearancePreferences.value = cachedMap[accountKey] ?: ChatAppearancePreferences()

                    val cachedPinnedRooms = preferencesRepository?.pinnedChatRoomsByAccount?.firstOrNull().orEmpty()
                    _pinnedChatRoomIds.value = cachedPinnedRooms[accountKey] ?: emptySet()

                    val cachedPinnedMsgs = preferencesRepository?.pinnedChatMessagesByAccount?.firstOrNull().orEmpty()
                    _pinnedChatMessageByRoom.value = cachedPinnedMsgs[accountKey] ?: emptyMap()

                    if (!session.authenticated || session.isRevoked) {
                        chatWebSocketClient.disconnect()
                    } else if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
                        AdminAuthClient.fetchChatAppearancePreferences(session.token).onSuccess { serverPref ->
                            _chatAppearancePreferences.value = serverPref
                            preferencesRepository?.saveChatAppearancePreferences(accountKey, serverPref)
                        }
                        AdminAuthClient.fetchChatConfig().onSuccess { cfg ->
                            _chatUploadConfig.value = cfg
                        }
                        val activeRoom = _activeChatRoomId.value
                        if (activeRoom.isNotBlank()) {
                            val base = AdminAuthClient.baseUrlOrNull()
                            if (!base.isNullOrBlank()) {
                                chatWebSocketClient.connect(base, session.token, activeRoom)
                            }
                        }
                    }
                }
        }

        viewModelScope.launch {
            chatWebSocketClient.events.collect { event ->
                when (event) {
                    is ChatSocketEvent.Connected -> {
                        val room = event.roomId.ifBlank { _activeChatRoomId.value }
                        if (room.isNotBlank() && _portalSession.value.authenticated) {
                            repository.community.fetchChatMessagesPage(_portalSession.value, room, limit = 30)
                        }
                    }
                    is ChatSocketEvent.Subscribed -> {
                        _chatOnlineCountByRoom.value = _chatOnlineCountByRoom.value + (event.roomId to event.onlineCount)
                    }
                    is ChatSocketEvent.PresenceUpdated -> {
                        _chatOnlineCountByRoom.value = _chatOnlineCountByRoom.value + (event.roomId to event.onlineCount)
                    }
                    is ChatSocketEvent.MessageCreated -> {
                        repository.community.applyIncomingChatMessage(event.message, _portalSession.value)
                        if (event.roomId == _activeChatRoomId.value && !event.message.isMine) {
                            chatWebSocketClient.sendReadRoom(event.roomId)
                        }
                    }
                    is ChatSocketEvent.MessageUpdated -> {
                        repository.community.applyMessageUpdated(event.message, _portalSession.value)
                    }
                    is ChatSocketEvent.MessageDeleted -> {
                        repository.community.applyMessageDeleted(event.messageId)
                    }
                    is ChatSocketEvent.ReactionUpdated -> {
                        repository.community.applyReactionUpdated(event.messageId, event.reactions)
                    }
                    is ChatSocketEvent.RoomRead -> {
                        repository.community.applyRoomRead(event.roomId, event.readMessageIds)
                    }
                    is ChatSocketEvent.TypingUpdate -> {
                        val currentList = _typingIndicatorsByRoom.value[event.roomId].orEmpty()
                            .filterNot { it.displayName == event.displayName }
                        val nextList = if (event.isTyping) {
                            currentList + ChatTypingIndicator(
                                roomId = event.roomId,
                                displayName = event.displayName,
                                publicUsername = event.publicUsername,
                                updatedAtMs = event.atMs
                            )
                        } else {
                            currentList
                        }
                        _typingIndicatorsByRoom.value = _typingIndicatorsByRoom.value + (event.roomId to nextList)
                        if (event.isTyping) {
                            viewModelScope.launch {
                                delay(4000L)
                                val now = System.currentTimeMillis()
                                val pruned = _typingIndicatorsByRoom.value[event.roomId].orEmpty()
                                    .filter { (now - it.updatedAtMs) < 3900L }
                                _typingIndicatorsByRoom.value = _typingIndicatorsByRoom.value + (event.roomId to pruned)
                            }
                        }
                    }
                    is ChatSocketEvent.AccessRevoked -> {
                        _toastMessage.tryEmit(event.reason)
                        if (event.roomId.isNotBlank()) {
                            _chatOnlineCountByRoom.value = _chatOnlineCountByRoom.value - event.roomId
                        }
                        if (event.roomId.isBlank() || event.roomId == SeedData.TEAM_FORUM_ROOM_ID) {
                            repository.community.handleTeamForumAccessRevoked(event.status)
                            refreshTeamForumAccess()
                        }
                    }
                    is ChatSocketEvent.TeamForumAccessUpdated -> {
                        repository.community.handleTeamForumAccessUpdated(
                            session = _portalSession.value,
                            canAccess = event.canAccess,
                            rawStatus = event.accessStatus
                        )
                        if (event.reason.isNotBlank()) {
                            _toastMessage.tryEmit(event.reason)
                        }
                        refreshTeamForumAccess()
                    }
                    is ChatSocketEvent.RoomAccessDenied -> {
                        _toastMessage.tryEmit(event.message)
                        if (event.roomId == SeedData.TEAM_FORUM_ROOM_ID) {
                            refreshTeamForumAccess()
                        }
                    }
                }
            }
        }
    }

    fun reportChatViolation(
        roomId: String,
        messageId: String,
        reportedUserId: String,
        reportedUserName: String,
        reason: String,
        reportedUsername: String = ""
    ) =
        runMutation("گزارش تخلف برای بررسی مدیران ثبت شد.") {
            repository.community.reportChatViolation(
                session = _portalSession.value,
                roomId = roomId,
                messageId = messageId,
                reportedUserId = reportedUserId,
                reportedUserName = reportedUserName,
                reason = reason,
                reportedUsername = reportedUsername
            )
        }

    fun updateChatReportStatus(reportId: String, status: String) =
        runMutation("وضعیت گزارش به‌روزرسانی شد.") {
            repository.community.updateChatReportStatus(_portalSession.value, reportId, status)
        }

    fun blockChatUser(targetUserId: String, targetUserName: String, targetUsername: String = "") =
        runMutation("کاربر مسدود شد.") {
            repository.community.blockChatUser(_portalSession.value, targetUserId, targetUserName, targetUsername)
        }

    fun unblockChatUser(targetUserId: String) =
        runMutation("مسدودیت کاربر رفع شد.") {
            repository.community.unblockChatUser(_portalSession.value, targetUserId)
        }

    fun submitGroupProduction(
        title: String,
        membersSummary: String,
        organizationId: String,
        organizationTitle: String,
        activityType: String,
        genre: String,
        neededInstruments: String,
        projectDetails: String,
        rehearsalVenue: String
    ) = runMutation("درخواست تولید اثر گروهی تحت نظارت تشکل ثبت شد.") {
        repository.community.submitGroupProduction(
            _portalSession.value, title, membersSummary, organizationId, organizationTitle,
            activityType, genre, neededInstruments, projectDetails, rehearsalVenue
        )
    }

    fun updateGroupProductionStatus(prodId: String, status: String, adminNote: String) =
        runMutation("وضعیت تولید اثر گروهی به‌روزرسانی شد.") {
            repository.community.updateGroupProductionStatus(_portalSession.value, prodId, status, adminNote)
        }

    fun updateUserRoleAndAngels(
        targetUserId: String,
        newRole: UserRole? = null,
        newAngelsStatus: AngelsStatus? = null,
        newColorGroup: AngelsColorGroup? = null,
        managedOrganizationId: String? = null,
        displayTitle: String? = null,
        isRevoked: Boolean? = null
    ) = runMutation(
        successMessage = "وضعیت کاربر به‌روزرسانی شد.",
        onSuccess = {
            val cur = _portalSession.value
            if (cur.userId == targetUserId) {
                _portalSession.value = cur.copy(
                    role = newRole ?: cur.role,
                    roleLabel = (newRole ?: cur.role).persianLabel,
                    angelsStatus = newAngelsStatus ?: cur.angelsStatus,
                    angelsColorGroup = newColorGroup ?: cur.angelsColorGroup,
                    managedOrganizationId = managedOrganizationId ?: cur.managedOrganizationId,
                    displayTitle = displayTitle ?: cur.displayTitle,
                    isRevoked = isRevoked ?: cur.isRevoked
                )
            }
        }
    ) {
        repository.community.updateUserRoleAndAngels(
            _portalSession.value, targetUserId, newRole, newAngelsStatus, newColorGroup,
            managedOrganizationId, displayTitle, isRevoked
        )
    }

    // --- EVENT COUNTDOWN TIMERS, FREE-THINKING CHAIRS & STUDENT ONBOARDING ---

    fun saveEventTimer(timer: EventCountdownTimer) =
        runMutation("شمارش معکوس رویداد ذخیره شد.") {
            repository.community.saveEventTimer(_portalSession.value, timer)
        }

    fun deleteEventTimer(id: String) =
        runMutation("شمارش معکوس حذف شد.") {
            repository.community.deleteEventTimer(_portalSession.value, id)
        }

    fun saveFreeThinkingChair(chair: FreeThinkingChair) =
        runMutation("نشست کرسی آزاداندیشی ذخیره شد.") {
            repository.community.saveFreeThinkingChair(_portalSession.value, chair)
        }

    fun deleteFreeThinkingChair(id: String) =
        runMutation("کرسی آزاداندیشی حذف شد.") {
            repository.community.deleteFreeThinkingChair(_portalSession.value, id)
        }

    fun voteOnFreeThinkingChair(chairId: String, voteAgree: Boolean) {
        val cleanId = chairId.trim()
        if (cleanId.isBlank()) return
        val newVote = if (voteAgree) "AGREE" else "DISAGREE"
        val prevVote = _chairPollVotes.value[cleanId]
        if (prevVote == newVote) return
        _chairPollVotes.value = _chairPollVotes.value + (cleanId to newVote)
        viewModelScope.launch {
            preferencesRepository?.setChairPollVote(cleanId, newVote)
            repository.community.submitChairVote(_portalSession.value, cleanId, prevVote, voteAgree)
            _toastMessage.tryEmit("نظر شما در نظرسنجی کرسی ثبت شد.")
        }
    }

    fun submitChairRegistration(
        chairId: String,
        chairTitle: String,
        fullName: String,
        phone: String,
        registrationKind: String,
        proposedTopic: String = "",
        notes: String = "",
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null,
        onSuccessSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val session = _portalSession.value
            val snap = applicantProfileSnapshot ?: session.toApplicantSnapshot(
                contactNameOverride = fullName,
                contactPhoneOverride = phone
            )
            repository.community.submitChairRegistration(
                session, chairId, chairTitle, fullName, phone, registrationKind, proposedTopic, notes, snap
            ).fold(
                onSuccess = {
                    val label = when (registrationKind.uppercase()) {
                        "SPEAKER" -> "درخواست سخنرانی شما در کرسی ثبت شد."
                        "SUPPORTER" -> "ثبت‌نام شما به‌عنوان موافق در کرسی آزاداندیشی انجام شد."
                        "TOPIC_PROPOSAL" -> "پیشنهاد موضوع کرسی شما با موفقیت ثبت شد."
                        else -> "ثبت‌نام حضور شما در کرسی آزاداندیشی انجام شد."
                    }
                    _toastMessage.tryEmit(label)
                    onSuccessSubmitted()
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ثبت‌نام در کرسی آزاداندیشی ناموفق بود.")
                }
            )
        }
    }

    fun updateChairRegistrationStatus(registrationId: String, status: String, adminNote: String = "") =
        runMutation("وضعیت درخواست کرسی به‌روزرسانی شد.") {
            repository.community.updateChairRegistrationStatus(_portalSession.value, registrationId, status, adminNote)
        }

    fun submitStudentOnboarding(
        data: StudentOnboardingData,
        isPartial: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.submitStudentOnboarding(_portalSession.value, data, isPartial).fold(
                onSuccess = { updatedSession ->
                    _portalSession.value = updatedSession
                    if (updatedSession.authenticated) {
                        repository.community.seedUserSnapshotForOfflineManagement(updatedSession)
                    }
                    _toastMessage.tryEmit(
                        if (isPartial) "اطلاعات دانش‌آموزی به‌صورت موقت ثبت شد؛ می‌توانید هر زمان آن را تکمیل کنید."
                        else "ثبت‌نام هوشمند دانش‌آموزی شما با موفقیت تکمیل شد."
                    )
                    onComplete()
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ذخیره ثبت‌نام دانش‌آموزی")
                }
            )
        }
    }

    fun submitSmartMembership(
        submission: SmartMembershipSubmission,
        onComplete: (SmartMembershipSubmission) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.submitSmartMembership(_portalSession.value, submission).fold(
                onSuccess = { (updatedSession, savedSubmission) ->
                    _portalSession.value = updatedSession
                    val accountKey = updatedSession.userId.trim().ifBlank { "guest" }
                    val encoded = SmartAccessEngine.encodeSubmissionJson(savedSubmission)
                    _savedSmartMembershipsByUser.value = _savedSmartMembershipsByUser.value + (accountKey to encoded)
                    preferencesRepository?.saveSmartMembershipRecord(accountKey, encoded)
                    if (updatedSession.authenticated) {
                        repository.community.seedUserSnapshotForOfflineManagement(updatedSession)
                    }
                    _toastMessage.tryEmit(
                        "پروفایل هوشمند عضویت شما ثبت شد و ${savedSubmission.activatedSections.size} دسترسی فعال گردید."
                    )
                    onComplete(savedSubmission)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ثبت پروفایل هوشمند عضویت")
                }
            )
        }
    }

    fun updateSmartMembershipAnswer(questionKey: String, newValue: Boolean) {
        val current = smartMembershipProfile.value ?: return
        val (nextAnswers, evaluation) = SmartAccessEngine.updateAnswer(current.answers, questionKey, newValue)
        val updated = current.copy(
            answers = nextAnswers,
            activatedSections = evaluation.activatedSections,
            membershipStatus = "UPDATED"
        )
        submitSmartMembership(updated)
    }

    // --- EXISTING CMS MUTATIONS ---
    fun saveCategory(category: CategoryNode) =
        runMutation("دسته‌بندی ذخیره شد.") { repository.saveCategory(_portalSession.value, category) }

    fun deleteCategory(id: String) =
        runMutation("دسته‌بندی حذف شد.") { repository.deleteDocument(_portalSession.value, "categories", id) }

    fun savePage(page: CmsPage) =
        runMutation("صفحه ذخیره شد.") { repository.savePage(_portalSession.value, page) }

    fun deletePage(id: String) =
        runMutation("صفحه حذف شد.") { repository.deleteDocument(_portalSession.value, "pages", id) }

    fun saveMedia(media: MediaItem) =
        runMutation("رسانه در برگ‌ریزان ذخیره شد.") { repository.saveMedia(_portalSession.value, media) }

    fun deleteMedia(id: String) =
        runMutation("رسانه حذف شد.") { repository.deleteDocument(_portalSession.value, "media", id) }

    fun saveExternalLink(link: ExternalLink) =
        runMutation("لینک ذخیره شد.") { repository.saveExternalLink(_portalSession.value, link) }

    fun deleteExternalLink(id: String) =
        runMutation("لینک حذف شد.") { repository.deleteDocument(_portalSession.value, "external_links", id) }

    fun saveEvent(event: MusicEvent) =
        runMutation("رویداد با موفقیت ذخیره شد.", onSuccess = { refreshAdminStats() }) {
            repository.saveEvent(_portalSession.value, event)
        }

    fun saveEventWithOptionalCountdown(
        event: MusicEvent,
        linkedTimer: EventCountdownTimer?
    ) {
        viewModelScope.launch {
            val session = _portalSession.value
            val resolvedEventId = event.id.ifBlank { "event_${System.currentTimeMillis()}" }
            val resolvedEvent = event.copy(id = resolvedEventId)
            repository.saveEvent(session, resolvedEvent).fold(
                onSuccess = {
                    if (linkedTimer != null && linkedTimer.targetEpochMs > 0L) {
                        val cleanTimer = linkedTimer.copy(
                            eventId = resolvedEventId,
                            title = linkedTimer.title.ifBlank { resolvedEvent.title },
                            displayTitle = linkedTimer.displayTitle.ifBlank { resolvedEvent.title },
                            eventDateText = resolvedEvent.resolvedDateText(),
                            eventTimeText = resolvedEvent.resolvedTimeText(),
                            location = linkedTimer.location.ifBlank { resolvedEvent.location },
                            posterUrl = linkedTimer.posterUrl.ifBlank { resolvedEvent.imageUrl },
                            ticketUrl = linkedTimer.ticketUrl.ifBlank { resolvedEvent.ticketUrl },
                            registrationUrl = linkedTimer.registrationUrl.ifBlank { resolvedEvent.registrationLink }
                        )
                        repository.community.saveEventTimer(session, cleanTimer).fold(
                            onSuccess = {
                                refreshAdminStats()
                                _toastMessage.tryEmit("رویداد و شمارش معکوس متصل به آن ذخیره شد.")
                            },
                            onFailure = { timerErr ->
                                refreshAdminStats()
                                _toastMessage.tryEmit(timerErr.localizedMessage ?: "رویداد ذخیره شد اما ذخیره شمارش معکوس ناموفق بود.")
                            }
                        )
                    } else {
                        refreshAdminStats()
                        _toastMessage.tryEmit("رویداد با موفقیت ذخیره شد.")
                    }
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ذخیره رویداد ناموفق بود.")
                }
            )
        }
    }

    fun cloneEvent(eventId: String) {
        viewModelScope.launch {
            repository.cloneEvent(_portalSession.value, eventId).fold(
                onSuccess = { cloned ->
                    refreshAdminStats()
                    _toastMessage.tryEmit("نسخه کپی «${cloned.title}» با وضعیت پیش‌نویس ایجاد شد.")
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "تکثیر رویداد ناموفق بود.")
                }
            )
        }
    }

    fun updateEventStatus(eventId: String, newStatus: String) =
        runMutation("وضعیت رویداد به‌روزرسانی شد.", onSuccess = { refreshAdminStats() }) {
            repository.updateEventStatus(_portalSession.value, eventId, newStatus)
        }

    fun reorderEvents(orderedIds: List<String>) =
        runMutation("اولویت نمایش رویدادها ذخیره شد.") {
            repository.reorderEvents(_portalSession.value, orderedIds)
        }

    fun updateEventPoster(eventId: String, posterUrl: String) =
        runMutation(if (posterUrl.isBlank()) "پوستر رویداد حذف شد." else "پوستر رویداد به‌روزرسانی شد.") {
            repository.updateEventPoster(_portalSession.value, eventId, posterUrl)
        }

    fun uploadEventPosterBytes(
        eventId: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        localFallbackUrl: String,
        onUploaded: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.uploadEventPosterBytes(
                _portalSession.value, eventId, fileName, bytes, mimeType, localFallbackUrl
            ).fold(
                onSuccess = { url ->
                    onUploaded(url)
                    _toastMessage.tryEmit("تصویر پوستر با موفقیت ثبت شد.")
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "بارگذاری پوستر ناموفق بود.")
                }
            )
        }
    }

    fun saveEventCategory(category: EventCategory) =
        runMutation("دسته‌بندی رویداد ذخیره شد.") {
            repository.saveEventCategory(_portalSession.value, category)
        }

    fun toggleEventCategoryActive(categoryId: String, active: Boolean) =
        runMutation(if (active) "دسته‌بندی فعال شد." else "دسته‌بندی غیرفعال شد (رویدادهای قبلی حفظ شدند).") {
            repository.toggleEventCategoryActive(_portalSession.value, categoryId, active)
        }

    fun saveHomeEventsDisplayConfig(config: HomeEventsDisplayConfig) =
        runMutation("تنظیمات نمایش رویدادها در صفحه اصلی ذخیره شد.") {
            repository.community.saveHomeEventsDisplayConfig(_portalSession.value, config)
        }

    fun saveClubPublicProgram(program: ClubPublicProgram) =
        runMutation("برنامه عمومی باشگاه ذخیره شد.") {
            repository.community.saveClubPublicProgram(_portalSession.value, program)
        }

    fun deleteClubPublicProgram(id: String) =
        runMutation("برنامه عمومی باشگاه حذف شد.") {
            repository.community.deleteClubPublicProgram(_portalSession.value, id)
        }

    fun saveMusicClinicProblem(problem: MusicClinicProblemAxis) =
        runMutation("محور مشکل کلینیک موسیقی ذخیره شد.") {
            repository.community.saveMusicClinicProblem(_portalSession.value, problem)
        }

    fun deleteMusicClinicProblem(id: String) =
        runMutation("محور مشکل کلینیک موسیقی حذف شد.") {
            repository.community.deleteMusicClinicProblem(_portalSession.value, id)
        }

    fun submitSpaceSubscriptionRequest(
        targetType: String,
        targetId: String,
        targetTitle: String,
        notes: String = "",
        onSuccessSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.community.submitSpaceSubscriptionRequest(
                _portalSession.value, targetType, targetId, targetTitle, notes
            ).fold(
                onSuccess = {
                    _toastMessage.tryEmit("درخواست عضویت شما ثبت شد و پس از بررسی و تأیید مدیریت فعال می‌شود.")
                    refreshMemberships()
                    onSuccessSubmitted()
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ثبت درخواست عضویت ناموفق بود.")
                }
            )
        }
    }

    fun saveHouseSubscriptionConfig(config: HouseSubscriptionConfig) =
        runMutation("تنظیمات عضویت خانه ساز ذخیره شد.") {
            repository.community.saveHouseSubscriptionConfig(_portalSession.value, config)
        }

    fun saveClubSubscriptionConfig(config: ClubSubscriptionConfig) =
        runMutation("تنظیمات کلوب ذخیره شد.") {
            repository.community.saveClubSubscriptionConfig(_portalSession.value, config)
        }

    fun updateSpaceMembershipStatus(
        membershipId: String,
        newStatus: String,
        adminNote: String = ""
    ) = runMutation("وضعیت درخواست عضویت به‌روزرسانی شد.") {
        repository.community.updateSpaceMembershipStatus(_portalSession.value, membershipId, newStatus, adminNote)
    }

    fun renewSpaceMembership(
        membershipId: String,
        durationDays: Int = 30,
        reason: String = ""
    ) = runMutation("اعتبار عضویت با موفقیت تمدید شد.") {
        repository.community.renewSpaceMembership(_portalSession.value, membershipId, durationDays, reason).map { Unit }
    }

    fun deleteSpaceMembership(membershipId: String) =
        runMutation("رکورد عضویت حذف شد.") {
            repository.community.deleteSpaceMembership(_portalSession.value, membershipId)
        }

    fun deletePieceProposal(proposalId: String) =
        runMutation("پیشنهاد قطعه حذف شد.") {
            repository.community.deletePieceProposal(_portalSession.value, proposalId)
        }

    fun deleteArchiveComment(commentId: String) =
        runMutation("دیدگاه آرشیو حذف شد.") {
            repository.community.deleteArchiveComment(_portalSession.value, commentId)
        }

    fun createOrActivateSpaceMembershipForUser(
        targetType: String,
        targetId: String,
        targetTitle: String,
        userId: String,
        userName: String,
        phone: String,
        adminNote: String = ""
    ) = runMutation("عضویت ۳۰ روزه با موفقیت فعال شد.") {
        repository.community.createOrActivateSpaceMembershipForUser(
            _portalSession.value, targetType, targetId, targetTitle, userId, userName, phone, adminNote
        ).map { Unit }
    }

    fun submitClubExecutiveRequest(
        clubId: String,
        clubTitle: String,
        requestKind: String,
        title: String,
        preferredVenueCity: String = "",
        equipmentNeeds: String = "",
        needsFilming: Boolean = false,
        description: String,
        onSuccessSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.community.submitClubExecutiveRequest(
                session = _portalSession.value,
                clubId = clubId,
                clubTitle = clubTitle,
                requestKind = requestKind,
                title = title,
                preferredVenueCity = preferredVenueCity,
                equipmentNeeds = equipmentNeeds,
                needsFilming = needsFilming,
                description = description,
                sectionMemberships = _sectionMemberships.value
            ).fold(
                onSuccess = {
                    val msg = if (requestKind.equals("MUSIC_IDEA", ignoreCase = true)) {
                        "ایده موسیقی شما برای کلوب ثبت شد."
                    } else {
                        "درخواست برگزاری اجرا برای بررسی تیم اجرایی ثبت شد."
                    }
                    _toastMessage.tryEmit(msg)
                    onSuccessSubmitted()
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ثبت درخواست کلوب ناموفق بود.")
                }
            )
        }
    }

    fun updateClubExecutiveRequestStatus(
        requestId: String,
        status: String,
        adminNote: String = ""
    ) = runMutation("وضعیت درخواست کلوب به‌روزرسانی شد.") {
        repository.community.updateClubExecutiveRequestStatus(_portalSession.value, requestId, status, adminNote)
    }

    fun updateClubExecutionRequestWorkflow(
        requestId: String,
        status: String,
        adminNote: String,
        trainingSupportNote: String,
        hallAssignment: String,
        scheduledDateTimeText: String,
        equipmentNeeds: String
    ) = runMutation("گردش کار ۹ مرحله‌ای درخواست اجرا به‌روزرسانی شد.") {
        repository.community.updateClubExecutiveRequestWorkflow(
            session = _portalSession.value,
            requestId = requestId,
            status = status,
            adminNote = adminNote,
            trainingSupportNote = trainingSupportNote,
            hallAssignment = hallAssignment,
            scheduledDateTimeText = scheduledDateTimeText,
            equipmentNeeds = equipmentNeeds
        )
    }

    fun publishClubExecutionVideoToArchive(
        requestId: String,
        clubId: String,
        clubTitle: String,
        videoTitle: String,
        videoUrl: String,
        performersSummary: String,
        description: String
    ) = runMutation("فیلم اجرا در آرشیو کلوب منتشر شد.") {
        val session = _portalSession.value
        val mediaId = "club_arch_${System.currentTimeMillis()}"
        val isAparat = videoUrl.contains("aparat.com", ignoreCase = true)
        val item = MediaItem(
            id = mediaId,
            title = videoTitle.trim(),
            description = buildString {
                if (performersSummary.isNotBlank()) append("اجراکنندگان: ${performersSummary.trim()}\n")
                if (clubTitle.isNotBlank()) append("کلوب: ${clubTitle.trim()}\n")
                append(description.trim())
            },
            mediaType = if (isAparat) "APARAT" else "VIDEO_URL",
            sourceUrl = videoUrl.trim(),
            categoryId = clubId.trim(),
            sourceSection = "CLUB_ARCHIVE",
            genreTag = clubTitle.trim(),
            approved = true,
            featured = true,
            active = true
        )
        val saveRes = repository.saveMedia(session, item)
        if (saveRes.isFailure) return@runMutation saveRes
        repository.community.markClubExecutionVideoPublished(
            session = session,
            requestId = requestId,
            mediaId = mediaId,
            videoUrl = videoUrl,
            performersSummary = performersSummary
        )
    }

    fun saveManagedHallBanner(banner: ManagedHallBanner) =
        runMutation("اطلاعات زیرساخت تالار ذخیره شد.") {
            repository.community.saveManagedHallBanner(_portalSession.value, banner)
        }

    fun deleteManagedHallBanner(id: String) =
        runMutation("رکورد تالار حذف شد.") {
            repository.community.deleteManagedHallBanner(_portalSession.value, id)
        }

    fun deleteEvent(id: String) =
        runMutation("رویداد حذف شد.", onSuccess = { refreshAdminStats() }) {
            repository.deleteDocument(_portalSession.value, "events", id)
        }

    fun saveWorkshop(workshop: Workshop) =
        runMutation("کارگاه ذخیره شد.") { repository.saveWorkshop(_portalSession.value, workshop) }

    fun deleteWorkshop(id: String) =
        runMutation("کارگاه حذف شد.") { repository.deleteDocument(_portalSession.value, "workshops", id) }

    fun saveArtist(artist: Artist) =
        runMutation("اطلاعات هنرمند ذخیره شد.") { repository.saveArtist(_portalSession.value, artist) }

    fun deleteArtist(id: String) =
        runMutation("هنرمند حذف شد.") { repository.deleteDocument(_portalSession.value, "artists", id) }

    fun saveVenue(venue: Venue) =
        runMutation("مکان اجرا ذخیره شد.") { repository.saveVenue(_portalSession.value, venue) }

    fun deleteVenue(id: String) =
        runMutation("مکان اجرا حذف شد.") { repository.deleteDocument(_portalSession.value, "venues", id) }

    fun saveCampaign(campaign: Campaign) =
        runMutation("پویش ذخیره شد.") { repository.saveCampaign(_portalSession.value, campaign) }

    fun deleteCampaign(id: String) =
        runMutation("پویش حذف شد.") { repository.deleteDocument(_portalSession.value, "campaigns", id) }

    fun saveStore(store: Store) =
        runMutation("نمایشگاه ذخیره شد.") { repository.saveStore(_portalSession.value, store) }

    fun deleteStore(id: String) =
        runMutation("نمایشگاه حذف شد.") { repository.deleteDocument(_portalSession.value, "stores", id) }

    fun saveContactSettings(settings: ContactSettings) =
        runMutation("تنظیمات تماس ذخیره شد.") { repository.saveContactSettings(_portalSession.value, settings) }

    // --- UNIFIED PRODUCTS, OUN BA MAN, REGISTRATION FORM, TICKETS, NOTIFICATIONS ---

    fun saveProduct(product: ProductItem) =
        runMutation("محصول/خدمت در کاتالوگ یکپارچه ذخیره شد.", onSuccess = { refreshAdminStats() }) {
            repository.community.saveProduct(_portalSession.value, product)
        }

    fun deleteProduct(id: String) =
        runMutation("محصول حذف شد.", onSuccess = { refreshAdminStats() }) {
            repository.community.deleteProduct(_portalSession.value, id)
        }

    fun saveOunBaManConfig(config: OunBaManConfig) =
        runMutation("محتوای پویش «اون با من» ذخیره شد.") {
            repository.community.saveOunBaManConfig(_portalSession.value, config)
        }

    fun saveRegistrationFormConfig(config: RegistrationFormConfig) =
        runMutation("فیلدهای پویا و تنظیمات فرم ثبت‌نام ذخیره شد.") {
            repository.community.saveRegistrationFormConfig(_portalSession.value, config)
        }

    fun createSupportTicket(
        subject: String,
        category: String,
        priority: String,
        initialMessage: String,
        voiceBytes: ByteArray? = null,
        voiceFileName: String = "voice_ticket.m4a",
        voiceDurationSec: Int = 0,
        contactName: String = "",
        contactPhone: String = "",
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null
    ) {
        viewModelScope.launch {
            val session = _portalSession.value
            val snap = applicantProfileSnapshot ?: session.toApplicantSnapshot(
                contactNameOverride = contactName,
                contactPhoneOverride = contactPhone
            )
            if (voiceBytes != null && voiceBytes.isNotEmpty()) {
                _ticketVoiceUploading.value = true
                val uploaded = repository.community.uploadTicketVoiceBytes(
                    session = session,
                    ticketId = "",
                    fileName = voiceFileName,
                    mimeType = "audio/mp4",
                    bytes = voiceBytes
                )
                _ticketVoiceUploading.value = false
                val audioUrl = uploaded.getOrElse {
                    _toastMessage.tryEmit(it.localizedMessage ?: "خطا در بارگذاری پیام صوتی")
                    return@launch
                }
                repository.community.createTicket(
                    session = session,
                    subject = subject,
                    category = category,
                    priority = priority,
                    initialMessage = initialMessage,
                    messageType = "VOICE",
                    audioUrl = audioUrl,
                    audioFileName = voiceFileName,
                    audioMime = "audio/mp4",
                    audioSizeBytes = voiceBytes.size.toLong(),
                    durationSec = voiceDurationSec,
                    contactName = contactName,
                    contactPhone = contactPhone,
                    applicantProfileSnapshot = snap
                ).fold(
                    onSuccess = {
                        refreshAdminStats()
                        _toastMessage.tryEmit("تیکت صوتی «${it.subject}» ثبت شد.")
                    },
                    onFailure = { _toastMessage.tryEmit(it.localizedMessage ?: "خطا در ثبت تیکت صوتی") }
                )
            } else {
                repository.community.createTicket(
                    session = session,
                    subject = subject,
                    category = category,
                    priority = priority,
                    initialMessage = initialMessage,
                    contactName = contactName,
                    contactPhone = contactPhone,
                    applicantProfileSnapshot = snap
                ).fold(
                    onSuccess = {
                        refreshAdminStats()
                        _toastMessage.tryEmit("تیکت پشتیبانی «${it.subject}» ثبت شد.")
                    },
                    onFailure = { _toastMessage.tryEmit(it.localizedMessage ?: "خطا در ثبت تیکت") }
                )
            }
        }
    }

    fun replySupportTicket(ticketId: String, body: String) =
        runMutation("پاسخ تیکت ثبت شد.", onSuccess = { refreshAdminStats() }) {
            repository.community.replyTicket(_portalSession.value, ticketId, body)
        }

    fun replySupportTicketVoice(
        ticketId: String,
        bytes: ByteArray,
        durationSec: Int,
        fileName: String = "voice_reply.m4a",
        caption: String = ""
    ) {
        viewModelScope.launch {
            _ticketVoiceUploading.value = true
            val uploadRes = repository.community.uploadTicketVoiceBytes(
                session = _portalSession.value,
                ticketId = ticketId,
                fileName = fileName,
                mimeType = "audio/mp4",
                bytes = bytes
            )
            _ticketVoiceUploading.value = false
            uploadRes.fold(
                onSuccess = { audioUrl ->
                    repository.community.replyTicket(
                        session = _portalSession.value,
                        ticketId = ticketId,
                        body = caption,
                        messageType = "VOICE",
                        audioUrl = audioUrl,
                        audioFileName = fileName,
                        audioMime = "audio/mp4",
                        audioSizeBytes = bytes.size.toLong(),
                        durationSec = durationSec
                    ).fold(
                        onSuccess = {
                            refreshAdminStats()
                            _toastMessage.tryEmit("پیام صوتی تیکت با موفقیت ارسال شد.")
                        },
                        onFailure = { _toastMessage.tryEmit(it.localizedMessage ?: "خطا در ثبت پیام صوتی") }
                    )
                },
                onFailure = { _toastMessage.tryEmit(it.localizedMessage ?: "خطا در آپلود فایل صوتی") }
            )
        }
    }

    fun updateSupportTicketStatus(ticketId: String, status: String) =
        runMutation("وضعیت تیکت به‌روزرسانی شد.", onSuccess = { refreshAdminStats() }) {
            repository.community.updateTicketStatus(_portalSession.value, ticketId, status)
        }

    fun updateSupportTicket(
        ticketId: String,
        status: String? = null,
        priority: String? = null,
        category: String? = null,
        subject: String? = null
    ) = runMutation("تغییرات تیکت با موفقیت ذخیره شد.", onSuccess = { refreshAdminStats() }) {
        repository.community.updateSupportTicket(
            session = _portalSession.value,
            ticketId = ticketId,
            status = status,
            priority = priority,
            category = category,
            subject = subject
        )
    }

    fun deleteSupportTicket(
        ticketId: String,
        onSuccess: () -> Unit = {},
        onComplete: (Boolean) -> Unit = {}
    ) {
        val cleanId = ticketId.trim()
        if (cleanId.isEmpty() || cleanId in _deletingTicketIds.value) return
        viewModelScope.launch {
            _deletingTicketIds.value = _deletingTicketIds.value + cleanId
            val res = repository.community.deleteSupportTicket(_portalSession.value, cleanId)
            _deletingTicketIds.value = _deletingTicketIds.value - cleanId
            res.fold(
                onSuccess = { msg ->
                    refreshAdminStats()
                    _toastMessage.tryEmit(msg.ifBlank { "تیکت با موفقیت حذف شد." })
                    onSuccess()
                    onComplete(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در حذف تیکت.")
                    onComplete(false)
                }
            )
        }
    }

    fun sendNotification(
        title: String,
        body: String,
        category: String = "ANNOUNCEMENT",
        routeKey: String = "HOME",
        targetUserId: String = "",
        targetRole: String = "",
        targetOrganizationId: String = "",
        audienceMode: String = "ALL",
        targetUserIds: List<String> = emptyList(),
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = "",
        targetSummary: String = "",
        imageUrl: String = "",
        status: String = "PUBLISHED",
        scheduledAt: String = "",
        targetVersionCode: Int = 0,
        targetVersionName: String = "",
        downloadUrl: String = "",
        actionLabel: String = ""
    ) = runMutation(
        if (status.equals("DRAFT", ignoreCase = true)) "پیش‌نویس اعلان ذخیره شد."
        else if (status.equals("SCHEDULED", ignoreCase = true)) "اعلان برای ارسال زمان‌بندی شد."
        else "اعلان جدید با موفقیت منتشر و ارسال شد.",
        onSuccess = { refreshNotificationDeliveryHistory() }
    ) {
        repository.community.sendNotification(
            session = _portalSession.value,
            title = title,
            body = body,
            category = category,
            routeKey = routeKey,
            targetUserId = targetUserId,
            targetRole = targetRole,
            targetOrganizationId = targetOrganizationId,
            audienceMode = audienceMode,
            targetUserIds = targetUserIds,
            targetSectionType = targetSectionType,
            targetSectionId = targetSectionId,
            targetMembershipStatus = targetMembershipStatus,
            targetSummary = targetSummary,
            imageUrl = imageUrl,
            status = status,
            scheduledAt = scheduledAt,
            dedupKey = "adm_${System.currentTimeMillis() / 3000}_${title.hashCode()}_${targetVersionCode}",
            targetVersionCode = targetVersionCode,
            targetVersionName = targetVersionName,
            downloadUrl = downloadUrl,
            actionLabel = actionLabel
        )
    }

    fun updateNotification(
        notificationId: String,
        title: String,
        body: String,
        category: String = "ANNOUNCEMENT",
        routeKey: String = "HOME",
        targetUserId: String = "",
        targetRole: String = "",
        targetOrganizationId: String = "",
        audienceMode: String = "ALL",
        targetUserIds: List<String> = emptyList(),
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = "",
        targetSummary: String = "",
        imageUrl: String = "",
        status: String = "PUBLISHED",
        scheduledAt: String = "",
        targetVersionCode: Int = 0,
        targetVersionName: String = "",
        downloadUrl: String = "",
        actionLabel: String = ""
    ) = runMutation(
        "اعلان با موفقیت به‌روزرسانی شد.",
        onSuccess = { refreshNotificationDeliveryHistory() }
    ) {
        repository.community.updateNotification(
            session = _portalSession.value,
            notificationId = notificationId,
            title = title,
            body = body,
            category = category,
            routeKey = routeKey,
            targetUserId = targetUserId,
            targetRole = targetRole,
            targetOrganizationId = targetOrganizationId,
            audienceMode = audienceMode,
            targetUserIds = targetUserIds,
            targetSectionType = targetSectionType,
            targetSectionId = targetSectionId,
            targetMembershipStatus = targetMembershipStatus,
            targetSummary = targetSummary,
            imageUrl = imageUrl,
            status = status,
            scheduledAt = scheduledAt,
            targetVersionCode = targetVersionCode,
            targetVersionName = targetVersionName,
            downloadUrl = downloadUrl,
            actionLabel = actionLabel
        )
    }

    fun clearNotificationAudiencePreview() {
        _notificationAudiencePreview.value = null
    }

    fun requestNotificationAudiencePreview(
        audienceMode: String,
        targetUserId: String = "",
        targetUserIds: List<String> = emptyList(),
        targetRole: String = "",
        targetOrganizationId: String = "",
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = ""
    ) {
        viewModelScope.launch {
            repository.community.previewNotificationAudience(
                session = _portalSession.value,
                audienceMode = audienceMode,
                targetUserId = targetUserId,
                targetUserIds = targetUserIds,
                targetRole = targetRole,
                targetOrganizationId = targetOrganizationId,
                targetSectionType = targetSectionType,
                targetSectionId = targetSectionId,
                targetMembershipStatus = targetMembershipStatus
            ).onSuccess { preview ->
                _notificationAudiencePreview.value = preview
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "برآورد مخاطبان اعلان ناموفق بود.")
            }
        }
    }

    fun refreshNotificationDeliveryHistory(limit: Int = 50) {
        viewModelScope.launch {
            repository.community.listNotificationDeliveryHistory(_portalSession.value, limit)
                .onSuccess { logs -> _notificationDeliveryLogs.value = logs }
        }
    }

    fun deleteNotification(
        notificationId: String,
        onSuccess: () -> Unit = {},
        onComplete: (Boolean) -> Unit = {}
    ) {
        val cleanId = notificationId.trim()
        if (cleanId.isEmpty() || cleanId in _deletingNotificationIds.value) return
        viewModelScope.launch {
            _deletingNotificationIds.value = _deletingNotificationIds.value + cleanId
            val res = repository.community.deleteNotification(_portalSession.value, cleanId)
            _deletingNotificationIds.value = _deletingNotificationIds.value - cleanId
            res.fold(
                onSuccess = { msg ->
                    _toastMessage.tryEmit(msg.ifBlank { "اعلان با موفقیت حذف شد." })
                    onSuccess()
                    onComplete(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در حذف اعلان.")
                    onComplete(false)
                }
            )
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            preferencesRepository?.addReadNotificationIds(listOf(notificationId))
            repository.community.markNotificationRead(_portalSession.value, notificationId)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            val ids = notifications.value.map { it.id }
            preferencesRepository?.addReadNotificationIds(ids)
            repository.community.markAllNotificationsRead(_portalSession.value)
            _toastMessage.tryEmit("همه اعلان‌ها به‌عنوان خوانده‌شده ثبت شدند.")
        }
    }

    fun loadMoreNotifications() {
        viewModelScope.launch {
            val currentSize = notifications.value.size
            repository.community.loadMoreNotifications(_portalSession.value, offset = currentSize, limit = 30)
                .onSuccess { loaded ->
                    if (loaded < 30) _hasMoreNotifications.value = false
                }
        }
    }

    // --- BAND CATEGORIZATION & NEWS ---

    fun selectBandPath(path: BandSelectionPath) {
        _selectedBandPath.value = path
        preferencesRepository?.let { prefs ->
            viewModelScope.launch { prefs.setSelectedBandPathId(path.pathId) }
        }
    }

    fun toggleNewsLike(newsId: String) {
        val current = _likedNewsIds.value
        val alreadyLiked = newsId in current
        val updated = if (alreadyLiked) current - newsId else current + newsId
        _likedNewsIds.value = updated
        viewModelScope.launch {
            repository.community.toggleNewsLike(newsId, alreadyLiked)
            preferencesRepository?.setLikedNewsIds(updated)
        }
    }

    fun toggleNewsBookmark(newsId: String) {
        val current = _bookmarkedNewsIds.value
        val alreadySaved = newsId in current
        val updated = if (alreadySaved) current - newsId else current + newsId
        _bookmarkedNewsIds.value = updated
        preferencesRepository?.let { prefs ->
            viewModelScope.launch { prefs.setBookmarkedNewsIds(updated) }
        }
        _toastMessage.tryEmit(
            if (alreadySaved) "از فهرست نشان‌شده‌ها حذف شد." else "خبر در فهرست نشان‌شده‌ها ذخیره شد."
        )
    }

    fun addNewsComment(newsId: String, body: String) {
        viewModelScope.launch {
            repository.community.addNewsComment(_portalSession.value, newsId, body).fold(
                onSuccess = { _toastMessage.tryEmit("دیدگاه شما ثبت شد.") },
                onFailure = { _toastMessage.tryEmit(it.localizedMessage ?: "ثبت دیدگاه ناموفق بود.") }
            )
        }
    }

    fun saveNewsPost(post: NewsPost) =
        runMutation("خبر / اطلاعیه ذخیره شد.") {
            repository.community.saveNewsPost(_portalSession.value, post)
        }

    fun deleteNewsPost(id: String) =
        runMutation("خبر حذف شد.") {
            repository.community.deleteNewsPost(_portalSession.value, id)
        }

    // --- INTERNAL BANNERS ---

    fun saveInternalBanner(banner: InternalBanner) =
        runMutation("بنر اطلاع‌رسانی داخلی ذخیره شد.") {
            repository.community.saveInternalBanner(_portalSession.value, banner)
        }

    fun deleteInternalBanner(id: String) =
        runMutation("بنر اطلاع‌رسانی حذف شد.") {
            repository.community.deleteInternalBanner(_portalSession.value, id)
        }

    // --- BARG RIZAN MONTHLY SHOWCASE, REACTIONS & CHALLENGERS ---

    fun toggleBargRizanLike(entryId: String) {
        val current = _likedBargRizanIds.value
        val alreadyLiked = entryId in current
        _likedBargRizanIds.value = if (alreadyLiked) current - entryId else current + entryId
        repository.community.toggleBargRizanLike(entryId, alreadyLiked)
    }

    fun toggleBargRizanEmoji(entryId: String, emojiSymbol: String) {
        val currentMap = _bargRizanUserReactions.value.toMutableMap()
        val existingSet = currentMap[entryId].orEmpty()
        val alreadyActive = emojiSymbol in existingSet
        currentMap[entryId] = if (alreadyActive) existingSet - emojiSymbol else existingSet + emojiSymbol
        _bargRizanUserReactions.value = currentMap
        repository.community.toggleBargRizanEmoji(entryId, emojiSymbol, alreadyActive)
    }

    fun addBargRizanComment(entryId: String, body: String) {
        viewModelScope.launch {
            repository.community.addBargRizanComment(_portalSession.value, entryId, body).fold(
                onSuccess = { _toastMessage.tryEmit("دیدگاه شما در برگ‌ریزان ثبت شد.") },
                onFailure = { _toastMessage.tryEmit(it.localizedMessage ?: "ثبت دیدگاه ناموفق بود.") }
            )
        }
    }

    fun submitBargRizanChallenger(
        performerName: String,
        title: String,
        intro: String,
        organizationTitle: String,
        genreOrInstrument: String,
        videoUrl: String = "",
        challengerNote: String = ""
    ) {
        viewModelScope.launch {
            repository.community.submitBargRizanChallenger(
                _portalSession.value, performerName, title, intro, organizationTitle, genreOrInstrument, videoUrl, challengerNote
            ).fold(
                onSuccess = { _toastMessage.tryEmit("اثر شما برای رقابت ماهانه برگ‌ریزان ثبت شد و پس از بررسی نمایش داده می‌شود.") },
                onFailure = { _toastMessage.tryEmit(it.localizedMessage ?: "خطا در ارسال اثر برگ‌ریزان") }
            )
        }
    }

    fun approveAndReplaceBargRizanWinner(challengerId: String, replaceEntryId: String? = null) =
        runMutation("برگزیده ماه برگ‌ریزان تأیید و جایگزین شد.") {
            repository.community.approveAndReplaceBargRizanWinner(_portalSession.value, challengerId, replaceEntryId)
        }

    fun saveBtmoShowcaseConfig(config: BtmoShowcaseConfig) =
        runMutation("محتوای بخش آشنایی با BTMO ذخیره شد.") {
            repository.community.saveBtmoShowcaseConfig(_portalSession.value, config)
        }

    fun saveCardThemeConfig(config: com.example.ui.theme.MokCardThemeConfig) {
        val session = _portalSession.value
        if (!session.isAdminSession || (session.role != UserRole.OWNER && session.role != UserRole.ADMIN)) {
            _toastMessage.tryEmit("فقط مالک یا مدیر ارشد مجاز به تغییر رنگ‌بندی کادرها است.")
            return
        }
        val stamped = config.copy(
            updatedAtEpochMs = maxOf(config.updatedAtEpochMs, System.currentTimeMillis()),
            updatedBy = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        )
        // Apply immediately so the UI updates with zero latency even before remote sync finishes
        repository.community.applyLocalCardThemeConfig(stamped)
        viewModelScope.launch {
            preferencesRepository?.saveCardThemeConfig(stamped)
            repository.community.saveCardThemeConfig(session, stamped).fold(
                onSuccess = {
                    _toastMessage.tryEmit("تنظیمات رنگ کادرها و پالت‌ها ذخیره و اعمال شد.")
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ذخیره تنظیمات رنگ")
                }
            )
        }
    }

    fun resetCardThemeConfig() {
        val session = _portalSession.value
        if (!session.isAdminSession || (session.role != UserRole.OWNER && session.role != UserRole.ADMIN)) {
            _toastMessage.tryEmit("فقط مالک یا مدیر ارشد مجاز به بازنشانی رنگ‌بندی است.")
            return
        }
        saveCardThemeConfig(
            com.example.ui.theme.MokCardThemeConfig(
                updatedAtEpochMs = System.currentTimeMillis(),
                updatedBy = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
            )
        )
    }

    fun canManageCms(): Boolean {
        val session = _portalSession.value
        return session.isAdminSession && !session.isRevoked && !session.mustChangePassword && (
            session.role == UserRole.OWNER ||
                session.role == UserRole.ADMIN ||
                session.role.isOrgManager ||
                session.hasPermission("PAGES") ||
                session.hasPermission("CHAIRS") ||
                session.hasPermission("EVENTS") ||
                session.hasPermission("NEWS") ||
                session.hasPermission("STORES") ||
                session.hasPermission("BTMO") ||
                session.hasPermission("MEDIA") ||
                session.hasPermission("SPACES")
            )
    }

    fun canManageCmsScope(
        moduleId: String,
        sectionId: String,
        subsectionId: String,
        elementId: String
    ): Boolean {
        val session = _portalSession.value
        if (!session.isAdminSession || session.isRevoked || session.mustChangePassword) return false
        val lockedOrg = session.managedOrganizationId.trim().lowercase()
        if (session.role == UserRole.OWNER) return true
        if (session.role == UserRole.ADMIN && lockedOrg.isBlank()) return true
        if (session.hasPermission("PAGES") && lockedOrg.isBlank()) return true

        val mod = moduleId.lowercase()
        val sec = sectionId.lowercase()
        val sub = subsectionId.lowercase()
        val el = elementId.lowercase()
        if (session.role.isOrgManager || lockedOrg.isNotBlank()) {
            return lockedOrg.isNotBlank() && (
                (sec == "orgs" && (sub == lockedOrg || el == "org_card_$lockedOrg" || el.contains(lockedOrg))) ||
                    sub == lockedOrg
                )
        }
        return when {
            sec == "events" -> session.hasPermission("EVENTS") ||
                (sub == "free-thinking-chairs" && session.hasPermission("CHAIRS")) ||
                (sub == "oun-ba-man" && session.hasPermission("OUN_BA_MAN")) ||
                (sub == "music-clinic" && session.hasPermission("CLINIC"))
            mod == "btmo" || sec == "btmo" -> session.hasPermission("BTMO")
            sec == "news" -> session.hasPermission("NEWS")
            sec == "stores" -> session.hasPermission("STORES")
            sec == "barg-rizan" -> session.hasPermission("MEDIA")
            sec == "spaces" -> session.hasPermission("SPACES")
            else -> false
        }
    }

    fun saveCmsElementServer(
        target: com.example.ui.cms.MokCmsEditableTarget,
        fieldValues: Map<String, String>,
        isHidden: Boolean?,
        restoreAll: Boolean = false,
        explicitRestoreKeys: Set<String> = emptySet(),
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageCmsScope(target.scope.moduleId, target.scope.sectionId, target.scope.subsectionId, target.componentId)) {
            val err = SecurityException("حساب شما مجوز ویرایش این بخش را ندارد.")
            _toastMessage.tryEmit(err.message ?: "دسترسی غیرمجاز")
            onDone(Result.failure(err))
            return
        }
        if (isHidden == true && target.isProtected) {
            val err = IllegalArgumentException("این جزء جزو اجزای سیستمی محافظت‌شده است و قابل مخفی‌سازی نیست.")
            _toastMessage.tryEmit(err.message ?: "عملیات غیرمجاز")
            onDone(Result.failure(err))
            return
        }
        val token = session.token
        if (token.isBlank()) {
            val err = IllegalStateException("نشست مدیریتی معتبر یافت نشد.")
            onDone(Result.failure(err))
            return
        }
        val activeLoc = cmsLocale.value
        val actorLabel = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        viewModelScope.launch {
            com.example.auth.MokCmsApiClient.patchElement(
                token = token,
                target = target,
                fieldValues = fieldValues,
                isHidden = isHidden,
                restoreAllForComponent = restoreAll,
                explicitRestoreKeys = explicitRestoreKeys,
                locale = activeLoc
            ).fold(
                onSuccess = { res ->
                    if (!res.saved) {
                        val err = IllegalStateException("سرور ذخیره تغییرات را تأیید نکرد.")
                        _toastMessage.tryEmit(err.message ?: "خطا در ذخیره")
                        onDone(Result.failure(err))
                        return@fold
                    }
                    val updatedCfg = repository.community.cmsStore.applyServerConfirmedElement(
                        serverConfig = res.cmsConfig,
                        componentId = target.componentId,
                        fieldValues = fieldValues,
                        explicitRestoreKeys = explicitRestoreKeys,
                        isHidden = isHidden,
                        restoreAll = restoreAll,
                        allComponentKeys = target.fields.map { it.textKey },
                        updatedBy = res.updatedBy.ifBlank { actorLabel },
                        locale = activeLoc
                    )
                    // Cancel any stale pre-POST public texts fetch immediately.
                    cmsFetchJobsByLocale.remove(activeLoc)?.cancel()
                    preferencesRepository?.saveCmsConfig(updatedCfg, activeLoc)
                    invalidateVideoCmsMetadataCache()
                    refreshGlobalCmsTexts(
                        locale = activeLoc,
                        force = true,
                        savedKeyHint = target.fields.firstOrNull()?.textKey ?: target.componentId
                    )
                    _toastMessage.tryEmit(
                        if (restoreAll) "متن و وضعیت نمایش «${target.titleFa}» به پیش‌فرض بازگردانده شد."
                        else "تغییرات «${target.titleFa}» روی سرور ذخیره و همگام‌سازی شد."
                    )
                    onDone(Result.success(Unit))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ذخیره محتوا روی سرور")
                    onDone(Result.failure(err))
                }
            )
        }
    }

    fun fetchCmsAuditLogs(
        elementId: String = "",
        sectionId: String = "",
        limit: Int = 80,
        onResult: (Result<List<com.example.ui.cms.MokCmsAuditLogEntry>>) -> Unit
    ) {
        val session = _portalSession.value
        if (!canManageCms() || session.token.isBlank()) {
            onResult(Result.failure(SecurityException("دسترسی به تاریخچه تغییرات مجاز نیست.")))
            return
        }
        viewModelScope.launch {
            val res = com.example.auth.MokCmsApiClient.fetchAuditLogs(
                token = session.token,
                elementId = elementId,
                sectionId = sectionId,
                limit = limit
            )
            onResult(res)
        }
    }

    fun refreshGlobalCmsTexts(
        locale: String = cmsLocale.value,
        force: Boolean = false,
        savedKeyHint: String? = null
    ) {
        val loc = com.example.ui.cms.MokCmsKeyNormalizer.normalizeLocale(locale)
        val store = repository.community.cmsStore
        val nowMs = System.currentTimeMillis()
        if (!force) {
            val lastFetch = store.lastSuccessfulFetchAtMs(loc)
            if (lastFetch > 0L && (nowMs - lastFetch) < 5_000L) {
                return
            }
            val existing = cmsFetchJobsByLocale[loc]
            if (existing != null && existing.isActive) {
                return
            }
        }
        if (force) {
            cmsFetchJobsByLocale.remove(loc)?.cancel()
        }
        val expectedGen = store.nextGeneration(loc)
        com.example.ui.cms.MokCmsSyncDiagnostics.logBeforeGet(
            locale = loc,
            seq = expectedGen,
            generation = store.currentGeneration(loc)
        )
        val job = viewModelScope.launch {
            store.markSyncStarted(loc)
            com.example.auth.MokCmsApiClient.fetchPublicTextsDetailed(locale = loc).fold(
                onSuccess = { remote ->
                    val updated = store.applyAuthoritativePublicTexts(
                        locale = remote.locale,
                        remoteTexts = remote.texts,
                        serverUpdatedAtMs = remote.updatedAtEpochMs,
                        serverUpdatedBy = remote.updatedBy,
                        expectedGeneration = expectedGen,
                        loggedKeyHint = savedKeyHint
                    )
                    if (updated != null) {
                        preferencesRepository?.saveCmsConfig(updated, remote.locale)
                    }
                },
                onFailure = { err ->
                    store.markSyncFailed(
                        locale = loc,
                        errorMessage = err.localizedMessage ?: "خطا در همگام‌سازی متون با سرور",
                        lastSavedOnServerKey = savedKeyHint
                    )
                }
            )
        }
        cmsFetchJobsByLocale[loc] = job
    }

    fun retryCmsSync() {
        refreshGlobalCmsTexts(locale = cmsLocale.value, force = true)
    }

    fun switchCmsLocale(newLocale: String) {
        val loc = com.example.ui.cms.MokCmsKeyNormalizer.normalizeLocale(newLocale)
        val store = repository.community.cmsStore
        store.setLocale(loc)
        val hydrationGen = store.currentGeneration(loc)
        viewModelScope.launch {
            preferencesRepository?.observeCmsConfigJson(loc)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { raw ->
                com.example.ui.cms.MokCmsConfig.fromRawJson(raw)?.let { cached ->
                    store.applySeededCacheIfFresh(cached, locale = loc, expectedGeneration = hydrationGen)
                }
            }
            refreshGlobalCmsTexts(locale = loc, force = true)
        }
    }

    fun rollbackCmsTextServer(
        contentKey: String,
        locale: String = cmsLocale.value,
        onDone: (Result<Unit>) -> Unit = {}
    ) {
        val session = _portalSession.value
        val token = session.token
        if (!canManageCms() || token.isBlank()) {
            val err = SecurityException("برای بازگردانی متن باید با حساب مدیر وارد شوید.")
            _toastMessage.tryEmit(err.message ?: "دسترسی غیرمجاز")
            onDone(Result.failure(err))
            return
        }
        val loc = com.example.ui.cms.MokCmsKeyNormalizer.normalizeLocale(locale)
        val actorLabel = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        viewModelScope.launch {
            com.example.auth.MokCmsApiClient.rollbackTextDetailed(
                token = token,
                contentKey = contentKey,
                locale = loc
            ).fold(
                onSuccess = { res ->
                    val store = repository.community.cmsStore
                    val updatedCfg = when {
                        res.cmsConfig != null -> store.applyServerConfig(res.cmsConfig, locale = loc)
                        res.restoredValue != null -> store.applySavedElementFallback(
                            componentId = res.contentKey,
                            fieldValues = mapOf(res.contentKey to res.restoredValue),
                            updatedBy = res.updatedBy.ifBlank { actorLabel },
                            locale = loc
                        )
                        else -> store.invalidateKey(
                            contentKey = res.contentKey,
                            locale = loc,
                            updatedBy = res.updatedBy.ifBlank { actorLabel }
                        )
                    }
                    preferencesRepository?.saveCmsConfig(updatedCfg, loc)
                    invalidateVideoCmsMetadataCache()
                    refreshGlobalCmsTexts(
                        locale = loc,
                        force = true,
                        savedKeyHint = res.contentKey
                    )
                    _toastMessage.tryEmit("متن به نسخه قبلی بازگردانده شد.")
                    onDone(Result.success(Unit))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در بازگردانی نسخه قبلی متن")
                    onDone(Result.failure(err))
                }
            )
        }
    }

    fun saveCmsConfig(
        config: com.example.ui.cms.MokCmsConfig,
        successToast: String = "تغییرات متن و وضعیت نمایش با موفقیت ذخیره و اعمال شد."
    ) {
        val session = _portalSession.value
        if (!canManageCms()) {
            _toastMessage.tryEmit("فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به ویرایش CMS است.")
            return
        }
        val actorLabel = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val activeLoc = com.example.ui.cms.MokCmsKeyNormalizer.normalizeLocale(config.locale)
        val stamped = config.copy(
            locale = activeLoc,
            visibilityOverrides = config.visibilityOverrides.filterKeys { !config.isProtectedComponent(it) },
            updatedAtEpochMs = maxOf(config.updatedAtEpochMs, System.currentTimeMillis()),
            updatedBy = actorLabel
        )
        repository.community.cmsStore.applyServerConfig(stamped, locale = activeLoc)
        viewModelScope.launch {
            preferencesRepository?.saveCmsConfig(stamped, activeLoc)
            repository.community.saveCmsConfig(session, stamped).fold(
                onSuccess = {
                    invalidateVideoCmsMetadataCache()
                    refreshGlobalCmsTexts(locale = activeLoc, force = true)
                    if (successToast.isNotBlank()) _toastMessage.tryEmit(successToast)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ذخیره تنظیمات CMS")
                }
            )
        }
    }

    fun canManageSmartTrebleClef(session: PortalAuthSession = _portalSession.value): Boolean {
        return session.isAdminSession && !session.isRevoked && !session.mustChangePassword && (
            session.role == UserRole.OWNER ||
                session.role == UserRole.ADMIN ||
                session.hasPermission("PAGES")
            )
    }

    fun saveSmartTrebleClefConfig(
        enabled: Boolean,
        targetKey: String,
        announcementText: String = "",
        onResult: (Result<SmartTrebleClefConfig>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageSmartTrebleClef(session)) {
            val err = SecurityException("فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به کنترل کلید سل هوشمند است.")
            _toastMessage.tryEmit(err.message ?: "دسترسی غیرمجاز")
            onResult(Result.failure(err))
            return
        }
        val actorLabel = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val nowMs = ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val stamped = SmartTrebleClefConfig(
            enabled = enabled,
            targetKey = targetKey,
            announcementText = announcementText,
            updatedAtEpochMs = maxOf(smartTrebleClefConfig.value.updatedAtEpochMs + 1L, nowMs),
            updatedBy = actorLabel
        ).sanitized()
        viewModelScope.launch {
            repository.community.saveSmartTrebleClefConfig(session, stamped).fold(
                onSuccess = { saved ->
                    preferencesRepository?.saveSmartTrebleClefConfig(saved)
                    val destTitle = saved.resolvedDestination()?.titleFa
                    val msg = if (saved.enabled) {
                        if (destTitle != null) "کلید سل هوشمند فعال شد (مقصد: $destTitle)."
                        else "کلید سل هوشمند فعال شد."
                    } else {
                        "کلید سل هوشمند غیرفعال شد و برای کاربران عادی مخفی است."
                    }
                    _toastMessage.tryEmit(msg)
                    onResult(Result.success(saved))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ذخیره وضعیت کلید سل هوشمند")
                    onResult(Result.failure(err))
                }
            )
        }
    }

    fun canManageAppUpdates(session: PortalAuthSession = _portalSession.value): Boolean {
        return session.isAdminSession &&
            !session.mustChangePassword &&
            !session.isRevoked &&
            (
                session.role == UserRole.OWNER ||
                    session.role == UserRole.ADMIN ||
                    session.hasPermission("APP_UPDATES") ||
                    session.hasPermission("PAGES")
                )
    }

    private fun resolveUpdateDeviceId(): String {
        val ctx = appContext ?: return "mok_device_${BuildConfig.VERSION_CODE}"
        val androidId = runCatching {
            android.provider.Settings.Secure.getString(
                ctx.contentResolver,
                android.provider.Settings.Secure.ANDROID_ID
            )
        }.getOrNull().orEmpty().trim()
        return androidId.ifBlank { "mok_device_${BuildConfig.VERSION_CODE}" }
    }

    fun reportAppUpdateTelemetry(
        eventType: String,
        targetVersionCode: Int = appUpdateConfig.value.latestVersionCode,
        targetVersionName: String = appUpdateConfig.value.latestVersionName,
        errorMessage: String = ""
    ) {
        if (!AdminAuthClient.isConfigured()) return
        viewModelScope.launch {
            AdminAuthClient.reportAppUpdateTelemetry(
                eventType = eventType,
                deviceId = resolveUpdateDeviceId(),
                targetVersionCode = targetVersionCode,
                targetVersionName = targetVersionName,
                installedVersionCode = BuildConfig.VERSION_CODE,
                installedVersionName = BuildConfig.VERSION_NAME,
                errorMessage = errorMessage
            )
        }
    }

    fun refreshAppUpdateCenter(silent: Boolean = false) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) return
        if (!AdminAuthClient.isConfigured()) return
        viewModelScope.launch {
            if (!silent) _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.fetchAppUpdateCenter(token = session.token).fold(
                    onSuccess = { center ->
                        _appUpdateCenterState.value = center
                        preferencesRepository?.saveAppUpdateConfig(center.published)
                        _appUpdateServerVerified.value = true
                    },
                    onFailure = { err ->
                        if (!silent) {
                            _toastMessage.tryEmit(err.localizedMessage ?: "خطا در دریافت وضعیت مرکز به‌روزرسانی")
                        }
                    }
                )
            } finally {
                if (!silent) _appUpdateCenterBusy.value = false
            }
        }
    }

    fun saveAppUpdateDraft(
        draft: com.example.data.model.UpdateDraftConfig,
        onResult: (Result<com.example.data.model.AppUpdateCenterState>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) {
            val err = SecurityException("فقط مالک یا مدیر دارای مجوز به‌روزرسانی مجاز به ذخیره پیش‌نویس است.")
            _toastMessage.tryEmit(err.message ?: "دسترسی غیرمجاز")
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.saveAppUpdateDraft(session.token, draft).fold(
                    onSuccess = { center ->
                        _appUpdateCenterState.value = center
                        _toastMessage.tryEmit("پیش‌نویس بدون تأثیر روی کاربران ذخیره شد.")
                        onResult(Result.success(center))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ذخیره پیش‌نویس")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _appUpdateCenterBusy.value = false
            }
        }
    }

    fun publishAppUpdateConfig(
        config: com.example.data.model.UpdateDraftConfig,
        confirmRollback: Boolean = false,
        onResult: (Result<com.example.data.model.AppUpdateCenterState>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) {
            val err = SecurityException("دسترسی برای انتشار تنظیمات به‌روزرسانی وجود ندارد.")
            _toastMessage.tryEmit(err.message ?: "دسترسی غیرمجاز")
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.publishAppUpdateConfig(session.token, config, confirmRollback).fold(
                    onSuccess = { center ->
                        _appUpdateCenterState.value = center
                        preferencesRepository?.saveAppUpdateConfig(center.published)
                        _appUpdateServerVerified.value = true
                        _toastMessage.tryEmit("تنظیمات و محتوای صفحه به‌روزرسانی منتشر شد (انتشار برای کاربران شروع نشده).")
                        onResult(Result.success(center))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در انتشار تنظیمات")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _appUpdateCenterBusy.value = false
            }
        }
    }

    fun startAppUpdateRollout(
        confirmStart: Boolean,
        confirmRollback: Boolean = false,
        scheduleMode: String = "IMMEDIATE",
        scheduledAtEpochMs: Long = 0L,
        draftBeforeStart: com.example.data.model.UpdateDraftConfig? = null,
        onResult: (Result<com.example.data.model.AppUpdateCenterState>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) {
            val err = SecurityException("دسترسی برای شروع به‌روزرسانی برنامه وجود ندارد.")
            _toastMessage.tryEmit(err.message ?: "دسترسی غیرمجاز")
            onResult(Result.failure(err))
            return
        }
        if (!confirmStart) {
            onResult(Result.failure(IllegalStateException("تأیید نهایی مدیر الزامی است.")))
            return
        }
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            try {
                if (draftBeforeStart != null) {
                    val savedDraft = AdminAuthClient.saveAppUpdateDraft(session.token, draftBeforeStart)
                    if (savedDraft.isFailure) {
                        val err = savedDraft.exceptionOrNull() ?: IllegalStateException("خطا در آماده‌سازی پیش‌نویس")
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در آماده‌سازی")
                        onResult(Result.failure(err))
                        return@launch
                    }
                }
                AdminAuthClient.startAppUpdateRollout(
                    token = session.token,
                    confirmStart = true,
                    confirmRollback = confirmRollback,
                    scheduleMode = scheduleMode,
                    scheduledAtEpochMs = scheduledAtEpochMs,
                    fromDraft = true
                ).fold(
                    onSuccess = { center ->
                        _appUpdateCenterState.value = center
                        preferencesRepository?.saveAppUpdateConfig(center.published)
                        _appUpdateServerVerified.value = true
                        val msg = if (center.lifecycleState == com.example.data.model.AppUpdateLifecycleState.SCHEDULED) {
                            "به‌روزرسانی برنامه با موفقیت زمان‌بندی شد."
                        } else {
                            "فرآیند به‌روزرسانی برنامه برای کاربران فعال شد."
                        }
                        _toastMessage.tryEmit(msg)
                        onResult(Result.success(center))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در شروع به‌روزرسانی برنامه")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _appUpdateCenterBusy.value = false
            }
        }
    }

    fun pauseAppUpdateRollout(
        onResult: (Result<com.example.data.model.AppUpdateCenterState>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) return
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.pauseAppUpdateRollout(session.token).fold(
                    onSuccess = { center ->
                        _appUpdateCenterState.value = center
                        preferencesRepository?.saveAppUpdateConfig(center.published)
                        _toastMessage.tryEmit("نمایش به‌روزرسانی برای کاربران جدید موقتاً متوقف شد.")
                        onResult(Result.success(center))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در توقف موقت")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _appUpdateCenterBusy.value = false
            }
        }
    }

    fun cancelAppUpdateRollout(
        restoreNormal: Boolean = true,
        onResult: (Result<com.example.data.model.AppUpdateCenterState>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) return
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.cancelAppUpdateRollout(session.token, restoreNormal).fold(
                    onSuccess = { center ->
                        _appUpdateCenterState.value = center
                        preferencesRepository?.saveAppUpdateConfig(center.published)
                        _toastMessage.tryEmit(
                            if (restoreNormal) "برنامه به حالت عادی بازگردانده شد."
                            else "فرآیند به‌روزرسانی لغو شد."
                        )
                        onResult(Result.success(center))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در لغو به‌روزرسانی")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _appUpdateCenterBusy.value = false
            }
        }
    }

    fun rollbackAppUpdateVersion(
        versionCode: Int,
        versionName: String,
        confirmRollback: Boolean,
        onResult: (Result<com.example.data.model.AppUpdateCenterState>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) return
        if (!confirmRollback) return
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.rollbackAppUpdateVersion(session.token, versionCode, versionName, true).fold(
                    onSuccess = { center ->
                        _appUpdateCenterState.value = center
                        preferencesRepository?.saveAppUpdateConfig(center.published)
                        _toastMessage.tryEmit("بازگشت به نسخه قبلی با موفقیت انجام شد.")
                        onResult(Result.success(center))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در بازگشت نسخه")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _appUpdateCenterBusy.value = false
            }
        }
    }

    // === Central MOK Release Repository Actions ===

    fun refreshReleaseRepository(silent: Boolean = false) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) return
        viewModelScope.launch {
            if (!silent) _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.fetchReleaseRepository(session.token).fold(
                    onSuccess = { repo ->
                        _releaseRepositoryState.value = repo
                        if (repo.activeRelease != null) _latestReleaseManifest.value = repo.activeRelease
                    },
                    onFailure = { err ->
                        if (!silent) _toastMessage.tryEmit(err.localizedMessage ?: "خطا در دریافت وضعیت مخزن نسخه‌های سرور")
                    }
                )
            } finally {
                if (!silent) _appUpdateCenterBusy.value = false
            }
        }
    }

    fun uploadReleasePackage(
        fileName: String,
        bytes: ByteArray,
        versionCode: Int,
        versionName: String,
        minSupportedVersionCode: Int,
        updateMode: String,
        releaseNotes: String,
        expectedSha256: String,
        onResult: (Result<com.example.data.model.AppReleaseManifest>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) return
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            _releaseUploadProgress.value = 0.02f
            try {
                AdminAuthClient.uploadReleasePackageChunked(
                    token = session.token,
                    fileName = fileName,
                    bytes = bytes,
                    versionCode = versionCode,
                    versionName = versionName,
                    minSupportedVersionCode = minSupportedVersionCode,
                    updateMode = updateMode,
                    releaseNotes = releaseNotes,
                    expectedSha256 = expectedSha256,
                    onProgress = { _releaseUploadProgress.value = it }
                ).fold(
                    onSuccess = { (manifest, repo) ->
                        _releaseRepositoryState.value = repo
                        _toastMessage.tryEmit("فایل نسخه ${manifest.versionName.ifBlank { manifest.versionCode.toString() }} در فضای انتظار (staging) ذخیره شد و هنوز برای کاربران فعال نیست.")
                        onResult(Result.success(manifest))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "بارگذاری فایل نسخه ناموفق بود.")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _releaseUploadProgress.value = 0f
                _appUpdateCenterBusy.value = false
            }
        }
    }

    fun verifyStagedRelease(
        releaseId: String,
        onResult: (Result<com.example.data.model.AppReleaseManifest>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) return
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.verifyStagedRelease(session.token, releaseId).fold(
                    onSuccess = { (manifest, repo) ->
                        _releaseRepositoryState.value = repo
                        _toastMessage.tryEmit(
                            if (manifest.integrityVerified) "صحت و امضای SHA-256 فایل تأیید شد."
                            else "فایل نسخه نامعتبر یا آسیب‌دیده است."
                        )
                        onResult(Result.success(manifest))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در بررسی صحت فایل")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _appUpdateCenterBusy.value = false
            }
        }
    }

    fun promoteCentralRelease(
        releaseId: String,
        confirmPublish: Boolean,
        confirmRollback: Boolean,
        updateMode: String,
        minSupportedVersionCode: Int,
        releaseNotes: String,
        scheduleMode: String = "IMMEDIATE",
        scheduledAtEpochMs: Long = 0L,
        onResult: (Result<com.example.data.model.AppReleaseManifest>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank() || !confirmPublish) return
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.promoteCentralRelease(
                    token = session.token,
                    releaseId = releaseId,
                    confirmPublish = true,
                    confirmRollback = confirmRollback,
                    updateMode = updateMode,
                    minSupportedVersionCode = minSupportedVersionCode,
                    releaseNotes = releaseNotes,
                    scheduleMode = scheduleMode,
                    scheduledAtEpochMs = scheduledAtEpochMs
                ).fold(
                    onSuccess = { (manifest, center, repo) ->
                        _releaseRepositoryState.value = repo
                        _latestReleaseManifest.value = manifest
                        if (center != null) {
                            _appUpdateCenterState.value = center
                            repository.community.applyLocalAppUpdateConfig(center.published)
                            preferencesRepository?.saveAppUpdateConfig(center.published)
                        }
                        _toastMessage.tryEmit("نسخه ${manifest.versionName.ifBlank { manifest.versionCode.toString() }} به‌صورت رسمی از مخزن مرکزی سرور منتشر شد.")
                        onResult(Result.success(manifest))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در انتشار رسمی نسخه")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _appUpdateCenterBusy.value = false
            }
        }
    }

    fun rollbackCentralRelease(
        releaseId: String,
        confirmRollback: Boolean,
        onResult: (Result<com.example.data.model.AppReleaseManifest>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank() || !confirmRollback) return
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.rollbackCentralRelease(session.token, releaseId, true).fold(
                    onSuccess = { (manifest, center, repo) ->
                        _releaseRepositoryState.value = repo
                        _latestReleaseManifest.value = manifest
                        if (center != null) {
                            _appUpdateCenterState.value = center
                            repository.community.applyLocalAppUpdateConfig(center.published)
                            preferencesRepository?.saveAppUpdateConfig(center.published)
                        }
                        _toastMessage.tryEmit("بازگشت مخزن مرکزی به نسخه سالم ${manifest.versionName.ifBlank { manifest.versionCode.toString() }} انجام شد.")
                        onResult(Result.success(manifest))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "خطا در بازگشت به نسخه قبلی")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _appUpdateCenterBusy.value = false
            }
        }
    }

    fun deleteStagedRelease(
        releaseId: String,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session) || session.token.isBlank()) return
        viewModelScope.launch {
            _appUpdateCenterBusy.value = true
            try {
                AdminAuthClient.deleteStagedRelease(session.token, releaseId).fold(
                    onSuccess = { repo ->
                        _releaseRepositoryState.value = repo
                        _toastMessage.tryEmit("فایل نسخه در انتظار تأیید از سرور حذف شد.")
                        onResult(Result.success(Unit))
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "حذف فایل نسخه ناموفق بود.")
                        onResult(Result.failure(err))
                    }
                )
            } finally {
                _appUpdateCenterBusy.value = false
            }
        }
    }

    fun downloadAndVerifyReleaseUpdate(
        context: Context,
        downloadUrl: String,
        versionCode: Int,
        versionName: String
    ) {
        val manifest = _latestReleaseManifest.value?.takeIf {
            it.versionCode == versionCode || it.downloadUrl == downloadUrl
        }
        val targetUrl = manifest?.downloadUrl?.takeIf { it.isNotBlank() } ?: downloadUrl
        val targetFileName = manifest?.fileName?.takeIf { it.isNotBlank() }
            ?: "mok-${versionName.ifBlank { versionCode.toString() }}.apk"
        viewModelScope.launch {
            val result = com.example.util.AppReleaseDownloader.downloadAndVerify(
                context = context.applicationContext,
                rawUrl = targetUrl,
                fileName = targetFileName,
                expectedSizeBytes = manifest?.sizeBytes ?: 0L,
                expectedSha256 = manifest?.sha256.orEmpty(),
                onProgress = { progress ->
                    _releaseDownloadProgress.value = progress
                }
            )
            result.fold(
                onSuccess = {
                    reportAppUpdateTelemetry("CHECKSUM_VERIFIED", versionCode, versionName)
                    reportAppUpdateTelemetry("DOWNLOAD_COMPLETED", versionCode, versionName)
                },
                onFailure = { err ->
                    val ev = if (err is SecurityException) "CHECKSUM_FAILED" else "DOWNLOAD_FAILED"
                    reportAppUpdateTelemetry(ev, versionCode, versionName, err.localizedMessage.orEmpty())
                }
            )
        }
    }

    fun saveAppUpdateConfig(
        config: AppUpdateConfig,
        confirmRollback: Boolean = false,
        sendReleaseNotification: Boolean = false,
        onResult: (Result<AppUpdateConfig>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageAppUpdates(session)) {
            val err = SecurityException("فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به مدیریت به‌روزرسانی برنامه است.")
            _toastMessage.tryEmit(err.message ?: "دسترسی غیرمجاز")
            onResult(Result.failure(err))
            return
        }
        val clean = config.sanitized()
        if (clean.enabled && clean.latestVersionCode <= 0 && clean.latestVersionName.isBlank()) {
            val err = IllegalArgumentException("هنگام فعال‌سازی سیستم به‌روزرسانی، شماره نسخه جدید الزامی است.")
            _toastMessage.tryEmit(err.message ?: "خطای اعتبارسنجی")
            onResult(Result.failure(err))
            return
        }
        if (clean.downloadUrl.isNotBlank() && !com.example.util.UrlUtils.isSafeUpdateDownloadUrl(clean.downloadUrl)) {
            val err = IllegalArgumentException("نشانی دریافت نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی MOK مجاز است).")
            _toastMessage.tryEmit(err.message ?: "نشانی نامعتبر")
            onResult(Result.failure(err))
            return
        }
        val previous = appUpdateConfig.value
        if (clean.requiresRollbackApproval(previous) && !confirmRollback) {
            val err = IllegalStateException("بازگشت به نسخه قبلی یا کاهش حداقل نسخه مجاز بدون تأیید صریح مدیر امکان‌پذیر نیست.")
            _toastMessage.tryEmit(err.message ?: "نیاز به تأیید مدیر")
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            repository.community.saveAppUpdateConfig(
                session = session,
                config = clean,
                confirmRollback = confirmRollback
            ).fold(
                onSuccess = { saved ->
                    preferencesRepository?.saveAppUpdateConfig(saved)
                    _appUpdateServerVerified.value = true
                    if (sendReleaseNotification && saved.enabled) {
                        val verLabel = saved.latestVersionName.ifBlank { saved.latestVersionCode.toString() }
                        val notifTitle = if (saved.parsedMode == com.example.data.model.AppUpdateMode.FORCED) {
                            "به‌روزرسانی ضروری نسخه $verLabel منتشر شد"
                        } else {
                            "نسخه جدید $verLabel برنامه موک منتشر شد"
                        }
                        val notifBody = buildString {
                            if (saved.releaseNotes.isNotBlank()) {
                                append(saved.releaseNotes.take(360))
                            } else {
                                append("نسخه جدید $verLabel برنامه MOK هم‌اکنون در دسترس است.")
                            }
                            if (saved.releaseDateText.isNotBlank()) {
                                append("\nتاریخ انتشار: ${saved.releaseDateText}")
                            }
                        }
                        repository.community.sendNotification(
                            session = session,
                            title = notifTitle,
                            body = notifBody,
                            category = "APP_UPDATE",
                            routeKey = "APP_UPDATE",
                            audienceMode = "ALL",
                            status = "PUBLISHED",
                            dedupKey = "app_upd_${saved.latestVersionCode}_${saved.latestVersionName}_${System.currentTimeMillis() / 5000}",
                            targetVersionCode = saved.latestVersionCode,
                            targetVersionName = saved.latestVersionName,
                            downloadUrl = saved.downloadUrl,
                            actionLabel = saved.actionLabel.ifBlank { "دریافت نسخه جدید" }
                        )
                    }
                    val statusMsg = when {
                        !saved.enabled -> "سیستم بررسی به‌روزرسانی غیرفعال شد."
                        sendReleaseNotification -> "نسخه ${saved.latestVersionName} ذخیره و اعلان به‌روزرسانی برای کاربران ارسال شد."
                        else -> "تنظیمات به‌روزرسانی برنامه با موفقیت روی سرور ذخیره شد."
                    }
                    _toastMessage.tryEmit(statusMsg)
                    onResult(Result.success(saved))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ذخیره تنظیمات به‌روزرسانی برنامه")
                    onResult(Result.failure(err))
                }
            )
        }
    }

    fun canManageActiveEnsembles(session: PortalAuthSession = _portalSession.value): Boolean {
        return session.isAdminSession &&
            !session.mustChangePassword &&
            !session.isRevoked &&
            (
                session.role == UserRole.OWNER ||
                    session.role == UserRole.ADMIN ||
                    session.hasPermission("PAGES")
                )
    }

    fun saveActiveEnsemblesConfig(
        config: ActiveEnsemblesConfig,
        successToast: String = "تغییرات گروه‌نوازی‌های فعال ذخیره شد.",
        onResult: (Result<ActiveEnsemblesConfig>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageActiveEnsembles(session)) {
            val err = SecurityException("فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به مدیریت گروه‌نوازی‌های فعال است.")
            _toastMessage.tryEmit(err.message ?: "دسترسی غیرمجاز")
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            repository.community.saveActiveEnsemblesConfig(
                session = session,
                config = config
            ).fold(
                onSuccess = { saved ->
                    preferencesRepository?.saveActiveEnsemblesConfig(saved)
                    _toastMessage.tryEmit(successToast)
                    onResult(Result.success(saved))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ذخیره گروه‌نوازی‌های فعال")
                    onResult(Result.failure(err))
                }
            )
        }
    }

    fun upsertActiveEnsemble(
        item: ActiveEnsembleItem,
        onResult: (Result<ActiveEnsemblesConfig>) -> Unit = {}
    ) {
        val session = _portalSession.value
        val actor = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val nowMs = com.example.util.ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val updated = activeEnsemblesConfig.value.upsertItem(item = item, actor = actor, nowMs = nowMs)
        val isEdit = activeEnsemblesConfig.value.items.any { it.id == item.id }
        saveActiveEnsemblesConfig(
            config = updated,
            successToast = if (isEdit) "گزینه «${item.title.trim()}» ویرایش شد." else "گزینه «${item.title.trim()}» به گروه‌نوازی‌های فعال اضافه شد.",
            onResult = onResult
        )
    }

    fun deleteActiveEnsemble(
        itemId: String,
        onResult: (Result<ActiveEnsemblesConfig>) -> Unit = {}
    ) {
        val session = _portalSession.value
        val actor = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val nowMs = com.example.util.ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val updated = activeEnsemblesConfig.value.deleteItem(itemId = itemId, actor = actor, nowMs = nowMs)
        saveActiveEnsemblesConfig(
            config = updated,
            successToast = "گزینه از فهرست گروه‌نوازی‌های فعال حذف شد.",
            onResult = onResult
        )
    }

    fun toggleActiveEnsembleEnabled(
        itemId: String,
        onResult: (Result<ActiveEnsemblesConfig>) -> Unit = {}
    ) {
        val session = _portalSession.value
        val actor = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val nowMs = com.example.util.ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val updated = activeEnsemblesConfig.value.toggleItemEnabled(itemId = itemId, actor = actor, nowMs = nowMs)
        val nextEnabled = updated.items.firstOrNull { it.id == itemId }?.enabled ?: true
        saveActiveEnsemblesConfig(
            config = updated,
            successToast = if (nextEnabled) "گزینه فعال شد." else "گزینه غیرفعال شد.",
            onResult = onResult
        )
    }

    fun toggleActiveEnsembleAgeGroup(
        itemId: String,
        ageGroup: BandAgeGroup,
        onResult: (Result<ActiveEnsemblesConfig>) -> Unit = {}
    ) {
        val session = _portalSession.value
        val current = activeEnsemblesConfig.value.items.firstOrNull { it.id == itemId }
        if (current != null && ageGroup in current.normalizedEnabledAgeGroups && current.normalizedEnabledAgeGroups.size <= 1) {
            val err = IllegalArgumentException("حداقل یک رده سنی فعال باید برای این گزینه انتخاب شده باشد.")
            _toastMessage.tryEmit(err.message ?: "حداقل یک رده سنی الزامی است.")
            onResult(Result.failure(err))
            return
        }
        val actor = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val nowMs = com.example.util.ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val updated = activeEnsemblesConfig.value.toggleAgeGroup(
            itemId = itemId,
            ageGroup = ageGroup,
            actor = actor,
            nowMs = nowMs
        )
        saveActiveEnsemblesConfig(
            config = updated,
            successToast = "وضعیت رده سنی ${ageGroup.titleFa} به‌روزرسانی شد.",
            onResult = onResult
        )
    }

    fun moveActiveEnsembleOrder(
        itemId: String,
        delta: Int,
        onResult: (Result<ActiveEnsemblesConfig>) -> Unit = {}
    ) {
        val session = _portalSession.value
        val actor = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val nowMs = com.example.util.ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val updated = activeEnsemblesConfig.value.moveItem(itemId = itemId, delta = delta, actor = actor, nowMs = nowMs)
        saveActiveEnsemblesConfig(
            config = updated,
            successToast = "ترتیب نمایش گروه‌نوازی‌های فعال ذخیره شد.",
            onResult = onResult
        )
    }

    fun resetActiveEnsemblesToDefault(onResult: (Result<ActiveEnsemblesConfig>) -> Unit = {}) {
        val session = _portalSession.value
        val actor = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val nowMs = com.example.util.ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val defaults = ActiveEnsemblesConfig.defaultConfig().copy(
            updatedAtEpochMs = maxOf(activeEnsemblesConfig.value.updatedAtEpochMs + 1L, nowMs),
            updatedBy = actor.take(120)
        )
        saveActiveEnsemblesConfig(
            config = defaults,
            successToast = "گزینه‌های پیش‌فرض گروه‌نوازی‌های فعال بازگردانی شد.",
            onResult = onResult
        )
    }

    fun resetCmsConfig() {
        val session = _portalSession.value
        if (!canManageCms()) {
            _toastMessage.tryEmit("فقط مدیران مجاز می‌توانند تنظیمات CMS را بازنشانی کنند.")
            return
        }
        val actorLabel = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        saveCmsConfig(
            config = cmsConfig.value.restoreAll(updatedBy = actorLabel),
            successToast = "تمام متن‌ها و وضعیت نمایش اجزا به حالت پیش‌فرض MOK بازگردانده شدند."
        )
    }

    fun toggleCmsComponentVisibility(componentId: String, titleFa: String = "") {
        val current = cmsConfig.value
        val label = titleFa.ifBlank { componentId }
        val scope = com.example.ui.cms.MokCmsScopeResolver.resolve(componentId = componentId)
        if (!canManageCmsScope(scope.moduleId, scope.sectionId, scope.subsectionId, componentId)) {
            _toastMessage.tryEmit("حساب شما مجوز تغییر وضعیت نمایش «$label» را ندارد.")
            return
        }
        if (current.isProtectedComponent(componentId)) {
            _toastMessage.tryEmit("این بخش جزو اجزای سیستمی محافظت‌شده است و قابل مخفی‌سازی نیست.")
            return
        }
        val willHide = !current.isHidden(componentId)
        val target = com.example.ui.cms.MokCmsEditableTarget(
            componentId = componentId,
            titleFa = label,
            fields = emptyList(),
            supportsVisibility = true,
            isProtected = false,
            scope = scope
        )
        saveCmsElementServer(
            target = target,
            fieldValues = emptyMap(),
            isHidden = willHide,
            restoreAll = false
        )
    }

    fun saveBargRizanArchiveVideo(video: BargRizanArchiveVideo) =
        runMutation("ویدئوی برگ‌ریزان ذخیره و منتشر شد.") {
            repository.community.saveBargRizanArchiveVideo(_portalSession.value, video)
        }

    fun deleteBargRizanArchiveVideo(id: String) =
        runMutation("ویدئوی برگ‌ریزان حذف شد.") {
            repository.community.deleteBargRizanArchiveVideo(_portalSession.value, id)
        }

    fun reorderBargRizanArchiveVideos(orderedIds: List<String>) =
        runMutation("ترتیب نمایش ویدئوهای برگ‌ریزان ذخیره شد.") {
            repository.community.reorderBargRizanArchiveVideos(_portalSession.value, orderedIds)
        }

    // --- BARG-RIZAN SMART SORT, REAL VIEW COUNTING, LIKES & COMMENTS ---
    private val _bargRizanVideoSort = MutableStateFlow(BargRizanVideoSort.NEWEST)
    val bargRizanVideoSort: StateFlow<BargRizanVideoSort> = _bargRizanVideoSort.asStateFlow()

    private val _isRefreshingBargRizanVideos = MutableStateFlow(false)
    val isRefreshingBargRizanVideos: StateFlow<Boolean> = _isRefreshingBargRizanVideos.asStateFlow()

    private val _bargRizanHasMoreVideos = MutableStateFlow(false)
    val bargRizanHasMoreVideos: StateFlow<Boolean> = _bargRizanHasMoreVideos.asStateFlow()

    private var bargRizanLoadedPage: Int = 1

    private var cachedGuestEngagementId: String = ""

    private suspend fun resolveGuestEngagementId(): String {
        if (cachedGuestEngagementId.length >= 8) return cachedGuestEngagementId
        val resolved = preferencesRepository?.getOrCreateGuestEngagementId()
            ?: "g_${java.util.UUID.randomUUID().toString().replace("-", "").take(24)}"
        cachedGuestEngagementId = resolved
        return resolved
    }

    fun setBargRizanVideoSort(sort: BargRizanVideoSort) {
        _bargRizanVideoSort.value = sort
        bargRizanLoadedPage = 1
        refreshBargRizanVideos(sort = sort, page = 1)
    }

    fun refreshBargRizanVideos(
        sort: BargRizanVideoSort = _bargRizanVideoSort.value,
        page: Int = 1,
        pageSize: Int = 30,
        q: String = "",
        scope: String = "ALL",
        clubId: String = ""
    ) {
        if (!AdminAuthClient.isConfigured()) return
        val session = _portalSession.value
        val includeUnpublished = session.isAdminSession && session.hasPermission("MEDIA")
        viewModelScope.launch {
            _isRefreshingBargRizanVideos.value = true
            try {
                val guestId = if (!session.authenticated || session.token.isBlank()) resolveGuestEngagementId() else ""
                BargRizanVideoApiClient.fetchVideos(
                    sort = sort,
                    page = page,
                    pageSize = pageSize,
                    includeUnpublished = includeUnpublished,
                    token = session.token,
                    q = q,
                    scope = scope,
                    clubId = clubId,
                    guestId = guestId
                ).onSuccess { result ->
                    bargRizanLoadedPage = result.page
                    _bargRizanHasMoreVideos.value = result.hasMore
                    result.items.forEach { item ->
                        if (item.videoType.equals(BargRizanVideoSourceType.ARCHIVE.apiKey, ignoreCase = true)) {
                            repository.community.applyBargRizanArchiveVideoStats(
                                videoId = item.id,
                                viewCount = item.viewCount,
                                likesCount = item.likesCount,
                                commentsCount = item.commentsCount,
                                likedByMe = item.likedByMe,
                                savesCount = item.savesCount,
                                savedByMe = item.savedByMe,
                                sharesCount = item.sharesCount,
                                publishedAtMs = item.publishedAtMs
                            )
                        } else {
                            repository.applyMediaVideoStats(
                                mediaId = item.id,
                                viewCount = item.viewCount,
                                likesCount = item.likesCount,
                                commentsCount = item.commentsCount,
                                likedByMe = item.likedByMe,
                                savesCount = item.savesCount,
                                savedByMe = item.savedByMe,
                                sharesCount = item.sharesCount,
                                publishedAtMs = item.publishedAtMs
                            )
                        }
                    }
                }
            } finally {
                _isRefreshingBargRizanVideos.value = false
            }
        }
    }

    fun loadMoreBargRizanVideos() {
        if (!_bargRizanHasMoreVideos.value || _isRefreshingBargRizanVideos.value) return
        refreshBargRizanVideos(sort = _bargRizanVideoSort.value, page = bargRizanLoadedPage + 1)
    }

    fun recordBargRizanVideoView(
        videoId: String,
        videoType: String,
        watchedMs: Long,
        durationMs: Long,
        percentWatched: Double
    ) {
        if (!AdminAuthClient.isConfigured() || videoId.isBlank()) return
        val session = _portalSession.value
        val token = if (session.authenticated) session.token else ""
        viewModelScope.launch {
            val guestId = if (token.isBlank()) resolveGuestEngagementId() else ""
            BargRizanVideoApiClient.recordView(
                token = token,
                videoId = videoId,
                videoType = videoType,
                watchedMs = watchedMs,
                durationMs = durationMs,
                percentWatched = percentWatched,
                guestId = guestId
            ).onSuccess { res ->
                if (videoType.equals(BargRizanVideoSourceType.ARCHIVE.apiKey, ignoreCase = true)) {
                    repository.community.applyBargRizanArchiveVideoStats(
                        videoId = videoId,
                        viewCount = res.viewCount
                    )
                } else {
                    repository.applyMediaVideoStats(
                        mediaId = videoId,
                        viewCount = res.viewCount
                    )
                }
            }
        }
    }

    fun toggleBargRizanVideoLike(
        videoId: String,
        videoType: String,
        onRequireAuth: () -> Unit = {}
    ) {
        if (!AdminAuthClient.isConfigured() || videoId.isBlank()) return
        val session = _portalSession.value
        val token = if (session.authenticated) session.token else ""
        viewModelScope.launch {
            val guestId = if (token.isBlank()) resolveGuestEngagementId() else ""
            BargRizanVideoApiClient.toggleLike(
                token = token,
                videoId = videoId,
                videoType = videoType,
                guestId = guestId
            ).onSuccess { res ->
                if (videoType.equals(BargRizanVideoSourceType.ARCHIVE.apiKey, ignoreCase = true)) {
                    repository.community.applyBargRizanArchiveVideoStats(
                        videoId = videoId,
                        likesCount = res.likesCount,
                        likedByMe = res.likedByMe
                    )
                } else {
                    repository.applyMediaVideoStats(
                        mediaId = videoId,
                        likesCount = res.likesCount,
                        likedByMe = res.likedByMe
                    )
                }
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ثبت لایک ویدیو")
            }
        }
    }

    fun toggleBargRizanVideoSave(
        videoId: String,
        videoType: String
    ) {
        if (!AdminAuthClient.isConfigured() || videoId.isBlank()) return
        val session = _portalSession.value
        val token = if (session.authenticated) session.token else ""
        viewModelScope.launch {
            val guestId = if (token.isBlank()) resolveGuestEngagementId() else ""
            BargRizanVideoApiClient.toggleSave(
                token = token,
                videoId = videoId,
                videoType = videoType,
                guestId = guestId
            ).onSuccess { res ->
                if (videoType.equals(BargRizanVideoSourceType.ARCHIVE.apiKey, ignoreCase = true)) {
                    repository.community.applyBargRizanArchiveVideoStats(
                        videoId = videoId,
                        savesCount = res.savesCount,
                        savedByMe = res.savedByMe
                    )
                } else {
                    repository.applyMediaVideoStats(
                        mediaId = videoId,
                        savesCount = res.savesCount,
                        savedByMe = res.savedByMe
                    )
                }
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ذخیره ویدیو")
            }
        }
    }

    fun recordBargRizanVideoShare(
        videoId: String,
        videoType: String
    ) {
        if (!AdminAuthClient.isConfigured() || videoId.isBlank()) return
        val session = _portalSession.value
        val token = if (session.authenticated) session.token else ""
        viewModelScope.launch {
            BargRizanVideoApiClient.recordShare(
                videoId = videoId,
                videoType = videoType
            ).onSuccess { res ->
                if (videoType.equals(BargRizanVideoSourceType.ARCHIVE.apiKey, ignoreCase = true)) {
                    repository.community.applyBargRizanArchiveVideoStats(
                        videoId = videoId,
                        sharesCount = res.sharesCount
                    )
                } else {
                    repository.applyMediaVideoStats(
                        mediaId = videoId,
                        sharesCount = res.sharesCount
                    )
                }
            }
        }
    }

    fun fetchBargRizanVideoComments(
        videoId: String,
        videoType: String,
        onResult: (Result<List<BargRizanVideoCommentItem>>) -> Unit
    ) {
        if (!AdminAuthClient.isConfigured()) {
            onResult(Result.success(emptyList()))
            return
        }
        viewModelScope.launch {
            BargRizanVideoApiClient.listComments(
                videoId = videoId,
                videoType = videoType,
                token = _portalSession.value.token
            ).fold(
                onSuccess = { res ->
                    if (videoType.equals(BargRizanVideoSourceType.ARCHIVE.apiKey, ignoreCase = true)) {
                        repository.community.applyBargRizanArchiveVideoStats(
                            videoId = videoId,
                            commentsCount = res.commentsCount
                        )
                    } else {
                        repository.applyMediaVideoStats(
                            mediaId = videoId,
                            commentsCount = res.commentsCount
                        )
                    }
                    onResult(Result.success(res.comments))
                },
                onFailure = { err -> onResult(Result.failure(err)) }
            )
        }
    }

    fun addBargRizanVideoComment(
        videoId: String,
        videoType: String,
        body: String,
        parentCommentId: String = "",
        onResult: (Result<BargRizanVideoCommentItem>) -> Unit
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank() || !BargRizanVideoSorter.isProfileCompleteForComment(session)) {
            val err = IllegalStateException(BargRizanVideoSorter.COMMENT_PROFILE_INCOMPLETE_MESSAGE)
            _toastMessage.tryEmit(BargRizanVideoSorter.COMMENT_PROFILE_INCOMPLETE_MESSAGE)
            onResult(Result.failure(err))
            return
        }
        val clean = body.trim()
        if (clean.isEmpty()) {
            onResult(Result.failure(IllegalArgumentException("متن نظر نمی‌تواند خالی باشد.")))
            return
        }
        viewModelScope.launch {
            BargRizanVideoApiClient.addComment(
                token = session.token,
                videoId = videoId,
                videoType = videoType,
                body = clean,
                parentCommentId = parentCommentId
            ).fold(
                onSuccess = { (comment, count) ->
                    if (videoType.equals(BargRizanVideoSourceType.ARCHIVE.apiKey, ignoreCase = true)) {
                        repository.community.applyBargRizanArchiveVideoStats(
                            videoId = videoId,
                            commentsCount = count
                        )
                    } else {
                        repository.applyMediaVideoStats(
                            mediaId = videoId,
                            commentsCount = count
                        )
                    }
                    _toastMessage.tryEmit("دیدگاه شما ثبت شد.")
                    onResult(Result.success(comment))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در ثبت دیدگاه")
                    onResult(Result.failure(err))
                }
            )
        }
    }

    fun deleteBargRizanVideoComment(
        videoId: String,
        videoType: String,
        commentId: String,
        onResult: (Result<Int>) -> Unit
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            onResult(Result.failure(IllegalStateException("ورود به حساب کاربری الزامی است.")))
            return
        }
        viewModelScope.launch {
            BargRizanVideoApiClient.deleteComment(
                token = session.token,
                videoId = videoId,
                videoType = videoType,
                commentId = commentId
            ).fold(
                onSuccess = { count ->
                    if (videoType.equals(BargRizanVideoSourceType.ARCHIVE.apiKey, ignoreCase = true)) {
                        repository.community.applyBargRizanArchiveVideoStats(
                            videoId = videoId,
                            commentsCount = count
                        )
                    } else {
                        repository.applyMediaVideoStats(
                            mediaId = videoId,
                            commentsCount = count
                        )
                    }
                    _toastMessage.tryEmit("نظر حذف شد.")
                    onResult(Result.success(count))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در حذف نظر")
                    onResult(Result.failure(err))
                }
            )
        }
    }

    fun uploadSpaceMediaFile(
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) {
        uploadMediaWithResult(folder, fileName, bytes, mimeType) { result ->
            onUploaded(result.getOrDefault(""))
        }
    }

    fun uploadMediaWithResult(
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onResult: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.community.uploadSpaceMediaFile(_portalSession.value, folder, fileName, bytes, mimeType)
            result.fold(
                onSuccess = {
                    _toastMessage.tryEmit("فایل با موفقیت بارگذاری شد.")
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "بارگذاری فایل ناموفق بود؛ لطفاً دوباره تلاش کنید.")
                }
            )
            onResult(result)
        }
    }

    fun deleteUploadedMediaFile(mediaUrl: String) {
        if (!mediaUrl.contains("/api/portal/media/")) return
        viewModelScope.launch {
            repository.community.deleteSpaceMediaFile(_portalSession.value, mediaUrl)
        }
    }

    // --- PROPOSALS & SUGGESTIONS PORTAL ---

    fun submitSuggestion(title: String, category: String, description: String) {
        viewModelScope.launch {
            repository.community.submitSuggestion(_portalSession.value, title, category, description).fold(
                onSuccess = {
                    refreshAdminStats()
                    _toastMessage.tryEmit("پیشنهاد «${it.title}» با موفقیت ثبت شد.")
                },
                onFailure = { _toastMessage.tryEmit(it.localizedMessage ?: "خطا در ثبت پیشنهاد") }
            )
        }
    }

    fun updateSuggestionStatus(
        suggestionId: String,
        status: String,
        adminResponse: String,
        isPublicFeatured: Boolean
    ) = runMutation("پیشنهاد بررسی و وضعیت آن به‌روزرسانی شد.") {
        repository.community.updateSuggestionStatus(_portalSession.value, suggestionId, status, adminResponse, isPublicFeatured)
    }

    // --- NOTABLE MEMBERS HONOR GAZETTE ---

    fun saveNotableMember(member: NotableMember) =
        runMutation("مشخصات عضو شاخص در روزنامه افتخار ذخیره شد.") {
            repository.community.saveNotableMember(_portalSession.value, member)
        }

    fun deleteNotableMember(id: String) =
        runMutation("عضو شاخص از فهرست حذف شد.") {
            repository.community.deleteNotableMember(_portalSession.value, id)
        }

    fun uploadNotableMemberPhoto(
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.community.uploadNotableMemberPhoto(_portalSession.value, fileName, bytes, mimeType).fold(
                onSuccess = { url ->
                    onUploaded(url)
                    _toastMessage.tryEmit("تصویر با موفقیت بارگذاری شد.")
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "بارگذاری تصویر امکان‌پذیر نشد؛ می‌توانید نشانی تصویر (URL) را وارد کنید.")
                }
            )
        }
    }

    fun uploadPublicMemberPhoto(
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit,
        onFallbackLocal: () -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.canManageNotableMemberCards) {
            _toastMessage.tryEmit("فقط مدیران مجاز MOK می‌توانند تصویر کارت اعضا را بارگذاری کنند.")
            return
        }
        viewModelScope.launch {
            repository.community.uploadNotableMemberPhoto(session, fileName, bytes, mimeType).fold(
                onSuccess = { url ->
                    onUploaded(url)
                    _toastMessage.tryEmit("تصویر کارت عضو با موفقیت بارگذاری شد.")
                },
                onFailure = { err ->
                    onFallbackLocal()
                    _toastMessage.tryEmit(err.localizedMessage ?: "بارگذاری تصویر امکان‌پذیر نشد.")
                }
            )
        }
    }

    fun registerOrgMemberInGazette(
        firstName: String,
        lastName: String,
        instrument: String,
        description: String,
        organizationName: String,
        trackType: String,
        photoUrl: String,
        onSuccessMember: () -> Unit = {}
    ) = runMutation(
        successMessage = "کارت عضو در روزنامه افتخار «$organizationName» با موفقیت ذخیره شد.",
        onSuccess = onSuccessMember
    ) {
        repository.community.registerOrgMemberInGazette(
            session = _portalSession.value,
            firstName = firstName,
            lastName = lastName,
            instrument = instrument,
            description = description,
            organizationName = organizationName,
            trackType = trackType,
            photoUrl = photoUrl
        ).map { Unit }
    }

    // --- INVITE TO CREATE ORGANIZATION IN MOK ---

    fun submitCreateOrganizationRequest(
        userName: String,
        phone: String,
        orgName: String,
        orgCategory: String,
        targetAudience: String,
        description: String
    ) {
        viewModelScope.launch {
            val formattedDesc = buildString {
                append("دسته‌بندی پیشنهادی: ").append(orgCategory.trim())
                if (targetAudience.isNotBlank()) {
                    append("\nمخاطبان هدف: ").append(targetAudience.trim())
                }
                append("\nطرح و اهداف تشکل: ").append(description.trim())
            }
            repository.submitRequest(
                session = _portalSession.value,
                userName = userName,
                phone = phone,
                requestType = "CREATE_ORGANIZATION",
                targetTitle = orgName.trim(),
                description = formattedDesc
            ).fold(
                onSuccess = {
                    refreshAdminStats()
                    _toastMessage.tryEmit("درخواست ایجاد تشکل «${orgName.trim()}» با موفقیت ثبت شد.")
                },
                onFailure = { _toastMessage.tryEmit(it.localizedMessage ?: "خطا در ثبت درخواست ایجاد تشکل") }
            )
        }
    }

    fun updateOwnProfile(
        firstName: String,
        lastName: String,
        ageGroup: String = _portalSession.value.ageGroup,
        primaryInstrument: String = _portalSession.value.primaryInstrument,
        goalSummary: String = _portalSession.value.goalSummary,
        profileMeta: Map<String, String> = emptyMap(),
        phone: String? = null,
        position: UserPosition? = null,
        organizationId: String? = null,
        role: UserRole? = null,
        angelsStatus: AngelsStatus? = null,
        avatarUrl: String? = null,
        city: String? = _portalSession.value.resolvedCity,
        specialty: String? = _portalSession.value.resolvedSpecialty,
        bio: String? = _portalSession.value.resolvedBio,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prev = _portalSession.value
            repository.updateOwnProfile(
                session = prev,
                firstName = firstName,
                lastName = lastName,
                ageGroup = ageGroup,
                primaryInstrument = primaryInstrument,
                goalSummary = goalSummary,
                profileMeta = profileMeta,
                phone = phone,
                position = position,
                organizationId = organizationId,
                role = role,
                angelsStatus = angelsStatus,
                avatarUrl = avatarUrl,
                city = city,
                specialty = specialty,
                bio = bio
            ).fold(
                onSuccess = { updated ->
                    val merged = updated.copy(
                        token = updated.token.ifBlank { prev.token },
                        publicUsername = updated.publicUsername.ifBlank { prev.publicUsername },
                        profilePhotos = if (updated.profilePhotos.isNotEmpty()) updated.profilePhotos else prev.profilePhotos
                    )
                    _portalSession.value = merged
                    _activePosition.value = merged.position
                    if (merged.organizationId.isNotBlank()) {
                        _activeOrganizationId.value = merged.organizationId
                    }
                    if (merged.authenticated && merged.token.isNotBlank()) {
                        preferencesRepository?.saveSessionJson(merged)
                    }
                    if (merged.authenticated) {
                        repository.community.seedUserSnapshotForOfflineManagement(merged)
                        refreshMemberships()
                    }
                    _toastMessage.tryEmit("مشخصات پروفایل شما به‌روزرسانی شد.")
                    onComplete(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در به‌روزرسانی پروفایل")
                    onComplete(false)
                }
            )
        }
    }

    fun adminCreateUserProfile(
        phone: String,
        firstName: String = "",
        lastName: String = "",
        publicUsername: String = "",
        password: String = "",
        position: UserPosition = UserPosition.PUBLIC,
        organizationId: String = "",
        role: UserRole = UserRole.USER,
        angelsStatus: AngelsStatus = AngelsStatus.NONE,
        ageGroup: String = "",
        primaryInstrument: String = "",
        goalSummary: String = "",
        city: String = "",
        specialty: String = "",
        bio: String = "",
        attachToExisting: Boolean = false,
        onResult: (Result<AdminAuthClient.AdminCreateUserProfileResult>) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.adminCreateUserProfile(
                session = _portalSession.value,
                phone = phone,
                firstName = firstName,
                lastName = lastName,
                publicUsername = publicUsername,
                password = password,
                position = position,
                organizationId = organizationId,
                role = role,
                angelsStatus = angelsStatus,
                ageGroup = ageGroup,
                primaryInstrument = primaryInstrument,
                goalSummary = goalSummary,
                city = city,
                specialty = specialty,
                bio = bio,
                attachToExisting = attachToExisting
            ).fold(
                onSuccess = { res ->
                    refreshCrmMembers()
                    refreshAdminStats()
                    val msg = res.message.ifBlank {
                        if (res.attachedToExisting) "پروفایل روی حساب کاربری موجود ثبت شد." else "حساب کاربری و پروفایل جدید با موفقیت ایجاد شد."
                    }
                    _toastMessage.tryEmit(msg)
                    onResult(Result.success(res))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ایجاد کاربر و پروفایل ناموفق بود.")
                    onResult(Result.failure(err))
                }
            )
        }
    }

    fun adminUpdateUserProfile(
        targetUserIdOrPhone: String,
        firstName: String,
        lastName: String,
        phone: String? = null,
        position: UserPosition? = null,
        organizationId: String? = null,
        role: UserRole? = null,
        angelsStatus: AngelsStatus? = null,
        ageGroup: String? = null,
        primaryInstrument: String? = null,
        goalSummary: String? = null,
        city: String? = null,
        specialty: String? = null,
        bio: String? = null,
        publicUsername: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.adminUpdateUserProfile(
                session = _portalSession.value,
                targetUserIdOrPhone = targetUserIdOrPhone,
                firstName = firstName,
                lastName = lastName,
                phone = phone,
                position = position,
                organizationId = organizationId,
                role = role,
                angelsStatus = angelsStatus,
                ageGroup = ageGroup,
                primaryInstrument = primaryInstrument,
                goalSummary = goalSummary,
                city = city,
                specialty = specialty,
                bio = bio,
                publicUsername = publicUsername
            ).fold(
                onSuccess = { updatedUserSession ->
                    val cur = _portalSession.value
                    if (cur.userId == updatedUserSession.userId ||
                        (cur.phone.isNotBlank() && cur.phone == updatedUserSession.phone)
                    ) {
                        val merged = cur.copy(
                            firstName = updatedUserSession.firstName,
                            lastName = updatedUserSession.lastName,
                            displayName = updatedUserSession.displayName,
                            phone = updatedUserSession.phone.ifBlank { cur.phone },
                            position = updatedUserSession.position,
                            organizationId = updatedUserSession.organizationId,
                            role = updatedUserSession.role,
                            roleLabel = updatedUserSession.roleLabel,
                            angelsStatus = updatedUserSession.angelsStatus,
                            profileMeta = updatedUserSession.profileMeta,
                            city = updatedUserSession.city,
                            specialty = updatedUserSession.specialty,
                            bio = updatedUserSession.bio,
                            isProfileCreated = updatedUserSession.isProfileCreated,
                            profileCompletedBy = updatedUserSession.profileCompletedBy,
                            profileCompletionPercent = updatedUserSession.profileCompletionPercent
                        )
                        _portalSession.value = merged
                        preferencesRepository?.saveSessionJson(merged)
                    }
                    refreshCrmMembers()
                    if (updatedUserSession.userId.isNotBlank()) {
                        loadCrmMemberDetail(updatedUserSession.userId)
                    }
                    refreshAdminStats()
                    _toastMessage.tryEmit("مشخصات کاربر با موفقیت به‌روزرسانی شد.")
                    onComplete(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "به‌روزرسانی مشخصات کاربر ناموفق بود.")
                    onComplete(false)
                }
            )
        }
    }

    fun seedStructureNow() {
        viewModelScope.launch {
            repository.seedInitialStructureIfNeeded(_portalSession.value).fold(
                onSuccess = { _toastMessage.tryEmit("ساختار منوها در پایگاه داده همگام‌سازی شد.") },
                onFailure = { err -> _toastMessage.tryEmit(err.localizedMessage ?: "خطا در همگام‌سازی ساختار") }
            )
        }
    }

    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("platform", "MOK")
        root.put("organizationsCount", organizations.value.size)
        root.put("floorsCount", floors.value.size)
        root.put("housesCount", houses.value.size)
        root.put("clubsCount", clubs.value.size)
        root.put("productsCount", products.value.size)
        root.put("categories", JSONArray(categories.value.map { it.title }))
        root.put("artistsCount", artists.value.size)
        root.put("venuesCount", venues.value.size)
        root.put("storesCount", stores.value.size)
        root.put("eventsCount", events.value.size)
        root.put("workshopsCount", workshops.value.size)
        root.put("mediaCount", mediaItems.value.size)
        root.put("campaignsCount", campaigns.value.size)
        root.put("linksCount", externalLinks.value.size)
        root.put("pagesCount", pages.value.size)
        root.put("primaryPhone", contactSettings.value.primaryPhone)
        return root.toString(2)
    }

    // --- SIX EVENTS REDESIGN ACTIONS ---

    fun saveEventBannerConfig(banner: EventBannerConfig) =
        runMutation("بنر رویداد با موفقیت ذخیره شد.") {
            repository.community.saveEventBannerConfig(_portalSession.value, banner)
        }

    fun saveEventCalendarEntry(entry: EventCalendarEntry) =
        runMutation("تاریخ اجرایی در تقویم رویداد ثبت شد.") {
            repository.community.saveEventCalendarEntry(_portalSession.value, entry)
        }

    fun deleteEventCalendarEntry(entryId: String) =
        runMutation("تاریخ انتخاب‌شده از تقویم حذف شد.") {
            repository.community.deleteEventCalendarEntry(_portalSession.value, entryId)
        }

    fun saveDebateTopicConfig(config: DebateTopicConfig) =
        runMutation("دیدگاه و تنظیمات کرسی آزاداندیشی ذخیره شد.") {
            repository.community.saveDebateTopicConfig(_portalSession.value, config)
        }

    fun submitDebateParticipation(
        chairId: String,
        fullName: String,
        phone: String,
        side: String,
        participationKind: String,
        debaterSubRole: String = "",
        statement: String = "",
        onSuccessSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val session = _portalSession.value
            repository.community.submitDebateParticipation(
                session = session,
                chairId = chairId,
                fullName = fullName,
                phone = phone,
                side = side,
                participationKind = participationKind,
                debaterSubRole = debaterSubRole,
                statement = statement
            ).fold(
                onSuccess = { rec ->
                    if (session.authenticated) {
                        val sqlType = when {
                            rec.participationKind != "DEBATER" -> "CHAIR_ATTENDEE"
                            rec.debaterSubRole.equals("AMBASSADOR", true) -> "CHAIR_AMBASSADOR"
                            rec.debaterSubRole.equals("RESEARCHER", true) -> "CHAIR_RESEARCHER"
                            else -> "CHAIR_SPEAKER"
                        }
                        runCatching {
                            repository.submitRequest(
                                session = session,
                                userName = rec.fullName,
                                phone = rec.phone,
                                requestType = sqlType,
                                targetTitle = "${MokEventKey.FREE_THINKING_CHAIRS.titleFa} — ${rec.teamName}",
                                description = rec.statement.ifBlank { "ثبت‌نام در مناظره (${rec.teamName})" },
                                participantRole = rec.debaterSubRole.ifBlank { rec.participationKind }
                            )
                        }
                    }
                    val toast = if (rec.participationKind == "DEBATER") {
                        "درخواست شما برای نقش «${rec.teamName}» ثبت شد و در انتظار بررسی کارشناس است."
                    } else {
                        "حضور آزاد شما در «کرسی‌های آزاداندیشی» ثبت شد (بدون نیاز به تأیید کارشناس)."
                    }
                    _toastMessage.tryEmit(toast)
                    onSuccessSubmitted()
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ثبت درخواست مناظره ناموفق بود.")
                }
            )
        }
    }

    fun updateDebateParticipant(
        participantId: String,
        statusKey: String,
        side: String,
        debaterSubRole: String,
        teamName: String,
        adminNote: String
    ) = runMutation("وضعیت و تیم شرکت‌کننده مناظره به‌روزرسانی شد.") {
        repository.community.updateDebateParticipant(
            _portalSession.value, participantId, statusKey, side, debaterSubRole, teamName, adminNote
        )
    }

    fun declareDebateWinner(winnerSide: String, finalResultText: String) =
        runMutation("نتیجه نهایی و برنده مناظره اعلام و کرسی مختومه شد.") {
            repository.community.declareDebateWinner(_portalSession.value, winnerSide, finalResultText)
        }

    private suspend fun hydrateOunBaManCacheIfNeeded() {
        if (_ounBaManCacheLoaded.value) return
        _ounBaManCacheLoaded.value = true
        runCatching {
            val raw = preferencesRepository?.getOunBaManSnapshotJson().orEmpty()
            if (raw.isNotBlank()) {
                val parsed = OunBaManApiClient.parseSnapshot(JSONObject(raw))
                _ounBaManSnapshot.value = parsed.copy(
                    submittedNeeds = emptyList(),
                    totalSubmittedNeedsCount = 0,
                    newSubmittedNeedsCount = 0,
                    participations = emptyList()
                )
            }
        }
    }

    private suspend fun cacheOunBaManSnapshot(snapshot: OunBaManDashboardSnapshot) {
        _ounBaManSnapshot.value = snapshot
        val publicOnly = snapshot.copy(
            submittedNeeds = emptyList(),
            totalSubmittedNeedsCount = 0,
            newSubmittedNeedsCount = 0,
            participations = emptyList()
        )
        runCatching {
            preferencesRepository?.saveOunBaManSnapshotJson(OunBaManApiClient.encodeSnapshot(publicOnly).toString())
        }
    }

    fun clearOunBaManError() {
        _ounBaManError.value = null
    }

    fun refreshOunBaManState() {
        viewModelScope.launch {
            hydrateOunBaManCacheIfNeeded()
            _ounBaManLoading.value = true
            _ounBaManError.value = null
            OunBaManApiClient.fetchState(token = _portalSession.value.token).fold(
                onSuccess = { snapshot ->
                    cacheOunBaManSnapshot(snapshot)
                },
                onFailure = { err ->
                    _ounBaManError.value = err.localizedMessage ?: "دریافت اطلاعات پویش اون با من ناموفق بود."
                }
            )
            _ounBaManLoading.value = false
        }
    }

    fun submitOunBaManCityNeed(
        firstName: String,
        lastName: String,
        phone: String,
        title: String,
        description: String,
        proposedSolution: String,
        onResult: (ok: Boolean, message: String) -> Unit = { _, _ -> }
    ) {
        if (_ounBaManSubmitting.value) return
        val fakeNames = setOf(
            "مهمان",
            "مهمان mok",
            "مهمان ام او کی",
            "مهمان بت مو",
            "کاربر مهمان",
            "mok",
            "guest",
            "guest mok",
            "guest user",
            "unknown",
            "نامشخص"
        )
        fun isFakeName(value: String): Boolean {
            val norm = value.trim().lowercase().replace(Regex("\\s+"), " ")
            return norm.isNotEmpty() && norm in fakeNames
        }
        fun normalizeIranianMobile(raw: String): String {
            val ascii = raw.map { ch ->
                when (ch) {
                    in '۰'..'۹' -> ('0' + (ch - '۰'))
                    in '٠'..'٩' -> ('0' + (ch - '٠'))
                    else -> ch
                }
            }.joinToString("")
            var cleaned = ascii.filter { it.isDigit() || it == '+' }
            cleaned = when {
                cleaned.startsWith("+98") -> "0${cleaned.drop(3)}"
                cleaned.startsWith("0098") -> "0${cleaned.drop(4)}"
                cleaned.startsWith("98") && cleaned.length == 12 -> "0${cleaned.drop(2)}"
                cleaned.length == 10 && cleaned.startsWith("9") -> "0$cleaned"
                else -> cleaned
            }
            return cleaned.filter { it.isDigit() }
        }
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val cleanPhone = normalizeIranianMobile(phone)
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        val cleanSolution = proposedSolution.trim()
        if (cleanFirst.length < 2 || isFakeName(cleanFirst)) {
            onResult(false, "لطفاً نام واقعی خود را وارد کنید.")
            return
        }
        if (cleanLast.length < 2 || isFakeName(cleanLast)) {
            onResult(false, "لطفاً نام خانوادگی واقعی خود را وارد کنید.")
            return
        }
        if (!Regex("^09\\d{9}$").matches(cleanPhone)) {
            onResult(false, "لطفاً شماره تماس معتبر (مانند 09123456789) وارد کنید.")
            return
        }
        if (cleanTitle.length < 3) {
            onResult(false, "عنوان کاستی موسیقی شهر باید حداقل ۳ کاراکتر باشد.")
            return
        }
        if (cleanDesc.length < 5) {
            onResult(false, "شرح کاستی باید حداقل ۵ کاراکتر باشد.")
            return
        }
        viewModelScope.launch {
            _ounBaManSubmitting.value = true
            _ounBaManError.value = null
            val nowMs = System.currentTimeMillis()
            val datePart = com.example.util.JalaliCalendar.formatEpochJalaliDate(nowMs)
            val timePart = com.example.util.JalaliCalendar.formatEpochJalaliTime(nowMs)
            val createdAtText = listOf(datePart, timePart).filter { it.isNotBlank() }.joinToString(" - ")
                .ifBlank { "هم‌اکنون" }
            val idempotencyKey = "obmsn_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            OunBaManApiClient.submitCityNeed(
                token = _portalSession.value.token.takeIf { _portalSession.value.authenticated },
                firstName = cleanFirst,
                lastName = cleanLast,
                phone = cleanPhone,
                title = cleanTitle,
                description = cleanDesc,
                proposedSolution = cleanSolution,
                createdAtText = createdAtText,
                idempotencyKey = idempotencyKey
            ).fold(
                onSuccess = {
                    val okMsg = "نیازمندی شما با موفقیت ثبت شد و برای بررسی مدیریت ارسال گردید."
                    _toastMessage.tryEmit(okMsg)
                    onResult(true, okMsg)
                    if (_portalSession.value.canManageOunBaMan) {
                        refreshOunBaManCityNeeds()
                    }
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "ثبت نیازمندی ناموفق بود. لطفاً دوباره تلاش کنید."
                    _ounBaManError.value = msg
                    _toastMessage.tryEmit(msg)
                    onResult(false, msg)
                }
            )
            _ounBaManSubmitting.value = false
        }
    }

    fun refreshOunBaManCityNeeds() {
        val token = _portalSession.value.token
        if (token.isBlank() || !_portalSession.value.canManageOunBaMan) {
            if (_ounBaManSnapshot.value.submittedNeeds.isNotEmpty()) {
                _ounBaManSnapshot.value = _ounBaManSnapshot.value.copy(
                    submittedNeeds = emptyList(),
                    totalSubmittedNeedsCount = 0,
                    newSubmittedNeedsCount = 0
                )
            }
            return
        }
        viewModelScope.launch {
            OunBaManApiClient.listAdminCityNeeds(token = token).fold(
                onSuccess = { items ->
                    val current = _ounBaManSnapshot.value
                    cacheOunBaManSnapshot(
                        current.copy(
                            submittedNeeds = items,
                            totalSubmittedNeedsCount = items.size,
                            newSubmittedNeedsCount = items.count { it.parsedStatus == com.example.data.model.OunBaManCityNeedStatus.NEW },
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                },
                onFailure = { err ->
                    _ounBaManError.value = err.localizedMessage ?: "دریافت نیازمندی‌های ثبت‌شده ناموفق بود."
                }
            )
        }
    }

    fun updateOunBaManCityNeedStatus(
        needId: String,
        statusKey: String,
        adminNotes: String,
        onResult: (ok: Boolean, message: String) -> Unit = { _, _ -> }
    ) {
        val token = _portalSession.value.token
        if (token.isBlank()) {
            onResult(false, "برای انجام این عملیات باید وارد پنل مدیریت شوید.")
            return
        }
        viewModelScope.launch {
            _ounBaManSubmitting.value = true
            OunBaManApiClient.updateAdminCityNeed(
                token = token,
                needId = needId,
                statusKey = statusKey,
                adminNotes = adminNotes
            ).fold(
                onSuccess = { updated ->
                    val current = _ounBaManSnapshot.value
                    val updatedList = current.submittedNeeds.map { if (it.id == updated.id) updated else it }
                    cacheOunBaManSnapshot(
                        current.copy(
                            submittedNeeds = updatedList,
                            totalSubmittedNeedsCount = updatedList.size,
                            newSubmittedNeedsCount = updatedList.count { it.parsedStatus == com.example.data.model.OunBaManCityNeedStatus.NEW },
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                    val msg = "وضعیت نیازمندی با موفقیت ذخیره شد."
                    _toastMessage.tryEmit(msg)
                    onResult(true, msg)
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "ذخیره وضعیت نیازمندی ناموفق بود."
                    _toastMessage.tryEmit(msg)
                    onResult(false, msg)
                }
            )
            _ounBaManSubmitting.value = false
        }
    }

    fun submitOunBaManViewpoint(
        authorName: String,
        authorPhone: String,
        title: String,
        statement: String,
        onSuccessSubmitted: () -> Unit = {}
    ) {
        submitOunBaManComment(
            authorName = authorName,
            authorPhone = authorPhone,
            title = title,
            statement = statement,
            onResult = { ok, _ -> if (ok) onSuccessSubmitted() }
        )
    }

    fun submitOunBaManComment(
        authorName: String,
        authorPhone: String,
        title: String,
        statement: String,
        onResult: (ok: Boolean, message: String) -> Unit = { _, _ -> }
    ) {
        if (_ounBaManSubmitting.value) return
        val cleanName = authorName.trim()
        val cleanTitle = title.trim()
        val cleanStatement = statement.trim()
        if (cleanName.length < 2) {
            onResult(false, "لطفاً نام و نام خانوادگی خود را وارد کنید.")
            return
        }
        if (cleanTitle.length < 3) {
            onResult(false, "عنوان دیدگاه باید حداقل ۳ کاراکتر باشد.")
            return
        }
        if (cleanStatement.length < 5) {
            onResult(false, "متن دیدگاه باید حداقل ۵ کاراکتر باشد.")
            return
        }
        viewModelScope.launch {
            _ounBaManSubmitting.value = true
            _ounBaManError.value = null
            val createdAtText = com.example.util.JalaliCalendar.formatEpochJalaliDate(System.currentTimeMillis())
                .ifBlank { "هم‌اکنون" }
            val idempotencyKey = "obmc_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            OunBaManApiClient.submitComment(
                token = _portalSession.value.token,
                authorName = cleanName,
                authorPhone = authorPhone,
                title = cleanTitle,
                statement = cleanStatement,
                createdAtText = createdAtText,
                idempotencyKey = idempotencyKey
            ).fold(
                onSuccess = { saved ->
                    val current = _ounBaManSnapshot.value
                    val updatedComments = listOf(saved) + current.comments.filterNot { it.id == saved.id }
                    cacheOunBaManSnapshot(
                        current.copy(
                            comments = updatedComments,
                            totalCommentsCount = updatedComments.size,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                    _toastMessage.tryEmit("دیدگاه شما با موفقیت ثبت و ذخیره شد.")
                    onResult(true, "دیدگاه شما با موفقیت ثبت و ذخیره شد.")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "ثبت دیدگاه روی سرور ناموفق بود. لطفاً دوباره تلاش کنید."
                    _ounBaManError.value = msg
                    _toastMessage.tryEmit(msg)
                    onResult(false, msg)
                }
            )
            _ounBaManSubmitting.value = false
        }
    }

    fun moderateOunBaManComment(
        commentId: String,
        action: String,
        replyText: String = "",
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            _ounBaManSubmitting.value = true
            OunBaManApiClient.moderateComment(
                token = _portalSession.value.token,
                commentId = commentId,
                action = action,
                replyText = replyText
            ).fold(
                onSuccess = { updated ->
                    val current = _ounBaManSnapshot.value
                    val updatedList = current.comments.map { if (it.id == updated.id) updated else it }
                    cacheOunBaManSnapshot(
                        current.copy(
                            comments = updatedList,
                            hiddenCommentsCount = updatedList.count { it.isHidden },
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                    _toastMessage.tryEmit(
                        when (action) {
                            "hide" -> "دیدگاه با موفقیت مخفی شد."
                            "restore" -> "دیدگاه دوباره نمایش داده شد."
                            "reply", "edit_reply" -> "پاسخ مدیریت ذخیره شد."
                            "delete_reply" -> "پاسخ مدیریت حذف شد."
                            else -> "دیدگاه به‌روزرسانی شد."
                        }
                    )
                    onDone(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در مدیریت دیدگاه.")
                    onDone(false)
                }
            )
            _ounBaManSubmitting.value = false
        }
    }

    fun deleteOunBaManComment(commentId: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _ounBaManSubmitting.value = true
            OunBaManApiClient.deleteComment(
                token = _portalSession.value.token,
                commentId = commentId
            ).fold(
                onSuccess = {
                    val current = _ounBaManSnapshot.value
                    val updatedList = current.comments.filterNot { it.id == commentId }
                    cacheOunBaManSnapshot(
                        current.copy(
                            comments = updatedList,
                            totalCommentsCount = updatedList.size,
                            hiddenCommentsCount = updatedList.count { it.isHidden },
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                    _toastMessage.tryEmit("دیدگاه به‌صورت دائم حذف شد.")
                    onDone(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "حذف دیدگاه ناموفق بود.")
                    onDone(false)
                }
            )
            _ounBaManSubmitting.value = false
        }
    }

    fun submitOunBaManLocalShortcoming(
        authorName: String,
        authorPhone: String,
        title: String,
        description: String,
        requiredSkills: String = "",
        isBandRequirement: Boolean = false,
        onSuccessSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.community.submitOunBaManLocalShortcoming(
                _portalSession.value,
                authorName,
                authorPhone,
                title,
                description,
                requiredSkills,
                isBandRequirement
            ).fold(
                onSuccess = {
                    _toastMessage.tryEmit("درخواست ثبت شد.")
                    onSuccessSubmitted()
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ثبت ناموفق بود.")
                }
            )
        }
    }

    fun updateOunBaManViewpointApproval(viewpointId: String, approved: Boolean) =
        moderateOunBaManComment(viewpointId, if (approved) "restore" else "hide")

    fun saveOunBaManNeed(need: OunBaManNeedItem) = saveOunBaManOpportunity(need)

    fun saveOunBaManOpportunity(need: OunBaManNeedItem, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            _ounBaManSubmitting.value = true
            OunBaManApiClient.upsertNeed(_portalSession.value.token, need).fold(
                onSuccess = { saved ->
                    refreshOunBaManState()
                    _toastMessage.tryEmit("فرصت/نیازمندی «${saved.title}» ذخیره شد.")
                    onResult(true, "ذخیره شد.")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "ذخیره نیازمندی روی سرور ناموفق بود."
                    _toastMessage.tryEmit(msg)
                    onResult(false, msg)
                }
            )
            _ounBaManSubmitting.value = false
        }
    }

    fun patchOunBaManNeedStatusOrCapacity(
        needId: String,
        statusKey: String? = null,
        totalCapacity: Int? = null,
        adminNotes: String? = null,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val patch = JSONObject().apply {
                if (statusKey != null) put("statusKey", statusKey)
                if (totalCapacity != null) put("totalCapacity", totalCapacity.coerceAtLeast(0))
                if (adminNotes != null) put("adminNotes", adminNotes)
            }
            OunBaManApiClient.patchNeed(_portalSession.value.token, needId, patch).fold(
                onSuccess = {
                    refreshOunBaManState()
                    _toastMessage.tryEmit("وضعیت/ظرفیت نیازمندی به‌روزرسانی شد.")
                    onDone(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "به‌روزرسانی نیازمندی ناموفق بود.")
                    onDone(false)
                }
            )
        }
    }

    fun deleteOunBaManNeed(needId: String) = viewModelScope.launch {
        OunBaManApiClient.deleteNeed(_portalSession.value.token, needId).fold(
            onSuccess = {
                refreshOunBaManState()
                _toastMessage.tryEmit("نیازمندی پویش حذف شد.")
            },
            onFailure = { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "حذف نیازمندی ناموفق بود.")
            }
        )
    }

    fun updateOunBaManNeedProgress(needId: String, statusKey: String, adminNotes: String) =
        patchOunBaManNeedStatusOrCapacity(needId, statusKey = OunBaManCampaignStatus.fromKey(statusKey).key, adminNotes = adminNotes)

    fun saveOunBaManVideo(video: OunBaManVideoItem, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            _ounBaManSubmitting.value = true
            OunBaManApiClient.upsertVideo(_portalSession.value.token, video).fold(
                onSuccess = { saved ->
                    refreshOunBaManState()
                    _toastMessage.tryEmit("ویدیوی «${saved.title}» منتشر شد.")
                    onResult(true, "ویدیو منتشر شد.")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "انتشار ویدیو روی سرور ناموفق بود."
                    _toastMessage.tryEmit(msg)
                    onResult(false, msg)
                }
            )
            _ounBaManSubmitting.value = false
        }
    }

    fun patchOunBaManVideoStatusOrCapacity(
        videoId: String,
        statusKey: String? = null,
        totalCapacity: Int? = null,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val patch = JSONObject().apply {
                if (statusKey != null) put("statusKey", statusKey)
                if (totalCapacity != null) put("totalCapacity", totalCapacity.coerceAtLeast(0))
            }
            OunBaManApiClient.patchVideo(_portalSession.value.token, videoId, patch).fold(
                onSuccess = {
                    refreshOunBaManState()
                    _toastMessage.tryEmit("وضعیت/ظرفیت ویدیو به‌روزرسانی شد.")
                    onDone(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "به‌روزرسانی ویدیو ناموفق بود.")
                    onDone(false)
                }
            )
        }
    }

    fun deleteOunBaManVideo(videoId: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            OunBaManApiClient.deleteVideo(_portalSession.value.token, videoId).fold(
                onSuccess = {
                    refreshOunBaManState()
                    _toastMessage.tryEmit("ویدیو حذف شد.")
                    onDone(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "حذف ویدیو ناموفق بود.")
                    onDone(false)
                }
            )
        }
    }

    fun submitOunBaManParticipation(
        needId: String = "",
        videoId: String = "",
        applicantName: String,
        phone: String,
        city: String = "کرمانشاه",
        skillOrPlan: String = "",
        message: String = "",
        onResult: (ok: Boolean, message: String) -> Unit = { _, _ -> }
    ) {
        if (_ounBaManSubmitting.value) return
        viewModelScope.launch {
            _ounBaManSubmitting.value = true
            val createdAtText = com.example.util.JalaliCalendar.formatEpochJalaliDate(System.currentTimeMillis())
                .ifBlank { "هم‌اکنون" }
            val idempotencyKey = "obmp_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            OunBaManApiClient.submitParticipation(
                token = _portalSession.value.token,
                needId = needId,
                videoId = videoId,
                applicantName = applicantName,
                phone = phone,
                city = city,
                skillOrPlan = skillOrPlan,
                message = message,
                createdAtText = createdAtText,
                idempotencyKey = idempotencyKey
            ).fold(
                onSuccess = {
                    refreshOunBaManState()
                    val okMsg = "درخواست مشارکت شما با موفقیت ثبت شد."
                    _toastMessage.tryEmit(okMsg)
                    onResult(true, okMsg)
                },
                onFailure = { err ->
                    val errMsg = err.localizedMessage ?: "ثبت درخواست مشارکت ناموفق بود."
                    _toastMessage.tryEmit(errMsg)
                    onResult(false, errMsg)
                }
            )
            _ounBaManSubmitting.value = false
        }
    }

    fun updateOunBaManParticipationStatus(
        participationId: String,
        statusKey: String,
        adminNotes: String = "",
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            OunBaManApiClient.updateParticipation(_portalSession.value.token, participationId, statusKey, adminNotes).fold(
                onSuccess = {
                    refreshOunBaManState()
                    _toastMessage.tryEmit("وضعیت درخواست مشارکت به‌روزرسانی شد.")
                    onDone(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "به‌روزرسانی وضعیت ناموفق بود.")
                    onDone(false)
                }
            )
        }
    }

    fun deleteOunBaManParticipation(participationId: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            OunBaManApiClient.deleteParticipation(_portalSession.value.token, participationId).fold(
                onSuccess = {
                    refreshOunBaManState()
                    _toastMessage.tryEmit("درخواست مشارکت حذف شد.")
                    onDone(true)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "حذف درخواست مشارکت ناموفق بود.")
                    onDone(false)
                }
            )
        }
    }

    fun acceptOunBaManNeedResponsibility(
        needId: String,
        fullName: String,
        phone: String,
        skillOrPlan: String,
        note: String = "",
        onSuccessSubmitted: () -> Unit = {}
    ) {
        submitOunBaManParticipation(
            needId = needId,
            applicantName = fullName,
            phone = phone,
            skillOrPlan = skillOrPlan,
            message = note,
            onResult = { ok, _ -> if (ok) onSuccessSubmitted() }
        )
    }

    fun submitSixEventRegistration(
        application: EventRegistrationApplication,
        onSuccessSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val session = _portalSession.value
            repository.community.submitEventRegistration(session, application).fold(
                onSuccess = { saved ->
                    val role = EventParticipationRole.fromKey(saved.participationRoleKey)
                    val evKey = MokEventKey.fromKey(saved.eventKey)
                    val entitlement = if (evKey != null && role != null) {
                        EventParticipationRole.entitlementKeyFor(evKey, role)
                    } else ""
                    val isOpenRole = entitlement in EventRoleAccessRules.OPEN_EVENT_ROLE_KEYS ||
                        role?.isOpenRole == true
                    if (session.authenticated && role != null && !isOpenRole) {
                        runCatching {
                            repository.submitRequest(
                                session = session,
                                userName = saved.applicantName,
                                phone = saved.phone,
                                requestType = evKey?.key ?: role.sqlRequestType,
                                targetTitle = "${saved.eventTitle} — ${role.titleFa}",
                                description = buildString {
                                    if (saved.selectedDateLabel.isNotBlank()) append("تاریخ: ${saved.selectedDateLabel}\n")
                                    if (saved.ensembleName.isNotBlank()) append("گروه: ${saved.ensembleName} (${saved.ensembleMemberCount})\n")
                                    if (saved.notes.isNotBlank()) append(saved.notes)
                                }.ifBlank { saved.participationRoleLabel },
                                participantRole = entitlement.ifBlank { role.key },
                                instrument = saved.instrumentOrSkill
                            )
                        }
                    }
                    val toast = if (isOpenRole) {
                        "حضور آزاد شما در «${saved.eventTitle}» فعال است (بدون نیاز به ثبت‌نام و تأیید کارشناس)."
                    } else {
                        "درخواست شما برای «${saved.eventTitle}» ثبت شد و تا تأیید کارشناس در انتظار بررسی است."
                    }
                    _toastMessage.tryEmit(toast)
                    onSuccessSubmitted()
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ثبت درخواست رویداد ناموفق بود.")
                }
            )
        }
    }

    fun updateEventRegistrationStatus(
        applicationId: String,
        statusKey: String,
        adminNotes: String = ""
    ) = runMutation("وضعیت درخواست به «${EventApplicationStatus.fromKey(statusKey).labelFa}» تغییر یافت.") {
        repository.community.updateEventRegistrationStatus(_portalSession.value, applicationId, statusKey, adminNotes)
    }

    fun refreshTeamForumAccess() {
        viewModelScope.launch {
            repository.community.refreshTeamForumAccess(_portalSession.value)
        }
    }

    fun lookupTeamForumUsers(query: String) {
        val clean = query.trim()
        if (clean.length < 2) {
            _teamForumLookupResults.value = emptyList()
            _teamForumLookupError.value = "برای جست‌وجو حداقل ۲ کاراکتر وارد کنید."
            return
        }
        viewModelScope.launch {
            _teamForumLookupLoading.value = true
            _teamForumLookupError.value = null
            repository.community.lookupTeamForumUsers(_portalSession.value, clean)
                .onSuccess { list ->
                    _teamForumLookupResults.value = list
                }
                .onFailure { err ->
                    _teamForumLookupResults.value = emptyList()
                    _teamForumLookupError.value = err.localizedMessage ?: "خطا در جست‌وجوی کاربر"
                }
            _teamForumLookupLoading.value = false
        }
    }

    fun clearTeamForumLookup() {
        _teamForumLookupResults.value = emptyList()
        _teamForumLookupError.value = null
        _teamForumLookupLoading.value = false
    }

    fun changeTeamForumMemberAccess(userId: String, action: String, reason: String = "") {
        val cleanAction = action.trim().uppercase().let { if (it == "REENABLE") "ENABLE" else it }
        val successMsg = when (cleanAction) {
            "GRANT" -> "دسترسی کاربر به «تالار هم‌اندیشی و مدیریت MOK» فعال شد."
            "ENABLE" -> "دسترسی کاربر به «تالار هم‌اندیشی و مدیریت MOK» مجدداً فعال شد."
            "DISABLE" -> "دسترسی کاربر به «تالار هم‌اندیشی و مدیریت MOK» موقتاً غیرفعال شد."
            else -> "دسترسی کاربر به «تالار هم‌اندیشی و مدیریت MOK» لغو شد."
        }
        runMutation(successMsg) {
            repository.community.changeTeamForumMemberAccess(_portalSession.value, userId, cleanAction, reason).map { }
        }
    }

    fun updateTeamForumMemberAccess(userId: String, grant: Boolean) =
        changeTeamForumMemberAccess(userId, if (grant) "GRANT" else "REVOKE")

    fun refreshChatRoomMessages(roomId: String, limit: Int = 30) {
        if (roomId.isBlank()) return
        viewModelScope.launch {
            repository.community.fetchChatMessagesPage(_portalSession.value, roomId, limit = limit)
        }
    }

    fun loadOlderChatMessages(roomId: String, beforeId: String, limit: Int = 30) {
        if (roomId.isBlank() || beforeId.isBlank()) return
        viewModelScope.launch {
            repository.community.fetchChatMessagesPage(_portalSession.value, roomId, limit = limit, beforeId = beforeId)
        }
    }

    // =========================================================================
    // SECTION 2: PASSWORDLESS IDENTITY ACCOUNT RECOVERY
    // =========================================================================

    fun resetRecoveryState() {
        _recoveryLoading.value = false
        _recoveryError.value = null
        _recoveryRequiresStepUp.value = false
        _recoveryRetryAfterSeconds.value = 0
        _identityChangeMessage.value = null
    }

    fun applyRecoveredBundle(bundle: RecoveryVerificationBundle) {
        val restored = bundle.session
        repository.community.applyRecoveredMemberships(
            orgMemberships = bundle.restoredMemberships,
            spaceMemberships = bundle.restoredSpaceMemberships
        )
        repository.applyRecoveredRequests(bundle.restoredRequests)
        if (bundle.restoredSectionMemberships.isNotEmpty()) {
            applySectionMembershipListUpdate(bundle.restoredSectionMemberships)
        }
        val activeHouseId = bundle.restoredSectionMemberships
            .firstOrNull { it.sectionType == SectionType.HOUSE && it.status == SectionMembershipStatus.ACTIVE }
            ?.sectionId
        if (!activeHouseId.isNullOrBlank()) {
            _selectedHouseId.value = activeHouseId
        }
        val restoredClubs = bundle.restoredSectionMemberships
            .filter { it.sectionType == SectionType.CLUB && it.status == SectionMembershipStatus.ACTIVE }
            .map { it.sectionId }
            .toSet()
        val mergedClubs = if (restoredClubs.isNotEmpty()) _joinedClubIds.value + restoredClubs else null
        if (mergedClubs != null) {
            _joinedClubIds.value = mergedClubs
        }
        if (!activeHouseId.isNullOrBlank() || mergedClubs != null) {
            viewModelScope.launch {
                if (!activeHouseId.isNullOrBlank()) {
                    preferencesRepository?.setSelectedHouseId(activeHouseId)
                }
                if (mergedClubs != null) {
                    preferencesRepository?.setJoinedClubIds(mergedClubs)
                }
            }
        }
        updateSession(restored)
        _toastMessage.tryEmit("حساب اصلی شما (${restored.displayName.ifBlank { restored.phone }}) با تمام سوابق و عضویت‌ها بازیابی شد.")
    }

    fun verifyIdentityRecovery(
        phone: String,
        fullName: String,
        newPassword: String = "",
        confirmPassword: String = "",
        stepUpFullName: String = "",
        overrideBaseUrl: String? = null,
        onRecovered: (RecoveryVerificationBundle) -> Unit = {}
    ) {
        viewModelScope.launch {
            _recoveryLoading.value = true
            _recoveryError.value = null
            AdminAuthClient.verifyIdentityRecovery(
                phone = phone,
                fullName = fullName,
                newPassword = newPassword,
                confirmPassword = confirmPassword,
                stepUpFullName = stepUpFullName,
                deviceHint = "android",
                overrideBaseUrl = overrideBaseUrl
            ).fold(
                onSuccess = { bundle ->
                    _recoveryLoading.value = false
                    _recoveryRequiresStepUp.value = false
                    _recoveryRetryAfterSeconds.value = 0
                    applyRecoveredBundle(bundle)
                    onRecovered(bundle)
                },
                onFailure = { err ->
                    _recoveryLoading.value = false
                    val httpErr = err as? BackendHttpException
                    if (httpErr?.requiresStepUp == true || httpErr?.errorCode == "STEP_UP_REQUIRED") {
                        _recoveryRequiresStepUp.value = true
                    }
                    if (httpErr != null && httpErr.retryAfterSeconds > 0) {
                        _recoveryRetryAfterSeconds.value = httpErr.retryAfterSeconds
                    }
                    _recoveryError.value = err.localizedMessage ?: "بازیابی حساب ناموفق بود؛ لطفاً اطلاعات را بررسی کنید."
                }
            )
        }
    }

    fun submitIdentityChangeRequest(
        oldPhone: String = "",
        newPhone: String,
        firstName: String,
        lastName: String,
        reason: String,
        note: String = "",
        overrideBaseUrl: String? = null,
        onSubmitted: (IdentityChangeRequestItem) -> Unit = {}
    ) {
        viewModelScope.launch {
            _identityChangeLoading.value = true
            _identityChangeMessage.value = null
            AdminAuthClient.submitIdentityChangeRequest(
                oldPhone = oldPhone,
                newPhone = newPhone,
                firstName = firstName,
                lastName = lastName,
                reason = reason,
                note = note,
                overrideBaseUrl = overrideBaseUrl
            ).fold(
                onSuccess = { item ->
                    _identityChangeLoading.value = false
                    _identityChangeMessage.value = "درخواست تغییر اطلاعات هویتی با کد پیگیری ${item.id} ثبت شد و در انتظار بررسی مدیریت است."
                    _toastMessage.tryEmit("درخواست تغییر اطلاعات هویتی ثبت شد.")
                    onSubmitted(item)
                },
                onFailure = { err ->
                    _identityChangeLoading.value = false
                    _identityChangeMessage.value = err.localizedMessage ?: "ثبت درخواست تغییر هویت ناموفق بود."
                }
            )
        }
    }

    fun refreshRecoveryAdminData(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.mustChangePassword || session.token.isBlank()) return
        if (!AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            AdminAuthClient.listIdentityChangeRequests(session.token, overrideBaseUrl = overrideBaseUrl).onSuccess {
                _identityChangeRequests.value = it
            }
            AdminAuthClient.listRecoveryAuditLogs(session.token, overrideBaseUrl = overrideBaseUrl).onSuccess {
                _recoveryAuditLogs.value = it
            }
        }
    }

    fun reviewIdentityChangeRequest(
        requestId: String,
        approve: Boolean,
        adminNote: String = "",
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) return
        viewModelScope.launch {
            AdminAuthClient.reviewIdentityChangeRequest(
                token = session.token,
                requestId = requestId,
                status = if (approve) "APPROVED" else "REJECTED",
                adminNote = adminNote,
                overrideBaseUrl = overrideBaseUrl
            ).fold(
                onSuccess = { updated ->
                    _identityChangeRequests.value = _identityChangeRequests.value.map {
                        if (it.id == updated.id) updated else it
                    }
                    refreshRecoveryAdminData(overrideBaseUrl)
                    refreshAdminAuditLogs()
                    _toastMessage.tryEmit(if (approve) "درخواست تغییر هویت تأیید و اعمال شد." else "درخواست تغییر هویت رد شد.")
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "خطا در بررسی درخواست تغییر هویت")
                }
            )
        }
    }

    // =========================================================================
    // SECTION 3: INDEPENDENT 4-SECTION MEMBERSHIP APPROVAL SYSTEM
    // =========================================================================

    private fun applySectionMembershipListUpdate(list: List<SectionMembershipItem>) {
        val nowMs = ServerClock.nowMs()
        val distinct = list.distinctByNormalizedId { it.id }
        _sectionMemberships.value = distinct
        val activeList = distinct.filter { it.effectiveStatus(nowMs) == SectionMembershipStatus.ACTIVE }
        _sectionMembershipCounts.value = SectionMembershipCounts(
            total = distinct.size,
            pending = distinct.count { it.effectiveStatus(nowMs).isPendingBucket },
            pendingOnly = distinct.count { it.effectiveStatus(nowMs) == SectionMembershipStatus.PENDING },
            underReview = distinct.count { it.effectiveStatus(nowMs) == SectionMembershipStatus.UNDER_REVIEW },
            active = activeList.size,
            expiringSoon = activeList.count { it.isExpiringSoonAt(nowMs) },
            expired = distinct.count { it.effectiveStatus(nowMs) == SectionMembershipStatus.EXPIRED },
            suspended = distinct.count { it.effectiveStatus(nowMs) == SectionMembershipStatus.SUSPENDED },
            rejected = distinct.count { it.effectiveStatus(nowMs) == SectionMembershipStatus.REJECTED },
            revoked = distinct.count { it.effectiveStatus(nowMs) == SectionMembershipStatus.REVOKED }
        )
    }

    fun refreshSectionMemberships(
        sectionType: SectionType? = null,
        sectionId: String = "",
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        if (!AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            AdminAuthClient.listSectionMemberships(
                token = session.token,
                sectionType = sectionType,
                sectionId = sectionId,
                overrideBaseUrl = overrideBaseUrl
            ).onSuccess { bundle ->
                if (sectionType == null && sectionId.isBlank()) {
                    _sectionMemberships.value = bundle.memberships
                    _sectionMembershipCounts.value = bundle.counts
                } else {
                    val preserved = _sectionMemberships.value.filterNot { item ->
                        (sectionType == null || item.sectionType == sectionType) &&
                            (sectionId.isBlank() || item.sectionId == sectionId)
                    }
                    applySectionMembershipListUpdate(bundle.memberships + preserved)
                }
            }
        }
    }

    fun refreshSectionMembershipAuditLogs(
        sectionType: SectionType? = null,
        sectionId: String = "",
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.mustChangePassword || session.token.isBlank()) return
        if (!AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            AdminAuthClient.listSectionMembershipAuditLogs(
                token = session.token,
                sectionType = sectionType,
                sectionId = sectionId,
                overrideBaseUrl = overrideBaseUrl
            ).onSuccess { logs ->
                _sectionMembershipAuditLogs.value = logs
            }
        }
    }

    fun requestSectionMembership(
        sectionType: SectionType,
        sectionId: String,
        sectionTitle: String = "",
        trackKey: String = "PUBLIC",
        subUnit: String = "",
        requestNote: String = "",
        contactName: String = "",
        contactPhone: String = "",
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null,
        overrideBaseUrl: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.isRevoked) {
            _toastMessage.tryEmit("برای ثبت درخواست عضویت ابتدا وارد حساب کاربری خود شوید.")
            onComplete(false)
            return
        }
        val snap = applicantProfileSnapshot ?: session.toApplicantSnapshot(
            contactNameOverride = contactName,
            contactPhoneOverride = contactPhone
        )
        viewModelScope.launch {
            if (AdminAuthClient.isConfigured(overrideBaseUrl) && session.token.isNotBlank()) {
                AdminAuthClient.requestSectionMembership(
                    token = session.token,
                    sectionType = sectionType,
                    sectionId = sectionId,
                    sectionTitle = sectionTitle,
                    trackKey = trackKey,
                    subUnit = subUnit,
                    requestNote = requestNote,
                    contactName = contactName,
                    contactPhone = contactPhone,
                    applicantProfileSnapshot = snap,
                    overrideBaseUrl = overrideBaseUrl
                ).fold(
                    onSuccess = { item ->
                        val next = (listOf(item) + _sectionMemberships.value.filterNot { it.id == item.id })
                        applySectionMembershipListUpdate(next)
                        _toastMessage.tryEmit("درخواست عضویت شما در ${sectionTitle.ifBlank { sectionType.persianLabel }} ثبت شد و در انتظار تأیید است.")
                        onComplete(true)
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "ثبت درخواست عضویت ناموفق بود.")
                        onComplete(false)
                    }
                )
            } else {
                val nowMs = ServerClock.nowMs()
                val created = SectionMembershipItem(
                    id = "secmem_${System.currentTimeMillis()}",
                    userId = session.userId,
                    userName = session.displayName.ifBlank { session.phone },
                    userPhone = session.phone,
                    sectionType = sectionType,
                    sectionId = sectionId,
                    sectionTitle = sectionTitle,
                    trackKey = trackKey,
                    subUnit = subUnit,
                    status = SectionMembershipStatus.PENDING,
                    requestNote = requestNote,
                    createdAt = UnifiedAdminProjectionHelper.toIsoUtc(nowMs),
                    updatedAt = UnifiedAdminProjectionHelper.toIsoUtc(nowMs)
                )
                applySectionMembershipListUpdate(listOf(created) + _sectionMemberships.value)
                _toastMessage.tryEmit("درخواست عضویت در لیست انتظار ثبت شد.")
                onComplete(true)
            }
        }
    }

    fun performSectionMembershipAction(
        membershipId: String,
        action: SectionManagementAction,
        adminNote: String = "",
        overrideBaseUrl: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.isRevoked) {
            _toastMessage.tryEmit("فقط مدیران مجاز قادر به تغییر وضعیت عضویت هستند.")
            onComplete(false)
            return
        }
        viewModelScope.launch {
            if (AdminAuthClient.isConfigured(overrideBaseUrl) && session.token.isNotBlank()) {
                AdminAuthClient.updateSectionMembershipAction(
                    token = session.token,
                    membershipId = membershipId,
                    action = action,
                    adminNote = adminNote,
                    overrideBaseUrl = overrideBaseUrl
                ).fold(
                    onSuccess = { updated ->
                        val next = _sectionMemberships.value.map { if (it.id == updated.id) updated else it }
                        applySectionMembershipListUpdate(next)
                        refreshSectionMembershipAuditLogs(overrideBaseUrl = overrideBaseUrl)
                        refreshUnifiedAdminCenter(overrideBaseUrl = overrideBaseUrl)
                        refreshMemberships()
                        _toastMessage.tryEmit("عملیات «${action.buttonLabel}» با موفقیت انجام شد.")
                        onComplete(true)
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "تغییر وضعیت عضویت ناموفق بود.")
                        onComplete(false)
                    }
                )
            } else {
                val nowMs = ServerClock.nowMs()
                val nowIso = UnifiedAdminProjectionHelper.toIsoUtc(nowMs)
                val actorName = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
                val cleanNote = adminNote.trim()
                if (action == SectionManagementAction.REJECT && cleanNote.isBlank()) {
                    _toastMessage.tryEmit("ذکر دلیل رد درخواست عضویت الزامی است.")
                    onComplete(false)
                    return@launch
                }
                if (action == SectionManagementAction.RENEW) {
                    renewSectionMembership(membershipId, MEMBERSHIP_VALIDITY_DAYS, cleanNote, null, overrideBaseUrl, onComplete)
                    return@launch
                }
                val nextStatus = when (action) {
                    SectionManagementAction.APPROVE -> SectionMembershipStatus.ACTIVE
                    SectionManagementAction.REJECT -> SectionMembershipStatus.REJECTED
                    SectionManagementAction.REVOKE -> SectionMembershipStatus.REVOKED
                    SectionManagementAction.REVIEW -> SectionMembershipStatus.UNDER_REVIEW
                    SectionManagementAction.SUSPEND -> SectionMembershipStatus.SUSPENDED
                    SectionManagementAction.RENEW -> SectionMembershipStatus.ACTIVE
                }
                var updatedTarget: SectionMembershipItem? = null
                val next = _sectionMemberships.value.map { cur ->
                    if (cur.id != membershipId) return@map cur
                    val endMs = if (action == SectionManagementAction.APPROVE) nowMs + MEMBERSHIP_VALIDITY_MS else 0L
                    val upd = cur.copy(
                        status = nextStatus,
                        adminNote = cleanNote.ifBlank { cur.adminNote },
                        reviewedBy = actorName,
                        reviewedAt = nowIso,
                        approvedBy = if (action == SectionManagementAction.APPROVE) actorName else cur.approvedBy,
                        approvedAt = if (action == SectionManagementAction.APPROVE) nowIso else cur.approvedAt,
                        startAt = if (action == SectionManagementAction.APPROVE) nowIso else cur.startAt,
                        startAtMs = if (action == SectionManagementAction.APPROVE) nowMs else 0L,
                        endAt = if (action == SectionManagementAction.APPROVE) UnifiedAdminProjectionHelper.toIsoUtc(endMs) else "",
                        endAtMs = endMs,
                        daysRemaining = if (action == SectionManagementAction.APPROVE) MEMBERSHIP_VALIDITY_DAYS else 0,
                        isExpiringSoon = false,
                        rejectionReason = if (action == SectionManagementAction.REJECT) cleanNote else cur.rejectionReason,
                        cancellationReason = if (action == SectionManagementAction.REVOKE) cleanNote else cur.cancellationReason,
                        updatedAt = nowIso,
                        version = cur.version + 1
                    )
                    updatedTarget = upd
                    upd
                }
                applySectionMembershipListUpdate(next)
                if (updatedTarget == null && spaceMemberships.value.any { it.id == membershipId }) {
                    val mappedStatus = when (action) {
                        SectionManagementAction.APPROVE, SectionManagementAction.RENEW -> "ACTIVE"
                        SectionManagementAction.REJECT -> "REJECTED"
                        SectionManagementAction.REVOKE -> "REVOKED"
                        SectionManagementAction.SUSPEND -> "CANCELLED"
                        SectionManagementAction.REVIEW -> "PENDING_APPROVAL"
                    }
                    repository.community.updateSpaceMembershipStatus(session, membershipId, mappedStatus, cleanNote)
                }
                updatedTarget?.let { t ->
                    val log = SectionMembershipAuditLog(
                        id = "audit_${nowMs}_${membershipId.takeLast(6)}",
                        membershipId = membershipId,
                        userId = t.userId,
                        sectionType = t.sectionType,
                        sectionId = t.sectionId,
                        action = action.wireValue,
                        previousStatus = "",
                        newStatus = nextStatus.wireValue,
                        actorUsername = actorName,
                        actorRole = session.role.name,
                        note = cleanNote.ifBlank { action.buttonLabel },
                        createdAt = nowIso
                    )
                    _sectionMembershipAuditLogs.value = listOf(log) + _sectionMembershipAuditLogs.value
                }
                _toastMessage.tryEmit("وضعیت عضویت به «${nextStatus.persianLabel}» تغییر یافت.")
                onComplete(true)
            }
        }
    }

    fun renewSectionMembership(
        membershipId: String,
        durationDays: Int = MEMBERSHIP_VALIDITY_DAYS,
        reason: String = "",
        expectedVersion: Int? = null,
        overrideBaseUrl: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.isRevoked) {
            _toastMessage.tryEmit("فقط مدیران مجاز قادر به تمدید عضویت هستند.")
            onComplete(false)
            return
        }
        viewModelScope.launch {
            if (AdminAuthClient.isConfigured(overrideBaseUrl) && session.token.isNotBlank()) {
                AdminAuthClient.renewSectionMembership(
                    token = session.token,
                    membershipId = membershipId,
                    durationDays = durationDays,
                    reason = reason,
                    expectedVersion = expectedVersion,
                    overrideBaseUrl = overrideBaseUrl
                ).fold(
                    onSuccess = { updated ->
                        val next = _sectionMemberships.value.map { if (it.id == updated.id) updated else it }
                        applySectionMembershipListUpdate(next)
                        refreshSectionMembershipAuditLogs(overrideBaseUrl = overrideBaseUrl)
                        refreshUnifiedAdminCenter(overrideBaseUrl = overrideBaseUrl)
                        _toastMessage.tryEmit("عضویت با موفقیت به مدت ${JalaliCalendar.toPersianDigits(durationDays.toString())} روز تمدید شد.")
                        onComplete(true)
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "تمدید عضویت ناموفق بود.")
                        onComplete(false)
                    }
                )
            } else {
                val nowMs = ServerClock.nowMs()
                val nowIso = UnifiedAdminProjectionHelper.toIsoUtc(nowMs)
                val actorName = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
                val existingSec = _sectionMemberships.value.firstOrNull { it.id == membershipId }
                if (existingSec != null) {
                    val (newStartMs, newEndMs, preservedDays) = UnifiedAdminProjectionHelper.computeRenewalDates(
                        existingSec,
                        durationDays = durationDays,
                        nowMs = nowMs
                    )
                    val totalDaysRem = kotlin.math.ceil((newEndMs - nowMs).toDouble() / 86_400_000.0).toInt().coerceAtLeast(1)
                    val entry = RenewalHistoryEntry(
                        id = "ren_${nowMs}",
                        renewedAt = nowIso,
                        renewedBy = actorName,
                        actorRole = session.role.name,
                        durationDays = durationDays,
                        previousStatus = existingSec.effectiveStatus(nowMs).wireValue,
                        previousEndAt = existingSec.endAt,
                        newStartAt = UnifiedAdminProjectionHelper.toIsoUtc(newStartMs),
                        newEndAt = UnifiedAdminProjectionHelper.toIsoUtc(newEndMs),
                        preservedRemainingDays = preservedDays,
                        reason = reason.trim()
                    )
                    val updated = existingSec.copy(
                        status = SectionMembershipStatus.ACTIVE,
                        startAt = UnifiedAdminProjectionHelper.toIsoUtc(newStartMs),
                        startAtMs = newStartMs,
                        endAt = UnifiedAdminProjectionHelper.toIsoUtc(newEndMs),
                        endAtMs = newEndMs,
                        expiredAt = "",
                        daysRemaining = totalDaysRem,
                        isExpiringSoon = totalDaysRem <= 5,
                        renewalCount = existingSec.renewalCount + 1,
                        renewalHistory = listOf(entry) + existingSec.renewalHistory,
                        adminNote = reason.trim().ifBlank { existingSec.adminNote },
                        updatedAt = nowIso,
                        version = existingSec.version + 1
                    )
                    applySectionMembershipListUpdate(_sectionMemberships.value.map { if (it.id == membershipId) updated else it })
                    val log = SectionMembershipAuditLog(
                        id = "audit_${nowMs}_ren",
                        membershipId = membershipId,
                        userId = existingSec.userId,
                        sectionType = existingSec.sectionType,
                        sectionId = existingSec.sectionId,
                        action = "RENEW",
                        previousStatus = existingSec.effectiveStatus(nowMs).wireValue,
                        newStatus = SectionMembershipStatus.ACTIVE.wireValue,
                        actorUsername = actorName,
                        actorRole = session.role.name,
                        note = if (preservedDays > 0) "تمدید $durationDays روزه (حفظ $preservedDays روز باقیمانده)" else "تمدید مجدد $durationDays روزه",
                        createdAt = nowIso
                    )
                    _sectionMembershipAuditLogs.value = listOf(log) + _sectionMembershipAuditLogs.value
                    _toastMessage.tryEmit("عضویت به مدت ${JalaliCalendar.toPersianDigits(durationDays.toString())} روز تمدید شد.")
                    onComplete(true)
                } else {
                    repository.community.renewSpaceMembership(session, membershipId, durationDays, reason).fold(
                        onSuccess = {
                            _toastMessage.tryEmit("اعتبار عضویت تمدید شد.")
                            onComplete(true)
                        },
                        onFailure = { err ->
                            _toastMessage.tryEmit(err.localizedMessage ?: "تمدید عضویت ناموفق بود.")
                            onComplete(false)
                        }
                    )
                }
            }
        }
    }

    fun performBulkSectionMembershipAction(
        membershipIds: List<String>,
        action: SectionManagementAction,
        adminNote: String = "",
        durationDays: Int = MEMBERSHIP_VALIDITY_DAYS,
        overrideBaseUrl: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val cleanIds = membershipIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) {
            onComplete(false)
            return
        }
        val session = _portalSession.value
        if (!session.isAdminSession || session.isRevoked) {
            _toastMessage.tryEmit("فقط مدیران مجاز قادر به عملیات گروهی هستند.")
            onComplete(false)
            return
        }
        viewModelScope.launch {
            if (AdminAuthClient.isConfigured(overrideBaseUrl) && session.token.isNotBlank()) {
                AdminAuthClient.bulkSectionMembershipAction(
                    token = session.token,
                    membershipIds = cleanIds,
                    action = action,
                    adminNote = adminNote,
                    durationDays = durationDays,
                    overrideBaseUrl = overrideBaseUrl
                ).fold(
                    onSuccess = { updatedList ->
                        val byId = updatedList.associateBy { it.id }
                        val next = _sectionMemberships.value.map { byId[it.id] ?: it }
                        applySectionMembershipListUpdate(next)
                        refreshSectionMembershipAuditLogs(overrideBaseUrl = overrideBaseUrl)
                        refreshUnifiedAdminCenter(overrideBaseUrl = overrideBaseUrl)
                        _toastMessage.tryEmit("عملیات گروهی برای ${JalaliCalendar.toPersianDigits(updatedList.size.toString())} عضویت انجام شد.")
                        onComplete(true)
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "عملیات گروهی ناموفق بود.")
                        onComplete(false)
                    }
                )
            } else {
                cleanIds.forEach { id ->
                    if (action == SectionManagementAction.RENEW) {
                        renewSectionMembership(id, durationDays, adminNote, null, overrideBaseUrl)
                    } else {
                        performSectionMembershipAction(id, action, adminNote, overrideBaseUrl)
                    }
                }
                onComplete(true)
            }
        }
    }

    fun updateUnifiedMembershipsQuery(transform: (UnifiedMembershipsQuery) -> UnifiedMembershipsQuery) {
        val next = transform(_unifiedMembershipsQuery.value)
        _unifiedMembershipsQuery.value = next
        val session = _portalSession.value
        if (session.isAdminSession && session.token.isNotBlank() && AdminAuthClient.isConfigured()) {
            viewModelScope.launch {
                AdminAuthClient.listUnifiedMemberships(session.token, next).onSuccess {
                    _remoteUnifiedMembershipsPage.value = it
                }
            }
        }
    }

    fun refreshUnifiedAdminCenter(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.mustChangePassword || session.token.isBlank()) return
        if (!AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            _unifiedAdminLoading.value = true
            var firstError: String? = null
            AdminAuthClient.getUnifiedStructureCatalog(session.token, overrideBaseUrl = overrideBaseUrl)
                .onSuccess { (structs, tree) ->
                    _remoteUnifiedStructures.value = structs
                    _remoteHierarchicalTree.value = tree
                }
                .onFailure { err ->
                    if (firstError == null) firstError = err.message ?: "خطا در دریافت ساختارهای مدیریتی."
                }
            AdminAuthClient.listUnifiedMemberships(session.token, _unifiedMembershipsQuery.value, overrideBaseUrl)
                .onSuccess {
                    _remoteUnifiedMembershipsPage.value = it
                }
                .onFailure { err ->
                    if (firstError == null) firstError = err.message ?: "خطا در دریافت فهرست عضویت‌های مدیریتی."
                }
            AdminAuthClient.getUnifiedAnalyticsReport(session.token, overrideBaseUrl)
                .onSuccess {
                    _remoteAnalyticsReport.value = it
                }
                .onFailure { err ->
                    if (firstError == null) firstError = err.message ?: "خطا در دریافت آمار و گزارش مدیریت."
                }
            firstError?.let { _toastMessage.tryEmit(it) }
            _unifiedAdminLoading.value = false
        }
    }

    fun loadMembershipDossier(membershipId: String, overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        viewModelScope.launch {
            _dossierLoading.value = true
            val remote = if (session.isAdminSession && session.token.isNotBlank() && AdminAuthClient.isConfigured(overrideBaseUrl)) {
                AdminAuthClient.getUnifiedMembershipDossier(session.token, membershipId, overrideBaseUrl).getOrNull()
            } else null
            _selectedMembershipDossier.value = remote ?: UnifiedAdminProjectionHelper.buildMembershipDetailDossier(
                membershipId = membershipId,
                memberships = mergeSpaceIntoSectionMemberships(_sectionMemberships.value, spaceMemberships.value),
                users = managedUsers.value,
                structures = unifiedStructures.value,
                auditLogs = _sectionMembershipAuditLogs.value,
                session = session
            )
            _dossierLoading.value = false
        }
    }

    fun clearMembershipDossier() {
        _selectedMembershipDossier.value = null
    }

    fun loadStructureDetail(sectionType: SectionType, sectionId: String, overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        viewModelScope.launch {
            _structureDetailLoading.value = true
            val remote = if (session.isAdminSession && session.token.isNotBlank() && AdminAuthClient.isConfigured(overrideBaseUrl)) {
                AdminAuthClient.getUnifiedStructureDetail(session.token, sectionType, sectionId, overrideBaseUrl).getOrNull()
            } else null
            _selectedStructureDetail.value = remote ?: UnifiedAdminProjectionHelper.buildStructureDetail(
                sectionType = sectionType,
                sectionId = sectionId,
                structures = unifiedStructures.value,
                memberships = mergeSpaceIntoSectionMemberships(_sectionMemberships.value, spaceMemberships.value),
                users = managedUsers.value,
                auditLogs = _sectionMembershipAuditLogs.value,
                execRequests = clubExecutiveRequests.value,
                session = session
            )
            _structureDetailLoading.value = false
        }
    }

    fun clearStructureDetail() {
        _selectedStructureDetail.value = null
    }

    fun updateUnifiedStructureSettings(
        update: StructureSettingsUpdate,
        overrideBaseUrl: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.isRevoked) {
            _toastMessage.tryEmit("دسترسی ویرایش تنظیمات ساختار ندارید.")
            onComplete(false)
            return
        }
        viewModelScope.launch {
            if (AdminAuthClient.isConfigured(overrideBaseUrl) && session.token.isNotBlank()) {
                AdminAuthClient.updateUnifiedStructureSettings(session.token, update, overrideBaseUrl).fold(
                    onSuccess = {
                        refreshUnifiedAdminCenter(overrideBaseUrl)
                        viewModelScope.launch { runCatching { repository.refreshCommunityPortalData(session) } }
                        loadStructureDetail(update.sectionType, update.sectionId, overrideBaseUrl)
                        _toastMessage.tryEmit("تنظیمات ساختار «${update.title}» ذخیره شد.")
                        onComplete(true)
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "ذخیره تنظیمات ساختار ناموفق بود.")
                        onComplete(false)
                    }
                )
            } else {
                when (update.sectionType) {
                    SectionType.HOUSE -> {
                        val existing = houses.value.firstOrNull {
                            UnifiedAdminProjectionHelper.canonicalStructureId(SectionType.HOUSE, it.id) == update.sectionId
                        } ?: SeedData.defaultHouses.firstOrNull { it.id == update.sectionId }
                        existing?.let {
                            repository.community.saveHouse(
                                session,
                                it.copy(
                                    name = update.title.ifBlank { it.name },
                                    description = update.description,
                                    internalSpaceNote = update.infrastructure,
                                    coordinatorInfo = update.equipment.ifBlank { update.facilities.joinToString("، ") },
                                    active = update.active
                                )
                            )
                        }
                        val cfg = houseSubscriptionConfigs.value.firstOrNull { it.houseId == update.sectionId }
                            ?: HouseSubscriptionConfig(houseId = update.sectionId)
                        repository.community.saveHouseSubscriptionConfig(
                            session,
                            cfg.copy(
                                membershipEnabled = update.membershipEnabled,
                                capacityCount = update.capacity.coerceAtLeast(0)
                            )
                        )
                    }
                    SectionType.CLUB -> {
                        val existing = clubs.value.firstOrNull {
                            UnifiedAdminProjectionHelper.canonicalStructureId(SectionType.CLUB, it.id) == update.sectionId
                        } ?: SeedData.defaultClubs.firstOrNull { it.id == update.sectionId }
                        existing?.let {
                            repository.community.saveClub(
                                session,
                                it.copy(
                                    name = update.title.ifBlank { it.name },
                                    description = update.description,
                                    internalSpaceNote = update.infrastructure,
                                    coordinatorInfo = update.equipment,
                                    active = update.active
                                )
                            )
                        }
                        val cfg = clubSubscriptionConfigs.value.firstOrNull { it.clubId == update.sectionId }
                            ?: ClubSubscriptionConfig(clubId = update.sectionId)
                        repository.community.saveClubSubscriptionConfig(
                            session,
                            cfg.copy(capacityCount = 0, active = update.active)
                        )
                    }
                    SectionType.HALL -> {
                        val existingVenue = venues.value.firstOrNull {
                            UnifiedAdminProjectionHelper.canonicalStructureId(SectionType.HALL, it.id) == update.sectionId
                        }
                        if (existingVenue != null) {
                            repository.saveVenue(
                                session,
                                existingVenue.copy(
                                    name = update.title.ifBlank { existingVenue.name },
                                    address = update.address,
                                    capacity = update.capacity.coerceAtLeast(0).toString(),
                                    styles = update.facilities.joinToString("، "),
                                    upcomingPrograms = update.infrastructure,
                                    description = update.description,
                                    active = update.active
                                )
                            )
                        } else {
                            val hb = managedHallBanners.value.firstOrNull { it.id == update.sectionId }
                            hb?.let {
                                repository.community.saveManagedHallBanner(
                                    session,
                                    it.copy(
                                        title = update.title.ifBlank { it.title },
                                        address = update.address,
                                        description = update.description.ifBlank { update.infrastructure },
                                        active = update.active
                                    )
                                )
                            }
                        }
                    }
                    SectionType.ORGANIZATION -> {
                        val existingOrg = organizations.value.firstOrNull {
                            UnifiedAdminProjectionHelper.canonicalStructureId(SectionType.ORGANIZATION, it.id) == update.sectionId
                        }
                        existingOrg?.let {
                            repository.community.saveOrganization(
                                session,
                                it.copy(
                                    name = update.title.ifBlank { it.name },
                                    description = update.description,
                                    services = update.infrastructure,
                                    active = update.active
                                )
                            )
                        }
                    }
                }
                loadStructureDetail(update.sectionType, update.sectionId, overrideBaseUrl)
                _toastMessage.tryEmit("تنظیمات ساختار «${update.title}» ذخیره شد.")
                onComplete(true)
            }
        }
    }

    fun exportUnifiedMembershipsCsvContent(
        filterKey: String = _unifiedMembershipsQuery.value.filterKey,
        statusBucket: String = _unifiedMembershipsQuery.value.statusBucket,
        searchQuery: String = _unifiedMembershipsQuery.value.searchQuery,
        overrideBaseUrl: String? = null,
        onResult: (Result<String>) -> Unit
    ) {
        val session = _portalSession.value
        viewModelScope.launch {
            if (session.isAdminSession && session.token.isNotBlank() && AdminAuthClient.isConfigured(overrideBaseUrl)) {
                val remote = AdminAuthClient.exportUnifiedMembershipsCsv(
                    token = session.token,
                    filterKey = filterKey,
                    statusBucket = statusBucket,
                    searchQuery = searchQuery,
                    overrideBaseUrl = overrideBaseUrl
                )
                if (remote.isSuccess) {
                    onResult(remote)
                    return@launch
                }
            }
            val page = UnifiedAdminProjectionHelper.queryUnifiedMemberships(
                query = UnifiedMembershipsQuery(
                    filterKey = filterKey,
                    statusBucket = statusBucket,
                    searchQuery = searchQuery,
                    page = 1,
                    pageSize = 5000
                ),
                memberships = mergeSpaceIntoSectionMemberships(_sectionMemberships.value, spaceMemberships.value),
                users = managedUsers.value,
                structures = unifiedStructures.value,
                session = session
            )
            onResult(Result.success(UnifiedAdminProjectionHelper.buildMembershipsCsv(page.rows)))
        }
    }

    fun exportUnifiedXlsxBytes(
        dataset: XlsxExportDataset,
        filterKey: String = _unifiedMembershipsQuery.value.filterKey,
        statusBucket: String = _unifiedMembershipsQuery.value.statusBucket,
        searchQuery: String = _unifiedMembershipsQuery.value.searchQuery,
        sectionTypeFilter: String = _crmFilterQuery.value.sectionType,
        accountCategory: String = _crmFilterQuery.value.accountCategory,
        overrideBaseUrl: String? = null,
        onResult: (Result<Pair<String, ByteArray>>) -> Unit
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.isRevoked) {
            onResult(Result.failure(SecurityException("دسترسی مجاز به خروجی اکسل وجود ندارد.")))
            return
        }
        viewModelScope.launch {
            if (session.token.isNotBlank() && AdminAuthClient.isConfigured(overrideBaseUrl)) {
                val remote = AdminAuthClient.exportUnifiedXlsx(
                    token = session.token,
                    dataset = dataset,
                    filterKey = filterKey,
                    statusBucket = statusBucket,
                    searchQuery = searchQuery,
                    sectionTypeFilter = sectionTypeFilter,
                    accountCategory = accountCategory,
                    overrideBaseUrl = overrideBaseUrl
                )
                if (remote.isSuccess) {
                    onResult(remote)
                    return@launch
                }
            }
            val mergedMems = mergeSpaceIntoSectionMemberships(_sectionMemberships.value, spaceMemberships.value)
            val memPage = UnifiedAdminProjectionHelper.queryUnifiedMemberships(
                query = UnifiedMembershipsQuery(
                    filterKey = filterKey,
                    statusBucket = statusBucket,
                    searchQuery = searchQuery,
                    page = 1,
                    pageSize = 5000
                ),
                memberships = mergedMems,
                users = managedUsers.value,
                structures = unifiedStructures.value,
                session = session
            )
            val normalizedSearch = searchQuery.trim()
            val filteredStructures = unifiedStructures.value.filter { st ->
                val matchesType = sectionTypeFilter.isBlank() || sectionTypeFilter == "ALL" ||
                    st.sectionType.wireValue.equals(sectionTypeFilter, ignoreCase = true)
                val matchesFilter = filterKey.isBlank() || filterKey == "ALL" ||
                    (filterKey.startsWith("TYPE:") && st.sectionType.wireValue.equals(filterKey.removePrefix("TYPE:"), ignoreCase = true)) ||
                    ("${st.sectionType.wireValue}:${st.id}".equals(filterKey, ignoreCase = true))
                val matchesSearch = normalizedSearch.isBlank() ||
                    st.title.contains(normalizedSearch, ignoreCase = true) ||
                    st.subCategoryLabel.contains(normalizedSearch, ignoreCase = true) ||
                    st.city.contains(normalizedSearch, ignoreCase = true)
                matchesType && matchesFilter && matchesSearch
            }
            val crmPage = AdminCrmProjectionHelper.buildMembersPageFromLocalState(
                query = _crmFilterQuery.value.copy(
                    q = normalizedSearch.ifBlank { _crmFilterQuery.value.q },
                    sectionType = sectionTypeFilter.ifBlank { _crmFilterQuery.value.sectionType },
                    accountCategory = accountCategory,
                    includeAdmins = true,
                    page = 1,
                    pageSize = 5000
                ),
                users = managedUsers.value,
                sectionMemberships = _sectionMemberships.value,
                orgMemberships = orgMemberships.value,
                spaceMemberships = spaceMemberships.value,
                requests = requests.value,
                tickets = supportTickets.value,
                organizations = organizations.value,
                houses = houses.value,
                clubs = clubs.value,
                venues = venues.value,
                managedHalls = managedHallBanners.value,
                admins = _backendAdmins.value
            )
            val filteredAdmins = _backendAdmins.value.filter { a ->
                normalizedSearch.isBlank() ||
                    a.username.contains(normalizedSearch, ignoreCase = true) ||
                    a.fullName.contains(normalizedSearch, ignoreCase = true) ||
                    a.phone.contains(normalizedSearch, ignoreCase = true)
            }
            val bytes = MembershipXlsxExporter.buildDatasetWorkbookBytes(
                dataset = dataset,
                memberships = memPage.rows,
                structures = filteredStructures,
                users = crmPage.members,
                admins = filteredAdmins
            )
            onResult(Result.success("${dataset.defaultFilenamePrefix}.xlsx" to bytes))
        }
    }

    fun updateCrmQuery(transform: (CrmFilterQuery) -> CrmFilterQuery) {
        _crmFilterQuery.value = transform(_crmFilterQuery.value)
        refreshCrmMembers()
    }

    fun refreshCrmMembers(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.mustChangePassword || session.token.isBlank()) return
        if (!AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            _crmLoading.value = true
            AdminAuthClient.listCrmMembers(session.token, _crmFilterQuery.value, overrideBaseUrl).onSuccess {
                _remoteCrmMembersPage.value = it
            }
            AdminAuthClient.getCrmDuplicatePhones(session.token, overrideBaseUrl).onSuccess {
                _remoteDuplicatePhoneScan.value = it
            }
            _crmLoading.value = false
        }
    }

    fun refreshDuplicatePhoneGroups(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank() || !AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            AdminAuthClient.getCrmDuplicatePhones(session.token, overrideBaseUrl).onSuccess {
                _remoteDuplicatePhoneScan.value = it
            }
        }
    }

    fun mergeDuplicateUsers(
        primaryUserId: String,
        secondaryUserId: String,
        resolvedPhone: String = "",
        reason: String,
        overrideBaseUrl: String? = null,
        onComplete: (Result<UserMergeResult>) -> Unit = {}
    ) {
        val session = _portalSession.value
        val canManageUsers = session.role == UserRole.OWNER || session.role == UserRole.ADMIN || session.hasPermission("USERS")
        if (!session.isAdminSession || session.isRevoked || !canManageUsers) {
            val err = SecurityException("مجوز ادغام دستی کاربران را ندارید.")
            _toastMessage.tryEmit(err.localizedMessage ?: "دسترسی مجاز نیست.")
            onComplete(Result.failure(err))
            return
        }
        viewModelScope.launch {
            val res = if (AdminAuthClient.isConfigured(overrideBaseUrl) && session.token.isNotBlank()) {
                AdminAuthClient.mergeCrmDuplicateUsers(
                    token = session.token,
                    primaryUserId = primaryUserId,
                    secondaryUserId = secondaryUserId,
                    resolvedPhone = resolvedPhone,
                    reason = reason,
                    overrideBaseUrl = overrideBaseUrl
                )
            } else {
                repository.community.mergeLocalUsers(
                    session = session,
                    primaryUserId = primaryUserId,
                    secondaryUserId = secondaryUserId,
                    resolvedPhone = resolvedPhone,
                    reason = reason
                )
            }
            res.fold(
                onSuccess = { mergeRes ->
                    refreshCrmMembers(overrideBaseUrl)
                    refreshSectionMemberships(overrideBaseUrl = overrideBaseUrl)
                    refreshUnifiedAdminCenter(overrideBaseUrl)
                    _toastMessage.tryEmit("ادغام دستی حساب‌ها با موفقیت انجام و در ممیزی ثبت شد.")
                    onComplete(Result.success(mergeRes))
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ادغام دستی حساب‌ها ناموفق بود.")
                    onComplete(Result.failure(err))
                }
            )
        }
    }

    fun loadCrmMemberDetail(userId: String, overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        viewModelScope.launch {
            _crmDetailLoading.value = true
            val remote = if (session.isAdminSession && session.token.isNotBlank() && AdminAuthClient.isConfigured(overrideBaseUrl)) {
                AdminAuthClient.getCrmMemberDetail(session.token, userId, overrideBaseUrl).getOrNull()
            } else null
            if (remote != null) {
                _selectedCrmMemberDetail.value = remote
            } else {
                val localRec = crmMembersPage.value.members.firstOrNull { it.userId == userId }
                    ?: AdminCrmProjectionHelper.buildMembersPageFromLocalState(
                        query = CrmFilterQuery(q = userId, includeAdmins = true, pageSize = 50),
                        users = managedUsers.value,
                        sectionMemberships = _sectionMemberships.value,
                        orgMemberships = orgMemberships.value,
                        spaceMemberships = spaceMemberships.value,
                        requests = requests.value,
                        tickets = supportTickets.value,
                        organizations = organizations.value,
                        houses = houses.value,
                        clubs = clubs.value,
                        venues = venues.value,
                        managedHalls = managedHallBanners.value,
                        admins = _backendAdmins.value
                    ).members.firstOrNull { it.userId == userId }
                if (localRec != null) {
                    _selectedCrmMemberDetail.value = CrmMemberDetail(
                        member = localRec,
                        tickets = supportTickets.value.filter { it.userId == userId },
                        auditLogs = adminAuditLogs.value.filter { it.targetId == userId }
                    )
                }
            }
            _crmDetailLoading.value = false
        }
    }

    fun clearCrmMemberDetail() {
        _selectedCrmMemberDetail.value = null
    }

    fun executeBulkCrmAction(
        userIds: List<String>,
        action: String,
        durationDays: Int = MEMBERSHIP_VALIDITY_DAYS,
        adminNote: String = "",
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.isRevoked) return
        viewModelScope.launch {
            if (AdminAuthClient.isConfigured(overrideBaseUrl) && session.token.isNotBlank()) {
                AdminAuthClient.bulkCrmMemberAction(session.token, userIds, action, durationDays, adminNote, overrideBaseUrl).fold(
                    onSuccess = {
                        refreshCrmMembers(overrideBaseUrl)
                        refreshSectionMemberships(overrideBaseUrl = overrideBaseUrl)
                        _toastMessage.tryEmit("عملیات گروهی روی کاربران انتخاب‌شده انجام شد.")
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "عملیات گروهی ناموفق بود.")
                    }
                )
            } else {
                when (action.uppercase()) {
                    "SUSPEND_USERS" -> userIds.forEach { updateUserRoleAndAngels(targetUserId = it, isRevoked = true) }
                    "ACTIVATE_USERS" -> userIds.forEach { updateUserRoleAndAngels(targetUserId = it, isRevoked = false) }
                    "APPROVE_MEMBERSHIPS" -> {
                        val ids = _sectionMemberships.value.filter { it.userId in userIds && it.status.isPendingBucket }.map { it.id }
                        performBulkSectionMembershipAction(ids, SectionManagementAction.APPROVE, adminNote, durationDays)
                    }
                    "EXTEND_MEMBERSHIPS" -> {
                        val ids = _sectionMemberships.value.filter { it.userId in userIds }.map { it.id }
                        performBulkSectionMembershipAction(ids, SectionManagementAction.RENEW, adminNote, durationDays)
                    }
                }
            }
        }
    }

    fun reviewCrmMembership(
        source: String,
        recordId: String,
        action: String,
        adminNote: String = "",
        extendDays: Int = MEMBERSHIP_VALIDITY_DAYS
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.isRevoked) return
        viewModelScope.launch {
            if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
                AdminAuthClient.reviewCrmMembership(session.token, source, recordId, action, adminNote, extendDays).fold(
                    onSuccess = {
                        refreshCrmMembers()
                        refreshSectionMemberships()
                        refreshMemberships()
                        _selectedCrmMemberDetail.value?.member?.userId?.let { loadCrmMemberDetail(it) }
                        _toastMessage.tryEmit("وضعیت عضویت با موفقیت به‌روزرسانی شد.")
                    },
                    onFailure = { err ->
                        _toastMessage.tryEmit(err.localizedMessage ?: "به‌روزرسانی عضویت ناموفق بود.")
                    }
                )
            } else {
                when (source.uppercase()) {
                    "ORG", "ORGANIZATION" -> {
                        val st = when (action.uppercase()) {
                            "APPROVE", "RENEW" -> "APPROVED"
                            "REJECT" -> "REJECTED"
                            else -> "PENDING"
                        }
                        updateOrgMembershipStatus(recordId, st)
                    }
                    "SPACE", "SPACE_SUBSCRIPTION", "SPACE_MEMBERSHIP" -> {
                        if (action.uppercase() == "RENEW") {
                            renewSpaceMembership(recordId, extendDays, adminNote)
                        } else {
                            val st = when (action.uppercase()) {
                                "APPROVE" -> "ACTIVE"
                                "REJECT" -> "REJECTED"
                                "SUSPEND", "REVOKE" -> "CANCELLED"
                                else -> "PENDING_APPROVAL"
                            }
                            updateSpaceMembershipStatus(recordId, st, adminNote)
                        }
                    }
                    else -> {
                        val act = SectionManagementAction.entries.firstOrNull {
                            it.wireValue.equals(action.trim(), ignoreCase = true)
                        } ?: SectionManagementAction.REVIEW
                        performSectionMembershipAction(recordId, act, adminNote)
                    }
                }
            }
        }
    }

    fun sectionMembershipForCurrentUser(sectionType: SectionType, sectionId: String): SectionMembershipItem? {
        val uid = _portalSession.value.userId
        if (uid.isBlank()) return null
        return _sectionMemberships.value.firstOrNull {
            it.userId == uid && it.sectionType == sectionType && it.sectionId == sectionId
        }
    }

    // =========================================================================
    // SECTION 4: LIVE AUDIO CONFERENCE ROOMS (WEBRTC + SFU)
    // =========================================================================

    fun refreshAudioRooms(
        sectionType: SectionType? = null,
        sectionId: String = "",
        includeEnded: Boolean = false,
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        if (!AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            AdminAuthClient.listAudioRooms(
                token = session.token,
                sectionType = sectionType,
                sectionId = sectionId,
                includeEnded = includeEnded,
                overrideBaseUrl = overrideBaseUrl
            ).onSuccess { list ->
                if (sectionType == null && sectionId.isBlank()) {
                    _audioRooms.value = list
                } else {
                    val others = _audioRooms.value.filterNot { item ->
                        (sectionType == null || item.sectionType == sectionType) &&
                            (sectionId.isBlank() || item.sectionId == sectionId)
                    }
                    _audioRooms.value = (list + others).distinctByNormalizedId { it.id }
                }
                val activeId = _activeAudioRoom.value?.id
                if (!activeId.isNullOrBlank()) {
                    list.firstOrNull { it.id == activeId }?.let { updated ->
                        _activeAudioRoom.value = updated
                    }
                }
            }
        }
    }

    fun createAudioRoom(
        title: String,
        description: String = "",
        sectionType: SectionType,
        sectionId: String = "",
        sectionTitle: String = "",
        accessLevel: AudioRoomAccessLevel = AudioRoomAccessLevel.PUBLIC,
        overrideBaseUrl: String? = null,
        onCreated: (AudioRoomItem) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            _toastMessage.tryEmit("برای ایجاد اتاق صوتی زنده ابتدا وارد شوید.")
            return
        }
        viewModelScope.launch {
            AdminAuthClient.createAudioRoom(
                token = session.token,
                title = title,
                description = description,
                sectionType = sectionType,
                sectionId = sectionId,
                sectionTitle = sectionTitle,
                accessLevel = accessLevel,
                overrideBaseUrl = overrideBaseUrl
            ).fold(
                onSuccess = { bundle ->
                    val room = bundle.room
                    _audioRooms.value = (listOf(room) + _audioRooms.value).distinctByNormalizedId { it.id }
                    _activeAudioRoom.value = room
                    startLiveAudioTransport(bundle, overrideBaseUrl)
                    _toastMessage.tryEmit("اتاق صوتی «${room.title}» با موفقیت راه‌اندازی شد.")
                    onCreated(room)
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ایجاد اتاق صوتی ناموفق بود.")
                }
            )
        }
    }

    fun joinAudioRoom(
        roomId: String,
        overrideBaseUrl: String? = null,
        onJoined: () -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            _toastMessage.tryEmit("برای ورود به اتاق صوتی ابتدا وارد حساب کاربری خود شوید.")
            return
        }
        viewModelScope.launch {
            AdminAuthClient.joinAudioRoom(
                token = session.token,
                roomId = roomId,
                overrideBaseUrl = overrideBaseUrl
            ).fold(
                onSuccess = { bundle ->
                    _activeAudioRoom.value = bundle.room
                    _audioRooms.value = (_audioRooms.value.map {
                        if (it.id == bundle.room.id) bundle.room else it
                    }).ifEmpty { listOf(bundle.room) }
                    startLiveAudioTransport(bundle, overrideBaseUrl)
                    onJoined()
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "ورود به اتاق صوتی مجاز نیست یا با خطا مواجه شد.")
                }
            )
        }
    }

    private fun startLiveAudioTransport(
        bundle: com.example.data.model.AudioRoomJoinBundle,
        overrideBaseUrl: String? = null
    ) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl) ?: return
        val session = _portalSession.value
        liveAudioRoomManager?.startSession(
            baseUrl = baseUrl,
            token = session.token,
            joinBundle = bundle,
            currentUserId = session.userId,
            onRoomUpdated = { updatedRoom ->
                _activeAudioRoom.value = updatedRoom
                _audioRooms.value = _audioRooms.value.map { if (it.id == updatedRoom.id) updatedRoom else it }
            },
            onRoomEndedOrKicked = { reason ->
                _activeAudioRoom.value = null
                refreshAudioRooms(overrideBaseUrl = overrideBaseUrl)
                _toastMessage.tryEmit(reason)
            }
        )
    }

    fun leaveAudioRoom(overrideBaseUrl: String? = null) {
        val roomId = _activeAudioRoom.value?.id ?: return
        val session = _portalSession.value
        liveAudioRoomManager?.stopSession()
        _activeAudioRoom.value = null
        if (session.authenticated && session.token.isNotBlank() && AdminAuthClient.isConfigured(overrideBaseUrl)) {
            viewModelScope.launch {
                AdminAuthClient.leaveAudioRoom(session.token, roomId, overrideBaseUrl)
                refreshAudioRooms(overrideBaseUrl = overrideBaseUrl)
            }
        }
    }

    fun toggleAudioHandRaise(overrideBaseUrl: String? = null) {
        val room = _activeAudioRoom.value ?: return
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        val me = room.participants.firstOrNull { it.userId == session.userId } ?: return
        val nextRaised = !me.handRaised
        viewModelScope.launch {
            AdminAuthClient.requestToSpeakInAudioRoom(
                token = session.token,
                roomId = room.id,
                raised = nextRaised,
                overrideBaseUrl = overrideBaseUrl
            ).fold(
                onSuccess = { updated ->
                    _activeAudioRoom.value = updated
                    _toastMessage.tryEmit(if (nextRaised) "درخواست صحبت (دست بالا) ارسال شد." else "درخواست صحبت لغو شد.")
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "تغییر وضعیت دست بالا ناموفق بود.")
                }
            )
        }
    }

    fun toggleAudioMic(overrideBaseUrl: String? = null) {
        val room = _activeAudioRoom.value ?: return
        val session = _portalSession.value
        val me = room.participants.firstOrNull { it.userId == session.userId } ?: return
        if (!me.canSpeak || me.isServerMuted) {
            _toastMessage.tryEmit(
                if (me.isServerMuted) "میکروفون شما توسط مدیر اتاق بسته شده است."
                else "ابتدا باید توسط مدیر اتاق به‌عنوان سخنران تأیید شوید."
            )
            return
        }
        val nextMicOn = !me.isMicOn
        liveAudioRoomManager?.updateMicState(nextMicOn, me.canSpeak, me.isServerMuted)
        viewModelScope.launch {
            AdminAuthClient.updateAudioRoomMicState(
                token = session.token,
                roomId = room.id,
                micOn = nextMicOn,
                overrideBaseUrl = overrideBaseUrl
            ).fold(
                onSuccess = { updated ->
                    _activeAudioRoom.value = updated
                },
                onFailure = { err ->
                    liveAudioRoomManager?.updateMicState(false, me.canSpeak, me.isServerMuted)
                    _toastMessage.tryEmit(err.localizedMessage ?: "تغییر وضعیت میکروفون مجاز نیست.")
                }
            )
        }
    }

    fun toggleAudioSpeakerphone() {
        liveAudioRoomManager?.toggleSpeakerphone()
    }

    fun clearAudioServerWarning() {
        liveAudioRoomManager?.clearWarning()
        _audioServerWarning.value = null
    }

    fun moderateAudioParticipant(
        targetUserId: String = "",
        action: AudioModerationAction,
        overrideBaseUrl: String? = null
    ) {
        val room = _activeAudioRoom.value ?: return
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        viewModelScope.launch {
            AdminAuthClient.moderateAudioRoomParticipant(
                token = session.token,
                roomId = room.id,
                targetUserId = targetUserId,
                action = action,
                overrideBaseUrl = overrideBaseUrl
            ).fold(
                onSuccess = { updated ->
                    if (action == AudioModerationAction.END_ROOM || updated.status == AudioRoomStatus.ENDED) {
                        liveAudioRoomManager?.stopSession()
                        _activeAudioRoom.value = null
                        refreshAudioRooms(overrideBaseUrl = overrideBaseUrl)
                        _toastMessage.tryEmit("جلسه صوتی زنده پایان یافت.")
                    } else {
                        _activeAudioRoom.value = updated
                        _toastMessage.tryEmit("عملیات «${action.persianLabel}» انجام شد.")
                    }
                },
                onFailure = { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "اجرای دستور مدیریتی اتاق ناموفق بود.")
                }
            )
        }
    }

    // --- PHASE 4: DEDICATED SOCIAL SPACES ---

    fun loadSocialSpace(
        sectionType: String,
        sectionId: String,
        forceRefresh: Boolean = false,
        overrideBaseUrl: String? = null
    ) {
        val type = SocialSpaceIdUtils.normalizeSectionType(sectionType)
        val key = SocialSpaceIdUtils.spaceKey(type, sectionId)
        val prev = _socialSpaceState.value
        val sameSpace = prev.activeSpaceKey == key
        if (!forceRefresh && sameSpace && prev.isLoading) return
        val session = _portalSession.value
        val fallback = SocialSpaceLocalFallback.build(
            sectionType = type,
            sectionId = sectionId,
            session = session,
            houses = houses.value,
            venues = venues.value,
            clubs = clubs.value,
            organizations = organizations.value,
            categories = categories.value,
            sectionMemberships = _sectionMemberships.value,
            spaceMemberships = spaceMemberships.value,
            orgMemberships = orgMemberships.value,
            chatMessages = chatMessages.value,
            pinnedByRoom = _pinnedChatMessageByRoom.value,
            previousState = prev
        )
        _socialSpaceState.value = if (sameSpace && prev.overview != null) {
            prev.copy(isLoading = true, errorMessage = "")
        } else {
            fallback.copy(isLoading = true)
        }
        if (!AdminAuthClient.isConfigured(overrideBaseUrl)) {
            _socialSpaceState.value = fallback
            return
        }
        val token = session.token.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            val overviewRes = SocialSpaceApiClient.getOverview(token, type, sectionId, overrideBaseUrl)
            overviewRes.fold(
                onSuccess = { ov ->
                    val authorized = repository.community.serverAuthorizedSocialSpaceRooms.toMutableSet()
                    if (session.userId.isNotBlank()) {
                        if (ov.permissions.canPostPublicChat && ov.publicRoomId.isNotBlank()) {
                            authorized.add("${session.userId}|${ov.publicRoomId}")
                        }
                        if (ov.permissions.canPostManagerChat && ov.managerRoomId.isNotBlank()) {
                            authorized.add("${session.userId}|${ov.managerRoomId}")
                        } else {
                            repository.community.clearCachedRoomMessages(SocialSpaceIdUtils.managerRoomIdForSpace(type, sectionId))
                        }
                    }
                    repository.community.serverAuthorizedSocialSpaceRooms = authorized
                    val nextPins = _pinnedChatMessageByRoom.value.toMutableMap()
                    ov.pinnedPublicMessageIds.firstOrNull()?.let { nextPins[ov.publicRoomId] = it } ?: nextPins.remove(ov.publicRoomId)
                    if (ov.managerRoomId.isNotBlank()) {
                        ov.pinnedManagerMessageIds.firstOrNull()?.let { nextPins[ov.managerRoomId] = it } ?: nextPins.remove(ov.managerRoomId)
                    }
                    _pinnedChatMessageByRoom.value = nextPins

                    val membersRes = SocialSpaceApiClient.listMembers(token, type, sectionId, overrideBaseUrl = overrideBaseUrl).getOrNull()
                    val annRes = SocialSpaceApiClient.listAnnouncements(token, type, sectionId, overrideBaseUrl).getOrNull()
                    val contentRes = SocialSpaceApiClient.listContent(token, type, sectionId, overrideBaseUrl).getOrNull()
                    val mediaRes = SocialSpaceApiClient.listMediaAndFiles(token, type, sectionId, overrideBaseUrl = overrideBaseUrl).getOrNull()
                    val cur = _socialSpaceState.value
                    _socialSpaceState.value = SocialSpaceUiState(
                        activeSpaceKey = ov.spaceKey.ifBlank { key },
                        isLoading = false,
                        isMutating = false,
                        isOfflineFallback = false,
                        errorMessage = "",
                        overview = ov,
                        members = membersRes?.members ?: if (cur.activeSpaceKey == key) cur.members else emptyList(),
                        pendingRequests = membersRes?.pendingRequests ?: emptyList(),
                        blockedMembers = membersRes?.blockedMembers ?: emptyList(),
                        announcements = annRes ?: if (cur.activeSpaceKey == key) cur.announcements else emptyList(),
                        exclusiveItems = contentRes?.first ?: if (cur.activeSpaceKey == key) cur.exclusiveItems else emptyList(),
                        lockedExclusiveCount = contentRes?.second ?: 0,
                        mediaItems = mediaRes?.media ?: fallback.mediaItems,
                        fileItems = mediaRes?.files ?: fallback.fileItems
                    )
                },
                onFailure = { err ->
                    _socialSpaceState.value = fallback.copy(
                        isLoading = false,
                        isOfflineFallback = true,
                        errorMessage = err.localizedMessage.orEmpty()
                    )
                }
            )
        }
    }

    private fun runSocialSpaceMutation(
        sectionType: String,
        sectionId: String,
        successMessage: String,
        refreshMemberships: Boolean = false,
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null,
        block: suspend (token: String) -> Result<*>
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            _toastMessage.tryEmit("برای انجام این عملیات ابتدا وارد حساب کاربری خود شوید.")
            onDone?.invoke(false)
            return
        }
        _socialSpaceState.value = _socialSpaceState.value.copy(isMutating = true)
        viewModelScope.launch {
            block(session.token).fold(
                onSuccess = {
                    _toastMessage.tryEmit(successMessage)
                    if (refreshMemberships) refreshSectionMemberships(overrideBaseUrl = overrideBaseUrl)
                    loadSocialSpace(sectionType, sectionId, forceRefresh = true, overrideBaseUrl = overrideBaseUrl)
                    onDone?.invoke(true)
                },
                onFailure = { err ->
                    _socialSpaceState.value = _socialSpaceState.value.copy(isMutating = false)
                    _toastMessage.tryEmit(err.localizedMessage ?: "اجرای عملیات ناموفق بود.")
                    onDone?.invoke(false)
                }
            )
        }
    }

    fun updateSocialSpaceInfo(
        sectionType: String,
        sectionId: String,
        patch: org.json.JSONObject,
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) = runSocialSpaceMutation(sectionType, sectionId, "اطلاعات مجموعه با موفقیت به‌روزرسانی شد.", overrideBaseUrl = overrideBaseUrl, onDone = onDone) { token ->
        SocialSpaceApiClient.updateInfo(token, sectionType, sectionId, patch, overrideBaseUrl)
    }

    fun joinOrRequestSocialSpace(
        sectionType: String,
        sectionId: String,
        sectionTitle: String = "",
        note: String = "",
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) = runSocialSpaceMutation(sectionType, sectionId, "درخواست عضویت شما ثبت شد.", refreshMemberships = true, overrideBaseUrl = overrideBaseUrl, onDone = onDone) { token ->
        SocialSpaceApiClient.joinOrRequest(token, sectionType, sectionId, sectionTitle, note, overrideBaseUrl)
    }

    fun leaveSocialSpace(
        sectionType: String,
        sectionId: String,
        reason: String = "",
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) = runSocialSpaceMutation(sectionType, sectionId, "از مجموعه خارج شدید.", refreshMemberships = true, overrideBaseUrl = overrideBaseUrl, onDone = onDone) { token ->
        SocialSpaceApiClient.leave(token, sectionType, sectionId, reason, overrideBaseUrl).onSuccess {
            repository.community.clearCachedRoomMessages(SocialSpaceIdUtils.managerRoomIdForSpace(sectionType, sectionId))
        }
    }

    fun updateSocialSpaceMemberRole(
        sectionType: String,
        sectionId: String,
        targetUserId: String,
        roleWireValue: String,
        customTitle: String = "",
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) = runSocialSpaceMutation(sectionType, sectionId, "سطح دسترسی عضو به‌روزرسانی شد.", overrideBaseUrl = overrideBaseUrl, onDone = onDone) { token ->
        SocialSpaceApiClient.updateMemberRole(token, sectionType, sectionId, targetUserId, roleWireValue, customTitle, overrideBaseUrl)
    }

    fun removeSocialSpaceMember(
        sectionType: String,
        sectionId: String,
        targetUserId: String,
        reason: String = "",
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) = runSocialSpaceMutation(sectionType, sectionId, "عضو از مجموعه حذف شد.", refreshMemberships = true, overrideBaseUrl = overrideBaseUrl, onDone = onDone) { token ->
        SocialSpaceApiClient.removeMember(token, sectionType, sectionId, targetUserId, reason, overrideBaseUrl)
    }

    fun setSocialSpaceMemberBlock(
        sectionType: String,
        sectionId: String,
        targetUserId: String,
        blocked: Boolean,
        reason: String = "",
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) = runSocialSpaceMutation(
        sectionType,
        sectionId,
        if (blocked) "کاربر در این مجموعه مسدود شد." else "مسدودیت کاربر برطرف شد.",
        overrideBaseUrl = overrideBaseUrl,
        onDone = onDone
    ) { token ->
        SocialSpaceApiClient.setMemberBlock(token, sectionType, sectionId, targetUserId, blocked, reason, overrideBaseUrl)
    }

    fun reviewSocialSpaceMembershipRequest(
        sectionType: String,
        sectionId: String,
        membershipId: String,
        action: String,
        note: String = "",
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) = runSocialSpaceMutation(
        sectionType,
        sectionId,
        if (action.equals("APPROVE", true)) "درخواست عضویت تأیید شد." else "وضعیت درخواست عضویت به‌روزرسانی شد.",
        refreshMemberships = true,
        overrideBaseUrl = overrideBaseUrl,
        onDone = onDone
    ) { token ->
        SocialSpaceApiClient.reviewMembershipRequest(token, sectionType, sectionId, membershipId, action, note, overrideBaseUrl)
    }

    fun createSocialSpaceAnnouncement(
        sectionType: String,
        sectionId: String,
        title: String,
        body: String,
        attachmentUrl: String = "",
        attachmentName: String = "",
        attachmentMime: String = "",
        isPinned: Boolean = false,
        alsoPostToChat: Boolean = true,
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) = runSocialSpaceMutation(sectionType, sectionId, "اطلاعیه با موفقیت منتشر شد.", overrideBaseUrl = overrideBaseUrl, onDone = onDone) { token ->
        SocialSpaceApiClient.createAnnouncement(
            token, sectionType, sectionId, title, body, attachmentUrl, attachmentName, attachmentMime, isPinned, alsoPostToChat, overrideBaseUrl
        ).onSuccess {
            if (alsoPostToChat) {
                refreshChatRoomMessages(SocialSpaceIdUtils.publicRoomIdForSpace(sectionType, sectionId))
            }
        }
    }

    fun toggleSocialSpaceAnnouncementPin(
        sectionType: String,
        sectionId: String,
        announcementId: String,
        pinned: Boolean,
        overrideBaseUrl: String? = null
    ) = runSocialSpaceMutation(
        sectionType,
        sectionId,
        if (pinned) "اطلاعیه سنجاق شد." else "سنجاق اطلاعیه برداشته شد.",
        overrideBaseUrl = overrideBaseUrl
    ) { token ->
        SocialSpaceApiClient.updateAnnouncement(
            token, sectionType, sectionId, announcementId, org.json.JSONObject().put("isPinned", pinned), overrideBaseUrl
        )
    }

    fun deleteSocialSpaceAnnouncement(
        sectionType: String,
        sectionId: String,
        announcementId: String,
        overrideBaseUrl: String? = null
    ) = runSocialSpaceMutation(sectionType, sectionId, "اطلاعیه حذف شد.", overrideBaseUrl = overrideBaseUrl) { token ->
        SocialSpaceApiClient.deleteAnnouncement(token, sectionType, sectionId, announcementId, overrideBaseUrl)
    }

    fun createSocialSpaceContent(
        sectionType: String,
        sectionId: String,
        title: String,
        body: String = "",
        contentType: String = "POST",
        mediaUrl: String = "",
        fileName: String = "",
        fileMime: String = "",
        membersOnly: Boolean = true,
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) = runSocialSpaceMutation(sectionType, sectionId, "محتوای اختصاصی ثبت شد.", overrideBaseUrl = overrideBaseUrl, onDone = onDone) { token ->
        SocialSpaceApiClient.createContent(
            token, sectionType, sectionId, title, body, contentType, mediaUrl, fileName, fileMime, membersOnly, overrideBaseUrl
        )
    }

    fun deleteSocialSpaceContent(
        sectionType: String,
        sectionId: String,
        contentId: String,
        overrideBaseUrl: String? = null
    ) = runSocialSpaceMutation(sectionType, sectionId, "محتوا حذف شد.", overrideBaseUrl = overrideBaseUrl) { token ->
        SocialSpaceApiClient.deleteContent(token, sectionType, sectionId, contentId, overrideBaseUrl)
    }

    // --- SOCIAL EVENTS & CALENDAR ---
    private val _socialEventDetailsById = MutableStateFlow<Map<String, com.example.data.model.SocialEventDetailPayload>>(emptyMap())
    val socialEventDetailsById: StateFlow<Map<String, com.example.data.model.SocialEventDetailPayload>> =
        _socialEventDetailsById.asStateFlow()

    private val _socialEventAttendees = MutableStateFlow<List<com.example.data.model.SocialEventAttendee>>(emptyList())
    val socialEventAttendees: StateFlow<List<com.example.data.model.SocialEventAttendee>> =
        _socialEventAttendees.asStateFlow()

    private val _socialEventsBusy = MutableStateFlow(false)
    val socialEventsBusy: StateFlow<Boolean> = _socialEventsBusy.asStateFlow()

    private fun mergeSocialEventPayload(payload: com.example.data.model.SocialEventDetailPayload) {
        if (payload.event.id.isNotBlank()) {
            repository.upsertLocalEvent(payload.event)
            _socialEventDetailsById.value = _socialEventDetailsById.value + (payload.event.id to payload)
        }
        payload.linkedTimer?.let { timer ->
            if (timer.id.isNotBlank()) {
                repository.community.upsertLocalEventTimer(timer)
            }
        }
    }

    fun refreshSocialEvents(
        sectionType: String = "",
        sectionId: String = "",
        bucket: String = "ALL",
        year: Int = 0,
        month: Int = 0,
        overrideBaseUrl: String? = null
    ) {
        viewModelScope.launch {
            val token = _portalSession.value.token.ifBlank { null }
            com.example.auth.SocialEventApiClient.listEvents(
                token = token,
                sectionType = sectionType,
                sectionId = sectionId,
                bucket = bucket,
                year = year,
                month = month,
                overrideBaseUrl = overrideBaseUrl
            ).onSuccess { list ->
                val mapUpdate = LinkedHashMap<String, com.example.data.model.SocialEventDetailPayload>()
                list.forEach { payload ->
                    if (payload.event.id.isNotBlank()) {
                        repository.upsertLocalEvent(payload.event)
                        mapUpdate[payload.event.id] = payload
                    }
                    payload.linkedTimer?.let { timer ->
                        if (timer.id.isNotBlank()) repository.community.upsertLocalEventTimer(timer)
                    }
                }
                if (mapUpdate.isNotEmpty()) {
                    _socialEventDetailsById.value = _socialEventDetailsById.value + mapUpdate
                }
            }
        }
    }

    fun loadSocialEventDetail(eventId: String, overrideBaseUrl: String? = null) {
        if (eventId.isBlank()) return
        viewModelScope.launch {
            val token = _portalSession.value.token.ifBlank { null }
            com.example.auth.SocialEventApiClient.getEventDetail(token, eventId, overrideBaseUrl)
                .onSuccess { mergeSocialEventPayload(it) }
        }
    }

    fun createSocialEvent(
        sectionType: String,
        sectionId: String,
        request: com.example.data.model.SocialEventUpsertRequest,
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) {
        val token = _portalSession.value.token
        if (token.isBlank()) {
            _toastMessage.tryEmit("برای ایجاد رویداد ابتدا وارد حساب کاربری شوید.")
            onDone?.invoke(false)
            return
        }
        viewModelScope.launch {
            _socialEventsBusy.value = true
            com.example.auth.SocialEventApiClient.createEvent(token, sectionType, sectionId, request, overrideBaseUrl)
                .onSuccess { res ->
                    repository.upsertLocalEvent(res.event)
                    res.linkedTimer?.let { repository.community.upsertLocalEventTimer(it) }
                    _socialEventDetailsById.value = _socialEventDetailsById.value + (
                        res.event.id to com.example.data.model.SocialEventDetailPayload(
                            event = res.event,
                            linkedTimer = res.linkedTimer,
                            rsvpSummary = com.example.data.model.SocialEventRsvpSummary(
                                maxCapacity = res.event.maxCapacity,
                                remainingCapacity = if (res.event.maxCapacity > 0) res.event.maxCapacity else -1
                            ),
                            canManage = true
                        )
                    )
                    _toastMessage.tryEmit("رویداد «${res.event.title}» با شمارنده معکوس اختصاصی ثبت شد.")
                    onDone?.invoke(true)
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "ثبت رویداد انجام نشد.")
                    onDone?.invoke(false)
                }
            _socialEventsBusy.value = false
        }
    }

    fun updateSocialEvent(
        eventId: String,
        request: com.example.data.model.SocialEventUpsertRequest,
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) {
        val token = _portalSession.value.token
        if (token.isBlank()) {
            _toastMessage.tryEmit("برای ویرایش رویداد ابتدا وارد حساب کاربری شوید.")
            onDone?.invoke(false)
            return
        }
        viewModelScope.launch {
            _socialEventsBusy.value = true
            com.example.auth.SocialEventApiClient.updateEvent(token, eventId, request, overrideBaseUrl)
                .onSuccess { res ->
                    repository.upsertLocalEvent(res.event)
                    res.linkedTimer?.let { repository.community.upsertLocalEventTimer(it) }
                    loadSocialEventDetail(eventId, overrideBaseUrl)
                    val notifiedNote = if (res.notifiedCount > 0) " (${res.notifiedCount} نفر مطلع شدند)" else ""
                    _toastMessage.tryEmit("رویداد به‌روزرسانی شد$notifiedNote.")
                    onDone?.invoke(true)
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "ویرایش رویداد انجام نشد.")
                    onDone?.invoke(false)
                }
            _socialEventsBusy.value = false
        }
    }

    fun cancelSocialEvent(
        eventId: String,
        reason: String,
        notifyRegistrants: Boolean = true,
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) {
        val token = _portalSession.value.token
        if (token.isBlank()) {
            _toastMessage.tryEmit("برای لغو رویداد ابتدا وارد حساب کاربری شوید.")
            onDone?.invoke(false)
            return
        }
        viewModelScope.launch {
            _socialEventsBusy.value = true
            com.example.auth.SocialEventApiClient.cancelEvent(token, eventId, reason, notifyRegistrants, overrideBaseUrl)
                .onSuccess { res ->
                    repository.upsertLocalEvent(res.event)
                    res.linkedTimer?.let { repository.community.upsertLocalEventTimer(it) }
                    loadSocialEventDetail(eventId, overrideBaseUrl)
                    val notifiedNote = if (res.notifiedCount > 0) " و به ${res.notifiedCount} نفر اعلان ارسال شد" else ""
                    _toastMessage.tryEmit("رویداد لغو شد$notifiedNote.")
                    onDone?.invoke(true)
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "لغو رویداد انجام نشد.")
                    onDone?.invoke(false)
                }
            _socialEventsBusy.value = false
        }
    }

    fun rsvpToSocialEvent(
        eventId: String,
        rsvpStatus: com.example.data.model.SocialEventRsvpStatus,
        note: String = "",
        overrideBaseUrl: String? = null,
        onDone: ((Boolean) -> Unit)? = null
    ) {
        val token = _portalSession.value.token
        if (token.isBlank()) {
            _toastMessage.tryEmit("برای ثبت وضعیت حضور ابتدا وارد حساب کاربری شوید.")
            onDone?.invoke(false)
            return
        }
        viewModelScope.launch {
            _socialEventsBusy.value = true
            com.example.auth.SocialEventApiClient.rsvp(token, eventId, rsvpStatus.key, note, overrideBaseUrl)
                .onSuccess { (savedStatus, summary) ->
                    val current = _socialEventDetailsById.value
                    val prev = current[eventId]
                    if (prev != null) {
                        _socialEventDetailsById.value = current + (eventId to prev.copy(myRsvpStatus = savedStatus, rsvpSummary = summary))
                    }
                    _toastMessage.tryEmit("وضعیت حضور شما ثبت شد: ${rsvpStatus.labelFa}")
                    onDone?.invoke(true)
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "ثبت وضعیت حضور انجام نشد.")
                    onDone?.invoke(false)
                }
            _socialEventsBusy.value = false
        }
    }

    fun loadSocialEventAttendees(
        eventId: String,
        statusFilter: String = "ALL",
        overrideBaseUrl: String? = null
    ) {
        val token = _portalSession.value.token
        if (token.isBlank()) return
        viewModelScope.launch {
            _socialEventsBusy.value = true
            com.example.auth.SocialEventApiClient.listAttendees(token, eventId, statusFilter, overrideBaseUrl)
                .onSuccess { (summary, list) ->
                    _socialEventAttendees.value = list
                    val current = _socialEventDetailsById.value
                    val prev = current[eventId]
                    if (prev != null) {
                        _socialEventDetailsById.value = current + (eventId to prev.copy(rsvpSummary = summary))
                    }
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "دریافت فهرست شرکت‌کنندگان انجام نشد.")
                }
            _socialEventsBusy.value = false
        }
    }

    fun manageSocialEventAttendee(
        eventId: String,
        targetUserId: String,
        action: String,
        note: String = "",
        overrideBaseUrl: String? = null
    ) {
        val token = _portalSession.value.token
        if (token.isBlank()) return
        viewModelScope.launch {
            _socialEventsBusy.value = true
            com.example.auth.SocialEventApiClient.manageAttendee(token, eventId, targetUserId, action, note, overrideBaseUrl)
                .onSuccess { summary ->
                    val current = _socialEventDetailsById.value
                    val prev = current[eventId]
                    if (prev != null) {
                        _socialEventDetailsById.value = current + (eventId to prev.copy(rsvpSummary = summary))
                    }
                    loadSocialEventAttendees(eventId, "ALL", overrideBaseUrl)
                    _toastMessage.tryEmit("وضعیت شرکت‌کننده به‌روزرسانی شد.")
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "به‌روزرسانی وضعیت شرکت‌کننده انجام نشد.")
                }
            _socialEventsBusy.value = false
        }
    }

    // --- Unified Membership, 30-day Subscription & Expert Approval ---
    fun refreshMyUnifiedMemberships(overrideBaseUrl: String? = null) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl) ?: return
        val session = _portalSession.value
        val token = session.token
        if (token.isBlank() || session.isAdminSession) return
        viewModelScope.launch {
            _unifiedMembershipLoading.value = true
            try {
                UnifiedMembershipApiClient.fetchMyMemberships(baseUrl, token)
                    .onSuccess { overview -> _myUnifiedMemberships.value = overview }
            } finally {
                _unifiedMembershipLoading.value = false
            }
        }
    }

    private fun syncLocalProfileIdentityIfIncomplete(
        firstName: String = "",
        lastName: String = "",
        userName: String = "",
        phone: String = "",
        confirmOverwrite: Boolean = false
    ) {
        val cur = _portalSession.value
        if (!cur.authenticated) return
        val nameParts = userName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val inFirst = firstName.trim().ifBlank {
            if (nameParts.size >= 2) nameParts.first() else userName.trim()
        }
        val inLast = lastName.trim().ifBlank {
            if (nameParts.size >= 2) nameParts.drop(1).joinToString(" ") else ""
        }
        val inPhone = com.example.util.IdentityValidators.normalizeIranianMobile(phone).orEmpty()

        val nextFirst = if (cur.firstName.isBlank() || confirmOverwrite) inFirst.ifBlank { cur.firstName } else cur.firstName
        val nextLast = if (cur.lastName.isBlank() || confirmOverwrite) inLast.ifBlank { cur.lastName } else cur.lastName
        val nextPhone = if (cur.phone.isBlank() || confirmOverwrite) inPhone.ifBlank { cur.phone } else cur.phone
        val nextDisplay = listOf(nextFirst, nextLast).filter { it.isNotBlank() }.joinToString(" ")
            .ifBlank { cur.displayName }

        if (nextFirst != cur.firstName || nextLast != cur.lastName || nextPhone != cur.phone || nextDisplay != cur.displayName) {
            val missing = com.example.util.IdentityValidators.computeMissingIdentityFields(
                firstName = nextFirst,
                lastName = nextLast,
                phone = nextPhone,
                isAdminSession = cur.isAdminSession
            )
            val updated = cur.copy(
                firstName = nextFirst,
                lastName = nextLast,
                displayName = nextDisplay,
                phone = nextPhone,
                identityComplete = missing.isEmpty(),
                missingIdentityFields = missing,
                isProfileComplete = missing.isEmpty(),
                isProfileCreated = cur.isProfileCreated || nextFirst.isNotBlank() || nextLast.isNotBlank()
            )
            _portalSession.value = updated
            if (updated.token.isNotBlank()) {
                viewModelScope.launch {
                    preferencesRepository?.saveSessionJson(updated)
                }
            }
        }
    }

    fun submitUnifiedMembershipRequest(
        entitlementKey: String,
        source: String = "APP",
        note: String = "",
        targetRef: String = "",
        requestKind: String = "MEMBERSHIP",
        confirmProfileOverwrite: Boolean = false,
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null,
        ensemblePath: com.example.data.model.BandSelectionPath? = null,
        overrideBaseUrl: String? = null,
        onResult: (Result<UnifiedMembershipRecord>) -> Unit = {}
    ) {
        if (_unifiedMembershipSubmitting.value) {
            onResult(Result.failure(IllegalStateException("درخواست قبلی در حال ارسال است. لطفاً کمی صبر کنید.")))
            return
        }
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
        val session = _portalSession.value
        val token = session.token
        if (baseUrl == null || token.isBlank()) {
            val err = IllegalStateException("برای ثبت درخواست ابتدا وارد حساب کاربری خود شوید.")
            _toastMessage.tryEmit(err.message ?: "خطا")
            onResult(Result.failure(err))
            return
        }
        val snap = applicantProfileSnapshot ?: session.toApplicantSnapshot()
        val resolvedTarget = ensemblePath?.pathId?.takeIf { it.isNotBlank() } ?: targetRef.trim()
        viewModelScope.launch {
            _unifiedMembershipSubmitting.value = true
            try {
                val res = if (requestKind.equals("RENEWAL", ignoreCase = true)) {
                    UnifiedMembershipApiClient.submitRenewal(
                        baseUrl = baseUrl,
                        token = token,
                        entitlementKey = entitlementKey,
                        source = source,
                        note = note,
                        targetRef = resolvedTarget,
                        confirmProfileOverwrite = confirmProfileOverwrite,
                        applicantProfileSnapshot = snap,
                        ensemblePath = ensemblePath
                    )
                } else {
                    UnifiedMembershipApiClient.submitRequest(
                        baseUrl = baseUrl,
                        token = token,
                        entitlementKey = entitlementKey,
                        source = source,
                        note = note,
                        targetRef = resolvedTarget,
                        requestKind = requestKind,
                        confirmProfileOverwrite = confirmProfileOverwrite,
                        applicantProfileSnapshot = snap,
                        ensemblePath = ensemblePath
                    )
                }
                res.onSuccess { record ->
                    syncLocalProfileIdentityIfIncomplete(
                        firstName = snap.firstName,
                        lastName = snap.lastName,
                        userName = snap.fullName,
                        phone = snap.phone,
                        confirmOverwrite = confirmProfileOverwrite
                    )
                    val scopeTitle = record.pathBreadcrumbFa.ifBlank { record.entitlementTitleFa }
                    val msg = when {
                        record.requestKind.equals("RENEWAL", ignoreCase = true) ->
                            "درخواست تمدید «$scopeTitle» ثبت شد و پس از تأیید کارشناس اعمال می‌شود."
                        record.status == "ACTIVE" ->
                            "عضویت «$scopeTitle» با موفقیت فعال شد."
                        else ->
                            "درخواست عضویت «$scopeTitle» ثبت شد و در انتظار بررسی کارشناس است."
                    }
                    _toastMessage.tryEmit(msg)
                    refreshMyUnifiedMemberships(overrideBaseUrl)
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "ثبت درخواست انجام نشد.")
                }
                onResult(res)
            } finally {
                _unifiedMembershipSubmitting.value = false
            }
        }
    }

    fun submitUnifiedRenewalRequest(
        entitlementKey: String,
        source: String = "APP",
        note: String = "",
        targetRef: String = "",
        confirmProfileOverwrite: Boolean = false,
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null,
        ensemblePath: com.example.data.model.BandSelectionPath? = null,
        overrideBaseUrl: String? = null,
        onResult: (Result<UnifiedMembershipRecord>) -> Unit = {}
    ) {
        submitUnifiedMembershipRequest(
            entitlementKey = entitlementKey,
            source = source,
            note = note,
            targetRef = targetRef,
            requestKind = "RENEWAL",
            confirmProfileOverwrite = confirmProfileOverwrite,
            applicantProfileSnapshot = applicantProfileSnapshot,
            ensemblePath = ensemblePath,
            overrideBaseUrl = overrideBaseUrl,
            onResult = onResult
        )
    }

    fun refreshAdminUnifiedMemberships(
        category: String = "ALL",
        status: String = "ALL",
        query: String = "",
        pillarId: String = "",
        categoryId: String = "",
        subCategoryId: String = "",
        ageGroupKey: String = "",
        requestKind: String = "",
        entitlementKey: String = "",
        pathId: String = "",
        sortBy: String = "newest",
        overrideBaseUrl: String? = null
    ) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl) ?: return
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) return
        viewModelScope.launch {
            _unifiedMembershipLoading.value = true
            try {
                UnifiedMembershipApiClient.fetchAdminMemberships(
                    baseUrl = baseUrl,
                    token = session.token,
                    category = category,
                    status = status,
                    query = query,
                    pillarId = pillarId,
                    categoryId = categoryId,
                    subCategoryId = subCategoryId,
                    ageGroupKey = ageGroupKey,
                    requestKind = requestKind,
                    entitlementKey = entitlementKey,
                    pathId = pathId,
                    sortBy = sortBy
                ).onSuccess { overview ->
                    _adminUnifiedMemberships.value = overview
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "دریافت فهرست عضویت‌ها انجام نشد.")
                }
            } finally {
                _unifiedMembershipLoading.value = false
            }
        }
    }

    fun performAdminUnifiedMembershipAction(
        recordId: String,
        action: String,
        note: String = "",
        durationDays: Int = 30,
        category: String = "ALL",
        query: String = "",
        overrideBaseUrl: String? = null,
        onResult: (Result<UnifiedMembershipRecord>) -> Unit = {}
    ) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl)
        val session = _portalSession.value
        if (baseUrl == null || !session.isAdminSession || session.token.isBlank()) return
        viewModelScope.launch {
            _unifiedMembershipLoading.value = true
            try {
                val res = UnifiedMembershipApiClient.performAdminAction(
                    baseUrl = baseUrl,
                    token = session.token,
                    recordId = recordId,
                    action = action,
                    note = note,
                    durationDays = durationDays
                )
                res.onSuccess { record ->
                    _toastMessage.tryEmit("وضعیت «${record.entitlementTitleFa}» برای ${record.userPhone.ifBlank { record.userName }} به‌روزرسانی شد.")
                    refreshAdminUnifiedMemberships(category = category, query = query, overrideBaseUrl = overrideBaseUrl)
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "انجام عملیات روی عضویت ناموفق بود.")
                }
                onResult(res)
            } finally {
                _unifiedMembershipLoading.value = false
            }
        }
    }

    fun triggerUnifiedMembershipSweep(
        category: String = "ALL",
        query: String = "",
        overrideBaseUrl: String? = null
    ) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl) ?: return
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) return
        viewModelScope.launch {
            _unifiedMembershipLoading.value = true
            try {
                UnifiedMembershipApiClient.triggerLifecycleSweep(baseUrl, session.token)
                    .onSuccess {
                        _toastMessage.tryEmit("بررسی انقضای اشتراک‌ها و ارسال اعلان‌های ۵ روز پایانی انجام شد.")
                        refreshAdminUnifiedMemberships(category = category, query = query, overrideBaseUrl = overrideBaseUrl)
                    }
                    .onFailure { err ->
                        _toastMessage.tryEmit(err.message ?: "بررسی چرخه عمر اشتراک‌ها انجام نشد.")
                    }
            } finally {
                _unifiedMembershipLoading.value = false
            }
        }
    }

    // --- BTMO NETWORK (TRACKS, CENTERS, INDIVIDUALS, REQUESTS, 30-DAY SUBSCRIPTIONS, DISPLAY CONFIG) ---

    fun canAccessBtmoAdmin(): Boolean {
        val s = _portalSession.value
        if (!s.isAdminSession || s.mustChangePassword) return false
        return s.isAdminOrOwner ||
            s.hasPermission("REQUESTS") ||
            s.hasPermission("PAGES") ||
            s.hasPermission("USERS") ||
            s.hasPermission("BTMO_EXPERT") ||
            s.hasPermission("BTMO_REVIEW") ||
            s.hasPermission("BTMO_CONTENT") ||
            s.hasPermission("BTMO_SUBSCRIPTION_ADMIN")
    }

    fun canManageBtmoCatalog(): Boolean {
        val s = _portalSession.value
        if (!s.isAdminSession || s.mustChangePassword) return false
        return s.isAdminOrOwner || s.hasPermission("PAGES") || s.hasPermission("BTMO_CONTENT")
    }

    fun canManageBtmoIndividuals(): Boolean {
        val s = _portalSession.value
        if (!s.isAdminSession || s.mustChangePassword) return false
        return canManageBtmoCatalog() || s.hasPermission("USERS")
    }

    fun canReviewBtmoRequests(): Boolean {
        val s = _portalSession.value
        if (!s.isAdminSession || s.mustChangePassword) return false
        return s.isAdminOrOwner ||
            s.hasPermission("REQUESTS") ||
            s.hasPermission("BTMO_EXPERT") ||
            s.hasPermission("BTMO_REVIEW")
    }

    fun canCorrectBtmoSubscriptions(): Boolean {
        val s = _portalSession.value
        if (!s.isAdminSession || s.mustChangePassword) return false
        return s.isAdminOrOwner || s.hasPermission("BTMO_SUBSCRIPTION_ADMIN")
    }

    fun refreshBtmoPublicAndMyStatus(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        viewModelScope.launch {
            _btmoLoading.value = true
            try {
                if (AdminAuthClient.isConfigured(overrideBaseUrl)) {
                    AdminAuthClient.fetchBtmoPublicOverview(overrideBaseUrl).onSuccess { ov ->
                        _btmoPublicOverview.value = ov
                        preferencesRepository?.saveBtmoPublicOverviewJson(
                            BtmoNetworkJsonMapper.encodePublicOverview(ov).toString()
                        )
                    }
                    if (session.authenticated && session.token.isNotBlank()) {
                        AdminAuthClient.fetchMyBtmoStatus(session.token, overrideBaseUrl).onSuccess { st ->
                            _btmoUserStatus.value = st
                        }
                        refreshBtmoMembershipGate(overrideBaseUrl)
                        refreshMyPerformerApplications(overrideBaseUrl = overrideBaseUrl)
                    }
                }
            } finally {
                _btmoLoading.value = false
            }
        }
    }

    fun submitBtmoNetworkRequest(
        trackType: BtmoTrackType,
        serviceType: BtmoServiceType,
        centerName: String = "",
        applicantName: String = "",
        firstName: String = "",
        lastName: String = "",
        phone: String = "",
        centerId: String = "",
        city: String = "",
        address: String = "",
        roleTitle: String = "",
        instrumentOrField: String = "",
        details: String = "",
        overrideBaseUrl: String? = null,
        onResult: (Result<Pair<BtmoNetworkRequest?, BtmoSubscriptionRecord?>>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            val err = IllegalStateException("برای ثبت درخواست ابتدا وارد حساب کاربری خود شوید.")
            _toastMessage.tryEmit(err.message ?: "")
            onResult(Result.failure(err))
            return
        }
        if (_btmoSubmitting.value) return
        viewModelScope.launch {
            _btmoSubmitting.value = true
            try {
                val clientReqId = "btmo_${trackType.wireValue}_${serviceType.wireValue}_${System.currentTimeMillis()}"
                val snap = session.toApplicantSnapshot(
                    contactNameOverride = applicantName.ifBlank { "$firstName $lastName".trim() },
                    contactPhoneOverride = phone,
                    instrumentOverride = instrumentOrField,
                    cityOverride = city
                )
                val res = AdminAuthClient.submitBtmoRequest(
                    token = session.token,
                    trackType = trackType,
                    serviceType = serviceType,
                    centerName = centerName,
                    applicantName = applicantName,
                    firstName = firstName,
                    lastName = lastName,
                    phone = phone,
                    centerId = centerId,
                    city = city,
                    address = address,
                    roleTitle = roleTitle,
                    instrumentOrField = instrumentOrField,
                    details = details,
                    clientRequestId = clientReqId,
                    applicantProfileSnapshot = snap,
                    overrideBaseUrl = overrideBaseUrl
                )
                res.onSuccess { (req, _) ->
                    val label = req?.categoryLabelFa ?: serviceType.titleFa
                    _toastMessage.tryEmit("$label با موفقیت ثبت شد و برای بررسی به کارشناس BTMO ارسال گردید.")
                    refreshBtmoPublicAndMyStatus(overrideBaseUrl)
                    syncWithBackend(force = true, overrideBaseUrl = overrideBaseUrl)
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "ثبت درخواست BTMO انجام نشد.")
                }
                onResult(res)
            } finally {
                _btmoSubmitting.value = false
            }
        }
    }

    fun requestBtmoIndividualDeletion(
        individualId: String = "",
        reason: String = "",
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        if (_btmoSubmitting.value) return
        viewModelScope.launch {
            _btmoSubmitting.value = true
            try {
                AdminAuthClient.requestBtmoIndividualDeletion(
                    token = session.token,
                    individualId = individualId,
                    reason = reason,
                    overrideBaseUrl = overrideBaseUrl
                ).onSuccess {
                    _toastMessage.tryEmit("درخواست حذف عضویت فردی شما برای بررسی به مدیریت BTMO ارسال شد.")
                    refreshBtmoPublicAndMyStatus(overrideBaseUrl)
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "ارسال درخواست حذف انجام نشد.")
                }
            } finally {
                _btmoSubmitting.value = false
            }
        }
    }

    fun refreshAdminBtmoWorkspace(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!canAccessBtmoAdmin() || session.token.isBlank()) return
        viewModelScope.launch {
            _btmoLoading.value = true
            try {
                AdminAuthClient.fetchAdminBtmoWorkspace(session.token, overrideBaseUrl)
                    .onSuccess { ws ->
                        _btmoAdminWorkspace.value = ws
                        val visibleOverview = BtmoPublicOverview(
                            centers = ws.centers.filter { !it.hidden && !it.deleted }.sortedBy { it.sortOrder },
                            displayConfig = ws.displayConfig.copy(
                                items = ws.displayConfig.items.filter { !it.hidden }.sortedBy { it.sortOrder }
                            ),
                            serverNowMs = ws.serverNowMs
                        )
                        _btmoPublicOverview.value = visibleOverview
                        preferencesRepository?.saveBtmoPublicOverviewJson(
                            BtmoNetworkJsonMapper.encodePublicOverview(visibleOverview).toString()
                        )
                    }
                    .onFailure { err ->
                        _toastMessage.tryEmit(err.message ?: "دریافت اطلاعات مدیریت BTMO انجام نشد.")
                    }
            } finally {
                _btmoLoading.value = false
            }
        }
    }

    fun saveAdminBtmoCenter(
        center: BtmoCenterItem,
        overrideBaseUrl: String? = null,
        onResult: (Result<BtmoCenterItem?>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageBtmoCatalog() || session.token.isBlank()) {
            _toastMessage.tryEmit("شما مجوز مدیریت آموزشگاه‌ها و مراکز BTMO را ندارید.")
            return
        }
        viewModelScope.launch {
            _btmoSubmitting.value = true
            try {
                val res = AdminAuthClient.saveBtmoCenter(session.token, center, overrideBaseUrl)
                res.onSuccess {
                    _toastMessage.tryEmit("اطلاعات مرکز «${center.name}» ذخیره شد.")
                    refreshAdminBtmoWorkspace(overrideBaseUrl)
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "ذخیره اطلاعات مرکز انجام نشد.")
                }
                onResult(res)
            } finally {
                _btmoSubmitting.value = false
            }
        }
    }

    fun moveAdminBtmoCenter(
        centerId: String,
        delta: Int,
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!canManageBtmoCatalog() || session.token.isBlank()) return
        val current = _btmoAdminWorkspace.value.centers.sortedBy { it.sortOrder }.toMutableList()
        val idx = current.indexOfFirst { it.id == centerId }
        val target = idx + delta
        if (idx < 0 || target !in current.indices) return
        val moved = current.removeAt(idx)
        current.add(target, moved)
        val orderedIds = current.map { it.id }
        viewModelScope.launch {
            AdminAuthClient.reorderBtmoCenters(session.token, orderedIds, overrideBaseUrl)
                .onSuccess { refreshAdminBtmoWorkspace(overrideBaseUrl) }
                .onFailure { err -> _toastMessage.tryEmit(err.message ?: "تغییر ترتیب مراکز انجام نشد.") }
        }
    }

    fun deleteAdminBtmoCenter(
        centerId: String,
        reason: String = "",
        overrideBaseUrl: String? = null,
        onResult: (Result<String>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageBtmoCatalog() || session.token.isBlank()) {
            _toastMessage.tryEmit("شما مجوز حذف مرکز BTMO را ندارید.")
            return
        }
        viewModelScope.launch {
            _btmoSubmitting.value = true
            try {
                val res = AdminAuthClient.deleteBtmoCenter(session.token, centerId, reason, overrideBaseUrl)
                res.onSuccess { msg ->
                    _toastMessage.tryEmit(msg)
                    refreshAdminBtmoWorkspace(overrideBaseUrl)
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "حذف مرکز انجام نشد.")
                }
                onResult(res)
            } finally {
                _btmoSubmitting.value = false
            }
        }
    }

    fun saveAdminBtmoIndividual(
        member: BtmoIndividualMember,
        clearDeleteRequest: Boolean = false,
        overrideBaseUrl: String? = null,
        onResult: (Result<BtmoIndividualMember?>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageBtmoIndividuals() || session.token.isBlank()) {
            _toastMessage.tryEmit("شما مجوز مدیریت اعضای فردی BTMO را ندارید.")
            return
        }
        viewModelScope.launch {
            _btmoSubmitting.value = true
            try {
                val res = AdminAuthClient.saveBtmoIndividual(session.token, member, clearDeleteRequest, overrideBaseUrl)
                res.onSuccess {
                    _toastMessage.tryEmit("اطلاعات عضو فردی ذخیره شد.")
                    refreshAdminBtmoWorkspace(overrideBaseUrl)
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "ذخیره عضو فردی انجام نشد.")
                }
                onResult(res)
            } finally {
                _btmoSubmitting.value = false
            }
        }
    }

    fun deleteAdminBtmoIndividual(
        individualId: String,
        reason: String = "",
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!canManageBtmoIndividuals() || session.token.isBlank()) return
        viewModelScope.launch {
            _btmoSubmitting.value = true
            try {
                AdminAuthClient.deleteBtmoIndividual(session.token, individualId, reason, overrideBaseUrl)
                    .onSuccess {
                        _toastMessage.tryEmit("عضو فردی با حفظ سوابق حذف نرم شد.")
                        refreshAdminBtmoWorkspace(overrideBaseUrl)
                    }
                    .onFailure { err -> _toastMessage.tryEmit(err.message ?: "حذف عضو انجام نشد.") }
            } finally {
                _btmoSubmitting.value = false
            }
        }
    }

    fun reviewAdminBtmoRequest(
        requestId: String,
        status: String,
        note: String = "",
        overrideBaseUrl: String? = null,
        onResult: (Result<Pair<BtmoNetworkRequest?, BtmoSubscriptionRecord?>>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canReviewBtmoRequests() || session.token.isBlank()) {
            _toastMessage.tryEmit("شما مجوز بررسی یا تأیید درخواست‌های BTMO را ندارید.")
            return
        }
        if (_btmoSubmitting.value) return
        viewModelScope.launch {
            _btmoSubmitting.value = true
            try {
                val res = AdminAuthClient.reviewBtmoRequest(session.token, requestId, status, note, overrideBaseUrl)
                res.onSuccess {
                    _toastMessage.tryEmit("وضعیت درخواست BTMO به‌روزرسانی شد و اعلان برای متقاضی ارسال گردید.")
                    refreshAdminBtmoWorkspace(overrideBaseUrl)
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "بررسی درخواست انجام نشد.")
                }
                onResult(res)
            } finally {
                _btmoSubmitting.value = false
            }
        }
    }

    fun manageAdminBtmoSubscription(
        subscriptionId: String,
        action: String,
        reason: String = "",
        status: String = "",
        startAtMs: Long = 0L,
        endAtMs: Long = 0L,
        days: Int = 30,
        overrideBaseUrl: String? = null,
        onResult: (Result<BtmoSubscriptionRecord?>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (session.token.isBlank()) return
        if (action.equals("CORRECT", ignoreCase = true) && !canCorrectBtmoSubscriptions()) {
            _toastMessage.tryEmit("اصلاح دستی اشتراک فقط برای مدیریت اصلی مجاز است.")
            return
        }
        if (_btmoSubmitting.value) return
        viewModelScope.launch {
            _btmoSubmitting.value = true
            try {
                val res = AdminAuthClient.manageBtmoSubscription(
                    token = session.token,
                    subscriptionId = subscriptionId,
                    action = action,
                    reason = reason,
                    status = status,
                    startAtMs = startAtMs,
                    endAtMs = endAtMs,
                    days = days,
                    overrideBaseUrl = overrideBaseUrl
                )
                res.onSuccess {
                    _toastMessage.tryEmit("تغییرات اشتراک BTMO با ثبت در تاریخچه ذخیره شد.")
                    refreshAdminBtmoWorkspace(overrideBaseUrl)
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "مدیریت اشتراک انجام نشد.")
                }
                onResult(res)
            } finally {
                _btmoSubmitting.value = false
            }
        }
    }

    fun saveAdminBtmoDisplayItems(
        items: List<BtmoDisplayItem>,
        overrideBaseUrl: String? = null,
        onResult: (Result<com.example.data.model.BtmoDisplayConfig>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!canManageBtmoCatalog() || session.token.isBlank()) {
            _toastMessage.tryEmit("شما مجوز ویرایش بخش‌ها و آیکون‌های نمایشی BTMO را ندارید.")
            return
        }
        viewModelScope.launch {
            _btmoSubmitting.value = true
            try {
                val cfg = _btmoAdminWorkspace.value.displayConfig.copy(items = items)
                val res = AdminAuthClient.saveBtmoDisplayConfig(session.token, cfg, overrideBaseUrl)
                res.onSuccess {
                    _toastMessage.tryEmit("تنظیمات آیکون‌ها و بخش‌های نمایشی BTMO ذخیره شد.")
                    refreshAdminBtmoWorkspace(overrideBaseUrl)
                }.onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "ذخیره تنظیمات نمایشی انجام نشد.")
                }
                onResult(res)
            } finally {
                _btmoSubmitting.value = false
            }
        }
    }

    fun deleteAdminBtmoDisplayItem(
        itemId: String,
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!canManageBtmoCatalog() || session.token.isBlank()) return
        viewModelScope.launch {
            _btmoSubmitting.value = true
            try {
                AdminAuthClient.deleteBtmoDisplayItem(session.token, itemId, overrideBaseUrl)
                    .onSuccess {
                        _toastMessage.tryEmit("بخش نمایشی با حفظ درخواست‌های ثبت‌شده حذف شد.")
                        refreshAdminBtmoWorkspace(overrideBaseUrl)
                    }
                    .onFailure { err -> _toastMessage.tryEmit(err.message ?: "حذف بخش نمایشی انجام نشد.") }
            } finally {
                _btmoSubmitting.value = false
            }
        }
    }

    val appStructure: StateFlow<com.example.data.model.AppStructurePayload> = repository.observeAppStructure()

    private val _adminAppStructure = MutableStateFlow<com.example.data.model.AdminAppStructureState?>(null)
    val adminAppStructure: StateFlow<com.example.data.model.AdminAppStructureState?> = _adminAppStructure.asStateFlow()

    private val _adminAppStructureBusy = MutableStateFlow(false)
    val adminAppStructureBusy: StateFlow<Boolean> = _adminAppStructureBusy.asStateFlow()

    fun refreshAdminAppStructure(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        viewModelScope.launch {
            _adminAppStructureBusy.value = true
            try {
                AdminAuthClient.fetchAdminAppStructure(session.token, overrideBaseUrl)
                    .onSuccess { _adminAppStructure.value = it }
                    .onFailure { err -> _toastMessage.tryEmit(err.message ?: "دریافت ساختار برنامه ناموفق بود.") }
            } finally {
                _adminAppStructureBusy.value = false
            }
        }
    }

    fun saveAppStructureDraft(
        nodes: List<com.example.data.model.AppStructureNode>,
        featureFlags: com.example.data.model.AppStructureFeatureFlags,
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        viewModelScope.launch {
            _adminAppStructureBusy.value = true
            try {
                AdminAuthClient.saveAppStructureDraft(session.token, nodes, featureFlags, overrideBaseUrl)
                    .onSuccess {
                        _adminAppStructure.value = it
                        _toastMessage.tryEmit("پیش‌نویس ساختار برنامه ذخیره شد.")
                    }
                    .onFailure { err -> _toastMessage.tryEmit(err.message ?: "ذخیره پیش‌نویس ناموفق بود.") }
            } finally {
                _adminAppStructureBusy.value = false
            }
        }
    }

    fun upsertAppStructureNode(
        node: com.example.data.model.AppStructureNode,
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        viewModelScope.launch {
            _adminAppStructureBusy.value = true
            try {
                AdminAuthClient.upsertAppStructureNode(session.token, node, overrideBaseUrl)
                    .onSuccess {
                        _adminAppStructure.value = it
                        _toastMessage.tryEmit("بخش «${node.title}» در پیش‌نویس ذخیره شد.")
                    }
                    .onFailure { err -> _toastMessage.tryEmit(err.message ?: "ذخیره بخش ناموفق بود.") }
            } finally {
                _adminAppStructureBusy.value = false
            }
        }
    }

    fun deleteAppStructureNode(nodeId: String, overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        viewModelScope.launch {
            _adminAppStructureBusy.value = true
            try {
                AdminAuthClient.deleteAppStructureNode(session.token, nodeId, overrideBaseUrl)
                    .onSuccess {
                        _adminAppStructure.value = it
                        _toastMessage.tryEmit("بخش از پیش‌نویس حذف شد.")
                    }
                    .onFailure { err -> _toastMessage.tryEmit(err.message ?: "حذف بخش ناموفق بود.") }
            } finally {
                _adminAppStructureBusy.value = false
            }
        }
    }

    fun publishAppStructure(note: String = "", overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        viewModelScope.launch {
            _adminAppStructureBusy.value = true
            try {
                AdminAuthClient.publishAppStructure(session.token, note, overrideBaseUrl)
                    .onSuccess { published ->
                        _adminAppStructure.value = published
                        repository.applyAppStructurePayload(
                            com.example.data.model.AppStructurePayload(
                                schemaVersion = published.schemaVersion,
                                version = published.publishedVersion,
                                etag = published.etag,
                                publishedAtEpochMs = published.publishedAtEpochMs,
                                publishedBy = published.publishedBy,
                                featureFlags = published.featureFlags,
                                nodes = published.publishedNodes
                            )
                        )
                        _toastMessage.tryEmit("نسخه ${published.publishedVersion} ساختار برنامه منتشر شد.")
                    }
                    .onFailure { err -> _toastMessage.tryEmit(err.message ?: "انتشار نسخه جدید ناموفق بود.") }
            } finally {
                _adminAppStructureBusy.value = false
            }
        }
    }

    fun rollbackAppStructure(version: Int, overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) return
        viewModelScope.launch {
            _adminAppStructureBusy.value = true
            try {
                AdminAuthClient.rollbackAppStructure(session.token, version, overrideBaseUrl)
                    .onSuccess { published ->
                        _adminAppStructure.value = published
                        repository.applyAppStructurePayload(
                            com.example.data.model.AppStructurePayload(
                                schemaVersion = published.schemaVersion,
                                version = published.publishedVersion,
                                etag = published.etag,
                                publishedAtEpochMs = published.publishedAtEpochMs,
                                publishedBy = published.publishedBy,
                                featureFlags = published.featureFlags,
                                nodes = published.publishedNodes
                            )
                        )
                        _toastMessage.tryEmit("ساختار برنامه به نسخه $version بازگردانده و منتشر شد.")
                    }
                    .onFailure { err -> _toastMessage.tryEmit(err.message ?: "بازگشت به نسخه قبلی ناموفق بود.") }
            } finally {
                _adminAppStructureBusy.value = false
            }
        }
    }

    // --- BTMO <-> MOK MEMBERSHIP GATE & PERFORMER APPLICATIONS ---

    private fun isSafeInternalBtmoReturnRoute(route: String): Boolean {
        val clean = route.trim()
        if (clean.isEmpty() || clean.length > 220) return false
        if (clean.contains("://") || clean.startsWith("//") || clean.startsWith("javascript:", ignoreCase = true)) {
            return false
        }
        return clean.startsWith("event_hub/") ||
            clean.startsWith("venue/") ||
            clean.startsWith("house/") ||
            clean.startsWith("social_space/")
    }

    fun setPendingBtmoReturnRoute(route: String?, label: String? = null) {
        val safe = route?.trim()?.takeIf { isSafeInternalBtmoReturnRoute(it) }
        _pendingBtmoReturnRoute.value = safe
        _pendingBtmoReturnLabel.value = if (safe != null) label?.trim()?.takeIf { it.isNotBlank() } else null
    }

    fun consumePendingBtmoReturnRoute(): String? {
        val current = _pendingBtmoReturnRoute.value
        _pendingBtmoReturnRoute.value = null
        _pendingBtmoReturnLabel.value = null
        return current?.takeIf { isSafeInternalBtmoReturnRoute(it) }
    }

    fun refreshBtmoMembershipGate(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            _btmoMembershipGate.value = com.example.data.model.BtmoMembershipGateState(
                status = com.example.data.model.BtmoGateMembershipStatus.NOT_REGISTERED,
                isApproved = false,
                isLoading = false,
                errorMessage = "",
                serverChecked = true
            )
            return
        }
        viewModelScope.launch {
            _btmoMembershipGate.value = _btmoMembershipGate.value.copy(
                isLoading = true,
                errorMessage = ""
            )
            if (!AdminAuthClient.isConfigured(overrideBaseUrl)) {
                _btmoMembershipGate.value = com.example.data.model.BtmoMembershipGateState(
                    status = com.example.data.model.BtmoGateMembershipStatus.NOT_REGISTERED,
                    isApproved = false,
                    isLoading = false,
                    errorMessage = "ارتباط با سرور BTMO برقرار نیست؛ لطفاً تنظیمات شبکه را بررسی کنید.",
                    serverChecked = false
                )
                return@launch
            }
            AdminAuthClient.fetchMyBtmoMembershipStatus(session.token, overrideBaseUrl)
                .onSuccess { gate ->
                    _btmoMembershipGate.value = gate
                }
                .onFailure { err ->
                    // Fail closed: never assume approved on network/server failure!
                    _btmoMembershipGate.value = com.example.data.model.BtmoMembershipGateState(
                        status = com.example.data.model.BtmoGateMembershipStatus.NOT_REGISTERED,
                        isApproved = false,
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در استعلام وضعیت عضویت BTMO. لطفاً مجدداً تلاش کنید.",
                        serverChecked = false
                    )
                }
        }
    }

    fun refreshMyPerformerApplications(eventKey: String = "", overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank() || !AdminAuthClient.isConfigured(overrideBaseUrl)) {
            if (!session.authenticated) _myPerformerApplications.value = emptyList()
            return
        }
        viewModelScope.launch {
            AdminAuthClient.fetchMyPerformerApplications(session.token, eventKey, overrideBaseUrl)
                .onSuccess { list ->
                    _myPerformerApplications.value = if (eventKey.isBlank()) {
                        list
                    } else {
                        val retained = _myPerformerApplications.value.filterNot {
                            it.eventKey.equals(eventKey, ignoreCase = true)
                        }
                        list + retained
                    }
                }
        }
    }

    fun submitGatedPerformerApplication(
        eventKey: String,
        performanceTitle: String = "",
        genreOrStyle: String = "",
        instrumentOrSkill: String = "",
        experience: String = "",
        notes: String = "",
        preferredSlot: String = "",
        durationMinutes: Int = 0,
        groupSize: Int = 1,
        portfolioUrl: String = "",
        city: String = "",
        overrideBaseUrl: String? = null,
        onResult: (Result<com.example.data.model.EventPerformerApplicationRecord?>) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.authenticated || session.token.isBlank()) {
            val err = IllegalStateException("برای ثبت درخواست اجراکنندگی، ابتدا وارد حساب کاربری خود شوید.")
            _toastMessage.tryEmit(err.message ?: "")
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            val res = AdminAuthClient.submitEventPerformerApplication(
                token = session.token,
                eventKey = eventKey,
                performanceTitle = performanceTitle,
                genreOrStyle = genreOrStyle,
                instrumentOrSkill = instrumentOrSkill,
                experience = experience,
                notes = notes,
                preferredSlot = preferredSlot,
                durationMinutes = durationMinutes,
                groupSize = groupSize,
                portfolioUrl = portfolioUrl,
                city = city,
                overrideBaseUrl = overrideBaseUrl
            )
            res.onSuccess { created ->
                if (created != null) {
                    _myPerformerApplications.value = listOf(created) +
                        _myPerformerApplications.value.filterNot { it.id == created.id }
                }
                _toastMessage.tryEmit("درخواست اجراکنندگی شما با موفقیت ثبت شد و پس از بررسی کارشناس اطلاع‌رسانی می‌شود.")
                refreshMyPerformerApplications(eventKey = eventKey, overrideBaseUrl = overrideBaseUrl)
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "ثبت درخواست اجراکنندگی انجام نشد.")
                // Refresh server gate state so revoked/suspended membership updates UI immediately
                refreshBtmoMembershipGate(overrideBaseUrl)
            }
            onResult(res)
        }
    }

    fun refreshAdminPerformerApplications(
        eventKey: String = "",
        status: String = "",
        overrideBaseUrl: String? = null
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank() || !AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            AdminAuthClient.fetchAdminPerformerApplications(session.token, eventKey, status, overrideBaseUrl)
                .onSuccess { list -> _adminPerformerApplications.value = list }
        }
    }

    fun reviewAdminPerformerApplication(
        applicationId: String,
        status: String,
        reviewerNotes: String = "",
        rejectionReason: String = "",
        overrideBaseUrl: String? = null,
        onDone: (Boolean) -> Unit = {}
    ) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank() || !AdminAuthClient.isConfigured(overrideBaseUrl)) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            AdminAuthClient.reviewEventPerformerApplication(
                token = session.token,
                applicationId = applicationId,
                status = status,
                reviewerNotes = reviewerNotes,
                rejectionReason = rejectionReason,
                overrideBaseUrl = overrideBaseUrl
            ).onSuccess { updated ->
                if (updated != null) {
                    _adminPerformerApplications.value = _adminPerformerApplications.value.map {
                        if (it.id == updated.id) updated else it
                    }
                }
                _toastMessage.tryEmit("وضعیت درخواست اجراکنندگی به‌روزرسانی شد.")
                onDone(true)
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "به‌روزرسانی درخواست انجام نشد.")
                onDone(false)
            }
        }
    }

    fun refreshBtmoSyncLogs(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank() || !AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            AdminAuthClient.fetchBtmoSyncLogs(session.token, overrideBaseUrl = overrideBaseUrl)
                .onSuccess { logs -> _btmoSyncLogs.value = logs }
        }
    }

    fun retryBtmoSyncLog(syncLogId: String, overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank() || !AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            AdminAuthClient.retryBtmoSyncLog(session.token, syncLogId, overrideBaseUrl)
                .onSuccess {
                    _toastMessage.tryEmit("همگام‌سازی مجدد پروفایل BTMO با موفقیت انجام شد.")
                    refreshBtmoSyncLogs(overrideBaseUrl)
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "تلاش مجدد همگام‌سازی ناموفق بود.")
                }
        }
    }

    fun refreshAdminMembersDirectory(overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank() || !AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            _adminMembersDirectory.value = _adminMembersDirectory.value.copy(isLoading = true, errorMessage = "")
            AdminAuthClient.fetchAdminMembersDirectory(session.token, overrideBaseUrl)
                .onSuccess { state -> _adminMembersDirectory.value = state }
                .onFailure { err ->
                    _adminMembersDirectory.value = _adminMembersDirectory.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در دریافت فهرست اعضا و مشارکت‌کنندگان"
                    )
                }
        }
    }

    fun loadAdminMemberDossier(userId: String, overrideBaseUrl: String? = null) {
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank() || userId.isBlank() || !AdminAuthClient.isConfigured(overrideBaseUrl)) return
        viewModelScope.launch {
            _memberDossierLoading.value = true
            _selectedMemberDossier.value = null
            AdminAuthClient.fetchAdminMemberDossier(session.token, userId, overrideBaseUrl)
                .onSuccess { dossier -> _selectedMemberDossier.value = dossier }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "دریافت پرونده عضو انجام نشد.")
                }
            _memberDossierLoading.value = false
        }
    }

    fun clearSelectedMemberDossier() {
        _selectedMemberDossier.value = null
        _memberDossierLoading.value = false
    }

    fun refreshFullAdminOverview(overrideBaseUrl: String? = null) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl) ?: return
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) return
        viewModelScope.launch {
            _fullAdminLoading.value = true
            _fullAdminError.value = null
            try {
                FullAdminControlApiClient.fetchCatalog(baseUrl, session.token)
                    .onSuccess { payload ->
                        _fullAdminOverview.value = payload
                    }
                    .onFailure { err ->
                        _fullAdminError.value = err.message ?: "دریافت ساختار مدیریت جامع انجام نشد."
                    }
            } finally {
                _fullAdminLoading.value = false
            }
        }
    }

    fun saveFullAdminPageCms(
        pageKey: String,
        config: PageCmsConfig,
        overrideBaseUrl: String? = null,
        onResult: (Result<PageCmsConfig>) -> Unit = {}
    ) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl) ?: return
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) return
        viewModelScope.launch {
            _fullAdminBusy.value = true
            _fullAdminError.value = null
            try {
                val res = FullAdminControlApiClient.savePageCms(baseUrl, session.token, pageKey, config)
                res.onSuccess { (saved, stats) ->
                    val current = _fullAdminOverview.value
                    _fullAdminOverview.value = current.copy(
                        pageCmsConfigs = current.pageCmsConfigs + (pageKey to saved),
                        stats = stats
                    )
                    _toastMessage.tryEmit("محتوای صفحه «${saved.pageTitle}» ذخیره شد.")
                    onResult(Result.success(saved))
                }.onFailure { err ->
                    val msg = err.message ?: "ذخیره محتوای صفحه ناموفق بود."
                    _fullAdminError.value = msg
                    _toastMessage.tryEmit(msg)
                    onResult(Result.failure(err))
                }
            } finally {
                _fullAdminBusy.value = false
            }
        }
    }

    fun refreshCentralAllRequests(
        sectionKey: String = "ALL",
        subBranchKey: String = "",
        requestKind: String = "ALL",
        status: String = "ALL",
        search: String = "",
        sortBy: String = "newest",
        overrideBaseUrl: String? = null
    ) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl) ?: return
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) return
        viewModelScope.launch {
            _fullAdminLoading.value = true
            _fullAdminError.value = null
            try {
                FullAdminControlApiClient.fetchAllRequests(
                    baseUrl = baseUrl,
                    token = session.token,
                    sectionKey = sectionKey,
                    subBranchKey = subBranchKey,
                    requestKind = requestKind,
                    status = status,
                    search = search,
                    sortBy = sortBy
                ).onSuccess { payload ->
                    _fullAdminRequests.value = payload
                }.onFailure { err ->
                    _fullAdminError.value = err.message ?: "دریافت فهرست مرکزی درخواست‌ها انجام نشد."
                }
            } finally {
                _fullAdminLoading.value = false
            }
        }
    }

    fun performCentralRequestAction(
        sourceType: String,
        sourceId: String,
        action: String,
        status: String = "",
        note: String = "",
        assignedTo: String? = null,
        sectionFilter: String = "ALL",
        subBranchFilter: String = "",
        statusFilter: String = "ALL",
        searchFilter: String = "",
        sortBy: String = "newest",
        overrideBaseUrl: String? = null,
        onResult: (Result<CentralRequestAuditEntry>) -> Unit = {}
    ) {
        val baseUrl = AdminAuthClient.baseUrlOrNull(overrideBaseUrl) ?: return
        val session = _portalSession.value
        if (!session.isAdminSession || session.token.isBlank()) return
        viewModelScope.launch {
            _fullAdminBusy.value = true
            _fullAdminError.value = null
            try {
                val res = FullAdminControlApiClient.actOnRequest(
                    baseUrl = baseUrl,
                    token = session.token,
                    sourceType = sourceType,
                    sourceId = sourceId,
                    action = action,
                    status = status,
                    note = note,
                    assignedTo = assignedTo
                )
                res.onSuccess { entry ->
                    _toastMessage.tryEmit("وضعیت درخواست به «${com.example.data.model.FullAdminStatusLabels.toPersian(entry.newStatus)}» تغییر یافت.")
                    refreshCentralAllRequests(
                        sectionKey = sectionFilter,
                        subBranchKey = subBranchFilter,
                        status = statusFilter,
                        search = searchFilter,
                        sortBy = sortBy,
                        overrideBaseUrl = overrideBaseUrl
                    )
                    refreshFullAdminOverview(overrideBaseUrl = overrideBaseUrl)
                    onResult(Result.success(entry))
                }.onFailure { err ->
                    val msg = err.message ?: "به‌روزرسانی وضعیت درخواست انجام نشد."
                    _fullAdminError.value = msg
                    _toastMessage.tryEmit(msg)
                    onResult(Result.failure(err))
                }
            } finally {
                _fullAdminBusy.value = false
            }
        }
    }

    override fun onCleared() {
        isAppInForeground = false
        autoSyncJob?.cancel()
        autoSyncJob = null
        chatWebSocketClient.disconnect()
        liveAudioRoomManager?.stopSession()
        videoPlaybackController.releaseActive()
        runCatching {
            val cm = connectivityManagerRef
            val cb = networkCallbackRef
            if (cm != null && cb != null) {
                cm.unregisterNetworkCallback(cb)
            }
        }
        connectivityManagerRef = null
        networkCallbackRef = null
        super.onCleared()
    }
}


