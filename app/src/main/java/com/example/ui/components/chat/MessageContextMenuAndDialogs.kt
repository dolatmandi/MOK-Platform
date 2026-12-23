package com.example.ui.components.chat

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.ui.components.buildAuthorizedMediaImageRequest
import com.example.util.UrlUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessageContextMenuDialog(
    message: ChatMessage,
    currentUserId: String,
    isMine: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    allowedReactions: List<String>,
    palette: ChatPalette,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onForward: () -> Unit,
    onShare: () -> Unit,
    onSelect: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    onDismiss: () -> Unit,
    isPinned: Boolean = false,
    onPin: (() -> Unit)? = null
) {
    val blockKey = message.senderId.ifBlank { message.senderUsername }
    val emojis = allowedReactions.ifEmpty { listOf("👍", "❤️", "😂", "😮", "😢", "👏🎉", "🔥", "🙏") }

    Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss,
            outerHorizontalPadding = 16.dp,
            outerVerticalPadding = 12.dp
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surfaceCard,
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("message_context_menu_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Quick Emoji Reaction Strip
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.reactionPillBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            emojis.forEach { emoji ->
                                val selected = currentUserId.isNotBlank() &&
                                    currentUserId in message.reactions[emoji].orEmpty()
                                Surface(
                                    onClick = {
                                        onReact(emoji)
                                        onDismiss()
                                    },
                                    shape = CircleShape,
                                    color = if (selected) palette.reactionPillSelectedBg else Color.Transparent,
                                    border = if (selected) BorderStroke(1.dp, palette.accent) else null,
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .testTag("ctx_react_${message.id}_$emoji")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        MokText(emoji, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.surfaceBorder)

                    ContextActionRow(
                        icon = Icons.AutoMirrored.Filled.Reply,
                        label = "پاسخ به پیام",
                        tint = palette.accent,
                        palette = palette,
                        testTag = "reply_msg_${message.id}",
                        onClick = {
                            onDismiss()
                            onReply()
                        }
                    )

                    if (onPin != null && message.deliveryStatus != "PENDING" && message.deliveryStatus != "FAILED") {
                        ContextActionRow(
                            icon = Icons.Default.PushPin,
                            label = if (isPinned) "برداشتن سنجاق پیام" else "سنجاق کردن پیام",
                            tint = palette.accent,
                            palette = palette,
                            testTag = "pin_msg_${message.id}",
                            onClick = {
                                onDismiss()
                                onPin()
                            }
                        )
                    }

                    if (message.text.isNotBlank()) {
                        ContextActionRow(
                            icon = Icons.Default.ContentCopy,
                            label = "کپی متن پیام",
                            tint = palette.headerContent,
                            palette = palette,
                            testTag = "copy_msg_${message.id}",
                            onClick = {
                                onDismiss()
                                onCopy()
                            }
                        )
                    }

                    if (canEdit) {
                        ContextActionRow(
                            icon = Icons.Default.Edit,
                            label = "ویرایش پیام",
                            tint = palette.accent,
                            palette = palette,
                            testTag = "edit_msg_${message.id}",
                            onClick = {
                                onDismiss()
                                onEdit()
                            }
                        )
                    }

                    ContextActionRow(
                        icon = Icons.AutoMirrored.Filled.Forward,
                        label = "هدایت به گفتگوی دیگر",
                        tint = palette.headerContent,
                        palette = palette,
                        testTag = "forward_msg_${message.id}",
                        onClick = {
                            onDismiss()
                            onForward()
                        }
                    )

                    ContextActionRow(
                        icon = Icons.Default.Share,
                        label = "اشتراک‌گذاری",
                        tint = palette.headerContent,
                        palette = palette,
                        testTag = "share_msg_${message.id}",
                        onClick = {
                            onDismiss()
                            onShare()
                        }
                    )

                    ContextActionRow(
                        icon = Icons.Default.CheckBox,
                        label = "انتخاب چندتایی",
                        tint = palette.headerContent,
                        palette = palette,
                        testTag = "select_msg_${message.id}",
                        onClick = {
                            onDismiss()
                            onSelect()
                        }
                    )

                    if (canDelete) {
                        ContextActionRow(
                            icon = Icons.Default.Delete,
                            label = "حذف پیام",
                            tint = palette.errorTint,
                            palette = palette,
                            testTag = "admin_delete_msg_${message.id}",
                            onClick = {
                                onDismiss()
                                onDelete()
                            }
                        )
                    }

                    if (!isMine) {
                        ContextActionRow(
                            icon = Icons.Default.Flag,
                            label = "گزارش تخلف",
                            tint = palette.errorTint,
                            palette = palette,
                            testTag = "report_msg_${message.id}",
                            onClick = {
                                onDismiss()
                                onReport()
                            }
                        )
                        if (blockKey.isNotBlank()) {
                            ContextActionRow(
                                icon = Icons.Default.Block,
                                label = "مسدود کردن کاربر",
                                tint = palette.errorTint,
                                palette = palette,
                                testTag = "block_user_$blockKey",
                                onClick = {
                                    onDismiss()
                                    onBlock()
                                }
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
private fun ContextActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    palette: ChatPalette,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        MokText(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (tint == palette.errorTint) palette.errorTint else palette.headerContent,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
fun ForwardRoomPickerDialog(
    rooms: List<ChatRoom>,
    messageCount: Int,
    palette: ChatPalette,
    onSelectRoom: (ChatRoom) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filteredRooms = remember(rooms, search) {
        val q = search.trim()
        if (q.isBlank()) rooms
        else rooms.filter { it.title.contains(q, ignoreCase = true) || it.roomType.contains(q, ignoreCase = true) }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surfaceCard,
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(
                        text = "هدایت ${messageCount} پیام به...",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.headerContent,
                        fontWeight = FontWeight.Normal
                    )
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { MokText("جستجوی گفتگو...", color = palette.composerHint) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.headerSubtext) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.composerText,
                            unfocusedTextColor = palette.composerText,
                            focusedContainerColor = palette.composerFieldBg,
                            unfocusedContainerColor = palette.composerFieldBg,
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.composerBorder
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredRooms.forEach { room ->
                            Surface(
                                onClick = { onSelectRoom(room) },
                                shape = RoundedCornerShape(12.dp),
                                color = palette.composerFieldBg,
                                border = BorderStroke(0.8.dp, palette.surfaceBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("forward_target_room_${room.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MokText(
                                        text = room.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.headerContent,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            MokText("انصراف", color = palette.accent)
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun ChatImageLightboxDialog(
    imageUrls: List<String>,
    initialIndex: Int = 0,
    caption: String = "",
    authToken: String = "",
    onDismiss: () -> Unit
) {
    if (imageUrls.isEmpty()) return
    val context = LocalContext.current
    var currentIndex by remember(imageUrls, initialIndex) {
        mutableIntStateOf(initialIndex.coerceIn(0, imageUrls.lastIndex))
    }
    var scale by remember(currentIndex) { mutableFloatStateOf(1f) }
    var offsetX by remember(currentIndex) { mutableFloatStateOf(0f) }
    var offsetY by remember(currentIndex) { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(scrimAlpha = 0f, backdropColor = Color(0xFF0A0D12)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = Color(0xFF0A0D12),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("chat_image_lightbox_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText(
                            text = if (imageUrls.size > 1) "${currentIndex + 1} از ${imageUrls.size}" else "نمایش تصویر",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Normal
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val targetUrl = imageUrls[currentIndex]
                                    UrlUtils.downloadAuthenticatedMedia(
                                        context = context,
                                        rawUrl = targetUrl,
                                        title = "mok_image_${currentIndex + 1}.jpg",
                                        authToken = authToken
                                    )
                                },
                                modifier = Modifier.size(48.dp).testTag("chat_lightbox_download_btn")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "ذخیره تصویر", tint = Color.White)
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(48.dp).testTag("chat_lightbox_close_btn")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "بستن تصویر", tint = Color.White)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .pointerInput(currentIndex) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = newScale
                                    if (newScale > 1f) {
                                        offsetX += pan.x
                                        offsetY += pan.y
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = buildAuthorizedMediaImageRequest(context, imageUrls[currentIndex], authToken),
                            contentDescription = caption.ifBlank { "تصویر گفتگو" },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offsetX,
                                    translationY = offsetY
                                )
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (caption.isNotBlank()) {
                            MokText(
                                text = caption,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (imageUrls.size > 1) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    enabled = currentIndex > 0,
                                    onClick = { currentIndex-- },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.ChevronRight, contentDescription = "تصویر قبلی", tint = Color.White)
                                }
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    enabled = currentIndex < imageUrls.lastIndex,
                                    onClick = { currentIndex++ },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = "تصویر بعدی", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
