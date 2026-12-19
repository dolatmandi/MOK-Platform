package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.MokColorPropertyRole.BACKGROUND
import com.example.ui.theme.MokColorPropertyRole.BORDER
import com.example.ui.theme.MokColorPropertyRole.BUTTON
import com.example.ui.theme.MokColorPropertyRole.BUTTON_TEXT
import com.example.ui.theme.MokColorPropertyRole.GRADIENT
import com.example.ui.theme.MokColorPropertyRole.ICON
import com.example.ui.theme.MokColorPropertyRole.PRESSED
import com.example.ui.theme.MokColorPropertyRole.SELECTED
import com.example.ui.theme.MokColorPropertyRole.SUBTITLE
import com.example.ui.theme.MokColorPropertyRole.SURFACE
import com.example.ui.theme.MokColorPropertyRole.TEXT
import com.example.ui.theme.MokColorPropertyRole.TITLE
import com.example.ui.theme.MokColorPropertyRole.UNSELECTED

@Immutable
data class MokThemeRegistryCategory(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val sectionId: String
)

@Immutable
data class MokThemeComponentEntry(
    val componentId: String,
    val categoryId: String,
    val sectionId: String,
    val titleFa: String,
    val descriptionFa: String,
    val supportedRoles: List<MokColorPropertyRole> = MokColorPropertyRole.ALL_STANDARD_ROLES,
    val routeKey: String? = null
)

object MokAppColorRegistry {

    private val screenRoles = listOf(BACKGROUND, SURFACE, TITLE, SUBTITLE, TEXT, BORDER, ICON, BUTTON, BUTTON_TEXT, GRADIENT)
    private val cardRoles = listOf(SURFACE, BACKGROUND, TITLE, SUBTITLE, TEXT, BORDER, ICON, BUTTON, BUTTON_TEXT, PRESSED, GRADIENT)
    private val chromeRoles = listOf(SURFACE, BACKGROUND, TITLE, SUBTITLE, TEXT, BORDER, ICON, SELECTED, UNSELECTED, PRESSED, GRADIENT)
    private val buttonRoles = listOf(BUTTON, BUTTON_TEXT, BORDER, ICON, PRESSED, GRADIENT)
    private val chipRoles = listOf(SELECTED, UNSELECTED, BORDER, TEXT, ICON, PRESSED)
    private val dialogRoles = listOf(SURFACE, BACKGROUND, TITLE, SUBTITLE, TEXT, BORDER, ICON, BUTTON, BUTTON_TEXT, GRADIENT)

    val categories: List<MokThemeRegistryCategory> = listOf(
        MokThemeRegistryCategory(
            id = "chrome_bars",
            titleFa = "نوارها، منوها و ناوبری سراسری",
            subtitleFa = "نوار بالا، نوار پایین، ریل تبلت، منوی کشویی، آسانسور و دکمه‌های شناور",
            sectionId = MokThemeSections.ACCESS
        ),
        MokThemeRegistryCategory(
            id = "dialogs_sheets",
            titleFa = "پنجره‌ها، دیالوگ‌ها و شیت‌ها",
            subtitleFa = "دیالوگ‌های راهنما، ورود مهمان، فرم‌های درخواست، مرورگر داخلی و تأییدیه‌ها",
            sectionId = MokThemeSections.ACCESS
        ),
        MokThemeRegistryCategory(
            id = "controls_forms",
            titleFa = "دکمه‌ها، فرم‌ها، چیپ‌ها و کارت‌های پایه",
            subtitleFa = "دکمه‌های اصلی و ثانویه، فیلدهای ورودی، تب‌ها و کارت‌های مشترک",
            sectionId = MokThemeSections.ACCESS
        ),
        MokThemeRegistryCategory(
            id = "auth_splash_landing",
            titleFa = "صفحات ورود، اسپلش، خوش‌آمدگویی و لابی",
            subtitleFa = "اسپلش پیانو، خوش‌آمدگویی، ورود/ثبت‌نام، تغییر رمز، جستجو و تماس با ما",
            sectionId = MokThemeSections.ACCESS
        ),
        MokThemeRegistryCategory(
            id = "organizations_portals",
            titleFa = "تشکل‌ها، بخش‌های پنج‌گانه و عضویت",
            subtitleFa = "مسیرهای تشکل‌ها، مدارس، دانشگاه، کانون آزاد، شهروندی، فعالین و اطلس/انجلز",
            sectionId = MokThemeSections.ORGANIZATIONS
        ),
        MokThemeRegistryCategory(
            id = "paykarha_positions",
            titleFa = "پای‌کارها، سفیران، اطلس‌ها، انجلز و پویش‌ها",
            subtitleFa = "پورتال سفیران، اطلس، Golden Angels، جایگاه‌های ۴گانه، پویش‌ها و پیشنهادات",
            sectionId = MokThemeSections.PAYKARHA
        ),
        MokThemeRegistryCategory(
            id = "performances_clubs_houses",
            titleFa = "اجراها، تالارها، کلوب‌ها، خانه‌های ساز و صوت",
            subtitleFa = "تالارهای اجرا، جزئیات کلوب‌ها، سرای نوازندگان، پروفایل هنرمندان و اتاق صوتی زنده",
            sectionId = MokThemeSections.PERFORMANCES
        ),
        MokThemeRegistryCategory(
            id = "programs_events_band",
            titleFa = "برنامه‌ها، رویدادها، کارگاه‌ها و گروه‌نوازی",
            subtitleFa = "کارگاه‌ها، رویدادهای ۶گانه، کرسی‌ها، کلینیک موزیک، استعدادیابی و گروه‌نوازی",
            sectionId = MokThemeSections.WORKSHOPS
        ),
        MokThemeRegistryCategory(
            id = "news_barg_stores_arc",
            titleFa = "اخبار، برگ‌ریزان، نمایشگاه موسیقی، آرک و BTMO",
            subtitleFa = "فید اخبار، آرشیو برگ‌ریزان، روزنامه افتخار، نمایشگاه‌های موسیقی، آرک و BTMO",
            sectionId = MokThemeSections.NEWS
        ),
        MokThemeRegistryCategory(
            id = "chat_support_notifs",
            titleFa = "چت و تولید اثر، تیکت پشتیبانی و اعلان‌ها",
            subtitleFa = "هدر و حباب‌های گفتگو، کادر ارسال پیام، تیکت‌های پشتیبانی و مرکز اعلان‌ها",
            sectionId = MokThemeSections.ORGANIZATIONS
        ),
        MokThemeRegistryCategory(
            id = "profile_onboarding",
            titleFa = "پروفایل کاربری، عضویت هوشمند و درباره ما",
            subtitleFa = "پروفایل کاربر، عضویت‌های من، مسیر هوشمند ۴ مرحله‌ای و درباره ما",
            sectionId = MokThemeSections.PROFILE
        ),
        MokThemeRegistryCategory(
            id = "admin_workspace",
            titleFa = "پنل مدیریت MOK و مرکز یکپارچه",
            subtitleFa = "داشبورد مدیریت، کاشی‌های ابزار، مرکز یکپارچه، CRM، ظرفیت، امنیت و رنگ",
            sectionId = MokThemeSections.ADMIN
        )
    )

