package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.UnifiedMembershipRow
import com.example.data.repository.UnifiedAdminProjectionHelper
import java.io.File
import java.io.FileOutputStream

object MembershipCsvExporter {

    fun buildCsvContent(rows: List<UnifiedMembershipRow>): String =
        UnifiedAdminProjectionHelper.buildMembershipsCsv(rows)

    fun exportToCacheAndShareIntent(
        context: Context,
        csvContent: String,
        fileNamePrefix: String = "mok_memberships"
    ): Result<Intent> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "mok_memberships" }
        val outFile = File(dir, "${safeName}.csv")
        FileOutputStream(outFile).use { it.write(csvContent.toByteArray(Charsets.UTF_8)) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "خروجی اکسل اعضا و ساختارهای MOK")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(sendIntent, "اشتراک‌گذاری یا ذخیره خروجی اکسل (CSV)")
    }

    fun writeCsvToUri(
        context: Context,
        uri: Uri,
        csvContent: String
    ): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(csvContent.toByteArray(Charsets.UTF_8))
            stream.flush()
        } ?: error("دسترسی به مسیر ذخیره‌سازی فایل اکسل ممکن نشد.")
    }
}
