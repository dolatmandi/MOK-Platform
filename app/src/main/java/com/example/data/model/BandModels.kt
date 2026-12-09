package com.example.data.model

enum class BandPillarId(
    val key: String,
    val title: String,
    val subtitleFa: String
) {
    WATER("water", "Water", "روانی، جریان خلاق و اجراهای پویا"),
    CRUST("crust", "Crust", "بستر ساختاری، آموزش و پایه‌ریزی هنری"),
    MANTLE("mantle", "Mantle", "جوشش خلاقیت، تمرین مستمر و انسجام گروهی"),
    CORE("core", "Core", "هسته بنیادین، اصالت فنی و هدایت تخصصی");

    companion object {
        fun fromKey(raw: String): BandPillarId =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: WATER
    }
}

enum class BandAgeGroup(
    val key: String,
    val titleFa: String,
    val hexColor: Long
) {
    CHILD("child", "کودک", 0xFFFFE500),
    TEEN("teen", "نوجوان", 0xFFF68B18),
    ADULT("adult", "بزرگسال", 0xFF929FCB);

    companion object {
        fun fromKey(raw: String): BandAgeGroup =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: ADULT
    }
}

data class BandSubCategoryNode(
    val id: String,
    val title: String,
    val pillarId: BandPillarId,
    val parentCategoryId: String,
    val ageGroups: List<BandAgeGroup> = BandAgeGroup.entries
)

data class BandCategoryNode(
    val id: String,
    val title: String,
    val pillarId: BandPillarId,
    val subCategories: List<BandSubCategoryNode> = emptyList(),
    val ageGroups: List<BandAgeGroup> = if (subCategories.isEmpty()) BandAgeGroup.entries else emptyList()
)

data class BandPillarNode(
    val id: BandPillarId,
    val title: String,
    val subtitleFa: String,
    val categories: List<BandCategoryNode>
)

data class BandSelectionPath(
    val pathId: String,
    val pillarId: BandPillarId,
    val pillarTitle: String,
    val categoryId: String,
    val categoryTitle: String,
    val subCategoryId: String? = null,
    val subCategoryTitle: String? = null,
    val ageGroup: BandAgeGroup
) {
    val rtlBreadcrumb: String
        get() = listOfNotNull(
            "گروه‌نوازی",
            pillarTitle,
            categoryTitle,
            subCategoryTitle,
            ageGroup.titleFa
        ).joinToString(" / ")

    val matchingGenreHint: String
        get() = when (categoryId) {
            "traditional" -> "سنتی"
            "pop" -> "پاپ"
            "rock" -> "راک"
            "folk" -> "محلی"
            "classic" -> "کلاسیک"
            "fusion" -> "تلفیقی"
            else -> categoryTitle
        }
}

object BandCatalog {

    val classicSubcategories: List<Pair<String, String>> = listOf(
        "recital" to "رسیتال",
        "duet" to "دوئت",
        "trio" to "تریو",
        "quartet" to "کوارتت",
        "national_orchestra" to "ارکستر ملی",
        "philharmonic_orchestra" to "ارکستر فیلارمونیک",
        "symphony_orchestra" to "ارکستر سمفونی",
        "percussion_orchestra" to "ارکستر کوبه‌ای",
        "choral" to "کرال (آواز گروهی)"
    )

    val fusionSubcategories: List<Pair<String, String>> = listOf(
        "ensemble_vocal_instrument" to "همنوازی ساز و آواز",
        "group_performance" to "گروه‌نوازی",
        "chorus_anthem" to "سرود"
    )

    val primaryCategories: List<Pair<String, String>> = listOf(
        "traditional" to "سنتی",
        "pop" to "پاپ",
        "rock" to "راک",
        "folk" to "محلی"
    )

    val pillars: List<BandPillarNode> by lazy {
        BandPillarId.entries.map { pillarId ->
            val primaryNodes = primaryCategories.map { (catId, catTitle) ->
                BandCategoryNode(
                    id = catId,
                    title = catTitle,
                    pillarId = pillarId,
                    subCategories = emptyList(),
                    ageGroups = BandAgeGroup.entries
                )
            }
            val classicNode = BandCategoryNode(
                id = "classic",
                title = "کلاسیک",
                pillarId = pillarId,
                subCategories = classicSubcategories.map { (subId, subTitle) ->
                    BandSubCategoryNode(
                        id = subId,
                        title = subTitle,
                        pillarId = pillarId,
                        parentCategoryId = "classic",
                        ageGroups = BandAgeGroup.entries
                    )
                },
                ageGroups = emptyList()
            )
            val fusionNode = BandCategoryNode(
                id = "fusion",
                title = "تلفیقی",
                pillarId = pillarId,
                subCategories = fusionSubcategories.map { (subId, subTitle) ->
                    BandSubCategoryNode(
                        id = subId,
                        title = subTitle,
                        pillarId = pillarId,
                        parentCategoryId = "fusion",
                        ageGroups = BandAgeGroup.entries
                    )
                },
                ageGroups = emptyList()
            )
            BandPillarNode(
                id = pillarId,
                title = pillarId.title,
                subtitleFa = pillarId.subtitleFa,
                categories = primaryNodes + listOf(classicNode, fusionNode)
            )
        }
    }

    val allPaths: List<BandSelectionPath> by lazy {
        buildList {
            pillars.forEach { pillar ->
                pillar.categories.forEach { cat ->
                    if (cat.subCategories.isEmpty()) {
                        cat.ageGroups.forEach { age ->
                            add(
                                BandSelectionPath(
                                    pathId = buildPathId(pillar.id, cat.id, null, age),
                                    pillarId = pillar.id,
                                    pillarTitle = pillar.title,
                                    categoryId = cat.id,
                                    categoryTitle = cat.title,
                                    subCategoryId = null,
                                    subCategoryTitle = null,
                                    ageGroup = age
                                )
                            )
                        }
                    } else {
                        cat.subCategories.forEach { sub ->
                            sub.ageGroups.forEach { age ->
                                add(
                                    BandSelectionPath(
                                        pathId = buildPathId(pillar.id, cat.id, sub.id, age),
                                        pillarId = pillar.id,
                                        pillarTitle = pillar.title,
                                        categoryId = cat.id,
                                        categoryTitle = cat.title,
                                        subCategoryId = sub.id,
                                        subCategoryTitle = sub.title,
                                        ageGroup = age
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun buildPathId(
        pillarId: BandPillarId,
        categoryId: String,
        subCategoryId: String?,
        ageGroup: BandAgeGroup
    ): String = listOfNotNull(
        "band",
        pillarId.key,
        categoryId,
        subCategoryId,
        ageGroup.key
    ).joinToString("_")

    fun allPathsForPillar(pillarId: BandPillarId): List<BandSelectionPath> =
        allPaths.filter { it.pillarId == pillarId }

    fun findByPathId(pathId: String): BandSelectionPath? =
        allPaths.firstOrNull { it.pathId.equals(pathId.trim(), ignoreCase = true) }
}
