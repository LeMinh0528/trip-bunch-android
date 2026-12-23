package com.capybanana.tripbunch.feature.trips.qr

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File

/**
 * "Chia sẻ ảnh QR" (SCR-028): a PNG with the QR of [url] and [tripTitle] under it, black on white like the screen,
 * shared through the module's FileProvider (`<applicationId>.tripqr`, cache dir, overwritten each time).
 * ponytail: rendered on the main thread (~1 MP, tens of ms); move to a background dispatcher if it ever janks.
 */
internal fun Context.shareQrImage(url: String, tripTitle: String, chooserTitle: String) {
    val matrix = QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0))
    val qrSize = IMAGE_WIDTH - 2 * PADDING
    val cell = qrSize.toFloat() / matrix.width
    val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = TITLE_SIZE
        typeface = Typeface.DEFAULT_BOLD
    }
    val title = StaticLayout.Builder.obtain(tripTitle, 0, tripTitle.length, text, qrSize)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setMaxLines(TITLE_MAX_LINES)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build()
    val bitmap = Bitmap.createBitmap(IMAGE_WIDTH, PADDING + qrSize + PADDING / 2 + title.height + PADDING, Bitmap.Config.ARGB_8888)
    Canvas(bitmap).apply {
        drawColor(Color.WHITE)
        val dark = Paint().apply { color = Color.BLACK }
        for (x in 0 until matrix.width) {
            for (y in 0 until matrix.height) {
                if (matrix[x, y]) drawRect(PADDING + x * cell, PADDING + y * cell, PADDING + (x + 1) * cell, PADDING + (y + 1) * cell, dark)
            }
        }
        translate(PADDING.toFloat(), (PADDING + qrSize + PADDING / 2).toFloat())
        title.draw(this)
    }
    val file = File(cacheDir, "trip_qr/trip-qr.png").apply { parentFile?.mkdirs() }
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()
    val uri = FileProvider.getUriForFile(this, "$packageName.tripqr", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private const val IMAGE_WIDTH = 1080
private const val PADDING = 96
private const val TITLE_SIZE = 56f
private const val TITLE_MAX_LINES = 2
