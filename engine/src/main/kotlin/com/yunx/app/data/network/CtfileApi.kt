/*
 * 糯糯（NuoNuo）扩展：城通网盘（ctfile.com）公开分享解析接口
 * SPDX-License-Identifier: AGPL-3.0-or-later
 *
 * 接口与官方网页 `urlstatic.ctfile.com`（runtime-config: v2Base=https://api.ctfile.com/url/）一致：
 * - GET  /url/resource                  读取分享元信息，返回 capabilities、file 摘要与 access_pass（提取凭证）；
 * - GET  /url/captcha/altcha            带密码分享触发 423 captcha_required 时获取官方 PBKDF2 工作量证明题目；
 * - GET  /url/listing                   文件夹逐页列出子项（支持 start/length/search，这里自动拉满所有页）；
 * - POST /url/download                  用 context + original_file + verifycode 换取真实 CDN 直链（带时效与并发限制）。
 * 安全校验完全在本地按官方开源算法计算，不经过任何第三方解析服务器。
 */
package com.yunx.app.data.network

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class CtfileResource(
    val data: JSONObject,
    val file: JSONObject,
    val accessPass: String?,
)

data class CtfileItem(
    val isFolder: Boolean,
    val name: String,
    val size: Long,
    val folderId: String,
    val folderKey: String,
    /** 文件夹行自身的子目录 folder_id */
    val childFolderId: String?,
    val childFolderKey: String?,
    val originalFile: JSONObject?,
    val verifycode: String,
)

data class CtfileListing(
    val items: List<CtfileItem>,
    val total: Int,
)

data class CtfileDownload(
    val url: String,
    val fileName: String,
    val size: Long,
    val maxSpeed: Long,
    val auditUrl: String?,
    val auditParams: JSONObject?,
)

open class CtfileException(message: String, val code: Int = -1, val needsPassword: Boolean = false) : Exception(message)

