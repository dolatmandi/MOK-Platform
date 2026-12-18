package com.example.auth

import com.example.data.mapper.PortalJsonMappers
import com.example.data.model.EventCountdownTimer
import com.example.data.model.MusicEvent
import com.example.data.model.SocialEventAttendee
import com.example.data.model.SocialEventDetailPayload
import com.example.data.model.SocialEventMutationResult
import com.example.data.model.SocialEventRsvpSummary
import com.example.data.model.SocialEventUpsertRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object SocialEventApiClient {

    private fun enc(segment: String): String =
        URLEncoder.encode(segment.trim(), StandardCharsets.UTF_8.name()).replace("+", "%20")

    private fun baseUrl(overrideBaseUrl: String? = null): String? =
        AdminAuthClient.baseUrlOrNull(overrideBaseUrl)?.trimEnd('/')

    private fun notConfigured(): Result<Nothing> =
        Result.failure(IllegalStateException("نشانی سرور مدیریت تنظیم نشده است."))

    private fun mapRsvpSummary(obj: JSONObject?): SocialEventRsvpSummary {
        if (obj == null) return SocialEventRsvpSummary()
        return SocialEventRsvpSummary(
            goingCount = obj.optInt("goingCount", 0),
            maybeCount = obj.optInt("maybeCount", 0),
            notGoingCount = obj.optInt("notGoingCount", 0),
            waitlistedCount = obj.optInt("waitlistedCount", 0),
            registeredCount = obj.optInt("registeredCount", obj.optInt("goingCount", 0)),
            maxCapacity = obj.optInt("maxCapacity", 0),
            remainingCapacity = obj.optInt("remainingCapacity", -1),
            isFull = obj.optBoolean("isFull", false)
        )
    }

    private fun mapSingleEvent(obj: JSONObject): MusicEvent {
        return PortalJsonMappers.mapEvents(JSONArray().put(obj)).firstOrNull() ?: MusicEvent()
    }

    private fun mapSingleTimer(obj: JSONObject?): EventCountdownTimer? {
        if (obj == null) return null
        return PortalJsonMappers.mapEventCountdownTimers(JSONArray().put(obj)).firstOrNull()
    }

    private fun mapDetailPayload(evObj: JSONObject, linkedTimerObj: JSONObject? = null): SocialEventDetailPayload {
        val ev = mapSingleEvent(evObj)
        val timer = mapSingleTimer(linkedTimerObj ?: evObj.optJSONObject("linkedTimer"))
        return SocialEventDetailPayload(
            event = ev,
            linkedTimer = timer,
            rsvpSummary = mapRsvpSummary(evObj.optJSONObject("rsvpSummary")),
            myRsvpStatus = evObj.optString("myRsvpStatus", ""),
            myRegistrationState = evObj.optString("myRegistrationState", ""),
            isRegistrationClosed = evObj.optBoolean("isRegistrationClosed", false),
            canManage = evObj.optBoolean("canManage", false)
        )
    }

    private fun toJsonBody(req: SocialEventUpsertRequest): JSONObject = JSONObject().apply {
        put("title", req.title)
        put("description", req.description)
        put("imageUrl", req.imageUrl)
        put("startEpochMs", req.startEpochMs)
        put("endEpochMs", req.endEpochMs)
        put("timezoneId", req.timezoneId)
        put("dateText", req.dateText)
        put("timeText", req.timeText)
        put("location", req.location)
        put("fullAddress", req.fullAddress.ifBlank { req.location })
        put("registrationLink", req.registrationLink)
        put("ticketUrl", req.ticketUrl)
        put("organizer", req.organizer)
        put("organizerPhone", req.organizerPhone)
        put("maxCapacity", req.maxCapacity.coerceAtLeast(0))
        put("registrationDeadlineEpochMs", req.registrationDeadlineEpochMs.coerceAtLeast(0L))
        put("membersOnly", req.membersOnly)
        put("showCountdown", req.showCountdown)
        put("notifyRegistrants", req.notifyRegistrants)
        put("status", req.status)
    }

    suspend fun listEvents(
        token: String?,
        sectionType: String = "",
        sectionId: String = "",
        bucket: String = "ALL",
        year: Int = 0,
        month: Int = 0,
        includeDraft: Boolean = false,
        overrideBaseUrl: String? = null
    ): Result<List<SocialEventDetailPayload>> = withContext(Dispatchers.IO) {
        val base = baseUrl(overrideBaseUrl) ?: return@withContext notConfigured()
        val qs = buildList {
            if (sectionType.isNotBlank()) add("sectionType=${enc(sectionType)}")
            if (sectionId.isNotBlank()) add("sectionId=${enc(sectionId)}")
            if (bucket.isNotBlank()) add("bucket=${enc(bucket)}")
            if (year > 0) add("year=$year")
            if (month in 1..12) add("month=$month")
            if (includeDraft) add("includeDraft=1")
        }.joinToString("&")
        val url = if (qs.isNotBlank()) "$base/api/social-events?$qs" else "$base/api/social-events"
        AdminAuthClient.requestJson("GET", url, null, token).map { res ->
            val arr = res.optJSONArray("events") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(mapDetailPayload(obj))
                }
            }
        }
    }

    suspend fun getEventDetail(
        token: String?,
        eventId: String,
        overrideBaseUrl: String? = null
    ): Result<SocialEventDetailPayload> = withContext(Dispatchers.IO) {
        val base = baseUrl(overrideBaseUrl) ?: return@withContext notConfigured()
        AdminAuthClient.requestJson("GET", "$base/api/social-events/${enc(eventId)}", null, token).map { res ->
            val evObj = res.optJSONObject("event") ?: res
            mapDetailPayload(evObj, res.optJSONObject("linkedTimer"))
        }
    }

    suspend fun createEvent(
        token: String,
        sectionType: String,
        sectionId: String,
        request: SocialEventUpsertRequest,
        overrideBaseUrl: String? = null
    ): Result<SocialEventMutationResult> = withContext(Dispatchers.IO) {
        val base = baseUrl(overrideBaseUrl) ?: return@withContext notConfigured()
        val url = "$base/api/social-spaces/${enc(sectionType)}/${enc(sectionId)}/events"
        AdminAuthClient.requestJson("POST", url, toJsonBody(request), token).map { res ->
            val evObj = res.optJSONObject("event") ?: JSONObject()
            SocialEventMutationResult(
                event = mapSingleEvent(evObj),
                linkedTimer = mapSingleTimer(res.optJSONObject("linkedTimer")),
                notifiedCount = res.optInt("notifiedCount", 0)
            )
        }
    }

    suspend fun updateEvent(
        token: String,
        eventId: String,
        request: SocialEventUpsertRequest,
        overrideBaseUrl: String? = null
    ): Result<SocialEventMutationResult> = withContext(Dispatchers.IO) {
        val base = baseUrl(overrideBaseUrl) ?: return@withContext notConfigured()
        AdminAuthClient.requestJson("PATCH", "$base/api/social-events/${enc(eventId)}", toJsonBody(request), token).map { res ->
            val evObj = res.optJSONObject("event") ?: JSONObject()
            SocialEventMutationResult(
                event = mapSingleEvent(evObj),
                linkedTimer = mapSingleTimer(res.optJSONObject("linkedTimer")),
                notifiedCount = res.optInt("notifiedCount", 0)
            )
        }
    }

    suspend fun cancelEvent(
        token: String,
        eventId: String,
        reason: String = "",
        notifyRegistrants: Boolean = true,
        overrideBaseUrl: String? = null
    ): Result<SocialEventMutationResult> = withContext(Dispatchers.IO) {
        val base = baseUrl(overrideBaseUrl) ?: return@withContext notConfigured()
        val body = JSONObject().apply {
            put("reason", reason)
            put("notifyRegistrants", notifyRegistrants)
        }
        AdminAuthClient.requestJson("POST", "$base/api/social-events/${enc(eventId)}/cancel", body, token).map { res ->
            val evObj = res.optJSONObject("event") ?: JSONObject()
            SocialEventMutationResult(
                event = mapSingleEvent(evObj),
                linkedTimer = mapSingleTimer(res.optJSONObject("linkedTimer")),
                notifiedCount = res.optInt("notifiedCount", 0)
            )
        }
    }

    suspend fun rsvp(
        token: String,
        eventId: String,
        rsvpStatus: String,
        note: String = "",
        overrideBaseUrl: String? = null
    ): Result<Pair<String, SocialEventRsvpSummary>> = withContext(Dispatchers.IO) {
        val base = baseUrl(overrideBaseUrl) ?: return@withContext notConfigured()
        val body = JSONObject().apply {
            put("status", rsvpStatus)
            if (note.isNotBlank()) put("note", note)
        }
        AdminAuthClient.requestJson("POST", "$base/api/social-events/${enc(eventId)}/rsvp", body, token).map { res ->
            res.optString("rsvpStatus", rsvpStatus) to mapRsvpSummary(res.optJSONObject("rsvpSummary"))
        }
    }

    suspend fun listAttendees(
        token: String,
        eventId: String,
        statusFilter: String = "ALL",
        overrideBaseUrl: String? = null
    ): Result<Pair<SocialEventRsvpSummary, List<SocialEventAttendee>>> = withContext(Dispatchers.IO) {
        val base = baseUrl(overrideBaseUrl) ?: return@withContext notConfigured()
        val url = "$base/api/social-events/${enc(eventId)}/attendees?status=${enc(statusFilter)}"
        AdminAuthClient.requestJson("GET", url, null, token).map { res ->
            val arr = res.optJSONArray("attendees") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        SocialEventAttendee(
                            userId = o.optString("userId", ""),
                            displayName = o.optString("displayName", ""),
                            publicUsername = o.optString("publicUsername", ""),
                            phone = o.optString("phone", ""),
                            role = o.optString("role", ""),
                            rsvpStatus = o.optString("rsvpStatus", ""),
                            registrationState = o.optString("registrationState", "CONFIRMED"),
                            note = o.optString("note", ""),
                            createdAt = o.optString("createdAt", ""),
                            updatedAt = o.optString("updatedAt", "")
                        )
                    )
                }
            }
            mapRsvpSummary(res.optJSONObject("rsvpSummary")) to list
        }
    }

    suspend fun manageAttendee(
        token: String,
        eventId: String,
        targetUserId: String,
        action: String,
        note: String = "",
        overrideBaseUrl: String? = null
    ): Result<SocialEventRsvpSummary> = withContext(Dispatchers.IO) {
        val base = baseUrl(overrideBaseUrl) ?: return@withContext notConfigured()
        val body = JSONObject().apply {
            put("action", action)
            if (note.isNotBlank()) put("note", note)
        }
        val url = "$base/api/social-events/${enc(eventId)}/attendees/${enc(targetUserId)}"
        AdminAuthClient.requestJson("PATCH", url, body, token).map { res ->
            mapRsvpSummary(res.optJSONObject("rsvpSummary"))
        }
    }
}
