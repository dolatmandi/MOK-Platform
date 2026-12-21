package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AuthAudience {
    VISITOR,
    USER,
    ADMIN
}

enum class UserRole(val persianLabel: String, val backendValue: String) {
    GUEST("بازدیدکننده مهمان", "GUEST"),
    USER("کاربر عادی", "USER"),
    STUDENT("دانش‌آموز MOK", "STUDENT"),
    AMBASSADOR("سفیر MOK", "AMBASSADOR"),
    ORG_MANAGER("مدیر تشکل", "Org Manager"),
    EDITOR("مدیر محتوا (Content Manager)", "Content Manager"),
    ADMIN("مدیر / ادمین", "Admin"),
    OWNER("مالک", "Owner");

    val isManagementRole: Boolean
        get() = this == ORG_MANAGER || this == EDITOR || this == ADMIN || this == OWNER

    val isAmbassadorOrHigher: Boolean
        get() = this == AMBASSADOR || isManagementRole

    val isStudent: Boolean
        get() = this == STUDENT

    val isOrgManager: Boolean
        get() = this == ORG_MANAGER

    companion object {
        fun fromRaw(raw: String): UserRole = when {
            raw.equals("OWNER", ignoreCase = true) ||
                raw.equals("MASTER", ignoreCase = true) ||
                raw.trim() == "مالک" -> OWNER
            raw.equals("ADMIN", ignoreCase = true) ||
                raw.trim() == "مدیر / ادمین" ||
                raw.trim() == "ادمین" -> ADMIN
            raw.equals("ORG_MANAGER", ignoreCase = true) ||
                raw.equals("Org Manager", ignoreCase = true) ||
                raw.contains("مدیر تشکل") -> ORG_MANAGER
            raw.equals("EDITOR", ignoreCase = true) ||
                raw.equals("CONTENT_MANAGER", ignoreCase = true) ||
                raw.equals("Content Manager", ignoreCase = true) -> EDITOR
            raw.equals("AMBASSADOR", ignoreCase = true) ||
                raw.contains("سفیر") -> AMBASSADOR
            raw.equals("STUDENT", ignoreCase = true) ||
                raw.contains("دانش‌آموز") ||
                raw.contains("دانشآموز") -> STUDENT
            raw.equals("USER", ignoreCase = true) ||
                raw.trim() == "کاربر عادی" ||
                raw.trim() == "کاربر عضو" -> USER
            else -> GUEST
        }
    }
}

enum class SyncConnectionStatus {
    SYNCING,
    ONLINE,
    OFFLINE,
    ERROR
}

data class BackendSyncState(
    val status: SyncConnectionStatus = SyncConnectionStatus.OFFLINE,
    val lastSyncedEpochMs: Long = 0L,
    val usingCachedData: Boolean = false,
    val usingDefaultSeedData: Boolean = true,
    val errorMessage: String? = null,
    val isNetworkAvailable: Boolean = true
)

enum class UserPosition(val key: String, val titleFa: String) {
    PUBLIC("PUBLIC", "جامعه عمومی"),
    SPECIALIZED("SPECIALIZED", "جامعه اختصاصی"),
    ATLAS("ATLAS", "اطلس هنرمندان"),
    ANGELS("ANGELS", "Angels");

    val isSpecializedTrack: Boolean
        get() = this == SPECIALIZED || this == ATLAS || this == ANGELS

    companion object {
        fun fromRaw(raw: String): UserPosition =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: PUBLIC
    }
}

enum class AngelsStatus(val key: String, val titleFa: String) {
    NONE("NONE", "ثبت‌نشده"),
    PENDING("PENDING", "در انتظار تأیید مدیریت"),
    APPROVED("APPROVED", "تأییدشده (عضو انجلس)"),
    REJECTED("REJECTED", "نیازمند بررسی مجدد");

