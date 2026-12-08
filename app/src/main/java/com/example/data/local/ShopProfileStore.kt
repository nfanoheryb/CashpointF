package com.example.data.local

import android.content.Context
import android.content.SharedPreferences

class ShopProfileStore(
    private val prefs: SharedPreferences
) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    fun getShopName(): String {
        val stored = prefs.getString(KEY_SHOP_NAME, null)?.trim()
        return if (stored.isNullOrEmpty()) DEFAULT_SHOP_NAME else stored
    }

    fun getShopPhone(): String {
        return prefs.getString(KEY_SHOP_PHONE, "")?.trim().orEmpty()
    }

    fun saveProfile(name: String, phone: String): Pair<String, String> {
        val cleanName = name.trim().ifEmpty { DEFAULT_SHOP_NAME }
        val cleanPhone = phone.trim()
        prefs.edit()
            .putString(KEY_SHOP_NAME, cleanName)
            .putString(KEY_SHOP_PHONE, cleanPhone)
            .apply()
        return cleanName to cleanPhone
    }

    companion object {
        const val DEFAULT_SHOP_NAME = "CashpointF"
        const val SUPPORT_WHATSAPP_NUMBER = "+261331602733"
        private const val PREFS_NAME = "cash_point_profile_prefs"
        private const val KEY_SHOP_NAME = "shop_name"
        private const val KEY_SHOP_PHONE = "shop_phone"
    }
}
