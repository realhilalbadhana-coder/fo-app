package com.hilal.fochat

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Tokens live in EncryptedSharedPreferences, whose key is held by the Android
 * Keystore, so the file on disk is useless without the device.
 */
object TokenStore {
    private const val FILE = "fo_secure"
    private const val KEY_ACCESS = "access_token"
    private const val KEY_REFRESH = "refresh_token"
    private const val KEY_EMAIL = "account_email"
    private const val KEY_MODEL = "model"
    private const val KEY_ACCOUNT_ID = "account_id"
    private const val KEY_TASK = "task_conversation"

    @Volatile
    private var cached: SharedPreferences? = null

    private fun prefs(context: Context): SharedPreferences {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val masterKey = MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val created = EncryptedSharedPreferences.create(
                context.applicationContext,
                FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
            cached = created
            return created
        }
    }

    fun save(context: Context, access: String, refresh: String) {
        prefs(context).edit().putString(KEY_ACCESS, access).putString(KEY_REFRESH, refresh).apply()
    }

    fun updateAccess(context: Context, access: String, refresh: String?) {
        val editor = prefs(context).edit().putString(KEY_ACCESS, access)
        if (refresh != null) editor.putString(KEY_REFRESH, refresh)
        editor.apply()
    }

    fun access(context: Context): String? = prefs(context).getString(KEY_ACCESS, null)

    fun refresh(context: Context): String? = prefs(context).getString(KEY_REFRESH, null)

    fun setEmail(context: Context, email: String) {
        prefs(context).edit().putString(KEY_EMAIL, email.trim()).apply()
    }

    fun email(context: Context): String? = prefs(context).getString(KEY_EMAIL, null)

    /** The model the person picked last. Survives a restart so a choice is never silently lost. */
    fun model(context: Context): String = prefs(context).getString(KEY_MODEL, "auto") ?: "auto"

    /** The account id the server knows this device by. Shown in settings so it can be handed over. */
    fun accountId(context: Context): String = prefs(context).getString(KEY_ACCOUNT_ID, "") ?: ""

    fun setAccountId(context: Context, id: String) {
        prefs(context).edit().putString(KEY_ACCOUNT_ID, id.trim()).apply()
    }

    fun setModel(context: Context, key: String) {
        prefs(context).edit().putString(KEY_MODEL, key).apply()
    }

    fun taskConversation(context: Context): String? = prefs(context).getString(KEY_TASK, null)

    fun setTaskConversation(context: Context, conversationId: String?) {
        val editor = prefs(context).edit()
        if (conversationId.isNullOrBlank()) editor.remove(KEY_TASK) else editor.putString(KEY_TASK, conversationId)
        editor.apply()
    }

    fun signedIn(context: Context): Boolean = !access(context).isNullOrBlank()

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
