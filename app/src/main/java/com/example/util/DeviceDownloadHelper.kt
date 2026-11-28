package com.example.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface DeviceDownloadOutcome {
    data class SavedToDownloads(val fileName: String) : DeviceDownloadOutcome
    data class RequiresSafPicker(val suggestedFileName: String) : DeviceDownloadOutcome
    data class Error(val message: String) : DeviceDownloadOutcome
}

object DeviceDownloadHelper {

    fun buildTimestampedJsonFilename(nowMillis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(nowMillis))
        return "wordnote_kelimeler_$stamp.json"
    }

    fun saveJsonToDownloads(
        context: Context,
        jsonContent: String,
        fileName: String = buildTimestampedJsonFilename()
    ): DeviceDownloadOutcome {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return DeviceDownloadOutcome.RequiresSafPicker(fileName)
        }

        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/json")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return DeviceDownloadOutcome.Error("İndirilenler klasöründe dosya oluşturulamadı.")

            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    stream.write(jsonContent.toByteArray(Charsets.UTF_8))
                    stream.flush()
                } ?: return DeviceDownloadOutcome.Error("Dosya akışı açılamadı.")

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                DeviceDownloadOutcome.SavedToDownloads(fileName)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                DeviceDownloadOutcome.Error("Dosya yazılamadı: ${e.localizedMessage ?: "Bilinmeyen hata"}")
            }
        } catch (e: Exception) {
            DeviceDownloadOutcome.Error("İndirme başarısız: ${e.localizedMessage ?: "Bilinmeyen hata"}")
        }
    }
}