    val entries: List<MokThemeComponentEntry> = listOf(
        // --- 1. chrome_bars ---
        MokThemeComponentEntry(
            componentId = "chrome_top_bar",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "نوار بالای برنامه (TopAppBar)",
            descriptionFa = "رنگ پس‌زمینه، عنوان، زیرعنوان و آیکون‌های منو، آسانسور، اعلان و جستجو در هدر",
            supportedRoles = chromeRoles
        ),
        MokThemeComponentEntry(
            componentId = "chrome_bottom_bar",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "نوار ناوبری پایین (Bottom Navigation)",
            descriptionFa = "رنگ نوار تب‌های پایین و حالت انتخاب‌شده / انتخاب‌نشده آیکون‌ها و متن",
            supportedRoles = listOf(SURFACE, BACKGROUND, SELECTED, UNSELECTED, BORDER, ICON, TEXT, GRADIENT)
        ),
        MokThemeComponentEntry(
            componentId = "chrome_nav_rail",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "نوار ناوبری تبلت و صفحات عریض (NavigationRail)",
            descriptionFa = "رنگ ستون ناوبری سمت کناری در تبلت‌ها و نمایشگرهای عریض",
            supportedRoles = listOf(SURFACE, BACKGROUND, SELECTED, UNSELECTED, ICON, TEXT, BORDER)
        ),
        MokThemeComponentEntry(
            componentId = "chrome_drawer_sheet",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "منوی کشویی اصلی (Navigation Drawer)",
            descriptionFa = "رنگ بدنه، آیتم‌ها، آیکون‌ها و انتخاب فعلی منوی کشویی",
            supportedRoles = chromeRoles
        ),
        MokThemeComponentEntry(
            componentId = "chrome_drawer_header",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "کادر برند و کاربر در منوی کشویی",
            descriptionFa = "کادر بالای منوی کشویی شامل لوگو، نام کاربر و نقش فعلی",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "chrome_support_fab",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "دکمه شناور پشتیبانی (FAB)",
            descriptionFa = "دکمه شناور پشتیبانی در گوشه صفحات",
            supportedRoles = buttonRoles
        ),
        MokThemeComponentEntry(
            componentId = "chrome_quick_access_fab",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "دکمه شناور دسترسی سریع",
            descriptionFa = "دکمه شناور بازگشت به صفحه دسترسی‌ها",
            supportedRoles = buttonRoles
        ),
        MokThemeComponentEntry(
            componentId = "chrome_admin_status_pill",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "نشانگر حالت مدیریت فعال",
            descriptionFa = "قرص وضعیت مدیریت در نوار یا بالای صفحات",
            supportedRoles = listOf(SURFACE, TEXT, ICON, BORDER)
        ),
        MokThemeComponentEntry(
            componentId = "chrome_admin_add_bar",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "نوار افزودن محتوای مدیر",
            descriptionFa = "نوار سریع افزودن محتوا برای مدیران احرازشده در صفحات عمومی",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "banner_global_news_countdown",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.NEWS,
            titleFa = "بنر پایین اخبار MOK و شمارش معکوس رویداد",
            descriptionFa = "نوار پایانی هماهنگ اخبار MOK و بنر زنده شمارش معکوس رویدادها",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "chrome_internal_banner_strip",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "بنرهای اطلاع‌رسانی داخلی صفحات",
            descriptionFa = "نوارهای اطلاع‌رسانی پویا و اعلانات داخلی در صفحات",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "chrome_elevator_modal",
            categoryId = "chrome_bars",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "آسانسور لوکس ۵ طبقه MOK",
            descriptionFa = "پنجره و کابین طبقات آسانسور ناوبری سریع MOK",
            supportedRoles = dialogRoles
        ),

        // --- 2. dialogs_sheets ---
        MokThemeComponentEntry(
            componentId = "dialog_support_help",
            categoryId = "dialogs_sheets",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "دیالوگ پشتیبانی و راهنمایی MOK",
            descriptionFa = "پنجره تماس مستقیم، تیکت و گفتگوی آنلاین پشتیبانی",
            supportedRoles = dialogRoles
        ),
        MokThemeComponentEntry(
            componentId = "dialog_crisp_chat",
            categoryId = "dialogs_sheets",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "پنجره گفتگوی آنلاین Crisp",
            descriptionFa = "پنجره گفتگوی آنلاین و هدر مرورگر پشتیبانی",
            supportedRoles = dialogRoles
        ),
        MokThemeComponentEntry(
            componentId = "dialog_guest_auth_prompt",
            categoryId = "dialogs_sheets",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "دیالوگ دعوت به ثبت‌نام/ورود مهمان",
            descriptionFa = "پنجره راهنمای ایجاد حساب برای کاربران مهمان",
            supportedRoles = dialogRoles
        ),
        MokThemeComponentEntry(
            componentId = "dialog_public_redirect",
            categoryId = "dialogs_sheets",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "دیالوگ پیشنهاد مسیر تخصصی",
            descriptionFa = "پنجره پیشنهاد مسیر مناسب‌تر برای کاربران جامعه عمومی",
            supportedRoles = dialogRoles
        ),
        MokThemeComponentEntry(
            componentId = "dialog_position_application",
            categoryId = "dialogs_sheets",
            sectionId = MokThemeSections.PAYKARHA,
            titleFa = "فرم دیالوگ درخواست عضویت جایگاه‌ها",
            descriptionFa = "فرم تخصصی ثبت‌نام دانش‌آموزی، اطلس هنرمندان و انجلس",
            supportedRoles = dialogRoles
        ),
        MokThemeComponentEntry(
            componentId = "dialog_request_submission",
            categoryId = "dialogs_sheets",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "فرم دیالوگ ثبت درخواست و پیام",
            descriptionFa = "پنجره عمومی ارسال درخواست عضویت یا پیام",
            supportedRoles = dialogRoles
        ),
        MokThemeComponentEntry(
            componentId = "dialog_admin_delete_confirm",
            categoryId = "dialogs_sheets",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "پنجره تأیید حذف مدیریت",
            descriptionFa = "دیالوگ هشدار و تأیید حذف آیتم‌ها در پنل مدیریت",
            supportedRoles = dialogRoles
        ),
        MokThemeComponentEntry(
            componentId = "dialog_in_app_browser",
            categoryId = "dialogs_sheets",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "پنجره مرورگر داخلی اپلیکیشن",
            descriptionFa = "پنجره باز کردن لینک‌ها و ویدئوهای داخلی",
            supportedRoles = dialogRoles
        ),
        MokThemeComponentEntry(
            componentId = "dialog_create_organization",
            categoryId = "dialogs_sheets",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "پنجره ایجاد تشکل جدید",
            descriptionFa = "دیالوگ ثبت اطلاعات تشکل یا کانون جدید",
            supportedRoles = dialogRoles
        ),
        MokThemeComponentEntry(
            componentId = "dialog_app_update",
            categoryId = "dialogs_sheets",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "پنجره جزئیات به‌روزرسانی برنامه",
            descriptionFa = "دیالوگ نمایش نسخه جدید و دریافت فایل نصب",
            supportedRoles = dialogRoles
        ),

        // --- 3. controls_forms ---
        MokThemeComponentEntry(
            componentId = "control_primary_button",
            categoryId = "controls_forms",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "دکمه‌های اصلی لوکس (LuxuryGoldButton)",
            descriptionFa = "تمامی دکمه‌های اصلی عملیات در صفحات و فرم‌ها",
            supportedRoles = buttonRoles
        ),
        MokThemeComponentEntry(
            componentId = "control_secondary_button",
            categoryId = "controls_forms",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "دکمه‌های ثانویه و حاشیه‌دار",
            descriptionFa = "دکمه‌های ثانویه و انصراف در کارت‌ها و فرم‌ها",
            supportedRoles = buttonRoles
        ),
        MokThemeComponentEntry(
            componentId = "control_badge_pill",
            categoryId = "controls_forms",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "نشان‌ها و برچسب‌های وضعیت (AccentBadge)",
            descriptionFa = "برچسب‌های معرفی بخش، وضعیت عضویت و دسته‌بندی",
            supportedRoles = listOf(SURFACE, TEXT, BORDER)
        ),
        MokThemeComponentEntry(
            componentId = "control_empty_state_card",
            categoryId = "controls_forms",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "کادر وضعیت خالی (Empty State)",
            descriptionFa = "کادر نمایش پیام در زمان نبود داده",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "control_external_link_card",
            categoryId = "controls_forms",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "کارت‌های لینک و پیوندهای خارجی",
            descriptionFa = "کارت لینک‌های ارتباطی و منابع بیرونی",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "control_filter_chip",
            categoryId = "controls_forms",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "چیپ‌ها و فیلترهای انتخاب",
            descriptionFa = "حالت انتخاب‌شده و انتخاب‌نشده تب‌ها و فیلترها",
            supportedRoles = chipRoles
        ),

        // --- 4. auth_splash_landing ---
        MokThemeComponentEntry(
            componentId = "screen_splash",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "صفحه اسپلش و دسترسی نخست",
            descriptionFa = "صفحه اصلی دسترسی سریع، کاشی‌های ۸گانه و دکمه‌های ورود/ثبت‌نام",
            supportedRoles = screenRoles,
            routeKey = "access"
        ),
        MokThemeComponentEntry(
            componentId = "splash_clubs_card",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "کارت ویژه کلوب‌ها و باشگاه‌ها در صفحه نخست",
            descriptionFa = "کارت افقی باشگاه‌های موسیقی در بالای صفحه دسترسی نخست",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "splash_quick_tiles",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "کاشی‌های دسترسی سریع ۸گانه صفحه نخست",
            descriptionFa = "کاشی‌های ردیف اول و دوم و ۴ کاشی بخش اجراها",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_welcome",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "صفحه خوش‌آمدگویی MOK",
            descriptionFa = "نمای معرفی اولیه و دکمه‌های ورود به پلتفرم",
            supportedRoles = screenRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_auth",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "صفحه ورود و ثبت‌نام",
            descriptionFa = "کادر پس‌زمینه و فرم‌های ورود و عضویت کاربران و مدیران",
            supportedRoles = screenRoles
        ),
        MokThemeComponentEntry(
            componentId = "auth_user_card",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "کادر ورود و ثبت‌نام کاربران",
            descriptionFa = "کارت شماره ۱ فرم ورود و ثبت‌نام با شماره موبایل",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "auth_admin_card",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "کادر ورود اختصاصی مدیران MOK",
            descriptionFa = "کارت شماره ۲ احراز هویت مدیران و مالک سیستم",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_force_change_password",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "صفحه تغییر اجباری رمز عبور مدیر",
            descriptionFa = "صفحه قفل تغییر رمز اولیه مدیران",
            supportedRoles = screenRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_landing",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "صفحه فرود موسیقی کرمانشاه (Landing)",
            descriptionFa = "صفحه معرفی ورودی لابی موسیقی استان کرمانشاه",
            supportedRoles = screenRoles,
            routeKey = "landing"
        ),
        MokThemeComponentEntry(
            componentId = "screen_search",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "صفحه جستجوی سراسری",
            descriptionFa = "فیلد جستجو و کارت‌های نتایج سراسری MOK",
            supportedRoles = screenRoles,
            routeKey = "search"
        ),
        MokThemeComponentEntry(
            componentId = "screen_contact",
            categoryId = "auth_splash_landing",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "صفحه ارتباط با ما",
            descriptionFa = "اطلاعات تماس، شبکه‌های اجتماعی و ارسال پیام",
            supportedRoles = screenRoles,
            routeKey = "contact"
        ),

        // --- 5. organizations_portals ---
        MokThemeComponentEntry(
            componentId = "hero_banner",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "بنر بالای صفحات (سراسری - Hero Banner)",
            descriptionFa = "کادر هدر بالای تمامی صفحاتی که از بنر قهرمان استفاده می‌کنند",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_org_tracks",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه انتخاب مسیر ۵گانه تشکل‌ها",
            descriptionFa = "کارت‌های دانش‌آموزی، دانشجویی، شهروندی، فعالین و مستقل",
            supportedRoles = screenRoles,
            routeKey = "org_tracks"
        ),
        MokThemeComponentEntry(
            componentId = "screen_community",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه تشکل‌ها و جوامع موسیقی",
            descriptionFa = "لیست تشکل‌ها، گروه‌های تخصصی و انجمن‌های موسیقی",
            supportedRoles = screenRoles,
            routeKey = "community"
        ),
        MokThemeComponentEntry(
            componentId = "screen_community_onboarding",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه راهنمای پیوستن به تشکل‌ها",
            descriptionFa = "معرفی تشکل‌ها و مسیر شروع فعالیت",
            supportedRoles = screenRoles,
            routeKey = "community_onboarding"
        ),
        MokThemeComponentEntry(
            componentId = "screen_sector_student",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه بخش تشکل دانش‌آموزی",
            descriptionFa = "صفحه تخصصی تشکل موسیقی دانش‌آموزی",
            supportedRoles = screenRoles,
            routeKey = "sector_student"
        ),
        MokThemeComponentEntry(
            componentId = "org_intro_student",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "کادر معرفی تشکل دانش‌آموزی",
            descriptionFa = "کارت معرفی و ویدئوی تشکل موسیقی دانش‌آموزی",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_sector_university",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه بخش تشکل دانشجویی",
            descriptionFa = "صفحه تخصصی تشکل موسیقی دانشجویی",
            supportedRoles = screenRoles,
            routeKey = "sector_university"
        ),
        MokThemeComponentEntry(
            componentId = "org_intro_university",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "کادر معرفی تشکل دانشجویی",
            descriptionFa = "کارت معرفی و ویدئوی تشکل موسیقی دانشجویی",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_azad_kanoon",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه کانون آزاد هنری",
            descriptionFa = "صفحه تخصصی کانون آزاد هنری دانشجویان و جوانان",
            supportedRoles = screenRoles,
            routeKey = "azad_kanoon"
        ),
        MokThemeComponentEntry(
            componentId = "screen_sector_civic",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه بخش تشکل شهروندی",
            descriptionFa = "صفحه تخصصی تشکل موسیقی شهروندی",
            supportedRoles = screenRoles,
            routeKey = "sector_civic"
        ),
        MokThemeComponentEntry(
            componentId = "org_intro_civic",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "کادر معرفی تشکل شهروندی",
            descriptionFa = "کارت معرفی و ویدئوی تشکل موسیقی شهروندی",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_sector_musicians",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه بخش تشکل فعالین موسیقی",
            descriptionFa = "صفحه تخصصی فعالین، استادان و نوازندگان",
            supportedRoles = screenRoles,
            routeKey = "sector_musicians"
        ),
        MokThemeComponentEntry(
            componentId = "org_intro_musicians",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "کادر معرفی تشکل فعالین موسیقی",
            descriptionFa = "کارت معرفی و ویدئوی تشکل فعالین حوزه موسیقی",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_sector_independent",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه بخش مستقل موسیقی",
            descriptionFa = "صفحه تخصصی هنرمندان مستقل",
            supportedRoles = screenRoles,
            routeKey = "sector_independent"
        ),
        MokThemeComponentEntry(
            componentId = "org_intro_independent",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "کادر معرفی بخش مستقل",
            descriptionFa = "کارت معرفی و ویدئوی بخش مستقل موسیقی",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_org_detail",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه جزئیات تشکل",
            descriptionFa = "نمایش مشخصات، اعضا و رویدادهای هر تشکل",
            supportedRoles = screenRoles,
            routeKey = "org"
        ),
        MokThemeComponentEntry(
            componentId = "screen_community_group_detail",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه جزئیات گروه تشکل",
            descriptionFa = "جزئیات گروه‌های زیرمجموعه تشکل‌ها",
            supportedRoles = screenRoles,
            routeKey = "community_group"
        ),
        MokThemeComponentEntry(
            componentId = "org_atlas_angels_card",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "کادر و کارت‌های بخش اتلس و انجلز در تشکل‌ها",
            descriptionFa = "تب‌های اتلس/انجلز، کارت‌های اعضا و دکمه‌های افزودن کارت",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "section_membership_panel",
            categoryId = "organizations_portals",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "پنل درخواست عضویت بخش‌ها",
            descriptionFa = "کادر وضعیت و ثبت عضویت در تشکل‌ها، کلوب‌ها و بخش‌های ۴گانه",
            supportedRoles = cardRoles
        ),

        // --- 6. paykarha_positions ---
        MokThemeComponentEntry(
            componentId = "screen_paykarha",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.PAYKARHA,
            titleFa = "صفحه مرکز پای‌کارها",
            descriptionFa = "صفحه اصلی شاخه‌های سفیران، Golden Angels و اطلس‌ها",
            supportedRoles = screenRoles,
            routeKey = "paykarha"
        ),
        MokThemeComponentEntry(
            componentId = "screen_ambassador_portal",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.PAYKARHA,
            titleFa = "پورتال سفیران MOK",
            descriptionFa = "صفحه درخواست سفیر و رابط فرهنگی MOK",
            supportedRoles = screenRoles,
            routeKey = "ambassador_portal"
        ),
        MokThemeComponentEntry(
            componentId = "screen_atlas_portal",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.PAYKARHA,
            titleFa = "پورتال اطلس هنرمندان",
            descriptionFa = "صفحه معرفی و عضویت هنرمندان خارج از BTMO",
            supportedRoles = screenRoles,
            routeKey = "atlas_portal"
        ),
        MokThemeComponentEntry(
            componentId = "screen_golden_angels_portal",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.PAYKARHA,
            titleFa = "پورتال Golden Angels",
            descriptionFa = "پورتال تخصصی همکاران و پشتیبانان Golden Angels",
            supportedRoles = screenRoles,
            routeKey = "golden_angels_portal"
        ),
        MokThemeComponentEntry(
            componentId = "screen_colorful_portals",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.PAYKARHA,
            titleFa = "پورتال انجمن‌های رنگی",
            descriptionFa = "نمای رنگی بخش‌های مختلف همکاری",
            supportedRoles = screenRoles,
            routeKey = "colorful_portals"
        ),
        MokThemeComponentEntry(
            componentId = "screen_angels_skill_center",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.PAYKARHA,
            titleFa = "مرکز مهارت‌آموزی و کارآموزی انجلس",
            descriptionFa = "صفحه آموزش و توانمندسازی انجلس",
            supportedRoles = screenRoles,
            routeKey = "angels_skill_center"
        ),
        MokThemeComponentEntry(
            componentId = "screen_positions",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.BTMO_EDUCATION,
            titleFa = "صفحه جایگاه‌های ۴گانه",
            descriptionFa = "نمای جایگاه‌های عمومی، تخصصی، اطلس و انجلس",
            supportedRoles = screenRoles,
            routeKey = "positions"
        ),
        MokThemeComponentEntry(
            componentId = "screen_position_detail",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.BTMO_EDUCATION,
            titleFa = "صفحه جزئیات جایگاه",
            descriptionFa = "مشخصات کامل هر جایگاه و دکمه‌های درخواست",
            supportedRoles = screenRoles,
            routeKey = "position"
        ),
        MokThemeComponentEntry(
            componentId = "screen_campaigns",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.PAYKARHA,
            titleFa = "صفحه پویش‌ها",
            descriptionFa = "فهرست پویش‌ها و کمپین‌های فرهنگی موسیقی",
            supportedRoles = screenRoles,
            routeKey = "campaigns"
        ),
        MokThemeComponentEntry(
            componentId = "screen_campaign_detail",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.PAYKARHA,
            titleFa = "صفحه جزئیات پویش",
            descriptionFa = "جزئیات، پیشرفت و مشارکت در هر پویش",
            supportedRoles = screenRoles,
            routeKey = "campaign"
        ),
        MokThemeComponentEntry(
            componentId = "screen_suggestions",
            categoryId = "paykarha_positions",
            sectionId = MokThemeSections.PAYKARHA,
            titleFa = "پورتال پیشنهادات و انتقادات MOK",
            descriptionFa = "فرم ارسال ایده، پیشنهادات و بررسی عمومی",
            supportedRoles = screenRoles,
            routeKey = "suggestions"
        ),

        // --- 7. performances_clubs_houses ---
        MokThemeComponentEntry(
            componentId = "screen_performances",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.PERFORMANCES,
            titleFa = "صفحه اجراها، تالارها و فضاها",
            descriptionFa = "تب‌های تالار، کلوب‌ها و سرای نوازندگان در صفحه اجراها",
            supportedRoles = screenRoles,
            routeKey = "performances"
        ),
        MokThemeComponentEntry(
            componentId = "screen_venue_detail",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.PERFORMANCES,
            titleFa = "صفحه جزئیات تالار اجرا",
            descriptionFa = "مشخصات تالار، ظرفیت، گالری و درخواست اجرا",
            supportedRoles = screenRoles,
            routeKey = "venue"
        ),
        MokThemeComponentEntry(
            componentId = "hall_interactive_room_card",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.PERFORMANCES,
            titleFa = "بخش تعاملی و رسانه‌ای تالارها",
            descriptionFa = "کارت‌های پیشنهاد قطعه، آرشیو صوتی/تصویری و دیدگاه‌های تالار",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_clubs",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.CLUBS,
            titleFa = "صفحه کلوب‌ها و باشگاه‌های موسیقی",
            descriptionFa = "کارت‌های باشگاه‌ها، ظرفیت و عضویت کلوب‌ها",
            supportedRoles = screenRoles,
            routeKey = "clubs"
        ),
        MokThemeComponentEntry(
            componentId = "club_subscription_detail_card",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.CLUBS,
            titleFa = "صفحه و کارت جزئیات کلوب",
            descriptionFa = "مشخصات باشگاه، برنامه‌ها و درخواست اجرایی کلوب",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_saraye_navazandegan",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.CLUBS,
            titleFa = "صفحه سرای نوازندگان و خانه‌های ساز",
            descriptionFa = "فهرست خانه‌های ساز و دسته‌بندی نوازندگان",
            supportedRoles = screenRoles,
            routeKey = "saraye_navazandegan"
        ),
        MokThemeComponentEntry(
            componentId = "screen_house_detail",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.CLUBS,
            titleFa = "صفحه جزئیات خانه ساز",
            descriptionFa = "اطلاعات خانه ساز، ظرفیت و درخواست عضویت",
            supportedRoles = screenRoles,
            routeKey = "house"
        ),
        MokThemeComponentEntry(
            componentId = "screen_instrument_category",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.CLUBS,
            titleFa = "صفحه دسته‌بندی سازها و اساتید",
            descriptionFa = "لیست هنرمندان و نوازندگان هر ساز",
            supportedRoles = screenRoles,
            routeKey = "instrument"
        ),
        MokThemeComponentEntry(
            componentId = "screen_artist_detail",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.PERFORMANCES,
            titleFa = "صفحه پروفایل هنرمند",
            descriptionFa = "بیوگرافی، آثار و اطلاعات هنرمند",
            supportedRoles = screenRoles,
            routeKey = "artist"
        ),
        MokThemeComponentEntry(
            componentId = "screen_live_audio_room",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.PERFORMANCES,
            titleFa = "صفحه اتاق صوتی زنده (Live Audio Room)",
            descriptionFa = "فضای استیج زنده، بلندگوها، فهرست شرکت‌کنندگان و کنترل‌های صدا",
            supportedRoles = screenRoles
        ),
        MokThemeComponentEntry(
            componentId = "audio_rooms_strip_card",
            categoryId = "performances_clubs_houses",
            sectionId = MokThemeSections.PERFORMANCES,
            titleFa = "نوار و کارت‌های اتاق‌های صوتی",
            descriptionFa = "کارت‌های نمایش اتاق‌های صوتی فعال در صفحات مختلف",
            supportedRoles = cardRoles
        ),

        // --- 8. programs_events_band ---
        MokThemeComponentEntry(
            componentId = "screen_programs",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.WORKSHOPS,
            titleFa = "صفحه برنامه‌ها و کارگاه‌ها",
            descriptionFa = "تقویم برنامه‌ها، رویدادها و کارگاه‌های آموزشی",
            supportedRoles = screenRoles,
            routeKey = "programs"
        ),
        MokThemeComponentEntry(
            componentId = "workshop_btmo_education_card",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.WORKSHOPS,
            titleFa = "کادر آموزش موسیقی BTMO در کارگاه‌ها",
            descriptionFa = "کارت ویژه معرفی و ورود به آموزش BTMO",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_event_hub",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.WORKSHOPS,
            titleFa = "صفحه رویدادهای ۶گانه MOK",
            descriptionFa = "صفحات شب‌های موسیقی، مسابقه بدون برنده، پنجره، آزاداندیشی و اون با من",
            supportedRoles = screenRoles,
            routeKey = "event_hub"
        ),
        MokThemeComponentEntry(
            componentId = "screen_event_detail",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.WORKSHOPS,
            titleFa = "صفحه جزئیات رویداد",
            descriptionFa = "اطلاعات کامل رویداد، زمان‌بندی و ثبت‌نام",
            supportedRoles = screenRoles,
            routeKey = "event"
        ),
        MokThemeComponentEntry(
            componentId = "screen_workshop_detail",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.WORKSHOPS,
            titleFa = "صفحه جزئیات کارگاه آموزشی",
            descriptionFa = "اطلاعات مدرس، سرفصل‌ها و ثبت‌نام کارگاه",
            supportedRoles = screenRoles,
            routeKey = "workshop"
        ),
        MokThemeComponentEntry(
            componentId = "screen_chairs",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.WORKSHOPS,
            titleFa = "صفحه کرسی‌های آزاداندیشی",
            descriptionFa = "موضوعات کرسی‌ها، نظرسنجی و ثبت‌نام سخنران/شنونده",
            supportedRoles = screenRoles,
            routeKey = "chairs"
        ),
        MokThemeComponentEntry(
            componentId = "screen_clinic_music",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.WORKSHOPS,
            titleFa = "صفحه کلینیک موزیک (CLINIC MUSIC)",
            descriptionFa = "مشاوره تخصصی موسیقی و حل مسائل هنری",
            supportedRoles = screenRoles,
            routeKey = "clinic_music"
        ),
        MokThemeComponentEntry(
            componentId = "screen_talent_plan",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.WORKSHOPS,
            titleFa = "صفحه طرح ۴ مرحله‌ای استعدادیابی",
            descriptionFa = "مراحل استعدادیابی و فرم شرکت در طرح",
            supportedRoles = screenRoles,
            routeKey = "talent_plan"
        ),
        MokThemeComponentEntry(
            componentId = "screen_band",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.GROUP_PERFORMANCE,
            titleFa = "صفحه گروه‌نوازی",
            descriptionFa = "مسیرهای تشکیل و عضویت در گروه‌های موسیقی",
            supportedRoles = screenRoles,
            routeKey = "band"
        ),
        MokThemeComponentEntry(
            componentId = "screen_band_detail",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.GROUP_PERFORMANCE,
            titleFa = "صفحه جزئیات مسیر گروه‌نوازی",
            descriptionFa = "جزئیات مسیر و فرم پیوستن به گروه",
            supportedRoles = screenRoles,
            routeKey = "band_detail"
        ),
        MokThemeComponentEntry(
            componentId = "screen_oun_ba_man",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.GROUP_PERFORMANCE,
            titleFa = "صفحه اون با من",
            descriptionFa = "طرح حمایتی و نیازهای موسیقی اون با من",
            supportedRoles = screenRoles,
            routeKey = "oun_ba_man"
        ),
        MokThemeComponentEntry(
            componentId = "group_music_nights_banner",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.GROUP_PERFORMANCE,
            titleFa = "بنر جشنواره شب‌های موسیقی کرمانشاه",
            descriptionFa = "کادر مرکزی رویداد جشنواره شب‌های موسیقی کرمانشاه",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "event_countdown_banner_card",
            categoryId = "programs_events_band",
            sectionId = MokThemeSections.WORKSHOPS,
            titleFa = "کارت تایمر و شمارش معکوس رویدادها",
            descriptionFa = "ویجت شمارنده رویداد در صفحات مختلف",
            supportedRoles = cardRoles
        ),

        // --- 9. news_barg_stores_arc ---
        MokThemeComponentEntry(
            componentId = "screen_news",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.NEWS,
            titleFa = "صفحه اخبار و اطلاعیه‌ها",
            descriptionFa = "فید اخبار، بوکمارک، لایک و دیدگاه‌های کاربران",
            supportedRoles = screenRoles,
            routeKey = "news"
        ),
        MokThemeComponentEntry(
            componentId = "news_featured_card",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.NEWS,
            titleFa = "کادر خبر ویژه / اول",
            descriptionFa = "کارت اصلی اخبار در صفحه اخبار و اطلاعیه‌ها",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_barg_rizan",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.BARG_RIZAN,
            titleFa = "صفحه برگ‌ریزان",
            descriptionFa = "فهرست برگزیدگان ماه و آرشیو آثار برگ‌ریزان",
            supportedRoles = screenRoles,
            routeKey = "barg_rizan"
        ),
        MokThemeComponentEntry(
            componentId = "screen_video_player",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.BARG_RIZAN,
            titleFa = "صفحه پخش ویدئو",
            descriptionFa = "نمایش ویدئو، توضیحات و کنترل‌های پخش",
            supportedRoles = screenRoles,
            routeKey = "video"
        ),
        MokThemeComponentEntry(
            componentId = "screen_notable_members",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.BARG_RIZAN,
            titleFa = "صفحه روزنامه افتخار و اعضای شاخص",
            descriptionFa = "گالری و کارت‌های اعضای برجسته و افتخارآفرین",
            supportedRoles = screenRoles,
            routeKey = "notable_members"
        ),
        MokThemeComponentEntry(
            componentId = "screen_stores",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.STORES,
            titleFa = "صفحه نمایشگاه موسیقی",
            descriptionFa = "نمایشگاه‌های معتبر ساز، کتاب، اکسسوری مرتبط با موسیقی و نقاشی روی سازها",
            supportedRoles = screenRoles,
            routeKey = "stores"
        ),
        MokThemeComponentEntry(
            componentId = "screen_store_detail",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.STORES,
            titleFa = "صفحه جزئیات نمایشگاه",
            descriptionFa = "نمایش آثار، محصولات، نشانی و تماس نمایشگاه",
            supportedRoles = screenRoles,
            routeKey = "store"
        ),
        MokThemeComponentEntry(
            componentId = "screen_product_detail",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.STORES,
            titleFa = "صفحه جزئیات محصول",
            descriptionFa = "تصویر، مشخصات فنی و قیمت محصول",
            supportedRoles = screenRoles,
            routeKey = "product"
        ),
        MokThemeComponentEntry(
            componentId = "screen_music_services",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.STORES,
            titleFa = "بخش نمایشگاه‌های تخصصی موسیقی",
            descriptionFa = "نمایشگاه‌های ساز، کتاب، اکسسوری و نقاشی روی سازها",
            supportedRoles = screenRoles,
            routeKey = "music_services"
        ),
        MokThemeComponentEntry(
            componentId = "screen_arc_music",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.STORES,
            titleFa = "صفحه آرک موسیقی (ARC MUSIC)",
            descriptionFa = "بخش‌های اصلی آرک موسیقی و تولید هنری",
            supportedRoles = screenRoles,
            routeKey = "arc_music"
        ),
        MokThemeComponentEntry(
            componentId = "screen_arc_sub",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.STORES,
            titleFa = "صفحه زیربخش آرک موسیقی",
            descriptionFa = "جزئیات زیربخش‌های تخصصی آرک موسیقی",
            supportedRoles = screenRoles,
            routeKey = "arc_sub"
        ),
        MokThemeComponentEntry(
            componentId = "screen_arc_core",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.STORES,
            titleFa = "صفحه هسته اصلی آرک موسیقی",
            descriptionFa = "صفحات محتوای هسته مرکزی آرک موسیقی",
            supportedRoles = screenRoles,
            routeKey = "arc_core"
        ),
        MokThemeComponentEntry(
            componentId = "screen_about_btmo",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.BTMO_EDUCATION,
            titleFa = "صفحه آشنایی و آموزش موسیقی BTMO",
            descriptionFa = "معرفی جامع سیستم آموزشی و شبکه BTMO",
            supportedRoles = screenRoles,
            routeKey = "about_btmo"
        ),
        MokThemeComponentEntry(
            componentId = "btmo_showcase_card",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.BTMO_EDUCATION,
            titleFa = "کادر معرفی و ویدئوی BTMO",
            descriptionFa = "کارت اصلی معرفی سیستم آموزشی BTMO",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_btmo_subpage",
            categoryId = "news_barg_stores_arc",
            sectionId = MokThemeSections.BTMO_EDUCATION,
            titleFa = "صفحات فرعی BTMO",
            descriptionFa = "زیرصفحات تخصصی و اطلاعات تکمیلی BTMO",
            supportedRoles = screenRoles,
            routeKey = "btmo_subpage"
        ),

        // --- 10. chat_support_notifs ---
        MokThemeComponentEntry(
            componentId = "screen_chat_hub",
            categoryId = "chat_support_notifs",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "صفحه فضای گفتگو و تولید اثر (Chat Hub)",
            descriptionFa = "فهرست اتاق‌های گفتگو و فضای پیام‌رسانی MOK",
            supportedRoles = screenRoles,
            routeKey = "chat_hub"
        ),
        MokThemeComponentEntry(
            componentId = "chat_header",
            categoryId = "chat_support_notifs",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "نوار بالای صفحه گفتگو (Chat Header)",
            descriptionFa = "رنگ هدر اتاق چت، نام اتاق و تعداد افراد آنلاین",
            supportedRoles = listOf(SURFACE, TITLE, SUBTITLE, BORDER, ICON)
        ),
        MokThemeComponentEntry(
            componentId = "chat_incoming_bubble",
            categoryId = "chat_support_notifs",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "حباب پیام دریافتی در گفتگو",
            descriptionFa = "رنگ حباب، حاشیه و متن پیام‌های سایر اعضا",
            supportedRoles = listOf(SURFACE, TEXT, SUBTITLE, BORDER, GRADIENT)
        ),
        MokThemeComponentEntry(
            componentId = "chat_outgoing_bubble",
            categoryId = "chat_support_notifs",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "حباب پیام ارسالی در گفتگو",
            descriptionFa = "رنگ حباب، حاشیه و متن پیام‌های کاربر فعلی",
            supportedRoles = listOf(SURFACE, TEXT, SUBTITLE, BORDER, GRADIENT)
        ),
        MokThemeComponentEntry(
            componentId = "chat_composer",
            categoryId = "chat_support_notifs",
            sectionId = MokThemeSections.ORGANIZATIONS,
            titleFa = "کادر تایپ و ارسال پیام (Composer)",
            descriptionFa = "پس‌زمینه کادر تایپ پیام، دکمه ارسال و آیکون‌های پیوست",
            supportedRoles = listOf(SURFACE, BACKGROUND, TEXT, BORDER, ICON, BUTTON)
        ),
        MokThemeComponentEntry(
            componentId = "screen_support_tickets",
            categoryId = "chat_support_notifs",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "صفحه تیکت‌ها و پیگیری پشتیبانی",
            descriptionFa = "ایجاد تیکت جدید، پیام صوتی و تاریخچه گفتگو با پشتیبانی",
            supportedRoles = screenRoles,
            routeKey = "support_tickets"
        ),
        MokThemeComponentEntry(
            componentId = "screen_notifications",
            categoryId = "chat_support_notifs",
            sectionId = MokThemeSections.ACCESS,
            titleFa = "صفحه اعلان‌ها و اطلاعیه‌ها",
            descriptionFa = "مرکز دریافت اعلان‌های هدفمند و به‌روزرسانی‌های اپلیکیشن",
            supportedRoles = screenRoles,
            routeKey = "notifications"
        ),

        // --- 11. profile_onboarding ---
        MokThemeComponentEntry(
            componentId = "screen_profile",
            categoryId = "profile_onboarding",
            sectionId = MokThemeSections.PROFILE,
            titleFa = "صفحه پروفایل کاربری",
            descriptionFa = "اطلاعات حساب، آواتار، وضعیت هویت و خروج",
            supportedRoles = screenRoles,
            routeKey = "profile"
        ),
        MokThemeComponentEntry(
            componentId = "profile_identity_card",
            categoryId = "profile_onboarding",
            sectionId = MokThemeSections.PROFILE,
            titleFa = "کادر هویت کاربر در پروفایل",
            descriptionFa = "کارت مشخصات و نقش کاربر در صفحه پروفایل",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "profile_memberships_card",
            categoryId = "profile_onboarding",
            sectionId = MokThemeSections.PROFILE,
            titleFa = "کادر عضویت‌های من در پروفایل",
            descriptionFa = "کارت نمایش تشکل‌ها، کلوب‌ها و خانه‌های عضویت کاربر",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_smart_membership",
            categoryId = "profile_onboarding",
            sectionId = MokThemeSections.PROFILE,
            titleFa = "صفحه عضویت هوشمند ۴ مرحله‌ای",
            descriptionFa = "فرم هوشمند راهنمای عضویت و پیشنهاد بخش‌ها",
            supportedRoles = screenRoles,
            routeKey = "smart_membership"
        ),
        MokThemeComponentEntry(
            componentId = "screen_student_onboarding",
            categoryId = "profile_onboarding",
            sectionId = MokThemeSections.PROFILE,
            titleFa = "صفحه ثبت‌نام هوشمند دانش‌آموزی",
            descriptionFa = "مسیر ویژه ورود و ثبت‌نام هنرجویان مدارس",
            supportedRoles = screenRoles,
            routeKey = "student_onboarding"
        ),
        MokThemeComponentEntry(
            componentId = "screen_about_us",
            categoryId = "profile_onboarding",
            sectionId = MokThemeSections.PROFILE,
            titleFa = "صفحه درباره ما",
            descriptionFa = "معرفی اهداف، ساختار و تیم بتمو / MOK",
            supportedRoles = screenRoles,
            routeKey = "about_us"
        ),

        // --- 12. admin_workspace ---
        MokThemeComponentEntry(
            componentId = "screen_admin_dashboard",
            categoryId = "admin_workspace",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "صفحه اصلی داشبورد پنل مدیریت MOK",
            descriptionFa = "فضای کلی پنل مدیریت، شبکه کاشی‌ها و تب‌های مدیریتی",
            supportedRoles = screenRoles,
            routeKey = "admin"
        ),
        MokThemeComponentEntry(
            componentId = "admin_overview_card",
            categoryId = "admin_workspace",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "کادر نمای کلی و کارت‌های آماری مدیریت",
            descriptionFa = "کارت‌های خلاصه وضعیت کاربران، عضویت‌ها و گزارش‌ها",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "admin_menu_tile",
            categoryId = "admin_workspace",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "کاشی‌های شبکه منوی مدیریت",
            descriptionFa = "آیتم‌های گرید ورود به ابزارهای پنل مدیریت",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "screen_unified_admin_center",
            categoryId = "admin_workspace",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "مرکز یکپارچه مدیریت ساختارها و اعضای MOK",
            descriptionFa = "فضای یکپارچه بانک کاربران، پرونده اعضا، ظرفیت‌ها و ابزارهای تخصصی",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "admin_crm_card",
            categoryId = "admin_workspace",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "کارت‌های بانک کاربران و CRM اعضا",
            descriptionFa = "کارت‌های فهرست کاربران و پرونده تجمیعی اعضا",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "admin_capacity_card",
            categoryId = "admin_workspace",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "کارت‌های مدیریت ظرفیت کلوب‌ها، خانه‌ها و تالارها",
            descriptionFa = "نوارهای تکمیل ظرفیت و کارت‌های کنترل ظرفیت ساختارها",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "admin_security_card",
            categoryId = "admin_workspace",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "کارت‌های امنیت، مدیران و ممیزی سیستم",
            descriptionFa = "بخش مدیریت دسترسی مدیران و گزارش‌های امنیتی",
            supportedRoles = cardRoles
        ),
        MokThemeComponentEntry(
            componentId = "admin_theme_studio_card",
            categoryId = "admin_workspace",
            sectionId = MokThemeSections.ADMIN,
            titleFa = "کادر استودیوی مدیریت رنگ MOK",
            descriptionFa = "کادر هدر و کارت‌های تنظیمات استودیوی رنگ",
            supportedRoles = cardRoles
        )
    )

