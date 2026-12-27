/*
 * 糯糯（NuoNuo）- 直链分享、批量链接提取与二维码工具
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.widget.Toast
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import io.github.moirania.nuonuoparse.ui.parse.YtDlpFormat

object DirectLinkHelper {

    private val urlRegex = Regex("""https?://[^\s，。；、""''<>「」（）()【】\[\]]{4,2048}""", RegexOption.IGNORE_CASE)

    /** 从整段分享文案里提取所有 http(s) 链接并去重，保持出现顺序。 */
    fun extractUrls(text: String): List<String> {
        val seen = LinkedHashSet<String>()
        for (m in urlRegex.findAll(text)) {
            val cleaned = m.value.trimEnd('.', ',', ';', ':', '!', '?', '，', '。', '！', '？', '、', ')', '）', ']', '】')
            if (cleaned.length > 8) seen.add(cleaned)
        }
        return seen.toList()
    }

    fun createQrBitmap(content: String, size: Int = 640): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8",
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            val pixels = IntArray(size * size)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    pixels[y * size + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        }.getOrNull()
    }

    fun copyToClipboard(context: Context, text: String, toastMessage: String = "已复制到剪贴板") {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("nuonuo", text))
        if (toastMessage.isNotBlank()) {
            Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
        }
    }

    const val SHARE_EXPIRY_REMINDER = "直链有时效与防盗链限制，分享后请提醒对方尽快下载"

    /** 分享解析出的直链，并在调起系统分享面板后弹提示提醒对方尽快下载。 */
    fun shareDirectLink(context: Context, text: String, chooserTitle: String = "分享直链") {
        shareText(context, text, chooserTitle)
        Toast.makeText(context, SHARE_EXPIRY_REMINDER, Toast.LENGTH_LONG).show()
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "分享") {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "糯糯解析分享")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(send, chooserTitle)
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /** 清晰度标签，例如「1080p · MP4 · 含音轨」。 */
    fun formatLabel(fmt: YtDlpFormat): String {
        val res = when {
            fmt.height > 0 -> "${fmt.height}p"
            fmt.formatNote.isNotBlank() -> fmt.formatNote
            fmt.hasVideo -> "视频"
            else -> "音频"
        }
        val sound = when {
            fmt.hasVideo && fmt.hasAudio -> "含声音"
            fmt.hasVideo -> "仅视频轨(无声)"
            else -> "音频"
        }
        return "$res · ${fmt.ext.uppercase()} · $sound"
    }

    /**
     * 按清晰度偏好排序：优先不超过上限的格式（越接近上限越好），无符合项时再回落到更高清晰度中最低的。
     */
    fun sortFormatsByPreference(formats: List<YtDlpFormat>, maxHeight: Int): List<YtDlpFormat> {
        if (maxHeight <= 0) return formats.sortedWith(
            compareByDescending<YtDlpFormat> { it.height }.thenByDescending { it.filesize }
        )
        return formats.sortedWith(
            compareBy<YtDlpFormat> { fmt ->
                when {
                    fmt.height <= 0 -> 1
                    fmt.height <= maxHeight -> 0
                    else -> 2
                }
            }.thenByDescending { if (it.height <= maxHeight && it.height > 0) it.height else 0 }
                .thenBy { if (it.height > maxHeight && it.height > 0) it.height else Int.MAX_VALUE }
                .thenByDescending { it.filesize },
        )
    }

    /** 从相册图片解码二维码（自动缩放防 OOM，支持深色反色二维码）。 */
    fun decodeQrFromUri(context: Context, uri: android.net.Uri): String? {
        val bmp = context.contentResolver.openInputStream(uri)?.use { input ->
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeStream(input, null, opts)
            val w = opts.outWidth
            val h = opts.outHeight
            if (w <= 0 || h <= 0) return null
            var sample = 1
            while (maxOf(w, h) / sample > 1600) sample *= 2
            val opts2 = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { s2 ->
                android.graphics.BitmapFactory.decodeStream(s2, null, opts2)
            }
        } ?: return null

        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val hints = mapOf<com.google.zxing.DecodeHintType, Any>(
            com.google.zxing.DecodeHintType.TRY_HARDER to true,
            com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        )
        val source = com.google.zxing.RGBLuminanceSource(w, h, pixels)
        val normal = com.google.zxing.common.HybridBinarizer(source)
        val result = runCatching {
            com.google.zxing.MultiFormatReader().decode(com.google.zxing.BinaryBitmap(normal), hints)
        }.getOrElse {
            runCatching {
                val inv = com.google.zxing.common.HybridBinarizer(com.google.zxing.InvertedLuminanceSource(source))
                com.google.zxing.MultiFormatReader().decode(com.google.zxing.BinaryBitmap(inv), hints)
            }.getOrNull()
        }
        return result?.text?.takeIf { it.isNotBlank() }
    }
}
