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
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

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
    private const val LOGO_TARGET_PX = 96
    private val SAFE_NAME_REGEX = Regex("[^a-zA-Z0-9._-]")

    private fun decodeSampledLogo(context: Context): Bitmap? = runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.mok_logo, boundsOpts)
        var sampleSize = 1
        while (boundsOpts.outHeight / sampleSize > LOGO_TARGET_PX * 2 ||
            boundsOpts.outWidth / sampleSize > LOGO_TARGET_PX * 2
        ) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeResource(context.resources, R.drawable.mok_logo, decodeOpts)
    }.getOrNull()

    fun shareXlsxIntent(context: Context, binary: UserDataHubXlsxBinary): Result<Intent> = runCatching {
        val appContext = context.applicationContext
        val dir = File(appContext.cacheDir, "exports").apply { mkdirs() }
        val safeName = binary.filename
            .replace(SAFE_NAME_REGEX, "_")
            .let { if (it.endsWith(".xlsx", true)) it else "$it.xlsx" }
        val outFile = File(dir, safeName)
        FileOutputStream(outFile).buffered(16 * 1024).use { it.write(binary.bytes) }
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "گزارش اکسل MOK — ${binary.sheetName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(sendIntent, "ذخیره یا اشتراک‌گذاری فایل اکسل (XLSX)")
    }

    private fun buildPdfDocument(
        context: Context,
        dataset: UserDataHubPdfDataset,
        checkActive: () -> Unit = {}
    ): Pair<PdfDocument, Bitmap?> {
        val doc = PdfDocument()
        var logoBitmap: Bitmap? = null
        try {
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
            val emptyPaint = TextPaint(cellBodyPaint).apply {
                textAlign = Paint.Align.RIGHT
                textSize = 11f
            }
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 110, 125)
                textSize = 8.5f
                textAlign = Paint.Align.CENTER
            }

            logoBitmap = decodeSampledLogo(context.applicationContext)

            val generatedDate = dataset.generatedAtIso.takeIf { it.isNotBlank() }?.let {
                JalaliCalendar.formatIsoDateTimeJalali(it, it.take(16))
            } ?: JalaliCalendar.formatEpochJalaliDate(System.currentTimeMillis())

            val colCount = dataset.headers.size.coerceAtLeast(1)
            val colWidth = CONTENT_WIDTH.toFloat() / colCount.toFloat()
            val cellWrapWidth = (colWidth - 8f).toInt().coerceAtLeast(24)

            // Reserve column rendering RTL (index 0 on RIGHT side)
            fun colLeftX(colIdx: Int): Float = PAGE_WIDTH - MARGIN_X - ((colIdx + 1) * colWidth)

            var pageNum = 0
            var page: PdfDocument.Page? = null
            var canvas: android.graphics.Canvas? = null
            var y = 0f

            val bannerTitle = dataset.title.ifBlank { "گزارش جامع داده‌های کاربران MOK" }
            val metaLine = buildString {
                append("تاریخ تولید: ")
                append(generatedDate)
                append("  |  تعداد رکورد: ")
                append(dataset.count)
                append("  |  بدون اطلاعات مالی")
            }
            val filterLine = dataset.filterSummary.takeIf { it.isNotBlank() }?.let {
                "فیلترها: ${it.take(110)}"
            }
            val headerLayouts = dataset.headers.map { h ->
                StaticLayout.Builder.obtain(h, 0, h.length, cellHeaderPaint, cellWrapWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setMaxLines(2)
                    .build()
            }

            fun drawBannerAndTableHeader(c: android.graphics.Canvas) {
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, headerBg)
                c.drawRect(0f, 76f, PAGE_WIDTH.toFloat(), 80f, goldBar)
                logoBitmap?.let { bmp ->
                    val logoRect = Rect(MARGIN_X, 14, MARGIN_X + 48, 62)
                    c.drawBitmap(bmp, null, logoRect, null)
                }
                c.drawText(bannerTitle, (PAGE_WIDTH - MARGIN_X).toFloat(), 29f, headerTitlePaint)
                c.drawText(metaLine, (PAGE_WIDTH - MARGIN_X).toFloat(), 48f, headerSubPaint)
                if (filterLine != null) {
                    c.drawText(filterLine, (PAGE_WIDTH - MARGIN_X).toFloat(), 65f, headerSubPaint)
                }

                // Table header row
                val hTop = 94f
                val hHeight = 26f
                c.drawRect(MARGIN_X.toFloat(), hTop, (PAGE_WIDTH - MARGIN_X).toFloat(), hTop + hHeight, tableHeaderBg)
                headerLayouts.forEachIndexed { idx, layout ->
                    val x = colLeftX(idx)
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
                    emptyPaint
                )
            } else {
                val colIndices = dataset.headers.indices
                dataset.rows.forEachIndexed { rIdx, row ->
                    if (rIdx % 16 == 0) checkActive()
                    val layouts = ArrayList<StaticLayout>(colCount)
                    var maxH = 14
                    for (cIdx in colIndices) {
                        val raw = row.getOrNull(cIdx).orEmpty().ifBlank { "—" }.take(220)
                        val layout = StaticLayout.Builder.obtain(raw, 0, raw.length, cellBodyPaint, cellWrapWidth)
                            .setAlignment(Layout.Alignment.ALIGN_CENTER)
                            .setMaxLines(4)
                            .build()
                        if (layout.height > maxH) maxH = layout.height
                        layouts.add(layout)
                    }
                    val rowHeight = maxH + 10f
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
            return doc to logoBitmap
        } catch (t: Throwable) {
            runCatching { doc.close() }
            runCatching { logoBitmap?.recycle() }
            throw t
        }
    }

    private fun writePdfDocumentToStream(doc: PdfDocument, logoBitmap: Bitmap?, out: OutputStream) {
        try {
            doc.writeTo(out)
        } finally {
            runCatching { doc.close() }
            runCatching { logoBitmap?.recycle() }
        }
    }

    fun buildPdfBytes(context: Context, dataset: UserDataHubPdfDataset): ByteArray {
        val (doc, logoBitmap) = buildPdfDocument(context, dataset)
        return ByteArrayOutputStream().use { out ->
            writePdfDocumentToStream(doc, logoBitmap, out)
            out.toByteArray()
        }
    }

    /**
     * Renders the PDF on [Dispatchers.Default] (CPU/StaticLayout/Canvas) and streams it directly
     * to cache storage on [Dispatchers.IO] without duplicating the entire file into a ByteArray.
     */
    suspend fun sharePdfIntentAsync(context: Context, dataset: UserDataHubPdfDataset): Result<Intent> {
        val appContext = context.applicationContext
        val renderCtx = currentCoroutineContext()
        return try {
            val (doc, logoBitmap) = withContext(Dispatchers.Default) {
                buildPdfDocument(appContext, dataset) { renderCtx.ensureActive() }
            }
            withContext(Dispatchers.IO) {
                val dir = File(appContext.cacheDir, "pdfs").apply { mkdirs() }
                val safeName = dataset.filename
                    .replace(SAFE_NAME_REGEX, "_")
                    .let { if (it.endsWith(".pdf", true)) it else "${it.substringBeforeLast('.')}.pdf" }
                val outFile = File(dir, safeName)
                try {
                    FileOutputStream(outFile).buffered(16 * 1024).use { out ->
                        writePdfDocumentToStream(doc, logoBitmap, out)
                    }
                } catch (t: Throwable) {
                    runCatching { doc.close() }
                    runCatching { logoBitmap?.recycle() }
                    runCatching { outFile.delete() }
                    throw t
                }
                val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", outFile)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, dataset.title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                Result.success(Intent.createChooser(sendIntent, "ذخیره یا اشتراک‌گذاری گزارش PDF"))
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun sharePdfIntent(context: Context, dataset: UserDataHubPdfDataset): Result<Intent> = runCatching {
        val appContext = context.applicationContext
        val dir = File(appContext.cacheDir, "pdfs").apply { mkdirs() }
        val safeName = dataset.filename
            .replace(SAFE_NAME_REGEX, "_")
            .let { if (it.endsWith(".pdf", true)) it else "${it.substringBeforeLast('.')}.pdf" }
        val outFile = File(dir, safeName)
        val (doc, logoBitmap) = buildPdfDocument(appContext, dataset)
        FileOutputStream(outFile).buffered(16 * 1024).use { out ->
            writePdfDocumentToStream(doc, logoBitmap, out)
        }
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, dataset.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(sendIntent, "ذخیره یا اشتراک‌گذاری گزارش PDF")
    }
}
