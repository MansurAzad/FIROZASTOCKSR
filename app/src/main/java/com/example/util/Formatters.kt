package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    val DHAKA_ZONE: ZoneId = ZoneId.of("Asia/Dhaka")

    private val moneyFmt = DecimalFormat("#,##,##0.##", DecimalFormatSymbols(Locale.ENGLISH))
    private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun extractImei(raw: String): String {
        val noSpace = raw.replace(Regex("\\s"), "")
        val match = Regex("\\d{15}").find(noSpace)
        return match?.value ?: raw.replace(Regex("\\D"), "")
    }

    fun extractAllValidImeis(raw: String): List<String> {
        val candidates = linkedSetOf<String>()
        // 1. Scan raw payload for exact 15-digit numbers first (prevents e.g. "356...IMEI2:" from merging digits)
        Regex("(?<!\\d)\\d{15}(?!\\d)").findAll(raw).forEach { m ->
            if (isValidImeiFormat(m.value)) candidates.add(m.value)
        }
        if (candidates.isNotEmpty()) return candidates.toList()

        // 2. Split on delimiters and check token digits / sliding window (e.g. spaces inside IMEI or GS1 barcodes)
        val tokens = raw.split(Regex("[\\s,;:/|\\\\]+")).filter { it.isNotBlank() }
        for (token in tokens) {
            val digitsOnly = token.replace(Regex("\\D"), "")
            if (digitsOnly.length >= 15) {
                Regex("(?<!\\d)\\d{15}(?!\\d)").findAll(digitsOnly).forEach { m ->
                    if (isValidImeiFormat(m.value)) candidates.add(m.value)
                }
                if (candidates.isEmpty() && digitsOnly.length > 15) {
                    for (i in 0..(digitsOnly.length - 15)) {
                        val sub = digitsOnly.substring(i, i + 15)
                        if (isValidImeiFormat(sub)) candidates.add(sub)
                    }
                }
            }
        }
        if (candidates.isEmpty()) {
            val fallback = extractImei(raw)
            if (isValidImeiFormat(fallback)) candidates.add(fallback)
        }
        return candidates.toList()
    }

    fun isValidImeiFormat(imei: String): Boolean {
        if (!Regex("^\\d{15}$").matches(imei)) return false
        var sum = 0
        for (i in 0 until 15) {
            var d = imei[i] - '0'
            if (i % 2 == 1) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
        }
        return sum % 10 == 0
    }

    fun money(amount: Double?): String {
        val safe = amount ?: 0.0
        val clean = if (kotlin.math.abs(safe) < 0.005) 0.0 else safe
        return "৳" + moneyFmt.format(clean)
    }

    fun moneyInput(value: Double?): String {
        val safe = value ?: 0.0
        return if (safe % 1.0 == 0.0) safe.toLong().toString() else safe.toString()
    }

    fun percent(value: Double?): String {
        val safe = value ?: 0.0
        val clean = if (kotlin.math.abs(safe) < 0.005) 0.0 else safe
        return moneyFmt.format(clean)
    }

    fun formatDate(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(DHAKA_ZONE)
            .toLocalDate()
            .format(dateFormatter)
    }

    fun formatDateTime(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(DHAKA_ZONE)
            .format(dateTimeFormatter)
    }

    fun todayIsoDhaka(): String {
        return LocalDate.now(DHAKA_ZONE).format(isoDateFormatter)
    }

    fun parseLocalDateStartMillis(isoDate: String): Long? {
        return runCatching {
            LocalDate.parse(isoDate.trim(), isoDateFormatter)
                .atStartOfDay(DHAKA_ZONE)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
    }

    fun parseLocalDateEndExclusiveMillis(isoDate: String): Long? {
        return runCatching {
            LocalDate.parse(isoDate.trim(), isoDateFormatter)
                .plusDays(1)
                .atStartOfDay(DHAKA_ZONE)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
    }

    fun vibrateError(context: Context) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 180, 90, 180), -1)
            )
        } catch (_: Exception) {
        }
    }
}
