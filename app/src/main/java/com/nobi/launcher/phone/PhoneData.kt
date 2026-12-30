package com.nobi.launcher.phone

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.telecom.TelecomManager
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Recent(val number: String, val name: String?, val type: Int, val time: Long, val seconds: Long)

object PhoneData {
    fun has(context: Context, permission: String) =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    suspend fun contacts(context: Context): List<Contact> = withContext(Dispatchers.IO) {
        if (!has(context, Manifest.permission.READ_CONTACTS)) return@withContext emptyList()
        val out = mutableListOf<Contact>()
        context.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.CONTACT_ID, Phone.LOOKUP_KEY, Phone.DISPLAY_NAME, Phone.NUMBER, Phone.STARRED),
            null, null, Phone.DISPLAY_NAME + " COLLATE NOCASE",
        )?.use { c ->
            while (c.moveToNext()) {
                out += Contact(c.getLong(0), c.getString(1) ?: "", c.getString(2) ?: "", c.getString(3) ?: "", c.getInt(4) == 1)
            }
        }
        out.distinctBy { it.id to it.number.filter(Char::isDigit).takeLast(10) }
    }

    suspend fun recents(context: Context): List<Recent> = withContext(Dispatchers.IO) {
        if (!has(context, Manifest.permission.READ_CALL_LOG)) return@withContext emptyList()
        val out = mutableListOf<Recent>()
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION),
            null, null, CallLog.Calls.DATE + " DESC",
        )?.use { c ->
            while (c.moveToNext() && out.size < 200) {
                out += Recent(c.getString(0) ?: "", c.getString(1), c.getInt(2), c.getLong(3), c.getLong(4))
            }
        }
        out
    }

    fun nameFor(context: Context, number: String): String? {
        if (number.isEmpty() || !has(context, Manifest.permission.READ_CONTACTS)) return null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        return context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    }

    fun call(context: Context, number: String) {
        if (number.isBlank()) return
        val uri = Uri.fromParts("tel", number, null)
        try {
            if (has(context, Manifest.permission.CALL_PHONE)) {
                context.getSystemService(TelecomManager::class.java).placeCall(uri, null)
            } else {
                context.startActivity(Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        } catch (e: SecurityException) {
            Toast.makeText(context, "Call not allowed", Toast.LENGTH_SHORT).show()
        }
    }

    fun voicemail(context: Context) {
        if (!has(context, Manifest.permission.CALL_PHONE)) return
        context.getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("voicemail", "", null), null)
    }

    /** Opens another app (messages, contacts editor) if one can handle it. */
    fun start(context: Context, intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (e: android.content.ActivityNotFoundException) {
            Toast.makeText(context, "No app can do this", Toast.LENGTH_SHORT).show()
        }
    }
}
