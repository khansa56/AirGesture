package com.example.airgesture.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

data class ContactMatch(val name: String, val number: String)

object ContactLookup {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED

    private fun clean(text: String): String =
        text.lowercase().filter { it.isLetterOrDigit() || it == ' ' }.trim()

    /** Finds contacts whose name matches what the user said. Best matches come first. */
    fun find(context: Context, spoken: String): List<ContactMatch> {
        if (!hasPermission(context)) return emptyList()
        val wanted = clean(spoken)
        if (wanted.isEmpty()) return emptyList()

        val scored = mutableListOf<Pair<Int, ContactMatch>>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection, null, null, null,
        )?.use { cursor ->
            val nameCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameCol).orEmpty()
                val number = cursor.getString(numCol).orEmpty()
                if (name.isBlank() || number.isBlank()) continue
                val n = clean(name)
                val score = when {
                    n == wanted -> 3
                    n.startsWith(wanted) -> 2
                    n.contains(wanted) -> 1
                    else -> 0
                }
                if (score > 0) scored.add(score to ContactMatch(name, number))
            }
        }

        // One entry per contact name, best matches first
        return scored
            .sortedByDescending { it.first }
            .map { it.second }
            .distinctBy { it.name.lowercase() }
            .take(3)
    }
}