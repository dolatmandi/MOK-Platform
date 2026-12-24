package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.UserDataHubPdfDataset
import com.example.data.model.UserDataHubXlsxBinary
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Exports genuine OOXML (.xlsx) files received from the server and builds
 * official RTL Persian multi-page PDF reports with the real MOK logo,
 * active filter metadata, zebra table formatting, and page numbers.
 * Zero financial data is ever included.
 */
object UserDataHubExporter {

    private const val PAGE_WIDTH = 842  // A4 Landscape for crisp multi-column tables
    private const val PAGE_HEIGHT = 595
    private const val MARGIN_X = 32
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

    fun shareXlsxIntent(context: Context, binary: UserDataHubXlsxBinary): Result<Intent> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = binary.filename
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".xlsx", true)) it else "$it.xlsx" }
        val outFile = File(dir, safeName)
        FileOutputStream(outFile).use { it.write(binary.bytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "گزارش اکسل MOK — ${binary.sheetName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(sendIntent, "ذخیره یا اشتراک‌گذاری فایل اکسل (XLSX)")
    }

    fun buildPdfBytes(context: Context, dataset: UserDataHubPdfDataset): ByteArray {
        val doc = PdfDocument()
        val headerBg = Paint().apply { color = Color.rgb(6, 30, 60) }
        val goldBar = Paint().apply { color = Color.rgb(217, 168, 62) }
        val tableHeaderBg = Paint().apply { color = Color.rgb(18, 49, 89) }
        val zebraBg = Paint().apply { color = Color.rgb(245, 241, 232) }
        val whiteBg = Paint().apply { color = Color.WHITE }
        val borderPaint = Paint().apply {
            color = Color.rgb(205, 194, 170)
            strokeWidth = 0.8f
            style = Paint.Style.STROKE
        }

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(246, 217, 139)
            textSize = 15.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        val cellHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(246, 217, 139)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(26, 32, 44)
            textSize = 8f
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 110, 125)
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }

        val logoBitmap: Bitmap? = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.mok_logo)
        }.getOrNull()

        val generatedDate = dataset.generatedAtIso.takeIf { it.isNotBlank() }?.let {
            JalaliCalendar.formatIsoDateTimeJalali(it, it.take(16))
        } ?: JalaliCalendar.formatEpochJalaliDate(System.currentTimeMillis())

        val colCount = dataset.headers.size.coerceAtLeast(1)
        val colWidth = CONTENT_WIDTH.toFloat() / colCount.toFloat()

        // Reserve column rendering RTL (index 0 on RIGHT side)
        fun colLeftX(colIdx: Int): Float = PAGE_WIDTH - MARGIN_X - ((colIdx + 1) * colWidth)

        var pageNum = 0
        var page: PdfDocument.Page? = null
        var canvas = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create().let { null as android.graphics.Canvas? }
        var y = 0f

        fun drawBannerAndTableHeader(c: android.graphics.Canvas) {
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, headerBg)
            c.drawRect(0f, 76f, PAGE_WIDTH.toFloat(), 80f, goldBar)
            if (logoBitmap != null) {
                val logoRect = Rect(MARGIN_X, 14, MARGIN_X + 48, 62)
                c.drawBitmap(logoBitmap, null, logoRect, null)
            }
            c.drawText(
                dataset.title.ifBlank { "گزارش جامع داده‌های کاربران MOK" },
                (PAGE_WIDTH - MARGIN_X).toFloat(),
                29f,
                headerTitlePaint
            )
            val metaLine = buildString {
                append("تاریخ تولید: ")
                append(generatedDate)
                append("  |  تعداد رکورد: ")
                append(dataset.count)
                append("  |  بدون اطلاعات مالی")
            }
            c.drawText(metaLine, (PAGE_WIDTH - MARGIN_X).toFloat(), 48f, headerSubPaint)
            if (dataset.filterSummary.isNotBlank()) {
                c.drawText("فیلترها: ${dataset.filterSummary.take(110)}", (PAGE_WIDTH - MARGIN_X).toFloat(), 65f, headerSubPaint)
            }

            // Table header row
            val hTop = 94f
            val hHeight = 26f
            c.drawRect(MARGIN_X.toFloat(), hTop, (PAGE_WIDTH - MARGIN_X).toFloat(), hTop + hHeight, tableHeaderBg)
            dataset.headers.forEachIndexed { idx, h ->
                val x = colLeftX(idx)
                val layout = StaticLayout.Builder.obtain(
                    h, 0, h.length, cellHeaderPaint, (colWidth - 8f).toInt().coerceAtLeast(24)
                )
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setMaxLines(2)
                    .build()
                c.save()
                c.translate(x + 4f, hTop + ((hHeight - layout.height).coerceAtLeast(0f) / 2f))
                layout.draw(c)
                c.restore()
                c.drawRect(x, hTop, x + colWidth, hTop + hHeight, borderPaint)
            }
            y = hTop + hHeight
        }

        fun startNewPage() {
            page?.let {
                canvas?.drawText(
                    "پلتفرم موسیقی MOK — گزارش رسمی بدون اطلاعات مالی — صفحه $pageNum",
                    PAGE_WIDTH / 2f,
                    (PAGE_HEIGHT - 16).toFloat(),
                    footerPaint
                )
                doc.finishPage(it)
            }
            pageNum += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
            page = doc.startPage(info)
            canvas = page!!.canvas
            drawBannerAndTableHeader(canvas!!)
        }

        startNewPage()

        if (dataset.rows.isEmpty()) {
            canvas?.drawText(
                "هیچ رکوردی با فیلترهای انتخاب‌شده یافت نشد.",
                (PAGE_WIDTH - MARGIN_X).toFloat(),
                y + 36f,
                TextPaint(cellBodyPaint).apply { textAlign = Paint.Align.RIGHT; textSize = 11f }
            )
        } else {
            dataset.rows.forEachIndexed { rIdx, row ->
                val layouts = dataset.headers.indices.map { cIdx ->
                    val raw = row.getOrNull(cIdx).orEmpty().ifBlank { "—" }.take(220)
                    StaticLayout.Builder.obtain(
                        raw, 0, raw.length, cellBodyPaint, (colWidth - 8f).toInt().coerceAtLeast(24)
                    )
                        .setAlignment(Layout.Alignment.ALIGN_CENTER)
                        .setMaxLines(4)
                        .build()
                }
                val rowHeight = (layouts.maxOfOrNull { it.height } ?: 14) + 10f
                if (y + rowHeight > PAGE_HEIGHT - 36f) {
                    startNewPage()
                }
                val c = canvas!!
                val bg = if (rIdx % 2 == 1) zebraBg else whiteBg
                c.drawRect(MARGIN_X.toFloat(), y, (PAGE_WIDTH - MARGIN_X).toFloat(), y + rowHeight, bg)
                layouts.forEachIndexed { cIdx, layout ->
                    val x = colLeftX(cIdx)
                    c.save()
                    c.translate(x + 4f, y + ((rowHeight - layout.height) / 2f))
                    layout.draw(c)
                    c.restore()
                    c.drawRect(x, y, x + colWidth, y + rowHeight, borderPaint)
                }
                y += rowHeight
            }
        }

        page?.let {
            canvas?.drawText(
                "پلتفرم موسیقی MOK — گزارش رسمی بدون اطلاعات مالی — صفحه $pageNum",
                PAGE_WIDTH / 2f,
                (PAGE_HEIGHT - 16).toFloat(),
                footerPaint
            )
            doc.finishPage(it)
        }
        logoBitmap?.recycle()

        return ByteArrayOutputStream().use { out ->
            doc.writeTo(out)
            doc.close()
            out.toByteArray()
        }
    }

    fun sharePdfIntent(context: Context, dataset: UserDataHubPdfDataset): Result<Intent> = runCatching {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeName = dataset.filename
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".pdf", true)) it else "${it.substringBeforeLast('.')}.pdf" }
        val outFile = File(dir, safeName)
        val bytes = buildPdfBytes(context, dataset)
        FileOutputStream(outFile).use { it.write(bytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, dataset.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(sendIntent, "ذخیره یا اشتراک‌گذاری گزارش PDF")
    }
}
