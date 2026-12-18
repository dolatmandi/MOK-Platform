package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.BackendAdminAccount
import com.example.data.model.CrmMemberRecord
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.UnifiedMembershipRow
import com.example.data.model.UnifiedStructureItem
import com.example.data.model.XlsxExportDataset
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Real OOXML (.xlsx) binary generator & exporter for Android.
 * Generates standards-compliant SpreadsheetML inside a ZIP archive (never disguised CSV),
 * with RTL worksheet direction, MOK Navy/Gold styling, Persian column headers,
 * Jalali/readable dates, strict Text (`@` numFmtId=49, `inlineStr`) formatting so leading
 * zeros on Iranian mobile numbers (`0912...`) and IDs are preserved, and zero duplicate rows.
 */
object MembershipXlsxExporter {

    sealed class CellVal {
        data class Text(val v: String) : CellVal()
        data class Number(val v: kotlin.Number) : CellVal()
    }

    private fun safeText(raw: String): String {
        val cleaned = raw
            .replace("\u0000", "")
            .replace(Regex("[\\u0001-\\u0008\\u000B\\u000C\\u000E-\\u001F]"), " ")
        return if (cleaned.isNotEmpty() && cleaned.first() in charArrayOf('=', '+', '-', '@')) {
            "'$cleaned"
        } else {
            cleaned
        }
    }

    private fun escapeXml(raw: String): String = buildString(raw.length + 16) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    private fun colLetters(colIndex: Int): String {
        var n = colIndex
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    private fun formatDateReadable(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank() || clean == "—") return "—"
        return JalaliCalendar.formatIsoDateTimeJalali(clean, clean).ifBlank { clean }
    }

