package dev.eduarddragu.anotherreminderapp.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import dev.eduarddragu.anotherreminderapp.domain.Due
import dev.eduarddragu.anotherreminderapp.domain.Reminder
import dev.eduarddragu.anotherreminderapp.triggers.GeofenceReceiver
import dev.eduarddragu.anotherreminderapp.triggers.Notifications

/** What's due now, for a home screen, Done on it and quick reminders from there. Only apps signed with the same key can ask. */
class GlanceProvider : ContentProvider() {
  override fun onCreate(): Boolean {
    // A query can come in before ReminderApp.onCreate has run.
    Store.init(context!!)
    return true
  }

  override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor =
    MatrixCursor(arrayOf("id", "text", "at", "place_id", "place", "count")).apply {
      extras = Bundle().apply { putStringArrayList("notes", Store.data.value.reminders.filter { it.isNote }.mapTo(ArrayList()) { it.text }) }
      Due.at(System.currentTimeMillis(), Store.data.value) { GeofenceReceiver.arrivedAt(context!!, it) }
        .forEach { addRow(arrayOf<Any?>(it.reminder.id, it.reminder.text, it.reminder.at, it.place?.id, it.place?.name, it.count)) }
    }

  /**
   * "done": the reminder with the id [arg], if it still has the time that was showing ("at", absent at a place).
   * "note": [arg] as a new reminder with no time or place, confirmed by the answer so whoever sent it can let go of the text.
   */
  override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
    // Android checks the provider's permission on query, but not on call.
    context!!.enforceCallingPermission(PERMISSION, null)
    if (method == "note" && !arg.isNullOrBlank()) {
      Store.update(context!!) { it.upsert(Reminder(it.newId(), arg.trim())) }
      return Bundle()
    }
    val id = arg?.toIntOrNull() ?: return null
    if (method == "done") Notifications.done(context!!, Store.data.value.reminder(id)?.placeId ?: id, listOf(id), listOf(extras?.getLong("at")?.takeIf { it != 0L }))
    return null
  }

  override fun getType(uri: Uri): String? = null

  override fun insert(uri: Uri, values: ContentValues?): Uri? = null

  override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

  override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0

  companion object {
    private const val PERMISSION = "dev.eduarddragu.anotherreminderapp.permission.GLANCE"
    private val URI: Uri = Uri.parse("content://dev.eduarddragu.anotherreminderapp.glance")

    /** Something changed: a launcher showing it reads again. */
    fun changed(context: Context) = context.contentResolver.notifyChange(URI, null)
  }
}
