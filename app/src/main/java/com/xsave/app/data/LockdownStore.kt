package com.xsave.app.data

import android.content.Context

class LockdownStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isLockdownEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, false)

    fun setLockdownEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getPin(): String = prefs.getString(KEY_PIN, "") ?: ""

    fun setPin(pin: String) {
        prefs.edit().putString(KEY_PIN, pin).apply()
    }

    fun hasPin(): Boolean = getPin().isNotBlank()

    fun verifyPin(input: String): Boolean = input == getPin()

    companion object {
        private const val PREFS = "xsave_lockdown"
        private const val KEY_ENABLED = "lockdown_enabled"
        private const val KEY_PIN = "lockdown_pin"
    }
}
