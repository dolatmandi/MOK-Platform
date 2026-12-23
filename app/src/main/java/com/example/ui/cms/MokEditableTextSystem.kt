package com.example.ui.cms

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import java.security.MessageDigest

/**
 * Semantic screen ID propagated down the Compose tree so auto-keyed MokText elements
 * receive stable, screen-scoped, position-independent content keys.
 */
val LocalMokScreenScope = compositionLocalOf { "global" }

@Composable
fun ProvideMokScreenScope(
    screenId: String,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalMokScreenScope provides screenId.ifBlank { "global" }, content = content)
}

/**
 * Maps any navigation route to a clean semantic CMS screen identifier.
 */
fun resolveCmsScreenScope(rawRoute: String?): String {
    val route = rawRoute.orEmpty().trim().lowercase()
    return when {
        route.isBlank() || route == "landing" || route.contains("home") -> "home"
        route.contains("access") -> "access"
        route.contains("org") -> "organizations"
        route.contains("chair") || route.contains("debate") -> "chairs"
        route.contains("oun_ba_man") || route.contains("ounbaman") -> "oun_ba_man"
        route.contains("event") || route.contains("campaign") -> "events"
        route.contains("program") || route.contains("clinic") || route.contains("paykarha") -> "programs"
        route.contains("news") -> "news"
        route.contains("notable") || route.contains("star") || route.contains("talent") || route.contains("best") -> "notable"
        route.contains("hall") || route.contains("live") || route.contains("audio") || route.contains("video_room") -> "halls_live"
        route.contains("barg") || route.contains("media") || route.contains("catalog") || route.contains("archive") -> "media"
        route.contains("member") || route.contains("subscription") || route.contains("vip") || route.contains("atlas") -> "membership"
        route.contains("profile") || route.contains("wallet") || route.contains("account") -> "profile"
        route.contains("admin") || route.contains("cms") || route.contains("control") -> "admin"
        route.contains("btmo") -> "btmo"
        route.contains("store") || route.contains("exhibition") || route.contains("shop") -> "stores"
        route.contains("support") || route.contains("ticket") || route.contains("notif") || route.contains("chat") -> "support"
        route.contains("form") || route.contains("request") || route.contains("register") -> "forms"
        route.contains("about") || route.contains("info") || route.contains("guide") || route.contains("rules") -> "info"
        route.contains("auth") || route.contains("login") || route.contains("welcome") || route.contains("splash") -> "auth"
        else -> route.substringBefore('/').substringBefore('?').replace(Regex("[^a-z0-9_]+"), "_").trim('_').ifBlank { "global" }
    }
}

/**
 * Generates a stable, unique, position-independent content key for any static or dynamic text.
 * Identical normalized default strings on the same screen share the same key, so edits propagate
 * consistently and never break when lists reorder or scroll.
 */
fun stableCmsTextKey(screenId: String, defaultText: String): String {
    val cleanScreen = screenId.trim().lowercase().replace(Regex("[^a-z0-9_.-]+"), "_").trim('_').ifBlank { "global" }
    val normalized = defaultText.trim().replace(Regex("\\s+"), " ")
    val digest = MessageDigest.getInstance("SHA-256").digest("$cleanScreen|$normalized".toByteArray(Charsets.UTF_8))
    val hex = digest.take(5).joinToString("") { "%02x".format(it) }
    return "screen.$cleanScreen.txt_$hex"
}

/**
 * Tracks all MokText entries rendered on the currently active screen while Global Edit Mode is on.
 * Powers the searchable "فهرست متون این صفحه" inspector sheet so even nested/clipped/button labels
 * remain immediately reachable by admins.
 */
object MokCmsActiveTextRegistry {
    private val entries = mutableStateMapOf<String, MokCmsEditableTarget>()
    private var currentScreen: String = "global"

    fun setScreen(screenId: String) {
        val clean = screenId.ifBlank { "global" }
        if (clean != currentScreen) {
            currentScreen = clean
            entries.clear()
        }
    }