    private val entriesById: Map<String, MokThemeComponentEntry> = entries.associateBy { it.componentId }
    private val entriesByCategoryMap: Map<String, List<MokThemeComponentEntry>> = entries.groupBy { it.categoryId }

    fun findEntry(componentId: String?): MokThemeComponentEntry? =
        componentId?.trim()?.let { entriesById[it] }

    fun entriesInCategory(categoryId: String): List<MokThemeComponentEntry> =
        entriesByCategoryMap[categoryId].orEmpty()

    fun filterEntries(query: String): Map<MokThemeRegistryCategory, List<MokThemeComponentEntry>> {
        val clean = query.trim().lowercase()
        return categories.mapNotNull { cat ->
            val items = entriesInCategory(cat.id).filter { entry ->
                clean.isEmpty() ||
                    entry.titleFa.lowercase().contains(clean) ||
                    entry.descriptionFa.lowercase().contains(clean) ||
                    entry.componentId.lowercase().contains(clean) ||
                    cat.titleFa.lowercase().contains(clean)
            }
            if (items.isNotEmpty()) cat to items else null
        }.toMap()
    }

    fun screenComponentIdForRoute(route: String?): String {
        val clean = route?.substringBefore("?")?.substringBefore("/")?.trim().orEmpty()
        return when (clean) {
            "access" -> "screen_splash"
            "landing" -> "screen_landing"
            "community_onboarding" -> "screen_community_onboarding"
            "org_tracks" -> "screen_org_tracks"
            "sector_student" -> "screen_sector_student"
            "sector_university" -> "screen_sector_university"
            "azad_kanoon" -> "screen_azad_kanoon"
            "sector_civic" -> "screen_sector_civic"
            "sector_musicians" -> "screen_sector_musicians"
            "sector_independent" -> "screen_sector_independent"
            "community" -> "screen_community"
            "community_group" -> "screen_community_group_detail"
            "org" -> "screen_org_detail"
            "stores" -> "screen_stores"
            "store" -> "screen_store_detail"
            "product" -> "screen_product_detail"
            "music_services" -> "screen_music_services"
            "arc_music" -> "screen_arc_music"
            "arc_sub" -> "screen_arc_sub"
            "arc_core" -> "screen_arc_core"
            "performances" -> "screen_performances"
            "venue" -> "screen_venue_detail"
            "artist" -> "screen_artist_detail"
            "programs" -> "screen_programs"
            "workshop" -> "screen_workshop_detail"
            "event" -> "screen_event_detail"
            "event_hub" -> "screen_event_hub"
            "barg_rizan" -> "screen_barg_rizan"
            "video" -> "screen_video_player"
            "campaigns" -> "screen_campaigns"
            "campaign" -> "screen_campaign_detail"
            "positions" -> "screen_positions"
            "position" -> "screen_position_detail"
            "about_btmo" -> "screen_about_btmo"
            "btmo_subpage" -> "screen_btmo_subpage"
            "angels_skill_center" -> "screen_angels_skill_center"
            "saraye_navazandegan" -> "screen_saraye_navazandegan"
            "house" -> "screen_house_detail"
            "instrument" -> "screen_instrument_category"
            "clubs" -> "screen_clubs"
            "chat_hub" -> "screen_chat_hub"
            "ambassador_portal" -> "screen_ambassador_portal"
            "atlas_portal" -> "screen_atlas_portal"
            "colorful_portals" -> "screen_colorful_portals"
            "golden_angels_portal" -> "screen_golden_angels_portal"
            "search" -> "screen_search"
            "contact" -> "screen_contact"
            "admin" -> "screen_admin_dashboard"
            "oun_ba_man" -> "screen_oun_ba_man"
            "talent_plan" -> "screen_talent_plan"
            "support_tickets" -> "screen_support_tickets"
            "notifications" -> "screen_notifications"
            "news" -> "screen_news"
            "band" -> "screen_band"
            "band_detail" -> "screen_band_detail"
            "suggestions" -> "screen_suggestions"
            "notable_members" -> "screen_notable_members"
            "profile" -> "screen_profile"
            "about_us" -> "screen_about_us"
            "paykarha" -> "screen_paykarha"
            "clinic_music" -> "screen_clinic_music"
            "student_onboarding" -> "screen_student_onboarding"
            "smart_membership" -> "screen_smart_membership"
            "chairs" -> "screen_chairs"
            "custom_category" -> "screen_stores"
            else -> "screen_splash"
        }
    }

