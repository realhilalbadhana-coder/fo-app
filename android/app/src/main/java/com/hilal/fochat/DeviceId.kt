package com.hilal.fochat

import android.content.Context
import java.util.UUID

/** A stable random id for this install. Phase 1 has no accounts, so this is the user id. */
object DeviceId {
    private const val PREFS = "fo_chat"
    private const val KEY = "user_id"

    fun get(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(KEY, created).apply()
        return created
    }
}