    fun register(target: MokCmsEditableTarget) {
        val key = target.fields.firstOrNull()?.textKey ?: target.componentId
        if (key.isNotBlank()) {
            entries[key] = target
        }
    }

    fun unregister(key: String) {
        if (key.isNotBlank()) {
            entries.remove(key)
        }
    }

    fun currentTargets(): List<MokCmsEditableTarget> =
        entries.values.sortedBy { it.fields.firstOrNull()?.defaultText.orEmpty() }
}

private fun buildAutoTextTarget(
    screenId: String,
    contentKey: String,
    defaultText: String,
    role: MokCmsTextRole,
    multiline: Boolean,
    titleFa: String
): MokCmsEditableTarget {
    val canonicalTitle = titleFa.ifBlank {
        defaultText.trim().replace("\n", " ").take(40).ifBlank { "متن صفحه" }
    }
    val derivedSection = when (screenId) {
        "home" -> "home"
        "events", "chairs", "oun_ba_man", "programs" -> "events"
        "news" -> "news"
        "organizations" -> "orgs"
        "btmo" -> "btmo"
        "stores" -> "stores"
        "media" -> "barg-rizan"
        "halls_live" -> "spaces"
        "profile", "membership" -> "profile"
        "support" -> "support"
        "admin" -> "admin"
        "auth" -> "auth"
        else -> "general"
    }
    val moduleId = if (screenId == "btmo") "btmo" else "mok"
    val scope = MokCmsElementScope(
        moduleId = moduleId,
        sectionId = derivedSection,
        subsectionId = screenId,
        screenId = screenId,
        elementType = when (role) {
            MokCmsTextRole.TITLE -> "TITLE"
            MokCmsTextRole.SUBTITLE -> "SUBTITLE"
            MokCmsTextRole.DESCRIPTION -> "DESCRIPTION"
            MokCmsTextRole.BUTTON_LABEL -> "BUTTON_LABEL"
            MokCmsTextRole.MENU_LABEL -> "MENU_LABEL"
            MokCmsTextRole.NOTIFICATION_TEXT -> "BANNER_TEXT"
            MokCmsTextRole.PLACEHOLDER -> "FORM_PLACEHOLDER"
            MokCmsTextRole.TEXT -> if (multiline || defaultText.length > 80) "DESCRIPTION" else "CARD_TEXT"
        }
    )
    return MokCmsEditableTarget(
        componentId = contentKey,
        titleFa = canonicalTitle,
        fields = listOf(
            MokCmsEditableFieldSpec(
                textKey = contentKey,
                role = role,
                labelFa = role.editorActionLabelFa,
                defaultText = defaultText,
                multiline = multiline || defaultText.length > 72 || defaultText.contains('\n')
            )
        ),
        supportsVisibility = false,
        isProtected = false,
        scope = scope
    )
}

/**
 * Reusable modifier that turns any existing Compose Text/label into a live editable target
 * when Global Inline Edit Mode is active for an authorized admin.
 * Zero visual or interactive impact for regular users or when Edit Mode is off.
 */
fun Modifier.mokEditableText(
    defaultText: String,
    contentKey: String = "",
    role: MokCmsTextRole = MokCmsTextRole.TEXT,
    multiline: Boolean = false,
    titleFa: String = ""
): Modifier = composed {
    val editor = LocalMokCmsAdminEditor.current
    if (!editor.canEditCms || !editor.inlineEditMode || defaultText.isBlank()) {
        return@composed this
    }
    val screenId = LocalMokScreenScope.current
    val resolvedKey = remember(screenId, contentKey, defaultText) {
        contentKey.ifBlank { stableCmsTextKey(screenId, defaultText) }
    }
    val target = remember(screenId, resolvedKey, defaultText, role, multiline, titleFa) {
        buildAutoTextTarget(screenId, resolvedKey, defaultText, role, multiline, titleFa)
    }
    DisposableEffect(resolvedKey, target) {
        MokCmsActiveTextRegistry.register(target)
        onDispose { MokCmsActiveTextRegistry.unregister(resolvedKey) }
    }
    this
        .clip(RoundedCornerShape(6.dp))
        .background(GoldAccent.copy(alpha = 0.10f))
        .border(BorderStroke(0.9.dp, GoldAccent.copy(alpha = 0.72f)), RoundedCornerShape(6.dp))
        .clickable(
            onClickLabel = "ویرایش متن «${target.titleFa}»",
            onClick = { editor.onOpenTextEditor(target) }
        )
        .padding(horizontal = 3.dp, vertical = 1.dp)
}

