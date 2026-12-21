package com.alexmollard.launcher.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Contact(val name: String, val number: String)

/** Read-only phone lookup for search; asks nothing itself and returns nothing without READ_CONTACTS. */
object Contacts {
    fun granted(context: Context) = context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    suspend fun search(context: Context, query: String, limit: Int = 4): List<Contact> = withContext(Dispatchers.IO) {
        if (query.isBlank() || !granted(context)) return@withContext emptyList()
        runCatching {
            val uri = Uri.withAppendedPath(Phone.CONTENT_FILTER_URI, Uri.encode(query.trim()))
            context.contentResolver.query(uri, arrayOf(Phone.DISPLAY_NAME_PRIMARY, Phone.NUMBER), null, null, null)?.use { c ->
                buildList {
                    while (c.moveToNext() && size < limit * 3) {
                        val name = c.getString(0) ?: continue
                        val number = c.getString(1) ?: continue
                        add(Contact(name, number))
                    }
                }.distinctBy { it.name }.take(limit)
            }.orEmpty()
        }.getOrDefault(emptyList())
    }
}
