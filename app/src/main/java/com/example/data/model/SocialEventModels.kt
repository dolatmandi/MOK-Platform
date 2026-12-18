package com.example.data.model

enum class SocialEventRsvpStatus(val key: String, val labelFa: String) {
    GOING("GOING", "شرکت می‌کنم"),
    MAYBE("MAYBE", "شاید شرکت کنم"),
    NOT_GOING("NOT_GOING", "شرکت نمی‌کنم");

    companion object {
        fun fromRaw(raw: String?): SocialEventRsvpStatus? {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean }
        }
    }
}

enum class SocialEventTimeBucket(val key: String, val labelFa: String) {
    NEARBY("NEARBY", "نزدیک"),
    UPCOMING("UPCOMING", "آینده"),
    PAST("PAST", "گذشته"),
    CALENDAR("CALENDAR", "تقویم");

    companion object {
        fun fromRaw(raw: String?): SocialEventTimeBucket {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: UPCOMING
        }
    }
}

data class SocialEventRsvpSummary(
    val goingCount: Int = 0,
    val maybeCount: Int = 0,
    val notGoingCount: Int = 0,
    val waitlistedCount: Int = 0,
    val registeredCount: Int = 0,
    val maxCapacity: Int = 0,
    val remainingCapacity: Int = -1,
    val isFull: Boolean = false
) {
    val hasCapacityLimit: Boolean get() = maxCapacity > 0
}

data class SocialEventAttendee(
    val userId: String = "",
    val displayName: String = "",
    val publicUsername: String = "",
    val phone: String = "",
    val role: String = "",
    val rsvpStatus: String = "",
    val registrationState: String = "CONFIRMED",
    val note: String = "",
    val createdAt: String = "",
    val updatedAt: String = ""
)

data class SocialEventUpsertRequest(
    val title: String,
    val description: String = "",
    val imageUrl: String = "",
    val startEpochMs: Long,
    val endEpochMs: Long = 0L,
    val timezoneId: String = "Asia/Tehran",
    val dateText: String = "",
    val timeText: String = "",
    val location: String = "",
    val fullAddress: String = "",
    val registrationLink: String = "",
    val ticketUrl: String = "",
    val organizer: String = "",
    val organizerPhone: String = "",
    val maxCapacity: Int = 0,
    val registrationDeadlineEpochMs: Long = 0L,
    val membersOnly: Boolean = false,
    val showCountdown: Boolean = true,
    val notifyRegistrants: Boolean = true,
    val status: String = "PUBLISHED"
)

data class SocialEventMutationResult(
    val event: MusicEvent,
    val linkedTimer: EventCountdownTimer? = null,
    val notifiedCount: Int = 0
)

data class SocialEventDetailPayload(
    val event: MusicEvent,
    val linkedTimer: EventCountdownTimer? = null,
    val rsvpSummary: SocialEventRsvpSummary = SocialEventRsvpSummary(),
    val myRsvpStatus: String = "",
    val myRegistrationState: String = "",
    val isRegistrationClosed: Boolean = false,
    val canManage: Boolean = false
)