/**
 * Drop-in global editable replacement for Material3 Text(text: String, ...).
 * - In normal mode: renders identical Material3 Text with ZERO border, ZERO click listener, ZERO overhead.
 * - In Global Inline Edit Mode (authorized admins only): resolves live CMS override by stable key,
 *   registers into the active screen text inspector, highlights with subtle gold outline, and intercepts
 *   taps to open the unified editor without accidentally triggering parent button clicks or blocking scroll.
 */
@Composable
fun MokText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
    contentKey: String = "",
    cmsRole: MokCmsTextRole = MokCmsTextRole.TEXT,
    cmsTitleFa: String = "",
    cmsEditable: Boolean = true
) {
    val cmsConfig = LocalMokCmsConfig.current
    val editor = LocalMokCmsAdminEditor.current
    val screenId = LocalMokScreenScope.current

    val isEditActive = editor.canEditCms && editor.inlineEditMode
    val needsLookup = cmsEditable && text.isNotBlank() && !isPureNumericOrSymbol(text) &&
        (isEditActive || contentKey.isNotBlank() || cmsConfig.textOverrides.isNotEmpty())
    val resolvedKey = remember(screenId, contentKey, text, needsLookup) {
        if (!needsLookup) ""
        else contentKey.ifBlank { stableCmsTextKey(screenId, text) }
    }
    val displayText = if (resolvedKey.isNotBlank()) {
        cmsConfig.resolveText(resolvedKey, text)
    } else {
        text
    }

    val finalModifier = if (needsLookup && isEditActive) {
        val target = remember(screenId, resolvedKey, text, cmsRole, maxLines, cmsTitleFa) {
            buildAutoTextTarget(
                screenId = screenId,
                contentKey = resolvedKey,
                defaultText = text,
                role = cmsRole,
                multiline = maxLines > 1 || text.length > 72 || text.contains('\n'),
                titleFa = cmsTitleFa
            )
        }
        DisposableEffect(resolvedKey, target) {
            MokCmsActiveTextRegistry.register(target)
            onDispose { MokCmsActiveTextRegistry.unregister(resolvedKey) }
        }
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(GoldAccent.copy(alpha = 0.11f))
            .border(BorderStroke(0.9.dp, GoldAccent.copy(alpha = 0.72f)), RoundedCornerShape(6.dp))
            .clickable(
                onClickLabel = "ویرایش متن «${target.titleFa}»",
                onClick = { editor.onOpenTextEditor(target) }
            )
            .padding(horizontal = 2.dp)
    } else {
        modifier
    }

    Text(
        text = displayText,
        modifier = finalModifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style
    )
}

private fun isPureNumericOrSymbol(value: String): Boolean {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return true
    if (trimmed.length == 1 && !trimmed[0].isLetter()) return true
    return trimmed.all { it.isDigit() || it in "۰۱۲۳۴۵۶۷۸۹+-:/.,%×•|—–()[]{}!?@#$^&*=~ " }
}

