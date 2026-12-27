/*
 * 糯糯（NuoNuo）- 基于 YunX（云析）引擎的衍生作品
 * Copyright (C) 2026 CYQawa（YunX）；修改部分 Copyright (C) 2026 Moirania
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package io.github.moirania.nuonuoparse.ui.login

import android.content.Context
import com.yunx.app.data.db.AppDatabase
import com.yunx.app.data.network.BaiduApi
import com.yunx.app.data.network.GuangYaApi
import com.yunx.app.data.network.ILanzouApi
import com.yunx.app.data.network.LanzouApi
import com.yunx.app.data.network.Pan115Api
import com.yunx.app.data.network.Pan123Api
import com.yunx.app.data.network.QuarkApi
import com.yunx.app.data.network.UCApi
import com.yunx.app.data.network.XunleiApi
import com.yunx.app.data.network.GuangYaSmsChallenge
import com.yunx.app.data.repository.BaiduAccountRepository
import com.yunx.app.data.repository.C139AccountRepository
import com.yunx.app.data.repository.GuangYaAccountRepository
import com.yunx.app.data.repository.ILanzouAccountRepository
import com.yunx.app.data.repository.LanzouAccountRepository
import com.yunx.app.data.repository.Pan115AccountRepository
import com.yunx.app.data.repository.Pan123AccountRepository
import com.yunx.app.data.repository.QuarkAccountRepository
import com.yunx.app.data.repository.UCAccountRepository
import com.yunx.app.data.repository.XunleiAccountRepository

/** 网盘账号登录：复用 YunX 引擎的账号仓库与校验逻辑，只提供界面入口。 */
object AccountLoginManager {

    @Volatile
    private var initialized = false

    private lateinit var db: AppDatabase

    private val quarkRepo by lazy { QuarkAccountRepository(db.quarkAccountDao(), QuarkApi()) }
    private val ucRepo by lazy { UCAccountRepository(db.ucAccountDao(), UCApi()) }
    private val xunleiRepo by lazy { XunleiAccountRepository(db.xunleiAccountDao(), XunleiApi()) }
    private val baiduRepo by lazy { BaiduAccountRepository(db.baiduAccountDao(), BaiduApi()) }
    private val c139Repo by lazy { C139AccountRepository(db.c139AccountDao()) }
    private val pan123Repo by lazy { Pan123AccountRepository(db.pan123AccountDao(), Pan123Api()) }
    private val pan115Repo by lazy { Pan115AccountRepository(db.pan115AccountDao(), Pan115Api()) }
    private val guangyaRepo by lazy { GuangYaAccountRepository(db.guangyaAccountDao(), GuangYaApi()) }
    private val ilanzouRepo by lazy { ILanzouAccountRepository(db.ilanzouAccountDao(), ILanzouApi()) }
    private val lanzouRepo by lazy { LanzouAccountRepository(db.lanzouAccountDao(), LanzouApi()) }

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            db = AppDatabase.get(context.applicationContext)
            initialized = true
        }
    }

    /** 返回当前登录账号的昵称；未登录返回 null。 */
    suspend fun nickname(platform: LoginPlatform): String? = when (platform) {
        LoginPlatform.QUARK -> quarkRepo.getAccount()?.nickname
        LoginPlatform.UC -> ucRepo.getAccount()?.nickname
        LoginPlatform.XUNLEI -> xunleiRepo.getAccount()?.nickname
        LoginPlatform.BAIDU -> baiduRepo.getAccount()?.nickname
        LoginPlatform.C139 -> c139Repo.getAccount()?.nickname
        LoginPlatform.PAN123 -> pan123Repo.getAccount()?.nickname
        LoginPlatform.PAN115 -> pan115Repo.getAccount()?.nickname
        LoginPlatform.GUANGYA -> guangyaRepo.getAccount()?.nickname
        LoginPlatform.ILANZOU -> ilanzouRepo.getAccount()?.nickname
        LoginPlatform.LANZOU -> lanzouRepo.getAccount()?.nickname
    }

    /** 保存网页登录拿到的 Cookie / Token。 */
    suspend fun saveCredential(platform: LoginPlatform, raw: String): Boolean {
        val value = raw.trim()
        if (value.isEmpty()) return false
        return when (platform) {
            LoginPlatform.QUARK -> quarkRepo.saveQuarkAccount(value)
            LoginPlatform.UC -> ucRepo.saveUCAccount(value)
            LoginPlatform.XUNLEI -> xunleiRepo.saveWebCredential(value)
            LoginPlatform.BAIDU -> baiduRepo.saveBaiduAccount(value)
            LoginPlatform.C139 -> c139Repo.saveC139Account(value)
            LoginPlatform.PAN123 -> pan123Repo.saveToken(value)
            LoginPlatform.PAN115 -> pan115Repo.saveCookie(value)
            else -> false
        }
    }

    suspend fun loginWithPassword(platform: LoginPlatform, account: String, password: String): Result<Unit> {
        if (account.isBlank() || password.isBlank()) return Result.failure(IllegalArgumentException("账号和密码都要填"))
        return when (platform) {
            LoginPlatform.LANZOU -> lanzouRepo.login(account.trim(), password).map { }
            LoginPlatform.ILANZOU -> ilanzouRepo.login(account.trim(), password).map { }
            LoginPlatform.GUANGYA -> guangyaRepo.login(account.trim(), password).map { }
            else -> Result.failure(IllegalArgumentException("该平台不支持账号密码登录"))
        }
    }

    suspend fun sendGuangYaSms(phone: String): Result<GuangYaSmsChallenge> =
        guangyaRepo.sendSms(phone.trim())

    suspend fun loginGuangYaSms(
        phone: String,
        verificationId: String,
        code: String,
        isUser: Boolean,
    ): Result<Unit> = guangyaRepo.smsLogin(phone.trim(), verificationId, code.trim(), isUser).map { }
}
