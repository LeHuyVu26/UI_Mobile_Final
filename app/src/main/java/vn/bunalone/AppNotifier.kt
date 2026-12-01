package vn.bunalone

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/** Thông báo hệ thống (có rung) cho sự kiện đơn hàng / giao hàng nhận qua SSE. */
object AppNotifier {
    private const val CHANNEL = "orders"

    private fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "Đơn hàng & giao hàng", NotificationManager.IMPORTANCE_HIGH).apply {
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400)
            description = "Trạng thái đơn hàng và tiến độ giao hàng"
        }
        nm.createNotificationChannel(ch)
    }

    fun show(ctx: Context, e: NotificationEventDto) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(ctx)
        val title = when (e.type) {
            "NEW_ORDER" -> "Có đơn mới"
            "DELIVERY_STATUS" -> "Cập nhật giao hàng"
            else -> "Cập nhật đơn hàng"
        }
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(e.message)
            .setStyle(Notification.BigTextStyle().bigText(e.message))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify(e.id.hashCode(), n)
    }
}