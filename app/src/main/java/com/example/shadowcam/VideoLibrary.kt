package com.example.shadowcam

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private const val VIDEO_PREFIX = "ShadowCam_"

/** A video captured by this app, whether it is public or stored privately for the app. */
data class RecordedVideo(
    val uri: Uri,
    val displayName: String,
    val modifiedMillis: Long,
    val sizeBytes: Long,
    val durationMillis: Long,
    val privateFile: File? = null
)

object ShadowCamStorage {
    const val PREFERENCES = "shadowcam_preferences"
    const val KEY_PUBLIC_ROOT = "public_storage_root"
    const val KEY_HIDE_FROM_GALLERY = "hide_from_gallery"
    const val KEY_VIDEO_QUALITY = "video_quality"
    const val KEY_AUDIO_ENABLED = "audio_enabled"
    const val KEY_CAMERA_BACK = "camera_back"
    const val KEY_NIGHT_MODE = "night_mode"
    const val KEY_LANGUAGE = "language"
    const val KEY_PASSWORD_ENABLED = "password_enabled"

    fun preferences(context: Context) = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun selectedPublicRoot(context: Context): String = preferences(context).getString(KEY_PUBLIC_ROOT, Environment.DIRECTORY_MOVIES)
        ?.takeIf { it == Environment.DIRECTORY_MOVIES || it == Environment.DIRECTORY_DCIM }
        ?: Environment.DIRECTORY_MOVIES

    fun privateVideoDirectory(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?: File(context.filesDir, Environment.DIRECTORY_MOVIES)
        return File(base, "ShadowCam")
    }

