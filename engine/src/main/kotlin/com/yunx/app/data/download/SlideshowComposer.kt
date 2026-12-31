/*
 * 糯糯（NuoNuo）- 图文轮播合成视频
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.yunx.app.data.download

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import com.yunx.app.data.network.HttpClients
import com.yunx.app.data.network.video.VideoHttp
import com.yunx.app.data.prefs.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 图文轮播视频的纯计算参数（不依赖 MediaCodec，可单元测试）。
 *
 * 规则：每张图片停留 [IMAGE_DURATION_MS]（2.5 秒），30fps，共 [FRAMES_PER_IMAGE] 帧；
 * 画布按第一张图比例生成，长边不超过 1920、短边不超过 1080，尺寸对齐到 16 的倍数
 * （部分硬件 H.264 编码器对非 16 对齐尺寸会直接 configure 失败）。
 */
object SlideshowSpec {
    const val FPS = 30
    const val FRAMES_PER_IMAGE = 75
    const val IMAGE_DURATION_MS = 2500L
    const val MAX_LONG_SIDE = 1920
    const val MAX_SHORT_SIDE = 1080
    const val MIN_LONG_SIDE = 720
    const val VIDEO_BITRATE_MIN = 1_500_000
    const val VIDEO_BITRATE_MAX = 10_000_000
    const val AUDIO_BITRATE = 128_000

    fun totalFrames(imageCount: Int): Int = imageCount.coerceAtLeast(0) * FRAMES_PER_IMAGE

    fun durationUs(imageCount: Int): Long = totalFrames(imageCount) * 1_000_000L / FPS

    /** 依据第一张图片宽高计算输出画布尺寸（偶数且 16 对齐；小图会适度放大到长边 720） */
    fun targetSize(srcWidth: Int, srcHeight: Int): Pair<Int, Int> {
        val w = srcWidth.coerceAtLeast(1)
        val h = srcHeight.coerceAtLeast(1)
        val portrait = h >= w
        val maxW = if (portrait) MAX_SHORT_SIDE else MAX_LONG_SIDE
        val maxH = if (portrait) MAX_LONG_SIDE else MAX_SHORT_SIDE
        var scale = min(maxW.toFloat() / w, maxH.toFloat() / h)
        val longSide = max(w, h)
        if (longSide * scale < MIN_LONG_SIDE) {
            scale = MIN_LONG_SIDE.toFloat() / longSide
        }
        scale = min(scale, min(maxW.toFloat() / w, maxH.toFloat() / h))
        val tw = align16((w * scale).roundToInt().coerceAtLeast(16))
        val th = align16((h * scale).roundToInt().coerceAtLeast(16))
        return tw to th
    }

    fun videoBitrate(width: Int, height: Int): Int =
        (width.toLong() * height.toLong() * 4L)
            .coerceIn(VIDEO_BITRATE_MIN.toLong(), VIDEO_BITRATE_MAX.toLong())
            .toInt()

    fun audioTargetFrames(durationUs: Long, sampleRate: Int): Long =
        durationUs.coerceAtLeast(0L) * sampleRate.coerceAtLeast(1) / 1_000_000L

    fun audioTargetBytes(durationUs: Long, sampleRate: Int, channels: Int): Long =
        audioTargetFrames(durationUs, sampleRate) * channels.coerceAtLeast(1) * 2L

    /** 产物文件名：`<清洗后的标题>_轮播.mp4`，标题为空时用「图文」兜底 */
    fun outputFileName(title: String): String {
        val base = DownloadPathPolicy.sanitizeName(title)
            .removeSuffix(".mp4")
            .removeSuffix(".MP4")
            .take(60)
            .trim()
            .ifBlank { "图文" }
        return "${base}_轮播.mp4"
    }

    private fun align16(v: Int): Int = (v / 16 * 16).coerceAtLeast(16)
}

