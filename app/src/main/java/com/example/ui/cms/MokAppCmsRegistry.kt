package com.example.ui.cms

import androidx.compose.runtime.Immutable
import com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL
import com.example.ui.cms.MokCmsTextRole.DESCRIPTION
import com.example.ui.cms.MokCmsTextRole.MENU_LABEL
import com.example.ui.cms.MokCmsTextRole.NOTIFICATION_TEXT
import com.example.ui.cms.MokCmsTextRole.PLACEHOLDER
import com.example.ui.cms.MokCmsTextRole.SUBTITLE
import com.example.ui.cms.MokCmsTextRole.TEXT
import com.example.ui.cms.MokCmsTextRole.TITLE

@Immutable
data class MokCmsCategory(
    val id: String,
    val titleFa: String,
    val subtitleFa: String
)

@Immutable
data class MokCmsTextEntry(
    val textKey: String,
    val componentId: String,
    val categoryId: String,
    val role: MokCmsTextRole,
    val titleFa: String,
    val descriptionFa: String,
    val defaultText: String,
    val multiline: Boolean = false
)

@Immutable
data class MokCmsVisibilityEntry(
    val componentId: String,
    val categoryId: String,
    val titleFa: String,
    val descriptionFa: String,
    val isProtected: Boolean = componentId in MokCmsConfig.PROTECTED_COMPONENT_IDS,
    val convertedFromDeleteIcon: Boolean = false,
    val conversionNoteFa: String = ""
)

object MokAppCmsRegistry {

    val categories: List<MokCmsCategory> = listOf(
        MokCmsCategory("chrome_nav", "منوها، نوار بالا و ناوبری", "عنوان برند، تب‌های پایین، منوی کشویی و پنجره آسانسور"),
        MokCmsCategory("welcome_auth", "خوش‌آمدگویی، ورود و ثبت‌نام", "اسپلش، صفحه خوش‌آمدگویی، ورود/ثبت‌نام، فیلدها و خطاها"),
        MokCmsCategory("home_lobby", "صفحه اصلی و بنرهای سراسری", "تیتراژ خانه، مسیرها، کارت‌های اصلی و بنرهای اطلاع‌رسانی"),
        MokCmsCategory("orgs_tracks", "تشکل‌ها، اطلس، انجلز و پای‌کارها", "مسیرهای ۵گانه، اتلس، گلدن انجلس، پویش اون با من و سفیران"),
        MokCmsCategory("spaces_music", "تالارها، کلوب‌ها، خانه‌های ساز و صوت", "سرای نوازندگان، کلوب‌ها، مکان‌های اجرا، اتاق‌های صوتی زنده و سکوها"),
        MokCmsCategory("events_programs", "برنامه‌ها، رویدادها، کارگاه‌ها و کلینیک", "رویدادهای ۶گانه، کرسی‌ها، استعدادیابی، کلینیک موسیقی و گروه‌نوازی"),
        MokCmsCategory("news_stores_barg", "اخبار، برگ‌ریزان، نمایشگاه موسیقی و تماس", "تیتر اخبار، آرشیو برگ‌ریزان، نمایشگاه موسیقی، درباره ما و تماس با ما"),
        MokCmsCategory("profile_membership", "پروفایل کاربری و عضویت هوشمند", "پروفایل، کارت عضویت، وضعیت حساب و فرم تکمیل اطلاعات"),
        MokCmsCategory("support_notifs", "پشتیبانی، تیکت و مرکز اعلان‌ها", "فرم پشتیبانی، ارسال تیکت، اعلان‌ها و پیام‌های راهنما"),
        MokCmsCategory("dialogs_alerts", "دیالوگ‌ها، خطاها و پیام‌های سیستم", "هشدار ورود مهمان، پیام‌های خالی بودن لیست، موفقیت و خطاها"),
        MokCmsCategory("admin_panel", "پنل مدیریت MOK و ابزارها", "عنوان داشبورد، کاشی‌های ابزار، بخش‌های مدیریتی و فرم ثبت‌نام")
    )

    private fun t(
        textKey: String,
        componentId: String,
        categoryId: String,
        role: MokCmsTextRole,
        titleFa: String,
        defaultText: String,
        descriptionFa: String = "",
        multiline: Boolean = false
    ) = MokCmsTextEntry(
        textKey = textKey,
        componentId = componentId,
        categoryId = categoryId,
        role = role,
        titleFa = titleFa,
        descriptionFa = descriptionFa.ifBlank { "$titleFa • نقش: ${role.titleFa}" },
        defaultText = defaultText,
        multiline = multiline
    )

