package com.veloplayer.app.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MediaScanner {

    suspend fun scanVideos(context: Context): List<LocalVideo> = withContext(Dispatchers.IO) {
        val result = mutableListOf<LocalVideo>()
        val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.TITLE)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.BUCKET_ID)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            add(MediaStore.Video.Media.DATA)
        }.toTypedArray()

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)

                while (cursor.moveToNext()) {
                    val idLong = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, idLong)
                    val displayName = cursor.getString(nameCol).orEmpty().ifBlank { "Video $idLong" }
                    val titleRaw = if (titleCol >= 0) cursor.getString(titleCol).orEmpty() else ""
                    val title = titleRaw.ifBlank { displayName.substringBeforeLast('.') }
                    val durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val width = if (widthCol >= 0) cursor.getInt(widthCol).coerceAtLeast(0) else 0
                    val height = if (heightCol >= 0) cursor.getInt(heightCol).coerceAtLeast(0) else 0
                    val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol).coerceAtLeast(0L) else 0L
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else "video/*"
                    val bucketId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol).orEmpty() else "default"
                    val folderName = if (bucketNameCol >= 0) cursor.getString(bucketNameCol).orEmpty().ifBlank { "Internal" } else "Internal"
                    val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""

                    if (sizeBytes == 0L && durationMs == 0L) continue

                    result.add(
                        LocalVideo(
                            id = "local_$idLong",
                            uri = contentUri.toString(),
                            title = title,
                            displayName = displayName,
                            folderName = folderName,
                            bucketId = bucketId,
                            durationMs = durationMs,
                            sizeBytes = sizeBytes,
                            width = width,
                            height = height,
                            dateAddedSec = dateAdded,
                            mimeType = mime.ifBlank { "video/*" },
                            path = path
                        )
                    )
                }
            }
        }
        result
    }

    fun groupFolders(videos: List<LocalVideo>): List<VideoFolder> {
        return videos.groupBy { it.bucketId }
            .map { (bucketId, list) ->
                VideoFolder(
                    bucketId = bucketId,
                    name = list.firstOrNull()?.folderName ?: "Videos",
                    videoCount = list.size,
                    totalSizeBytes = list.sumOf { it.sizeBytes },
                    previewUri = list.firstOrNull()?.uri.orEmpty()
                )
            }
            .sortedByDescending { it.videoCount }
    }
}
