package com.example.data.remote

import com.example.BuildConfig

data class SupabaseConfig(
    val url: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/'),
    val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()
) {
    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            anonKey.isNotBlank() &&
            anonKey != DEFAULT_PLACEHOLDER &&
            !anonKey.contains("PLACEHOLDER", ignoreCase = true) &&
            !anonKey.contains("DEFAULT_VALUE", ignoreCase = true)

    val maskedKeyPreview: String
        get() = when {
            !isConfigured -> "Not Set"
            anonKey.length <= 14 -> "Set (${anonKey.length} chars)"
            else -> "${anonKey.take(10)}...${anonKey.takeLast(4)}"
        }

    fun realtimeWebSocketUrl(): String {
        val wsBase = url
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        return "$wsBase/realtime/v1/websocket?apikey=${java.net.URLEncoder.encode(anonKey, "UTF-8")}&vsn=1.0.0"
    }

    companion object {
        const val DEFAULT_PLACEHOLDER = "SUPABASE_ANON_KEY_DEFAULT_VALUE"
    }
}
