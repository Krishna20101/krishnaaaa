package com.krishna.assistant.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** "10 minute baad yaad dilana" — AlarmManager + notification. */
class ReminderScheduler(private val context: Context) {

    data class Reminder(val id: Int, val message: String, val atMillis: Long)

    private val file = File(context.filesDir, "krishna_reminders.json")

    fun schedule(message: String, delayMillis: Long): Reminder {
        val id = (System.currentTimeMillis() % 100000).toInt()
        val at = System.currentTimeMillis() + delayMillis.coerceAtLeast(5_000)
        val reminder = Reminder(id, message, at)

        save(all() + reminder)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("id", id)
            putExtra("message", message)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pending = PendingIntent.getBroadcast(context, id, intent, flags)

        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, at, pending)
            }
        } catch (t: Throwable) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, at, pending)
        }

        return reminder
    }

    fun all(): List<Reminder> {
        return try {
            if (!file.exists()) return emptyList()
            val array = JSONArray(file.readText())
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                Reminder(
                    id = obj.optInt("id"),
                    message = obj.optString("message"),
                    atMillis = obj.optLong("at")
                )
            }.sortedBy { it.atMillis }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    fun clearAll() {
        file.delete()
    }

    fun prettyList(): String {
        val list = all().filter { it.atMillis > System.currentTimeMillis() }
        if (list.isEmpty()) return "Koi reminder pending nahi hai Boss."
        val formatter = SimpleDateFormat("d MMM, h:mm a", Locale.US)
        return list.take(5).joinToString(". ") {
            "${formatter.format(Date(it.atMillis))} ko ${it.message}"
        }
    }

    private fun save(list: List<Reminder>) {
        try {
            val array = JSONArray()
            list.forEach {
                array.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("message", it.message)
                        .put("at", it.atMillis)
                )
            }
            file.writeText(array.toString())
        } catch (t: Throwable) {
            // ignore
        }
    }
}

/** Alarm fire hone par notification dikhata hai. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val id = intent?.getIntExtra("id", 1) ?: 1
        val message = intent?.getStringExtra("message").orEmpty()
        if (message.isBlank()) return
        Notifications.showReminder(context, id, message)
    }
}
