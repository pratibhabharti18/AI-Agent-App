package com.example.data.repository

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.data.model.DeviceCalendarEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone

class DeviceCalendarRepository(private val context: Context) {

    fun hasCalendarPermissions(): Boolean {
        val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR)
        val write = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR)
        return read == PackageManager.PERMISSION_GRANTED && write == PackageManager.PERMISSION_GRANTED
    }

    suspend fun loadUpcomingEvents(): Result<List<DeviceCalendarEvent>> = withContext(Dispatchers.IO) {
        try {
            if (!hasCalendarPermissions()) {
                return@withContext Result.failure(SecurityException("Calendar permissions are required."))
            }
            val now = System.currentTimeMillis()
            val weekAhead = now + 14L * 24L * 60L * 60L * 1000L
            val projection = arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.DESCRIPTION
            )
            val selection =
                "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ? AND ${CalendarContract.Events.DELETED} = 0"
            val selectionArgs = arrayOf(now.toString(), weekAhead.toString())

            val events = mutableListOf<DeviceCalendarEvent>()
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Events._ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Events.TITLE)
                val startIdx = cursor.getColumnIndex(CalendarContract.Events.DTSTART)
                val endIdx = cursor.getColumnIndex(CalendarContract.Events.DTEND)
                val descIdx = cursor.getColumnIndex(CalendarContract.Events.DESCRIPTION)
                while (cursor.moveToNext() && events.size < 25) {
                    events.add(
                        DeviceCalendarEvent(
                            id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else "",
                            title = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty() else "(No title)",
                            startMillis = if (startIdx >= 0) cursor.getLong(startIdx) else now,
                            endMillis = if (endIdx >= 0) cursor.getLong(endIdx) else now + 3600000L,
                            description = if (descIdx >= 0) cursor.getString(descIdx).orEmpty() else ""
                        )
                    )
                }
            }
            Result.success(events)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun insertEvent(
        title: String,
        startMillis: Long,
        endMillis: Long,
        description: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            if (!hasCalendarPermissions()) {
                return@withContext Result.failure(SecurityException("Calendar permissions are required."))
            }
            val calendarId = findPrimaryCalendarId()
                ?: return@withContext Result.failure(
                    IllegalStateException("No local or synced Google Calendar found on this device.")
                )
            val values = ContentValues().apply {
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.DTEND, endMillis)
                put(CalendarContract.Events.TITLE, title.take(180))
                put(CalendarContract.Events.DESCRIPTION, description.take(500))
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            }
            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            val id = uri?.lastPathSegment?.toLongOrNull() ?: 0L
            Result.success(id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun findPrimaryCalendarId(): Long? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY
        )
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            "${CalendarContract.Calendars.VISIBLE} = 1",
            null,
            null
        )?.use { cursor ->
            var fallbackId: Long? = null
            val idIdx = cursor.getColumnIndex(CalendarContract.Calendars._ID)
            val primIdx = cursor.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)
            while (cursor.moveToNext()) {
                val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                if (fallbackId == null) fallbackId = id
                if (primIdx >= 0 && cursor.getInt(primIdx) == 1) return id
            }
            return fallbackId
        }
        return null
    }
}
