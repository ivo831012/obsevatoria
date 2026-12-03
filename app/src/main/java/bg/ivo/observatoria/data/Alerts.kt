package bg.ivo.observatoria.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import bg.ivo.observatoria.MainActivity
import bg.ivo.observatoria.R
import bg.ivo.observatoria.astro.Observer
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Daily evening check: if the coming night looks clear, show a notification (works with the app closed). */
class ClearSkyReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Alerts.schedule(ctx); return
        }
        val pending = goAsync()
        Thread {
            try { Alerts.check(ctx) } catch (_: Exception) { } finally { pending.finish() }
        }.start()
    }
}

object Alerts {
    private const val CHANNEL = "clear_sky"
    private const val ACTION = "bg.ivo.observatoria.CHECK_SKY"

    private fun pi(ctx: Context) = PendingIntent.getBroadcast(
        ctx, 71, Intent(ctx, ClearSkyReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val s = Store(ctx).loadSettings()
        am.cancel(pi(ctx))
        if (!s.notify) return
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 17); set(Calendar.MINUTE, 30); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, c.timeInMillis, AlarmManager.INTERVAL_DAY, pi(ctx))
    }

    fun check(ctx: Context) {
        val store = Store(ctx)
        val s = store.loadSettings()
        if (!s.notify) return
        val fc = runBlocking { Net.forecast(s.lat, s.lon, store) } ?: return
        val obs = Observer(s.lat, s.lon, s.place)
        val t = Planner.compute(obs, System.currentTimeMillis(), fc, s.aperture, s.focal, s.eyepieces)
        val score = t.score ?: return
        Showers.peakTonight(System.currentTimeMillis(), obs)?.let { sn ->
            val rate = Showers.realRate(sn)
            notify(ctx, "Тази нощ е пикът на ${sn.shower.name}",
                "При ясно небе до около $rate метеора в час. Оценка на нощта: $score от 10.", 12)
        }
        if (score < 7) return
        val hm = SimpleDateFormat("HH:mm", Locale("bg"))
        val window = if (t.bestFrom != null && t.bestTo != null) "Най-добре между ${hm.format(Date(t.bestFrom))} и ${hm.format(Date(t.bestTo))}." else ""
        val top = t.targets.firstOrNull()?.dso?.name
        val body = listOfNotNull(window.ifBlank { null }, top?.let { "Първа цел: $it." }).joinToString(" ")
        notify(ctx, "Ясна нощ над ${s.place}: $score от 10", body, 11)
    }

    fun notify(ctx: Context, title: String, body: String, id: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Ясни нощи", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Известие вечер, когато се очаква ясно небе"
        })
        val open = PendingIntent.getActivity(ctx, 3, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = android.app.Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(android.app.Notification.BigTextStyle().bigText(body))
            .setColor(0xFFB79CFF.toInt())
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }
}
