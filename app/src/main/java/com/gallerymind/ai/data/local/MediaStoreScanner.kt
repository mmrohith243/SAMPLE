package com.gallerymind.ai.data.local

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.gallerymind.ai.data.entity.MediaItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaStoreScanner @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val resolver: ContentResolver get() = context.contentResolver

    suspend fun scanDeviceImages(limit: Int = 500): List<MediaItemEntity> = withContext(Dispatchers.IO) {
        val result = mutableListOf<MediaItemEntity>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Images.Media._ID)
            add(MediaStore.Images.Media.DISPLAY_NAME)
            add(MediaStore.Images.Media.MIME_TYPE)
            add(MediaStore.Images.Media.SIZE)
            add(MediaStore.Images.Media.WIDTH)
            add(MediaStore.Images.Media.HEIGHT)
            add(MediaStore.Images.Media.DATE_ADDED)
            add(MediaStore.Images.Media.DATE_TAKEN)
            add(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Images.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        runCatching {
            resolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val takenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                } else -1

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id)
                    val name = cursor.getString(nameCol) ?: "IMG_$id.jpg"
                    val mime = cursor.getString(mimeCol) ?: "image/jpeg"
                    val size = cursor.getLong(sizeCol)
                    val width = cursor.getInt(widthCol)
                    val height = cursor.getInt(heightCol)
                    val dateAdded = cursor.getLong(addedCol) * 1000L
                    val dateTakenRaw = cursor.getLong(takenCol)
                    val dateTaken = if (dateTakenRaw > 0) dateTakenRaw else dateAdded
                    val bucket = cursor.getString(bucketCol) ?: "Camera"
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) ?: "" else ""

                    result.add(
                        MediaItemEntity(
                            contentUri = uri.toString(),
                            displayName = name,
                            mimeType = mime,
                            bucketName = bucket,
                            relativePath = relPath,
                            width = width,
                            height = height,
                            sizeBytes = size,
                            dateTaken = dateTaken,
                            isScreenshot = isScreenshotMetadata(name, bucket, relPath),
                            sourceOrigin = "MEDIASTORE"
                        )
                    )
                    count++
                }
            }
        }
        result
    }

    suspend fun buildMediaItemFromUri(uri: Uri, origin: String = "PICKER"): MediaItemEntity = withContext(Dispatchers.IO) {
        var displayName = "Image_${System.currentTimeMillis()}.jpg"
        var size = 0L
        var mimeType = resolver.getType(uri) ?: "image/jpeg"
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nIdx >= 0 && !c.isNull(nIdx)) displayName = c.getString(nIdx)
                    if (sIdx >= 0 && !c.isNull(sIdx)) size = c.getLong(sIdx)
                }
            }
        }
        // Take persistable read permission if provided by SAF/Picker
        runCatching {
            resolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val pathHint = uri.toString()
        val isShot = origin == "PICKER" && isScreenshotMetadata(displayName, "", pathHint)
        MediaItemEntity(
            contentUri = uri.toString(),
            displayName = displayName,
            mimeType = mimeType,
            bucketName = if (isShot) "Screenshots" else if (origin == "CAMERA") "Camera" else "Downloads",
            relativePath = if (isShot) "Pictures/Screenshots/" else "Pictures/",
            sizeBytes = size,
            dateTaken = System.currentTimeMillis(),
            isScreenshot = isShot,
            sourceOrigin = origin
        )
    }

    fun createCaptureFileAndUri(): Pair<File, Uri> {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "GM_CAPTURE_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    fun isScreenshotMetadata(name: String, bucket: String, relativePath: String): Boolean {
        val combined = "$name $bucket $relativePath".lowercase()
        return combined.contains("screenshot") ||
            combined.contains("screen_shot") ||
            combined.contains("screen shot") ||
            combined.contains("screen_capture") ||
            combined.contains("screencap")
    }
}
