package com.example.data.model

enum class TeamForumAccessStatus(val wireValue: String) {
    GRANTED("GRANTED"),
    DISABLED("DISABLED"),
    REVOKED("REVOKED"),
    NONE("NONE");

    companion object {
        fun fromRaw(raw: String?): TeamForumAccessStatus {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.wireValue == clean } ?: when (clean) {
                "ACTIVE" -> GRANTED
                else -> NONE
            }
        }
    }
}

enum class TeamForumMemberStatus(val wireValue: String, val labelFa: String) {
    ACTIVE("ACTIVE", "فعال"),
    DISABLED("DISABLED", "غیرفعال موقت"),
    REVOKED("REVOKED", "لغو شده");

    companion object {
        fun fromRaw(raw: String?): TeamForumMemberStatus {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.wireValue == clean } ?: ACTIVE
        }
    }
}

data class TeamForumMemberRecord(
    val userId: String,
    val accountType: String = "user",
    val fullName: String = "",
    val username: String = "",
    val phone: String = "",
    val role: String = "",
    val status: TeamForumMemberStatus = TeamForumMemberStatus.ACTIVE,
    val grantedAtMs: Long = 0L,
    val grantedBy: String = "",
    val updatedAtMs: Long = 0L,
    val updatedBy: String = "",
    val disabledAtMs: Long? = null,
    val revokedAtMs: Long? = null,
    val reason: String = "",
    val isPrimaryOwner: Boolean = false,
    val accountRevoked: Boolean = false,
    val accountDeleted: Boolean = false
)

data class TeamForumUserLookupResult(
    val userId: String,
    val accountType: String = "user",
    val fullName: String = "",
    val username: String = "",
    val phone: String = "",
    val role: String = "",
    val isRevoked: Boolean = false,
    val isPrimaryOwner: Boolean = false,
    val hasImplicitRoleAccess: Boolean = false,
    val currentForumStatus: String = "NONE"
)
