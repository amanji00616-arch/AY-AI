package com.example.data.files

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.ai.AttachedPayload
import com.example.data.local.AttachmentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream

data class PreparedAttachment(
    val type: AttachmentType,
    val name: String,
    val mimeType: String,
    val localPath: String,
    val payload: AttachedPayload
)

object FileAttachmentHelper {
    private const val MAX_INLINE_BYTES = 18 * 1024 * 1024 // 18 MB safe limit under 20 MB API cap
    private const val MAX_TEXT_CHARS = 30_000

    private val CODE_EXTENSIONS = setOf(
        "kt", "kts", "java", "py", "js", "jsx", "ts", "tsx", "html", "htm", "css",
        "json", "xml", "sql", "c", "cpp", "h", "hpp", "cs", "go", "rs", "sh", "yaml", "yml"
    )

    private val TEXT_EXTENSIONS = setOf("txt", "md", "csv", "log", "ini", "env", "txt")

    suspend fun loadImageFromUri(context: Context, uri: Uri): Result<PreparedAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val mime = resolver.getType(uri) ?: "image/jpeg"
                val name = queryDisplayName(context, uri) ?: "image.jpg"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Could not open selected image.")
                if (bytes.size > MAX_INLINE_BYTES) {
                    throw IllegalStateException("Image exceeds 18 MB limit. Please select a smaller image.")
                }
                val bitmap = decodeScaledBitmap(bytes, maxDim = 1440)
                    ?: throw IllegalStateException("Selected file is not a supported image format.")