    fun buildWorkbookBytes(
        sheetName: String,
        headers: List<String>,
        rows: List<List<CellVal>>
    ): ByteArray {
        val safeTitle = sheetName
            .replace(Regex("[\\\\/?*\\[\\]:]"), " ")
            .trim()
            .ifBlank { "MOK Report" }
            .take(31)

        val colWidths = headers.indices.map { cIdx ->
            var maxLen = headers[cIdx].length + 4
            rows.take(250).forEach { row ->
                val v = row.getOrNull(cIdx)
                val len = when (v) {
                    is CellVal.Text -> v.v.length + 3
                    is CellVal.Number -> v.v.toString().length + 3
                    null -> 8
                }
                if (len > maxLen) maxLen = len
            }
            maxLen.coerceIn(12, 48)
        }

        val colsXml = buildString {
            if (colWidths.isNotEmpty()) {
                append("<cols>")
                colWidths.forEachIndexed { idx, w ->
                    append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
                }
                append("</cols>")
            }
        }

        val rowsXml = buildString {
            append("""<row r="1" ht="24" customHeight="1">""")
            headers.forEachIndexed { cIdx, h ->
                val ref = "${colLetters(cIdx)}1"
                append("""<c r="$ref" s="1" t="inlineStr"><is><t xml:space="preserve">${escapeXml(safeText(h))}</t></is></c>""")
            }
            append("</row>")

            rows.forEachIndexed { rIdx, row ->
                val excelRow = rIdx + 2
                val isAlt = rIdx % 2 == 1
                append("""<row r="$excelRow">""")
                headers.indices.forEach { cIdx ->
                    val ref = "${colLetters(cIdx)}$excelRow"
                    when (val cell = row.getOrNull(cIdx)) {
                        is CellVal.Number -> {
                            val styleIdx = if (isAlt) 4 else 3
                            append("""<c r="$ref" s="$styleIdx" t="n"><v>${cell.v}</v></c>""")
                        }
                        is CellVal.Text -> {
                            val styleIdx = if (isAlt) 5 else 2
                            append("""<c r="$ref" s="$styleIdx" t="inlineStr"><is><t xml:space="preserve">${escapeXml(safeText(cell.v))}</t></is></c>""")
                        }
                        null -> {
                            val styleIdx = if (isAlt) 5 else 2
                            append("""<c r="$ref" s="$styleIdx" t="inlineStr"><is><t xml:space="preserve"></t></is></c>""")
                        }
                    }
                }
                append("</row>")
            }
        }

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-package.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escapeXml(safeTitle)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><color rgb="FF1A1410"/><name val="Tahoma"/></font>
    <font><b/><sz val="11"/><color rgb="FFF7E7B6"/><name val="Tahoma"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0D1B2A"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFBF7EE"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD8CBB5"/></left>
      <right style="thin"><color rgb="FFD8CBB5"/></right>
      <top style="thin"><color rgb="FFD8CBB5"/></top>
      <bottom style="thin"><color rgb="FFD8CBB5"/></bottom>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="6">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="49" fontId="1" fillId="2" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="49" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="3" borderId="1" xfId="0" applyFill="1" applyBorder="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="49" fontId="0" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFill="1" applyBorder="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
  </cellXfs>
  <cellStyles count="1">
    <cellStyle name="Normal" xfId="0" builtinId="0"/>
  </cellStyles>
</styleSheet>"""

        val sheetXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetViews>
    <sheetView workbookViewId="0" rightToLeft="1">
      <pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/>
    </sheetView>
  </sheetViews>
  <sheetFormatPr defaultRowHeight="20"/>
  $colsXml
  <sheetData>$rowsXml</sheetData>
</worksheet>"""

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun putEntry(name: String, xml: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(xml.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            putEntry("[Content_Types].xml", contentTypesXml)
            putEntry("_rels/.rels", rootRelsXml)
            putEntry("xl/workbook.xml", workbookXml)
            putEntry("xl/_rels/workbook.xml.rels", workbookRelsXml)
            putEntry("xl/styles.xml", stylesXml)
            putEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
        return baos.toByteArray()
    }

    fun buildDatasetWorkbookBytes(
        dataset: XlsxExportDataset,
        memberships: List<UnifiedMembershipRow> = emptyList(),
        structures: List<UnifiedStructureItem> = emptyList(),
        users: List<CrmMemberRecord> = emptyList(),
        admins: List<BackendAdminAccount> = emptyList()
    ): ByteArray {
        return when (dataset) {
            XlsxExportDataset.APPLICATIONS, XlsxExportDataset.ACTIVE_MEMBERS -> {
                val targetRows = if (dataset == XlsxExportDataset.ACTIVE_MEMBERS) {
                    memberships.filter { it.status == SectionMembershipStatus.ACTIVE }
                } else {
                    memberships
                }.distinctBy { it.id }

                val headers = listOf(
                    "ردیف", "شناسه عضویت", "شناسه کاربر", "نام و نام خانوادگی", "شماره تماس",
                    "دسته ساختار", "عنوان ساختار", "زیرگروه", "وضعیت عضویت",
                    "تاریخ ثبت", "شروع اعتبار", "پایان اعتبار", "روزهای باقی‌مانده",
                    "تعداد تمدید", "تأییدکننده / بررسی‌کننده", "یادداشت / دلیل"
                )
                val rows = targetRows.mapIndexed { idx, r ->
                    listOf(
                        CellVal.Number(idx + 1),
                        CellVal.Text(r.id),
                        CellVal.Text(r.userId),
                        CellVal.Text(r.userName),
                        CellVal.Text(r.userPhone.ifBlank { "—" }),
                        CellVal.Text(r.mainCategoryLabel),
                        CellVal.Text(r.sectionTitle),
                        CellVal.Text(r.subCategoryLabel.ifBlank { r.subUnit.ifBlank { "—" } }),
                        CellVal.Text(r.status.persianLabel),
                        CellVal.Text(formatDateReadable(r.createdAt)),
                        CellVal.Text(formatDateReadable(r.startAt)),
                        CellVal.Text(formatDateReadable(r.endAt)),
                        if (r.daysRemaining >= 0) CellVal.Number(r.daysRemaining) else CellVal.Text("نامحدود/قدیمی"),
                        CellVal.Number(r.renewalCount),
                        CellVal.Text(r.approvedBy.ifBlank { r.reviewedBy.ifBlank { "—" } }),
                        CellVal.Text(r.cancellationReason.ifBlank { r.rejectionReason.ifBlank { r.adminNote.ifBlank { "—" } } })
                    )
                }
                buildWorkbookBytes(
                    sheetName = if (dataset == XlsxExportDataset.ACTIVE_MEMBERS) "اعضای فعال MOK" else "درخواست‌های عضویت MOK",
                    headers = headers,
                    rows = rows
                )
            }

            XlsxExportDataset.STRUCTURES, XlsxExportDataset.CAPACITIES -> {
                val distinctStructs = structures.distinctBy { "${it.sectionType.wireValue}:${it.id}" }
                val headers = if (dataset == XlsxExportDataset.CAPACITIES) {
                    listOf(
                        "ردیف", "شناسه ساختار", "نوع ساختار", "نام ساختار",
                        "ظرفیت کل", "اعضای فعال", "ظرفیت باقی‌مانده", "درخواست‌های در انتظار",
                        "درصد تکمیل", "وضعیت ظرفیت", "نمایش / عضویت فعال"
                    )
                } else {
                    listOf(
                        "ردیف", "شناسه ساختار", "نوع ساختار", "نام ساختار", "زیرگروه",
                        "ظرفیت کل", "اعضای فعال", "درخواست‌های در انتظار",
                        "در حال انقضا / منقضی", "وضعیت نمایش", "مدیران منتسب"
                    )
                }
                val rows = distinctStructs.mapIndexed { idx, s ->
                    if (dataset == XlsxExportDataset.CAPACITIES) {
                        listOf(
                            CellVal.Number(idx + 1),
                            CellVal.Text(s.id),
                            CellVal.Text(s.sectionType.pluralLabel),
                            CellVal.Text(s.title),
                            if (s.isUnlimited) CellVal.Text("نامحدود") else CellVal.Number(s.capacity),
                            CellVal.Number(s.activeMembersCount),
                            if (s.isUnlimited) CellVal.Text("نامحدود") else CellVal.Number(s.remainingCapacity),
                            CellVal.Number(s.pendingRequestsCount),
                            CellVal.Text(if (s.isUnlimited) "نامحدود" else "${s.utilizationPercent}%"),
                            CellVal.Text(s.capacityStatusLabelFa),
                            CellVal.Text(if (s.active) "فعال" else "غیرفعال")
                        )
                    } else {
                        listOf(
                            CellVal.Number(idx + 1),
                            CellVal.Text(s.id),
                            CellVal.Text(s.sectionType.pluralLabel),
                            CellVal.Text(s.title),
                            CellVal.Text(s.subCategoryLabel.ifBlank { "—" }),
                            if (s.isUnlimited) CellVal.Text("نامحدود") else CellVal.Number(s.capacity),
                            CellVal.Number(s.activeMembersCount),
                            CellVal.Number(s.pendingRequestsCount),
                            CellVal.Text("${s.expiringSoonCount} / ${s.expiredCount}"),
                            CellVal.Text(if (s.active) "فعال و قابل نمایش" else "مخفی / غیرفعال"),
                            CellVal.Text(s.assignedManagers.joinToString("، ").ifBlank { "مدیریت مرکزی" })
                        )
                    }
                }
                buildWorkbookBytes(
                    sheetName = if (dataset == XlsxExportDataset.CAPACITIES) "ظرفیت یکپارچه ساختارها" else "ساختارهای MOK",
                    headers = headers,
                    rows = rows
                )
            }

            XlsxExportDataset.USERS -> {
                val distinctUsers = users.distinctBy { it.userId.ifBlank { it.phone } }
                val headers = listOf(
                    "ردیف", "شناسه کاربر", "نام کاربری", "نام و نام خانوادگی", "شماره تماس",
                    "نقش کاربری", "نوع حساب", "وضعیت حساب", "تاریخ ثبت‌نام",
                    "تعداد کل عضویت‌ها", "عضویت‌های فعال", "در انتظار / منقضی / لغوشده", "ساختارهای مرتبط"
                )
                val rows = distinctUsers.mapIndexed { idx, m ->
                    listOf(
                        CellVal.Number(idx + 1),
                        CellVal.Text(m.userId),
                        CellVal.Text(m.publicUsername.ifBlank { m.adminUsername.ifBlank { "—" } }),
                        CellVal.Text(m.fullName),
                        CellVal.Text(m.phone.ifBlank { "—" }),
                        CellVal.Text(m.roleLabel.ifBlank { m.role }),
                        CellVal.Text(if (m.isAdminAccount) "مدیر سیستم" else if (m.isOrdinaryUser) "کاربر عادی" else "عضو ساختار"),
                        CellVal.Text(if (m.isRevoked) "مسدود / تعلیق" else if (m.accountActivityStatus == "ACTIVE") "فعال" else "کم‌فعالیت"),
                        CellVal.Text(formatDateReadable(m.registrationDate)),
                        CellVal.Number(m.membershipCount),
                        CellVal.Number(m.activeMembershipCount),
                        CellVal.Text("${m.pendingMembershipCount} / ${m.expiredMembershipCount} / ${m.revokedMembershipCount}"),
                        CellVal.Text(m.destinationsSummary.ifBlank { "—" })
                    )
                }
                buildWorkbookBytes(
                    sheetName = "تمامی کاربران MOK",
                    headers = headers,
                    rows = rows
                )
            }

            XlsxExportDataset.ADMINS -> {
                val distinctAdmins = admins.distinctBy { it.username.lowercase().ifBlank { it.id } }
                val headers = listOf(
                    "ردیف", "شناسه مدیر", "نام کاربری مدیریتی", "نام و نام خانوادگی",
                    "شماره تماس", "نقش RBAC", "دسترسی‌ها", "وضعیت حساب", "تاریخ ثبت"
                )
                val rows = distinctAdmins.mapIndexed { idx, a ->
                    listOf(
                        CellVal.Number(idx + 1),
                        CellVal.Text(a.id.ifBlank { a.username }),
                        CellVal.Text(a.username),
                        CellVal.Text(a.fullName.ifBlank { a.username }),
                        CellVal.Text(a.phone.ifBlank { "—" }),
                        CellVal.Text(a.roleLabelFa),
                        CellVal.Text(a.permissions.joinToString("، ").ifBlank { "استاندارد" }),
                        CellVal.Text(if (a.isRevoked) "غیرفعال / لغوشده" else "فعال"),
                        CellVal.Text(formatDateReadable(a.createdAt))
                    )
                }
                buildWorkbookBytes(
                    sheetName = "مدیران MOK",
                    headers = headers,
                    rows = rows
                )
            }
        }
    }

    fun exportToCacheAndShareIntent(
        context: Context,
        xlsxBytes: ByteArray,
        fileNamePrefix: String = "mok_export"
    ): Result<Intent> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "mok_export" }
        val finalName = if (safeName.endsWith(".xlsx")) safeName else "${safeName}.xlsx"
        val outFile = File(dir, finalName)
        FileOutputStream(outFile).use { it.write(xlsxBytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "خروجی اکسل MOK")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(sendIntent, "اشتراک‌گذاری یا ذخیره خروجی اکسل (XLSX)")
    }

    fun writeXlsxToUri(
        context: Context,
        uri: Uri,
        xlsxBytes: ByteArray
    ): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(xlsxBytes)
            stream.flush()
        } ?: error("دسترسی به مسیر ذخیره‌سازی فایل اکسل ممکن نشد.")
    }
}
