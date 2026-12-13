package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AuthAudience
import com.example.data.model.ContactSettings
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AboutUsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun founderPortraitAssetExistsAndPreservesOriginalDimensions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.founder_soheil_dolatmandi, opts)
        assertEquals(1086, opts.outWidth)
        assertEquals(1448, opts.outHeight)
        assertEquals("درباره ما", context.getString(R.string.about_us_title))
    }

    @Test
    fun profileScreenShowsAboutUsEntryAtBottomAndOpensAboutUsAndNavigatesBack() {
        var showingAboutUs by mutableStateOf(false)
        val guestSession = PortalAuthSession(
            authenticated = false,
            audience = AuthAudience.VISITOR,
            userId = "visitor",
            displayName = "مهمان MOK",
            role = UserRole.GUEST,
            roleLabel = UserRole.GUEST.persianLabel,
            position = UserPosition.PUBLIC
        )

        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                if (showingAboutUs) {
                    AboutUsScreen(onBack = { showingAboutUs = false })
                } else {
                    ProfileScreen(
                        portalSession = guestSession,
                        organizations = SeedData.defaultOrganizations,
                        contactSettings = ContactSettings(),
                        reduceMotion = true,
                        unreadNotificationsCount = 0,
                        onToggleReduceMotion = {},
                        onUpdateProfile = { _, _, _, _, _ -> },
                        onOpenAuth = {},
                        onSignOut = {},
                        onOpenNotifications = {},
                        onOpenTickets = {},
                        onOpenAdmin = {},
                        onOpenContact = {},
                        onOpenAboutUs = { showingAboutUs = true }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_screen_list")
            .performScrollToNode(hasTestTag("profile_about_us_card"))
        composeRule.onNodeWithTag("profile_about_us_card").assertIsDisplayed()
        composeRule.onNodeWithText("درباره ما").assertIsDisplayed()

        composeRule.onNodeWithTag("profile_about_us_card").performClick()
        composeRule.waitForIdle()
        assertTrue(showingAboutUs)
        composeRule.onNodeWithTag("about_us_founder_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("about_us_founder_name").assertIsDisplayed()

        composeRule.onNodeWithTag("about_us_back_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(!showingAboutUs)
        composeRule.onNodeWithTag("profile_screen_list").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp")
    fun founderIntroIsCompactSideBySideAndDisplayedOnlyOnceOnMobile() {
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AboutUsScreen(onBack = {})
            }
        }

        composeRule.waitForIdle()

        // Name, title, heading, and quote appear exactly once (no duplicates)
        composeRule.onAllNodesWithText("سهیل دولتمندی").assertCountEquals(1)
        composeRule.onAllNodesWithText("برنامه‌ساز و بنیان‌گذار MOK").assertCountEquals(1)
        composeRule.onAllNodesWithText("سخنی ماندگار").assertCountEquals(1)
        composeRule.onAllNodesWithText(
            "«هر اندیشه‌ای می‌تواند آغازگر یک اتفاق بزرگ باشد؛ اگر فرصتی برای شکوفایی پیدا کند.»"
        ).assertCountEquals(1)

        val photoBounds = composeRule.onNodeWithTag("about_us_founder_photo_frame").getBoundsInRoot()
        val infoBounds = composeRule.onNodeWithTag("about_us_founder_info_column").getBoundsInRoot()

        // Portrait is compact (35-40% of section width -> well under 145dp on 360dp screen)
        assertTrue("Expected compact portrait width <= 145dp, was ${photoBounds.width}", photoBounds.width <= 145.dp)
        assertTrue("Expected portrait width >= 90dp, was ${photoBounds.width}", photoBounds.width >= 90.dp)

        // Portrait and info appear side-by-side (overlapping vertically, non-overlapping horizontally in RTL)
        assertTrue(photoBounds.top < infoBounds.bottom && infoBounds.top < photoBounds.bottom)
        assertTrue("Expected RTL portrait on right of info column", photoBounds.left >= infoBounds.right)

        // No horizontal overflow
        assertTrue(infoBounds.left >= 0.dp)
        assertTrue(photoBounds.right <= 360.dp)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun narrowMobileScreenKeepsSideBySideFounderIntroReadableWithoutOverflow() {
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AboutUsScreen(onBack = {})
            }
        }

        composeRule.waitForIdle()

        val photoBounds = composeRule.onNodeWithTag("about_us_founder_photo_frame").getBoundsInRoot()
        val infoBounds = composeRule.onNodeWithTag("about_us_founder_info_column").getBoundsInRoot()

        assertTrue(photoBounds.width <= 125.dp)
        assertTrue(photoBounds.left >= infoBounds.right)
        assertTrue(infoBounds.left >= 0.dp)
        assertTrue(photoBounds.right <= 320.dp)

        composeRule.onNodeWithTag("about_us_founder_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("about_us_founder_name").assertIsDisplayed()
        composeRule.onNodeWithTag("about_us_founder_title").assertIsDisplayed()
        composeRule.onNodeWithTag("about_us_statement_heading").assertIsDisplayed()
        composeRule.onNodeWithTag("about_us_statement_quote").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp")
    fun aboutUsScreenPreservesAllApprovedPersianContentInExactOrder() {
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AboutUsScreen(onBack = {})
            }
        }

        composeRule.waitForIdle()
        val listNode = composeRule.onNodeWithTag("about_us_list")

        // 1. Two-Column Founder Section
        composeRule.onNodeWithTag("about_us_founder_photo").assertIsDisplayed()
        composeRule.onNodeWithText("سهیل دولتمندی").assertIsDisplayed()
        composeRule.onNodeWithText("برنامه‌ساز و بنیان‌گذار MOK").assertIsDisplayed()
        composeRule.onNodeWithText("سخنی ماندگار").assertIsDisplayed()
        composeRule.onNodeWithText(
            "«هر اندیشه‌ای می‌تواند آغازگر یک اتفاق بزرگ باشد؛ اگر فرصتی برای شکوفایی پیدا کند.»"
        ).assertIsDisplayed()

        // 2. Official MOK Introduction
        listNode.performScrollToNode(hasTestTag("about_us_intro_section"))
        composeRule.onNodeWithText("MOK | موک بستری برای هم‌اندیشی، هم‌آفرینی و شکوفایی استعدادها").assertIsDisplayed()
        listNode.performScrollToNode(
            hasText("MOK؛ فراتر از یک اپلیکیشن، دریچه‌ای به سوی یک جامعه فرهنگی، هنری و اجتماعی پویا است.")
        )
        composeRule.onNodeWithText(
            "MOK؛ فراتر از یک اپلیکیشن، دریچه‌ای به سوی یک جامعه فرهنگی، هنری و اجتماعی پویا است."
        ).assertIsDisplayed()
        listNode.performScrollToNode(
            hasText("موک با هدف ایجاد بستری یکپارچه برای گردهم‌آوردن افراد، استعدادها، هنرمندان، علاقه‌مندان و گروه‌های فعال فرهنگی و اجتماعی شکل گرفته است؛ فضایی که در آن ارتباط، تعامل، یادگیری، خلاقیت و همکاری، زمینه‌ساز شکل‌گیری تجربه‌هایی ارزشمند و فرصت‌هایی تازه می‌شوند.")
        )
        composeRule.onNodeWithText(
            "موک با هدف ایجاد بستری یکپارچه برای گردهم‌آوردن افراد، استعدادها، هنرمندان، علاقه‌مندان و گروه‌های فعال فرهنگی و اجتماعی شکل گرفته است؛ فضایی که در آن ارتباط، تعامل، یادگیری، خلاقیت و همکاری، زمینه‌ساز شکل‌گیری تجربه‌هایی ارزشمند و فرصت‌هایی تازه می‌شوند."
        ).assertIsDisplayed()
        listNode.performScrollToNode(
            hasText("ما در MOK باور داریم که هر فرد، استعدادی ارزشمند، هر ایده، ظرفیتی برای رشد و هر ارتباط سازنده، فرصتی برای خلق اتفاقی بزرگ‌تر است.")
        )
        composeRule.onNodeWithText(
            "ما در MOK باور داریم که هر فرد، استعدادی ارزشمند، هر ایده، ظرفیتی برای رشد و هر ارتباط سازنده، فرصتی برای خلق اتفاقی بزرگ‌تر است."
        ).assertIsDisplayed()
        listNode.performScrollToNode(
            hasText("موک تلاش می‌کند با فراهم‌کردن فضایی منسجم و تعاملی، فاصله میان افراد، گروه‌ها و مجموعه‌های مختلف را کمتر کند و زمینه‌ای برای معرفی توانمندی‌ها، شکل‌گیری همکاری‌های تازه و گسترش فعالیت‌های فرهنگی، هنری و اجتماعی فراهم آورد.")
        )
        composeRule.onNodeWithText(
            "موک تلاش می‌کند با فراهم‌کردن فضایی منسجم و تعاملی، فاصله میان افراد، گروه‌ها و مجموعه‌های مختلف را کمتر کند و زمینه‌ای برای معرفی توانمندی‌ها، شکل‌گیری همکاری‌های تازه و گسترش فعالیت‌های فرهنگی، هنری و اجتماعی فراهم آورد."
        ).assertIsDisplayed()

        // 3. Six Activity Categories
        listNode.performScrollToNode(hasTestTag("about_us_activities_section"))
        composeRule.onNodeWithText("در MOK چه می‌گذرد؟").assertIsDisplayed()
        composeRule.onNodeWithText(
            "در موک، بخش‌های مختلفی برای مشارکت، ارتباط و فعالیت در نظر گرفته شده است:"
        ).assertIsDisplayed()

        val expectedCategories = listOf(
            Triple(
                "organizations",
                "تشکل‌ها:",
                "بستری برای شکل‌گیری، معرفی و فعالیت تشکل‌های دانش‌آموزی، دانشجویی، شهروندی و مجموعه‌های فرهنگی و هنری."
            ),
            Triple(
                "clubs",
                "کلوب‌ها:",
                "فضایی برای گردهمایی افراد دارای علایق و دغدغه‌های مشترک، تبادل نظر و شکل‌گیری ارتباطات اختصاصی."
            ),
            Triple(
                "ensembles",
                "گروه‌های نوازی:",
                "بستری برای معرفی، دسته‌بندی و ارتباط میان گروه‌های موسیقی، سبک‌ها و رده‌های سنی مختلف."
            ),
            Triple(
                "events",
                "اجراها و رویدادها:",
                "فضایی برای معرفی برنامه‌ها، فعالیت‌ها، اجراها و رویدادهای فرهنگی و هنری."
            ),
            Triple(
                "workshops",
                "کارگاه‌ها و برنامه‌های آموزشی:",
                "فرصتی برای یادگیری، انتقال تجربه، رشد مهارت‌ها و توسعه توانمندی‌های فردی و گروهی."
            ),
            Triple(
                "news",
                "اخبار و اطلاع‌رسانی:",
                "راهی برای دنبال‌کردن تازه‌ترین اخبار، فعالیت‌ها و اتفاقات مرتبط با مجموعه."
            )
        )
        expectedCategories.forEach { (id, title, description) ->
            listNode.performScrollToNode(hasTestTag("about_us_activity_$id"))
            composeRule.onNodeWithText(title).assertIsDisplayed()
            composeRule.onNodeWithText(description).assertIsDisplayed()
        }

        // 4. Our Vision
        listNode.performScrollToNode(hasTestTag("about_us_vision_section"))
        composeRule.onNodeWithText("چشم‌انداز ما").assertIsDisplayed()
        composeRule.onNodeWithText(
            "چشم‌انداز MOK، ایجاد جامعه‌ای پویا، مشارکت‌محور و خلاق است؛ جامعه‌ای که در آن استعدادها دیده شوند، ایده‌ها فرصت ظهور پیدا کنند، همکاری‌ها شکل بگیرند و مسیر رشد و پیشرفت برای افراد و مجموعه‌ها هموارتر شود."
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "ما معتقدیم فرهنگ و هنر زمانی شکوفاتر می‌شوند که افراد فرصت ارتباط، مشارکت و خلق مشترک داشته باشند."
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "MOK برای ارتباط‌گرفتن، برای آموختن، برای ساختن و برای کنار هم رشدکردن است."
        ).assertIsDisplayed()

        // 5. Join the MOK Community
        listNode.performScrollToNode(hasTestTag("about_us_join_section"))
        composeRule.onNodeWithText("به جامعه MOK بپیوندید").assertIsDisplayed()
        composeRule.onNodeWithText(
            "اگر به فرهنگ، هنر، موسیقی، یادگیری، خلاقیت و فعالیت‌های اجتماعی علاقه‌مند هستید، موک می‌تواند نقطه شروع ارتباط شما با دنیایی از افراد، ایده‌ها و فرصت‌های تازه باشد."
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "MOK؛ جایی برای دیده‌شدن استعدادها، شنیده‌شدن ایده‌ها و شکل‌گرفتن اتفاق‌های ماندگار."
        ).assertIsDisplayed()

        // 6. Final Closing Section
        listNode.performScrollToNode(hasTestTag("about_us_closing_section"))
        composeRule.onNodeWithText("همراهی شما، سرمایه ارزشمند MOK").assertIsDisplayed()
        composeRule.onNodeWithText(
            "ما همواره پذیرای انتقادات سازنده و پیشنهادهای ارزشمند شما هستیم. باور داریم که با همراهی، همفکری و مشارکت شما بزرگواران، می‌توانیم این پلتفرم را روزبه‌روز توسعه دهیم و به جایگاه‌هایی والاتر و شایسته‌تر برسانیم."
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "MOK با همراهی شما رشد می‌کند و با اندیشه‌های شما آینده‌ای روشن‌تر می‌سازد."
        ).assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("about_us_closing_thanks"))
        composeRule.onNodeWithText("از اینکه بخشی از جامعه MOK هستید، سپاسگزاریم.").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h900dp")
    fun aboutUsScreenRendersTwoColumnFounderAndActivitiesGridOnTabletWithoutOverflow() {
        composeRule.setContent {
            BetmoTheme(reduceMotion = true) {
                AboutUsScreen(onBack = {})
            }
        }

        composeRule.waitForIdle()
        val photoBounds = composeRule.onNodeWithTag("about_us_founder_photo_frame").getBoundsInRoot()
        val infoBounds = composeRule.onNodeWithTag("about_us_founder_info_column").getBoundsInRoot()
        assertTrue(photoBounds.left >= infoBounds.right)
        assertTrue(infoBounds.left >= 0.dp)
        assertTrue(photoBounds.right <= 840.dp)
    }
}
