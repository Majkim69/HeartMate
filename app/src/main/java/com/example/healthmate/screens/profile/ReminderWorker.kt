package com.example.healthmate.screens.profile

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.healthmate.MainActivity
import com.example.healthmate.R

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Nhận dữ liệu xem đây là thông báo uống nước hay tập luyện
        val type = inputData.getString("type") ?: return Result.success()
        showNotification(type)
        return Result.success()
    }

    private fun showNotification(type: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "healthmate_reminders"


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Nhắc nhở sức khỏe",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }


        val (title, content) = when (type) {
            "water" -> "Đến giờ uống nước rồi! 💧" to "Hãy uống một ly nước để cơ thể luôn tươi trẻ nhé."
            HeartReminders.TYPE_BP -> "Đến giờ đo huyết áp 🩺" to
                "Ngồi nghỉ 5 phút rồi đo và ghi vào nhật ký huyết áp trong HeartMate."
            HeartReminders.TYPE_MEDICINE -> "Đến giờ uống thuốc 💊" to
                "Đừng quên uống thuốc theo chỉ định của bác sĩ."
            else -> "Đã đến giờ tập luyện! 🔥" to "Dành ra 15 phút tập luyện để nâng cao sức khỏe nào."
        }

        // Chạm vào thông báo → mở ứng dụng
        val openApp = PendingIntent.getActivity(
            applicationContext, 0,
            Intent(applicationContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        val notificationId = when (type) {
            "water" -> 101
            HeartReminders.TYPE_BP -> 103
            HeartReminders.TYPE_MEDICINE -> 104
            else -> 102
        }
        manager.notify(notificationId, notification)
    }
}