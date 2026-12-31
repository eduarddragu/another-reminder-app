package dev.eduarddragu.anotherreminderapp.triggers

import dev.eduarddragu.anotherreminderapp.domain.tomorrow
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.eduarddragu.anotherreminderapp.MainActivity
import dev.eduarddragu.anotherreminderapp.R
import dev.eduarddragu.anotherreminderapp.data.Store
import dev.eduarddragu.anotherreminderapp.domain.Copy
import dev.eduarddragu.anotherreminderapp.domain.Place
import dev.eduarddragu.anotherreminderapp.domain.Reminder
import kotlinx.serialization.builtins.ListSerializer
import java.time.Instant
import java.time.ZoneId
import kotlinx.serialization.json.Json

object Notifications {
  private const val CHANNEL = "reminders_v1"
  const val ACTION_DONE = "dev.eduarddragu.anotherreminderapp.DONE"
  const val ACTION_TOMORROW = "dev.eduarddragu.anotherreminderapp.TOMORROW"
  const val ACTION_UNDO = "dev.eduarddragu.anotherreminderapp.UNDO"
  const val EXTRA_BEFORE = "before"
  const val EXTRA_IDS = "ids"
  const val EXTRA_ATS = "ats"
  const val EXTRA_PLACE = "place_id"

  fun createChannel(context: Context) =
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH))

  fun enabled(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED && NotificationManagerCompat.from(context).areNotificationsEnabled()

  /**
   * A time reminder's notification (its id), with Done and, once it's due, Tomorrow. Showing it again replaces it. The repeat rides
   * along as the sub text. Place reminders have one per place: [showPlace].
   */
  fun show(context: Context, reminder: Reminder, title: String, subText: String?) {
    if (!enabled(context)) return
    val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    val notification =
      NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_clock)
        .setColor(context.getColor(R.color.accent))
        .setSubText(subText)
        .apply { reminder.at?.let { setWhen(it).setShowWhen(true) } }
        .setContentTitle(title)
        .setContentText(reminder.text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.text))
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setContentIntent(open)
        .setAutoCancel(true)
        .addAction(0, "Done", actionIntent(context, ACTION_DONE, reminder.id, listOf(reminder)))
        // Not on a heads-up: it would bring the reminder forward.
        .apply { if (reminder.at != null && reminder.at <= System.currentTimeMillis()) addAction(0, "Tomorrow", actionIntent(context, ACTION_TOMORROW, reminder.id, listOf(reminder))) }
        .build()
    @Suppress("MissingPermission") // checked by enabled()
    NotificationManagerCompat.from(context).notify(reminder.id, notification)
  }

  /**
   * A place's notification: one for every reminder waiting there, all in one ([place]'s id, which no
   * reminder shares), the things as lines, and "All done".
   */
  fun showPlace(context: Context, place: Place, reminders: List<Reminder>, title: String) {
    if (!enabled(context) || reminders.isEmpty()) return
    // Straight to the place's page, where its list is the first thing: on Home it can sit below the dates.
    val open = PendingIntent.getActivity(context, place.id, Intent(context, MainActivity::class.java).putExtra(EXTRA_PLACE, place.id), PendingIntent.FLAG_IMMUTABLE)
    val text = Copy.placeItems(reminders.map { it.text })
    val notification =
      NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_pin)
        .setColor(context.getColor(R.color.accent))
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(if (reminders.size == 1) NotificationCompat.BigTextStyle().bigText(text) else NotificationCompat.InboxStyle().also { style -> reminders.forEach { style.addLine("\u2022 ${it.text}") } })
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setContentIntent(open)
        .setAutoCancel(true)
        .addAction(0, if (reminders.size == 1) "Done" else "All done", actionIntent(context, ACTION_DONE, place.id, reminders))
        .build()
    @Suppress("MissingPermission") // checked by enabled()
    NotificationManagerCompat.from(context).notify(place.id, notification)
  }

  /**
   * [action] (Done, Tomorrow) for [reminders], from the notification [notificationId]. Each one's time rides along: a second tap
   * would otherwise move a repeating reminder on twice.
   */
  private fun actionIntent(context: Context, action: String, notificationId: Int, reminders: List<Reminder>): PendingIntent =
    PendingIntent.getBroadcast(
      context,
      notificationId,
      Intent(context, DoneReceiver::class.java)
        .setAction(action)
        .putExtra(Alarms.EXTRA_ID, notificationId)
        .putExtra(EXTRA_IDS, reminders.map { it.id }.toIntArray())
        .putExtra(EXTRA_ATS, reminders.map { it.at ?: 0L }.toLongArray()),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

  /**
   * After Done or Tomorrow from a notification: a quiet [title] in its place for 10 seconds, with Undo, which puts
   * [before] (the reminders as they were) back. A pocket tap shouldn't lose anything for good.
   */
  fun showDone(context: Context, notificationId: Int, before: List<Reminder>, title: String) {
    if (!enabled(context) || before.isEmpty()) return
    val undo =
      PendingIntent.getBroadcast(
        context,
        notificationId,
        Intent(context, DoneReceiver::class.java).setAction(ACTION_UNDO).putExtra(Alarms.EXTRA_ID, notificationId).putExtra(EXTRA_BEFORE, Json.encodeToString(ListSerializer(Reminder.serializer()), before)),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    val notification =
      NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_check)
        .setColor(context.getColor(R.color.accent))
        .setContentTitle(title)
        .setContentText(Copy.placeItems(before.map { it.text }))
        .setSilent(true)
        .setOnlyAlertOnce(true)
        .setTimeoutAfter(10_000)
        .addAction(0, "Undo", undo)
        .build()
    @Suppress("MissingPermission") // checked by enabled()
    NotificationManagerCompat.from(context).notify(notificationId, notification)
  }

  /** Done on [ids], from a notification or from a home screen, unless they've moved on from [ats] since. Leaves "Done." with Undo. */
  fun done(context: Context, notificationId: Int, ids: List<Int>, ats: List<Long?>) {
    val before = Store.data.value.unchanged(ids, ats)
    if (before.isEmpty()) return cancel(context, notificationId)
    val zone = ZoneId.systemDefault()
    Store.update(context) { d -> before.fold(d) { acc, r -> acc.complete(r.id, Instant.now(), zone) } }
    val back = before.singleOrNull()?.let { Store.data.value.reminder(it.id)?.at }
    showDone(context, notificationId, before, back?.let { Copy.backOn(Instant.ofEpochMilli(it).atZone(zone).toLocalDateTime()) } ?: if (before.size > 1) "All done. Nicely." else "Done.")
  }

  fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)
}

class DoneReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val notificationId = intent.getIntExtra(Alarms.EXTRA_ID, 0)
    if (intent.action == Notifications.ACTION_UNDO) {
      Notifications.cancel(context, notificationId)
      val before = intent.getStringExtra(Notifications.EXTRA_BEFORE)?.let { runCatching { Json.decodeFromString(ListSerializer(Reminder.serializer()), it) }.getOrNull() } ?: return
      // Fences put back here aren't waited for (the broadcast ends first): flagged, so the next check makes sure.
      if (before.any { it.placeId != null }) PlaceWatch.markNeeded(context)
      Store.update(context) { it.restore(before) }
      return
    }
    val ids = intent.getIntArrayExtra(Notifications.EXTRA_IDS)?.toList() ?: return
    val ats = intent.getLongArrayExtra(Notifications.EXTRA_ATS)?.map { at -> at.takeIf { it != 0L } } ?: return
    if (intent.action != Notifications.ACTION_TOMORROW) return Notifications.done(context, notificationId, ids, ats)
    val before = Store.data.value.unchanged(ids, ats)
    if (before.isEmpty()) return Notifications.cancel(context, notificationId)
    Store.update(context) { d -> before.fold(d) { acc, r -> acc.upsert(r.tomorrow(Instant.now(), ZoneId.systemDefault())) } }
    Notifications.showDone(context, notificationId, before, Copy.TOMORROW)
  }
}