                val savedFile = saveBitmapToInternal(context, bitmap, "attachments", "att_${System.currentTimeMillis()}.jpg")
                PreparedAttachment(
                    type = AttachmentType.IMAGE,
                    name = name,
                    mimeType = mime,
                    localPath = savedFile.absolutePath,
                    payload = AttachedPayload(
                        name = name,
                        mimeType = mime,
                        isImage = true,
                        isPdf = false,
                        bitmap = bitmap
                    )
                )
            }
        }

    suspend fun loadDocumentFromUri(context: Context, uri: Uri): Result<PreparedAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val mime = resolver.getType(uri).orEmpty()
                val name = queryDisplayName(context, uri) ?: "document"
                val ext = name.substringAfterLast('.', "").lowercase()

                if (mime.startsWith("image/")) {
                    return@runCatching loadImageFromUri(context, uri).getOrThrow()
                }

                val isPdf = mime == "application/pdf" || ext == "pdf"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Could not read the selected file.")
                if (bytes.size > MAX_INLINE_BYTES) {
                    throw IllegalStateException("File exceeds 18 MB limit and cannot be processed.")
                }

                if (isPdf) {
                    val dir = File(context.filesDir, "attachments").apply { mkdirs() }
                    val dest = File(dir, "pdf_${System.currentTimeMillis()}.pdf")
                    dest.writeBytes(bytes)
                    return@runCatching PreparedAttachment(
                        type = AttachmentType.PDF,
                        name = name,
                        mimeType = "application/pdf",
                        localPath = dest.absolutePath,
                        payload = AttachedPayload(
                            name = name,
                            mimeType = "application/pdf",
                            isImage = false,
                            isPdf = true,
                            rawBytes = bytes
                        )
                    )
                }

                val isCode = ext in CODE_EXTENSIONS
                val isText = mime.startsWith("text/") ||
                    mime == "application/json" ||
                    mime == "application/xml" ||
                    ext in TEXT_EXTENSIONS ||
                    isCode

                if (!isText) {
                    throw IllegalStateException(
                        "Unsupported file type (\"$name\"). Supported formats: Images, PDF, TXT, Markdown, CSV, JSON, XML, and code files."
                    )
                }

                val text = String(bytes, Charsets.UTF_8).take(MAX_TEXT_CHARS)
                if (text.isBlank()) {
                    throw IllegalStateException("The selected file appears to be empty.")
                }
                val dir = File(context.filesDir, "attachments").apply { mkdirs() }
                val dest = File(dir, "doc_${System.currentTimeMillis()}_${name.replace(Regex("[^a-zA-Z0-9._-]"), "_")}")
                dest.writeText(text)

                PreparedAttachment(
                    type = if (isCode) AttachmentType.CODE_FILE else AttachmentType.TEXT_FILE,
                    name = name,
                    mimeType = mime.ifBlank { "text/plain" },
                    localPath = dest.absolutePath,
                    payload = AttachedPayload(
                        name = name,
                        mimeType = mime.ifBlank { "text/plain" },
                        isImage = false,
                        isPdf = false,
                        extractedText = text
                    )
                )
            }
        }

    fun createCameraCaptureFile(context: Context): File {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        return File(dir, "cam_${System.currentTimeMillis()}.jpg")
    }

    fun createCameraCaptureUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun getShareableImageUri(context: Context, localPath: String): Uri? {
        val file = File(localPath)
        if (!file.exists()) return null
        return try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            null
        }
    }

    fun isValidNonEmptyImageFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        return file.exists() && file.isFile && file.length() > 0L
    }

    /**
     * Safely deletes ONLY temporary capture files inside cacheDir/camera_captures.
     * Never deletes user-accepted photos in filesDir/attachments or generated_images.
     */
    fun safeDeleteTempFile(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val cacheRoot = File(context.cacheDir, "camera_captures").canonicalFile
            val target = File(path).canonicalFile
            if (target.path.startsWith(cacheRoot.path) && target.exists() && target.isFile) {
                target.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup errors for temp files
        }
    }

    /**
     * Memory-safe bitmap loader that avoids reading full 12MP-50MP JPEGs into a byte array.
     * Decodes bounds first, subsamples to maxDim, reads EXIF directly from file path,
     * recycles intermediate unrotated bitmaps, and falls back to RGB_565 on OOM.
     */
    fun loadBitmapFromPath(path: String, maxDim: Int = 1440): Bitmap? {
        if (!isValidNonEmptyImageFile(path)) return null
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, boundsOpts)
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sample = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
            val decoded = decodeFileWithOomFallback(path, sample, maxDim) ?: return null
            val rotated = applyExifOrientationFromPath(path, decoded)
            if (rotated !== decoded && !decoded.isRecycled) {
                decoded.recycle()
            }
            scaleDownIfNeeded(rotated, maxDim)
        } catch (_: OutOfMemoryError) {
            try {
                val fallbackOpts = BitmapFactory.Options().apply {
                    inSampleSize = 4
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeFile(path, fallbackOpts)
            } catch (_: Throwable) {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadBitmapFromPathAsync(path: String, maxDim: Int = 1440): Bitmap? =
        withContext(Dispatchers.IO) {
            loadBitmapFromPath(path, maxDim)
        }

    /**
     * Copies/normalizes an accepted camera photo from temporary cache into persistent
     * filesDir/attachments so cache eviction cannot delete an active edit source image.
     */
    suspend fun persistCameraPhotoForEditing(
        context: Context,
        sourcePath: String,
        maxDim: Int = 1440,
        jpegQuality: Int = 88
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isValidNonEmptyImageFile(sourcePath)) {
                throw IllegalStateException("Captured photo file is missing or empty.")
            }
            val bitmap = loadBitmapFromPath(sourcePath, maxDim = maxDim)
                ?: throw IllegalStateException("Could not decode the captured photo.")
            try {
                val dir = File(context.filesDir, "attachments").apply { mkdirs() }
                val dest = File(dir, "cam_edit_${System.currentTimeMillis()}.jpg")
                FileOutputStream(dest).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)) {
                        throw IllegalStateException("Failed to save photo for editing.")
                    }
                }
                if (dest.length() <= 0L) {
                    dest.delete()
                    throw IllegalStateException("Saved photo file was empty.")
                }
                dest
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    suspend fun saveGeneratedImage(context: Context, bitmap: Bitmap): File =
        withContext(Dispatchers.IO) {
            saveBitmapToInternal(
                context = context,
                bitmap = bitmap,
                folder = "generated_images",
                fileName = "ay_gen_${System.currentTimeMillis()}.png",
                png = true
            )
        }

    suspend fun exportBitmapToGallery(context: Context, bitmap: Bitmap, title: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = "${title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)}_${System.currentTimeMillis()}.png"
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AY AI Assistant")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    ?: throw IllegalStateException("Could not create gallery entry.")
                resolver.openOutputStream(uri)?.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IllegalStateException("Failed to write image bytes.")
                    }
                } ?: throw IllegalStateException("Failed to open gallery output stream.")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }
                "Saved to Pictures/AY AI Assistant/$fileName"
            }
        }

    data class SavedLocalFile(
        val name: String,
        val path: String,
        val folder: String,
        val sizeBytes: Long,
        val lastModified: Long,
        val isImage: Boolean
    )

    fun listSavedFiles(context: Context): List<SavedLocalFile> {
        val result = mutableListOf<SavedLocalFile>()
        listOf("attachments", "generated_images").forEach { folder ->
            val dir = File(context.filesDir, folder)
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles().orEmpty().filter { it.isFile }.forEach { f ->
                    val ext = f.extension.lowercase()
                    result.add(
                        SavedLocalFile(
                            name = f.name,
                            path = f.absolutePath,
                            folder = if (folder == "attachments") "Attachment" else "Generated Image",
                            sizeBytes = f.length(),
                            lastModified = f.lastModified(),
                            isImage = ext in setOf("jpg", "jpeg", "png", "webp")
                        )
                    )
                }
            }
        }
        return result.sortedByDescending { it.lastModified }
    }

    fun deleteSavedFile(path: String): Boolean {
        return try {
            val f = File(path)
            f.exists() && f.delete()
        } catch (_: Exception) {
            false
        }
    }

    fun clearLocalMediaCache(context: Context) {
        File(context.filesDir, "attachments").deleteRecursively()
        File(context.filesDir, "generated_images").deleteRecursively()
    }

    private fun saveBitmapToInternal(
        context: Context,
        bitmap: Bitmap,
        folder: String,
        fileName: String,
        png: Boolean = false
    ): File {
        val dir = File(context.filesDir, folder).apply { mkdirs() }
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { stream ->
            val fmt = if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            bitmap.compress(fmt, if (png) 100 else 88, stream)
        }
        return outFile
    }

    private fun computeInSampleSize(rawWidth: Int, rawHeight: Int, maxDim: Int): Int {
        var sample = 1
        val safeMax = maxDim.coerceAtLeast(128)
        while (rawWidth / sample > safeMax || rawHeight / sample > safeMax) {
            sample *= 2
        }
        return sample
    }

    private fun decodeFileWithOomFallback(path: String, initialSample: Int, maxDim: Int): Bitmap? {
        var sample = initialSample.coerceAtLeast(1)
        val attempts = listOf(
            sample to Bitmap.Config.ARGB_8888,
            sample to Bitmap.Config.RGB_565,
            (sample * 2) to Bitmap.Config.RGB_565,
            (sample * 4) to Bitmap.Config.RGB_565
        )
        for ((s, config) in attempts) {
            try {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = s.coerceAtLeast(1)
                    inPreferredConfig = config
                }
                val bmp = BitmapFactory.decodeFile(path, opts)
                if (bmp != null) return bmp
            } catch (_: OutOfMemoryError) {
                // Retry with higher subsampling and lower-memory pixel format
            }
        }
        return null
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDim || maxDim <= 0) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            if (scaled !== bitmap && !bitmap.isRecycled) {
                bitmap.recycle()
            }
            scaled
        } catch (_: OutOfMemoryError) {
            bitmap
        }
    }

    private fun decodeScaledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
        val sample = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val rotated = applyExifOrientation(bytes, decoded)
        if (rotated !== decoded && !decoded.isRecycled) {
            decoded.recycle()
        }
        return scaleDownIfNeeded(rotated, maxDim)
    }

    private fun applyExifOrientationFromPath(path: String, bitmap: Bitmap): Bitmap {
        return try {
            val exif = ExifInterface(path)
            applyMatrixForExifOrientation(
                orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                ),
                bitmap = bitmap
            )
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun applyExifOrientation(bytes: ByteArray, bitmap: Bitmap): Bitmap {
        return try {
            val exif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                ExifInterface(ByteArrayInputStream(bytes))
            } else {
                return bitmap
            }
            applyMatrixForExifOrientation(
                orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                ),
                bitmap = bitmap
            )
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun applyMatrixForExifOrientation(orientation: Int, bitmap: Bitmap): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: OutOfMemoryError) {
            bitmap
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