    companion object {
        fun fromRaw(raw: String): AngelsStatus =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class AngelsColorGroup(val key: String, val titleFa: String, val hexColor: Long) {
    NONE("NONE", "تعیین‌نشده", 0xFF8C7A6B),
    GOLD("GOLD", "Golden Angels", 0xFFD4AF37),
    RED("RED", "انجلس قرمز (Red)", 0xFFB71C1C),
    BLUE("BLUE", "انجلس آبی (Blue)", 0xFF1565C0),
    GREEN("GREEN", "انجلس سبز (Green)", 0xFF2E7D32),
    DARK("DARK", "انجلس تیره (Dark)", 0xFF212121);

    companion object {
        fun fromRaw(raw: String): AngelsColorGroup =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class MainSection(val id: String, val titleFa: String) {
    HOME("home", "خانه"),
    COMMUNITY("community", "تشکل‌ها"),
    STORES("stores", "نمایشگاه موسیقی"),
    ARC_MUSIC("arc_music", "ARC MUSIC"),
    PERFORMANCES("performances", "اجراها و خانه‌ها"),
    PROGRAMS("programs", "برنامه‌ها"),
    BARG_RIZAN("barg_rizan", "برگ‌ریزان"),
    CAMPAIGNS("campaigns", "پویش‌ها")
}

data class BreadcrumbEntry(
    val routeKey: String,
    val label: String
)

@Keep
data class ProfilePhotoItem(
    val id: String = "",
    val userId: String = "",
    val imageUrl: String = "",
    val thumbnailUrl: String = "",
    val mimeType: String = "image/jpeg",
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0L,
    val sortOrder: Int = 0,
    val isPrimary: Boolean = false,
    val createdAt: String = ""
)

sealed interface ProfilePhotoUploadState {
    data object Idle : ProfilePhotoUploadState
    data class Uploading(
        val progress: Float = 0.2f,
        val message: String = "در حال پردازش و بارگذاری تصویر..."
    ) : ProfilePhotoUploadState
    data class Error(
        val message: String,
        val canRetry: Boolean = true
    ) : ProfilePhotoUploadState
}

const val PRIMARY_OWNER_STABLE_ID = "owner_primary_admin"
const val PRIMARY_OWNER_USERNAME = "admin"
const val PRIMARY_OWNER_PHONE = "09189282867"

@Keep
@IgnoreExtraProperties
data class ApplicantProfileSnapshot(
    val userId: String = "",
    val fullName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val publicUsername: String = "",
    val city: String = "",
    val specialty: String = "",
    val primaryInstrument: String = "",
    val ageGroup: String = "",
    val bio: String = "",
    val organizationId: String = "",
    val position: String = "PUBLIC",
    val capturedAt: String = ""
) {
    fun toJsonObject(): org.json.JSONObject = org.json.JSONObject().apply {
        if (userId.isNotBlank()) put("userId", userId.trim())
        if (fullName.isNotBlank()) put("fullName", fullName.trim())
        if (firstName.isNotBlank()) put("firstName", firstName.trim())
        if (lastName.isNotBlank()) put("lastName", lastName.trim())
        if (phone.isNotBlank()) put("phone", phone.trim())
        if (publicUsername.isNotBlank()) put("publicUsername", publicUsername.trim())
        if (city.isNotBlank()) put("city", city.trim())
        if (specialty.isNotBlank()) put("specialty", specialty.trim())
        if (primaryInstrument.isNotBlank()) put("primaryInstrument", primaryInstrument.trim())
        if (ageGroup.isNotBlank()) put("ageGroup", ageGroup.trim())
        if (bio.isNotBlank()) put("bio", bio.trim())
        if (organizationId.isNotBlank()) put("organizationId", organizationId.trim())
        if (position.isNotBlank()) put("position", position.trim())
        if (capturedAt.isNotBlank()) put("capturedAt", capturedAt.trim())
    }
}

enum class ActiveAccountMode(val storageKey: String, val labelFa: String) {
    MAIN("MAIN", "حساب اصلی"),
    GUEST("GUEST", "حساب مهمان");

    companion object {
        fun fromRaw(raw: String?): ActiveAccountMode = when (raw.orEmpty().trim().uppercase()) {
            "GUEST" -> GUEST
            else -> MAIN
        }
    }
}

data class PortalAuthSession(
    val authenticated: Boolean = false,
    val audience: AuthAudience = AuthAudience.VISITOR,
    val userId: String = "",
    val displayName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val phoneVerified: Boolean = false,
    val username: String = "",
    val publicUsername: String = "",
    val role: UserRole = UserRole.GUEST,
    val roleLabel: String = "بازدیدکننده مهمان",
    val angelsStatus: AngelsStatus = AngelsStatus.NONE,
    val angelsColorGroup: AngelsColorGroup = AngelsColorGroup.NONE,
    val studentVerified: Boolean = false,
    val membershipApplied: Boolean = false,
    val organizationId: String = "",
    val position: UserPosition = UserPosition.PUBLIC,
    val chatRulesAccepted: Boolean = false,
    val permissions: List<String> = emptyList(),
    val mustChangePassword: Boolean = false,
    val token: String = "",
    val tokenVersion: Long = 1L,
    val ageGroup: String = "",
    val primaryInstrument: String = "",
    val goalSummary: String = "",
    val profileMeta: Map<String, String> = emptyMap(),
    val managedOrganizationId: String = "",
    val displayTitle: String = "",
    val isRevoked: Boolean = false,
    val avatarUrl: String = "",
    val identityComplete: Boolean = false,
    val missingIdentityFields: List<String> = emptyList(),
    val profilePhotos: List<ProfilePhotoItem> = emptyList(),
    val isPrimaryOwner: Boolean = false,
    val adminTier: Int = 0,
    val accountStatus: String = "ACTIVE",
    val city: String = "",
    val specialty: String = "",
    val bio: String = "",
    val isProfileCreated: Boolean = false,
    val isProfileComplete: Boolean = false,
    val profileCompletedBy: String = "NONE",
    val profileCompletionPercent: Int = 0,
    val profileCreatedAt: String = "",
    val profileUpdatedAt: String = "",
    val createdAt: String = ""
) {
    val resolvedCity: String
        get() = city.ifBlank { profileMeta["city"].orEmpty() }.trim()

    val resolvedSpecialty: String
        get() = specialty.ifBlank { profileMeta["specialty"].orEmpty() }.trim()

    val resolvedBio: String
        get() = bio.ifBlank { goalSummary }.trim()

    val resolvedHasProfileCreated: Boolean
        get() = isProfileCreated ||
            firstName.isNotBlank() ||
            lastName.isNotBlank() ||
            resolvedCity.isNotBlank() ||
            resolvedSpecialty.isNotBlank() ||
            primaryInstrument.isNotBlank() ||
            resolvedBio.isNotBlank()

    fun toApplicantSnapshot(
        contactNameOverride: String = "",
        contactPhoneOverride: String = "",
        instrumentOverride: String = "",
        cityOverride: String = ""
    ): ApplicantProfileSnapshot {
        val cleanOverrideName = contactNameOverride.trim()
        val combinedName = cleanOverrideName.ifBlank {
            listOf(firstName.trim(), lastName.trim())
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { displayName.trim() }
        }
        val nameParts = combinedName.split(Regex("\\s+")).filter { it.isNotBlank() }
        val resolvedFirst = firstName.trim().ifBlank { nameParts.firstOrNull().orEmpty() }
        val resolvedLast = lastName.trim().ifBlank {
            if (nameParts.size > 1) nameParts.drop(1).joinToString(" ") else ""
        }
        return ApplicantProfileSnapshot(
            userId = userId.trim(),
            fullName = combinedName,
            firstName = resolvedFirst,
            lastName = resolvedLast,
            phone = contactPhoneOverride.trim().ifBlank { phone.trim() },
            publicUsername = resolvedPublicUsername,
            city = cityOverride.trim().ifBlank { resolvedCity },
            specialty = resolvedSpecialty,
            primaryInstrument = instrumentOverride.trim().ifBlank { primaryInstrument.trim() },
            ageGroup = ageGroup.trim(),
            bio = resolvedBio,
            organizationId = organizationId.trim(),
            position = position.key
        )
    }

    val resolvedPublicUsername: String
        get() = com.example.util.IdentityValidators.normalizePublicUsername(
            publicUsername.ifBlank { profileMeta["publicUsername"].orEmpty() }
                .ifBlank { if (isAdminSession) username else "" }
        )

    val formattedPublicUsername: String
        get() = resolvedPublicUsername.takeIf { it.isNotBlank() }?.let { "@$it" } ?: ""

    val hasCompleteIdentity: Boolean
        get() = com.example.util.IdentityValidators.computeMissingIdentityFields(
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            isAdminSession = isAdminSession
        ).isEmpty()

    val resolvedAvatarUrl: String
        get() = profilePhotos.firstOrNull { it.isPrimary }?.imageUrl?.trim().orEmpty()
            .ifBlank { profilePhotos.firstOrNull()?.imageUrl?.trim().orEmpty() }
            .ifBlank { avatarUrl.trim() }
            .ifBlank { profileMeta["avatarUrl"]?.trim().orEmpty() }
            .ifBlank { profileMeta["avatar_url"]?.trim().orEmpty() }

    val isAdminSession: Boolean
        get() = authenticated && audience == AuthAudience.ADMIN && role.isManagementRole && !isRevoked

    val canAccessManagementChat: Boolean
        get() = authenticated && !isRevoked && (
            isAdminSession || role == UserRole.OWNER || role == UserRole.ADMIN || role.isManagementRole
        )

    val isOwner: Boolean
        get() = isAdminSession && role == UserRole.OWNER

    val resolvedIsPrimaryOwner: Boolean
        get() {
            if (!isAdminSession || role != UserRole.OWNER) return false
            val cleanId = userId.trim()
            val cleanUsername = username.trim().removePrefix("@").trim()
            val normPhone = com.example.util.IdentityValidators.normalizeIranianMobile(phone) ?: phone.trim()
            if (cleanId.isNotBlank()) {
                val isCanonicalId = cleanId.equals(PRIMARY_OWNER_STABLE_ID, ignoreCase = true) ||
                    cleanId.equals("admin:$PRIMARY_OWNER_USERNAME", ignoreCase = true)
                if (isCanonicalId) return true
                val isLegacyPrimaryPhoneUserId = cleanId.equals("owner_$PRIMARY_OWNER_PHONE", ignoreCase = true) ||
                    cleanId.startsWith("usr_", ignoreCase = true) ||
                    cleanId.startsWith("u_", ignoreCase = true)
                if (isLegacyPrimaryPhoneUserId && normPhone == PRIMARY_OWNER_PHONE) return true
                return false
            }
            return cleanUsername.equals(PRIMARY_OWNER_USERNAME, ignoreCase = true) ||
                normPhone == PRIMARY_OWNER_PHONE
        }

    val resolvedAdminTierRank: Int
        get() = when {
            resolvedIsPrimaryOwner -> 100
            role == UserRole.OWNER -> 85
            role == UserRole.ADMIN -> if (adminTier in 60..80) adminTier else 70
            role == UserRole.ORG_MANAGER -> if (adminTier in 40..60) adminTier else 50
            role == UserRole.EDITOR -> if (adminTier in 20..40) adminTier else 30
            else -> 10
        }

    val isAdmin: Boolean
        get() = isAdminSession && role == UserRole.ADMIN

    val isAdminOrOwner: Boolean
        get() = isOwner || isAdmin

    val canManageOunBaMan: Boolean
        get() = isAdminSession && !mustChangePassword && (
            role == UserRole.OWNER ||
                role == UserRole.ADMIN ||
                hasPermission("PAGES") ||
                hasPermission("EVENTS") ||
                hasPermission("MEDIA") ||
                hasPermission("MODERATION")
            )

    val canManageAdminsAndRoles: Boolean
        get() = isOwner && !mustChangePassword

    val canAccessAdminManagement: Boolean
        get() = isAdminSession && !mustChangePassword && (
            isOwner || (isAdmin && (permissions.isEmpty() || hasPermission("USERS")))
            )

    val canManageTeamForum: Boolean
        get() = isAdminSession && !mustChangePassword && (
            isOwner || hasPermission("TEAM_FORUM")
            )

    val canManageNotableMemberCards: Boolean
        get() = isAdminSession && !mustChangePassword && (
            role == UserRole.OWNER || hasPermission("PAGES") || hasPermission("ARTISTS")
            )

    val isAngelsApproved: Boolean
        get() = isAdminSession || (authenticated && angelsStatus == AngelsStatus.APPROVED)

    val isAmbassador: Boolean
        get() = authenticated && role.isAmbassadorOrHigher && !isRevoked

    val isStudentUser: Boolean
        get() = authenticated && (role == UserRole.STUDENT || profileMeta["is_student"] == "true") && !isRevoked

    fun hasPermission(perm: String): Boolean {
        if (!isAdminSession) return false
        if (role == UserRole.OWNER) return true
        if (permissions.any { it.equals("ALL", ignoreCase = true) }) return true
        if (permissions.isEmpty()) return false
        if (permissions.any { it.equals(perm, ignoreCase = true) }) return true
        val norm = perm.trim().uppercase()
        if (norm in setOf(
                "EVENTS_VIEW", "EVENTS_CREATE", "EVENTS_EDIT",
                "EVENTS_PUBLISH", "EVENTS_POSTERS", "EVENTS_DELETE", "TIMERS"
            ) && permissions.any { it.equals("EVENTS", ignoreCase = true) }
        ) {
            return true
        }
        if (norm == "EVENTS" && permissions.any {
                it.uppercase().startsWith("EVENTS_") || it.equals("TIMERS", ignoreCase = true)
            }
        ) {
            return true
        }
        return false
    }
}

data class BackendAdminAccount(
    val username: String,
    val publicUsername: String = "",
    val role: String,
    val permissions: List<String>,
    val mustChangePassword: Boolean,
    val createdAt: String = "",
    val managedOrganizationId: String = "",
    val displayTitle: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val membershipCategory: String = "",
    val userLevel: String = "",
    val membershipStatus: String = "ACTIVE",
    val notes: String = "",
    val linkedUserId: String = "",
    val accountSource: String = "ADMIN_ACCOUNT",
    val isRevoked: Boolean = false,
    val id: String = "",
    val isPrimaryOwner: Boolean = false,
    val adminTier: Int = 0,
    val accountStatus: String = "",
    val revokedAt: String = "",
    val suspendedAt: String = "",
    val suspendedReason: String = "",
    val updatedAt: String = "",
    val canManage: Boolean? = null,
    val allowedActions: List<String> = emptyList()
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val roleLabelFa: String get() = parsedRole.persianLabel
    val resolvedIsPrimaryOwner: Boolean
        get() {
            val cleanId = id.trim()
            val cleanUsername = username.trim().removePrefix("@").trim()
            val normPhone = com.example.util.IdentityValidators.normalizeIranianMobile(phone) ?: phone.trim()
            if (cleanId.isNotBlank()) {
                val isCanonicalId = cleanId.equals(PRIMARY_OWNER_STABLE_ID, ignoreCase = true) ||
                    cleanId.equals("admin:$PRIMARY_OWNER_USERNAME", ignoreCase = true)
                if (isCanonicalId) {
                    return cleanUsername.isBlank() || cleanUsername.equals(PRIMARY_OWNER_USERNAME, ignoreCase = true)
                }
                if (accountSource.equals("USER_ROLE", ignoreCase = true) &&
                    parsedRole == UserRole.OWNER &&
                    normPhone == PRIMARY_OWNER_PHONE &&
                    !isRevoked
                ) {
                    return true
                }
                return false
            }
            return parsedRole == UserRole.OWNER && (
                cleanUsername.equals(PRIMARY_OWNER_USERNAME, ignoreCase = true) ||
                    (accountSource.equals("USER_ROLE", ignoreCase = true) && normPhone == PRIMARY_OWNER_PHONE && !isRevoked)
                )
        }
    val resolvedTierRank: Int
        get() = when {
            resolvedIsPrimaryOwner -> 100
            parsedRole == UserRole.OWNER -> 85
            parsedRole == UserRole.ADMIN -> if (adminTier in 60..80) adminTier else 70
            parsedRole == UserRole.ORG_MANAGER -> if (adminTier in 40..60) adminTier else 50
            parsedRole == UserRole.EDITOR -> if (adminTier in 20..40) adminTier else 30
            else -> 10
        }
    val resolvedAccountStatus: String
        get() = when {
            resolvedIsPrimaryOwner -> "ACTIVE"
            accountStatus.isNotBlank() -> accountStatus.trim().uppercase()
            isRevoked -> "INACTIVE"
            membershipStatus.equals("SUSPENDED", ignoreCase = true) -> "SUSPENDED"
            membershipStatus.equals("INACTIVE", ignoreCase = true) -> "INACTIVE"
            else -> "ACTIVE"
        }
    val resolvedAccountStatusPersian: String
        get() = when (resolvedAccountStatus) {
            "SUSPENDED" -> "معلق موقت"
            "INACTIVE" -> "غیرفعال / لغوشده"
            else -> if (mustChangePassword) "فعال (نیازمند تغییر رمز)" else "فعال"
        }
    val targetIdentifier: String
        get() = id.trim().ifBlank {
            linkedUserId.trim().ifBlank {
                username.trim().ifBlank { phone.trim() }
            }
        }

    fun matchesIdentifier(identifier: String): Boolean {
        val clean = identifier.trim().removePrefix("@").removePrefix("admin:").trim()
        if (clean.isBlank()) return false
        if (id.isNotBlank() && id.trim().equals(clean, ignoreCase = true)) return true
        if (linkedUserId.isNotBlank() && linkedUserId.trim().equals(clean, ignoreCase = true)) return true
        if (username.isNotBlank() && username.trim().removePrefix("@").equals(clean, ignoreCase = true)) return true
        if (publicUsername.isNotBlank() && publicUsername.trim().removePrefix("@").equals(clean, ignoreCase = true)) return true
        val normInputPhone = com.example.util.IdentityValidators.normalizeIranianMobile(clean)
        val normOwnPhone = com.example.util.IdentityValidators.normalizeIranianMobile(phone)
        if (!normInputPhone.isNullOrBlank() && !normOwnPhone.isNullOrBlank() && normInputPhone == normOwnPhone) return true
        return false
    }

    fun isSelfFor(actor: PortalAuthSession): Boolean {
        val actorIsPrimary = actor.resolvedIsPrimaryOwner
        val targetIsPrimary = resolvedIsPrimaryOwner
        if (actorIsPrimary && targetIsPrimary) return true
        if (actorIsPrimary != targetIsPrimary && id.isNotBlank()) return false
        val cleanActorId = actor.userId.trim()
        val cleanActorUsername = actor.username.trim().removePrefix("@").trim()
        val cleanId = id.trim()
        val cleanLinkedId = linkedUserId.trim()
        val cleanUsername = username.trim().removePrefix("@").trim()
        return (cleanId.isNotBlank() && cleanActorId.isNotBlank() && cleanId.equals(cleanActorId, ignoreCase = true)) ||
            (cleanLinkedId.isNotBlank() && cleanActorId.isNotBlank() && cleanLinkedId.equals(cleanActorId, ignoreCase = true)) ||
            (cleanUsername.isNotBlank() && cleanActorUsername.isNotBlank() && cleanUsername.equals(cleanActorUsername, ignoreCase = true))
    }

    fun canActorManage(actor: PortalAuthSession): Boolean {
        if (isSelfFor(actor) || resolvedIsPrimaryOwner || !actor.canAccessAdminManagement) return false
        if (parsedRole == UserRole.OWNER && !actor.resolvedIsPrimaryOwner) return false
        if (actor.resolvedIsPrimaryOwner) return true
        if (canManage != null) return canManage && actor.resolvedAdminTierRank > resolvedTierRank
        return actor.resolvedAdminTierRank > resolvedTierRank
    }

    val fullName: String
        get() = listOf(firstName.trim(), lastName.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { displayTitle.trim().ifBlank { username } }
}

@Keep
@IgnoreExtraProperties
data class AppUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val publicUsername: String = "",
    val avatarUrl: String = "",
    val phone: String = "",
    val role: String = "USER",
    val angelsStatus: String = "NONE",
    val angelsColorGroup: String = "NONE",
    val studentVerified: Boolean = false,
    val organizationId: String = "",
    val position: String = "PUBLIC",
    val permissions: String = "",
    val managedOrganizationId: String = "",
    val displayTitle: String = "",
    val isRevoked: Boolean = false,
    val sessionVersion: Long = 1L,
    val hasPin: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinUpdatedAt: String = "",
    val pinUpdatedBy: String = "",
    val isPinLocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedAngelsStatus: AngelsStatus get() = AngelsStatus.fromRaw(angelsStatus)
    val parsedAngelsColorGroup: AngelsColorGroup get() = AngelsColorGroup.fromRaw(angelsColorGroup)
    val parsedPosition: UserPosition get() = UserPosition.fromRaw(position)

    fun hasPermission(perm: String): Boolean {
        if (isRevoked) return false
        if (parsedRole == UserRole.OWNER) return true
        if (!parsedRole.isManagementRole) return false
        val tokens = permissions.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.any { it.equals("ALL", ignoreCase = true) }) return true
        if (tokens.any { it.equals(perm, ignoreCase = true) }) return true
        val norm = perm.trim().uppercase()
        if (norm in setOf(
                "EVENTS_VIEW", "EVENTS_CREATE", "EVENTS_EDIT",
                "EVENTS_PUBLISH", "EVENTS_POSTERS", "EVENTS_DELETE", "TIMERS"
            ) && tokens.any { it.equals("EVENTS", ignoreCase = true) }
        ) {
            return true
        }
        if (norm == "EVENTS" && tokens.any {
                it.uppercase().startsWith("EVENTS_") || it.equals("TIMERS", ignoreCase = true)
            }
        ) {
            return true
        }
        return false
    }
}

data class AdminSecuritySession(
    val backendConfigured: Boolean = false,
    val authenticated: Boolean = false,
    val username: String = "",
    val roleLabel: String = "Owner",
    val mustChangePassword: Boolean = false,
    val token: String = "",
    val tokenVersion: Long = 1L,
    val permissions: List<String> = emptyList(),
    val managedOrganizationId: String = "",
    val displayTitle: String = "",
    val isRevoked: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@Keep
@IgnoreExtraProperties
data class OrganizationItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val shortTitle: String = "",
    val categoryType: String = "انجمن",
    val description: String = "",
    val services: String = "",
    val activities: String = "",
    val contactInfo: String = "",
    val membershipLink: String = "",
    val imageUrl: String = "",
    val sectorKey: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedSectorKey(): String {
        val raw = sectorKey.trim().uppercase()
        if (raw in setOf("STUDENT_SCHOOL", "UNIVERSITY", "CIVIC", "MUSICIANS")) return raw
        if (raw == "INDEPENDENT") return "MUSICIANS"
        return when {
            id == "org_musicians" || id == "org_independent" || id == "org_external_musicians" || name.contains("نوازند") || name.contains("موزیسین") -> "MUSICIANS"
            id == "org_student_school" || id == "org_student" || name.contains("دانش‌آموز") || name.contains("دانشآموز") -> "STUDENT_SCHOOL"
            categoryType.contains("دانشگاه") || id.contains("university") || id.contains("azad") || id.contains("applied_science") || name.contains("دانشجو") || name.contains("دانشگاه") -> "UNIVERSITY"
            id == "org_civic" || id == "org_citizens" || name.contains("شهروند") -> "CIVIC"
            else -> "MUSICIANS"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class OrganizationMembershipItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val organizationId: String = "",
    val trackKey: String = "PUBLIC",
    val subUnit: String = "",
    val status: String = "PENDING",
    val oneTimeCode: String = "",
    val codeGeneratedAt: String = "",
    val codeUsedAt: String = "",
    val reviewedByAdminId: String = "",
    val reviewedAt: String = "",
    val reviewNotes: String = "",
    val statusHistory: List<RequestStatusHistoryEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object OrganizationMembershipStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val SUSPENDED = "SUSPENDED"

    fun labelFa(raw: String): String = when (raw.trim().uppercase()) {
        PENDING -> "در انتظار بررسی"
        APPROVED -> "تأییدشده"
        REJECTED -> "ردشده"
        SUSPENDED -> "معلق"
        else -> raw
    }
}

@Keep
@IgnoreExtraProperties
data class ElevatorFloor(
    @DocumentId val id: String = "",
    val floorNumber: Long = 1L,
    val title: String = "",
    val sectionName: String = "",
    val intro: String = "",
    val services: String = "",
    val audience: String = "",
    val routeKey: String = "HOME",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PositionConfig(
    @DocumentId val id: String = "",
    val positionKey: String = "PUBLIC",
    val title: String = "",
    val subtitle: String = "",
    val intro: String = "",
    val conditions: String = "",
    val services: String = "",
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialLinkItem(
    @DocumentId val id: String = "",
    val platform: String = "",
    val title: String = "",
    val url: String = "",
    val iconKey: String = "link",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstrumentHouse(
    @DocumentId val id: String = "",
    val name: String = "",
    val instrumentName: String = "",
    val description: String = "",
    val internalSpaceNote: String = "",
    val coordinatorInfo: String = "",
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GenreClub(
    @DocumentId val id: String = "",
    val name: String = "",
    val genreName: String = "",
    val description: String = "",
    val internalSpaceNote: String = "",
    val coordinatorInfo: String = "",
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryNode(
    @DocumentId val id: String = "",
    val parentId: String = "",
    val sectionType: String = "CUSTOM",
    val title: String = "",
    val slug: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CmsPage(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val title: String = "",
    val content: String = "",
    val coverImage: String = "",
    val status: String = "PUBLISHED",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val mediaType: String = "APARAT",
    val sourceUrl: String = "",
    val embedUrl: String = "",
    val thumbnailUrl: String = "",
    val duration: String = "",
    val categoryId: String = "",
    val sourceSection: String = "",
    val instrumentTag: String = "",
    val genreTag: String = "",
    val viewCount: Long = 0L,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val likedByMe: Boolean = false,
    val savesCount: Int = 0,
    val savedByMe: Boolean = false,
    val sharesCount: Int = 0,
    val publishedAtMs: Long = 0L,
    val approved: Boolean = true,
    val featured: Boolean = false,
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExternalLink(
    @DocumentId val id: String = "",
    val title: String = "",
    val url: String = "",
    val linkType: String = "WEBSITE",
    val description: String = "",
    val categoryId: String = "",
    val imageUrl: String = "",
    val openMode: String = "IN_APP",
    val publishDate: String = "",
    val expiresAt: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class EventLifecycleStatus(val key: String, val titleFa: String) {
    DRAFT("DRAFT", "پیش‌نویس"),
    SCHEDULED("SCHEDULED", "زمان‌بندی‌شده"),
    PUBLISHED("PUBLISHED", "منتشرشده"),
    ONGOING("ONGOING", "در حال برگزاری"),
    ENDED("ENDED", "پایان‌یافته"),
    CANCELLED("CANCELLED", "لغوشده"),
    ARCHIVED("ARCHIVED", "بایگانی‌شده");

    companion object {
        fun fromRaw(raw: String?): EventLifecycleStatus {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return when (clean) {
                "ACTIVE" -> PUBLISHED
                "INACTIVE" -> DRAFT
                else -> entries.firstOrNull { it.key == clean } ?: PUBLISHED
            }
        }
    }
}

enum class TimerDisplayPlacement(val key: String, val titleFa: String) {
    HOME_AND_EVENT("HOME_AND_EVENT", "صفحه اصلی و صفحه رویداد"),
    HOME_ONLY("HOME_ONLY", "فقط صفحه اصلی"),
    EVENT_ONLY("EVENT_ONLY", "فقط صفحه جزئیات رویداد");

    companion object {
        fun fromRaw(raw: String?): TimerDisplayPlacement {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: HOME_AND_EVENT
        }
    }
}

@Keep
@IgnoreExtraProperties
data class EventCategory(
    @DocumentId val id: String = "",
    val title: String = "",
    val slug: String = "",
    val description: String = "",
    val iconKey: String = "music_note",
    val sortOrder: Long = 0L,
    val active: Boolean = true
)

data class HomeEventsDisplayConfig(
    val showHomeWidget: Boolean = true,
    val primaryEventId: String = "",
    val showPoster: Boolean = true,
    val showShortDescription: Boolean = true,
    val showLocation: Boolean = true,
    val showTicketButton: Boolean = true,
    val showRegistrationButton: Boolean = true,
    val showDetailsButton: Boolean = true,
    val infoBlockOrder: List<String> = listOf("POSTER", "COUNTDOWN", "DESCRIPTION", "LOCATION", "ACTIONS")
)

@Keep
@IgnoreExtraProperties
data class MusicEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val dateText: String = "",
    val timeText: String = "",
    val artistsSummary: String = "",
    val imageUrl: String = "",
    val registrationLink: String = "",
    val videoLink: String = "",
    val participantFormHint: String = "",
    val spectatorFormHint: String = "",
    val status: String = EventLifecycleStatus.PUBLISHED.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val subtitle: String = "",
    val shortDescription: String = "",
    val categoryId: String = "cat_music_nights",
    val organizer: String = "",
    val organizationId: String = "",
    val startEpochMs: Long = 0L,
    val endEpochMs: Long = 0L,
    val publishAtEpochMs: Long = 0L,
    val timezoneId: String = "Asia/Tehran",
    val city: String = "کرمانشاه",
    val fullAddress: String = "",
    val venueNotes: String = "",
    val mapUrl: String = "",
    val organizerPhone: String = "",
    val supportPhone: String = "",
    val ticketUrl: String = "",
    val websiteUrl: String = "",
    val capacityText: String = "",
    val attendanceConditions: String = "",
    val registrationEnabled: Boolean = true,
    val galleryImages: List<String> = emptyList(),
    val priorityOrder: Long = 0L,
    val featuredOnHome: Boolean = false,
    val createdBy: String = "",
    val updatedBy: String = "",
    val sectionType: String = "",
    val sectionId: String = "",
    val spaceKey: String = "",
    val maxCapacity: Int = 0,
    val registrationDeadlineEpochMs: Long = 0L,
    val membersOnly: Boolean = false,
    val cancellationReason: String = "",
    val linkedTimerId: String = ""
) {
    fun effectiveLifecycleStatus(nowMs: Long = com.example.util.ServerClock.nowMs()): EventLifecycleStatus {
        val raw = EventLifecycleStatus.fromRaw(status)
        if (raw == EventLifecycleStatus.DRAFT ||
            raw == EventLifecycleStatus.CANCELLED ||
            raw == EventLifecycleStatus.ARCHIVED
        ) {
            return raw
        }
        if (publishAtEpochMs > 0L && nowMs < publishAtEpochMs) {
            return EventLifecycleStatus.SCHEDULED
        }
        if (raw == EventLifecycleStatus.ENDED || (endEpochMs > 0L && nowMs >= endEpochMs)) {
            return EventLifecycleStatus.ENDED
        }
        if (raw == EventLifecycleStatus.ONGOING ||
            (startEpochMs > 0L && nowMs >= startEpochMs && (endEpochMs <= 0L || nowMs < endEpochMs))
        ) {
            return EventLifecycleStatus.ONGOING
        }
        if (raw == EventLifecycleStatus.SCHEDULED && publishAtEpochMs <= 0L && startEpochMs > nowMs) {
            return EventLifecycleStatus.SCHEDULED
        }
        return EventLifecycleStatus.PUBLISHED
    }

    fun isVisibleToPublic(nowMs: Long = com.example.util.ServerClock.nowMs()): Boolean {
        return when (effectiveLifecycleStatus(nowMs)) {
            EventLifecycleStatus.PUBLISHED,
            EventLifecycleStatus.ONGOING,
            EventLifecycleStatus.ENDED,
            EventLifecycleStatus.CANCELLED -> true
            EventLifecycleStatus.DRAFT,
            EventLifecycleStatus.SCHEDULED,
            EventLifecycleStatus.ARCHIVED -> false
        }
    }

    fun resolvedShortSummary(): String =
        shortDescription.ifBlank { description }.trim()

    fun resolvedDateText(): String =
        dateText.ifBlank { com.example.util.JalaliCalendar.formatEpochJalaliDate(startEpochMs, timezoneId) }

    fun resolvedTimeText(): String =
        timeText.ifBlank { com.example.util.JalaliCalendar.formatEpochJalaliTime(startEpochMs, timezoneId) }
}

@Keep
@IgnoreExtraProperties
data class Workshop(
    @DocumentId val id: String = "",
    val title: String = "",
    val instructor: String = "",
    val free: Boolean = true,
    val priceText: String = "",
    val dateText: String = "",
    val timeText: String = "",
    val location: String = "",
    val conditions: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val registrationLink: String = "",
    val linkedEventId: String = "",
    val capacity: String = "",
    val categoryKey: String = "general",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryLabelFa(): String = if (free) "عمومی" else "اختصاصی"

    fun badgeLabelFa(): String = if (free) "کارگاه عمومی" else "کارگاه اختصاصی"

    fun displayTypeOrPriceLabel(): String {
        val raw = priceText.trim()
        if (free) {
            return if (raw.isBlank() || raw == "رایگان" || raw == "کارگاه رایگان" || raw == "عمومی") {
                "عمومی"
            } else {
                raw.replace("کارگاه رایگان", "کارگاه عمومی").replace("رایگان", "عمومی")
            }
        }
        return if (
            raw.isBlank() ||
            raw == "غیررایگان" ||
            raw == "غیر رایگان" ||
            raw == "غیر\u200Cرایگان" ||
            raw == "کارگاه غیررایگان" ||
            raw == "اختصاصی"
        ) {
            "اختصاصی"
        } else {
            raw.replace("غیررایگان", "اختصاصی")
                .replace("غیر رایگان", "اختصاصی")
                .replace("غیر\u200Cرایگان", "اختصاصی")
                .replace("رایگان", "عمومی")
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Artist(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val name: String = "",
    val instrument: String = "",
    val biography: String = "",
    val resume: String = "",
    val imageUrl: String = "",
    val aparatLink: String = "",
    val socialLinks: String = "",
    val contactInfo: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Venue(
    @DocumentId val id: String = "",
    val venueType: String = "HALL",
    val genreKey: String = "intro",
    val name: String = "",
    val activityType: String = "",
    val address: String = "",
    val phone: String = "",
    val capacity: String = "",
    val styles: String = "",
    val upcomingPrograms: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val registrationLink: String = "",
    val reservationLink: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CampaignRequirement(
    val id: String = "",
    val instrument: String = "",
    val count: Int = 1,
    val parts: List<String> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class Campaign(
    @DocumentId val id: String = "",
    val title: String = "",
    val colorCategory: String = "RED",
    val ounBaMan: Boolean = false,
    val summary: String = "",
    val description: String = "",
    val goals: String = "",
    val conditions: String = "",
    val imageUrl: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val registrationLink: String = "",
    val participationLink: String = "",
    val contactInfo: String = "",
    val status: String = "ACTIVE",
    val requirements: List<CampaignRequirement> = emptyList(),
    val linkedVenueNames: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isActiveCampaign: Boolean
        get() = !status.trim().equals("INACTIVE", ignoreCase = true)
}

object CampaignRequirementsCodec {
    private const val TAG_START = "[MOK_REQ]"
    private const val TAG_END = "[/MOK_REQ]"

    fun encodeIntoConditions(
        cleanConditions: String,
        requirements: List<CampaignRequirement>,
        linkedVenueNames: List<String>
    ): String {
        val base = stripEncodedBlock(cleanConditions).trim()
        val cleanReqs = requirements.filter { it.instrument.isNotBlank() }
        val cleanVenues = linkedVenueNames.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanReqs.isEmpty() && cleanVenues.isEmpty()) return base
        val root = org.json.JSONObject().apply {
            put("reqs", org.json.JSONArray().apply {
                cleanReqs.forEach { r ->
                    put(org.json.JSONObject().apply {
                        put("id", r.id.ifBlank { "req_${r.instrument.hashCode()}" })
                        put("instrument", r.instrument.trim())
                        put("count", r.count.coerceAtLeast(1))
                        put("parts", org.json.JSONArray(r.parts.map { it.trim() }.filter { it.isNotBlank() }))
                    })
                }
            })
            put("venues", org.json.JSONArray(cleanVenues))
        }.toString()
        return if (base.isBlank()) "$TAG_START$root$TAG_END" else "$base\n$TAG_START$root$TAG_END"
    }

    fun stripEncodedBlock(rawConditions: String): String {
        val start = rawConditions.indexOf(TAG_START)
        if (start < 0) return rawConditions
        val end = rawConditions.indexOf(TAG_END, start + TAG_START.length)
        if (end < 0) return rawConditions
        return (rawConditions.substring(0, start) + rawConditions.substring(end + TAG_END.length)).trim()
    }

    fun decodeFromConditions(
        rawConditions: String
    ): Triple<String, List<CampaignRequirement>, List<String>> {
        val start = rawConditions.indexOf(TAG_START)
        val end = if (start >= 0) rawConditions.indexOf(TAG_END, start + TAG_START.length) else -1
        if (start < 0 || end < 0) {
            return Triple(rawConditions.trim(), emptyList(), emptyList())
        }
        val jsonStr = rawConditions.substring(start + TAG_START.length, end).trim()
        val cleanCond = stripEncodedBlock(rawConditions)
        return runCatching {
            val obj = org.json.JSONObject(jsonStr)
            val reqArr = obj.optJSONArray("reqs") ?: org.json.JSONArray()
            val reqs = buildList {
                for (i in 0 until reqArr.length()) {
                    val item = reqArr.optJSONObject(i) ?: continue
                    val inst = item.optString("instrument").trim()
                    if (inst.isBlank()) continue
                    val partsArr = item.optJSONArray("parts") ?: org.json.JSONArray()
                    val parts = buildList {
                        for (p in 0 until partsArr.length()) {
                            val pt = partsArr.optString(p).trim()
                            if (pt.isNotBlank()) add(pt)
                        }
                    }
                    add(
                        CampaignRequirement(
                            id = item.optString("id").ifBlank { "req_$i" },
                            instrument = inst,
                            count = item.optInt("count", 1).coerceAtLeast(1),
                            parts = parts
                        )
                    )
                }
            }
            val venArr = obj.optJSONArray("venues") ?: org.json.JSONArray()
            val venues = buildList {
                for (i in 0 until venArr.length()) {
                    val v = venArr.optString(i).trim()
                    if (v.isNotBlank()) add(v)
                }
            }
            Triple(cleanCond, reqs, venues)
        }.getOrElse {
            Triple(cleanCond, emptyList(), emptyList())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Store(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val logoUrl: String = "",
    val imageUrl: String = "",
    val address: String = "",
    val phone: String = "",
    val products: String = "",
    val services: String = "",
    val website: String = "",
    val socialLinks: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactSettings(
    @DocumentId val id: String = "default",
    val academyName: String = "MOK | تشکل‌های موسیقی کرمانشاه",
    val teacherName: String = "",
    val primaryPhone: String = "+989183596901",
    val supportText: String = "هرجا سؤال یا مشکلی داشتید، با ما تماس بگیرید.",
    val aboutText: String = "MOK شبکه پیونددهنده و راهنمای تشکل‌های مستقل موسیقی کرمانشاه است.",
    val workingHours: String = "",
    val address: String = "کرمانشاه",
    val socialLinks: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RequestStatusHistoryEntry(
    val fromStatus: String = "",
    val toStatus: String = "",
    val adminId: String = "",
    val adminRole: String = "",
    val timestamp: String = "",
    val codeGenerated: Boolean = false,
    val note: String = ""
)

@Keep
@IgnoreExtraProperties
data class RequestAttachment(
    val id: String = "",
    val mediaId: String = "",
    val name: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val kind: String = "DOCUMENT",
    val url: String = ""
)

@Keep
@IgnoreExtraProperties
data class UserRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val isGuest: Boolean = false,
    val userName: String = "",
    val phone: String = "",
    val specialty: String = "",
    val resumeText: String = "",
    val attachments: List<RequestAttachment> = emptyList(),
    val requestType: String = "CONTACT",
    val targetTitle: String = "",
    val description: String = "",
    val organizationId: String = "",
    val participantRole: String = "",
    val instrument: String = "",
    val ambassadorId: String = "",
    val ambassadorName: String = "",
    val status: String = "NEW",
    val assignedTo: String = "",
    val reviewNotes: String = "",
    val oneTimeCode: String = "",
    val codeGeneratedAt: String = "",
    val codeUsedAt: String = "",
    val reviewedByAdminId: String = "",
    val reviewedAt: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val statusHistory: List<RequestStatusHistoryEntry> = emptyList(),
    val trackingCode: String = "",
    val sourceModule: String = "",
    val publicResponse: String = "",
    val idempotencyKey: String = "",
    val liaisonsCount: Int = 0,
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object UserRequestStatus {
    const val NEW = "NEW"
    const val SUBMITTED = "SUBMITTED"
    const val PENDING_REVIEW = "PENDING_REVIEW"
    const val REVIEWED = "REVIEWED"
    const val REVIEWING = "REVIEWING"
    const val NEEDS_INFO = "NEEDS_INFO"
    const val NEEDS_REVISION = "NEEDS_REVISION"
    const val WAITLISTED = "WAITLISTED"
    const val APPROVED = "APPROVED"
    const val COMPLETED = "COMPLETED"
    const val REJECTED = "REJECTED"
    const val CANCELLED = "CANCELLED"
    const val SUSPENDED = "SUSPENDED"
    const val RESOLVED = "RESOLVED"
    const val CLOSED = "CLOSED"

    val allowedStatuses: Set<String> = setOf(
        NEW, SUBMITTED, PENDING_REVIEW, REVIEWED, REVIEWING,
        NEEDS_INFO, NEEDS_REVISION, WAITLISTED,
        APPROVED, COMPLETED, REJECTED, CANCELLED, SUSPENDED, RESOLVED, CLOSED
    )

    val adminActionStatuses: List<String> = listOf(
        NEW, PENDING_REVIEW, REVIEWING, NEEDS_REVISION, NEEDS_INFO,
        WAITLISTED, APPROVED, COMPLETED, REJECTED, CANCELLED, SUSPENDED, CLOSED
    )

    val filterStatuses: List<Pair<String, String>> = listOf(
        "ALL" to "همه وضعیت‌ها",
        NEW to "در انتظار بررسی",
        PENDING_REVIEW to "ثبت‌شده / در صف بررسی",
        REVIEWING to "در حال بررسی",
        NEEDS_REVISION to "نیاز به اصلاح",
        NEEDS_INFO to "نیاز به تکمیل",
        WAITLISTED to "لیست انتظار",
        APPROVED to "تأیید شده",
        COMPLETED to "تکمیل‌شده",
        REJECTED to "رد شده",
        CANCELLED to "لغو شده",
        SUSPENDED to "معلق",
        CLOSED to "مختومه"
    )

    val editableByUserStatuses: Set<String> = setOf(
        NEW, SUBMITTED, NEEDS_INFO, NEEDS_REVISION
    )

    val cancellableByUserStatuses: Set<String> = setOf(
        NEW, SUBMITTED, PENDING_REVIEW, REVIEWING, NEEDS_INFO, NEEDS_REVISION, WAITLISTED
    )

    fun labelFa(raw: String): String = when (raw.trim().uppercase()) {
        NEW, "PENDING" -> "در انتظار بررسی"
        SUBMITTED -> "ثبت شده"
        PENDING_REVIEW -> "در صف بررسی"
        REVIEWED -> "بررسی‌شده"
        REVIEWING -> "در حال بررسی"
        NEEDS_INFO -> "نیاز به تکمیل"
        NEEDS_REVISION -> "نیاز به اصلاح"
        WAITLISTED -> "لیست انتظار"
        APPROVED -> "تأیید شده"
        COMPLETED, RESOLVED -> "تکمیل‌شده"
        REJECTED -> "رد شده"
        CANCELLED -> "لغو شده"
        SUSPENDED -> "معلق"
        CLOSED -> "مختومه"
        else -> raw
    }
}

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val roomType: String = "HOUSE",
    val scopeKey: String = "",
    val description: String = "",
    val allowMedia: Boolean = true,
    val memberIds: List<String> = emptyList(),
    val createdBy: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderUsername: String = "",
    val senderAvatarUrl: String = "",
    val senderRole: String = "USER",
    val isMine: Boolean = false,
    val isReadByOthers: Boolean = false,
    val messageType: String = "TEXT",
    val text: String = "",
    val attachmentUrl: String = "",
    val sharedWorkTitle: String = "",
    val replyToId: String = "",
    val replyPreview: String = "",
    val attachmentName: String = "",
    val attachmentSizeBytes: Long = 0L,
    val attachmentMime: String = "",
    val readBy: List<String> = emptyList(),
    val reactions: Map<String, List<String>> = emptyMap(),
    val durationSec: Int = 0,
    val deliveryStatus: String = "SENT",
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val clientMessageId: String = "",
    val isEdited: Boolean = false,
    val editedAtText: String = "",
    val forwardedFromName: String = "",
    val replyToSenderName: String = "",
    val linkPreview: ChatLinkPreview? = null,
    val attachments: List<ChatAttachmentItem> = emptyList(),
    val createdAtEpochMs: Long = 0L,
    val localFailureReason: String = ""
)

@Keep
data class PublicMemberProfile(
    val identifier: String = "",
    val publicUsername: String = "",
    val displayName: String = "",
    val role: String = "USER",
    val roleLabel: String = "",
    val avatarUrl: String = "",
    val primaryInstrument: String = "",
    val ageGroup: String = "",
    val goalSummary: String = "",
    val organizationId: String = "",
    val positionLabel: String = "",
    val internalUserId: String = ""
) {
    val formattedUsername: String
        get() = publicUsername.trim().removePrefix("@").takeIf { it.isNotBlank() }?.let { "@$it" } ?: ""
}

@Keep
@IgnoreExtraProperties
data class ChatReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val roomId: String = "",
    val messageId: String = "",
    val reportedUserId: String = "",
    val reportedUserName: String = "",
    val reason: String = "",
    val status: String = "NEW",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val blockerId: String = "",
    val blockedUserId: String = "",
    val blockedUsername: String = "",
    val blockedUserName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupProductionRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val membersSummary: String = "",
    val organizationId: String = "",
    val organizationTitle: String = "",
    val activityType: String = "",
    val genre: String = "",
    val neededInstruments: String = "",
    val projectDetails: String = "",
    val rehearsalVenue: String = "",
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val id: String = "",
    val ownerType: String = "STORE", // STORE, HOUSE, VENUE, ORG, PLATFORM
    val ownerId: String = "",
    val ownerTitle: String = "",
    val title: String = "",
    val description: String = "",
    val productType: String = "PHYSICAL", // PHYSICAL, DIGITAL, SERVICE, COURSE
    val categoryTitle: String = "",
    val priceText: String = "",
    val saleStatus: String = "AVAILABLE", // AVAILABLE, INQUIRY, SOLD_OUT, COMING_SOON
    val purchaseLink: String = "",
    val imageUrl: String = "",
    val mediaUrl: String = "",
    val relatedEventId: String = "",
    val published: Boolean = true,
    val featuredInBargRizan: Boolean = false,
    val showcaseCategory: String = "", // HALL, CLUB, HOUSE, SOCIETY
    val showcaseRank: Long = 0L,
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TicketStatusHistoryEntry(
    val fromStatus: String = "",
    val toStatus: String = "",
    val actorId: String = "",
    val actorUsername: String = "",
    val actorRole: String = "",
    val timestamp: String = ""
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val ticketCode: String = "",
    val userId: String = "",
    val userName: String = "",
    val phone: String = "",
    val subject: String = "",
    val category: String = "GENERAL",
    val status: String = "OPEN", // OPEN, PENDING, IN_PROGRESS, ANSWERED, CLOSED
    val priority: String = "NORMAL", // LOW, NORMAL, HIGH, URGENT
    val assignedAdminUsername: String = "",
    val assignedAdminTitle: String = "",
    val lastResponseAtText: String = "",
    val messagesCount: Int = 0,
    val internalNotesCount: Int = 0,
    val internalNotes: List<TicketInternalNote> = emptyList(),
    val statusHistory: List<TicketStatusHistoryEntry> = emptyList(),
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicketMessage(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val isAdmin: Boolean = false,
    val body: String = "",
    val messageType: String = "TEXT", // TEXT, VOICE
    val audioUrl: String = "",
    val audioFileName: String = "",
    val audioMime: String = "",
    val audioSizeBytes: Long = 0L,
    val durationSec: Int = 0,
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val isVoiceMessage: Boolean
        get() = messageType.equals("VOICE", ignoreCase = true) || audioUrl.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val targetRole: String = "",
    val targetOrganizationId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "ANNOUNCEMENT", // NEWS, ANNOUNCEMENT, EVENT, PROGRAM, CALL, MANAGEMENT, APP_UPDATE
    val routeKey: String = "HOME",
    val imageUrl: String = "",
    val targetVersionCode: Int = 0,
    val targetVersionName: String = "",
    val downloadUrl: String = "",
    val actionLabel: String = "",
    val publishedAtText: String = "",
    val status: String = "PUBLISHED", // DRAFT, SCHEDULED, PUBLISHED
    val scheduledAt: String = "",
    val deliveryStatus: String = "DISPATCHED_PULL_READY",
    val deliveredCount: Int = 0,
    val failedCount: Int = 0,
    val audienceMode: String = "ALL",
    val targetUserIds: List<String> = emptyList(),
    val targetSectionType: String = "",
    val targetSectionId: String = "",
    val targetMembershipStatus: String = "",
    val targetSummary: String = "",
    val targetedRecipientsCount: Int = 0,
    val targetedTokensCount: Int = 0,
    val readBy: List<String> = emptyList(),
    val isRead: Boolean = false,
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val isAppUpdate: Boolean
        get() = category.equals("APP_UPDATE", ignoreCase = true) ||
            category.equals("UPDATE", ignoreCase = true) ||
            routeKey.equals("APP_UPDATE", ignoreCase = true)
}

data class OunBaManBranchConfig(
    val key: String = "DARK",
    val title: String = "",
    val subtitle: String = "",
    val description: String = ""
)

data class OunBaManConfig(
    val heroTitle: String = "پویش اون با من",
    val heroSubtitle: String = "تجربه چندلایه پاییزی موسیقی کرمانشاه در چهار شاخه رنگی و سه لایه مفهومی",
    val mantleTitle: String = "لایه گوشته (Mantle)",
    val mantleDescription: String = "جریان درونی انگیزه، تمرین پیوسته و پیوند هنرجو با ریشه‌های موسیقایی.",
    val crustTitle: String = "لایه پوسته (Crust)",
    val crustDescription: String = "تجلی بیرونی اثر، اجراهای صحنه‌ای و همکاری میان‌تشکلی در کرمانشاه.",
    val waterTitle: String = "لایه آب (Water)",
    val waterDescription: String = "سیالیت، احساس، خلق مشترک و هم‌افزایی آزاد میان سبک‌ها و نسل‌ها.",
    val branches: List<OunBaManBranchConfig> = listOf(
        OunBaManBranchConfig("DARK", "شاخه تیره (DARK)", "۶ سبک تخصصی و ساختار رده‌بندی اجرا", "شامل سبک‌های سنتی، پاپ، راک، محلی، کلاسیک و تلفیقی."),
        OunBaManBranchConfig("RED", "شاخه قرمز (RED)", "انرژی، کنش و صحنه‌های پرشور", "برنامه‌ها و فراخوان‌های پرانرژی اجرایی و هم‌نوازی."),
        OunBaManBranchConfig("GREEN", "شاخه سبز (GREEN)", "رویش، آموزش و استعدادهای نو", "مسیر شکوفایی، کارگاه‌ها و هدایت استعدادهای تازه."),
        OunBaManBranchConfig("BLUE", "شاخه آبی (BLUE)", "آرامش، همبستگی و گفتگو", "شبکه ارتباطی، پویش‌های اجتماعی و حمایت فرهنگی.")
    )
)

fun <T> List<T>.distinctByNormalizedId(idSelector: (T) -> String): List<T> {
    if (size <= 1) return this
    val seen = HashSet<String>(size)
    return filter { item ->
        val normalizedId = idSelector(item).trim()
        normalizedId.isEmpty() || seen.add(normalizedId)
    }
}

fun normalizeOunBaManHeroTitle(rawTitle: String): String {
    val trimmed = rawTitle.trim()
    if (trimmed.isEmpty()) return "پویش اون با من"
    return trimmed
        .replace("پویش جهان آن با من", "پویش اون با من")
        .replace("پویش جهان اون با من", "پویش اون با من")
        .replace("آن با من", "اون با من")
}

data class RegistrationFormField(
    val id: String = "",
    val label: String = "",
    val placeholder: String = "",
    val fieldType: String = "TEXT", // TEXT, SELECT
    val step: Int = 2,
    val required: Boolean = false,
    val options: List<String> = emptyList(),
    val active: Boolean = true
)

data class RegistrationFormConfig(
    val enabled: Boolean = true,
    val fields: List<RegistrationFormField> = emptyList()
)

data class AdminDashboardStats(
    val usersCount: Int = 0,
    val organizationsCount: Int = 0,
    val productsCount: Int = 0,
    val eventsCount: Int = 0,
    val workshopsCount: Int = 0,
    val membershipsCount: Int = 0,
    val pendingMembershipsCount: Int = 0,
    val requestsCount: Int = 0,
    val newRequestsCount: Int = 0,
    val chatRoomsCount: Int = 0,
    val directOrGroupRoomsCount: Int = 0,
    val ticketsCount: Int = 0,
    val unansweredTicketsCount: Int = 0,
    val timersCount: Int = 0,
    val chairsCount: Int = 0
)

sealed interface ChatUploadState {
    data object Idle : ChatUploadState
    data class Uploading(val fileName: String, val sizeBytes: Long, val progress: Float) : ChatUploadState
    data class Ready(val url: String, val fileName: String, val sizeBytes: Long, val mimeType: String) : ChatUploadState
    data class Error(val message: String) : ChatUploadState
}

data class LiaisonContact(
    val fullName: String = "",
    val gradeLevel: String = "",
    val className: String = "",
    val responsibility: String = ""
)

data class InternalBanner(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val ctaLabel: String = "مشاهده",
    val placement: String = "ALL", // ALL, HOME, PERFORMANCES, PROGRAMS, CLUBS, CAMPAIGNS
    val targetRouteKey: String = "PROGRAMS",
    val accentColorHex: Long = 0xFF8C1D24,
    val active: Boolean = true,
    val sortOrder: Long = 0L
)

enum class BargRizanEmoji(val symbol: String, val labelFa: String) {
    CLAP("👏", "تشویق"),
    CELEBRATE("🎉", "آفرین"),
    HEART("❤️", "پسند ویژه"),
    FIRE("🔥", "درخشش")
}

data class BargRizanComment(
    val id: String = "",
    val entryId: String = "",
    val userId: String = "",
    val userName: String = "",
    val body: String = "",
    val createdAtText: String = "هم‌اکنون"
)

data class BargRizanMonthlyEntry(
    val id: String = "",
    val monthKey: String = "esfand_1404",
    val monthTitle: String = "اسفند ۱۴۰۴",
    val isCurrentMonth: Boolean = true,
    val performerOrGroupName: String = "",
    val title: String = "",
    val intro: String = "",
    val fullStory: String = "",
    val organizationTitle: String = "",
    val genreOrInstrument: String = "",
    val mediaId: String = "",
    val videoUrl: String = "",
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val emojiCounts: Map<String, Int> = emptyMap(),
    val status: String = "APPROVED", // APPROVED, PENDING_CHALLENGER, REPLACED
    val challengerNote: String = ""
)

data class PartnerCenterInfo(
    val id: String = "",
    val name: String = "",
    val badge: String = "",
    val shortIntro: String = "",
    val servicesAndCertificates: String = "",
    val conditions: String = "",
    val routeKey: String = "ORG_TRACKS",
    val accentHex: Long = 0xFF1F4E5F
)

data class CertificateCenterInfo(
    val id: String = "",
    val centerName: String = "",
    val certificateTypes: String = "",
    val applicationsAndValue: String = "",
    val conditions: String = "",
    val applicationSteps: String = ""
)

sealed interface AccessCheckResult {
    data object Allowed : AccessCheckResult
    data class Denied(val message: String, val isAtlasUser: Boolean = false) : AccessCheckResult
}

/**
 * Centralized MOK membership & permission enforcement (independent of UI hiding).
 */
object MokAccessPolicy {

    fun isSpecializedOrHigher(session: PortalAuthSession): Boolean {
        if (!session.authenticated) return false
        return session.isAdminSession ||
            session.isAmbassador ||
            session.isAngelsApproved ||
            session.position.isSpecializedTrack
    }

    fun canAccessClubChat(session: PortalAuthSession, roomType: String): AccessCheckResult {
        if (!roomType.equals("CLUB", ignoreCase = true)) {
            return if (session.authenticated) AccessCheckResult.Allowed
            else AccessCheckResult.Denied("برای ورود به فضای گفتگو، ابتدا با حساب کاربری خود وارد شوید.")
        }
        if (session.isAngelsApproved) return AccessCheckResult.Allowed
        return when {
            !session.authenticated -> AccessCheckResult.Denied(
                "گفتگوی کلوب‌ها منحصراً ویژه اعضای تأییدشده جایگاه «انجلسها» است. لطفاً ابتدا وارد شوید."
            )
            session.position == UserPosition.ATLAS -> AccessCheckResult.Denied(
                "دسترسی «اطلس هنرمندان» شامل مشاهده کلوب‌ها و فضاها است؛ ورود به اتاق گفتگوی کلوب‌ها منحصراً برای اعضای تأییدشده «انجلسها» (Angels) فعال می‌باشد.",
                isAtlasUser = true
            )
            else -> AccessCheckResult.Denied(
                "ورود به گفتگوی کلوب‌ها منحصراً ویژه اعضای تأییدشده جایگاه «انجلسها» است."
            )
        }
    }

    fun canAccessManagementChat(session: PortalAuthSession): AccessCheckResult {
        if (session.canAccessManagementChat) return AccessCheckResult.Allowed
        return AccessCheckResult.Denied(
            "تالار هم‌اندیشی و مدیریت موک منحصراً ویژه مالک، ادمین‌ها و اعضای مجاز مدیریت است."
        )
    }

    fun canAccessTeamForum(
        session: PortalAuthSession,
        authorizedUserIds: Set<String> = emptySet(),
        serverAccessStatus: TeamForumAccessStatus? = null
    ): AccessCheckResult {
        if (!session.authenticated || session.isRevoked) {
            return AccessCheckResult.Denied(
                "تالار هم‌اندیشی و مدیریت موک منحصراً ویژه مالک و اعضای مجاز مدیریت است."
            )
        }
        if (session.resolvedIsPrimaryOwner) {
            return AccessCheckResult.Allowed
        }
        when (serverAccessStatus) {
            TeamForumAccessStatus.GRANTED -> return AccessCheckResult.Allowed
            TeamForumAccessStatus.DISABLED -> return AccessCheckResult.Denied(
                "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK موقتاً غیرفعال شده است."
            )
            TeamForumAccessStatus.REVOKED -> return AccessCheckResult.Denied(
                "دسترسی شما به تالار هم‌اندیشی و مدیریت MOK لغو شده است."
            )
            TeamForumAccessStatus.NONE, null -> Unit
        }
        val roleAllowed = session.canAccessManagementChat ||
            session.role == UserRole.OWNER ||
            session.role == UserRole.ADMIN ||
            session.role == UserRole.ORG_MANAGER
        val explicitAllowed = session.userId.isNotBlank() && session.userId in authorizedUserIds
        return if (roleAllowed || explicitAllowed) {
            AccessCheckResult.Allowed
        } else {
            AccessCheckResult.Denied(
                "ورود به تالار هم‌اندیشی و مدیریت موک منحصراً برای مالک و اعضای مجاز مدیریت امکان‌پذیر است."
            )
        }
    }

    fun canSendInRoom(
        session: PortalAuthSession,
        room: ChatRoom,
        spaceMemberships: List<SpaceSubscriptionMember>,
        moderationState: ChatModerationState = ChatModerationState(),
        nowMs: Long = com.example.util.ServerClock.nowMs(),
        teamForumAuthorizedUserIds: Set<String> = emptySet(),
        sectionMemberships: List<SectionMembershipItem> = emptyList()
    ): AccessCheckResult {
        if (!session.authenticated || session.isRevoked) {
            return AccessCheckResult.Denied("برای ارسال پیام ابتدا با حساب کاربری خود وارد شوید.")
        }
        val cleanType = room.roomType.trim().uppercase()
        if (cleanType == "MANAGEMENT" || room.id == SeedData.MANAGEMENT_CHAT_ROOM_ID) {
            return canAccessManagementChat(session)
        }
        if (cleanType == "TEAM_FORUM" || room.id == SeedData.TEAM_FORUM_ROOM_ID) {
            return canAccessTeamForum(session, teamForumAuthorizedUserIds)
        }
        if ((!room.active || moderationState.isRoomDisabled(room.id)) && !session.canAccessManagementChat) {
            return AccessCheckResult.Denied("این اتاق گفتگو در حال حاضر توسط مدیریت غیرفعال شده است.")
        }
        val ban = moderationState.banFor(room.id, session.userId)
        if (ban != null && !session.canAccessManagementChat) {
            if (ban.banned) {
                return AccessCheckResult.Denied("دسترسی شما به این اتاق گفتگو توسط مدیریت مسدود شده است.")
            }
            if (ban.muted) {
                return AccessCheckResult.Denied("امکان ارسال پیام شما در این اتاق توسط مدیریت محدود شده است.")
            }
        }
        if (cleanType == "HALL") {
            return AccessCheckResult.Allowed
        }
        return canAccessSubscribedSpaceChat(
            session = session,
            room = room,
            spaceMemberships = spaceMemberships,
            nowMs = nowMs,
            teamForumAuthorizedUserIds = teamForumAuthorizedUserIds,
            sectionMemberships = sectionMemberships
        )
    }

    fun canAccessSubscribedSpaceChat(
        session: PortalAuthSession,
        room: ChatRoom,
        spaceMemberships: List<SpaceSubscriptionMember>,
        nowMs: Long = com.example.util.ServerClock.nowMs(),
        teamForumAuthorizedUserIds: Set<String> = emptySet(),
        sectionMemberships: List<SectionMembershipItem> = emptyList()
    ): AccessCheckResult {
        val cleanType = room.roomType.trim().uppercase()
        if (cleanType == "MANAGEMENT" || room.id == SeedData.MANAGEMENT_CHAT_ROOM_ID) {
            return canAccessManagementChat(session)
        }
        if (cleanType == "TEAM_FORUM" || room.id == SeedData.TEAM_FORUM_ROOM_ID) {
            return canAccessTeamForum(session, teamForumAuthorizedUserIds)
        }
        if (cleanType == "HALL") {
            return if (session.authenticated) AccessCheckResult.Allowed
            else AccessCheckResult.Denied("برای ورود به گفتگوی زنده تالار، ابتدا وارد حساب کاربری خود شوید.")
        }
        if (cleanType != "HOUSE" && cleanType != "CLUB") {
            return if (session.authenticated) AccessCheckResult.Allowed
            else AccessCheckResult.Denied("برای ورود به فضای گفتگو، ابتدا با حساب کاربری خود وارد شوید.")
        }
        if (!session.authenticated || session.userId.isBlank()) {
            val label = if (cleanType == "HOUSE") "خانه‌های تخصصی" else "کلوب‌ها"
            return AccessCheckResult.Denied(
                "ورود به فضای گفتگوی $label منحصراً پس از ثبت درخواست عضویت و تأیید آن توسط مدیریت امکان‌پذیر است."
            )
        }
        if (session.isAdminSession && !session.isRevoked) {
            return AccessCheckResult.Allowed
        }
        val normalizedScope = room.scopeKey.trim().removePrefix("venue_").removePrefix("room_")
        val normalizedRoomId = room.id.trim().removePrefix("room_").removePrefix("venue_")
        val candidateTargetIds = setOf(
            room.scopeKey.trim(),
            normalizedScope,
            "venue_$normalizedScope",
            normalizedRoomId,
            "venue_$normalizedRoomId"
        ).filter { it.isNotBlank() }.toSet()

        if (cleanType == "CLUB" && ("club_public" in candidateTargetIds || "venue_club_public" in candidateTargetIds)) {
            return AccessCheckResult.Allowed
        }

        val hasActiveSpace = spaceMemberships.any { m ->
            m.targetType.trim().uppercase() == cleanType &&
                (m.targetId.trim() in candidateTargetIds ||
                    m.targetId.trim().removePrefix("venue_") in candidateTargetIds) &&
                (m.userId == session.userId || (session.phone.isNotBlank() && m.phone == session.phone)) &&
                m.isMembershipActive(nowMs)
        }
        val hasActiveSection = sectionMemberships.any { sm ->
            sm.sectionType.wireValue == cleanType &&
                (sm.sectionId.trim() in candidateTargetIds ||
                    sm.sectionId.trim().removePrefix("venue_") in candidateTargetIds) &&
                (sm.userId == session.userId || (session.phone.isNotBlank() && sm.userPhone == session.phone)) &&
                sm.hasValidAccess(nowMs)
        }
        if (hasActiveSpace || hasActiveSection) return AccessCheckResult.Allowed
        return if (cleanType == "HOUSE") {
            AccessCheckResult.Denied(
                "ورود به گفتگوی «${room.title}» نیازمند تأیید درخواست عضویت است. از بخش «اجراها ← خانه‌ها» درخواست عضویت خود را ثبت کنید."
            )
        } else {
            AccessCheckResult.Denied(
                "ورود به گفتگوی «${room.title}» نیازمند تأیید درخواست عضویت است. از بخش «اجراها ← کلوب‌ها» درخواست عضویت خود را ثبت کنید."
            )
        }
    }

    fun canJoinEventAsSpectator(session: PortalAuthSession): AccessCheckResult =
        AccessCheckResult.Allowed

    fun canJoinEventAsParticipant(
        session: PortalAuthSession,
        hasExpertApprovedRole: Boolean = false
    ): AccessCheckResult {
        if (!session.authenticated) {
            return AccessCheckResult.Denied("برای ثبت‌نام اجراکننده / نقش نیازمند تأیید کارشناس، ابتدا وارد حساب کاربری خود شوید.")
        }
        if (session.isAdminSession && !session.isRevoked) return AccessCheckResult.Allowed
        if (hasExpertApprovedRole) return AccessCheckResult.Allowed
        return AccessCheckResult.Denied(
            "این نقش نیازمند ثبت درخواست و تأیید کارشناس است؛ تا زمان تأیید، دسترسی به امکانات اختصاصی آن مسدود است."
        )
    }

    fun canJoinWorkshop(session: PortalAuthSession, workshop: Workshop): AccessCheckResult {
        if (!session.authenticated) {
            return AccessCheckResult.Denied("برای ثبت‌نام در کارگاه، لطفاً ابتدا وارد حساب کاربری خود شوید.")
        }
        val cond = workshop.conditions.trim()
        val requiresSpecialized = !workshop.free ||
            cond.contains("تخصصی") ||
            cond.contains("اختصاصی") ||
            cond.contains("انجلس") ||
            cond.contains("انجلز")
        if (!requiresSpecialized || isSpecializedOrHigher(session)) {
            return AccessCheckResult.Allowed
        }
        return AccessCheckResult.Denied(
            "ثبت‌نام در این کارگاه ویژه اعضای جامعه اختصاصی، اطلس هنرمندان و انجلسهای تأییدشده است."
        )
    }

    fun canJoinCampaign(session: PortalAuthSession, campaign: Campaign): AccessCheckResult {
        if (!session.authenticated) {
            return AccessCheckResult.Denied("برای مشارکت در پویش، لطفاً ابتدا وارد حساب کاربری خود شوید.")
        }
        val cond = campaign.conditions.trim()
        val requiresSpecialized = cond.contains("تخصصی") ||
            cond.contains("اختصاصی") ||
            cond.contains("انجلس") ||
            cond.contains("انجلز")
        if (!requiresSpecialized || isSpecializedOrHigher(session)) {
            return AccessCheckResult.Allowed
        }
        return AccessCheckResult.Denied(
            "این پویش ویژه اعضای جامعه اختصاصی، اطلس هنرمندان یا انجلسها است."
        )
    }
}

enum class NotableMemberSector(
    val key: String,
    val titleFa: String,
    val badgeLabel: String,
    val accentHex: Long
) {
    GOLDEN_ANGELS("GOLDEN_ANGELS", "Golden Angels", "Golden Angels", 0xFFD9A83E),
    CLUB("CLUB", "Club", "کلوب‌های موسیقی", 0xFF125A6B),
    HALL("HALL", "گروه‌نوازی و اجرا", "گروه‌نوازی و اجراها", 0xFF0C2B54),
    ATLAS("ATLAS", "Atlas", "اطلس هنرمندان", 0xFF5E1B24);

    companion object {
        fun fromKey(raw: String?): NotableMemberSector {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: GOLDEN_ANGELS
        }
    }
}

data class NotableMember(
    val id: String = "",
    val fullName: String = "",
    val titleOrRole: String = "",
    val sector: String = NotableMemberSector.GOLDEN_ANGELS.key,
    val organizationOrGroup: String = "",
    val instrumentOrSpecialty: String = "",
    val achievementQuote: String = "",
    val story: String = "",
    val photoUrl: String = "",
    val editionTitle: String = "ویژه‌نامه افتخار MOK",
    val featured: Boolean = false,
    val published: Boolean = true,
    val sortOrder: Long = 0L,
    val createdAtText: String = ""
)

enum class SuggestionCategory(val key: String, val titleFa: String) {
    PLATFORM_UX("PLATFORM_UX", "بهبود برنامه و امکانات"),
    NEW_ORG_OR_EVENT("NEW_ORG_OR_EVENT", "تشکل، رویداد یا جشنواره جدید"),
    EDUCATION_WORKSHOP("EDUCATION_WORKSHOP", "آموزش و کارگاه تخصصی"),
    COMMUNITY_CLUBS("COMMUNITY_CLUBS", "کلوب‌ها و هم‌افزایی اعضا"),
    OTHER("OTHER", "سایر ایده‌ها");

    companion object {
        fun fromKey(raw: String?): SuggestionCategory {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: PLATFORM_UX
        }
    }
}

enum class SuggestionStatus(val key: String, val titleFa: String) {
    PENDING("PENDING", "در انتظار بررسی"),
    REVIEWED("REVIEWED", "بررسی‌شده"),
    ACCEPTED("ACCEPTED", "پذیرفته‌شده"),
    IMPLEMENTED("IMPLEMENTED", "اجرا شده"),
    ARCHIVED("ARCHIVED", "بایگانی");

    companion object {
        fun fromKey(raw: String?): SuggestionStatus {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: PENDING
        }
    }
}

data class SuggestionItem(
    val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorPhone: String = "",
    val title: String = "",
    val category: String = SuggestionCategory.PLATFORM_UX.key,
    val description: String = "",
    val status: String = SuggestionStatus.PENDING.key,
    val adminResponse: String = "",
    val isPublicFeatured: Boolean = false,
    val createdAtText: String = "",
    val createdAt: Timestamp? = null
)

enum class CountdownScope(val key: String, val titleFa: String) {
    ALL("ALL", "همه بخش‌ها (خانه و رویدادها)"),
    MUSIC_NIGHTS("MUSIC_NIGHTS", "شب‌های موسیقی کرمانشاه"),
    HALLS("HALLS", "تالارها و سالن‌های اجرا"),
    CLUBS("CLUBS", "کلوب‌ها و باشگاه‌ها"),
    BAND("BAND", "گروه‌نوازی (Band)"),
    CAMPAIGNS("CAMPAIGNS", "پویش‌های فعال");

    companion object {
        fun fromRaw(raw: String?): CountdownScope {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: ALL
        }
    }
}

data class CountdownRemaining(
    val totalMillis: Long,
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val isExpired: Boolean
)

data class ClubPublicProgram(
    val id: String = "",
    val title: String = "",
    val dateTimeText: String = "",
    val location: String = "",
    val description: String = "",
    val details: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L
)

data class MusicClinicCategorySpec(
    val id: String,
    val titleFa: String,
    val titleEn: String,
    val phraseFa: String
)

data class MusicClinicProblemAxis(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val subgroups: List<String> = emptyList(),
    val active: Boolean = true,
    val sortOrder: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class EventCountdownTimer(
    @DocumentId val id: String = "",
    val title: String = "",
    val eventDateText: String = "",
    val eventTimeText: String = "",
    val targetEpochMs: Long = 0L,
    val description: String = "",
    val location: String = "",
    val contactPhone: String = "",
    val ticketUrl: String = "",
    val categoryScope: String = CountdownScope.ALL.key,
    val active: Boolean = true,
    val createdBy: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val eventId: String = "",
    val displayTitle: String = "",
    val subText: String = "",
    val posterUrl: String = "",
    val registrationUrl: String = "",
    val displayStartEpochMs: Long = 0L,
    val showDays: Boolean = true,
    val showHours: Boolean = true,
    val showMinutes: Boolean = true,
    val showSeconds: Boolean = true,
    val expiredMessage: String = "این رویداد هم‌اکنون در حال برگزاری یا به پایان رسیده است.",
    val cancelledMessage: String = "این رویداد توسط برگزارکننده لغو شده است.",
    val displayPlacement: String = TimerDisplayPlacement.HOME_AND_EVENT.key,
    val campaignId: String = "",
    val sectionType: String = "",
    val sectionId: String = "",
    val spaceKey: String = ""
) {
    val effectivePlacement: TimerDisplayPlacement
        get() = TimerDisplayPlacement.fromRaw(displayPlacement)

    fun resolvedTitle(): String = displayTitle.ifBlank { title }

    fun resolvedSubText(): String = subText.ifBlank { description }

    fun resolvedCampaignId(): String =
        campaignId.trim().ifBlank {
            if (eventId.startsWith("campaign:", ignoreCase = true)) {
                eventId.substringAfter(":").trim()
            } else {
                ""
            }
        }

    fun remainingAt(nowMs: Long = com.example.util.ServerClock.nowMs()): CountdownRemaining {
        val diff = (targetEpochMs - nowMs).coerceAtLeast(0L)
        if (diff <= 0L) {
            return CountdownRemaining(0L, 0L, 0L, 0L, 0L, isExpired = true)
        }
        val totalSec = diff / 1000L
        val days = totalSec / 86_400L
        val hours = (totalSec % 86_400L) / 3_600L
        val minutes = (totalSec % 3_600L) / 60L
        val seconds = totalSec % 60L
        return CountdownRemaining(diff, days, hours, minutes, seconds, isExpired = false)
    }

    fun shouldDisplayAt(
        nowMs: Long = com.example.util.ServerClock.nowMs(),
        linkedEvent: MusicEvent? = null,
        forHome: Boolean = false
    ): Boolean {
        if (!active) return false
        if (displayStartEpochMs > 0L && nowMs < displayStartEpochMs) return false
        val placement = effectivePlacement
        if (forHome && placement == TimerDisplayPlacement.EVENT_ONLY) return false
        if (!forHome && placement == TimerDisplayPlacement.HOME_ONLY) return false
        if (linkedEvent != null) {
            val status = linkedEvent.effectiveLifecycleStatus(nowMs)
            if (status == EventLifecycleStatus.DRAFT ||
                status == EventLifecycleStatus.SCHEDULED ||
                status == EventLifecycleStatus.ARCHIVED
            ) {
                return false
            }
        }
        return true
    }

    fun matchesScope(scopeKey: String): Boolean {
        val normalized = categoryScope.trim().uppercase().ifBlank { CountdownScope.ALL.key }
        return normalized == CountdownScope.ALL.key || normalized == scopeKey.trim().uppercase()
    }
}

@Keep
@IgnoreExtraProperties
data class ChairSpeaker(
    val id: String = "",
    val name: String = "",
    val info: String = "",
    val photoUrl: String = ""
)

@Keep
@IgnoreExtraProperties
data class ChairMetaConfig(
    val chairId: String = "",
    val speakers: List<ChairSpeaker> = emptyList(),
    val agreeCount: Int = 0,
    val disagreeCount: Int = 0
)

@Keep
@IgnoreExtraProperties
data class FreeThinkingChair(
    @DocumentId val id: String = "",
    val title: String = "",
    val topic: String = "",
    val description: String = "",
    val dateText: String = "",
    val timeText: String = "",
    val location: String = "",
    val moderatorName: String = "",
    val capacity: Int = 40,
    val status: String = "UPCOMING", // UPCOMING, OPEN, COMPLETED, CANCELLED
    val allowSpeakerProposal: Boolean = true,
    val organizationId: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    val speakers: List<ChairSpeaker> = emptyList(),
    val agreeCount: Int = 0,
    val disagreeCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChairRegistration(
    @DocumentId val id: String = "",
    val chairId: String = "",
    val chairTitle: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val registrationKind: String = "ATTENDEE", // ATTENDEE, SPEAKER, SUPPORTER, TOPIC_PROPOSAL
    val proposedTopic: String = "",
    val notes: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminNote: String = "",
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminAuditLog(
    val id: String = "",
    val actorUsername: String = "",
    val actorRole: String = "",
    val actionType: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    val createdAt: String = "",
    val actorId: String = "",
    val result: String = "SUCCESS",
    val metadataSummary: String = "",
    val actorFullName: String = "",
    val actorPhone: String = "",
    val ipAddress: String = "",
    val loginAt: String = "",
    val changeDetails: String = ""
)

data class StudentOnboardingData(
    val firstName: String = "",
    val lastName: String = "",
    val gradeLevel: String = "",
    val schoolName: String = "",
    val knowsMusic: Boolean? = null,
    val specialtyInstrument: String = "",
    val wantsToLearn: Boolean? = null,
    val phone: String = "",
    val wantsAmbassador: Boolean? = null,
    val completedAtText: String = ""
)

data class HouseSubscriptionConfig(
    val houseId: String = "",
    val membershipEnabled: Boolean = true,
    val capacityCount: Int = 40
)

data class ClubSubscriptionConfig(
    val clubId: String = "",
    val capacityCount: Int = 0,
    val active: Boolean = true
)

data class SpaceSubscriptionMember(
    val id: String = "",
    val targetType: String = "HOUSE", // HOUSE, CLUB
    val targetId: String = "",
    val targetTitle: String = "",
    val userId: String = "",
    val userName: String = "",
    val phone: String = "",
    val notes: String = "",
    val status: String = "PENDING_APPROVAL", // PENDING_APPROVAL, ACTIVE, REJECTED, REVOKED, EXPIRED, CANCELLED
    val startedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val adminNote: String = "",
    val rejectionReason: String = "",
    val cancellationReason: String = "",
    val renewalCount: Int = 0,
    val createdAtText: String = ""
) {
    fun effectiveStatus(nowMs: Long = com.example.util.ServerClock.nowMs()): String {
        val raw = status.trim().uppercase()
        return when (raw) {
            "APPROVED", "ACTIVE" -> {
                if (expiresAtEpochMs > 0L && nowMs >= expiresAtEpochMs) "EXPIRED" else "ACTIVE"
            }
            "PENDING", "PENDING_PAYMENT" -> "PENDING_APPROVAL"
            "EXPIRED" -> "EXPIRED"
            "" -> "NONE"
            else -> raw
        }
    }

    fun isMembershipActive(nowMs: Long = com.example.util.ServerClock.nowMs()): Boolean =
        effectiveStatus(nowMs) == "ACTIVE"

    fun daysRemaining(nowMs: Long = com.example.util.ServerClock.nowMs()): Int {
        if (!isMembershipActive(nowMs) || expiresAtEpochMs <= 0L) return 0
        val diff = expiresAtEpochMs - nowMs
        if (diff <= 0L) return 0
        return kotlin.math.ceil(diff.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceAtLeast(0)
    }

    fun statusTitleFa(nowMs: Long = com.example.util.ServerClock.nowMs()): String =
        when (effectiveStatus(nowMs)) {
            "ACTIVE" -> "عضویت فعال"
            "PENDING_APPROVAL" -> "در انتظار تأیید"
            "EXPIRED" -> "منقضی‌شده"
            "REJECTED" -> "ردشده"
            "REVOKED", "CANCELLED" -> "لغوشده"
            else -> "عضو نشده"
        }
}

data class ClubWorkflowStage(
    val stepNumber: Int,
    val key: String,
    val labelFa: String
)

object ClubPerformanceWorkflow {
    val nineStages: List<ClubWorkflowStage> = listOf(
        ClubWorkflowStage(1, "NEW", "۱. ثبت درخواست اجرا"),
        ClubWorkflowStage(2, "GROUP_FORMING", "۲. تشکیل گروه و تکمیل اعضا"),
        ClubWorkflowStage(3, "IN_REVIEW", "۳. بررسی کارشناسی و تأیید اولیه"),
        ClubWorkflowStage(4, "APPROVED", "۴. تأیید و آغاز آموزش و تمرین MOK"),
        ClubWorkflowStage(5, "REHEARSAL", "۵. آماده‌سازی صحنه‌ای و هماهنگی تجهیزات"),
        ClubWorkflowStage(6, "SCHEDULED", "۶. تعیین تالار و زمان‌بندی اجرا"),
        ClubWorkflowStage(7, "PERFORMED", "۷. برگزاری اجرای صحنه‌ای و فیلم‌برداری"),
        ClubWorkflowStage(8, "FILMED_PUBLISHED", "۸. انتشار فیلم اجرا در آرشیو کلوب"),
        ClubWorkflowStage(9, "FEEDBACK_OPEN", "۹. ثبت نظرات و بازخورد کاربران")
    )

    fun stageNumberForStatus(status: String): Int {
        val norm = status.trim().uppercase()
        return nineStages.firstOrNull { it.key == norm }?.stepNumber ?: when (norm) {
            "NEEDS_INFO" -> 2
            "REJECTED" -> 0
            else -> 1
        }
    }
}

data class ClubExecutiveRequest(
    val id: String = "",
    val clubId: String = "",
    val clubTitle: String = "",
    val requestKind: String = "EXECUTION", // EXECUTION, MUSIC_IDEA
    val userId: String = "",
    val userName: String = "",
    val phone: String = "",
    val title: String = "",
    val preferredVenueCity: String = "",
    val equipmentNeeds: String = "",
    val needsFilming: Boolean = false,
    val description: String = "",
    val status: String = "NEW", // NEW, GROUP_FORMING, IN_REVIEW, APPROVED, REHEARSAL, SCHEDULED, PERFORMED, FILMED_PUBLISHED, FEEDBACK_OPEN, NEEDS_INFO, REJECTED
    val adminNote: String = "",
    val createdAtText: String = "",
    val spaceType: String = "CLUB",
    val ensembleName: String = "",
    val groupMembersSummary: String = "",
    val neededInstruments: String = "",
    val trainingSupportNote: String = "",
    val hallAssignment: String = "",
    val scheduledDateTimeText: String = "",
    val publishedVideoMediaId: String = "",
    val publishedVideoUrl: String = ""
) {
    fun stageNumber(): Int = ClubPerformanceWorkflow.stageNumberForStatus(status)

    fun statusTitleFa(): String = when (status.trim().uppercase()) {
        "GROUP_FORMING" -> "تشکیل گروه"
        "IN_REVIEW" -> "در حال بررسی"
        "APPROVED" -> "تأییدشده"
        "REHEARSAL" -> "تمرین و آماده‌سازی"
        "SCHEDULED" -> "زمان‌بندی‌شده"
        "PERFORMED" -> "اجرا شده"
        "FILMED_PUBLISHED" -> "فیلم منتشر شده"
        "FEEDBACK_OPEN" -> "بازخورد و نظرات"
        "NEEDS_INFO" -> "نیاز به تکمیل"
        "REJECTED" -> "ردشده"
        else -> "ثبت جدید"
    }
}

data class SpacePieceProposal(
    val id: String = "",
    val spaceType: String = "CLUB",
    val spaceId: String = "",
    val spaceTitle: String = "",
    val proposerUserId: String = "",
    val proposerName: String = "",
    val proposerInstrument: String = "",
    val pieceTitle: String = "",
    val composerOrStyle: String = "",
    val description: String = "",
    val neededInstruments: List<String> = emptyList(),
    val interestedUserIds: List<String> = emptyList(),
    val interestedMembersSummary: List<String> = emptyList(),
    val sheetMusicUrl: String = "",
    val status: String = "OPEN", // OPEN, GROUP_FORMED, SUBMITTED_FOR_PERFORMANCE, CLOSED
    val linkedRequestId: String = "",
    val active: Boolean = true,
    val createdAtText: String = ""
) {
    fun statusTitleFa(): String = when (status.trim().uppercase()) {
        "GROUP_FORMED" -> "گروه تشکیل شد"
        "SUBMITTED_FOR_PERFORMANCE" -> "ارسال‌شده برای اجرا"
        "CLOSED" -> "بسته‌شده"
        else -> "در حال جذب هم‌نواز"
    }
}

data class SpaceArchiveComment(
    val id: String = "",
    val mediaId: String = "",
    val spaceType: String = "CLUB",
    val spaceId: String = "",
    val parentCommentId: String = "",
    val userId: String = "",
    val userName: String = "",
    val body: String = "",
    val likedByUserIds: List<String> = emptyList(),
    val active: Boolean = true,
    val createdAtText: String = ""
)

object MokSpaceMappings {
    fun resolveHouseId(raw: String): String {
        val clean = raw.trim().lowercase()
            .removePrefix("room_")
            .removePrefix("venue_")
        if (clean.isBlank()) return ""
        return when {
            clean == "house_violin" || clean.contains("violin") || clean.contains("ویولن") -> "house_violin"
            clean == "house_piano" || clean.contains("piano") || clean.contains("پیانو") -> "house_piano"
            clean == "house_guitar" || clean.contains("guitar") || clean.contains("گیتار") -> "house_guitar"
            clean == "house_flute" || clean.contains("flute") || clean.contains("فلوت") -> "house_flute"
            clean == "house_vocals" || clean.contains("vocal") || clean.contains("singer") || clean.contains("آواز") || clean.contains("خوانند") -> "house_vocals"
            clean == "house_santoor" || clean.contains("santoor") || clean.contains("سنتور") -> "house_santoor"
            clean == "house_tar_setar" || clean.contains("tar") || clean.contains("تار") || clean.contains("سه‌تار") -> "house_tar_setar"
            clean == "house_daf" || clean.contains("daf") || clean.contains("دف") -> "house_daf"
            clean == "house_percussion" || clean.contains("percussion") || clean.contains("کوبه") || clean.contains("تنبک") || clean.contains("درام") -> "house_percussion"
            else -> clean
        }
    }

    fun matchesSameHouse(a: String, b: String): Boolean {
        val ra = resolveHouseId(a)
        val rb = resolveHouseId(b)
        return ra.isNotBlank() && ra == rb
    }

    fun resolveGenreClubId(raw: String): String {
        val clean = raw.trim().lowercase()
            .removePrefix("room_")
            .removePrefix("venue_")
        if (clean.isBlank()) return ""
        return when {
            clean == "club_traditional" || clean.contains("traditional") || clean.contains("سنتی") || clean.contains("اصیل") -> "club_traditional"
            clean == "club_pop" || clean.contains("pop") || clean.contains("پاپ") -> "club_pop"
            clean == "club_rock" || clean.contains("rock") || clean.contains("راک") -> "club_rock"
            clean == "club_classic" || clean.contains("classic") || clean.contains("کلاسیک") -> "club_classic"
            clean == "club_fusion" || clean.contains("fusion") || clean.contains("تلفیق") -> "club_fusion"
            clean == "club_folk" || clean.contains("folk") || clean.contains("محلی") || clean.contains("کردی") || clean.contains("مقامی") -> "club_folk"
            else -> clean
        }
    }

    fun matchesSameClub(a: String, b: String): Boolean {
        val ra = resolveGenreClubId(a)
        val rb = resolveGenreClubId(b)
        return ra.isNotBlank() && ra == rb
    }
}

/**
 * Future-ready infrastructure model for "اجراها ← تالارها".
 * Supports banner, event details, ticketing, and future detail modules
 * (watch performance, ticket, gallery, videos, likes, comments, share, chat, voice).
 * Current user UI stays hidden until Management activates hall listings.
 */
data class ManagedHallBanner(
    val id: String = "",
    val title: String = "",
    val bannerImageUrl: String = "",
    val description: String = "",
    val eventDateTimeText: String = "",
    val ticketUrl: String = "",
    val address: String = "",
    val active: Boolean = false,
    val sortOrder: Long = 0L
)

enum class OrgIntroVideoCategory(
    val key: String,
    val titleFa: String
) {
    STUDENT_SCHOOL("student_school", "تشکل دانش‌آموزی"),
    UNIVERSITY("university", "تشکل‌های دانشجویی"),
    CIVIC("civic", "تشکل شهروندی"),
    MUSICIANS("musicians", "تشکل نوازندگان و موزیسین‌های خارج از مجموعه")
}

data class BtmoShowcaseConfig(
    val conceptText: String = "",
    val goldenAngelsText: String = "",
    val colorfulText: String = "",
    val goalsAndStructureText: String = "",
    val introVideoTitle: String = "",
    val introVideoUrl: String = "",
    val introVideoCoverUrl: String = "",
    val introCardVideoUrl: String = "",
    val introCardCoverUrl: String = "",
    val hybridEducationVideoUrl: String = "",
    val hybridEducationCoverUrl: String = "",
    val colorfulAngelsVideoUrl: String = "",
    val colorfulAngelsCoverUrl: String = "",
    val departureVideoUrl: String = "",
    val departureCoverUrl: String = "",
    val orgStudentVideoUrl: String = "",
    val orgStudentCoverUrl: String = "",
    val orgUniversityVideoUrl: String = "",
    val orgUniversityCoverUrl: String = "",
    val orgCivicVideoUrl: String = "",
    val orgCivicCoverUrl: String = "",
    val orgMusiciansVideoUrl: String = "",
    val orgMusiciansCoverUrl: String = "",
    val orgIndependentVideoUrl: String = "",
    val orgIndependentCoverUrl: String = "",
    val updatedAtText: String = ""
) {
    fun orgVideoUrl(category: OrgIntroVideoCategory): String = when (category) {
        OrgIntroVideoCategory.STUDENT_SCHOOL -> orgStudentVideoUrl
        OrgIntroVideoCategory.UNIVERSITY -> orgUniversityVideoUrl
        OrgIntroVideoCategory.CIVIC -> orgCivicVideoUrl
        OrgIntroVideoCategory.MUSICIANS -> orgMusiciansVideoUrl.ifBlank { orgIndependentVideoUrl }
    }

    fun orgCoverUrl(category: OrgIntroVideoCategory): String = when (category) {
        OrgIntroVideoCategory.STUDENT_SCHOOL -> orgStudentCoverUrl
        OrgIntroVideoCategory.UNIVERSITY -> orgUniversityCoverUrl
        OrgIntroVideoCategory.CIVIC -> orgCivicCoverUrl
        OrgIntroVideoCategory.MUSICIANS -> orgMusiciansCoverUrl.ifBlank { orgIndependentCoverUrl }
    }

    fun withOrgVideo(
        category: OrgIntroVideoCategory,
        videoUrl: String,
        coverUrl: String
    ): BtmoShowcaseConfig = when (category) {
        OrgIntroVideoCategory.STUDENT_SCHOOL -> copy(
            orgStudentVideoUrl = videoUrl,
            orgStudentCoverUrl = coverUrl
        )
        OrgIntroVideoCategory.UNIVERSITY -> copy(
            orgUniversityVideoUrl = videoUrl,
            orgUniversityCoverUrl = coverUrl
        )
        OrgIntroVideoCategory.CIVIC -> copy(
            orgCivicVideoUrl = videoUrl,
            orgCivicCoverUrl = coverUrl
        )
        OrgIntroVideoCategory.MUSICIANS -> copy(
            orgMusiciansVideoUrl = videoUrl,
            orgMusiciansCoverUrl = coverUrl,
            orgIndependentVideoUrl = "",
            orgIndependentCoverUrl = ""
        )
    }
}

data class BargRizanArchiveVideo(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val coverUrl: String = "",
    val published: Boolean = true,
    val sortOrder: Long = 0L,
    val createdAtText: String = "",
    val publishedAtMs: Long = 0L,
    val viewCount: Long = 0L,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val likedByMe: Boolean = false,
    val savesCount: Int = 0,
    val savedByMe: Boolean = false,
    val sharesCount: Int = 0
)



