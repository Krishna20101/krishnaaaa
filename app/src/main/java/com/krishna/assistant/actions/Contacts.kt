package com.krishna.assistant.actions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import java.util.Locale

object Contacts {

    fun hasPermission(context: Context): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED

    /** Naam se pehla matching number dhoondhta hai (partial match bhi). */
    fun findNumber(context: Context, name: String): String? {
        if (!hasPermission(context)) return null
        val needle = name.trim().lowercase(Locale.ROOT)
        if (needle.length < 2) return null

        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        return try {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(projection[0])
                val numberIndex = cursor.getColumnIndex(projection[1])
                while (cursor.moveToNext()) {
                    val displayName = cursor.getString(nameIndex)?.lowercase(Locale.ROOT) ?: continue
                    if (displayName.contains(needle)) {
                        return cursor.getString(numberIndex)?.replace(" ", "")
                    }
                }
            }
            null
        } catch (t: Throwable) {
            null
        }
    }
}
