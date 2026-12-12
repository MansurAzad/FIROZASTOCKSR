package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.BusinessInfo
import com.example.i18n.AppLang
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "firoza_prefs")

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANG = stringPreferencesKey("lang")
        val CURRENT_USER_ID = stringPreferencesKey("current_user_id")
        val BIZ_NAME = stringPreferencesKey("biz_name")
        val BIZ_ADDRESS = stringPreferencesKey("biz_address")
        val BIZ_PHONE = stringPreferencesKey("biz_phone")
    }

    val langFlow: Flow<AppLang> = context.dataStore.data.map { prefs ->
        AppLang.fromCode(prefs[Keys.LANG])
    }

    val currentUserIdFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.CURRENT_USER_ID]
    }

    val businessInfoFlow: Flow<BusinessInfo> = context.dataStore.data.map { prefs ->
        val name = prefs[Keys.BIZ_NAME].orEmpty().ifBlank { BusinessInfo.DEFAULT.name }
        val address = prefs[Keys.BIZ_ADDRESS].orEmpty().ifBlank { BusinessInfo.DEFAULT.address }
        val phone = prefs[Keys.BIZ_PHONE].orEmpty().ifBlank { BusinessInfo.DEFAULT.phone }
        BusinessInfo(name = name, address = address, phone = phone)
    }

    suspend fun setLang(lang: AppLang) {
        context.dataStore.edit { it[Keys.LANG] = lang.code }
    }

    suspend fun setCurrentUserId(userId: String?) {
        context.dataStore.edit { prefs ->
            if (userId == null) prefs.remove(Keys.CURRENT_USER_ID)
            else prefs[Keys.CURRENT_USER_ID] = userId
        }
    }

    suspend fun saveBusinessInfo(info: BusinessInfo) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BIZ_NAME] = info.name.trim()
            prefs[Keys.BIZ_ADDRESS] = info.address.trim()
            prefs[Keys.BIZ_PHONE] = info.phone.trim()
        }
    }
}