    fun loadVideos(context: Context): List<RecordedVideo> {
        val videos = mutableListOf<RecordedVideo>()
        val resolver = context.contentResolver
        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection += MediaStore.MediaColumns.OWNER_PACKAGE_NAME
        } else {
            @Suppress("DEPRECATION")
            projection += MediaStore.Video.Media.DATA
        }
        try {
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection.toTypedArray(),
                "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?",
                arrayOf("ShadowCam%"),
                "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val ownerColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.MediaColumns.OWNER_PACKAGE_NAME)
                } else -1
                @Suppress("DEPRECATION")
                val legacyPathColumn = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) cursor.getColumnIndex(MediaStore.Video.Media.DATA) else -1
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameColumn) ?: continue
                    if (!name.startsWith(VIDEO_PREFIX, ignoreCase = true)) continue
                    if (ownerColumn >= 0 && cursor.getString(ownerColumn) != context.packageName) continue
                    if (legacyPathColumn >= 0 && !isShadowCamPublicPath(cursor.getString(legacyPathColumn))) continue
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        cursor.getLong(idColumn)
                    )
                    videos += RecordedVideo(
                        uri = contentUri,
                        displayName = name,
                        modifiedMillis = cursor.getLong(dateColumn) * 1_000L,
                        sizeBytes = cursor.getLong(sizeColumn),
                        durationMillis = cursor.getLong(durationColumn)
                    )
                }
            }
        } catch (_: SecurityException) {
            // Android 8/9 may require storage permission before querying shared media.
        } catch (_: RuntimeException) {
            // Keep the app-private recordings visible even if a media provider is unavailable.
        }

        privateVideoDirectory(context).listFiles()
            ?.asSequence()
            ?.filter { it.isFile && it.name.startsWith(VIDEO_PREFIX, ignoreCase = true) && it.extension.equals("mp4", true) }
            ?.forEach { file ->
                videos += RecordedVideo(
                    uri = Uri.fromFile(file),
                    displayName = file.name,
                    modifiedMillis = file.lastModified(),
                    sizeBytes = file.length(),
                    durationMillis = readDuration(file),
                    privateFile = file
                )
            }

        return videos.sortedByDescending { it.modifiedMillis }
    }

    fun playableUri(context: Context, video: RecordedVideo): Uri = video.privateFile?.let { file ->
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } ?: video.uri

    fun deleteVideo(context: Context, video: RecordedVideo): Boolean = try {
        video.privateFile?.delete() ?: (context.contentResolver.delete(video.uri, null, null) > 0)
    } catch (_: Exception) {
        false
    }

    /** Keeps the app-owned filename prefix so renamed clips remain visible in ShadowCam. */
    fun renameVideo(context: Context, video: RecordedVideo, requestedName: String): Boolean {
        val stem = requestedName.trim().removeSuffixIgnoreCase(".mp4")
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .trim('.')
        if (stem.isBlank()) return false
        val newName = "$VIDEO_PREFIX$stem.mp4"
        return try {
            val privateFile = video.privateFile
            if (privateFile != null) {
                val destination = File(privateFile.parentFile, newName)
                !destination.exists() && privateFile.renameTo(destination)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, newName) }
                context.contentResolver.update(video.uri, values, null, null) > 0
            } else {
                @Suppress("DEPRECATION")
                val pathColumn = MediaStore.Video.Media.DATA
                val oldPath = context.contentResolver.query(video.uri, arrayOf(pathColumn), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                    ?: return false
                val source = File(oldPath)
                val destination = File(source.parentFile, newName)
                if (destination.exists() || !source.renameTo(destination)) return false
                MediaScannerConnection.scanFile(context, arrayOf(destination.absolutePath), arrayOf("video/mp4"), null)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun String.removeSuffixIgnoreCase(suffix: String): String =
        if (endsWith(suffix, ignoreCase = true)) dropLast(suffix.length) else this

    /** Moves app-owned public recordings into app-specific storage before hiding the gallery album. */
    fun movePublicVideosToPrivate(context: Context): Boolean {
        val resolver = context.contentResolver
        val directory = privateVideoDirectory(context)
        if (!directory.exists() && !directory.mkdirs()) return false
        var success = true
        val projection = mutableListOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.SIZE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection += MediaStore.MediaColumns.OWNER_PACKAGE_NAME
        } else {
            @Suppress("DEPRECATION")
            projection += MediaStore.Video.Media.DATA
        }
        try {
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection.toTypedArray(),
                "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?",
                arrayOf("ShadowCam%"),
                null
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val ownerColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.MediaColumns.OWNER_PACKAGE_NAME)
                } else -1
                @Suppress("DEPRECATION")
                val legacyPathColumn = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) cursor.getColumnIndex(MediaStore.Video.Media.DATA) else -1
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameColumn) ?: continue
                    if (!name.startsWith(VIDEO_PREFIX, ignoreCase = true)) continue
                    if (ownerColumn >= 0 && cursor.getString(ownerColumn) != context.packageName) continue
                    if (legacyPathColumn >= 0 && !isShadowCamPublicPath(cursor.getString(legacyPathColumn))) continue
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cursor.getLong(idColumn))
                    val expectedSize = cursor.getLong(sizeColumn)
                    val destination = uniqueFile(directory, name)
                    val temp = File(directory, ".${destination.name}.moving")
                    try {
                        val input = resolver.openInputStream(uri) ?: throw IllegalStateException("Cannot read video")
                        input.use { source -> FileOutputStream(temp).use { output -> source.copyTo(output) } }
                        if (temp.length() == 0L || (expectedSize > 0L && temp.length() != expectedSize)) {
                            temp.delete()
                            success = false
                            continue
                        }
                        if (!temp.renameTo(destination)) {
                            temp.delete()
                            success = false
                            continue
                        }
                        if (resolver.delete(uri, null, null) <= 0) success = false
                    } catch (_: Exception) {
                        temp.delete()
                        success = false
                    }
                }
            }
        } catch (_: Exception) {
            return false
        }
        return success
    }

    /** Returns private recordings to the selected shared media folder. */
    fun movePrivateVideosToPublic(context: Context, publicRoot: String): Boolean {
        val files = privateVideoDirectory(context).listFiles()
            ?.filter { it.isFile && it.name.startsWith(VIDEO_PREFIX, ignoreCase = true) && it.extension.equals("mp4", true) }
            ?: return true
        var success = true
        for (source in files) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                var insertedUri: Uri? = null
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Video.Media.DISPLAY_NAME, source.name)
                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                        put(MediaStore.Video.Media.RELATIVE_PATH, "$publicRoot/ShadowCam/")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                    insertedUri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("Cannot create media item")
                    val output = context.contentResolver.openOutputStream(insertedUri, "w")
                        ?: throw IllegalStateException("Cannot write media item")
                    val copiedBytes = source.inputStream().use { input -> output.use { input.copyTo(it) } }
                    if (copiedBytes != source.length()) throw IllegalStateException("Incomplete video copy")
                    val publish = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                    if (context.contentResolver.update(insertedUri, publish, null, null) <= 0) {
                        throw IllegalStateException("Cannot publish media item")
                    }
                    if (!source.delete()) success = false
                } catch (_: Exception) {
                    insertedUri?.let { context.contentResolver.delete(it, null, null) }
                    success = false
                }
            } else {
                try {
                    val destinationDir = Environment.getExternalStoragePublicDirectory("$publicRoot/ShadowCam")
                    if (!destinationDir.exists() && !destinationDir.mkdirs()) throw IllegalStateException("Cannot create folder")
                    val destination = uniqueFile(destinationDir, source.name)
                    source.inputStream().use { input -> FileOutputStream(destination).use { input.copyTo(it) } }
                    if (destination.length() != source.length()) throw IllegalStateException("Incomplete copy")
                    MediaScannerConnection.scanFile(context, arrayOf(destination.absolutePath), arrayOf("video/mp4"), null)
                    if (!source.delete()) success = false
                } catch (_: Exception) {
                    success = false
                }
            }
        }
        return success
    }

    private fun uniqueFile(directory: File, name: String): File {
        val original = File(directory, name)
        if (!original.exists()) return original
        val stem = original.nameWithoutExtension
        val extension = original.extension
        var index = 1
        var candidate: File
        do {
            candidate = File(directory, "${stem}_$index.$extension")
            index++
        } while (candidate.exists())
        return candidate
    }

    @Suppress("DEPRECATION")
    private fun isShadowCamPublicPath(path: String?): Boolean = path?.replace('\\', '/')?.let { normalized ->
        normalized.contains("/${Environment.DIRECTORY_MOVIES}/ShadowCam/") ||
            normalized.contains("/${Environment.DIRECTORY_DCIM}/ShadowCam/")
    } == true

    private fun readDuration(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            retriever.release()
        }
    }
}
