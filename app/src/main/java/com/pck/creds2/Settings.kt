package com.pck.creds2

// Settings.kt
import android.content.Context

object Settings {
    private const val FILE = "barcode_prefs"
    private const val QUICK = "quick"
    private const val ID = "id"
    private const val PW = "pw"

    fun getQuick(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(QUICK, "") ?: ""
    fun setQuick(ctx: Context, v: String) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(QUICK, v).apply() }

    fun getId(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(ID, "") ?: ""
    fun setId(ctx: Context, v: String) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(ID, v).apply() }

    fun getPw(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(PW, "") ?: ""
    fun setPw(ctx: Context, v: String) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(PW, v).apply() }
}