/**
 * 图文轮播合成视频（手机本地 MediaCodec，不依赖 ffmpeg）：
 *
 * 1. 按顺序下载图片（带平台请求头）；
 * 2. 用 MediaCodec 把图片编码成 H.264 视频轨（MP4）；
 * 3. 可选：下载作品原声，解码成 PCM 后重新编码为 AAC 音轨（MP4/M4A），按视频时长循环/截断；
 * 4. 用 [DashMuxer] 把视频轨与 AAC 音轨合轨成标准 MP4；
 * 5. 保存到 `Download/糯糯/`（遵循设置页的自定义保存目录）。
 *
 * 无 BGM 或原声处理失败时仍会产出无声视频，并在 [Result.message] 里说明原因。
 */
object SlideshowComposer {

    private const val TAG = "YunX-Slideshow"

    data class Request(
        val title: String,
        val images: List<String>,
        val imageHeaders: Map<String, String> = emptyMap(),
        val musicUrl: String = "",
        val musicHeaders: Map<String, String> = emptyMap(),
        /** 是否混入作品原声（用户可在结果页开关） */
        val includeMusic: Boolean = true,
        /** 可选显式文件名；空则按 [SlideshowSpec.outputFileName] 生成 */
        val fileName: String = "",
    )

    data class Progress(val stage: String, val fraction: Float)

    data class Result(
        val savedPath: String,
        val fileName: String,
        val audioIncluded: Boolean,
        val durationMs: Long,
        /** 非致命提示（例如「背景音乐处理失败，已生成无声视频」） */
        val message: String = "",
    )

