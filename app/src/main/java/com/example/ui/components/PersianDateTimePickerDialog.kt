package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import com.example.util.ServerClock
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersianDateTimePickerDialog(
    title: String = "انتخاب تاریخ و ساعت شمسی",
    initialEpochMs: Long,
    initialTimeZoneId: String = "Asia/Tehran",
    onDismiss: () -> Unit,
    onConfirm: (epochMs: Long, dateText: String, timeText: String, timeZoneId: String) -> Unit
) {
    val safeInitialEpoch = if (initialEpochMs > 0L) initialEpochMs else (ServerClock.nowMs() + 86_400_000L)
    val initialParts = remember(safeInitialEpoch, initialTimeZoneId) {
        JalaliCalendar.epochMsToJalaliParts(safeInitialEpoch, initialTimeZoneId)
    }

    var selectedYear by remember(initialParts) { mutableIntStateOf(initialParts.year) }
    var selectedMonth by remember(initialParts) { mutableIntStateOf(initialParts.month) }
    var selectedDay by remember(initialParts) { mutableIntStateOf(initialParts.day) }
    var selectedHour by remember(initialParts) { mutableIntStateOf(initialParts.hour) }
    var selectedMinute by remember(initialParts) { mutableIntStateOf(initialParts.minute) }
    var timeZoneId by remember(initialTimeZoneId) {
        mutableStateOf(initialTimeZoneId.ifBlank { "Asia/Tehran" })
    }

    val daysInMonth = remember(selectedYear, selectedMonth) {
        JalaliCalendar.daysInJalaliMonth(selectedYear, selectedMonth)
    }
    if (selectedDay > daysInMonth) {
        selectedDay = daysInMonth
    }

    val firstDayOffset = remember(selectedYear, selectedMonth, timeZoneId) {
        val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(selectedYear, selectedMonth, 1)
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
            clear()
            set(Calendar.YEAR, gy)
            set(Calendar.MONTH, gm - 1)
            set(Calendar.DAY_OF_MONTH, gd)
        }
        // Persian calendar week starts Saturday (Calendar.SATURDAY = 7 -> index 0)
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    val previewEpochMs = remember(selectedYear, selectedMonth, selectedDay, selectedHour, selectedMinute, timeZoneId) {
        JalaliCalendar.jalaliDateTimeToEpochMs(
            jy = selectedYear,
            jm = selectedMonth,
            jd = selectedDay,
            hour = selectedHour,
            minute = selectedMinute,
            timeZoneId = timeZoneId
        )
    }
    val previewParts = remember(previewEpochMs, timeZoneId) {
        JalaliCalendar.epochMsToJalaliParts(previewEpochMs, timeZoneId)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        modifier = Modifier.testTag("jalali_picker_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = DeepGold)
                MokText(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MokDeepNavy,
                        border = BorderStroke(1.dp, GoldAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MokText(
                                text = previewParts.formattedDate(),
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "ساعت ${previewParts.formattedTime()} (${JalaliCalendar.supportedTimeZones.firstOrNull { it.first == timeZoneId }?.second ?: timeZoneId})",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmWhite
                            )
                        }
                    }

                    // Year selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { selectedYear = (selectedYear - 1).coerceAtLeast(1380) },
                            modifier = Modifier.testTag("jalali_picker_year_minus")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "سال قبل", tint = DarkBrown)
                        }
                        MokText(
                            text = "سال ${JalaliCalendar.toPersianDigits(selectedYear.toString())}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        IconButton(
                            onClick = { selectedYear = (selectedYear + 1).coerceAtMost(1450) },
                            modifier = Modifier.testTag("jalali_picker_year_plus")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "سال بعد", tint = DarkBrown)
                        }
                    }

                    // Month chips (12 Jalali months)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        JalaliCalendar.persianMonths.forEachIndexed { idx, monthName ->
                            val monthNum = idx + 1
                            FilterChip(
                                selected = selectedMonth == monthNum,
                                onClick = { selectedMonth = monthNum },
                                label = { MokText(monthName, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MokDeepNavy,
                                    selectedLabelColor = GoldLight
                                ),
                                modifier = Modifier.testTag("jalali_picker_month_$monthNum")
                            )
                        }
                    }

                    // Weekday headers (Saturday .. Friday)
                    val weekdays = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        weekdays.forEach { w ->
                            MokText(
                                text = w,
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold,
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Calendar Grid
                    val cells: List<Int?> = buildList {
                        repeat(firstDayOffset) { add(null) }
                        for (d in 1..daysInMonth) add(d)
                        while (size % 7 != 0) add(null)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        cells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { day ->
                                    if (day == null) {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val isSelected = day == selectedDay
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSelected) GoldAccent else CreamBg)
                                                .clickable { selectedDay = day }
                                                .testTag("jalali_picker_day_$day"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            MokText(
                                                text = JalaliCalendar.toPersianDigits(day.toString()),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSelected) MokDeepNavy else DarkBrown,
                                                fontWeight = if (isSelected) FontWeight.Normal else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))

                    // Time selector (Hour & Minute)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = DeepGold)
                        MokText("ساعت و دقیقه:", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Hour control
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CreamBg,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                IconButton(
                                    onClick = { selectedHour = (selectedHour + 23) % 24 },
                                    modifier = Modifier.testTag("jalali_picker_hour_minus")
                                ) { Icon(Icons.Default.Remove, contentDescription = "کاهش ساعت", tint = DarkBrown) }
                                MokText(
                                    text = "${JalaliCalendar.toPersianDigits(selectedHour.toString().padStart(2, '0'))} ساعت",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                IconButton(
                                    onClick = { selectedHour = (selectedHour + 1) % 24 },
                                    modifier = Modifier.testTag("jalali_picker_hour_plus")
                                ) { Icon(Icons.Default.Add, contentDescription = "افزایش ساعت", tint = DarkBrown) }
                            }
                        }

                        // Minute control
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CreamBg,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                IconButton(
                                    onClick = { selectedMinute = (selectedMinute + 55) % 60 },
                                    modifier = Modifier.testTag("jalali_picker_min_minus")
                                ) { Icon(Icons.Default.Remove, contentDescription = "کاهش دقیقه", tint = DarkBrown) }
                                MokText(
                                    text = "${JalaliCalendar.toPersianDigits(selectedMinute.toString().padStart(2, '0'))} دقیقه",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                IconButton(
                                    onClick = { selectedMinute = (selectedMinute + 5) % 60 },
                                    modifier = Modifier.testTag("jalali_picker_min_plus")
                                ) { Icon(Icons.Default.Add, contentDescription = "افزایش دقیقه", tint = DarkBrown) }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(0, 15, 30, 45).forEach { quickMin ->
                            FilterChip(
                                selected = selectedMinute == quickMin,
                                onClick = { selectedMinute = quickMin },
                                label = { MokText(":${JalaliCalendar.toPersianDigits(quickMin.toString().padStart(2, '0'))}", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Timezone selector
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        JalaliCalendar.supportedTimeZones.forEach { (tzId, labelFa) ->
                            FilterChip(
                                selected = timeZoneId == tzId,
                                onClick = { timeZoneId = tzId },
                                label = { MokText(labelFa, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val epoch = JalaliCalendar.jalaliDateTimeToEpochMs(
                        jy = selectedYear,
                        jm = selectedMonth,
                        jd = selectedDay,
                        hour = selectedHour,
                        minute = selectedMinute,
                        timeZoneId = timeZoneId
                    )
                    val parts = JalaliCalendar.epochMsToJalaliParts(epoch, timeZoneId)
                    onConfirm(epoch, parts.formattedDate(), parts.formattedTime(), timeZoneId)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("jalali_picker_confirm_btn")
            ) {
                MokText("تأیید تاریخ و ساعت", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                MokText("انصراف", color = DeepGold)
            }
        }
    )
}
