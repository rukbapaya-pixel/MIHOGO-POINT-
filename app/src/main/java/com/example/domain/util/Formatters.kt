package com.example.domain.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val tzsFormat = NumberFormat.getIntegerInstance(Locale.US)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

    fun formatTzs(amount: Long): String {
        val sign = if (amount < 0) "-" else ""
        val abs = kotlin.math.abs(amount)
        return "${sign}TZS ${tzsFormat.format(abs)}"
    }

    fun todayIsoDate(): String = synchronized(dateFormat) { dateFormat.format(Date()) }

    fun isoDateForDaysAgo(daysAgo: Int): String = synchronized(dateFormat) {
        val millis = System.currentTimeMillis() - (daysAgo.toLong() * 24L * 60L * 60L * 1000L)
        dateFormat.format(Date(millis))
    }

    fun formatTimestamp(epochMillis: Long): String = synchronized(dateTimeFormat) {
        dateTimeFormat.format(Date(epochMillis))
    }

    fun formatShortTime(epochMillis: Long): String = synchronized(timeFormat) {
        timeFormat.format(Date(epochMillis))
    }
}
