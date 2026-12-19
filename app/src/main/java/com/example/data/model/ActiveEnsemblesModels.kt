package com.example.data.model

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class ActiveEnsembleItem(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val pillarId: String,
    val categoryId: String,
    val subCategoryId: String = "",
    val primaryAgeGroup: String = BandAgeGroup.ADULT.key,
    val enabledAgeGroups: List<String> = listOf(primaryAgeGroup),
    val enabled: Boolean = true,
    val sortOrder: Int = 0,
    val updatedAtEpochMs: Long = 0L,
    val updatedBy: String = ""
) {
    val resolvedPillar: BandPillarId
        get() = BandPillarId.fromKey(pillarId)

    val resolvedCategoryNode: BandCategoryNode?
        get() = BandCatalog.pillars
            .firstOrNull { it.id == resolvedPillar }
            ?.categories
            ?.firstOrNull { it.id.equals(categoryId.trim(), ignoreCase = true) }

    val resolvedSubCategoryNode: BandSubCategoryNode?
        get() {
            val cat = resolvedCategoryNode ?: return null
            val cleanSub = subCategoryId.trim()
            if (cleanSub.isBlank() || cat.subCategories.isEmpty()) return null
            return cat.subCategories.firstOrNull { it.id.equals(cleanSub, ignoreCase = true) }
        }

    val normalizedEnabledAgeGroups: List<BandAgeGroup>
        get() {
            val parsed = enabledAgeGroups.mapNotNull { raw ->
                BandAgeGroup.entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) }
            }.distinct()
            if (parsed.isNotEmpty()) return parsed
            val fallback = BandAgeGroup.entries.firstOrNull {
                it.key.equals(primaryAgeGroup.trim(), ignoreCase = true)
            } ?: BandAgeGroup.ADULT
            return listOf(fallback)
        }

    val resolvedPrimaryAgeGroup: BandAgeGroup
        get() = normalizedEnabledAgeGroups.firstOrNull {
            it.key.equals(primaryAgeGroup.trim(), ignoreCase = true)
        } ?: normalizedEnabledAgeGroups.first()

    val supportsMultiAgeSelection: Boolean
        get() = normalizedEnabledAgeGroups.size > 1 || id == "ensemble_crust_percussion_orchestra"

    fun resolvePathForAge(ageGroup: BandAgeGroup = resolvedPrimaryAgeGroup): BandSelectionPath? {
        val cat = resolvedCategoryNode ?: return null
        val sub = if (cat.subCategories.isNotEmpty()) {
            resolvedSubCategoryNode ?: cat.subCategories.firstOrNull()
        } else {
            null
        }
        val pathId = BandCatalog.buildPathId(
            pillarId = resolvedPillar,
            categoryId = cat.id,
            subCategoryId = sub?.id,
            ageGroup = ageGroup
        )
        return BandCatalog.findByPathId(pathId)
    }

    fun resolvedActivePaths(): List<BandSelectionPath> =
        normalizedEnabledAgeGroups.mapNotNull { resolvePathForAge(it) }

    val resolvedPrimaryPathId: String
        get() = resolvePathForAge(resolvedPrimaryAgeGroup)?.pathId.orEmpty()

    val pathBreadcrumbFa: String
        get() {
            val cat = resolvedCategoryNode
            val sub = resolvedSubCategoryNode
            val parts = buildList {
                add("گروه‌نوازی")
                add(resolvedPillar.title)
                cat?.title?.let(::add)
                sub?.title?.let(::add)
                if (normalizedEnabledAgeGroups.size == 1) {
                    add(normalizedEnabledAgeGroups.first().titleFa)
                } else {
                    add(normalizedEnabledAgeGroups.joinToString(" • ") { it.titleFa })
                }
            }
            return parts.joinToString(" > ")
        }

    fun sanitized(index: Int = sortOrder): ActiveEnsembleItem {
        val pillar = BandPillarId.fromKey(pillarId)
        val pillarNode = BandCatalog.pillars.first { it.id == pillar }
        val catNode = pillarNode.categories.firstOrNull {
            it.id.equals(categoryId.trim(), ignoreCase = true)
        } ?: pillarNode.categories.first()
        val subNode = if (catNode.subCategories.isEmpty()) {
            null
        } else {
            catNode.subCategories.firstOrNull {
                it.id.equals(subCategoryId.trim(), ignoreCase = true)
            } ?: catNode.subCategories.first()
        }
        val validAges = enabledAgeGroups.mapNotNull { raw ->
            BandAgeGroup.entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) }
        }.distinct()
        val primaryAge = BandAgeGroup.entries.firstOrNull {
            it.key.equals(primaryAgeGroup.trim(), ignoreCase = true)
        } ?: validAges.firstOrNull() ?: BandAgeGroup.ADULT
        val finalAges = if (validAges.isNotEmpty()) validAges else listOf(primaryAge)
        val cleanId = id.trim()
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(80)
            .ifBlank {
                listOfNotNull(
                    "ensemble",
                    pillar.key,
                    catNode.id,
                    subNode?.id,
                    primaryAge.key
                ).joinToString("_")
            }
        val cleanTitle = title.trim().take(120).ifBlank {
            listOfNotNull(
                catNode.title,
                subNode?.title,
                if (finalAges.size == 1) finalAges.first().titleFa else null
            ).joinToString(" ")
        }
        return copy(
            id = cleanId,
            title = cleanTitle,
            subtitle = subtitle.trim().take(200),
            pillarId = pillar.key,
            categoryId = catNode.id,
            subCategoryId = subNode?.id.orEmpty(),
            primaryAgeGroup = primaryAge.key,
            enabledAgeGroups = finalAges.map { it.key },
            sortOrder = index.coerceAtLeast(0),
            updatedAtEpochMs = updatedAtEpochMs.coerceAtLeast(0L),
            updatedBy = updatedBy.trim().take(120)
        )
    }

    fun toJson(): JSONObject = JSONObject().apply {
        val clean = sanitized()
        put("id", clean.id)
        put("title", clean.title)
        put("subtitle", clean.subtitle)
        put("pillarId", clean.pillarId)
        put("categoryId", clean.categoryId)
        put("subCategoryId", clean.subCategoryId)
        put("primaryAgeGroup", clean.primaryAgeGroup)
        put("enabledAgeGroups", JSONArray().apply {
            clean.enabledAgeGroups.forEach { put(it) }
        })
        put("enabled", clean.enabled)
        put("sortOrder", clean.sortOrder)
        put("updatedAtEpochMs", clean.updatedAtEpochMs)
        put("updatedBy", clean.updatedBy)
    }

    companion object {
        fun fromJson(obj: JSONObject?, index: Int = 0): ActiveEnsembleItem? {
            if (obj == null) return null
            val pillarRaw = obj.optString("pillarId", "").trim()
            val catRaw = obj.optString("categoryId", "").trim()
            if (pillarRaw.isBlank() || catRaw.isBlank()) return null
            val agesArr = obj.optJSONArray("enabledAgeGroups")
            val ageList = buildList {
                if (agesArr != null) {
                    for (i in 0 until agesArr.length()) {
                        val key = agesArr.optString(i, "").trim()
                        if (key.isNotBlank()) add(key)
                    }
                }
            }
            val primaryAge = obj.optString("primaryAgeGroup", "").trim()
                .ifBlank { ageList.firstOrNull() ?: BandAgeGroup.ADULT.key }
            return ActiveEnsembleItem(
                id = obj.optString("id", ""),
                title = obj.optString("title", ""),
                subtitle = obj.optString("subtitle", ""),
                pillarId = pillarRaw,
                categoryId = catRaw,
                subCategoryId = obj.optString("subCategoryId", ""),
                primaryAgeGroup = primaryAge,
                enabledAgeGroups = if (ageList.isNotEmpty()) ageList else listOf(primaryAge),
                enabled = obj.optBoolean("enabled", true),
                sortOrder = obj.optInt("sortOrder", index),
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
                updatedBy = obj.optString("updatedBy", "")
            ).sanitized(index)
        }
    }
}

