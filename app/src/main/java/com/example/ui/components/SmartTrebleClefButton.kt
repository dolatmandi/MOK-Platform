package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.SmartTrebleClefConfig
import com.example.data.model.TrebleClefDestination
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

/**
 * Floating Smart Treble Clef button placed directly above [QuickAccessFloatingButton].
 *
 * Visibility rules:
 * - Inactive (`enabled == false`) + regular user: completely hidden (zero UI / zero semantics).
 * - Inactive (`enabled == false`) + authorized admin: dimmed, semi-transparent control so management can activate it.
 * - Active (`enabled == true`): luminous, glowing, shiny golden Treble Clef visible to everyone.
 */
@Composable
fun SmartTrebleClefButton(
    config: SmartTrebleClefConfig,
    canManage: Boolean,
    reduceMotion: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = config.enabled
    if (!isActive && !canManage) return

    val infiniteTransition = if (isActive && !reduceMotion) {
        rememberInfiniteTransition(label = "treble_clef_fx")
    } else null

    val glowPulse by (infiniteTransition?.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "treble_clef_glow"
    ) ?: remember { mutableStateOf(0.85f) })

    val shineProgress by (infiniteTransition?.animateFloat(
        initialValue = -0.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "treble_clef_shine"
    ) ?: remember { mutableStateOf(-1f) })

    val sparklePulse by (infiniteTransition?.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "treble_clef_sparkle"
    ) ?: remember { mutableStateOf(0.8f) })

    val destTitle = config.resolvedDestination()?.titleFa
    val a11yText = when {
        isActive && destTitle != null -> "کلید سل هوشمند فعال ـ دسترسی ویژه به $destTitle"
        isActive -> "کلید سل هوشمند فعال ـ دسترسی ویژه"
        else -> "کلید سل هوشمند غیرفعال (فقط قابل مشاهده برای مدیریت)"
    }

    Box(
        modifier = modifier
            .size(62.dp)
            .semantics { contentDescription = a11yText },
        contentAlignment = Alignment.Center
    ) {
        // Multi-layered soft outer glow halo (Active state only)
        if (isActive) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(0.92f + (glowPulse * 0.14f))
            ) {
                val radius = size.minDimension * 0.50f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GoldLight.copy(alpha = 0.52f * glowPulse),
                            GoldAccent.copy(alpha = 0.28f * glowPulse),
                            Color(0xFFFFB74D).copy(alpha = 0.10f * glowPulse),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }

        val borderBrush = if (isActive) {
            Brush.sweepGradient(
                colors = listOf(
                    GoldLight,
                    Color(0xFFFFF8E1),
                    GoldAccent,
                    DeepGold,
                    Color(0xFFFFE082),
                    GoldLight
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    GoldAccent.copy(alpha = 0.45f),
                    Color(0xFFBDBDBD).copy(alpha = 0.45f)
                )
            )
        }

        val discBrush = if (isActive) {
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFF4A3512),
                    Color(0xFF211608),
                    LuxuryBlack
                ),
                center = Offset(0.35f, 0.25f)
            )
        } else {
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFF3A3530),
                    Color(0xFF1F1D1B)
                )
            )
        }

        Surface(
            onClick = onClick,
            modifier = Modifier
                .size(54.dp)
                .alpha(if (isActive) 1f else 0.54f)
                .testTag("smart_treble_clef_button"),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(if (isActive) 1.8.dp else 1.dp, borderBrush),
            shadowElevation = if (isActive) 12.dp else 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(discBrush)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Crisp vector Treble Clef + subtle inner highlight + twinkling sparkle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (isActive) {
                        // Subtle inner golden light dome
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFF3C4).copy(alpha = 0.28f * glowPulse),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.44f),
                                radius = size.minDimension * 0.44f
                            )
                        )
                    }

                    // Diagonal shine sweep across the orb
                    if (isActive && shineProgress in -0.5f..1.5f) {
                        val w = size.width
                        val h = size.height
                        val bandWidth = w * 0.34f
                        val startX = (shineProgress * w * 1.4f) - (w * 0.4f)
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFFFFFDE7).copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                start = Offset(startX - bandWidth, 0f),
                                end = Offset(startX + bandWidth, h)
                            ),
                            start = Offset(startX, -h * 0.2f),
                            end = Offset(startX - w * 0.42f, h * 1.2f),
                            strokeWidth = bandWidth
                        )
                    }

                    drawTrebleClefSymbol(
                        isActive = isActive,
                        glowPulse = glowPulse
                    )

                    if (isActive) {
                        // Twinkling 4-point star sparkle near upper-right
                        drawFourPointSparkle(
                            center = Offset(size.width * 0.74f, size.height * 0.27f),
                            radius = size.minDimension * 0.085f * (0.75f + 0.35f * sparklePulse),
                            color = Color(0xFFFFFDE7).copy(alpha = 0.92f * sparklePulse)
                        )
                        // Tiny secondary sparkle lower-left
                        drawFourPointSparkle(
                            center = Offset(size.width * 0.26f, size.height * 0.70f),
                            radius = size.minDimension * 0.052f * (0.7f + 0.35f * glowPulse),
                            color = GoldLight.copy(alpha = 0.75f * glowPulse)
                        )
                    }
                }
            }
        }

        // Small status badge on corner: live beacon for active, subtle hidden-eye icon for admin inactive
        if (isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 4.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(LuxuryBlack)
                    .border(1.2.dp, GoldLight, CircleShape)
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFF4ADE80))
                )
            }
        } else if (canManage) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-3).dp, y = 3.dp)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2D2A26))
                    .border(1.dp, GoldAccent.copy(alpha = 0.6f), CircleShape)
                    .testTag("smart_treble_clef_inactive_badge"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.VisibilityOff,
                    contentDescription = "مخفی برای کاربران عادی",
                    tint = GoldLight.copy(alpha = 0.85f),
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

/**
 * Draws an elegant classical G-clef (کلید سل) using smooth vector curves scaled to any DrawScope size.
 */
private fun DrawScope.drawTrebleClefSymbol(
    isActive: Boolean,
    glowPulse: Float
) {
    val w = size.width
    val h = size.height
    fun px(x: Float) = w * (x / 100f)
    fun py(y: Float) = h * (y / 100f)

    // Classic calligraphic treble clef contour (centered in 100x100 viewport)
    val clefPath = Path().apply {
        // Start from lower inner G-line spiral dot
        moveTo(px(55f), py(58f))
        // Inner counter-clockwise curl around the G line
        cubicTo(
            px(46f), py(57f),
            px(43f), py(47f),
            px(52f), py(44f)
        )
        // Outer right belly descending smoothly
        cubicTo(
            px(63f), py(41f),
            px(69f), py(52f),
            px(65f), py(61f)
        )
        // Sweeping bottom-left curve of the belly
        cubicTo(
            px(59f), py(71f),
            px(39f), py(68f),
            px(37f), py(53f)
        )
        // Rising diagonally through left shoulder up toward top loop
        cubicTo(
            px(35f), py(38f),
            px(57f), py(26f),
            px(58f), py(15f)
        )
        // Graceful upper teardrop crest looping back over the top
        cubicTo(
            px(59f), py(8f),
            px(51f), py(7f),
            px(49f), py(14f)
        )
        // Elongated central stem sweeping down through the whole clef
        cubicTo(
            px(46f), py(24f),
            px(52f), py(56f),
            px(52f), py(77f)
        )
        // Delicate bottom hook curving left
        cubicTo(
            px(52f), py(87f),
            px(41f), py(89f),
            px(39f), py(82f)
        )
    }

    val strokeWidth = size.minDimension * 0.068f
    val cap = StrokeCap.Round
    val join = StrokeJoin.Round

    // Soft gold outer glow stroke under active symbol
    if (isActive) {
        drawPath(
            path = clefPath,
            color = GoldAccent.copy(alpha = 0.45f * glowPulse),
            style = Stroke(width = strokeWidth * 2.15f, cap = cap, join = join)
        )
    }

    val clefBrush = if (isActive) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFDE7),
                GoldLight,
                GoldAccent,
                Color(0xFFFFB300),
                GoldLight
            ),
            startY = py(8f),
            endY = py(90f)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFD6CEC2),
                Color(0xFFA69B8D)
            ),
            startY = py(8f),
            endY = py(90f)
        )
    }

    drawPath(
        path = clefPath,
        brush = clefBrush,
        style = Stroke(width = strokeWidth, cap = cap, join = join)
    )

    // Tail pearl dot
    drawCircle(
        brush = clefBrush,
        radius = strokeWidth * 0.68f,
        center = Offset(px(39.5f), py(82f))
    )
    // Center spiral G-line accent pearl
    drawCircle(
        brush = clefBrush,
        radius = strokeWidth * 0.56f,
        center = Offset(px(54.8f), py(57.8f))
    )
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.24f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}

