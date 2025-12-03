package com.example.gasmileagetracker.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.gasmileagetracker.R

object NotificationHelper {

    const val CHANNEL_ID_DAILY_MILEAGE = "daily_mileage_channel"
    private const val CHANNEL_NAME = "Daily Gas Mileage"
    private const val CHANNEL_DESC = "Daily summary of gas mileage for each vehicle"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID_DAILY_MILEAGE,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC
            }

            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            mgr.createNotificationChannel(channel)
        }
    }

    fun showVehicleMileageNotification(
        context: Context,
        vehicleId: Long,
        vehicleName: String,
        message: String
    ) {
        // Stable per-vehicle notification ID
        val notificationId = (1000 + (vehicleId % Int.MAX_VALUE)).toInt()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_DAILY_MILEAGE)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // replace with your icon
            .setContentTitle("$vehicleName – Daily Mileage")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        with(NotificationManagerCompat.from(context)) {
            notify(notificationId, builder.build())
        }
    }
}