@Immutable
data class ActiveEnsemblesConfig(
    val items: List<ActiveEnsembleItem> = defaultItems(),
    val initialized: Boolean = true,
    val updatedAtEpochMs: Long = 0L,
    val updatedBy: String = ""
) {
    fun visibleItems(includeDisabled: Boolean = false): List<ActiveEnsembleItem> =
        items.sortedBy { it.sortOrder }
            .filter { includeDisabled || it.enabled }

    fun sanitized(): ActiveEnsemblesConfig {
        val seenIds = mutableSetOf<String>()
        val deduped = items
            .sortedBy { it.sortOrder }
            .mapIndexedNotNull { idx, item ->
                val clean = item.sanitized(idx)
                if (seenIds.add(clean.id)) clean else null
            }
            .mapIndexed { idx, item -> item.copy(sortOrder = idx) }
        return copy(
            items = deduped,
            initialized = true,
            updatedAtEpochMs = updatedAtEpochMs.coerceAtLeast(0L),
            updatedBy = updatedBy.trim().take(120)
        )
    }

    fun upsertItem(
        item: ActiveEnsembleItem,
        actor: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): ActiveEnsemblesConfig {
        val cleanList = items.toMutableList()
        val existingIdx = cleanList.indexOfFirst { it.id == item.id }
        val stampedItem = item.copy(
            updatedAtEpochMs = nowMs,
            updatedBy = actor.trim().take(120)
        )
        if (existingIdx >= 0) {
            cleanList[existingIdx] = stampedItem.copy(sortOrder = existingIdx)
        } else {
            cleanList.add(stampedItem.copy(sortOrder = cleanList.size))
        }
        return copy(
            items = cleanList,
            initialized = true,
            updatedAtEpochMs = maxOf(updatedAtEpochMs + 1L, nowMs),
            updatedBy = actor.trim().take(120)
        ).sanitized()
    }

    fun deleteItem(
        itemId: String,
        actor: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): ActiveEnsemblesConfig {
        val next = items.filterNot { it.id == itemId }
        return copy(
            items = next,
            initialized = true,
            updatedAtEpochMs = maxOf(updatedAtEpochMs + 1L, nowMs),
            updatedBy = actor.trim().take(120)
        ).sanitized()
    }

    fun toggleItemEnabled(
        itemId: String,
        actor: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): ActiveEnsemblesConfig {
        val next = items.map {
            if (it.id == itemId) {
                it.copy(enabled = !it.enabled, updatedAtEpochMs = nowMs, updatedBy = actor.trim().take(120))
            } else {
                it
            }
        }
        return copy(
            items = next,
            initialized = true,
            updatedAtEpochMs = maxOf(updatedAtEpochMs + 1L, nowMs),
            updatedBy = actor.trim().take(120)
        ).sanitized()
    }

    fun toggleAgeGroup(
        itemId: String,
        ageGroup: BandAgeGroup,
        actor: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): ActiveEnsemblesConfig {
        val next = items.map { item ->
            if (item.id != itemId) {
                item
            } else {
                val current = item.normalizedEnabledAgeGroups.toMutableList()
                if (ageGroup in current) {
                    if (current.size > 1) {
                        current.remove(ageGroup)
                    }
                } else {
                    current.add(ageGroup)
                }
                val ordered = BandAgeGroup.entries.filter { it in current }.map { it.key }
                val nextPrimary = if (item.primaryAgeGroup in ordered) {
                    item.primaryAgeGroup
                } else {
                    ordered.firstOrNull() ?: BandAgeGroup.ADULT.key
                }
                item.copy(
                    enabledAgeGroups = ordered,
                    primaryAgeGroup = nextPrimary,
                    updatedAtEpochMs = nowMs,
                    updatedBy = actor.trim().take(120)
                )
            }
        }
        return copy(
            items = next,
            initialized = true,
            updatedAtEpochMs = maxOf(updatedAtEpochMs + 1L, nowMs),
            updatedBy = actor.trim().take(120)
        ).sanitized()
    }

    fun moveItem(
        itemId: String,
        delta: Int,
        actor: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): ActiveEnsemblesConfig {
        val ordered = items.sortedBy { it.sortOrder }.toMutableList()
        val idx = ordered.indexOfFirst { it.id == itemId }
        if (idx < 0) return this
        val target = (idx + delta).coerceIn(0, ordered.lastIndex)
        if (target == idx) return this
        val moved = ordered.removeAt(idx)
        ordered.add(target, moved)
        return copy(
            items = ordered.mapIndexed { i, item -> item.copy(sortOrder = i) },
            initialized = true,
            updatedAtEpochMs = maxOf(updatedAtEpochMs + 1L, nowMs),
            updatedBy = actor.trim().take(120)
        ).sanitized()
    }

    fun toJson(): JSONObject = JSONObject().apply {
        val clean = sanitized()
        put("initialized", clean.initialized)
        put("updatedAtEpochMs", clean.updatedAtEpochMs)
        put("updatedBy", clean.updatedBy)
        put("items", JSONArray().apply {
            clean.items.forEach { put(it.toJson()) }
        })
    }

    companion object {
        fun defaultItems(): List<ActiveEnsembleItem> = listOf(
            ActiveEnsembleItem(
                id = "ensemble_core_fusion_group_child",
                title = "تلفیقی گروه‌نوازی کودک",
                subtitle = "مسیر مستقیم گروه‌نوازی تلفیقی رده سنی کودک",
                pillarId = BandPillarId.CORE.key,
                categoryId = "fusion",
                subCategoryId = "group_performance",
                primaryAgeGroup = BandAgeGroup.CHILD.key,
                enabledAgeGroups = listOf(BandAgeGroup.CHILD.key),
                enabled = true,
                sortOrder = 0
            ),
            ActiveEnsembleItem(
                id = "ensemble_crust_pop_adult",
                title = "پاپ بزرگسال",
                subtitle = "شاخه Crust • گروه‌نوازی پاپ رده سنی بزرگسال",
                pillarId = BandPillarId.CRUST.key,
                categoryId = "pop",
                subCategoryId = "",
                primaryAgeGroup = BandAgeGroup.ADULT.key,
                enabledAgeGroups = listOf(BandAgeGroup.ADULT.key),
                enabled = true,
                sortOrder = 1
            ),
            ActiveEnsembleItem(
                id = "ensemble_water_pop_adult",
                title = "پاپ بزرگسال",
                subtitle = "شاخه Water • گروه‌نوازی پاپ رده سنی بزرگسال",
                pillarId = BandPillarId.WATER.key,
                categoryId = "pop",
                subCategoryId = "",
                primaryAgeGroup = BandAgeGroup.ADULT.key,
                enabledAgeGroups = listOf(BandAgeGroup.ADULT.key),
                enabled = true,
                sortOrder = 2
            ),
            ActiveEnsembleItem(
                id = "ensemble_mantle_classic_quartet_adult",
                title = "کوارتت بزرگسال",
                subtitle = "شاخه Mantle • کلاسیک / کوارتت رده سنی بزرگسال",
                pillarId = BandPillarId.MANTLE.key,
                categoryId = "classic",
                subCategoryId = "quartet",
                primaryAgeGroup = BandAgeGroup.ADULT.key,
                enabledAgeGroups = listOf(BandAgeGroup.ADULT.key),
                enabled = true,
                sortOrder = 3
            ),
            ActiveEnsembleItem(
                id = "ensemble_crust_percussion_orchestra",
                title = "ارکستر کوبه‌ای",
                subtitle = "شاخه Crust • کلاسیک / ارکستر کوبه‌ای (کودک، نوجوان، بزرگسال)",
                pillarId = BandPillarId.CRUST.key,
                categoryId = "classic",
                subCategoryId = "percussion_orchestra",
                primaryAgeGroup = BandAgeGroup.CHILD.key,
                enabledAgeGroups = listOf(
                    BandAgeGroup.CHILD.key,
                    BandAgeGroup.TEEN.key,
                    BandAgeGroup.ADULT.key
                ),
                enabled = true,
                sortOrder = 4
            )
        )

        fun defaultConfig(): ActiveEnsemblesConfig = ActiveEnsemblesConfig(
            items = defaultItems(),
            initialized = true,
            updatedAtEpochMs = 0L,
            updatedBy = ""
        )

        fun fromJson(obj: JSONObject?): ActiveEnsemblesConfig? {
            if (obj == null) return null
            val initialized = obj.optBoolean("initialized", false)
            val arr = obj.optJSONArray("items")
            val parsedItems = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        ActiveEnsembleItem.fromJson(arr.optJSONObject(i), i)?.let(::add)
                    }
                }
            }
            val effectiveItems = if (!initialized && parsedItems.isEmpty()) {
                defaultItems()
            } else {
                parsedItems
            }
            return ActiveEnsemblesConfig(
                items = effectiveItems,
                initialized = true,
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L).coerceAtLeast(0L),
                updatedBy = obj.optString("updatedBy", "").trim()
            ).sanitized()
        }

        fun fromRawJson(raw: String?): ActiveEnsemblesConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching { fromJson(JSONObject(raw)) }.getOrNull()
        }
    }
}