/**
 * Searchable bottom sheet listing every editable text currently registered on the active screen
 * plus canonical entries from MokAppCmsRegistry, allowing instant one-tap editing even for texts
 * inside buttons, badges, or tight cards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MokCmsScreenInspectorSheet(
    screenId: String,
    cmsConfig: MokCmsConfig,
    onSelectTarget: (MokCmsEditableTarget) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(0) } // 0=this screen, 1=all registry, 2=edited only

    val activeTargets = remember(screenId, filterMode, searchQuery, cmsConfig) {
        val screenLive = MokCmsActiveTextRegistry.currentTargets()
        val registryAll = MokAppCmsRegistry.textEntries.map { buildSingleTextTarget(it) }
        val base = when (filterMode) {
            0 -> {
                val liveKeys = screenLive.mapNotNull { it.fields.firstOrNull()?.textKey }.toSet()
                val matchingRegistry = registryAll.filter { target ->
                    target.scope.screenId.equals(screenId, ignoreCase = true) &&
                        target.fields.firstOrNull()?.textKey !in liveKeys
                }
                screenLive + matchingRegistry
            }
            1 -> {
                val merged = LinkedHashMap<String, MokCmsEditableTarget>()
                screenLive.forEach { t -> t.fields.firstOrNull()?.textKey?.let { merged[it] = t } }
                registryAll.forEach { t -> t.fields.firstOrNull()?.textKey?.let { merged.putIfAbsent(it, t) } }
                merged.values.toList()
            }
            else -> {
                val merged = LinkedHashMap<String, MokCmsEditableTarget>()
                screenLive.forEach { t -> t.fields.firstOrNull()?.textKey?.let { merged[it] = t } }
                registryAll.forEach { t -> t.fields.firstOrNull()?.textKey?.let { merged.putIfAbsent(it, t) } }
                merged.values.filter { target ->
                    target.fields.any { cmsConfig.hasTextOverride(it.textKey) }
                }
            }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base else base.filter { target ->
            val field = target.fields.firstOrNull()
            val key = field?.textKey.orEmpty()
            val resolved = field?.let { cmsConfig.resolveText(it.textKey, it.defaultText) }.orEmpty()
            target.titleFa.lowercase().contains(q) ||
                key.lowercase().contains(q) ||
                resolved.lowercase().contains(q) ||
                field?.defaultText.orEmpty().lowercase().contains(q)
        }
    }

    LaunchedEffect(Unit) {
        sheetState.expand()
    }

    com.example.ui.components.MokAdaptiveModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmWhite,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        maxHeightFraction = 0.90f,
        modifier = Modifier.testTag("cms_screen_inspector_sheet")
    ) { maxAllowed ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مدیریت متون صفحه ($screenId)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${activeTargets.size} متن قابل انتخاب و ویرایش",
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkBrown.copy(alpha = 0.7f)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("cms_inspector_close_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "بستن", tint = DarkBrown)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = DeepGold) },
                placeholder = { Text("جستجو در متن، عنوان یا کلید...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cms_inspector_search_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("این صفحه", "همه بخش‌ها", "ویرایش‌شده‌ها").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = filterMode == idx,
                        onClick = { filterMode = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LuxuryBlack,
                            selectedLabelColor = GoldAccent
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cms_inspector_filter_$idx")
                    )
                }
            }

            if (activeTargets.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LuxuryBlack.copy(alpha = 0.04f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "متنی مطابق فیلتر انتخابی پیدا نشد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkBrown.copy(alpha = 0.7f),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = (maxAllowed - 190.dp).coerceAtLeast(180.dp)),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(
                        items = activeTargets,
                        key = { it.fields.firstOrNull()?.textKey ?: it.componentId }
                    ) { target ->
                        val field = target.fields.firstOrNull()
                        val key = field?.textKey ?: target.componentId
                        val currentValue = field?.let { cmsConfig.resolveText(it.textKey, it.defaultText) } ?: target.titleFa
                        val isEdited = field != null && cmsConfig.hasTextOverride(field.textKey)

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isEdited) TraditionalJade.copy(alpha = 0.08f) else Color.White,
                            border = BorderStroke(
                                1.dp,
                                if (isEdited) TraditionalJade.copy(alpha = 0.45f) else GoldAccent.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    onSelectTarget(target)
                                }
                                .testTag("cms_inspector_item_$key")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentValue,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "$key • ${if (isEdited) "ویرایش‌شده" else "پیش‌فرض"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isEdited) TraditionalJade else ClassicalNavy.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "ویرایش",
                                    tint = DeepGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
