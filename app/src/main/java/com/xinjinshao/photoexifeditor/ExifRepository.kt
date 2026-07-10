package com.xinjinshao.photoexifeditor

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

data class ExifData(
    val dateTime: String = "",
    val latitude: String = "",
    val longitude: String = "",
    val make: String = "",
    val model: String = "",
    val description: String = "",
)

enum class ExifField { DATE_TIME, GPS, MAKE, MODEL, DESCRIPTION }

data class FolderScan(val firstImage: Uri?, val imageCount: Int)

class ExifRepository(private val context: Context) {
    suspend fun read(uri: Uri): Result<ExifData> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")!!.use { descriptor ->
                val exif = ExifInterface(descriptor.fileDescriptor)
                val gps = exif.latLong
                ExifData(
                    dateTime = toDisplayDateTime(
                        exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                            ?: exif.getAttribute(ExifInterface.TAG_DATETIME) ?: "",
                    ),
                    latitude = gps?.get(0)?.toString() ?: "",
                    longitude = gps?.get(1)?.toString() ?: "",
                    make = exif.getAttribute(ExifInterface.TAG_MAKE) ?: "",
                    model = exif.getAttribute(ExifInterface.TAG_MODEL) ?: "",
                    description = exif.getAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION) ?: "",
                )
            }
        }
    }

    suspend fun write(
        uri: Uri,
        data: ExifData,
        fields: Set<ExifField> = ExifField.entries.toSet(),
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "rw")!!.use { descriptor ->
                val exif = ExifInterface(descriptor.fileDescriptor)
                if (ExifField.DATE_TIME in fields) {
                    val date = data.dateTime.trim().takeIf { it.isNotEmpty() }?.let(::toExifDateTime)
                    exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, date)
                    exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, date)
                    exif.setAttribute(ExifInterface.TAG_DATETIME, date)
                }
                if (ExifField.MAKE in fields) exif.setAttribute(ExifInterface.TAG_MAKE, data.make.trim().ifEmpty { null })
                if (ExifField.MODEL in fields) exif.setAttribute(ExifInterface.TAG_MODEL, data.model.trim().ifEmpty { null })
                if (ExifField.DESCRIPTION in fields) exif.setAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION, data.description.trim().ifEmpty { null })
                if (ExifField.GPS in fields) {
                    val lat = data.latitude.toDoubleOrNull()
                    val lon = data.longitude.toDoubleOrNull()
                    if (lat != null && lon != null) exif.setLatLong(lat, lon)
                    else if (data.latitude.isBlank() && data.longitude.isBlank()) {
                        exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE, null)
                        exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, null)
                        exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, null)
                        exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, null)
                    }
                }
                exif.saveAttributes()
            }
        }
    }

    suspend fun scanFolder(treeUri: Uri): Result<FolderScan> = withContext(Dispatchers.IO) {
        runCatching {
            var count = 0
            var firstName: String? = null
            var firstUri: Uri? = null
            queryImages(treeUri) { name, uri ->
                count++
                if (firstName == null || name.compareTo(firstName!!, ignoreCase = true) < 0) {
                    firstName = name
                    firstUri = uri
                }
            }
            FolderScan(firstUri, count)
        }
    }

    suspend fun imageUrisInFolder(treeUri: Uri): Result<List<Uri>> = withContext(Dispatchers.IO) {
        runCatching {
            buildList { queryImages(treeUri) { _, uri -> add(uri) } }
        }
    }

    private inline fun queryImages(treeUri: Uri, onImage: (String, Uri) -> Unit) {
        val resolver = context.contentResolver
        val parentId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val mime = cursor.getString(mimeIndex).orEmpty()
                if (!mime.startsWith("image/")) continue
                val id = cursor.getString(idIndex)
                val name = cursor.getString(nameIndex).orEmpty()
                onImage(name, DocumentsContract.buildDocumentUriUsingTree(treeUri, id))
            }
        }
    }

    private fun toDisplayDateTime(value: String): String = convertDateTime(
        value = value,
        source = "yyyy:MM:dd HH:mm:ss",
        target = "yyyy-MM-dd HH:mm:ss",
    )

    private fun toExifDateTime(value: String): String = convertDateTime(
        value = value,
        source = "yyyy-MM-dd HH:mm:ss",
        target = "yyyy:MM:dd HH:mm:ss",
    )

    private fun convertDateTime(value: String, source: String, target: String): String = try {
        LocalDateTime.parse(value, DateTimeFormatter.ofPattern(source))
            .format(DateTimeFormatter.ofPattern(target))
    } catch (_: DateTimeParseException) {
        value
    }
}
