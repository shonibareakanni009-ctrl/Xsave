package com.xsave.app.data

import android.content.Context

class WhitelistStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getAllowedPackages(): Set<String> {
        return prefs.getStringSet(KEY_ALLOWED, emptySet()) ?: emptySet()
    }

    fun setAllowedPackages(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_ALLOWED, packages).apply()
    }

    companion object {
        private const val PREFS = "xsave_prefs"
        private const val KEY_ALLOWED = "allowed_packages"
    }
}
