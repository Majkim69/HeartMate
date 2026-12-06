package com.example.healthmate.screens.profile

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Nhắc nhở tim mạch lặp lại mỗi ngày vào một giờ cố định:
 *  - "bp"       : đo huyết áp
 *  - "medicine" : uống thuốc
 * Giờ đã chọn và trạng thái bật/tắt lưu trong SharedPreferences "healthmate_prefs".
 */
object HeartReminders {

    const val TYPE_BP = "bp"
    const val TYPE_MEDICINE = "medicine"

    private const val PREFS = "healthmate_prefs"

    data class Setting(val enabled: Boolean, val hour: Int, val minute: Int)

    fun defaultHour(type: String) = if (type == TYPE_BP) 7 else 20

    fun load(context: Context, type: String): Setting {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Setting(
            enabled = p.getBoolean("${type}_remind", false),
            hour = p.getInt("${type}_hour", defaultHour(type)),
            minute = p.getInt("${type}_minute", 0)
        )
    }

    fun save(context: Context, type: String, setting: Setting) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("${type}_remind", setting.enabled)
            .putInt("${type}_hour", setting.hour)
            .putInt("${type}_minute", setting.minute)
            .apply()
        if (setting.enabled) schedule(context, type, setting.hour, setting.minute)
        else WorkManager.getInstance(context).cancelUniqueWork(workName(type))
    }

    private fun workName(type: String) = "remind_$type"

    private fun schedule(context: Context, type: String, hour: Int, minute: Int) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayUntil(hour, minute, System.currentTimeMillis()), TimeUnit.MILLISECONDS)
            .setInputData(Data.Builder().putString("type", type).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            workName(type), ExistingPeriodicWorkPolicy.UPDATE, request
        )
    }

    /** Số mili giây từ [now] đến lần kế tiếp đồng hồ chỉ hour:minute. */
    fun delayUntil(hour: Int, minute: Int, now: Long): Long {
        val next = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis - now
    }

    fun format(hour: Int, minute: Int) = "%02d:%02d".format(hour, minute)
}
