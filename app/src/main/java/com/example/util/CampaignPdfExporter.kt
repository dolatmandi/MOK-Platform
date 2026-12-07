package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.Campaign
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object CampaignPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 40
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

    fun buildCampaignReportLines(campaign: Campaign): List<String> = buildList {
        add("گزارش رسمی پویش MOK")
        add(campaign.title.ifBlank { "پویش بدون عنوان" })
        val statusFa = if (campaign.isActiveCampaign) "وضعیت: فعال (ACTIVE)" else "وضعیت: غیرفعال (INACTIVE)"
        add("$statusFa | دسته رنگی: ${campaign.colorCategory.ifBlank { "RED" }}")
        if (campaign.summary.isNotBlank()) add("خلاصه: ${campaign.summary}")
        if (campaign.requirements.isNotEmpty()) {
            add("نیازمندی‌های ساز و پارت‌بندی:")
            campaign.requirements.forEachIndexed { idx, req ->
                val partsStr = if (req.parts.isNotEmpty()) " (${req.parts.joinToString("، ")})" else ""
                add("${idx + 1}. ${req.instrument} — تعداد موردنیاز: ${req.count} نفر$partsStr")
            }
        }
        if (campaign.linkedVenueNames.isNotEmpty()) {
            add("فضاهای اجرا و تالارهای همکار: ${campaign.linkedVenueNames.joinToString("، ")}")
        }
    }

    fun buildCampaignPdfBytes(campaign: Campaign): ByteArray {
        val doc = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        val headerBgPaint = Paint().apply { color = Color.rgb(6, 30, 60) }
        val goldBarPaint = Paint().apply { color = Color.rgb(217, 168, 62) }
        val cardBgPaint = Paint().apply { color = Color.rgb(245, 240, 230) }
        val dividerPaint = Paint().apply {
            color = Color.rgb(210, 195, 165)
            strokeWidth = 1f
        }

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(246, 217, 139)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f
            textAlign = Paint.Align.RIGHT
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(6, 30, 60)
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 36, 48)
            textSize = 11.5f
            textAlign = Paint.Align.RIGHT
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(110, 120, 135)
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }

        // Draw top navy header banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 112f, headerBgPaint)
        canvas.drawRect(0f, 112f, PAGE_WIDTH.toFloat(), 117f, goldBarPaint)
        canvas.drawText("گزارش رسمی پویش MOK", (PAGE_WIDTH - MARGIN_X).toFloat(), 36f, headerSubPaint)
        canvas.drawText(campaign.title.ifBlank { "پویش بدون عنوان" }, (PAGE_WIDTH - MARGIN_X).toFloat(), 66f, headerTitlePaint)

        val statusFa = if (campaign.isActiveCampaign) "وضعیت: فعال (ACTIVE)" else "وضعیت: غیرفعال (INACTIVE)"
        val badgeLine = buildString {
            append(statusFa)
            append("  |  دسته رنگی: ")
            append(campaign.colorCategory.ifBlank { "RED" })
            if (campaign.ounBaMan) append("  |  شامل پویش اون با من")
        }
        canvas.drawText(badgeLine, (PAGE_WIDTH - MARGIN_X).toFloat(), 94f, headerSubPaint)

        var y = 140f

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 60) {
                canvas.drawText("پلتفرم موسیقی MOK — صفحه $pageNum", PAGE_WIDTH / 2f, (PAGE_HEIGHT - 24).toFloat(), footerPaint)
                doc.finishPage(page)
                pageNum += 1
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = 48f
            }
        }

        fun drawRtlParagraph(title: String, content: String) {
            if (content.isBlank()) return
            ensureSpace(56f)
            canvas.drawText(title, (PAGE_WIDTH - MARGIN_X).toFloat(), y, sectionTitlePaint)
            y += 12f
            val layout = StaticLayout.Builder.obtain(
                content,
                0,
                content.length,
                TextPaint(bodyPaint).apply { textAlign = Paint.Align.LEFT },
                CONTENT_WIDTH
            )
                .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                .setLineSpacing(4f, 1.1f)
                .build()
            ensureSpace(layout.height + 16f)
            canvas.save()
            canvas.translate(MARGIN_X.toFloat(), y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 14f
            canvas.drawLine(MARGIN_X.toFloat(), y, (PAGE_WIDTH - MARGIN_X).toFloat(), y, dividerPaint)
            y += 18f
        }

        val dateRange = listOfNotNull(
            campaign.startDate.takeIf { it.isNotBlank() }?.let { "شروع: $it" },
            campaign.endDate.takeIf { it.isNotBlank() }?.let { "پایان: $it" }
        ).joinToString("   |   ")
        if (dateRange.isNotBlank()) {
            drawRtlParagraph("بازه زمانی پویش", dateRange)
        }

        drawRtlParagraph("خلاصه پویش", campaign.summary)
        drawRtlParagraph("شرح کامل", campaign.description)
        drawRtlParagraph("اهداف و دستاوردها", campaign.goals)
        drawRtlParagraph("شرایط مشارکت", campaign.conditions)

        if (campaign.requirements.isNotEmpty()) {
            ensureSpace(70f)
            canvas.drawText("نیازمندی‌های ساز و پارت‌بندی پویش", (PAGE_WIDTH - MARGIN_X).toFloat(), y, sectionTitlePaint)
            y += 18f
            campaign.requirements.forEachIndexed { idx, req ->
                val partsStr = if (req.parts.isNotEmpty()) " (${req.parts.joinToString("، ")})" else ""
                val line = "${idx + 1}. ${req.instrument} — تعداد موردنیاز: ${req.count} نفر$partsStr"
                ensureSpace(34f)
                canvas.drawRect(MARGIN_X.toFloat(), y - 14f, (PAGE_WIDTH - MARGIN_X).toFloat(), y + 10f, cardBgPaint)
                canvas.drawText(line, (PAGE_WIDTH - MARGIN_X - 8).toFloat(), y + 2f, bodyPaint)
                y += 30f
            }
            y += 6f
            canvas.drawLine(MARGIN_X.toFloat(), y, (PAGE_WIDTH - MARGIN_X).toFloat(), y, dividerPaint)
            y += 18f
        }

        if (campaign.linkedVenueNames.isNotEmpty()) {
            drawRtlParagraph("فضاهای اجرا و تالارهای همکار مرتبط", campaign.linkedVenueNames.joinToString("، "))
        }
        drawRtlParagraph("اطلاعات تماس پویش", campaign.contactInfo)
        val linksText = listOfNotNull(
            campaign.registrationLink.takeIf { it.isNotBlank() }?.let { "لینک ثبت‌نام: $it" },
            campaign.participationLink.takeIf { it.isNotBlank() }?.let { "لینک مشارکت: $it" }
        ).joinToString("\n")
        drawRtlParagraph("لینک‌های رسمی", linksText)

        canvas.drawText("پلتفرم موسیقی MOK — صفحه $pageNum", PAGE_WIDTH / 2f, (PAGE_HEIGHT - 24).toFloat(), footerPaint)
        doc.finishPage(page)

        return java.io.ByteArrayOutputStream().use { out ->
            doc.writeTo(out)
            doc.close()
            out.toByteArray()
        }
    }

    fun exportToCacheAndShareIntent(context: Context, campaign: Campaign): Result<Intent> = runCatching {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeId = campaign.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "campaign" }
        val outFile = File(dir, "mok_campaign_${safeId}.pdf")
        val bytes = buildCampaignPdfBytes(campaign)
        FileOutputStream(outFile).use { it.write(bytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "گزارش پویش MOK: ${campaign.title}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(sendIntent, "اشتراک‌گذاری یا ذخیره خروجی PDF پویش")
    }

    fun writeCampaignPdfToUri(context: Context, uri: Uri, campaign: Campaign): Result<Unit> = runCatching {
        val bytes = buildCampaignPdfBytes(campaign)
        context.contentResolver.openOutputStream(uri)?.use { stream: OutputStream ->
            stream.write(bytes)
            stream.flush()
        } ?: error("دسترسی به مسیر ذخیره‌سازی PDF ممکن نشد.")
    }
}
