package dev.namdev.garage.core.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.Vehicle
import javax.inject.Inject

interface RecallNotifier {
    fun notifyNewRecalls(vehicle: Vehicle, recalls: List<Recall>)
}

/** Opens the app on the vehicle: the launcher activity reads [EXTRA_VEHICLE_ID]. */
class AndroidRecallNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) : RecallNotifier {

    override fun notifyNewRecalls(vehicle: Vehicle, recalls: List<Recall>) {
        if (recalls.isEmpty() || !canNotify()) return
        createChannel()
        val urgent = recalls.any { it.urgent }
        val title = context.resources.getQuantityString(
            R.plurals.new_recalls_title,
            recalls.size,
            recalls.size,
            vehicle.nickname,
        )
        val text = if (urgent) context.getString(R.string.new_recalls_urgent) else recalls.first().title
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            putExtra(EXTRA_VEHICLE_ID, vehicle.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = launch?.let {
            PendingIntent.getActivity(
                context,
                vehicle.id.toInt(),
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_recall_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(recalls.joinToString("\n") { "• ${it.title}" }))
            .setPriority(if (urgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // checked in canNotify()
        NotificationManagerCompat.from(context).notify(vehicle.id.toInt(), notification)
    }

    private fun canNotify(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.recall_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = context.getString(R.string.recall_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "recalls"
        const val EXTRA_VEHICLE_ID = "dev.namdev.garage.VEHICLE_ID"
    }
}