    val textEntries: List<MokCmsTextEntry> = listOf(
        // 1. chrome_nav
        t("chrome.topbar.brand_title", "chrome_top_bar", "chrome_nav", TITLE, "عنوان نوار بالای برنامه", "MOK • بیت‌مو", "تیتر اصلی برند در TopAppBar"),
        t("chrome.topbar.brand_subtitle", "chrome_top_bar", "chrome_nav", SUBTITLE, "زیرعنوان نوار بالا", "پلتفرم جامع موسیقی ایران", "زیرعنوان برند در TopAppBar"),
        t("chrome.nav.home", "nav_tab_home", "chrome_nav", MENU_LABEL, "تب پایین: خانه", "خانه"),
        t("chrome.nav.orgs", "nav_tab_orgs", "chrome_nav", MENU_LABEL, "تب پایین: تشکل‌ها", "تشکل‌ها"),
        t("chrome.nav.paykarha", "nav_tab_paykarha", "chrome_nav", MENU_LABEL, "تب پایین: پای‌کارها", "پای‌کارها"),
        t("chrome.nav.performances", "nav_tab_performances", "chrome_nav", MENU_LABEL, "تب پایین: اجراها", "اجراها"),
        t("chrome.nav.programs", "nav_tab_programs", "chrome_nav", MENU_LABEL, "تب پایین: برنامه‌ها", "برنامه‌ها"),
        t("chrome.nav.profile", "nav_tab_profile", "chrome_nav", MENU_LABEL, "تب پایین: پروفایل", "پروفایل"),
        t("chrome.drawer.header_title", "chrome_drawer_header", "chrome_nav", TITLE, "عنوان هدر منوی کشویی", "MOK • بیت‌مو"),
        t("chrome.drawer.header_subtitle", "chrome_drawer_header", "chrome_nav", SUBTITLE, "زیرعنوان هدر منوی کشویی", "پلتفرم جامع تشکل‌ها، برنامه‌ها، اجراها و آثار موسیقی"),
        t("chrome.drawer.item_news", "drawer_item_news", "chrome_nav", MENU_LABEL, "گزینه منو: اخبار و اطلاعیه‌ها", "اخبار و اطلاعیه‌ها"),
        t("chrome.drawer.item_stores", "drawer_item_stores", "chrome_nav", MENU_LABEL, "گزینه منو: نمایشگاه موسیقی", "نمایشگاه موسیقی"),
        t("chrome.drawer.item_arc_music", "drawer_item_arc_music", "chrome_nav", MENU_LABEL, "گزینه منو: آرک موزیک", "آرک موزیک"),
        t("chrome.drawer.item_btmo_about", "drawer_item_btmo_about", "chrome_nav", MENU_LABEL, "گزینه منو: آشنایی با BTMO", "آشنایی با BTMO"),
        t("chrome.drawer.item_about", "drawer_item_about", "chrome_nav", MENU_LABEL, "گزینه منو: درباره MOK", "درباره MOK و پیوندها"),
        t("chrome.drawer.item_contact", "drawer_item_contact", "chrome_nav", MENU_LABEL, "گزینه منو: تماس با ما", "تماس با ما"),
        t("chrome.drawer.item_support", "drawer_item_support", "chrome_nav", MENU_LABEL, "گزینه منو: پشتیبانی", "پشتیبانی"),
        t("chrome.drawer.item_admin", "drawer_item_admin", "chrome_nav", MENU_LABEL, "گزینه منو: پنل مدیریت", "پنل مدیریت MOK"),
        t("chrome.drawer.item_login", "drawer_item_auth", "chrome_nav", BUTTON_LABEL, "دکمه منو: ورود / ثبت‌نام", "ورود / ثبت‌نام"),
        t("chrome.drawer.item_logout", "drawer_item_auth", "chrome_nav", BUTTON_LABEL, "دکمه منو: خروج از حساب", "خروج از حساب"),
        t("chrome.elevator.title", "chrome_elevator_sheet", "chrome_nav", TITLE, "عنوان پنجره آسانسور MOK", "آسانسور دسترسی سریع MOK"),
        t("chrome.elevator.subtitle", "chrome_elevator_sheet", "chrome_nav", SUBTITLE, "توضیح پنجره آسانسور", "طبقات رسمی و دسترسی سریع به بخش‌های MOK"),
        t("chrome.support_fab.label", "chrome_support_fab", "chrome_nav", BUTTON_LABEL, "توضیح دکمه شناور پشتیبانی", "پشتیبانی"),

        // 2. welcome_auth
        t("welcome.hero.title", "screen_welcome", "welcome_auth", TITLE, "عنوان صفحه خوش‌آمدگویی", "به تشکلهای موسیقی کرمانشاه خوش آمدید"),
        t("welcome.hero.subtitle", "screen_welcome", "welcome_auth", SUBTITLE, "زیرعنوان صفحه خوش‌آمدگویی", "پلتفرم جامع موسیقی، آموزش و اجرای زنده ایران"),
        t("welcome.hero.desc", "screen_welcome", "welcome_auth", DESCRIPTION, "توضیحات صفحه خوش‌آمدگویی", "به جامعه موسیقی کرمانشاه (MOK) خوش آمدید؛ می‌توانید آزادانه بخش‌ها را مشاهده کنید یا برای دسترسی به امکانات تخصصی وارد حساب کاربری خود شوید.", multiline = true),
        t("welcome.btn.enter", "btn_welcome_enter", "welcome_auth", BUTTON_LABEL, "دکمه ورود به لابی", "ورود آزاد و مشاهده بدون ثبت‌نام"),
        t("welcome.btn.auth", "btn_welcome_auth", "welcome_auth", BUTTON_LABEL, "دکمه ثبت‌نام خوش‌آمدگویی", "ثبت‌نام"),
        t("welcome.skip.checkbox", "screen_welcome", "welcome_auth", TEXT, "متن عدم نمایش مجدد خوش‌آمدگویی", "در ورودهای بعدی مستقیماً وارد صفحه خانه شو"),
        t("auth.hero.title", "screen_auth", "welcome_auth", TITLE, "عنوان صفحه ورود و ثبت‌نام", "درگاه ورود و عضویت MOK"),
        t("auth.hero.subtitle", "screen_auth", "welcome_auth", SUBTITLE, "زیرعنوان صفحه ورود", "ورود کاربران و سفیران با شماره موبایل و رمز عبور و ورود مدیران از مسیر اختصاصی مدیریت انجام می‌شود."),
        t("auth.tab.login", "auth_mode_tabs", "welcome_auth", MENU_LABEL, "تب ورود در صفحه احراز هویت", "ورود کاربر"),
        t("auth.tab.register", "auth_mode_tabs", "welcome_auth", MENU_LABEL, "تب ثبت‌نام در صفحه احراز هویت", "ثبت‌نام عضو جدید"),
        t("auth.field.phone_label", "auth_phone_input", "welcome_auth", TEXT, "عنوان فیلد شماره همراه", "شماره تلفن همراه (۰۹...)"),
        t("auth.field.phone_placeholder", "auth_phone_input", "welcome_auth", PLACEHOLDER, "راهنمای فیلد شماره همراه", "مثلاً 09123456789"),
        t("auth.field.password_label", "auth_password_input", "welcome_auth", TEXT, "عنوان فیلد رمز عبور", "رمز عبور"),
        t("auth.field.password_placeholder", "auth_password_input", "welcome_auth", PLACEHOLDER, "راهنمای فیلد رمز عبور", "حداقل ۸ کاراکتر"),
        t("auth.btn.submit_login", "btn_login_submit", "welcome_auth", BUTTON_LABEL, "دکمه ورود نهایی", "ورود با شماره موبایل"),
        t("auth.btn.submit_register", "btn_login_submit", "welcome_auth", BUTTON_LABEL, "دکمه ثبت‌نام نهایی", "ثبت‌نام و ورود کاربر"),
        t("auth.btn.forgot_password", "btn_forgot_password", "welcome_auth", BUTTON_LABEL, "دکمه فراموشی رمز عبور", "بازیابی حساب / فراموشی رمز (بدون پیامک)"),
        t("auth.btn.guest_back", "btn_guest_continue", "welcome_auth", BUTTON_LABEL, "دکمه ادامه به عنوان مهمان", "ورود آزاد (مشاهده عمومی بدون ثبت‌نام)"),
        t("auth.error.invalid_phone", "auth_error_banner", "welcome_auth", NOTIFICATION_TEXT, "پیام خطای شماره نامعتبر", "لطفاً شماره موبایل معتبر ۱۱ رقمی (با ۰۹) وارد کنید."),
        t("auth.error.invalid_credentials", "auth_error_banner", "welcome_auth", NOTIFICATION_TEXT, "پیام خطای ورود", "نام کاربری/شماره یا رمز عبور نادرست است."),

        // 3. home_lobby
        t("home.hero.title", "home_hero_card", "home_lobby", TITLE, "عنوان کارت باشگاه‌ها در خانه", "باشگاه‌ها"),
        t("home.hero.subtitle", "home_hero_card", "home_lobby", SUBTITLE, "زیرعنوان لابی صفحه اصلی", "تشکل‌ها، گروه‌نوازی، اجراها، آموزش و فعالیت‌های موسیقی استان کرمانشاه"),
        t("home.hero.desc", "home_hero_card", "home_lobby", DESCRIPTION, "توضیح کارت باشگاه‌ها در خانه", "به تولیدات موسیقی کرمانشاه گوش بسپارید.", multiline = true),
        t("home.active_ensembles.title", "home_active_ensembles_card", "home_lobby", TITLE, "عنوان کارت گروه‌نوازی‌های فعال در خانه", "گروه‌نوازی‌های فعال"),
        t("home.active_ensembles.desc", "home_active_ensembles_card", "home_lobby", DESCRIPTION, "توضیح کارت گروه‌نوازی‌های فعال در خانه", "دسترسی سریع به گروه‌نوازی‌ها و ارکسترهای فعال MOK", multiline = true),
        t("home.btn.smart_membership", "home_smart_membership_btn", "home_lobby", BUTTON_LABEL, "دکمه عضویت هوشمند در خانه", "عضویت هوشمند و انتخاب مسیر"),
        t("home.section.quick_access_title", "home_quick_access_grid", "home_lobby", TITLE, "عنوان بخش دسترسی سریع خانه", "دسترسی سریع بخش‌های MOK"),
        t("home.section.events_title", "home_events_section", "home_lobby", TITLE, "عنوان بخش رویدادهای خانه", "رویدادها و مهلت‌های پیش‌رو"),
        t("home.section.artists_title", "home_artists_section", "home_lobby", TITLE, "عنوان بخش هنرمندان برگزیده", "هنرمندان و مدرسان MOK"),
        t("home.banner.default_cta", "internal_banner_strip", "home_lobby", BUTTON_LABEL, "متن دکمه پیش‌فرض بنرهای داخلی", "مشاهده و اقدام"),

        // 4. orgs_tracks
        t("orgs.hub.title", "orgs_hub_header", "orgs_tracks", TITLE, "عنوان صفحه تشکل‌ها", "تشکل مناسب خود را انتخاب کنید"),
        t("orgs.hub.subtitle", "orgs_hub_header", "orgs_tracks", SUBTITLE, "زیرعنوان صفحه تشکل‌ها", "می‌توانید هم‌زمان در چند تشکل یا مسیر مختلف عضو شوید."),
        t("orgs.hub.desc", "orgs_hub_header", "orgs_tracks", DESCRIPTION, "توضیح صفحه تشکل‌ها", "با انتخاب هر تشکل می‌توانید اطلاعات عضویت، فرم‌ها و بخش‌های اختصاصی اتلس و انجلز را مشاهده کنید.", multiline = true),
        t("orgs.atlas.btn_add", "org_atlas_section", "orgs_tracks", BUTTON_LABEL, "دکمه افزودن کارت در اتلس", "افزودن کارت در اتلس"),
        t("orgs.atlas.empty_state", "org_atlas_section", "orgs_tracks", TEXT, "پیام خالی بودن بخش اتلس", "هنوز عضوی در بخش اتلس این تشکل ثبت نشده است."),
        t("orgs.angels.btn_add", "org_angels_section", "orgs_tracks", BUTTON_LABEL, "دکمه افزودن کارت در انجلز", "افزودن کارت در انجلز"),
        t("orgs.angels.empty_state", "org_angels_section", "orgs_tracks", TEXT, "پیام خالی بودن بخش انجلز", "هنوز عضوی در بخش انجلز این تشکل ثبت نشده است."),
        t("paykarha.hub.title", "paykarha_hub_header", "orgs_tracks", TITLE, "عنوان صفحه پای‌کارها", "پای‌کارها، سفیران، اطلس و Golden Angels"),
        t("paykarha.hub.subtitle", "paykarha_hub_header", "orgs_tracks", SUBTITLE, "زیرعنوان صفحه پای‌کارها", "شبکه کنشگری موسیقی، پویش‌های اجتماعی و طرح‌های پیشنهادی"),
        t("oun_ba_man.hero.title", "oun_ba_man_hero_card", "orgs_tracks", TITLE, "عنوان پویش اون با من", "پویش سراسری «اون با من»"),
        t("oun_ba_man.hero.subtitle", "oun_ba_man_hero_card", "orgs_tracks", SUBTITLE, "زیرعنوان پویش اون با من", "هم‌افزایی تجهیزات، ابزارآلات و حمایت هنری میان اعضای MOK"),

        // 5. spaces_music
        t("perf.hub.title", "performances_hub_header", "spaces_music", TITLE, "عنوان بخش اجراها و تالارها", "اجراها، تالارها، کلوب‌ها و خانه‌های ساز"),
        t("perf.hub.subtitle", "performances_hub_header", "spaces_music", SUBTITLE, "زیرعنوان بخش اجراها", "پلاتفرم اجراهای زنده، سکوهای تخصصی و تعامل میان نوازندگان"),
        t("perf.tab.halls", "performances_tabs", "spaces_music", MENU_LABEL, "تب تالارهای اجرا", "تالارها"),
        t("perf.tab.clubs", "performances_tabs", "spaces_music", MENU_LABEL, "تب کلوب‌ها", "کلوب‌ها"),
        t("perf.tab.houses", "performances_tabs", "spaces_music", MENU_LABEL, "تب خانه‌های ساز", "خانه‌های ساز"),
        t("perf.club.join_btn", "club_membership_form_btn", "spaces_music", BUTTON_LABEL, "دکمه ثبت عضویت باشگاه تخصصی", "ثبت فرم عضویت باشگاه تخصصی"),
        t("perf.halls.empty_title", "performances_halls_empty", "spaces_music", TITLE, "عنوان خالی بودن تالارها", "تالار اجرای فعالی برای نمایش عمومی وجود ندارد"),
        t("perf.houses.empty_title", "performances_houses_empty", "spaces_music", TITLE, "عنوان خالی بودن خانه‌های ساز", "خانه‌ای ثبت نشده است"),
        t("perf.houses.empty_subtitle", "performances_houses_empty", "spaces_music", SUBTITLE, "توضیح خالی بودن خانه‌های ساز", "خانه‌های تخصصی سازها پس از فعال‌سازی توسط مدیریت در این بخش نمایش داده می‌شوند."),
        t("saraye.hub.title", "saraye_hub_header", "spaces_music", TITLE, "عنوان سرای نوازندگان", "سرای نوازندگان و خانه‌های تخصصی ساز"),
        t("saraye.btn.enter_internal", "house_card_actions", "spaces_music", BUTTON_LABEL, "دکمه ورود به فضای داخلی خانه ساز", "فضای داخلی"),
        t("saraye.btn.house_page", "house_card_actions", "spaces_music", BUTTON_LABEL, "دکمه صفحه خانه ساز", "صفحه خانه ساز"),
        t("clubs.hub.title", "clubs_hub_header", "spaces_music", TITLE, "عنوان باشگاه‌ها و کلوب‌ها", "باشگاه‌ها و کلوب‌های سبک‌های موسیقی"),
        t("audio.rooms.title", "audio_rooms_header", "spaces_music", TITLE, "عنوان اتاق‌های صوتی زنده", "اتاق‌های صوتی و هم‌نوازی زنده MOK"),

        // 6. events_programs
        t("programs.hub.title", "programs_hub_header", "events_programs", TITLE, "عنوان صفحه برنامه‌ها و رویدادها", "برنامه‌ها، کارگاه‌ها و رویدادهای MOK"),
        t("programs.hub.subtitle", "programs_hub_header", "events_programs", SUBTITLE, "زیرعنوان صفحه برنامه‌ها", "رویدادهای ۶گانه، کلینیک موسیقی، کرسی‌های آزاداندیشی و استعدادیابی"),
        t("clinic.hero.title", "music_clinic_header", "events_programs", TITLE, "عنوان کلینیک موسیقی", "کلینیک تخصصی موسیقی MOK"),
        t("clinic.hero.subtitle", "music_clinic_header", "events_programs", SUBTITLE, "زیرعنوان کلینیک موسیقی", "تحلیل آسیب‌شناسی نوازندگی، تکنیک و مشاوره فردی"),
        t("clinic.btn.submit", "music_clinic_submit_btn", "events_programs", BUTTON_LABEL, "دکمه ثبت درخواست کلینیک", "ثبت درخواست مشاوره در کلینیک"),
        t("band.hero.title", "band_matching_header", "events_programs", TITLE, "عنوان گروه‌نوازی و هم‌نوازی", "گروه‌نوازی و تشکیل بند موسیقی"),
        t("talent.hero.title", "talent_hero_card", "events_programs", TITLE, "عنوان استعدادیابی موسیقی", "استعدادیابی و کشف چهره‌های نو"),
        t("campaigns.hero.title", "campaigns_hub_header", "events_programs", TITLE, "عنوان صفحه پویش‌ها", "پویش‌ها و فراخوان‌های موسیقی"),
        t("active_ensembles.30d.title", "active_ensembles_30d_card", "events_programs", TITLE, "عنوان کارت عضویت ۳۰ روزه گروه‌نوازی", "عضویت و تمدید گروه‌نوازی ۳۰ روزه"),
        t("active_ensembles.30d.subtitle", "active_ensembles_30d_card", "events_programs", SUBTITLE, "توضیح کارت عضویت ۳۰ روزه گروه‌نوازی", "ثبت درخواست عضویت جدید یا تمدید ۳۰ روزه گروه‌نوازی و ارکسترهای فعال MOK"),

        // 5 Core Events dynamic banners, subtitles, accordion labels & descriptions
        t("event.FREE_THINKING_CHAIRS.headline", "event_free_thinking_chairs", "events_programs", TITLE, "عنوان بنر کرسی‌های آزاداندیشی", "کرسی‌های آزاداندیشی"),
        t("event.FREE_THINKING_CHAIRS.subtitle", "event_free_thinking_chairs", "events_programs", SUBTITLE, "زیرعنوان کرسی‌های آزاداندیشی", "گفتگو، مناظره و پژوهش موسیقی"),
        t("event.FREE_THINKING_CHAIRS.accordion_title", "event_free_thinking_chairs", "events_programs", BUTTON_LABEL, "عنوان کادر جمع‌شونده کرسی‌های آزاداندیشی", "درباره این رویداد • توضیحات بیشتر"),
        t("event.FREE_THINKING_CHAIRS.description", "event_free_thinking_chairs", "events_programs", DESCRIPTION, "توضیحات کامل کرسی‌های آزاداندیشی", "نشست‌های تخصصی نقد، بررسی و گفتگوی آزاد درباره چالش‌ها و چشم‌اندازهای موسیقی.", multiline = true),

        t("event.OUN_BA_MAN.headline", "event_oun_ba_man", "events_programs", TITLE, "عنوان بنر پویش اون با من", "پویش اون با من"),
        t("event.OUN_BA_MAN.subtitle", "event_oun_ba_man", "events_programs", SUBTITLE, "زیرعنوان پویش اون با من", "هم‌افزایی و مشارکت جامعه موسیقی"),
        t("event.OUN_BA_MAN.accordion_title", "event_oun_ba_man", "events_programs", BUTTON_LABEL, "عنوان کادر جمع‌شونده پویش اون با من", "درباره این رویداد • توضیحات بیشتر"),
        t("event.OUN_BA_MAN.description", "event_oun_ba_man", "events_programs", DESCRIPTION, "توضیحات کامل پویش آن با من", "ثبت نیازمندی‌ها و کاستی‌های موسیقی شهر و هم‌افزایی جامعه موسیقی کرمانشاه.", multiline = true),

        t("event.NO_WINNER_CONTEST.headline", "event_no_winner_contest", "events_programs", TITLE, "عنوان بنر مسابقه بی‌برنده", "مسابقه بی‌برنده"),
        t("event.NO_WINNER_CONTEST.subtitle", "event_no_winner_contest", "events_programs", SUBTITLE, "زیرعنوان مسابقه بی‌برنده", "رقابت سازنده برای رشد هنری"),
        t("event.NO_WINNER_CONTEST.accordion_title", "event_no_winner_contest", "events_programs", BUTTON_LABEL, "عنوان کادر جمع‌شونده مسابقه بی‌برنده", "درباره این رویداد • توضیحات بیشتر"),
        t("event.NO_WINNER_CONTEST.description", "event_no_winner_contest", "events_programs", DESCRIPTION, "توضیحات کامل مسابقه بی‌برنده", "رویداد اجرای زنده با محوریت تجربه، بازخورد حرفه‌ای و یادگیری جمعی.", multiline = true),

        t("event.PANJEREH.headline", "event_panjereh", "events_programs", TITLE, "عنوان بنر رویداد پنجره", "رویداد پنجره"),
        t("event.PANJEREH.subtitle", "event_panjereh", "events_programs", SUBTITLE, "زیرعنوان رویداد پنجره", "صحنه باز برای استعدادهای تازه"),
        t("event.PANJEREH.accordion_title", "event_panjereh", "events_programs", BUTTON_LABEL, "عنوان کادر جمع‌شونده رویداد پنجره", "درباره این رویداد • توضیحات بیشتر"),
        t("event.PANJEREH.description", "event_panjereh", "events_programs", DESCRIPTION, "توضیحات کامل رویداد پنجره", "فضایی حرفه‌ای برای دیده شدن اجراها، ثبت درخواست اجراکنندگان و آرشیو ویدئوها.", multiline = true),

        t("event.MUSIC_NIGHTS.headline", "event_music_nights", "events_programs", TITLE, "عنوان بنر شب‌های موسیقی کرمانشاه", "شب‌های موسیقی کرمانشاه"),
        t("event.MUSIC_NIGHTS.subtitle", "event_music_nights", "events_programs", SUBTITLE, "زیرعنوان شب‌های موسیقی کرمانشاه", "شب‌های اجرای زنده و هم‌نوازی"),
        t("event.MUSIC_NIGHTS.accordion_title", "event_music_nights", "events_programs", BUTTON_LABEL, "عنوان کادر جمع‌شونده شب‌های موسیقی", "درباره این رویداد • توضیحات بیشتر"),
        t("event.MUSIC_NIGHTS.description", "event_music_nights", "events_programs", DESCRIPTION, "توضیحات کامل شب‌های موسیقی کرمانشاه", "شب‌های اجرای زنده با حضور هنرمندان و گروه‌های منتخب استان کرمانشاه.", multiline = true),

        // Free-Thinking Chairs («کرسی‌های آزاداندیشی»)
        t("chairs.hero.badge", "chairs_hero_card", "events_programs", NOTIFICATION_TEXT, "برچسب بالای صفحه کرسی‌های آزاداندیشی", "گفتگو و هم‌اندیشی جامعه موسیقی"),
        t("chairs.hero.title", "chairs_hero_card", "events_programs", TITLE, "عنوان اصلی صفحه کرسی‌های آزاداندیشی", "کرسی‌های آزاداندیشی موسیقی کرمانشاه"),
        t("chairs.hero.desc", "chairs_hero_card", "events_programs", DESCRIPTION, "توضیحات معرفی کرسی‌های آزاداندیشی", "موضوعات هر کرسی توسط تیم مدیریت MOK تعیین و نمایش داده می‌شود. پس از انتشار موضوع، می‌توانید در نظرسنجی شرکت کرده و به‌عنوان شرکت‌کننده (تماشاگر) یا سخنران ثبت‌نام کنید.", multiline = true),
        t("chairs.hero.cta_btn", "chairs_propose_topic_btn", "events_programs", BUTTON_LABEL, "متن دکمه پیشنهاد موضوع جدید", "پیشنهاد موضوع جدید برای کرسی"),
        t("chairs.empty.title", "chairs_empty_state", "events_programs", TITLE, "عنوان حالت خالی کرسی‌های آزاداندیشی", "موضوعات کرسی‌های آزاداندیشی توسط تیم مدیریت MOK تعیین و نمایش داده می‌شوند؛ در حال حاضر موضوعی بارگذاری نشده است.", multiline = true),
        t("chairs.empty.desc", "chairs_empty_state", "events_programs", DESCRIPTION, "توضیح حالت خالی کرسی‌های آزاداندیشی", "به‌محض ثبت موضوع از سوی مدیریت MOK، امکان نظرسنجی و ثبت‌نام در این بخش فعال خواهد شد.", multiline = true),

        // 7. news_stores_barg
        t("news.hub.title", "news_hub_header", "news_stores_barg", TITLE, "عنوان صفحه اخبار و اطلاعیه‌ها", "اخبار جامعه موسیقی کرمانشاه"),
        t("news.hub.subtitle", "news_hub_header", "news_stores_barg", SUBTITLE, "زیرعنوان صفحه اخبار", "تازه‌ترین اطلاعیه‌ها، فراخوان‌های اجرا، رویدادهای آموزشی، گزارش‌های تصویری و ویدئوهای تشکل‌های موسیقی."),
        t("news.search.placeholder", "news_search_bar", "news_stores_barg", PLACEHOLDER, "متن راهنمای جستجو در اخبار", "جستجو در عنوان یا متن اخبار..."),
        t("barg.hub.title", "barg_rizan_header", "news_stores_barg", TITLE, "عنوان صفحه برگ‌ریزان", "آرشیو هنری و پاییز برگ‌ریزان"),
        t("barg.hub.subtitle", "barg_rizan_header", "news_stores_barg", SUBTITLE, "زیرعنوان صفحه برگ‌ریزان", "مجموعه آثار منتخب تصویری، صوتی و یادداشت‌های هنرمندان"),
        t("stores.hub.title", "stores_hub_header", "news_stores_barg", TITLE, "عنوان نمایشگاه موسیقی", "نمایشگاه موسیقی"),
        t("arc.hub.title", "arc_hub_header", "news_stores_barg", TITLE, "عنوان آرک موزیک", "آرک موزیک • مرجع تخصصی و استانداردسازی"),
        t("btmo.about.title", "btmo_about_header", "news_stores_barg", TITLE, "عنوان صفحه آشنایی با BTMO", "آشنایی کامل با بنیاد و شبکه BTMO / MOK"),
        t("about.hub.title", "about_us_header", "news_stores_barg", TITLE, "عنوان صفحه درباره MOK", "درباره پلتفرم MOK و پیوندهای رسمی"),
        t("contact.hub.title", "contact_us_header", "news_stores_barg", TITLE, "عنوان صفحه تماس با ما", "تماس با تیم پشتیبانی و روابط عمومی MOK"),

        // 8. profile_membership
        t("profile.header.title", "profile_header_card", "profile_membership", TITLE, "عنوان کارت پروفایل کاربری", "پروفایل کاربری و کارت عضویت MOK"),
        t("profile.header.subtitle", "profile_header_card", "profile_membership", SUBTITLE, "زیرعنوان کارت پروفایل", "مدیریت مشخصات، گالری تصاویر، عضویت‌های فعال و تنظیمات امنیتی"),
        t("profile.btn.smart_wizard", "profile_smart_wizard_btn", "profile_membership", BUTTON_LABEL, "دکمه مسیر عضویت هوشمند", "تکمیل یا ویرایش مسیر عضویت هوشمند"),
        t("profile.btn.edit_identity", "profile_edit_identity_btn", "profile_membership", BUTTON_LABEL, "دکمه تکمیل مشخصات هویتی", "تکمیل مشخصات هویتی"),
        t("profile.btn.logout", "profile_logout_btn", "profile_membership", BUTTON_LABEL, "دکمه خروج در پروفایل", "خروج از حساب کاربری"),
        t("onboarding.header.title", "smart_onboarding_header", "profile_membership", TITLE, "عنوان عضویت هوشمند ۴ مرحله‌ای", "مسیر عضویت هوشمند MOK"),
        t("onboarding.btn.submit", "smart_onboarding_submit_btn", "profile_membership", BUTTON_LABEL, "دکمه ثبت نهایی عضویت هوشمند", "ثبت نهایی درخواست عضویت"),

        // 9. support_notifs
        t("support.hub.title", "support_hub_header", "support_notifs", TITLE, "عنوان بخش پشتیبانی و تیکت‌ها", "تیکت‌های پشتیبانی من"),
        t("support.hub.subtitle", "support_hub_header", "support_notifs", SUBTITLE, "زیرعنوان بخش پشتیبانی", "ارسال پیام، پیوست صوتی و پیگیری وضعیت تیکت‌های ثبت‌شده"),
        t("support.btn.new_ticket", "support_new_ticket_btn", "support_notifs", BUTTON_LABEL, "دکمه ثبت تیکت جدید", "تیکت جدید"),
        t("support.dialog.title", "dialog_support_help", "support_notifs", TITLE, "عنوان پنجره راهنمای پشتیبانی", "پشتیبانی و راهنمایی MOK"),
        t("notifs.hub.title", "notifications_hub_header", "support_notifs", TITLE, "عنوان مرکز اعلان‌ها", "مرکز اعلان‌ها و اطلاعیه‌های MOK"),
        t("notifs.empty.text", "notifications_empty_card", "support_notifs", TEXT, "پیام خالی بودن مرکز اعلان‌ها", "اعلان جدیدی در این بخش ثبت نشده است."),

        // 10. dialogs_alerts
        t("dialog.guest.title", "dialog_guest_auth_prompt", "dialogs_alerts", TITLE, "عنوان پنجره محدودیت مهمان", "نیاز به حساب کاربری"),
        t("dialog.guest.body", "dialog_guest_auth_prompt", "dialogs_alerts", DESCRIPTION, "متن توضیح پنجره ورود مهمان", "برای استفاده از این امکان، لطفاً حساب کاربری خود را ایجاد کنید.", multiline = true),
        t("dialog.guest.btn_login", "dialog_guest_auth_prompt", "dialogs_alerts", BUTTON_LABEL, "دکمه ثبت‌نام در پنجره مهمان", "ثبت‌نام و عضویت"),
        t("dialog.delete_confirm.title", "dialog_admin_delete_confirm", "dialogs_alerts", TITLE, "عنوان دیالوگ تأیید حذف", "تأیید حذف"),
        t("dialog.delete_confirm.btn_cancel", "dialog_admin_delete_confirm", "dialogs_alerts", BUTTON_LABEL, "دکمه انصراف در دیالوگ حذف", "انصراف"),
        t("search.placeholder.global", "global_search_bar", "dialogs_alerts", PLACEHOLDER, "متن راهنمای جستجوی سراسری", "جستجو در تشکل‌ها، هنرمندان، رویدادها، کلوب‌ها و اخبار..."),

        // 11. admin_panel
        t("admin.header.title", "screen_admin_dashboard", "admin_panel", TITLE, "عنوان هدر پنل مدیریت", "پنل مدیریت MOK"),
        t("admin.menu.section_title", "admin_menu_grid", "admin_panel", TITLE, "تیتر منوی اصلی پنل مدیریت", "منوی اصلی پنل مدیریت"),
        t("admin.tools.btn_center", "screen_admin_dashboard", "admin_panel", BUTTON_LABEL, "دکمه هدر ابزارهای مدیریت", "ابزارهای مدیریت"),
        t("admin.back_to_grid.label", "screen_admin_dashboard", "admin_panel", BUTTON_LABEL, "دکمه بازگشت به منوی مدیریت", "بازگشت به منوی مدیریت"),
        t("admin.tile.cms_text_visibility", "admin_tile_CMS_TEXT_VISIBILITY", "admin_panel", MENU_LABEL, "کاشی ابزار ویرایش متن‌ها و چشم", "ویرایش متن‌ها و نمایش اجزا"),
        t("admin.tile.card_color_theme", "admin_tile_CARD_COLOR_THEME", "admin_panel", MENU_LABEL, "کاشی ابزار مدیریت رنگ", "رنگ کادرها و پالت‌ها"),
        t("admin.tile.security_users", "admin_tile_SECURITY_USERS", "admin_panel", MENU_LABEL, "کاشی امنیت و مدیران", "امنیت و مدیران"),
        t("admin.reg_form.title", "admin_reg_form_editor", "admin_panel", TITLE, "عنوان بخش فیلدهای فرم ثبت‌نام", "فیلدهای پویای فرم ثبت‌نام ۳ مرحله‌ای"),

        // 12. canonical_global_keys
        t("home.header.title", "home_hero_card", "home_lobby", TITLE, "عنوان هدر صفحه اصلی", "مرکز هنر و موسیقی MOK"),
        t("home.header.description", "home_hero_card", "home_lobby", DESCRIPTION, "توضیح هدر صفحه اصلی", "پلتفرم جامع موسیقی، تشکل‌ها، رویدادها و تالارهای زنده", multiline = true),
        t("organizations.citizens.title", "org_card_org_citizens", "orgs_tracks", TITLE, "عنوان تشکل شهروندی", "تشکل شهروندان"),
        t("organizations.citizens.description", "org_card_org_citizens", "orgs_tracks", DESCRIPTION, "توضیح تشکل شهروندی", "فضای مشارکت شهروندی، برنامه‌های عمومی و تعامل فرهنگی", multiline = true),
        t("events.section.title", "events_hub_header", "events_programs", TITLE, "عنوان بخش رویدادها", "رویدادها و برنامه‌های MOK"),
        t("media.catalog.description", "barg_rizan_header", "spaces_music", DESCRIPTION, "توضیح بخش رسانه و کاتالوگ", "آرشیو ویدیویی، صوتی و آلبوم‌های تصویری منتخب MOK", multiline = true),
        t("halls.section.title", "venue_hall_list", "spaces_music", TITLE, "عنوان تالارها و پخش زنده", "تالارها و پخش زنده"),
        t("notable.section.title", "notable_members_header", "events_programs", TITLE, "عنوان بخش برگزیدگان", "برگزیدگان و چهره‌های شاخص"),
        t("membership.section.title", "profile_header_card", "profile_membership", TITLE, "عنوان بخش عضویت و اشتراک", "عضویت و اشتراک‌های MOK"),
        t("forms.section.title", "forms_hub_header", "dialogs_alerts", TITLE, "عنوان بخش فرم‌ها و درخواست‌ها", "فرم‌ها و درخواست‌های رسمی")
    )

