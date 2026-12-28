package com.vicwork.obd2tg

import android.content.Context

/** Simple SharedPreferences-backed settings + "already sent" bookkeeping. */
object Store {
    private const val P = "obd2tg"
    private fun sp(c: Context) = c.getSharedPreferences(P, Context.MODE_PRIVATE)

    fun token(c: Context): String = sp(c).getString("token", "") ?: ""
    fun setToken(c: Context, v: String) = sp(c).edit().putString("token", v.trim()).apply()

    fun chatId(c: Context): String = sp(c).getString("chat", "") ?: ""
    fun setChatId(c: Context, v: String) = sp(c).edit().putString("chat", v.trim()).apply()

    fun folder(c: Context): String = sp(c).getString("folder", "") ?: ""
    fun setFolder(c: Context, v: String) = sp(c).edit().putString("folder", v).apply()

    fun enabled(c: Context): Boolean = sp(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("enabled", v).apply()

    fun sentKeys(c: Context): MutableSet<String> =
        HashSet(sp(c).getStringSet("sent", emptySet()) ?: emptySet())

    fun markSent(c: Context, keys: Set<String>) {
        val s = sentKeys(c); s.addAll(keys)
        sp(c).edit().putStringSet("sent", s).apply()
    }
}
