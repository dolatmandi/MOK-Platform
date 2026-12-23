package com.example.ui.halls

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.auth.MusicHallsApiClient
import com.example.auth.MusicHallsGuestStore
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

val HeartCrimson = Color(0xFFFF304F)
val HeartGoldTint = Color(0xFFFFB74D)

internal fun normalizeDigitsToLatin(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '۰'..'۹' -> sb.append((ch - '۰' + '0'.code).toChar())
            in '٠'..'٩' -> sb.append((ch - '٠' + '0'.code).toChar())
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

internal fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000L -> String.format("%.1fK", count / 1_000.0)
    else -> count.coerceAtLeast(0L).toString()
}

internal fun formatRelativePersianTime(epochMs: Long, createdAtIso: String = ""): String {
    val ts = if (epochMs > 0L) epochMs else return if (createdAtIso.length >= 10) createdAtIso.take(10) else "همین الان"
    val diffSec = ((System.currentTimeMillis() - ts) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "لحظاتی پیش"
        diffSec < 3600L -> "${diffSec / 60L} دقیقه پیش"
        diffSec < 86_400L -> "${diffSec / 3600L} ساعت پیش"
        diffSec < 604_800L -> "${diffSec / 86_400L} روز پیش"
        else -> "${diffSec / 604_800L} هفته پیش"
    }
}

/**
 * Instagram-Reels-inspired double-tap heart burst container styled with MOK luxury glow.
 * Does not interrupt underlying video playback controls on single tap.
 */
@Composable
fun DoubleTapHeartBurstOverlay(
    modifier: Modifier = Modifier,
    onDoubleTapLike: () -> Unit,
    content: @Composable () -> Unit
) {
    var burstToken by remember { mutableIntStateOf(0) }
    var burstRotation by remember { mutableStateOf(-8f) }
    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(burstToken) {
        if (burstToken == 0) return@LaunchedEffect
        scale.snapTo(0.25f)
        alpha.snapTo(1f)
        launch {
            scale.animateTo(
                targetValue = 1.25f,
                animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)
            )
            scale.animateTo(1.05f, animationSpec = tween(140))
        }
        delay(420)
        alpha.animateTo(0f, animationSpec = tween(280, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(
                onDoubleTap = {
                    burstRotation = if (burstToken % 2 == 0) -10f else 10f
                    burstToken += 1
                    onDoubleTapLike()
                }
            )
        }
    ) {
        content()
        if (alpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = HeartCrimson,
                    modifier = Modifier
                        .size(92.dp)
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                            rotationZ = burstRotation
                            this.alpha = alpha.value
                            shadowElevation = 24f
                        }
                )
            }
        }
    }
}

@Immutable
data class FloatingHeartParticle(
    val id: Long,
    val xFraction: Float,
    val driftAmplitude: Float,
    val phase: Float,
    val color: Color,
    val sizeDp: Float,
    val startedAtMs: Long
)

/**
 * Lightweight animated floating hearts overlay for Instagram-Live-inspired streams.
 */
