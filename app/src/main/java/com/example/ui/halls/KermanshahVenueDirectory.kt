package com.example.ui.halls

import androidx.compose.runtime.Immutable

/**
 * Publicly verified event, cultural, and reception hall suggestion in Kermanshah.
 *
 * IMPORTANT:
 * - Every entry comes from public Persian directories/reference sources checked during development.
 * - No cover photograph URL is fabricated; managers must upload a real photograph after registration.
 * - Entries are NEVER treated as registered MOK halls until saved via POST /api/admin/halls
 *   with initial status INACTIVE.
 */
@Immutable
data class KermanshahVenueSuggestion(
    val suggestionId: String,
    val name: String,
    val location: String,
    val address: String,
    val phone: String = "",
    val suggestedEventType: String = "مراسم و اجرای زنده",
    val description: String = "",
    val sourceLabel: String
) {
    /** Converts suggestion into a new INACTIVE hall draft ready for POST /api/admin/halls. */
    fun toInactiveHallDraft(): MusicHall = MusicHall(
        hallId = "",
        name = name,
        eventType = suggestedEventType,
        activityType = suggestedEventType,
        location = location,
        address = address,
        phone = phone,
        fullDescription = description,
        coverImageUrl = "",
        status = HallLifecycleState.INACTIVE.name
    )
}

object KermanshahVenueDirectory {

    /**
     * Real venues in Kermanshah gathered from public sources (delgarm.com, talareto.com,
     * payju.ir, meidane.com, sarayearoos.com, wikipedia.org, kermanshahgasht.com,
     * neshan.org, balad.ir, tiwall.com).
     */
    val verifiedPublicVenues: List<KermanshahVenueSuggestion> = listOf(
        KermanshahVenueSuggestion(
            suggestionId = "ksh_qasr_shirin",
            name = "تالار قصر شیرین (هتل پارسیان کرمانشاه)",
            location = "کرمانشاه، بلوار شهید کشوری",
            address = "کرمانشاه، بلوار شهید کشوری، جنب پل ولایت، هتل پارسیان کرمانشاه",
            phone = "08334233223",
            suggestedEventType = "مراسم عروسی و همایش",
            description = "تالار پذیرایی و برگزاری مراسم در مجموعه هتل پارسیان کرمانشاه.",
            sourceLabel = "delgarm.com"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_entezar",
            name = "مجتمع فرهنگی هنری انتظار (تالار انتظار)",
            location = "کرمانشاه، میدان آزادگان",
            address = "کرمانشاه، میدان آزادگان، مجتمع فرهنگی هنری انتظار",
            suggestedEventType = "کنسرت، تئاتر و همایش",
            description = "سالن اصلی برگزاری کنسرت‌ها، تئاتر و همایش‌های شهر کرمانشاه (ظرفیت حدود ۶۰۴ نفر).",
            sourceLabel = "wikipedia.org / kermanshahgasht.com"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_avini",
            name = "مجتمع فرهنگی هنری شهید آوینی",
            location = "کرمانشاه، میدان غدیر",
            address = "کرمانشاه، میدان غدیر، ابتدای بلوار شهید مطهری",
            suggestedEventType = "تئاتر، جشنواره و همایش",
            description = "از مراکز اصلی فرهنگی و هنری کرمانشاه برای اجرای نمایش و همایش.",
            sourceLabel = "kermanshahgasht.com / tiwall.com"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_khatereh",
            name = "تالار خاطره",
            location = "کرمانشاه، میدان آزادگان",
            address = "کرمانشاه، میدان آزادگان، کیلومتر ۶ جاده اسلام‌آباد",
            phone = "09181321590",
            suggestedEventType = "مراسم عروسی و پذیرایی",
            description = "تالار پذیرایی با پارکینگ اختصاصی و سالن مراسم.",
            sourceLabel = "talareto.com / payju.ir"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_shahkar",
            name = "تالار شاهکار",
            location = "کرمانشاه، جاده سنندج",
            address = "کرمانشاه، جاده سنندج، کیلومتر ۵، روبروی دهکده المپیک، کوی اوستا",
            phone = "09183311309",
            suggestedEventType = "مراسم عروسی و جشن",
            description = "تالار پذیرایی بزرگ در محدوده دهکده المپیک کرمانشاه.",
            sourceLabel = "delgarm.com"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_gole_yas",
            name = "تالار گل یاس",
            location = "کرمانشاه، شهرک کهریز",
            address = "کرمانشاه، شهرک کهریز (بسیج فاز ۲)، روبروی پارکینگ سهند",
            phone = "09181311405",
            suggestedEventType = "مراسم عروسی و عقد",
            description = "دارای سالن عقد مجزا و ساختار چندطبقه برای برگزاری مراسم.",
            sourceLabel = "talareto.com / balad.ir"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_takht_jamshid",
            name = "تالار تخت جمشید",
            location = "کرمانشاه، جاده ماهیدشت",
            address = "کرمانشاه، کیلومتر ۶ جاده ماهیدشت، فرعی سمت راست",
            phone = "09183393186",
            suggestedEventType = "مراسم عروسی و پذیرایی",
            description = "تالار و محوطه پذیرایی در مسیر جاده ماهیدشت کرمانشاه.",
            sourceLabel = "delgarm.com"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_emarat_mandegar",
            name = "تالار عمارت ماندگار",
            location = "کرمانشاه، بزرگراه کشوری",
            address = "کرمانشاه، بزرگراه کشوری، نرسیده به بلوار سردار سلیمانی (مافی)",
            suggestedEventType = "مراسم عروسی و تشریفات",
            description = "عمارت پذیرایی و تشریفات در بزرگراه کشوری کرمانشاه.",
            sourceLabel = "meidane.com"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_paradise",
            name = "تالار پارادایس",
            location = "کرمانشاه، جاده سنندج",
            address = "کرمانشاه، کیلومتر ۳ جاده سنندج، بعد از دهکده المپیک",
            phone = "08334280180",
            suggestedEventType = "مراسم عروسی و جشن",
            description = "تالار پذیرایی در محور جاده سنندج بعد از دهکده المپیک.",
            sourceLabel = "delgarm.com"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_karzan",
            name = "تالار کارزان",
            location = "کرمانشاه، جاده سنندج",
            address = "کرمانشاه، جاده سنندج، جنب شهرک آزمایش، انتهای کوچه",
            phone = "09183589196",
            suggestedEventType = "مراسم عروسی و پذیرایی",
            description = "تالار پذیرایی واقع در محور جاده سنندج جنب شهرک آزمایش.",
            sourceLabel = "sarayearoos.com"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_emarat_ashrafi",
            name = "تالار عمارت اشرافی",
            location = "کرمانشاه، جاده سنندج",
            address = "کرمانشاه، کیلومتر ۳ جاده سنندج، بعد از دهکده المپیک، سمت راست",
            suggestedEventType = "مراسم عروسی و تشریفات",
            description = "عمارت پذیرایی ثبت‌شده در مسیر دهکده المپیک جاده سنندج.",
            sourceLabel = "neshan.org"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_emarat_taj",
            name = "تالار عمارت تاج",
            location = "کرمانشاه، جاده سنندج",
            address = "کرمانشاه، کیلومتر ۳ جاده سنندج، روبروی دهکده المپیک",
            suggestedEventType = "مراسم عروسی و جشن",
            description = "تالار پذیرایی روبروی دهکده المپیک کرمانشاه.",
            sourceLabel = "balad.ir"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_saeed",
            name = "تالار سعید",
            location = "کرمانشاه، جاده سنندج",
            address = "کرمانشاه، جاده سنندج، بعد از میدان آناهیتا، کوی دوم، جنب شهرک آزمایش",
            suggestedEventType = "مراسم عروسی و پذیرایی",
            description = "تالار پذیرایی در محدوده میدان آناهیتا کرمانشاه.",
            sourceLabel = "delgarm.com"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_arikeh",
            name = "تالار و رستوران اریکه",
            location = "کرمانشاه، بزرگراه کشوری",
            address = "کرمانشاه، بزرگراه کشوری",
            suggestedEventType = "مراسم و پذیرایی",
            description = "مجموعه تالار و رستوران واقع در بزرگراه کشوری کرمانشاه.",
            sourceLabel = "meidane.com"
        ),
        KermanshahVenueSuggestion(
            suggestionId = "ksh_dehkadeh_baran",
            name = "باغ و تالار عروسی دهکده باران",
            location = "کرمانشاه، بزرگراه اسلام‌آباد غرب",
            address = "کرمانشاه، بزرگراه کرمانشاه - اسلام‌آباد غرب (محدوده ماهیدشت)",
            suggestedEventType = "مراسم عروسی و باغ‌تالار",
            description = "باغ‌تالار برگزاری مراسم در مسیر کرمانشاه - ماهیدشت.",
            sourceLabel = "talarkadeh.com / meidane.com"
        )
    )