    val visibilityEntries: List<MokCmsVisibilityEntry> = listOf(
        // Core Protected System Components (NEVER hideable)
        MokCmsVisibilityEntry("screen_admin_dashboard", "admin_panel", "صفحه اصلی پنل مدیریت", "دسترسی ریشه به مرکز مدیریت MOK", isProtected = true),
        MokCmsVisibilityEntry("screen_auth", "welcome_auth", "صفحه ورود و ثبت‌نام", "دروازه اصلی احراز هویت کاربران و مدیران", isProtected = true),
        MokCmsVisibilityEntry("screen_force_change_password", "welcome_auth", "صفحه تغییر اجباری رمز مدیر", "لایه امنیتی تعویض رمز اولیه", isProtected = true),
        MokCmsVisibilityEntry("chrome_top_bar", "chrome_nav", "نوار بالای برنامه (TopAppBar)", "ناوبری اصلی و دکمه منو", isProtected = true),
        MokCmsVisibilityEntry("admin_tile_CMS_TEXT_VISIBILITY", "admin_panel", "کاشی مدیریت متن‌ها و نمایش اجزا", "ابزار بازگردانی متن‌ها و چشم نمایش", isProtected = true),
        MokCmsVisibilityEntry("admin_tile_SECURITY_USERS", "admin_panel", "کاشی امنیت و مدیران", "دسترسی امنیتی Owner و مدیریت حساب مدیران", isProtected = true),
        MokCmsVisibilityEntry("admin_tile_CARD_COLOR_THEME", "admin_panel", "کاشی رنگ کادرها و پالت‌ها", "تنظیمات رنگ‌بندی سیستم MOK", isProtected = true),
        MokCmsVisibilityEntry("btn_login_submit", "welcome_auth", "دکمه ورود به حساب", "دکمه اصلی ارسال فرم احراز هویت", isProtected = true),

        // Converted Delete -> Eye/Eye-Off Structural Controls
        MokCmsVisibilityEntry("org_card_org_students", "orgs_tracks", "کارت تشکل دانش‌آموزی (مدارس)", "کارت تشکل ساختار پایه در بخش تشکل‌ها", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل سطل زباله به کنترل چشم در تشکل‌ها و تب BTMO"),
        MokCmsVisibilityEntry("org_card_org_university", "orgs_tracks", "کارت تشکل دانشجویی (دانشگاه)", "کارت تشکل ساختار پایه در بخش تشکل‌ها", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل سطل زباله به کنترل چشم در تشکل‌ها و تب BTMO"),
        MokCmsVisibilityEntry("org_card_org_free", "orgs_tracks", "کارت کانون آزاد موسیقی", "کارت تشکل ساختار پایه در بخش تشکل‌ها", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل سطل زباله به کنترل چشم در تشکل‌ها و تب BTMO"),
        MokCmsVisibilityEntry("org_card_org_citizens", "orgs_tracks", "کارت تشکل شهروندی", "کارت تشکل ساختار پایه در بخش تشکل‌ها", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل سطل زباله به کنترل چشم در تشکل‌ها و تب BTMO"),
        MokCmsVisibilityEntry("org_card_org_activists", "orgs_tracks", "کارت فعالین و پیشکسوتان", "کارت تشکل ساختار پایه در بخش تشکل‌ها", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل سطل زباله به کنترل چشم در تشکل‌ها و تب BTMO"),
        MokCmsVisibilityEntry("venue_hall_list", "spaces_music", "لیست تالارهای اجرای زنده", "کارت‌های تالارهای اجرا و مکان‌های کنسرت", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل دکمه حذف تالار به مخفی/نمایان کردن تالار بدون حذف رکورد"),
        MokCmsVisibilityEntry("venue_club_list", "spaces_music", "لیست کلوب‌های اجرا و سبک", "کارت‌های باشگاه‌ها و کلوب‌های تخصصی", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل دکمه حذف کلوب به مخفی/نمایان کردن کلوب"),
        MokCmsVisibilityEntry("saraye_house_cards", "spaces_music", "کارت‌های خانه‌های ساز (سرای نوازندگان)", "کارت‌های خانه‌های تخصصی ساز", convertedFromDeleteIcon = true, conversionNoteFa = "افزودن آیکون چشم در کارت خانه ساز و پنل مدیریت خانه‌ها"),
        MokCmsVisibilityEntry("hall_banner_infra", "admin_panel", "رکوردهای زیرساخت تالار و بنرهای اجرا", "بنرهای مدیریت تالارهای اجرا", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل آیکون حذف بنر تالار به آیکون چشم (فعال/مخفی)"),
        MokCmsVisibilityEntry("clinic_problem_axes", "events_programs", "محورهای مشاوره کلینیک موسیقی", "گروه‌ها و موضوعات کلینیک موسیقی", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل آیکون حذف موضوع کلینیک به آیکون چشم"),
        MokCmsVisibilityEntry("internal_banner_strip", "home_lobby", "بنرهای اطلاع‌رسانی داخلی MOK", "نوارهای بنر داخلی در صفحات اصلی", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل آیکون حذف بنر داخلی به آیکون چشم"),
        MokCmsVisibilityEntry("reg_form_dynamic_fields", "admin_panel", "فیلدهای پویای فرم ثبت‌نام ۳ مرحله‌ای", "فیلدهای تکمیلی ثبت‌نام کاربران", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل حذف فیلد فرم ثبت‌نام به مخفی‌سازی چشم برای جلوگیری از ازدست‌رفتن داده‌ها"),
        MokCmsVisibilityEntry("admin_cms_pages_rows", "admin_panel", "ردیف‌های صفحات ساختار CMS", "صفحات ثبت‌شده در بخش صفحات", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل حذف صفحه ساختاری به کنترل چشم و وضعیت پیش‌نویس/مخفی"),
        MokCmsVisibilityEntry("admin_menu_categories_rows", "admin_panel", "ردیف‌های دسته‌ها و زیرمجموعه‌های منو", "دسته‌بندی‌های منوی اصلی MOK", convertedFromDeleteIcon = true, conversionNoteFa = "تبدیل حذف دسته منو به آیکون چشم (فعال/مخفی)"),

        // Major Sections / Chrome Visibility Controls
        MokCmsVisibilityEntry("drawer_item_news", "chrome_nav", "منوی اخبار در منوی کشویی", "دسترسی منوی اخبار برای کاربران"),
        MokCmsVisibilityEntry("drawer_item_stores", "chrome_nav", "منوی نمایشگاه موسیقی", "دسترسی نمایشگاه موسیقی در منو"),
        MokCmsVisibilityEntry("drawer_item_arc_music", "chrome_nav", "منوی آرک موزیک", "دسترسی آرک موزیک در منو"),
        MokCmsVisibilityEntry("drawer_item_btmo_about", "chrome_nav", "منوی آشنایی با BTMO", "دسترسی معرفی BTMO در منو"),
        MokCmsVisibilityEntry("home_hero_card", "home_lobby", "کارت هیرو صفحه اصلی", "کادر معرفی اصلی بالای صفحه خانه"),
        MokCmsVisibilityEntry("home_active_ensembles_card", "home_lobby", "کارت گروه‌نوازی‌های فعال در خانه", "کادر دسترسی سریع به گروه‌نوازی‌های فعال زیر کارت باشگاه‌ها"),
        MokCmsVisibilityEntry("home_smart_membership_btn", "home_lobby", "دکمه عضویت هوشمند در خانه", "دکمه شروع عضویت هوشمند"),
        MokCmsVisibilityEntry("home_events_section", "home_lobby", "بخش رویدادها در صفحه اصلی", "نمایش شمارش معکوس و رویدادها در خانه"),
        MokCmsVisibilityEntry("home_artists_section", "home_lobby", "بخش هنرمندان برگزیده در خانه", "کارت‌های هنرمندان در صفحه اصلی"),
        MokCmsVisibilityEntry("chrome_support_fab", "chrome_nav", "دکمه شناور پشتیبانی", "دکمه دسترسی سریع به پشتیبانی"),
        MokCmsVisibilityEntry("screen_welcome", "welcome_auth", "صفحه خوش‌آمدگویی اولیه", "کارت معرفی صفحه خوش‌آمدگویی"),
        MokCmsVisibilityEntry("profile_smart_wizard_btn", "profile_membership", "دکمه عضویت هوشمند در پروفایل", "دکمه تکمیل/ویرایش مسیر عضویت در پروفایل"),
        MokCmsVisibilityEntry("chairs_hero_card", "events_programs", "کارت معرفی کرسی‌های آزاداندیشی", "عنوان، توضیح و برچسب بالای صفحه کرسی‌ها"),
        MokCmsVisibilityEntry("chairs_propose_topic_btn", "events_programs", "دکمه پیشنهاد موضوع کرسی", "دکمه ارسال پیشنهاد موضوع جدید"),
        MokCmsVisibilityEntry("chairs_empty_state", "events_programs", "کارت پیام خالی کرسی‌های آزاداندیشی", "متن اطلاع‌رسانی هنگام نبود موضوع فعال")
    )

    fun editableTargetForComponent(componentId: String): MokCmsEditableTarget? {
        val matching = textEntries.filter { it.componentId.equals(componentId, ignoreCase = true) }
        if (matching.isEmpty()) return null
        val visMeta = visibilityEntries.firstOrNull { it.componentId.equals(componentId, ignoreCase = true) }
        val isProtected = componentId in MokCmsConfig.PROTECTED_COMPONENT_IDS
        return MokCmsEditableTarget(
            componentId = componentId,
            titleFa = visMeta?.titleFa ?: matching.first().titleFa,
            fields = matching.map { entry ->
                MokCmsEditableFieldSpec(
                    textKey = entry.textKey,
                    role = entry.role,
                    labelFa = entry.titleFa,
                    defaultText = entry.defaultText,
                    multiline = entry.multiline
                )
            },
            supportsVisibility = !isProtected,
            isProtected = isProtected,
            scope = MokCmsScopeResolver.resolve(
                componentId = componentId,
                textKey = matching.first().textKey,
                role = matching.first().role
            )
        )
    }

    fun titleAndDescriptionEntries(): List<MokCmsTextEntry> =
        textEntries.filter { it.role in setOf(TITLE, SUBTITLE, DESCRIPTION) }

    fun deleteToHideAuditEntries(): List<MokCmsVisibilityEntry> =
        visibilityEntries.filter { it.convertedFromDeleteIcon }

    fun protectedEntries(): List<MokCmsVisibilityEntry> =
        visibilityEntries.filter { it.isProtected }

    fun searchTexts(query: String): List<MokCmsTextEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return textEntries
        return textEntries.filter {
            it.titleFa.lowercase().contains(q) ||
                it.textKey.lowercase().contains(q) ||
                it.componentId.lowercase().contains(q) ||
                it.defaultText.lowercase().contains(q) ||
                it.descriptionFa.lowercase().contains(q)
        }
    }

    fun searchVisibility(query: String): List<MokCmsVisibilityEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return visibilityEntries
        return visibilityEntries.filter {
            it.titleFa.lowercase().contains(q) ||
                it.componentId.lowercase().contains(q) ||
                it.descriptionFa.lowercase().contains(q)
        }
    }
}