class CtfileApi(
    private val tokenProvider: () -> String? = { null },
    private val clientProvider: () -> OkHttpClient = { HttpClients.apiClient() },
) {
    private val client get() = clientProvider()

    private data class PassCache(val accessPass: String, val cachedAt: Long)

    /** 按「资源 + 提取码」缓存 access_pass（官方 JWT 里有效期约 10~15 分钟，这里 8 分钟内直接复用） */
    private val accessPassCache = java.util.concurrent.ConcurrentHashMap<String, PassCache>()

    fun clearCache() {
        accessPassCache.clear()
    }

    companion object {
        private val API_ORIGINS = listOf("https://api.ctfile.com", "https://api2.ctfile.com")
        private const val API_PATH_PREFIX = "/url"
        const val BROWSER_UA =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"
        private const val PASS_CACHE_TTL_MS = 8 * 60 * 1000L
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    private fun passCacheKey(link: CtfileLink, passcode: String): String = "${link.kind}:${link.id}:$passcode"

    private fun cachedAccessPass(link: CtfileLink, passcode: String): String? {
        val key = passCacheKey(link, passcode)
        val entry = accessPassCache[key] ?: return null
        if (System.currentTimeMillis() - entry.cachedAt > PASS_CACHE_TTL_MS) {
            accessPassCache.remove(key)
            return null
        }
        return entry.accessPass
    }

    private fun baseContext(
        link: CtfileLink,
        folderId: String,
        folderKey: String,
        passcode: String,
        accessPass: String? = null,
    ): JSONObject = JSONObject().apply {
        put("kind", link.kind)
        put("id", link.id)
        put("folder_id", folderId)
        put("fk", folderKey)
        put("passcode", passcode)
        put("type_id", link.typeId)
        if (!accessPass.isNullOrBlank()) put("access_pass", accessPass)
    }

    private fun httpGet(url: HttpUrl, link: CtfileLink, extraHeaders: Map<String, String> = emptyMap()): Pair<Int, JSONObject> {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "application/json")
            .header("Origin", link.origin)
            .header("Referer", "${link.origin}/")
            .get()
        tokenProvider()?.trim()?.takeIf { it.isNotBlank() }?.let {
            reqBuilder.header("Authorization", "Bearer ${PlatformTokenStore.normalizeToken(it)}")
        }
        extraHeaders.forEach { (k, v) -> reqBuilder.header(k, v) }
        client.newCall(reqBuilder.build()).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            val json = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
            return resp.code to json
        }
    }

    private fun executeResourceWithAltcha(
        link: CtfileLink,
        context: JSONObject,
        altchaToken: String?,
        forceBearerOnResource: Boolean = true,
    ): Pair<Int, JSONObject> {
        for ((index, origin) in API_ORIGINS.withIndex()) {
            val builder = "$origin$API_PATH_PREFIX/resource".toHttpUrl().newBuilder()
            val keys = context.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                builder.addQueryParameter(k, context.optString(k))
            }
            if (altchaToken != null) builder.addQueryParameter("altcha_token", altchaToken)
            try {
                return httpGet(builder.build(), link)
            } catch (e: IOException) {
                if (index == API_ORIGINS.lastIndex) throw e
            }
        }
        throw IOException("无法连接城通接口")
    }

    suspend fun getResource(
        link: CtfileLink,
        folderId: String = link.initialFolderId,
        folderKey: String = link.initialFolderKey,
        passcode: String = link.passcode,
        forceRefresh: Boolean = false,
    ): Result<CtfileResource> = withContext(Dispatchers.IO) {
        runCatching {
            val cached = if (forceRefresh) null else cachedAccessPass(link, passcode)
            if (cached != null) {
                // 先用缓存 access_pass 试一次（resource 在已带 access_pass 时通常直接 200）
                val ctxCached = baseContext(link, folderId, folderKey, passcode, cached)
                val r0 = executeResourceWithAltcha(link, ctxCached, null)
                if (r0.second.optInt("code") == 200) {
                    return@runCatching buildResource(r0.second, link, passcode)
                }
            }

            val ctx = baseContext(link, folderId, folderKey, passcode, cached)
            var (httpCode, json) = executeResourceWithAltcha(link, ctx, null)
            var code = json.optInt("code", if (httpCode in 200..299) -1 else httpCode)

            if (code == 423 || httpCode == 423) {
                val data = json.optJSONObject("data")
                val errType = data?.optString("error_type").orEmpty()
                val captchaType = data?.optString("captcha_type").orEmpty()
                if (errType.startsWith("captcha_") || captchaType == "altcha" || errType.isBlank()) {
                    val token = solveAltcha(link)
                    val r2 = executeResourceWithAltcha(link, ctx, token)
                    httpCode = r2.first
                    json = r2.second
                    code = json.optInt("code", httpCode)
                }
            }

            when {
                code == 200 -> buildResource(json, link, passcode)
                code == 423 -> {
                    val data = json.optJSONObject("data")
                    val errType = data?.optString("error_type").orEmpty()
                    val msg = json.optString("msg").ifBlank { json.optString("message") }
                    val passRequired = data?.optBoolean("passcodeRequired", true) ?: true
                    if (errType == "passcode_incorrect" || (passRequired && passcode.isBlank())) {
                        throw CtfileException(
                            "城通提取码错误或未填写。请在链接后追加 ?p=提取码（或把「访问密码：xxxx」一起粘贴）后重新解析。",
                            code = 423,
                            needsPassword = true,
                        )
                    }
                    throw CtfileException("城通安全校验未通过：${msg.ifBlank { errType }}", code = 423)
                }
                code == 404 || httpCode == 404 -> throw CtfileException("城通文件或分享不存在（可能已被分享者删除）", code = 404)
                code == 219 || code == 401 -> throw CtfileException("该城通分享需要登录后查看，可在设置页「城通网盘」登录后重试", code = code)
                else -> {
                    val msg = json.optString("msg").ifBlank { json.optString("message") }.ifBlank { "HTTP $httpCode / code $code" }
                    throw CtfileException("获取城通分享信息失败：$msg", code = code)
                }
            }
        }
    }

    private fun buildResource(json: JSONObject, link: CtfileLink, passcode: String): CtfileResource {
        val data = json.optJSONObject("data") ?: throw CtfileException("城通返回缺少 data 字段")
        val accessPass = data.optString("access_pass").takeIf { it.isNotBlank() && it.startsWith("v1.") }
        if (accessPass != null) {
            accessPassCache[passCacheKey(link, passcode)] = PassCache(accessPass, System.currentTimeMillis())
        }
        val file = data.optJSONObject("file") ?: JSONObject()
        return CtfileResource(data, file, accessPass)
    }

    suspend fun listFolder(
        link: CtfileLink,
        folderId: String = link.initialFolderId,
        folderKey: String = link.initialFolderKey,
        passcode: String = link.passcode,
        maxItems: Int = 3000,
    ): Result<CtfileListing> = withContext(Dispatchers.IO) {
        runCatching {
            var accessPass = cachedAccessPass(link, passcode)
            if (accessPass == null) {
                val res = getResource(link, folderId, folderKey, passcode).getOrThrow()
                accessPass = res.accessPass
            }
            var result = doListAllPages(link, folderId, folderKey, passcode, accessPass, maxItems)
            // access_pass 过期或被清理时重新取 resource 刷新一次
            if (result == null) {
                val res = getResource(link, folderId, folderKey, passcode, forceRefresh = true).getOrThrow()
                result = doListAllPages(link, folderId, folderKey, passcode, res.accessPass, maxItems)
            }
            result ?: throw CtfileException("获取城通目录列表失败")
        }
    }

    private fun doListAllPages(
        link: CtfileLink,
        folderId: String,
        folderKey: String,
        passcode: String,
        accessPass: String?,
        maxItems: Int,
    ): CtfileListing? {
        val out = mutableListOf<CtfileItem>()
        var start = 0
        val length = 100
        var pageGuard = 0
        var total = 0
        while (pageGuard < 40 && out.size < maxItems) {
            pageGuard++
            val builder = "${API_ORIGINS[0]}$API_PATH_PREFIX/listing".toHttpUrl().newBuilder()
                .addQueryParameter("kind", link.kind)
                .addQueryParameter("id", link.id)
                .addQueryParameter("folder_id", folderId)
                .addQueryParameter("fk", folderKey)
                .addQueryParameter("passcode", passcode)
                .addQueryParameter("type_id", link.typeId)
                .addQueryParameter("start", start.toString())
                .addQueryParameter("length", length.toString())
                .addQueryParameter("search", "")
            if (!accessPass.isNullOrBlank()) builder.addQueryParameter("access_pass", accessPass)
            val (httpCode, json) = runCatching { httpGet(builder.build(), link) }.getOrNull() ?: return null
            val code = json.optInt("code", -1)
            if (code != 200 || httpCode != 200) return null
            val data = json.optJSONObject("data") ?: return null
            total = data.optInt("total", out.size)
            val rows = data.optJSONArray("rows") ?: return null
            for (i in 0 until rows.length()) {
                val r = rows.optJSONObject(i) ?: continue
                val kind = r.optString("kind")
                val name = r.optString("name").ifBlank { "未命名" }
                val rowFolderId = optNullableStr(r, "folderId") ?: ""
                val rowFolderKey = optNullableStr(r, "folderKey").orEmpty()
                val isFolder = kind == "folder" || (r.opt("fileId") == null && kind != "file" && rowFolderId.isNotBlank())
                if (isFolder) {
                    val childId = rowFolderId.ifBlank { r.optString("id").removePrefix("d") }
                    out.add(
                        CtfileItem(
                            isFolder = true,
                            name = name,
                            size = -1L,
                            folderId = folderId,
                            folderKey = folderKey,
                            childFolderId = childId,
                            childFolderKey = rowFolderKey,
                            originalFile = null,
                            verifycode = "",
                        )
                    )
                } else {
                    val fileId = optNullableStr(r, "fileId")
                        ?: optNullableStr(r.optJSONObject("original_file"), "file_id")
                        ?: r.optString("id").removePrefix("f")
                    val of = r.optJSONObject("original_file") ?: JSONObject().apply {
                        put("file_id", fileId)
                        put("userid", optNullableStr(r, "ownerId") ?: JSONObject.NULL)
                        put("file_chk", r.optString("file_chk"))
                        put("start_time", r.optLong("date_ts", System.currentTimeMillis() / 1000))
                        put("wait_seconds", 0)
                    }
                    out.add(
                        CtfileItem(
                            isFolder = false,
                            name = name,
                            size = r.optLong("size_bytes", -1L),
                            folderId = folderId,
                            folderKey = folderKey,
                            childFolderId = null,
                            childFolderKey = null,
                            originalFile = of,
                            verifycode = r.optString("verifycode"),
                        )
                    )
                }
            }
            val hasMore = data.optBoolean("hasMore", false)
            val got = rows.length()
            if (!hasMore || got == 0) break
            start += got
        }
        return CtfileListing(out, if (total > 0) total else out.size)
    }

    private fun optNullableStr(o: JSONObject?, key: String): String? {
        if (o == null) return null
        val v = o.opt(key) ?: return null
        if (v == JSONObject.NULL) return null
        return v.toString()
    }

    /** 单文件分享展示名称 */
    fun singleFileName(file: JSONObject): String =
        file.optString("file_name").ifBlank { file.optString("name") }.ifBlank { "城通文件" }

    /** 单文件分享字节大小 */
    fun singleFileSize(file: JSONObject): Long = when {
        file.optLong("file_size_bytes", -1L) > 0 -> file.optLong("file_size_bytes")
        file.optLong("size_bytes", -1L) > 0 -> file.optLong("size_bytes")
        else -> -1L
    }

    /** 从单文件分享的 resource.file 构造取链所需的 original_file 字段 */
    fun singleFileDescriptor(file: JSONObject): Pair<JSONObject, String> {
        val of = JSONObject().apply {
            put("file_id", file.opt("file_id") ?: JSONObject.NULL)
            put("userid", file.opt("userid") ?: JSONObject.NULL)
            put("file_chk", file.optString("file_chk"))
            put("start_time", file.optLong("start_time", System.currentTimeMillis() / 1000))
            put("wait_seconds", file.optLong("wait_seconds", 0L))
        }
        return of to file.optString("verifycode")
    }

    suspend fun fetchDownload(
        link: CtfileLink,
        folderId: String,
        folderKey: String,
        passcode: String,
        originalFile: JSONObject,
        verifycode: String,
        fallbackName: String,
        fallbackSize: Long,
    ): Result<CtfileDownload> = withContext(Dispatchers.IO) {
        runCatching {
            var accessPass = cachedAccessPass(link, passcode)
            if (accessPass == null) {
                accessPass = getResource(link, folderId, folderKey, passcode).getOrThrow().accessPass
            }
            var res = postDownload(link, folderId, folderKey, passcode, accessPass, originalFile, verifycode)
            // 如果需要冷却倒计时（非会员常见），按服务端提示等待后重试一次
            for (attempt in 0 until 2) {
                val code = res.second.optInt("code", res.first)
                if (code == 200) break
                val data = res.second.optJSONObject("data")
                val waitSec = (data?.opt("remaining_seconds") as? Number)?.toLong()
                    ?: (data?.opt("wait_seconds") as? Number)?.toLong() ?: 0L
                if (waitSec in 1..120) {
                    delay((waitSec + 1L) * 1000L)
                    res = postDownload(link, folderId, folderKey, passcode, accessPass, originalFile, verifycode)
                } else {
                    break
                }
            }
            // access_pass 失效时刷新一次再试
            if (res.second.optInt("code") != 200) {
                val refreshed = getResource(link, folderId, folderKey, passcode, forceRefresh = true).getOrNull()
                if (refreshed != null) {
                    accessPass = refreshed.accessPass
                    res = postDownload(link, folderId, folderKey, passcode, accessPass, originalFile, verifycode)
                }
            }

            val httpCode = res.first
            val json = res.second
            val code = json.optInt("code", httpCode)
            val data = json.optJSONObject("data")
            val downurl = data?.optString("downurl").orEmpty().ifBlank { json.optString("downurl") }
            if (code != 200 || downurl.isBlank()) {
                val msg = json.optString("msg").ifBlank { json.optString("message") }
                    .ifBlank { data?.optString("msg").orEmpty() }
                    .ifBlank { "code=$code" }
                val hint = if (code == 219 || httpCode == 401) "（该分享要求登录城通账号后下载，可在设置页登录城通网盘）" else ""
                throw CtfileException("获取城通直链失败：$msg$hint", code = code)
            }
            val fname = (data?.optString("file_name").orEmpty().ifBlank { fallbackName }).ifBlank { "ctfile_file" }
            val size = when {
                data != null && data.optLong("file_size", -1L) > 0 -> data.optLong("file_size", fallbackSize)
                else -> fallbackSize
            }
            CtfileDownload(
                url = downurl,
                fileName = fname,
                size = size,
                maxSpeed = data?.optLong("maxspeed", 0L) ?: 0L,
                auditUrl = data?.optString("audit_url")?.takeIf { it.isNotBlank() }
                    ?: data?.optJSONObject("audit")?.optString("url")?.takeIf { it.isNotBlank() },
                auditParams = data?.optJSONObject("audit")?.optJSONObject("params"),
            )
        }
    }

    private fun postDownload(
        link: CtfileLink,
        folderId: String,
        folderKey: String,
        passcode: String,
        accessPass: String?,
        originalFile: JSONObject,
        verifycode: String,
    ): Pair<Int, JSONObject> {
        val body = JSONObject().apply {
            put("context", baseContext(link, folderId, folderKey, passcode, accessPass))
            put("app", false)
            put("verifycode", verifycode)
            put("original_file", originalFile)
            put("carrier", "browser")
        }
        for ((index, origin) in API_ORIGINS.withIndex()) {
            val req = Request.Builder()
                .url("$origin$API_PATH_PREFIX/download")
                .header("User-Agent", BROWSER_UA)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header("Origin", link.origin)
                .header("Referer", "${link.origin}/")
                .apply {
                    tokenProvider()?.trim()?.takeIf { it.isNotBlank() }?.let {
                        header("Authorization", "Bearer ${PlatformTokenStore.normalizeToken(it)}")
                    }
                }
                .post(body.toString().toRequestBody(JSON_MEDIA))
                .build()
            try {
                client.newCall(req).execute().use { resp ->
                    val txt = resp.body?.string().orEmpty()
                    return resp.code to (runCatching { JSONObject(txt) }.getOrElse { JSONObject() })
                }
            } catch (e: IOException) {
                if (index == API_ORIGINS.lastIndex) throw e
            }
        }
        throw IOException("无法连接城通取链接口")
    }

    /** 模拟官方网页上报一次下载开始审计事件（创作者收益结算依赖该回调），尽力而为、失败静默忽略。 */
    suspend fun reportAuditStart(download: CtfileDownload) = withContext(Dispatchers.IO) {
        val url = download.auditUrl ?: return@withContext
        val params = download.auditParams ?: return@withContext
        runCatching {
            val payload = JSONObject()
            val keys = params.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                payload.put(k, params.opt(k))
            }
            payload.put("file_name", download.fileName)
            payload.put("total_bytes", download.size.coerceAtLeast(0L))
            payload.put("bytes_downloaded", 0)
            payload.put("downloaded_bytes", 0)
            payload.put("progress", 0)
            payload.put("duration", 0)
            payload.put("event", "start")
            payload.put("status", "start")
            payload.put("client_ts", System.currentTimeMillis())
            payload.put("speed", 0)
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_UA)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header("Origin", "https://www.ctfile.com")
                .header("Referer", "https://www.ctfile.com/")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { it.code }
        }
    }

    /**
     * 求解官方 ALTCHA 工作量证明（PBKDF2/SHA-256）：
     * password = nonce(原始字节) + counter(4 字节大端)，salt = salt(原始字节)，cost = parameters.cost，
     * 循环派生 keyLength 字节密钥直到其十六进制前缀匹配 parameters.keyPrefix。
     * 并行 4 路线程 + 找到即停止，payload 编码格式与官方 altcha-3.5.0 组件完全一致。
     */
    suspend fun solveAltcha(link: CtfileLink): String = withContext(Dispatchers.IO) {
        val challengeUrl = "${API_ORIGINS[0]}$API_PATH_PREFIX/captcha/altcha".toHttpUrl().newBuilder()
            .addQueryParameter("captcha_action", "share_passcode")
            .build()
        val (_, chJson) = runCatching { httpGet(challengeUrl, link) }.getOrElse {
            // 备用域名再取一次
            val alt = challengeUrl.newBuilder().scheme("https").host("api2.ctfile.com").build()
            httpGet(alt, link)
        }
        val parameters = chJson.optJSONObject("parameters")
        val signature = chJson.optString("signature")
        if (parameters == null || signature.isBlank()) {
            throw CtfileException("城通安全验证服务暂时不可用（题目格式异常）")
        }
        val algorithm = parameters.optString("algorithm")
        if (!algorithm.startsWith("PBKDF2/SHA-256")) throw CtfileException("城通安全校验算法暂不兼容：$algorithm")
        val cost = parameters.optInt("cost", 1200).coerceAtLeast(1)
        val keyLength = parameters.optInt("keyLength", 32).coerceIn(16, 64)
        val keyPrefix = parameters.optString("keyPrefix").lowercase()
        val nonce = hexToBytes(parameters.optString("nonce"))
        val salt = hexToBytes(parameters.optString("salt"))
        if (nonce.isEmpty() || salt.isEmpty() || keyPrefix.isEmpty()) {
            throw CtfileException("城通安全验证参数不完整")
        }

        val startMs = System.currentTimeMillis()
        val stopFlag = AtomicBoolean(false)
        val counterModeString = parameters.optString("counterMode") == "string"

        val solutionPair: Pair<Long, ByteArray> = coroutineScope {
            val workers = 4
            val tasks = (0 until workers).map { workerIdx ->
                async(Dispatchers.Default) {
                    solveRange(workerIdx, workers, nonce, salt, cost, keyLength, keyPrefix, counterModeString, stopFlag)
                }
            }
            tasks.awaitAll().filterNotNull().minByOrNull { it.first }
        } ?: throw CtfileException("城通安全验证计算超时，请稍后重试")

        val elapsed = (System.currentTimeMillis() - startMs).toInt().coerceAtLeast(1)
        val outJson = JSONObject().apply {
            put("challenge", JSONObject().apply {
                put("parameters", parameters)
                put("signature", signature)
            })
            put("solution", JSONObject().apply {
                put("counter", solutionPair.first)
                put("derivedKey", toHex(solutionPair.second))
                put("time", elapsed)
            })
        }
        Base64.encodeToString(outJson.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    private fun solveRange(
        startCounter: Int,
        step: Int,
        nonce: ByteArray,
        salt: ByteArray,
        cost: Int,
        keyLength: Int,
        keyPrefix: String,
        counterModeString: Boolean,
        stopFlag: AtomicBoolean,
    ): Pair<Long, ByteArray>? {
        val deadline = System.currentTimeMillis() + 90_000L
        var counter = startCounter.toLong()
        val blocks = (keyLength + 31) / 32
        val dk = ByteArray(keyLength)
        val saltBlockBase = ByteArray(salt.size + 4)
        System.arraycopy(salt, 0, saltBlockBase, 0, salt.size)
        val macAlgo = "HmacSHA256"

        while (!stopFlag.get() && System.currentTimeMillis() < deadline) {
            val pwBytes = if (counterModeString) {
                nonce + counter.toString().toByteArray(Charsets.UTF_8)
            } else {
                ByteBuffer.allocate(nonce.size + 4).order(ByteOrder.BIG_ENDIAN)
                    .put(nonce).putInt(counter.toInt()).array()
            }
            val mac = runCatching { Mac.getInstance(macAlgo).apply { init(SecretKeySpec(pwBytes, macAlgo)) } }.getOrNull()
                ?: return null

            for (blockIdx in 1..blocks) {
                saltBlockBase[salt.size] = ((blockIdx ushr 24) and 0xFF).toByte()
                saltBlockBase[salt.size + 1] = ((blockIdx ushr 16) and 0xFF).toByte()
                saltBlockBase[salt.size + 2] = ((blockIdx ushr 8) and 0xFF).toByte()
                saltBlockBase[salt.size + 3] = (blockIdx and 0xFF).toByte()
                var u = mac.doFinal(saltBlockBase)
                System.arraycopy(u, 0, dk, (blockIdx - 1) * 32, minOf(32, dk.size - (blockIdx - 1) * 32))
                var iter = 1
                while (iter < cost) {
                    u = mac.doFinal(u)
                    val base = (blockIdx - 1) * 32
                    for (j in 0 until minOf(32, dk.size - base)) {
                        dk[base + j] = (dk[base + j].toInt() xor u[j].toInt()).toByte()
                    }
                    iter++
                }
            }
            if (hexPrefixMatches(dk, keyPrefix)) {
                stopFlag.set(true)
                return counter to dk.copyOf()
            }
            counter += step
        }
        return null
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        if (clean.length % 2 != 0) return ByteArray(0)
        val out = ByteArray(clean.length / 2)
        for (i in out.indices) {
            val hi = clean[i * 2].digitToIntOrNull(16) ?: return ByteArray(0)
            val lo = clean[i * 2 + 1].digitToIntOrNull(16) ?: return ByteArray(0)
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    private fun hexPrefixMatches(bytes: ByteArray, prefix: String): Boolean {
        if (prefix.length > bytes.size * 2) return false
        val digits = "0123456789abcdef"
        for (i in prefix.indices) {
            val b = bytes[i / 2].toInt() and 0xFF
            val c = if (i % 2 == 0) digits[(b ushr 4) and 0xF] else digits[b and 0xF]
            if (c != prefix[i]) return false
        }
        return true
    }

    private fun toHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) sb.append(String.format("%02x", b.toInt() and 0xFF))
        return sb.toString()
    }
}
