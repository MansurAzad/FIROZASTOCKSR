package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.BusinessInfo
import com.example.domain.LastBackupMeta
import com.example.domain.SafetySnapshotMeta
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
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val LAST_BACKUP_TOTAL = longPreferencesKey("last_backup_total")
        val LAST_BACKUP_SUMMARY = stringPreferencesKey("last_backup_summary")
        val SAFETY_EXPORT_ID = stringPreferencesKey("safety_export_id")
        val SAFETY_EXPORT_AT = longPreferencesKey("safety_export_at")
        val SAFETY_EXPORT_TAG = stringPreferencesKey("safety_export_tag")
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

    val lastBackupMetaFlow: Flow<LastBackupMeta?> = context.dataStore.data.map { prefs ->
        val at = prefs[Keys.LAST_BACKUP_AT] ?: return@map null
        val total = (prefs[Keys.LAST_BACKUP_TOTAL] ?: 0L).toInt()
        val summary = prefs[Keys.LAST_BACKUP_SUMMARY].orEmpty()
        LastBackupMeta(exportedAt = at, totalRecords = total, countsSummary = summary)
    }

    val safetySnapshotMetaFlow: Flow<SafetySnapshotMeta?> = context.dataStore.data.map { prefs ->
        val id = prefs[Keys.SAFETY_EXPORT_ID].orEmpty()
        val at = prefs[Keys.SAFETY_EXPORT_AT] ?: 0L
        if (id.isBlank() || at <= 0L) null
        else SafetySnapshotMeta(
            exportId = id,
            createdAt = at,
            reasonTag = prefs[Keys.SAFETY_EXPORT_TAG].orEmpty()
        )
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

    suspend fun saveLastBackupMeta(exportedAt: Long, totalRecords: Int, countsSummary: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_AT] = exportedAt
            prefs[Keys.LAST_BACKUP_TOTAL] = totalRecords.toLong()
            prefs[Keys.LAST_BACKUP_SUMMARY] = countsSummary
        }
    }

    suspend fun clearLastBackupMeta() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.LAST_BACKUP_AT)
            prefs.remove(Keys.LAST_BACKUP_TOTAL)
            prefs.remove(Keys.LAST_BACKUP_SUMMARY)
        }
    }

    suspend fun saveSafetySnapshotMeta(exportId: String, createdAt: Long, reasonTag: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SAFETY_EXPORT_ID] = exportId
            prefs[Keys.SAFETY_EXPORT_AT] = createdAt
            prefs[Keys.SAFETY_EXPORT_TAG] = reasonTag
        }
    }

    suspend fun clearSafetySnapshotMeta() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.SAFETY_EXPORT_ID)
            prefs.remove(Keys.SAFETY_EXPORT_AT)
            prefs.remove(Keys.SAFETY_EXPORT_TAG)
        }
    }
}