    fun normalizeForMatch(raw: String): String {
        return raw
            .lowercase()
            .replace('ي', 'ی')
            .replace('ى', 'ی')
            .replace('ك', 'ک')
            .replace('\u200c', ' ')
            .replace("باغ و تالار عروسی", "")
            .replace("باغ تالار", "")
            .replace("مجتمع فرهنگی هنری", "")
            .replace("تالار و رستوران", "")
            .replace("تالار پذیرایی", "")
            .replace("تالار", "")
            .replace("عمارت", "")
            .replace(Regex("[()\\-،,._\\s]+"), "")
            .trim()
    }

    /** Matches a public suggestion against already-registered backend halls to prevent duplicates. */
    fun findMatchingExistingHall(
        suggestion: KermanshahVenueSuggestion,
        existingHalls: List<MusicHall>
    ): MusicHall? {
        val targetNorm = normalizeForMatch(suggestion.name)
        val rawNorm = suggestion.name.lowercase()
            .replace('ي', 'ی').replace('ك', 'ک')
            .replace(Regex("[()\\-،,._\\s\\u200c]+"), "")
        val targetPhone = suggestion.phone.filter { it.isDigit() }
        return existingHalls.firstOrNull { hall ->
            val hallNorm = normalizeForMatch(hall.name)
            val hallRawNorm = hall.name.lowercase()
                .replace('ي', 'ی').replace('ك', 'ک')
                .replace(Regex("[()\\-،,._\\s\\u200c]+"), "")
            val hallPhone = hall.phone.filter { it.isDigit() }
            (targetNorm.length >= 3 && hallNorm == targetNorm) ||
                (rawNorm.length >= 4 && hallRawNorm == rawNorm) ||
                (targetPhone.length >= 8 && hallPhone.length >= 8 && hallPhone.endsWith(targetPhone.takeLast(8)))
        }
    }

    fun filterSuggestions(query: String): List<KermanshahVenueSuggestion> {
        val q = query.trim().lowercase().replace('ي', 'ی').replace('ك', 'ک')
        if (q.isBlank()) return verifiedPublicVenues
        return verifiedPublicVenues.filter { v ->
            val haystack = "${v.name} ${v.location} ${v.address} ${v.suggestedEventType} ${v.description}"
                .lowercase().replace('ي', 'ی').replace('ك', 'ک')
            haystack.contains(q)
        }
    }
}
