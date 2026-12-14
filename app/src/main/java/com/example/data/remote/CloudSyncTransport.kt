package com.example.data.remote

import org.json.JSONArray
import org.json.JSONObject

data class RemoteTombstone(
    val id: String,
    val tableName: String,
    val recordId: String,
    val deletedAt: Long
)

data class RemoteHealthResult(
    val ok: Boolean,
    val missingTables: List<String> = emptyList(),
    val error: String? = null
)

interface CloudSyncTransport {
    val config: SupabaseConfig

    suspend fun checkTablesReady(): RemoteHealthResult

    suspend fun fetchTableRows(tableName: String): JSONArray

    suspend fun upsertRows(tableName: String, conflictColumns: String, rows: JSONArray)

    suspend fun deleteRow(tableName: String, primaryKeyColumn: String, recordId: String)

    suspend fun fetchSettings(): JSONObject?

    suspend fun upsertSettings(settingsRow: JSONObject)

    suspend fun fetchDeletedRecords(): List<RemoteTombstone>

    suspend fun insertDeletedRecords(tombstones: List<RemoteTombstone>)

    fun observeRealtimeEvents(
        onStateChanged: (Boolean) -> Unit,
        onTableChanged: (String) -> Unit
    ): AutoCloseable
}