    fun sectionIdForComponent(componentId: String?): String =
        findEntry(componentId)?.sectionId ?: MokThemeSections.ACCESS
}

@Composable
fun rememberMokResolvedColors(
    componentId: String?,
    sectionId: String? = null,
    defaultContainerColor: Color = WarmWhite,
    defaultAccentColor: Color = GoldAccent,
    defaultBackgroundColor: Color = CreamBg,
    defaultTextColor: Color? = null,
    defaultTitleColor: Color? = null,
    defaultSubtitleColor: Color? = null,
    defaultBorderColor: Color? = null,
    defaultIconColor: Color? = null,
    defaultButtonColor: Color? = null,
    defaultButtonContentColor: Color? = null,
    defaultSelectedColor: Color? = null,
    defaultUnselectedColor: Color? = null
): ResolvedMokCardColors {
    val config = LocalMokCardThemeConfig.current
    val effectiveSection = sectionId
        ?: componentId?.let { MokAppColorRegistry.findEntry(it)?.sectionId }
        ?: LocalMokSectionId.current
    return remember(
        config,
        effectiveSection,
        componentId,
        defaultContainerColor,
        defaultAccentColor,
        defaultBackgroundColor,
        defaultTextColor,
        defaultTitleColor,
        defaultSubtitleColor,
        defaultBorderColor,
        defaultIconColor,
        defaultButtonColor,
        defaultButtonContentColor,
        defaultSelectedColor,
        defaultUnselectedColor
    ) {
        resolveMokCardColors(
            config = config,
            sectionId = effectiveSection,
            cardId = componentId,
            defaultContainerColor = defaultContainerColor,
            defaultAccentColor = defaultAccentColor,
            defaultBackgroundColor = defaultBackgroundColor,
            defaultTextColor = defaultTextColor,
            defaultTitleColor = defaultTitleColor,
            defaultSubtitleColor = defaultSubtitleColor,
            defaultBorderColor = defaultBorderColor,
            defaultIconColor = defaultIconColor,
            defaultButtonColor = defaultButtonColor,
            defaultButtonContentColor = defaultButtonContentColor,
            defaultSelectedColor = defaultSelectedColor,
            defaultUnselectedColor = defaultUnselectedColor
        )
    }
}