fun TrebleClefDestination.icon(): ImageVector = when (this) {
    TrebleClefDestination.FREE_THINKING_CHAIRS -> Icons.Default.RecordVoiceOver
    TrebleClefDestination.OUN_BA_MAN -> Icons.Default.VolunteerActivism
    TrebleClefDestination.NO_WINNER_CONTEST -> Icons.Default.EmojiEvents
    TrebleClefDestination.MUSIC_NIGHTS -> Icons.Default.NightsStay
    TrebleClefDestination.EVENTS -> Icons.Default.Event
    TrebleClefDestination.PANJEREH -> Icons.Default.Window
    TrebleClefDestination.WORKSHOPS -> Icons.Default.School
    TrebleClefDestination.BARG_RIZAN -> Icons.Default.CalendarMonth
    TrebleClefDestination.HALL -> Icons.Default.Stadium
}

/**
 * Luxury management control dialog for toggling Smart Treble Clef visibility and choosing
 * one of the 9 connected destinations.
 */
@Composable
fun SmartTrebleClefControlDialog(
    config: SmartTrebleClefConfig,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onSave: (enabled: Boolean, targetKey: String, announcementText: String) -> Unit,
    onOpenDestination: (TrebleClefDestination) -> Unit
) {
    // Keep local draft independent of background sync ticks while dialog is open.
    var enabled by remember { mutableStateOf(config.enabled) }
    var selectedTargetKey by remember { mutableStateOf(config.targetKey) }
    var announcementText by remember { mutableStateOf(config.announcementText) }
    val selectedDestination = TrebleClefDestination.fromKey(selectedTargetKey)

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = { if (!isSaving) onDismiss() }
        ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .testTag("smart_treble_clef_control_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MokDeepNavy,
            border = BorderStroke(1.3.dp, GoldAccent.copy(alpha = 0.65f)),
            shadowElevation = 18.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(LuxuryBlack, Color(0xFF2B2010), LuxuryBlack)
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(GoldAccent.copy(alpha = 0.16f))
                            .border(1.dp, GoldLight.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(
                            text = "کنترل کلید سل هوشمند",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = if (config.enabled) "وضعیت فعلی: فعال و قابل مشاهده برای کاربران" else "وضعیت فعلی: مخفی برای کاربران عادی",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (config.enabled) Color(0xFF86EFAC) else WarmWhite.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("treble_clef_dialog_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن",
                            tint = WarmWhite.copy(alpha = 0.85f)
                        )
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Enable/Disable Switch Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (enabled) TraditionalJade.copy(alpha = 0.18f) else WarmWhite.copy(alpha = 0.06f),
                        border = BorderStroke(
                            1.dp,
                            if (enabled) Color(0xFF4ADE80).copy(alpha = 0.55f) else WarmWhite.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isSaving) { enabled = !enabled }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("treble_clef_enable_toggle_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (enabled) Icons.Default.AutoAwesome else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = if (enabled) GoldLight else WarmWhite.copy(alpha = 0.7f),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(
                                    text = if (enabled) "فعال (نمایش درخشان برای همه کاربران)" else "غیرفعال (مخفی برای کاربران عادی)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmWhite,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = "این تغییر روی سرور ثبت و برای تمام کاربران همگام می‌شود.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmWhite.copy(alpha = 0.68f)
                                )
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { if (!isSaving) enabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = LuxuryBlack,
                                    checkedTrackColor = GoldAccent,
                                    uncheckedThumbColor = WarmWhite.copy(alpha = 0.8f),
                                    uncheckedTrackColor = Color(0xFF3E3832)
                                ),
                                modifier = Modifier.testTag("treble_clef_enable_switch")
                            )
                        }
                    }

                    // Optional short announcement note
                    OutlinedTextField(
                        value = announcementText,
                        onValueChange = { if (it.length <= 240) announcementText = it },
                        label = { MokText("توضیح کوتاه اطلاع‌رسانی (اختیاری)") },
                        placeholder = { MokText("مثلاً: رویداد ویژه امشب در تالار...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldAccent,
                            unfocusedBorderColor = WarmWhite.copy(alpha = 0.25f),
                            focusedTextColor = WarmWhite,
                            unfocusedTextColor = WarmWhite,
                            focusedLabelColor = GoldLight,
                            unfocusedLabelColor = WarmWhite.copy(alpha = 0.65f),
                            cursorColor = GoldLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("treble_clef_note_input")
                    )

                    MokText(
                        text = "مقصد اتصال کلید سل (۹ بخش قابل انتخاب):",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )

                    // Option to leave target empty
                    TrebleClefDestinationRow(
                        title = "بدون مقصد مشخص",
                        subtitle = "در صورت لمس، صفحه نامعتبر باز نمی‌شود",
                        icon = Icons.Default.Close,
                        selected = selectedTargetKey.isBlank(),
                        onClick = { if (!isSaving) selectedTargetKey = "" },
                        tag = "treble_clef_target_NONE"
                    )

                    // All 9 requested destinations
                    TrebleClefDestination.entries.forEach { dest ->
                        TrebleClefDestinationRow(
                            title = dest.titleFa,
                            subtitle = dest.subtitleFa,
                            icon = dest.icon(),
                            selected = selectedTargetKey.equals(dest.key, ignoreCase = true),
                            onClick = { if (!isSaving) selectedTargetKey = dest.key },
                            tag = "treble_clef_target_${dest.key}"
                        )
                    }

                    if (config.updatedBy.isNotBlank()) {
                        MokText(
                            text = "آخرین به‌روزرسانی توسط: ${config.updatedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmWhite.copy(alpha = 0.5f)
                        )
                    }
                }

                // Footer Buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LuxuryBlack.copy(alpha = 0.65f))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedDestination != null) {
                        OutlinedButton(
                            onClick = { onOpenDestination(selectedDestination) },
                            enabled = !isSaving,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("treble_clef_preview_target_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = GoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            MokText(
                                text = "مشاهده مقصد: ${selectedDestination.titleFa}",
                                color = GoldLight,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ErrorRed.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("treble_clef_error_banner")
                        ) {
                            MokText(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFDAD6),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onSave(enabled, selectedTargetKey, announcementText) },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldAccent,
                            contentColor = LuxuryBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("treble_clef_save_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = LuxuryBlack
                            )
                            Spacer(Modifier.width(8.dp))
                            MokText("در حال ذخیره...", fontWeight = FontWeight.Normal)
                        } else {
                            MokText(
                                text = if (enabled) "ذخیره و فعال‌سازی کلید سل" else "ذخیره و غیرفعال‌سازی کلید سل",
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun TrebleClefDestinationRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) GoldAccent.copy(alpha = 0.16f) else WarmWhite.copy(alpha = 0.05f),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.8.dp,
            color = if (selected) GoldAccent else WarmWhite.copy(alpha = 0.14f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) GoldLight else WarmWhite.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                MokText(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) GoldLight else WarmWhite,
                    fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MokText(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmWhite.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) GoldAccent else WarmWhite.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Shown to regular users when the Smart Treble Clef is active, if management has not yet
 * assigned a destination target (prevents navigating to an invalid page).
 */
@Composable
fun SmartTrebleClefNoticeDialog(
    announcementText: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss,
            outerHorizontalPadding = 16.dp,
            outerVerticalPadding = 12.dp
        ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = WarmWhite,
            border = BorderStroke(1.2.dp, GoldAccent),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("smart_treble_clef_notice_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(LuxuryBlack)
                        .border(1.4.dp, GoldAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = GoldLight,
                        modifier = Modifier.size(24.dp)
                    )
                }
                MokText(
                    text = "کلید سل هوشمند",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = announcementText.ifBlank {
                        "در حال حاضر مقصد مشخصی برای این دسترسی ویژه توسط مدیریت انتخاب نشده است. به‌زودی این بخش به‌روزرسانی می‌شود."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkBrown,
                        contentColor = GoldLight
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("treble_clef_notice_ok_btn")
                ) {
                    MokText("متوجه شدم", fontWeight = FontWeight.Normal)
                }
            }
        }
    }
    }
}
