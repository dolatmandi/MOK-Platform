package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ProfileMediaActions {

    private suspend fun resolveImageBytes(context: Context, imageSource: String): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = imageSource.trim()
                require(clean.isNotBlank()) { "تصویر پروفایل برای این عملیات وجود ندارد." }
                val rawBytes = when {
                    clean.startsWith("data:image/", ignoreCase = true) && clean.contains("base64,") -> {
                        val b64 = clean.substringAfter("base64,")
                        Base64.decode(b64, Base64.DEFAULT)
                    }
                    clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true) -> {
                        val conn = (URL(clean).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 15_000
                            readTimeout = 20_000
                            instanceFollowRedirects = true
                        }
                        try {
                            val status = conn.responseCode
                            if (status !in 200..299) {
                                error("دریافت تصویر از سرور با خطای $status مواجه شد.")
                            }
                            conn.inputStream.use { it.readBytes() }
                        } finally {
                            conn.disconnect()
                        }
                    }
                    else -> {
                        val uri = Uri.parse(clean)
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("امکان خواندن فایل تصویر وجود ندارد.")
                    }
                }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    ?: error("فرمت تصویر معتبر نیست.")
                try {
                    ByteArrayOutputStream().use { out ->
                        decoded.compress(Bitmap.CompressFormat.JPEG, 92, out)
                        out.toByteArray()
                    }
                } finally {
                    if (!decoded.isRecycled) decoded.recycle()
                }
            }
        }

    suspend fun saveProfileImageToGallery(
        context: Context,
        imageSource: String,
        displayName: String = "mok_profile"
    ): Result<String> {
        val jpegBytes = resolveImageBytes(context, imageSource).getOrElse {
            return Result.failure(it)
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val safeBase = displayName.trim()
                    .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                    .ifBlank { "mok_profile" }
                    .take(28)
                val fileName = "${safeBase}_${System.currentTimeMillis()}.jpg"
                val resolver = context.contentResolver
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MOK")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("امکان ایجاد فایل در گالری وجود ندارد.")
                    try {
                        resolver.openOutputStream(uri)?.use { it.write(jpegBytes) }
                            ?: error("امکان نوشتن تصویر در گالری وجود ندارد.")
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    } catch (t: Throwable) {
                        runCatching { resolver.delete(uri, null, null) }
                        throw t
                    }
                    "تصویر پروفایل با موفقیت در گالری (Pictures/MOK) ذخیره شد."
                } else {
                    val savedViaMediaStore = runCatching {
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        }
                        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                            ?: return@runCatching false
                        resolver.openOutputStream(uri)?.use { it.write(jpegBytes) } ?: return@runCatching false
                        true
                    }.getOrDefault(false)

                    if (savedViaMediaStore) {
                        "تصویر پروفایل با موفقیت در گالری ذخیره شد."
                    } else {
                        val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
                        val outDir = File(dir, "MOK").apply { mkdirs() }
                        val outFile = File(outDir, fileName)
                        outFile.writeBytes(jpegBytes)
                        "تصویر پروفایل در پوشه تصاویر برنامه ذخیره شد."
                    }
                }
            }
        }
    }

    suspend fun shareProfileImage(
        context: Context,
        imageSource: String,
        displayName: String = "عضو موک",
        publicUsername: String = ""
    ): Result<Unit> {
        val jpegBytes = resolveImageBytes(context, imageSource).getOrElse {
            return Result.failure(it)
        }
        val shareUri = withContext(Dispatchers.IO) {
            runCatching {
                val shareDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
                // Remove stale shared images older than 1 hour
                val cutoff = System.currentTimeMillis() - 3_600_000L
                shareDir.listFiles()?.forEach { old ->
                    if (old.lastModified() < cutoff) runCatching { old.delete() }
                }
                val file = File(shareDir, "mok_profile_${System.currentTimeMillis()}.jpg")
                file.writeBytes(jpegBytes)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }.getOrElse {
            return Result.failure(it)
        }

        return withContext(Dispatchers.Main) {
            runCatching {
                val handleText = publicUsername.trim().removePrefix("@").let {
                    if (it.isNotBlank()) " (@$it)" else ""
                }
                val caption = "تصویر پروفایل ${displayName.ifBlank { "عضو MOK" }}$handleText"
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(sendIntent, "اشتراک‌گذاری تصویر پروفایل").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        }
    }
}
