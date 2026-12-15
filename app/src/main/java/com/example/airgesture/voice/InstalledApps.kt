package com.example.airgesture.voice

import android.content.Context
import android.content.Intent

data class AppItem(val name: String, val packageName: String)

object InstalledApps {

    // These show first in the list
    private val popular = listOf(
        "tiktok", "whatsapp", "instagram", "youtube", "subway",
        "chrome", "facebook", "snapchat", "camera", "gallery",
    )

    private fun rank(name: String): Int {
        val n = name.lowercase()
        val i = popular.indexOfFirst { n.contains(it) }
        return if (i >= 0) i else 100
    }

    /** Apps installed on the phone that have a launcher icon. */
    fun list(context: Context): List<AppItem> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { AppItem(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedWith(compareBy({ rank(it.name) }, { it.name.lowercase() }))
    }

    fun launch(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }
}