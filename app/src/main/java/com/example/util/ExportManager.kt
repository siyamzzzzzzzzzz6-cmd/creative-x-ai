package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ExportManager {

    private fun exportsDir(context: Context): File {
        val dir = File(context.filesDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportBitmap(
        context: Context,
        bitmap: Bitmap,
        baseName: String,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG
    ): Result<File> = runCatching {
        val ext = if (format == Bitmap.CompressFormat.JPEG) "jpg" else "png"
        val safeName = baseName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "creative_export" }
        val file = File(exportsDir(context), "${safeName}_${System.currentTimeMillis()}.$ext")
        FileOutputStream(file).use { out ->
            bitmap.compress(format, 95, out)
        }
        file
    }

    fun exportBitmapAsPdf(
        context: Context,
        bitmap: Bitmap,
        title: String,
        baseName: String
    ): Result<File> = runCatching {
        val safeName = baseName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "creative_doc" }
        val file = File(exportsDir(context), "${safeName}_${System.currentTimeMillis()}.pdf")
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(1080, 1440, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        canvas.drawColor(android.graphics.Color.parseColor("#08090D"))
        val titlePaint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 42f
            isFakeBoldText = true
            isAntiAlias = true
        }
        canvas.drawText(title.take(45), 60f, 90f, titlePaint)
        val scaled = Bitmap.createScaledBitmap(bitmap, 960, 960, true)
        canvas.drawBitmap(scaled, 60f, 150f, null)
        val footerPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#A1A1AA")
            textSize = 24f
            isAntiAlias = true
        }
        canvas.drawText("Exported from CREATIVE X AI Studio", 60f, 1370f, footerPaint)
        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        file
    }

    fun exportTextFile(
        context: Context,
        content: String,
        baseName: String,
        extension: String
    ): Result<File> = runCatching {
        val safeName = baseName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "creative_asset" }
        val file = File(exportsDir(context), "${safeName}_${System.currentTimeMillis()}.$extension")
        file.writeText(content, Charsets.UTF_8)
        file
    }

    fun exportAudioBytes(
        context: Context,
        audioBytes: ByteArray,
        baseName: String,
        extension: String = "mp3"
    ): Result<File> = runCatching {
        val safeName = baseName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "voiceover" }
        val file = File(exportsDir(context), "${safeName}_${System.currentTimeMillis()}.$extension")
        FileOutputStream(file).use { out ->
            out.write(audioBytes)
        }
        file
    }

    fun exportWavBytes(
        context: Context,
        pcmSamples: ShortArray,
        sampleRate: Int,
        baseName: String
    ): Result<File> = runCatching {
        val safeName = baseName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "audio_track" }
        val file = File(exportsDir(context), "${safeName}_${System.currentTimeMillis()}.wav")
        val byteData = ByteArray(pcmSamples.size * 2)
        for (i in pcmSamples.indices) {
            val v = pcmSamples[i].toInt()
            byteData[i * 2] = (v and 0xFF).toByte()
            byteData[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
        }
        val dataSize = byteData.size
        val totalDataLen = dataSize + 36
        val byteRate = sampleRate * 2
        val header = byteArrayOf(
            'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
            (totalDataLen and 0xFF).toByte(),
            ((totalDataLen shr 8) and 0xFF).toByte(),
            ((totalDataLen shr 16) and 0xFF).toByte(),
            ((totalDataLen shr 24) and 0xFF).toByte(),
            'W'.code.toByte(), 'A'.code.toByte(), 'V'.code.toByte(), 'E'.code.toByte(),
            'f'.code.toByte(), 'm'.code.toByte(), 't'.code.toByte(), ' '.code.toByte(),
            16, 0, 0, 0, 1, 0, 1, 0,
            (sampleRate and 0xFF).toByte(),
            ((sampleRate shr 8) and 0xFF).toByte(),
            ((sampleRate shr 16) and 0xFF).toByte(),
            ((sampleRate shr 24) and 0xFF).toByte(),
            (byteRate and 0xFF).toByte(),
            ((byteRate shr 8) and 0xFF).toByte(),
            ((byteRate shr 16) and 0xFF).toByte(),
            ((byteRate shr 24) and 0xFF).toByte(),
            2, 0, 16, 0,
            'd'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte(), 'a'.code.toByte(),
            (dataSize and 0xFF).toByte(),
            ((dataSize shr 8) and 0xFF).toByte(),
            ((dataSize shr 16) and 0xFF).toByte(),
            ((dataSize shr 24) and 0xFF).toByte()
        )
        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(byteData)
        }
        file
    }

    fun shareExportedFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export ${file.name}"))
    }
}
