package com.elt7.leitor.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object Prefs {
    private const val NAME = "leitor_prefs"
    private const val KEY_FONT = "txt_font_sp"
    private const val KEY_WRAP = "txt_wrap"
    private const val KEY_NIGHT_PDF = "pdf_invert"
    private const val KEY_NIGHT_MODE = "night_mode"

    const val DEFAULT_FONT_SP = 16f
    const val MIN_FONT_SP = 12f
    const val MAX_FONT_SP = 32f
    const val FONT_STEP = 2f

    private fun prefs(context: Context) =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun fontSizeSp(context: Context): Float =
        prefs(context).getFloat(KEY_FONT, DEFAULT_FONT_SP).coerceIn(MIN_FONT_SP, MAX_FONT_SP)

    fun setFontSizeSp(context: Context, size: Float) {
        prefs(context).edit().putFloat(KEY_FONT, size.coerceIn(MIN_FONT_SP, MAX_FONT_SP)).apply()
    }

    fun wrapEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_WRAP, true)

    fun setWrapEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_WRAP, enabled).apply()
    }

    fun pdfInvert(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NIGHT_PDF, false)

    fun setPdfInvert(context: Context, invert: Boolean) {
        prefs(context).edit().putBoolean(KEY_NIGHT_PDF, invert).apply()
    }

    fun nightMode(context: Context): Int =
        prefs(context).getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    fun setNightMode(context: Context, mode: Int) {
        prefs(context).edit().putInt(KEY_NIGHT_MODE, mode).apply()
    }

    fun toggleNightMode(context: Context): Int {
        val current = AppCompatDelegate.getDefaultNightMode()
        val next = when (current) {
            AppCompatDelegate.MODE_NIGHT_YES -> AppCompatDelegate.MODE_NIGHT_NO
            AppCompatDelegate.MODE_NIGHT_NO -> AppCompatDelegate.MODE_NIGHT_YES
            else -> {
                val night = (context.resources.configuration.uiMode and
                    android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                    android.content.res.Configuration.UI_MODE_NIGHT_YES
                if (night) AppCompatDelegate.MODE_NIGHT_NO else AppCompatDelegate.MODE_NIGHT_YES
            }
        }
        setNightMode(context, next)
        AppCompatDelegate.setDefaultNightMode(next)
        return next
    }
}
