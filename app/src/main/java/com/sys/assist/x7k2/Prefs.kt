package com.sys.assist.x7k2

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val FILE = "assist_cfg"
    private fun sp(c: Context): SharedPreferences = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isSkipEnabled(c: Context): Boolean = sp(c).getBoolean("skip_enabled", false)
    fun setSkipEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("skip_enabled", v).apply()

    fun isWhitelistOnly(c: Context): Boolean = sp(c).getBoolean("whitelist_only", false)
    fun setWhitelistOnly(c: Context, v: Boolean) = sp(c).edit().putBoolean("whitelist_only", v).apply()

    fun getWhitelist(c: Context): Set<String> = sp(c).getStringSet("whitelist", emptySet()) ?: emptySet()
    fun setWhitelist(c: Context, set: Set<String>) = sp(c).edit().putStringSet("whitelist", set).apply()
    fun inWhitelist(c: Context, pkg: String): Boolean = getWhitelist(c).contains(pkg)

    fun delayMin(c: Context): Long = sp(c).getLong("delay_min", 650L)
    fun delayMax(c: Context): Long {
        val min = delayMin(c)
        val max = sp(c).getLong("delay_max", 1200L)
        return if (max <= min) min + 500L else max
    }
}
