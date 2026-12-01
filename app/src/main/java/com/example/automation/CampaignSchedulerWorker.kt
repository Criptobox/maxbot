package com.example.automation

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import java.util.concurrent.TimeUnit

object CampaignNotificationHelper {
    const val CHANNEL_ID = "maxbot_agent_calls_v2"
    const val EXTRA_INCOMING_CALL = "incoming_call"
    const val EXTRA_CALL_TITLE = "call_title"
    const val EXTRA_SOLUTION_PITCH = "solution_pitch"
    const val EXTRA_POST_ID = "call_post_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 450L, 250L, 450L, 250L, 600L)
                setSound(ringtoneUri, audioAttributes)
            }
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showAgentCallNotification(
        context: Context,
        campaignTitle: String,
        solutionPitch: String,
        postId: String,
        notificationId: Int
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_INCOMING_CALL, true)
            putExtra(EXTRA_CALL_TITLE, campaignTitle)
            putExtra(EXTRA_SOLUTION_PITCH, solutionPitch)
            putExtra(EXTRA_POST_ID, postId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("📞 MaxBot te llama: Hora de publicar")
            .setContentText("$campaignTitle — $solutionPitch")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(ringtoneUri)
            .setVibrate(longArrayOf(0L, 450L, 250L, 450L))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_menu_call,
                "Contestar y Publicar",
                pendingIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (e: SecurityException) {
            Log.w("CampaignNotif", "Notification permission missing: ${e.message}")
        }
    }
}

class CampaignSchedulerWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val campaignTitle = inputData.getString(KEY_CAMPAIGN_TITLE) ?: "Hora pico en La Habana"
        val solutionPitch = inputData.getString(KEY_SOLUTION_PITCH) ?: "Tu solución está lista para Facebook"
        val postId = inputData.getString(KEY_POST_ID).orEmpty()
        val notifId = inputData.getInt(KEY_NOTIF_ID, 2026)

        CampaignNotificationHelper.showAgentCallNotification(
            context = applicationContext,
            campaignTitle = campaignTitle,
            solutionPitch = solutionPitch,
            postId = postId,
            notificationId = notifId
        )
        return Result.success()
    }

    companion object {
        const val KEY_CAMPAIGN_TITLE = "campaign_title"
        const val KEY_SOLUTION_PITCH = "solution_pitch"
        const val KEY_POST_ID = "post_id"
        const val KEY_NOTIF_ID = "notif_id"
    }
}

object CampaignScheduler {
    fun scheduleAgentCall(
        context: Context,
        workKey: String,
        campaignTitle: String,
        solutionPitch: String,
        postId: String = "",
        triggerAtMillis: Long
    ) {
        val now = System.currentTimeMillis()
        val delayMillis = (triggerAtMillis - now).coerceAtLeast(10_000L)

        val input = Data.Builder()
            .putString(CampaignSchedulerWorker.KEY_CAMPAIGN_TITLE, campaignTitle)
            .putString(CampaignSchedulerWorker.KEY_SOLUTION_PITCH, solutionPitch)
            .putString(CampaignSchedulerWorker.KEY_POST_ID, postId)
            .putInt(CampaignSchedulerWorker.KEY_NOTIF_ID, workKey.hashCode())
            .build()

        val request = OneTimeWorkRequestBuilder<CampaignSchedulerWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag("campaign_$workKey")
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "campaign_call_$workKey",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAgentCall(context: Context, workKey: String) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork("campaign_call_$workKey")
    }

    fun scheduleLeadFollowUp(
        context: Context,
        leadId: String,
        leadName: String,
        municipality: String,
        solutionTitle: String,
        triggerAtMillis: Long
    ) {
        val delayMillis = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(10_000L)
        val input = Data.Builder()
            .putString(CampaignSchedulerWorker.KEY_CAMPAIGN_TITLE, "Seguimiento cliente: $leadName ($municipality)")
            .putString(CampaignSchedulerWorker.KEY_SOLUTION_PITCH, "Escríbele hoy por: $solutionTitle")
            .putString(CampaignSchedulerWorker.KEY_POST_ID, "")
            .putInt(CampaignSchedulerWorker.KEY_NOTIF_ID, ("lead_$leadId").hashCode())
            .build()

        val request = OneTimeWorkRequestBuilder<CampaignSchedulerWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag("lead_$leadId")
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "lead_followup_$leadId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelLeadFollowUp(context: Context, leadId: String) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork("lead_followup_$leadId")
    }
}
