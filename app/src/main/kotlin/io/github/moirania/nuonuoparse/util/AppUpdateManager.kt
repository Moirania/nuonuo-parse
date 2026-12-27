/*
 * 糯糯（NuoNuo）- 应用更新检测、SHA-256 与签名一致性校验、下载安装
 * 复用 YunX 引擎的 UpdateChecker 抓取 GitHub Release，仓库指向 Moirania/nuonuo-parse。
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.yunx.app.data.update.UpdateChecker
import io.github.moirania.nuonuoparse.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class AppUpdateController(private val context: Context) {

    companion object {
        const val APP_REPO = "Moirania/nuonuo-parse"
        private const val PREFS = "nuonuo_prefs"
        private const val KEY_AUTO_CHECK = "auto_check_update"
        private const val KEY_SKIPPED_TAG = "skipped_update_tag"
    }

    data class PendingUpdate(
        val release: UpdateChecker.Release,
        val apkAsset: UpdateChecker.Asset?,
    )

    var checking by mutableStateOf(false)
        private set

    /** 当前检测到的可用新版本（自动检测成功后用于首页横幅与设置项摘要）。 */
    var availableUpdate by mutableStateOf<PendingUpdate?>(null)
        private set

    var dialogVisible by mutableStateOf(false)
        private set

    var statusMessage by mutableStateOf<String?>(null)
        private set

    var downloading by mutableStateOf(false)
        private set

    var downloadProgress by mutableFloatStateOf(0f)
        private set

    var downloadedApk by mutableStateOf<File?>(null)
        private set

    private var downloadJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val autoCheckEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CHECK, true)

    fun setAutoCheckEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK, enabled).apply()
    }

    fun check(manual: Boolean) {
        if (checking) return
        if (!manual && !autoCheckEnabled) return
        checking = true
        scope.launch {
            val result = UpdateChecker.fetchLatestRelease(repo = APP_REPO)
            checking = false
            when (result) {
                is UpdateChecker.CheckResult.Success -> {
                    val release = result.release
                    val newer = UpdateChecker.compareVersions(release.tagName, BuildConfig.VERSION_NAME) > 0
                    val skipped = prefs.getString(KEY_SKIPPED_TAG, "") == release.tagName
                    if (newer) {
                        val asset = pickApkAsset(release)
                        availableUpdate = PendingUpdate(release, asset)
                        statusMessage = null
                        if (manual) dialogVisible = true
                    } else {
                        if (manual) {
                            availableUpdate = null
                            statusMessage = "当前已是最新版本（v${BuildConfig.VERSION_NAME}）"
                            dialogVisible = true
                        }
                    }
                }
                is UpdateChecker.CheckResult.Failure -> {
                    if (manual) {
                        statusMessage = "检查更新失败：${result.reason}\n请检查网络后重试，或前往 GitHub 仓库查看。"
                        dialogVisible = true
                    }
                }
            }
        }
    }

    fun openDialogForAvailable() {
        if (availableUpdate != null) {
            statusMessage = null
            dialogVisible = true
        } else {
            check(manual = true)
        }
    }

    fun closeDialog() {
        if (!downloading) dialogVisible = false
    }

    fun skipCurrentVersion() {
        availableUpdate?.release?.tagName?.let { tag ->
            prefs.edit().putString(KEY_SKIPPED_TAG, tag).apply()
            availableUpdate = null
        }
        dialogVisible = false
    }

    private fun pickApkAsset(release: UpdateChecker.Release): UpdateChecker.Asset? {
        val apks = release.assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        return apks.firstOrNull { it.name.contains("arm64", ignoreCase = true) }
            ?: apks.firstOrNull { it.name.contains("NuoNuo", ignoreCase = true) }
            ?: apks.firstOrNull()
    }

    fun downloadAndInstall(useMirror: Boolean = false) {
        val pending = availableUpdate ?: return
        val asset = pending.apkAsset
        if (asset == null || asset.downloadUrl.isBlank()) {
            statusMessage = "该版本没有附带 APK 安装包，请打开 GitHub 页面下载。"
            return
        }
        if (downloading) return
        downloading = true
        downloadProgress = 0f
        downloadedApk = null
        statusMessage = null
        downloadJob = scope.launch {
            try {
                val file = downloadAsset(asset, useMirror)
                verifyAndInstall(file)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                statusMessage = e.message ?: "下载更新失败，请重试"
            } finally {
                downloading = false
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloading = false
        statusMessage = "已取消下载更新"
    }

    private suspend fun downloadAsset(asset: UpdateChecker.Asset, useMirror: Boolean): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "apk_update").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val finalName = asset.name.ifBlank { "NuoNuo-update.apk" }.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val target = File(dir, finalName)
            val part = File(dir, "$finalName.part")

            val urls = buildList {
                if (useMirror) add(UpdateChecker.mirrorUrl(asset.downloadUrl))
                add(asset.downloadUrl)
                if (!useMirror) add(UpdateChecker.mirrorUrl(asset.downloadUrl))
            }.distinct()

            var lastError: Exception? = null
            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
            for (url in urls) {
                part.delete()
                try {
                    val req = Request.Builder().url(url)
                        .header("User-Agent", "NuoNuo-Update/${BuildConfig.VERSION_NAME}")
                        .get().build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        val body = resp.body ?: throw IllegalStateException("返回内容为空")
                        val total = if (body.contentLength() > 0) body.contentLength() else asset.size
                        body.byteStream().use { input ->
                            FileOutputStream(part).use { out ->
                                val buf = ByteArray(64 * 1024)
                                var n: Int
                                var readTotal = 0L
                                while (input.read(buf).also { n = it } != -1) {
                                    out.write(buf, 0, n)
                                    readTotal += n
                                    if (total > 0) {
                                        downloadProgress = (readTotal.toFloat() / total).coerceIn(0f, 0.99f)
                                    }
                                }
                            }
                        }
                    }
                    lastError = null
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                }
            }
            if (lastError != null || !part.isFile) {
                part.delete()
                throw IllegalStateException("APK 下载失败：${lastError?.message ?: "网络异常"}")
            }
            if (!part.renameTo(target)) throw IllegalStateException("安装包保存失败")
            downloadProgress = 1f
            target
        }

    private suspend fun verifyAndInstall(file: File) = withContext(Dispatchers.IO) {
        val pending = availableUpdate
        val expectedSha = pending?.apkAsset?.digest
            ?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
            ?.substringAfter(':')
            ?.lowercase()
            ?: extractShaFromNotes(pending?.release?.body.orEmpty())

        val actualSha = sha256Of(file)
        if (expectedSha.isNotBlank() && actualSha != expectedSha) {
            file.delete()
            throw IllegalStateException("安装包 SHA-256 校验不一致，已自动删除，未进行安装。")
        }

        val currentCertSha = signerSha256(context, context.packageName)
        val archiveCertSha = archiveSignerSha256(file)
        if (currentCertSha == null || archiveCertSha == null || currentCertSha != archiveCertSha) {
            file.delete()
            throw IllegalStateException("安装包签名证书与当前应用不一致，已自动删除以防安装冲突。")
        }

        downloadedApk = file
        withContext(Dispatchers.Main) { installDownloadedApk() }
    }

    private fun extractShaFromNotes(body: String): String {
        val m = Regex("(?i)SHA-?256[:：\\s`]*([0-9a-f]{64})").find(body)
        return m?.groupValues?.get(1)?.lowercase() ?: ""
    }

    fun installDownloadedApk() {
        val file = downloadedApk ?: return
        if (!file.isFile) {
            statusMessage = "安装包已被系统清理，请重新下载"
            return
        }
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !pm.canRequestPackageInstalls()) {
            statusMessage = "请先在系统设置里允许「糯糯」安装未知来源应用，授权后回来再点「立即安装」"
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                        .setData(Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            statusMessage = "无法调起系统安装器：${e.message ?: "未知错误"}"
        }
    }

    fun openReleasePage() {
        val url = availableUpdate?.release?.htmlUrl?.ifBlank { null }
            ?: "https://github.com/$APP_REPO/releases/latest"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            var n: Int
            while (input.read(buf).also { n = it } != -1) digest.update(buf, 0, n)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Suppress("DEPRECATION")
    private fun signerSha256(context: Context, packageName: String): String? = runCatching {
        val info: PackageInfo = context.packageManager.getPackageInfo(
            packageName,
            PackageManager.GET_SIGNING_CERTIFICATES,
        )
        val cert = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()
        } else {
            info.signatures?.firstOrNull()
        } ?: return null
        certSha(cert.toByteArray())
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun archiveSignerSha256(file: File): String? = runCatching {
        val info = context.packageManager.getPackageArchiveInfo(
            file.absolutePath,
            PackageManager.GET_SIGNING_CERTIFICATES,
        ) ?: return null
        // Android 9+ getPackageArchiveInfo 必须先填 sourceDir 才会返回签名信息
        info.applicationInfo?.let {
            it.sourceDir = file.absolutePath
            it.publicSourceDir = file.absolutePath
        }
        val cert = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()
        } else {
            info.signatures?.firstOrNull()
        } ?: return null
        certSha(cert.toByteArray())
    }.getOrNull()

    private fun certSha(encoded: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(encoded).joinToString("") { "%02x".format(it) }
    }
}