fun mokAdaptedColorScheme(
    base: ColorScheme,
    resolved: ResolvedMokCardColors
): ColorScheme {
    if (!resolved.isCustomized) return base
    return base.copy(
        primary = if (resolved.hasButtonOverride || resolved.hasSelectedOverride || resolved.hasSurfaceOverride) resolved.buttonColor else base.primary,
        onPrimary = if (resolved.hasButtonOverride || resolved.hasSurfaceOverride) resolved.buttonContentColor else base.onPrimary,
        background = if (resolved.hasBackgroundOverride || resolved.hasCustomGradient || resolved.hasSurfaceOverride) resolved.backgroundColor else base.background,
        onBackground = if (resolved.hasTextOverride || resolved.hasBackgroundOverride || resolved.hasSurfaceOverride) resolved.primaryTextColor else base.onBackground,
        surface = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride || resolved.hasCustomGradient) resolved.containerColor else base.surface,
        surfaceVariant = if (resolved.hasSurfaceOverride || resolved.hasBackgroundOverride || resolved.hasCustomGradient) resolved.containerSecondaryColor else base.surfaceVariant,
        onSurface = if (resolved.hasTextOverride || resolved.hasTitleOverride || resolved.hasSurfaceOverride) resolved.primaryTextColor else base.onSurface,
        onSurfaceVariant = if (resolved.hasSubtitleOverride || resolved.hasSurfaceOverride) resolved.subtitleColor else base.onSurfaceVariant,
        outline = if (resolved.hasBorderOverride || resolved.hasSurfaceOverride) resolved.borderColor else base.outline
    )
}