@Composable
fun MokFloatingHeartsOverlay(
    triggerCount: Int,
    lastColorIndex: Int,
    modifier: Modifier = Modifier
) {
    val particles = remember { mutableStateListOf<FloatingHeartParticle>() }
    val palette = remember {
        listOf(HeartCrimson, GoldLight, Color(0xFFFF6B81), GoldAccent, Color(0xFFFF8A65))
    }
    var tick by remember { mutableStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(triggerCount) {
        if (triggerCount <= 0) return@LaunchedEffect
        val now = SystemClock.elapsedRealtime()
        val chosen = palette[(lastColorIndex.coerceAtLeast(0)) % palette.size]
        particles.add(
            FloatingHeartParticle(
                id = now + triggerCount,
                xFraction = 0.55f + Random.nextFloat() * 0.35f,
                driftAmplitude = 0.04f + Random.nextFloat() * 0.08f,
                phase = Random.nextFloat() * 6.28f,
                color = chosen,
                sizeDp = 18f + Random.nextFloat() * 14f,
                startedAtMs = now
            )
        )
        if (particles.size > 24) particles.removeAt(0)
    }

    LaunchedEffect(Unit) {
        while (true) {
            if (particles.isNotEmpty()) {
                val now = SystemClock.elapsedRealtime()
                tick = now
                particles.removeAll { now - it.startedAtMs > 2400L }
                delay(16L)
            } else {
                delay(120L)
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val now = tick
        particles.forEach { p ->
            val progress = ((now - p.startedAtMs) / 2400f).coerceIn(0f, 1f)
            val eased = 1f - (1f - progress) * (1f - progress)
            val y = size.height * (0.94f - eased * 0.72f)
            val x = size.width * (p.xFraction + sin(progress * 6f + p.phase) * p.driftAmplitude)
            val fade = when {
                progress < 0.15f -> progress / 0.15f
                progress > 0.72f -> (1f - progress) / 0.28f
                else -> 1f
            }.coerceIn(0f, 1f)
            val r = (p.sizeDp.dp.toPx() * (0.7f + (1f - progress) * 0.35f)) * 0.5f
            val path = Path().apply {
                moveTo(x, y + r * 0.85f)
                cubicTo(x - r * 1.4f, y + r * 0.05f, x - r * 1.15f, y - r * 1.15f, x, y - r * 0.32f)
                cubicTo(x + r * 1.15f, y - r * 1.15f, x + r * 1.4f, y + r * 0.05f, x, y + r * 0.85f)
                close()
            }
            drawPath(path = path, color = p.color.copy(alpha = fade * 0.92f))
        }
    }
}

/**
 * Refined Instagram-caliber animated like button with spring pop & count.
 */
@Composable
fun MokAnimatedHeartButton(
    isLiked: Boolean,
    count: Int,
    onClick: () -> Unit,
    tintDefault: Color = WarmWhite,
    vertical: Boolean = false,
    testTagName: String = "mok_like_btn"
) {
    val scale by animateFloatAsState(
        targetValue = if (isLiked) 1.16f else 1f,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium),
        label = "heart_scale"
    )
    if (vertical) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag(testTagName)
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) "لغو پسندیدن" else "پسندیدن",
                    tint = if (isLiked) HeartCrimson else tintDefault,
                    modifier = Modifier
                        .size(28.dp)
                        .scale(if (isLiked) scale else 1f)
                )
            }
            Text(
                text = formatCompactCount(count.toLong()),
                style = MaterialTheme.typography.labelSmall,
                color = if (isLiked) HeartCrimson else tintDefault,
                fontWeight = FontWeight.Medium
            )
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp)
                .testTag(testTagName)
        ) {
            Icon(
                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isLiked) "لغو پسندیدن" else "پسندیدن",
                tint = if (isLiked) HeartCrimson else tintDefault,
                modifier = Modifier
                    .size(22.dp)
                    .scale(if (isLiked) scale else 1f)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = formatCompactCount(count.toLong()),
                style = MaterialTheme.typography.labelLarge,
                color = if (isLiked) HeartCrimson else tintDefault
            )
        }
    }
}

/**
 * Horizontal luxury social action row for music hall video cards.
 */