    suspend fun composeAndSave(
        context: Context,
        request: Request,
        onProgress: (Progress) -> Unit = {},
    ): Result = withContext(Dispatchers.IO) {
        if (request.images.isEmpty()) throw IllegalStateException("没有可用的图片，无法合成视频")
        val workDir = File(context.cacheDir, "slideshow_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val imageFiles = ArrayList<File>(request.images.size)
            request.images.forEachIndexed { index, url ->
                coroutineContext.ensureActive()
                onProgress(
                    Progress(
                        "正在下载图片 ${index + 1}/${request.images.size}…",
                        0.05f + 0.25f * index / request.images.size,
                    )
                )
                val dest = File(workDir, "img_$index")
                downloadWithRetry(url, request.imageHeaders, dest)
                imageFiles += dest
            }

            val videoFile = File(workDir, "video.mp4")
            onProgress(Progress("正在编码画面（H.264）…", 0.32f))
            encodeVideo(imageFiles, videoFile) { done, total ->
                onProgress(
                    Progress(
                        "正在编码画面 $done/$total…",
                        0.32f + 0.38f * done / total.coerceAtLeast(1),
                    )
                )
            }

            var audioIncluded = false
            var note = ""
            var finalFile: File = videoFile
            if (request.includeMusic) {
                if (request.musicUrl.isBlank()) {
                    note = "未获取到作品原声，已生成无声视频"
                } else {
                    try {
                        onProgress(Progress("正在下载背景音乐…", 0.72f))
                        val musicSrc = File(workDir, "music_src")
                        downloadWithRetry(request.musicUrl, request.musicHeaders, musicSrc)
                        onProgress(Progress("正在处理背景音乐（AAC）…", 0.78f))
                        val audioFile = File(workDir, "audio.m4a")
                        transcodeToAac(musicSrc, audioFile, SlideshowSpec.durationUs(imageFiles.size))
                        onProgress(Progress("正在合并音视频…", 0.88f))
                        val muxed = File(workDir, "final.mp4")
                        if (DashMuxer.mux(videoFile, audioFile, muxed)) {
                            audioIncluded = true
                            finalFile = muxed
                        } else {
                            note = "音视频合并失败，已生成无声视频"
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        Log.w(TAG, "背景音乐处理失败，回退无声视频: ${e.message}")
                        note = "背景音乐处理失败（${e.message ?: "未知原因"}），已生成无声视频"
                    }
                }
            } else {
                note = "已按你的选择生成无声视频"
            }

            onProgress(Progress("正在保存到 Download/糯糯/…", 0.95f))
            val fileName = request.fileName.ifBlank { SlideshowSpec.outputFileName(request.title) }
            val safeName = DownloadPathPolicy.sanitizeName(fileName).let {
                if (it.endsWith(".mp4", ignoreCase = true)) it else "$it.mp4"
            }
            val saved = DownloadSaver.save(
                context = context,
                fileName = safeName,
                source = finalFile,
                targetDirUri = SettingsRepository(context).downloadDirUri,
            ) ?: throw IllegalStateException("保存失败，请检查存储空间或下载目录权限")
            onProgress(Progress("合成完成", 1f))
            Result(
                savedPath = saved,
                fileName = safeName,
                audioIncluded = audioIncluded,
                durationMs = imageFiles.size * SlideshowSpec.IMAGE_DURATION_MS,
                message = note,
            )
        } finally {
            runCatching { workDir.deleteRecursively() }
        }
    }

    // ------------------------------------------------------------------ 下载

    private fun downloadWithRetry(url: String, headers: Map<String, String>, dest: File) {
        val target = VideoHttp.secureUrl(url)
        var last: Throwable? = null
        repeat(2) {
            try {
                downloadToFile(target, headers, dest)
                return
            } catch (e: Throwable) {
                last = e
                runCatching { dest.delete() }
            }
        }
        throw IllegalStateException(last?.message?.takeIf { it.isNotBlank() } ?: "资源下载失败", last)
    }

    private fun downloadToFile(url: String, headers: Map<String, String>, dest: File) {
        val builder = okhttp3.Request.Builder().url(url).get()
        headers.forEach { (key, value) -> if (value.isNotBlank()) builder.header(key, value) }
        HttpClients.downloadClient().newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("响应为空")
            dest.parentFile?.mkdirs()
            body.byteStream().use { input ->
                FileOutputStream(dest).use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        total += n
                    }
                    if (total <= 0L) throw IllegalStateException("响应为空")
                }
            }
        }
    }

    // ------------------------------------------------------------------ 视频编码

    private class YuvFrame(val y: ByteArray, val u: ByteArray, val v: ByteArray)

    private fun encodeVideo(
        images: List<File>,
        outFile: File,
        onImageEncoded: (Int, Int) -> Unit,
    ) {
        val bounds = decodeBounds(images.first())
            ?: throw IllegalStateException("第一张图片无法读取")
        val (width, height) = SlideshowSpec.targetSize(bounds.first, bounds.second)
        val fps = SlideshowSpec.FPS
        val framesPerImage = SlideshowSpec.FRAMES_PER_IMAGE
        val totalFrames = images.size * framesPerImage
        val codec = createVideoEncoder(width, height)
        val muxer = try {
            MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        } catch (e: Throwable) {
            runCatching { codec.release() }
            throw IllegalStateException("无法创建视频封装器：${e.message}", e)
        }
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()

        fun drain(endOfStream: Boolean): Boolean {
            val timeout = if (endOfStream) 10_000L else 0L
            var idleCount = 0
            while (true) {
                val outIndex = codec.dequeueOutputBuffer(bufferInfo, timeout)
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) return false
                        idleCount++
                        if (idleCount > 500) return false
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (muxerStarted) throw IllegalStateException("视频编码器格式重复变化")
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIndex >= 0 -> {
                        idleCount = 0
                        val outBuf = codec.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0 &&
                            bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0
                        ) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                        }
                        val flags = bufferInfo.flags
                        codec.releaseOutputBuffer(outIndex, false)
                        if (flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
                    }
                }
            }
        }

        try {
            codec.start()
            var frameIndex = 0
            images.forEachIndexed { imageIndex, file ->
                val bitmap = decodeCoverBitmap(file, width, height)
                    ?: throw IllegalStateException("第 ${imageIndex + 1} 张图片无法解码")
                val yuv = try {
                    bitmapToYuv(bitmap, width, height)
                } finally {
                    runCatching { bitmap.recycle() }
                }
                repeat(framesPerImage) {
                    var inputIndex = codec.dequeueInputBuffer(10_000L)
                    var spins = 0
                    while (inputIndex < 0) {
                        drain(false)
                        inputIndex = codec.dequeueInputBuffer(10_000L)
                        if (++spins > 200) throw IllegalStateException("视频编码器长时间没有空闲输入缓冲")
                    }
                    val image = codec.getInputImage(inputIndex)
                    var size = width * height * 3 / 2
                    if (image != null) {
                        writeYuvToImage(image, yuv, width, height)
                        runCatching { codec.getInputBuffer(inputIndex)?.capacity() }
                            .getOrNull()
                            ?.takeIf { it > 0 }
                            ?.let { size = it }
                    } else {
                        val inputBuffer = codec.getInputBuffer(inputIndex)
                            ?: throw IllegalStateException("视频编码器输入缓冲不可用")
                        inputBuffer.clear()
                        inputBuffer.put(yuv.y)
                        inputBuffer.put(yuv.u)
                        inputBuffer.put(yuv.v)
                        size = width * height * 3 / 2
                    }
                    val ptsUs = frameIndex * 1_000_000L / fps
                    codec.queueInputBuffer(inputIndex, 0, size, ptsUs, 0)
                    drain(false)
                    frameIndex++
                }
                onImageEncoded(imageIndex + 1, images.size)
            }

            var eosIndex = codec.dequeueInputBuffer(10_000L)
            var spins = 0
            while (eosIndex < 0) {
                drain(false)
                eosIndex = codec.dequeueInputBuffer(10_000L)
                if (++spins > 200) throw IllegalStateException("视频编码器无法提交结束帧")
            }
            codec.queueInputBuffer(
                eosIndex, 0, 0,
                totalFrames * 1_000_000L / fps,
                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
            )
            val deadline = System.currentTimeMillis() + 30_000L
            while (true) {
                val done = drain(true)
                if (done) break
                if (System.currentTimeMillis() > deadline) break
            }
            if (!muxerStarted) throw IllegalStateException("视频编码器没有输出画面")
            muxer.stop()
            if (outFile.length() <= 0L) throw IllegalStateException("视频编码结果为空")
        } catch (e: Throwable) {
            Log.e(TAG, "encodeVideo 失败: ${e.message}", e)
            runCatching { outFile.delete() }
            throw if (e is IllegalStateException) e else IllegalStateException("视频编码失败：${e.message}", e)
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { muxer.release() }
        }
    }

    private fun createVideoEncoder(width: Int, height: Int): MediaCodec {
        val candidates = intArrayOf(
            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible,
            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar,
            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar,
        )
        var lastError: Throwable? = null
        for (colorFormat in candidates) {
            val codec = try {
                MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            } catch (e: Throwable) {
                throw IllegalStateException("当前手机没有可用的 H.264 编码器", e)
            }
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, colorFormat)
                setInteger(MediaFormat.KEY_BIT_RATE, SlideshowSpec.videoBitrate(width, height))
                setInteger(MediaFormat.KEY_FRAME_RATE, SlideshowSpec.FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            try {
                codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                return codec
            } catch (e: Throwable) {
                lastError = e
                runCatching { codec.release() }
            }
        }
        throw IllegalStateException(
            "视频编码器初始化失败（${width}x$height）：${lastError?.message ?: "不支持的尺寸"}",
            lastError,
        )
    }

    private fun decodeBounds(file: File): Pair<Int, Int>? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null
        return options.outWidth to options.outHeight
    }

    /** 解码并按「铺满画布 + 居中裁切」绘制到目标尺寸，避免拉伸变形 */
    private fun decodeCoverBitmap(file: File, width: Int, height: Int): Bitmap? {
        val bounds = decodeBounds(file) ?: return null
        var sample = 1
        while (bounds.first / (sample * 2) >= width && bounds.second / (sample * 2) >= height) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val source = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.BLACK)
        val sw = source.width
        val sh = source.height
        val dstRatio = width.toFloat() / height
        val srcRatio = sw.toFloat() / sh
        val srcRect: Rect
        if (srcRatio > dstRatio) {
            val cropW = (sh * dstRatio).roundToInt().coerceIn(1, sw)
            val left = (sw - cropW) / 2
            srcRect = Rect(left, 0, left + cropW, sh)
        } else {
            val cropH = (sw / dstRatio).roundToInt().coerceIn(1, sh)
            val top = (sh - cropH) / 2
            srcRect = Rect(0, top, sw, top + cropH)
        }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(source, srcRect, Rect(0, 0, width, height), paint)
        runCatching { source.recycle() }
        return output
    }

    private fun bitmapToYuv(bitmap: Bitmap, width: Int, height: Int): YuvFrame {
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val y = ByteArray(width * height)
        val uvWidth = width / 2
        val uvHeight = height / 2
        val u = ByteArray(uvWidth * uvHeight)
        val v = ByteArray(uvWidth * uvHeight)
        var yIndex = 0
        for (row in 0 until height) {
            val base = row * width
            for (col in 0 until width) {
                val p = pixels[base + col]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val yy = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                y[yIndex++] = yy.coerceIn(0, 255).toByte()
            }
        }
        var uvIndex = 0
        for (row in 0 until uvHeight) {
            val row0 = (row * 2) * width
            val row1 = row0 + width
            for (col in 0 until uvWidth) {
                val c = col * 2
                var rSum = 0
                var gSum = 0
                var bSum = 0
                val p00 = pixels[row0 + c]
                val p01 = pixels[row0 + c + 1]
                val p10 = pixels[row1 + c]
                val p11 = pixels[row1 + c + 1]
                rSum += ((p00 shr 16) and 0xFF) + ((p01 shr 16) and 0xFF) +
                    ((p10 shr 16) and 0xFF) + ((p11 shr 16) and 0xFF)
                gSum += ((p00 shr 8) and 0xFF) + ((p01 shr 8) and 0xFF) +
                    ((p10 shr 8) and 0xFF) + ((p11 shr 8) and 0xFF)
                bSum += (p00 and 0xFF) + (p01 and 0xFF) + (p10 and 0xFF) + (p11 and 0xFF)
                val r = rSum / 4
                val g = gSum / 4
                val b = bSum / 4
                u[uvIndex] = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255).toByte()
                v[uvIndex] = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255).toByte()
                uvIndex++
            }
        }
        return YuvFrame(y, u, v)
    }

    private fun writeYuvToImage(image: android.media.Image, yuv: YuvFrame, width: Int, height: Int) {
        val yPlane = image.planes[0]
        val yBuf = yPlane.buffer
        val yRowStride = yPlane.rowStride
        val yPixelStride = yPlane.pixelStride
        for (row in 0 until height) {
            val srcBase = row * width
            val dstBase = row * yRowStride
            for (col in 0 until width) {
                yBuf.put(dstBase + col * yPixelStride, yuv.y[srcBase + col])
            }
        }
        val uvWidth = width / 2
        val uvHeight = height / 2
        val uPlane = image.planes[1]
        val uBuf = uPlane.buffer
        val uRowStride = uPlane.rowStride
        val uPixelStride = uPlane.pixelStride
        for (row in 0 until uvHeight) {
            val srcBase = row * uvWidth
            val dstBase = row * uRowStride
            for (col in 0 until uvWidth) {
                uBuf.put(dstBase + col * uPixelStride, yuv.u[srcBase + col])
            }
        }
        val vPlane = image.planes[2]
        val vBuf = vPlane.buffer
        val vRowStride = vPlane.rowStride
        val vPixelStride = vPlane.pixelStride
        for (row in 0 until uvHeight) {
            val srcBase = row * uvWidth
            val dstBase = row * vRowStride
            for (col in 0 until uvWidth) {
                vBuf.put(dstBase + col * vPixelStride, yuv.v[srcBase + col])
            }
        }
    }

    // ------------------------------------------------------------------ 音频转码

    /** 把任意平台原声（mp3 / m4a / aac 等）解码成 PCM，再编码为 AAC 的 `.m4a`（时长对齐视频） */
    private fun transcodeToAac(src: File, outFile: File, durationUs: Long) {
        val pcmFile = File(src.parentFile, "pcm_${System.currentTimeMillis()}.raw")
        try {
            val (sampleRate, channels) = decodeToPcm(src, pcmFile, durationUs)
            if (pcmFile.length() <= 0L) throw IllegalStateException("音频解码结果为空")
            encodePcmToAac(pcmFile, sampleRate, channels, durationUs, outFile)
        } finally {
            runCatching { pcmFile.delete() }
        }
    }

    private fun decodeToPcm(src: File, pcmFile: File, durationUs: Long): Pair<Int, Int> {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        try {
            extractor.setDataSource(src.absolutePath)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = f
                    break
                }
            }
            if (trackIndex < 0 || format == null) throw IllegalStateException("原声文件里没有音频轨")
            extractor.selectTrack(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: throw IllegalStateException("音频格式未知")
            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(format, null, null, 0)
            decoder.start()

            var sampleRate = format.intOr(MediaFormat.KEY_SAMPLE_RATE, 44100)
            var channels = format.intOr(MediaFormat.KEY_CHANNEL_COUNT, 2)
            var targetBytes = SlideshowSpec.audioTargetBytes(durationUs, sampleRate, channels)
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var written = 0L
            FileOutputStream(pcmFile).use { out ->
                while (!outputDone) {
                    if (!inputDone) {
                        val inIndex = decoder.dequeueInputBuffer(10_000L)
                        if (inIndex >= 0) {
                            val inBuf = decoder.getInputBuffer(inIndex)
                            if (inBuf == null) {
                                decoder.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val sampleSize = extractor.readSampleData(inBuf, 0)
                                if (sampleSize < 0) {
                                    decoder.queueInputBuffer(
                                        inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    inputDone = true
                                } else {
                                    val pts = extractor.sampleTime.coerceAtLeast(0L)
                                    decoder.queueInputBuffer(inIndex, 0, sampleSize, pts, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }
                    val outIndex = decoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val of = decoder.outputFormat
                        sampleRate = of.intOr(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                        channels = of.intOr(MediaFormat.KEY_CHANNEL_COUNT, channels)
                        if (channels !in 1..2) throw IllegalStateException("暂不支持 $channels 声道原声")
                        val encoding = of.intOr(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                        if (encoding != AudioFormat.ENCODING_PCM_16BIT) {
                            throw IllegalStateException("原声解码不是 16 位 PCM")
                        }
                        targetBytes = SlideshowSpec.audioTargetBytes(durationUs, sampleRate, channels)
                    } else if (outIndex >= 0) {
                        val outBuf = decoder.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0) {
                            val remain = targetBytes - written
                            if (remain > 0) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                val take = min(remain, bufferInfo.size.toLong()).toInt()
                                val bytes = ByteArray(take)
                                outBuf.get(bytes)
                                out.write(bytes)
                                written += take
                            }
                        }
                        val flags = bufferInfo.flags
                        decoder.releaseOutputBuffer(outIndex, false)
                        if (flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                        if (written >= targetBytes) outputDone = true
                    }
                }
            }
            val frameSize = channels * 2
            val aligned = written / frameSize * frameSize
            if (aligned <= 0L) throw IllegalStateException("原声解码为空")
            if (aligned != pcmFile.length()) {
                RandomAccessFile(pcmFile, "rw").use { it.setLength(aligned) }
            }
            return sampleRate to channels
        } catch (e: Throwable) {
            if (e is IllegalStateException) throw e
            throw IllegalStateException("原声解码失败：${e.message}", e)
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun encodePcmToAac(
        pcmFile: File,
        sampleRate: Int,
        channels: Int,
        durationUs: Long,
        outFile: File,
    ) {
        val frameSize = channels * 2
        val targetFrames = SlideshowSpec.audioTargetFrames(durationUs, sampleRate)
        val targetBytes = targetFrames * frameSize
        if (targetBytes <= 0L) throw IllegalStateException("视频时长无效")
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, SlideshowSpec.AUDIO_BITRATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }
        val encoder = try {
            MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        } catch (e: Throwable) {
            throw IllegalStateException("当前手机没有可用的 AAC 编码器", e)
        }
        val muxer = try {
            MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        } catch (e: Throwable) {
            runCatching { encoder.release() }
            throw IllegalStateException("无法创建音频封装器：${e.message}", e)
        }
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()

        fun drain(endOfStream: Boolean): Boolean {
            val timeout = if (endOfStream) 10_000L else 0L
            var idleCount = 0
            while (true) {
                val outIndex = encoder.dequeueOutputBuffer(bufferInfo, timeout)
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) return false
                        idleCount++
                        if (idleCount > 500) return false
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (muxerStarted) throw IllegalStateException("音频编码器格式重复变化")
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIndex >= 0 -> {
                        idleCount = 0
                        val outBuf = encoder.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0 &&
                            bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0
                        ) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                        }
                        val flags = bufferInfo.flags
                        encoder.releaseOutputBuffer(outIndex, false)
                        if (flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
                    }
                }
            }
        }

        val reader = PcmReader(pcmFile, frameSize)
        try {
            encoder.start()
            var fedBytes = 0L
            val chunkBytes = 4096
            while (fedBytes < targetBytes) {
                val want = min(chunkBytes.toLong(), targetBytes - fedBytes).toInt()
                val chunk = ByteArray(want)
                val read = reader.read(chunk, want)
                if (read <= 0) break
                var inputIndex = encoder.dequeueInputBuffer(10_000L)
                var spins = 0
                while (inputIndex < 0) {
                    drain(false)
                    inputIndex = encoder.dequeueInputBuffer(10_000L)
                    if (++spins > 200) throw IllegalStateException("音频编码器长时间没有空闲输入缓冲")
                }
                val inputBuffer = encoder.getInputBuffer(inputIndex)
                    ?: throw IllegalStateException("音频编码器输入缓冲不可用")
                inputBuffer.clear()
                inputBuffer.put(chunk, 0, read)
                val ptsUs = fedBytes / frameSize * 1_000_000L / sampleRate
                encoder.queueInputBuffer(inputIndex, 0, read, ptsUs, 0)
                fedBytes += read
                drain(false)
            }
            var eosIndex = encoder.dequeueInputBuffer(10_000L)
            var spins = 0
            while (eosIndex < 0) {
                drain(false)
                eosIndex = encoder.dequeueInputBuffer(10_000L)
                if (++spins > 200) throw IllegalStateException("音频编码器无法提交结束帧")
            }
            encoder.queueInputBuffer(
                eosIndex, 0, 0,
                targetFrames * 1_000_000L / sampleRate,
                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
            )
            val deadline = System.currentTimeMillis() + 30_000L
            while (true) {
                val done = drain(true)
                if (done) break
                if (System.currentTimeMillis() > deadline) break
            }
            if (!muxerStarted) throw IllegalStateException("音频编码器没有输出数据")
            muxer.stop()
            if (outFile.length() <= 0L) throw IllegalStateException("音频编码结果为空")
        } catch (e: Throwable) {
            Log.e(TAG, "encodePcmToAac 失败: ${e.message}", e)
            runCatching { outFile.delete() }
            throw if (e is IllegalStateException) e else IllegalStateException("音频编码失败：${e.message}", e)
        } finally {
            reader.close()
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { muxer.release() }
        }
    }

    /** 循环读取 PCM 文件（原声比视频短时自动从头再播，直到填满视频时长） */
    private class PcmReader(private val file: File, private val frameSize: Int) {
        private val raf = RandomAccessFile(file, "r")
        private val length = raf.length()
        private var pos = 0L

        fun read(buffer: ByteArray, maxBytes: Int): Int {
            if (length <= 0L) return 0
            val want = (maxBytes / frameSize) * frameSize
            if (want <= 0) return 0
            var filled = 0
            var guard = 0
            while (filled < want && guard < 1024) {
                guard++
                if (pos >= length) pos = 0L
                val n = raf.read(buffer, filled, want - filled)
                if (n < 0) {
                    pos = 0L
                    continue
                }
                if (n == 0) break
                filled += n
                pos += n
            }
            return (filled / frameSize) * frameSize
        }

        fun close() = runCatching { raf.close() }
    }

    /** MediaFormat.getInteger(key, default) 需要 API 29，这里兼容 minSdk 24 */
    private fun MediaFormat.intOr(key: String, default: Int): Int =
        if (containsKey(key)) runCatching { getInteger(key) }.getOrDefault(default) else default
}
