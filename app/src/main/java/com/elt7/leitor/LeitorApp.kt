package com.elt7.leitor

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.elt7.leitor.util.Prefs

class LeitorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(Prefs.nightMode(this))
    }
}