@Composable
fun MokSocialActionBar(
    isLiked: Boolean,
    likesCount: Int,
    commentsCount: Int,
    sharesCount: Long,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    darkSurface: Boolean = true,
    mediaIdTag: String = "video"
) {
    val contentTint = if (darkSurface) CreamBg else MokDeepNavy
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MokAnimatedHeartButton(
                isLiked = isLiked,
                count = likesCount,
                onClick = onLike,
                tintDefault = contentTint,
                testTagName = "hall_like_btn_$mediaIdTag"
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onComment)
                    .padding(horizontal = 10.dp)
                    .testTag("hall_comment_btn_$mediaIdTag")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "دیدگاه‌ها",
                    tint = contentTint,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = formatCompactCount(commentsCount.toLong()),
                    style = MaterialTheme.typography.labelLarge,
                    color = contentTint
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onShare)
                    .padding(horizontal = 10.dp)
                    .testTag("hall_share_btn_$mediaIdTag")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "اشتراک‌گذاری",
                    tint = GoldLight,
                    modifier = Modifier.size(20.dp)
                )
                if (sharesCount > 0L) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = formatCompactCount(sharesCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentTint.copy(alpha = 0.85f)
                    )
                }
            }
        }
        IconButton(
            onClick = onCopyLink,
            modifier = Modifier.testTag("hall_copy_link_btn_$mediaIdTag")
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "کپی لینک",
                tint = contentTint.copy(alpha = 0.78f),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/**
 * Seamless Guest Identity Modal — ZERO parallel account system.
 * Uses the exact user-requested Persian copy and registers/deduplicates via HMAC phone hash on server.
 */
@Composable
fun MokGuestIdentityDialog(
    onDismiss: () -> Unit,
    onAuthenticated: (MusicHallGuestIdentity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    fun validateAndSubmit() {
        val f = firstName.trim()
        val l = lastName.trim()
        val normalizedPhone = normalizeDigitsToLatin(phone).replace(Regex("[\\s-]"), "")
        val iranianMobileOk = Regex("^(\\+98|0)?9\\d{9}$").matches(normalizedPhone)
        when {
            f.length < 2 -> errorMsg = "لطفاً نام خود را وارد کنید."
            l.length < 2 -> errorMsg = "لطفاً نام خانوادگی خود را وارد کنید."
            !iranianMobileOk -> errorMsg = "شماره تماس معتبر وارد کنید (مثال: 09123456789)."
            else -> {
                errorMsg = null
                submitting = true
                scope.launch {
                    MusicHallsApiClient.registerGuest(f, l, normalizedPhone)
                        .onSuccess { identity ->
                            MusicHallsGuestStore.save(context, identity)
                            submitting = false
                            onAuthenticated(identity)
                        }
                        .onFailure {
                            submitting = false
                            errorMsg = it.message ?: "ثبت اطلاعات ناموفق بود."
                        }
                }
            }
        }
    }

    MokSafeFormDialog(
        title = "معرفی سریع برای ارسال دیدگاه",
        headerColor = MokDeepNavy,
        onDismiss = onDismiss,
        dismissEnabled = !submitting,
        dialogTestTag = "mok_guest_identity_dialog",
        containerColor = MokDeepNavy,
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "تایید و ادامه",
                accentColor = GoldAccent,
                isSubmitting = submitting,
                onCancel = onDismiss,
                onSubmit = { validateAndSubmit() },
                submitTestTag = "guest_identity_submit_btn"
            )
        }
    ) {
        Text(
            text = "برای ارسال دیدگاه، لطفاً اطلاعات زیر را وارد کنید.",
            style = MaterialTheme.typography.titleSmall,
            color = GoldLight,
            lineHeight = 22.sp
        )
        Text(
            text = "شماره تماس شما محرمانه می‌ماند و در بخش عمومی نمایش داده نمی‌شود.",
            style = MaterialTheme.typography.bodySmall,
            color = CreamBg.copy(alpha = 0.72f)
        )
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldLight,
            unfocusedBorderColor = GoldAccent.copy(alpha = 0.42f),
            focusedTextColor = WarmWhite,
            unfocusedTextColor = CreamBg,
            focusedLabelColor = GoldLight,
            unfocusedLabelColor = CreamBg.copy(alpha = 0.65f),
            cursorColor = GoldLight
        )
        OutlinedTextField(
            value = firstName,
            onValueChange = { firstName = it; errorMsg = null },
            label = { Text("نام") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("guest_first_name_input")
        )
        OutlinedTextField(
            value = lastName,
            onValueChange = { lastName = it; errorMsg = null },
            label = { Text("نام خانوادگی") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("guest_last_name_input")
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it; errorMsg = null },
            label = { Text("شماره تماس (مثال: 09123456789)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("guest_phone_input")
        )
        AnimatedVisibility(visible = !errorMsg.isNullOrBlank()) {
            Surface(
                color = ErrorRed.copy(alpha = 0.22f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f))
            ) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * Instagram-caliber ModalBottomSheet for threaded comments on videos, halls & livestreams.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MokHallCommentsBottomSheet(
    title: String,
    comments: List<MusicHallComment>,
    isLoading: Boolean,
    errorText: String?,
    canModerate: Boolean,
    currentDisplayName: String,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onSubmitComment: (body: String, parentCommentId: String, onDone: (Boolean) -> Unit) -> Unit,
    onToggleCommentLike: (MusicHallComment) -> Unit,
    onDeleteComment: (MusicHallComment) -> Unit,
    onReportComment: (MusicHallComment) -> Unit,
    onBlockUser: (MusicHallComment) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<MusicHallComment?>(null) }
    var sending by remember { mutableStateOf(false) }

    val topLevel = remember(comments) {
        comments.filter { it.parentCommentId.isBlank() }
    }
    val repliesByParent = remember(comments) {
        comments.filter { it.parentCommentId.isNotBlank() }.groupBy { it.parentCommentId }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MokMidnight,
        contentColor = CreamBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(GoldLight.copy(alpha = 0.45f))
            )
        }
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 340.dp, max = 640.dp)
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "دیدگاه‌ها (${comments.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmWhite,
                            fontWeight = FontWeight.Medium
                        )
                        if (title.isNotBlank()) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "بستن دیدگاه‌ها", tint = CreamBg)
                    }
                }
                HorizontalDivider(color = GoldAccent.copy(alpha = 0.22f))

                // Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(
                                color = GoldLight,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        !errorText.isNullOrBlank() -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(errorText, color = CreamBg.copy(alpha = 0.85f), textAlign = TextAlign.Center)
                                TextButton(onClick = onRefresh) {
                                    Text("تلاش مجدد", color = GoldLight)
                                }
                            }
                        }
                        topLevel.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = GoldLight.copy(alpha = 0.55f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "هنوز دیدگاهی ثبت نشده است",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WarmWhite
                                )
                                Text(
                                    text = "اولین نفری باشید که نظر خود را درباره این اجرا می‌نویسد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CreamBg.copy(alpha = 0.65f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("hall_comments_list"),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(topLevel, key = { it.commentId }) { item ->
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MokCommentRow(
                                            comment = item,
                                            isReply = false,
                                            canModerate = canModerate,
                                            onReply = { replyingTo = item },
                                            onLike = { onToggleCommentLike(item) },
                                            onDelete = { onDeleteComment(item) },
                                            onReport = { onReportComment(item) },
                                            onBlock = { onBlockUser(item) }
                                        )
                                        val childList = repliesByParent[item.commentId].orEmpty()
                                        if (childList.isNotEmpty()) {
                                            Column(
                                                modifier = Modifier
                                                    .padding(start = 42.dp)
                                                    .border(
                                                        width = 1.dp,
                                                        color = GoldAccent.copy(alpha = 0.25f),
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                childList.forEach { reply ->
                                                    MokCommentRow(
                                                        comment = reply,
                                                        isReply = true,
                                                        canModerate = canModerate,
                                                        onReply = { replyingTo = item },
                                                        onLike = { onToggleCommentLike(reply) },
                                                        onDelete = { onDeleteComment(reply) },
                                                        onReport = { onReportComment(reply) },
                                                        onBlock = { onBlockUser(reply) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Reply chip
                AnimatedVisibility(visible = replyingTo != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MokRoyalNavy)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "در حال پاسخ به ${replyingTo?.authorName.orEmpty()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldLight
                        )
                        IconButton(onClick = { replyingTo = null }) {
                            Icon(Icons.Default.Close, contentDescription = "لغو پاسخ", tint = CreamBg, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                HorizontalDivider(color = GoldAccent.copy(alpha = 0.22f))
                // Pinned IME-safe composer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MokDeepNavy)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MokRoyalNavy)
                            .border(1.dp, MetallicGoldBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = {
                            Text(
                                text = if (currentDisplayName.isNotBlank()) "دیدگاه شما با نام $currentDisplayName..." else "دیدگاه خود را بنویسید...",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamBg.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 3,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldLight,
                            unfocusedBorderColor = GoldAccent.copy(alpha = 0.35f),
                            focusedTextColor = WarmWhite,
                            unfocusedTextColor = CreamBg,
                            cursorColor = GoldLight
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hall_comment_input")
                    )
                    IconButton(
                        enabled = draft.isNotBlank() && !sending,
                        onClick = {
                            val text = draft.trim()
                            val parentId = replyingTo?.commentId.orEmpty()
                            if (text.isNotEmpty()) {
                                sending = true
                                onSubmitComment(text, parentId) { ok ->
                                    sending = false
                                    if (ok) {
                                        draft = ""
                                        replyingTo = null
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (draft.isNotBlank()) GoldAccent else MokRoyalNavy)
                            .testTag("hall_comment_send_btn")
                    ) {
                        if (sending) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = MokMidnight, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "ارسال دیدگاه",
                                tint = if (draft.isNotBlank()) MokMidnight else CreamBg.copy(alpha = 0.5f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MokCommentRow(
    comment: MusicHallComment,
    isReply: Boolean,
    canModerate: Boolean,
    onReply: () -> Unit,
    onLike: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Avatar
        Box(
            modifier = Modifier
                .size(if (isReply) 30.dp else 36.dp)
                .clip(CircleShape)
                .background(if (comment.isAdminReply) GoldAccent.copy(alpha = 0.25f) else MokRoyalNavy)
                .border(1.dp, if (comment.isAdminReply || comment.isVerified) GoldLight else GoldAccent.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (comment.authorAvatarUrl.isNotBlank()) {
                AsyncImage(
                    model = comment.authorAvatarUrl,
                    contentDescription = comment.authorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = comment.authorName.trim().take(1).ifBlank { "ک" },
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldLight
                )
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = comment.authorName.ifBlank { "کاربر" },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (comment.isAdminReply) GoldLight else WarmWhite,
                    fontWeight = FontWeight.Medium
                )
                if (comment.isVerified || comment.isAdminReply) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "تایید شده",
                        tint = if (comment.isAdminReply) GoldLight else Color(0xFF4FC3F7),
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (comment.isAdminReply) {
                    Surface(
                        color = GoldAccent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "مدیریت",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = formatRelativePersianTime(comment.createdAtEpochMs, comment.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = CreamBg.copy(alpha = 0.55f)
                )
            }

            Text(
                text = comment.body,
                style = MaterialTheme.typography.bodyMedium,
                color = CreamBg.copy(alpha = 0.94f),
                lineHeight = 20.sp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onReply)
                        .padding(end = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = "پاسخ",
                        tint = CreamBg.copy(alpha = 0.65f),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("پاسخ", style = MaterialTheme.typography.labelSmall, color = CreamBg.copy(alpha = 0.72f))
                }
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "گزینه‌های بیشتر",
                            tint = CreamBg.copy(alpha = 0.55f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("گزارش دیدگاه") },
                            leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                            onClick = { menuOpen = false; onReport() }
                        )
                        if (canModerate) {
                            DropdownMenuItem(
                                text = { Text("حذف دیدگاه", color = ErrorRed) },
                                leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = ErrorRed) },
                                onClick = { menuOpen = false; onDelete() }
                            )
                            DropdownMenuItem(
                                text = { Text("مسدودسازی کاربر", color = ErrorRed) },
                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = ErrorRed) },
                                onClick = { menuOpen = false; onBlock() }
                            )
                        }
                    }
                }
            }
        }

        // Right-aligned Instagram-style comment heart
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onLike)
                .padding(4.dp)
        ) {
            Icon(
                imageVector = if (comment.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "پسندیدن دیدگاه",
                tint = if (comment.isLiked) HeartCrimson else CreamBg.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
            if (comment.likesCount > 0) {
                Text(
                    text = comment.likesCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (comment.isLiked) HeartCrimson else CreamBg.copy(alpha = 0.6f)
                )
            }
        }
    }
}
