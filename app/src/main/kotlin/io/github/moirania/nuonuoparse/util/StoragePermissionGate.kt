/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Android 9 及以下写入公共 Download 目录需要 WRITE_EXTERNAL_STORAGE 运行时权限。
 * 下载器在保存前会 suspend 调用 [ensure]，这里转成界面层的权限请求并等待结果。
 */
object StoragePermissionGate {

    private val mutex = Mutex()
    private var pending: CompletableDeferred<Boolean>? = null

    /** 由 AppRoot 注册：真正弹出系统权限请求。 */
    @Volatile
    var request: (() -> Unit)? = null

    fun onResult(granted: Boolean) {
        pending?.complete(granted)
        pending = null
    }

    suspend fun ensure(context: Context): Boolean = mutex.withLock {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return@withLock true
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return@withLock true
        }
        val requester = request ?: return@withLock false
        val deferred = CompletableDeferred<Boolean>()
        pending = deferred
        withContext(Dispatchers.Main) { requester() }
        withTimeoutOrNull(60_000L) { deferred.await() } ?: false
    }
}
