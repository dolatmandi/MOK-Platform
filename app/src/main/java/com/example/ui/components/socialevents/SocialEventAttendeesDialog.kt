package com.example.ui.components.socialevents

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SocialEventAttendee
import com.example.data.model.SocialEventRsvpSummary
import com.example.util.JalaliCalendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialEventAttendeesDialog(
    eventTitle: String,
    rsvpSummary: SocialEventRsvpSummary,
    attendees: List<SocialEventAttendee>,
    isBusy: Boolean = false,
    onDismiss: () -> Unit,
    onManageAttendee: (targetUserId: String, action: String) -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    val filtered = remember(attendees, filter) {
        if (filter == "ALL") attendees
        else attendees.filter { it.rsvpStatus == filter || it.registrationState == filter }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MokText("فهرست شرکت‌کنندگان", fontWeight = FontWeight.Normal, style = MaterialTheme.typography.titleMedium)
                MokText(eventTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().testTag("social_event_attendees_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MokText(
                    text = "شرکت‌کننده: ${JalaliCalendar.toPersianDigits(rsvpSummary.goingCount.toString())} • " +
                        "شاید: ${JalaliCalendar.toPersianDigits(rsvpSummary.maybeCount.toString())} • " +
                        "عدم حضور: ${JalaliCalendar.toPersianDigits(rsvpSummary.notGoingCount.toString())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "ALL" to "همه",
                        "GOING" to "شرکت می‌کنم",
                        "MAYBE" to "شاید",
                        "NOT_GOING" to "نمی‌کنم",
                        "WAITLISTED" to "انتظار"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { MokText(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    MokText(
                        text = "هنوز شرکت‌کننده‌ای در این دسته ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.userId }) { person ->
                            val rsvpLabel = when (person.rsvpStatus) {
                                "GOING" -> "شرکت می‌کنم"
                                "MAYBE" -> "شاید"
                                "NOT_GOING" -> "عدم حضور"
                                else -> person.rsvpStatus
                            }
                            val stateLabel = when (person.registrationState) {
                                "WAITLISTED" -> "در صف انتظار"
                                "CANCELLED" -> "لغو‌شده"
                                "REMOVED" -> "حذف‌شده"
                                else -> "تأییدشده"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MokText(
                                            text = person.displayName.ifBlank { person.publicUsername.ifBlank { person.userId } },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Normal
                                        )
                                        MokText(
                                            text = "$rsvpLabel • $stateLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (person.phone.isNotBlank()) {
                                        MokText(
                                            text = person.phone,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (person.registrationState != "CONFIRMED") {
                                            TextButton(
                                                enabled = !isBusy,
                                                onClick = { onManageAttendee(person.userId, "APPROVE") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { MokText("تأیید") }
                                        }
                                        if (person.registrationState != "WAITLISTED" && person.registrationState != "REMOVED") {
                                            TextButton(
                                                enabled = !isBusy,
                                                onClick = { onManageAttendee(person.userId, "WAITLIST") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { MokText("انتظار") }
                                        }
                                        if (person.registrationState != "REMOVED") {
                                            TextButton(
                                                enabled = !isBusy,
                                                onClick = { onManageAttendee(person.userId, "REMOVE") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                MokText("حذف", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("بستن")
            }
        }
    )
}