@Composable
fun MokThemedScreenContainer(
    componentId: String,
    sectionId: String? = null,
    modifier: Modifier = Modifier,
    defaultBackgroundColor: Color = CreamBg,
    content: @Composable BoxScope.() -> Unit
) {
    val resolved = rememberMokResolvedColors(
        componentId = componentId,
        sectionId = sectionId,
        defaultContainerColor = defaultBackgroundColor,
        defaultBackgroundColor = defaultBackgroundColor,
        defaultAccentColor = GoldAccent
    )
    val isScreenSpecificSurfaceOverride =
        resolved.scope == MokColorResolutionScope.CARD &&
            (resolved.hasSurfaceOverride || resolved.hasCustomGradient)
    val hasScreenBgOverride = resolved.hasBackgroundOverride || isScreenSpecificSurfaceOverride
    val adaptedScheme = if (hasScreenBgOverride) {
        mokAdaptedColorScheme(MaterialTheme.colorScheme, resolved)
    } else {
        MaterialTheme.colorScheme
    }
    val gradientBrush = resolved.surfaceGradientBrush()
    val bgModifier = when {
        gradientBrush != null && hasScreenBgOverride -> Modifier.background(gradientBrush)
        hasScreenBgOverride -> Modifier.background(resolved.backgroundColor)
        else -> Modifier
    }

    MaterialTheme(colorScheme = adaptedScheme) {
        CompositionLocalProvider(
            LocalMokScreenComponentId provides componentId,
            LocalContentColor provides if (hasScreenBgOverride) resolved.primaryTextColor else LocalContentColor.current
        ) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .then(bgModifier),
                content = content
            )
        }
    }
}

@Composable
fun mokScreenBackgroundFallback(defaultColor: Color = CreamBg): Color =
    if (LocalMokScreenComponentId.current != null) Color.Transparent else defaultColor

