package com.garantiavault.app.data.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/**
 * Registers local Android notification channels for warranty expirations and
 * preventive maintenance reminders, ready for WorkManager scheduling in Phase 2.
 */
object ReminderChannelManager {

    const val CHANNEL_WARRANTY_ALERTS = "garantiavault_warranty_alerts"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_WARRANTY_ALERTS,
            "Alertas de Garantia e Manutenção",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avisos antes do vencimento de garantias e revisões programadas."
        }
        manager.createNotificationChannel(channel)
    }
}
